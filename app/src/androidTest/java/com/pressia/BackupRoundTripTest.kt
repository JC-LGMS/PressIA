// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.data.PressRepository
import com.pressia.data.Rule
import com.pressia.data.Sections
import com.pressia.data.TokenVault
import com.pressia.data.autoBackupFile
import com.pressia.data.autoBackupHashFile
import com.pressia.data.autoBackupMarkFile
import com.pressia.data.buildDatabase
import com.pressia.data.exportJson
import com.pressia.data.importJson
import com.pressia.data.parseRestoredRead
import com.pressia.data.parseRestoredStarred
import com.pressia.data.restoreAutoBackupIfEmpty
import com.pressia.data.writeAutoBackup
import com.pressia.data.local.ArticleEntity
import com.pressia.data.local.Prefs
import com.pressia.data.local.ReadingEventEntity
import com.pressia.data.local.SubscriptionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Sauvegarde : aller-retour complet par le dépôt (export → base vidée → import), files
 * d'attente des favoris/lus, copie automatique, OPML, statistiques et garde des jetons.
 *
 * Ces tests n'ouvrent pas l'activité : ils manipulent le vrai Room/DataStore par un dépôt
 * propre au test (même fichier que l'application), comme [BackupRulesTest].
 */
class BackupRoundTripTest : AppTest() {

    private fun repoAndDb(): Pair<PressRepository, com.pressia.data.local.PressDatabase> {
        val db = buildDatabase(ctx)
        return PressRepository(ctx, db, Prefs(ctx)) to db
    }

    @Test
    fun export_puis_import_restaure_abonnements_dossiers_reglages_et_regles() = runBlocking {
        // Données : deux flux (dont un dans « Tech »), un favori (a6) et un lu local (a5).
        seedDefault()
        val (repo, db) = repoAndDb()
        try {
            repo.prefs.set(Prefs.VIEW_MODE, "card")
            repo.saveRule(Rule(id = "r1", name = "Ma règle", query = "alpha", markRead = true))

            val json = repo.exportJson(Sections.ALL, pretty = false)
            // Restauration sur une installation vide : base et réglages remis à leurs défauts.
            repo.db.clearAllTables()
            repo.prefs.set(Prefs.VIEW_MODE, "list")
            repo.prefs.set(Prefs.RULES, "")
            repo.prefs.set(Prefs.RESTORED_STARRED, "")
            repo.prefs.set(Prefs.RESTORED_READ, "")

            val report = repo.importJson(json, Sections.ALL)

            // Abonnements et dossier local.
            val subs = repo.subscriptions()
            assertEquals(setOf("f1", "f2"), subs.map { it.id }.toSet())
            assertEquals("c1", subs.first { it.id == "f1" }.categoryId)
            assertEquals(listOf("c1"), repo.categories().map { it.id })
            // Réglages et règles.
            assertEquals("card", repo.prefs.data.first()[Prefs.VIEW_MODE])
            assertEquals(listOf("Ma règle"), repo.rulesFlow.first().map { it.name })
            // Compte rendu : 1 dossier + 2 flux, 1 règle, et 2 états (1 étoile + 1 lu).
            assertEquals(3, report.accounts)
            assertEquals(1, report.rules)
            assertEquals(2, report.read)
            // Les articles ne sont pas dans la sauvegarde : favori et lu attendent la synchro.
            assertEquals(
                listOf("a6"),
                parseRestoredStarred(repo.prefs.data.first()[Prefs.RESTORED_STARRED])
            )
            assertEquals(
                listOf("a5"),
                parseRestoredRead(repo.prefs.data.first()[Prefs.RESTORED_READ]).map { it.id }
            )
        } finally {
            // Les files d'attente ne doivent pas survivre au test (le test suivant amorce sa
            // propre base et son propre lancement).
            repo.prefs.set(Prefs.RESTORED_STARRED, "")
            repo.prefs.set(Prefs.RESTORED_READ, "")
            db.close()
        }
    }

    @Test
    fun favoris_et_lus_en_attente_sont_rejoues_quand_les_articles_arrivent() = runBlocking {
        val feed = "https://flux.invalid/rss"
        val (repo, db) = repoAndDb()
        try {
            repo.prefs.set(Prefs.RESTORED_STARRED, "")
            repo.prefs.set(Prefs.RESTORED_READ, "")
            val dao = repo.db.dao()
            dao.upsertSubscriptions(listOf(SubscriptionEntity(feed, "Flux", url = feed, siteUrl = feed)))
            val favorite = ArticleEntity(
                "a1", feed, "Favori", url = "https://ex.invalid/a1", unread = true, starred = true,
                feedTitle = "Flux"
            )
            val read = ArticleEntity(
                "a2", feed, "Lu", url = "https://ex.invalid/a2", unread = false, feedTitle = "Flux"
            )
            dao.upsertArticles(listOf(favorite, read))

            val json = repo.exportJson(listOf(Sections.READ), pretty = false)
            // Les articles ne sont pas revenus : seuls les états sont restaurés.
            repo.db.clearAllTables()
            repo.importJson(json, listOf(Sections.READ))
            assertEquals(
                listOf("a1"),
                parseRestoredStarred(repo.prefs.data.first()[Prefs.RESTORED_STARRED])
            )
            assertEquals(
                listOf("a2"),
                parseRestoredRead(repo.prefs.data.first()[Prefs.RESTORED_READ]).map { it.id }
            )

            // La synchro ramène les articles (mêmes identifiants) : le rejeu de fin de passe
            // applique les deux états, puis vide les files. Le flux n'est pas joignable, ce qui
            // n'empêche pas la fin de passe de tourner.
            dao.upsertSubscriptions(listOf(SubscriptionEntity(feed, "Flux", url = feed, siteUrl = feed)))
            dao.upsertArticles(listOf(favorite.copy(starred = false), read.copy(unread = true)))
            repo.syncDown(withThumbs = false)

            assertTrue(repo.article("a1")!!.starred)
            assertFalse(repo.article("a2")!!.unread)
            assertEquals("", repo.prefs.data.first()[Prefs.RESTORED_STARRED])
            assertEquals("", repo.prefs.data.first()[Prefs.RESTORED_READ])
        } finally {
            db.close()
        }
    }

    @Test
    fun copie_automatique_restaure_les_flux_locaux_et_les_favoris() = runBlocking {
        val feed = "https://flux.invalid/rss"
        val (repo, db) = repoAndDb()
        val backup = repo.autoBackupFile()
        val marker = repo.autoBackupMarkFile()
        val hash = repo.autoBackupHashFile()
        try {
            backup.delete(); marker.delete(); hash.delete()
            repo.prefs.set(Prefs.RESTORED_STARRED, "")
            repo.prefs.set(Prefs.RESTORED_READ, "")
            val dao = repo.db.dao()
            dao.upsertSubscriptions(listOf(SubscriptionEntity(feed, "Flux local", url = feed, siteUrl = feed)))
            dao.upsertArticles(
                listOf(
                    ArticleEntity(
                        "a1", feed, "Favori lu", url = "https://ex.invalid/a1",
                        unread = false, starred = true, feedTitle = "Flux local"
                    )
                )
            )
            repo.writeAutoBackup()
            assertTrue(backup.exists())
            assertTrue(marker.exists())

            // Restauration Google : la base n'est pas revenue, la copie si, le marqueur non.
            repo.db.clearAllTables()
            marker.delete()
            repo.prefs.set(Prefs.LAST_SYNC_AT, System.currentTimeMillis())

            assertTrue(repo.restoreAutoBackupIfEmpty())
            assertEquals(listOf(feed), repo.subscriptions().map { it.id })
            // La fraîcheur de synchro venue de l'autre appareil est remise à zéro.
            assertEquals(0L, repo.prefs.data.first()[Prefs.LAST_SYNC_AT])
            // Le marqueur est posé par la restauration : une bibliothèque vidée ensuite reste
            // vide au lancement suivant, au lieu de faire revenir l'ancienne copie.
            assertTrue(marker.exists())
            assertEquals(
                listOf("a1"),
                parseRestoredStarred(repo.prefs.data.first()[Prefs.RESTORED_STARRED])
            )
            assertEquals(
                listOf("a1"),
                parseRestoredRead(repo.prefs.data.first()[Prefs.RESTORED_READ]).map { it.id }
            )
            // Un second appel ne réimporte rien (la bibliothèque n'est plus vide, et le marqueur
            // est désormais posé).
            assertFalse(repo.restoreAutoBackupIfEmpty())
        } finally {
            backup.delete(); marker.delete(); hash.delete()
            db.close()
        }
    }

    @Test
    fun import_opml_cree_les_flux_locaux_les_dossiers_et_ignore_les_doublons() = runBlocking {
        val (repo, db) = repoAndDb()
        try {
            repo.db.dao().upsertSubscriptions(
                listOf(
                    SubscriptionEntity(
                        id = "feed/https://deja.invalid/rss", title = "Déjà",
                        provider = "feedly#abcd"
                    )
                )
            )
            val opml = """<?xml version="1.0" encoding="UTF-8"?>
<opml version="2.0"><body>
  <outline text="Tech">
    <outline type="rss" text="A" xmlUrl="https://a.invalid/rss"/>
    <outline type="rss" text="B" xmlUrl="https://b.invalid/rss"/>
  </outline>
  <outline type="rss" text="Déjà abonné" xmlUrl="https://deja.invalid/rss"/>
  <outline type="rss" text="Faux" xmlUrl="ftp://nope.invalid/rss"/>
</body></opml>"""

            val report = repo.importOpml(opml)
            assertEquals(2, report.added)
            assertEquals(1, report.existing)
            assertEquals(1, report.invalid)
            assertEquals(1, report.folders)

            val subs = repo.subscriptions()
            val added = subs.filter { it.id == "https://a.invalid/rss" || it.id == "https://b.invalid/rss" }
            assertEquals(2, added.size)
            assertNotNull("le dossier « Tech » doit être créé", added.first().categoryId)
            assertTrue(subs.none { it.id.startsWith("ftp://") })
            assertTrue(repo.categories().any { it.label == "Tech" })

            // Seuls les flux locaux sortent en OPML (celui du compte reste chez le compte).
            val exported = repo.exportOpml()
            assertTrue(exported.contains("https://a.invalid/rss"))
            assertFalse(exported.contains("deja.invalid"))
            assertTrue(exported.contains("Tech"))
        } finally {
            db.close()
        }
    }

    @Test
    fun statistiques_importees_sans_doublon_et_remplacees_sur_demande() = runBlocking {
        val (repo, db) = repoAndDb()
        try {
            val dao = repo.db.dao()
            dao.logReading(
                ReadingEventEntity(articleId = "a1", feedId = "f1", openedAt = 1_000L, durationSec = 30, completed = true)
            )
            val json = repo.exportJson(listOf(Sections.STATS), pretty = false)

            // Réimport dans la même base : l'évènement déjà présent n'est pas dupliqué.
            val merge = repo.importJson(json, listOf(Sections.STATS))
            assertEquals(0, merge.stats)
            assertEquals(1, dao.readsBetween(0L, Long.MAX_VALUE))

            // Une lecture récente, puis un import qui remplace : seule celle du fichier reste.
            dao.logReading(
                ReadingEventEntity(articleId = "a2", feedId = "f1", openedAt = 2_000L, durationSec = 5, completed = false)
            )
            assertEquals(2, dao.readsBetween(0L, Long.MAX_VALUE))
            val replace = repo.importJson(json, listOf(Sections.STATS), replaceStats = true)
            assertEquals(1, replace.stats)
            assertEquals(1, dao.readsBetween(0L, Long.MAX_VALUE))
        } finally {
            db.close()
        }
    }

    @Test
    fun les_jetons_ne_sortent_que_si_on_les_demande() = runBlocking {
        val (repo, db) = repoAndDb()
        val prefs = repo.prefs
        try {
            prefs.set(
                Prefs.ACCOUNTS,
                TokenVault.seal("""[{"id":"feedly#abcd","provider":"feedly","token":"secret"}]""")
            )
            prefs.set(Prefs.TOKEN, TokenVault.seal("secret"))
            prefs.set(Prefs.PROVIDER, "feedly")

            val sans = JSONObject(repo.exportJson(listOf(Sections.PREFS, Sections.ACCOUNTS), pretty = false))
            assertFalse(sans.has("tokens"))
            val prefsSans = sans.getJSONObject(Sections.PREFS)
            assertFalse("le registre des comptes est un secret", prefsSans.has("accounts"))
            assertFalse("le jeton est un secret", prefsSans.has("token"))
            assertFalse(sans.getJSONObject(Sections.ACCOUNTS).has("token"))

            val avec = JSONObject(
                repo.exportJson(listOf(Sections.PREFS, Sections.ACCOUNTS), includeTokens = true, pretty = false)
            )
            assertTrue(avec.optBoolean("tokens"))
            assertTrue(avec.getJSONObject(Sections.PREFS).has("accounts"))
            assertTrue(avec.getJSONObject(Sections.PREFS).has("token"))
            assertTrue(avec.getJSONObject(Sections.ACCOUNTS).has("token"))
            // Les valeurs chiffrées au repos sont déchiffrées dans le fichier, sinon un autre
            // appareil (et l'import ci-dessous) ne peut pas les relire.
            val exportedAccounts = avec.getJSONObject(Sections.PREFS).getString("accounts")
            assertFalse(exportedAccounts.startsWith("v1:"))
            assertTrue(exportedAccounts.contains("secret"))
            assertFalse(avec.getJSONObject(Sections.PREFS).getString("token").startsWith("v1:"))

            // Aller-retour : reconstruire le registre depuis ce fichier, comme sur un autre appareil.
            prefs.set(Prefs.ACCOUNTS, "")
            prefs.set(Prefs.TOKEN, "")
            prefs.set(Prefs.PROVIDER, "local")
            repo.importJson(avec.toString(), listOf(Sections.PREFS))
            val restored = repo.accountService.all().single()
            assertEquals("feedly#abcd", restored.id)
            assertEquals("secret", restored.token)
        } finally {
            prefs.set(Prefs.ACCOUNTS, "")
            prefs.set(Prefs.TOKEN, "")
            prefs.set(Prefs.PROVIDER, "local")
            db.close()
        }
    }

    @Test
    fun une_statistique_sans_article_est_ecartee() = runBlocking {
        val (repo, db) = repoAndDb()
        try {
            val json = JSONObject()
                .put("app", "PressIA")
                .put("backupVersion", 1)
                .put(
                    "stats",
                    JSONObject()
                        .put(
                            "reading",
                            JSONArray()
                                .put(JSONObject().put("articleId", " ").put("feedId", "f").put("openedAt", 5L))
                                .put(JSONObject().put("articleId", "a1").put("feedId", "f").put("openedAt", 6L))
                        )
                        .put(
                            "extract",
                            JSONArray()
                                .put(JSONObject().put("articleId", "").put("feedId", "f").put("createdAt", 7L))
                        )
                )
            val report = repo.importJson(json.toString(), listOf(Sections.STATS))
            // La ligne sans article n'est ni écrite ni comptée : une lecture fantôme faussait les
            // statistiques d'un fichier abîmé.
            assertEquals(1, report.stats)
            assertEquals(1, repo.db.dao().readsBetween(0L, Long.MAX_VALUE))
        } finally {
            db.close()
        }
    }

    @Test
    fun compte_rendu_des_lus_suit_ce_qui_est_applique() = runBlocking {
        val (repo, db) = repoAndDb()
        try {
            val dao = repo.db.dao()
            dao.upsertSubscriptions(
                listOf(
                    SubscriptionEntity("local", "Local", url = "https://local.invalid/rss"),
                    SubscriptionEntity("feed/1", "Cloud", provider = "feedly#abcd")
                )
            )
            dao.upsertArticles(
                listOf(
                    ArticleEntity("a1", "feed/1", "Cloud", url = "https://ex.invalid/a1", unread = true, feedTitle = "Cloud"),
                    ArticleEntity("a2", "local", "Local", url = "https://ex.invalid/a2", unread = true, feedTitle = "Local")
                )
            )
            val json = JSONObject()
                .put("app", "PressIA")
                .put("backupVersion", 1)
                .put(
                    "read",
                    JSONArray()
                        .put(JSONObject().put("id", "a1").put("unread", false).put("feedId", "feed/1"))
                        .put(JSONObject().put("id", "a2").put("unread", false).put("feedId", "local"))
                )
            val report = repo.importJson(json.toString(), listOf(Sections.READ))
            // Le lu d'un flux local s'applique tout de suite et compte ; celui d'un flux de
            // compte est ignoré par choix (le service fait foi) et ne s'annonce pas restauré.
            assertEquals(1, report.read)
            assertTrue("le lu cloud ne se marque pas localement", repo.article("a1")!!.unread)
            assertFalse(repo.article("a2")!!.unread)
            assertEquals("", repo.prefs.data.first()[Prefs.RESTORED_READ])
        } finally {
            db.close()
        }
    }

    @Test
    fun les_cles_propres_a_l_appareil_ne_reviennent_pas_et_un_format_inconnu_est_refuse() = runBlocking {
        val (repo, db) = repoAndDb()
        try {
            val prefs = repo.prefs
            prefs.set(Prefs.VIEW_MODE, "list")
            prefs.set(Prefs.LAST_SYNC_AT, 123L)
            prefs.set(Prefs.EXPIRED_ACCOUNTS, "inoreader#zz")
            val fichier = JSONObject()
                .put("app", "PressIA")
                .put("backupVersion", 1)
                .put(
                    "prefs",
                    JSONObject()
                        .put("view_mode", "card")
                        .put(Prefs.LAST_SYNC_AT.name, 1L)
                        .put(Prefs.EXPIRED_ACCOUNTS.name, "feedly#abcd")
                        .put(Prefs.SYNC_LOG.name, "journal d'un autre appareil")
                        .put(Prefs.PROVIDER.name, "local")
                        .put("cle_inconnue", "x")
                )
            repo.prefs.set(Prefs.SYNC_LOG, "échec local à lire")
            repo.prefs.set(Prefs.PROVIDER, "inoreader")
            repo.importJson(fichier.toString(), listOf(Sections.PREFS))
            assertEquals("card", prefs.data.first()[Prefs.VIEW_MODE])
            assertEquals("la date de synchro est propre à l'appareil", 123L, prefs.data.first()[Prefs.LAST_SYNC_AT])
            assertEquals(
                "une session expirée ne voyage pas",
                "inoreader#zz",
                prefs.data.first()[Prefs.EXPIRED_ACCOUNTS]
            )
            // Un import ne vide pas le journal local, et n'écrit pas le miroir de compte.
            assertEquals("échec local à lire", prefs.data.first()[Prefs.SYNC_LOG])
            assertEquals("inoreader", prefs.data.first()[Prefs.PROVIDER])

            // Un format plus récent est refusé avant toute écriture.
            val futur = JSONObject().put("backupVersion", 99).put(
                "prefs", JSONObject().put("view_mode", "magazine")
            )
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking { repo.importJson(futur.toString(), Sections.ALL) }
            }
            assertEquals("card", prefs.data.first()[Prefs.VIEW_MODE])
        } finally {
            db.close()
        }
    }
}
