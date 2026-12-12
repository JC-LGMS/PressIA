// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import androidx.annotation.StringRes
import com.pressia.R

data class ReadingStats(
    /** Articles ouverts au moins une fois. */
    val totalOpens: Int,
    /** Articles passés en lu sans ouverture. */
    val readWithoutOpening: Int,
    /** Temps de lecture cumulé (secondes). */
    val totalSeconds: Int,
    /** Temps par dossier : label → secondes. */
    val perCategory: List<Pair<String, Int>>,
    /** Temps par flux : label → (secondes, ouvertures). */
    val perFeed: List<Pair<String, Pair<Int, Int>>>,
    /** Ouvertures par jour local : « 2026-10-01 » → nombre. */
    val perDay: List<Pair<String, Int>>,
    val readabilityOk: Int,
    val readabilityKo: Int,
    /** Bornes de la période affichée (ms). */
    val from: Long = 0L,
    val to: Long = 0L
) {
    /** Durée moyenne d'une ouverture (secondes). */
    val avgSeconds: Int get() = if (totalOpens == 0) 0 else totalSeconds / totalOpens
}

/** Périodes proposées dans les stats. */
enum class StatsPeriod(val id: String, @StringRes val labelRes: Int) {
    DAY("day", R.string.stats_period_day),
    WEEK("7d", R.string.stats_period_week),
    MONTH("30d", R.string.stats_period_month),
    ALL("all", R.string.stats_period_all);

    companion object {
        fun of(id: String): StatsPeriod = entries.firstOrNull { it.id == id } ?: WEEK
    }
}

/**
 * Bornes `[from, to]` d'une période stats.
 * - [year] > 0 force l'année civile (prioritaire sur [period]).
 * - `first` = timestamp de la toute première lecture (0 si aucune).
 */
fun statsRange(period: StatsPeriod, year: Int = 0, now: Long = System.currentTimeMillis(), first: Long = 0L): LongArray {
    if (year > 0) {
        val c = java.util.Calendar.getInstance()
        c.clear(); c.set(year, 0, 1, 0, 0, 0)
        val from = c.timeInMillis
        c.set(year + 1, 0, 1, 0, 0, 0)
        val to = c.timeInMillis - 1
        return longArrayOf(from, if (to < now) to else now)
    }
    val from = when (period) {
        StatsPeriod.DAY -> startOfDay(now)
        // Jours **calendaires** : une journée de changement d'heure ne fait pas 24 h et la
        // soustraction en millisecondes décalait la borne d'une heure.
        StatsPeriod.WEEK -> startOfDaysAgo(now, 6)
        StatsPeriod.MONTH -> startOfDaysAgo(now, 29)
        StatsPeriod.ALL -> if (first > 0L) first else 0L
    }
    return longArrayOf(from, now)
}

/** Début de la journée locale située [days] jours calendaires avant [ts] (heure d'été comprise). */
fun startOfDaysAgo(ts: Long, days: Int): Long {
    val c = java.util.Calendar.getInstance()
    c.timeInMillis = ts
    c.add(java.util.Calendar.DAY_OF_YEAR, -days)
    return startOfDay(c.timeInMillis)
}

/**
 * Borne basse effective des statistiques : la période demandée, jamais avant la remise à zéro
 * (voir [Prefs.STATS_SINCE]). Fonction pure, testable sans base ni appareil.
 */
fun statsLowerBound(from: Long, since: Long): Long = maxOf(from, since)

/** Début de la journée locale (00:00) contenant [ts]. */
fun startOfDay(ts: Long): Long {
    val c = java.util.Calendar.getInstance()
    c.timeInMillis = ts
    c.set(java.util.Calendar.HOUR_OF_DAY, 0)
    c.set(java.util.Calendar.MINUTE, 0)
    c.set(java.util.Calendar.SECOND, 0)
    c.set(java.util.Calendar.MILLISECOND, 0)
    return c.timeInMillis
}

/** Tri du bloc « temps par flux ». */
enum class FeedSort(@StringRes val labelRes: Int) {
    TIME_DESC(R.string.stats_sort_time_desc), TIME_ASC(R.string.stats_sort_time_asc),
    OPENS_DESC(R.string.stats_sort_opens_desc), OPENS_ASC(R.string.stats_sort_opens_asc)
}

