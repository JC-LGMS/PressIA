// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.selection.rememberSelectionState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.PointerInputScope
import android.os.SystemClock
import androidx.lifecycle.LifecycleEventObserver
import com.pressia.data.PressRepository
import com.pressia.data.readCapped
import com.pressia.data.local.ArticleEntity
import com.pressia.data.local.ThumbStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/** Contenu RSS d'origine d'un article (jamais le HTML extrait par Readability, pour éviter
 * les allers-retours dégradés). */
fun rssHtml(a: ArticleEntity?): String? = a?.summary?.takeIf { it.isNotBlank() } ?: a?.content

/**
 * Version « flux » d'un article, hors extraction Readability : le HTML livré par le flux ou le
 * compte quand il est déjà lisible en entier — un flux « complet » en donne plus que son extrait
 * RSS — sinon l'extrait. C'est la version affichée à l'ouverture, et celle que retrouve
 * « Revenir à l'extrait RSS » : une extraction ne doit jamais se faire passer pour elle.
 */
fun feedHtml(a: ArticleEntity?): String? {
    val c = a?.content
    return if (a != null && !a.fullFetched && com.pressia.data.readability.Readability.isUsableFull(c)) c
    else rssHtml(a)
}

/**
 * Écran article : extrait RSS, double-tap et balayages configurables (défaut : Readability
 * et navigation), partage système.
 *
 * Les images suivent les mêmes gestes que l'article : un simple tap ouvre la visionneuse, un
 * double-tap déclenche l'action réglée pour le double-tap (voir `ImageTap`) — l'image applique
 * donc elle-même [doubleTap], qui est déjà la valeur courante au recomposé.
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ArticleScreen(
    vm: PressVM,
    articleId: String,
    /**
     * Liste de l'écran appelant (Favoris, Recherche, Doublons) pour le balayage : fournie par
     * l'entrée de navigation, elle survit à un détour. `null` = périmètre du flux courant.
     */
    neighbours: List<String>? = null,
    onBack: () -> Unit,
    onMenu: () -> Unit,
    /**
     * Balayage horizontal vers un voisin : l'appelant retient l'article affiché (état de
     * l'entrée de navigation), pour qu'on le retrouve en revenant sur cet écran.
     */
    onShowArticle: (String) -> Unit,
    /** Ouvre la recherche sur le périmètre de l'article (action « Recherche », Réglages). */
    onSearch: (Scope) -> Unit = {}
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // Cycle de vie de l'écran : le chronomètre de lecture s'arrête avec l'application.
    val lifecycleOwner = LocalLifecycleOwner.current
    var article by remember { mutableStateOf<ArticleEntity?>(null) }
    var feedName by remember { mutableStateOf<String?>(null) }
    var feedSub by remember { mutableStateOf<com.pressia.data.local.SubscriptionEntity?>(null) }
    var viewerUrl by remember { mutableStateOf<String?>(null) }
    var html by remember { mutableStateOf<String?>(null) }
    var fullMode by remember { mutableStateOf(false) }
    var loadingFull by remember { mutableStateOf(false) }
    // Message d'échec de l'extraction (« rester en mode flux RSS ») ; null quand tout va bien.
    var fullIssue by remember { mutableStateOf<String?>(null) }
    val fontSize by vm.fontSize.collectAsState()
    val titleSp by vm.articleTitle.collectAsState()
    // Icônes configurées en Réglages, dans l'ordre choisi (le menu reste toujours en dernier).
    val topActions by vm.articleActions.collectAsState()
    // Gestes configurés en Réglages (double-tap, balayages gauche/droite).
    val doubleTap by vm.doubleTapAction.collectAsState()
    val swipeLeft by vm.articleSwipeLeft.collectAsState()
    val swipeRight by vm.articleSwipeRight.collectAsState()
    val swipeUp by vm.articleSwipeUp.collectAsState()
    val swipeDown by vm.articleSwipeDown.collectAsState()
    // Bouton « écouter l'article » : réglage coupé par défaut.
    val speechEnabled by vm.articleSpeech.collectAsState()
    val speechAutoNext by vm.speechAutoNext.collectAsState()
    var speedMenu by remember { mutableStateOf(false) }
    // Un doigt posé sur un lecteur (barre d'avancée, pincer, plein écran) lui appartient : le
    // balayage d'article ne doit pas le confisquer, sinon tirer la barre de la vidéo change
    // d'article au lieu d'avancer dans la vidéo.
    val inPlayer = remember { mutableStateOf(false) }
    // Le nœud du lecteur peut disparaître sous le doigt (corps remplacé au retour de
    // Readability, changement d'article) : aucun relevé n'arrive plus et le drapeau resterait
    // vrai, coupant double-appui et balayages jusqu'à la sortie de l'écran.
    LaunchedEffect(articleId, html) { inPlayer.value = false }
    // Barre de sélection du texte : celle du système (copier, tout sélectionner) complétée par
    // « Rechercher sur Internet » et « Traduire ».
    val textToolbar = remember { ArticleTextToolbar() }
    // État de sélection de Compose (1.12) : `clear()` retire la sélection sans recréer le texte —
    // recréer la zone (`key`) rafraîchissait toute la page, images comprises.
    val selectionState = rememberSelectionState()
    LaunchedEffect(articleId) { selectionState.clear() }

    // Voisins du balayage horizontal (ordre du plus récent au plus ancien) : la liste de l'écran
    // qui a ouvert l'article — celle des favoris quand on vient des Favoris, sinon celle du flux
    // principal. Sans elle, un favori absent du périmètre du flux n'avait aucun voisin, et le
    // geste revenait en arrière au lieu de passer au favori suivant ou précédent.
    // Fixée pour la durée de l'écran et non par article : le balayage change d'article sans
    // changer d'écran, et la liste peut se reconstruire en fond (synchro, filtre).
    // Rattrapée tant qu'elle est vide : à la reprise après mort du processus, `vm.scanIds`
    // arrive après la première composition — sans quoi plus aucun balayage de navigation.
    // Voisins fournis par l'écran appelant (Favoris, Recherche, Doublons) : cette liste est la
    // sienne, on ne la remplace pas en cours de route (`null` = liste du périmètre courant).
    val ownNeighbours = remember { neighbours }
    var ids by remember { mutableStateOf(ownNeighbours ?: vm.scanIds) }
    LaunchedEffect(vm.scanIds) {
        if (ids.isEmpty()) {
            // L'article ouvert vient d'être marqué lu : sous « non-lus seuls », il ne figure plus
            // dans `scanIds`, et sans lui le balayage n'avait aucun voisin (« pas d'article plus
            // ancien » puis retour à la liste). `keep` le réinsère à sa place.
            ids = if (articleId in vm.scanIds) vm.scanIds
            else vm.moreScanIds(vm.scanIds.size, articleId)
        }
    }
    val idx = ids.indexOf(articleId)
    val prevId = if (idx > 0) ids[idx - 1] else null
    val nextId = if (idx >= 0 && idx < ids.lastIndex) ids[idx + 1] else null
    // Les voisins du périmètre s'arrêtent à KEEP_MAX : en approchant du bout, on demande la suite
    // (KEEP_MAX de plus), sinon le balayage annonçait « pas d'article plus ancien » alors que la
    // liste en a d'autres. Rien à demander pour une liste fournie par l'écran appelant.
    var scanEnded by remember { mutableStateOf(false) }
    LaunchedEffect(articleId, ids) {
        if (ownNeighbours != null || scanEnded) return@LaunchedEffect
        val here = ids.indexOf(articleId)
        if (here < 0 || here < ids.lastIndex - 1) return@LaunchedEffect
        val more = vm.moreScanIds(ids.size, articleId)
        if (more.size > ids.size) ids = more else scanEnded = true
    }
    var offsetX by remember(articleId) { mutableFloatStateOf(0f) }
    // Course du doigt réellement parcourue, dans les deux sens et même quand le geste n'a rien à
    // faire (voisin absent) : c'est elle qui déclenche le message « pas d'article plus ancien ».
    var dragX by remember(articleId) { mutableFloatStateOf(0f) }
    var dragging by remember(articleId) { mutableStateOf(false) }
    // Course verticale du balayage haut/bas, comptée seulement quand l'article est déjà au bord
    // (bas pour un geste vers le haut, haut pour un geste vers le bas).
    var dragY by remember(articleId) { mutableFloatStateOf(0f) }
    // Déplacement visible du contenu pendant ce balayage, comme l'horizontale ([offsetX]) : le
    // doigt emmène la page avec lui et l'on voit ce qui va se passer.
    var offsetY by remember(articleId) { mutableFloatStateOf(0f) }
    // Balayage vertical en cours (l'horizontale a déjà `dragging`) : l'icône du geste s'affiche.
    var swipingY by remember(articleId) { mutableStateOf(false) }
    // Le défilement repart du haut à chaque article : sans clé, le voisin ouvert par balayage
    // s'affichait à la position de l'article quitté.
    val scrollState = remember(articleId) { ScrollState(0) }
    // Hauteur visible de l'article, en pixels : la barre de défilement en déduit la longueur du
    // curseur (part visible du contenu). Mesurée après la marge, donc c'est bien la fenêtre de
    // défilement. Zéro tant que la mise en page n'a pas eu lieu : aucune barre dessinée.
    var viewportPx by remember { mutableIntStateOf(0) }

    // Découpage jsoup hors du fil principal, partagé par l'affichage et la lecture vocale : un
    // article complet fait jusqu'à 300 000 caractères, et l'analyse bloquait l'ouverture.
    // HTML dont proviennent les blocs : la lecture d'un article ne démarre pas sur ceux du
    // précédent, remplacés un frame plus tard.
    var blocksForHtml by remember { mutableStateOf<String?>(null) }
    val blocks by produceState(emptyList<ABlock>(), html, article?.url) {
        // Vider d'abord : sans cela, le corps de l'article précédent restait affiché sous
        // le titre du nouveau pendant le découpage (jusqu'à quelques centaines de ms).
        value = emptyList()
        value = withContext(Dispatchers.Default) {
            articleBlocks(html.orEmpty(), article?.url.orEmpty())
        }
        blocksForHtml = html
    }
    // Écoute de l'article (TTS système) : la session vit dans le ViewModel, elle survit donc au
    // retour à la liste des flux et reprend sur l'article qu'on ouvre ensuite.
    val speech = vm.speech
    val speechText = remember(article?.title, blocks) {
        articleSpeechText(article?.title, blocks)
    }
    // Démarre la lecture sur l'article affiché quand la session est ouverte (ouverture depuis la
    // liste, changement d'article). `isReading` évite de relire l'article déjà en cours au retour
    // d'un détour ; `blocksForHtml` évite de lire les blocs de l'article précédent, remplacés un
    // frame plus tard.
    LaunchedEffect(article?.id, articleId, html, blocksForHtml, speechText) {
        if (speech.active && !speech.isReading(speechText) && article?.id == articleId &&
            html != null && blocksForHtml == html && blocks.isNotEmpty()
        ) {
            speech.start(speechText)
        }
    }
    // Fin de l'article : la barre reste ouverte avec l'icône « relire ». L'enchaînement
    // automatique (Réglages, décoché par défaut) passe au suivant plus ancien en l'annonçant.
    LaunchedEffect(articleId, speech.finished, speechAutoNext, nextId) {
        if (!speech.finished || !speechAutoNext) return@LaunchedEffect
        if (nextId != null) {
            speech.announceNextArticle()
            speech.stopForNavigation()
            onShowArticle(nextId)
        } else {
            toast(ctx, "Dernier article de la liste")
        }
    }

    /**
     * Extraction de l'article complet (voir `ensureFull`). En ouverture automatique (mode
     * épinglé), pas de toast de succès : un toast par article ouvert serait du bruit — seul
     * l'échec reste visible (carte + message).
     *
     * En cas d'échec l'écran **reste sur la version du flux** ([feedHtml]) : le message explique
     * pourquoi, et l'extrait RSS n'est jamais remplacé par un contenu tronqué.
     */
    suspend fun loadFull(quiet: Boolean = false) {
        val a = article ?: return
        loadingFull = true
        try {
            val res = vm.repo.ensureFull(a.id)
            // Un balayage a pu changer d'article pendant l'extraction : ce résultat-là ne doit
            // pas écraser l'écran (on y verrait le titre et le corps de A sous l'article B).
            // Lire l'état courant, pas le `articleId` capturé par cette composition.
            if (a.id != article?.id) return
            // La base a pu changer (extraction enregistrée, cache vérolé purgé) : c'est elle qui
            // dit quelle version du texte s'affiche.
            val fresh = vm.repo.article(a.id) ?: a
            article = fresh
            fullIssue = when (res.outcome) {
                PressRepository.FullOutcome.OK -> null
                PressRepository.FullOutcome.BLOCKED ->
                    "Extraction impossible sur ce site (protection anti-robot, abonnement ou page JavaScript). " +
                        "L'article reste affiché dans sa version du flux RSS."
                PressRepository.FullOutcome.FAILED ->
                    "Extraction impossible (site injoignable ou page illisible). " +
                        "L'article reste affiché dans sa version du flux RSS."
            }
            if (res.outcome == PressRepository.FullOutcome.OK && !res.html.isNullOrBlank()) {
                html = res.html
                fullMode = true
            } else {
                // `feedHtml` analyse le HTML (jusqu'à 300 Ko) : hors du fil principal.
                html = withContext(Dispatchers.Default) { feedHtml(fresh) }
                fullMode = false
                // L'épingle Readability vaut pour tous les articles : un site qui refuse
                // l'extraction la relâche, sinon elle resterait posée sans effet.
                if (quiet) vm.readabilityOn = false
            }
            if (!quiet) toast(ctx, fullIssue ?: "Article complet affiché")
        } finally { loadingFull = false }
    }

    LaunchedEffect(articleId) {
        val a = vm.repo.article(articleId)
        if (a == null) {
            // Ligne partie pendant qu'on était ailleurs (rétention, flux supprimé, compte
            // déconnecté) : l'écran restait blanc, sans rien dire. On revient à la liste.
            toast(ctx, "Article supprimé")
            onBack()
            return@LaunchedEffect
        }
        article = a
        // Marqué lu tout de suite, avant l'analyse du HTML : l'écriture attendait la fin du
        // décodage de la page (jusqu'à 300 Ko de corps, parsés par Jsoup) et de deux requêtes,
        // si bien que la ligne restait en gras dans la liste — au retour rapide, elle ne
        // s'estompait qu'une seconde plus tard.
        if (a.unread) {
            vm.setRead(a.id, false)
            article = a.copy(unread = false)
        }
        // La copie Readability mise en cache n'est affichée que si l'article est encore en mode
        // complet (`fullFetched`) ; sinon c'est la version du flux (voir `feedHtml`) : couper le
        // mode vaut pour les réouvertures, pas seulement pour l'instant de l'appui.
        // Cache vérolé (anti-robot/paywall) : jamais affiché, repli sur la version du flux.
        // `isUsableFull` et `feedHtml` parsent le HTML avec Jsoup : hors du fil principal, sinon
        // l'ouverture d'un long article saccade avant la première image.
        val (extracted, feed) = withContext(Dispatchers.Default) {
            val ex = if (a.fullFetched &&
                com.pressia.data.readability.Readability.isUsableFull(a.content)
            ) a.content else null
            ex to (ex ?: feedHtml(a))
        }
        html = feed
        fullMode = extracted != null
        // Le message d'échec vaut pour l'article où il a été produit : changer d'article l'efface.
        fullIssue = null
        feedName = vm.repo.feedTitle(a.feedId)
        feedSub = vm.repo.subscription(a.feedId)
        // Mode épinglé par l'icône Readability : chaque article ouvert passe en complet.
        if (vm.readabilityOn) loadFull(quiet = true)
    }
    // Chronomètre par article : il repart à chaque balayage vers un autre article.
    // Il ne compte que l'application au premier plan : ouvrir Chrome (onglet intégré compris),
    // éteindre l'écran ou passer à une autre application l'arrête et enregistre le temps déjà
    // lu ; le retour le reprend, sous la même ouverture — un aller-retour reste **une** lecture.
    // L'heure d'arrivée et le temps déjà compté survivent à une rotation : sinon chaque
    // changement d'orientation créait une seconde visite pour la même lecture.
    val openedAt = rememberSaveable(articleId) { System.currentTimeMillis() }
    var elapsedMs by rememberSaveable(articleId) { mutableLongStateOf(0L) }
    var since by remember(articleId) { mutableStateOf<Long?>(null) }
    fun resume(now: Long) { if (since == null) since = now }
    fun pause(now: Long) {
        val started = since ?: return
        elapsedMs += (now - started).coerceAtLeast(0L)
        since = null
    }
    LaunchedEffect(articleId) { resume(System.currentTimeMillis()) }
    DisposableEffect(articleId) {
        fun save() {
            // Rien à enregistrer tant que l'article affiché n'est pas celui de cet effet :
            // sinon le temps du voisin qui charge encore était crédité à l'article précédent.
            val cur = article ?: return
            if (cur.id != articleId) return
            pause(System.currentTimeMillis())
            val secs = (elapsedMs / 1000).toInt()
            if (secs <= 0) return
            vm.logReading(cur.id, cur.feedId, openedAt, secs)
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> save()
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> resume(System.currentTimeMillis())
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            save()
            // Quitter l'article coupe le son immédiatement ; la session reste ouverte pour
            // reprendre sur l'article suivant qu'on ouvrira.
            speech.stopForNavigation()
        }
    }

    /**
     * Icône Readability : épingle le mode complet pour tous les articles ouverts
     * (voir `readabilityOn`), ou le coupe manuellement (article courant + session).
     * Double-tap et pastille du bas passent par ici aussi : une seule bascule, une seule
     * icône, partout pareil.
     * Coupure dès que le mode est actif *d'une façon ou d'une autre* (article en complet
     * ou épingle posée) : sinon, sur un site bloquant l'extraction, l'épingle restait
     * posée sans aucun moyen de la retirer (article jamais en complet, icône éteinte).
     */
    suspend fun toggleReadability() {
        // Le texte change sous la lecture : on coupe plutôt que de lire l'ancienne version.
        speech.stop()
        val a = article ?: return
        if (fullMode || vm.readabilityOn) {
            // Version du flux : le HTML du flux quand il est déjà lisible en entier, sinon
            // l'extrait RSS (voir `feedHtml`) — sans ça, un article du flux déjà complet
            // revenait tronqué au petit extrait. Analyse Jsoup hors du fil principal.
            val back = withContext(Dispatchers.Default) { feedHtml(a) }
            html = back
            fullMode = false
            fullIssue = null
            vm.readabilityOn = false
            // La coupe est persistée : l'article rouvert affiche la version du flux, pas la copie
            // Readability restée en base (l'épingle de session, elle, suit `readabilityOn`).
            if (back != null) vm.repo.revertFullContent(a.id, back)
            toast(ctx, "Extrait RSS affiché")
        } else {
            vm.readabilityOn = true
            loadFull()
        }
    }

    /** Actions de la barre et des gestes, en un seul endroit : icônes, double-tap, balayages. */
    fun doStar() {
        article?.let {
            // Même étoile effective que dans les listes : « Read later » du compte (Feedly,
            // Inoreader), étoile locale ailleurs.
            val on = vm.starState(it)
            vm.setStar(it.id, !on)
            // Le dépôt efface aussi l'étoile locale héritée pour un article de compte (son étoile
            // EST son « Read later ») : la copie optimiste doit perdre les deux, sinon l'icône
            // restait pleine alors que la liste (base) n'affichait plus d'étoile.
            article = if (vm.isSavedInAccount(it)) it.copy(laterSaved = !on, starred = false)
            else it.copy(starred = !on)
            toast(ctx, if (!on) "Ajouté aux favoris" else "Retiré des favoris")
        }
    }
    fun doRead() {
        article?.let {
            vm.setRead(it.id, !it.unread); article = article?.copy(unread = !it.unread)
            toast(ctx, if (!it.unread) "Marqué comme non lu" else "Marqué comme lu")
        }
    }
    fun doShare() {
        article?.let { shareArticle(ctx, it) }
    }
    fun doInstapaper() {
        article?.let { vm.sendOrAskInstapaper(it) { toast(ctx, it) } }
    }
    /** Geste configurable (double-tap, balayage non navigant) : la navigation reste à l'appelant. */
    fun fireArticleAction(act: String) {
        when (act) {
            "readability" -> scope.launch { toggleReadability() }
            "star" -> doStar()
            "read" -> doRead()
            "share" -> doShare()
            "instapaper" -> doInstapaper()
            "search" -> article?.let {
                onSearch(Scope(feedId = it.feedId, label = prettyFeedTitle(feedName ?: it.feedTitle)))
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                    title = {},
                    navigationIcon = {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            IconButton({ onBack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "retour") }
                            FeedAvatar(feedSub, 28)
                        }
                    },
                    actions = {
                        topActions.forEach { id ->
                            when (id) {
                                "search" -> IconButton({ fireArticleAction("search") }) {
                                    Icon(Icons.Filled.Search, "rechercher")
                                }
                                "instapaper" -> IconButton({ doInstapaper() }) {
                                    Icon(Icons.Filled.BookmarkAdd, "envoyer vers Instapaper")
                                }
                                "star" -> IconButton({ doStar() }) {
                                    // Favori dans la couleur dominante de l'application.
                                    Icon(
                                        if (article?.let { vm.starState(it) } == true) Icons.Filled.Star else Icons.Filled.StarBorder,
                                        "favori", tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                "read" -> IconButton({ doRead() }) {
                                    Icon(
                                        // Non lu = plein, lu = vide. Pastille franche (plus sombre que le
                                        // rond des listes) : c'est un bouton d'action, pas un indicateur.
                                        if (article?.unread == true) Icons.Filled.Circle else Icons.Filled.RadioButtonUnchecked,
                                        if (article?.unread == true) "marquer lu" else "marquer non lu",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                "share" -> IconButton({ doShare() }) { Icon(Icons.Filled.Share, "partager") }
                                // Épinglé ou affiché en complet : icône pleine (teinte dominante,
                                // comme le favori actif) ; sinon icône vide. Les deux états
                                // comptent : sur un site bloquant, l'épingle est active alors que
                                // l'article reste en extrait — l'icône pleine le montre et permet
                                // de la retirer d'un second appui (voir `toggleReadability`).
                                "readability" -> IconButton({ scope.launch { toggleReadability() } }) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ChromeReaderMode, "article complet",
                                        tint = if (fullMode || vm.readabilityOn) MaterialTheme.colorScheme.primary
                                        else LocalContentColor.current
                                    )
                                }
                            }
                        }
                        IconButton(onMenu) { Icon(Icons.Filled.Menu, "menu") }
                    },
                    // Barre resserrée (54 dp au lieu de 64, voir `ScaffoldWithMenu`) : l'espace
                    // entre la barre d'état et le haut du titre tombe à ~19 dp.
                    expandedHeight = 54.dp
                )
        }
    ) { pad ->
        // Balayage horizontal configurable : navigation par défaut (gauche → plus ancien,
        // droite → plus récent), sinon l'action choisie en Réglages. Le contenu suit le doigt,
        // puis l'action part au relâchement (seuil 120 px, sinon retour). « Aucun » fige le
        // sens, comme l'absence de voisin avant.
        val leftNav = swipeLeft == "older"
        val rightNav = swipeRight == "newer"
        val upNav = swipeUp == "older"
        val downNav = swipeDown == "newer"
        Box(
            Modifier.padding(pad).fillMaxSize()
                // Double appui au niveau le plus haut, dans le passage Initial (voir
                // `detectDoubleTapInitial`).
                .pointerInput(doubleTap) {
                    detectDoubleTapInitial({ inPlayer.value }) { fireArticleAction(doubleTap) }
                }
        ) {
        // Texte sélectionnable (appui long, puis poignées ou « Tout sélectionner ») : la
        // sélection vit dans la colonne défilante, donc dans le texte lui-même, et la barre de
        // défilement comme les badges de balayage restent en dehors.
        CompositionLocalProvider(LocalTextToolbar provides textToolbar) {
        SelectionContainer(state = selectionState, modifier = selectionAnchor(textToolbar)) {
        Column(
            Modifier.fillMaxSize().padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 8.dp)
                // Taille de la fenêtre de défilement, relevée là où la colonne est mesurée
                // (après la marge de page, avant `verticalScroll` qui, lui, voit le contenu
                // entier) : c'est l'échelle de la barre de défilement.
                .onSizeChanged { viewportPx = it.height }
                .verticalScroll(scrollState)
                // Balayage gauche/droite, posé **après** `verticalScroll` : il voit l'évènement
                // avant le défilement (passage montant) et le consomme dès qu'il démarre — le
                // contenu ne monte/descend plus pendant un balayage horizontal.
                .pointerInput(prevId, nextId, swipeLeft, swipeRight) {
                    if (prevId != null || nextId != null || swipeLeft != "none" || swipeRight != "none") {
                    detectArticleSwipe(
                        // Un doigt posé sur un lecteur ne déclenche pas le balayage : sans cette
                        // exception, le moindre déplacement horizontal lui envoyait un
                        // `pointercancel` et la barre d'avancée de la vidéo ne répondait plus.
                        onPlayer = { inPlayer.value },
                        blocked = { swipingY },
                        onStart = { dragging = true; dragX = 0f },
                        onDrag = { change, amount ->
                            change.consume()
                            // Course brute du doigt : sert au relâchement, même quand le contenu ne
                            // suit pas (voir `dragX`).
                            dragX = (dragX + amount).coerceIn(-600f, 600f)
                            // Sans voisin, le sens « navigation » ramène à la liste : le contenu
                            // suit le doigt comme pour un article suivant (badge « retour »).
                            val go = if (amount < 0) (!leftNav && swipeLeft != "none") || leftNav
                            else (!rightNav && swipeRight != "none") || rightNav
                            // Le contenu ne suit le doigt que si le geste aboutit à quelque chose.
                            offsetX = if (go) dragX else 0f
                        },
                        onEnd = {
                            dragging = false
                            when {
                                dragX <= -SWIPE_PX && leftNav && nextId != null -> onShowArticle(nextId)
                                dragX >= SWIPE_PX && rightNav && prevId != null -> onShowArticle(prevId)
                                // Sens « navigation » sans voisin : on revient à la liste (retour)
                                // et on garde le toast informatif.
                                dragX <= -SWIPE_PX && leftNav -> { toast(ctx, "Pas d'article plus ancien"); onBack() }
                                dragX >= SWIPE_PX && rightNav -> { toast(ctx, "Pas d'article plus récent"); onBack() }
                                dragX <= -SWIPE_PX && !leftNav && swipeLeft != "none" -> fireArticleAction(swipeLeft)
                                dragX >= SWIPE_PX && !rightNav && swipeRight != "none" -> fireArticleAction(swipeRight)
                            }
                            offsetX = 0f
                            dragX = 0f
                        },
                        onCancel = { dragging = false; offsetX = 0f; dragX = 0f }
                    )
                    }
                }
                // Balayage haut/bas : il ne prend le geste que là où l'article ne peut plus
                // défiler (bas atteint vers le haut, haut atteint vers le bas) ; partout ailleurs
                // le défilement reste maître.
                .pointerInput(prevId, nextId, swipeUp, swipeDown) {
                    detectArticleVerticalSwipe(
                        onPlayer = { inPlayer.value },
                        atTop = { scrollState.value <= 0 },
                        atBottom = { scrollState.value >= scrollState.maxValue },
                        blocked = { dragging },
                        onStart = { dragY = 0f; offsetY = 0f; swipingY = true },
                        onDrag = { dy ->
                            dragY = (dragY + dy).coerceIn(-600f, 600f)
                            // Le contenu suit le doigt quand le geste aboutit à quelque chose
                            // (voisin dans ce sens, retour à la liste, ou action configurée) —
                            // même règle que l'horizontale.
                            val go = if (dy < 0) (!upNav && swipeUp != "none") || upNav
                            else (!downNav && swipeDown != "none") || downNav
                            offsetY = if (go) dragY else 0f
                        },
                        onEnd = {
                            when {
                                dragY <= -SWIPE_Y_PX && upNav && nextId != null -> onShowArticle(nextId)
                                dragY >= SWIPE_Y_PX && downNav && prevId != null -> onShowArticle(prevId)
                                // Sens « navigation » sans voisin : on revient à la liste (comme
                                // le balayage horizontal), le message disant pourquoi.
                                dragY <= -SWIPE_Y_PX && upNav -> { toast(ctx, "Pas d'article plus ancien"); onBack() }
                                dragY >= SWIPE_Y_PX && downNav -> { toast(ctx, "Pas d'article plus récent"); onBack() }
                                dragY <= -SWIPE_Y_PX && !upNav && swipeUp != "none" -> fireArticleAction(swipeUp)
                                dragY >= SWIPE_Y_PX && !downNav && swipeDown != "none" -> fireArticleAction(swipeDown)
                            }
                            dragY = 0f
                            offsetY = 0f
                            swipingY = false
                        },
                        onCancel = { dragY = 0f; offsetY = 0f; swipingY = false }
                    )
                }
                .graphicsLayer { translationX = offsetX; translationY = offsetY }
        ) {
            // Le titre ouvre l'article d'origine dans le navigateur externe.
            // Nettoyé une seule fois par titre : `cleanTitle` (jsoup) était rejoué à chaque
            // image de balayage, avec tout le corps de l'article.
            val displayTitle = remember(article?.title) {
                com.pressia.data.remote.cleanTitle(article?.title).ifBlank { article?.title ?: "" }
            }
            Text(
                displayTitle,
                fontSize = titleSp.sp,
                lineHeight = (titleSp + 4).sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                modifier = Modifier.clickable(
                    enabled = !article?.url.isNullOrBlank(),
                    onClick = { article?.url?.let { openUrl(ctx, it) } }
                )
            )
            // Source et date sous le titre (et plus au-dessus) : source à gauche, date à droite.
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                // Nom du flux et, quand la précision apprend quelque chose, son compte : même
                // police, accrochés par « - » (voir `showFeedAccount`). Le compte (la source :
                // Feedly, Inoreader, Local) en gris foncé — le nom du flux reste en couleur
                // primaire, sinon deux informations différentes se lisaient pareil.
                val accountLabel = if (com.pressia.data.showFeedAccount(vm.accounts, vm.localFeeds))
                    com.pressia.data.feedAccountLabel(feedSub?.provider, vm.accounts) else null
                val feedPart = feedName?.takeIf { it.isNotBlank() }?.let { prettyFeedTitle(it) }
                if (feedPart != null || accountLabel != null) {
                    Row(
                        Modifier.weight(1f),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        if (feedPart != null) {
                            Text(feedPart, style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f, fill = false), maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                        }
                        if (accountLabel != null) {
                            Text(
                                (if (feedPart != null) " - " else "") + accountLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else Spacer(Modifier.weight(1f))
                Text(
                    article?.let { fmtDate(it.published) } ?: "",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            if (!article?.author.isNullOrBlank()) {
                Text(article?.author ?: "", style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.height(8.dp))
            if (loadingFull) LinearProgressIndicator(Modifier.fillMaxWidth())
            fullIssue?.let { msg ->
                Card(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Text(
                        "$msg Ouvrez l'article dans le navigateur pour le lire en entier.",
                        Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            // Image principale du flux (mise en cache hors-ligne), masquée si l'extrait RSS affiche
            // déjà cette image (doublon) ou en mode complet (images de la page extraite).
            //
            // Les images passent par [thumbModel] : quand l'URL a déjà été téléchargée en miniature
            // à la synchronisation — c'est le cas de `imageUrl`, et de la première image du corps
            // quand le flux n'a pas d'`enclosure` — le fichier local est affiché au lieu d'être
            // retéléchargé. La copie locale est au gabarit des bannières (carré de la largeur
            // d'écran) : le gain est un aller-retour réseau en moins à chaque ouverture, la
            // contrepartie une image haute agrandie au pincement.
            val heroUrl = article?.imageUrl?.takeIf { it.startsWith("http") }
            // Recalculé seulement quand l'image ou les blocs changent, pas à chaque image de
            // balayage (chaque test `isSameImage` nettoie deux URL par regex).
            val heroDuplicate = remember(heroUrl, blocks) {
                heroUrl != null && blocks.any { it is ABlock.I && isSameImage(it.url, heroUrl) }
            }
            if (heroUrl != null && !fullMode && !heroDuplicate) {
                ArticleImage(heroUrl, onOpen = { viewerUrl = heroUrl },
                    onDoubleTap = { fireArticleAction(doubleTap) })
            }
            // Bloc indexé par article : sans clé, Compose réutilisait l'emplacement d'une vidéo
            // d'un article à l'autre (lecteur resté monté sur le suivant).
            //
            // Une seule vidéo à l'écran : lancer la suivante met la précédente en pause (deux
            // lecteurs jouaient leur son en même temps dans un article à plusieurs vidéos).
            var playingVideo by remember(articleId) { mutableStateOf<String?>(null) }
            blocks.forEachIndexed { index, b ->
                androidx.compose.runtime.key(articleId, index) {
                    when (b) {
                        // Les liens du paragraphe sont dans le texte (annotations de lien) : la phrase
                        // reste d'un seul tenant, le lien ne passe plus à la ligne.
                        is ABlock.T -> ArticleTextBlock(b, MaterialTheme.colorScheme.primary, fontSize)
                        is ABlock.Table -> ArticleTable(b, fontSize)
                        is ABlock.I -> ArticleImage(b.url, onOpen = { viewerUrl = b.url },
                            onDoubleTap = { fireArticleAction(doubleTap) })
                        is ABlock.L -> Text(
                            text = b.text,
                            fontSize = fontSize.sp,
                            lineHeight = (fontSize + 6).sp,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.primary,
                                textDecoration = TextDecoration.Underline
                            ),
                            modifier = Modifier.padding(bottom = 8.dp)
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { openUrl(ctx, b.url) },
                                    onDoubleClick = { fireArticleAction(doubleTap) }
                                )
                        )
                        is ABlock.V -> VideoPlayer(
                            url = b.url,
                            poster = b.poster,
                            embed = b.embed,
                            playing = playingVideo == b.url,
                            onPlay = { playingVideo = b.url },
                            modifier = Modifier.padding(bottom = 8.dp).fillMaxWidth()
                                .playerGesture(inPlayer)
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            article?.url?.takeIf { it.isNotBlank() }?.let { url ->
                // Bouton centré : c'est l'action de sortie de l'écran, elle doit sauter aux yeux.
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    OutlinedButton({ openUrl(ctx, url) }) { Text("Ouvrir dans le navigateur") }
                }
            }
            Spacer(Modifier.height(12.dp))
            Spacer(Modifier.height(12.dp))
            if (fullMode || vm.readabilityOn) AssistChip({ scope.launch { toggleReadability() } }, { Text("Revenir à l'extrait RSS") }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.ChromeReaderMode, null) })
            else AssistChip({ scope.launch { toggleReadability() } }, { Text("Readability : article complet") }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.ChromeReaderMode, null) })
            Spacer(Modifier.height(16.dp))
            // Le bandeau applicatif (fin de synchro…) recouvre le bas de l'écran : quand il
            // est visible, un espace supplémentaire garde la pastille atteignable au scroll
            // (même convention que les boutons haut/bas : hauteur du visuel + 20 dp).
            val bannerLift = LocalBannerLift.current
            if (bannerLift > 0.dp) Spacer(Modifier.height(bannerLift + 20.dp))
        }
        }  // fin de SelectionContainer
        }
        // Barre de défilement : au bord droit, dans la marge de 8 dp que le texte laisse libre.
        // Elle vit hors de la colonne défilante pour deux raisons — ne pas partir avec le
        // contenu quand le balayage horizontal translate la page, et ne pas suivre le
        // défilement lui-même (elle le résume). Pendant un balayage, l'icône du geste occupe ce
        // bord : la barre s'efface pour ne pas se superposer à elle.
        if (!dragging) {
            ArticleScrollBar(
                scrollState,
                viewportPx = viewportPx,
                modifier = Modifier.align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(top = 16.dp, bottom = 16.dp, end = ScrollBarInset)
                    .width(ScrollBarWidth)
            )
        }
        // Icône du geste pendant le balayage : flèche si le sens est la navigation (voisin
        // visé, ou retour à la liste quand il n'y en a plus), sinon l'icône de l'action réglée
        // dans ce sens — mêmes visuels que la bande de balayage des listes. Rien n'est annoncé
        // si le sens ne fait rien (« Aucun ») : un chevron alors que le relâchement déclenche
        // une action serait trompeur. Elle s'assombrit tant que la course n'atteint pas le
        // seuil, puis prend la couleur d'accentuation : on voit quand lâcher.
        if (dragging) {
            val starred = article?.let { vm.starState(it) } == true
            val unread = article?.unread == true
            val leftBadge: Pair<androidx.compose.ui.graphics.vector.ImageVector, String>? = when {
                offsetX > -40f -> null
                leftNav -> if (nextId != null) Icons.Filled.ChevronRight to "article suivant"
                else Icons.AutoMirrored.Filled.List to "retour à la liste"
                else -> gestureActionIcon(swipeLeft, starred, unread)
            }
            leftBadge?.let { (icon, desc) ->
                Icon(
                    icon, desc,
                    Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).size(40.dp),
                    tint = swipeTint(-dragX >= SWIPE_PX)
                )
            }
            val rightBadge: Pair<androidx.compose.ui.graphics.vector.ImageVector, String>? = when {
                offsetX < 40f -> null
                rightNav -> if (prevId != null) Icons.Filled.ChevronLeft to "article précédent"
                else Icons.AutoMirrored.Filled.List to "retour à la liste"
                else -> gestureActionIcon(swipeRight, starred, unread)
            }
            rightBadge?.let { (icon, desc) ->
                Icon(
                    icon, desc,
                    Modifier.align(Alignment.CenterStart).padding(start = 8.dp).size(40.dp),
                    tint = swipeTint(dragX >= SWIPE_PX)
                )
            }
        }
        // Écoute de l'article : une pastille discrète tant que rien ne joue, une barre de
        // commandes pendant la session (lecture/pause, vitesse, arrêt). Elle ne suit pas le
        // contenu qui défile : elle reste à portée de pouce.
        if (speechEnabled && (speech.active || speechText.isNotBlank())) {
            val lift = LocalBannerLift.current
            val bottom = Modifier.align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 12.dp + lift)
            if (speech.active) {
                Surface(shape = RoundedCornerShape(24.dp), tonalElevation = 3.dp, modifier = bottom) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton({ speech.toggle(speechText) }) {
                            when {
                                speech.finished -> Icon(Icons.Filled.Replay, "relire")
                                speech.speaking -> Icon(Icons.Filled.Pause, "pause")
                                else -> Icon(Icons.Filled.PlayArrow, "lecture")
                            }
                        }
                        Box {
                            TextButton({ speedMenu = true }) { Text(speedLabel(speech.speed)) }
                            DropdownMenu(speedMenu, { speedMenu = false }) {
                                SPEECH_SPEEDS.forEach { s ->
                                    DropdownMenuItem(
                                        text = { Text(speedLabel(s)) },
                                        onClick = {
                                            speech.chooseSpeed(s)
                                            vm.setSpeechSpeed((s * 100).roundToInt())
                                            speedMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        IconButton({ speech.stop() }) { Icon(Icons.Filled.Close, "arrêter la lecture") }
                    }
                }
            } else {
                SmallFloatingActionButton(onClick = { speech.toggle(speechText) }, modifier = bottom) {
                    Icon(Icons.Filled.Headphones, "écouter l'article")
                }
            }
        }
        // Même chose pour le balayage haut/bas, dans l'espace libéré : en bas quand la page monte
        // (vers le plus ancien), en haut quand elle descend (vers le plus récent).
        if (swipingY) {
            val starred = article?.let { vm.starState(it) } == true
            val unread = article?.unread == true
            val upBadge: Pair<androidx.compose.ui.graphics.vector.ImageVector, String>? = when {
                offsetY > -40f -> null
                // Flèche comme l'horizontale : elle pointe d'où arrive la page suivante, pas le
                // sens du doigt (vers le haut on va au plus ancien, le chevron descend).
                upNav -> if (nextId != null) Icons.Filled.KeyboardArrowDown to "article suivant"
                else Icons.AutoMirrored.Filled.List to "retour à la liste"
                else -> gestureActionIcon(swipeUp, starred, unread)
            }
            upBadge?.let { (icon, desc) ->
                Icon(
                    icon, desc,
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp).size(40.dp),
                    tint = swipeTint(-dragY >= SWIPE_Y_PX)
                )
            }
            val downBadge: Pair<androidx.compose.ui.graphics.vector.ImageVector, String>? = when {
                offsetY < 40f -> null
                downNav -> if (prevId != null) Icons.Filled.KeyboardArrowUp to "article précédent"
                else Icons.AutoMirrored.Filled.List to "retour à la liste"
                else -> gestureActionIcon(swipeDown, starred, unread)
            }
            downBadge?.let { (icon, desc) ->
                Icon(
                    icon, desc,
                    Modifier.align(Alignment.TopCenter).padding(top = 16.dp).size(40.dp),
                    tint = swipeTint(dragY >= SWIPE_Y_PX)
                )
            }
        }
        }
        // En dernier : le menu de sélection passe devant tout le reste de l'écran.
        SelectionActions(textToolbar, ctx, onClearSelection = { selectionState.clear() }, onSearchInApp = { text ->
            // Recherche locale avec le texte sélectionné, sur le périmètre du flux de l'article
            // (même portée que l'action « Recherche ») et lancée aussitôt.
            // **L'ordre compte** : `onSearch` prépare la portée et vide la requête précédente
            // (ouverture depuis un menu), donc le texte de la sélection s'écrit après.
            article?.let {
                onSearch(Scope(feedId = it.feedId, label = prettyFeedTitle(feedName ?: it.feedTitle)))
            }
            vm.searchQuery = text
            vm.runSearch()
        })
    }
    viewerUrl?.let { ImageViewer(it) { viewerUrl = null } }
}

/** Course minimale d'un balayage horizontal (px) : au-delà, le relâchement agit. */
private const val SWIPE_PX = 120f

/**
 * Idem pour le balayage vertical, plus long : il ne part que du bord de l'article, on le veut
 * délibéré (300 px dans les deux sens).
 */
private const val SWIPE_Y_PX = 300f

/**
 * Couleur de l'icône du geste : sombre tant que la course n'atteint pas le seuil — le
 * relâchement ne fera rien —, couleur d'accentuation dès qu'il agira. `onSurface` plutôt qu'un
 * noir franc : en thème sombre, un noir sur fond sombre disparaîtrait.
 */
@Composable
private fun swipeTint(armed: Boolean): Color =
    if (armed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

/**
 * Icône et libellé d'une action de geste d'article non navigante, pendant le balayage :
 * mêmes visuels que la bande découverte des balayages de liste (voir `ArticleRow`), pour la
 * même action. `null` pour « Aucun » (ou une valeur inconnue) : rien à annoncer.
 */
private fun gestureActionIcon(act: String, starred: Boolean, unread: Boolean): Pair<androidx.compose.ui.graphics.vector.ImageVector, String>? = when (act) {
    "readability" -> Icons.AutoMirrored.Filled.ChromeReaderMode to "Readability"
    "read" -> (if (unread) Icons.Filled.Circle else Icons.Filled.RadioButtonUnchecked) to
        (if (unread) "marquer lu" else "marquer non lu")
    "share" -> Icons.Filled.Share to "partager"
    "instapaper" -> Icons.Filled.BookmarkAdd to "envoyer vers Instapaper"
    "search" -> Icons.Filled.Search to "rechercher"
    "star" -> (if (starred) Icons.Filled.Star else Icons.Filled.StarBorder) to
        (if (starred) "Retirer des favoris" else "Ajouter aux favoris")
    else -> null
}

/**
 * Barre de sélection de l'application : les commandes du système (copier, coller, couper, tout
 * sélectionner) et deux actions propres à la lecture — chercher le texte sur Internet, le
 * traduire. Partagée par l'écran article et les pages de texte (À propos, journal), pour que la
 * sélection s'y comporte pareil.
 *
 * Compose ne livre pas le texte sélectionné à la barre : les deux actions passent donc par la
 * copie (comme « Copier »), puis relisent le presse-papiers. La sélection est copiée au passage.
 */
internal class ArticleTextToolbar : TextToolbar {
    /** Sélection en cours : rectangle (coordonnées de fenêtre) et commandes disponibles. */
    var menu by mutableStateOf<Menu?>(null)
        private set
    /** Point touché qui a créé la sélection (coordonnées de fenêtre). `showMenu` ne donne que le
     *  rectangle de la sélection, décalé de ~65 dp vers le haut dans Compose 1.7 (mesuré) : s'y
     *  accrocher posait le menu plusieurs lignes au-dessus du mot touché. On se sert du doigt, qui
     *  est sur le mot. */
    var anchor by mutableStateOf<Offset?>(null)
    /** Horodatage du dernier `showMenu` : un `hide` immédiat vient d'un autre champ, pas de
     *  l'utilisateur (voir `hide`). */
    private var shownAt = 0L
    /** Sélection que l'utilisateur vient de fermer : Compose la rallume aussitôt après notre
     *  `hide` (la sélection, elle, est toujours active) — on la reconnaît un court instant pour
     *  ne pas la rouvrir. Passé ce délai, une nouvelle sélection au même endroit reste possible. */
    private var dismissedRect: Rect? = null
    private var dismissedAt = 0L

    class Menu(
        val rect: Rect,
        val onCopy: (() -> Unit)?,
        val onSelectAll: (() -> Unit)?,
        val onPaste: (() -> Unit)?,
        val onCut: (() -> Unit)?
    )

    override val status: TextToolbarStatus
        get() = if (menu == null) TextToolbarStatus.Hidden else TextToolbarStatus.Shown

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) {
        // Le texte des articles est en lecture seule (copier, tout sélectionner) ; un champ
        // éditable (recherche de l'À propos) fournit aussi coller et couper, qui doivent rester
        // disponibles là où on peut écrire.
        if (rect == dismissedRect &&
            android.os.SystemClock.uptimeMillis() - dismissedAt < 800
        ) return
        dismissedRect = null
        shownAt = android.os.SystemClock.uptimeMillis()
        menu = Menu(rect, onCopyRequested, onSelectAllRequested, onPasteRequested, onCutRequested)
    }

    override fun hide() {
        // Un champ éditable de la page (recherche de l'À propos) appelle hide() juste après le
        // showMenu d'un texte voisin — le menu disparaissait aussitôt. Un masquage demandé par
        // l'utilisateur (appui à côté, Retour, action) arrive bien plus tard.
        if (android.os.SystemClock.uptimeMillis() - shownAt < 250) return
        dismiss()
    }

    /** Fermeture demandée par l'utilisateur (Retour, appui à côté) : le garde-fou de [hide] ne
     *  s'applique pas, sinon un Retour juste après l'appui restait sans effet. */
    fun dismiss() {
        dismissedRect = menu?.rect
        dismissedAt = android.os.SystemClock.uptimeMillis()
        menu = null
    }
}

/** Actions proposées sur le texte sélectionné, posées **au-dessus** de la sélection : sous elle
 *  vivent les poignées, et le menu les couvrait. Dessiné dans la fenêtre de l'écran (et non en
 *  `Popup`) : ici, un appui à côté le ferme **et** Retour aussi — le `Popup` focusable ne
 *  recevait ni l'un ni l'autre (constaté sur l'émulateur). */
@Composable
internal fun SelectionActions(
    toolbar: ArticleTextToolbar,
    ctx: android.content.Context,
    onClearSelection: () -> Unit,
    onSearchInApp: ((String) -> Unit)? = null
) {
    val menu = toolbar.menu ?: return
    androidx.activity.compose.BackHandler { toolbar.dismiss() }
    val density = androidx.compose.ui.platform.LocalDensity.current
    // Origine de la zone dans la fenêtre : `menu.rect` est en coordonnées de fenêtre.
    var origin by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
    var area by remember { mutableStateOf(IntSize.Zero) }
    // Hauteur du menu, 0 tant qu'il n'a pas été mesuré (le nombre d'entrées varie selon le champ).
    var menuH by remember { mutableStateOf(0) }
    // Tout ce qui sert à le poser (origine de la zone, taille de la fenêtre, hauteur) manque à la
    // première composition : le menu reste invisible jusque-là, sinon on le voit apparaître à
    // l'emplacement par défaut puis sauter à sa place.
    val placed = origin != null && menuH > 0
    val menuW = with(density) { 240.dp.toPx() }
    Box(
        Modifier.fillMaxSize().onGloballyPositioned {
            origin = it.localToWindow(androidx.compose.ui.geometry.Offset.Zero)
            area = it.size
        }
    ) {
        val o = origin ?: androidx.compose.ui.geometry.Offset.Zero
        // Voile transparent : tout appui hors du menu le referme **et** retire la sélection,
        // d'un seul geste (un appui = menu fermé, texte désélectionné).
        Box(
            Modifier.matchParentSize().clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) {
                // Action de l'utilisateur : `hide()` écarte les appuis des 250 premières ms
                // (garde-fou pour un champ éditable voisin) et laisserait le menu ouvert.
                toolbar.dismiss()
                onClearSelection()
            }
        )
        val x = (menu.rect.left - o.x).roundToInt()
            .coerceIn(0, (area.width - menuW.toInt()).coerceAtLeast(0))
        // Au-dessus quand il y a la place, sinon dessous. Le doigt est **dans** la ligne touchée :
        // un écart plus court que la hauteur d'une ligne posait le menu sur le texte sélectionné
        // (constaté). Et l'ancrage est le doigt, pas `menu.rect` : Compose 1.7 y donne un
        // rectangle décalé de ~65 dp vers le haut (mesuré), d'où un menu plusieurs lignes trop
        // haut. Même écart dans les deux sens : la distance ne dépend pas de la position à l'écran.
        val gap = with(density) { MENU_GAP.roundToPx() }
        val from = ((toolbar.anchor?.y ?: menu.rect.top) - o.y).roundToInt()
        val y = (from - menuH - gap).takeIf { it >= 0 }
            ?: (from + gap).coerceAtMost((area.height - menuH).coerceAtLeast(0))
        Surface(
            Modifier.offset { IntOffset(x, y) }
                .graphicsLayer { alpha = if (placed) 1f else 0f }
                .onSizeChanged { menuH = it.height },
            shape = RoundedCornerShape(10.dp),
            tonalElevation = 3.dp,
            shadowElevation = 6.dp
        ) {
            Column(Modifier.padding(vertical = 2.dp).widthIn(max = 240.dp)) {
                SelectionAction("Copier") { menu.onCopy?.invoke(); toolbar.dismiss() }
                SelectionAction("Tout sélectionner") { menu.onSelectAll?.invoke(); toolbar.dismiss() }
                // Champ éditable (recherche de l'À propos) : coller et couper restent utiles.
                menu.onPaste?.let { paste ->
                    SelectionAction("Coller") { paste(); toolbar.dismiss() }
                }
                menu.onCut?.let { cut ->
                    SelectionAction("Couper") { cut(); toolbar.dismiss() }
                }
                // Recherche dans la bibliothèque locale avec le texte sélectionné (écran article
                // seulement : les pages À propos et journal n'ont pas de périmètre à offrir).
                if (onSearchInApp != null) {
                    SelectionAction("Rechercher dans l'application") {
                        selectionText(ctx, menu.onCopy)?.let { onSearchInApp(it) }
                        toolbar.dismiss()
                    }
                }
                SelectionAction("Rechercher sur Internet") {
                    selectionText(ctx, menu.onCopy)?.let {
                        openUrl(ctx, "https://www.google.com/search?q=" + android.net.Uri.encode(it))
                    }
                    toolbar.dismiss()
                }
                SelectionAction("Traduire") {
                    selectionText(ctx, menu.onCopy)?.let {
                        openUrl(
                            ctx,
                            "https://translate.google.com/?sl=auto&tl=fr&text=" + android.net.Uri.encode(it)
                        )
                    }
                    toolbar.dismiss()
                }
            }
        }
    }
}

/** Écart entre le doigt et le menu de sélection (tient compte des poignées, sous le texte, et
 *  dépasse la hauteur d'une ligne pour ne jamais couvrir la ligne touchée). */
private val MENU_GAP = 40.dp

/**
 * Zones de texte sélectionnables avec les actions de l'application (Copier, Tout sélectionner,
 * Rechercher sur Internet, Traduire) : le même menu que l'écran article, pour les pages qui ne
 * sont pas des articles (À propos, journal des modifications).
 */
@Composable
fun SelectableArea(content: @Composable () -> Unit) {
    val toolbar = remember { ArticleTextToolbar() }
    val selectionState = rememberSelectionState()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Box(Modifier.fillMaxSize()) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalTextToolbar provides toolbar
        ) {
            SelectionContainer(state = selectionState, modifier = selectionAnchor(toolbar)) {
                content()
            }
        }
        SelectionActions(toolbar, ctx, onClearSelection = { selectionState.clear() })
    }
}

/** Mémorise le doigt qui touche le texte, pour poser le menu juste à côté (voir
 *  [ArticleTextToolbar.anchor]). Simple observateur (`Initial`, rien n'est consommé) : la
 *  sélection de Compose, elle, reçoit l'évènement intact.
 *
 *  Seul le **relâchement d'un appui long** est consommé : un lien est un `clickable`, qui déclenche
 *  son ouverture au relâchement même après un appui long — l'appui long doit sélectionner le mot,
 *  pas ouvrir l'adresse. Consommer le relâchement annule ce clic (`waitForUpOrCancellation`). */
@Composable
private fun selectionAnchor(toolbar: ArticleTextToolbar): Modifier {
    var origin by remember { mutableStateOf(Offset.Zero) }
    return Modifier
        .onGloballyPositioned { origin = it.localToWindow(Offset.Zero) }
        .pointerInput(toolbar) {
            awaitPointerEventScope {
                var downAt = 0L
                while (true) {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    val change = e.changes.firstOrNull() ?: continue
                    when (e.type) {
                        androidx.compose.ui.input.pointer.PointerEventType.Press -> {
                            toolbar.anchor = change.position + origin
                            downAt = change.uptimeMillis
                        }
                        androidx.compose.ui.input.pointer.PointerEventType.Release ->
                            if (change.uptimeMillis - downAt >= viewConfiguration.longPressTimeoutMillis) {
                                change.consume()
                            }
                    }
                }
            }
        }
}

@Composable
private fun SelectionAction(label: String, onClick: () -> Unit) {
    Text(
        label,
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        style = MaterialTheme.typography.bodyMedium
    )
}

/** Texte sélectionné : la copie demandée à Compose, relue dans le presse-papiers. */
private fun selectionText(ctx: android.content.Context, copy: (() -> Unit)?): String? {
    copy?.invoke()
    val cm = ctx.getSystemService(android.content.ClipboardManager::class.java) ?: return null
    return cm.primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString()?.trim()
        ?.takeIf { it.isNotEmpty() }
}

/**
 * Barre de défilement verticale de l'écran article (une `Column` n'en dessine pas).
 *
 * Tout est calculé dans la phase de dessin : un défilement ne redessine que la barre, la page
 * n'est pas recomposée (`ScrollState.value` est lu dans `Canvas`).
 *
 * - `viewportPx` est la hauteur visible de l'article, `state.maxValue` le débordement. Le contenu
 *   complet vaut donc `viewport + max`, ce qui donne la longueur du curseur (part visible) et sa
 *   position (avancement). Rien ne dépasse l'écran : aucune barre.
 * - Curseur de 36 dp minimum : sur un très long article, la proportion seule le réduirait à un
 *   trait invisible. Même gabarit que la barre du journal (`ChangelogScrollBar`), en plus fin
 *   (3 dp) pour ne pas peser sur la lecture : le texte garde sa marge de 8 dp.
 */
@Composable
private fun ArticleScrollBar(state: ScrollState, viewportPx: Int, modifier: Modifier = Modifier) {
    ScrollBar(
        fraction = {
            val max = state.maxValue
            if (max <= 0 || viewportPx <= 0) 0f else viewportPx.toFloat() / (viewportPx + max)
        },
        progress = { if (state.maxValue > 0) state.value.toFloat() / state.maxValue else 0f },
        modifier = modifier,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
        track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    )
}

/**
 * Une image de l'article : appui pour l'ouvrir en plein écran, appui long pour son menu (copier
 * son adresse, la partager, la chercher sur Internet).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ArticleImage(url: String, onOpen: () -> Unit, onDoubleTap: () -> Unit) {
    val ctx = LocalContext.current
    // Une URL différente (balayage d'article) referme un menu resté ouvert.
    var menu by remember(url) { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        coil.compose.AsyncImage(thumbModel(ctx, url), "Image de l'article",
            Modifier.fillMaxWidth().testTag("articleImage").combinedClickable(
                // Le second appui d'un double appui est consommé par le détecteur de l'écran :
                // `combinedClickable` n'en voit qu'un seul et ouvrirait la visionneuse par-dessus
                // l'action. `lastDoubleTapAt` vient de ce détecteur.
                onClick = { if (SystemClock.uptimeMillis() - lastDoubleTapAt > 500) onOpen() },
                onLongClick = { menu = true },
                onDoubleClick = onDoubleTap
            ),
            contentScale = androidx.compose.ui.layout.ContentScale.FillWidth)
        ImageActionsMenu(url, menu) { menu = false }
    }
}

/**
 * Menu d'appui long d'une image, dans l'article comme en plein écran. Il porte sur l'image
 * elle-même : la copier, la partager, la chercher sur Internet (Google Lens, qui part de son
 * adresse — la recherche, elle, n'a pas d'autre entrée).
 */
@Composable
private fun ImageActionsMenu(url: String, expanded: Boolean, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text("Copier l'image") },
            leadingIcon = { Icon(Icons.Filled.ContentCopy, null) },
            onClick = {
                onDismiss()
                scope.launch {
                    toast(ctx, if (copyImage(ctx, url)) "Image copiée" else "Image non récupérée")
                }
            }
        )
        DropdownMenuItem(
            text = { Text("Partager") },
            leadingIcon = { Icon(Icons.Filled.Share, null) },
            onClick = {
                onDismiss()
                scope.launch {
                    if (!shareImage(ctx, url)) toast(ctx, "Image non récupérée")
                }
            }
        )
        DropdownMenuItem(
            text = { Text("Rechercher sur Internet") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            onClick = {
                openUrl(ctx, "https://lens.google.com/uploadbyurl?url=" + android.net.Uri.encode(url))
                onDismiss()
            }
        )
    }
}

