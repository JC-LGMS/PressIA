// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import org.junit.Test

/** Recherche locale : saisie, résultats, état conservé au retour. */
class SearchTest : AppTest() {

    @Test
    fun recherche_par_titre() {
        seedDefault()
        launch()

        clickInDrawer("Recherche")
        awaitText("Portée :", substring = true)

        searchField().performTextInput("Alpha")
        searchField().performImeAction()

        awaitText("1 résultat(s)", substring = true)
        compose.onNodeWithText("Alpha news").assertExists()
    }

    @Test
    fun une_recherche_sans_resultat_le_dit() {
        seedDefault()
        launch()

        clickInDrawer("Recherche")
        awaitText("Portée :", substring = true)

        searchField().performTextInput("Introuvable")
        searchField().performImeAction()

        awaitText("0 résultat(s)", substring = true)
    }

    @Test
    fun les_resultats_survivent_a_l_ouverture_d_un_article() {
        seedDefault()
        launch()
        clickInDrawer("Recherche")
        awaitText("Portée :", substring = true)

        searchField().performTextInput("Alpha")
        searchField().performImeAction()
        awaitText("1 résultat(s)", substring = true)

        clickText("Alpha news")
        awaitText("Le corps de l'article.")
        backArrow().performClick()

        // La requête et ses résultats vivent dans le ViewModel : le retour les retrouve.
        awaitText("1 résultat(s)", substring = true)
        compose.onNodeWithText("Alpha news").assertExists()
    }
}
