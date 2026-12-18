// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import com.pressia.di.Locator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Cycle de vie commun aux deux widgets d'écran : rendu à la mise à jour, au changement de taille
 * et suppression de la configuration quand le widget disparaît.
 */
abstract class BaseWidgetProvider : AppWidgetProvider() {

    protected abstract suspend fun renderWidget(context: Context, manager: AppWidgetManager, id: Int)

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        scope.launch {
            try {
                appWidgetIds.forEach { id ->
                    runCatching { renderWidget(app(context), appWidgetManager, id) }
                        .onFailure { android.util.Log.w("PressIA", "widget non mis à jour : ${it.message}") }
                }
            } finally {
                pending.finish()
            }
        }
    }

    /** Agrandir ou rétrécir le widget change ce qui tient à l'écran. */
    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle
    ) {
        val pending = goAsync()
        scope.launch {
            try {
                runCatching { renderWidget(app(context), appWidgetManager, appWidgetId) }
                    .onFailure { android.util.Log.w("PressIA", "widget non redimensionné : ${it.message}") }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val pending = goAsync()
        scope.launch {
            try {
                val repo = Locator.repo(context)
                appWidgetIds.forEach { id ->
                    runCatching { repo.removeWidgetConfig(id) }
                        .onFailure { android.util.Log.w("PressIA", "configuration de widget non retirée : ${it.message}") }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        internal suspend fun refreshAllFor(
            ctx: Context,
            provider: Class<*>,
            render: suspend (Context, AppWidgetManager, Int) -> Unit
        ) = withContext(Dispatchers.IO) {
            val manager = AppWidgetManager.getInstance(ctx)
            val ids = manager.getAppWidgetIds(ComponentName(ctx, provider))
            ids.forEach { render(app(ctx), manager, it) }
        }

        internal suspend fun refreshFor(
            ctx: Context,
            id: Int,
            render: suspend (Context, AppWidgetManager, Int) -> Unit
        ) = withContext(Dispatchers.IO) {
            render(app(ctx), AppWidgetManager.getInstance(ctx), id)
        }

        internal fun app(context: Context) = context.applicationContext
    }
}
