// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
// Accès volontaire à dispatchKeyEvent et nav.currentBackStack (voir AGENTS.md).
@file:android.annotation.SuppressLint("RestrictedApi")
package com.pressia
import androidx.compose.ui.res.stringResource

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.pressia.data.FAVICON_SOURCE_DIRECT
import com.pressia.data.parseResolved
import com.pressia.data.local.Prefs
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.pressia.di.Locator
import com.pressia.ui.*
import com.pressia.ui.theme.PressIATheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        AppLanguage.load(newBase)
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    /**
     * Dernier retour OAuth reçu, en création comme par [onNewIntent] : la composition le
     * consomme. Sans cet état, un `pressia://oauth` reçu par une activité déjà vivante
     * (relance, `singleTop`) n'était jamais traité.
     */
    private val oauthLink = mutableStateOf<android.net.Uri?>(null)

    /** Règle dont la notification a été touchée : la composition ouvre sa recherche. */
    private val ruleFromNotification = mutableStateOf<String?>(null)

    /** Article lu dont la notification média a été touchée : la composition l'ouvre. */
    private val articleFromNotification = mutableStateOf<String?>(null)

    /**
     * Vrai quand le téléphone affiche des **boutons** de navigation en bas (et non la navigation
     * par geste). Lu à chaque retour au premier plan : le mode se change dans les réglages système.
     * `tappableElement` mesure la zone que l'application peut recevoir en bas : elle vaut zéro en
     * navigation par geste, alors que `navigationBars` y garde la hauteur du trait de geste.
     */
    private val navButtons = mutableStateOf(false)

    private fun refreshNavMode() {
        val wi = androidx.core.view.ViewCompat.getRootWindowInsets(window.decorView)
        if (wi == null) {
            // Fenêtre pas encore attachée (premier `onResume`) : relire une fois posée.
            window.decorView.post { refreshNavMode() }
            return
        }
        val tappable = wi.getInsets(androidx.core.view.WindowInsetsCompat.Type.tappableElement())
        val nav = wi.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
        val buttons = (tappable?.bottom ?: 0) > 0 && (nav?.bottom ?: 0) > 0
        navButtons.value = buttons
        // Sans cela le système pose son voile gris sur la barre de navigation des boutons, et la
        // bande noire peinte par l'application apparaît grise. (API 29+ ; en deçà, la couleur de
        // fenêtre ci-dessous s'en charge.)
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        // La barre de navigation des appareils antérieurs à Android 15 se peint encore ainsi ;
        // depuis l'API 35 le bord à bord l'ignore, et l'application peint la bande elle-même.
        @Suppress("DEPRECATION")
        window.navigationBarColor =
            if (buttons) android.graphics.Color.BLACK else android.graphics.Color.TRANSPARENT
    }

    override fun onResume() {
        super.onResume()
        // La langue a pu changer depuis les réglages système (API 33+) : sans cette relecture,
        // les messages hors composition (bandeaux, causes) restaient dans l'ancienne langue.
        AppLanguage.load(this)
        refreshNavMode()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Première pose de la fenêtre (insets encore vides au `onResume`) et retour des réglages
        // système : les insets sont fiables quand la fenêtre a le focus.
        if (hasFocus) refreshNavMode()
    }

    /**
     * Lecteur YouTube : la touche Retour y est **consommée par la hiérarchie de vues** quand la
     * vidéo joue — aucun gestionnaire de retour ne la reçoit, `onBackPressed` n'est jamais appelé
     * (voir `PlayerBack`). L'activité, elle, la voit toujours passer : tant que le lecteur est à
     * l'écran, elle la lui confie. Hors du lecteur, `handler` vaut `null` : rien n'est intercepté.
     */
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        val back = com.pressia.ui.PlayerBack.handler
        if (back != null && event.keyCode == android.view.KeyEvent.KEYCODE_BACK) {
            if (event.action == android.view.KeyEvent.ACTION_UP) back()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Un retour OAuth n'est traité qu'au **premier** lancement : après une mort de
        // processus, l'activité est recréée avec le même intent, l'état anti-CSRF n'existe plus
        // et l'échange serait rejoué pour un « retour refusé » alors que le compte est connecté.
        if (savedInstanceState == null) {
            intent?.data?.takeIf { it.host == "oauth" }?.let { oauthLink.value = it }
            // Une notification de règle reçue à froid : même intention que par `onNewIntent`.
            intent?.getStringExtra(com.pressia.data.RuleNotifier.EXTRA_RULE)
                ?.let { ruleFromNotification.value = it }
            // La notification de lecture ouvre l'article lu.
            intent?.getStringExtra(com.pressia.ui.ArticleSpeech.EXTRA_ARTICLE)
                ?.takeIf { it.isNotBlank() }
                ?.let { articleFromNotification.value = it }
        }
        // Icônes claires sur la barre de navigation (noire avec des boutons, le fond de
        // l'application en gestes) ; sa couleur est posée par `refreshNavMode`.
        androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
            .isAppearanceLightNavigationBars = false
        val repo = Locator.repo(this)
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(c: Class<T>): T = PressVM(repo) as T
        }
        setContent {
            val vm: PressVM = androidx.lifecycle.viewmodel.compose.viewModel(factory = factory)
            val theme by vm.theme.collectAsState()
            val accent by vm.accent.collectAsState()
            val bg by vm.bg.collectAsState()
            val lightThreshold by vm.lightThreshold.collectAsState()
            val lightDelay by vm.lightDelay.collectAsState()
            val statusBarPref by vm.statusBar.collectAsState()
            val home by vm.homeScreen.collectAsState()
            val ctx = androidx.compose.ui.platform.LocalContext.current
            // deep link OAuth pressia://oauth?code=..&state=..
            val link by oauthLink
            LaunchedEffect(link) {
                val uri = link ?: return@LaunchedEffect
                oauthLink.value = null
                // Le message était jeté : un échange refusé restait totalement silencieux.
                vm.authMsg = handleOAuthDeepLink(vm, uri)
                vm.refresh()
            }
            // La synchro au lancement ne partait qu'à la **création** de l'activité : une
            // application laissée en arrière-plan puis rouverte (processus toujours vivant,
            // `onCreate` non rappelé) ne resynchronisait jamais, même des heures plus tard, et
            // « Dernière synchro » restait figé. Chaque retour au premier plan repasse donc par
            // la même porte, qui revérifie l'option et la fraîcheur (voir `syncOnLaunch`) ; la
            // minuterie prend le relais tant que l'écran reste visible, et s'arrête en
            // arrière-plan (`ON_PAUSE`) — l'app ne synchronise que lorsqu'elle est ouverte.
            val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    when (event) {
                        androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                            vm.syncOnLaunch()
                            vm.maybeRemindBackup()
                            vm.refresh()
                            vm.startSyncTicker()
                        }
                        androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> {
                            vm.stopSyncTicker()
                            // La sauvegarde Google tourne écran éteint : la copie des flux
                            // locaux, des favoris et des lus doit être à jour à ce moment-là.
                            vm.autoBackup()
                        }
                        // La lecture vocale **continue** quand l'application passe en arrière-plan
                        // (écran verrouillé, autre application) : c'est une lecture audio, pilotée
                        // depuis le volet des notifications (session média). Elle s'arrête par son
                        // bouton, par la fin de l'article, ou si Android ferme le processus.
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    vm.stopSyncTicker()
                }
            }
            // Lecture vocale : la session vit dans le ViewModel (le son continue après un retour
            // à la liste des flux) ; vitesse, voix et hauteur s'y appliquent même quand l'écran
            // article n'est pas composé.
            val speechEnabled by vm.articleSpeech.collectAsState()
            val speechSpeed by vm.speechSpeed.collectAsState()
            val speechVoice by vm.speechVoice.collectAsState()
            val speechPitch by vm.speechPitch.collectAsState()
            LaunchedEffect(speechEnabled) { if (!speechEnabled) vm.speech.stop() }
            LaunchedEffect(speechSpeed) { vm.speech.setSpeed(speechSpeed) }
            LaunchedEffect(speechVoice) { vm.speech.setVoiceName(speechVoice) }
            LaunchedEffect(speechPitch) { vm.speech.setPitch(speechPitch) }
            PressIATheme(theme, accent, bg, lightThreshold, lightDelay) {
                // Réglage « page d'accueil » pas encore lu (DataStore répond de façon
                // asynchrone, voir PressVM.homeScreen) : ne pas composer la navigation. Elle
                // démarrerait sur le défaut « Accueil », et le NavController garderait cette
                // entrée quand le réglage arrive — l'app s'ouvrait alors sur Accueil alors que
                // le réglage dit « Tous les articles » (constaté). Le blanc dure une image, le
                // thème est déjà posé.
                if (home == null) {
                    Box(Modifier.fillMaxSize())
                    return@PressIATheme
                }
                val nav = rememberNavController()
                // Notification d'une règle : on ouvre la recherche de cette règle, comme le bouton
                // « Voir » du bandeau. Reçue à la création (application fermée) comme en cours de
                // route (`onNewIntent`, `singleTop`).
                val ruleIntent = ruleFromNotification
                LaunchedEffect(ruleIntent.value) {
                    val id = ruleIntent.value ?: return@LaunchedEffect
                    // Les règles arrivent de DataStore de façon asynchrone : on attend
                    // réellement leur première émission avant de consommer l'intention.
                    val rule = vm.repo.rulesFlow.first().firstOrNull { it.id == id }
                    ruleIntent.value = null
                    if (rule != null) {
                        vm.dismissRuleNotice(rule.id)
                        vm.runRule(rule)
                        nav.navigate("search") { launchSingleTop = true }
                    }
                }
                val drawer = rememberDrawerState(DrawerValue.Closed)
                val scope = rememberCoroutineScope()
                val backStack by nav.currentBackStackEntryAsState()
                // Page d'accueil : `home` suit le réglage en direct (null tant que DataStore n'a
                // pas répondu, voir PressVM.homeScreen). Seule la route de départ du NavHost est
                // figée (`startRoute`, lue une fois) : la recréer éjectait l'utilisateur de
                // l'écran Réglages au moment même du choix.
                //
                // Le réglage est malgré tout pris en compte immédiatement : `homeRoute` suit la
                // valeur courante, et la règle de retour est « on remonte vers l'accueil
                // configuré, on ne ferme qu'une fois dessus ». Changer la page d'accueil depuis
                // Réglages ne déplace donc personne ; c'est le retour suivant (depuis Réglages,
                // puis depuis la page courante) qui mène vers la nouvelle page d'accueil.
                val sessionHome = rememberSaveable { mutableStateOf<String?>(null) }
                if (sessionHome.value == null && home != null) sessionHome.value = home
                // Départ du NavHost (figé) et accueil configuré (suit le réglage).
                val startRoute = startOf(sessionHome.value ?: "subs")
                val homeRoute = startOf(home ?: sessionHome.value ?: "subs")
                val allArticlesLabel = stringResource(R.string.nav_all_articles)
                // Filet : un NavHost sans entrée ne dessine rien — écran noir persistant, dont
                // seul un redémarrage sortait. Des retours rapprochés pouvaient vider la pile
                // (article puis page d'accueil, voir le garde-fou de l'écran article) : la page
                // de départ est rouverte. L'attente d'une image laisse le NavHost poser son
                // graphe et sa destination de départ au premier passage.
                val entries by nav.currentBackStack.collectAsState()
                LaunchedEffect(entries.isEmpty()) {
                    if (entries.isEmpty()) {
                        withFrameNanos { }
                        if (nav.currentBackStack.value.isEmpty()) {
                            nav.navigate(startRoute) { launchSingleTop = true }
                        }
                    }
                }
                val current = backStack?.destination?.route?.substringBefore("/") ?: startRoute
                // Accueil « Tous les articles » : hiérarchie racine → Accueil → dossier/flux.
                // Le geste vers la droite et le retour remontent donc d'un niveau au lieu de
                // quitter le périmètre courant, et le tiroir s'ouvre depuis la racine.
                val hierarchical = homeRoute == "stream"
                // Racine : « Tous les articles » (aucun dossier, aucun flux sélectionné).
                val atRoot = current == "stream" && vm.scope.feedId == null && vm.scope.categoryId == null
                // Sur la page d'accueil configurée. En mode hiérarchique, c'est la racine
                // (« Tous les articles »), pas la page Accueil qui n'en est qu'une étape.
                // Seul cet endroit-là ferme l'application au retour.
                val atHome = if (hierarchical) atRoot else current == "home"

                // Dernière destination de contenu réellement visitée (accueil, dossier ou article).
                // Sert de secours au retour depuis un écran utilitaire — Favoris, Recherche,
                // Doublons, Stats, Réglages, Comptes, Sauvegarde/Restauration, À propos : la cible
                // réelle se lit d'abord dans la pile (voir backToLastContent).
                var lastContent by rememberSaveable { mutableStateOf(startRoute) }
                LaunchedEffect(current) {
                    if (current in CONTENT_ROUTES) lastContent = current
                    // Sortie de la vue article (liste, accueil, dossier, écran utilitaire) : sauf
                    // réglage « Readability persistant », le mode complet épinglé retombe. Le
                    // balayage d'un article à l'autre ne change pas de destination : il le garde,
                    // comme demandé.
                    if (current != "article") vm.onLeftArticle()
                }

                /**
                 * Ouvre une destination de contenu en remplaçant la pile : on ne veut garder qu'une
                 * seule destination « de fond », sinon le bouton retour remonterait par-dessus des
                 * écrans utilitaires déjà quittés.
                 */
                fun openContent(route: String, apply: () -> Unit = {}) {
                    apply()
                    // Pas de switchScope ici pour "home" : il a lieu à l'arrivée (voir le
                    // LaunchedEffect(current) ci-dessus).
                    if (route == "stream") vm.refresh()
                    // Revenir à l'accueil désépingle le mode Readability (sauf réglage
                    // « persistant ») : voir `onLeftArticle`.
                    if (route == "home") scope.launch { vm.onLeftArticle() }
                    nav.navigate(route) {
                        popUpTo(nav.graph.findStartDestination().id) { inclusive = false }
                        launchSingleTop = true
                    }
                }

                fun openArticle(id: String) {                    // Le réglage est lu au moment du clic, pas capturé à la composition : une
                    // valeur périmée ouvrait les articles dans le mauvais mode.
                    val mode = vm.openMode.value
                    // Voisins préparés par une liste à part (Favoris, Recherche, Doublons) :
                    // consommés **par cette ouverture**. Les laisser dans le modèle faisait
                    // hériter l'article suivant, ouvert ailleurs, de la liste précédente.
                    val neighbours = vm.takeArticleNeighbours()
                    vm.clearArticleNeighbours()
                    // « Navigateur » et « onglet personnalisé » ouvrent tous deux l'article hors de
                    // l'application : il est seulement marqué lu, pas empilé dans l'aperçu interne.
                    if (mode == "external" || mode == "custom") {
                        scope.launch {
                            val a = vm.repo.article(id)
                            val url = a?.url.orEmpty()
                            if (!isWebUrl(url)) {
                                vm.syncMsg = ctx.getString(R.string.share_no_link)
                            } else {
                                if (a?.unread == true) vm.setRead(id, false)
                                if (mode == "custom") openCustomTab(ctx, url) else openUrl(ctx, url)
                            }
                        }
                        return
                    }
                    // L'article de cette entrée de pile est rangé dans son propre état
                    // (`savedStateHandle`) : un identifiant global faisait afficher, en revenant
                    // sur un article antérieur, celui qu'on venait d'ouvrir ailleurs (Favoris).
                    // L'identifiant n'entre pas dans la route : certains en portent des
                    // caractères spéciaux (URL de flux local, identifiants d'entrée).
                    nav.navigate("article")
                    nav.currentBackStackEntry?.savedStateHandle?.let { h ->
                        h[ARTICLE_ID] = id
                        // Les voisins vivent avec l'entrée : ils survivent à un détour par un
                        // autre écran (la composition, elle, est détruite), et ne servent plus
                        // aux articles ouverts depuis une autre liste.
                        if (neighbours != null) h[ARTICLE_NEIGHBOURS] = ArrayList(neighbours)
                    }
                }

                // Notification de lecture touchée : on ouvre l'article lu **dans l'application**,
                // même si les liens s'ouvrent d'habitude dehors — c'est la lecture en cours qu'on
                // vient retrouver, pas une page à ouvrir ailleurs.
                val speechLink = articleFromNotification
                LaunchedEffect(speechLink.value) {
                    val id = speechLink.value ?: return@LaunchedEffect
                    speechLink.value = null
                    // Déjà sur l'article lu : ne pas empiler une seconde destination, dont
                    // l'ancienne se fermerait — `ArticleScreen` coupe alors la lecture.
                    val top = nav.currentBackStackEntry
                    if (top?.destination?.route == "article" &&
                        top.savedStateHandle.get<String>(ARTICLE_ID) == id
                    ) return@LaunchedEffect
                    nav.navigate("article")
                    nav.currentBackStackEntry?.savedStateHandle?.set(ARTICLE_ID, id)
                }

                /**
                 * Ouvre la recherche sur un périmètre donné (menu d'appui long d'un dossier, d'un
                 * flux ou d'un article, action « Recherche » des Réglages).
                 */
                fun openSearch(s: Scope) {
                    vm.prepareSearch(s)
                    nav.navigate("search") { launchSingleTop = true }
                }

                /** Périmètre d'un article : son flux, sous le nom affiché. */
                fun openSearchForArticle(a: com.pressia.data.local.ArticleEntity) {
                    val raw = vm.subs.firstOrNull { it.id == a.feedId }?.title.orEmpty()
                        .ifBlank { a.feedTitle }.ifBlank { a.feedId }
                    openSearch(Scope(feedId = a.feedId, label = com.pressia.ui.prettyFeedTitle(raw)))
                }

                /**
                 * Remonte vers la page d'accueil configurée (réglage lu en direct).
                 *
                 * Accueil = « Tous les articles » : racine (« Tous les articles ») → Accueil
                 * → dossier/flux. Depuis un dossier ou un flux, on revient à la page Accueil ;
                 * depuis l'Accueil, à la racine. Un retour à la racine ferme l'application.
                 *
                 * Accueil = « Accueil » : tout (dossier, flux, ou « Tous les articles ») ramène
                 * à la page Accueil, qui est alors le dernier niveau.
                 */
                fun goHome() {
                    if (hierarchical && current == "home") {
                        // Accueil → racine : dernier niveau, le flux courant redevient
                        // « Tous les articles ».
                        vm.switchScope(Scope(label = allArticlesLabel)); vm.refresh()
                        openContent("stream")
                        return
                    }
                    // Dossier/flux → Accueil (mode hiérarchique), ou n'importe quelle page de
                    // contenu → Accueil (mode classique).
                    openContent("home")
                }

                fun openDrawer() = scope.launch { drawer.open() }
                fun closeDrawer() = scope.launch { drawer.close() }

                /**
                 * Ramène à la dernière destination de contenu visitée. Depuis un écran utilitaire,
                 * un seul retour doit suffire : les étapes intermédiaires sont sautées.
                 *
                 * La cible se lit d'abord dans la pile — la première destination de contenu sous
                 * l'écran courant — et [lastContent] ne sert que de secours. Lire [lastContent]
                 * seul rouvrait l'article : ouvert depuis Favoris puis quitté par le retour, il
                 * restait la « dernière page de contenu », et le retour suivant depuis Favoris
                 * dépilait vers une destination absente puis la recréait (l'article revenait).
                 */
                fun backToLastContent() {
                    val target = contentReturnTarget(
                        nav.currentBackStack.value.map { it.destination.route.orEmpty() }
                    ) ?: lastContent
                    if (!nav.popBackStack(target, inclusive = false)) {
                        // La destination n'est plus dans la pile (changement d'accueil) : on la recrée.
                        nav.navigate(target) {
                            popUpTo(nav.graph.findStartDestination().id) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                    if (target == "stream") vm.refresh()
                }

                /**
                 * Comportement du bouton retour, identique sur toutes les destinations :
                 *  - drawer ouvert          → il se referme ;
                 *  - écran utilitaire       → dernière page de contenu (l'article ou la liste d'où
                 *                             l'on vient, pas la pile des écrans déjà quittés) ;
                 *  - Accueil (mode hiérarchique) → la racine « Tous les articles » ;
                 *  - « Tous les articles », dossier, flux → la page d'accueil configurée
                 *                             (lue en direct : un réglage changé depuis Réglages
                 *                             est donc pris en compte tout de suite) ;
                 *  - sur la page d'accueil configurée → l'application se ferme ;
                 *  - article                → retour à l'écran précédent (liste, dossier, article précédent).
                 *
                 * Doit être déclarée DANS la destination : la NavHost enregistre son propre
                 * gestionnaire de retour, et seul le dernier gestionnaire activé l'emporte.
                 */
                @Composable
                fun BackRule() {
                    BackHandler(enabled = true) {
                        when {
                            drawer.currentValue != DrawerValue.Closed -> closeDrawer()
                            current in UTILITY_ROUTES -> backToLastContent()
                            // L'écran article pose son propre gestionnaire (même garde-fou que
                            // sa flèche de retour) : enregistré après celui-ci, il l'emporte.
                            // Accueil intermédiaire (mode hiérarchique) : un cran au-dessus,
                            // c'est-à-dire la racine. En mode « Accueil » classique, l'accueil
                            // est le point d'entrée : retour = fermeture.
                            current == "home" -> if (hierarchical) goHome() else finish()
                            // « Tous les articles », dossier ou flux : on va vers l'accueil
                            // configuré (la racine si c'est elle, l'Accueil classique sinon).
                            current == "stream" && !atHome -> goHome()
                            atHome -> finish()
                            else -> nav.popBackStack()
                        }
                    }
                }

                /**
                 * Périmètre orphelin : le flux (ou le dossier) courant vient d'être supprimé
                 * depuis un autre écran — typiquement un compte déconnecté depuis l'écran
                 * Comptes. Sans ce nettoyage, le retour arrière remonterait sur une liste vide,
                 * et « Tous les articles » resterait filtré sur un flux disparu.
                 *
                 * L'accueil redevient la « dernière page de contenu » : les écrans utilitaires
                 * (Comptes, Réglages, Stats…) y renvoient ensuite, y compris après un détour par
                 * une autre page secondaire, au lieu de remonter sur la page morte.
                 */
                LaunchedEffect(vm.loaded, vm.scope.feedId, vm.scope.categoryId, vm.subs, vm.categories, vm.folders) {
                    if (!vm.loaded) return@LaunchedEffect
                    val feed = vm.scope.feedId
                    val cat = vm.scope.categoryId
                    // Dossier : valider aussi contre `folders`, un dossier fusionné portant un
                    // identifiant « merged:… » absent de la liste brute des catégories.
                    val orphan = (feed != null && vm.subs.none { it.id == feed }) ||
                        (cat != null && vm.categories.none { it.id == cat } &&
                            vm.folders.none { it.id == cat })
                    if (orphan) {
                        // Le retour arrière ne quitte pas l'écran : on ne fait que réparer le
                        // périmètre et la destination de retour, l'utilisateur reste où il est.
                        vm.switchScope(Scope(label = allArticlesLabel))
                        vm.refresh()
                        lastContent = homeRoute
                    }
                }

                // Bandeau de synchro : le vrai SnackbarHost (géométrie et animations
                // d'origine), mais le texte affiché suit vm.syncMsg en direct via le slot
                // custom — pas de dismiss/re-show à chaque mise à jour du compteur
                // d'images (« … 45/200 »), le texte se rafraîchit en place.
                val snackbarHostState = remember { SnackbarHostState() }
                // Raccourci « Reconnecter » : la destination est la page de connexion du service
                // du compte expiré (WebView), pas l'écran Comptes — il n'y a rien à y chercher.
                val expiredIds by vm.expiredAccounts.collectAsState()
                // Le pseudo-compte Instapaper (mot de passe refusé) n'est pas une panne de la
                // synchronisation : il n'allume pas le bandeau « Session expirée » (il reste
                // signalé sur l'écran Comptes et à l'envoi d'un article).
                val cloudExpired = remember(expiredIds, vm.accounts) {
                    expiredIds.filterTo(HashSet()) { id -> vm.accounts.any { it.id == id } }
                }
                val reconnectRoute = remember(cloudExpired, vm.accounts) {
                    expiredReconnectRoute(cloudExpired, vm.accounts)
                }
                // Un seul bandeau du début de la synchro jusqu'à la fin du message final :
                // le show reste actif dans le scope (pas dans l'effet, sinon sa fin de
                // synchro l'annulerait et le bandeau se fermerait avant de se rouvrir
                // pour le message final). Le slot ci-dessous en ignore le contenu et
                // rend vm.syncMsg, qui évolue seul.
                // Invariant : jamais de bandeau sans message — seul un pipeline de
                // synchro (étapes dans syncStep, recopiées dans syncMsg) allume le bandeau.
                var bannerJob by remember { mutableStateOf<Job?>(null) }
                // Modale de détail de fin de synchro (images non récupérées, comptes en échec).
                var showDetail by remember { mutableStateOf(false) }
                // Hauteur du visuel du bandeau (voir slot ci-dessous) : les boutons haut/bas
                // flottants des listes se soulèvent juste au-dessus quand il est affiché.
                var bannerLift by remember { mutableStateOf(0.dp) }
                fun launchBanner() {
                    bannerJob = scope.launch {
                        snackbarHostState.showSnackbar(ctx.getString(R.string.ui_synchronisation_en_cours), duration = SnackbarDuration.Indefinite)
                    }
                }
                LaunchedEffect(vm.syncing, vm.syncMsg) {
                    val msg = vm.syncMsg
                    if (msg == null) {
                        // Plus rien à afficher : refermer un éventuel bandeau persistant.
                        bannerJob?.let {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            bannerJob = null
                        }
                        bannerLift = 0.dp
                        return@LaunchedEffect
                    }
                    if (vm.syncing) {
                        if (bannerJob == null) {
                            launchBanner()
                        } else if (bannerJob?.isCompleted == true && snackbarHostState.currentSnackbarData == null) {
                            // Balayé par l'utilisateur en cours de synchro : on réaffiche,
                            // comme chaque étape le faisait avant (le compteur continue).
                            launchBanner()
                        }
                        // Sinon : le bandeau persistant est déjà affiché, le slot suit
                        // msg en direct.
                    } else if (cloudExpired.isNotEmpty() && msg == EXPIRED_SESSION_MSG) {
                        // Session expirée : le bandeau ne se ferme plus tout seul, le raccourci
                        // « Reconnecter » reste tant qu'on n'a pas reconnecté (l'effet suivant le
                        // referme une fois le compte rétabli). Les autres messages, eux, gardent
                        // leur durée ordinaire.
                        if (bannerJob == null) launchBanner()
                    } else if (bannerJob != null) {
                        // Fin de synchro : le bandeau reste ouvert, seul le texte passe au
                        // message final — aucune fermeture/réouverture intermédiaire. Le bouton
                        // « Voir le détail » n'a que les 5 s du bandeau ordinaire.
                        delay(if (vm.syncMsg == vm.detailMsg) 5_000 else 4_000)
                        snackbarHostState.currentSnackbarData?.dismiss()
                        bannerJob = null
                        if (vm.syncMsg == msg) vm.syncMsg = null
                    } else {
                        // Hors synchro (autre info) : affichage classique, puis effacé.
                        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Long)
                        if (vm.syncMsg == msg) {
                            vm.syncMsg = null
                        }
                    }
                }
                // Reconnexion faite (plus aucun compte en 401) : le bandeau persistant se referme.
                LaunchedEffect(cloudExpired) {
                    if (cloudExpired.isEmpty() && !vm.syncing && vm.syncMsg == EXPIRED_SESSION_MSG) {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        bannerJob = null
                        vm.syncMsg = null
                    }
                }
                // Session expirée : le bandeau revient sur les écrans de contenu tant que rien
                // n'a été reconnecté (il a pu être refermé pour ouvrir la page de connexion, ou
                // balayé). Pendant une synchro ce sont ses étapes qui parlent, et les écrans
                // utilitaires (connexion comprise) gardent leur place.
                LaunchedEffect(current, cloudExpired) {
                    if (cloudExpired.isNotEmpty() && !vm.syncing && vm.syncMsg == null &&
                        current !in UTILITY_ROUTES
                    ) vm.syncMsg = EXPIRED_SESSION_MSG
                }

                // Les insets de Compose changent avec le mode de navigation : c'est le signal qui
                // manquait — le retour aux gestes ne rend pas le focus à l'activité, et
                // `navButtons` restait vrai (barre d'état noire en navigation par geste).
                LaunchedEffect(WindowInsets.navigationBars.getBottom(LocalDensity.current)) {
                    refreshNavMode()
                }
                // Barres système. Le fond noir de la barre d'état est peint au-dessus du contenu
                // (les écrans lui laissent la place, `Scaffold` les décale sous la barre). Avec des
                // boutons de navigation en bas, le contenu ne passe pas dessous et la bande est
                // peinte en noir ; en navigation par geste, l'application garde tout l'écran.
                val blackStatusBar = when (statusBarPref) {
                    "black" -> true
                    "app" -> false
                    else -> navButtons.value
                }
                Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier.fillMaxSize()
                        .then(if (navButtons.value) Modifier.navigationBarsPadding() else Modifier)
                ) {
                    val density = LocalDensity.current
                    val faviconDirect by remember(vm.repo.prefs) {
                        vm.repo.prefs.flow(Prefs.FAVICON_SOURCE, FAVICON_SOURCE_DIRECT)
                    }.collectAsState(initial = FAVICON_SOURCE_DIRECT)
                    // Icônes de sites résolues (source directe) : décodées une fois ici, lues par
                    // les avatars via le CompositionLocal (voir `FeedAvatar`).
                    val faviconResolved by remember(vm.repo.prefs) {
                        vm.repo.prefs.flow(Prefs.FAVICON_RESOLVED, "")
                    }.collectAsState(initial = "")
                    val resolvedIcons = remember(faviconResolved) { parseResolved(faviconResolved) }
                    CompositionLocalProvider(
                        LocalBannerLift provides bannerLift,
                        LocalFaviconDirect provides (faviconDirect == FAVICON_SOURCE_DIRECT),
                        LocalFaviconResolved provides resolvedIcons
                    ) {
                    ModalNavigationDrawer(
                        drawerState = drawer,
                        // Balayage de bord : actif partout, sauf là où le geste vers la droite a
                        // déjà un sens — écran article (article précédent, partagé avec le
                        // détecteur de l'article), Accueil et listes de dossier/flux en mode
                        // hiérarchique (montée d'un niveau, voir StreamScaffold/SubscriptionsScreen).
                        // Tiroir ouvert, le balayage est toujours actif : c'est lui qui permet de
                        // le refermer (geste ou clic hors du panneau — le clic de fermeture du
                        // Material ne suit pas `gesturesEnabled` à lui seul).
                        gesturesEnabled = drawer.isOpen || when {
                            current == "article" -> false
                            // Accueil « Tous les articles » : le geste remonte la hiérarchie
                            // (il ouvre le tiroir à la racine, via StreamScaffold).
                            hierarchical -> current != "home"
                            else -> !(current == "stream" && !atHome)
                        },
                        drawerContent = {
                            PressDrawer(vm, currentRoute = current,
                                onNavigate = { r ->
                                    // Le drawer a déjà positionné le flux ou le dossier voulu :
                                    // un tel écran est une destination de contenu, on repart donc d'une
                                    // pile propre. Les écrans utilitaires se posent par-dessus.
                                    if (r in CONTENT_ROUTES) openContent(r) else nav.navigate(r) { launchSingleTop = true }
                                }) {
                                closeDrawer()
                            }
                        }
                    ) {
                        key(startRoute) {
                            // Fondu de navigation réduit (150 ms au lieu des 700 ms par défaut) :
                            // la transition reste douce mais ne donne plus l'impression de coller.
                            NavHost(nav, startDestination = startRoute,
                                enterTransition = { fadeIn(tween(150)) },
                                exitTransition = { fadeOut(tween(150)) },
                                popEnterTransition = { fadeIn(tween(150)) },
                                popExitTransition = { fadeOut(tween(150)) }) {
                                composable("home") {
                                    BackRule()
                                    // Revenir à l'accueil, c'est revenir à « Tous les articles »
                                    // (la recherche suit vm.scope) : une fois la sortie de l'écran
                                    // précédent terminée seulement (fondu de 150 ms, voir le NavHost
                                    // ci-dessus — le délai couvre avec de la marge). Tout reset plus
                                    // tôt repeignait l'écran quitté, encore composé pendant le fondu
                                    // (titre « Tous les articles », sources sur chaque ligne).
                                    // Invisible sur l'accueil, il ne sert qu'aux écrans ouverts
                                    // ensuite (recherche…).
                                    LaunchedEffect(Unit) {
                                        kotlinx.coroutines.delay(300)
                                        vm.switchScope(Scope(label = allArticlesLabel))
                                    }
                                    SubscriptionsScreen(vm,
                                        onOpenStream = { openContent("stream") },
                                        onMenu = { openDrawer() },
                                        // Hiérarchie « Tous les articles » : l'Accueil est une
                                        // étape, un balayage vers la droite remonte à la racine.
                                        onSwipeBack = if (hierarchical) ({ goHome() }) else null,
                                        onSearch = { s -> openSearch(s) })
                                }
                                composable("stream") {
                                    BackRule()
                                    StreamScaffold(vm, vm.scope.labelInApp(),
                                        onOpen = { openArticle(it.id) },
                                        onMenu = { openDrawer() },
                                        onSearch = { a -> openSearchForArticle(a) },
                                        // Balayage droit : même action que le bouton retour. À la
                                        // racine « Tous les articles » il ouvre le tiroir (comme sur
                                        // les autres écrans d'accueil) ; dans un dossier ou un flux
                                        // il remonte d'un niveau. Tiroir ouvert, c'est lui qui est
                                        // visible : le geste ne fait rien de plus.
                                        onSwipeBack = {
                                            if (drawer.currentValue == DrawerValue.Closed) {
                                                if (hierarchical && atRoot) openDrawer() else goHome()
                                            }
                                        },
                                        // Le repère suit l'action : tiroir à la racine, montée
                                        // d'un niveau ailleurs.
                                        swipeIcon = if (hierarchical && atRoot) Icons.Filled.Menu
                                        else Icons.Filled.Home,
                                        swipeLabel = if (hierarchical && atRoot) stringResource(R.string.stream_swipe_menu)
                                        else stringResource(R.string.stream_swipe_back))
                                }
                                composable("article") { entry ->
                                    BackRule()
                                    // L'article est celui de CETTE entrée de pile. Le balayage
                                    // horizontal le fait défiler sans changer d'entrée : l'état
                                    // de l'entrée suit, si bien que revenir dessus (après un
                                    // détour par Favoris, la Recherche…) rend l'article qu'on y
                                    // avait laissé, et non le dernier ouvert ailleurs.
                                    val handle = entry.savedStateHandle
                                    val id by handle.getStateFlow(ARTICLE_ID, "").collectAsState()
                                    // Voisins fournis par la liste d'origine (Favoris, Recherche,
                                    // Doublons) : ils vivent avec l'entrée, donc survivent à un
                                    // détour et ne servent pas à l'article suivant ouvert ailleurs.
                                    val neighbours by handle
                                        .getStateFlow<List<String>?>(ARTICLE_NEIGHBOURS, null)
                                        .collectAsState()
                                    // Un retour par geste peut se répéter dans la même image
                                    // (molette très rapide, balayages en rafale) : le second
                                    // dépilait la liste sous l'article puis la pile entière,
                                    // laissant un écran noir. Une seule sortie par entrée.
                                    var popped by remember(entry.id) { mutableStateOf(false) }
                                    val leave = {
                                        if (!popped) { popped = true; nav.popBackStack() }
                                    }
                                    // Retour **système** : même chemin que la flèche de la barre
                                    // (donc même garde-fou), et le tiroir se referme d'abord.
                                    // Posé ici, avant l'écran : les menus de sélection, la
                                    // visionneuse et le lecteur, composés plus bas, restent
                                    // prioritaires (dernier gestionnaire enregistré).
                                    BackHandler(enabled = id.isNotBlank()) {
                                        if (drawer.currentValue != DrawerValue.Closed) closeDrawer()
                                        else leave()
                                    }
                                    if (id.isBlank()) {
                                        LaunchedEffect(Unit) { nav.popBackStack() }
                                    } else {
                                        ArticleScreen(vm, id, neighbours = neighbours,
                                            onBack = { leave() },
                                            onMenu = { openDrawer() },
                                            onShowArticle = { handle[ARTICLE_ID] = it },
                                            onSearch = { s -> openSearch(s) })
                                    }
                                }
                                composable("starred") {
                                    BackRule()
                                    FavorisScreen(vm,
                                        onOpen = { openArticle(it.id) },
                                        onMenu = { openDrawer() },
                                        onSearch = { a -> openSearchForArticle(a) })
                                }
                                 composable("search") {
                                     BackRule()
                                     ScaffoldWithMenu(stringResource(R.string.ui_recherche), { openDrawer() }, drawerIconFor("search"), vm) {
                                         SearchScreen(vm, onOpen = { openArticle(it.id) },
                                             onSearch = { a -> openSearchForArticle(a) })
                                     }
                                 }
                                 composable("rules") {
                                     BackRule()
                                     ScaffoldWithMenu(stringResource(R.string.nav_rules), { openDrawer() }, drawerIconFor("rules"), vm) {
                                         RulesScreen(
                                             vm,
                                             onCreate = {
                                                 vm.beginNewRule()
                                                 nav.navigate("search") { launchSingleTop = true }
                                             },
                                             onRun = { rule ->
                                                 vm.runRule(rule)
                                                 nav.navigate("search") { launchSingleTop = true }
                                             },
                                             onEdit = { rule ->
                                                 vm.beginRuleEdit(rule)
                                                 nav.navigate("search") { launchSingleTop = true }
                                             }
                                         )
                                     }
                                 }
                                 composable("dedup") {
                                     BackRule()
                                     ScaffoldWithMenu(stringResource(R.string.nav_duplicates), { openDrawer() }, drawerIconFor("dedup"), vm) {
                                         DedupScreen(vm, onOpen = { openArticle(it.id) })
                                     }
                                 }
                                 composable("stats") {
                                     BackRule()
                                     ScaffoldWithMenu(stringResource(R.string.nav_stats), { openDrawer() }, drawerIconFor("stats"), vm) {
                                         StatsScreen(vm)
                                     }
                                 }
                                 composable("settings") {
                                     BackRule()
                                     ScaffoldWithMenu(stringResource(R.string.nav_settings), { openDrawer() }, drawerIconFor("settings"), vm) {
                                         SettingsScreen(vm)
                                     }
                                 }
                                 composable("login") {
                                     BackRule()
                                     ScaffoldWithMenu(stringResource(R.string.nav_accounts), { openDrawer() }, drawerIconFor("login"), vm) {
                                         LoginScreen(vm, onOAuth = { p -> nav.navigate("oauth/$p") },
                                             onFeedlySignIn = { nav.navigate("feedly-signin") },
                                             onInoreaderSignIn = { nav.navigate("inoreader-signin") })
                                     }
                                 }
                                 composable("backup") {
                                     BackRule()
                                     ScaffoldWithMenu(stringResource(R.string.nav_backup), { openDrawer() }, drawerIconFor("backup"), vm) {
                                         BackupScreen(vm)
                                     }
                                 }
                                 composable("about") {
                                     BackRule()
                                     ScaffoldWithMenu(stringResource(R.string.nav_about), { openDrawer() }, drawerIconFor("about"), vm) {
                                         AboutScreen(onChangelog = { nav.navigate("changelog") })
                                     }
                                 }
                                 composable("changelog") {
                                     BackRule()
                                     ScaffoldWithMenu(
                                         stringResource(R.string.nav_journal), { openDrawer() },
                                         drawerIconFor("changelog"), vm
                                     ) { ChangelogScreen(vm) }
                                 }
                                composable("feedly-signin") {
                                    BackRule()
                                    FeedlySignInScreen(vm, onBack = { nav.popBackStack() },
                                        onDone = { msg ->
                                            vm.authMsg = msg
                                            // Retour à l'accueil avant la première synchro (lancée
                                            // par l'écran après ce retour), pas à la page des comptes.
                                            goHome()
                                        })
                                }
                                composable("inoreader-signin") {
                                    BackRule()
                                    InoreaderSignInScreen(vm, onBack = { nav.popBackStack() },
                                        onDone = { msg ->
                                            vm.authMsg = msg
                                            // Retour à l'accueil avant la première synchro (lancée
                                            // par l'écran après ce retour), pas à la page des comptes.
                                            goHome()
                                        })
                                }
                                composable("oauth/{provider}") { backStack ->
                                    BackRule()
                                    val p = backStack.arguments?.getString("provider") ?: "feedly"
                                    OAuthWebViewScreen(vm, p,
                                        onBack = { nav.popBackStack() },
                                        // Connexion réussie : retour à l'accueil avant la première
                                        // synchro (lancée par l'écran après ce retour).
                                        onDone = { goHome() })
                                }
                            }
                            // Bandeaux des règles, **dans** le contenu du tiroir : le menu et son
                            // voile passent donc devant eux (hors d'ici, ils s'affichaient
                            // par-dessus le tiroir ouvert). Ils ne s'animent qu'avec les listes de
                            // contenu — Accueil, dossier, flux, « Tous les articles ».
                            if (current == "home" || current == "stream") {
                                val notices by vm.repo.ruleNotice.collectAsState()
                                RuleBanners(
                                    notices.orEmpty(), current, navButtons.value,
                                    onSee = { rule ->
                                        vm.dismissRuleNotice(rule.id)
                                        vm.runRule(rule)
                                        nav.navigate("search") { launchSingleTop = true }
                                    },
                                    onClose = { vm.dismissRuleNotice(it) }
                                )
                            }
                            // Destination Instapaper (mode « choisir à chaque envoi »), au-dessus de
                            // tout écran : listes, swipes et écran article y aboutissent.
                            val pending = vm.instapaperPickerFor
                            if (pending != null) {
                                InstapaperTargetDialog(vm, pending.id, pending.title) { toast(ctx, it) }
                            }
                            // Flux suivi par plusieurs comptes (services différents compris) :
                            // desquels le retirer ? Les comptes cochés seront désabonnés.
                            vm.unsubPrompt?.let { p ->
                                var chosen by remember(p) {
                                    mutableStateOf(p.followers.map { it.accountId }.toSet())
                                }
                                AlertDialog(
                                    onDismissRequest = { vm.cancelUnsubPrompt() },
                                    title = { Text(stringResource(R.string.ui_desabonner_ce_flux)) },
                                    text = {
                                        Column {
                                            Text(p.title.ifBlank { p.feedId })
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                stringResource(R.string.unsub_multi_body),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            p.followers.forEach { f ->
                                                Row(
                                                    Modifier.fillMaxWidth().clickable {
                                                        chosen = if (f.accountId in chosen) {
                                                            chosen - f.accountId
                                                        } else {
                                                            chosen + f.accountId
                                                        }
                                                    },
                                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                                ) {
                                                    Checkbox(
                                                        checked = f.accountId in chosen,
                                                        onCheckedChange = { on ->
                                                            chosen = if (on) chosen + f.accountId
                                                            else chosen - f.accountId
                                                        }
                                                    )
                                                    Text(com.pressia.data.feedAccountLabel(f.accountId, vm.accounts))
                                                }
                                            }
                                        }
                                    },
                                    confirmButton = {
                                        TextButton(
                                            enabled = chosen.isNotEmpty(),
                                            onClick = { vm.confirmDeleteFeed(chosen) }
                                        ) { Text(stringResource(R.string.ui_retirer)) }
                                    },
                                    dismissButton = {
                                        TextButton({ vm.cancelUnsubPrompt() }) { Text(stringResource(R.string.ui_annuler)) }
                                    }
                                )
                            }
                        }
                    }
                    } // CompositionLocalProvider(LocalBannerLift) : le bandeau reste hors périmètre.
                    SnackbarHost(
                        snackbarHostState,
                        modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                            // Le bandeau remonte de la barre de navigation quand elle n'est pas
                            // peinte par l'application (gestes) : collé au bord, il était tronqué
                            // par le trait de geste et les coins arrondis de l'écran.
                            .then(
                                if (navButtons.value) Modifier
                                else Modifier.navigationBarsPadding()
                            )
                    ) {
                        // Même padding que le slot par défaut (Snackbar(snackbarData)) : sans
                        // lui le bandeau est plein-bleed, trop large et collé en bas.
                        // Mesure du visuel seul (après le padding) : les boutons haut/bas se
                        // soulèvent juste au-dessus, sans le trop d'espace de l'hôte.
                        // En thème sombre, le fond par défaut (inverseSurface, clair) est assombri
                        // d'un cran pour moins claquer la nuit ; en thème clair, inchangé.
                        val snackCs = MaterialTheme.colorScheme
                        Snackbar(
                            modifier = Modifier.padding(12.dp).onSizeChanged { bannerLift = with(density) { it.height.toDp() } },
                            containerColor = if (snackCs.background.luminance() < 0.5f) lerp(snackCs.inverseSurface, Color.Black, 0.15f) else snackCs.inverseSurface,
                            contentColor = snackCs.inverseOnSurface
                        ) {
                            // Une session expirée s'accompagne du raccourci « Reconnecter »,
                            // qui ouvre la page de connexion du service concerné.
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(
                                    if (vm.syncMsg == EXPIRED_SESSION_MSG) stringResource(R.string.sync_expired)
                                    else vm.syncMsg ?: "",
                                    Modifier.weight(1f, fill = false)
                                )
                                if (reconnectRoute != null && vm.syncMsg == EXPIRED_SESSION_MSG) {
                                    TextButton(onClick = {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        bannerJob = null
                                        vm.syncMsg = null
                                        nav.navigate(reconnectRoute) { launchSingleTop = true }
                                    }) { Text(stringResource(R.string.ui_reconnecter)) }
                                }
                                // Fin de synchro incomplète (images manquantes, comptes en échec) :
                                // le bandeau résume, la modale nomme chaque cas.
                                if (vm.syncMsg != null && vm.syncMsg == vm.detailMsg) {
                                    TextButton(onClick = {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        bannerJob = null
                                        vm.syncMsg = null
                                        showDetail = true
                                    }) { Text(stringResource(R.string.ui_voir_le_detail)) }
                                }
                            }
                        }
                    }
                    if (showDetail) {
                        SyncDetailDialog(vm.syncFailures, vm.imageFailures) { showDetail = false }
                    }
                    // Rappel de sauvegarde (au plus une fois par mois, voir `maybeRemindBackup`) :
                    // une modale, et non le bandeau de synchro qui se fait écraser par ses étapes.
                    vm.backupReminder?.let { message ->
                        AlertDialog(
                            onDismissRequest = { vm.dismissBackupReminder() },
                            title = { Text(stringResource(R.string.ui_pense_a_sauvegarder)) },
                            text = { Text(message) },
                            confirmButton = {
                                TextButton(onClick = {
                                    vm.dismissBackupReminder()
                                    nav.navigate("backup") { launchSingleTop = true }
                                }) { Text(stringResource(R.string.ui_sauvegarder)) }
                            },
                            dismissButton = {
                                TextButton(onClick = { vm.dismissBackupReminder() }) { Text(stringResource(R.string.ui_plus_tard)) }
                            }
                        )
                    }
                    // Toast applicatif (voir ToastBus) : pastille sombre au-dessus du bandeau,
                    // qui s'efface seule après ~2 s. Au-dessus du SnackbarHost pour passer devant.
                    val appToast = ToastBus.current
                    androidx.compose.animation.AnimatedVisibility(
                        visible = appToast != null,
                        modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter).padding(bottom = 200.dp),
                        enter = androidx.compose.animation.fadeIn(),
                        exit = androidx.compose.animation.fadeOut()
                    ) {
                        appToast?.let { (id, msg) ->
                            LaunchedEffect(id) {
                                kotlinx.coroutines.delay(2000)
                                ToastBus.clear(id)
                            }
                            Surface(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                                color = androidx.compose.ui.graphics.Color(0xE6141414),
                                contentColor = androidx.compose.ui.graphics.Color.White
                            ) {
                                Text(msg, Modifier.padding(horizontal = 24.dp, vertical = 12.dp))
                            }
                        }
                    }
                    // Marquage groupé poussé article par article (annulation d'un « tout marquer
                    // lu », repli sans marquage de masse) : des centaines d'articles, donc une
                    // barre en bas plutôt qu'un simple indicateur d'activité.
                    val bulk = vm.bulkProgress.collectAsState().value
                    if (bulk != null) {
                        // Le compteur rejoint la valeur réelle en douceur (il ne la dépasse
                        // jamais) : sans cela il sautait d'une page à l'autre, 0 puis 100 puis
                        // 200, et la barre semblait figée entre deux étapes.
                        val shown by androidx.compose.animation.core.animateIntAsState(
                            bulk.done,
                            androidx.compose.animation.core.tween(400),
                            label = "bulkDone"
                        )
                        Surface(
                            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter).fillMaxWidth(),
                            color = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface
                        ) {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                                Text(
                                    stringResource(R.string.bulk_progress, shown, bulk.total),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                LinearProgressIndicator(
                                    progress = { if (bulk.total > 0) shown.toFloat() / bulk.total else 0f },
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    // Pas de point « d'arrêt » de Material 3 en bout de piste : il
                                    // se lisait comme un marqueur de fin alors que l'envoi courait.
                                    drawStopIndicator = {}
                                )
                            }
                        }
                    }
                    // Annulation d'un marquage groupé (« tout marquer lu », menu appui long) :
                    // pastille avec bouton, entre le bandeau et le toast. Limitée à la page
                    // courante (le changement de périmètre l'efface, voir `switchScope`) et à
                    // ~6 s : au-delà, elle disparaît — mais l'annulation reste à portée dans la
                    // barre du haut jusqu'au changement de page (voir `undoOffer`).
                    val undo = vm.undoOffer
                    androidx.compose.animation.AnimatedVisibility(
                        visible = vm.undoPillVisible,
                        modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter).padding(bottom = 130.dp),
                        enter = androidx.compose.animation.fadeIn(),
                        exit = androidx.compose.animation.fadeOut()
                    ) {
                        undo?.let { o ->
                            LaunchedEffect(o) {
                                kotlinx.coroutines.delay(6000)
                                if (vm.undoOffer === o) vm.dismissUndoPill()
                            }
                            Surface(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                                color = androidx.compose.ui.graphics.Color(0xE6141414),
                                contentColor = androidx.compose.ui.graphics.Color.White
                            ) {
                                Row(
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
                                ) {
                                    Text(o.label)
                                    Spacer(Modifier.width(8.dp))
                                    TextButton(
                                        { vm.undoMarkRead() },
                                        colors = ButtonDefaults.textButtonColors(contentColor = androidx.compose.ui.graphics.Color.White)
                                    ) { Text(stringResource(R.string.ui_annuler)) }
                                }
                            }
                        }
                    }
                }
                // Bandes système, par-dessus le contenu (la place est laissée libre).
                if (blackStatusBar) {
                    Box(
                        Modifier.fillMaxWidth()
                            .windowInsetsTopHeight(WindowInsets.statusBars)
                            .background(Color.Black)
                    )
                }
                if (navButtons.value) {
                    Box(
                        Modifier.align(androidx.compose.ui.Alignment.BottomCenter).fillMaxWidth()
                            .windowInsetsBottomHeight(WindowInsets.navigationBars)
                            .background(Color.Black)
                    )
                }
                // Barre de synchronisation : en surimpression, collée **sous** la barre d'état.
                // Dans le slot `topBar` elle passait sous la barre noire (invisible) et poussait le
                // titre vers le bas à chaque passe ; ici elle ne déplace rien.
                if (vm.syncing) {
                    Box(
                        Modifier.align(androidx.compose.ui.Alignment.TopCenter).fillMaxWidth()
                            .statusBarsPadding()
                    ) { SyncProgress() }
                }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Activité déjà vivante (relance, futur `singleTop`) : le retour OAuth doit être traité
        // comme au premier lancement, sinon le code reste dans l'intent sans jamais partir.
        intent.data?.takeIf { it.host == "oauth" }?.let { oauthLink.value = it }
        intent.getStringExtra(com.pressia.data.RuleNotifier.EXTRA_RULE)
            ?.let { ruleFromNotification.value = it }
        intent.getStringExtra(com.pressia.ui.ArticleSpeech.EXTRA_ARTICLE)
            ?.takeIf { it.isNotBlank() }
            ?.let { articleFromNotification.value = it }
    }
}