/** Copie l'image elle-même dans le presse-papiers (voir [shareUri]). */
private suspend fun copyImage(ctx: android.content.Context, url: String): Boolean {
    val uri = shareUri(ctx, url) ?: return false
    val clip = android.content.ClipData(
        android.content.ClipDescription("Image", arrayOf("image/*")),
        android.content.ClipData.Item(uri)
    )
    return ctx.getSystemService(android.content.ClipboardManager::class.java)
        ?.setPrimaryClip(clip) != null
}

/** Partage l'image elle-même : le fichier part en `EXTRA_STREAM`, lisible par l'application
 *  choisie (d'où l'autorisation de lecture jointe à l'intent). */
private suspend fun shareImage(ctx: android.content.Context, url: String): Boolean {
    val uri = shareUri(ctx, url) ?: return false
    val i = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "image/*"
        putExtra(android.content.Intent.EXTRA_STREAM, uri)
        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    ctx.startActivity(android.content.Intent.createChooser(i, "Partager l'image"))
    return true
}

/**
 * L'image dans le cache de partage, rendue sous forme d'URI `FileProvider` : la copie locale quand
 * elle existe (miniature du flux, ou image du corps déjà chargée), sinon les octets téléchargés
 * sous plafond. Depuis Android 10 un `file://` est refusé au presse-papiers comme au partage.
 */
