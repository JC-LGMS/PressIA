// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import com.pressia.data.local.Prefs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Écran article : rendu des blocs, sélection, gestes et visionneuse d'image. */
class ArticleTest : AppTest() {

    private fun openAlpha() {
        seedDefault()
        launch()
        clickText("Tech")
        awaitText("Alpha news")
        clickText("Alpha news")
        awaitText("Le corps de l'article.")
    }

    @Test
    fun les_blocs_du_corps_sont_rendus() {
        openAlpha()

        // Titre de section, cellule de tableau, texte nu au premier niveau, iframe non vidéo.
        compose.onNodeWithText("Titre de section").assertExists()
        compose.onNodeWithText("Cellule").assertExists()
        compose.onNodeWithText("Texte nu au premier niveau.").assertExists()
        compose.onNodeWithText("Carte intégrée").assertExists()
    }

    @Test
    fun appui_long_ouvre_le_menu_de_selection() {
        openAlpha()

        compose.onNodeWithText("Le corps de l'article.").performTouchInput { longClick() }
        compose.waitUntil(10_000) {
            runCatching {
                compose.onAllNodesWithText("Rechercher dans l'application").onFirst().assertIsDisplayed()
            }.isSuccess
        }
    }

    @Test
    fun rechercher_dans_l_application_lance_la_recherche_avec_la_selection() {
        openAlpha()

        compose.onNodeWithText("Le corps de l'article.").performTouchInput { longClick() }
        compose.waitUntil(10_000) {
            runCatching {
                compose.onAllNodesWithText("Rechercher dans l'application").onFirst().assertIsDisplayed()
            }.isSuccess
        }
        compose.onAllNodesWithText("Rechercher dans l'application").onFirst().performClick()

        // L'écran Recherche s'ouvre et la requête part : la ligne de résultats n'apparaît
        // qu'après une recherche réellement exécutée. Avant le correctif, la préparation de la
        // portée vidait la requête et rien n'était lancé.
        awaitText("résultat", substring = true)
        val field = compose.onAllNodes(hasSetTextAction()).onFirst().fetchSemanticsNode()
        val text = field.config.getOrNull(SemanticsProperties.EditableText)?.text.orEmpty()
        assertTrue("le champ de recherche doit porter la sélection, pas être vide", text.length >= 2)
    }

    @Test
    fun le_menu_de_selection_se_ferme_a_l_appui_a_cote() {
        openAlpha()

        compose.onNodeWithText("Le corps de l'article.").performTouchInput { longClick() }
        compose.waitUntil(10_000) { exists("Copier") }
        // Le voile couvre la zone : un appui loin du menu le referme (et retire la sélection,
        // sans quoi Compose le rouvrirait aussitôt). Le titre est en haut, le menu au milieu.
        compose.onNodeWithText("Alpha news").performTouchInput { click() }
        compose.waitUntil(10_000) { !exists("Copier") }
    }

    /**
     * Le même geste dans le champ de recherche de l'À propos : sa sélection n'est pas celle de la
     * zone, donc la retirer ne la ferme pas — sans le délai de garde du fournisseur, Compose
     * redemandait le menu et il ne se fermait plus ni par appui à côté ni par Retour.
     */
    @Test
    fun le_menu_de_selection_se_ferme_dans_un_champ_editable() {
        seedDefault()
        launch()
        openDrawer()
        clickText("À propos")
        awaitDisplayed("Fonctionnalités et règles")

        val field = searchField()
        field.performClick()
        field.performTextInput("menu")
        field.performTouchInput { longClick(Offset(width * 0.15f, centerY)) }
        compose.waitUntil(10_000) { exists("Copier") }

        // Appui dans le champ, à l'écart du menu (posé à gauche, centré sur la sélection).
        field.performTouchInput { click(Offset(width * 0.9f, centerY)) }
        compose.waitUntil(10_000) { !exists("Copier") }
    }

    @Test
    fun balayage_vers_la_gauche_ouvre_l_article_plus_ancien() {
        openAlpha()

        // Seuil de l'écran : 120 px ; le geste traverse le paragraphe long.
        compose.onNodeWithText("assez longue", substring = true).performTouchInput {
            swipeLeft(startX = right - 20f, endX = 20f, durationMillis = 400)
        }
        awaitText("Beta news")
    }

    @Test
    fun balayage_sans_voisin_annonce_le_retour_et_revient_au_flux() {
        // Deux articles seulement : après le premier balayage, Beta est le dernier du flux.
        seed(
            listOf(
                Seed("a1", "Alpha news", minutesAgo = 10),
                Seed("a2", "Beta news", minutesAgo = 20)
            )
        )
        launch()
        clickText("Tech")
        awaitText("Alpha news")
        clickText("Alpha news")
        awaitText("Le corps de l'article.")
        compose.onNodeWithText("assez longue", substring = true).performTouchInput {
            swipeLeft(startX = right - 20f, endX = 20f, durationMillis = 400)
        }
        awaitText("Beta news")

        // Beta est le dernier article : le geste ne mène nulle part, il ramène au flux. Il doit
        // donc s'annoncer comme tel (icône de retour, pas un chevron « article suivant ») tout en
        // suivant le doigt comme un vrai changement d'article.
        compose.onNodeWithText("assez longue", substring = true).performTouchInput {
            down(center)
            moveBy(androidx.compose.ui.geometry.Offset(-150f, 0f))
        }
        awaitDisplayedDesc("retour à la liste")
        compose.onNodeWithText("assez longue", substring = true).performTouchInput { up() }

        compose.waitUntil(10_000) { runCatching { articleList().assertIsDisplayed() }.isSuccess }
        awaitAbsent("Le corps de l'article.")
    }

