// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import org.junit.Test

/** Navigation réelle (MainActivity) : fond de pile, retour système, tiroir, écrans utilitaires. */
class NavigationTest : AppTest() {

    @Test
    fun accueil_montre_les_dossiers_et_les_flux() {
        seedDefault()
        launch()
        compose.onNodeWithText("Tech").assertExists()
        compose.onNodeWithText("FluxTech").assertExists()
        compose.onNodeWithText("FluxSolo").assertExists()
    }

    @Test
    fun dossier_puis_article_puis_les_deux_retours() {
        seedDefault()
        launch()

        clickText("Tech")
        awaitText("Alpha news")
        clickText("Alpha news")
        awaitText("Le corps de l'article.")

        // Flèche de la barre : retour à la liste du dossier, pas à l'accueil.
        backArrow().performClick()
        awaitText("Beta news")
        awaitAbsentDesc("retour")

        // Retour système depuis la liste : la page d'accueil configurée (ici « Accueil »).
        // « FluxTech » n'existe que sur l'accueil : un libellé du tiroir ne prouverait rien.
        pressBack()
        awaitDisplayed("FluxTech")
    }

    @Test
    fun retour_depuis_reglages_revient_a_l_article() {
        seedDefault()
        launch()
        clickText("Tech")
        awaitText("Alpha news")
        clickText("Alpha news")
        awaitText("Le corps de l'article.")

        // L'article est sous l'écran utilitaire : le retour doit le retrouver tel quel.
        clickInDrawer("Réglages")
        awaitText("Listes d'articles")
        pressBack()

        awaitText("Le corps de l'article.")
        backArrow().assertExists()
    }

    @Test
    fun favoris_puis_retour_revient_a_l_accueil() {
        seedDefault()
        launch()

        clickInDrawer("Favoris")
        awaitText("Étoile news")

        pressBack()
        awaitNotDisplayed("Étoile news")
        awaitDisplayed("FluxTech")
    }

    @Test
    fun article_ouvert_depuis_les_favoris_revient_aux_favoris() {
        seedDefault()
        launch()
        clickInDrawer("Favoris")
        awaitText("Étoile news")

        clickText("Étoile news")
        awaitText("Le corps de l'article.")
        backArrow().performClick()

        // Retour sur Favoris (contenu réel de la pile), pas sur la liste du flux.
        awaitText("Étoile news")
        awaitAbsentDesc("retour")
        pressBack()
        awaitDisplayed("FluxTech")
    }

    @Test
    fun reglages_depuis_une_liste_puis_retour() {
        seedDefault()
        launch()
        clickText("Tech")
        awaitText("Alpha news")

        clickInDrawer("Réglages")
        awaitText("Listes d'articles")

        pressBack()
        awaitText("Alpha news")
    }

    @Test
    fun le_tiroir_se_ferme_par_retour_sans_quitter_l_ecran() {
        seedDefault()
        launch()

        openDrawer()
        pressBack()
        // Le tiroir est refermé (son en-tête quitte l'écran) et l'accueil n'a pas bougé.
        awaitNotDisplayed("PressIA")
        awaitDisplayed("FluxTech")
    }

    @Test
    fun le_geste_de_bord_ouvre_le_tiroir() {
        seedDefault()
        launch()

        // Le tiroir s'ouvre par un glissement horizontal (racine `anchoredDraggable`), démarré ici
        // au bord gauche comme le ferait un pouce.
        compose.onRoot().performTouchInput {
            swipe(Offset(2f, centerY), Offset(width * 0.75f, centerY), durationMillis = 300)
        }
        awaitDisplayed("Réglages")
    }
}
