// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/** Modes d'un widget d'écran : ce qu'il montre. */
const val WIDGET_ALL = "all"
const val WIDGET_SINCE = "since"
const val WIDGET_RULE = "rule"
const val WIDGET_SCOPE = "scope"

/** Nombre maximal d'articles préparés pour la liste défilante du grand widget. */
const val WIDGET_MAX_ARTICLES = 100

/** Choix du mode « nouveaux depuis X heures ». */
val WIDGET_HOURS = listOf(1, 3, 6, 12, 24)

/** Polices proposées au petit widget (« » = police par défaut). */
val WIDGET_FONTS = listOf("", "serif", "condensed", "mono")

const val WIDGET_BG_DEFAULT = "#1E1B1F"
const val WIDGET_FG_DEFAULT = "#FFFFFF"
const val WIDGET_OPACITY_DEFAULT = 90
const val WIDGET_TITLE_SIZE_DEFAULT = 13
const val WIDGET_META_SIZE_DEFAULT = 11
const val WIDGET_CORNER_DEFAULT = 16
const val WIDGET_COUNT_SIZE_DEFAULT = 20
const val WIDGET_TITLE_LINES_DEFAULT = 2

/**
 * Un widget d'écran et ce qu'il affiche : tout, les articles parus depuis [hours] heures, les
 * résultats d'une règle ([ruleId]) ou un flux / un dossier ([scopeId], dossier si
 * [scopeIsFolder]). [label] est le titre affiché en tête, figé à l'enregistrement comme
 * `Rule.scopeLabel` : un flux renommé ou supprimé garde le nom qu'on avait choisi.
 *
 * L'apparence ([opacity] en %, [bgColor] / [fgColor] "#RRGGBB", tailles en sp, [cornerRadius] en
 * dp) et la mise en page ([showTitle], [maxArticles]) sont propres à chaque widget.
 */
data class WidgetConfig(
    val id: Int,
    val mode: String = WIDGET_ALL,
    val hours: Int = 6,
    val ruleId: String = "",
    val scopeId: String = "",
    val scopeIsFolder: Boolean = false,
    val label: String = "",
    val opacity: Int = WIDGET_OPACITY_DEFAULT,
    val bgColor: String = WIDGET_BG_DEFAULT,
    val fgColor: String = WIDGET_FG_DEFAULT,
    val titleSize: Int = WIDGET_TITLE_SIZE_DEFAULT,
    val metaSize: Int = WIDGET_META_SIZE_DEFAULT,
    val cornerRadius: Int = WIDGET_CORNER_DEFAULT,
    val showTitle: Boolean = true,
    val maxArticles: Int = WIDGET_MAX_ARTICLES,
    val fontFamily: String = "",
    val countFontSize: Int = WIDGET_COUNT_SIZE_DEFAULT,
    val titleLines: Int = WIDGET_TITLE_LINES_DEFAULT
)

/** Heures du mode « depuis » : bornées pour qu'une valeur restaurée ne demande pas dix ans. */
fun widgetHours(hours: Int): Int = hours.coerceIn(1, 24 * 30)

/** Borne de date d'un widget « depuis X heures » (0 = pas de borne). */
fun widgetSince(config: WidgetConfig, now: Long): Long =
    if (config.mode == WIDGET_SINCE) now - widgetHours(config.hours) * 3_600_000L else 0L

/** Flux ou dossier visé par un widget de portée (`null` à `null` hors portée). */
fun widgetScopeTarget(config: WidgetConfig): Pair<String?, String?> {
    val scoped = config.mode == WIDGET_SCOPE && config.scopeId.isNotBlank()
    return config.scopeId.takeIf { scoped && !config.scopeIsFolder } to
        config.scopeId.takeIf { scoped && config.scopeIsFolder }
}

fun widgetOpacity(opacity: Int): Int = opacity.coerceIn(0, 100)
fun widgetTitleSize(size: Int): Int = size.coerceIn(8, 24)
fun widgetMetaSize(size: Int): Int = size.coerceIn(8, 20)
fun widgetCornerRadius(radius: Int): Int = radius.coerceIn(0, 60)
fun widgetMaxArticles(n: Int): Int = n.coerceIn(1, WIDGET_MAX_ARTICLES)
fun widgetFontFamily(font: String): String = font.takeIf { it in WIDGET_FONTS } ?: ""
fun widgetCountFontSize(size: Int): Int = size.coerceIn(8, 40)
fun widgetCountTitleSp(countFontSize: Int): Int =
    (widgetCountFontSize(countFontSize) * 0.45f).roundToInt().coerceAtLeast(8)
