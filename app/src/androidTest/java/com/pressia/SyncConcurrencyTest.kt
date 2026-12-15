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
import com.pressia.data.local.PressDao
import com.pressia.data.local.Prefs
import com.pressia.data.local.SubscriptionEntity
import com.pressia.data.remote.FeedProvider
import com.pressia.data.remote.StreamPage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Concurrence entre une synchronisation et les gestes de l'utilisateur.
 *
 * `storeArticles` relève les drapeaux d'un paquet (`flagsOf`) puis **réécrit la ligne entière** :
 * un lu ou une étoile posé entre les deux serait écrasé par la version d'avant. `articlesMutex`
 * sérialise les deux, et c'est ce que ces tests vérifient : pendant le gros upsert d'une
 * synchronisation, on pose des gestes en boucle ; à la fin, **aucun** ne doit manquer.
 *
 * Deux sondes, deux protections distinctes :
 * - l'**étoile** n'a aucun autre garde-fou : sans le verrou, celle qui tombe dans la fenêtre est
 *   perdue ;
 * - le **lu** est en plus protégé par la file montante (`pendingReadIds`) - d'où un faux
 *   fournisseur dont les envois de lus échouent : la ligne reste en file et ne peut être perdue
 *   que si l'enfilement n'est plus dans le même verrou.
 *
 * Chaque test fait **deux** fusions (deux pages retenues puis libérées) pour doubler les chances
 * de chevaucher la fenêtre.
 *
 * Vérifié en retirant `articlesMutex` de `storeArticles` : les deux tests échouent (une quinzaine
 * de gestes perdus sur ~120), puis repassent une fois le verrou remis. Un compteur de gestes
 * (`warmed`) garantit que la boucle tourne avant la première écriture, et le titre du flux
 * (`feedTitle`, écrit seulement par la fusion) garantit que la fusion a bien eu lieu : le test ne
 * peut pas être vert à vide.
 */
class SyncConcurrencyTest : AppTest() {

    private val feedId = "feed/https://concurrency.invalid/rss"
    private val account = CloudAccount("feedly#cc", "feedly", "jeton", "Test", "u1")

    /**
     * Fournisseur Feedly sous contrôle : la page attend [release] ; [failReads] rend les envois de
     * lus impossibles (hors ligne), donc la file les garde.
     */
    private class GatedFeedly(
        private val feedId: String,
        private val page: List<ArticleEntity>,
        private val failReads: Boolean
    ) : FeedProvider {
        override val id = "feedly"
        @Volatile var started = CompletableDeferred<Unit>()
        @Volatile var release = CompletableDeferred<Unit>()

        override suspend fun categories(token: String?): List<CategoryEntity> = emptyList()

        override suspend fun subscriptions(token: String?): List<SubscriptionEntity> = listOf(
            SubscriptionEntity(
                id = feedId,
                title = "Concurrence",
                url = "https://concurrency.invalid/rss",
                siteUrl = "https://concurrency.invalid",
                provider = "feedly"
            )
        )

        override suspend fun stream(
            token: String?,
            feedId: String?,
            categoryId: String?,
            max: Int,
            continuation: String?,
            newerThanMs: Long?
        ): StreamPage {
            val gate = started
            val opened = release
            gate.complete(Unit)
            opened.await()
            return StreamPage(page)
        }

        override suspend fun markRead(token: String?, articleIds: List<String>) {
            if (failReads) throw java.io.IOException("hors ligne")
        }

        override suspend fun markUnread(token: String?, articleIds: List<String>) {
            if (failReads) throw java.io.IOException("hors ligne")
        }

        override suspend fun markAllRead(token: String?, feedIds: List<String>) {
        }

        override suspend fun markSaved(token: String?, articleIds: List<String>) {
        }

        override suspend fun markUnsaved(token: String?, articleIds: List<String>) {
        }

        /** Compteurs vides : le rattrapage conclut sans second essai (pas de pause de 3 s). */
        override suspend fun unreadCountsByFeed(token: String?): Map<String, Int> = emptyMap()
    }

    /** Compte, abonnement et articles déjà en base ; rend les identifiants et la page à servir. */
    private suspend fun prepare(prefs: Prefs): Pair<List<String>, List<ArticleEntity>> {
        // Assez de place pour que la rétention ne supprime rien pendant le test.
        prefs.set(Prefs.MAX_ITEMS, 5000)
        prefs.set(Prefs.ACCOUNTS, TokenVault.seal(AccountStore.encode(listOf(account))))
        prefs.set(Prefs.PROVIDER, "feedly")
        prefs.set(Prefs.TOKEN, "jeton")
        val now = System.currentTimeMillis()
        // Un corps non vide allonge la fusion et l'écriture : c'est la fenêtre à couvrir.
        val body = "<p>" + "texte ".repeat(60) + "</p>"
        val ids = (0 until COUNT).map { "s%04d".format(it) }
        val incoming = ids.map { id ->
            ArticleEntity(
                id = id,
                feedId = feedId,
                title = "Titre $id",
                url = "https://concurrency.invalid/$id",
                summary = body,
                published = now,
                unread = true,
                titleHash = "h-$id"
            )
        }
        val db = buildDatabase(ctx)
        try {
            val dao = db.dao()
            dao.upsertSubscriptions(
                listOf(
                    SubscriptionEntity(
                        feedId, "Concurrence",
                        url = "https://concurrency.invalid/rss", provider = account.id
                    )
                )
            )
            dao.upsertArticles(incoming)
        } finally {
            db.close()
        }
        return ids to incoming
    }

