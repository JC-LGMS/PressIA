// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.widget

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pressia.data.restoreAutoBackupIfEmpty
import com.pressia.di.Locator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Synchronisation demandée par le bouton d'actualisation d'un widget. Elle vit dans WorkManager
 * et non dans le broadcast lui-même : le pipeline complet (réseau, images) peut dépasser le
 * délai d'un `BroadcastReceiver`. Le spinner est éteint à la fin (tous les widgets sont redessinés).
 */
class WidgetRefreshWorker(appCtx: Context, p: WorkerParameters) : CoroutineWorker(appCtx, p) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        var synced = false
        try {
            val repo = Locator.repo(applicationContext)
            // Un processus lancé par WorkManager ne crée pas PressVM : sans cela les identifiants
            // Inoreader saisis par l'utilisateur seraient ignorés.
            repo.refreshInoreaderAppAuth()
            // Une synchro déjà en cours garde le verrou : on éteint simplement le spinner.
            synced = repo.tryWithSyncLock {
                repo.restoreAutoBackupIfEmpty()
                repo.syncPipeline()
            } != null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.i("PressIA", "actualisation du widget en échec : ${e.message}")
        } finally {
            if (!synced) withContext(NonCancellable) {
                runCatching { refreshAllWidgets(applicationContext) }
            }
        }
        Result.success()
    }

    companion object {
        const val TAG = "pressia-widget-refresh"

        fun enqueue(ctx: Context) {
            val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>().addTag(TAG).build()
            WorkManager.getInstance(ctx).enqueueUniqueWork(TAG, ExistingWorkPolicy.KEEP, request)
        }
    }
}
