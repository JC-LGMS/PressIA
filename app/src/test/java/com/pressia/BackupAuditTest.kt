// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.data.ImportReport
import com.pressia.data.autoBackupSignature
import com.pressia.data.backupSectionsIn
import com.pressia.data.checkBackupFormat
import com.pressia.data.restorablePrefs
import com.pressia.data.toSubscriptionList
import com.pressia.data.validImportedPref
import com.pressia.data.local.CategoryEntity
import com.pressia.data.local.Prefs
import com.pressia.data.local.PressDao
import com.pressia.data.local.SubscriptionEntity
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Compléments d'audit sur la sauvegarde : compte rendu, filtrage des valeurs, format. */
class BackupAuditTest {

    @Test fun `compte rendu additionne les sections`() {
        assertEquals(0, ImportReport().total)
        assertEquals(
            10,
            ImportReport(prefs = 1, stats = 2, accounts = 3, read = 3, rules = 1).total
        )
    }

    @Test fun `valeurs de preferences inexploitables ecartees`() {
        val fichier = JSONObject()
            .put("view_mode", "card")
            .put("font_size", 18)
            .put("wifi_only", true)
            .put("objet", JSONObject().put("a", 1))
            .put("tableau", JSONArray().put(1))
            .put("nul", JSONObject.NULL)
            .put(Prefs.LAST_SYNC_AT.name, 123L)
            .put("token", "secret")
            // Journal et miroir de compte : propres à l'appareil / dérivés, jamais restaurés.
            .put(Prefs.SYNC_LOG.name, "ligne d'un autre téléphone")
            .put(Prefs.PROVIDER.name, "local")
        // Une sauvegarde abîmée ne doit ni lever ni appliquer un objet/tableau/nul, ni une clé
        // propre à l'appareil ; le secret n'entre qu'avec les jetons.
        assertEquals(
            setOf("view_mode", "font_size", "wifi_only"),
            restorablePrefs(fichier, hasTokens = false).keys
        )
        val avec = restorablePrefs(fichier, hasTokens = true)
        assertTrue("token" in avec)
        assertFalse(Prefs.LAST_SYNC_AT.name in avec)
        assertFalse(Prefs.SYNC_LOG.name in avec)
        assertFalse(Prefs.PROVIDER.name in avec)
    }

    @Test fun `valeurs numeriques hors bornes ecartees`() {
        val fichier = JSONObject()
            .put("max_items", 0)
            .put("history_months", 99)
            .put("font_size", -4)
            .put("light_delay", 0)
            .put("view_mode", "card")
        val out = restorablePrefs(fichier, hasTokens = false)
        // Un `max_items = 0` importé ferait purger tous les articles sauf un par flux.
        assertFalse("max_items" in out)
        assertFalse("history_months" in out)
        assertFalse("font_size" in out)
        assertFalse("light_delay" in out)
        assertTrue("view_mode" in out)
        assertTrue(validImportedPref("max_items", 1000))
        assertFalse(validImportedPref("max_items", 0))
        assertFalse(validImportedPref("max_items", 100_000))
        assertFalse(validImportedPref("history_months", -1))
        assertTrue(validImportedPref("history_months", 0))
        assertFalse(validImportedPref("max_items", "1000"))
    }

    @Test fun `un fichier sans jetons ne livre pas les comptes`() {
        val prefs = JSONObject().put(
            "accounts",
            """[{"id":"feedly#abcd","provider":"feedly","token":"secret"}]"""
        )
        assertTrue(
            "sans le drapeau tokens, le registre du fichier est ignoré",
            com.pressia.data.backupFileAccounts(prefs, hasTokens = false).isEmpty()
        )
        val avec = com.pressia.data.backupFileAccounts(prefs, hasTokens = true)
        assertEquals(listOf("feedly#abcd"), avec.map { it.id })
        assertEquals("secret", avec.single().token)
    }

    @Test fun `format entier flottant accepte et texte refuse`() {
        // org.json rend 1.0 en Double : c'est le même format, il passe.
        checkBackupFormat(JSONObject().put("backupVersion", 1.0).put("app", "PressIA"))
        // Fichier d'avant le versionnage (l'application y écrivait déjà).
        checkBackupFormat(JSONObject().put("app", "PressIA"))
        // « 1 » en texte ne vient pas d'un export de PressIA.
        val e = assertThrows(IllegalArgumentException::class.java) {
            checkBackupFormat(JSONObject().put("backupVersion", "1").put("app", "PressIA"))
        }
        assertTrue(e.message!!.contains("illisible"))
        // Un JSON étranger est refusé au lieu d'être appliqué « à zéro ».
        val autre = assertThrows(IllegalArgumentException::class.java) {
            checkBackupFormat(JSONObject().put("backupVersion", 1).put("app", "Autre"))
        }
        assertTrue(autre.message!!.contains("pas une sauvegarde PressIA"))
        assertThrows(IllegalArgumentException::class.java) {
            checkBackupFormat(JSONObject().put("backupVersion", 1))
        }
    }

