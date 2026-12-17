// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.data.local.CategoryEntity
import com.pressia.data.remote.MinifluxCategory
import com.pressia.data.remote.MinifluxCategoryUpdate
import com.pressia.data.remote.MinifluxCounters
import com.pressia.data.remote.MinifluxEntries
import com.pressia.data.remote.MinifluxEntriesUpdate
import com.pressia.data.remote.MinifluxEntry
import com.pressia.data.remote.MinifluxEntryFeed
import com.pressia.data.remote.MinifluxEntryIds
import com.pressia.data.remote.MinifluxFeed
import com.pressia.data.remote.MinifluxFeedCreate
import com.pressia.data.remote.MinifluxFeedCreated
import com.pressia.data.remote.MinifluxFeedUpdate
import com.pressia.data.remote.MinifluxProvider
import com.pressia.data.remote.MinifluxService
import com.pressia.data.remote.MinifluxUser
import com.pressia.data.remote.NewsBlurAddResult
import com.pressia.data.remote.NewsBlurAddedFeed
import com.pressia.data.remote.NewsBlurFeed
import com.pressia.data.remote.NewsBlurFeeds
import com.pressia.data.remote.NewsBlurFolderResult
import com.pressia.data.remote.NewsBlurHashResponse
import com.pressia.data.remote.NewsBlurProvider
import com.pressia.data.remote.NewsBlurService
import com.pressia.data.remote.NewsBlurStarred
import com.pressia.data.remote.NewsBlurStarredHashes
import com.pressia.data.remote.NewsBlurStories
import com.pressia.data.remote.NewsBlurStory
import com.pressia.data.remote.feedIdUrl
import com.pressia.data.remote.minifluxPrefix
import com.pressia.data.remote.minifluxToken
import com.pressia.data.remote.newsBlurFolderNested
import com.pressia.data.remote.newsBlurResponseError
import com.pressia.data.remote.newsBlurToken
import com.pressia.data.remote.sharedFeedId
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Comportement des fournisseurs Miniflux/NewsBlur face à de faux services (ordre des appels, refus). */
class ProviderCallsTest {

    private val minifluxBase = "https://mf.test"
    private val minifluxToken = minifluxToken(minifluxBase, "7", "key")
    private val minifluxPfx = minifluxPrefix(minifluxBase, "7")
    private val newsblurToken = newsBlurToken("42", "sess")

    private class FakeMiniflux : MinifluxService {
        val calls = mutableListOf<String>()
        val updates = mutableListOf<MinifluxEntriesUpdate>()
        var lastFeedQuery: Long? = null
        var feeds = listOf(
            MinifluxFeed(id = 10, title = "A", feedUrl = "https://a.test/rss", category = MinifluxCategory(1, "Tech")),
            MinifluxFeed(id = 11, title = "B", feedUrl = "https://b.test/rss", category = MinifluxCategory(2, "Autre"))
        )
        var entriesResult = MinifluxEntries(
            total = 1,
            entries = listOf(
                MinifluxEntry(
                    id = 5, feedId = 10, status = "unread", title = "Article",
                    url = "https://a.test/5", content = "<p>texte</p>",
                    publishedAt = "2026-12-01T10:00:00Z",
                    feed = MinifluxEntryFeed(10, "A", "https://a.test/rss")
                )
            )
        )
        var countersResult = MinifluxCounters(unreads = mapOf("10" to 2))

        override suspend fun me(token: String) = MinifluxUser(7, "bob")
        override suspend fun categories(token: String) =
            listOf(MinifluxCategory(1, "Tech"), MinifluxCategory(2, "Autre"))
        override suspend fun createCategory(token: String, body: MinifluxCategoryUpdate) =
            MinifluxCategory(99, body.title.orEmpty())
        override suspend fun updateCategory(token: String, id: Long, body: MinifluxCategoryUpdate) =
            MinifluxCategory(id, body.title.orEmpty())
        override suspend fun deleteCategory(token: String, id: Long) { calls += "deleteCategory:$id" }
        override suspend fun feeds(token: String): List<MinifluxFeed> { calls += "feeds"; return feeds }
        override suspend fun createFeed(token: String, body: MinifluxFeedCreate) = MinifluxFeedCreated(55)
        override suspend fun updateFeed(token: String, id: Long, body: MinifluxFeedUpdate): MinifluxFeed {
            calls += "updateFeed:$id:${body.categoryId}"
            return feeds.first { it.id == id }
        }
        override suspend fun deleteFeed(token: String, id: Long) { calls += "deleteFeed:$id" }
        override suspend fun counters(token: String) = countersResult
        override suspend fun entries(
            token: String, status: String?, limit: Int, offset: Int?, order: String?,
            direction: String?, feedId: Long?, categoryId: Long?, starred: Boolean?, after: Long?
        ): MinifluxEntries {
            lastFeedQuery = feedId
            return entriesResult
        }
        override suspend fun entryIds(
            token: String, status: String?, limit: Int, offset: Int?,
            feedId: Long?, categoryId: Long?, starred: Boolean?
        ) = MinifluxEntryIds()
        override suspend fun updateEntries(token: String, body: MinifluxEntriesUpdate) {
            calls += "updateEntries"
            updates += body
        }
    }

