// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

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
enum class StatsPeriod(val id: String, val label: String) {
    DAY("day", "Aujourd'hui"),
    WEEK("7d", "7 jours"),
    MONTH("30d", "30 jours"),
    ALL("all", "Depuis le début");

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
enum class FeedSort(val label: String) {
    TIME_DESC("Temps ↓"), TIME_ASC("Temps ↑"), OPENS_DESC("Ouvertures ↓"), OPENS_ASC("Ouvertures ↑")
}

/** Trie les flux par temps ou nombre d'ouvertures, croissant ou décroissant. */
fun sortFeeds(feeds: List<Pair<String, Pair<Int, Int>>>, sort: FeedSort): List<Pair<String, Pair<Int, Int>>> = when (sort) {
    FeedSort.TIME_DESC -> feeds.sortedByDescending { it.second.first }
    FeedSort.TIME_ASC -> feeds.sortedBy { it.second.first }
    FeedSort.OPENS_DESC -> feeds.sortedByDescending { it.second.second }
    FeedSort.OPENS_ASC -> feeds.sortedBy { it.second.second }
}

/** Libellé court d'un jour stats (« 2026-10-01 » → « jeu. 1/10 »). */
fun dayLabelShort(day: String): String {
    val p = day.split("-").mapNotNull { it.toIntOrNull() }
    if (p.size != 3) return day
    val c = java.util.Calendar.getInstance()
    c.clear(); c.set(p[0], p[1] - 1, p[2])
    val dow = when (c.get(java.util.Calendar.DAY_OF_WEEK)) {
        2 -> "lun."; 3 -> "mar."; 4 -> "mer."; 5 -> "jeu."; 6 -> "ven."; 7 -> "sam."; else -> "dim."
    }
    return "$dow ${p[2]}/${p[1]}"
}

/** Durée lisible : « 12 h 34 min », « 4 min 05 s », « 42 s ». */
fun fmtDuration(sec: Int): String {
    if (sec <= 0) return "0 s"
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return when {
        h > 0 -> "${h} h ${"%02d".format(m)} min"
        m > 0 -> "${m} min ${"%02d".format(s)} s"
        else -> "${s} s"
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