    @Test fun `sections proposees a l'import sont celles du fichier`() {
        val root = JSONObject()
            .put("app", "PressIA")
            .put("backupVersion", 1)
            .put("prefs", JSONObject().put("view_mode", "card"))
            .put("read", JSONArray())
            .put("rules", JSONArray())
        assertEquals(listOf("prefs", "read", "rules"), backupSectionsIn(root))
        // Sauvegarde d'avant la section dédiée : les règles sont restées dans les options.
        val ancien = JSONObject()
            .put("prefs", JSONObject().put(Prefs.RULES.name, "[]"))
        assertEquals(listOf("prefs", "rules"), backupSectionsIn(ancien))
        // Une section seulement **annoncée** (champ `sections`) mais absente du corps n'est pas
        // proposée : cocher une section vide ne restaure rien.
        val annonceur = JSONObject().put("sections", JSONArray().put("stats"))
        assertTrue(backupSectionsIn(annonceur).isEmpty())
    }

    /**
     * L'empreinte de la copie automatique doit changer sur ce qu'elle emporte : un favori, une
     * lecture locale, un dossier. Elle est comparée **avant** l'export, sans quoi chaque passage
     * en arrière-plan re-sérialisait toute la bibliothèque.
     */
    @Test fun `empreinte de la copie automatique suit les donnees`() {
        val subs = listOf(SubscriptionEntity("f1", "Flux", categoryId = "c1", provider = "local"))
        val cats = listOf(CategoryEntity("c1", "Tech"))
        val base = autoBackupSignature(
            provider = "local", rules = "",
            starred = PressDao.BackupSignature(1, 10, 0),
            reads = PressDao.BackupSignature(2, 20, 5_000),
            subscriptions = subs, categories = cats
        )
        assertEquals(
            "deux empreintes identiques pour le même état",
            base,
            autoBackupSignature(
                "local", "", PressDao.BackupSignature(1, 10, 0),
                PressDao.BackupSignature(2, 20, 5_000), subs, cats
            )
        )
        // Un favori de plus.
        assertTrue(
            base != autoBackupSignature(
                "local", "", PressDao.BackupSignature(2, 10, 0),
                PressDao.BackupSignature(2, 20, 5_000), subs, cats
            )
        )
        // Une lecture locale de plus.
        assertTrue(
            base != autoBackupSignature(
                "local", "", PressDao.BackupSignature(1, 10, 0),
                PressDao.BackupSignature(3, 20, 5_000), subs, cats
            )
        )
        // Un flux déplacé de dossier (même nombre, même longueur d'identifiants).
        assertTrue(
            base != autoBackupSignature(
                "local", "", PressDao.BackupSignature(1, 10, 0),
                PressDao.BackupSignature(2, 20, 5_000),
                listOf(subs[0].copy(categoryId = null)), cats
            )
        )
        // Une règle ajoutée.
        assertTrue(
            base != autoBackupSignature(
                "local", "[{\"i\":\"r1\"}]", PressDao.BackupSignature(1, 10, 0),
                PressDao.BackupSignature(2, 20, 5_000), subs, cats
            )
        )
    }

    @Test fun `empreinte copie ignore le lastRunAt des regles`() {
        val subs = listOf(SubscriptionEntity("f1", "Flux", categoryId = "c1", provider = "local"))
        val cats = listOf(CategoryEntity("c1", "Tech"))
        fun sig(rules: String) = autoBackupSignature(
            "local", rules, PressDao.BackupSignature(1, 10, 0),
            PressDao.BackupSignature(2, 20, 5_000), subs, cats
        )
        val first = """[{"i":"r1","n":"A","q":"x","l":100}]"""
        val second = """[{"i":"r1","n":"A","q":"x","l":999}]"""
        val changed = """[{"i":"r1","n":"A","q":"y","l":100}]"""
        assertEquals("le repère de passage des règles ne change pas la copie", sig(first), sig(second))
        assertTrue("une règle modifiée change bien l'empreinte", sig(first) != sig(changed))
    }

    @Test fun `followers relus et remappes a l import`() {
        val arr = JSONArray().put(
            JSONObject()
                .put("id", "feed/https://ex.fr/rss")
                .put("title", "T")
                .put("provider", "feedly#vieux")
                .put("followers", "feedly#vieux\ninoreader#b")
        )
        val subs = arr.toSubscriptionList()
        assertEquals("feedly#vieux\ninoreader#b", subs.single().followers)
        val kept = com.pressia.data.importedSubscriptions(
            subs,
            knownAccounts = setOf("feedly#nouveau", "inoreader#b"),
            remap = mapOf("feedly#vieux" to "feedly#nouveau")
        )
        assertEquals("feedly#nouveau\ninoreader#b", kept.single().followers)
    }
}
