// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.pressia.data.local.Prefs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test

/** Réglages : un choix d'écran est bien écrit dans les préférences (donc conservé). */
class SettingsTest : AppTest() {

    @Test
    fun la_vue_choisie_est_ecrite_dans_les_preferences() {
        seedDefault()
        launch()
        clickInDrawer("Réglages")
        awaitText("Listes d'articles")
        clickText("Listes d'articles")
        awaitText("Vue des articles")

        compose.onNodeWithText("Vue des articles").performScrollTo()
        // Appui sémantique : après `performScrollTo`, la puce s'arrête au ras du bord bas, dans la
        // zone de geste système — un appui tactile y est pris par le système, pas par la puce.
        compose.onNodeWithText("Compacte")
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick)

        // Le choix passe par DataStore : c'est lui qui garantit la persistance.
        compose.waitUntil(5_000) {
            runBlocking { Prefs(ctx).flow(Prefs.VIEW_MODE, "list").first() } == "compact"
        }
        compose.onNodeWithText("Compacte").assertIsSelected()
    }

    @Test
    fun le_retour_d_une_sous_page_ramene_au_sommaire() {
        seedDefault()
        launch()
        clickInDrawer("Réglages")
        awaitText("Listes d'articles")
        clickText("Listes d'articles")
        awaitText("Vue des articles")

        pressBack()
        awaitDisplayed("Général")
        awaitNotDisplayed("Vue des articles")
    }
}