private suspend fun shareUri(ctx: android.content.Context, url: String): android.net.Uri? =
    withContext(Dispatchers.IO) {
        val local = ThumbStore.cachedFile(ctx, url)
        val bytes = if (local != null) runCatching { local.readBytes() }.getOrNull()
        else runCatching {
            com.pressia.data.readability.Readability.http
                .newCall(okhttp3.Request.Builder().url(url).build()).execute().use { r ->
                    if (!r.isSuccessful) null else r.body?.byteStream()
                        ?.let { readCapped(it, ThumbStore.MAX_SOURCE_BYTES) }
                }
        }.getOrNull()
        if (bytes == null || bytes.isEmpty()) return@withContext null
        val file = java.io.File(java.io.File(ctx.cacheDir, "partage").apply { mkdirs() },
            "image." + imageExtension(bytes))
        if (runCatching { file.writeBytes(bytes) }.isFailure) return@withContext null
        runCatching {
            androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", file)
        }.getOrNull()
    }

/** Extension du fichier copié, d'après les premiers octets (la description posée sur le
 *  presse-papiers annonce, elle, le type `image` en général). Interne pour être testée. */
internal fun imageExtension(b: ByteArray): String = when {
    b.size > 8 && b[0] == 0x89.toByte() -> "png"
    b.size > 8 && b[0] == 'G'.code.toByte() -> "gif"
    b.size > 12 && b[0] == 'R'.code.toByte() && b[8] == 'W'.code.toByte() -> "webp"
    else -> "jpg"
}