/** Trie les flux par temps ou nombre d'ouvertures, croissant ou décroissant. */
fun sortFeeds(feeds: List<Pair<String, Pair<Int, Int>>>, sort: FeedSort): List<Pair<String, Pair<Int, Int>>> = when (sort) {
    FeedSort.TIME_DESC -> feeds.sortedByDescending { it.second.first }
    FeedSort.TIME_ASC -> feeds.sortedBy { it.second.first }
    FeedSort.OPENS_DESC -> feeds.sortedByDescending { it.second.second }
    FeedSort.OPENS_ASC -> feeds.sortedBy { it.second.second }
}

/** Libellé court d'un jour stats (« 2026-10-01 » → « jeu. 1/10 »), dans la locale donnée. */
fun dayLabelShort(day: String, locale: java.util.Locale = com.pressia.AppLanguage.locale()): String {
    val p = day.split("-").mapNotNull { it.toIntOrNull() }
    if (p.size != 3) return day
    val c = java.util.Calendar.getInstance()
    c.clear(); c.set(p[0], p[1] - 1, p[2])
    val dow = java.text.SimpleDateFormat("EEE", locale).format(c.time)
    // Ordre jour/mois de la locale : « 1/10 » se lisait 10 janvier en anglais (mois d'abord).
    val pattern = (java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT, locale)
        as? java.text.SimpleDateFormat)?.toPattern().orEmpty()
    val monthFirst = pattern.indexOf('M') >= 0 &&
        (pattern.indexOf('d') < 0 || pattern.indexOf('M') < pattern.indexOf('d'))
    val dayMonth = if (monthFirst) "${p[1]}/${p[2]}" else "${p[2]}/${p[1]}"
    return "$dow $dayMonth"
}

/** Durée lisible : « 12 h 34 min », « 4 min 05 s », « 42 s ». */
fun fmtDuration(sec: Int): String {
    if (sec <= 0) return com.pressia.AppLanguage.stringOr(com.pressia.R.string.duration_seconds, "0 s", 0)
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    fun pad(v: Int) = String.format(java.util.Locale.ROOT, "%02d", v)
    return when {
        h > 0 -> com.pressia.AppLanguage.stringOr(
            com.pressia.R.string.duration_hours, "$h h ${pad(m)} min", h, m
        )
        m > 0 -> com.pressia.AppLanguage.stringOr(
            com.pressia.R.string.duration_minutes, "$m min ${pad(s)} s", m, s
        )
        else -> com.pressia.AppLanguage.stringOr(com.pressia.R.string.duration_seconds, "$s s", s)
    }
}

/**
 * Mots d'une saisie pour l'index FTS4 : lettres et chiffres seulement, en minuscules, dans
 * l'ordre et sans doublon. La ponctuation sépare les mots comme le tokenizer `unicode61` :
 * « l'article » et « l’article » donnent les mêmes mots, et `%` / `_` ne sont plus des jokers.
 */
fun ftsTokens(q: String): List<String> =
    Regex("[\\p{L}\\p{N}]+").findAll(q.lowercase()).map { it.value }.distinct().toList()

/** Expression `MATCH` sur toutes les colonnes : chaque mot en préfixe, tous présents (ET). */
fun ftsAll(tokens: List<String>): String =
    tokens.joinToString(" ") { "\"$it\"*" }

/**
 * Expression `MATCH` limitée à une colonne (titre ou auteur) : tous les mots doivent y figurer.
 *
 * FTS4 n'honore la portée de colonne que sous la forme `colonne:mot*`. Avec `colonne:(…)` ou
 * `colonne:"mot"*` il retombe sur **toutes** les colonnes : le « titre seul » remontait des
 * articles dont seul le corps citait le mot. La forme nue est sans risque, [ftsTokens] ayant déjà
 * réduit les mots aux lettres/chiffres en minuscules (un mot-clé FTS est en majuscules).
 */
fun ftsColumn(column: String, tokens: List<String>): String =
    tokens.joinToString(" ") { "$column:$it*" }
