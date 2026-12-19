// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
@file:OptIn(coil.annotation.ExperimentalCoilApi::class)

package com.pressia.ui

import com.pressia.appString

import androidx.compose.ui.res.stringResource

import com.pressia.AppLanguage
import com.pressia.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import kotlin.math.roundToInt
import java.util.Locale
import com.pressia.data.local.Prefs
import com.pressia.ui.theme.toHex
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Sous-pages des Réglages : le sommaire n'affiche aucun réglage, chaque entrée ouvre la sienne. */
private enum class SettingsPage { GENERAL, APPEARANCE, LISTS, ARTICLE, SPEECH, SYNC, STORAGE }

/** Sommaire des Réglages : une ligne par sous-page, avec la valeur courante en résumé. */
@Composable
private fun SettingsRoot(
    generalSummary: String,
    appearanceSummary: String,
    listsSummary: String,
    articleSummary: String,
    speechSummary: String,
    syncSummary: String,
    storageSummary: String,
    onOpen: (SettingsPage) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        SettingsEntry(Icons.Filled.Language, stringResource(R.string.settings_general), generalSummary) { onOpen(SettingsPage.GENERAL) }
        HorizontalDivider()
        SettingsEntry(Icons.Filled.Palette, stringResource(R.string.settings_appearance), appearanceSummary) { onOpen(SettingsPage.APPEARANCE) }
        HorizontalDivider()
        SettingsEntry(Icons.AutoMirrored.Filled.ViewList, stringResource(R.string.settings_lists), listsSummary) { onOpen(SettingsPage.LISTS) }
        HorizontalDivider()
        SettingsEntry(Icons.AutoMirrored.Filled.Article, stringResource(R.string.settings_article), articleSummary) { onOpen(SettingsPage.ARTICLE) }
        HorizontalDivider()
        SettingsEntry(Icons.AutoMirrored.Filled.VolumeUp, stringResource(R.string.settings_speech), speechSummary) { onOpen(SettingsPage.SPEECH) }
        HorizontalDivider()
        SettingsEntry(Icons.Filled.Sync, stringResource(R.string.settings_offline), syncSummary) { onOpen(SettingsPage.SYNC) }
        HorizontalDivider()
        SettingsEntry(Icons.Filled.Storage, stringResource(R.string.settings_storage), storageSummary) { onOpen(SettingsPage.STORAGE) }
    }
}

@Composable
private fun SettingsEntry(icon: ImageVector, title: String, summary: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
        Icon(Icons.Filled.ChevronRight, null)
    }
}

/** En-tête d'une sous-page : flèche retour vers le sommaire puis titre de la page. */
@Composable
private fun SettingsPageHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.ui_retour))
        }
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    }
}