/**
 * Heure du dernier double appui traité par [detectDoubleTapInitial] : une image tapée juste après
 * ne doit pas ouvrir la visionneuse (son `combinedClickable` ne voit que le premier appui).
 */
private var lastDoubleTapAt = 0L

/**
 * Double appui détecté dans le passage **Initial**, donc avant la sélection de texte du
 * `SelectionContainer` : depuis Compose 1.12, celle-ci sélectionne le mot au double appui et le
 * menu de sélection prenait la place de l'action réglée (Readability par défaut).
 *
 * Seul le **second** appui est consommé : l'appui simple, le défilement et l'appui long gardent
 * leur effet. À poser au-dessus du `SelectionContainer` — le passage Initial va du parent vers
 * l'enfant, c'est le seul moyen de le précéder.
 */
internal suspend fun PointerInputScope.detectDoubleTapInitial(
    onPlayer: () -> Boolean = { false },
    onDoubleTap: () -> Unit
) {
    awaitEachGesture {
        val first = awaitPointerEvent(PointerEventPass.Initial)
            .changes.firstOrNull { it.pressed && !it.previousPressed } ?: return@awaitEachGesture
        // Attend le relevé en ignorant les mouvements (un appui tremblant reste un appui).
        var lifted = false
        while (!lifted) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes
                .firstOrNull { it.id == first.id } ?: return@awaitEachGesture
            lifted = !change.pressed
        }
        // Un doigt sur un lecteur lui appartient (double appui = avance/recul chez YouTube),
        // comme pour les balayages : `inPlayer` est encore vrai ici, le relevé n'a pas fini
        // d'être distribué au lecteur.
        if (onPlayer()) return@awaitEachGesture
        // Second appui dans le délai et à la même place : il nous appartient.
        val second = withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) {
            awaitPointerEvent(PointerEventPass.Initial)
                .changes.firstOrNull { it.pressed && !it.previousPressed }
        } ?: return@awaitEachGesture
        if ((second.position - first.position).getDistance() > viewConfiguration.touchSlop) {
            return@awaitEachGesture
        }
        // Tout le second appui nous appartient (la sélection de mot ne doit pas le voir), et
        // l'action part au relâchement : à l'appui, elle refluait sous le doigt et le relevé
        // tombait sur une autre vue (la visionneuse s'ouvrait ainsi par-dessus).
        second.consume()
        var change = second
        while (change.pressed) {
            change = awaitPointerEvent(PointerEventPass.Initial).changes
                .firstOrNull { it.id == second.id } ?: return@awaitEachGesture
            change.consume()
        }
        lastDoubleTapAt = SystemClock.uptimeMillis()
        onDoubleTap()
    }
}

