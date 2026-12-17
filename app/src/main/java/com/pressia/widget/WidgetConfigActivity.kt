// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pressia.AppLanguage
import com.pressia.R
import com.pressia.data.Rule
import com.pressia.data.WIDGET_ALL
import com.pressia.data.WIDGET_BG_DEFAULT
import com.pressia.data.WIDGET_CORNER_DEFAULT
import com.pressia.data.WIDGET_COUNT_SIZE_DEFAULT
import com.pressia.data.WIDGET_FG_DEFAULT
import com.pressia.data.WIDGET_HOURS
import com.pressia.data.WIDGET_MAX_ARTICLES
import com.pressia.data.WIDGET_META_SIZE_DEFAULT
import com.pressia.data.WIDGET_OPACITY_DEFAULT
import com.pressia.data.WIDGET_RULE
import com.pressia.data.WIDGET_SCOPE
import com.pressia.data.WIDGET_SINCE
import com.pressia.data.WIDGET_TITLE_LINES_DEFAULT
import com.pressia.data.WIDGET_TITLE_SIZE_DEFAULT
import com.pressia.data.WidgetConfig
import com.pressia.data.widgetCountTitleSp
import com.pressia.di.Locator
import com.pressia.ui.ColorPickerDialog
import com.pressia.ui.ColumnPositionIndicator
import com.pressia.ui.ScopeChoiceRow
import com.pressia.ui.ScopeEntry
import com.pressia.ui.ScrollBarInset
import com.pressia.ui.scopeEntries
import com.pressia.ui.theme.PressIATheme
import com.pressia.ui.theme.parseHexColor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Fenêtre de configuration d'un widget (à l'ajout, et par « Modifier » sur les versions qui le
 * proposent) : tout, les articles récents, une règle, ou un flux / un dossier, plus l'apparence
 * (opacité, couleurs, tailles, arrondi) et la mise en page (titre, nombre d'articles).
 */
class WidgetConfigActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        AppLanguage.load(newBase)
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        // Un widget de compteur a sa propre fenêtre : titre libre + portée à compter.
        val providerClass = AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId)
            ?.provider?.className
        if (providerClass != PressWidgetProvider::class.java.name &&
            providerClass != UnreadCountWidgetProvider::class.java.name
        ) {
            finish()
            return
        }
        val countWidget = providerClass == UnreadCountWidgetProvider::class.java.name
        // Tant que la fenêtre n'a pas rendu RESULT_OK, le système retire le widget ajouté.
        setResult(RESULT_CANCELED)
        setContent {
            PressIATheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    WidgetConfigScreen(
                        widgetId = widgetId,
                        countWidget = countWidget,
                        onDone = {
                            setResult(
                                RESULT_OK,
                                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                            )
                            finish()
                        },
                        onCancel = { finish() }
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetConfigScreen(
    widgetId: Int,
    countWidget: Boolean,
    onDone: () -> Unit,
    onCancel: () -> Unit
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val repo = remember { Locator.repo(ctx) }
    val scope = rememberCoroutineScope()
    val countDefaultTitle = stringResource(R.string.widget_count_title_default)
    var rules by remember { mutableStateOf<List<Rule>>(emptyList()) }
    var entries by remember { mutableStateOf<List<ScopeEntry>>(emptyList()) }
    var mode by remember { mutableStateOf(WIDGET_ALL) }
    var hours by remember { mutableStateOf(6) }
    var ruleId by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<ScopeEntry?>(null) }
    var countAll by remember { mutableStateOf(true) }
    var title by remember { mutableStateOf("") }
    var opacity by remember { mutableStateOf(WIDGET_OPACITY_DEFAULT) }
    var bgColor by remember { mutableStateOf(WIDGET_BG_DEFAULT) }
    var fgColor by remember { mutableStateOf(WIDGET_FG_DEFAULT) }
    var titleSize by remember { mutableStateOf(WIDGET_TITLE_SIZE_DEFAULT) }
    var metaSize by remember { mutableStateOf(WIDGET_META_SIZE_DEFAULT) }
    var cornerRadius by remember { mutableStateOf(WIDGET_CORNER_DEFAULT) }
    var showTitle by remember { mutableStateOf(true) }
    var maxArticles by remember { mutableStateOf(WIDGET_MAX_ARTICLES) }
    var fontFamily by remember { mutableStateOf("") }
    var countFontSize by remember { mutableStateOf(WIDGET_COUNT_SIZE_DEFAULT) }
    var titleLines by remember { mutableStateOf(WIDGET_TITLE_LINES_DEFAULT) }
    var pickBg by remember { mutableStateOf(false) }
    var pickFg by remember { mutableStateOf(false) }
    // Widget déjà configuré (bouton « Modifier » du lanceur) : le bouton enregistre, il n'ajoute pas.
    var existing by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        rules = repo.rulesFlow.first()
        entries = scopeEntries(repo.folders(), repo.subscriptions())
        // Reconfiguration : la fenêtre repart de la configuration enregistrée.
        val saved = repo.widgetConfigs().firstOrNull { it.id == widgetId }
        if (saved != null) {
            existing = true
            mode = saved.mode
            hours = saved.hours
            ruleId = saved.ruleId
            picked = entries.firstOrNull {
                it.scope.feedId == saved.scopeId || it.scope.categoryId == saved.scopeId
            }
            opacity = saved.opacity
            bgColor = saved.bgColor
            fgColor = saved.fgColor
            titleSize = saved.titleSize
            metaSize = saved.metaSize
            cornerRadius = saved.cornerRadius
            showTitle = saved.showTitle
            maxArticles = saved.maxArticles
            fontFamily = saved.fontFamily
            countFontSize = saved.countFontSize
            titleLines = saved.titleLines
            title = saved.label
            if (countWidget) {
                countAll = saved.mode != WIDGET_SCOPE || saved.scopeId.isBlank()
            }
        }
    }
    val canAdd = if (countWidget) countAll || picked != null else when (mode) {
        WIDGET_RULE -> ruleId.isNotBlank()
        WIDGET_SCOPE -> picked != null
        else -> true
    }
    val bigDefaultTitle = when (mode) {
        WIDGET_SINCE -> stringResource(R.string.widget_since, hours)
        WIDGET_RULE -> rules.firstOrNull { it.id == ruleId }?.name
            ?: stringResource(R.string.widget_mode_rule)
        WIDGET_SCOPE -> picked?.scope?.label ?: stringResource(R.string.widget_mode_scope)
        else -> stringResource(R.string.nav_all_articles)
    }
    val previewTitle = title.trim().ifBlank {
        if (countWidget) countDefaultTitle else bigDefaultTitle
    }
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
        Column(
            Modifier.fillMaxSize()
                .verticalScroll(scroll)
                .padding(start = 16.dp, top = 16.dp, end = 20.dp, bottom = 16.dp)
        ) {
            Text(
                stringResource(R.string.widget_config_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.widget_config_intro), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                label = { Text(stringResource(R.string.widget_count_title_label)) },
                placeholder = { Text(previewTitle) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            if (countWidget) {
                ModeRow(stringResource(R.string.nav_all_articles), countAll) { countAll = true }
                if (entries.isEmpty()) {
                    Text(
                        stringResource(R.string.widget_no_feeds),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 40.dp, top = 4.dp, bottom = 4.dp)
                    )
                } else {
                    entries.forEach { entry ->
                        ScopeChoiceRow(entry, !countAll && picked == entry) {
                            countAll = false
                            picked = entry
                        }
                    }
                }
            } else {
                ModeRow(stringResource(R.string.nav_all_articles), mode == WIDGET_ALL) { mode = WIDGET_ALL }
                ModeRow(stringResource(R.string.widget_mode_since), mode == WIDGET_SINCE) { mode = WIDGET_SINCE }
                if (mode == WIDGET_SINCE) {
                    Text(stringResource(R.string.widget_hours), style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WIDGET_HOURS.forEach { h ->
                            FilterChip(
                                selected = hours == h,
                                onClick = { hours = h },
                                label = { Text("$h") }
                            )
                        }
                    }
                }
                ModeRow(stringResource(R.string.widget_mode_rule), mode == WIDGET_RULE) { mode = WIDGET_RULE }
                if (mode == WIDGET_RULE) {
                    if (rules.isEmpty()) {
                        Text(
                            stringResource(R.string.widget_no_rules),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 40.dp, top = 4.dp, bottom = 4.dp)
                        )
                    } else {
                        rules.forEach { rule ->
                            SubRow(rule.name, mode == WIDGET_RULE && ruleId == rule.id) {
                                mode = WIDGET_RULE
                                ruleId = rule.id
                            }
                        }
                    }
                }
                ModeRow(stringResource(R.string.widget_mode_scope), mode == WIDGET_SCOPE) { mode = WIDGET_SCOPE }
                if (mode == WIDGET_SCOPE) {
                    if (entries.isEmpty()) {
                        Text(
                            stringResource(R.string.widget_no_feeds),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 40.dp, top = 4.dp, bottom = 4.dp)
                        )
                    } else {
                        entries.forEach { entry ->
                            ScopeChoiceRow(entry, picked == entry) {
                                mode = WIDGET_SCOPE
                                picked = entry
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.widget_style_section),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            WidgetStylePreview(
                countWidget = countWidget,
                previewTitle = previewTitle,
                bgColor = bgColor,
                fgColor = fgColor,
                opacity = opacity,
                cornerRadius = cornerRadius,
                titleSize = titleSize,
                metaSize = metaSize,
                countFontSize = countFontSize,
                titleLines = titleLines,
                showTitle = showTitle
            )
            Spacer(Modifier.height(6.dp))
            ColorSettingRow(stringResource(R.string.ui_couleur_de_fond), bgColor) { pickBg = true }
            ColorSettingRow(stringResource(R.string.widget_fg_color), fgColor) { pickFg = true }
            Text(stringResource(R.string.widget_opacity, opacity), style = MaterialTheme.typography.bodySmall)
            CompactSlider(opacity.toFloat(), { opacity = it.toInt() }, 0f..100f, 99)
            Text(
                stringResource(R.string.widget_corner_radius, cornerRadius),
                style = MaterialTheme.typography.bodySmall
            )
            CompactSlider(cornerRadius.toFloat(), { cornerRadius = it.toInt() }, 0f..60f, 59)
            if (countWidget) {
                Text(
                    stringResource(R.string.widget_count_size, countFontSize),
                    style = MaterialTheme.typography.bodySmall
                )
                CompactSlider(countFontSize.toFloat(), { countFontSize = it.toInt() }, 8f..40f, 31)
                Text(stringResource(R.string.widget_font_label), style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FontChip(stringResource(R.string.widget_font_default), fontFamily == "") { fontFamily = "" }
                    FontChip(stringResource(R.string.widget_font_serif), fontFamily == "serif") { fontFamily = "serif" }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FontChip(stringResource(R.string.widget_font_condensed), fontFamily == "condensed") {
                        fontFamily = "condensed"
                    }
                    FontChip(stringResource(R.string.widget_font_mono), fontFamily == "mono") { fontFamily = "mono" }
                }
                ShowTitleSwitch(showTitle) { showTitle = it }
            } else {
                ShowTitleSwitch(showTitle) { showTitle = it }
                Text(
                    stringResource(R.string.widget_title_lines_label),
                    style = MaterialTheme.typography.labelSmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..3).forEach { n ->
                        FilterChip(
                            selected = titleLines == n,
                            onClick = { titleLines = n },
                            label = { Text("$n") }
                        )
                    }
                }
                Text(
                    stringResource(R.string.widget_max_articles, maxArticles),
                    style = MaterialTheme.typography.bodySmall
                )
                CompactSlider(
                    maxArticles.toFloat(),
                    { maxArticles = it.toInt() },
                    1f..WIDGET_MAX_ARTICLES.toFloat(),
                    WIDGET_MAX_ARTICLES - 2
                )
                Text(
                    stringResource(R.string.widget_title_size, titleSize),
                    style = MaterialTheme.typography.bodySmall
                )
                CompactSlider(titleSize.toFloat(), { titleSize = it.toInt() }, 8f..24f, 15)
                Text(
                    stringResource(R.string.widget_meta_size, metaSize),
                    style = MaterialTheme.typography.bodySmall
                )
                CompactSlider(metaSize.toFloat(), { metaSize = it.toInt() }, 8f..20f, 11)
            }

            Spacer(Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onCancel) { Text(stringResource(R.string.ui_annuler)) }
                Spacer(Modifier.width(8.dp))
                Button(
                    enabled = canAdd,
                    onClick = {
                        val chosen = picked
                        val style = WidgetConfig(
                            id = widgetId,
                            opacity = opacity,
                            bgColor = bgColor,
                            fgColor = fgColor,
                            titleSize = titleSize,
                            metaSize = metaSize,
                            cornerRadius = cornerRadius,
                            showTitle = showTitle,
                            maxArticles = maxArticles,
                            fontFamily = fontFamily,
                            countFontSize = countFontSize,
                            titleLines = titleLines
                        )
                        val config = if (countWidget) {
                            val target = if (countAll) null else chosen
                            style.copy(
                                mode = if (countAll) WIDGET_ALL else WIDGET_SCOPE,
                                scopeId = (target?.scope?.feedId ?: target?.scope?.categoryId).orEmpty(),
                                scopeIsFolder = target?.scope?.feedId == null,
                                label = title.trim()
                            )
                        } else style.copy(
                            mode = mode,
                            hours = hours,
                            ruleId = if (mode == WIDGET_RULE) ruleId else "",
                            scopeId = if (mode == WIDGET_SCOPE) {
                                (chosen?.scope?.feedId ?: chosen?.scope?.categoryId).orEmpty()
                            } else "",
                            scopeIsFolder = mode == WIDGET_SCOPE && chosen?.scope?.feedId == null,
                            label = title.trim().ifBlank {
                                when (mode) {
                                    WIDGET_RULE -> rules.firstOrNull { it.id == ruleId }?.name.orEmpty()
                                    WIDGET_SCOPE -> chosen?.scope?.label.orEmpty()
                                    else -> ""
                                }
                            }
                        )
                        scope.launch {
                            repo.saveWidgetConfig(config)
                            if (countWidget) UnreadCountWidgetProvider.refresh(ctx, widgetId)
                            else PressWidgetProvider.refresh(ctx, widgetId)
                            onDone()
                        }
                    }
                ) { Text(stringResource(if (existing) R.string.ui_enregistrer else R.string.ui_ajouter)) }
            }
        }
        ColumnPositionIndicator(
            scroll,
            Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = ScrollBarInset)
        )
    }
    if (pickBg) {
        ColorPickerDialog(
            stringResource(R.string.ui_couleur_de_fond),
            bgColor,
            { pickBg = false }
        ) { bgColor = it; pickBg = false }
    }
    if (pickFg) {
        ColorPickerDialog(
            stringResource(R.string.widget_fg_color),
            fgColor,
            { pickFg = false }
        ) { fgColor = it; pickFg = false }
    }
}