/** Réglages façon Press + sync. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: PressVM) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    // Permission des notifications (Android 13+), demandée quand la notification de fond est activée.
    val askNotifications = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { }
    var night by remember { mutableStateOf("dark") }
    var lightThreshold by remember { mutableStateOf(1) }
    var lightDelay by remember { mutableStateOf(Prefs.LIGHT_DELAY_DEFAULT) }
    var statusBar by remember { mutableStateOf(Prefs.STATUS_BAR_AUTO) }
    var accent by remember { mutableStateOf("red") }
    var bg by remember { mutableStateOf("default") }
    var home by remember { mutableStateOf("subs") }
    var language by remember { mutableStateOf(AppLanguage.current) }
    var viewMode by remember { mutableStateOf("list") }
    var compactThreeLines by remember { mutableStateOf(false) }
    var readOnScroll by remember { mutableStateOf(false) }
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
    var articleSpeech by remember { mutableStateOf(false) }
    var speechVoice by remember { mutableStateOf("") }
    var speechPitch by remember { mutableIntStateOf(100) }
    var speechAutoNext by remember { mutableStateOf(false) }
    var showVoicePicker by remember { mutableStateOf(false) }
    // Vitesse en cours (bouton de l'écran article) : l'extrait de voix la respecte.
    val speechSpeed by vm.speechSpeed.collectAsState()
    // Voix que le moteur choisira à notre place (affichée sous « Automatique »).
    var doubleTap by remember { mutableStateOf(Prefs.DOUBLE_TAP_DEFAULT) }
    var artSwipeLeft by remember { mutableStateOf(Prefs.ARTICLE_SWIPE_LEFT_DEFAULT) }
    var artSwipeRight by remember { mutableStateOf(Prefs.ARTICLE_SWIPE_RIGHT_DEFAULT) }
    var artSwipeUp by remember { mutableStateOf(Prefs.ARTICLE_SWIPE_UP_DEFAULT) }
    var artSwipeDown by remember { mutableStateOf(Prefs.ARTICLE_SWIPE_DOWN_DEFAULT) }
    var drawerScale by remember { mutableStateOf(100) }
    var homeScale by remember { mutableStateOf(100) }
    var syncOnLaunch by remember { mutableStateOf(true) }
    var backgroundSyncHours by remember { mutableStateOf(0) }
    var backgroundSyncNotify by remember { mutableStateOf(false) }
    var feedlyKeepUnread by remember { mutableStateOf(true) }
    var showAccentPicker by remember { mutableStateOf(false) }
    var showBgPicker by remember { mutableStateOf(false) }
    var cacheInfo by remember { mutableStateOf("") }
    var cacheDetail by remember { mutableStateOf("") }
    var showArticleActions by remember { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf<SettingsPage?>(null) }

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
        language = AppLanguage.current
        lightThreshold = get(Prefs.LIGHT_THRESHOLD, 1)
        lightDelay = get(Prefs.LIGHT_DELAY, Prefs.LIGHT_DELAY_DEFAULT)
        statusBar = get(Prefs.STATUS_BAR, Prefs.STATUS_BAR_AUTO)
        viewMode = get(Prefs.VIEW_MODE, "list"); trailing = get(Prefs.TRAILING_ACTION, "read")
        compactThreeLines = get(Prefs.COMPACT_THREE_LINES, false)
        readOnScroll = get(Prefs.READ_ON_SCROLL, false)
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
        articleSpeech = get(Prefs.ARTICLE_SPEECH, false)
        speechVoice = get(Prefs.SPEECH_VOICE, "")
        speechPitch = get(Prefs.SPEECH_PITCH, 100)
        speechAutoNext = get(Prefs.SPEECH_AUTO_NEXT, false)
        doubleTap = get(Prefs.DOUBLE_TAP_ACTION, Prefs.DOUBLE_TAP_DEFAULT)
        artSwipeLeft = get(Prefs.ARTICLE_SWIPE_LEFT, Prefs.ARTICLE_SWIPE_LEFT_DEFAULT)
        artSwipeRight = get(Prefs.ARTICLE_SWIPE_RIGHT, Prefs.ARTICLE_SWIPE_RIGHT_DEFAULT)
        artSwipeUp = get(Prefs.ARTICLE_SWIPE_UP, Prefs.ARTICLE_SWIPE_UP_DEFAULT)
        artSwipeDown = get(Prefs.ARTICLE_SWIPE_DOWN, Prefs.ARTICLE_SWIPE_DOWN_DEFAULT)
        drawerScale = get(Prefs.DRAWER_TEXT_SCALE, 100); homeScale = get(Prefs.HOME_TEXT_SCALE, 100)
        syncOnLaunch = get(Prefs.SYNC_ON_LAUNCH, true)
        backgroundSyncHours = get(Prefs.BACKGROUND_SYNC_HOURS, 0)
        backgroundSyncNotify = get(Prefs.BACKGROUND_SYNC_NOTIFY, false)
        feedlyKeepUnread = get(Prefs.FEEDLY_KEEP_UNREAD, true)
        refreshCacheInfo()
    }

    LaunchedEffect(Unit) { reloadFromPrefs() }
    // Taille du cache à jour quand l'actualisation se termine (aussi sous nos yeux que de retour).
    LaunchedEffect(vm.refreshingFavicons) {
        if (!vm.refreshingFavicons) refreshCacheInfo()
    }
    suspend fun clearCache() {
        // `clearCache` du dépôt vide déjà les miniatures, le cache disque de Coil et les extraits.
        vm.repo.clearCache()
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
            it[Prefs.READ_ON_SCROLL] = readOnScroll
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
            it[Prefs.ARTICLE_SPEECH] = articleSpeech
            it[Prefs.SPEECH_VOICE] = speechVoice
            it[Prefs.SPEECH_PITCH] = speechPitch
            it[Prefs.SPEECH_AUTO_NEXT] = speechAutoNext
            it[Prefs.DOUBLE_TAP_ACTION] = doubleTap
            it[Prefs.ARTICLE_SWIPE_LEFT] = artSwipeLeft
            it[Prefs.ARTICLE_SWIPE_RIGHT] = artSwipeRight
            it[Prefs.ARTICLE_SWIPE_UP] = artSwipeUp
            it[Prefs.ARTICLE_SWIPE_DOWN] = artSwipeDown
            it[Prefs.DRAWER_TEXT_SCALE] = drawerScale
            it[Prefs.HOME_TEXT_SCALE] = homeScale
            it[Prefs.SYNC_ON_LAUNCH] = syncOnLaunch
            it[Prefs.BACKGROUND_SYNC_HOURS] = backgroundSyncHours
            it[Prefs.BACKGROUND_SYNC_NOTIFY] = backgroundSyncNotify
            it[Prefs.FEEDLY_KEEP_UNREAD] = feedlyKeepUnread
        }
        if (language != AppLanguage.current) AppLanguage.apply(ctx, language)
        // La planification suit le réglage tout de suite, sans attendre le prochain démarrage.
        com.pressia.data.sync.BackgroundSyncWorker.schedule(ctx, backgroundSyncHours, wifiOnly)
        vm.refresh()
    }

    val scroll = rememberScrollState()
    LaunchedEffect(page) { scroll.scrollTo(0) }
    val languageLabel = if (language.isBlank()) stringResource(R.string.settings_language_system)
        else Locale.forLanguageTag(language).getDisplayName(AppLanguage.locale()).replaceFirstChar { it.uppercase() }
    val appearanceLabel = if (night == "amoled") "AMOLED" else stringResource(R.string.opt_night_dark)
    val listsLabel = stringResource(
        when (viewMode) {
            "compact" -> R.string.opt_view_compact
            "card" -> R.string.opt_view_card
            "magazine" -> R.string.opt_view_magazine
            else -> R.string.opt_view_list
        }
    )
    val articleLabel = stringResource(R.string.settings_summary_text_size, fontSize)
    val speechLabel = when {
        !articleSpeech -> stringResource(R.string.settings_summary_off)
        speechVoice.isBlank() -> stringResource(
            R.string.settings_voice_auto_name,
            AppLanguage.locale().let { it.getDisplayName(it) }
        )
        else -> speechVoice
    }
    val syncLabel = if (interval <= 0) stringResource(R.string.settings_sync_manual)
        else stringResource(R.string.settings_sync_every, interval)
    val storageLabel = stringResource(
        R.string.settings_cache_used,
        cacheInfo.ifBlank { stringResource(R.string.settings_cache_computing) }
    )

    // Le retour système ramène au sommaire avant de quitter l'écran.
    BackHandler(enabled = page != null) { page = null }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.padding(horizontal = 8.dp, vertical = 8.dp).verticalScroll(scroll).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val current = page
            if (current == null) {
                SettingsRoot(
                    generalSummary = languageLabel,
                    appearanceSummary = appearanceLabel,
                    listsSummary = listsLabel,
                    articleSummary = articleLabel,
                    speechSummary = speechLabel,
                    syncSummary = syncLabel,
                    storageSummary = storageLabel,
                    onOpen = { page = it }
                )
            } else {
                SettingsPageHeader(
                    title = stringResource(
                        when (current) {
                            SettingsPage.GENERAL -> R.string.settings_general
                            SettingsPage.APPEARANCE -> R.string.settings_appearance
                            SettingsPage.LISTS -> R.string.settings_lists
                            SettingsPage.ARTICLE -> R.string.settings_article
                            SettingsPage.SPEECH -> R.string.settings_speech
                            SettingsPage.SYNC -> R.string.settings_offline
                            SettingsPage.STORAGE -> R.string.settings_storage
                        }
                    ),
                    onBack = { page = null }
                )
                when (current) {
                    SettingsPage.GENERAL -> {
                        SettingBox {
                            Text(stringResource(R.string.settings_language_choose))
                            // « Système » en tête, puis les langues par ordre alphabétique de leur nom.
                            val languageOptions = ArrayList<Pair<String, String>>()
                            languageOptions += "" to stringResource(R.string.settings_language_system)
                            languageOptions += com.pressia.SUPPORTED_LANGUAGES.map { tag ->
                                val locale = java.util.Locale.forLanguageTag(tag)
                                tag to locale.getDisplayName(locale).replaceFirstChar { it.uppercase() }
                            }.sortedBy { it.second.lowercase() }
                            var languageMenu by remember { mutableStateOf(false) }
                            androidx.compose.material3.ExposedDropdownMenuBox(
                                expanded = languageMenu,
                                onExpandedChange = { languageMenu = it }
                            ) {
                                OutlinedTextField(
                                    value = languageOptions.firstOrNull { it.first == language }?.second.orEmpty(),
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(languageMenu) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                    singleLine = true
                                )
                                ExposedDropdownMenu(expanded = languageMenu, onDismissRequest = { languageMenu = false }) {
                                    languageOptions.forEach { (id, l) ->
                                        DropdownMenuItem(
                                            text = { Text(l) },
                                            onClick = { language = id; languageMenu = false; save() },
                                            trailingIcon = { if (language == id) Icon(Icons.Filled.Check, null) }
                                        )
                                    }
                                }
                            }
                        }
                        SettingBox {
                            Text(stringResource(R.string.ui_page_de_demarrage))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("subs" to stringResource(R.string.nav_home), "stream" to stringResource(R.string.nav_all_articles)).forEach { (id, l) ->
                                    FilterChip(home == id, { home = id; save() }, { Text(l) })
                                }
                            }
                        }
                        SettingBox {
                            Text(stringResource(R.string.ui_dossiers_des_comptes))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(mergeFolders, { mergeFolders = true; save() }, { Text(stringResource(R.string.ui_fusionner)) })
                                FilterChip(!mergeFolders, { mergeFolders = false; save() }, { Text(stringResource(R.string.ui_separer)) })
                            }
                            Text(
                                if (mergeFolders) stringResource(R.string.settings_merge_helper)
                                else stringResource(R.string.settings_separate_helper),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    SettingsPage.APPEARANCE -> {
                        SettingBox {
                            Text(stringResource(R.string.ui_theme_de_nuit_bouton_nuit_du_menu))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("dark" to stringResource(R.string.opt_night_dark), "amoled" to "AMOLED").forEach { (id, l) ->
                                    FilterChip(night == id, { night = id; save() }, { Text(l) })
                                }
                            }
                            Text(
                                stringResource(R.string.settings_desc_1),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Text(stringResource(R.string.settings_light_threshold, lightThreshold))
                            CompactSlider(lightThreshold.toFloat(), { lightThreshold = it.toInt() }, valueRange = 0f..200f, steps = 199, onValueChangeFinished = { save() })
                            CurrentLuxText()
                            Text(
                                stringResource(R.string.settings_desc_2),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Text(stringResource(R.string.settings_light_delay, lightDelay))
                            CompactSlider(lightDelay.toFloat(), { lightDelay = it.toInt() }, valueRange = 1f..20f, steps = 18, onValueChangeFinished = { save() })
                            Text(
                                stringResource(R.string.settings_desc_3),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Text(stringResource(R.string.ui_barre_d_etat))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "auto" to stringResource(R.string.opt_status_auto),
                                    "black" to stringResource(R.string.opt_status_black),
                                    "app" to stringResource(R.string.ui_couleur_de_fond)
                                ).forEach { (id, l) ->
                                    FilterChip(statusBar == id, { statusBar = id; save() }, { Text(l) })
                                }
                            }
                            Text(
                                stringResource(R.string.settings_desc_4),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Text(stringResource(R.string.ui_couleur_dominante))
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
                                    Icon(Icons.Filled.Add, stringResource(R.string.ui_couleur_personnalisee))
                                }
                            }
                        }
                        SettingBox {
                            Text(stringResource(R.string.ui_couleur_de_fond))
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
                                    Icon(Icons.Filled.Add, stringResource(R.string.ui_couleur_personnalisee))
                                }
                            }
                        }
                        // Taille du texte du menu : sur un drawer très rempli, la taille par défaut ne laisse pas
                        // la place de tenir le nom des flux. Le réglage est en pourcentage, donc 100 % ne change rien.
                        SettingBox {
                            Text(stringResource(R.string.settings_font_drawer, drawerScale))
                            CompactSlider(drawerScale.toFloat(), { drawerScale = it.toInt() }, valueRange = 70f..140f, steps = 13, onValueChangeFinished = { save() })
                            Text(
                                stringResource(R.string.settings_desc_16),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Text(stringResource(R.string.settings_font_home, homeScale))
                            CompactSlider(homeScale.toFloat(), { homeScale = it.toInt() }, valueRange = 70f..140f, steps = 13, onValueChangeFinished = { save() })
                            Text(
                                stringResource(R.string.settings_desc_17),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    SettingsPage.LISTS -> {
                        SettingBox {
                            Text(stringResource(R.string.ui_vue_des_articles))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("compact" to stringResource(R.string.opt_view_compact), "list" to stringResource(R.string.opt_view_list), "card" to stringResource(R.string.opt_view_card), "magazine" to stringResource(R.string.opt_view_magazine)).forEach { (id, l) ->
                                    FilterChip(viewMode == id, { viewMode = id; save() }, { Text(l) })
                                }
                            }
                        }
                        SettingBox {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.ui_titre_sur_3_lignes_vue_compacte)); Spacer(Modifier.weight(1f))
                                Switch(compactThreeLines, { compactThreeLines = it; save() })
                            }
                            Text(
                                stringResource(R.string.settings_desc_13),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Text(stringResource(R.string.ui_bouton_de_raccourci_a_droite_de_chaque_article))
                            ActionDropDown(
                                options = listOf("search" to stringResource(R.string.ui_recherche), "star" to stringResource(R.string.ui_favoris), "read" to stringResource(R.string.opt_action_read), "share" to stringResource(R.string.ui_partager), "instapaper" to stringResource(R.string.ui_instapaper), "none" to stringResource(R.string.opt_action_none)),
                                selected = trailing,
                                label = stringResource(R.string.settings_shortcut_button),
                                onSelect = { trailing = it; save() }
                            )
                        }
                        SettingBox {
                            Text(stringResource(R.string.ui_glissement_d_un_article_vers_la_gauche))
                            ActionDropDown(
                                options = listOf("search" to stringResource(R.string.ui_recherche), "star" to stringResource(R.string.ui_favoris), "read" to stringResource(R.string.opt_action_read), "share" to stringResource(R.string.ui_partager), "instapaper" to stringResource(R.string.ui_instapaper), "none" to stringResource(R.string.opt_action_none)),
                                selected = swipe,
                                label = stringResource(R.string.settings_swipe_action),
                                onSelect = { swipe = it; save() }
                            )
                            Text(stringResource(R.string.ui_glissement_d_un_article_vers_la_droite))
                            ActionDropDown(
                                options = listOf("search" to stringResource(R.string.ui_recherche), "star" to stringResource(R.string.ui_favoris), "read" to stringResource(R.string.opt_action_read), "share" to stringResource(R.string.ui_partager), "instapaper" to stringResource(R.string.ui_instapaper), "none" to stringResource(R.string.opt_action_none)),
                                selected = swipeRight,
                                label = stringResource(R.string.settings_swipe_action),
                                onSelect = { swipeRight = it; save() }
                            )
                            Text(
                                stringResource(R.string.settings_desc_14),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val tapFav by vm.tapFaviconRead.collectAsState()
                        SettingBox {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(stringResource(R.string.ui_favicon_miniature_marque_lu_non_lu)); Spacer(Modifier.weight(1f)); Switch(tapFav, { scope.launch { vm.repo.prefs.set(com.pressia.data.local.Prefs.TAP_FAVICON_READ, it) } })
                            }
                            Text(
                                stringResource(R.string.settings_desc_15),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(stringResource(R.string.ui_marquer_lu_au_defilement)); Spacer(Modifier.weight(1f))
                                Switch(readOnScroll, { readOnScroll = it; save() })
                            }
                            Text(
                                stringResource(R.string.settings_desc_29),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingsSection(stringResource(R.string.settings_fonts))
                        SettingBox {
                            Text(stringResource(R.string.settings_font_title, titleFont))
                            CompactSlider(titleFont.toFloat(), { titleFont = it.toInt() }, valueRange = 8f..24f, steps = 15, onValueChangeFinished = { save() })
                        }
                        SettingBox {
                            Text(stringResource(R.string.settings_font_date, dateFont))
                            CompactSlider(dateFont.toFloat(), { dateFont = it.toInt() }, valueRange = 8f..16f, steps = 7, onValueChangeFinished = { save() })
                        }
                    }
                    SettingsPage.ARTICLE -> {
                        SettingBox {
                            Text(stringResource(R.string.ui_ouverture_des_articles))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("internal" to stringResource(R.string.opt_open_internal), "custom" to stringResource(R.string.opt_open_custom), "external" to stringResource(R.string.opt_open_external)).forEach { (id, l) ->
                                    FilterChip(openMode == id, { openMode = id; save() }, { Text(l) })
                                }
                            }
                            Text(
                                when (openMode) {
                                    "external" -> stringResource(R.string.settings_open_external)
                                    "custom" -> stringResource(R.string.settings_open_custom)
                                    else -> stringResource(R.string.settings_open_internal)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(stringResource(R.string.ui_readability_persistant)); Spacer(Modifier.weight(1f))
                                Switch(readabilitySticky, { readabilitySticky = it; save() })
                            }
                            Text(
                                stringResource(R.string.settings_desc_5),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Text(stringResource(R.string.ui_double_tap_sur_un_article))
                            ActionDropDown(
                                options = DOUBLE_TAP_IDS.map { it to stringResource(articleNavRes(it)) },
                                selected = doubleTap,
                                label = stringResource(R.string.settings_double_tap),
                                onSelect = { doubleTap = it; save() }
                            )
                            Text(
                                stringResource(R.string.settings_desc_6),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Text(stringResource(R.string.ui_balayage_gauche_dans_un_article))
                            ActionDropDown(
                                options = ARTICLE_SWIPE_IDS.filter { it != "newer" }.map { it to stringResource(articleNavRes(it)) },
                                selected = artSwipeLeft,
                                label = stringResource(R.string.settings_swipe_left),
                                onSelect = { artSwipeLeft = it; save() }
                            )
                            Text(stringResource(R.string.ui_balayage_droit_dans_un_article))
                            ActionDropDown(
                                options = ARTICLE_SWIPE_IDS.filter { it != "older" }.map { it to stringResource(articleNavRes(it)) },
                                selected = artSwipeRight,
                                label = stringResource(R.string.settings_swipe_right),
                                onSelect = { artSwipeRight = it; save() }
                            )
                            Text(
                                stringResource(R.string.settings_desc_7),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(stringResource(R.string.ui_balayage_vers_le_haut_dans_un_article_une_fois_l))
                            ActionDropDown(
                                options = ARTICLE_SWIPE_IDS.filter { it != "newer" }.map { it to stringResource(articleNavRes(it)) },
                                selected = artSwipeUp,
                                label = stringResource(R.string.settings_swipe_up),
                                onSelect = { artSwipeUp = it; save() }
                            )
                            Text(stringResource(R.string.ui_balayage_vers_le_bas_dans_un_article_une_fois_le))
                            ActionDropDown(
                                options = ARTICLE_SWIPE_IDS.filter { it != "older" }.map { it to stringResource(articleNavRes(it)) },
                                selected = artSwipeDown,
                                label = stringResource(R.string.settings_swipe_down),
                                onSelect = { artSwipeDown = it; save() }
                            )
                            Text(
                                stringResource(R.string.settings_desc_8),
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
                                    Text(stringResource(R.string.ui_icones_d_action_de_l_ecran_article))
                                    val actionLabels = ArrayList<String>()
                                    for (id in articleActions) actionLabels += stringResource(articleActionRes(id))
                                    Text(
                                        if (articleActions.isEmpty()) stringResource(R.string.article_actions_none)
                                        else actionLabels.joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Filled.ChevronRight, stringResource(R.string.ui_modifier_2))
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
                                stringResource(R.string.settings_desc_12),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingsSection(stringResource(R.string.settings_fonts))
                        SettingBox {
                            Text(stringResource(R.string.settings_font_article_title, articleTitle))
                            CompactSlider(articleTitle.toFloat(), { articleTitle = it.toInt() }, valueRange = 8f..28f, steps = 19, onValueChangeFinished = { save() })
                        }
                        SettingBox {
                            Text(stringResource(R.string.settings_font_article_text, fontSize))
                            CompactSlider(fontSize.toFloat(), { fontSize = it.toInt() }, valueRange = 8f..24f, steps = 15, onValueChangeFinished = { save() })
                        }
                    }
                    SettingsPage.SPEECH -> {
                        SettingBox {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(stringResource(R.string.ui_ecouter_l_article_synthese_vocale)); Spacer(Modifier.weight(1f))
                                Switch(articleSpeech, { articleSpeech = it; save() })
                            }
                            Text(
                                stringResource(R.string.settings_desc_9),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Row(
                                Modifier.fillMaxWidth().clickable { showVoicePicker = true },
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(stringResource(R.string.ui_voix_de_la_lecture))
                                    Text(
                                        if (speechVoice.isNotBlank()) speechVoice
                                        else stringResource(
                                            R.string.settings_voice_auto_name,
                                            com.pressia.AppLanguage.locale().let { it.getDisplayName(it) }
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Filled.ChevronRight, stringResource(R.string.ui_choisir_la_voix))
                            }
                            Text(
                                if (speechVoice.isBlank())
                                    stringResource(
                                        R.string.settings_voice_auto_for,
                                        com.pressia.AppLanguage.locale().let { it.getDisplayName(it) }
                                    )
                                else stringResource(R.string.settings_voice_list_help),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Text(stringResource(R.string.settings_pitch, pitchLabel(speechPitch / 100f)))
                            CompactSlider(
                                value = speechPitch / 100f,
                                onValueChange = { v ->
                                    speechPitch = ((v * 10).roundToInt() * 10).coerceIn(80, 120)
                                },
                                onValueChangeFinished = { save() },
                                valueRange = 0.8f..1.2f,
                                steps = 3
                            )
                            Text(
                                stringResource(R.string.settings_desc_10),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(stringResource(R.string.ui_enchainer_l_article_suivant_plus_ancien)); Spacer(Modifier.weight(1f))
                                Switch(speechAutoNext, { speechAutoNext = it; save() })
                            }
                            Text(
                                stringResource(R.string.settings_desc_11),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (showVoicePicker) {
                            VoicePickerDialog(
                                selected = speechVoice,
                                speed = speechSpeed / 100f,
                                pitch = speechPitch / 100f,
                                onDismiss = { showVoicePicker = false },
                                onSelect = { speechVoice = it; save() }
                            )
                        }
                    }
                    SettingsPage.SYNC -> {
                        // Vue d'ensemble de la section : le volume et la fréquence se règlent plus bas, chacun
                        // dans son encadré — la phrase était au milieu des interrupteurs, sans lien avec eux.
                        Text(
                            stringResource(R.string.settings_desc_18),
                            style = MaterialTheme.typography.bodySmall
                        )
                        SettingBox {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(stringResource(R.string.ui_synchroniser_au_lancement)); Spacer(Modifier.weight(1f))
                                Switch(syncOnLaunch, { syncOnLaunch = it; save() })
                            }
                            Text(
                                stringResource(R.string.settings_desc_19),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Text(
                                if (backgroundSyncHours <= 0) stringResource(R.string.settings_bg_off)
                                else stringResource(R.string.settings_bg_every, backgroundSyncHours)
                            )
                            // 0 = coupée, 1..24 heures entières (23 crans intermédiaires).
                            CompactSlider(
                                backgroundSyncHours.toFloat(),
                                { backgroundSyncHours = it.toInt() },
                                valueRange = 0f..24f,
                                steps = 23,
                                onValueChangeFinished = { save() }
                            )
                            Text(
                                stringResource(R.string.settings_desc_20),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(stringResource(R.string.settings_bg_notify)); Spacer(Modifier.weight(1f))
                                Switch(backgroundSyncNotify, {
                                    backgroundSyncNotify = it
                                    save()
                                    if (it && android.os.Build.VERSION.SDK_INT >= 33 &&
                                        androidx.core.content.ContextCompat.checkSelfPermission(
                                            ctx, android.Manifest.permission.POST_NOTIFICATIONS
                                        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                                    ) {
                                        askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                })
                            }
                            Text(
                                stringResource(R.string.settings_desc_bg_notify),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(stringResource(R.string.ui_garder_non_lu_au_dela_des_31_jours)); Spacer(Modifier.weight(1f))
                                Switch(feedlyKeepUnread, { feedlyKeepUnread = it; save() })
                            }
                            Text(
                                stringResource(R.string.settings_desc_21),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(stringResource(R.string.ui_wi_fi_uniquement)); Spacer(Modifier.weight(1f)); Switch(wifiOnly, { wifiOnly = it; save() })
                            }
                        }
                        SettingBox {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(stringResource(R.string.ui_images_hors_ligne)); Spacer(Modifier.weight(1f)); Switch(imagesOffline, { imagesOffline = it; save() })
                            }
                            Text(
                                stringResource(R.string.settings_desc_22),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Text(stringResource(R.string.settings_max_items, maxItems))
                            CompactSlider(maxItems.toFloat(), { maxItems = it.toInt() }, valueRange = 100f..10000f, steps = 99, onValueChangeFinished = { save() })
                        }
                        SettingBox {
                            Text(
                                if (historyMonths <= 0) stringResource(R.string.settings_history_unlimited)
                                else stringResource(R.string.settings_history_months, historyMonths)
                            )
                            // 0 = illimité, 1..36 mois calendaires (défaut 1, fenêtre Feedly ~31 j) : la
                            // fenêtre borne la synchronisation (pages remontées) **et** la rétention — les
                            // articles plus vieux partent, favoris toujours gardés. Le quota par flux reste
                            // le second garde-fou.
                            CompactSlider(historyMonths.toFloat(), { historyMonths = it.toInt() }, valueRange = 0f..36f, steps = 35, onValueChangeFinished = { save() })
                            Text(
                                stringResource(R.string.settings_desc_23),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Text(
                                if (interval <= 0) stringResource(R.string.settings_sync_manual)
                                else stringResource(R.string.settings_sync_every, interval)
                            )
                            // 73 crans de 10 min sur 0..720 : le défaut de 10 min est sélectionnable au cran près.
                            CompactSlider(interval.toFloat(), { interval = it.toInt() }, valueRange = 0f..720f, steps = 71, onValueChangeFinished = { save() })
                        }
                    }
                    SettingsPage.STORAGE -> {
                        SettingBox {
                            Text(
                                stringResource(
                                    R.string.settings_cache_used,
                                    cacheInfo.ifBlank { stringResource(R.string.settings_cache_computing) }
                                )
                            )
                            if (cacheDetail.isNotBlank()) {
                                Text(
                                    stringResource(R.string.settings_cache_detail, cacheDetail),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                var confirmClear by remember { mutableStateOf(false) }
                                Button({ confirmClear = true }) { Text(stringResource(R.string.ui_vider_le_cache)) }
                                if (confirmClear) AlertDialog(
                                    onDismissRequest = { confirmClear = false },
                                    title = { Text(stringResource(R.string.ui_vider_le_cache_2)) },
                                    text = {
                                        Text(stringResource(R.string.settings_clear_cache_body))
                                    },
                                    confirmButton = {
                                        TextButton({
                                            confirmClear = false
                                            scope.launch { clearCache(); toast(ctx, ctx.getString(R.string.ui_cache_vide)) }
                                        }) { Text(stringResource(R.string.ui_vider)) }
                                    },
                                    dismissButton = { TextButton({ confirmClear = false }) { Text(stringResource(R.string.ui_annuler)) } }
                                )
                            }
                        }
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
                                    if (vm.refreshingFavicons) stringResource(R.string.settings_refreshing) else stringResource(R.string.settings_refresh_favicons),
                                    textAlign = TextAlign.Center
                                )
                            }
                            Text(
                                stringResource(R.string.settings_desc_24),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        SettingBox {
                            Text(stringResource(R.string.ui_favicons_agregateur_ou_sources_en_direct))
                            FaviconSourceRow(
                                faviconSource == com.pressia.data.FAVICON_SOURCE_AGGREGATOR,
                                stringResource(R.string.favicon_source_aggregator),
                                stringResource(R.string.favicon_source_aggregator_desc),
                                refreshing = vm.refreshingFavicons
                            ) { pickFaviconSource(com.pressia.data.FAVICON_SOURCE_AGGREGATOR) }
                            FaviconSourceRow(
                                faviconSource == com.pressia.data.FAVICON_SOURCE_DIRECT,
                                stringResource(R.string.favicon_source_direct),
                                stringResource(R.string.favicon_source_direct_desc),
                                refreshing = vm.refreshingFavicons
                            ) { pickFaviconSource(com.pressia.data.FAVICON_SOURCE_DIRECT) }
                            Text(
                                stringResource(R.string.settings_desc_25),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            // Réserve pour le bandeau de synchro posé en bas de l'écran.
            Spacer(Modifier.height(72.dp))
        }
        ColumnPositionIndicator(scroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = ScrollBarInset))
    }
    if (showAccentPicker) {
        ColorPickerDialog(stringResource(R.string.ui_couleur_dominante), accent, { showAccentPicker = false }) {
            accent = it; showAccentPicker = false; save()
        }
    }
    if (showBgPicker) {
        ColorPickerDialog(stringResource(R.string.ui_couleur_de_fond), bg, { showBgPicker = false }) {
            bg = it; showBgPicker = false; save()
        }
    }
}

/**
 * Séparateur de section des Réglages : filet discret puis titre coloré, pour séparer les
 * sous-groupes d'une sous-page (les tailles de police, par exemple).
 */