    private fun fakeMiniflux(): Pair<MinifluxProvider, FakeMiniflux> {
        val fake = FakeMiniflux()
        return MinifluxProvider { fake } to fake
    }

    private class FakeNewsBlur : NewsBlurService {
        val calls = mutableListOf<String>()
        val markedFeeds = mutableListOf<List<Long>>()
        var lastUpdateCounts: Boolean? = null
        var feedsResult = NewsBlurFeeds(
            feeds = mapOf(
                "10" to NewsBlurFeed(10, "A", "https://a.test/rss", "https://a.test"),
                "11" to NewsBlurFeed(11, "B", "https://b.test/rss", "https://b.test")
            ),
            folders = Json.parseToJsonElement("""[{"Tech":[10,{"Mobile":[11]}]}]"""),
            userId = 42
        )
        var stories = NewsBlurStories(
            stories = listOf(
                NewsBlurStory(
                    story_hash = "10:abc", feedId = 10, title = "Titre",
                    content = "<p>corps</p>", readStatus = 0,
                    timestamp = 1_700_000_000L
                )
            )
        )
        var moveResponse = """{"code":1}"""
        var unreadResponse = """{"code":1}"""
        var readResponse = """{"code":1}"""
        var deleteFolderResponse = """{"code":1}"""

        override suspend fun feeds(cookie: String, includeFavicons: Boolean, updateCounts: Boolean): NewsBlurFeeds {
            lastUpdateCounts = updateCounts
            calls += "feeds"
            return feedsResult
        }
        override suspend fun feedStories(
            cookie: String, feedId: Long, page: Int, limit: Int, order: String,
            readFilter: String, includeHidden: Boolean, includeContent: Boolean
        ): NewsBlurStories {
            calls += "feedStories:$feedId"
            return stories
        }
        override suspend fun riverStories(
            cookie: String, feeds: List<Long>, page: Int, limit: Int, order: String,
            readFilter: String, includeHidden: Boolean, includeContent: Boolean
        ): NewsBlurStories {
            calls += "river:${feeds.joinToString(",")}"
            return stories
        }
        override suspend fun starredStories(cookie: String, page: Int, limit: Int, order: String, readFilter: String) =
            NewsBlurStarred()
        override suspend fun starredHashes(cookie: String) =
            NewsBlurStarredHashes(Json.parseToJsonElement("""[]"""))
        override suspend fun unreadHashes(cookie: String) =
            NewsBlurHashResponse(Json.parseToJsonElement("""[]"""))
        override suspend fun markHashesRead(cookie: String, hashes: List<String>): ResponseBody {
            calls += "markRead:${hashes.joinToString(",")}"
            return json(readResponse)
        }
        override suspend fun markHashUnread(cookie: String, hashes: List<String>): ResponseBody {
            calls += "markUnread:${hashes.joinToString(",")}"
            return json(unreadResponse)
        }
        override suspend fun markStarred(cookie: String, hashes: List<String>) = json("""{"code":1}""")
        override suspend fun markUnstarred(cookie: String, hashes: List<String>) = json("""{"code":1}""")
        override suspend fun markFeedsRead(cookie: String, feedIds: List<Long>, direction: String): ResponseBody {
            calls += "markFeedsRead:${feedIds.joinToString(",")}"
            markedFeeds += feedIds
            return json(readResponse)
        }
        override suspend fun markAllRead(cookie: String, days: Int) = json("""{"code":1}""")
        override suspend fun moveFeed(cookie: String, feedId: Long, inFolder: String, toFolder: String): ResponseBody {
            calls += "moveFeed:$feedId:$inFolder:$toFolder"
            return json(moveResponse)
        }
        override suspend fun renameFolder(cookie: String, oldName: String, newName: String, inFolder: String) =
            json("""{"code":1}""")
        override suspend fun deleteFolder(cookie: String, folderName: String, inFolder: String): ResponseBody {
            calls += "deleteFolder:$folderName:$inFolder"
            return json(deleteFolderResponse)
        }
        override suspend fun addFolder(cookie: String, folder: String) = NewsBlurFolderResult(1)
        override suspend fun addUrl(cookie: String, url: String) =
            NewsBlurAddResult(1, null, NewsBlurAddedFeed(55))
        override suspend fun deleteFeed(cookie: String, feedId: Long, inFolder: String) = json("""{"code":1}""")
    }

