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
}
