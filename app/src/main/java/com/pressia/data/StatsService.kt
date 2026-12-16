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
        val subs = dao.subscriptions()
        val titles = subs.associateBy({ it.id }, { it.title })
        val catRows = dao.categories()
        val cats = catRows.associateBy({ it.id }, { it.label })
        val catById = catRows.associateBy { it.id }
        val catSeconds = dao.secondsByCategory(f, to)
        val catTitleOf = { id: String -> cats[id] ?: id }
        val duplicatedCats = catSeconds.map { catTitleOf(it.categoryId.orEmpty()) }
            .groupingBy { it }.eachCount().filterValues { it > 1 }.keys
        val perCategory = catSeconds
            .map { row ->
                val id = row.categoryId.orEmpty()
                val base = catTitleOf(id)
                val label = if (base in duplicatedCats) {
                    val provider = catById[id]?.provider
                    val detail = if (provider != null && !isLocalProvider(provider)) {
                        serviceLabel(providerBase(provider))
                    } else ""
                    if (detail.isNotBlank()) "$base ($detail)" else base
                } else base
                label to row.secs
            }
            .filter { it.first.isNotBlank() }
        // Les traces d'un flux supprimé sont conservées (les stats ne repartent pas de zéro avec
        // un compte) : sans titre en base, ses lectures se regroupent sous un même libellé.
        // Regroupement par identifiant de flux (et non par titre) : deux flux homonymes ne
        // doivent pas additionner leurs lectures ; leurs libellés sont précisés par l'hôte.
        val byFeed = dao.secondsByFeed(f, to).groupBy { it.feedId }
        val titleOf = { id: String -> titles[id] ?: deletedFeedLabel }
        val duplicated = byFeed.keys.groupingBy(titleOf).eachCount().filterValues { it > 1 }.keys
        val subById = subs.associateBy { it.id }
        val detail = { feedId: String ->
            val sub = subById[feedId]
            val raw = sub?.siteUrl?.takeIf { it.isNotBlank() }
                ?: sub?.url?.takeIf { it.isNotBlank() } ?: feedId
            val host = Regex("https?://([^/]+)").find(raw)?.groupValues?.getOrNull(1)
                ?.removePrefix("www.").orEmpty()
            if (host.isNotBlank()) host else sub?.let { serviceLabel(providerBase(it.provider)) }.orEmpty()
        }
        val perFeed = byFeed.map { (feedId, rows) ->
            val base = titleOf(feedId)
            val label = if (base in duplicated) detail(feedId).takeIf { it.isNotBlank() }
                ?.let { "$base ($it)" } ?: base else base
            label to (rows.sumOf { it.secs } to rows.sumOf { it.c })
        }.sortedByDescending { it.second.first }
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
