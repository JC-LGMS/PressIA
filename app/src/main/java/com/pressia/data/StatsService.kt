// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import com.pressia.appString

import com.pressia.data.local.PressDao
import com.pressia.data.local.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Statistiques de lecture : lecture seule sur la base, sauf la remise à zéro (qui efface
 * les traces et compacte le fichier). Aucun verrou de synchronisation.
 */
class StatsService(
    private val ctx: android.content.Context,
    private val dao: PressDao,
    private val prefs: Prefs,
    private val maintenance: DbMaintenance
) {
    /** Libellé des traces d'un flux disparu (voir `stats`). */
    private val deletedFeedLabel get() = ctx.appString(com.pressia.R.string.deleted_feed)

    // ----- Stats -----
    /** Années ayant au moins une lecture ( ex. [2026, 2025] ), depuis la borne de remise à zéro. */
    suspend fun statsYears(): List<Int> = withContext(Dispatchers.IO) {
        dao.readingYears(statsSince()).mapNotNull { it.toIntOrNull() }
    }

    /** Première lecture enregistrée (0 si aucune). */
    suspend fun firstReadingAt(): Long = withContext(Dispatchers.IO) { dao.firstReadingAt() }

    /** Borne basse des statistiques : 0 = depuis toujours (voir [resetStats]). */
    private suspend fun statsSince(): Long = prefs.data.first()[Prefs.STATS_SINCE] ?: 0L

    /**
     * Remet les statistiques à zéro : les traces de lecture et d'extraction sont effacées et la
     * borne [Prefs.STATS_SINCE] est posée à maintenant. Cette borne est nécessaire pour le
     * compteur « passés en lu sans ouvrir », qui se déduit des articles (`readAt`) : `readAt`
     * reste, lui, un état d'article qu'une remise à zéro des stats n'a pas à toucher.
     */
    suspend fun resetStats() = withContext(Dispatchers.IO) {
        dao.clearReadingEvents()
        dao.clearExtractEvents()
        prefs.set(Prefs.STATS_SINCE, System.currentTimeMillis())
        maintenance.vacuum()
    }

    suspend fun stats(from: Long, to: Long): ReadingStats = withContext(Dispatchers.IO) {
        // Une remise à zéro borne le bas de la période : rien de ce qui précède n'est compté,
        // pas même les articles marqués lus avant elle.
        val f = statsLowerBound(from, statsSince())
        val total = dao.readsBetween(f, to)
        val perDay = dao.readsPerLocalDay(f, to)
        val seconds = dao.secondsBetween(f, to)
        val quick = dao.readWithoutOpeningBetween(f, to)
        val titles = dao.subscriptions().associateBy({ it.id }, { it.title })
        val cats = dao.categories().associateBy({ it.id }, { it.label })
        val perCategory = dao.secondsByCategory(f, to)
            .map { (cats[it.categoryId] ?: it.categoryId.orEmpty()) to it.secs }
            .filter { it.first.isNotBlank() }
        // Les traces d'un flux supprimé sont conservées (les stats ne repartent pas de zéro avec
        // un compte) : sans titre en base, ses lectures se regroupent sous un même libellé.
        val perFeed = dao.secondsByFeed(f, to)
            .groupBy { titles[it.feedId] ?: deletedFeedLabel }
            .map { (label, rows) -> label to (rows.sumOf { it.secs } to rows.sumOf { it.c }) }
            .sortedByDescending { it.second.first }
        val ex = dao.extractStatsBetween(f, to).associate { it.ok to it.c }
        ReadingStats(
            totalOpens = total,
            readWithoutOpening = quick,
            totalSeconds = seconds,
            perCategory = perCategory,
            perFeed = perFeed,
            perDay = perDay.map { it.day to it.c },
            readabilityOk = ex[true] ?: 0,
            readabilityKo = ex[false] ?: 0,
            from = f,
            to = to
        )
    }
}
