// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.data.favScopeArg
import com.pressia.data.serviceLabel
import com.pressia.data.remote.autoReadAgeMs
import com.pressia.data.remote.minifluxAuth
import com.pressia.data.remote.minifluxBaseUrl
import com.pressia.data.remote.minifluxIsCleartext
import com.pressia.data.remote.minifluxLocalId
import com.pressia.data.remote.minifluxPrefix
import com.pressia.data.remote.minifluxRemoteId
import com.pressia.data.remote.minifluxToken
import com.pressia.data.remote.newsBlurAuth
import com.pressia.data.remote.newsBlurDateMs
import com.pressia.data.remote.newsBlurFeedFolders
import com.pressia.data.remote.newsBlurFolders
import com.pressia.data.remote.newsBlurHashList
import com.pressia.data.remote.newsBlurLocalId
import com.pressia.data.remote.newsBlurRemoteId
import com.pressia.data.remote.newsBlurSessionCookie
import com.pressia.data.remote.newsBlurToken
import com.pressia.data.remote.parseRfc3339Ms
import com.pressia.data.remote.providerUsesSaved
import com.pressia.data.remote.renamedFolderId
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Miniflux et NewsBlur : règles pures (jetons, identifiants, dossiers, dates). */
class RemoteServicesTest {

    @Test fun `miniflux adresse du serveur et jeton du compte`() {
        assertEquals("https://miniflux.exemple.org", minifluxBaseUrl("miniflux.exemple.org"))
        assertEquals("https://miniflux.exemple.org", minifluxBaseUrl("https://miniflux.exemple.org/"))
        assertEquals("https://miniflux.exemple.org", minifluxBaseUrl("https://miniflux.exemple.org/v1/"))
        assertEquals("http://10.0.2.2:8899/miniflux", minifluxBaseUrl("http://10.0.2.2:8899/miniflux/v1"))
        assertEquals("", minifluxBaseUrl("ftp://miniflux.exemple.org"))
        assertEquals("", minifluxBaseUrl("   "))
        assertTrue(minifluxIsCleartext("http://miniflux.exemple.org"))
        assertFalse(minifluxIsCleartext("miniflux.exemple.org"))

        val stored = minifluxToken("miniflux.exemple.org/", "7", "cle-123")
        assertEquals("miniflux|https://miniflux.exemple.org|7|cle-123", stored)
        assertEquals("https://miniflux.exemple.org", minifluxAuth(stored)?.baseUrl)
        assertEquals("7", minifluxAuth(stored)?.userId)
        assertEquals("cle-123", minifluxAuth(stored)?.apiKey)
        assertNull(minifluxAuth("newsblur|7|sess"))
        assertNull(minifluxAuth("miniflux|https://miniflux.exemple.org|7|"))
    }

    @Test fun `miniflux identifiants locaux prefixes par serveur et utilisateur`() {
        val p = minifluxPrefix("miniflux.exemple.org", "7")
        assertTrue(p.startsWith("mf:"))
        val local = minifluxLocalId("https://miniflux.exemple.org", "7", "42")
        assertEquals("42", minifluxRemoteId(p, local))
        assertNotEquals(p, minifluxPrefix("miniflux.exemple.org", "8"))
        assertNotEquals(p, minifluxPrefix("autre.exemple.org", "7"))
    }

    @Test fun `miniflux dates rfc 3339`() {
        val utc = parseRfc3339Ms("2026-12-01T10:00:00Z")
        assertTrue(utc > 0L)
        assertEquals(utc, parseRfc3339Ms("2026-12-01T11:00:00+01:00"))
        assertEquals(0L, parseRfc3339Ms(""))
        assertEquals(0L, parseRfc3339Ms("pas une date"))
    }

    @Test fun `newsblur jeton et cookie de session`() {
        val stored = newsBlurToken("42", "session-abc")
        assertEquals("newsblur|42|session-abc", stored)
        assertEquals("42", newsBlurAuth(stored)?.userId)
        assertEquals("session-abc", newsBlurAuth(stored)?.sessionId)
        assertNull(newsBlurAuth("miniflux|https://x|7|cle"))
        assertNull(newsBlurAuth("newsblur|42|"))

        assertEquals(
            "abc123",
            newsBlurSessionCookie(listOf("csrftoken=x; Path=/", "newsblur_sessionid=abc123; Path=/; HttpOnly"))
        )
        assertNull(newsBlurSessionCookie(listOf("csrftoken=x; Path=/")))
    }

    @Test fun `newsblur identifiants locaux et renommage de dossier`() {
        val local = newsBlurLocalId("42", "12:hash")
        assertEquals("nb:42:12:hash", local)
        assertEquals("12:hash", newsBlurRemoteId("42", local))
        assertEquals("nb:42:Tech", newsBlurLocalId("42", "Tech"))
        assertEquals("nb:42:Actu", renamedFolderId("newsblur", "nb:42:Tech", "Tech", "Actu"))
        assertEquals("nb:42:A:B", renamedFolderId("newsblur", "nb:42:Tech", "Tech", "A:B"))
        assertEquals("mf:0123abcd:9", renamedFolderId("miniflux", "mf:0123abcd:9", "Tech", "Actu"))
    }

    @Test fun `newsblur dossiers ramenes au premier niveau`() {
        val tree = Json.parseToJsonElement("""[{"Tech":[12,{"Mobile":[34]}]},{"News":[56]}]""")
        assertEquals(listOf("Tech" to setOf(12L, 34L), "News" to setOf(56L)), newsBlurFolders(tree))
        assertEquals(mapOf(12L to "Tech", 34L to "Tech", 56L to "News"), newsBlurFeedFolders(tree))
        assertTrue(newsBlurFolders(null).isEmpty())
    }

    @Test fun `newsblur hashes en liste ou groupes par flux`() {
        assertEquals(
            listOf("1:a", "2:b"),
            newsBlurHashList(Json.parseToJsonElement("""["1:a","2:b"]"""))
        )
        assertEquals(
            listOf("1:a", "1:b", "2:c"),
            newsBlurHashList(Json.parseToJsonElement("""{"1":["1:a","1:b"],"2":["2:c"]}"""))
        )
        assertTrue(newsBlurHashList(null).isEmpty())
    }

    @Test fun `newsblur dates en secondes ou en texte`() {
        assertEquals(1_700_000_000_000L, newsBlurDateMs(1_700_000_000L, null))
        val text = newsBlurDateMs(null, "2026-12-01 10:00:00")
        assertEquals(parseRfc3339Ms("2026-12-01T10:00:00Z"), text)
        assertEquals(0L, newsBlurDateMs(null, "illisible"))
    }

    @Test fun `miniflux et newsblur sont des agregateurs a part entiere`() {
        assertEquals("Miniflux", serviceLabel("miniflux"))
        assertEquals("NewsBlur", serviceLabel("newsblur"))
        assertTrue(providerUsesSaved("miniflux"))
        assertTrue(providerUsesSaved("newsblur#1f526b58"))
        assertNull(autoReadAgeMs("miniflux"))
        assertNull(autoReadAgeMs("newsblur"))
        assertEquals("later_mf", favScopeArg("later_mf"))
        assertEquals("later_nb", favScopeArg("later_nb"))
    }
}
