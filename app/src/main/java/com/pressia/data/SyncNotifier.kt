// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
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

    fun post(ctx: Context, added: Int) {
        if (added <= 0) return
        if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) {
            android.util.Log.d("SyncNotifier", "notifications désactivées")
            return
        }
        ensureNotificationChannel(
            ctx, CHANNEL, R.string.notif_channel_sync, R.string.notif_channel_sync_desc
        )
        val open = PendingIntent.getActivity(
            ctx,
            0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        // Étiquette distincte des identifiants des règles (hash de leur identifiant).
        postNotification(
            ctx = ctx,
            channel = CHANNEL,
            notificationId = NOTIF_SYNC,
            tag = TAG_SYNC,
            smallIcon = R.drawable.ic_stat_sync,
            title = ctx.appString(R.string.notif_sync_title),
            text = ctx.appString(R.string.notif_sync_text, added),
            contentIntent = open
        )
    }
}
