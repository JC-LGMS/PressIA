// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.pressia.MainActivity
import com.pressia.R
import com.pressia.appString
import com.pressia.data.ensureNotificationChannel
import com.pressia.data.local.ThumbStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Service de premier plan qui maintient la lecture vidéo écran éteint.
 *
 * Le verrou partiel ne suffit pas : une fois l'activité arrêtée, Android classe le processus en
 * arrière-plan et coupe son réseau (`blocked=APP_BACKGROUND` dans `dumpsys netpolicy`). Les
 * connexions déjà ouvertes continuent, mais les nouvelles résolutions DNS échouent et YouTube ne
 * peut plus télécharger les segments suivants - la lecture s'arrête au bout du tampon. En état de
 * service de premier plan (`mediaPlayback`), le processus reste exempté du blocage.
 */
private const val VIDEO_ART_PX = 192

/** Facteur de sous-échantillonnage puissance de 2 laissant l'affiche sous 2× le gabarit. */
internal fun videoArtSampleSize(width: Int, height: Int, max: Int = VIDEO_ART_PX): Int {
    if (width <= 0 || height <= 0 || max <= 0) return 1
    var sample = 1
    while (width / sample > max * 2 || height / sample > max * 2) sample *= 2
    return sample
}

class VideoPlaybackService : Service() {
    // Session média : sa notification est exemptée de `POST_NOTIFICATIONS` sur Android 13+ (et
    // PressIA ne demande cette permission que pour les règles), sans quoi la notification du
    // service restait invisible dans le volet quand l'utilisateur ne l'avait pas accordée.
    private var session: android.support.v4.media.session.MediaSessionCompat? = null
    private var currentTitle: String? = null
    private var currentSubtitle: String? = null
    private var currentArt: String? = null
    private var artBitmap: Bitmap? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    private var destroyed = false

    private fun applyMeta() {
        val title = currentTitle?.takeIf { it.isNotBlank() }
            ?: appString(R.string.video_playback_title)
        val subtitle = currentSubtitle?.takeIf { it.isNotBlank() }
        session?.setMetadata(
            android.support.v4.media.MediaMetadataCompat.Builder()
                .putString(android.support.v4.media.MediaMetadataCompat.METADATA_KEY_TITLE, title)
                .apply {
                    if (subtitle != null) {
                        putString(
                            android.support.v4.media.MediaMetadataCompat.METADATA_KEY_ARTIST,
                            subtitle
                        )
                    }
                    artBitmap?.let {
                        putBitmap(
                            android.support.v4.media.MediaMetadataCompat.METADATA_KEY_ALBUM_ART,
                            it
                        )
                        putBitmap(
                            android.support.v4.media.MediaMetadataCompat.METADATA_KEY_ART,
                            it
                        )
                    }
                }
                .build()
        )
    }

