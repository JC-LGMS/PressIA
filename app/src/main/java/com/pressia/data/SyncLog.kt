// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import org.json.JSONArray
import org.json.JSONObject

/** Journal de synchronisation conservé : **48 heures**, [SYNC_LOG_MAX] entrées au plus. */
const val SYNC_LOG_KEEP_MS = 48L * 60 * 60 * 1000
const val SYNC_LOG_MAX = 300

/** Nature d'une ligne du journal. */
object SyncLogKind {
    /** Passe de synchronisation terminée sans compte en échec. */
    const val OK = "ok"

    /** Un compte (ou un flux local) a échoué : [SyncLogEvent.msg] dit pourquoi. */
    const val ERROR = "err"

    /** Image non récupérée (timeout, 404, trop lourde…). */
    const val IMAGE = "img"

    /** Ligne de la file montante refusée définitivement par le service. */
    const val QUEUE = "queue"
}

/**
 * Une ligne du journal : [at] (heure de l'événement), [kind] (voir [SyncLogKind]), [who] (compte
 * ou flux concerné, pour l'affichage), [feedId] (quand l'événement vise un flux précis, pour
 * l'écran d'état d'un flux), [msg] (cause, en clair) et [link] (l'URL d'une image non récupérée,
 * pour la copier d'un geste).
 *
 * shortcut: [msg] est figé dans la langue de la synchronisation ; il ne se retraduit pas après un
 * changement de langue (les lignes vivent 48 h au plus).
 */
data class SyncLogEvent(
    val at: Long,
    val kind: String,
    val who: String,
    val feedId: String? = null,
    val msg: String = "",
    val link: String? = null
)

fun encodeSyncLog(events: List<SyncLogEvent>): String = JSONArray().apply {
    events.forEach { e ->
        val o = JSONObject().put("t", e.at).put("k", e.kind).put("w", e.who).put("m", e.msg)
        if (!e.feedId.isNullOrBlank()) o.put("f", e.feedId)
        if (!e.link.isNullOrBlank()) o.put("u", e.link)
        put(o)
    }
}.toString()

fun decodeSyncLog(raw: String?): List<SyncLogEvent> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val a = JSONArray(raw)
        (0 until a.length()).mapNotNull { i ->
            val o = a.optJSONObject(i) ?: return@mapNotNull null
            SyncLogEvent(
                at = o.optLong("t"),
                kind = o.optString("k"),
                who = o.optString("w"),
                feedId = o.optString("f").takeIf { it.isNotBlank() },
                msg = o.optString("m"),
                link = o.optString("u").takeIf { it.isNotBlank() }
            )
        }
    }.getOrDefault(emptyList())
}

/**
 * Ajoute [event] à [events] et ne garde que la fenêtre de 48 heures, [SYNC_LOG_MAX] entrées au plus,
 * de la plus récente à la plus ancienne. Pure (testée) : le dépôt n'a qu'à la lire et l'écrire.
 */
fun appendSyncLog(
    events: List<SyncLogEvent>,
    event: SyncLogEvent,
    now: Long = event.at
): List<SyncLogEvent> =
    (listOf(event) + events)
        .filter { it.at >= now - SYNC_LOG_KEEP_MS }
        .sortedByDescending { it.at }
        .take(SYNC_LOG_MAX)

/** Dernière réussite et dernière erreur d'un flux, tirées du journal (écran d'état d'un flux). */
data class FeedSyncState(
    val lastOkAt: Long? = null,
    val lastErrorAt: Long? = null,
    val lastErrorKind: String = "",
    val lastError: String = ""
)

/**
 * État d'un flux : la dernière passe réussie (globale, une synchronisation réussie vaut pour tous
 * ses flux) et la dernière erreur qui le vise — par son identifiant, ou celle de son compte
 * ([accountLabel], le libellé porté par les lignes d'échec de compte) quand l'échec porte sur la
 * passe entière.
 */
fun feedSyncState(
    events: List<SyncLogEvent>,
    feedId: String?,
    accountLabel: String? = null
): FeedSyncState {
    val ok = events.firstOrNull { it.kind == SyncLogKind.OK }
    val error = events.firstOrNull {
        it.kind != SyncLogKind.OK && (
            (feedId != null && it.feedId == feedId) ||
                (it.feedId == null && accountLabel != null && it.who == accountLabel)
            )
    } ?: events.firstOrNull { it.kind == SyncLogKind.ERROR && it.feedId == null }
    return FeedSyncState(ok?.at, error?.at, error?.kind.orEmpty(), error?.msg.orEmpty())
}
