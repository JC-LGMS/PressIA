// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.data.remote.LocalRssFetcher
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

/**
 * Dates d'un flux RSS local : un format non reconnu laisse `published = 0` au parsing ; le dépôt
 * lui donne ensuite la date de sa première synchronisation, conservée aux passes suivantes.
 */
class LocalFeedDateTest {

    private fun publishedOf(dateTag: String): Long {
        val xml = "<rss><channel><title>T</title><item>" +
            "<title>A</title><link>https://exemple.fr/a</link>" +
            "<pubDate>$dateTag</pubDate></item></channel></rss>"
        return LocalRssFetcher.parse(xml, "feed").single().published
    }

    private fun epoch(iso: String): Long = Instant.parse(iso).toEpochMilli()

    @Test fun `pubDate RFC 822 avec decalage horaire`() {
        assertEquals(
            epoch("2026-11-21T16:19:38Z"),
            publishedOf("Tue, 21 Nov 2026 16:19:38 +0000")
        )
    }

    @Test fun `pubDate RFC 822 avec fuseau GMT`() {
        assertEquals(
            epoch("2026-11-21T16:19:38Z"),
            publishedOf("Sat, 21 Nov 2026 16:19:38 GMT")
        )
    }

    @Test fun `date seule`() {
        assertEquals(epoch("2026-11-21T00:00:00Z"), publishedOf("2026-11-21"))
    }

    @Test fun `date ISO`() {
        assertEquals(epoch("2026-11-21T16:19:38Z"), publishedOf("2026-11-21T16:19:38Z"))
    }

    @Test fun `declaration xml respectee sans charset http`() {
        // Beaucoup de serveurs annoncent `text/xml` sans charset : la déclaration fait foi.
        val xml = """<?xml version="1.0" encoding="ISO-8859-1"?>
            <rss><channel><title>T</title><item><title>Café</title>
            <link>https://exemple.fr/a</link></item></channel></rss>"""
        val bytes = xml.toByteArray(java.nio.charset.Charset.forName("ISO-8859-1"))
        val decoded = LocalRssFetcher.decodeFeed(bytes, headerCharset = null)
        assertEquals("Café", LocalRssFetcher.parse(decoded, "feed").single().title)
    }

    @Test fun `liens et images relatifs resolus contre l url du flux`() {
        val xml = "<rss><channel><title>T</title><item><title>A</title>" +
            "<link>/article/1</link>" +
            "<enclosure url=\"/img/a.jpg\" type=\"image/jpeg\" />" +
            "</item></channel></rss>"
        val a = LocalRssFetcher.parse(xml, "https://exemple.fr/flux/rss.xml").single()
        assertEquals("https://exemple.fr/article/1", a.url)
        assertEquals("https://exemple.fr/img/a.jpg", a.imageUrl)
        // Sans URL de base exploitable (identifiant nu), la valeur reste telle quelle.
        assertEquals("/article/1", LocalRssFetcher.parse(xml, "feed").single().url)
    }
}
