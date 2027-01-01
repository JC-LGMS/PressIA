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
import com.pressia.data.local.SyncActionEntity
import com.pressia.data.remote.FeedProvider
import com.pressia.data.remote.IdSet
import com.pressia.data.remote.StreamPage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Chemins destructeurs du dépôt, sans interface : suppression d'un compte qui partage un flux, et
 * replongée du tableau « Read later » avec une étoile encore en file.
 *
 * Aucun réseau : les fournisseurs sont des faux (même motif que `SyncConcurrencyTest`). La base
 * et préférences sont celles de l'application, remises à zéro par `AppTest.resetApp`.
 */
class AccountLifecycleTest : AppTest() {

    private val feedId = "feed/https://shared.invalid/rss"
    private val feedAccount = CloudAccount("feedly#aa", "feedly", "t1", "Compte A", "u1")
    private val otherAccount = CloudAccount("inoreader#bb", "inoreader", "t2", "Compte B", "u2")

    /** Feedly : ne répond que pour le tableau « Read later » du test. */
    private class FakeFeedly(
        private val ids: Set<String> = emptySet(),
        private val items: List<ArticleEntity> = emptyList()
    ) : FeedProvider {
        override val id = "feedly"
        override suspend fun categories(token: String?): List<CategoryEntity> = emptyList()
        override suspend fun subscriptions(token: String?): List<SubscriptionEntity> = emptyList()
        override suspend fun stream(
            token: String?, feedId: String?, categoryId: String?, max: Int,
            continuation: String?, newerThanMs: Long?
        ): StreamPage = StreamPage(emptyList())
        override suspend fun markRead(token: String?, articleIds: List<String>) {}
        override suspend fun markUnread(token: String?, articleIds: List<String>) {}
        override suspend fun markAllRead(token: String?, feedIds: List<String>) {}
        override suspend fun readLaterIds(token: String?, max: Int): IdSet = IdSet(ids, complete = true)
        override suspend fun readLater(token: String?, max: Int): List<ArticleEntity> = items
    }

    /** Inoreader : dit s'il suit encore le flux partagé. */
    private class FakeInoreader(private val followed: Boolean) : com.pressia.data.remote.InoreaderProvider() {
        override val id = "inoreader"
        override suspend fun subscriptions(token: String?): List<SubscriptionEntity> =
            if (followed) listOf(
                SubscriptionEntity(
                    id = "feed/https://shared.invalid/rss",
                    title = "Partagé",
                    provider = "inoreader"
                )
            ) else emptyList()
    }

    /** Feedly qui note les appels de lecture / retrait reçus par jeton (un par compte). */
    private class RecordingFeedly : FeedProvider {
        override val id = "feedly"
        val reads = java.util.concurrent.CopyOnWriteArrayList<Pair<String?, List<String>>>()
        val unsaves = java.util.concurrent.CopyOnWriteArrayList<Pair<String?, List<String>>>()
        override suspend fun categories(token: String?): List<CategoryEntity> = emptyList()
        override suspend fun subscriptions(token: String?): List<SubscriptionEntity> = emptyList()
        override suspend fun stream(
            token: String?, feedId: String?, categoryId: String?, max: Int,
            continuation: String?, newerThanMs: Long?
        ): StreamPage = StreamPage(emptyList())
        override suspend fun markRead(token: String?, articleIds: List<String>) {
            reads += token to articleIds
        }
        override suspend fun markUnread(token: String?, articleIds: List<String>) {}
        override suspend fun markAllRead(token: String?, feedIds: List<String>) {}
        override suspend fun markSaved(token: String?, articleIds: List<String>) {}
        override suspend fun markUnsaved(token: String?, articleIds: List<String>) {
            unsaves += token to articleIds
        }
        override suspend fun removeSubscription(token: String?, feedId: String) {}
    }