/**
 * Clé de l'identifiant d'article dans l'état de l'entrée de navigation « article » : chaque
 * entrée de la pile garde le sien, si bien que revenir sur un article antérieur rend bien cet
 * article-là.
 */
private const val ARTICLE_ID = "articleId"

/**
 * Voisins de balayage fournis par la liste d'origine (`ArrayList` : storable tel quel dans le
 * `Bundle` de l'entrée de navigation).
 */
private const val ARTICLE_NEIGHBOURS = "articleNeighbours"

/** Route de démarrage : l'accueil est « Accueil » ou « Tous les articles » selon le réglage. */
private fun startOf(home: String): String = if (home == "subs") "home" else "stream"

/** Écrans de contenu : ce que l'utilisateur consulte réellement (accueil, flux, article). */
private val CONTENT_ROUTES = setOf("home", "stream", "article")

/**
 * Destination de retour depuis un écran utilitaire : la première destination de contenu
 * rencontrée sous lui dans la pile (la pile est donnée du fond vers le sommet, l'écran courant
 * étant le dernier). `null` quand la pile n'en contient aucune : l'appelant retombe alors sur la
 * dernière page de contenu mémorisée. Pur et testé.
 */
internal fun contentReturnTarget(routes: List<String>): String? =
    routes.asReversed().drop(1)
        .map { it.substringBefore("/") }
        .firstOrNull { it in CONTENT_ROUTES }

