// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.pressia.appString

/** Canal de notification créé une seule fois, partagé par les notifieurs de l'application. */
internal fun ensureNotificationChannel(
    ctx: Context,
    channel: String,
    @StringRes nameRes: Int,
    @StringRes descriptionRes: Int,
    importance: Int = NotificationManager.IMPORTANCE_DEFAULT
) {
    val manager = ctx.getSystemService(NotificationManager::class.java) ?: return
    if (manager.getNotificationChannel(channel) != null) return
    manager.createNotificationChannel(
        NotificationChannel(channel, ctx.appString(nameRes), importance)
            .apply { description = ctx.appString(descriptionRes) }
    )
}

/** Poste une notification simple (titre + texte, style BigText), si l'utilisateur les autorise. */
@android.annotation.SuppressLint("MissingPermission")
internal fun postNotification(
    ctx: Context,
    channel: String,
    notificationId: Int,
    tag: String? = null,
    smallIcon: Int,
    title: String,
    text: String,
    contentIntent: PendingIntent
) {
    val manager = NotificationManagerCompat.from(ctx)
    if (!manager.areNotificationsEnabled()) return
    val builder = NotificationCompat.Builder(ctx, channel)
        .setSmallIcon(smallIcon)
        .setContentTitle(title)
        .setContentText(text)
        .setContentIntent(contentIntent)
        .setAutoCancel(true)
        .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
    runCatching {
        if (tag != null) manager.notify(tag, notificationId, builder.build())
        else manager.notify(notificationId, builder.build())
    }.onFailure { android.util.Log.e("PressIA", "échec de la notification", it) }
}
