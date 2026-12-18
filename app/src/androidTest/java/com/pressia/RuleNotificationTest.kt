// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onFirst
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.pressia.di.Locator
import com.pressia.data.local.Prefs
import com.pressia.data.Rule
import com.pressia.data.RuleNotifier
import com.pressia.data.encodeRules
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Notification d'une règle de recherche : elle doit arriver (canal, texte), et surtout ouvrir la
 * **recherche de cette règle**, comme le bouton « Voir » du bandeau.
 */
class RuleNotificationTest : AppTest() {

    private fun grantNotifications() {
        if (Build.VERSION.SDK_INT >= 33) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommand("pm grant com.pressia android.permission.POST_NOTIFICATIONS")
                .close()
            val until = System.currentTimeMillis() + 5_000
            while (System.currentTimeMillis() < until &&
                androidx.core.content.ContextCompat.checkSelfPermission(
                    ctx, android.Manifest.permission.POST_NOTIFICATIONS
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) Thread.sleep(100)
        }
    }

    private fun storeRule(query: String) {
        val rule = Rule(
            id = "r-notif",
            name = query,
            query = query,
            // Notification système seule : le bandeau est un réglage distinct.
            systemNotify = true,
            active = true,
            lastRunAt = 0L
        )
        runBlocking { Prefs(ctx).set(Prefs.RULES, encodeRules(listOf(rule))) }
    }

    @Test
    fun une_regle_qui_notifie_poste_une_notification() {
        seedDefault()
        grantNotifications()
        storeRule("Alpha")

        // La passe des règles est celle de la synchronisation ; ici les articles sont déjà en base.
        runBlocking { Locator.repo(ctx).applyRules() }

        val manager = ctx.getSystemService(NotificationManager::class.java)
        // `notify` est asynchrone vers le service système : sous charge il apparaît quelques ms plus tard.
        val deadline = System.currentTimeMillis() + 5_000
        var posted = manager.activeNotifications.firstOrNull { it.notification.channelId == "rules" }
        while (posted == null && System.currentTimeMillis() < deadline) {
            Thread.sleep(50)
            posted = manager.activeNotifications.firstOrNull { it.notification.channelId == "rules" }
        }
        assertNotNull("aucune notification de règle n'a été postée", posted)
        val title = posted!!.notification.extras.getCharSequence(android.app.Notification.EXTRA_TITLE)
        assertTrue("le titre doit nommer la règle ($title)", title.toString().contains("Alpha"))
        val text = posted.notification.extras.getCharSequence(android.app.Notification.EXTRA_TEXT)
        assertTrue("le texte doit donner le nombre d'articles ($text)", text.toString().contains("1"))
    }

    @Test
    fun la_notification_de_synchro_de_fond_annonce_le_nombre_d_articles() {
        seedDefault()
        grantNotifications()
        com.pressia.data.SyncNotifier.post(ctx, 3)
        val manager = ctx.getSystemService(NotificationManager::class.java)
        val deadline = System.currentTimeMillis() + 5_000
        var posted = manager.activeNotifications.firstOrNull { it.notification.channelId == "sync" }
        while (posted == null && System.currentTimeMillis() < deadline) {
            Thread.sleep(50)
            posted = manager.activeNotifications.firstOrNull { it.notification.channelId == "sync" }
        }
        assertNotNull("aucune notification de synchro de fond n'a été postée", posted)
        val text = posted!!.notification.extras.getCharSequence(android.app.Notification.EXTRA_TEXT)
        assertTrue("le texte doit donner le nombre d'articles ($text)", text.toString().contains("3"))
    }

    @Test
    fun la_notification_ouvre_la_recherche_de_la_regle() {
        seedDefault()
        storeRule("Alpha")

        launch(ruleId = "r-notif")

        // La règle est rejouée puis la recherche s'ouvre, avec sa requête dans le champ.
        compose.waitUntil(15_000) {
            runCatching {
                val field = compose.onAllNodes(hasSetTextAction()).onFirst().fetchSemanticsNode()
                field.config.getOrNull(SemanticsProperties.EditableText)?.text == "Alpha"
            }.getOrDefault(false)
        }
        assertEquals(
            "Alpha",
            compose.onAllNodes(hasSetTextAction()).onFirst().fetchSemanticsNode()
                .config.getOrNull(SemanticsProperties.EditableText)?.text
        )
    }
}
