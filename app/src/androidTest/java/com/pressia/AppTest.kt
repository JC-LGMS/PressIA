// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import android.content.Context
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.pressia.data.buildDatabase
import com.pressia.data.local.ArticleEntity
import com.pressia.data.local.CategoryEntity
import com.pressia.data.local.Prefs
import com.pressia.data.local.SubscriptionEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule

/** Un article à amorcer en base. */
data class Seed(
    val id: String,
    val title: String,
    val feedId: String = "f1",
    val minutesAgo: Long = 0,
    val unread: Boolean = true,
    val starred: Boolean = false,
    val imageUrl: String? = null,
    val content: String? = BODY
)

/** Corps d'article commun : chaque bloc y est reconnaissable (titre, tableau, div nu, iframe). */
const val BODY = """
    <h3>Titre de section</h3>
    <p>Le corps de l'article.</p>
    <p>Un <strong>mot gras</strong> et un <a href="https://example.com/lien">lien</a> dans une
    phrase assez longue pour que le corps du flux soit reconnu comme un vrai article et non
    comme un simple extrait : c'est la longueur du texte qui en décide, et un texte trop court
    retomberait sur le résumé du flux.</p>
    <table><tr><th>Colonne</th></tr><tr><td>Cellule</td></tr></table>
    Texte nu au premier niveau.
    <iframe src="https://example.com/carte" title="Carte intégrée"></iframe>
"""

/**
 * Socle des tests instrumentés : base et préférences remises à zéro avant chaque test, données de
 * test amorcées **avant** le lancement de l'activité (la base et DataStore sont ceux de
 * l'application : `Locator` n'a pas de point d'injection, on amorce donc le vrai dépôt).
 */
abstract class AppTest {
    @get:Rule
    val compose: ComposeTestRule = createEmptyComposeRule()

    protected val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private var scenario: ActivityScenario<MainActivity>? = null
    private var previousDefaultLocale: java.util.Locale? = null
    private var imageServer: java.net.ServerSocket? = null