/**
 * Écrans utilitaires : on les quitte d'un seul retour vers la dernière destination de contenu,
 * sans avoir à remonter l'empilement des écrans précédents.
 */
private val UTILITY_ROUTES = setOf(
    "starred", "search", "rules", "dedup", "stats", "settings", "login", "backup", "feedly-signin", "inoreader-signin", "oauth", "about", "changelog"
)

/**
 * Bandeaux des règles notifiantes : un par règle, empilés en bas de l'écran de contenu.
 * Trois bandeaux et demi visibles ([BANNER_HEIGHT] × 3,5 + les trois écarts), le quatrième à
 * moitié coupé indiquant la suite ; au-delà, la pile défile.
 *
 * Deux précautions qui n'ont l'air de rien :
 * - [page] rouvre le fondu (150 ms, le même que les transitions de navigation) : au retour sur une
 *   liste, les bandeaux apparaissaient pleins avant que la page ne soit peinte.
 * - [key] par règle : sans lui, fermer un bandeau faisait glisser l'effet d'appui sur le suivant
 *   (Compose réutilisait l'emplacement du bandeau supprimé pour son voisin).
 */
@Composable
private fun RuleBanners(
    notices: List<com.pressia.data.RuleNotice>,
    page: String,
    navButtons: Boolean,
    onSee: (com.pressia.data.Rule) -> Unit,
    onClose: (String) -> Unit
) {
    if (notices.isEmpty()) return
    val appear = remember(page) { Animatable(0f) }
    LaunchedEffect(appear) { appear.animateTo(1f, tween(150)) }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                .then(if (navButtons) Modifier else Modifier.navigationBarsPadding())
                .padding(horizontal = 12.dp)
                .padding(bottom = 84.dp)
                .graphicsLayer { alpha = appear.value }
                // Trois bandeaux et **demi** : le quatrième à moitié coupé dit qu'il y en a
                // d'autres et qu'on peut faire défiler la pile.
                .heightIn(max = BANNER_HEIGHT * 3.5f + 18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            notices.forEach { notice ->
                key(notice.rule.id) {
                    Surface(
                        Modifier.fillMaxWidth().height(BANNER_HEIGHT),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        tonalElevation = 3.dp
                    ) {
                        Row(
                            Modifier.padding(start = 12.dp, end = 4.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Rule, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(
                                    if (notice.fresh > 1) R.string.rule_notice_many else R.string.rule_notice_one,
                                    notice.rule.name, notice.fresh
                                ),
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall
                            )
                            TextButton(onClick = { onSee(notice.rule) }) { Text(stringResource(R.string.ui_voir)) }
                            IconButton(onClick = { onClose(notice.rule.id) }) {
                                Icon(Icons.Filled.Close, stringResource(R.string.ui_fermer_le_bandeau))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Hauteur d'un bandeau de règle (trois tiennent sous [BANNER_HEIGHT] × 3 + 12 dp). */
private val BANNER_HEIGHT = 48.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScaffoldWithMenu(
    title: String,
    onMenu: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    vm: PressVM,
    content: @Composable () -> Unit
) {
    Scaffold(topBar = {
        TopAppBar(title = { ViewTitle(icon, title) },
            navigationIcon = { IconButton(onMenu) { Icon(Icons.Filled.Menu, stringResource(R.string.ui_menu)) } },
            // Barre resserrée (54 dp au lieu de 64) : l'espace entre la barre d'état et le haut
            // du titre tombe à ~19 dp, et celui sous le titre suit.
            expandedHeight = 54.dp)
    }) { pad ->
        Box(Modifier.padding(pad)) { content() }
    }
}