    private suspend fun prepare(prefs: Prefs, starred: Boolean = true) {
        prefs.set(Prefs.MAX_ITEMS, 5000)
        prefs.set(Prefs.HISTORY_MONTHS, 0)
        prefs.set(Prefs.ACCOUNTS, TokenVault.seal(AccountStore.encode(listOf(feedAccount, otherAccount))))
        prefs.set(Prefs.PROVIDER, feedAccount.provider)
        prefs.set(Prefs.TOKEN, feedAccount.token)
        val db = buildDatabase(ctx)
        try {
            val dao = db.dao()
            dao.upsertSubscriptions(
                listOf(
                    SubscriptionEntity(
                        id = feedId, title = "Partagé", url = "https://shared.invalid/rss",
                        provider = feedAccount.id
                    )
                )
            )
            dao.upsertArticles(
                listOf(
                    ArticleEntity(
                        id = "a1", feedId = feedId, title = "Un", url = "https://shared.invalid/1",
                        published = 1_000L, starred = starred
                    ),
                    ArticleEntity(
                        id = "a2", feedId = feedId, title = "Deux", url = "https://shared.invalid/2",
                        published = 2_000L
                    )
                )
            )
        } finally {
            db.close()
        }
    }

    /**
     * Supprimer un compte ne doit pas emporter les articles d'un flux qu'un compte d'un **autre
     * service** suit encore : la ligne est confiée au survivant, sans quoi ses étoiles locales
     * disparaîtraient avec le compte.
     */
    @Test
    fun suppression_de_compte_garde_le_flux_suivi_ailleurs() = runBlocking {
        withTimeout(180_000) {
            val prefs = Prefs(ctx)
            prepare(prefs)
            val db = buildDatabase(ctx)
            try {
                val repo = PressRepository(
                    ctx, db, prefs,
                    feedly = FakeFeedly(),
                    inoreader = FakeInoreader(followed = true)
                )
                repo.withSyncLock { repo.deleteAccount(feedAccount.id) }

                assertEquals(
                    "le compte supprimé ne doit plus être au registre",
                    listOf(otherAccount.id),
                    repo.accountService.all().map { it.id }
                )
                val dao = db.dao()
                assertEquals(
                    "la ligne est confiée au compte survivant",
                    otherAccount.id,
                    dao.subscription(feedId)?.provider
                )
                assertEquals("les articles restent", 2, dao.articleCount(feedId))
                assertEquals("l'étoile locale survit", true, dao.article("a1")?.starred)
            } finally {
                db.close()
            }
        }
    }

    /**
     * Supprimer le propriétaire Feedly d'un flux partagé ne doit pas effacer l'action en file
     * du compte Inoreader qui récupère le flux, seulement celles du compte supprimé.
     */
    @Test
    fun suppression_du_proprietaire_garde_la_file_du_compte_qui_recupere_le_flux() = runBlocking {
        withTimeout(180_000) {
            val prefs = Prefs(ctx)
            prepare(prefs)
            val db = buildDatabase(ctx)
            try {
                val dao = db.dao()
                dao.enqueueAll(
                    listOf(
                        SyncActionEntity(
                            articleId = "a1", feedId = feedId, kind = "read",
                            accountId = otherAccount.id
                        ),
                        SyncActionEntity(
                            articleId = "a2", feedId = feedId, kind = "read",
                            accountId = feedAccount.id
                        ),
                        SyncActionEntity(
                            articleId = "", feedId = feedAccount.id, kind = "markAllRead"
                        )
                    )
                )
                val repo = PressRepository(
                    ctx, db, prefs,
                    feedly = FakeFeedly(),
                    inoreader = FakeInoreader(followed = true)
                )
                repo.withSyncLock { repo.deleteAccount(feedAccount.id) }

                assertEquals(
                    "le flux est confié au compte Inoreader",
                    otherAccount.id, dao.subscription(feedId)?.provider
                )
                val pending = dao.pendingSyncExcept(emptyList(), 1)
                assertEquals(
                    "seule l'action du compte survivant reste en file",
                    listOf(otherAccount.id), pending.map { it.accountId }
                )
                assertEquals("a1", pending.single().articleId)
            } finally {
                db.close()
            }
        }
    }