/**
 * Gestes de la visionneuse, en un seul détecteur : un appui simple (`onTap`), un appui maintenu
 * (`onLongPress`), un double appui (`onDoubleTap`) et un double appui **glissé**, qui pilote le
 * zoom tant que le doigt n'est pas relevé (`onDragStart` puis `onDrag` avec l'écart vertical en px).
 *
 * Un seul détecteur, et non `detectTapGestures` à côté : les deux guettaient le second appui
 * chacun de leur côté, et celui de la fermeture expirait parfois le premier — le double appui
 * glissé fermait la visionneuse au lieu de zoomer.
 */
private suspend fun PointerInputScope.detectImageGestures(
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onDoubleTap: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        // Doigt posé sans glisser jusqu'au délai d'appui long.
        if (awaitLongPressOrCancellation(down.id) != null) {
            if (currentEvent.changes.count { it.pressed } == 1) {
                onLongPress()
                waitForUpOrCancellation()
                return@awaitEachGesture
            }
        }
        // Relevé sans glissement : un appui simple, sauf si un second appui le suit.
        if (currentEvent.changes.none { it.pressed }) {
            val second = withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) {
                awaitFirstDown(requireUnconsumed = false)
            }
            if (second == null) {
                onTap()
                return@awaitEachGesture
            }
            var moved = false
            onDragStart()
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == second.id } ?: break
                if (!change.pressed) break
                val dy = change.position.y - second.position.y
                if (!moved && kotlin.math.abs(dy) > viewConfiguration.touchSlop) moved = true
                if (moved) {
                    onDrag(dy)
                    change.consume()
                }
            }
            if (!moved) onDoubleTap()
        }
    }
}

