// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.pressia.MainActivity
import com.pressia.R
import com.pressia.appString

/**
 * Notification des nouveaux articles reçus par la synchronisation en arrière-plan (réglage
 * `background_sync_notify`, coupé par défaut). Rien n'est posté si les notifications de
 * l'application sont coupées ou si la permission Android 13+ manque.
 */
object SyncNotifier {
    private const val CHANNEL = "sync"
    private const val TAG_SYNC = "sync" // une seule notification, remplacée à chaque passe
    private const val NOTIF_SYNC = 1

    private fun ensureChannel(ctx: Context) {
        val manager = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                ctx.appString(R.string.notif_channel_sync),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = ctx.appString(R.string.notif_channel_sync_desc) }
        )
    }

    fun post(ctx: Context, added: Int) {
        if (added <= 0) return
        val manager = NotificationManagerCompat.from(ctx)
        if (!manager.areNotificationsEnabled()) {
            android.util.Log.d("SyncNotifier", "notifications désactivées")
            return
        }
        ensureChannel(ctx)
        val open = PendingIntent.getActivity(
            ctx,
            0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val title = ctx.appString(R.string.notif_sync_title)
        val text = ctx.appString(R.string.notif_sync_text, added)
        val builder = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_sync)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        // Étiquette distincte des identifiants des règles (hash de leur identifiant).
        runCatching { manager.notify(TAG_SYNC, NOTIF_SYNC, builder.build()) }
            .onFailure { android.util.Log.e("SyncNotifier", "échec de la notification", it) }
    }
}