    private fun fakeNewsBlur(): Pair<NewsBlurProvider, FakeNewsBlur> {
        val fake = FakeNewsBlur()
        return NewsBlurProvider(fake) to fake
    }

    @Test fun `identifiants de flux partages par url`() {
        assertEquals("feed/https://a.test/rss", sharedFeedId("https://a.test/rss", "mf:x:1"))
        assertEquals("mf:x:1", sharedFeedId(" ", "mf:x:1"))
        assertEquals("https://a.test/rss", feedIdUrl("feed/https://a.test/rss"))
        assertNull(feedIdUrl("nb:42:10:abc"))
        assertNull(feedIdUrl("feed/"))
    }

    @Test fun `miniflux souscrit avec l url et deplace avant de supprimer le dossier`() = runBlocking {
        val (provider, fake) = fakeMiniflux()
        val subs = provider.subscriptions(minifluxToken)
        assertEquals("feed/https://a.test/rss", subs[0].id)
        assertEquals(minifluxPfx + "1", subs[0].categoryId)

        val category = CategoryEntity(minifluxPfx + "1", "Tech", "miniflux")
        provider.deleteCategory(minifluxToken, category, listOf("feed/https://a.test/rss"))
        assertEquals(listOf("updateFeed:10:2", "deleteCategory:1"), fake.calls.drop(1))
    }

    @Test fun `miniflux refuse un deplacement vers sans dossier`() = runBlocking {
        val (provider, fake) = fakeMiniflux()
        try {
            provider.moveSubscription(minifluxToken, "feed/https://a.test/rss", null, minifluxPfx + "1", null)
            fail("le déplacement sans dossier devait être refusé")
        } catch (_: UnsupportedOperationException) {
            // attendu
        }
        assertTrue(fake.calls.isEmpty())
    }

    @Test fun `miniflux lit les entrees par url et les compteurs par flux`() = runBlocking {
        val (provider, fake) = fakeMiniflux()
        val page = provider.stream(minifluxToken, "feed/https://a.test/rss", null, 10, null, null)
        assertEquals(10L, fake.lastFeedQuery)
        val article = page.articles.single()
        assertEquals(minifluxPfx + "5", article.id)
        assertEquals("feed/https://a.test/rss", article.feedId)
        assertTrue(article.unread)
        assertTrue(article.published > 0L)

        val counts = provider.unreadCountsByFeed(minifluxToken)
        assertEquals(mapOf("feed/https://a.test/rss" to 2), counts)
    }

    @Test fun `miniflux marque lu par lots de 500`() = runBlocking {
        val (provider, fake) = fakeMiniflux()
        val ids = (1..501).map { minifluxPfx + it }
        provider.markRead(minifluxToken, ids)
        assertEquals(listOf(500, 1), fake.updates.map { it.entryIds.size })
        assertTrue(fake.updates.all { it.status == "read" })
    }

    @Test fun `newsblur souscrit par url et compte les non lus a jour`() = runBlocking {
        val (provider, fake) = fakeNewsBlur()
        val subs = provider.subscriptions(newsblurToken)
        assertEquals("feed/https://a.test/rss", subs.first { it.title == "A" }.id)
        val counts = provider.unreadCountsByFeed(newsblurToken)
        assertEquals(0, counts?.get("feed/https://a.test/rss"))
        assertEquals(true, fake.lastUpdateCounts)
    }

    @Test fun `newsblur lit un flux par url et marque tous lus par id numerique`() = runBlocking {
        val (provider, fake) = fakeNewsBlur()
        val page = provider.stream(newsblurToken, "feed/https://a.test/rss", null, 10, null, null)
        assertTrue(fake.calls.contains("feedStories:10"))
        val article = page.articles.single()
        assertEquals("nb:42:10:abc", article.id)
        assertEquals("feed/https://a.test/rss", article.feedId)

        provider.markAllRead(newsblurToken, listOf("feed/https://a.test/rss"))
        assertEquals(listOf(listOf(10L)), fake.markedFeeds)
    }

