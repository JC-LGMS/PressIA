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

    /** Une notification par règle concernée ; `notices` ne contient que les règles qui ont trouvé
     *  du nouveau depuis leur dernier passage. */
    fun post(ctx: Context, notices: List<RuleNotice>) {
        if (notices.isEmpty()) return
        if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return
        ensureNotificationChannel(
            ctx, CHANNEL, R.string.notif_channel_rules, R.string.notif_channel_rules_desc
        )
        notices.forEach { notice ->
            val open = PendingIntent.getActivity(
                ctx,
                notice.rule.id.hashCode(),
                Intent(ctx, MainActivity::class.java)
                    .putExtra(EXTRA_RULE, notice.rule.id)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            postNotification(
                ctx = ctx,
                channel = CHANNEL,
                notificationId = notice.rule.id.hashCode(),
                smallIcon = R.drawable.ic_stat_rules,
                title = ctx.appString(R.string.notif_rule_title, notice.rule.name),
                text = ctx.appString(R.string.notif_rule_text, notice.fresh),
                contentIntent = open
            )
        }
    }
}
