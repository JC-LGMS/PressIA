// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.data.AccountStore
import com.pressia.data.TokenVault
import com.pressia.data.CloudAccount
import com.pressia.data.PressRepository
import com.pressia.data.buildDatabase
import com.pressia.data.local.ArticleEntity
import com.pressia.data.local.CategoryEntity
import com.pressia.data.local.Prefs
import com.pressia.data.local.SubscriptionEntity
import com.pressia.data.remote.FeedProvider
import com.pressia.data.remote.StreamPage
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Annulation d'un marquage de masse : le repère `readAt` rendu par `markAllRead` doit retrouver
 * **exactement** les articles passés en lus, sans garder leur liste en mémoire, et sans réécrire
 * la date de lecture des articles déjà lus (statistiques « passés en lu sans ouvrir »).
 */
class BulkUndoTest : AppTest() {

    private val feed = "feed/https://bulk.invalid/rss"

    /** Feedly minimal : accepte le marquage de masse sans réseau. */
    private class FakeFeedly : FeedProvider {
        val bulkFeeds = mutableListOf<List<String>>()
        override val id = "feedly"
        override val bulkMarkAllRead = true
        override suspend fun categories(token: String?): List<CategoryEntity> = emptyList()
        override suspend fun subscriptions(token: String?): List<SubscriptionEntity> = emptyList()
        override suspend fun stream(
            token: String?, feedId: String?, categoryId: String?, max: Int,
            continuation: String?, newerThanMs: Long?
        ): StreamPage = StreamPage(emptyList())
        override suspend fun markRead(token: String?, articleIds: List<String>) {}
        override suspend fun markUnread(token: String?, articleIds: List<String>) {}
        override suspend fun markAllRead(token: String?, feedIds: List<String>) {
            bulkFeeds += feedIds
        }
    }

    private suspend fun prepare(provider: String, favorite: Boolean): Pair<List<String>, Long> {
        val prefs = Prefs(ctx)
        prefs.set(Prefs.MAX_ITEMS, 5000)
        val db = buildDatabase(ctx)
        val oldReadAt = 1_000L
        val unread = listOf("u1", "u2", "u3")
        try {
            val dao = db.dao()
            dao.upsertSubscriptions(
                listOf(SubscriptionEntity(id = feed, title = "Bulk", url = "https://bulk.invalid/rss", provider = provider))
            )
            val now = System.currentTimeMillis()
            val articles = unread.mapIndexed { i, id ->
                ArticleEntity(
                    id = id, feedId = feed, title = "Non lu $i", url = "https://bulk.invalid/$id",
                    published = now - i * 1_000, unread = true
                )
            } + ArticleEntity(
                id = "r1", feedId = feed, title = "Déjà lu", url = "https://bulk.invalid/r1",
                published = now - 10_000, unread = false, readAt = oldReadAt
            ) + if (favorite) listOf(
                ArticleEntity(
                    id = "s1", feedId = feed, title = "Favori", url = "https://bulk.invalid/s1",
                    published = now - 20_000, unread = true, starred = true
                )
            ) else emptyList()
            dao.upsertArticles(articles)
        } finally {
            db.close()
        }
        return unread to oldReadAt
    }

