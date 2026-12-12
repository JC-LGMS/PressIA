// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
@file:OptIn(coil.annotation.ExperimentalCoilApi::class)

package com.pressia.ui
import androidx.compose.ui.res.stringResource

import com.pressia.R

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import com.pressia.data.FailedImage
import com.pressia.data.local.ArticleEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Recherche avec portée explicite : la portée est affichée en permanence et élargissable à la
 * demande (Tous les articles / un dossier / un flux), indépendante de la portée du flux principal.
 *
 * L'état (requête, portée, option « texte », résultats) vit dans [PressVM] : il survit donc à
 * l'ouverture d'un article ou au passage par une autre page, et ne disparaît qu'à la fermeture de
 * l'application. Seuls un changement de portée ou de l'option effacent les résultats, qui ne
 * correspondraient plus à ce qui est affiché.
 */
@Composable
fun SearchScreen(vm: PressVM, onOpen: (ArticleEntity) -> Unit, onSearch: (ArticleEntity) -> Unit = {}) {
    val ctx = LocalContext.current
    var showScope by remember { mutableStateOf(false) }
    // Modale de règle : elle fige la requête, la portée et l'option « texte » de la recherche
    // en cours (modifier la recherche derrière une modale n'est pas possible).
    var showRule by remember { mutableStateOf(false) }
    // Même vue que les listes (compacte / liste / carte / magazine) : la recherche est une liste
    // d'articles comme les autres, elle suit le réglage d'affichage.
    val viewMode by vm.viewMode.collectAsState()
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    // Première portée : celle du flux affiché (ensuite la recherche garde la sienne).
    LaunchedEffect(Unit) { vm.initSearchScope() }
    // Page ouverte sur une recherche vide : champ actif et clavier ouvert. Le champ doit être
    // composé et attaché avant de réclamer le focus, d'où le court délai.
    LaunchedEffect(Unit) {
        if (vm.searchQuery.isBlank()) {
            delay(150)
            focus.requestFocus()
            keyboard?.show()
        }
    }

    Column(
        Modifier.fillMaxSize()
            .padding(top = 4.dp, bottom = 8.dp)
    ) {
        // Les contrôles gardent la marge de 16 dp ; la liste de résultats, elle, occupe toute la
        // largeur (ses lignes portent déjà leurs marges) : ses bordures et son ascenseur tombent
        // au même endroit que sur « Tous les articles ».
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            OutlinedTextField(
                vm.searchQuery, { vm.searchQuery = it },
                Modifier.fillMaxWidth().focusRequester(focus),
                label = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                // Croix rouge : efface la requête et rend le clavier, pour repartir d'une recherche
                // neuve sans se battre avec le champ.
                trailingIcon = {
                    if (vm.searchQuery.isNotEmpty()) {
                        IconButton({
                            vm.clearSearch()
                            focus.requestFocus()
                            keyboard?.show()
                        }) { Icon(Icons.Filled.Clear, stringResource(R.string.ui_effacer_la_recherche), tint = MaterialTheme.colorScheme.error) }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide(); vm.runSearch() })
            )
            Spacer(Modifier.height(6.dp))

            // Portée courante, visible et modifiable.
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { showScope = !showScope }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (vm.searchScope.feedId != null) Icons.Filled.RssFeed else Icons.Filled.FolderOpen,
                    null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.search_scope, vm.searchScope.labelInApp()), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        stringResource(R.string.search_widen),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    if (showScope) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    stringResource(R.string.search_widen_action), tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (showScope) {
                // Le panneau peut lister des dizaines de dossiers et de flux : il défile tout seul
                // et se borne en hauteur, sinon le bouton « Chercher » et les résultats sortaient
                // de l'écran (l'écran, lui, n'était pas défilant). Ordre et icônes de la page
                // Accueil (dossiers puis leurs flux, favicons) : mêmes repères que la navigation.
                ScopeChooser(
                    vm,
                    selectedCategoryId = vm.searchScope.categoryId,
                    selectedFeedId = vm.searchScope.feedId,
                    // Choisir une portée referme la liste et relance la recherche en cours : les
                    // résultats affichés étaient ceux de l'ancienne portée, les garder serait faux.
                    onPick = {
                        vm.selectSearchScope(it)
                        showScope = false
                        if (vm.searchQuery.trim().length >= 2) {
                            keyboard?.hide()
                            vm.runSearch()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(6.dp))
            // Modification d'une règle : on est bien sur l'écran Recherche, avec ses critères ; le
            // bouton « Règle » enregistre la version modifiée.
            vm.editingRule?.let { editing ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.search_modified_rule, editing.name),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { vm.cancelRuleEdit() }) { Text(stringResource(R.string.ui_annuler)) }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    { keyboard?.hide(); vm.runSearch() },
                    enabled = vm.searchQuery.trim().length >= 2 && !vm.searchLoading
                ) { Text(stringResource(R.string.ui_chercher)) }
                if (vm.searchLoading) {
                    Spacer(Modifier.width(10.dp))
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                }
                Spacer(Modifier.width(8.dp))
                // Recherche sur le titre par défaut : le texte intégral (contenu de l'article) est une
                // option, il ramenait beaucoup de résultats hors sujet quand il était systématique.
                Row(
                    Modifier.weight(1f).clip(MaterialTheme.shapes.small)
                        .clickable { vm.setSearchBody(!vm.searchWithBody) }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Switch(checked = vm.searchWithBody, onCheckedChange = { vm.setSearchBody(it) })
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text(stringResource(R.string.ui_inclure_le_texte), style = MaterialTheme.typography.labelLarge)
                        Text(
                            if (vm.searchWithBody) stringResource(R.string.search_title_body) else stringResource(R.string.search_title_only),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                // Règle : enregistre la recherche en cours (mots-clés, portée, option « texte »)...
                TextButton(
                    onClick = { showRule = true },
                    enabled = vm.searchQuery.trim().length >= 2
                ) {
                    Icon(Icons.Filled.Rule, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(if (vm.editingRule != null) R.string.ui_enregistrer else R.string.search_rule_button))
                }
            }
            if (vm.searchRan) {
                // Une seule action à cet endroit, en icône : marquer tous les résultats lus, puis —
                // comme le bouton de la barre des listes — annuler ce marquage. L'annulation
                // s'affiche si elle vient de cet écran (`origin = "search"`) ou si tous ses
                // identifiants sont des résultats affichés (menu d'appui long) : un marquage fait
                // ailleurs ne se confond pas avec celui-ci, même avec l'œil « non-lus » actif.
                val shown = remember(vm.searchResults) { vm.searchResults.mapTo(HashSet()) { it.id } }
                val offer = vm.undoOffer?.takeIf { o ->
                    o.origin == "search" || (o.ids.isNotEmpty() && o.ids.all { it in shown })
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    // Nombre **total** de résultats (COUNT sur le même prédicat), alors que la liste
                    // continue de se charger par pages de 200 au défilement : le compteur ne bouge
                    // donc plus quand une page arrive.
                    val resultCount = maxOf(vm.searchTotal, vm.searchResults.size)
                    Text(
                        when (resultCount) {
                            0 -> stringResource(R.string.search_results_zero, vm.searchScope.labelInApp())
                            1 -> stringResource(R.string.search_results_one, resultCount, vm.searchScope.labelInApp())
                            else -> stringResource(R.string.search_results_many, resultCount, vm.searchScope.labelInApp())
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    // Œil : ne montrer que les non-lus (les lus restent accessibles d'un appui).
                    IconButton({
                        vm.showOnlyUnread(!vm.searchUnreadOnly)
                        toast(ctx, ctx.getString(if (vm.searchUnreadOnly) R.string.search_unread_only_toast else R.string.search_all_results_toast))
                    }) {
                        Icon(
                            if (vm.searchUnreadOnly) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            if (vm.searchUnreadOnly) stringResource(R.string.search_show_read_results)
                            else stringResource(R.string.search_only_unread_results)
                        )
                    }
                    when {
                        offer != null -> IconButton({ vm.undoMarkRead() }) {
                            Icon(
                                Icons.AutoMirrored.Filled.Undo,
                                stringResource(R.string.search_undo_label, offer.label)
                            )
                        }
                        vm.searchResults.any { it.unread } -> IconButton(
                            { vm.markAllSearchRead() }, enabled = !vm.syncing
                        ) {
                            Icon(Icons.Filled.DoneAll, stringResource(R.string.ui_marquer_tous_les_resultats_lus))
                        }
                    }
                }
            }
        }
        // Les résultats occupent la place restante : sous `ArticleList` (une LazyColumn
        // `fillMaxSize`) une hauteur quasi nulle ne laissait voir que deux ou trois lignes,
        // comme si la recherche s'arrêtait là. La clé [PressVM.searchEpoch] reconstruit la liste
        // à chaque nouvelle recherche : on repart donc en haut des résultats.
        Box(Modifier.weight(1f).fillMaxWidth()) {
            key(vm.searchEpoch) {
                ArticleList(
                    vm.searchResults, viewMode,
                    // Le balayage de l'article suit les RÉSULTATS : un article trouvé hors du
                    // périmètre du flux n'avait aucun voisin et le geste revenait à la liste.
                    { a -> vm.openArticleWith(vm.searchResults.map { it.id }); onOpen(a) },
                    vm,
                    showSource = vm.searchScope.feedId == null,
                    onSearch = onSearch,
                    onEndReached = { vm.loadMoreSearch() }
                )
            }
        }
        if (showRule) {
            RuleDialog(
                vm.editingRule, vm.searchQuery, vm.searchScope, vm.searchWithBody,
                onDismiss = { showRule = false },
                onSave = { rule ->
                    vm.saveRule(rule)
                    showRule = false
                    toast(ctx, ctx.getString(R.string.search_rule_saved, rule.name))
                }
            )
        }
    }
}

/**
 * Déduplication.
 *
 * Deux corrections par rapport à la version précédente :
 *  - **aucun scan au démarrage**. L'analyse se lance sur le bouton, sinon l'ouverture de l'écran
 *    déclenchait une requête lourde en arrière-plan et l'écran paraissait vide sans raison ;
 *  - **un seul bouton d'action**, « Tout marquer lu sauf le + récent ». Chaque groupe gardait son
 *    bouton, ce qui multipliait des actions identiques sur une longue liste.
 */
@Composable
fun DedupScreen(vm: PressVM, onOpen: (ArticleEntity) -> Unit) {
    DisposableEffect(Unit) {
        vm.dupsActive = true
        onDispose { vm.dupsActive = false }
    }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val feeds = remember(vm.subs) { vm.subs.associateBy { it.id } }
    // Titre vide = entrée sans titre (la base ne porte plus de libellé) : le libellé d'affichage
    // est résolu ici.
    val untitledText = stringResource(R.string.untitled)
    val totalDup = vm.dups.sumOf { it.size - 1 }
    // Balayage de l'article : la liste des doublons affichés, dans l'ordre de l'écran (une
    // retombée est souvent hors du périmètre du flux principal — sans voisins, le geste revenait
    // aussitôt à la liste).
    val dupIds = remember(vm.dups) { vm.dups.flatten().map { it.id } }
    // Analyse en cours : le bouton se désactive et affiche un spinner tant que le scan n'est pas
    // fini (sans cela, deux appuis lançaient deux analyses concurrentes).
    var scanning by remember { mutableStateOf(false) }

    // Liste paresseuse : le scan couvre **tous** les non lus (plus de plafond sur les groupes),
    // une colonne qui composerait toutes les cartes d'un coup peinerait sur une grosse base.
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    {
                        if (scanning) return@Button
                        scanning = true
                        scope.launch {
                            try {
                                vm.loadDupsNow()
                                toast(ctx, ctx.getString(R.string.ui_recherche_de_doublons_terminee))
                            } finally {
                                scanning = false
                            }
                        }
                    },
                    enabled = !vm.syncing && !scanning
                ) {
                    if (scanning) {
                        CircularProgressIndicator(
                            Modifier.size(16.dp), strokeWidth = 2.dp,
                            color = LocalContentColor.current
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        when {
                            scanning -> stringResource(R.string.search_scanning)
                            vm.dupScanned -> stringResource(R.string.search_rescan)
                            else -> stringResource(R.string.dedup_search)
                        }
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    if (!vm.dupScanned) stringResource(R.string.search_scan_pending)
                    else if (totalDup > 0) stringResource(if (totalDup > 1) R.string.dedup_count_many else R.string.dedup_count_one, totalDup)
                    else stringResource(R.string.search_no_duplicates),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
        if (totalDup > 0) {
            item {
                OutlinedButton(
                    {
                        scope.launch {
                            vm.markAllDupsRead()
                            toast(ctx, ctx.getString(R.string.dedup_marked_read, totalDup))
                        }
                    },
                    enabled = !vm.syncing,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.ui_tout_marquer_lu_sauf_le_recent)) }
                Spacer(Modifier.height(4.dp))
            }
        }
        // Annulation du marquage groupé : une fois les doublons marqués lus, il n'y en a plus à
        // l'écran et la pastille du bas s'efface au bout de quelques secondes. Cet écran n'a pas
        // le bouton d'annulation de la barre des listes d'articles : sans ce bouton, l'annulation
        // devenait inatteignable.
        vm.undoOffer?.takeIf { it.origin == "dedup" }?.let { o ->
            item(key = "undo") {
                TextButton({ vm.undoMarkRead() }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.search_undo, o.label))
                }
                Spacer(Modifier.height(4.dp))
            }
        }
        // Clé = premier article du groupe (unique : un article n'appartient qu'à un groupe).
        // Sans clé, Compose appariait par position et un nouveau scan réutilisait l'état d'une
        // carte pour un autre sujet.
        items(vm.dups, key = { it.first().id }) { group ->
            Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        stringResource(R.string.search_group_count, group.size),
                        style = MaterialTheme.typography.titleSmall
                    )
                    group.forEach { a ->
                        val newest = a.id == group.firstOrNull()?.id
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                Modifier.weight(1f).clickable {
                                    vm.openArticleWith(dupIds); onOpen(a)
                                }
                            ) {
                                Text(
                                    com.pressia.data.remote.cleanTitle(a.title).ifBlank { untitledText }.take(60),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (newest) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    "${prettyFeedTitle(feeds[a.feedId]?.title ?: a.feedTitle.takeIf { it.isNotBlank() } ?: feeds[a.feedId]?.id)} · " +
                                        "${fmtDay(a.published, androidx.compose.ui.platform.LocalConfiguration.current.locales[0])} · ${fmtTime(a.published, androidx.compose.ui.platform.LocalConfiguration.current.locales[0])}" +
                                        if (newest) " · " + stringResource(R.string.search_latest) else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!newest) {
                                IconButton({
                                    // setRead(id, unread) : false = marquer comme lu.
                                    scope.launch { vm.setRead(a.id, false) }
                                }) {
                                    Icon(
                                        Icons.Filled.RadioButtonUnchecked, stringResource(R.string.desc_mark_read),
                                        tint = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (vm.dupScanned && vm.dups.isEmpty()) {
            item {
                Text(stringResource(R.string.ui_aucun_doublon_detecte), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    LazyListPositionIndicator(
        listState,
        Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = ScrollBarInset)
    )
    }
}

/**
 * Détail d'une synchronisation incomplète (bouton « Voir le détail » du bandeau de fin de
 * synchro) : les **comptes en échec** (quota, délai d'attente) puis les **images non
 * récupérées** (flux, article, cause, adresse — touchée, elle est copiée). Une seule modale pour
 * les deux cas : ils peuvent tomber ensemble, et deux fenêtres l'une sur l'autre se liraient mal.
 * Liste défilante bornée en hauteur avec son indicateur. Même carte que les autres dialogues.
 */
@Composable
fun SyncDetailDialog(
    accounts: List<Pair<String, String>>,
    images: List<FailedImage>,
    onDismiss: () -> Unit
) {
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // Confirmation dans la modale : elle est une fenêtre à part, le toast de l'application
    // resterait derrière.
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) { if (copied) { delay(2000); copied = false } }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Card {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.ui_detail_de_la_synchronisation), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.sync_detail_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(Modifier.heightIn(max = 360.dp)) {
                    LazyColumn(Modifier.fillMaxWidth(), state = listState) {
                        if (accounts.isNotEmpty()) {
                            item(key = "titre-comptes") {
                                SectionTitle(stringResource(R.string.sync_detail_accounts, accounts.size))
                            }
                            items(accounts) { (label, message) ->
                                Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(message, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        if (images.isNotEmpty()) {
                            item(key = "titre-images") {
                                SectionTitle(stringResource(R.string.sync_detail_images, images.size))
                            }
                            items(images, key = { it.url }) { img ->
                                Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                    Text(
                                        img.feed,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        img.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "${img.cause} · ",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                            maxLines = 1
                                        )
                                        Text(
                                            img.url,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).clickable {
                                                clipboard.setText(androidx.compose.ui.text.AnnotatedString(img.url))
                                                copied = true
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    LazyListPositionIndicator(
                        listState,
                        Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = ScrollBarInset).padding(vertical = 2.dp)
                    )
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (copied) stringResource(R.string.ui_adresse_copiee) else "",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onDismiss) { Text(stringResource(R.string.ui_fermer)) }
                }
            }
        }
    }
}

