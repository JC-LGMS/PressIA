// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui
import androidx.compose.ui.res.stringResource

import com.pressia.R

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pressia.data.PressRepository
import com.pressia.data.local.SubscriptionEntity
import com.pressia.data.remote.DiscoveredFeed
import com.pressia.data.remote.LocalRssFetcher
import kotlinx.coroutines.launch

/**
 * Accueil filtré (« masquer les flux sans article non lu ») et tout est lu : la liste est
 * vide sans que ce soit une erreur — on l'explique au lieu d'une page blanche.
 */
fun allFeedsRead(subs: List<SubscriptionEntity>, unreads: Map<String, Int>): Boolean =
    subs.isNotEmpty() && subs.all { (unreads[it.id] ?: 0) == 0 }

/**
 * Accueil façon Press : l'arborescence des dossiers et des abonnements.
 *
 * Choix retenus :
 *  - **l'état de pliage est partagé avec le drawer** et survit à la fermeture de l'application ;
 *  - **le marquage « tout lu » n'existe pas en icône au niveau d'un flux** : l'icône s'alignait mal,
 *    se confondait avec celle du dossier et marquait parfois le mauvais périmètre. L'action reste
 *    disponible là où elle ne prête pas à confusion : sur le flux affiché (barre d'actions), et
 *    depuis l'**appui long** sur une ligne — flux ou dossier — qui ouvre le menu de la ligne, où
 *    « Tout marquer comme lu » porte le périmètre exact de la ligne touchée ([PressVM.markAllReadFor]).
 *  - **le nouveau dossier est une icône** dans la barre d'action, pas un bouton pleine largeur
 *    qui décalait toute la liste vers le bas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsScreen(
    vm: PressVM,
    onOpenStream: () -> Unit,
    onMenu: () -> Unit,
    // Balayage vers la droite : remonte d'un niveau. Renseigné quand « Tous les articles » est
    // la page d'accueil — l'Accueil est alors une étape entre la racine et les dossiers/flux
    // (voir MainActivity.goHome).
    onSwipeBack: (() -> Unit)? = null,
    /** Ouvre la recherche sur le dossier ou le flux touché (menu d'appui long). */
    onSearch: (Scope) -> Unit = {}
) {
    LaunchedEffect(Unit) { vm.refresh() }
    val ctx = LocalContext.current
    val totalUnread = vm.unreads.values.sum()
    val hiddenEmpty by vm.hideEmptySubs.collectAsState()
    // 100 % = l'ancien 110 % : bases relevées d'un dixième (dossier 17,6 sp, flux 16,5 sp).
    val homeScale by vm.homeScale.collectAsState()
    // 100 % = l'ancien 90 %, redéfini comme référence : si votre curseur était à 90,
    // remettez-le à 100 pour retrouver exactement le même rendu.
    val folderSp = (17.6f * 0.9f * homeScale / 100f).coerceIn(12f, 25f)
    val feedSp = (16.5f * 0.9f * homeScale / 100f).coerceIn(11f, 23f)
    var editing by remember { mutableStateOf<PressRepository.Folder?>(null) }   // dossier renommé
    var creating by remember { mutableStateOf(false) }                          // création d'un dossier
    var moving by remember { mutableStateOf<SubscriptionEntity?>(null) }       // déplacement d'un flux
    var toDelete by remember { mutableStateOf<PressRepository.Folder?>(null) }
    var addingTo by remember { mutableStateOf<PressRepository.Folder?>(null) } // ajout d'un flux (depuis un dossier)
    var adding by remember { mutableStateOf(false) }                            // ajout d'un flux, sans dossier
    var removing by remember { mutableStateOf<SubscriptionEntity?>(null) }      // désabonnement d'un flux
    // Menu « ⋮ » de la barre : actualiser, ajouter un flux, créer un dossier (icônes rangées là
    // pour laisser le titre respirer).
    var menu by remember { mutableStateOf(false) }
    // Cibles d'un ajout : « Local » puis les comptes connectés, sous leur libellé.
    val feedOwners = (listOf(com.pressia.data.LOCAL_PROVIDER) + vm.accounts.map { it.id })
        .map { it to com.pressia.data.feedAccountLabel(it, vm.accounts) }
    // Précision du compte : inutile quand il n'y a qu'un compte, ou que des flux locaux
    // (voir `showFeedAccount`) — on ne l'affiche alors nulle part.
    val showAccount = com.pressia.data.showFeedAccount(vm.accounts, vm.localFeeds)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    ViewTitle(
                            drawerIconFor("home"),
                            if (totalUnread > 0) stringResource(R.string.home_with_unread, totalUnread) else stringResource(R.string.nav_home)
                        )
                    },
                    navigationIcon = { IconButton(onMenu) { Icon(Icons.Filled.Menu, stringResource(R.string.ui_menu)) } },
                    actions = {
                        IconButton({ vm.toggleHideEmptySubs() }) {
                            Icon(
                                if (hiddenEmpty) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                stringResource(if (hiddenEmpty) R.string.home_visibility_show else R.string.home_visibility_hide)
                            )
                        }
                        // Actualiser, ajouter un flux et créer un dossier : dans le menu « ⋮ ».
                        Box {
                            IconButton({ menu = true }) {
                                Icon(Icons.Filled.MoreVert, stringResource(R.string.ui_plus_d_actions))
                            }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.ui_actualiser)) },
                                    leadingIcon = { Icon(Icons.Filled.Refresh, null) },
                                    onClick = {
                                        menu = false
                                        toast(ctx, ctx.getString(R.string.ui_actualisation_des_abonnements))
                                        vm.sync()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.ui_ajouter_un_flux)) },
                                    leadingIcon = { RssAddIcon(null) },
                                    onClick = { menu = false; adding = true }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.ui_nouveau_dossier_2)) },
                                    leadingIcon = { Icon(Icons.Filled.CreateNewFolder, null) },
                                    onClick = { menu = false; creating = true }
                                )
                            }
                        }
                    },
                    // Barre resserrée (54 dp au lieu de 64, voir `ScaffoldWithMenu`) : l'espace
                    // entre la barre d'état et le haut du titre tombe à ~19 dp.
                    expandedHeight = 54.dp
                )
        }
    ) { pad ->
        val uncategorized = vm.subs.filter { it.categoryId == null }
        val visibleUncategorized = if (hiddenEmpty) uncategorized.filter { (vm.unreads[it.id] ?: 0) > 0 } else uncategorized
        // Tout est lu avec le filtre « sans non-lus » : aucun flux à montrer — le dire
        // plutôt que laisser une page blanche (distinct de « aucun abonnement »).
        val nothingUnread = hiddenEmpty && allFeedsRead(vm.subs, vm.unreads)
        val listState = rememberLazyListState()
        val jumpScope = rememberCoroutineScope()
        // Même tirage que les vues articles : le rond ne reflète que le geste puis s'efface
        // au relâchement, la synchro gardant barre et bouton.
        var gestureRefresh by remember { mutableStateOf(false) }
        // Même balayage de retour que les listes de dossier/flux : pastille « Accueil » puis
        // remontée d'un niveau au relâchement (ici, vers « Tous les articles »).
        val swipe = rememberBackSwipeState()
        val backSwipe = if (onSwipeBack == null) Modifier else Modifier.backSwipe(swipe, onSwipeBack)
        Box(Modifier.padding(pad).fillMaxSize().then(backSwipe)) {
            androidx.compose.material3.pulltorefresh.PullToRefreshBox(
                isRefreshing = gestureRefresh,
                onRefresh = {
                    jumpScope.launch {
                        gestureRefresh = true
                        // Par vm.sync() (suivi, annulable) plutôt qu'un lancement direct :
                        // une déconnexion arrête aussi les synchronisations au geste.
                        vm.sync()
                        kotlinx.coroutines.delay(100)
                        gestureRefresh = false
                    }
                },
                modifier = Modifier.fillMaxSize().graphicsLayer { translationX = swipe.drag }
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    // Les boutons haut/bas flottent en bas au centre : sans cette marge, le
                    // dernier flux restait dessous et ne pouvait pas être vu en entier.
                    contentPadding = PaddingValues(bottom = 72.dp)
                ) {
                    if (vm.subs.isEmpty() && vm.loaded && !vm.syncing) {
                        item {
                            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(R.string.ui_aucun_abonnement))
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    stringResource(R.string.home_empty),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    if (nothingUnread && vm.loaded && !vm.syncing) {
                        item {
                            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(R.string.ui_aucun_flux_avec_des_articles_non_lus))
                            }
                        }
                    }
                    // `vm.folders` et `vm.subs` sont déjà ordonnés par la base : c'est cet ordre qui est
                    // affiché, et c'est donc lui qui dit si un élément peut monter ou descendre.
                    vm.folders.forEachIndexed { fi, f ->
                        val subs = vm.subs.filter { it.categoryId in f.ids }
                        // Un dossier vide peut être masqué ; un dossier sans flux ne l'est jamais,
                        // sinon la liste donnerait l'impression d'une synchronisation incomplète.
                        val hideFolder = hiddenEmpty && subs.isNotEmpty() && subs.all { (vm.unreads[it.id] ?: 0) == 0 }
                        if (!hideFolder) {
                            item(key = "cat-${f.id}") {
                                FolderRow(
                                    label = f.label,
                                    labelSp = folderSp,
                                    collapsed = vm.isCollapsed(f.id),
                                    canMoveUp = fi > 0,
                                    canMoveDown = fi < vm.folders.lastIndex,
                                    onOpen = {
                                        vm.switchScope(Scope(categoryId = f.id, label = f.label))
                                        vm.refresh(); onOpenStream()
                                    },
                                    onToggle = { vm.toggleFolder(f.id) },
                                    onRename = { editing = f },
                                    onAddFeed = { addingTo = f },
                                    onMoveUp = { vm.moveFolder(f, -1) },
                                    onMoveDown = { vm.moveFolder(f, 1) },
                                    onDelete = { toDelete = f },
                                    // Périmètre du dossier entier : tous ses flux, y compris ceux
                                    // masqués par le filtre « sans non-lus » (ils n'ont rien à
                                    // marquer, mais autant ne pas dépendre de l'affichage).
                                    // Lambda : le menu (popup) relit le compteur à l'instant de
                                    // l'affichage (voir le KDoc de FolderRow).
                                    unread = { subs.sumOf { vm.unreads[it.id] ?: 0 } },
                                    onMarkAllRead = { vm.markAllReadFor(subs.map { it.id }) },
                                    account = if (showAccount)
                                        f.providers.map { com.pressia.data.feedAccountLabel(it, vm.accounts) }
                                            .distinct().joinToString(" · ")
                                    else null,
                                    onSearch = { onSearch(Scope(categoryId = f.id, label = f.label)) }
                                )
                            }
                            if (!vm.isCollapsed(f.id)) {
                                // Le flux remonte au fond du dossier s'il en quitte un autre : sa place dans
                                // la liste est celle de sa nouvelle liste, pas de celle d'origine.
                                val shown = (if (hiddenEmpty) subs.filter { (vm.unreads[it.id] ?: 0) > 0 } else subs)
                                    .sortedBy { it.sortOrder }
                                items(shown, key = { "s-${it.id}" }) { s ->
                                    val i = shown.indexOfFirst { it.id == s.id }
                                    SubRow(
                                        vm, s, Modifier.padding(start = 20.dp), feedSp, onOpenStream,
                                        onMove = { moving = s },
                                        onMoveUp = { vm.moveFeedOrder(s.id, -1, f.ids, shown.map { it.id }) },
                                        onMoveDown = { vm.moveFeedOrder(s.id, 1, f.ids, shown.map { it.id }) },
                                        canMoveUp = i > 0,
                                        canMoveDown = i < shown.lastIndex,
                                        onMarkAllRead = { vm.markAllReadFor(listOf(s.id)) },
                                        account = if (showAccount) com.pressia.data.feedAccountLabel(s.provider, vm.accounts) else null,
                                        onSearch = { onSearch(Scope(feedId = s.id, label = prettyFeedTitle(s.title))) },
                                        onDelete = { removing = s }
                                    )
                                }
                            }
                        }
                    }
                    if (visibleUncategorized.isNotEmpty()) {
                        item(key = "cat-none") {
                            Text(
                                stringResource(R.string.stream_no_folder), style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                        items(visibleUncategorized, key = { "s-${it.id}" }) { s ->
                            val i = visibleUncategorized.indexOfFirst { it.id == s.id }
                            SubRow(
                                vm, s, Modifier.padding(start = 10.dp), feedSp, onOpenStream,
                                onMove = { moving = s },
                                onMoveUp = { vm.moveFeedOrder(s.id, -1, null, visibleUncategorized.map { it.id }) },
                                onMoveDown = { vm.moveFeedOrder(s.id, 1, null, visibleUncategorized.map { it.id }) },
                                canMoveUp = i > 0,
                                canMoveDown = i < visibleUncategorized.lastIndex,
                                onMarkAllRead = { vm.markAllReadFor(listOf(s.id)) },
                                account = if (showAccount) com.pressia.data.feedAccountLabel(s.provider, vm.accounts) else null,
                                onSearch = { onSearch(Scope(feedId = s.id, label = prettyFeedTitle(s.title))) },
                                onDelete = { removing = s }
                            )
                        }
                    }
                }
            }
        if (vm.subs.size + vm.folders.size > 3) {
            ScrollJumpOverlay(
                onTop = { jumpScope.launch { listState.animateToTop() } },
                onBottom = {
                    jumpScope.launch {
                        val last = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                        listState.animateScrollToItem(last)
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
        LazyListPositionIndicator(
            listState,
            Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = ScrollBarInset)
        )
        if (onSwipeBack != null && swipe.drag > 0f) {
            SwipeBackHint(
                swipe.progress, Icons.Filled.Home, stringResource(R.string.stream_swipe_root),
                Modifier.align(Alignment.CenterStart)
            )
        }
        }
    }

    if (creating) {
        // Le compte qui recevra le dossier : le seul connecté quand il n'y a que lui, sinon
        // « Local » puis chaque compte (voir `folderOwners`).
        val owners = com.pressia.data.folderOwners(vm.accounts, vm.localFeeds)
            .map { it to com.pressia.data.feedAccountLabel(it, vm.accounts) }
        FolderNameDialog(
            title = stringResource(R.string.ui_nouveau_dossier_2),
            initial = "",
            choices = owners,
            onDismiss = { creating = false },
            onConfirm = { name, provider ->
                creating = false
                vm.createFolder(name, provider) { created ->
                    toast(
                        ctx,
                        when {
                            created == null -> ctx.getString(R.string.folder_not_created)
                            com.pressia.data.isLocalProvider(provider) ||
                                !com.pressia.data.isLocalProvider(created.providers.first()) ->
                                ctx.getString(R.string.folder_created, created.label)
                            // Inoreader supprime une étiquette vide ; Feedly ne peut rien créer
                            // sans flux. Le dossier reste local jusqu'au premier flux rangé dedans.
                            else -> ctx.getString(R.string.folder_created_local, created.label, com.pressia.data.serviceLabel(com.pressia.data.providerBase(provider)))
                        }
                    )
                }
            }
        )
    }
    editing?.let { f ->
        FolderNameDialog(
            title = stringResource(R.string.dialog_rename_folder),
            initial = f.label,
            onDismiss = { editing = null },
            onConfirm = { name, _ ->
                editing = null
                vm.renameFolder(f, name) { ok ->
                    toast(ctx, ctx.getString(if (ok) R.string.rename_done else R.string.rename_refused))
                }
            }
        )
    }
    toDelete?.let { f ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.dialog_delete_folder, f.label)) },
            text = {
                Text(
                    if (f.merged)
                        stringResource(R.string.folder_delete_shared)
                    else
                        stringResource(R.string.folder_delete_local)
                )
            },
            confirmButton = {
                TextButton({
                    toDelete = null
                    if (f.merged && f.providers.size > 1) toast(ctx, ctx.getString(R.string.ui_dossier_partage_supprimez_le_depuis_chaque_compt))
                    else vm.deleteFolder(f) { ok ->
                        toast(ctx, ctx.getString(if (ok) R.string.delete_done else R.string.delete_refused))
                    }
                }) { Text(stringResource(R.string.ui_supprimer)) }
            },
            dismissButton = { TextButton({ toDelete = null }) { Text(stringResource(R.string.ui_annuler)) } }
        )
    }
    if (adding) {
        AddFeedDialog(
            title = stringResource(R.string.ui_ajouter_un_flux),
            choices = feedOwners,
            onDiscover = vm::discoverFeeds,
            onDismiss = { adding = false },
            onConfirm = { urls, owner ->
                adding = false
                vm.addFeeds(urls, null, owner) { res -> toast(ctx, res.message) }
            }
        )
    }
    addingTo?.let { f ->
        AddFeedDialog(
            title = stringResource(R.string.dialog_add_feed_in, f.label),
            choices = feedOwners,
            onDiscover = vm::discoverFeeds,
            onDismiss = { addingTo = null },
            onConfirm = { urls, owner ->
                addingTo = null
                vm.addFeeds(urls, f.id, owner) { res ->
                    toast(ctx, res.message)
                }
            }
        )
    }
    removing?.let { s ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(stringResource(R.string.ui_desabonner_ce_flux_2)) },
            text = {
                val where = if (com.pressia.data.isLocalProvider(s.provider)) ""
                else ctx.getString(R.string.unsubscribe_account_suffix, com.pressia.data.feedAccountLabel(s.provider, vm.accounts))
                Text(
                    ctx.getString(
                        R.string.unsubscribe_feed_body,
                        prettyFeedTitle(s.title),
                        where
                    )
                )
            },
            confirmButton = {
                TextButton({
                    val id = s.id
                    removing = null
                    vm.deleteFeed(id)
                }) { Text(stringResource(R.string.unsubscribe_action), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ removing = null }) { Text(stringResource(R.string.ui_annuler)) } }
        )
    }
    moving?.let { s ->
        AlertDialog(
            onDismissRequest = { moving = null },
            title = { Text(stringResource(R.string.dialog_move_feed, prettyFeedTitle(s.title))) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    // Lignes compactes plutôt que des ListItem : à deux lignes (libellé + compte),
                    // les ListItem laissaient beaucoup de vide entre les dossiers.
                    MoveTargetRow(
                        label = stringResource(R.string.stream_sans_dossier),
                        icon = false,
                        enabled = s.categoryId != null
                    ) {
                        moving = null
                        vm.moveFeed(s.id, null) { ok ->
                            if (ok) toast(ctx, ctx.getString(R.string.ui_deplace_hors_de_tout_dossier))
                        }
                    }
                    vm.folders.forEach { f ->
                        val current = s.categoryId != null && s.categoryId in f.ids
                        MoveTargetRow(
                            label = f.label,
                            // Le compte du dossier, sous son nom : deux « News » de comptes
                            // différents ne se distinguent pas autrement.
                            account = if (showAccount) f.providers
                                .map { com.pressia.data.feedAccountLabel(it, vm.accounts) }
                                .distinct().joinToString(" · ") else null,
                            hint = if (current) stringResource(R.string.move_here) else null,
                            enabled = !current
                        ) {
                            moving = null
                            vm.moveFeed(s.id, f) { ok ->
                                if (ok) toast(ctx, ctx.getString(R.string.moved_to, f.label))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton({ moving = null }) { Text(stringResource(R.string.ui_annuler)) } }
        )
    }
}

/**
 * Ligne de dossier : libellé, compteur, flèche de pliage toujours visible, menu d'actions.
 * Un appui ouvre le flux, un appui long ouvre le menu (qui porte aussi « Tout marquer comme
 * lu » sur le dossier entier), la flèche replie, le menu gère.
 *
 * [unread] est une **lambda** et non un nombre : le menu est un popup, dont le contenu ne se
 * recompose pas sur les changements d'état lus hors de lui (constaté : l'entrée « Tout marquer
 * comme lu » restait grisée alors que le dossier avait des non-lus). Lire la lambda **dans** le
 * lambda du menu la soumet à la recomposition du popup ; le badge, lui, vit dans l'arbre
 * principal et peut l'appeler directement.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderRow(
    label: String,
    labelSp: Float,
    unread: () -> Int,
    collapsed: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onRename: () -> Unit,
    onAddFeed: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onMarkAllRead: () -> Unit,
    /** Compte du dossier, quand la précision est utile (null = masquée). */
    account: String? = null,
    /** Ouvre la recherche sur ce dossier. */
    onSearch: () -> Unit = {}
) {
    // Menu unique, ouvert par l'icône de droite comme par un appui long sur la ligne.
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onOpen, onLongClick = { open = true })
            .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onToggle, Modifier.size(34.dp)) {
            Icon(
                if (collapsed) Icons.Filled.ChevronRight else Icons.Filled.ExpandMore,
                if (collapsed) stringResource(R.string.desc_expand_folder) else stringResource(R.string.desc_collapse_folder), Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            if (collapsed) Icons.Filled.Folder else Icons.Filled.FolderOpen, null,
            Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(8.dp))
        Text(
            label, fontSize = labelSp.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 2.dp)
        )
        if (unread() > 0) {
            Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                Text(if (unread() > 9999) "9999+" else "${unread()}")
            }
        }
        Box {
            IconButton({ open = true }, Modifier.size(36.dp)) { Icon(Icons.Filled.MoreVert, stringResource(R.string.ui_actions_du_dossier), Modifier.size(18.dp)) }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                if (account != null) {
                    Text(
                        account,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_recherche)) },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    onClick = { open = false; onSearch() }
                )
                // Marquage groupé du dossier : la ligne d'appui long l'ouvre aussi. Sans non-lus,
                // l'entrée est désactivée — le geste ne doit pas donner l'impression d'agir à vide.
                // `unread()` est relu **ici** : un popup ne se recompose pas sur les valeurs lues
                // hors de lui (voir le KDoc de FolderRow).
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_tout_marquer_comme_lu)) },
                    enabled = unread() > 0,
                    leadingIcon = { Icon(Icons.Filled.DoneAll, null) },
                    onClick = { open = false; onMarkAllRead() }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_renommer)) },
                    leadingIcon = { Icon(Icons.Filled.Edit, null) },
                    onClick = { open = false; onRename() }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_ajouter_un_flux)) },
                    leadingIcon = { RssAddIcon() },
                    onClick = { open = false; onAddFeed() }
                )
                // Les deux actions de position sont désactivées en bout de liste : un dossier déjà
                // en premier ne peut pas remonter, et l'indiquer évite de chercher pourquoi rien
                // ne se passe.
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_monter_2)) },
                    enabled = canMoveUp,
                    leadingIcon = { Icon(Icons.Filled.KeyboardArrowUp, null) },
                    onClick = { open = false; onMoveUp() }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_descendre_2)) },
                    enabled = canMoveDown,
                    leadingIcon = { Icon(Icons.Filled.KeyboardArrowDown, null) },
                    onClick = { open = false; onMoveDown() }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_supprimer_le_dossier)) },
                    leadingIcon = { Icon(Icons.Filled.Delete, null) },
                    onClick = { open = false; onDelete() }
                )
            }
        }
    }
}