    @Before
    fun resetApp() {
        // Les assertions de texte sont en français : la langue de l'application est épinglée,
        // sinon elles dépendent de la langue de l'émulateur.
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            ctx.getSystemService(android.app.LocaleManager::class.java)
                .applicationLocales = android.os.LocaleList.forLanguageTags("fr")
        } else {
            previousDefaultLocale = java.util.Locale.getDefault()
            @Suppress("DEPRECATION")
            java.util.Locale.setDefault(java.util.Locale.FRANCE)
            com.pressia.AppLanguage.apply(ctx, "fr")
        }
        buildDatabase(ctx).apply { clearAllTables(); close() }
        runBlocking {
            val p = Prefs(ctx)
            // Manuel : aucune synchro ne part au lancement (les tests n'ont ni compte ni réseau).
            p.setByName("sync_interval_min", 0)
            p.setByName("home_screen", "subs")
            p.setByName("view_mode", "list")
            p.setByName("open_mode", "internal")
            // Pas de rétention : les articles Amorçés ne doivent pas être purgés.
            p.setByName("history_months", 0)
            // Quota par flux remis au défaut : un test qui l'élargit (concurrence) le laisserait
            // sinon aux suivants, qui ne verraient plus la purge par quota.
            p.setByName("max_items", 1000)
            p.setByName("images_offline", false)
            // Synchro récente et rappel de sauvegarde écarté : ni bandeau ni modale au démarrage.
            p.set(Prefs.LAST_SYNC_AT, System.currentTimeMillis())
            p.set(Prefs.BACKUP_NUDGE_AT, System.currentTimeMillis())
            // L'œil lu/non-lu est mémorisé par périmètre dans DataStore : d'un test à l'autre,
            // un choix laissé ouvert fausserait celui du suivant.
            p.set(Prefs.UNREAD_ONLY_BY_FEED, "")
            p.set(Prefs.SEARCH_UNREAD_ONLY, false)
            // Règles de recherche : elles survivent à la base et s'appliqueraient au test suivant.
            p.set(Prefs.RULES, "")
            // Files de restauration (favoris et lus d'une sauvegarde) : un test de sauvegarde les
            // laisse remplies avec des identifiants (« a1 ») qui existent aussi dans les jeux de
            // test suivants - « Alpha news » se retrouvait marqué lu par une restauration d'un
            // autre test, et disparaissait de la liste des non-lus.
            p.set(Prefs.RESTORED_STARRED, "")
            p.set(Prefs.RESTORED_READ, "")
            // Registre des comptes et son miroir : un faux compte laissé par un test de
            // sauvegarde faisait tenter une synchronisation réseau à **tous** les tests
            // suivants, avec des lenteurs qui faisaient expirer leurs attentes.
            p.set(Prefs.ACCOUNTS, "")
            p.set(Prefs.PROVIDER, "local")
            p.set(Prefs.TOKEN, "")
            p.set(Prefs.EXPIRED_ACCOUNTS, "")
        }
    }

    @After
    fun closeActivity() {
        scenario?.close()
        scenario = null
        imageServer?.close()
        imageServer = null
        // Ne pas laisser la locale française aux tests suivants (API < 33 seulement).
        previousDefaultLocale?.let {
            @Suppress("DEPRECATION")
            java.util.Locale.setDefault(it)
        }
        previousDefaultLocale = null
    }

    // ---------------------------------------------------------------- amorçage

    /** Deux flux (dont un dans le dossier « Tech »), cinq articles, un lu et un favori. */
    fun seedDefault() = seed(
        listOf(
            Seed("a1", "Alpha news", minutesAgo = 10),
            Seed("a2", "Beta news", minutesAgo = 20),
            Seed("a3", "Gamma news", minutesAgo = 30),
            Seed("a4", "Delta news", feedId = "f2", minutesAgo = 40),
            Seed("a5", "Epsilon lu", minutesAgo = 50, unread = false),
            Seed("a6", "Étoile news", minutesAgo = 5, starred = true)
        )
    )

    /** Sert un petit PNG en HTTP sur la boucle locale : le rendu n'accepte que les URL http(s). */
    fun startImageServer(): String {
        val bytes = java.io.ByteArrayOutputStream().also { out ->
            val bmp = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
            bmp.eraseColor(android.graphics.Color.RED)
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }.toByteArray()
        val server = java.net.ServerSocket(0, 2, java.net.InetAddress.getByName("127.0.0.1"))
        imageServer = server
        Thread {
            runCatching {
                while (!server.isClosed) {
                    server.accept().use { s ->
                        val out = s.getOutputStream()
                        out.write(
                            ("HTTP/1.1 200 OK\r\nContent-Type: image/png\r\n" +
                                "Content-Length: ${bytes.size}\r\nConnection: close\r\n\r\n").toByteArray()
                        )
                        out.write(bytes)
                        out.flush()
                    }
                }
            }
        }.apply { isDaemon = true }.start()
        return "http://127.0.0.1:${server.localPort}/image.png"
    }

    fun seed(articles: List<Seed>, folder: Boolean = true) {
        val db = buildDatabase(ctx)
        val now = System.currentTimeMillis()
        runBlocking {
            val dao = db.dao()
            dao.upsertCategories(listOf(CategoryEntity("c1", "Tech")))
            dao.upsertSubscriptions(
                listOf(
                    SubscriptionEntity("f1", "FluxTech", categoryId = if (folder) "c1" else null),
                    SubscriptionEntity("f2", "FluxSolo")
                )
            )
            dao.upsertArticles(
                articles.map {
                    ArticleEntity(
                        id = it.id,
                        feedId = it.feedId,
                        title = it.title,
                        url = "https://example.com/${it.id}",
                        summary = "Résumé",
                        content = it.content,
                        published = now - it.minutesAgo * 60_000,
                        unread = it.unread,
                        starred = it.starred,
                        imageUrl = it.imageUrl,
                        feedTitle = if (it.feedId == "f1") "FluxTech" else "FluxSolo"
                    )
                }
            )
        }
        db.close()
    }

    // ---------------------------------------------------------------- action

    fun launch(home: String = "subs", ruleId: String? = null) {
        runBlocking { Prefs(ctx).setByName("home_screen", home) }
        // Une notification de règle arrive par l'intention : même chemin qu'un appui réel.
        val intent = android.content.Intent(ctx, MainActivity::class.java).apply {
            if (ruleId != null) putExtra(com.pressia.data.RuleNotifier.EXTRA_RULE, ruleId)
        }
        scenario = ActivityScenario.launch(intent)
        // L'icône « menu » n'existe que sur les écrans de contenu. Un libellé du tiroir ne
        // prouverait rien : le tiroir est toujours composé, même fermé (hors cadre).
        awaitDisplayedDesc("menu")
    }

    fun pressBack() {
        scenario!!.onActivity { it.onBackPressedDispatcher.onBackPressed() }
    }

    // ---------------------------------------------------------------- attentes

    fun exists(text: String, substring: Boolean = false): Boolean =
        compose.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()

    fun awaitText(text: String, substring: Boolean = false, timeout: Long = 15_000) {
        compose.waitUntil(timeout) { exists(text, substring) }
    }

    fun awaitAbsent(text: String, timeout: Long = 15_000) {
        compose.waitUntil(timeout) { !exists(text) }
    }

    /**
     * Le nœud existe **et** est à l'écran. `onAllNodes…onFirst()` : un même libellé peut être porté
     * par deux nœuds (titre d'écran et ligne du tiroir), et `onNodeWithText` lèverait alors une
     * exception que l'attente avalerait — elle expirerait sans dire pourquoi.
     */
    fun awaitDisplayed(text: String, timeout: Long = 10_000) {
        compose.waitUntil(timeout) {
            runCatching {
                compose.onAllNodesWithText(text).onFirst().assertIsDisplayed()
            }.isSuccess
        }
    }

    /** Idem pour une description d'icône (« menu », « retour »…). */
    fun awaitDisplayedDesc(desc: String, timeout: Long = 10_000) {
        compose.waitUntil(timeout) {
            runCatching {
                compose.onAllNodesWithContentDescription(desc).onFirst().assertIsDisplayed()
            }.isSuccess
        }
    }

    /** Le nœud n'est plus visible : soit il a quitté l'écran (tiroir refermé), soit il n'existe plus. */
    fun awaitNotDisplayed(text: String, timeout: Long = 10_000) {
        compose.waitUntil(timeout) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() ||
                runCatching {
                    compose.onAllNodesWithText(text).onFirst().assertIsNotDisplayed()
                }.isSuccess
        }
    }

    fun awaitAbsentDesc(desc: String, timeout: Long = 10_000) {
        compose.waitUntil(timeout) {
            compose.onAllNodesWithContentDescription(desc).fetchSemanticsNodes().isEmpty()
        }
    }

    fun clickText(text: String) {
        compose.onAllNodesWithText(text).onFirst().performClick()
    }

    fun openDrawer() {
        compose.onAllNodesWithContentDescription("menu").onFirst().performClick()
        awaitDisplayed("Réglages")
    }

    /** Ouvre le tiroir et va sur un écran. */
    fun clickInDrawer(label: String) {
        openDrawer()
        clickText(label)
        // Le voile se referme en ~300 ms et avalerait l'appui suivant : on attend que l'en-tête
        // du tiroir (« PressIA ») ait quitté l'écran, plutôt qu'un délai fixe.
        awaitNotDisplayed("PressIA")
    }

    /** La liste d'articles (repère posé par `ArticleList`). */
    fun articleList() = compose.onNodeWithTag("articleList")

    fun searchField() = compose.onNode(hasSetTextAction())

    fun backArrow() = compose.onNodeWithContentDescription("retour")
}
