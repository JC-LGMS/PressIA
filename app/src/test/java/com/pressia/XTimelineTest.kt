// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.data.remote.LocalRssFetcher
import com.pressia.data.remote.feedUrlKey
import com.pressia.data.remote.xHandle
import com.pressia.data.remote.xStatusAuthor
import com.pressia.data.remote.xStatusId
import com.pressia.data.remote.xTimeline
import com.pressia.data.remote.xTimelineUrl
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Comptes X lus comme un flux local : reconnaissance de l'adresse et transformation en articles. */
class XTimelineTest {

    @Test fun `une url de compte est reconnue, avec ou sans www et chemin`() {
        assertEquals("jack", xHandle("https://x.com/jack"))
        assertEquals("jack", xHandle("https://x.com/jack/"))
        assertEquals("Android", xHandle("https://twitter.com/Android/status/2128944633841434890"))
        assertEquals("foo_bar", xHandle("mobile.twitter.com/foo_bar"))
        assertEquals("Jack", xHandle("https://x.com/Jack?lang=fr"))
    }

    @Test fun `les chemins qui ne sont pas un compte sont refuses`() {
        assertNull(xHandle("https://x.com/home"))
        assertNull(xHandle("https://x.com/i/status/123"))
        assertNull(xHandle("https://x.com/"))
        assertNull(xHandle("https://example.fr/jack"))
        assertNull(xHandle("https://x.com/jack.smith"))
        assertEquals("https://api.fxtwitter.com/2/profile/jack/statuses", xTimelineUrl("jack"))
    }

    @Test fun `un tweet designe son compte, avec ou sans pseudo dans l'adresse`() {
        assertEquals("2128944633841434890", xStatusId("https://x.com/Android/status/2128944633841434890?s=20"))
        assertEquals("123", xStatusId("https://x.com/i/status/123"))
        assertEquals("456", xStatusId("https://twitter.com/i/web/status/456/photo/1"))
        assertNull(xStatusId("https://x.com/Android"))
        assertNull(xStatusId("https://example.fr/Android/status/123"))

        assertEquals(
            "Android",
            xStatusAuthor("""{"status":{"author":{"screen_name":"Android","name":"Android"}}}""")
        )
        assertNull(xStatusAuthor("""{"status":{"author":{"screen_name":"bad name"}}}"""))
        assertNull(xStatusAuthor("pas du json"))
    }

    @Test fun `le meme compte X garde une seule cle de flux`() {
        val ref = feedUrlKey("https://x.com/Android")
        assertEquals(ref, feedUrlKey("https://twitter.com/android/status/123"))
        assertEquals(ref, feedUrlKey("feed/https://x.com/Android/status/456"))
        assertEquals(ref, feedUrlKey("https://x.com/@android/with_replies"))
    }

    @Test fun `la decouverte rend le compte X et laisse une adresse ordinaire telle quelle`() = runBlocking {
        assertEquals(
            listOf("https://x.com/Android"),
            LocalRssFetcher.discover("https://x.com/Android/status/123", resolveOnly = true).map { it.url }
        )
        assertEquals(
            listOf("https://exemple.fr/flux"),
            LocalRssFetcher.discover("https://exemple.fr/flux", resolveOnly = true).map { it.url }
        )
    }

    @Test fun `les publications deviennent des articles`() {
        val json = """
            {"code":200,"results":[
              {"type":"status","url":"https://x.com/Android/status/1","id":"1",
               "text":"Nouveauté : traduction en direct.\n\nDétails : https://goo.gle/x",
               "author":{"screen_name":"Android","name":"Android"},
               "created_timestamp":1796414929,
               "media":{"all":[{"type":"photo","url":"https://pbs.twimg.com/media/a.jpg",
                                "thumbnail_url":"https://pbs.twimg.com/media/a_small.jpg"}]}},
              {"type":"status","url":"https://x.com/Android/status/2","id":"2",
               "text":"Vidéo de démonstration",
               "author":{"screen_name":"Android","name":"Android"},
               "created_timestamp":1796414000,
               "media":{"all":[{"type":"video","url":"https://video.twimg.com/v.mp4",
                                "thumbnail_url":"https://pbs.twimg.com/media/b.jpg"}]}}
            ]}
        """.trimIndent()

        val res = xTimeline(json, "https://x.com/Android", 10)
        assertNull(res.error)
        assertEquals("Android (X)", res.title)
        assertEquals(2, res.articles.size)

        val first = res.articles[0]
        assertEquals("Nouveauté : traduction en direct.", first.title)
        assertEquals("Android", first.author)
        assertEquals("https://x.com/Android/status/1", first.url)
        assertEquals(1796414929_000L, first.published)
        assertEquals("https://pbs.twimg.com/media/a.jpg", first.imageUrl)
        val body = first.summary.orEmpty()
        assertTrue(body.contains("href=\"https://goo.gle/x\""))
        assertTrue(body.contains("<img src=\"https://pbs.twimg.com/media/a.jpg\">"))

        // Une vidéo ne donne jamais son .mp4 comme image.
        val second = res.articles[1]
        assertEquals("https://pbs.twimg.com/media/b.jpg", second.imageUrl)
    }

    @Test fun `la ponctuation qui suit une url reste dans le texte`() {
        val json = """{"code":200,"results":[
          {"type":"status","url":"https://x.com/a/status/1","id":"1",
           "text":"(voir https://exemple.fr/page).",
           "author":{"screen_name":"a","name":"A"},"created_timestamp":1}
        ]}"""
        val body = xTimeline(json, "f", 5).articles.single().summary.orEmpty()
        // L'URL est rognée du « ). » mais le texte le garde : il disparaissait avant.
        assertTrue(body.contains("href=\"https://exemple.fr/page\""))
        assertTrue(body.contains("</a>)."))
    }

    @Test fun `un compte inconnu ou vide rend une erreur`() {
        val unknown = xTimeline("""{"code":404,"message":"User not found","results":[]}""", "f", 5)
        assertNull(unknown.title)
        assertTrue(unknown.articles.isEmpty())
        assertEquals("compte X introuvable", unknown.error)

        val empty = xTimeline("""{"code":200,"results":[]}""", "f", 5)
        assertNotNull(empty.error)

        val broken = xTimeline("pas du json", "f", 5)
        assertEquals("réponse X illisible", broken.error)
    }

    @Test fun `le plafond de publications est respecte`() {
        val item = """{"type":"status","url":"https://x.com/a/status/1","id":"1","text":"x",
            "author":{"screen_name":"a","name":"A"},"created_timestamp":1}"""
        val json = """{"code":200,"results":[$item,$item,$item]}"""
        assertEquals(2, xTimeline(json, "f", 2).articles.size)
    }
}