fun widgetTitleLines(lines: Int): Int = lines.coerceIn(1, 3)

/** "#RRGGBB" ou "#AARRGGBB" vers un entier ARGB, [fallback] si illisible. */
fun widgetColorArgb(hex: String, fallback: Int): Int {
    val h = hex.trim().removePrefix("#")
    if (h.length != 6 && h.length != 8) return fallback
    if (!h.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return fallback
    val v = h.toLong(16)
    return (if (h.length == 6) 0xFF000000L or v else v).toInt()
}

/** Fond composé de la couleur et de l'opacité du widget (alpha appliqué à la couleur choisie). */
fun widgetBackgroundArgb(config: WidgetConfig): Int {
    val rgb = widgetColorArgb(config.bgColor, 0xFF1E1B1F.toInt())
    val alpha = (widgetOpacity(config.opacity) * 255 + 50) / 100
    return (alpha shl 24) or (rgb and 0x00FFFFFF)
}

fun WidgetConfig.normalized(): WidgetConfig = copy(
    hours = widgetHours(hours),
    opacity = widgetOpacity(opacity),
    titleSize = widgetTitleSize(titleSize),
    metaSize = widgetMetaSize(metaSize),
    cornerRadius = widgetCornerRadius(cornerRadius),
    maxArticles = widgetMaxArticles(maxArticles),
    fontFamily = widgetFontFamily(fontFamily),
    countFontSize = widgetCountFontSize(countFontSize),
    titleLines = widgetTitleLines(titleLines)
)

fun encodeWidgets(configs: List<WidgetConfig>): String = JSONArray().apply {
    configs.forEach { c ->
        put(
            JSONObject().put("i", c.id).put("m", c.mode).put("h", c.hours)
                .put("r", c.ruleId).put("s", c.scopeId).put("d", c.scopeIsFolder).put("l", c.label)
                .put("o", c.opacity).put("b", c.bgColor).put("f", c.fgColor)
                .put("t", c.titleSize).put("u", c.metaSize).put("c", c.cornerRadius)
                .put("w", c.showTitle).put("n", c.maxArticles).put("y", c.fontFamily)
                .put("z", c.countFontSize).put("v", c.titleLines)
        )
    }
}.toString()

fun decodeWidgets(raw: String?): List<WidgetConfig> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optInt("i", -1)
            if (id < 0) return@mapNotNull null
            val mode = o.optString("m").takeIf { it in setOf(WIDGET_ALL, WIDGET_SINCE, WIDGET_RULE, WIDGET_SCOPE) }
                ?: WIDGET_ALL
            WidgetConfig(
                id = id,
                mode = mode,
                hours = o.optInt("h", 6),
                ruleId = o.optString("r"),
                scopeId = o.optString("s"),
                scopeIsFolder = o.optBoolean("d"),
                label = o.optString("l"),
                opacity = o.optInt("o", WIDGET_OPACITY_DEFAULT),
                bgColor = o.optString("b").ifBlank { WIDGET_BG_DEFAULT },
                fgColor = o.optString("f").ifBlank { WIDGET_FG_DEFAULT },
                titleSize = o.optInt("t", WIDGET_TITLE_SIZE_DEFAULT),
                metaSize = o.optInt("u", WIDGET_META_SIZE_DEFAULT),
                cornerRadius = o.optInt("c", WIDGET_CORNER_DEFAULT),
                showTitle = o.optBoolean("w", true),
                maxArticles = o.optInt("n", WIDGET_MAX_ARTICLES),
                fontFamily = widgetFontFamily(o.optString("y")),
                countFontSize = o.optInt("z", WIDGET_COUNT_SIZE_DEFAULT),
                titleLines = o.optInt("v", WIDGET_TITLE_LINES_DEFAULT)
            ).normalized()
        }
    }.getOrDefault(emptyList())
}
