// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/** Écran flux façon Press : titre périmètre + actions sync / tout-lu / filtre lus. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamScaffold(
    vm: PressVM,
    title: String,
    onOpen: (com.pressia.data.local.ArticleEntity) -> Unit,
    onMenu: () -> Unit,
    onSearch: (com.pressia.data.local.ArticleEntity) -> Unit = {},
    onSwipeBack: (() -> Unit)? = null,
    swipeIcon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Filled.Home,
    swipeLabel: String = "retour à l'accueil"
) {
    // Filtre mémorisé par périmètre (voir PressVM.unreadOnly) : suit le flux courant.
    val viewMode by vm.viewMode.collectAsState()
    val unreadOnly = vm.unreadOnly
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    // Balayage droit sous la liste d'un dossier ou d'un flux : même action que le bouton retour
    // (voir l'appelant). Les lignes d'articles gardent leurs propres gestes — elles consomment le
    // glissement avant ce détecteur ; « en dessous de la liste » (zone vide, ou lignes sans geste
    // configuré) c'est donc bien ici que le geste arrive. Seuil de 120 px, comme l'écran article :
    // un frôlement ne ramène pas à l'accueil.
    val swipe = rememberBackSwipeState()
    val backDrag = swipe.drag
    val backSwipe = if (onSwipeBack == null) Modifier else Modifier.backSwipe(swipe, onSwipeBack)
    // Liste réactive : les nouveaux articles enregistrés par la synchronisation (bouton ou tâche
    // d'arrière-plan) apparaissent immédiatement, sans rechargement manuel de l'écran.
    // L'initial est null (« rien émis pour ce périmètre ») et non un ancien instantané :
    // à l'ouverture d'un autre flux, on ne revoit plus brièvement les articles du précédent en
    // attendant la première émission du nouveau flux (un blanc d'une image, Room répond aussitôt).
    // Le « Rien ici » ne s'affiche que sur une vraie liste vide, pas pendant ce blanc.
    val live = remember(vm.scope, unreadOnly) { vm.streamList(unreadOnly) }
    val reactive by live.collectAsState(initial = null)
    val feed = vm.subs.firstOrNull { it.id == vm.scope.feedId }
    // Non-lus du périmètre, affichés entre parenthèses à côté du titre (« Tous les articles (12) »,
    // « Dossier (3) », « Flux (7) ») — même convention que « Accueil (n) », rien quand c'est à zéro.
    val unreadCount = vm.unreadCountFor()
    // Menu « ⋮ » : « Actualiser » partout ; sur « Tous les articles » (aucun périmètre), il porte
    // aussi l'ajout d'un flux et la création d'un dossier, comme l'Accueil.
    var menu by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    // État de synchro d'un flux (menu « ⋮ » d'un flux uniquement).
    var syncStateOpen by remember { mutableStateOf(false) }
    val atRoot = vm.scope.feedId == null && vm.scope.categoryId == null
    val feedOwners = (listOf(com.pressia.data.LOCAL_PROVIDER) + vm.accounts.map { it.id })
        .map { it to com.pressia.data.feedAccountLabel(it, vm.accounts) }
    // Avancement du balayage, pour le repère (icône) affiché dès le début du geste.
    val backProgress = swipe.progress
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (feed != null) {
                                FeedAvatar(feed, 28)
                                Spacer(Modifier.width(8.dp))
                            }
                            // Dossier : icône dossier à côté du titre.
                            if (vm.scope.categoryId != null && feed == null) {
                                Icon(Icons.Filled.Folder, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                if (unreadCount > 0) "$title ($unreadCount)" else title,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                fontSize = 19.sp
                            )
                        }
                    },
                    navigationIcon = { IconButton(onMenu) { Icon(Icons.Filled.Menu, "menu") } },
                    actions = {
                        IconButton({
                            val next = !unreadOnly
                            // Pose persistée par flux (voir PressVM.setUnreadOnly), toast immédiat.
                            vm.setUnreadOnly(next)
                            toast(ctx, if (next) "Non-lus seuls" else "Tous les articles, lus inclus")
                        }) {
                            Icon(
                                if (unreadOnly) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                if (unreadOnly) "afficher aussi les lus" else "ne montrer que les non-lus"
                            )
                        }
                        // Le marquage groupé en cours laisse sa place au bouton d'annulation,
                        // qui reste tant qu'on n'a pas quitté la page (la pastille du bas,
                        // elle, s'efface au bout de 6 s).
                        if (vm.undoOffer != null) {
                            IconButton({
                                vm.undoMarkRead()
                                toast(ctx, "Marquage annulé")
                            }) { Icon(Icons.AutoMirrored.Filled.Undo, "annuler le marquage") }
                        } else {
                            // Pas de toast de succès : le bouton qui bascule en « annuler »
                            // (l'annulation est proposée avant l'écriture, voir `markAllRead`)
                            // le dit assez.
                            IconButton({ vm.markAllRead() }) { Icon(Icons.Filled.DoneAll, "tout marquer lu") }
                        }
                        // « Actualiser » (et, sur « Tous les articles », les deux ajouts) dans le
                        // menu « ⋮ » : la barre ne garde que les états (œil, marquage).
                        Box {
                            IconButton({ menu = true }) {
                                Icon(Icons.Filled.MoreVert, "plus d'actions")
                            }
                            DropdownMenu(menu, { menu = false }) {
                                // Flux précis : son état de synchro (dernière réussite, dernière
                                // erreur et sa cause), tiré du journal de 48 heures.
                                if (vm.scope.feedId != null) {
                                    DropdownMenuItem(
                                        text = { Text("État de la synchronisation") },
                                        leadingIcon = { Icon(Icons.Filled.Info, null) },
                                        onClick = { menu = false; syncStateOpen = true }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Actualiser") },
                                    leadingIcon = { Icon(Icons.Filled.Refresh, null) },
                                    onClick = { menu = false; vm.sync() }
                                )
                                if (atRoot) {
                                    DropdownMenuItem(
                                        text = { Text("Ajouter un flux") },
                                        leadingIcon = { RssAddIcon(null) },
                                        onClick = { menu = false; adding = true }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Nouveau dossier") },
                                        leadingIcon = { Icon(Icons.Filled.CreateNewFolder, null) },
                                        onClick = { menu = false; creating = true }
                                    )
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
        // Le PullToRefreshBox enveloppe TOUS les états (chargement, vide, articles) : le geste de
        // tirage vers le bas doit marcher même quand aucun article n'est visible (avant, le
        // composant n'existait que dans la branche « articles », donc rien à tirer en zone vide).
        // Attention : il ne faut PAS envelopper l'ArticleList (elle-même défilante) dans un autre
        // conteneur défilant — Compose refuse une liste mesurée avec une hauteur infinie. Les deux
        // états sans article ont donc chacun leur petit LazyColumn (assez pour capter le tirage).
        var gestureRefresh by remember { mutableStateOf(false) }
        // Boîte extérieure : la liste (PullToRefreshBox) et, par-dessus, le repère du balayage de
        // retour. L'icône Accueil apparaît dès les premiers pixels du glissement vers la droite,
        // s'intensifie jusqu'au seuil (où le relâchement ramène à l'accueil) et disparaît si le
        // geste n'aboutit pas — un frôlement ne doit pas laisser de trace.
        // Le contenu suit le doigt (translationX) pour un feedback visuel fluide, comme l'écran article.
        Box(Modifier.padding(pad).fillMaxSize().then(backSwipe)) {
            val contentOffsetX = if (onSwipeBack != null) backDrag else 0f
            androidx.compose.material3.pulltorefresh.PullToRefreshBox(
                isRefreshing = gestureRefresh,
                onRefresh = {
                    scope.launch {
                        gestureRefresh = true
                        // Par vm.sync() (suivi, annulable) plutôt qu'un lancement direct :
                        // une déconnexion arrête aussi les synchronisations au geste.
                        vm.sync()
                        kotlinx.coroutines.delay(100)
                        gestureRefresh = false
                    }
                },
                modifier = Modifier.fillMaxSize()
                    .graphicsLayer { translationX = contentOffsetX }
            ) {
                val localArticles = reactive
                if (localArticles == null) {
                    // Changement de périmètre : blanc d'une image, jamais les anciens articles.
                    LazyColumn(Modifier.fillMaxSize()) { item { Spacer(Modifier.height(1.dp)) } }
                } else if (localArticles.isEmpty() && vm.loaded && !vm.syncing) {
                    LazyColumn(Modifier.fillMaxSize()) {
                        item {
                            Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    if (!unreadOnly) "Rien ici — synchronisez."
                                    else "Rien ici — synchronisez ou touchez l'œil pour voir les lus.",
                                    modifier = Modifier.padding(24.dp)
                                )
                            }
                        }
                    }
                } else {
                    // Flux d'un seul site : la source se répète sous chaque titre, on ne garde que l'heure.
                    ArticleList(localArticles, viewMode, onOpen, vm, showSource = vm.scope.feedId == null,
                        onSearch = onSearch,
                        // Bas de liste : page suivante (la liste n'est plus plafonnée à 2000).
                        onEndReached = { vm.loadMoreStream(localArticles.size) },
                        // Bouton « descendre » : arrêt sur le plus ancien non lu du flux entier.
                        hasUnreadOlder = { a -> vm.hasUnreadOlder(a.published) })
                }
            }
            if (onSwipeBack != null && backDrag > 0f) {
                // Même habillage que la bande de balayage des articles (fond teinté + icône
                // primaire), ici en pastille : le repère doit rester lisible par-dessus la liste.
                SwipeBackHint(backProgress, swipeIcon, swipeLabel, Modifier.align(Alignment.CenterStart))
            }
        }
    }
    // État de synchronisation du flux ouvert, demandé au journal (dernière réussite, dernière
    // erreur et sa cause).
    if (syncStateOpen) {
        val feedId = vm.scope.feedId
        var state by remember(feedId) { mutableStateOf<com.pressia.data.FeedSyncState?>(null) }
        LaunchedEffect(feedId) {
            if (feedId != null) state = vm.feedSyncState(feedId)
        }
        AlertDialog(
            onDismissRequest = { syncStateOpen = false },
            title = { Text("Synchronisation du flux") },
            text = {
                Column {
                    val s = state
                    if (s == null) {
                        Text("Lecture du journal…")
                    } else {
                        Text(
                            "Dernière réussite : " +
                                (s.lastOkAt?.let { fmtDateTimeFr(it) } ?: "jamais")
                        )
                        Spacer(Modifier.height(8.dp))
                        if (s.lastErrorAt != null) {
                            Text("Dernière erreur : ${fmtDateTimeFr(s.lastErrorAt)}")
                            Text(
                                "Type : " + when (s.lastErrorKind) {
                                    com.pressia.data.SyncLogKind.IMAGE -> "image non récupérée"
                                    com.pressia.data.SyncLogKind.QUEUE -> "refus de la file"
                                    com.pressia.data.SyncLogKind.ERROR -> "échec de synchronisation"
                                    else -> "erreur"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                s.lastError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            Text("Aucune erreur enregistrée sur les 48 dernières heures.")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton({ syncStateOpen = false }) { Text("Fermer") }
            }
        )
    }
    // Les deux ajouts du menu « Tous les articles » : les mêmes dialogues que l'Accueil.
    if (adding) {
        AddFeedDialog(
            title = "Ajouter un flux",
            choices = feedOwners,
            onDiscover = vm::discoverFeeds,
            onDismiss = { adding = false },
            onConfirm = { urls, owner ->
                adding = false
                vm.addFeeds(urls, null, owner) { res -> toast(ctx, res.message) }
            }
        )
    }
    if (creating) {
        val owners = com.pressia.data.folderOwners(vm.accounts, vm.localFeeds)
            .map { it to com.pressia.data.feedAccountLabel(it, vm.accounts) }
        FolderNameDialog(
            title = "Nouveau dossier",
            initial = "",
            choices = owners,
            onDismiss = { creating = false },
            onConfirm = { name, provider ->
                creating = false
                vm.createFolder(name, provider) { created ->
                    toast(
                        ctx,
                        when {
                            created == null -> "Dossier non créé"
                            com.pressia.data.isLocalProvider(provider) ||
                                !com.pressia.data.isLocalProvider(created.providers.first()) ->
                                "Dossier « ${created.label} » créé"
                            else -> "Dossier « ${created.label} » local : il rejoindra " +
                                com.pressia.data.serviceLabel(com.pressia.data.providerBase(provider)) +
                                " au premier flux qui y sera rangé"
                        }
                    )
                }
            }
        )
    }
}

/**
 * État du balayage horizontal de retour : glissement cumulé et seuil (px) au-delà duquel le
 * relâchement déclenche l'action. Partagé par les listes (`StreamScaffold`, accueil) pour que le
 * geste et son repère visuel se comportent partout de la même façon.
 */
class BackSwipeState(private val thresholdPx: Float) {
    var drag by mutableStateOf(0f)
    val threshold get() = thresholdPx
    val progress get() = (drag / thresholdPx).coerceIn(0f, 1f)
}

@Composable
fun rememberBackSwipeState(): BackSwipeState {
    // 120 px, comme l'écran article : un frôlement ne change pas de page.
    val px = with(LocalDensity.current) { 120.dp.toPx() }
    return remember { BackSwipeState(px) }
}

/**
 * Détecteur du balayage vers la droite (retour d'un niveau, ou ouverture du tiroir à la racine).
 * Posé sur la boîte qui enveloppe la liste : les lignes qui ont leur propre geste horizontal
 * (articles) le consomment et gardent leur comportement ; ailleurs — interligne de date, espace
 * sous la liste — le geste arrive ici.
 */
fun Modifier.backSwipe(state: BackSwipeState, onSwipe: () -> Unit): Modifier =
    pointerInput(onSwipe) {
        detectHorizontalDragGestures(
            onDragStart = { state.drag = 0f },
            onHorizontalDrag = { change, amount ->
                change.consume()
                state.drag = (state.drag + amount).coerceIn(0f, 600f)
            },
            onDragEnd = {
                val go = state.drag >= state.threshold
                state.drag = 0f
                if (go) onSwipe()
            },
            onDragCancel = { state.drag = 0f }
        )
    }

/** Repère du balayage de retour : pastille qui s'intensifie jusqu'au seuil. */
@Composable
fun SwipeBackHint(
    progress: Float,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier.padding(start = 12.dp).size(48.dp)
            .graphicsLayer { alpha = 0.35f + 0.65f * progress }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon, label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size((22f + 8f * progress).dp)
        )
    }
}
