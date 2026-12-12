// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import com.pressia.appString

import com.pressia.R

import android.content.Context
import com.pressia.data.local.PressDatabase
import com.pressia.data.local.ThumbStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Entretien de la base (VACUUM + point de contrôle WAL) et mesure du cache local.
 *
 * Aucun verrou de synchronisation : `VACUUM` refuse de tourner dans une transaction, et
 * un ménage impossible n'est jamais bloquant pour l'appelant (échec journalisé).
 */
class DbMaintenance(private val ctx: Context, private val db: PressDatabase) {

    /**
     * Détail du cache local, dans le même ordre que le total (base, images, miniatures).
     * Mesuré en **une** passe : l'écran Réglages demandait autrefois le total puis le détail,
     * soit deux listings de la base et deux tailles du cache Coil pour un seul affichage.
     */
    data class CacheBreakdown(val dbBytes: Long, val coilBytes: Long, val thumbsBytes: Long) {
        val totalBytes: Long get() = dbBytes + coilBytes + thumbsBytes
    }

    /** Mesure du cache local (voir [CacheBreakdown]). */
    suspend fun cacheBreakdown(): CacheBreakdown = withContext(Dispatchers.IO) {
        var db = 0L
        val dbDir = ctx.getDatabasePath("pressia.db")?.parentFile
        dbDir?.listFiles { f -> f.name.startsWith("pressia.db") }?.forEach { db += it.length() }
        val coil = runCatching { coil.Coil.imageLoader(ctx).diskCache?.size ?: 0L }.getOrDefault(0L)
        val thumbs = runCatching { ThumbStore.sizeBytes(ctx) }.getOrDefault(0L)
        CacheBreakdown(db, coil, thumbs)
    }

    /** Taille du cache formatée pour l'affichage (« 12,4 Mo »). */
    fun cacheInfo(b: CacheBreakdown): String = formatCacheBytes(b.totalBytes)

    /** Détail du cache formaté (« articles 17,3 Mo · images 68,0 Ko · miniatures 284,0 Ko »). */
    fun cacheDetail(b: CacheBreakdown): String =
        // « images » = cache disque de Coil : les images d'articles (bannière en pleine taille,
        // corps) et les favicons — les images du corps y sont préchargées par syncImages, les
        // miniatures (filesDir/thumbs, un fichier par article au gabarit de l'écran) en sont donc
        // distinctes. Le libellé le dit, la question revenait.
        ctx.appString(
            R.string.cache_summary,
            formatCacheBytes(b.dbBytes),
            formatCacheBytes(b.coilBytes),
            formatCacheBytes(b.thumbsBytes)
        )

    /**
     * Récupère l'espace libéré par une suppression de masse (compte, flux, remise à zéro des
     * stats). SQLite laisse les pages libérées dans le fichier : « Cache utilisé » ne redescend
     * pas alors que plus rien n'y est lu — le fichier garde sa taille jusqu'au prochain VACUUM.
     *
     * Le `VACUUM` réécrit la base **dans le journal WAL** ; sans le point de contrôle qui suit,
     * le fichier principal garde sa taille et le WAL, lui, gonfle : le cache affiché montait
     * même après une suppression. `TRUNCATE` recopie les pages compactées dans le fichier
     * principal et ramène le WAL à zéro, seul état où la taille affichée redevient vraie.
     *
     * Hors transaction, `VACUUM` la refuse, et jamais bloquant pour l'appelant : un ménage
     * impossible ne laisse qu'un fichier plus gros que nécessaire.
     */
    suspend fun vacuum() = withContext(Dispatchers.IO) {
        runCatching {
            db.openHelper.writableDatabase.execSQL("VACUUM")
            db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
            // VACUUM peut renuméroter les rowid d'une table sans clé INTEGER : l'index FTS4
            // (docid = rowid) serait alors décalé. On le reconstruit depuis la table de contenu.
            db.openHelper.writableDatabase.execSQL("INSERT INTO article_fts(article_fts) VALUES('rebuild')")
        }.onFailure { android.util.Log.w("PressIA", "VACUUM impossible : ${it.message}") }
    }
}
