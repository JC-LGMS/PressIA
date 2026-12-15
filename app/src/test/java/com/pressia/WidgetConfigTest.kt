// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.data.WIDGET_ALL
import com.pressia.data.WIDGET_RULE
import com.pressia.data.WIDGET_SCOPE
import com.pressia.data.WIDGET_SINCE
import com.pressia.data.WIDGET_MAX_ARTICLES
import com.pressia.data.WidgetConfig
import com.pressia.data.decodeWidgets
import com.pressia.data.encodeWidgets
import com.pressia.data.widgetBackgroundArgb
import com.pressia.data.widgetColorArgb
import com.pressia.data.widgetCornerRadius
import com.pressia.data.widgetCountTitleSp
import com.pressia.data.widgetHours
import com.pressia.data.widgetMaxArticles
import com.pressia.data.widgetMetaSize
import com.pressia.data.widgetOpacity
import com.pressia.data.widgetScopeTarget
import com.pressia.data.widgetSince
import com.pressia.data.widgetTitleSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Configuration des widgets d'écran : sérialisation et valeurs limites. */
class WidgetConfigTest {

    @Test fun `aller-retour des quatre modes`() {
        val configs = listOf(
            WidgetConfig(3),
            WidgetConfig(5, mode = WIDGET_SINCE, hours = 12),
            WidgetConfig(8, mode = WIDGET_RULE, ruleId = "r1", label = "Vidéos"),
            WidgetConfig(9, mode = WIDGET_SCOPE, scopeId = "feed/1", label = "Mediapart"),
            WidgetConfig(11, mode = WIDGET_SCOPE, scopeId = "d1", scopeIsFolder = true, label = "Tech"),
            WidgetConfig(
                12, label = "Perso", opacity = 35, bgColor = "#112233", fgColor = "#AABBCC",
                titleSize = 18, metaSize = 14, cornerRadius = 6, showTitle = false, maxArticles = 12,
                fontFamily = "serif", countFontSize = 30, titleLines = 3
            )
        )
        assertEquals(configs, decodeWidgets(encodeWidgets(configs)))
    }

    @Test fun `valeur abimee ou inconnue`() {
        assertEquals(emptyList<WidgetConfig>(), decodeWidgets(null))
        assertEquals(emptyList<WidgetConfig>(), decodeWidgets("pas du json"))
        val one = decodeWidgets("""[{"i":4,"m":"n-importe","h":9999}]""").single()
        assertEquals(WIDGET_ALL, one.mode)
        assertEquals(24 * 30, one.hours)
        // Sans identifiant exploitable, la ligne est écartée plutôt que rattachée au widget 0.
        assertTrue(decodeWidgets("""[{"m":"all"}]""").isEmpty())
        // Champs d'apparence restaurés hors bornes : ramenés aux valeurs sûres.
        val styled = decodeWidgets("""[{"i":2,"o":900,"t":2,"u":99,"c":-5,"n":0}]""").single()
        assertEquals(100, styled.opacity)
        assertEquals(8, styled.titleSize)
        assertEquals(20, styled.metaSize)
        assertEquals(0, styled.cornerRadius)
        assertEquals(1, styled.maxArticles)
        assertEquals("", decodeWidgets("""[{"i":2,"y":"n-importe"}]""").single().fontFamily)
        assertEquals(40, decodeWidgets("""[{"i":2,"z":99}]""").single().countFontSize)
        assertEquals(3, decodeWidgets("""[{"i":2,"v":9}]""").single().titleLines)
    }

    @Test fun `bornes d'apparence`() {
        assertEquals(0, widgetOpacity(-1))
        assertEquals(100, widgetOpacity(101))
        assertEquals(8, widgetTitleSize(1))
        assertEquals(24, widgetTitleSize(40))
        assertEquals(8, widgetMetaSize(1))
        assertEquals(20, widgetMetaSize(40))
        assertEquals(0, widgetCornerRadius(-3))
        assertEquals(60, widgetCornerRadius(400))
        assertEquals(1, widgetMaxArticles(0))
        assertEquals(WIDGET_MAX_ARTICLES, widgetMaxArticles(500))
        assertEquals(8, com.pressia.data.widgetCountFontSize(1))
        assertEquals(40, com.pressia.data.widgetCountFontSize(99))
        assertEquals(1, com.pressia.data.widgetTitleLines(0))
        assertEquals(3, com.pressia.data.widgetTitleLines(9))
        assertEquals(8, widgetCountTitleSp(1))
        assertEquals(9, widgetCountTitleSp(20))
    }

    @Test fun `couleur et opacite du widget`() {
        assertEquals(0xFF112233.toInt(), widgetColorArgb("#112233", 0))
        assertEquals(0x80112233.toInt(), widgetColorArgb("80112233", 0))
        assertEquals(0, widgetColorArgb("n-importe", 0))
        val c = WidgetConfig(1, opacity = 50, bgColor = "#102030")
        assertEquals(0x80102030.toInt(), widgetBackgroundArgb(c))
    }

    @Test fun `heures bornees`() {
        assertEquals(1, widgetHours(0))
        assertEquals(24, widgetHours(24))
        assertEquals(24 * 30, widgetHours(100_000))
    }

    @Test fun `filtres de widget - portee et borne de date`() {
        val now = 1_000_000_000_000L
        assertEquals(0L, widgetSince(WidgetConfig(1), now))
        assertEquals(now - 6 * 3_600_000L, widgetSince(WidgetConfig(1, mode = WIDGET_SINCE, hours = 6), now))
        assertEquals(
            now - 24 * 30 * 3_600_000L,
            widgetSince(WidgetConfig(1, mode = WIDGET_SINCE, hours = 99_999), now)
        )
        assertEquals(null to null, widgetScopeTarget(WidgetConfig(1)))
        assertEquals("feed/1" to null, widgetScopeTarget(WidgetConfig(1, mode = WIDGET_SCOPE, scopeId = "feed/1")))
        assertEquals(
            null to "d1",
            widgetScopeTarget(WidgetConfig(1, mode = WIDGET_SCOPE, scopeId = "d1", scopeIsFolder = true))
        )
        assertEquals(null to null, widgetScopeTarget(WidgetConfig(1, mode = WIDGET_SCOPE, scopeId = "")))
    }
}
