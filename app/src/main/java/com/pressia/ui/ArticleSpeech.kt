// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

import com.pressia.AppLanguage
import com.pressia.appString

import com.pressia.R

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import java.util.Locale
import kotlin.math.roundToInt

/** Vitesses proposées dans la liste de la barre de lecture. */
val SPEECH_SPEEDS = listOf(0.5f, 0.6f, 0.75f, 0.9f, 1f, 1.1f, 1.25f, 1.4f, 1.5f, 1.75f, 2f)

/** Hauteurs proposées par le bouton, de la plus grave à la plus aiguë. */
private val PITCHES = listOf(0.8f, 0.9f, 1f, 1.1f, 1.2f)

/**
 * Lecture d'un article par la synthèse vocale du système.
 *
 * Le texte est découpé en morceaux sous la limite de `TextToSpeech.speak` ; la suite s'enchaîne
 * sur `onDone`. Le moteur n'a pas de pause : [pause] l'arrête et retient le morceau courant,
 * la reprise le relit depuis son début (quelques phrases répétées, jamais perdues).
 *
 * `shortcut:` le TTS système n'expose ni pause ni progression ; pour un vrai curseur de lecture
 * (surlignage du paragraphe, reprise au mot), il faudrait passer par un moteur audio propre.
 */
@Stable
class ArticleSpeech(private val ctx: Context) {
    init {
        activeInstance = this
    }

    private val main = Handler(Looper.getMainLooper())
    private var engine: TextToSpeech? = null
    private var initStatus: Int? = null
    private var configured = false
    private var chunks: List<String> = emptyList()
    private var current = 0
    // Invalide les `onDone` encore en vol après un arrêt : un morceau stoppé ne doit pas en
    // lancer un autre.
    private var session = 0
    private var pending = false

    /** Barre de commandes affichée (session ouverte, en pause comprise). */
    var active by mutableStateOf(false)
        private set

    /** Le moteur parle en ce moment. */
    var speaking by mutableStateOf(false)
        private set

    /** Article terminé : la barre reste ouverte et propose de relire. */
    var finished by mutableStateOf(false)
        private set

    var speed by mutableFloatStateOf(1f)
        private set

    /** Hauteur de la voix (1 = normale). */
    var pitch by mutableFloatStateOf(1f)
        private set

    // Nom de la voix choisie dans les Réglages ; vide = voix par défaut du moteur.
    private var voiceName = ""

    // Texte du dernier démarrage : au retour d'un détour sur le même article, la lecture ne
    // repart pas du début.
    private var startedText = ""

    // Enchaînement automatique : annonce « Article suivant » au prochain démarrage.
    private var announceNext = false

    // ----- Session média : commandes sur l'écran verrouillé et dans le volet des notifications.
    // Sans service de premier plan : la lecture ne survit pas à la mort du processus, et c'est
    // assumé (voir la note du README).
    private var mediaTitle = ""
    private var mediaArticleId = ""

    /** Un article suivait dans la liste : la session propose « suivant » (absent sinon). */
    private var hasNext = false

    /** Un article précédait dans la liste : la session propose « précédent » (absent sinon). */
    private var hasPrev = false

    /** Appelés par la session quand on demande l'article suivant / précédent ; posés par l'écran
     *  article (lui seul connaît la liste et ses voisins). */
    var skipNext: (() -> Unit)? = null
    var skipPrev: (() -> Unit)? = null

    fun setHasNext(value: Boolean) {
        if (value == hasNext) return
        hasNext = value
        publish()
    }

    fun setHasPrev(value: Boolean) {
        if (value == hasPrev) return
        hasPrev = value
        publish()
    }

    private val mediaSession: android.support.v4.media.session.MediaSessionCompat =
        android.support.v4.media.session.MediaSessionCompat(ctx, "PressIA:speech").apply {
            // Boutons de transport (volet, écran verrouillé) et touches média (casque) : sans ces
            // drapeaux, le système n'envoie pas « pause » à la session.
            setFlags(
                android.support.v4.media.session.MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                    android.support.v4.media.session.MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
            )
            setCallback(object : android.support.v4.media.session.MediaSessionCompat.Callback() {
                override fun onPlay() = this@ArticleSpeech.play()
                override fun onPause() = this@ArticleSpeech.pause()
                override fun onStop() = this@ArticleSpeech.stop()
                override fun onSkipToNext() { skipNext?.invoke() }
                override fun onSkipToPrevious() { skipPrev?.invoke() }
            })
            isActive = false
        }

