// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.util.Log
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.pressia.MainActivity
import com.pressia.R
import com.pressia.appString
import com.pressia.data.WIDGET_RULE
import com.pressia.data.WIDGET_SCOPE
import com.pressia.data.WIDGET_SINCE
import com.pressia.data.WidgetConfig
import com.pressia.data.local.ArticleEntity
import com.pressia.data.normalized
import com.pressia.data.widgetBackgroundArgb
import com.pressia.data.widgetColorArgb
import com.pressia.data.widgetMaxArticles
import com.pressia.di.Locator
import com.pressia.ui.ArticleSpeech
import com.pressia.ui.fmtDay
import com.pressia.ui.fmtTime
import com.pressia.ui.prettyFeedTitle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Widget d'écran : les derniers articles non lus de tout, d'une règle, d'un flux ou d'un dossier,
 * ou des articles parus depuis X heures (voir `data/WidgetConfig.kt` et [WidgetConfigActivity]).
 *
 * Android 12+ : les lignes sont fournies directement par `RemoteCollectionItems` (avec le fond,
 * le titre et l'actualisation dans le même `RemoteViews`), si bien qu'une lecture se voit tout de
 * suite. Avant Android 12 : `ListView` alimentée par [ArticleWidgetService].
 */
class PressWidgetProvider : BaseWidgetProvider() {

    override suspend fun renderWidget(context: Context, manager: AppWidgetManager, id: Int) =
        render(context, manager, id)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REFRESH) {
            super.onReceive(context, intent)
            return
        }
        val id = intent.getIntExtra(EXTRA_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val appCtx = BaseWidgetProvider.app(context)
        val manager = AppWidgetManager.getInstance(appCtx)
        // Un receiver exporté peut recevoir cette action d'une autre application : on ne
        // déclenche une synchro que pour un widget PressIA réellement présent.
        if (manager.getAppWidgetInfo(id)?.provider?.className != PressWidgetProvider::class.java.name) {
            return
        }
        // goAsync le temps de dessiner le spinner et d'enfiler le travail (le réseau, lui, part
        // dans WorkManager : une passe complète dépasse le délai d'un broadcast).
        val pending = goAsync()
        scope.launch {
            var spinning = false
            try {
                render(appCtx, manager, id, refreshing = true)
                spinning = true
                WidgetRefreshWorker.enqueue(appCtx)
            } catch (e: Throwable) {
                Log.i("PressIA", "actualisation du widget non lancée : ${e.message}")
                if (spinning) withContext(kotlinx.coroutines.NonCancellable) {
                    runCatching { render(appCtx, manager, id, refreshing = false) }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        /** Demande de redessin (icône du widget). */
        const val ACTION_REFRESH = "com.pressia.widget.REFRESH"
        const val EXTRA_ID = "pressia.widgetId"

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /** Fin de synchronisation : la base est à jour, tous les widgets se redessinent. */
        suspend fun refreshAll(ctx: Context) =
            BaseWidgetProvider.refreshAllFor(ctx, PressWidgetProvider::class.java) { c, m, i ->
                render(c, m, i)
            }

        /** Redessine un widget après sa configuration (ou son changement). */
        suspend fun refresh(ctx: Context, id: Int) =
            BaseWidgetProvider.refreshFor(ctx, id) { c, m, i -> render(c, m, i) }
    }
}

/** Redessine tous les widgets d'écran (articles et compteurs de non lus). */
internal suspend fun refreshAllWidgets(ctx: Context) {
    PressWidgetProvider.refreshAll(ctx)
    UnreadCountWidgetProvider.refreshAll(ctx)
}

private const val DAY_MS = 24 * 3_600_000L
private const val BG_MAX_BYTES = 200_000

private suspend fun render(
    context: Context,
    manager: AppWidgetManager,
    id: Int,
    refreshing: Boolean = false
) {
    if (manager.getAppWidgetInfo(id) == null) return
    val repo = Locator.repo(context)
    val config = (repo.widgetConfigs().firstOrNull { it.id == id } ?: WidgetConfig(id)).normalized()
    val articles = runCatching {
        repo.widgetArticles(config, limit = widgetMaxArticles(config.maxArticles))
    }.getOrDefault(emptyList())
    val hasArticles = articles.isNotEmpty()
    val fg = widgetColorArgb(config.fgColor, 0xFFFFFFFF.toInt())
    val views = RemoteViews(context.packageName, R.layout.widget_articles)
    views.setImageViewBitmap(
        R.id.widget_bg,
        widgetBackgroundBitmap(context, manager, id, config, 250, 110)
    )
    views.setViewVisibility(R.id.widget_empty, if (hasArticles) View.GONE else View.VISIBLE)
    views.setTextViewText(R.id.widget_title, headerLabel(context, config))
    views.setTextColor(R.id.widget_title, fg)
    views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_SP, config.titleSize.toFloat())
    // Titre masqué : GONE retire aussi sa hauteur, la liste remonte sous le bord haut.
    views.setViewVisibility(R.id.widget_title, if (config.showTitle) View.VISIBLE else View.GONE)
    views.setTextColor(R.id.widget_empty, withAlpha(fg, 0x99))
    views.setOnClickPendingIntent(R.id.widget_refresh_box, refreshIntent(context, id))
    views.setOnClickPendingIntent(R.id.widget_title, openAppIntent(context, id))
    views.setViewVisibility(R.id.widget_refresh, if (refreshing) View.GONE else View.VISIBLE)
    views.setViewVisibility(R.id.widget_refresh_spin, if (refreshing) View.VISIBLE else View.GONE)
    // Les lignes ne portent qu'un intent de remplissage ; le clic est porté par la liste.
    views.setPendingIntentTemplate(R.id.widget_list, articleTemplateIntent(context, id))

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        // Indique au lanceur l'arrondi voulu (0 dp = angles nets).
        views.setViewOutlinePreferredRadius(
            R.id.widget_root,
            config.cornerRadius.toFloat(),
            TypedValue.COMPLEX_UNIT_DIP
        )
        // Collections modernes : les lignes voyagent avec le RemoteViews, sans service ni notify.
        val items = RemoteViews.RemoteCollectionItems.Builder()
            .setViewTypeCount(1)
            .setHasStableIds(true)
        articles.forEach { article ->
            items.addItem(article.id.hashCode().toLong(), articleRow(context, article, config, fg))
        }
        views.setRemoteAdapter(R.id.widget_list, items.build())
    } else {
        views.setRemoteAdapter(
            R.id.widget_list,
            Intent(context, ArticleWidgetService::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        )
    }
    manager.updateAppWidget(id, views)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        manager.notifyAppWidgetViewDataChanged(id, R.id.widget_list)
    }
}

/** Ligne d'article commune aux deux chemins (Android 12+ et RemoteViewsService en dessous). */
internal fun articleRow(
    context: Context,
    article: ArticleEntity,
    config: WidgetConfig,
    fg: Int
): RemoteViews {
    val row = RemoteViews(context.packageName, R.layout.widget_row)
    val now = System.currentTimeMillis()
    row.setTextViewText(R.id.row_title, article.title)
    val source = prettyFeedTitle(article.feedTitle).ifBlank { config.label }
    val stamp = if (now - article.published < DAY_MS) fmtTime(article.published)
    else fmtDay(article.published)
    row.setTextViewText(R.id.row_feed, if (source.isBlank()) stamp else "$source · $stamp")
    row.setTextColor(R.id.row_title, fg)
    row.setTextColor(R.id.row_feed, withAlpha(fg, 0xB3))
    row.setTextViewTextSize(R.id.row_title, TypedValue.COMPLEX_UNIT_SP, config.titleSize.toFloat())
    row.setInt(R.id.row_title, "setMaxLines", config.titleLines)
    row.setTextViewTextSize(R.id.row_feed, TypedValue.COMPLEX_UNIT_SP, config.metaSize.toFloat())
    row.setOnClickFillInIntent(
        R.id.row_root,
        Intent().putExtra(ArticleSpeech.EXTRA_ARTICLE, article.id)
    )
    return row
}

internal fun headerLabel(context: Context, config: WidgetConfig): String =
    config.label.ifBlank {
        when (config.mode) {
            WIDGET_SINCE -> context.appString(R.string.widget_since, config.hours)
            WIDGET_RULE -> context.appString(R.string.widget_mode_rule)
            WIDGET_SCOPE -> context.appString(R.string.widget_mode_scope)
            else -> context.appString(R.string.nav_all_articles)
        }
    }

private fun articleTemplateIntent(context: Context, widgetId: Int): PendingIntent =
    PendingIntent.getActivity(
        context,
        widgetId * 100,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

private fun refreshIntent(context: Context, widgetId: Int): PendingIntent =
    PendingIntent.getBroadcast(
        context,
        widgetId,
        Intent(context, PressWidgetProvider::class.java)
            .setAction(PressWidgetProvider.ACTION_REFRESH)
            .putExtra(PressWidgetProvider.EXTRA_ID, widgetId),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

/** Fond du widget : arrondi et couleur/opacité viennent de sa configuration. */
internal fun widgetBackgroundBitmap(
    context: Context,
    manager: AppWidgetManager,
    id: Int,
    config: WidgetConfig,
    fallbackWidthDp: Int,
    fallbackHeightDp: Int
): Bitmap {
    val options = manager.getAppWidgetOptions(id)
    val density = context.resources.displayMetrics.density
    val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, fallbackWidthDp)
        .coerceAtLeast(1)
    val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, fallbackHeightDp)
        .coerceAtLeast(1)
    val w = (widthDp * density).toInt().coerceIn(1, 2048)
    val h = (heightDp * density).toInt().coerceIn(1, 2048)
    // Un RemoteViews passe par Binder (~1 Mo) : un fond plein écran en ARGB dépasse la limite
    // et la mise à jour est perdue. Le bitmap est réduit d'un même facteur dans les deux sens
    // (l'arrondi reste rond à l'étirement) pour rester sous ~200 Ko.
    val area = w.toDouble() * h * 4
    val scale = if (area > BG_MAX_BYTES) kotlin.math.sqrt(BG_MAX_BYTES / area).toFloat() else 1f
    val bw = (w * scale).toInt().coerceAtLeast(1)
    val bh = (h * scale).toInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
    val radius = (config.cornerRadius * density * scale).coerceIn(0f, minOf(bw, bh) / 2f)
    Canvas(bitmap).drawRoundRect(
        RectF(0f, 0f, bw.toFloat(), bh.toFloat()),
        radius,
        radius,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = widgetBackgroundArgb(config) }
    )
    return bitmap
}

/** Couleur du texte du widget, translucidité comprise (0x00..0xFF). */
internal fun withAlpha(argb: Int, alpha: Int): Int = (alpha shl 24) or (argb and 0x00FFFFFF)

private fun openAppIntent(context: Context, widgetId: Int): PendingIntent =
    PendingIntent.getActivity(
        context,
        widgetId + 1_000_000,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
