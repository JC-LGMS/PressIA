// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.data.PressRepository
import com.pressia.data.Rule
import com.pressia.data.buildDatabase
import com.pressia.data.local.ArticleEntity
import com.pressia.data.local.Prefs
import com.pressia.data.local.SubscriptionEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Passe des règles sur une vraie base : c'est elle qui écrit (lu, favori, surbrillance) sur toute
 * la bibliothèque à chaque synchronisation, et elle n'était couverte par aucun test.
 */
class RulesApplyTest : AppTest() {

    @Test
    fun une_regle_surligne_ses_resultats_et_sa_suppression_les_efface() = runBlocking {
        val prefs = Prefs(ctx)
        val db = buildDatabase(ctx)
        val repo = PressRepository(ctx, db, prefs)
        val dao = db.dao()
        dao.upsertSubscriptions(listOf(SubscriptionEntity(id = "f1", title = "Flux")))
        dao.upsertArticles(
            listOf(
                ArticleEntity(id = "a1", feedId = "f1", title = "Nvidia annonce une carte", titleHash = "h1"),
                ArticleEntity(id = "a2", feedId = "f1", title = "Un autre sujet", titleHash = "h2")
            )
        )
        repo.saveRule(Rule(id = "r1", name = "Nvidia", query = "nvidia", highlight = true))
        repo.applyRules()
        val flags = dao.flagsOf(listOf("a1", "a2")).associateBy { it.id }
        assertTrue("l'article trouvé par la règle est surligné", flags.getValue("a1").highlighted)
        assertFalse("l'autre article ne l'est pas", flags.getValue("a2").highlighted)

        // La surbrillance est recalculée entièrement : supprimer la règle retire sa marque.
        repo.deleteRule("r1")
        repo.applyRules()
        val after = dao.flagsOf(listOf("a1", "a2")).associateBy { it.id }
        assertFalse("plus de règle, plus de surbrillance", after.getValue("a1").highlighted)
        db.close()
    }

    @Test
    fun recherche_non_lue_garde_les_favoris_mais_le_marquage_groupe_les_exclut() = runBlocking {
        val prefs = Prefs(ctx)
        val db = buildDatabase(ctx)
        val repo = PressRepository(ctx, db, prefs)
        val dao = db.dao()
        dao.upsertSubscriptions(listOf(SubscriptionEntity(id = "f1", title = "Flux")))
        dao.upsertArticles(
            listOf(
                ArticleEntity(id = "a1", feedId = "f1", title = "Alpha favori", starred = true),
                ArticleEntity(id = "a2", feedId = "f1", title = "Alpha simple")
            )
        )
        // L'œil « non-lus » de la recherche et le widget de règle voient le favori non lu.
        assertEquals(
            setOf("a1", "a2"),
            repo.search("alpha", null, null, unreadOnly = true).map { it.id }.toSet()
        )
        assertEquals(2, repo.searchCount("alpha", null, null, unreadOnly = true))
        // Le marquage de masse, lui, ne touche jamais le favori.
        val markable = repo.searchUnreadIds("alpha", null, null)
        assertEquals(listOf("a2"), markable)
        repo.markArticlesRead(markable)
        assertTrue("le favori reste non lu", dao.article("a1")?.unread == true)
        assertFalse("l'article ordinaire est lu", dao.article("a2")?.unread == true)
        db.close()
    }
}