    private fun ensureChannel() {
        val manager = ctx.getSystemService(android.app.NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_SPEECH) != null) return
        manager.createNotificationChannel(
            android.app.NotificationChannel(
                CHANNEL_SPEECH,
                ctx.appString(R.string.speech_channel),
                android.app.NotificationManager.IMPORTANCE_LOW
            )
        )
    }

    /**
     * Publie l'état pour le système : lecture en cours, en pause, arrêtée. La notification suit
     * (une notification `MediaStyle` est ce qui fait apparaître les commandes dans le volet ;
     * sans elle, la session n'est visible nulle part sur Android 11+).
     */
    @android.annotation.SuppressLint("MissingPermission")
    private fun publish(forceStop: Boolean = false) {
        val state = when {
            forceStop -> android.support.v4.media.session.PlaybackStateCompat.STATE_STOPPED
            speaking -> android.support.v4.media.session.PlaybackStateCompat.STATE_PLAYING
            active -> android.support.v4.media.session.PlaybackStateCompat.STATE_PAUSED
            else -> android.support.v4.media.session.PlaybackStateCompat.STATE_STOPPED
        }
        val actions = android.support.v4.media.session.PlaybackStateCompat.ACTION_PLAY or
            android.support.v4.media.session.PlaybackStateCompat.ACTION_PAUSE or
            android.support.v4.media.session.PlaybackStateCompat.ACTION_PLAY_PAUSE or
            android.support.v4.media.session.PlaybackStateCompat.ACTION_STOP or
            // « Article précédent / suivant » : proposés par le volet seulement s'il y en a un.
            (if (hasPrev) android.support.v4.media.session.PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS else 0L) or
            (if (hasNext) android.support.v4.media.session.PlaybackStateCompat.ACTION_SKIP_TO_NEXT else 0L)
        mediaSession.setMetadata(
            android.support.v4.media.MediaMetadataCompat.Builder()
                .putString(
                    android.support.v4.media.MediaMetadataCompat.METADATA_KEY_TITLE,
                    mediaTitle.ifBlank { ctx.appString(R.string.ui_pressia) }
                )
                .build()
        )
        mediaSession.setPlaybackState(
            android.support.v4.media.session.PlaybackStateCompat.Builder()
                .setActions(actions)
                // Pas de progression : le moteur TTS ne la donne pas.
                .setState(state, android.support.v4.media.session.PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN, speed)
                .build()
        )
        mediaSession.isActive = state != android.support.v4.media.session.PlaybackStateCompat.STATE_STOPPED
        val manager = androidx.core.app.NotificationManagerCompat.from(ctx)
        // Pas de garde `areNotificationsEnabled()` : sur Android 13+ elle vaut faux tant que
        // POST_NOTIFICATIONS n'est pas accordée (PressIA ne la demande que pour les règles), alors
        // qu'une notification média en est exemptée et que la carte média du volet en dépend.
        if (state == android.support.v4.media.session.PlaybackStateCompat.STATE_STOPPED) {
            runCatching { manager.cancel(NOTIF_SPEECH) }
            return
        }
        ensureChannel()
        val open = android.app.PendingIntent.getActivity(
            // Identifiant distinct des autres intentions d'activité : `FLAG_UPDATE_CURRENT`
            // n'actualise que les extras, un ancien enregistrement sans `SINGLE_TOP` resterait.
            ctx, 100,
            android.content.Intent(ctx, com.pressia.MainActivity::class.java)
                .putExtra(EXTRA_ARTICLE, mediaArticleId)
                // SINGLE_TOP : l'activité déjà vivante reçoit l'intention par `onNewIntent` ; sans
                // lui une seconde activité (et une session de lecture neuve) s'empilait.
                .addFlags(android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP),
            // FLAG_UPDATE_CURRENT : les extras ne comptent pas dans l'égalité d'une intention, sans
            // lui l'article d'une lecture précédente resterait dans l'intention réutilisée.
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        // Les trois boutons de transport, dans le même style : précédent, lecture/pause, suivant.
        // Une entrée absente (bord de liste) n'est pas ajoutée ; le rangement compact suit les
        // actions réellement posées.
        val builder = androidx.core.app.NotificationCompat.Builder(ctx, CHANNEL_SPEECH)
            .setSmallIcon(R.drawable.ic_stat_speech)
            .setContentTitle(mediaTitle.ifBlank { ctx.appString(R.string.ui_pressia) })
            .setContentIntent(open)
            .setVisibility(androidx.core.app.NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(state == android.support.v4.media.session.PlaybackStateCompat.STATE_PLAYING)
        val compact = ArrayList<Int>()
        // `MediaButtonReceiver` d'AndroidX cherche un service média (absent chez PressIA) : nos
        // actions passent par notre récepteur, qui pilote la session ouverte.
        fun key(action: String, request: Int) = android.app.PendingIntent.getBroadcast(
            ctx, request,
            android.content.Intent(ctx, SpeechActionReceiver::class.java).setAction(action),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        if (hasPrev) {
            builder.addAction(
                android.R.drawable.ic_media_previous, ctx.appString(R.string.desc_prev_article),
                key(ACTION_PREV, 1)
            )
            compact += compact.size
        }
        builder.addAction(
            if (speaking) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
            ctx.appString(if (speaking) R.string.ui_pause else R.string.ui_lecture),
            key(ACTION_PLAY_PAUSE, 2)
        )
        compact += compact.size
        if (hasNext) {
            builder.addAction(
                android.R.drawable.ic_media_next, ctx.appString(R.string.desc_next_article),
                key(ACTION_NEXT, 3)
            )
            compact += compact.size
        }
        builder.setStyle(
            androidx.media.app.NotificationCompat.MediaStyle()
                .setMediaSession(mediaSession.sessionToken)
                .setShowActionsInCompactView(*compact.toIntArray())
        )
        runCatching { manager.notify(NOTIF_SPEECH, builder.build()) }
    }

    companion object {
        private const val CHANNEL_SPEECH = "speech"
        private const val NOTIF_SPEECH = 1 // une seule lecture à la fois

        /** Identifiant de l'article lu, glissé dans l'intention de la notification : un appui
         *  ouvre cet article (et non l'écran d'accueil). */
        const val EXTRA_ARTICLE = "speech_article"

        internal const val ACTION_PLAY_PAUSE = "com.pressia.action.SPEECH_PLAY_PAUSE"
        internal const val ACTION_PREV = "com.pressia.action.SPEECH_PREV"
        internal const val ACTION_NEXT = "com.pressia.action.SPEECH_NEXT"

        @Volatile
        private var activeInstance: ArticleSpeech? = null

        /** Action d'un bouton de la notification, reçue par `SpeechActionReceiver`. */
        internal fun onAction(action: String?) {
            val speech = activeInstance ?: return
            when (action) {
                ACTION_PLAY_PAUSE -> if (speech.speaking) speech.pause() else speech.play()
                ACTION_PREV -> speech.skipPrev?.invoke()
                ACTION_NEXT -> speech.skipNext?.invoke()
            }
        }
    }

    /** Demande d'annoncer l'article suivant (enchaînement automatique) au prochain démarrage. */
    fun announceNextArticle() {
        announceNext = true
    }

    /** Vrai si la session lit déjà ce texte (retour d'un détour : ne pas repartir du début). */
    fun isReading(text: String) = active && text == startedText

    fun toggle(text: String, title: String = "", articleId: String = "") {
        when {
            speaking -> pause()
            active -> play()
            else -> start(text, title, articleId)
        }
    }

    fun start(text: String, title: String = "", articleId: String = "") {
        val parts = speechChunks(text)
        if (parts.isEmpty()) {
            toast(ctx, ctx.appString(R.string.ui_rien_a_lire_dans_cet_article))
            return
        }
        val announce = announceNext
        if (active) stop()
        chunks = if (announce) listOf(ctx.appString(R.string.next_article_announce)) + parts else parts
        announceNext = false
        mediaTitle = title
        mediaArticleId = articleId
        current = 0
        startedText = text
        finished = false
        active = true
        pending = true
        ensureEngine()
        publish()
    }

    fun play() {
        if (!active || speaking || chunks.isEmpty()) return
        if (finished) {
            finished = false
            current = 0
        }
        pending = true
        ensureEngine()
        publish()
    }

    private fun pause() {
        pending = false
        stopEngine()
        active = true
        publish()
    }

    fun stop() {
        pending = false
        startedText = ""
        announceNext = false
        finished = false
        stopEngine()
        active = false
        current = 0
        publish()
    }

    /**
     * Quitter l'écran article : le son se coupe **tout de suite**, mais la session reste
     * ouverte — ouvrir un article reprend la lecture.
     */
    fun stopForNavigation() {
        if (!active) return
        stopEngine()
        chunks = emptyList()
        current = 0
        startedText = ""
        finished = false
        // `active` reste vrai : le prochain article démarrera tout seul. Côté système, la lecture
        // est terminée : pas de notification « en pause » sur un article qu'on a quitté.
        publish(forceStop = true)
    }

    /** Fin de l'article : coupe le moteur, garde la barre et propose de relire. */
    private fun finish() {
        stopEngine()
        active = true
        finished = true
        current = 0
        publish(forceStop = true)
    }

    /** Applique une vitesse mémorisée (pourcentage, 100 = 1×). */
    fun setSpeed(percent: Int) {
        val target = SPEECH_SPEEDS.firstOrNull { (it * 100).roundToInt() == percent } ?: return
        applySpeed(target)
    }

    /** Vitesse choisie dans la liste de la barre. */
    fun chooseSpeed(target: Float) = applySpeed(target)

    private fun applySpeed(target: Float) {
        if (target == speed) return
        speed = target
        engine?.setSpeechRate(target)
        if (speaking) {
            stopEngine()
            play()
        }
    }

    /** Applique une hauteur mémorisée (pourcentage, 100 = 1). */
    fun setPitch(percent: Int) {
        val target = PITCHES.firstOrNull { (it * 100).roundToInt() == percent } ?: return
        if (target == pitch) return
        pitch = target
        engine?.setPitch(target)
        if (speaking) {
            stopEngine()
            play()
        }
    }

    /** Applique la voix choisie dans les Réglages (nom de `TextToSpeech.getVoices`). */
    fun setVoiceName(name: String) {
        if (name == voiceName) return
        voiceName = name
        if (!configured) return
        applyVoice()
        if (speaking) {
            stopEngine()
            play()
        }
    }

    fun shutdown() {
        stop()
        if (activeInstance === this) activeInstance = null
        mediaSession.release()
        engine?.shutdown()
        engine = null
    }

    private fun ensureEngine() {
        if (engine != null) {
            if (pending) speakCurrent()
            return
        }
        engine = TextToSpeech(ctx) { status ->
            initStatus = status
            configure()
        }
        // Certains appareils rappellent `onInit` avant même que le champ soit affecté.
        if (initStatus != null) configure()
    }

    /**
     * Pose la voix choisie quand le moteur la propose encore. Une voix désinstallée depuis les
     * Réglages n'est pas remplacée : la voix de la langue posée par `configure` reste en place,
     * donc la lecture continue dans la langue de l'application.
     */
    private fun applyVoice() {
        val e = engine ?: return
        val locale = AppLanguage.locale()
        if (voiceName.isNotBlank()) {
            e.voices?.firstOrNull { it.name == voiceName }?.let { e.voice = it }
            return
        }
        // « Automatique » relâche la voix posée à la main — le moteur la garde sinon, et le
        // réglage ne prenait effet qu'au redémarrage. Sans imposer `defaultVoice`, qui ramènerait
        // la voix du téléphone sur un texte de la langue de l'application.
        val fallback = e.defaultVoice?.takeIf { it.locale.language == locale.language }
        if (fallback != null) e.voice = fallback else e.setLanguage(locale)
    }

    private fun configure() {
        val e = engine ?: return
        val status = initStatus ?: return
        if (configured) return
        if (status != TextToSpeech.SUCCESS) {
            fail();
            return
        }
        // Langue de l'application (pas celle du téléphone) : les textes sont ceux de
        // l'interface choisie ; une voix choisie à la main reste prioritaire (`applyVoice`).
        // Même source que les formateurs de date : elle suit la langue réellement affichée.
        // Échec net quand le moteur n'a pas cette langue : lire un texte portugais avec une voix
        // française ne rend rien d'utile, et le repli français d'avant l'application multilingue
        // n'avait de sens que tant que l'interface était française.
        var res = e.setLanguage(AppLanguage.locale())
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            fail();
            return
        }
        e.setSpeechRate(speed)
        e.setPitch(pitch)
        applyVoice()
        e.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                main.post { advance(utteranceId, error = false) }
            }

            override fun onError(utteranceId: String?) {
                main.post { advance(utteranceId, error = true) }
            }
        })
        configured = true
        if (pending) speakCurrent()
    }

    private fun fail() {
        pending = false
        active = false
        stopEngine()
        // Sans publication STOPPED, la notification média restait « en pause » et la session
        // active alors que plus rien ne parlait.
        publish(forceStop = true)
        toast(ctx, ctx.appString(R.string.ui_synthese_vocale_indisponible))
    }

    private fun speakCurrent() {
        val e = engine ?: return
        if (!configured || chunks.isEmpty()) return
        if (current >= chunks.size) {
            stop();
            return
        }
        pending = false
        speaking = true
        publish()
        val id = "$session:$current"
        if (e.speak(chunks[current], TextToSpeech.QUEUE_FLUSH, null, id) == TextToSpeech.ERROR) fail()
    }

    private fun advance(utteranceId: String?, error: Boolean) {
        val parts = utteranceId?.split(':') ?: return
        if (parts.size != 2 || parts[0].toIntOrNull() != session) return
        if (parts[1].toIntOrNull() != current) return
        if (error) {
            fail();
            return
        }
        current += 1
        if (current < chunks.size) speakCurrent() else finish()
    }

    private fun stopEngine() {
        session++
        speaking = false
        engine?.stop()
    }
}

