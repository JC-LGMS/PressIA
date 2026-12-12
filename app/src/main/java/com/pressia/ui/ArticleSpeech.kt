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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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

    /** Demande d'annoncer l'article suivant (enchaînement automatique) au prochain démarrage. */
    fun announceNextArticle() {
        announceNext = true
    }

    /** Vrai si la session lit déjà ce texte (retour d'un détour : ne pas repartir du début). */
    fun isReading(text: String) = active && text == startedText

    fun toggle(text: String) {
        when {
            speaking -> pause()
            active -> play()
            else -> start(text)
        }
    }

    fun start(text: String) {
        val parts = speechChunks(text)
        if (parts.isEmpty()) {
            toast(ctx, ctx.appString(R.string.ui_rien_a_lire_dans_cet_article))
            return
        }
        val announce = announceNext
        if (active) stop()
        chunks = if (announce) listOf(ctx.appString(R.string.next_article_announce)) + parts else parts
        announceNext = false
        current = 0
        startedText = text
        finished = false
        active = true
        pending = true
        ensureEngine()
    }

    fun play() {
        if (!active || speaking || chunks.isEmpty()) return
        if (finished) {
            finished = false
            current = 0
        }
        pending = true
        ensureEngine()
    }

    private fun pause() {
        pending = false
        stopEngine()
        active = true
    }

    fun stop() {
        pending = false
        startedText = ""
        announceNext = false
        finished = false
        stopEngine()
        active = false
        current = 0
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
        // `active` reste vrai : le prochain article démarrera tout seul.
    }

    /** Fin de l'article : coupe le moteur, garde la barre et propose de relire. */
    private fun finish() {
        stopEngine()
        active = true
        finished = true
        current = 0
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