    /**
     * Joue deux synchronisations pendant qu'une boucle de gestes tourne, et rend les identifiants
     * touchés. `act` est le geste à éprouver (lecture ou étoile).
     */
    private suspend fun CoroutineScope.runScenario(
        repo: PressRepository,
        fake: GatedFeedly,
        ids: List<String>,
        act: suspend (String) -> Unit
    ): Set<String> {
        val touched = ConcurrentHashMap.newKeySet<String>()
        val warmed = CompletableDeferred<Unit>()
        val stop = AtomicBoolean(false)
        val actions = async(Dispatchers.IO) {
            var i = 0
            while (!stop.get()) {
                val id = ids[i % ids.size]
                act(id)
                touched += id
                // Quelques gestes certains avant la première écriture : le test n'est pas vide.
                if (touched.size >= 100) warmed.complete(Unit)
                i++
            }
        }
        // Un échec de la boucle doit remonter tel quel, pas en annulation d'une attente.
        actions.invokeOnCompletion { cause -> if (cause != null) warmed.completeExceptionally(cause) }
        try {
            repeat(2) { cycle ->
                fake.started = CompletableDeferred()
                fake.release = CompletableDeferred()
                val sync = async(Dispatchers.IO) { repo.syncDown() }
                fake.started.await()
                if (cycle == 0) warmed.await()
                // La page part : l'upsert se fait pendant que la boucle continue.
                fake.release.complete(Unit)
                sync.await()
            }
        } finally {
            stop.set(true)
        }
        actions.await()
        return touched
    }

    /** Vérifie les invariants communs : fusion réellement faite, aucun compte en échec, aucune perte. */
    private suspend fun assertMerged(repo: PressRepository, dao: PressDao, ids: List<String>) {
        assertTrue("aucun compte en échec : ${repo.accountFailures}", repo.accountFailures.isEmpty())
        // Le titre du flux n'est rempli que par la fusion : sans lui, le test serait vide.
        assertEquals(
            "la fusion doit avoir eu lieu",
            "Concurrence",
            dao.article(ids.first())?.feedTitle
        )
    }

    @Test
    fun une_etoile_posée_pendant_la_synchro_survit() = runBlocking {
        withTimeout(180_000) {
            val prefs = Prefs(ctx)
            val (ids, incoming) = prepare(prefs)
            val db = buildDatabase(ctx)
            try {
                val fake = GatedFeedly(feedId, incoming, failReads = false)
                val repo = PressRepository(ctx, db, prefs, feedly = fake)
                val touched = runScenario(repo, fake, ids) { id -> repo.setStarred(id, true) }

                assertMerged(repo, db.dao(), ids)
                assertEquals("aucun article perdu", COUNT.toLong(), db.dao().articleCount(feedId).toLong())
                val flags = touched.toList().chunked(500)
                    .flatMap { db.dao().flagsOf(it) }
                    .associateBy { it.id }
                val lost = touched.filter { flags[it]?.laterSaved != true }
                assertEquals(
                    "favoris perdus pendant la synchronisation : ${lost.take(5)} " +
                        "(${lost.size}/${touched.size})",
                    emptyList<String>(), lost
                )
            } finally {
                db.close()
            }
        }
    }

    @Test
    fun une_lecture_posée_pendant_la_synchro_survit() = runBlocking {
        withTimeout(180_000) {
            val prefs = Prefs(ctx)
            val (ids, incoming) = prepare(prefs)
            val db = buildDatabase(ctx)
            try {
                // Les envois de lus échouent : la file les garde, comme hors ligne. C'est elle
                // qui protège un lu posé avant la relève ; le verrou, un lu posé pendant.
                val fake = GatedFeedly(feedId, incoming, failReads = true)
                val repo = PressRepository(ctx, db, prefs, feedly = fake)
                val touched = runScenario(repo, fake, ids) { id -> repo.setRead(id, false) }

                assertMerged(repo, db.dao(), ids)
                assertEquals("aucun article perdu", COUNT.toLong(), db.dao().articleCount(feedId).toLong())
                val flags = touched.toList().chunked(500)
                    .flatMap { db.dao().flagsOf(it) }
                    .associateBy { it.id }
                val lost = touched.filter { flags[it]?.unread != false }
                assertEquals(
                    "lus perdus pendant la synchronisation : ${lost.take(5)} " +
                        "(${lost.size}/${touched.size})",
                    emptyList<String>(), lost
                )
            } finally {
                db.close()
            }
        }
    }

    private companion object {
        const val COUNT = 3000
    }
}