    /** Ancienne base : un propriétaire écrit « feedly » / « inoreader » suit le compte migré. */
    @Test
    fun normalisation_des_anciens_proprietaires_rattache_flux_et_dossiers() = runBlocking {
        withTimeout(180_000) {
            val prefs = Prefs(ctx)
            prepare(prefs)
            val db = buildDatabase(ctx)
            try {
                val dao = db.dao()
                dao.upsertCategories(
                    listOf(
                        CategoryEntity("cat-legacy", "Legacy", provider = "feedly"),
                        CategoryEntity("cat-other", "Autre", provider = "inoreader")
                    )
                )
                dao.upsertSubscriptions(
                    listOf(
                        SubscriptionEntity(
                            id = "feed/legacy", title = "Ancien", provider = "feedly",
                            categoryId = "cat-legacy"
                        ),
                        SubscriptionEntity(
                            id = "feed/other", title = "Autre", provider = "inoreader"
                        )
                    )
                )
                val repo = PressRepository(
                    ctx, db, prefs,
                    feedly = FakeFeedly(),
                    inoreader = FakeInoreader(followed = false)
                )
                repo.normalizeLegacyProviders()

                assertEquals("feedly#aa", dao.subscription("feed/legacy")?.provider)
                assertEquals("inoreader#bb", dao.subscription("feed/other")?.provider)
                assertEquals(
                    "le dossier suit le compte de son service",
                    "feedly#aa",
                    dao.categories().first { it.id == "cat-legacy" }.provider
                )
                assertEquals(
                    "aucun dossier local n'est touché",
                    "inoreader#bb",
                    dao.categories().first { it.id == "cat-other" }.provider
                )
            } finally {
                db.close()
            }
        }
    }

    /** Et si personne ne le suit, la ligne part (les favoris, eux, restent des orphelins). */
    @Test
    fun suppression_de_compte_retire_un_flux_que_personne_ne_suit() = runBlocking {
        withTimeout(180_000) {
            val prefs = Prefs(ctx)
            prepare(prefs)
            val db = buildDatabase(ctx)
            try {
                val repo = PressRepository(
                    ctx, db, prefs,
                    feedly = FakeFeedly(),
                    inoreader = FakeInoreader(followed = false)
                )
                repo.withSyncLock { repo.deleteAccount(feedAccount.id) }

                val dao = db.dao()
                assertNull("le flux n'est plus suivi", dao.subscription(feedId))
                // L'article non marqué part avec le flux ; l'étoilé reste (état local conservé).
                assertNull("un article sans marque part", dao.article("a2"))
                assertTrue("l'étoile reste un orphelin visible", dao.article("a1")?.starred == true)
            } finally {
                db.close()
            }
        }
    }

    /**
     * Le tableau « Read later » est réimporté et son service écrit sur les articles ; une étoile
     * retirée pendant/avant la replongée, encore en file, est rejouée **après** l'import — sinon
     * la remise en tableau l'écraserait jusqu'à la passe suivante.
     */
    @Test
    fun read_later_importe_puis_rejoue_la_file() = runBlocking {
        withTimeout(180_000) {
            val prefs = Prefs(ctx)
            prefs.set(Prefs.ACCOUNTS, TokenVault.seal(AccountStore.encode(listOf(feedAccount))))
            prefs.set(Prefs.READLATER_HASHES, "")
            val items = listOf(
                ArticleEntity(
                    id = "a1", feedId = feedId, title = "Un", url = "https://shared.invalid/1",
                    published = 1_000L, laterSaved = true, feedTitle = "Partagé"
                ),
                ArticleEntity(
                    id = "a2", feedId = feedId, title = "Deux", url = "https://shared.invalid/2",
                    published = 2_000L, laterSaved = true, feedTitle = "Partagé"
                )
            )
            val db = buildDatabase(ctx)
            try {
                val repo = PressRepository(
                    ctx, db, prefs,
                    feedly = FakeFeedly(ids = setOf("a1", "a2"), items = items)
                )
                val dao = db.dao()
                dao.upsertSubscriptions(
                    listOf(SubscriptionEntity(id = feedId, title = "Partagé", provider = feedAccount.id))
                )
                // Une étoile retirée sur a1 attend d'être poussée : la replongée ne doit pas la
                // remettre en place.
                dao.enqueue(SyncActionEntity(articleId = "a1", feedId = feedAccount.id, kind = "unsave"))

                repo.syncReadLater()

                assertEquals(
                    "a2 est rangé dans le tableau du compte, avec sa provenance",
                    "feedly",
                    dao.article("a2")?.laterProvider
                )
                assertTrue("a2 est marqué", dao.article("a2")?.laterSaved == true)
                assertFalse(
                    "le retrait encore en file est rejoué après l'import",
                    dao.article("a1")?.laterSaved == true
                )
            } finally {
                db.close()
            }
        }
    }

