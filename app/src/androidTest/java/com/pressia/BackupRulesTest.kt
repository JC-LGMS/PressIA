// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.data.PressRepository
import com.pressia.data.Rule
import com.pressia.data.Sections
import com.pressia.data.buildDatabase
import com.pressia.data.decodeRules
import com.pressia.data.encodeRules
import com.pressia.data.exportJson
import com.pressia.data.importJson
import com.pressia.data.local.Prefs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Sauvegarde des règles : section dédiée, hors des options, fusion à l'import. */
class BackupRulesTest : AppTest() {

    @Test
    fun les_regles_ont_leur_section_et_fusionnent_a_l_import() = runBlocking {
        val prefs = Prefs(ctx)
        val db = buildDatabase(ctx)
        val repo = PressRepository(ctx, db, prefs)
        val fichier = Rule(id = "a", name = "Fichier", query = "alpha")
        prefs.set(Prefs.RULES, encodeRules(listOf(fichier)))

        val json = repo.exportJson(listOf(Sections.RULES), pretty = false)
        val root = JSONObject(json)
        assertTrue("le fichier doit porter la section rules", root.has(Sections.RULES))
        assertEquals("Fichier", root.getJSONArray(Sections.RULES).getJSONObject(0).getString("n"))

        // Les options ne doivent plus emporter les règles : le choix « Règles » serait décoratif.
        val options = repo.exportJson(listOf(Sections.PREFS), pretty = false)
        assertFalse(JSONObject(options).getJSONObject(Sections.PREFS).has("rules"))

        // Import : le fichier remplace la règle de même identifiant, la règle locale est conservée.
        prefs.set(
            Prefs.RULES,
            encodeRules(listOf(fichier.copy(name = "Locale"), Rule(id = "b", name = "Autre", query = "beta")))
        )
        val report = repo.importJson(json, listOf(Sections.RULES))
        assertEquals(1, report.rules)
        assertEquals(
            listOf("Fichier", "Autre"),
            decodeRules(prefs.data.first()[Prefs.RULES]).map { it.name }
        )
        db.close()
    }
}
