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
import com.pressia.AppLanguage
import com.pressia.MainActivity
import com.pressia.R
import com.pressia.appString

/**
 * Notifications des règles : le bandeau de l'application ne se voit que si elle est ouverte, alors
 * qu'une règle « Notifier » doit prévenir même en arrière-plan (le worker de synchro passe les
 * mêmes règles). Une notification par règle, qui ouvre l'application d'un appui.
 *
 * Rien n'est posté si l'utilisateur a coupé les notifications de l'application : Android 13+ exige
 * en plus la permission `POST_NOTIFICATIONS`, demandée depuis la page Règles.
 */
object RuleNotifier {
    private const val CHANNEL = "rules"

    /** Clé de l'identifiant de règle transportée par la notification : l'application ouvre alors
     *  la recherche de cette règle, comme le bouton « Voir » du bandeau. */
    const val EXTRA_RULE = "rule_id"

    private fun ensureChannel(ctx: Context) {
        val manager = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                ctx.appString(R.string.notif_channel_rules),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = ctx.appString(R.string.notif_channel_rules_desc) }
        )
    }

    /** Une notification par règle concernée ; `notices` ne contient que les règles qui ont trouvé
     *  du nouveau depuis leur dernier passage. */
    fun post(ctx: Context, notices: List<RuleNotice>) {
        if (notices.isEmpty()) return
        val manager = NotificationManagerCompat.from(ctx)
        if (!manager.areNotificationsEnabled()) return
        ensureChannel(ctx)
        notices.forEach { notice ->
            val open = PendingIntent.getActivity(
                ctx,
                notice.rule.id.hashCode(),
                Intent(ctx, MainActivity::class.java)
                    .putExtra(EXTRA_RULE, notice.rule.id)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE
            )
            val title = ctx.appString(R.string.notif_rule_title, notice.rule.name)
            val text = ctx.appString(R.string.notif_rule_text, notice.fresh)
            val builder = NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_rules)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(open)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            runCatching { manager.notify(notice.rule.id.hashCode(), builder.build()) }
        }
    }
}
