// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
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

/** Réglages façon Press + sync. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: PressVM) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var night by remember { mutableStateOf("dark") }
    var lightThreshold by remember { mutableStateOf(1) }
    var lightDelay by remember { mutableStateOf(Prefs.LIGHT_DELAY_DEFAULT) }
    var statusBar by remember { mutableStateOf(Prefs.STATUS_BAR_AUTO) }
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
    var faviconSource by remember { mutableStateOf(com.pressia.data.FAVICON_SOURCE_DIRECT) }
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
        statusBar = get(Prefs.STATUS_BAR, Prefs.STATUS_BAR_AUTO)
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
        faviconSource = get(Prefs.FAVICON_SOURCE, com.pressia.data.FAVICON_SOURCE_DIRECT)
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
            it[Prefs.STATUS_BAR] = statusBar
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
    Column(Modifier.padding(horizontal = 8.dp, vertical = 8.dp).verticalScroll(scroll).fillMaxSize(),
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
            Text("Barre d'état")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "auto" to "Automatique",
                    "black" to "Noir",
                    "app" to "Couleur du fond"
                ).forEach { (id, l) ->
                    FilterChip(statusBar == id, { statusBar = id; save() }, { Text(l) })
                }
            }
            Text(
                "En automatique, la barre d'état passe en noir quand le téléphone a des boutons de " +
                    "navigation en bas, et prend la couleur de fond de l'application en navigation par " +
                    "geste. Les deux autres choix forcent l'un ou l'autre.",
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
                "Icônes via le service Google : le domaine de chaque flux suivi lui est envoyé.",
                refreshing = vm.refreshingFavicons
            ) { pickFaviconSource(com.pressia.data.FAVICON_SOURCE_AGGREGATOR) }
            FaviconSourceRow(
                faviconSource == com.pressia.data.FAVICON_SOURCE_DIRECT,
                "Sources en direct",
                "Icônes déclarées par les sites eux-mêmes (repli : /favicon.ico). Défaut.",
                refreshing = vm.refreshingFavicons
            ) { pickFaviconSource(com.pressia.data.FAVICON_SOURCE_DIRECT) }
            Text(
                "« Sources en direct » ne contacte que les sites que vous suivez ; « Agrégateur » " +
                    "transmet leur domaine à Google à chaque passe de favicons (une fois par mois).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // Le bandeau de synchro se pose au-dessus du bas de l'écran, par-dessus le contenu :
        // sans cette réserve, la dernière section (Favicons) restait cachée derrière lui sans
        // qu'on puisse défiler plus bas pour la lire.
        Spacer(Modifier.height(72.dp))
        }
        ColumnPositionIndicator(scroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = ScrollBarInset))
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

/**
 * Séparateur de section des Réglages : filet discret puis titre coloré, pour regrouper les
 * options par usage plutôt que de les aligner en un seul bloc. Le premier titre de l'écran se
 * passe du filet (la barre du haut fait déjà la séparation) — voir [first].
 */
@Composable
internal fun SettingsSection(title: String, first: Boolean = false) {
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
internal fun SettingBox(content: @Composable ColumnScope.() -> Unit) {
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
internal fun CurrentLuxText() {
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


/** Choix radio d'une source de favicons (même motif que le mode d'envoi Instapaper). */
@Composable
internal fun FaviconSourceRow(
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
 * Liste déroulante de choix d'action (raccourci, glissement) : affiche le libellé courant,
 * ouvre la liste au toucher. Remplace les rangées de pastilles, illisibles dès qu'il y a
 * plus de quatre choix.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ActionDropDown(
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

/** Modale de choix des icônes d'action de l'écran article : visibilité + ordre. */
@Composable
internal fun ArticleActionsDialog(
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
