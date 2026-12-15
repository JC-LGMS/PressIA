// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.data.Rule
import com.pressia.data.decodeRules
import com.pressia.data.encodeRules
import com.pressia.data.local.ArticleFlags
import com.pressia.data.local.ArticleEntity
import com.pressia.data.mergeIncomingArticle
import com.pressia.data.mergeRules
import com.pressia.data.ruleActionsLabel
import com.pressia.data.ruleSearchLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {

    private val regle = Rule(
        id = "r1", name = "Nvidia", query = "nvidia gpu", feedId = "feed/1",
        scopeLabel = "Next", withBody = true, markRead = true, star = true,
        highlight = true, notify = true, systemNotify = true, lastRunAt = 42L
    )

    @Test
    fun `les regles font l aller et retour en json`() {
        assertEquals(listOf(regle), decodeRules(encodeRules(listOf(regle))))
        assertTrue(decodeRules("").isEmpty())
        assertTrue(decodeRules("pas du json").isEmpty())
        // Une entrée sans identifiant ou sans requête ne peut rien faire : elle est écartée.
        assertTrue(decodeRules("[{\"n\":\"sans id\",\"q\":\"x\"},{\"i\":\"a\",\"q\":\"\"}]").isEmpty())
    }

    @Test
    fun `une regle ancienne reste active par defaut`() {
        val r = decodeRules("[{\"i\":\"a\",\"n\":\"x\",\"q\":\"mot\"}]").single()
        assertTrue(r.active)
        assertNull(r.feedId)
        assertEquals("Tous les articles", r.scopeLabel)
    }

    @Test
    fun `les resumes de la regle disent criteres et actions`() {
        assertEquals("« nvidia gpu » · Next · titre + texte", ruleSearchLabel(regle))
        assertEquals("Marquer lu · Favori · Surbrillance · Bandeau · Notifier", ruleActionsLabel(regle))
        // Bandeau et notification sont deux réglages distincts : chacun son libellé, et une règle
        // avec l'un seulement ne montre que celui-là.
        assertEquals("Bandeau", ruleActionsLabel(regle.copy(markRead = false, star = false, highlight = false, systemNotify = false)))
        assertEquals("Notifier", ruleActionsLabel(regle.copy(markRead = false, star = false, highlight = false, notify = false)))
        assertNull(ruleActionsLabel(regle.copy(markRead = false, star = false, highlight = false, notify = false, systemNotify = false)))
    }

    @Test
    fun `une regle sans notification systeme garde le defaut`() {
        val r = decodeRules("[{\"i\":\"a\",\"n\":\"x\",\"q\":\"mot\",\"o\":true}]").single()
        assertTrue("le bandeau reste lu", r.notify)
        assertTrue("pas de notification système par défaut", !r.systemNotify)
    }

    @Test
    fun `la fusion d une sauvegarde garde les regles locales`() {
        val locale = regle.copy(id = "local", name = "Locale")
        val sauvee = regle.copy(id = "r1", name = "Sauvegardée")
        val remplacee = regle.copy(id = "local", name = "Remplacée")
        // Une règle locale absente du fichier reste ; une même règle est remplacée par le fichier.
        assertEquals(
            listOf("Remplacée", "Sauvegardée"),
            mergeRules(listOf(locale), listOf(remplacee, sauvee)).map { it.name }
        )
    }

    @Test
    fun `la surbrillance survit a la resynchronisation`() {
        val prev = ArticleFlags(
            id = "a", starred = false, laterSaved = false, imageCached = false,
            highlighted = true
        )
        val incoming = ArticleEntity(id = "a", feedId = "f", title = "t")
        assertTrue(mergeIncomingArticle(incoming, prev, keepRead = false).highlighted)
    }
}
