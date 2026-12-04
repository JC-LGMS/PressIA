// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pressia.data.local.ArticleEntity

/**
 * Écran Favoris : le périmètre affiché est explicite et modifiable, comme celui de la recherche.
 *
 * Deux dimensions sont exposées, parce que les deux sont ambiguës d'elles-mêmes :
 *  - le **jeu de favoris** : les étoiles de PressIA, le tableau « Read later » du compte, ou les deux ;
 *  - le **flux** couvert : tous, un dossier, ou un flux donné.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavorisScreen(vm: PressVM, onOpen: (ArticleEntity) -> Unit, onMenu: () -> Unit, onSearch: (ArticleEntity) -> Unit = {}) {
    val viewMode by vm.viewMode.collectAsState()
    val set by vm.favSet.collectAsState()
    val ctx = LocalContext.current
    var favUnreadOnly by remember { mutableStateOf(false) }
    var showSet by remember { mutableStateOf(false) }
    var showFeed by remember { mutableStateOf(false) }
    // Le flux couvert n'est pas celui du flux principal : les favoris se consultent souvent
    // « tous flux » alors qu'on se trouve dans un dossier précis.
    var feedScope by remember { mutableStateOf(Scope(label = "Tous les articles")) }
    val fav = FavScope(set, feedScope)

    LaunchedEffect(vm.favSet, vm.accounts, vm.loaded) {
        // Tant que les comptes ne sont pas chargés, `favSetAvailable` répond « non » pour un
        // jeu de service : sans ce garde, rouvrir l'application sur Favoris (mort du processus,
        // rotation) remettait le sélecteur sur « Tous les favoris ».
        if (!vm.loaded) return@LaunchedEffect
        // Le jeu choisi perd son compte (déconnexion) : retour aux favoris locaux, sinon la
        // liste resterait vide sans explication.
        if (!vm.favSetAvailable(vm.favSet.value)) vm.setFavSet("all")
    }
    LaunchedEffect(vm.subs, vm.folders) {
        // Le flux ou le dossier choisi peut disparaître (désabonnement, déconnexion d'un compte) :
        // on revient à « tous les flux » au lieu de laisser une liste vide sous une puce qui
        // nomme encore ce périmètre. Même garde que le périmètre principal dans MainActivity.
        val id = feedScope.feedId
        val cat = feedScope.categoryId
        if ((id != null && vm.subs.none { it.id == id }) ||
            (cat != null && vm.folders.none { it.id == cat })
        ) {
            feedScope = Scope(label = "Tous les articles")
        }
    }
    val live = remember(set, feedScope, favUnreadOnly) { vm.streamList(favUnreadOnly, fav) }
    // `null` tant que la première émission n'est pas arrivée : sinon la carte « aucun favori »
    // s'affiche un instant à chaque ouverture ou changement de jeu (même garde que StreamScreen).
    val articlesFlow by live.collectAsState(initial = null)

    val feed = vm.subs.firstOrNull { it.id == feedScope.feedId }
    Scaffold(
        topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            drawerIconFor("starred")?.let {
                            Icon(it, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(8.dp))
                        }
                        if (feed != null) {
                            FeedAvatar(feed, 28)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Favoris", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 19.sp)
                    }
                },
                navigationIcon = { IconButton(onMenu) { Icon(Icons.Filled.Menu, "menu") } },
                actions = {
                    IconButton({
                        val next = !favUnreadOnly
                        favUnreadOnly = next
                        // Même « collant » que le flux principal : réactiver le filtre oublie les lus.
                        if (next) vm.clearKept()
                        toast(ctx, if (next) "Non-lus seuls" else "Tous les favoris, lus inclus")
                    }) {
                        Icon(
                            if (favUnreadOnly) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            if (favUnreadOnly) "afficher aussi les favoris lus" else "ne montrer que les favoris non lus"
                        )
                    }
                    // Pas de périmètre pour la synchronisation, même sur le tableau distant :
                    // c'est toujours une synchro complète (qui inclut le « Read later »).
                    SyncButton(vm, "actualiser les favoris") { vm.sync() }
                },
                // Barre resserrée (54 dp au lieu de 64, voir `ScaffoldWithMenu`) : l'espace
                // entre la barre d'état et le haut du titre tombe à ~19 dp.
                expandedHeight = 54.dp
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Column(Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                FavScopeChip(Icons.Filled.Star, "Favoris : ${favSetLabel(set)}") { showSet = !showSet; if (showSet) showFeed = false }
                if (showSet) {
                    FavScopeChooser(
                        vm = vm,
                        set = set,
                        showSet = true,
                        selectedCategoryId = feedScope.categoryId,
                        selectedFeedId = feedScope.feedId,
                        onPickSet = { vm.setFavSet(it); showSet = false },
                        onPickFeed = { feedScope = it; showFeed = false }
                    )
                }
                Spacer(Modifier.height(4.dp))
                FavScopeChip(Icons.Filled.RssFeed, "Flux : ${feedScope.label}") { showFeed = !showFeed; if (showFeed) showSet = false }
                if (showFeed) {
                    FavScopeChooser(
                        vm = vm,
                        set = set,
                        showSet = false,
                        selectedCategoryId = feedScope.categoryId,
                        selectedFeedId = feedScope.feedId,
                        onPickSet = { vm.setFavSet(it); showSet = false },
                        onPickFeed = { feedScope = it; showFeed = false }
                    )
                }
            }
            val articles = articlesFlow
            when {
                articles == null -> Box(Modifier.fillMaxSize())
                articles.isEmpty() && vm.loaded && !vm.syncing -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        when (set) {
                            "later", "later_ino", "later_fr" ->
                                "Rien dans « ${favSetLabel(set)} » — touchez l'actualisation pour le recharger."
                            "all" -> "Aucun favori dans ce périmètre : ni étoile PressIA, ni article dans « Read later »."
                            else -> "Aucun favori PressIA dans ce périmètre."
                        },
                        modifier = Modifier.padding(24.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                else -> ArticleList(articles, viewMode,
                    // Le balayage de l'article doit suivre CETTE liste, pas le périmètre du flux
                    // principal : un favori absent de ce périmètre n'avait aucun voisin, et le
                    // geste revenait à la liste au lieu de passer au favori suivant.
                    { a -> vm.openArticleWith(articles.map { it.id }); onOpen(a) },
                    vm, showSource = feedScope.feedId == null,
                    // Favoris et « Read later » : le bouton « bas » va toujours tout en bas
                    // directement, sans arrêt à la fin des non-lus.
                    stopAtUnread = false, onSearch = onSearch,
                    // Bas de liste : page suivante, comme la liste du périmètre. Compteur de
                    // pagination **propre aux favoris** : défiler ici n'agrandit plus la liste
                    // du flux principal.
                    onEndReached = { vm.loadMoreStream(articles.size, fav = true) })
            }
        }
    }
}

@Composable
private fun FavScopeChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text(
            label, style = MaterialTheme.typography.bodySmall,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Sélecteur du périmètre affiché, déplié sous le bandeau. Le jeu de favoris offre les deux
 * ensembles plus leur réunion ; le flux couvert utilise le choix de portée commun (mêmes dossiers,
 * même ordre et mêmes icônes que la page Accueil).
 */