    /** Une liste de contenus vide qui contredit des IDs non vides ne doit pas vider le tableau. */
    @Test
    fun read_later_contenu_vide_contredisant_les_ids_ne_vide_pas_le_tableau() = runBlocking {
        withTimeout(180_000) {
            val prefs = Prefs(ctx)
            prefs.set(Prefs.ACCOUNTS, TokenVault.seal(AccountStore.encode(listOf(feedAccount))))
            prefs.set(Prefs.READLATER_HASHES, "")
            val db = buildDatabase(ctx)
            try {
                val repo = PressRepository(
                    ctx, db, prefs,
                    feedly = FakeFeedly(ids = setOf("a1"), items = emptyList())
                )
                val dao = db.dao()
                dao.upsertSubscriptions(
                    listOf(SubscriptionEntity(id = feedId, title = "Partagé", provider = feedAccount.id))
                )
                dao.upsertArticles(
                    listOf(
                        ArticleEntity(
                            id = "a1", feedId = feedId, title = "Un", url = "https://shared.invalid/1",
                            published = 1_000L, laterSaved = true, laterProvider = "feedly"
                        )
                    )
                )

                assertEquals(0, repo.syncReadLater())
                assertTrue("la marque Read later est conservée", dao.article("a1")?.laterSaved == true)
                assertEquals("feedly", dao.article("a1")?.laterProvider)
            } finally {
                db.close()
            }
        }
    }