/** Étiquette d'une vitesse (« 1× », « 1,25× »…). */
fun speedLabel(speed: Float, locale: java.util.Locale = com.pressia.AppLanguage.locale()): String {
    val s = String.format(locale, "%.2f", speed).trimEnd('0').trimEnd('.', ',')
    return "$s×"
}

/** Étiquette du bouton de hauteur (« 1,0 », « 0,9 »…). */
fun pitchLabel(pitch: Float, locale: java.util.Locale = com.pressia.AppLanguage.locale()): String =
    String.format(locale, "%.1f", pitch)

/**
 * Texte à lire : titre, puis les blocs de texte et le contenu des tableaux (les images et les
 * vidéos n'ont rien à dire).
 */
fun articleSpeechText(title: String?, blocks: List<ABlock>): String = buildString {
    title?.takeIf { it.isNotBlank() }?.let { append(it.trim()).append(". ") }
    for (b in blocks) when (b) {
        is ABlock.T -> append(b.text.trim()).append('\n')
        is ABlock.L -> append(b.text.trim()).append('\n')
        is ABlock.Table -> {
            (b.head + b.rows.flatten()).filter { it.isNotBlank() }
                .forEach { append(it.trim()).append(" ; ") }
            append('\n')
        }
        is ABlock.I, is ABlock.V -> {}
    }
}

