// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import androidx.sqlite.db.SimpleSQLiteQuery
import com.pressia.data.local.ARTICLE_LIST_COLUMNS
import com.pressia.data.local.ArticleEntity
import com.pressia.data.local.PressDao

/**
 * Recherche locale (index FTS4 `article_fts`, SQL brut). Pure lecture : aucune écriture,
 * aucun verrou de synchronisation.
 *
 * [scope] résout un identifiant de dossier affiché en `(identifiants réels, pasDeDossier)`
 * - la règle vit dans le dépôt (dossiers fusionnés), le service ne fait que la recevoir.
 */
class SearchService(
    private val dao: PressDao,
    private val scope: suspend (String?) -> Pair<List<String>, Int>
) {
    /**
     * Recherche **uniquement dans la base locale** : ce sont les articles que le lecteur peut
     * ouvrir et marquer, et la recherche du compte est partielle (Feedly ne renvoie que quelques
     * entrées) — l'interroger laissait croire à des résultats complets alors qu'elle en masquait
     * la majorité. Aucun appel réseau ici.
     *
     * L'index FTS4 (`article_fts`) remplace le `LIKE '%…%'` qui scannait le HTML de tous les
     * articles. La saisie donne des **préfixes de mots** (comme avant, mais par mot et non par
     * sous-chaîne arbitraire) ; l'apostrophe typographique et la droite séparent pareillement les
     * mots pour le tokenizer `unicode61`.
     *
     * [withBody] = faux par défaut : titre et auteur seuls ; [limit]/[offset] découpent les
     * résultats en pages de [SEARCH_PAGE].
     */
    suspend fun search(
        q: String, feedId: String?, catId: String?, withBody: Boolean = false,
        unreadOnly: Boolean = false, limit: Int = SEARCH_PAGE, offset: Int = 0
    ): List<ArticleEntity> {
        val query = searchQuery(q, feedId, catId, withBody, unreadOnly, limit, offset, idsOnly = false)
            ?: return emptyList()
        return dao.rawSearch(query)
    }

    /** Tous les non-lus d'une recherche, sans pagination (voir « marquer tous les résultats lus »). */
    suspend fun searchUnreadIds(
        q: String, feedId: String?, catId: String?, withBody: Boolean = false
    ): List<String> {
        val query = searchQuery(
            q, feedId, catId, withBody, unreadOnly = true, 0, 0, idsOnly = true,
            markableOnly = true
        ) ?: return emptyList()
        return dao.rawSearchIds(query)
    }

    /**
     * Nombre total de résultats de la recherche : même prédicat que [search], sans pagination.
     * La liste reste chargée par pages de [SEARCH_PAGE] ; ce compteur ne fait qu'un `COUNT(*)`.
     * [newerThanMs] restreint aux articles publiés après cette date (notification des règles).
     */
    suspend fun searchCount(
        q: String, feedId: String?, catId: String?, withBody: Boolean = false,
        unreadOnly: Boolean = false, newerThanMs: Long? = null
    ): Int {
        val query = searchQuery(
            q, feedId, catId, withBody, unreadOnly, limit = 0, offset = 0,
            idsOnly = true, countOnly = true, newerThanMs = newerThanMs
        ) ?: return 0
        return dao.rawCount(query)
    }

    /** Tous les identifiants qui correspondent à une règle, sans pagination (voir [applyRules]). */
    suspend fun searchAllIds(
        q: String, feedId: String?, catId: String?, withBody: Boolean = false
    ): List<String> {
        val query = searchQuery(q, feedId, catId, withBody, unreadOnly = false, 0, 0, idsOnly = true)
            ?: return emptyList()
        return dao.rawSearchIds(query)
    }

    /**
     * Construit la requête de recherche (SQL brut : `article_fts` n'est pas une entité Room).
     * Rend null quand la saisie ne contient aucun mot (ponctuation seule) : pas de `MATCH ''`.
     */
    private suspend fun searchQuery(
        q: String, feedId: String?, catId: String?, withBody: Boolean,
        unreadOnly: Boolean, limit: Int, offset: Int, idsOnly: Boolean, countOnly: Boolean = false,
        newerThanMs: Long? = null, markableOnly: Boolean = false
    ): SimpleSQLiteQuery? {
        val tokens = ftsTokens(q)
        if (tokens.isEmpty()) return null
        val (catIds, catEmpty) = scope(catId)
        val conditions = ArrayList<String>()
        val args = ArrayList<Any?>()
        if (feedId != null) {
            conditions += "feedId = ?"
            args += feedId
        }
        if (catEmpty == 0) {
            // Sous-requête sur les dossiers (et non liste de flux) : un dossier de plus de
            // 999 flux dépassait la limite de variables de SQLite.
            conditions += "feedId IN (SELECT id FROM subscriptions WHERE categoryId IN (" +
                catIds.joinToString(",") { "?" } + "))"
            args.addAll(catIds)
        }
        if (unreadOnly) conditions += "unread = 1"
        if (markableOnly) conditions += "starred = 0 AND laterSaved = 0"
        if (newerThanMs != null && newerThanMs > 0) {
            conditions += "published > ?"
            args += newerThanMs
        }
        if (withBody) {
            conditions += "rowid IN (SELECT docid FROM article_fts WHERE article_fts MATCH ?)"
            args += ftsAll(tokens)
        } else {
            // FTS4 n'accepte pas une parenthèse autour de deux requêtes de colonne : deux
            // sous-requêtes réunies par OR donnent le même résultat (titre **ou** auteur).
            conditions += "(rowid IN (SELECT docid FROM article_fts WHERE article_fts MATCH ?) OR " +
                "rowid IN (SELECT docid FROM article_fts WHERE article_fts MATCH ?))"
            args += ftsColumn("title", tokens)
            args += ftsColumn("author", tokens)
        }
        var sql = if (countOnly) {
            "SELECT COUNT(*) FROM articles WHERE " + conditions.joinToString(" AND ")
        } else {
            "SELECT " + (if (idsOnly) "id" else ARTICLE_LIST_COLUMNS) +
                " FROM articles WHERE " + conditions.joinToString(" AND ")
        }
        if (!idsOnly && !countOnly) {
            // `id DESC` départage deux articles de même date : sans lui, deux pages successives
            // pouvaient répéter ou sauter des lignes.
            sql += " ORDER BY published DESC, id DESC LIMIT ? OFFSET ?"
            args += limit
            args += offset
        }
        return SimpleSQLiteQuery(sql, args.toTypedArray())
    }
}