/** Visionneuse plein écran : tap pour fermer, pincement pour zoomer, double appui pour zoomer puis
 *  dézoomer (et, double appui maintenu, zoom au glissement), appui long pour le menu. */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ImageViewer(url: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var menu by remember { mutableStateOf(false) }
    // Zoom de départ du double appui glissé, posé au premier mouvement.
    var dragFrom by remember { mutableStateOf<Float?>(null) }
    // La copie locale (gabarit de l'écran) s'affiche d'abord : la visionneuse reste utilisable
    // hors ligne. L'original n'est demandé que si l'utilisateur le veut, par le bouton.
    val cached = remember(url) { ThumbStore.cachedFile(ctx, url) != null }
    var original by remember(url) { mutableStateOf(false) }
    var loading by remember(url) { mutableStateOf(false) }
    // Modèle local de l'image (fichier téléchargé, sinon URL) : calculé une fois par URL.
    val localModel = thumbModel(ctx, url)
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black)) {
            coil.compose.AsyncImage(
                // [thumbModel] plutôt que l'URL brute : une image déjà téléchargée (miniature
                // locale à la synchronisation, ou simple présence dans le cache disque Coil pour
                // les images du corps) s'ouvre en grand sans repartir sur le réseau.
                // L'appel est **inconditionnel** : `thumbModel` porte un `remember`, et un appel
                // conditionnel le ferait varyre d'une composition à l'autre.
                if (original) url else localModel,
                "Image en plein écran",
                Modifier.fillMaxSize().testTag("viewerImage")
                    .graphicsLayer(
                        scaleX = scale, scaleY = scale,
                        translationX = offset.x, translationY = offset.y
                    )
                    .transformable(
                        rememberTransformableState { zoom, pan, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            // Cette couche grossit son contenu : les coordonnées du geste y sont
                            // divisées par le zoom, d'où le `* scale` (sinon le déplacement est
                            // lent dès qu'on a zoomé).
                            if (scale > 1f) offset += pan * scale
                            else offset = androidx.compose.ui.geometry.Offset.Zero
                        }
                    )
                    // Après [transformable] : dans le passage montant, il reçoit le geste en
                    // premier et peut le consommer avant que le pincement n'en fasse un déplacement.
                    .pointerInput(Unit) {
                        detectImageGestures(
                            onTap = onClose,
                            onLongPress = { menu = true },
                            onDoubleTap = {
                                val target = if (scale > 1.05f) 1f else 2.5f
                                scope.launch {
                                    animate(scale, target, animationSpec = tween(200)) { v, _ -> scale = v }
                                    if (target == 1f) offset = androidx.compose.ui.geometry.Offset.Zero
                                }
                            },
                            onDragStart = { dragFrom = null },
                            onDrag = { dy ->
                                val base = dragFrom ?: scale.also { dragFrom = it }
                                // Glisser vers le haut agrandit, vers le bas réduit.
                                scale = (base * (1f - dy / 500f)).coerceIn(1f, 5f)
                                if (scale <= 1f) offset = androidx.compose.ui.geometry.Offset.Zero
                            }
                        )
                    },
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                onLoading = { loading = true },
                onSuccess = { loading = false },
                onError = {
                    loading = false
                    // L'original est peut-être hors ligne ou trop lourd : on revient à la
                    // copie locale au lieu de laisser un écran noir.
                    if (original) {
                        original = false
                        toast(ctx, "Image d'origine indisponible")
                    }
                }
            )
            // Bouton présent **seulement** dans la visionneuse plein écran, et seulement si
            // l'image affichée est la copie locale : l'URL de l'image dans le corps est déjà
            // l'originale (cache disque Coil).
            if (cached && !original) {
                IconButton(
                    { loading = true; original = true },
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                        .background(
                            androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f),
                            MaterialTheme.shapes.small
                        )
                ) {
                    Icon(
                        Icons.Filled.OpenInNew, "voir l'image d'origine",
                        tint = androidx.compose.ui.graphics.Color.White
                    )
                }
            }
            if (loading) CircularProgressIndicator(
                Modifier.align(Alignment.Center).size(28.dp),
                color = androidx.compose.ui.graphics.Color.White
            )
            ImageActionsMenu(url, menu) { menu = false }
        }
    }
}

