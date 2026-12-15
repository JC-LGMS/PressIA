// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.pressia.MainActivity
import com.pressia.R
import com.pressia.appString
import com.pressia.data.WidgetConfig
import com.pressia.data.normalized
import com.pressia.data.widgetColorArgb
import com.pressia.data.widgetCountTitleSp
import com.pressia.di.Locator

/** Petit widget : le nombre d'articles non lus dans la portée choisie, sous le titre choisi. */
class UnreadCountWidgetProvider : BaseWidgetProvider() {

    override suspend fun renderWidget(context: Context, manager: AppWidgetManager, id: Int) =
        render(context, manager, id)

    companion object {
        suspend fun refreshAll(ctx: Context) =
            BaseWidgetProvider.refreshAllFor(ctx, UnreadCountWidgetProvider::class.java) { c, m, i ->
                render(c, m, i)
            }

        suspend fun refresh(ctx: Context, id: Int) =
            BaseWidgetProvider.refreshFor(ctx, id) { c, m, i -> render(c, m, i) }
    }
}

private suspend fun render(context: Context, manager: AppWidgetManager, id: Int) {
    if (manager.getAppWidgetInfo(id) == null) return
    val repo = Locator.repo(context)
    val config = (repo.widgetConfigs().firstOrNull { it.id == id } ?: WidgetConfig(id)).normalized()
    val count = runCatching { repo.widgetUnreadCount(config) }.getOrDefault(0)
    val fg = widgetColorArgb(config.fgColor, 0xFFFFFFFF.toInt())
    val views = RemoteViews(context.packageName, countLayout(config.fontFamily))
    views.setImageViewBitmap(
        R.id.widget_count_bg,
        widgetBackgroundBitmap(context, manager, id, config, 40, 40)
    )
    val valueSp = config.countFontSize
    views.setViewVisibility(R.id.widget_count_title, if (config.showTitle) View.VISIBLE else View.GONE)
    views.setTextViewText(R.id.widget_count_title, title(context, config))
    views.setTextColor(R.id.widget_count_title, withAlpha(fg, 0xCC))
    views.setTextViewTextSize(
        R.id.widget_count_title,
        TypedValue.COMPLEX_UNIT_SP,
        widgetCountTitleSp(valueSp).toFloat()
    )
    views.setTextViewText(R.id.widget_count_value, count.toString())
    views.setTextColor(R.id.widget_count_value, fg)
    views.setTextViewTextSize(R.id.widget_count_value, TypedValue.COMPLEX_UNIT_SP, valueSp.toFloat())
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        views.setViewOutlinePreferredRadius(
            R.id.widget_count_root,
            config.cornerRadius.toFloat(),
            TypedValue.COMPLEX_UNIT_DIP
        )
    }
    views.setOnClickPendingIntent(
        R.id.widget_count_root,
        PendingIntent.getActivity(
            context,
            id + 2_000_000,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    )
    manager.updateAppWidget(id, views)
}

private fun title(context: Context, config: WidgetConfig): String =
    config.label.ifBlank { context.appString(R.string.widget_count_title_default) }

/** Police du petit widget : un gabarit par famille (RemoteViews ne change pas la police à chaud). */
private fun countLayout(fontFamily: String): Int = when (fontFamily) {
    "serif" -> R.layout.widget_count_serif
    "condensed" -> R.layout.widget_count_condensed
    "mono" -> R.layout.widget_count_mono
    else -> R.layout.widget_count
}
