// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui
import androidx.compose.ui.res.stringResource

import com.pressia.R

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.contextmenu.builder.item
import androidx.compose.foundation.text.contextmenu.data.ProcessTextKey
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuItem
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuKeys
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuSession
import androidx.compose.foundation.text.contextmenu.modifier.appendTextContextMenuComponents
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuDropdownProvider
import androidx.compose.foundation.text.contextmenu.provider.LocalTextContextMenuToolbarProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuDataProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuProvider
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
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
    // Icônes mises en avant dans la barre ; les autres actions vont dans le menu ⋮.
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
    var actionsMenu by remember { mutableStateOf(false) }
    // Un doigt posé sur un lecteur (barre d'avancée, pincer, plein écran) lui appartient : le
    // balayage d'article ne doit pas le confisquer, sinon tirer la barre de la vidéo change
    // d'article au lieu d'avancer dans la vidéo.
    val inPlayer = remember { mutableStateOf(false) }
    // Le nœud du lecteur peut disparaître sous le doigt (corps remplacé au retour de
    // Readability, changement d'article) : aucun relevé n'arrive plus et le drapeau resterait
    // vrai, coupant double-appui et balayages jusqu'à la sortie de l'écran.
    LaunchedEffect(articleId, html) { inPlayer.value = false }
    // Barre de sélection du système (Compose 1.12), complétée de nos entrées : voir `selectionMenu`.
    // État de sélection de Compose : `clear()` retire la sélection sans recréer le texte —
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
            // ancien » puis retour à la liste). `keep` le réinsère à sa place, puis on charge la
            // suite par page.
            val base = vm.scanIds
            ids = if (articleId in base) base
            else (base + vm.moreScanIds(base.size, articleId)).distinct()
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
        val page = vm.moreScanIds(ids.size, articleId)
        val merged = if (page.isEmpty()) ids else (ids + page).distinct()
        if (merged.size > ids.size) ids = merged else scanEnded = true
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
    // Titre affiché par la session média (écran verrouillé, volet des notifications).
    val untitledLabel = stringResource(R.string.untitled)
    val readTitle = remember(article?.title, untitledLabel) {
        com.pressia.data.remote.cleanTitle(article?.title).ifBlank { untitledLabel }
    }
    // « Article suivant » de la notification : le voisin de la liste (celui du balayage gauche),
    // quand il y en a un. La fonction est relue au moment de l'appui (`rememberUpdatedState`) :
    // l'écran survit au changement d'article (balayage), la référence posée au premier passage
    // porterait sinon l'ancien voisin.
    val nextForSpeech by rememberUpdatedState(nextId)
    val prevForSpeech by rememberUpdatedState(prevId)
    DisposableEffect(speech) {
        speech.skipNext = { nextForSpeech?.let(onShowArticle) }
        speech.skipPrev = { prevForSpeech?.let(onShowArticle) }
        onDispose {
            speech.skipNext = null
            speech.skipPrev = null
            // Quitter l'écran article coupe le son tout de suite ; la session reste ouverte pour
            // reprendre sur l'article suivant qu'on ouvrira.
            speech.stopForNavigation()
        }
    }
    LaunchedEffect(nextId) { speech.setHasNext(nextId != null) }
    LaunchedEffect(prevId) { speech.setHasPrev(prevId != null) }
    // Démarre la lecture sur l'article affiché quand la session est ouverte (ouverture depuis la
    // liste, changement d'article). `isReading` évite de relire l'article déjà en cours au retour
    // d'un détour ; `blocksForHtml` évite de lire les blocs de l'article précédent, remplacés un
    // frame plus tard.
    LaunchedEffect(article?.id, articleId, html, blocksForHtml, speechText) {
        if (speech.active && !speech.isReading(speechText) && article?.id == articleId &&
            html != null && blocksForHtml == html && blocks.isNotEmpty()
        ) {
            speech.start(speechText, readTitle, articleId)
        }
    }
    // Changement d'article pendant une lecture : le son se coupe tout de suite (l'ancien texte),
    // et le démarrage ci-dessus reprendra sur le nouveau. Séparé de `DisposableEffect(articleId)`
    // ci-dessous : l'ancien disque de minuterie, lui, ne doit plus couper la lecture (il pouvait
    // s'exécuter APRÈS le démarrage du nouvel article et l'arrêter — course vue au « suivant » de
    // la notification).
    LaunchedEffect(articleId) { speech.stopForNavigation() }
    // Fin de l'article : la barre reste ouverte avec l'icône « relire ». L'enchaînement
    // automatique (Réglages, décoché par défaut) passe au suivant plus ancien en l'annonçant.
    LaunchedEffect(articleId, speech.finished, speechAutoNext, nextId) {
        if (!speech.finished || !speechAutoNext) return@LaunchedEffect
        if (nextId != null) {
            speech.announceNextArticle()
            speech.stopForNavigation()
            onShowArticle(nextId)
        } else {
            toast(ctx, ctx.getString(R.string.ui_dernier_article_de_la_liste))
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
                PressRepository.FullOutcome.BLOCKED -> ctx.getString(R.string.full_blocked_note)
                PressRepository.FullOutcome.FAILED -> ctx.getString(R.string.full_failed_note)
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
            if (!quiet) toast(ctx, fullIssue ?: ctx.getString(R.string.article_full_shown))
        } finally { loadingFull = false }
    }

    LaunchedEffect(articleId) {
        val a = vm.repo.article(articleId)
        if (a == null) {
            // Ligne partie pendant qu'on était ailleurs (rétention, flux supprimé, compte
            // déconnecté) : l'écran restait blanc, sans rien dire. On revient à la liste.
            toast(ctx, ctx.getString(R.string.ui_article_supprime))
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
        // Un seul SELECT : le titre est sur la même ligne que l'abonnement (deux requêtes pour
        // un libellé, à chaque ouverture d'article).
        val sub = vm.repo.subscription(a.feedId)
        feedSub = sub
        feedName = sub?.title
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
    fun pause(now: Long): Boolean {
        val started = since ?: return false
        elapsedMs += (now - started).coerceAtLeast(0L)
        since = null
        return true
    }
    LaunchedEffect(articleId) { resume(System.currentTimeMillis()) }
    DisposableEffect(articleId) {
        fun save() {
            // Rien à enregistrer tant que l'article affiché n'est pas celui de cet effet :
            // sinon le temps du voisin qui charge encore était crédité à l'article précédent.
            val cur = article ?: return
            if (cur.id != articleId) return
            // Déjà sauvegardé (ON_STOP puis onDispose) : sans temps nouveau, pas de 2e écriture.
            if (!pause(System.currentTimeMillis())) return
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
            toast(ctx, ctx.getString(R.string.ui_extrait_rss_affiche))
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
            toast(ctx, ctx.getString(if (!on) R.string.article_added_fav else R.string.article_removed_fav))
        }
    }
    fun doRead() {
        article?.let {
            vm.setRead(it.id, !it.unread); article = article?.copy(unread = !it.unread)
            toast(ctx, ctx.getString(if (!it.unread) R.string.article_marked_unread else R.string.article_marked_read))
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
                            IconButton(onMenu) { Icon(Icons.Filled.Menu, stringResource(R.string.ui_menu)) }
                            FeedAvatar(feedSub, 28)
                        }
                    },
                    actions = {
                        topActions.forEach { id ->
                            when (id) {
                                "search" -> IconButton({ fireArticleAction("search") }) {
                                    Icon(Icons.Filled.Search, stringResource(R.string.search_content_desc))
                                }
                                "instapaper" -> IconButton({ doInstapaper() }) {
                                    Icon(Icons.Filled.BookmarkAdd, stringResource(R.string.ui_envoyer_vers_instapaper))
                                }
                                "star" -> IconButton({ doStar() }) {
                                    // Favori dans la couleur dominante de l'application.
                                    val starred = article?.let { vm.starState(it) } == true
                                    Icon(
                                        if (starred) Icons.Filled.Star else Icons.Filled.StarBorder,
                                        stringResource(if (starred) R.string.desc_unstar else R.string.desc_star),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                "read" -> IconButton({ doRead() }) {
                                    Icon(
                                        // Non lu = plein, lu = vide. Pastille franche (plus sombre que le
                                        // rond des listes) : c'est un bouton d'action, pas un indicateur.
                                        if (article?.unread == true) Icons.Filled.Circle else Icons.Filled.RadioButtonUnchecked,
                                        stringResource(if (article?.unread == true) R.string.desc_mark_read else R.string.desc_mark_unread),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                "share" -> IconButton({ doShare() }) { Icon(Icons.Filled.Share, stringResource(R.string.ui_partager)) }
                                // Épinglé ou affiché en complet : icône pleine (teinte dominante,
                                // comme le favori actif) ; sinon icône vide. Les deux états
                                // comptent : sur un site bloquant, l'épingle est active alors que
                                // l'article reste en extrait — l'icône pleine le montre et permet
                                // de la retirer d'un second appui (voir `toggleReadability`).
                                "readability" -> IconButton({ scope.launch { toggleReadability() } }) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ChromeReaderMode, stringResource(R.string.desc_article_full),
                                        tint = if (fullMode || vm.readabilityOn) MaterialTheme.colorScheme.primary
                                        else LocalContentColor.current
                                    )
                                }
                            }
                        }
                        val overflowActions = ARTICLE_ACTION_IDS.filterNot { it in topActions }
                        if (overflowActions.isNotEmpty()) {
                            Box {
                                IconButton({ actionsMenu = true }) {
                                    Icon(Icons.Filled.MoreVert, stringResource(R.string.ui_plus_d_actions))
                                }
                                DropdownMenu(actionsMenu, { actionsMenu = false }) {
                                    overflowActions.forEach { id ->
                                        DropdownMenuItem(
                                            text = { Text(stringResource(articleActionRes(id))) },
                                            onClick = {
                                                actionsMenu = false
                                                fireArticleAction(id)
                                            }
                                        )
                                    }
                                }
                            }
                        }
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
        // défilement comme les badges de balayage restent en dehors. Nos entrées s'ajoutent au
        // menu de sélection du système (voir `selectionMenu`).
        // Menu de sélection : Compose fournit les entrées (Copier, Tout sélectionner, nos
        // actions) et l'ancre, le dessin est à nous (`SelectionMenu`).
        SelectionMenuProvider(selectionState) {
        SelectionContainer(
            state = selectionState,
            modifier = selectionMenu(
                selectionState,
                title = article?.title?.let { com.pressia.data.remote.cleanTitle(it) },
                blocks = blocks
            ) { text ->
                // Recherche locale avec le texte sélectionné, sur le périmètre du flux de
                // l'article (même portée que l'action « Recherche ») et lancée aussitôt.
                // **L'ordre compte** : `onSearch` prépare la portée et vide la requête
                // précédente, donc le texte de la sélection s'écrit après.
                article?.let {
                    onSearch(Scope(feedId = it.feedId, label = prettyFeedTitle(feedName ?: it.feedTitle)))
                }
                vm.searchQuery = text
                vm.runSearch()
            }
        ) {
        Column(
            Modifier.fillMaxSize().padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 8.dp)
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
                                dragX <= -SWIPE_PX && leftNav -> { toast(ctx, ctx.getString(R.string.ui_pas_d_article_plus_ancien)); onBack() }
                                dragX >= SWIPE_PX && rightNav -> { toast(ctx, ctx.getString(R.string.ui_pas_d_article_plus_recent)); onBack() }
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
                                dragY <= -SWIPE_Y_PX && upNav -> { toast(ctx, ctx.getString(R.string.ui_pas_d_article_plus_ancien)); onBack() }
                                dragY >= SWIPE_Y_PX && downNav -> { toast(ctx, ctx.getString(R.string.ui_pas_d_article_plus_recent)); onBack() }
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
            // image de balayage, avec tout le corps de l'article. Un titre vide (entrée sans
            // titre : la base ne porte plus de libellé) reprend le libellé d'affichage.
            val untitledText = stringResource(R.string.untitled)
            val displayTitle = remember(article?.title, untitledText) {
                com.pressia.data.remote.cleanTitle(article?.title).ifBlank { untitledText }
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
                        msg + " " + stringResource(R.string.full_open_in_browser),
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
            val heroUrl = article?.imageUrl?.takeIf { isWebUrl(it) }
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
                                .playerGesture(inPlayer),
                            articleTitle = article?.title
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            article?.url?.takeIf { isWebUrl(it) }?.let { url ->
                // Bouton centré : c'est l'action de sortie de l'écran, elle doit sauter aux yeux.
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    OutlinedButton(
                        onClick = { openUrl(ctx, url) },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            stringResource(R.string.ui_ouvrir_dans_le_navigateur),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            // Le bandeau applicatif (fin de synchro…) recouvre le bas de l'écran : quand il
            // est visible, un espace supplémentaire garde la pastille atteignable au scroll
            // (même convention que les boutons haut/bas : hauteur du visuel + 20 dp).
            val bannerLift = LocalBannerLift.current
            if (bannerLift > 0.dp) Spacer(Modifier.height(bannerLift + 20.dp))
        }
        }  // fin de SelectionContainer
        }  // fin du menu de sélection (fournisseur)
        // Barre de défilement : au bord droit, dans la marge de 8 dp que le texte laisse libre.
        // Elle vit hors de la colonne défilante pour deux raisons — ne pas partir avec le
        // contenu quand le balayage horizontal translate la page, et ne pas suivre le
        // défilement lui-même (elle le résume). Pendant un balayage, l'icône du geste occupe ce
        // bord : la barre s'efface pour ne pas se superposer à elle.
        if (!dragging) {
            ColumnPositionIndicator(
                scrollState,
                modifier = Modifier.align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(top = 16.dp, bottom = 16.dp, end = ScrollBarInset),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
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
                leftNav -> if (nextId != null) Icons.Filled.ChevronRight to stringResource(R.string.desc_next_article)
                else Icons.AutoMirrored.Filled.List to stringResource(R.string.desc_back_to_list)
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
                rightNav -> if (prevId != null) Icons.Filled.ChevronLeft to stringResource(R.string.desc_prev_article)
                else Icons.AutoMirrored.Filled.List to stringResource(R.string.desc_back_to_list)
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
                        IconButton({ speech.toggle(speechText, readTitle, articleId) }) {
                            when {
                                speech.finished -> Icon(Icons.Filled.Replay, stringResource(R.string.ui_relire))
                                speech.speaking -> Icon(Icons.Filled.Pause, stringResource(R.string.ui_pause))
                                else -> Icon(Icons.Filled.PlayArrow, stringResource(R.string.ui_lecture))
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
                        IconButton({ speech.stop() }) { Icon(Icons.Filled.Close, stringResource(R.string.ui_arreter_la_lecture)) }
                    }
                }
            } else {
                SmallFloatingActionButton(onClick = { speech.toggle(speechText, readTitle, articleId) }, modifier = bottom) {
                    Icon(Icons.Filled.Headphones, stringResource(R.string.ui_ecouter_l_article))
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
                upNav -> if (nextId != null) Icons.Filled.KeyboardArrowDown to stringResource(R.string.desc_next_article)
                else Icons.AutoMirrored.Filled.List to stringResource(R.string.desc_back_to_list)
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
                downNav -> if (prevId != null) Icons.Filled.KeyboardArrowUp to stringResource(R.string.desc_prev_article)
                else Icons.AutoMirrored.Filled.List to stringResource(R.string.desc_back_to_list)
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
@Composable
private fun gestureActionIcon(act: String, starred: Boolean, unread: Boolean): Pair<androidx.compose.ui.graphics.vector.ImageVector, String>? = when (act) {
    "readability" -> Icons.AutoMirrored.Filled.ChromeReaderMode to "Readability"
    "read" -> (if (unread) Icons.Filled.Circle else Icons.Filled.RadioButtonUnchecked) to
        stringResource(if (unread) R.string.desc_mark_read else R.string.desc_mark_unread)
    "share" -> Icons.Filled.Share to stringResource(R.string.ui_partager)
    "instapaper" -> Icons.Filled.BookmarkAdd to stringResource(R.string.send_to_instapaper)
    "search" -> Icons.Filled.Search to stringResource(R.string.search_content_desc)
    "star" -> (if (starred) Icons.Filled.Star else Icons.Filled.StarBorder) to
        stringResource(if (starred) R.string.desc_unstar else R.string.desc_star)
    else -> null
}

/**
 * Entrées PressIA ajoutées au menu de sélection : recherche dans la bibliothèque, recherche sur
 * Internet, traduction du texte sélectionné. Partagé par l'écran article et les pages de texte
 * (À propos, journal), pour que la sélection s'y comporte pareil.
 *
 * Le texte vient de [SelectionState], qui le tient à jour : plus de copie par le presse-papiers
 * (l'ancienne barre maison n'avait pas d'autre moyen de lire la sélection).
 */
@Composable
private fun selectionMenu(
    state: androidx.compose.foundation.text.selection.SelectionState,
    title: String? = null,
    blocks: List<ABlock> = emptyList(),
    onSearchInApp: ((String) -> Unit)? = null
): Modifier {
    val ctx = LocalContext.current
    val inApp = stringResource(R.string.search_in_app)
    val onWeb = stringResource(R.string.ui_rechercher_sur_internet)
    val translate = stringResource(R.string.ui_traduire)
    // Langue cible du repli web : celle de l'application, jamais un « fr » en dur. Le panneau de
    // l'application, lui, garde sa propre cible — c'est son réglage, pas le nôtre.
    val target = com.pressia.AppLanguage.locale().language
    return Modifier.appendTextContextMenuComponents {
        // Texte lu **à l'ouverture** du menu, pas au clic : Compose peut effacer la sélection
        // entre les deux (changement d'article, rechargement), et l'action partait alors sur une
        // page de recherche ou de traduction vide. Sans texte, nos entrées n'ont rien à faire là —
        // cas d'un champ éditable, dont la sélection n'est pas la nôtre : on n'en ajoute aucune.
        val chunks = state.selectedTexts.map { it.text }
        val text = chunks.joinToString(" ").trim()
        if (text.isEmpty()) return@appendTextContextMenuComponents
        if (onSearchInApp != null) {
            item(SEARCH_IN_APP_KEY, inApp) {
                onSearchInApp(text)
                // La sélection est retirée : sans cela Compose redemande le menu derrière l'écran
                // qui vient de s'ouvrir (constaté avec le panneau de Traduction).
                state.clear()
                close()
            }
        }
        item(SEARCH_WEB_KEY, onWeb) {
            openUrl(ctx, "https://www.google.com/search?q=" + android.net.Uri.encode(text))
            state.clear()
            close()
        }
        item(TRANSLATE_KEY, translate) {
            // À la traduction, la structure du texte : blocs sur des lignes séparées et titres
            // marqués (`translateSource`), sinon tout arrive en un seul paragraphe.
            val source = translateSource(chunks, title, blocks)
            // Le panneau flottant de Google Traduction vient d'une action du classifieur système,
            // interne à Compose : impossible à dessiner dans notre menu. On envoie donc le texte à
            // l'application — par le canal des actions de texte, puis par un partage — au lieu
            // d'une URL que le navigateur lui remet sans le texte (constaté : app vide).
            val processText = android.content.Intent(android.content.Intent.ACTION_PROCESS_TEXT)
                .setType("text/plain")
                .putExtra(android.content.Intent.EXTRA_PROCESS_TEXT, source)
                .putExtra(android.content.Intent.EXTRA_PROCESS_TEXT_READONLY, true)
                .setPackage(TRANSLATE_PACKAGE)
            val share = android.content.Intent(android.content.Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(android.content.Intent.EXTRA_TEXT, source)
                .setPackage(TRANSLATE_PACKAGE)
            if (runCatching { ctx.startActivity(processText) }.isFailure &&
                runCatching { ctx.startActivity(share) }.isFailure
            ) {
                openUrl(ctx, "https://translate.google.com/?sl=auto&tl=" + target + "&text=" + android.net.Uri.encode(source))
            }
            state.clear()
            close()
        }
    }
}

/** Clés des entrées ajoutées au menu de sélection (Compose s'en sert pour les reconnaître). */
private val SEARCH_IN_APP_KEY = Any()
private val SEARCH_WEB_KEY = Any()
private val TRANSLATE_KEY = Any()

/** Google Traduction : destinataire du texte sélectionné quand on traduit (voir `selectionMenu`). */
private const val TRANSLATE_PACKAGE = "com.google.android.apps.translate"

/** Commandes de texte du système : copier, tout sélectionner, couper, coller, remplissage auto. */
private val SYSTEM_KEYS = setOf(
    TextContextMenuKeys.CopyKey,
    TextContextMenuKeys.SelectAllKey,
    TextContextMenuKeys.CutKey,
    TextContextMenuKeys.PasteKey,
    TextContextMenuKeys.AutofillKey
)

/** Nos entrées (voir `selectionMenu`). */
private val OUR_KEYS = setOf(SEARCH_IN_APP_KEY, SEARCH_WEB_KEY, TRANSLATE_KEY)

/**
 * Libellés des activités `PROCESS_TEXT` qui répondent à [match]. Ce que le système ferait lire au
 * menu de sélection (`TextContextMenuDataProvider` interroge la même chose), dans la langue de
 * l'appareil : c'est la seule façon de reconnaître une action précise, `ProcessTextKey` ne portant
 * qu'un identifiant.
 */
@Composable
private fun processTextLabels(match: (android.content.pm.ActivityInfo) -> Boolean): Set<String> {
    val ctx = LocalContext.current
    return remember(ctx) {
        runCatching {
            val pm = ctx.packageManager
            val intent = android.content.Intent(android.content.Intent.ACTION_PROCESS_TEXT)
                .setType("text/plain")
            pm.queryIntentActivities(intent, 0)
                .filter { match(it.activityInfo) }
                .map { it.loadLabel(pm).toString() }
                .toSet()
        }.getOrElse { emptySet() }
    }
}

/**
 * Libellés des activités `PROCESS_TEXT` de lecture à voix haute (« Lire à voix haute », celui de
 * TalkBack), que le menu écarte. La plateforme n'offre aucun autre moyen de distinguer une lecture
 * d'une vraie action de texte — elles arrivent par le même chemin et portent la même clé
 * `ProcessTextKey` ; on reconnaît donc l'activité à son nom. Aucune correspondance (autre appareil,
 * autre lecteur) : rien n'est caché.
 */
@Composable
private fun readAloudLabels(): Set<String> = processTextLabels { info ->
    val name = info.name.lowercase()
    "selecttospeak" in name || "readaloud" in name || "read_aloud" in name
}

/** Libellés de l'action de texte de Google Traduction, s'il est installé (voir `SelectionMenu`). */
@Composable
private fun translateLabels(): Set<String> = processTextLabels { it.packageName == TRANSLATE_PACKAGE }

/**
 * Fournisseur du menu de sélection : Compose lui demande d'afficher le menu (appel suspendu
 * jusqu'à sa fermeture) et lui passe les entrées toutes faites ; le dessin est à nous.
 *
 * [Menu.dismiss] (appui à côté, Retour) retire **aussi** la sélection : Compose la garde active
 * et rouvrirait le menu aussitôt (`close` seul ne suffisait pas — constaté à l'écran). Une action
 * du menu, elle, ne touche pas à la sélection : après « Copier », elle reste utilisable.
 */
private class PressiaSelectionMenu(
    private val state: androidx.compose.foundation.text.selection.SelectionState
) : TextContextMenuProvider {
    var menu by mutableStateOf<Menu?>(null)
        private set

    /** Instant du dernier refus **de l'utilisateur**. Compose redemande le menu juste après, tant
     *  que la sélection est active : dans un champ éditable, `clearSelection` ne la touche pas et
     *  le menu se rouvrait aussitôt — ni l'appui à côté ni Retour ne le fermaient (constaté). */
    private var dismissedAt = 0L

    inner class Menu(
        val data: TextContextMenuDataProvider,
        centered: Boolean,
        private val onClose: () -> Unit
    ) : TextContextMenuSession {
        /** Posé quand l'utilisateur touche « Tout sélectionner » : le menu se replace au centre de
         *  l'écran (voir `SelectionMenu`). C'est nous qui dessinons cette entrée, donc le signal ne
         *  dépend d'aucun détail de Compose. Il survit à une réouverture du menu : Compose le
         *  redemande parfois au lieu de le mettre à jour (le drapeau est repris à la création). */
        var centered by mutableStateOf(centered)
            internal set

        private var closed = false

        override fun close() {
            if (closed) return
            closed = true
            onClose()
        }

        /** Fermeture demandée par l'utilisateur, hors des entrées du menu. */
        fun dismiss() {
            dismissedAt = SystemClock.uptimeMillis()
            state.clear()
            close()
        }
    }

    override suspend fun showTextContextMenu(dataProvider: TextContextMenuDataProvider) {
        if (SystemClock.uptimeMillis() - dismissedAt < DISMISS_GUARD_MS) return
        // « Tout sélectionner » fait redemander le menu par Compose : le centrage le suit. Un seul
        // menu à la fois, sinon la coroutine du précédent resterait suspendue pour toujours.
        val keepCentered = menu?.centered == true
        menu?.close()
        kotlinx.coroutines.suspendCancellableCoroutine { cont ->
            val m = Menu(dataProvider, keepCentered) {
                menu = null
                if (cont.isActive) cont.resumeWith(Result.success(Unit))
            }
            cont.invokeOnCancellation { if (menu === m) menu = null }
            menu = m
        }
    }
}

/** Délai pendant lequel une demande d'affichage qui suit un refus de l'utilisateur est ignorée
 *  (voir `dismissedAt`). 800 ms : la réouverture demandée par Compose arrive parfois tard sur un
 *  appareil lent, et 300 ms la laissaient passer (un test sur deux). */
private const val DISMISS_GUARD_MS = 800L

/** Pose [PressiaSelectionMenu] sur les deux voies de Compose (barre de la sélection, clic
 *  secondaire) et dessine son menu au-dessus du contenu. */
@Composable
private fun SelectionMenuProvider(
    selectionState: androidx.compose.foundation.text.selection.SelectionState,
    content: @Composable () -> Unit
) {
    val provider = remember(selectionState) { PressiaSelectionMenu(selectionState) }
    val anchor = remember { mutableStateOf<LayoutCoordinates?>(null) }
    CompositionLocalProvider(
        LocalTextContextMenuToolbarProvider provides provider,
        LocalTextContextMenuDropdownProvider provides provider
    ) {
        Box(Modifier.fillMaxSize().onGloballyPositioned { anchor.value = it }) {
            content()
            provider.menu?.let { menu ->
                SelectionMenu(menu) { anchor.value ?: error("menu sans zone") }
            }
        }
    }
}

/**
 * Menu de sélection de l'application ([PressiaSelectionMenu] fournit la session, les entrées et
 * l'ancre ; le dessin est à nous). Sans lui, Compose 1.12 renvoie nos entrées dans le débordement
 * `⋮` de sa barre flottante : ici elles sont dans le menu même, deux appuis plus tôt.
 *
 * Dessiné dans la fenêtre de l'écran (et non en `Popup`) : un `Popup` focusable n'y recevait ni
 * l'appui à côté ni Retour (constaté sur l'émulateur). Il est posé **par rapport à la sélection**
 * (`session.data.contentBounds`) : centré horizontalement sur elle, juste au-dessus avec
 * `MENU_GAP` (20 dp) ou, faute de place, juste en dessous en remontant de `MENU_BELOW_INSET` ;
 * quand la sélection est plus haute que l'écran (« Tout sélectionner »), il se pose au milieu.
 * S'ancrer au doigt (`position`) collait le menu au mot d'où l'appui long est parti, et pas à la
 * sélection qu'il est devenu en tirant une poignée.
 */
@Composable
private fun SelectionMenu(
    session: PressiaSelectionMenu.Menu,
    anchor: () -> LayoutCoordinates
) {
    androidx.activity.compose.BackHandler { session.dismiss() }
    val density = LocalDensity.current
    // Taille de la zone : le rectangle de la sélection y est relatif (voir plus bas).
    var area by remember { mutableStateOf(IntSize.Zero) }
    // Position de la zone dans la fenêtre : « centré dans l'écran » se mesure depuis la fenêtre,
    // pas depuis la zone (qui commence sous la barre de titre).
    var origin by remember { mutableStateOf(IntOffset.Zero) }
    // Taille du menu une fois mesurée : sa largeur suit son contenu (le libellé le plus long),
    // elle n'est donc connue qu'après la première composition — plafonnée par `MENU_MAX_WIDTH`.
    var menuSize by remember { mutableStateOf(IntSize.Zero) }
    // Fenêtre : le centre de l'écran, barres système comprises.
    val window = LocalWindowInfo.current.containerSize
    // Tout ce qui sert à le poser (taille de la zone, du menu) manque à la première
    // composition : le menu reste invisible jusque-là, sinon on le voit apparaître à
    // l'emplacement par défaut puis sauter à sa place.
    val placed = area != IntSize.Zero && menuSize != IntSize.Zero
    Box(
        Modifier.fillMaxSize().onGloballyPositioned {
            area = it.size
            val at = it.localToWindow(Offset.Zero)
            origin = IntOffset(at.x.roundToInt(), at.y.roundToInt())
        }
    ) {
        // Voile transparent : tout appui hors du menu le referme et retire la sélection.
        Box(
            Modifier.matchParentSize().clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) { session.dismiss() }
        )
        // `contentBounds` est dans la zone (comme `position`, mesuré), pas dans la fenêtre.
        val selection = runCatching { session.data.contentBounds(anchor()) }.getOrNull() ?: Rect.Zero
        val w = menuSize.width
        val gap = with(density) { MENU_GAP.roundToPx() }
        val inset = with(density) { MENU_BELOW_INSET.roundToPx() }
        val top = selection.top.roundToInt() - menuSize.height - gap
        val below = selection.bottom.roundToInt() - inset
        // La barre de défilement de l'écran est une voisine dessinée après ce menu (elle occupe
        // le bord droit) : le menu s'arrête avant elle au lieu de passer dessous.
        val edge = with(density) { (ScrollBarInset + ScrollBarWidth).roundToPx() }
        val maxX = (area.width - w - edge).coerceAtLeast(0)
        // « Tout sélectionner » : au centre de l'écran, dans les deux sens.
        val centeredX = ((window.width - w) / 2 - origin.x).coerceIn(0, maxX)
        val centeredY = ((window.height - menuSize.height) / 2 - origin.y)
            .coerceIn(0, (area.height - menuSize.height).coerceAtLeast(0))
        val x = if (session.centered) centeredX
        else (selection.center.x - w / 2f).roundToInt().coerceIn(0, maxX)
        val y = when {
            session.centered -> centeredY
            top >= 0 -> top
            // La sélection laisse la place en dessous (texte courant) : on s'y pose.
            below + menuSize.height <= area.height -> below
            // Sélection plus haute que l'écran : au milieu, plutôt que rognée en bas.
            else -> centeredY
        }
        Surface(
            Modifier.offset { IntOffset(x, y) }
                .graphicsLayer { alpha = if (placed) 1f else 0f }
                .onSizeChanged { menuSize = it },
            shape = RoundedCornerShape(10.dp),
            tonalElevation = 3.dp,
            shadowElevation = 6.dp
        ) {
            Column(
                Modifier.padding(vertical = 2.dp)
                    // Largeur = celle du libellé le plus long (`fillMaxWidth` des lignes prend
                    // alors cette largeur-là), plafonnée.
                    .width(IntrinsicSize.Max)
                    .widthIn(max = MENU_MAX_WIDTH)
            ) {
                // Ordre des autres applications : les commandes de texte du système, puis les
                // actions des applications installées (`PROCESS_TEXT`), puis les nôtres.
                // « Lire à voix haute » est écarté : c'est aussi une action système, et la
                // plateforme n'offre aucun autre moyen de la distinguer (voir `readAloudLabels`).
                // Les actions du classifieur système (le panneau « Traduire » de Google) sont
                // `internal` dans Compose : impossible de les dessiner ici, voir notre entrée.
                val readAloud = readAloudLabels()
                val translateApp = translateLabels()
                val items = session.data.data().components.filterIsInstance<TextContextMenuItem>()
                val others = items.filter { it.key is ProcessTextKey && it.label !in readAloud }
                val ours = items.filter { it.key in OUR_KEYS }
                    // Notre « Traduire » s'efface devant celui de l'application : le sien part
                    // avec le texte dans son intention. Comparaison de libellés dans la langue de
                    // l'appareil des deux côtés (`loadLabel`), donc valable quelle que soit la
                    // langue choisie dans l'application.
                    .filterNot { it.key == TRANSLATE_KEY && others.any { o -> o.label in translateApp } }
                (items.filter { it.key in SYSTEM_KEYS } + others + ours)
                    .forEach { component ->
                        SelectionAction(component.label) {
                            // « Tout sélectionner » : la sélection remplit la zone, le menu se
                            // replace au centre de l'écran au lieu de rester sous le texte.
                            if (component.key == TextContextMenuKeys.SelectAllKey) session.centered = true
                            component.onClick(session)
                        }
                    }
            }
        }
    }
}

/** Écart entre la sélection et le menu, quand il s'ouvre **au-dessus** : `contentBounds` porte la
 *  hauteur de la ligne, un écart plus court collerait le menu au texte. */
private val MENU_GAP = 20.dp

/** Quand le menu s'ouvre **en dessous**, on remonte d'autant le bas de `contentBounds` : il
 *  descend sous les jambages (descente de la ligne) et sous la poignée de sélection, si bien
 *  que le même écart y laissait deux fois plus de vide qu'au-dessus (mesuré : 46 dp visibles
 *  pour 8 dp demandés). Calibré sur le corps de l'article, dont la taille est fixe ; sous un
 *  titre réglé très grand (12 à 28 sp), l'écart varie de quelques dp. */
private val MENU_BELOW_INSET = 18.dp

/** Largeur maximale du menu : au-delà, le libellé le plus long passerait à la ligne pour rien. La
 *  largeur réelle suit le contenu (mesurée par `SelectionMenu`). */
private val MENU_MAX_WIDTH = 240.dp

@Composable
private fun SelectionAction(label: String, onClick: () -> Unit) {
    Text(
        label,
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        style = MaterialTheme.typography.bodyMedium
    )
}

/**
 * Zones de texte sélectionnables avec les actions de l'application (Rechercher sur Internet,
 * Traduire) : le même menu que l'écran article, pour les pages qui ne sont pas des articles
 * (À propos, journal des modifications).
 */
@Composable
fun SelectableArea(content: @Composable () -> Unit) {
    val selectionState = rememberSelectionState()
    SelectionMenuProvider(selectionState) {
        SelectionContainer(state = selectionState, modifier = selectionMenu(selectionState)) {
            content()
        }
    }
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
        coil.compose.AsyncImage(thumbModel(ctx, url), stringResource(R.string.article_image_desc),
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
            text = { Text(stringResource(R.string.ui_copier_l_image)) },
            leadingIcon = { Icon(Icons.Filled.ContentCopy, null) },
            onClick = {
                onDismiss()
                scope.launch {
                    toast(ctx, ctx.getString(if (copyImage(ctx, url)) R.string.article_image_copied else R.string.ui_image_non_recuperee))
                }
            }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.ui_partager_2)) },
            leadingIcon = { Icon(Icons.Filled.Share, null) },
            onClick = {
                onDismiss()
                scope.launch {
                    if (!shareImage(ctx, url)) toast(ctx, ctx.getString(R.string.ui_image_non_recuperee))
                }
            }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.ui_rechercher_sur_internet)) },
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
        android.content.ClipDescription(ctx.getString(R.string.image_clip_label), arrayOf("image/*")),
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
    ctx.startActivity(android.content.Intent.createChooser(i, ctx.getString(R.string.share_image)))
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
        val name = ThumbStore.thumbFileName(url, imageExtension(bytes))
        val dir = java.io.File(ctx.cacheDir, "partage").apply { mkdirs() }
        // Un seul fichier partagé à la fois : les anciens (nom haché compris) ne servent plus.
        dir.listFiles()?.forEach { it.delete() }
        val file = java.io.File(dir, name)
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
                stringResource(R.string.image_fullscreen_desc),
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
                        toast(ctx, ctx.getString(R.string.ui_image_d_origine_indisponible))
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
                        Icons.Filled.OpenInNew, stringResource(R.string.view_original_image),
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
    // Seul le web sort de l'application : une URL de flux (`intent://`, schéma d'une autre
    // application…) ne doit pas déclencher une intention tierce.
    if (!isWebUrl(url)) return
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
    if (!isWebUrl(url)) return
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