fun openUrl(ctx: android.content.Context, url: String) {
    try {
        val i = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
        ctx.startActivity(i)
    } catch (_: Exception) {}
}

/**
 * Ouvre [url] dans un onglet de navigateur intégré (Chrome Custom Tab).
 *
 * L'onglet partage la session du navigateur — l'utilisateur reste connecté à son compte sans que
 * PressIA ait à gérer le mot de passe — tout en gardant l'application visible derrière, avec sa
 * barre d'outils et le bouton de retour. Le mode « chrome / top » laisse Chrome gérer les onglets :
 * sans barre de couleur, le chargement paraît plus lent alors qu'il ne l'est pas.
 *
 * Repli sur [openUrl] si aucun navigateur ne sait présenter d'onglet personnalisé : certaines
 *ROM minimalistes n'en proposent pas.
 */
fun openCustomTab(ctx: android.content.Context, url: String, color: Int? = null) {
    val parsed = runCatching { android.net.Uri.parse(url) }.getOrNull()
    if (parsed == null) { openUrl(ctx, url); return }
    try {
        val builder = androidx.browser.customtabs.CustomTabsIntent.Builder()
        if (color != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
            builder.setDefaultColorSchemeParams(
                androidx.browser.customtabs.CustomTabColorSchemeParams.Builder()
                    .setToolbarColor(color).build()
            )
        }
        builder.setShowTitle(true)
        // On laisse CustomTabs choisir le navigateur : askpackage impose l'APK du navigateur
        // alors que l'utilisateur peut en avoir plusieurs (Chrome, Brave, Firefox…).
        // `intent` à null demande le service de résolution standard.
        builder.build().launchUrl(ctx, parsed)
    } catch (_: Exception) {
        openUrl(ctx, url)
    }
}
