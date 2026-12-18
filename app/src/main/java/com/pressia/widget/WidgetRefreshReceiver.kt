// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Bouton d'actualisation du widget. Receiver **non exporté** : seule l'application y accède par
 * le PendingIntent explicite posé sur le widget (une action personnalisée sur un receiver exporté
 * laissait toute application déclencher une synchronisation réseau).
 */
class WidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PressWidgetProvider.ACTION_REFRESH) return
        val id = intent.getIntExtra(PressWidgetProvider.EXTRA_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val appCtx = BaseWidgetProvider.app(context)
        val manager = AppWidgetManager.getInstance(appCtx)
        // Ceinture et bretelles : même localement, n'agir que pour un widget PressIA présent.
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
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