/**
 * Découpe le texte en morceaux que `TextToSpeech.speak` accepte ([max] caractères), aux
 * fins de phrase quand c'est possible, sinon à un espace : un mot n'est jamais coupé.
 */
fun speechChunks(text: String, max: Int = 3000): List<String> {
    val out = ArrayList<String>()
    var buffer = StringBuilder()
    fun flush() {
        if (buffer.isNotBlank()) out += buffer.toString().trim()
        buffer = StringBuilder()
    }
    for (paragraph in text.split(Regex("\\n+"))) {
        val p = paragraph.trim()
        if (p.isEmpty()) continue
        for (sentence in p.split(Regex("(?<=[.!?…])\\s+"))) {
            val s = sentence.trim()
            if (s.isEmpty()) continue
            if (s.length > max) {
                flush()
                var start = 0
                while (start < s.length) {
                    var end = (start + max).coerceAtMost(s.length)
                    if (end < s.length) {
                        val space = s.lastIndexOf(' ', end - 1)
                        if (space > start + max / 2) end = space
                    }
                    s.substring(start, end).trim().takeIf { it.isNotEmpty() }?.let { out += it }
                    start = end
                }
            } else if (buffer.length + s.length + 1 > max) {
                flush()
                buffer.append(s)
            } else {
                if (buffer.isNotEmpty()) buffer.append(' ')
                buffer.append(s)
            }
        }
    }
    flush()
    return out
}
