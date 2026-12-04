// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import org.junit.Test

/** Listes d'articles : œil lu/non-lu, menu d'appui long, pagination, marquage groupé. */
class ListTest : AppTest() {

    @Test
    fun loeil_affiche_les_articles_lus() {
        seedDefault()
        launch()
        clickText("Tech")
        awaitText("Alpha news")

        // Un article lu n'apparaît pas tant que l'œil est fermé.
        compose.onNodeWithText("Epsilon lu").assertDoesNotExist()
        compose.onNodeWithContentDescription("afficher aussi les lus").performClick()
        awaitText("Epsilon lu")
    }

    @Test
    fun loeil_est_conserve_pour_le_flux() {
        seedDefault()
        launch()
        clickText("Tech")
        awaitText("Alpha news")
        compose.onNodeWithContentDescription("afficher aussi les lus").performClick()
        awaitText("Epsilon lu")

        // Retour à l'accueil puis réouverture : le choix de l'œil suit le périmètre.
        pressBack()
        awaitDisplayed("FluxTech")
        clickText("Tech")
        awaitText("Epsilon lu")
    }

    @Test
    fun appui_long_sur_un_dossier_ouvre_son_menu() {
        seedDefault()
        launch()

        compose.onNodeWithText("Tech").performTouchInput { longClick() }
        // Entrée propre au menu du dossier : absente de l'écran et du tiroir fermé.
        awaitDisplayed("Tout marquer comme lu")
    }

    @Test
    fun tout_marquer_lu_puis_annuler() {
        seedDefault()
        launch()
        clickText("Tech")
        awaitText("Alpha news")

        compose.onNodeWithContentDescription("tout marquer lu").performClick()
        // Les favoris ne passent jamais en lu : « Étoile news » reste, les autres partent.
        awaitAbsent("Alpha news")

        // L'annulation est proposée à la place du bouton, le temps de la page.
        awaitDisplayedDesc("annuler le marquage")
        compose.onNodeWithContentDescription("annuler le marquage").performClick()
        awaitText("Alpha news")
    }

    @Test
    fun la_liste_charge_la_page_suivante() {
        // 250 articles : la page initiale en compte 200, la suite arrive au défilement.
        seed(
            (1..250).map {
                Seed(
                    id = "p%03d".format(it),
                    title = "Article %03d".format(it),
                    feedId = "f2",
                    minutesAgo = it.toLong()
                )
            }
        )
        launch()
        clickText("FluxSolo")
        awaitText("Article 001")

        articleList().performScrollToIndex(199)
        // La page suivante n'existe pas encore : l'index 240 n'est atteignable qu'une fois chargée.
        compose.waitUntil(20_000) {
            runCatching { articleList().performScrollToIndex(240) }.isSuccess
        }
    }
}
