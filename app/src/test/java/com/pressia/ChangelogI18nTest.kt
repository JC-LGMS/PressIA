// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.ui.changelog
import com.pressia.ui.changelogHistory
import com.pressia.ui.changelogKey
import com.pressia.ui.changelogTranslation
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Le journal est traduit entièrement : chaque entrée (version courante et historique) doit
 * avoir son titre et son détail dans les trois langues. Une entrée ajoutée sans traduction
 * retombe silencieusement en français ; ce test le dit.
 */
class ChangelogI18nTest {

    @Test
    fun `chaque entree du journal a ses cinq traductions`() {
        val items = changelog().flatMap { it.items } + changelogHistory()
        assertTrue("journal vide", items.isNotEmpty())
        val missing = ArrayList<String>()
        for (item in items) {
            val key = changelogKey(item.date, item.time, item.title)
            for (lang in SUPPORTED_LANGUAGES.filter { it != "fr" }) {
                val t = changelogTranslation(key, lang)
                if (t == null) {
                    missing += "${item.date} $lang (absente) : ${item.title}"
                } else if (t.title.isBlank()) {
                    missing += "${item.date} $lang (titre vide) : ${item.title}"
                } else if (!item.detail.isNullOrBlank() && t.detail.isBlank()) {
                    missing += "${item.date} $lang (détail vide) : ${item.title}"
                }
            }
        }
        assertTrue(
            "traductions manquantes :\n" + missing.take(25).joinToString("\n"),
            missing.isEmpty()
        )
    }

    /**
     * Une traduction abrégée ne se voit pas : le test ci-dessus ne lit que la présence. Le nombre
     * de puces `- ` du détail doit donc suivre le français (l'anglais de la 1.56 en manquait trois).
     */
    @Test
    fun `la structure des details suit le francais`() {
        val items = changelog().flatMap { it.items } + changelogHistory()
        val mismatched = ArrayList<String>()
        for (item in items) {
            val expected = bullets(item.detail)
            if (expected == 0) continue
            val key = changelogKey(item.date, item.time, item.title)
            for (lang in SUPPORTED_LANGUAGES.filter { it != "fr" }) {
                val t = changelogTranslation(key, lang) ?: continue
                val got = bullets(t.detail)
                if (got != expected) mismatched += "${item.date} $lang : $got puces au lieu de $expected (${item.title})"
            }
        }
        assertTrue(
            "détails abrégés :\n" + mismatched.take(25).joinToString("\n"),
            mismatched.isEmpty()
        )
    }

    private fun bullets(detail: String?): Int =
        detail.orEmpty().lineSequence().count { it.trimStart().startsWith("- ") }
}
