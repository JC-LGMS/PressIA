// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.ui.markdownText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Markdown léger du journal : `**gras**` et `` `code` `` rendus, marqueur orphelin laissé tel quel. */
class ChangelogMarkdownTest {

    @Test
    fun `gras et code retires du texte, plages signalees`() {
        val (text, ranges) = markdownText("Le relais `api.fxtwitter.com` rend **404** parfois")
        assertEquals("Le relais api.fxtwitter.com rend 404 parfois", text)
        assertEquals(2, ranges.size)
        assertEquals(10 until 27, ranges[0].first)
        assertTrue(ranges[0].second)
        assertEquals(33 until 36, ranges[1].first)
        assertTrue(!ranges[1].second)
    }

    @Test
    fun `marqueur sans fermeture reste en clair`() {
        assertEquals("un **gras inacheve", markdownText("un **gras inacheve").first)
        assertEquals("`code inacheve", markdownText("`code inacheve").first)
        assertTrue(markdownText("un **gras inacheve").second.isEmpty())
    }

    @Test
    fun `gras vide et plages successives`() {
        val (text, ranges) = markdownText("**a** puis `b` et ****")
        assertEquals("a puis b et ****", text)
        assertEquals(listOf(0 until 1, 7 until 8), ranges.map { it.first })
        assertEquals(listOf(false, true), ranges.map { it.second })
    }
}