    override fun onCreate() {
        super.onCreate()
        session = android.support.v4.media.session.MediaSessionCompat(
            this, "PressIA:video"
        ).apply {
            setFlags(
                android.support.v4.media.session.MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                    android.support.v4.media.session.MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
            )
            setCallback(object : android.support.v4.media.session.MediaSessionCompat.Callback() {
                override fun onPause() {
                    pauseAction?.invoke()
                    stopSelf()
                }
            })
            setPlaybackState(
                android.support.v4.media.session.PlaybackStateCompat.Builder()
                    .setActions(android.support.v4.media.session.PlaybackStateCompat.ACTION_PLAY_PAUSE)
                    .setState(
                        android.support.v4.media.session.PlaybackStateCompat.STATE_PLAYING,
                        android.support.v4.media.session.PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN,
                        1f
                    )
                    .build()
            )
            isActive = true
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.let {
            if (it.hasExtra(EXTRA_TITLE)) currentTitle = it.getStringExtra(EXTRA_TITLE)
            if (it.hasExtra(EXTRA_SUBTITLE)) currentSubtitle = it.getStringExtra(EXTRA_SUBTITLE)
            if (it.hasExtra(EXTRA_ART)) {
                val art = it.getStringExtra(EXTRA_ART)?.takeIf { s -> s.isNotBlank() }
                if (art != currentArt) {
                    currentArt = art
                    artBitmap = null
                    if (art != null) loadArtAsync(art)
                }
            }
        }
        showForeground()
        return START_NOT_STICKY
    }

    /** Charge l'affiche hors du fil principal puis redessine la notification quand elle est prête. */
    private fun loadArtAsync(url: String) {
        scope.launch {
            val bitmap = loadArt(url)
            if (bitmap != null) {
                withContext(Dispatchers.Main) {
                    if (!destroyed && url == currentArt) {
                        artBitmap = bitmap
                        showForeground()
                    }
                }
            }
        }
    }

    private suspend fun loadArt(url: String): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val file = ThumbStore.cachedFile(this@VideoPlaybackService, url)
            val source = if (file != null) {
                decodeDownsampledFile(file, VIDEO_ART_PX)
            } else if (url.startsWith("http://") || url.startsWith("https://")) {
                val req = okhttp3.Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
                    .build()
                com.pressia.data.readability.Readability.http.newCall(req).execute().use { r ->
                    if (!r.isSuccessful) return@use null
                    val bytes = r.body?.byteStream()?.let {
                        com.pressia.data.readCapped(it, 2 * 1024 * 1024)
                    }
                    if (bytes == null) null
                    else decodeDownsampledBytes(bytes, VIDEO_ART_PX)
                }
            } else null
            source?.let { bmp ->
                val scale = minOf(
                    VIDEO_ART_PX.toFloat() / bmp.width,
                    VIDEO_ART_PX.toFloat() / bmp.height,
                    1f
                )
                if (scale >= 1f) bmp
                else Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * scale).toInt().coerceAtLeast(1),
                    (bmp.height * scale).toInt().coerceAtLeast(1),
                    true
                ).also { if (it != bmp) bmp.recycle() }
            }
        }.getOrNull()
    }

    /** Décode une affiche sous-échantillonnée : un PNG 12 000 px ne doit pas tenir en mémoire. */
    private fun decodeDownsampledBytes(bytes: ByteArray, max: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = videoArtSampleSize(bounds.outWidth, bounds.outHeight, max)
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun decodeDownsampledFile(file: java.io.File, max: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = videoArtSampleSize(bounds.outWidth, bounds.outHeight, max)
        }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    private fun showForeground() {
        applyMeta()
        val title = currentTitle?.takeIf { it.isNotBlank() }
            ?: appString(R.string.video_playback_title)
        val subtitle = currentSubtitle?.takeIf { it.isNotBlank() }
        ensureNotificationChannel(
            this,
            CHANNEL,
            R.string.video_playback_channel,
            R.string.video_playback_channel_desc,
            NotificationManager.IMPORTANCE_LOW
        )
        val open = PendingIntent.getActivity(
            this,
            101,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_video)
            .setContentTitle(title)
            .setContentIntent(open)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        if (subtitle != null) builder.setContentText(subtitle)
        artBitmap?.let { builder.setLargeIcon(it) }
        session?.let {
            builder.setStyle(
                androidx.media.app.NotificationCompat.MediaStyle().setMediaSession(it.sessionToken)
            )
        }
        val notification = builder.build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIF_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    override fun onDestroy() {
        destroyed = true
        active = false
        scope.cancel()
        session?.isActive = false
        session?.release()
        session = null
        artBitmap = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "video_playback"
        private const val NOTIF_ID = 4
        private const val EXTRA_TITLE = "video_title"
        private const val EXTRA_SUBTITLE = "video_subtitle"
        private const val EXTRA_ART = "video_art"

        fun start(
            ctx: Context,
            title: String? = null,
            subtitle: String? = null,
            art: String? = null
        ) {
            val app = ctx.applicationContext
            val intent = Intent(app, VideoPlaybackService::class.java).apply {
                putExtra(EXTRA_TITLE, title ?: "")
                putExtra(EXTRA_SUBTITLE, subtitle ?: "")
                putExtra(EXTRA_ART, art ?: "")
            }
            if (active) {
                // Met à jour le titre/la chaîne/l'affiche si le service tourne déjà (oEmbed
                // arrivé après le début de lecture). `startService` depuis l'arrière-plan peut
                // être refusé : on garde alors le texte précédent.
                runCatching { app.startService(intent) }
                return
            }
            active = true
            // Le démarrage peut être refusé depuis l'arrière-plan (Android 12+) : on n'ajoute
            // aucun crash pour autant.
            runCatching {
                ContextCompat.startForegroundService(app, intent)
            }.onFailure { active = false }
        }

        fun stop(ctx: Context) {
            active = false
            runCatching { ctx.applicationContext.stopService(Intent(ctx.applicationContext, VideoPlaybackService::class.java)) }
        }

        /** Action du bouton pause de la carte média ; posée par le lecteur affiché. */
        @Volatile
        var pauseAction: (() -> Unit)? = null

        @Volatile
        private var active = false
    }
}