    /** Supprimer le seul compte d'un service oublie son empreinte Read later et sa réconciliation. */
    @Test
    fun suppression_du_seul_compte_d_un_service_oublie_ses_caches() = runBlocking {
        withTimeout(180_000) {
            val prefs = Prefs(ctx)
            prepare(prefs)
            prefs.set(Prefs.READLATER_HASHES, """{"${feedAccount.id}":"hash|feedly"}""")
            prefs.set(Prefs.RECONCILE_TOTALS, """{"${feedAccount.id}":5}""")
            prefs.set(Prefs.RECONCILE_MARKS, """{"${feedAccount.id}":123}""")
            prefs.set(Prefs.RECONCILE_FULL_AT, """{"${feedAccount.id}":456}""")
            val db = buildDatabase(ctx)
            try {
                val repo = PressRepository(
                    ctx, db, prefs,
                    feedly = FakeFeedly(),
                    inoreader = FakeInoreader(followed = false)
                )
                repo.withSyncLock { repo.deleteAccount(feedAccount.id) }
                val data = prefs.data.first()
                assertFalse(data[Prefs.READLATER_HASHES].orEmpty().contains(feedAccount.id))
                assertFalse(data[Prefs.RECONCILE_TOTALS].orEmpty().contains(feedAccount.id))
                assertFalse(data[Prefs.RECONCILE_MARKS].orEmpty().contains(feedAccount.id))
                assertFalse(data[Prefs.RECONCILE_FULL_AT].orEmpty().contains(feedAccount.id))
            } finally {
                db.close()
            }
        }
    }
    /**
     * Un flux suivi par deux comptes du même service : lire ou retirer une étoile doit partir
     * vers chaque compte (même flux => même identifiant d'article), et vider la file.
     */
    @Test
    fun flux_partage_pousse_chaque_action_a_chaque_compte() = runBlocking {
        withTimeout(180_000) {
            val second = CloudAccount("feedly#bb", "feedly", "t2", "Compte B", "u2")
            val prefs = Prefs(ctx)
            prefs.set(Prefs.ACCOUNTS, TokenVault.seal(AccountStore.encode(listOf(feedAccount, second))))
            prefs.set(Prefs.PROVIDER, feedAccount.provider)
            prefs.set(Prefs.TOKEN, feedAccount.token)
            val db = buildDatabase(ctx)
            try {
                val dao = db.dao()
                dao.upsertSubscriptions(
                    listOf(
                        SubscriptionEntity(
                            id = feedId, title = "Partagé", url = "https://shared.invalid/rss",
                            provider = feedAccount.id,
                            followers = feedAccount.id + "\n" + second.id
                        )
                    )
                )
                dao.upsertArticles(
                    listOf(
                        ArticleEntity(
                            id = "a1", feedId = feedId, title = "Un",
                            url = "https://shared.invalid/1", published = 1_000L,
                            sourceAccount = feedAccount.id
                        ),
                        ArticleEntity(
                            id = "a2", feedId = feedId, title = "Deux",
                            url = "https://shared.invalid/2", published = 2_000L,
                            sourceAccount = feedAccount.id,
                            laterSaved = true, laterProvider = "feedly"
                        )
                    )
                )
                val fake = RecordingFeedly()
                val repo = PressRepository(ctx, db, prefs, feedly = fake)

                repo.setRead("a1", false)
                assertEquals(
                    "chaque compte reçoit la lecture",
                    setOf("t1", "t2"), fake.reads.map { it.first }.toSet()
                )
                assertTrue("chaque compte reçoit l'article lu", fake.reads.all { "a1" in it.second })
                assertTrue("la file est vidée", dao.pendingSyncExcept(emptyList(), 1).isEmpty())

                repo.setStarred("a2", false)
                assertFalse("l'étoile locale est retirée", dao.article("a2")?.laterSaved == true)
                assertEquals(
                    "chaque compte reçoit le retrait",
                    setOf("t1", "t2"), fake.unsaves.map { it.first }.toSet()
                )
                assertTrue("chaque compte reçoit l'article retiré", fake.unsaves.all { "a2" in it.second })
                assertTrue("la file est vidée", dao.pendingSyncExcept(emptyList(), 1).isEmpty())
            } finally {
                db.close()
            }
        }
    }

    /** La réconciliation d'un compte doit voir aussi les flux qu'il suit via `followers`. */
    @Test
    fun reconciliation_voit_les_flux_partages_suivis() = runBlocking {
        withTimeout(180_000) {
            val prefs = Prefs(ctx)
            val db = buildDatabase(ctx)
            try {
                val dao = db.dao()
                dao.upsertSubscriptions(
                    listOf(
                        SubscriptionEntity(
                            id = feedId, title = "Partagé", url = "https://shared.invalid/rss",
                            provider = feedAccount.id,
                            followers = feedAccount.id + "\n" + otherAccount.id
                        )
                    )
                )
                dao.upsertArticles(
                    listOf(
                        ArticleEntity(
                            id = "a1", feedId = feedId, title = "Un",
                            url = "https://shared.invalid/1", published = 1_000L
                        )
                    )
                )
                assertEquals(
                    listOf("a1"),
                    dao.unreadStatesOfProvider(otherAccount.id).map { it.id }
                )
                assertEquals(
                    listOf("a1"),
                    dao.readStatesByIds(otherAccount.id, listOf("a1")).map { it.id }
                )
                assertTrue(
                    "un compte étranger ne voit rien",
                    dao.unreadStatesOfProvider("inoreader#zz").isEmpty()
                )
            } finally {
                db.close()
            }
        }
    }

