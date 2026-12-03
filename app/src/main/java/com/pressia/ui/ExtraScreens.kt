@file:OptIn(coil.annotation.ExperimentalCoilApi::class)

package com.pressia.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.roundToInt
import com.pressia.data.FailedImage
import com.pressia.data.FeedSort
import com.pressia.data.MAX_BACKUP_BYTES
import com.pressia.data.MAX_OPML_BYTES
import com.pressia.data.Sections
import com.pressia.data.StatsPeriod
import com.pressia.data.dayLabelShort
import com.pressia.data.exportJson
import com.pressia.data.fmtDuration
import com.pressia.data.importJson
import com.pressia.data.markBackupPoint
import com.pressia.data.local.ArticleEntity
import com.pressia.data.local.Prefs
import com.pressia.data.readCapped
import com.pressia.data.sortFeeds
import com.pressia.ui.theme.toHex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)
    ) {
        OutlinedTextField(
            vm.searchQuery, { vm.searchQuery = it },
            Modifier.fillMaxWidth().focusRequester(focus),
            label = { Text("Rechercher…") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            // Croix rouge : efface la requête et rend le clavier, pour repartir d'une recherche
            // neuve sans se battre avec le champ.
            trailingIcon = {
                if (vm.searchQuery.isNotEmpty()) {
                    IconButton({
                        vm.clearSearch()
                        focus.requestFocus()
                        keyboard?.show()
                    }) { Icon(Icons.Filled.Clear, "effacer la recherche", tint = MaterialTheme.colorScheme.error) }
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
                Text("Portée : ${vm.searchScope.label}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Touchez pour élargir la recherche",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                if (showScope) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                "élargir la portée", tint = MaterialTheme.colorScheme.onSurfaceVariant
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
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Button(
                { keyboard?.hide(); vm.runSearch() },
                enabled = vm.searchQuery.trim().length >= 2 && !vm.searchLoading
            ) { Text("Chercher") }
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
                    Text("Inclure le texte", style = MaterialTheme.typography.labelLarge)
                    Text(
                        if (vm.searchWithBody) "titre + texte" else "titre seul",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (vm.searchRan) {
            // Une seule action à cet endroit, en icône : marquer tous les résultats lus, puis —
            // comme le bouton de la barre des listes — annuler ce marquage. L'annulation
            // s'affiche si elle vient de cet écran (`origin = "search"`) ou si tous ses
            // identifiants sont des résultats affichés (menu d'appui long) : un marquage fait
            // ailleurs ne se confond pas avec celui-ci, même avec l'œil « non-lus » actif.
            val shown = remember(vm.searchResults) { vm.searchResults.mapTo(HashSet()) { it.id } }
            val offer = vm.undoOffer?.takeIf { o -> o.origin == "search" || o.ids.all { it in shown } }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // Résultats paginés (200 par page, la suite au défilement) : tant que la dernière
                // page n'est pas atteinte, le compteur le dit au lieu de laisser croire que la
                // liste s'arrête là.
                Text(
                    (if (vm.searchDone) "${vm.searchResults.size} résultat(s)"
                    else "${vm.searchResults.size}+ résultat(s), faites défiler") +
                        " · ${vm.searchScope.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                // Œil : ne montrer que les non-lus (les lus restent accessibles d'un appui).
                IconButton({
                    vm.showOnlyUnread(!vm.searchUnreadOnly)
                    toast(ctx, if (vm.searchUnreadOnly) "Seulement les non-lus" else "Tous les résultats")
                }) {
                    Icon(
                        if (vm.searchUnreadOnly) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        if (vm.searchUnreadOnly) "afficher aussi les résultats lus"
                        else "ne montrer que les résultats non lus"
                    )
                }
                when {
                    offer != null -> IconButton({ vm.undoMarkRead() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            "annuler le marquage (${offer.label})"
                        )
                    }
                    vm.searchResults.any { it.unread } -> IconButton(
                        { vm.markAllSearchRead() }, enabled = !vm.syncing
                    ) {
                        Icon(Icons.Filled.DoneAll, "marquer tous les résultats lus")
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
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    {
                        if (scanning) return@Button
                        scanning = true
                        scope.launch {
                            try {
                                vm.loadDupsNow()
                                toast(ctx, "Recherche de doublons terminée")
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
                            scanning -> "Recherche…"
                            vm.dupScanned -> "Re-scanner"
                            else -> "Rechercher les doublons"
                        }
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    if (!vm.dupScanned) "analyse à lancer"
                    else if (totalDup > 0) "$totalDup doublon${if (totalDup > 1) "s" else ""}"
                    else "aucun doublon",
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
                            toast(ctx, "$totalDup doublon(s) marqué(s) lus")
                        }
                    },
                    enabled = !vm.syncing,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Tout marquer lu sauf le + récent") }
                Spacer(Modifier.height(4.dp))
            }
        }
        // Annulation du marquage groupé : une fois les doublons marqués lus, il n'y en a plus à
        // l'écran et la pastille du bas s'efface au bout de quelques secondes. Cet écran n'a pas
        // le bouton d'annulation de la barre des listes d'articles : sans ce bouton, l'annulation
        // devenait inatteignable.
        vm.undoOffer?.takeIf { it.origin == "dedup" }?.let { o ->
            item {
                TextButton({ vm.undoMarkRead() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Annuler — ${o.label}")
                }
                Spacer(Modifier.height(4.dp))
            }
        }
        items(vm.dups) { group ->
            Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        "${group.size} articles pour le même sujet",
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
                                    com.pressia.data.remote.cleanTitle(a.title).take(60), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (newest) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    "${prettyFeedTitle(feeds[a.feedId]?.title ?: a.feedTitle.takeIf { it.isNotBlank() } ?: feeds[a.feedId]?.id)} · " +
                                        "${fmtDay(a.published)} · ${fmtTime(a.published)}" +
                                        if (newest) " · le plus récent" else "",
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
                                        Icons.Filled.RadioButtonUnchecked, "marquer lu",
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
                Text("Aucun doublon détecté.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Stats de lecture : périodes (jour / 7 j / 30 j / tout / année), temps par flux trié, ouvertures par jour. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(vm: PressVM) {
    var period by remember { mutableStateOf(StatsPeriod.WEEK) }
    var year by remember { mutableIntStateOf(0) }
    var sort by remember { mutableStateOf(FeedSort.TIME_DESC) }
    var confirmReset by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(period, year) { vm.loadStats(period, year) }
    val s = vm.stats
    val years = vm.statsYears
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.padding(16.dp).verticalScroll(scroll).fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatsPeriod.entries.forEach { p ->
                FilterChip(period == p && year == 0, { period = p; year = 0 }, { Text(p.label) })
            }
        }
        if (years.size > 1) {
            Text("Par année", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                years.take(6).forEach { y ->
                    FilterChip(year == y, { year = if (year == y) 0 else y }, { Text("$y") })
                }
            }
        }
        if (s == null) { CircularProgressIndicator(); return@Column }
        val rangeLabel = when {
            year > 0 -> "année $year"
            period == StatsPeriod.ALL -> "depuis le début"
            else -> period.label.lowercase()
        }
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(fmtDuration(s.totalSeconds), style = MaterialTheme.typography.displaySmall)
                Text("temps de lecture cumulé ($rangeLabel)")
                Text(
                    "Moyenne : ${fmtDuration(s.avgSeconds)} par article ouvert",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Compté au premier plan seulement : le temps passé dans Chrome ou l'écran
                // éteint ne gonfle pas le total (voir ArticleScreen).
                Text(
                    "Seul le temps passé sur l'article, application au premier plan, est compté : " +
                        "ouvrir l'article dans Chrome met le chronomètre en pause.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("${s.totalOpens}", "articles ouverts", Modifier.weight(1f))
            StatCard("${s.readWithoutOpening}", "passés en lu sans ouvrir", Modifier.weight(1f))
        }
        if (s.perCategory.isNotEmpty()) {
            Text("Temps par dossier", style = MaterialTheme.typography.titleMedium)
            val maxCat = s.perCategory.maxOfOrNull { it.second } ?: 1
            s.perCategory.forEach { (label, secs) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(fmtDuration(secs))
                }
                LinearProgressIndicator(
                    progress = { (secs.toFloat() / maxCat).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (s.perFeed.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Temps par flux", style = MaterialTheme.typography.titleMedium)
            }
            // Un seul bouton par grandeur : recliquer inverse le sens de tri et la flèche.
            val sortByTime = sort == FeedSort.TIME_DESC || sort == FeedSort.TIME_ASC
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = sortByTime,
                    onClick = { sort = if (sort == FeedSort.TIME_DESC) FeedSort.TIME_ASC else FeedSort.TIME_DESC },
                    label = { Text(if (sort == FeedSort.TIME_ASC) FeedSort.TIME_ASC.label else FeedSort.TIME_DESC.label) }
                )
                FilterChip(
                    selected = !sortByTime,
                    onClick = { sort = if (sort == FeedSort.OPENS_DESC) FeedSort.OPENS_ASC else FeedSort.OPENS_DESC },
                    label = { Text(if (sort == FeedSort.OPENS_ASC) FeedSort.OPENS_ASC.label else FeedSort.OPENS_DESC.label) }
                )
            }
            val sorted = sortFeeds(s.perFeed, sort)
            val maxFeed = sorted.maxOfOrNull { it.second.first }?.coerceAtLeast(1) ?: 1
            sorted.forEach { (label, v) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(prettyFeedTitle(label).take(40), modifier = Modifier.weight(1f), maxLines = 1)
                    Text("${fmtDuration(v.first)} · ${v.second} ouv.")
                }
                LinearProgressIndicator(
                    progress = { (v.first.toFloat() / maxFeed).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        val totalEx = s.readabilityOk + s.readabilityKo
        if (totalEx > 0) {
            Text("Extraction des articles (Readability)", style = MaterialTheme.typography.titleMedium)
            Text(
                "${s.readabilityOk} ${if (s.readabilityOk > 1) "réussites" else "réussite"} · " +
                    "${s.readabilityKo} ${if (s.readabilityKo > 1) "blocages" else "blocage"} " +
                    "(paywall, anti-robot, cookies, page JavaScript) " +
                    "— ${s.readabilityOk * 100 / totalEx} % du temps",
                style = MaterialTheme.typography.bodySmall
            )
        }
        // Détail journalier utile sur les courtes périodes seulement : inutile (et trompeur)
        // sur « depuis le début » ou une année entière.
        val showPerDay = year == 0 && (period == StatsPeriod.DAY || period == StatsPeriod.WEEK || period == StatsPeriod.MONTH)
        if (s.perDay.isNotEmpty() && showPerDay) {
            Text("Ouvertures par jour", style = MaterialTheme.typography.titleMedium)
            val max = s.perDay.maxOfOrNull { it.second } ?: 1
            s.perDay.takeLast(31).forEach { (day, c) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        dayLabelShort(day), fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(76.dp), maxLines = 1
                    )
                    LinearProgressIndicator(
                        progress = { c.toFloat() / max },
                        modifier = Modifier.weight(1f).height(10.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("$c", fontSize = 12.sp, modifier = Modifier.width(28.dp), maxLines = 1)
                }
            }
        }
        // Les traces de lecture ne partent plus avec un flux ou un compte supprimé : c'est donc
        // à l'utilisateur de décider quand les statistiques repartent de zéro. Confirmation
        // obligatoire, la remise à zéro étant irréversible.
        HorizontalDivider(Modifier.padding(top = 8.dp))
        OutlinedButton({ confirmReset = true }, Modifier.fillMaxWidth()) {
            Text("Remettre les statistiques à zéro")
        }
        }
        ColumnPositionIndicator(scroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = 2.dp))
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Remettre les statistiques à zéro ?") },
            text = {
                Text(
                    "Temps de lecture cumulé, articles ouverts, réussites d'extraction : tout " +
                        "repart de maintenant. Vos articles, leurs états lus/non lus, vos favoris " +
                        "et vos réglages ne sont pas touchés."
                )
            },
            confirmButton = {
                TextButton({
                    confirmReset = false
                    scope.launch {
                        // Non annulable : quitter l'écran pendant l'opération laissait les
                        // évènements effacés sans la borne `STATS_SINCE` (compteurs incohérents).
                        withContext(NonCancellable) { vm.repo.resetStats() }
                        vm.loadStats(period, year)
                    }
                }) { Text("Remettre à zéro", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ confirmReset = false }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun StatCard(value: String, label: String, mod: Modifier) {
    Card(mod) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/**
 * Liste déroulante de choix d'action (raccourci, glissement) : affiche le libellé courant,
 * ouvre la liste au toucher. Remplace les rangées de pastilles, illisibles dès qu'il y a
 * plus de quatre choix.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionDropDown(
    options: List<Pair<String, String>>,
    selected: String,
    label: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = options.firstOrNull { it.first == selected }?.second ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { (id, l) ->
                DropdownMenuItem(
                    text = { Text(l) },
                    onClick = { expanded = false; onSelect(id) }
                )
            }
        }
    }
}

/** Choix radio d'une source de favicons (même motif que le mode d'envoi Instapaper). */
@Composable
private fun FaviconSourceRow(
    selected: Boolean,
    title: String,
    help: String,
    refreshing: Boolean,
    onSelect: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onSelect, enabled = !refreshing).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onSelect, enabled = !refreshing)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(help, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Séparateur de section des Réglages : filet discret puis titre coloré, pour regrouper les
 * options par usage plutôt que de les aligner en un seul bloc. Le premier titre de l'écran se
 * passe du filet (la barre du haut fait déjà la séparation) — voir [first].
 */
@Composable
private fun SettingsSection(title: String, first: Boolean = false) {
    if (!first) HorizontalDivider(Modifier.padding(top = 4.dp))
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

/**
 * Encadre un réglage — son libellé, son option et son explication — d'un fin liseré.
 *
 * Les Réglages sont une longue suite de lignes de texte : sans bordure, un interrupteur se lit
 * avec le paragraphe du dessus ou du dessous. Chaque boîte isole une option et ce qu'elle change.
 */
@Composable
private fun SettingBox(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content
    )
}

/**
 * Luminosité ambiante lue par le capteur, affichée sous le seuil du mode automatique : elle
 * permet de choisir un seuil en connaissance de cause (pièce sombre, bureau, extérieur).
 */
@Composable
private fun CurrentLuxText() {
    val ctx = LocalContext.current
    val manager = remember(ctx) { ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager }
    val sensor = remember(manager) { manager?.getDefaultSensor(Sensor.TYPE_LIGHT) }
    var lux by remember { mutableStateOf<Float?>(null) }
    if (sensor != null) {
        DisposableEffect(manager, sensor) {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    lux = event.values.firstOrNull()
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            manager?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
            onDispose { manager?.unregisterListener(listener) }
        }
    }
    Text(
        when {
            sensor == null -> "Luminosité actuelle : pas de capteur sur cet appareil"
            lux == null -> "Luminosité actuelle : mesure…"
            else -> "Luminosité actuelle : ${(lux ?: 0f).roundToInt()} lux"
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}


/** Réglages façon Press + sync. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: PressVM) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var night by remember { mutableStateOf("dark") }
    var lightThreshold by remember { mutableStateOf(1) }
    var lightDelay by remember { mutableStateOf(Prefs.LIGHT_DELAY_DEFAULT) }
    var accent by remember { mutableStateOf("red") }
    var bg by remember { mutableStateOf("default") }
    var home by remember { mutableStateOf("subs") }
    var viewMode by remember { mutableStateOf("list") }
    var compactThreeLines by remember { mutableStateOf(false) }
    var trailing by remember { mutableStateOf("read") }
    var swipe by remember { mutableStateOf("star") }
    var swipeRight by remember { mutableStateOf("read") }
    var articleActions by remember { mutableStateOf(parseArticleActions(ARTICLE_ACTIONS_DEFAULT)) }
    var fontSize by remember { mutableStateOf(16) }
    var articleTitle by remember { mutableStateOf(19) }
    var titleFont by remember { mutableStateOf(16) }
    var dateFont by remember { mutableStateOf(12) }
    var wifiOnly by remember { mutableStateOf(true) }
    var maxItems by remember { mutableStateOf(1000) }
    var historyMonths by remember { mutableStateOf(Prefs.HISTORY_MONTHS_DEFAULT) }
    var faviconSource by remember { mutableStateOf(com.pressia.data.FAVICON_SOURCE_AGGREGATOR) }
    var imagesOffline by remember { mutableStateOf(true) }
    var interval by remember { mutableStateOf(Prefs.SYNC_INTERVAL_DEFAULT) }
    var openMode by remember { mutableStateOf("internal") }
    var mergeFolders by remember { mutableStateOf(true) }
    var readabilitySticky by remember { mutableStateOf(false) }
    var doubleTap by remember { mutableStateOf(Prefs.DOUBLE_TAP_DEFAULT) }
    var artSwipeLeft by remember { mutableStateOf(Prefs.ARTICLE_SWIPE_LEFT_DEFAULT) }
    var artSwipeRight by remember { mutableStateOf(Prefs.ARTICLE_SWIPE_RIGHT_DEFAULT) }
    var artSwipeUp by remember { mutableStateOf(Prefs.ARTICLE_SWIPE_UP_DEFAULT) }
    var artSwipeDown by remember { mutableStateOf(Prefs.ARTICLE_SWIPE_DOWN_DEFAULT) }
    var drawerScale by remember { mutableStateOf(100) }
    var homeScale by remember { mutableStateOf(100) }
    var syncOnLaunch by remember { mutableStateOf(true) }
    var backgroundSyncHours by remember { mutableStateOf(0) }
    var feedlyKeepUnread by remember { mutableStateOf(true) }
    var showAccentPicker by remember { mutableStateOf(false) }
    var showBgPicker by remember { mutableStateOf(false) }
    var cacheInfo by remember { mutableStateOf("calcul…") }
    var cacheDetail by remember { mutableStateOf("") }
    var showArticleActions by remember { mutableStateOf(false) }

    suspend fun refreshCacheInfo() {
        // Une seule mesure pour le total et le détail (deux listings de la base avant).
        val b = vm.repo.cacheBreakdown()
        cacheInfo = vm.repo.cacheInfo(b)
        cacheDetail = vm.repo.cacheDetail(b)
    }

    /**
     * (Re)charge l'état local de l'écran depuis les réglages enregistrés. Indispensable après un
     * import : sans cela les valeurs importées ne s'affichent pas, et la première modification
     * utilisateur réécrirait par-dessus l'import avec les anciennes valeurs.
     */
    suspend fun reloadFromPrefs() {
        // Un seul instantané : relire DataStore clé par clé (35 collectes) à chaque ouverture
        // était du travail perdu, le fichier entier arrive de toute façon d'un bloc.
        val d = runCatching { vm.repo.prefs.data.first() }.getOrNull()
        fun <T> get(k: androidx.datastore.preferences.core.Preferences.Key<T>, def: T): T = d?.get(k) ?: def
        night = get(Prefs.NIGHT_THEME, "dark"); accent = get(Prefs.ACCENT, "red"); bg = get(Prefs.BG, "default"); home = get(Prefs.HOME_SCREEN, "subs")
        lightThreshold = get(Prefs.LIGHT_THRESHOLD, 1)
        lightDelay = get(Prefs.LIGHT_DELAY, Prefs.LIGHT_DELAY_DEFAULT)
        viewMode = get(Prefs.VIEW_MODE, "list"); trailing = get(Prefs.TRAILING_ACTION, "read")
        compactThreeLines = get(Prefs.COMPACT_THREE_LINES, false)
        swipe = get(Prefs.SWIPE_ACTION, "star")
        swipeRight = get(Prefs.SWIPE_RIGHT_ACTION, "read")
        articleActions = parseArticleActions(get(Prefs.ARTICLE_ACTIONS, ARTICLE_ACTIONS_DEFAULT))
        fontSize = get(Prefs.FONT_SIZE, 16); articleTitle = get(Prefs.ARTICLE_TITLE_SIZE, 19)
        titleFont = get(Prefs.TITLE_FONT_SIZE, 16)
        dateFont = get(Prefs.DATE_FONT_SIZE, 12)
        wifiOnly = get(Prefs.WIFI_ONLY, true); maxItems = get(Prefs.MAX_ITEMS, 1000)
        historyMonths = get(Prefs.HISTORY_MONTHS, Prefs.HISTORY_MONTHS_DEFAULT)
        faviconSource = get(Prefs.FAVICON_SOURCE, com.pressia.data.FAVICON_SOURCE_AGGREGATOR)
        imagesOffline = get(Prefs.IMAGES_OFFLINE, true); interval = get(Prefs.SYNC_INTERVAL_MIN, Prefs.SYNC_INTERVAL_DEFAULT)
        openMode = get(Prefs.OPEN_MODE, "internal"); mergeFolders = get(Prefs.MERGE_FOLDERS, true)
        readabilitySticky = get(Prefs.READABILITY_STICKY, false)
        doubleTap = get(Prefs.DOUBLE_TAP_ACTION, Prefs.DOUBLE_TAP_DEFAULT)
        artSwipeLeft = get(Prefs.ARTICLE_SWIPE_LEFT, Prefs.ARTICLE_SWIPE_LEFT_DEFAULT)
        artSwipeRight = get(Prefs.ARTICLE_SWIPE_RIGHT, Prefs.ARTICLE_SWIPE_RIGHT_DEFAULT)
        artSwipeUp = get(Prefs.ARTICLE_SWIPE_UP, Prefs.ARTICLE_SWIPE_UP_DEFAULT)
        artSwipeDown = get(Prefs.ARTICLE_SWIPE_DOWN, Prefs.ARTICLE_SWIPE_DOWN_DEFAULT)
        drawerScale = get(Prefs.DRAWER_TEXT_SCALE, 100); homeScale = get(Prefs.HOME_TEXT_SCALE, 100)
        syncOnLaunch = get(Prefs.SYNC_ON_LAUNCH, true)
        backgroundSyncHours = get(Prefs.BACKGROUND_SYNC_HOURS, 0)
        feedlyKeepUnread = get(Prefs.FEEDLY_KEEP_UNREAD, true)
        refreshCacheInfo()
    }

    LaunchedEffect(Unit) { reloadFromPrefs() }
    // Taille du cache à jour quand l'actualisation se termine (aussi sous nos yeux que de retour).
    LaunchedEffect(vm.refreshingFavicons) {
        if (!vm.refreshingFavicons) refreshCacheInfo()
    }
    suspend fun clearCache() {
        vm.repo.clearCache()
        coil.Coil.imageLoader(ctx).diskCache?.clear()
        refreshCacheInfo()
        vm.refresh()
    }
    /**
     * Change la source des favicons puis les actualise aussitôt (cache vidé +
     * re-téléchargés) : le changement se voit sans passer par le bouton dédié.
     * Écriture synchrone avant l'actualisation pour que celle-ci lise la nouvelle valeur.
     */
    fun pickFaviconSource(v: String) = scope.launch {
        if (vm.refreshingFavicons) return@launch
        faviconSource = v
        vm.repo.prefs.set(Prefs.FAVICON_SOURCE, v)
        vm.refreshFavicons()
    }
    /**
     * Enregistre tous les réglages de l'écran en **une seule** écriture DataStore : chaque `set`
     * réécrivait le fichier et réémettait un instantané, soit 35 écritures pour un seul
     * changement de réglage.
     */
    fun save() = scope.launch {
        vm.repo.prefs.edit {
            it[Prefs.NIGHT_THEME] = night
            it[Prefs.ACCENT] = accent
            it[Prefs.BG] = bg
            it[Prefs.LIGHT_THRESHOLD] = lightThreshold
            it[Prefs.LIGHT_DELAY] = lightDelay
            it[Prefs.HOME_SCREEN] = home
            it[Prefs.VIEW_MODE] = viewMode
            it[Prefs.TRAILING_ACTION] = trailing
            it[Prefs.COMPACT_THREE_LINES] = compactThreeLines
            it[Prefs.SWIPE_ACTION] = swipe
            it[Prefs.SWIPE_RIGHT_ACTION] = swipeRight
            it[Prefs.ARTICLE_ACTIONS] = articleActions.joinToString(",")
            it[Prefs.FONT_SIZE] = fontSize
            it[Prefs.ARTICLE_TITLE_SIZE] = articleTitle
            it[Prefs.TITLE_FONT_SIZE] = titleFont
            it[Prefs.DATE_FONT_SIZE] = dateFont
            it[Prefs.WIFI_ONLY] = wifiOnly
            it[Prefs.MAX_ITEMS] = maxItems
            it[Prefs.HISTORY_MONTHS] = historyMonths
            it[Prefs.FAVICON_SOURCE] = faviconSource
            it[Prefs.IMAGES_OFFLINE] = imagesOffline
            it[Prefs.SYNC_INTERVAL_MIN] = interval
            it[Prefs.OPEN_MODE] = openMode
            it[Prefs.MERGE_FOLDERS] = mergeFolders
            it[Prefs.READABILITY_STICKY] = readabilitySticky
            it[Prefs.DOUBLE_TAP_ACTION] = doubleTap
            it[Prefs.ARTICLE_SWIPE_LEFT] = artSwipeLeft
            it[Prefs.ARTICLE_SWIPE_RIGHT] = artSwipeRight
            it[Prefs.ARTICLE_SWIPE_UP] = artSwipeUp
            it[Prefs.ARTICLE_SWIPE_DOWN] = artSwipeDown
            it[Prefs.DRAWER_TEXT_SCALE] = drawerScale
            it[Prefs.HOME_TEXT_SCALE] = homeScale
            it[Prefs.SYNC_ON_LAUNCH] = syncOnLaunch
            it[Prefs.BACKGROUND_SYNC_HOURS] = backgroundSyncHours
            it[Prefs.FEEDLY_KEEP_UNREAD] = feedlyKeepUnread
        }
        // La planification suit le réglage tout de suite, sans attendre le prochain démarrage.
        com.pressia.data.sync.BackgroundSyncWorker.schedule(ctx, backgroundSyncHours, wifiOnly)
        vm.refresh()
    }

    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.padding(16.dp).verticalScroll(scroll).fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSection("Affichage", first = true)
        SettingBox {
            Text("Thème de nuit (bouton Nuit du menu)")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("dark" to "Sombre", "amoled" to "AMOLED").forEach { (id, l) ->
                    FilterChip(night == id, { night = id; save() }, { Text(l) })
                }
            }
            Text(
                "Le menu n'offre que trois apparences : auto, jour et nuit. En mode nuit, c'est le thème " +
                    "choisi ici qui s'applique — AMOLED force un fond noir, plus sombre que le thème Sombre.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingBox {
            Text("Seuil de luminosité du mode automatique : $lightThreshold lux")
            Slider(lightThreshold.toFloat(), { lightThreshold = it.toInt() }, valueRange = 0f..200f, steps = 199, onValueChangeFinished = { save() })
            CurrentLuxText()
            Text(
                "Avec un capteur de lumière, l'apparence automatique passe en thème sombre quand la " +
                    "lumière ambiante est à ce seuil ou en dessous, et revient au clair au-dessus — dans " +
                    "les deux sens après le délai de bascule choisi ci-dessous. Sans capteur, le thème du " +
                    "système s'applique et ce seuil n'est pas utilisé.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingBox {
            Text("Délai de bascule du mode automatique : $lightDelay s")
            Slider(lightDelay.toFloat(), { lightDelay = it.toInt() }, valueRange = 1f..20f, steps = 18, onValueChangeFinished = { save() })
            Text(
                "La lumière doit rester du même côté du seuil pendant ce temps avant que le thème bascule : " +
                    "un nuage, un passage devant le capteur ou une lampe allumée brièvement ne fait donc pas " +
                    "clignoter l'écran. 3 secondes par défaut.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingBox {
            Text("Couleur dominante")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.pressia.ui.theme.ACCENTS.forEach { (id, c) ->
                    val sel = accent == id
                    Box(
                        Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape)
                            .background(c)
                            .border(
                                width = if (sel) 3.dp else 1.dp,
                                color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = androidx.compose.foundation.shape.CircleShape
                            )
                            .clickable { accent = id; save() }
                    )
                }
                val customAccent = accent.startsWith("#")
                Box(
                    Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape)
                        .background(if (customAccent) com.pressia.ui.theme.parseHexColor(accent) ?: MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            width = if (customAccent) 3.dp else 1.dp,
                            color = if (customAccent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                        .clickable { showAccentPicker = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, "couleur personnalisée")
                }
            }
        }
        SettingBox {
            Text("Couleur de fond")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.pressia.ui.theme.BACKGROUNDS.forEach { choice ->
                    val sel = bg == choice.id
                    val raw = com.pressia.ui.theme.resolveBackground(choice.id, dark = false)
                    val swatch = raw ?: MaterialTheme.colorScheme.surfaceVariant
                    Box(
                        Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape)
                            .background(swatch)
                            .border(
                                width = if (sel) 3.dp else 1.dp,
                                color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                shape = androidx.compose.foundation.shape.CircleShape
                            )
                            .clickable { bg = choice.id; save() },
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        if (raw == null) Text("A", style = MaterialTheme.typography.labelLarge)
                    }
                }
                val customBg = bg.startsWith("#")
                Box(
                    Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape)
                        .background(if (customBg) com.pressia.ui.theme.parseHexColor(bg) ?: MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant)
                        .border(
                            width = if (customBg) 3.dp else 1.dp,
                            color = if (customBg) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                        .clickable { showBgPicker = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, "couleur personnalisée")
                }
            }
        }
        SettingsSection("Accueil")
        SettingBox {
            Text("Page de démarrage")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("subs" to "Accueil", "stream" to "Tous les articles").forEach { (id, l) ->
                    FilterChip(home == id, { home = id; save() }, { Text(l) })
                }
            }
        }
        SettingBox {
            Text("Dossiers des comptes")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(mergeFolders, { mergeFolders = true; save() }, { Text("Fusionner") })
                FilterChip(!mergeFolders, { mergeFolders = false; save() }, { Text("Séparer") })
            }
            Text(
                if (mergeFolders)
                    "Un seul dossier par nom commun à tous vos comptes, comme dans Feedly."
                else
                    "Un dossier par compte, même si deux comptes ont un dossier du même nom : les vôtres ne peuvent plus se confondre avec ceux d'un autre compte.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingsSection("Dans un article")
        SettingBox {
            Text("Ouverture des articles")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("internal" to "Dans PressIA", "custom" to "Onglet\npersonnalisé", "external" to "Navigateur").forEach { (id, l) ->
                    FilterChip(openMode == id, { openMode = id; save() }, { Text(l) })
                }
            }
            Text(
                when (openMode) {
                    "external" -> "Toucher un article l'ouvre directement dans le navigateur. La vue interne (extrait hors-ligne) reste accessible en revenant sur l'article."
                    "custom" -> "L'article s'ouvre dans un onglet de navigateur intégré, avec votre compte et vos historique : presque comme le navigateur, mais sans quitter l'application. La vue interne reste accessible en revenant sur l'article."
                    else -> "Toucher un article l'ouvre dans PressIA, avec l'extrait hors-ligne et l'article complet au double-tap."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingBox {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Readability persistant"); Spacer(Modifier.weight(1f))
                Switch(readabilitySticky, { readabilitySticky = it; save() })
            }
            Text(
                "L'icône « Readability » de l'écran article " +
                    "passe tous les articles ouverts en article complet. Coupé (défaut), quitter l'écran " +
                    "article désactive ce mode — le balayage d'un article à l'autre le conserve, lui ; " +
                    "coché, il reste jusqu'à désactivation manuelle.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingBox {
            Text("Double-tap sur un article")
            ActionDropDown(
                options = DOUBLE_TAP_IDS.map { it to articleNavLabel(it) },
                selected = doubleTap,
                label = "Double-tap",
                onSelect = { doubleTap = it; save() }
            )
            Text(
                "Vaut aussi pour les images de l'article : un simple tap en ouvre une en grand, un double-tap " +
                    "y déclenche la même action que ci-dessus.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingBox {
            Text("Balayage gauche dans un article")
            ActionDropDown(
                options = ARTICLE_SWIPE_IDS.filter { it != "newer" }.map { it to articleNavLabel(it) },
                selected = artSwipeLeft,
                label = "Balayage gauche",
                onSelect = { artSwipeLeft = it; save() }
            )
            Text("Balayage droit dans un article")
            ActionDropDown(
                options = ARTICLE_SWIPE_IDS.filter { it != "older" }.map { it to articleNavLabel(it) },
                selected = artSwipeRight,
                label = "Balayage droit",
                onSelect = { artSwipeRight = it; save() }
            )
            Text(
                "Par défaut, gauche = article plus ancien et droite = article plus récent. " +
                    "Toute autre action remplace la navigation dans ce sens (« Aucun » : le geste ne fait rien).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("Balayage vers le haut dans un article (une fois le bas atteint)")
            ActionDropDown(
                options = ARTICLE_SWIPE_IDS.filter { it != "newer" }.map { it to articleNavLabel(it) },
                selected = artSwipeUp,
                label = "Balayage vers le haut",
                onSelect = { artSwipeUp = it; save() }
            )
            Text("Balayage vers le bas dans un article (une fois le haut atteint)")
            ActionDropDown(
                options = ARTICLE_SWIPE_IDS.filter { it != "older" }.map { it to articleNavLabel(it) },
                selected = artSwipeDown,
                label = "Balayage vers le bas",
                onSelect = { artSwipeDown = it; save() }
            )
            Text(
                "Le geste vertical ne compte qu'au bord de l'article : vers le haut une fois le bas " +
                    "atteint (par défaut : article plus ancien), vers le bas une fois le haut atteint " +
                    "(par défaut : article plus récent). Ailleurs, il fait défiler l'article. " +
                    "Sans article voisin dans ce sens, un message le dit et le retour ramène à la liste.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingBox {
            Row(
                Modifier.fillMaxWidth().clickable { showArticleActions = true },
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Icônes d'action de l'écran article")
                    Text(
                        if (articleActions.isEmpty()) "Aucune (menu seul)"
                        else articleActions.joinToString(" · ") { articleActionLabel(it) },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(Icons.Filled.ChevronRight, "modifier")
            }
        }
        if (showArticleActions) {
            ArticleActionsDialog(
                selected = articleActions,
                onDismiss = { showArticleActions = false },
                onChange = { articleActions = it; save() }
            )
        }
        SettingBox {
            Text(
                "Les vidéos YouTube se lisent dans l'article, avec le lecteur du site (lecture, " +
                    "barre d'avancée, qualité, sous-titres) : le titre de la vidéo, sous le lecteur, " +
                    "l'ouvre dans YouTube, et le plein écran affiche la vidéo sur tout l'écran.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingsSection("Listes d'articles")
        SettingBox {
            Text("Vue des articles")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("compact" to "Compacte", "list" to "Liste", "card" to "Carte", "magazine" to "Magazine").forEach { (id, l) ->
                    FilterChip(viewMode == id, { viewMode = id; save() }, { Text(l) })
                }
            }
        }
        SettingBox {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Titre sur 3 lignes (vue compacte)"); Spacer(Modifier.weight(1f))
                Switch(compactThreeLines, { compactThreeLines = it; save() })
            }
            Text(
                "La vue compacte n'affiche que 2 lignes de titre ; activée, elle en affiche 3 comme " +
                    "les autres vues. Sans effet sur les autres vues.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingBox {
            Text("Bouton de raccourci à droite de chaque article")
            ActionDropDown(
                options = listOf("search" to "Recherche", "star" to "Favoris", "read" to "Lu/non-lu", "share" to "Partager", "instapaper" to "Instapaper", "none" to "Aucun"),
                selected = trailing,
                label = "Bouton de raccourci",
                onSelect = { trailing = it; save() }
            )
        }
        SettingBox {
            Text("Glissement d'un article vers la gauche")
            ActionDropDown(
                options = listOf("search" to "Recherche", "star" to "Favoris", "read" to "Lu/non-lu", "share" to "Partager", "instapaper" to "Instapaper", "none" to "Aucun"),
                selected = swipe,
                label = "Action du glissement",
                onSelect = { swipe = it; save() }
            )
            Text("Glissement d'un article vers la droite")
            ActionDropDown(
                options = listOf("search" to "Recherche", "star" to "Favoris", "read" to "Lu/non-lu", "share" to "Partager", "instapaper" to "Instapaper", "none" to "Aucun"),
                selected = swipeRight,
                label = "Action du glissement",
                onSelect = { swipeRight = it; save() }
            )
            Text(
                "Les favoris se gèrent aussi en glissant l'article vers la gauche ou vers la droite, selon les deux réglages ci-dessus.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val tapFav by vm.tapFaviconRead.collectAsState()
        SettingBox {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Favicon/miniature marque lu/non lu"); Spacer(Modifier.weight(1f)); Switch(tapFav, { scope.launch { vm.repo.prefs.set(com.pressia.data.local.Prefs.TAP_FAVICON_READ, it) } })
            }
            Text(
                "Toucher le favicon du flux ou la vignette de l'article le marque lu ou non lu sans l'ouvrir. " +
                    "Désactivé, le changement d'état passe par l'ouverture de l'article, ou par le bouton de " +
                    "raccourci ci-dessus s'il est réglé sur « Lu/non-lu ».",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingsSection("Tailles de police")
        SettingBox {
            Text("Police des titres de liste : $titleFont sp")
            Slider(titleFont.toFloat(), { titleFont = it.toInt() }, valueRange = 8f..24f, steps = 15, onValueChangeFinished = { save() })
        }
        SettingBox {
            Text("Police des dates et heures : $dateFont sp")
            Slider(dateFont.toFloat(), { dateFont = it.toInt() }, valueRange = 8f..16f, steps = 7, onValueChangeFinished = { save() })
        }
        SettingBox {
            Text("Police du titre des articles : $articleTitle sp")
            Slider(articleTitle.toFloat(), { articleTitle = it.toInt() }, valueRange = 8f..28f, steps = 19, onValueChangeFinished = { save() })
        }
        SettingBox {
            Text("Police du texte des articles : $fontSize sp")
            Slider(fontSize.toFloat(), { fontSize = it.toInt() }, valueRange = 8f..24f, steps = 15, onValueChangeFinished = { save() })
        }
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        // Taille du texte du menu : sur un drawer très rempli, la taille par défaut ne laisse pas
        // la place de tenir le nom des flux. Le réglage est en pourcentage, donc 100 % ne change rien.
        SettingBox {
            Text("Taille du texte du menu : $drawerScale %")
            Slider(drawerScale.toFloat(), { drawerScale = it.toInt() }, valueRange = 70f..140f, steps = 13, onValueChangeFinished = { save() })
            Text(
                "Concerne les noms de flux et de dossiers du menu latéral. 100 % correspond à la taille actuelle.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingBox {
            Text("Taille du texte de l'accueil : $homeScale %")
            Slider(homeScale.toFloat(), { homeScale = it.toInt() }, valueRange = 70f..140f, steps = 13, onValueChangeFinished = { save() })
            Text(
                "Concerne les noms de flux et de dossiers de l'écran Accueil. 100 % correspond à la taille actuelle.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingsSection("Hors-ligne & synchronisation")
        // Vue d'ensemble de la section : le volume et la fréquence se règlent plus bas, chacun
        // dans son encadré — la phrase était au milieu des interrupteurs, sans lien avec eux.
        Text(
            "Un seul réglage de volume : le nombre d'articles conservés. La fréquence règle la " +
                "fenêtre pendant laquelle le lancement ne resynchronise pas ; la synchronisation " +
                "en arrière-plan, elle, tourne application fermée.",
            style = MaterialTheme.typography.bodySmall
        )
        SettingBox {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Synchroniser au lancement"); Spacer(Modifier.weight(1f))
                Switch(syncOnLaunch, { syncOnLaunch = it; save() })
            }
            Text(
                "Toutes les synchronisations récupèrent la même chose : les nouveaux articles de tous " +
                    "vos comptes ainsi que le tableau « Read later ». Au démarrage, mais pas si une " +
                    "synchronisation s'est bien finie il y a moins longtemps que la « Fréquence de " +
                    "synchronisation » ci-dessous (10 minutes par défaut) : les données sont déjà là. " +
                    "Option coupée : rien n'est récupéré au démarrage. " +
                    "Le bouton d'actualisation, lui, marche toujours.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingBox {
            Text(
                if (backgroundSyncHours <= 0) "Synchronisation en arrière-plan : désactivée"
                else "Synchronisation en arrière-plan : toutes les $backgroundSyncHours h"
            )
            // 0 = coupée, 1..24 heures entières (23 crans intermédiaires).
            Slider(
                backgroundSyncHours.toFloat(),
                { backgroundSyncHours = it.toInt() },
                valueRange = 0f..24f,
                steps = 23,
                onValueChangeFinished = { save() }
            )
            Text(
                "Application fermée, Android la lance mais décide du moment exact (veille, économie de " +
                    "batterie) : compter un délai, ce n'est pas une horloge.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingBox {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Garder non lu au-delà des 31 jours"); Spacer(Modifier.weight(1f))
                Switch(feedlyKeepUnread, { feedlyKeepUnread = it; save() })
            }
            Text(
                "Feedly marque lu de lui-même tout article non lu depuis plus de 31 jours, Inoreader " +
                    "au-delà de 30. Avec cette option (activée par défaut), PressIA garde ces articles " +
                    "non lus chez lui malgré cela ; coupée, l'état du service s'applique et ils passent " +
                    "en lu. Le service, lui, les tient pour lus dans les deux cas : c'est " +
                    "l'application qui les garde non lus (marquer un de ces articles non lu sur le " +
                    "site ne prend d'ailleurs pas). FreshRSS et les flux locaux ne balaient rien.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingBox {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Wi-Fi uniquement"); Spacer(Modifier.weight(1f)); Switch(wifiOnly, { wifiOnly = it; save() })
            }
        }
        SettingBox {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Images hors-ligne"); Spacer(Modifier.weight(1f)); Switch(imagesOffline, { imagesOffline = it; save() })
            }
            Text(
                "Télécharge d'avance les miniatures et les images des articles, pour les lire " +
                    "sans réseau. Coupée, les images ne viennent qu'à l'affichage : celles qu'on " +
                    "regarde restent en cache, mais rien n'est prêt hors-ligne pour le reste.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingBox {
            Text("Articles conservés par flux : $maxItems (hors-ligne)")
            Slider(maxItems.toFloat(), { maxItems = it.toInt() }, valueRange = 100f..10000f, steps = 99, onValueChangeFinished = { save() })
        }
        SettingBox {
            Text(
                if (historyMonths <= 0) "Durée d'historique hors favoris : sans limite de temps"
                else "Durée d'historique hors favoris : $historyMonths mois"
            )
            // 0 = illimité, 1..36 mois calendaires (défaut 1, fenêtre Feedly ~31 j) : la
            // fenêtre borne la synchronisation (pages remontées) **et** la rétention — les
            // articles plus vieux partent, favoris toujours gardés. Le quota par flux reste
            // le second garde-fou.
            Slider(historyMonths.toFloat(), { historyMonths = it.toInt() }, valueRange = 0f..36f, steps = 35, onValueChangeFinished = { save() })
            Text(
                "1 mois (défaut) : synchronisation rapide, la fenêtre part directement à Feedly. " +
                    "Les articles plus vieux sont retirés de l'application à chaque synchronisation " +
                    "(favoris et « à lire plus tard » conservés). Au-delà d'un mois, la première " +
                    "synchronisation et les rattrapages paginent plus loin et sont plus lents.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingBox {
            Text(
                if (interval <= 0) "Fréquence de synchronisation : manuelle"
                else "Fréquence de synchronisation : toutes les $interval min"
            )
            // 73 crans de 10 min sur 0..720 : le défaut de 10 min est sélectionnable au cran près.
            Slider(interval.toFloat(), { interval = it.toInt() }, valueRange = 0f..720f, steps = 71, onValueChangeFinished = { save() })
        }
        SettingBox {
            Text("Cache utilisé : $cacheInfo")
            if (cacheDetail.isNotBlank()) {
                Text(
                    "Détail : $cacheDetail",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                var confirmClear by remember { mutableStateOf(false) }
                Button({ confirmClear = true }) { Text("Vider le cache") }
                if (confirmClear) AlertDialog(
                    onDismissRequest = { confirmClear = false },
                    title = { Text("Vider le cache ?") },
                    text = {
                        Text(
                            "Les miniatures, les images et les articles complets seront " +
                                "retéléchargés à la prochaine synchronisation ou à l'ouverture. " +
                                "Les articles, les favoris et les réglages restent en place."
                        )
                    },
                    confirmButton = {
                        TextButton({
                            confirmClear = false
                            scope.launch { clearCache(); toast(ctx, "Cache vidé") }
                        }) { Text("Vider") }
                    },
                    dismissButton = { TextButton({ confirmClear = false }) { Text("Annuler") } }
                )
            }
        }
        SettingsSection("Favicons")
        SettingBox {
            FilledTonalButton(
                { vm.refreshFavicons() },
                enabled = !vm.refreshingFavicons,
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                if (vm.refreshingFavicons) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    if (vm.refreshingFavicons) "Actualisation…" else "Actualiser favicons",
                    textAlign = TextAlign.Center
                )
            }
            Text(
                "Préchargées seulement quand il y a lieu : première synchronisation, flux arrivé depuis, cache " +
                    "vidé, puis une fois par mois. Le bouton ci-dessus les refait tout de suite, dans tous les cas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SettingBox {
            Text("Favicons : agrégateur ou sources en direct")
            FaviconSourceRow(
                faviconSource == com.pressia.data.FAVICON_SOURCE_AGGREGATOR,
                "Agrégateur",
                "Icônes via le service Google, sans visiter les sites (défaut).",
                refreshing = vm.refreshingFavicons
            ) { pickFaviconSource(com.pressia.data.FAVICON_SOURCE_AGGREGATOR) }
            FaviconSourceRow(
                faviconSource == com.pressia.data.FAVICON_SOURCE_DIRECT,
                "Sources en direct",
                "Icônes déclarées par les sites eux-mêmes (repli : /favicon.ico).",
                refreshing = vm.refreshingFavicons
            ) { pickFaviconSource(com.pressia.data.FAVICON_SOURCE_DIRECT) }
        }
        // Le bandeau de synchro se pose au-dessus du bas de l'écran, par-dessus le contenu :
        // sans cette réserve, la dernière section (Favicons) restait cachée derrière lui sans
        // qu'on puisse défiler plus bas pour la lire.
        Spacer(Modifier.height(72.dp))
        }
        ColumnPositionIndicator(scroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = 2.dp))
    }
    if (showAccentPicker) {
        ColorPickerDialog("Couleur dominante", accent, { showAccentPicker = false }) {
            accent = it; showAccentPicker = false; save()
        }
    }
    if (showBgPicker) {
        ColorPickerDialog("Couleur de fond", bg, { showBgPicker = false }) {
            bg = it; showBgPicker = false; save()
        }
    }
}

/** Écran « Sauvegarde/Restauration » : export/import du fichier unique + date de dernière sauvegarde. */
@Composable
fun BackupScreen(vm: PressVM) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var backupMsg by remember { mutableStateOf("") }
    // Import/export en cours : les boutons sont désactivés (un second import concurrent écrasait
    // les mêmes sections).
    var backupBusy by remember { mutableStateOf(false) }
    var exportSel by remember { mutableStateOf(Sections.ALL) }
    var exportTokens by remember { mutableStateOf(false) }
    var importSel by remember { mutableStateOf(Sections.ALL) }
    var importReplace by remember { mutableStateOf(false) }
    // Date de la dernière sauvegarde exportée (0 = aucune) : suit le réglage en direct.
    val lastBackupAt by remember(vm.repo.prefs) {
        vm.repo.prefs.flow(Prefs.LAST_BACKUP_AT, 0L)
    }.collectAsState(initial = 0L)
    val lastBackupMeta by remember(vm.repo.prefs) {
        vm.repo.prefs.flow(Prefs.LAST_BACKUP_META, "")
    }.collectAsState(initial = "")

    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) scope.launch {
            backupBusy = true
            try {
                val json = vm.repo.exportJson(exportSel, exportTokens)
                // Écriture vérifiée (voir writeBackupFile) : sans elle, un flux de sortie nul ou
                // tronqué laissait annoncer « Sauvegarde effectuée » alors qu'aucun fichier
                // n'existait — le pire des messages, puisqu'il décourage de recommencer.
                val written = withContext(Dispatchers.IO) { writeBackupFile(ctx, uri, json.toByteArray()) }
                // Restaurer n'est pas sauvegarder : seule une exportation réussie pose la date.
                val now = System.currentTimeMillis()
                vm.repo.prefs.set(Prefs.LAST_BACKUP_AT, now)
                try {
                    val meta = org.json.JSONObject().apply {
                        put("timestamp", now)
                        try {
                            put("appVersionName", com.pressia.BuildConfig.VERSION_NAME)
                            put("appVersionCode", com.pressia.BuildConfig.VERSION_CODE)
                        } catch (_: Exception) {}
                        put("sections", org.json.JSONArray(exportSel))
                        put("tokens", exportTokens)
                        // Une seule date de build : le lecteur accepte encore les anciens
                        // doublons (`apkBuildDate`, `date`), inutile de les réécrire.
                        try {
                            put("buildDate", com.pressia.BuildConfig.BUILD_TIME)
                        } catch (_: Exception) {
                            try {
                                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                                put("buildDate", sdf.format(java.util.Date(now)))
                            } catch (_: Exception) {}
                        }
                    }
                    vm.repo.prefs.set(Prefs.LAST_BACKUP_META, meta.toString())
                } catch (_: Exception) {}
                // Point de comparaison du rappel mensuel, posé **après** la date et la
                // métadonnée : elles font partie des réglages comparés.
                vm.repo.markBackupPoint(now)
                backupMsg = "Sauvegarde créée (${byteSizeText(written)})."
                toast(ctx, "Sauvegarde effectuée")
            } catch (e: Exception) {
                // Le message reste à l'écran : l'échec doit être lisible même si le toast manqué
                // (le message du bas est le compte rendu, le toast n'est que la confirmation).
                backupMsg = "Export impossible : ${e.message ?: e.javaClass.simpleName}"
                toast(ctx, "Sauvegarde non écrite")
            } finally {
                backupBusy = false
            }
        }
    }
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            backupBusy = true
            try {
                // Fichier choisi par l'utilisateur : lecture plafonnée (un mauvais fichier ne
                // doit ni remplir la mémoire ni bloquer le fil principal), comme l'OPML.
                val json = withContext(Dispatchers.IO) {
                    ctx.contentResolver.openInputStream(uri)?.use { readCapped(it, MAX_BACKUP_BYTES) }
                }?.toString(Charsets.UTF_8)
                    ?: throw Exception("fichier illisible ou plus de 20 Mo")
                // Import **non annulable** : quitter l'écran au milieu laissait une restauration
                // à moitié appliquée (réglages posés, comptes non). Sous le verrou de synchro,
                // comme les autres écritures de masse : une passe en cours relit les abonnements
                // et les articles, et écraserait l'état restauré.
                val r = withContext(NonCancellable) {
                    vm.repo.withSyncLock {
                        vm.repo.importJson(json, importSel, importReplace).also { vm.repo.markBackupPoint() }
                    }
                }
                backupMsg = "Restauration terminée : ${r.prefs} option(s), ${r.accounts} élément(s) de compte, " +
                    "${r.stats} statistique(s), ${r.read} favori(s)."
                // L'écran Réglages se recharge à sa prochaine ouverture (son LaunchedEffect) ;
                // listes et compte affichés suivent ici même, filtre œil y compris.
                vm.refresh(); vm.loadAccount(); vm.refreshUnreadOnly()
                // La synchro de fond restaurée doit être replanifiée tout de suite : sans cela
                // elle attendrait le prochain démarrage de l'application.
                val p = vm.repo.prefs.data.first()
                com.pressia.data.sync.BackgroundSyncWorker.schedule(
                    ctx,
                    p[com.pressia.data.local.Prefs.BACKGROUND_SYNC_HOURS] ?: 0,
                    p[com.pressia.data.local.Prefs.WIFI_ONLY] ?: true
                )
                toast(ctx, "Restauration effectuée")
            } catch (e: Exception) {
                backupMsg = "Import impossible : ${e.message}"
            } finally {
                backupBusy = false
            }
        }
    }
    val opmlExportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/x-opml")
    ) { uri ->
        if (uri != null) scope.launch {
            backupBusy = true
            try {
                val written = withContext(Dispatchers.IO) {
                    writeBackupFile(ctx, uri, vm.repo.exportOpml().toByteArray())
                }
                backupMsg = "OPML exporté (${byteSizeText(written)})."
                toast(ctx, "OPML exporté")
            } catch (e: Exception) {
                backupMsg = "Export OPML impossible : ${e.message ?: e.javaClass.simpleName}"
            } finally {
                backupBusy = false
            }
        }
    }
    val opmlImportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            backupBusy = true
            try {
                // Fichier choisi : lecture plafonnée **hors du fil principal** (un document SAF
                // adossé au cloud peut mettre des secondes à s'ouvrir).
                val bytes = withContext(Dispatchers.IO) {
                    ctx.contentResolver.openInputStream(uri)
                        ?.use { readCapped(it, MAX_OPML_BYTES) }
                } ?: throw Exception("fichier illisible ou plus de 2 Mo")
                // Le charset déclaré par le fichier fait foi (vieux exports en ISO-8859-1),
                // comme pour les flux RSS.
                val xml = withContext(Dispatchers.IO) {
                    com.pressia.data.remote.LocalRssFetcher.decodeFeed(bytes, null)
                }
                // Comme l'import JSON : une annulation au milieu ne doit pas laisser la moitié
                // des flux et dossiers écrits, ni croiser une passe de synchronisation.
                val r = withContext(NonCancellable) { vm.repo.withSyncLock { vm.repo.importOpml(xml) } }
                backupMsg = "OPML : ${r.added} flux ajouté(s), ${r.folders} dossier(s) créé(s)" +
                    (if (r.existing > 0) ", ${r.existing} déjà abonné(s)" else "") +
                    (if (r.invalid > 0) ", ${r.invalid} refusé(s)" else "") + "."
                vm.refresh(); vm.loadAccount()
                // Les nouveaux flux n'ont pas d'articles : la synchro qui suit les récupère.
                if (r.added > 0) vm.sync()
                toast(ctx, "OPML importé")
            } catch (e: Exception) {
                backupMsg = "Import OPML impossible : ${e.message ?: e.javaClass.simpleName}"
            } finally {
                backupBusy = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Sauvegarder ou restaurer en un seul fichier : les options, les statistiques, les comptes " +
                "et les favoris de vos flux RSS locaux. Vous choisissez ce que vous voulez inclure.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (lastBackupAt > 0) {
            val metaInfo = buildString {
                append("Dernière sauvegarde : ${formatBackupAt(lastBackupAt)}")
                if (lastBackupMeta.isNotBlank()) {
                    try {
                        val m = org.json.JSONObject(lastBackupMeta)
                        val vname = m.optString("appVersionName")
                        val buildDate = m.optString("apkBuildDate").takeIf { it.isNotBlank() }
                            ?: m.optString("buildDate").takeIf { it.isNotBlank() }
                            ?: m.optString("date").takeIf { it.isNotBlank() }
                        if (vname.isNotBlank() && buildDate != null) {
                            append("\nVersion PressIA : $vname ($buildDate)")
                        } else if (vname.isNotBlank()) {
                            append("\nVersion PressIA : $vname")
                        } else if (buildDate != null) {
                            append("\nDate de build de l'APK : $buildDate")
                        }
                        val sections = m.optJSONArray("sections")
                        if (sections != null && sections.length() > 0) {
                            val list = mutableListOf<String>()
                            for (i in 0 until sections.length()) {
                                when (sections.getString(i)) {
                                    "prefs" -> list.add("Préférences")
                                    "stats" -> list.add("Statistiques")
                                    "accounts" -> list.add("Comptes/flux")
                                    "read" -> list.add("Favoris/lus")
                                    else -> list.add(sections.getString(i))
                                }
                            }
                            append("\nÉléments sauvegardés : ${list.joinToString(", ")}")
                        }
                        if (m.optBoolean("tokens", false)) {
                            append(" (avec jetons)")
                        }
                    } catch (_: Exception) {
                    }
                }
            }
            Text(metaInfo, style = MaterialTheme.typography.bodyMedium)
        } else {
            Text("Aucune sauvegarde pour l'instant", style = MaterialTheme.typography.bodyMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ showExportDialog = true }, enabled = !backupBusy) { Text("Sauvegarder…") }
            OutlinedButton({ showImportDialog = true }, enabled = !backupBusy) { Text("Restaurer…") }
        }
        Text(
            "OPML : la liste des flux RSS locaux, dossiers compris, au format des autres lecteurs " +
                "(Feedly, Inoreader, FreshRSS). L'import crée des flux locaux ; les abonnements " +
                "d'un compte restent chez lui.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({
                opmlImportLauncher.launch(arrayOf("text/x-opml", "text/xml", "application/xml", "*/*"))
            }, enabled = !backupBusy) {
                Text("Importer un OPML…")
            }
            OutlinedButton(enabled = !backupBusy, onClick = {
                opmlExportLauncher.launch("pressia-flux-${stampNow()}.opml")
            }) { Text("Exporter en OPML…") }
        }
        if (backupMsg.isNotBlank()) Text(backupMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }
    if (showExportDialog) {
        SectionPickerDialog(
            title = "Sauvegarder dans un fichier",
            onDismiss = { showExportDialog = false },
            onConfirm = { sel, tokens, _ ->
                showExportDialog = false
                exportSel = sel; exportTokens = tokens
                exportLauncher.launch("pressia-sauvegarde-${stampNow()}.json")
            }
        )
    }
    if (showImportDialog) {
        SectionPickerDialog(
            title = "Restaurer depuis un fichier",
            extraCheck = "Remplacer les statistiques existantes",
            onDismiss = { showImportDialog = false },
            onConfirm = { sel, _, replace ->
                showImportDialog = false
                importSel = sel; importReplace = replace
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            }
        )
    }
}

/** Date et heure locales courtes (« 14/10/2026 à 14:32 »), même forme que le menu et l'accueil. */
private fun formatBackupAt(ts: Long): String = fmtDateTimeFr(ts)

/** Taille d'un fichier en clair : octets sous 1 Ko (un petit export ne s'arrondit pas à zéro). */
private fun byteSizeText(bytes: Long): String =
    if (bytes < 1024) "$bytes octets" else "${bytes / 1024} Ko"

/**
 * Écrit la sauvegarde dans le document choisi par l'utilisateur et rend la taille réellement
 * présente sur le disque, en levant si rien d'exploitable n'a été écrit.
 *
 * Le document vient du sélecteur « Créer un fichier » : selon le fournisseur,
 * `openOutputStream` peut rendre null (application en échec, document disparu entre le choix et
 * l'écriture). Avale ce cas et l'écran annonçait « Sauvegarde effectuée » sans le moindre fichier
 * — le message le plus trompeur possible, puisqu'il décourage de recommencer (constaté). Relire
 * la taille par le descripteur ferme aussi le cas d'un flux accepté puis tronqué.
 */
private fun writeBackupFile(
    ctx: android.content.Context,
    uri: android.net.Uri,
    bytes: ByteArray
): Long {
    val out = ctx.contentResolver.openOutputStream(uri)
        ?: throw java.io.IOException("fichier impossible à ouvrir en écriture")
    out.use {
        it.write(bytes)
        it.flush()
    }
    // `statSize` vaut -1 quand le fournisseur ne sait pas la donner : ce n'est pas un échec pour
    // autant, le flux a été accepté et refermé sans erreur — on rend alors ce qu'on a écrit.
    val size = runCatching {
        ctx.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
    }.getOrDefault(-1L)
    if (size in 0 until bytes.size.toLong()) {
        throw java.io.IOException("écriture incomplète ($size/${bytes.size} octets)")
    }
    return if (size > 0) size else bytes.size.toLong()
}

/** Modale de choix des icônes d'action de l'écran article : visibilité + ordre. */
@Composable
private fun ArticleActionsDialog(
    selected: List<String>,
    onDismiss: () -> Unit,
    onChange: (List<String>) -> Unit
) {
    fun move(id: String, delta: Int) {
        val cur = selected.toMutableList()
        val from = cur.indexOf(id)
        val to = (from + delta).coerceIn(0, cur.lastIndex)
        if (from != to) {
            cur.add(to, cur.removeAt(from))
            onChange(cur)
        }
    }
    // Les décochées suivent dans l'ordre canonique : les cocher les ajoute en fin de liste,
    // d'où on les remonte avec les flèches.
    val orderedIds = selected + (ARTICLE_ACTION_IDS - selected.toSet())
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Card {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Icônes d'action", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Cochez celles à afficher, dans l'ordre voulu avec les flèches. Le menu reste toujours en dernier.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                orderedIds.forEach { id ->
                    val enabled = id in selected
                    val pos = selected.indexOf(id)
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(enabled, {
                            onChange(if (enabled) selected - id else selected + id)
                        })
                        Text(articleActionLabel(id), Modifier.weight(1f))
                        IconButton({ move(id, -1) }, enabled = enabled && pos > 0) {
                            Icon(Icons.Filled.KeyboardArrowUp, "monter")
                        }
                        IconButton({ move(id, 1) }, enabled = enabled && pos < selected.lastIndex) {
                            Icon(Icons.Filled.KeyboardArrowDown, "descendre")
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onDismiss) { Text("Fermer") }
                }
            }
        }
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
                Text("Détail de la synchronisation", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Les comptes en échec et les images non récupérées ; tout le reste est à " +
                        "jour. Ces cas seront retentés à la prochaine synchronisation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(Modifier.heightIn(max = 360.dp)) {
                    LazyColumn(Modifier.fillMaxWidth(), state = listState) {
                        if (accounts.isNotEmpty()) {
                            item(key = "titre-comptes") {
                                SectionTitle("Comptes en échec (${accounts.size})")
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
                                SectionTitle("Images non récupérées (${images.size})")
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
                        Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 2.dp)
                    )
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (copied) "Adresse copiée" else "",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onDismiss) { Text("Fermer") }
                }
            }
        }
    }
}

/** Titre d'une section du détail (comptes, images) dans la liste défilante. */
@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
    )
}

/** Horodatage court pour le nom du fichier de sauvegarde. */
private fun stampNow(): String {
    val c = java.util.Calendar.getInstance()
    return "%04d%02d%02d-%02dh%02d".format(
        c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1,
        c.get(java.util.Calendar.DAY_OF_MONTH), c.get(java.util.Calendar.HOUR_OF_DAY),
        c.get(java.util.Calendar.MINUTE)
    )
}

/** Sélecteur des sections à inclure dans la sauvegarde / la restauration. */
@Composable
private fun SectionPickerDialog(
    title: String,
    extraCheck: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (sections: List<String>, includeTokens: Boolean, extra: Boolean) -> Unit
) {
    val labels = mapOf(
        Sections.PREFS to "Options (thème, couleurs, polices, vues…)",
        Sections.STATS to "Statistiques de lecture et d'extraction",
        Sections.ACCOUNTS to "Comptes et flux (abonnements, dossiers)",
        Sections.READ to "Favoris (étoiles) et lus des flux locaux"
    )
    var sel by remember { mutableStateOf(Sections.ALL) }
    var tokens by remember { mutableStateOf(false) }
    var extra by remember { mutableStateOf(false) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Card {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Sections.ALL.forEach { id ->
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            sel = if (id in sel) sel - id else sel + id
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(id in sel, { sel = if (id in sel) sel - id else sel + id })
                        Text(labels[id] ?: id, Modifier.padding(start = 4.dp))
                    }
                }
                if (extraCheck != null) {
                    Row(
                        Modifier.fillMaxWidth().clickable { extra = !extra },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(extra, { extra = !extra })
                        Text(extraCheck, Modifier.padding(start = 4.dp))
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clickable { tokens = !tokens },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(tokens, { tokens = !tokens })
                    Text("Inclure les jetons de connexion", Modifier.padding(start = 4.dp))
                }
                Text(
                    "Les jetons de connexion sont des mots de passe : ne partagez le fichier qu'à une personne de confiance.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onDismiss) { Text("Annuler") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        { onConfirm(sel.ifEmpty { Sections.ALL }, tokens, extra) },
                        enabled = sel.isNotEmpty()
                    ) { Text(if (extraCheck != null) "Restaurer" else "Sauvegarder") }
                }
            }
        }
    }
}

/** Sélecteur de couleur libre (teinte / saturation / luminosité + aperçu hexadécimal). */
@Composable
fun ColorPickerDialog(title: String, current: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val start = remember(current) {
        com.pressia.ui.theme.parseHexColor(current)
            ?: com.pressia.ui.theme.accentSeed(current)
    }
    var hsv by remember(current) { mutableStateOf(com.pressia.ui.theme.colorToHsv(start)) }
    val color = androidx.compose.ui.graphics.Color.hsv(hsv[0], hsv[1], hsv[2])
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Card {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Box(
                        Modifier.size(56.dp).clip(CircleShape).background(color)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(color.toHex(), style = MaterialTheme.typography.titleMedium)
                }
                Text("Teinte : ${hsv[0].toInt()}°")
                Slider(hsv[0], { hsv = floatArrayOf(it, hsv[1], hsv[2]) }, valueRange = 0f..360f)
                Text("Saturation : ${(hsv[1] * 100).toInt()} %")
                Slider(hsv[1], { hsv = floatArrayOf(hsv[0], it, hsv[2]) }, valueRange = 0f..1f)
                Text("Luminosité : ${(hsv[2] * 100).toInt()} %")
                Slider(hsv[2], { hsv = floatArrayOf(hsv[0], hsv[1], it) }, valueRange = 0f..1f)
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onDismiss) { Text("Annuler") }
                    Spacer(Modifier.width(8.dp))
                    Button({ onPick(color.toHex()) }) { Text("Valider") }
                }
            }
        }
    }
}

/** Écran « À propos » : nom, version, description courte, bouton vers le code source,
 * puis résumé cherchable des fonctionnalités et règles de l'application. */
@Composable
fun AboutScreen(onChangelog: () -> Unit = {}) {
    val ctx = LocalContext.current
    val version = remember { appVersionName(ctx) }
    var query by remember { mutableStateOf("") }
    // Filtrage simple sur le titre et le texte : le résumé reste lisible sans quitter l'écran.
    val shown = remember(query) {
        if (query.isBlank()) ABOUT_TOPICS
        else ABOUT_TOPICS.filter {
            it.title.contains(query, ignoreCase = true) || it.body.contains(query, ignoreCase = true)
        }
    }
    // Texte sélectionnable (mêmes actions que l'écran article : copier, chercher, traduire) —
    // le résumé se cite souvent.
    SelectableArea {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = androidx.compose.ui.res.painterResource(com.pressia.R.drawable.ic_launcher),
                contentDescription = null,
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(18.dp))
            )
            Spacer(Modifier.height(12.dp))
            Text("PressIA", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (!version.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                // Même geste que dans le tiroir : le numéro de version (avec sa date de build)
                // ouvre le journal des modifications.
                Text(
                    "Version $version", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable(onClick = onChangelog)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Lecteur RSS Android développé grâce à OpenCode, Muse Spark 1.3 free et " +
                    "DeepSeek 4.1 Flash par Jean-Cyril Poiraud (inspiré par Press) : Feedly, Inoreader, " +
                    "FreshRSS ou flux locaux, 100 % Jetpack Compose, lecture hors-ligne et article complet " +
                    "via Readability.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            // minSdk 26 (app/build.gradle.kts) : Android 8.0 Oreo.
            Text(
                "Nécessite Android 8.0 (API 26) ou plus récent.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            OutlinedButton({ openUrl(ctx, "https://github.com/JC-LGMS/PressIA-JCP") }) {
                Text("Code source")
            }
        }
        Spacer(Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(Modifier.height(16.dp))
        Text("Fonctionnalités et règles", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Rechercher…") },
            leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (query.isBlank()) "${ABOUT_TOPICS.size} sujets"
            else "${shown.size} sujet(s) pour « $query »",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        if (shown.isEmpty()) {
            Text(
                "Aucun sujet ne correspond : essayez un autre mot (ex. « favoris », « hors-ligne », « sauvegarde »).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            shown.forEach { topic ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(highlightTerm(topic.title, query), style = MaterialTheme.typography.titleSmall)
                        Text(
                            highlightTerm(topic.body, query), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
    }
}

/** Un sujet du résumé « À propos » : titre court + règle ou fonctionnalité en une phrase. */
private data class AboutTopic(val title: String, val body: String)

/**
 * Occurrences de [term] dans [text], casse ignorée — le même test que le filtre de la recherche,
 * qui retient un sujet dès que son titre ou son résumé le contient.
 */
fun termRanges(text: String, term: String): List<IntRange> {
    if (term.isEmpty()) return emptyList()
    val out = mutableListOf<IntRange>()
    var from = 0
    while (true) {
        val at = text.indexOf(term, from, ignoreCase = true)
        if (at < 0) return out
        out.add(at until at + term.length)
        from = at + term.length
    }
}

/** Texte du résumé avec le terme cherché surligné : on voit tout de suite pourquoi il est là. */
@Composable
private fun highlightTerm(text: String, term: String): AnnotatedString {
    val background = MaterialTheme.colorScheme.primaryContainer
    return remember(text, term, background) {
        val ranges = termRanges(text, term)
        if (ranges.isEmpty()) AnnotatedString(text)
        else buildAnnotatedString {
            append(text)
            ranges.forEach { addStyle(SpanStyle(background = background), it.first, it.last + 1) }
        }
    }
}

/**
 * Ce que PressIA sait faire et les règles qu'elle applique, en langage utilisateur.
 * Chaque entrée reprend un comportement réel et vérifiable de l'application (voir l'écran
 * ou le réglage cité) : en ajouter un nouveau impose de vérifier le comportement d'abord.
 */
private val ABOUT_TOPICS = listOf(
    AboutTopic(
        "Comptes : Feedly, Inoreader, FreshRSS, flux locaux",
        "Feedly et Inoreader se connectent sur leur page officielle intégrée (le jeton ou le cookie de " +
            "session est repris automatiquement), FreshRSS par l'adresse de son serveur avec un " +
            "identifiant et un mot de passe (l'API Google Reader du serveur doit être active), et les " +
            "flux RSS/Atom saisis à la main restent dans PressIA " +
            "sans compte (HTTP accepté comme HTTPS, un serveur qui répond 5xx ou 429 est retenté une fois, et " +
            "le flux prend le nom que son fichier annonce). Plusieurs comptes coexistent, l'actif est " +
            "synchronisé en premier ; reconnecter le " +
            "même utilisateur remplace son jeton sans doublon : dossiers, abonnements et articles restent. " +
            "Les identifiants d'application Inoreader (App ID, App Key, en-tête d'autorisation) se saisissent " +
            "et se remplacent dans Comptes."
    ),
    AboutTopic(
        "Ajouter ou retirer un flux",
        "L'icône « + » de la barre de l'Accueil — la même dans le menu d'un dossier et sur l'écran " +
            "Comptes — ouvre la fenêtre d'ajout : l'URL du flux, puis « Ajouter chez », c'est-à-dire " +
            "Local ou l'un des comptes connectés. Chez un agrégateur, l'abonnement part au compte " +
            "avant d'être écrit sur l'appareil : un refus est annoncé (« Ajout refusé par Inoreader : " +
            "l'URL est-elle celle d'un flux ? ») et ne laisse rien en base. Ajouté depuis un dossier, " +
            "le flux est rangé des deux côtés. « Se désabonner », dans le menu d'un flux, le retire " +
            "aussi du compte et supprime ses articles et ses images de l'appareil ; la confirmation " +
            "dit de quel compte il s'agit, et le bandeau du bas suit l'opération étape par étape " +
            "jusqu'à son résultat."
    ),
    AboutTopic(
        "Synchronisation : bouton, lancement, fréquence",
        "Le bouton d'actualisation, la synchronisation au lancement (désactivable) et le tirer-pour-actualiser " +
            "récupèrent la même chose : nouveaux articles, tableau « Read later » et images des articles " +
            "(miniature déclarée et images du corps, une seule requête par image même partagée ; un SVG est " +
            "accepté, une image au-delà de 10 Mo est écartée). Celles qui n'arrivent pas sont comptées en fin " +
            "de synchro — « Voir le détail » nomme le flux, l'article, la cause (404, délai dépassé, image " +
            "trop lourde…) et l'adresse, qu'un appui copie. Application " +
            "ouverte, la synchronisation repart d'elle-même à la fréquence réglée (10 minutes par défaut, " +
            "0 = manuelle) ; fermée, il n'y en a aucune. Les favicons, " +
            "eux, ne se téléchargent que lorsqu'ils manquent ou que le mois a passé : première synchronisation, " +
            "flux arrivé depuis, cache vidé, puis une fois par mois (et à la demande avec « Actualiser " +
            "favicons »). Sans compte ni flux, la synchro manuelle le dit au lieu de tourner à vide ; " +
            "hors-ligne, rien ne part. Le bas du menu rappelle la date et l'heure de la dernière " +
            "synchronisation réussie."
    ),
    AboutTopic(
        "Lecture hors-ligne et article complet",
        "Extraits, images et articles complets (extraits via Readability) sont conservés pour lire sans réseau. " +
            "« Images hors-ligne » et « Wi-Fi uniquement » règlent ce qui se télécharge et quand. Quand " +
            "l'extraction échoue (site protégé ou injoignable), l'article reste affiché dans sa version du " +
            "flux, avec un message qui dit pourquoi."
    ),
    AboutTopic(
        "Écran article : texte, tableaux, vidéos",
        "Le contenu du flux est mis en forme : titres, gras, italique, souligné, barré, surligné, listes, " +
            "citations, légendes et tableaux (en-tête et lignes alternées). Un lien reste dans sa phrase. " +
            "Le texte se sélectionne (appui long) avec deux actions en plus de Copier : « Rechercher sur " +
            "Internet » et « Traduire » ; le même menu sert dans À propos et dans le Journal des " +
            "modifications. Une vidéo YouTube se lit dans l'article (plein écran par le bouton " +
            "d'agrandir, titre sous le lecteur) ; une iframe qui n'est pas une vidéo — carte d'un autre " +
            "article, formulaire — s'affiche en lien, jamais comme un lecteur."
    ),
    AboutTopic(
        "Images : grand format sans re-téléchargement",
        "Toucher une image de l'article l'ouvre en plein écran (pincer pour zoomer, tap pour fermer). PressIA y " +
            "affiche la copie déjà téléchargée — la miniature conservée par la synchronisation, ou l'image du " +
            "corps servie par le cache disque : ouvrir une image ne redemande rien au réseau."
    ),
    AboutTopic(
        "Vues : compacte, liste, carte, magazine",
        "Quatre présentations au choix dans les réglages. L'œil ne montre que les non-lus, mémorisé par flux " +
            "et par dossier ; les boutons haut/bas longent la liste, et le bouton bas s'arrête d'abord au " +
            "dernier non-lu simple avant le tout bas (sauf Favoris et Read later)."
    ),
    AboutTopic(
        "Repères d'écran : compteurs et retour",
        "Le titre d'une liste annonce entre parenthèses le nombre d'articles non lus de son périmètre — " +
            "« Tous les articles (12) », un dossier, un flux — comme « Accueil (n) », et rien quand tout est " +
            "lu. Sur la liste d'un dossier ou d'un flux, le balayage vers la droite affiche une icône Accueil " +
            "dès le début du geste et ramène à l'accueil au relâchement ; un frôlement ne fait rien."
    ),
    AboutTopic(
        "Appui long : marquages groupés",
        "Un appui long sur un article propose « marquer lus les plus récents / les plus anciens », l'article " +
            "touché restant tel quel. Sur l'accueil, un appui long sur un flux ou sur un dossier ouvre le menu " +
            "de la ligne, où « Tout marquer comme lu » porte exactement le périmètre touché. Sur Inoreader, les " +
            "articles non lus sont marqués sur le serveur sans passer par le « tout comme lu » du site, qui lui " +
            "ne se défait pas : l'annulation y fonctionne donc aussi. Les favoris et le " +
            "Read later ne sont jamais touchés par ces marquages. Chaque marquage groupé (« tout marquer lu » " +
            "inclus) propose un bouton Annuler. Pendant l'envoi au compte, une barre en bas montre " +
            "l'avancement (« n/total », une étape par compte) ; annuler pendant l'envoi arrête les marquages " +
            "pas encore partis, et ceux déjà partis sont corrigés."
    ),
    AboutTopic(
        "Favoris et Read later : jamais marqués lus",
        "Pour Feedly et Inoreader, l'étoile de l'application est le « Read later » du compte — le " +
            "tableau du service (nommé « Read later » chez Inoreader), que son propre site alimente aussi — ; " +
            "ailleurs c'est un favori local. Le filtre des Favoris propose chaque tableau séparément " +
            "(« À lire plus tard - Feedly », « À lire plus tard - Inoreader ») et leur réunion avec les " +
            "étoiles PressIA (« Tous les favoris »), avec le périmètre de flux réglable. " +
            "Ni « tout marquer lu », ni le menu d'appui long, ni les doublons ne les font passer " +
            "en lu : « tout marquer lu » bascule à l'unité dès qu'un favori ou un Read later doit rester non lu. " +
            "Un favori garde aussi sa source (le nom du flux) figée avec lui, même si ce flux est supprimé ensuite."
    ),
    AboutTopic(
        "Gestes configurables",
        "Balayage vers la gauche ou la droite (favori, lu/non-lu, partage, Instapaper), bouton de fin de ligne, " +
            "icônes de l'écran article : tout se règle. Dans l'article ouvert, double-tap, balayage gauche " +
            "et balayage droit se choisissent aussi (navigation entre articles par défaut) ; les articles " +
            "parcourus sont ceux de la liste d'où l'on vient — le flux, mais aussi les Favoris, les résultats " +
            "de la Recherche et les Doublons ; sur une image, " +
            "un simple tap l'ouvre en grand et un double-tap déclenche l'action réglée pour le double-tap. " +
            "Toucher le favicon ou la miniature marque lu sans ouvrir (désactivable)."
    ),
    AboutTopic(
        "Ouverture : PressIA, onglet, navigateur",
        "Dans PressIA (extrait hors-ligne, article complet au double-tap — configurable, Readability " +
            "par défaut — ou via l'icône Readability à activer dans les réglages), dans un onglet intégré, " +
            "ou directement dans le navigateur : le mode se choisit dans les réglages. Épinglé, le complet " +
            "s'applique à tous les articles ouverts ; sauf « Readability persistant », le retour à " +
            "l'accueil le coupe."
    ),
    AboutTopic(
        "Conservation : quota par flux et historique",
        "Seul le quota par flux (100 à 10 000 articles, 1 000 par défaut) limite la taille hors-ligne, avec une " +
            "fenêtre d'historique de 0 à 36 mois (0 = sans limite, 1 par défaut, appliqué à la première " +
            "connexion d'un compte). Les favoris sont toujours gardés ; une reconnexion récente ne " +
            "retélécharge pas cet historique."
    ),
    AboutTopic(
        "Recherche et doublons",
        "La recherche n'interroge que les articles déjà en base, sur le titre par défaut (auteur compris ; " +
            "« Inclure le texte » ajoute résumé et contenu) et se pagine par 200 : la suite arrive au " +
            "défilement, et le compteur l'annonce tant qu'il en reste. L'œil ne montre que les non-lus " +
            "(un toast le confirme), choisir une portée relance la recherche, la croix rouge vide la " +
            "requête et rend le clavier. Son état " +
            "survit à l'ouverture d'un article et au retour, jusqu'à la fermeture de l'application, et " +
            "« Marquer tous lus » s'annule. L'écran doublons compare « tous » les non lus et peut tout marquer " +
            "lu sauf le plus récent."
    ),
    AboutTopic(
        "Ce qui reste non lu",
        "Un article ouvert devient lu, et son retour en non lu est possible depuis l'en-tête de l'article. " +
            "Les agrégateurs balaient eux-mêmes les non-lus : Feedly au-delà de 31 jours, Inoreader " +
            "au-delà de 30. PressIA garde donc l'état local des articles plus vieux déjà connus — le " +
            "service, lui, les tient déjà pour lus. " +
            "Ce garde-fou se coupe dans Réglages, « Garder non lu au-delà des 31 jours ». " +
            "Partout ailleurs, un article passé en lu dans PressIA l'est aussi sur le site, " +
            "y compris par un marquage groupé. " +
            "Les favoris et le Read later ne sont jamais marqués lus en masse."
    ),
    AboutTopic(
        "Sauvegarde et restauration",
        "Un seul fichier : options, statistiques, abonnements et favoris/lus, au choix ; les jetons ne partent " +
            "que si on les inclut. L'export n'annonce « Sauvegarde effectuée » qu'après avoir vérifié ce qui " +
            "est réellement écrit dans le fichier. Restaurer deux fichiers d'affilée ne perd rien : les favoris " +
            "et les lus de flux locaux dont les articles ne sont pas encore arrivés s'ajoutent à ceux du " +
            "fichier précédent, en attente d'une synchronisation. Seuls les dossiers créés en local sont " +
            "sauvegardés : ceux des comptes sont re-créés par la synchronisation. En plus, la sauvegarde " +
            "Google du téléphone garde les réglages et les jetons de compte, mais jamais le contenu des " +
            "articles (trop lourd pour son quota) : flux locaux, favoris et lus sont recopiés dans un petit " +
            "fichier, réécrit en arrière-plan et après chaque synchronisation. PressIA rappelle de " +
            "sauvegarder au plus une fois par mois, et seulement si des réglages ont changé depuis la " +
            "dernière sauvegarde. Un fichier OPML s'importe et s'exporte aussi : les flux locaux avec " +
            "leurs dossiers, les abonnements d'un compte restant chez leur service (un flux déjà suivi " +
            "n'est pas dupliqué)."
    ),
    AboutTopic(
        "Cache, favicons, déconnexion",
        "« Vider le cache » supprime les images téléchargées et les articles complets extraits, mais garde les " +
            "articles (ré-extraits à l'ouverture) ; la synchronisation suivante reprend les images et les " +
            "favicons, redevenus dus. « Actualiser favicons » ne touche qu'aux favicons (source : agrégateur ou " +
            "sites en direct) et repart pour un mois. Le détail du cache " +
            "(« articles », « images », « miniatures ») est dans Réglages. " +
            "Se déconnecter supprime articles, miniatures, cache d'images et file d'attente du compte, et rend " +
            "l'espace libéré ; les statistiques de lecture, elles, sont conservées (remise à zéro depuis Stats)."
    ),
    AboutTopic(
        "Dossiers fusionnés ou séparés",
        "« Fusionner » regroupe les dossiers de même nom de tous les comptes comme dans Feedly ; « Séparer » " +
            "garde un dossier par compte pour ne jamais confondre deux comptes. Un dossier appartient à un " +
            "compte : déplacer un flux (menu de la ligne → « Déplacer vers un dossier ») part chez son " +
            "agrégateur, et un refus du compte est annoncé au lieu d'être défait à la synchronisation " +
            "suivante. Dans cette modale, le compte s'affiche en petit sous le nom de chaque dossier. " +
            "Créer un dossier demande où il doit vivre dès qu'il y a un choix (flux locaux et/ou plusieurs " +
            "comptes) : il naît vide chez le compte — Feedly le garde ; Inoreader ne garde pas de dossier " +
            "vide, il le reçoit au premier flux qu'on y range. Le renommer part chez le compte de la même " +
            "façon, qui réécrirait sinon son nom à la synchronisation suivante. Le supprimer aussi : le " +
            "dossier disparaît chez le compte, les flux restent abonnés et repassent dans « Flux sans " +
            "dossier ». Un dossier qui n'existe que " +
            "dans l'application est de même créé chez le compte du premier flux qu'on y range. " +
            "« Monter » et « Descendre » suivent la liste affichée — un dossier fusionné se déplace " +
            "donc comme un autre — et l'ordre des dossiers part chez Feedly, qui le garde pour son " +
            "application ; Inoreader n'a pas d'ordre de dossiers."
    ),
    AboutTopic(
        "Limites réseau et session expirée",
        "Trop de demandes d'affilée (erreur 429) affiche un message d'attente avec le délai demandé, jamais " +
            "confondu avec une session expirée. Une session morte est annoncée avec un raccourci " +
            "« Reconnecter » qui ouvre directement la page de connexion du compte concerné. Reconnecter un " +
            "compte déjà connu dont la dernière synchro réussie a moins d'un mois relance une synchronisation " +
            "normale, sans retélécharger tout l'historique."
    ),
    AboutTopic(
        "Statistiques de lecture",
        "L'écran Stats compte les articles ouverts, le temps de lecture par flux et les ouvertures par jour, sur " +
            "une journée, 7 jours, 30 jours, une année ou tout l'historique. Les traces de lecture survivent à la " +
            "suppression d'un flux ou d'un compte (elles s'affichent alors sous « Flux supprimé ») : la remise à " +
            "zéro est un bouton de cet écran, avec confirmation, et les compteurs repartent de là."
    ),
    AboutTopic(
        "Version et journal des modifications",
        "Le numéro de version avance tout seul à chaque modification de l'application. Toucher le numéro de " +
            "version avec sa date de build — en bas du menu ou sur cet écran — ouvre le journal des " +
            "modifications : chaque changement livré, avec sa date, son heure et son détail, depuis la " +
            "première version."
    ),
    AboutTopic(
        "Apparence et confort de lecture",
        "Thème de nuit (sombre, AMOLED), accent, fond, quatre tailles de police, échelles du menu " +
            "et de l'accueil : tout est réglable et exporté avec la sauvegarde. L'apparence automatique " +
            "suit la lumière ambiante — seuil et délai de bascule (3 secondes par défaut) se règlent."
    )
)