@Composable
internal fun SettingsSection(title: String) {
    HorizontalDivider(Modifier.padding(top = 4.dp))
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
            sensor == null -> stringResource(R.string.settings_current_lux_none)
            lux == null -> stringResource(R.string.settings_current_lux_measuring)
            else -> stringResource(R.string.settings_current_lux, (lux ?: 0f).roundToInt())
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
                Text(stringResource(R.string.settings_color_hue, hsv[0].toInt()))
                CompactSlider(hsv[0], { hsv = floatArrayOf(it, hsv[1], hsv[2]) }, valueRange = 0f..360f)
                Text(stringResource(R.string.settings_color_saturation, (hsv[1] * 100).toInt()))
                CompactSlider(hsv[1], { hsv = floatArrayOf(hsv[0], it, hsv[2]) }, valueRange = 0f..1f)
                Text(stringResource(R.string.settings_color_lightness, (hsv[2] * 100).toInt()))
                CompactSlider(hsv[2], { hsv = floatArrayOf(hsv[0], hsv[1], it) }, valueRange = 0f..1f)
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onDismiss) { Text(stringResource(R.string.ui_annuler)) }
                    Spacer(Modifier.width(8.dp))
                    Button({ onPick(color.toHex()) }) { Text(stringResource(R.string.ui_valider)) }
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
                Text(stringResource(R.string.ui_icones_d_action), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.settings_desc_26),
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
                        Text(stringResource(articleActionRes(id)), Modifier.weight(1f))
                        IconButton({ move(id, -1) }, enabled = enabled && pos > 0) {
                            Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.ui_monter))
                        }
                        IconButton({ move(id, 1) }, enabled = enabled && pos < selected.lastIndex) {
                            Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.ui_descendre))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onDismiss) { Text(stringResource(R.string.ui_fermer)) }
                }
            }
        }
    }
}