/**
 * Saisie du nom d'un dossier (création ou renommage).
 *
 * [choices] = comptes entre lesquels choisir le propriétaire du dossier (`id` du compte, libellé) ;
 * le premier est coché. Rien à choisir quand il n'y en a qu'un : le dossier part chez lui.
 */
@Composable
internal fun FolderNameDialog(
    title: String,
    initial: String,
    choices: List<Pair<String, String>> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initial) }
    var owner by remember { mutableStateOf(choices.firstOrNull()?.first ?: com.pressia.data.LOCAL_PROVIDER) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    name, { name = it }, label = { Text(stringResource(R.string.ui_nom_du_dossier)) },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                if (choices.size > 1) {
                    Text(
                        stringResource(R.string.dialog_create_in),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    choices.forEach { (id, label) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .selectable(selected = owner == id, role = Role.RadioButton) { owner = id },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = owner == id, onClick = null)
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton({ onConfirm(name, owner) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.ui_enregistrer)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.ui_annuler)) } }
    )
}

/**
 * Ligne de la modale de déplacement : libellé, compte du dossier en dessous (petit), icône.
 *
 * Compacte exprès : deux lignes de ListItem laissaient un grand vide entre chaque dossier.
 */
@Composable
private fun MoveTargetRow(
    label: String,
    account: String? = null,
    hint: String? = null,
    icon: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon) Icon(Icons.Filled.Folder, null, Modifier.size(20.dp)) else Spacer(Modifier.width(20.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label + if (hint != null) " ($hint)" else "")
            if (account != null) {
                Text(
                    account,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Saisie de l'URL d'un flux — ou d'un site, dont les flux sont alors cherchés — et chez qui
 * l'ajouter ([choices] : « Local » puis les comptes ; le premier est coché). Le choix de la
 * cible n'est affiché que s'il y a plusieurs cibles.
 *
 * [onDiscover] cherche les flux qu'une adresse peut donner (voir [LocalRssFetcher.discover]) :
 * pour un ajout chez un agrégateur, seule la résolution des URLs spéciales (vidéo/Short
 * YouTube, tweet X) est appliquée, le reste lui étant passé tel quel. Quand la page en annonce
 * plusieurs, ils sont cochés (tous par défaut) et ajoutés ensemble.
 */
@Composable
internal fun AddFeedDialog(
    title: String,
    choices: List<Pair<String, String>> = emptyList(),
    onDiscover: (suspend (String, Boolean) -> List<DiscoveredFeed>)? = null,
    onDismiss: () -> Unit,
    onConfirm: (List<String>, String) -> Unit
) {
    val ctx = LocalContext.current
    var url by remember { mutableStateOf("") }
    var owner by remember { mutableStateOf(choices.firstOrNull()?.first ?: com.pressia.data.LOCAL_PROVIDER) }
    // Flux proposés par la page : null tant que rien n'a été cherché.
    var found by remember { mutableStateOf<List<DiscoveredFeed>?>(null) }
    var picked by remember { mutableStateOf(setOf<String>()) }
    var searching by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun submit() {
        val text = url.trim()
        if (text.isEmpty()) return
        if (onDiscover == null) {
            onConfirm(listOf(text), owner)
            return
        }
        searching = true
        message = null
        scope.launch {
            val feeds = onDiscover(text, !com.pressia.data.isLocalProvider(owner))
            searching = false
            when {
                feeds.isEmpty() -> message =
                    ctx.getString(R.string.feed_not_found_at_url)
                feeds.size == 1 -> onConfirm(listOf(feeds[0].url), owner)
                else -> {
                    found = feeds
                    picked = feeds.mapTo(HashSet()) { it.url }
                }
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                val feeds = found
                if (feeds == null) {
                    OutlinedTextField(
                        url, { url = it }, label = { Text(stringResource(R.string.ui_url_du_site_du_flux_rss_atom_ou_d_un_compte_x)) },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri,
                            autoCorrectEnabled = false
                        )
                    )
                    message?.let {
                        Text(
                            it, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    if (choices.size > 1) {
                        Text(
                            stringResource(R.string.add_to_account),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 16.dp)
                        )
                        choices.forEach { (id, label) ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .selectable(selected = owner == id, role = Role.RadioButton) { owner = id },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = owner == id, onClick = null)
                                Text(label, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                } else {
                    Text(
                        stringResource(R.string.feeds_found_on_page),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    FeedPickList(feeds, picked) { u ->
                        picked = if (u in picked) picked - u else picked + u
                    }
                }
            }
        },
        confirmButton = {
            val feeds = found
            if (feeds == null) {
                TextButton({ submit() }, enabled = url.isNotBlank() && !searching) {
                    if (searching) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Text(stringResource(R.string.ui_ajouter))
                }
            } else {
                TextButton(
                    { onConfirm(feeds.map { it.url }.filter { it in picked }, owner) },
                    enabled = picked.isNotEmpty()
                ) { Text(stringResource(R.string.dialog_add_count, picked.size)) }
            }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.ui_annuler)) } }
    )
}

/** Flux trouvés sur une page, à cocher (l'appelant décide de ceux qui le sont d'emblée). */
@Composable
internal fun FeedPickList(feeds: List<DiscoveredFeed>, picked: Set<String>, onToggle: (String) -> Unit) {
    Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
        feeds.forEach { f ->
            Row(
                Modifier.fillMaxWidth().clickable { onToggle(f.url) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = f.url in picked, onCheckedChange = { onToggle(f.url) })
                Column(Modifier.weight(1f)) {
                    Text(f.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        f.url, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** Choix des flux à ajouter quand une page en annonce plusieurs (écran Comptes). */
@Composable
internal fun FeedPickDialog(
    feeds: List<DiscoveredFeed>,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit
) {
    var picked by remember { mutableStateOf<Set<String>>(feeds.mapTo(HashSet()) { it.url }) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ui_flux_trouves)) },
        text = { FeedPickList(feeds, picked) { u -> picked = if (u in picked) picked - u else picked + u } },
        confirmButton = {
            TextButton(
                { onConfirm(feeds.map { it.url }.filter { it in picked }) },
                enabled = picked.isNotEmpty()
            ) { Text(stringResource(R.string.dialog_add_count, picked.size)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.ui_annuler)) } }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SubRow(
    vm: PressVM,
    sub: SubscriptionEntity,
    mod: Modifier,
    feedSp: Float,
    onOpenStream: () -> Unit,
    onMove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMarkAllRead: () -> Unit,
    /** Compte du flux, quand la précision est utile (null = masquée). */
    account: String? = null,
    /** Ouvre la recherche sur ce flux. */
    onSearch: () -> Unit = {},
    /** Désabonnement : confirmé par l'écran hôte avant d'être appliqué. */
    onDelete: () -> Unit = {}
) {
    val pretty = prettyFeedTitle(sub.title)
    val n = vm.unreads[sub.id] ?: 0
    // Menu unique, ouvert par l'icône de droite comme par un appui long sur la ligne.
    var menu by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf(false) }
    Row(
        mod.fillMaxWidth().combinedClickable(
            onClick = {
                vm.switchScope(Scope(feedId = sub.id, label = pretty))
                vm.refresh(); onOpenStream()
            },
            onLongClick = { menu = true }
        ).padding(start = 6.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FeedAvatar(sub, 26)
        Spacer(Modifier.width(10.dp))
        Text(
            pretty, fontSize = feedSp.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (n > 0) {
            Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                Text(if (n > 9999) "9999+" else "$n")
            }
        }
        Box {
            IconButton({ menu = true }, Modifier.size(36.dp)) { Icon(Icons.Filled.MoreVert, stringResource(R.string.ui_actions_du_flux), Modifier.size(18.dp)) }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (account != null) {
                    Text(
                        account,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_recherche)) },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    onClick = { menu = false; onSearch() }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_informations_du_flux)) },
                    leadingIcon = { Icon(Icons.Filled.Info, null) },
                    onClick = { menu = false; info = true }
                )
                // Marquage groupé du flux : la ligne d'appui long l'ouvre aussi (voir FolderRow).
                // `vm.unreads` est relu **ici** : un popup ne se recompose pas sur les valeurs lues
                // hors de lui — l'entrée restait grisée alors que le flux avait des non-lus.
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_tout_marquer_comme_lu)) },
                    enabled = (vm.unreads[sub.id] ?: 0) > 0,
                    leadingIcon = { Icon(Icons.Filled.DoneAll, null) },
                    onClick = { menu = false; onMarkAllRead() }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_deplacer_vers_un_dossier)) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, null) },
                    onClick = { menu = false; onMove() }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_monter_2)) },
                    enabled = canMoveUp,
                    leadingIcon = { Icon(Icons.Filled.KeyboardArrowUp, null) },
                    onClick = { menu = false; onMoveUp() }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_descendre_2)) },
                    enabled = canMoveDown,
                    leadingIcon = { Icon(Icons.Filled.KeyboardArrowDown, null) },
                    onClick = { menu = false; onMoveDown() }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ui_se_desabonner)) },
                    leadingIcon = { Icon(Icons.Filled.Delete, null) },
                    onClick = { menu = false; onDelete() }
                )
            }
        }
    }
    if (info) FeedInfoDialog(vm, sub.id, sub.title, onDismiss = { info = false })
}
