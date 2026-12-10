// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import org.junit.Test

/** Règles de recherche : création depuis l'écran Recherche, page Règles, lancement, suppression. */
class RulesScreenTest : AppTest() {

    /** Champ de la modale de règle (le champ de recherche, derrière, est hors du dialogue). */
    private fun ruleNameField() =
        compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog()))

    private fun dialogConfirm(text: String) =
        compose.onNode(hasText(text) and hasAnyAncestor(isDialog()))

    @Test
    fun une_regle_se_cree_depuis_la_recherche_puis_se_supprime() {
        seedDefault()
        launch()

        clickInDrawer("Recherche")
        awaitText("Portée :", substring = true)
        searchField().performTextInput("Alpha")
        searchField().performImeAction()
        awaitText("1 résultat(s)", substring = true)

        // La modale fige les critères de la recherche en cours.
        clickText("Règle")
        awaitText("Nouvelle règle")
        awaitText("« Alpha » · Tous les articles · titre seul")

        ruleNameField().performClick()
        ruleNameField().performTextReplacement("News")
        clickText("Les mettre en surbrillance")
        dialogConfirm("Enregistrer").performClick()
        awaitAbsent("Nouvelle règle")

        // La règle apparaît sur sa page, avec ses critères et son action.
        clickInDrawer("Règles")
        awaitText("News")
        awaitText("« Alpha » · Tous les articles · titre seul", substring = true)
        awaitText("Surbrillance", substring = true)

        // « Rechercher » ouvre l'écran Recherche paramétré et relance la recherche.
        clickText("Rechercher")
        awaitText("1 résultat(s)", substring = true)
        compose.onNodeWithText("Alpha news").assertExists()

        // Suppression : confirmée, puis la page revient à son état vide.
        clickInDrawer("Règles")
        awaitText("News")
        compose.onNodeWithContentDescription("supprimer la règle").performClick()
        awaitText("Supprimer la règle ?")
        clickText("Supprimer")
        awaitText("Aucune règle pour le moment.")
    }

    @Test
    fun une_regle_se_modifie_depuis_la_page_regles() {
        seedDefault()
        launch()

        clickInDrawer("Recherche")
        awaitText("Portée :", substring = true)
        searchField().performTextInput("Alpha")
        searchField().performImeAction()
        awaitText("1 résultat(s)", substring = true)
        clickText("Règle")
        awaitText("Nouvelle règle")
        ruleNameField().performClick()
        ruleNameField().performTextReplacement("News")
        dialogConfirm("Enregistrer").performClick()
        awaitAbsent("Nouvelle règle")

        // « Modifier » revient sur la recherche paramétrée, avec la règle en cours de modification.
        clickInDrawer("Règles")
        awaitText("News")
        clickText("Modifier")
        awaitText("Modification de la règle « News »")
        clickText("Enregistrer")
        awaitText("Modifier la règle")
        ruleNameField().performTextReplacement("News v2")
        dialogConfirm("Enregistrer").performClick()
        awaitAbsent("Modifier la règle")

        clickInDrawer("Règles")
        awaitText("News v2")
    }
}