/** Libellé d'une langue (`fr` → « Français »). */
private fun langLabel(code: String, locale: java.util.Locale): String =
    Locale.forLanguageTag(code).getDisplayName(locale)
        .replaceFirstChar { it.uppercase() }


/** Ligne secondaire d'une voix : qualité, démarrage, synthèse, langue et identifiant. */
private fun voiceDetails(v: Voice, ctx: android.content.Context): String {
    val quality = ctx.getString(when (v.quality) {
        Voice.QUALITY_VERY_LOW -> R.string.voice_quality_very_low
        Voice.QUALITY_LOW -> R.string.voice_quality_low
        Voice.QUALITY_NORMAL -> R.string.voice_quality_normal
        Voice.QUALITY_HIGH -> R.string.voice_quality_high
        Voice.QUALITY_VERY_HIGH -> R.string.voice_quality_very_high
        else -> R.string.voice_quality_unknown
    })
    val latency = when (v.latency) {
        Voice.LATENCY_VERY_LOW -> ctx.getString(R.string.voice_latency_very_low)
        Voice.LATENCY_LOW -> ctx.getString(R.string.voice_latency_low)
        Voice.LATENCY_NORMAL -> ctx.getString(R.string.voice_latency_normal)
        Voice.LATENCY_HIGH -> ctx.getString(R.string.voice_latency_high)
        Voice.LATENCY_VERY_HIGH -> ctx.getString(R.string.voice_latency_very_high)
        else -> null
    }
    val net = ctx.getString(if (v.isNetworkConnectionRequired) R.string.voice_net_required else R.string.voice_offline)
    return listOfNotNull(quality, latency, net, v.locale.toLanguageTag(), v.name)
        .joinToString(" · ")
}