@Composable
private fun FavScopeChooser(
    vm: PressVM,
    set: String,
    showSet: Boolean,
    selectedCategoryId: String?,
    selectedFeedId: String?,
    onPickSet: (String) -> Unit,
    onPickFeed: (Scope) -> Unit
) {
    Surface(tonalElevation = 2.dp) {
        if (showSet) {
            Column(Modifier.padding(vertical = 4.dp)) {
                FavChoiceRow("Tous les favoris", set == "all") { onPickSet("all") }
                FavChoiceRow("Favoris PressIA", set == "app") { onPickSet("app") }
                if (vm.hasAccount("feedly")) {
                    FavChoiceRow("À lire plus tard - Feedly", set == "later") { onPickSet("later") }
                }
                if (vm.hasAccount("inoreader")) {
                    FavChoiceRow("À lire plus tard - Inoreader", set == "later_ino") { onPickSet("later_ino") }
                }
                if (vm.hasAccount("freshrss")) {
                    FavChoiceRow("Favoris - FreshRSS", set == "later_fr") { onPickSet("later_fr") }
                }
            }
        } else {
            ScopeChooser(
                vm,
                selectedCategoryId = selectedCategoryId,
                selectedFeedId = selectedFeedId,
                onPick = onPickFeed,
                modifier = Modifier
                    // Hauteur **avant** le défilement : dans l'autre ordre, la limite portait sur
                    // le contenu et le panneau débordait de l'écran sans jamais défiler — les
                    // flux du bas restaient inaccessibles.
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun FavChoiceRow(label: String, selected: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selected) {
            Icon(
                Icons.Filled.Check, null, Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            label, style = MaterialTheme.typography.bodySmall,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
        )
    }
}
