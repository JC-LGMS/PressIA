// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.pressia.R
import com.pressia.data.WidgetConfig
import com.pressia.data.local.ArticleEntity
import com.pressia.data.normalized
import com.pressia.data.widgetColorArgb
import com.pressia.data.widgetMaxArticles
import com.pressia.di.Locator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/** Alimente la liste défilante du grand widget (articles non lus, du plus récent au plus ancien). */
class ArticleWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = ArticleWidgetFactory(
        applicationContext,
        intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
    )
}

private class ArticleWidgetFactory(private val context: Context, private val widgetId: Int) :
    RemoteViewsService.RemoteViewsFactory {

    private var config = WidgetConfig(widgetId)
    private var articles: List<ArticleEntity> = emptyList()

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        val repo = Locator.repo(context)
        config = runBlocking {
            runCatching { repo.widgetConfigs().firstOrNull { it.id == widgetId } }
                .getOrNull() ?: WidgetConfig(widgetId)
        }.normalized()
        articles = runBlocking {
            runCatching { repo.widgetArticles(config, limit = widgetMaxArticles(config.maxArticles)) }
                .getOrDefault(emptyList())
        }
    }

    override fun onDestroy() {
        articles = emptyList()
    }

    override fun getCount(): Int = articles.size

    override fun getViewAt(position: Int): RemoteViews {
        val article = articles.getOrNull(position)
            ?: return RemoteViews(context.packageName, R.layout.widget_row)
        val fg = widgetColorArgb(config.fgColor, 0xFFFFFFFF.toInt())
        return articleRow(context, article, config, fg)
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = articles.getOrNull(position)?.id?.hashCode()?.toLong() ?: position.toLong()
    override fun hasStableIds(): Boolean = true
}