/** Petit aperçu en direct de l'apparence choisie (fond, texte, opacité, arrondi). */
@Composable
private fun WidgetStylePreview(
    countWidget: Boolean,
    previewTitle: String,
    bgColor: String,
    fgColor: String,
    opacity: Int,
    cornerRadius: Int,
    titleSize: Int,
    metaSize: Int,
    countFontSize: Int,
    titleLines: Int,
    showTitle: Boolean
) {
    val bg = (parseHexColor(bgColor) ?: Color(0xFF1E1B1F))
        .copy(alpha = opacity.coerceIn(0, 100) / 100f)
    val fg = parseHexColor(fgColor) ?: Color.White
    val radius = cornerRadius.coerceIn(0, 60)
    val shape = RoundedCornerShape(radius.dp)
    Box(
        Modifier.fillMaxWidth().height(if (countWidget || titleLines <= 2) 82.dp else 100.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        if (countWidget) {
            Column(
                Modifier.align(Alignment.Center).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (showTitle) {
                    Text(
                        previewTitle,
                        color = fg,
                        fontSize = widgetCountTitleSp(countFontSize).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text("12", color = fg, fontSize = countFontSize.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            Column(Modifier.fillMaxWidth()) {
                if (showTitle) {
                    Text(
                        previewTitle,
                        color = fg,
                        fontSize = titleSize.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    stringResource(R.string.widget_preview_row_1),
                    color = fg,
                    fontSize = titleSize.sp,
                    maxLines = titleLines,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    stringResource(R.string.widget_preview_feed),
                    color = fg.copy(alpha = 0.7f),
                    fontSize = metaSize.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ShowTitleSwitch(showTitle: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(R.string.widget_show_title), Modifier.weight(1f))
        Switch(checked = showTitle, onCheckedChange = onChange)
    }
}

@Composable
private fun ColorSettingRow(label: String, colorHex: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Box(
            Modifier.size(28.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(parseHexColor(colorHex) ?: MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(7.dp))
        )
    }
}

@Composable
private fun FontChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

/** Barre de réglage compacte : piste fine (3 dp), petit curseur, hauteur réduite. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompactSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int
) {
    val primary = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().height(22.dp),
        valueRange = valueRange,
        steps = steps,
        thumb = {
            Box(
                Modifier.size(14.dp).clip(CircleShape).background(primary)
            )
        },
        track = { state ->
            Canvas(Modifier.fillMaxWidth().height(14.dp)) {
                val trackH = 3.dp.toPx()
                val y = (size.height - trackH) / 2f
                val r = CornerRadius(trackH / 2f, trackH / 2f)
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(0f, y),
                    size = Size(size.width, trackH),
                    cornerRadius = r
                )
                val frac = state.coercedValueAsFraction.coerceIn(0f, 1f)
                if (frac > 0f) {
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(0f, y),
                        size = Size(size.width * frac, trackH),
                        cornerRadius = r
                    )
                }
            }
        }
    )
}

@Composable
private fun ModeRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SubRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 32.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}
