package com.pressia

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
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
    fun balayage_vers_la_gauche_ouvre_l_article_plus_ancien() {
        openAlpha()

        // Seuil de l'écran : 120 px ; le geste traverse le paragraphe long.
        compose.onNodeWithText("assez longue", substring = true).performTouchInput {
            swipeLeft(startX = right - 20f, endX = 20f, durationMillis = 400)
        }
        awaitText("Beta news")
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