    @Test
    fun balayage_vers_la_droite_revient_a_l_article_plus_recent() {
        openAlpha()

        compose.onNodeWithText("assez longue", substring = true).performTouchInput {
            swipeLeft(startX = right - 20f, endX = 20f, durationMillis = 400)
        }
        awaitText("Beta news")

        compose.onNodeWithText("assez longue", substring = true).performTouchInput {
            swipeRight(startX = 20f, endX = right - 20f, durationMillis = 400)
        }
        awaitText("Alpha news")
    }

    /**
     * Double appui sur un nœud de l'article, puis vérification que l'action réglée (« marquer
     * lu ») a bien inversé l'icône de la barre — sa description suit l'état lu/non lu, dont le
     * point de départ dépend de l'ouverture (un article ouvert est marqué lu).
     */
    private fun doubleTapAndExpectReadToggle(node: androidx.compose.ui.test.SemanticsNodeInteraction) {
        val wasUnread = compose.onAllNodesWithContentDescription("marquer lu")
            .fetchSemanticsNodes().isNotEmpty()
        node.performTouchInput {
            click()
            advanceEventTime(120) // dans la fenêtre de 300 ms du double appui
            click()
        }
        awaitDisplayedDesc(if (wasUnread) "marquer non lu" else "marquer lu")
    }

    @Test
    fun double_appui_declenche_l_action_sans_selectionner_un_mot() {
        // L'action par défaut (Readability) sortirait sur le réseau de l'article amorcé : on la
        // remplace par « marquer lu », dont l'icône de la barre dit l'état (« marquer non lu »).
        seedDefault()
        runBlocking { Prefs(ctx).setByName("double_tap_action", "read") }
        launch()
        clickText("Tech")
        awaitText("Alpha news")
        clickText("Alpha news")
        awaitText("Le corps de l'article.")

        doubleTapAndExpectReadToggle(compose.onNodeWithText("Le corps de l'article."))
        // Compose 1.12 prenait ce second appui pour sélectionner le mot : son menu remplaçait
        // l'action.
        assertFalse("le menu de sélection s'est ouvert", exists("Copier"))
    }

    @Test
    fun double_appui_sur_une_image_garde_l_action_sans_visionneuse() {
        seed(listOf(Seed("i1", "Article image", imageUrl = startImageServer())))
        runBlocking { Prefs(ctx).setByName("double_tap_action", "read") }
        launch()
        clickText("Tech")
        awaitText("Article image")
        clickText("Article image")
        awaitText("Le corps de l'article.")
        compose.waitUntil(30_000) {
            runCatching {
                compose.onNodeWithTag("articleImage").fetchSemanticsNode().size.height > 0
            }.getOrDefault(false)
        }

        doubleTapAndExpectReadToggle(compose.onNodeWithTag("articleImage"))
        // Le second appui est consommé : `combinedClickable` ne voit qu'un appui simple et
        // ouvrirait la visionneuse par-dessus l'action. Laisse passer le délai du double appui.
        Thread.sleep(1_000)
        assertFalse(
            "la visionneuse s'est ouverte",
            compose.onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun le_menu_plus_d_actions_porte_les_actions_hors_barre() {
        seedDefault()
        // Choix explicite (different de l'ancien defaut migre au demarrage) : Recherche quitte la
        // barre et part dans le menu, avec Readability et Instapaper.
        runBlocking { Prefs(ctx).setByName("article_actions", "star,read") }
        launch()
        clickText("Tech")
        awaitText("Alpha news")
        clickText("Alpha news")
        awaitText("Le corps de l'article.")

        awaitDisplayedDesc("plus d'actions")
        compose.onAllNodesWithContentDescription("plus d'actions").onFirst().performClick()
        awaitText("Recherche")
        awaitText("Readability")
        awaitText("Instapaper")

        // L'action du menu s'execute bien (ouvre l'ecran Recherche sur le flux de l'article).
        clickText("Recherche")
        awaitText("Portée :", substring = true)
        awaitAbsent("Le corps de l'article.")
    }

    @Test
    fun limage_ouvre_la_visionneuse_et_un_appui_la_ferme() {
        // Image locale réelle (file://) : pas de réseau, et une taille qui rend l'appui possible.
        seed(
            listOf(
                Seed(
                    "i1",
                    "Article image",
                    imageUrl = startImageServer()
                )
            )
        )
        launch()
        clickText("Tech")
        awaitText("Article image")
        clickText("Article image")
        awaitText("Le corps de l'article.")

        // L'image n'a une taille qu'une fois le PNG reçu : un appui avant ne viserait rien.
        compose.waitUntil(10_000) {
            runCatching {
                compose.onNodeWithTag("articleImage").fetchSemanticsNode().size.height > 0
            }.getOrDefault(false)
        }
        compose.onNodeWithTag("articleImage").performClick()
        compose.waitUntil(10_000) { compose.onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty() }

        // Un appui sur l'image plein écran ferme la visionneuse, pas l'article.
        compose.onNodeWithTag("viewerImage").performClick()
        compose.waitUntil(10_000) { compose.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty() }
        awaitText("Le corps de l'article.")
    }
}