    /**
     * Les comptes expirés sont exclus de la file par leur identifiant : un flux partagé possédé
     * par un compte expiré ne doit pas cacher les lignes du compte survivant.
     */
    @Test
    fun file_ignore_le_compte_expire_sans_cacher_le_survivant() = runBlocking {
        withTimeout(180_000) {
            val prefs = Prefs(ctx)
            val db = buildDatabase(ctx)
            try {
                val dao = db.dao()
                dao.enqueueAll(
                    listOf(
                        SyncActionEntity(articleId = "a1", feedId = feedId, kind = "read"),
                        SyncActionEntity(
                            articleId = "a1", feedId = feedId, kind = "read",
                            accountId = otherAccount.id
                        ),
                        SyncActionEntity(
                            articleId = "a2", feedId = feedId, kind = "read",
                            accountId = feedAccount.id
                        )
                    )
                )
                val page = dao.pendingSyncExcept(listOf(feedId, feedAccount.id), 0)
                assertEquals(
                    listOf(otherAccount.id),
                    page.map { it.accountId }
                )
                assertEquals(3, dao.pendingSyncExcept(emptyList(), 1).size)
            } finally {
                db.close()
            }
        }
    }

    /** Retirer un flux d'un seul compte nettoie les abonnés et les actions en file de ce compte. */
    @Test
    fun desabonnement_partiel_nettoie_abonnes_et_file_du_compte_retire() = runBlocking {
        withTimeout(180_000) {
            val prefs = Prefs(ctx)
            prefs.set(Prefs.ACCOUNTS, TokenVault.seal(AccountStore.encode(listOf(feedAccount, otherAccount))))
            prefs.set(Prefs.PROVIDER, feedAccount.provider)
            prefs.set(Prefs.TOKEN, feedAccount.token)
            val db = buildDatabase(ctx)
            try {
                val dao = db.dao()
                dao.upsertSubscriptions(
                    listOf(
                        SubscriptionEntity(
                            id = feedId, title = "Partagé", url = "https://shared.invalid/rss",
                            provider = feedAccount.id,
                            followers = feedAccount.id + "\n" + otherAccount.id
                        )
                    )
                )
                dao.upsertArticles(
                    listOf(
                        ArticleEntity(
                            id = "a1", feedId = feedId, title = "Un",
                            url = "https://shared.invalid/1", published = 1_000L
                        )
                    )
                )
                dao.enqueueAll(
                    listOf(
                        SyncActionEntity(
                            articleId = "a1", feedId = feedId, kind = "read",
                            accountId = feedAccount.id
                        ),
                        SyncActionEntity(
                            articleId = "a1", feedId = feedId, kind = "read",
                            accountId = otherAccount.id
                        )
                    )
                )
                val repo = PressRepository(
                    ctx, db, prefs,
                    feedly = RecordingFeedly(),
                    inoreader = FakeInoreader(followed = true)
                )
                val ok = repo.withSyncLock {
                    repo.deleteFeed(
                        feedId,
                        from = listOf(PressRepository.FeedFollower(feedAccount.id, feedId)),
                        survivorId = otherAccount.id
                    )
                }
                assertTrue("le retrait demandé réussit", ok)
                val row = dao.subscription(feedId)!!
                assertEquals("le flux est confié au survivant", otherAccount.id, row.provider)
                assertEquals(
                    "le compte retiré n'est plus abonné",
                    listOf(otherAccount.id),
                    com.pressia.data.parseFeedFollowers(row.followers)
                )
                val pending = dao.pendingSyncExcept(emptyList(), 1)
                assertTrue(
                    "les actions du compte retiré partent",
                    pending.none { it.accountId == feedAccount.id }
                )
                assertEquals(listOf(otherAccount.id), pending.map { it.accountId })
            } finally {
                db.close()
            }
        }
    }

}
