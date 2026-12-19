// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import com.pressia.data.local.ArticleEntity
import com.pressia.data.local.PressDao
import com.pressia.data.local.Prefs
import com.pressia.data.local.QueuedAction
import com.pressia.data.remote.FeedProvider
import com.pressia.data.remote.IdSet
import com.pressia.data.remote.readLaterHash
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Tableau « Read later » des comptes (Feedly `global.saved`, étiquette `starred` d'Inoreader et
 * de FreshRSS).
 *
 * Extrait de `PressRepository` : la replongée est propre à chaque service, et son empreinte
 * (`Prefs.READLATER_HASHES`) est une lecture-modification-écriture en DataStore — son verrou
 * [hashMutex] vit donc ici. Il ne partage rien avec les caches de réconciliation du dépôt
 * (`RECONCILE_*`) : ce sont des clés distinctes, chacune avec son propre verrou.
 *
 * [storeArticles] et [cutoffFor] restent au dépôt : l'écriture d'articles passe par son verrou
 * (`articlesMutex`) et la fenêtre d'auto-lecture dépend de ses réglages.
 */
class ReadLaterService(
    private val dao: PressDao,
    private val prefs: Prefs,
    private val providerFor: (String?) -> FeedProvider,
    private val accountService: AccountService,
    private val storeArticles: suspend (List<ArticleEntity>, Long?, String?) -> Int,
    private val cutoffFor: suspend (String) -> Long?,
    private val noteRateLimit: (Throwable, String, String) -> Unit,
    private val pokeLists: () -> Unit
) {
    /** Empreintes des tableaux par compte (`READLATER_HASHES`) : lecture-modification-écriture. */
    private val hashMutex = Mutex()

    /**
     * Actualise le tableau « Read later » des comptes. Le marquage est propre au compte et
     * indépendant des étoiles PressIA : un article peut être dans l'un, l'autre, ou les deux.
     */
    suspend fun sync(): Int = withContext(Dispatchers.IO) {
        val accounts = accountService.all()
        if (accounts.isEmpty()) return@withContext 0
        val added = coroutineScope {
            // Une replongée **par service** : deux comptes du même service partagent les lignes
            // `subscriptions`, si bien que l'effacement de l'un emportait les marques que l'autre
            // venait de poser — et l'empreinte « inchangé » de celui-ci les laissait perdues.
            accounts.groupBy { providerBase(it.id) }.values.map { group ->
                async { syncService(group) }
            }.awaitAll().sum()
        }
        // Pas de passe miniatures ici : les appelants (pipeline, première synchronisation) en
        // lancent déjà une en parallèle, et un second passage simultané doublait les
        // téléchargements. `pokeLists` suffit pour faire suivre le tableau.
        pokeLists()
        added
    }

    /**
     * Replonge le tableau d'un service : une seule fois pour ses comptes, puisque leurs flux
     * partagent les mêmes lignes. Si un compte échoue **avant** l'effacement, rien n'est touché :
     * on ne saurait pas quelles marques lui appartenaient.
     */
    private suspend fun syncService(group: List<CloudAccount>): Int {
        val provider = providerFor(group.first().provider)
        // Une étoile encore en file interdit le saut par empreinte : le serveur n'est pas à jour
        // de ce geste. La file est relue **avant** pour cette décision seulement.
        val idSets = HashMap<String, IdSet?>()
        val pending = dao.pendingLaterActions()
        var allUnchanged = pending.none { pendingTargetsGroup(it, group) }
        // Voie légère d'abord : mêmes IDs qu'au dernier import (liste complète, rien en attente)
        // = rien à redescendre — ni contenus, ni stockage, ni miniatures. Un appel IDs réussi
        // prouve la session.
        for (account in group) {
            try {
                val idSet = provider.readLaterIds(account.token)
                idSets[account.id] = idSet
                if (idSet != null) accountService.clearExpired(account.id)
                val unchanged = idSet != null && idSet.complete &&
                    readLaterHashes()[account.id] == savedHash(account, idSet.ids)
                if (unchanged) {
                    android.util.Log.i(
                        "PressIA",
                        "read later ${account.id} inchangé (${idSet?.ids?.size ?: 0} articles)"
                    )
                } else {
                    allUnchanged = false
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                noteRateLimit(e, account.id, account.label)
                android.util.Log.e("PressIA", "read later ${account.id} failed", e)
                if (isAuthFailure(e)) accountService.markExpired(account.id)
                return 0
            }
        }
        if (allUnchanged) return 0
        // Les contenus d'abord : un échec réseau ici laisse les marques locales en place.
        val tables = HashMap<String, List<ArticleEntity>>()
        for (account in group) {
            try {
                val items = provider.readLater(account.token)
                android.util.Log.d("PressIA", "read later ${account.id} : ${items.size} articles")
                // Liste vide sans IDs, ou contredisant une liste d'IDs non vide : état inconnu
                // (endpoint refusé), on ne touche à rien plutôt que de vider le tableau.
                val idSet = idSets[account.id]
                if (items.isEmpty() && (idSet == null || idSet.ids.isNotEmpty())) return 0
                if (items.isNotEmpty()) accountService.clearExpired(account.id)
                tables[account.id] = items
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                noteRateLimit(e, account.id, account.label)
                android.util.Log.e("PressIA", "read later ${account.id} failed", e)
                if (isAuthFailure(e)) accountService.markExpired(account.id)
                return 0
            }
        }
        // Un article retiré du tableau ne doit pas rester marqué : on repart d'un tableau vierge,
        // une seule fois pour le service, puis on repose celui de chaque compte. L'effacement est
        // **propre au service** : un flux suivi par deux services ne perd pas les marques de
        // l'autre (leur passe « inchangée » ne les réimporterait pas).
        //
        // Cela couvre aussi les articles des flux qu'on ne suit plus (le tableau en garde par
        // nature). L'empreinte est vidée **avant** l'effacement : une coupure du processus entre
        // les deux (l'écriture des articles suit) laissait les marques perdues et l'empreinte
        // inchangée, donc jamais réimportées — la liste « Read later » restait vide.
        group.forEach { storeReadLaterHash(it.id, "") }
        dao.clearLaterOfService(provider.id)
        var added = 0
        for (account in group) {
            val items = tables[account.id].orEmpty()
            added += storeArticles(items, cutoffFor(provider.id), account.id)
            // Le tableau redescendu est marqué de son service : c'est ce qui sépare
            // « À lire plus tard - Feedly » de celui d'Inoreader dans les Favoris.
            // Paquets de 500 : un tableau de plusieurs milliers d'identifiants dépasse la limite
            // de variables SQLite des anciens Android.
            items.map { it.id }.chunked(500).forEach {
                dao.setLaterProvider(it, provider.id)
            }
            storeReadLaterHash(account.id, savedHash(account, items.map { it.id }.toSet()))
        }
        // Étoiles posées ou retirées pendant la replongée : la file est relue **après** l'import
        // (une étoile arrivée pendant le téléchargement n'était pas dans la liste lue au début),
        // et appliquée dans l'ordre : la dernière action par article gagne.
        dao.pendingLaterActions().filter { pendingTargetsGroup(it, group) }.forEach { a ->
            if (a.kind == "save") dao.markLaterSaved(listOf(a.articleId))
            else dao.unmarkLaterSaved(listOf(a.articleId))
        }
        return added
    }

    /** Une action « Read later » en attente vise-t-elle ce groupe de comptes (même service) ? */
    private suspend fun pendingTargetsGroup(a: QueuedAction, group: List<CloudAccount>): Boolean {
        val route = a.feedId
        if (route.isNullOrBlank()) return true
        if (group.any { it.id == route }) return true
        val provider = dao.subscription(route)?.provider ?: return false
        return group.any { sameAccount(provider, it.id) || providerBase(provider) == it.service }
    }

    /**
     * Oublie l'empreinte d'un compte supprimé, et celle de ses jumeaux du même service (leur
     * tableau a pu perdre des marques avec `clearLaterOrphans`, la passe suivante doit le
     * réimporter). La clé du compte supprimé part aussi : reconnecté avec le même jeton il
     * retrouve le même identifiant, et l'ancienne empreinte ferait sauter l'import de son
     * tableau — liste vide jusqu'au moindre changement côté serveur.
     */
    suspend fun forget(accountId: String, twinIds: Set<String>) = hashMutex.withLock {
        val o = org.json.JSONObject()
        readLaterHashes().filterKeys { it != accountId && it !in twinIds }
            .forEach { (k, v) -> o.put(k, v) }
        prefs.set(Prefs.READLATER_HASHES, o.toString())
    }

    /** Cache dérivé hors sauvegarde : une restauration refait un import complet, sans danger. */
    suspend fun clearHashes() = hashMutex.withLock {
        prefs.set(Prefs.READLATER_HASHES, "")
    }

    /** Cache dérivé hors sauvegarde : une restauration refait un import complet, sans danger. */
    private suspend fun readLaterHashes(): Map<String, String> = runCatching {
        val raw = prefs.data.first()[Prefs.READLATER_HASHES].orEmpty()
        if (raw.isBlank()) return@runCatching emptyMap<String, String>()
        val o = org.json.JSONObject(raw)
        o.keys().asSequence().associateWith { o.optString(it) }
    }.getOrDefault(emptyMap())

    private suspend fun storeReadLaterHash(accountId: String, hash: String) = hashMutex.withLock {
        val o = org.json.JSONObject()
        (readLaterHashes() + (accountId to hash)).forEach { (k, v) -> o.put(k, v) }
        prefs.set(Prefs.READLATER_HASHES, o.toString())
    }

    /**
     * Empreinte du tableau « Read later » d'un compte, **service compris**.
     *
     * Le suffixe force une réimportation unique après l'ajout de la provenance
     * (`ArticleEntity.laterProvider`, migration 8→9) : les empreintes enregistrées sans lui ne
     * correspondent plus, donc chaque tableau redescend une fois et ses lignes reçoivent leur
     * service — y compris celles des flux désabonnés, que rien d'autre ne nomme.
     */
    private fun savedHash(account: CloudAccount, ids: Set<String>): String =
        readLaterHash(ids) + "|" + providerFor(account.provider).id
}
