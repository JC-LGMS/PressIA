// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Les quatre README décrivent la même structure (sections `##`, blocs de code) et se lient
 * mutuellement par leur sélecteur de langue.
 */
class ReadmeParityTest {

    private fun repo(): File {
        val parent = File("..")
        return if (File(parent, "README.md").isFile) parent else File(".")
    }

    private val names = listOf(
        "README.md", "README.en.md", "README.es.md", "README.de.md",
        "README.it.md", "README.pt.md"
    )

    @Test fun `les quatre readme ont la meme structure`() {
        val dir = repo()
        val files = names.map { File(dir, it) }
        files.forEach { assertTrue("README manquant : ${it.path}", it.isFile) }
        val sections = files.map { f -> f.readLines().count { it.startsWith("## ") } }
        val fences = files.map { f -> f.readLines().count { it.trimStart().startsWith("```") } }
        assertEquals("sections ## différentes : ${files.zip(sections)}", 1, sections.distinct().size)
        assertEquals("blocs de code différents : ${files.zip(fences)}", 1, fences.distinct().size)
    }

    @Test fun `chaque readme lie les trois autres`() {
        val dir = repo()
        for (name in names) {
            val text = File(dir, name).readText()
            for (other in names - name) {
                assertTrue("$name ne renvoie pas à $other", text.contains("($other)"))
            }
        }
    }
}
