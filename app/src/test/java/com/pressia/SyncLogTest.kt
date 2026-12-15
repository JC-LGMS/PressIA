// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.data.SYNC_LOG_KEEP_MS
import com.pressia.data.SYNC_LOG_MAX
import com.pressia.data.SyncLogEvent
import com.pressia.data.SyncLogKind
import com.pressia.data.appendSyncLog
import com.pressia.data.decodeSyncLog
import com.pressia.data.encodeSyncLog
import com.pressia.data.feedSyncState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Journal de synchronisation : fenêtre de 7 jours, plafond, JSON et état d'un flux. */
class SyncLogTest {

    private fun ev(at: Long, kind: String = SyncLogKind.OK, feed: String? = null) =
        SyncLogEvent(at, kind, "qui", feed, "cause")

    @Test
    fun `le journal ne garde que 7 jours`() {
        val now = 1_000_000_000_000L
        val trop_vieux = now - SYNC_LOG_KEEP_MS - 1
        val garde = appendSyncLog(listOf(ev(trop_vieux)), ev(now), now)
        assertEquals(1, garde.size)
        assertEquals(now, garde[0].at)
    }

    @Test
    fun `le journal est plafonne et trie du plus recent`() {
        val now = 1_000_000_000_000L
        val beaucoup = (1..SYNC_LOG_MAX + 20).map { ev(now - it) }
        val garde = appendSyncLog(beaucoup, ev(now), now)
        assertEquals(SYNC_LOG_MAX, garde.size)
        assertEquals(now, garde[0].at)
        // Décroissant : la première ligne est la plus récente.
        assertTrue(garde.zipWithNext().all { (a, b) -> a.at >= b.at })
    }

    @Test
    fun `le journal fait l aller et retour en json`() {
        val events = listOf(
            SyncLogEvent(
                42L, SyncLogKind.IMAGE, "Feedly", "feed/1",
                "titre — HTTP 500", "https://exemple.fr/image.jpg"
            ),
            SyncLogEvent(41L, SyncLogKind.OK, "", null, "Synchronisation terminée")
        )
        assertEquals(events, decodeSyncLog(encodeSyncLog(events)))
        assertTrue(decodeSyncLog("").isEmpty())
        assertTrue(decodeSyncLog("pas du json").isEmpty())
        assertTrue(decodeSyncLog("[{\"t\":1}]").single().who.isEmpty())
    }

    @Test
    fun `le journal ne garde que 48 heures`() {
        val now = 1_000_000_000_000L
        assertEquals(48L * 60 * 60 * 1000, SYNC_LOG_KEEP_MS)
        val garde = appendSyncLog(listOf(ev(now)), ev(now - 47L * 60 * 60 * 1000), now)
        assertEquals(2, garde.size)
        val jete = appendSyncLog(listOf(ev(now)), ev(now - 49L * 60 * 60 * 1000), now)
        assertEquals(1, jete.size)
    }

    @Test
    fun `l etat d un flux prend sa derniere erreur puis celle de son compte`() {
        val log = listOf(
            SyncLogEvent(30L, SyncLogKind.OK, "", null, "fin"),
            SyncLogEvent(20L, SyncLogKind.IMAGE, "Mediapart", "f1", "HTTP 404"),
            SyncLogEvent(10L, SyncLogKind.ERROR, "Feedly", null, "délai dépassé")
        )
        // Erreur du flux lui-même.
        val sien = feedSyncState(log, "f1", "Feedly")
        assertEquals(30L, sien.lastOkAt)
        assertEquals(20L, sien.lastErrorAt)
        assertEquals(SyncLogKind.IMAGE, sien.lastErrorKind)
        assertEquals("HTTP 404", sien.lastError)
        // Flux sans erreur propre : celle de son compte.
        val compte = feedSyncState(log, "f2", "Feedly")
        assertEquals(10L, compte.lastErrorAt)
        // Aucune erreur du tout.
        val vierge = feedSyncState(listOf(SyncLogEvent(5L, SyncLogKind.OK, "")), "f3", null)
        assertEquals(5L, vierge.lastOkAt)
        assertNull(vierge.lastErrorAt)
        // L'erreur d'un autre compte ne vise pas ce flux.
        val autreCompte = listOf(
            SyncLogEvent(10L, SyncLogKind.ERROR, "Inoreader", null, "délai dépassé")
        )
        val pasLaMienne = feedSyncState(autreCompte, "f4", "Feedly")
        assertNull(pasLaMienne.lastErrorAt)
    }
}