    @Test fun `newsblur refuse de supprimer un dossier imbrique ou dont le deplacement echoue`() = runBlocking {
        val (provider, fake) = fakeNewsBlur()
        val nested = CategoryEntity("nb:42:Tech", "Tech", "newsblur")
        try {
            provider.deleteCategory(newsblurToken, nested, emptyList())
            fail("un dossier imbriqué ne doit pas être supprimé")
        } catch (_: IllegalStateException) {
            // attendu
        }
        assertFalse(fake.calls.any { it.startsWith("deleteFolder") })

        val (flatProvider, flatFake) = fakeNewsBlur()
        flatFake.feedsResult = flatFake.feedsResult.copy(
            folders = Json.parseToJsonElement("""[{"Solo":[10]}]""")
        )
        flatFake.moveResponse = """{"code":-1,"message":"refusé"}"""
        val flat = CategoryEntity("nb:42:Solo", "Solo", "newsblur")
        try {
            flatProvider.deleteCategory(newsblurToken, flat, listOf("feed/https://a.test/rss"))
            fail("un déplacement refusé doit arrêter la suppression")
        } catch (e: IllegalStateException) {
            assertTrue(e.message.orEmpty().contains("refusé"))
        }
        assertTrue(flatFake.calls.any { it.startsWith("moveFeed:10:Solo:") })
        assertFalse(flatFake.calls.any { it.startsWith("deleteFolder") })
    }

    @Test fun `newsblur verifie les reponses d ecriture et un deplacement refuse echoue`() = runBlocking {
        assertNull(newsBlurResponseError("""{"code":1}"""))
        assertEquals("NewsBlur: trop vieux", newsBlurResponseError("""{"code":-1,"message":"trop vieux"}"""))
        assertTrue(
            newsBlurResponseError("""[{"code":1},{"code":-1,"message":"article retiré"}]""")
                .orEmpty().contains("article retiré")
        )
        assertNull(newsBlurResponseError(""))
        assertTrue(newsBlurFolderNested(Json.parseToJsonElement("""[{"Tech":[10,{"Mobile":[11]}]}]"""), "Tech"))
        assertFalse(newsBlurFolderNested(Json.parseToJsonElement("""[{"Tech":[10,11]}]"""), "Tech"))

        val (provider, fake) = fakeNewsBlur()
        fake.moveResponse = """{"code":-1,"message":"dossier absent"}"""
        try {
            provider.moveSubscription(
                newsblurToken, "feed/https://a.test/rss", null,
                "nb:42:Tech", CategoryEntity("nb:42:Autre", "Autre", "newsblur")
            )
            fail("le déplacement refusé devait lever")
        } catch (e: IllegalStateException) {
            assertTrue(e.message.orEmpty().contains("dossier absent"))
        }
        fake.unreadResponse = """{"code":-1,"message":"trop ancien"}"""
        try {
            provider.markUnread(newsblurToken, listOf("nb:42:10:abc"))
            fail("un non-lu refusé devait lever")
        } catch (e: IllegalStateException) {
            assertTrue(e.message.orEmpty().contains("trop ancien"))
        }
    }

    @Test fun `feedly reconciliation rend null quand le profil est injoignable`() = runBlocking {
        val service = object : com.pressia.data.remote.FeedlyService {
            override suspend fun categories(h: String): List<com.pressia.data.remote.FeedlyCategory> = error("unused")
            override suspend fun subscriptions(h: String): List<com.pressia.data.remote.FeedlySubscription> = error("unused")
            override suspend fun updateSubscription(h: String, b: com.pressia.data.remote.FeedlySubscriptionUpdate) = error("unused")
            override suspend fun deleteSubscription(h: String, id: String) = error("unused")
            override suspend fun updateCategory(h: String, id: String, b: com.pressia.data.remote.FeedlyCategory) = error("unused")
            override suspend fun deleteCategory(h: String, id: String) = error("unused")
            override suspend fun preferences(h: String, b: Map<String, String>): ResponseBody = error("unused")
            override suspend fun profile(h: String): com.pressia.data.remote.FeedlyProfile =
                throw java.io.IOException("offline")
            override suspend fun stream(
                h: String, streamId: String, count: Int, ranked: String, unreadOnly: Boolean,
                cont: String?, newerThan: Long?
            ): com.pressia.data.remote.FeedlyStream = error("unused")
            override suspend fun streamIds(
                h: String, streamId: String, count: Int, unreadOnly: Boolean, cont: String?, newerThan: Long?
            ): com.pressia.data.remote.FeedlyIdList = error("unused")
            override suspend fun unreadCounts(h: String): com.pressia.data.remote.FeedlyUnreadCounts = error("unused")
            override suspend fun readMarks(h: String, newerThan: Long?): com.pressia.data.remote.FeedlyReadMarks = error("unused")
            override suspend fun markers(h: String, b: com.pressia.data.remote.FeedlyMarkers) = error("unused")
        }
        val provider = com.pressia.data.remote.FeedlyProvider(service)
        assertNull("profil en échec = énumération impossible", provider.unreadIds("token", 100))
        assertNull("jeton vide = énumération impossible", provider.unreadIds("", 100))
    }
}

private fun json(text: String): ResponseBody = text.toResponseBody("application/json".toMediaType())