/** Phrase prononcée par la prévisualisation d'une voix. */
private fun voiceSample(ctx: android.content.Context) = ctx.appString(R.string.tts_preview_text)

/**
 * Choix de la voix de lecture : moteur, langues disponibles, voix installées triées par qualité
 * avec démarrage, synthèse et identifiant, et un extrait par voix. « Automatique », en tête et
 * mis en avant, revient à la voix par défaut.
 */
@Composable
private fun VoicePickerDialog(
    selected: String,
    speed: Float,
    pitch: Float,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val ctx = LocalContext.current
    // Locale de la configuration, lue par composition : `Locale.getDefault()` ne se recomposerait
    // pas au changement de langue (lint : NonObservableLocale).
    val uiLocale = com.pressia.AppLanguage.locale()
    var voices by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var engineLabel by remember { mutableStateOf("") }
    var lang by remember { mutableStateOf(uiLocale.language) }
    var sampleEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    val main = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    DisposableEffect(Unit) {
        var engine: TextToSpeech? = null
        var status: Int? = null
        var published = false
        fun publish() {
            val e = engine ?: return
            val st = status ?: return
            if (published) return
            published = true
            sampleEngine = e
            if (st == TextToSpeech.SUCCESS) {
                engineLabel = e.engines.firstOrNull { it.name == e.defaultEngine }?.label.orEmpty()
                voices = e.voices.orEmpty()
                    .filterNot {
                        it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
                    }
                    .sortedWith(
                        compareByDescending<Voice> { it.quality }
                            .thenBy { it.latency }
                            .thenBy { it.isNetworkConnectionRequired }
                            .thenBy { it.name }
                    )
                e.setOnUtteranceProgressListener(
                    object : android.speech.tts.UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) {}
                        override fun onError(utteranceId: String?) {
                            main.post { toast(ctx, ctx.getString(R.string.ui_extrait_indisponible_pour_cette_voix)) }
                        }
                    }
                )
                val langs = voices.map { it.locale.language }.distinct()
                if (lang !in langs) lang = langs.firstOrNull() ?: lang
            }
            loading = false
        }
        engine = TextToSpeech(ctx) { s -> status = s; publish() }
        // Certains moteurs rappellent `onInit` avant même que le champ soit affecté.
        if (status != null) publish()
        onDispose { engine?.shutdown() }
    }
    fun preview(v: Voice) {
        val e = sampleEngine ?: return
        if (runCatching { e.setVoice(v) }.getOrDefault(TextToSpeech.ERROR) != TextToSpeech.SUCCESS) {
            toast(ctx, ctx.getString(R.string.ui_voix_indisponible_installez_la_dans_les_reglages))
            return
        }
        e.setSpeechRate(speed)
        e.setPitch(pitch)
        if (e.speak(voiceSample(ctx), TextToSpeech.QUEUE_FLUSH, null, "voix:${v.name}") ==
            TextToSpeech.ERROR
        ) {
            toast(ctx, ctx.getString(R.string.ui_extrait_indisponible_pour_cette_voix))
        }
    }
    val langs = remember(voices) {
        voices.map { it.locale.language }.distinct().sortedWith(
            compareBy<String> { it != uiLocale.language }
                .thenBy { langLabel(it, uiLocale) }
        )
    }
    val shown = voices.filter { it.locale.language == lang }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Card {
            Column(Modifier.padding(20.dp)) {
                Text(stringResource(R.string.ui_voix_de_la_lecture), style = MaterialTheme.typography.titleLarge)
                if (engineLabel.isNotBlank()) Text(
                    stringResource(R.string.settings_engine, engineLabel),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    stringResource(R.string.settings_desc_27),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (langs.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        langs.forEach { l ->
                            FilterChip(l == lang, { lang = l }, { Text(langLabel(l, uiLocale)) })
                        }
                    }
                }
                LazyColumn(Modifier.padding(top = 8.dp).heightIn(max = 380.dp)) {
                    item {
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                                .clickable { onSelect("") }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            RadioButton(selected.isBlank(), { onSelect("") })
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.opt_status_auto),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    stringResource(
                                        R.string.settings_voice_auto_for,
                                        uiLocale.let { it.getDisplayName(it) }
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (loading) {
                        item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(12.dp)) }
                    } else if (shown.isEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.settings_desc_28),
                                Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(shown, key = { it.name }) { v ->
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable { onSelect(v.name) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            RadioButton(v.name == selected, { onSelect(v.name) })
                            Column(Modifier.weight(1f)) {
                                Text(
                                    v.locale.getDisplayName(uiLocale)
                                        .replaceFirstChar { it.uppercase() }
                                )
                                Text(
                                    voiceDetails(v, ctx),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton({ preview(v) }) {
                                Icon(Icons.Filled.VolumeUp, stringResource(R.string.ui_ecouter_cette_voix))
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onDismiss) { Text(stringResource(R.string.ui_fermer)) }
                }
            }
        }
    }
}