    @Test
    fun annulation_par_repere_retrouve_exactement_les_articles_marques() = runBlocking {
        withTimeout(180_000) {
            val prefs = Prefs(ctx)
            val (unread, oldReadAt) = prepare(provider = "local", favorite = true)
            val db = buildDatabase(ctx)
            try {
                val repo = PressRepository(ctx, db, prefs)
                val dao = db.dao()
                val at = repo.markAllRead(listOf(feed))
                assertNotNull("le repère d'annulation est rendu", at)

                // Le favori et l'article déjà lu ne font pas partie du marquage.
                assertTrue("le favori reste non lu", dao.article("s1")?.unread == true)
                assertEquals(
                    "l'article déjà lu garde sa date d'origine",
                    oldReadAt,
                    dao.article("r1")?.readAt
                )
                val ids = repo.idsMarkedRead(at!!, listOf(feed)).toSet()
                assertEquals("seuls les non-lus marqués sont retrouvés", unread.toSet(), ids)

                repo.markArticlesUnread(ids.toList())
                unread.forEach { id ->
                    assertTrue("$id redevient non lu", dao.article(id)?.unread == true)
                }
                assertFalse("l'article déjà lu reste lu", dao.article("r1")?.unread == true)
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun marquage_de_masse_pousse_ne_touche_que_les_non_lus() = runBlocking {
        withTimeout(180_000) {
            val prefs = Prefs(ctx)
            val (unread, oldReadAt) = prepare(provider = "feedly#aa", favorite = false)
            prefs.set(
                Prefs.ACCOUNTS,
                TokenVault.seal(
                    AccountStore.encode(listOf(CloudAccount("feedly#aa", "feedly", "t1", "Compte", "u1")))
                )
            )
            val db = buildDatabase(ctx)
            try {
                val repo = PressRepository(ctx, db, prefs, feedly = FakeFeedly())
                val dao = db.dao()
                val at = repo.markAllRead(listOf(feed))
                assertNotNull("le repère d'annulation est rendu", at)
                assertEquals(
                    "la date de l'article déjà lu n'est pas réécrite",
                    oldReadAt,
                    dao.article("r1")?.readAt
                )
                assertEquals(
                    "le repère retrouve les non-lus marqués",
                    unread.toSet(),
                    repo.idsMarkedRead(at!!, listOf(feed)).toSet()
                )
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun marquage_de_masse_sans_non_lu_ne_pousse_rien() = runBlocking {
        withTimeout(180_000) {
            val prefs = Prefs(ctx)
            prepare(provider = "feedly#aa", favorite = false)
            prefs.set(
                Prefs.ACCOUNTS,
                TokenVault.seal(
                    AccountStore.encode(listOf(CloudAccount("feedly#aa", "feedly", "t1", "Compte", "u1")))
                )
            )
            val db = buildDatabase(ctx)
            try {
                val dao = db.dao()
                dao.markIdsRead(listOf("u1", "u2", "u3"), 1_000L)
                val repo = PressRepository(ctx, db, prefs, feedly = FakeFeedly())
                assertEquals(null, repo.markAllRead(listOf(feed)))
                assertEquals("aucune ligne de file ne part", 0, dao.hasQueuedActions())
            } finally {
                db.close()
            }
        }
    }

    /** Un dossier mixte local + cloud garde le marquage de masse pour le compte, sans lignes locales. */
    @Test
    fun marquage_de_masse_de_dossier_mixte_local_et_cloud() = runBlocking {
        withTimeout(180_000) {
            val prefs = Prefs(ctx)
            val localFeed = "feed/https://local.invalid/rss"
            prefs.set(
                Prefs.ACCOUNTS,
                TokenVault.seal(
                    AccountStore.encode(listOf(CloudAccount("feedly#aa", "feedly", "t1", "Compte", "u1")))
                )
            )
            val db = buildDatabase(ctx)
            try {
                val dao = db.dao()
                dao.upsertSubscriptions(
                    listOf(
                        SubscriptionEntity(id = feed, title = "Cloud", url = "https://bulk.invalid/rss", provider = "feedly#aa"),
                        SubscriptionEntity(id = localFeed, title = "Local", url = "https://local.invalid/rss", provider = "local")
                    )
                )
                val now = System.currentTimeMillis()
                dao.upsertArticles(
                    listOf(
                        ArticleEntity(id = "c1", feedId = feed, title = "Cloud non lu", url = "https://bulk.invalid/c1", published = now),
                        ArticleEntity(id = "l1", feedId = localFeed, title = "Local non lu", url = "https://local.invalid/l1", published = now)
                    )
                )
                val fake = FakeFeedly()
                val repo = PressRepository(ctx, db, prefs, feedly = fake)
                val at = repo.markAllRead(listOf(feed, localFeed))
                assertNotNull(at)
                assertFalse("l'article cloud est lu", dao.article("c1")?.unread == true)
                assertFalse("l'article local est lu", dao.article("l1")?.unread == true)
                val queued = dao.pendingSyncExcept(emptyList(), 1)
                val pushed = fake.bulkFeeds.singleOrNull()
                if (pushed != null) {
                    // Émulateur en ligne : la poussée immédiate a vidé la file, pour le seul flux cloud.
                    assertEquals(listOf(feed), pushed)
                    assertTrue("la file est vide après la poussée", queued.isEmpty())
                } else {
                    assertEquals("une seule ligne de file, pour le flux cloud", 1, queued.size)
                    assertEquals("markAllRead", queued.single().kind)
                    assertEquals(feed, queued.single().feedId)
                }
            } finally {
                db.close()
            }
        }
    }
}
