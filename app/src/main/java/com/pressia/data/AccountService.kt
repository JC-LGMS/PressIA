// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import com.pressia.BuildConfig
import com.pressia.data.local.Prefs
import com.pressia.data.remote.FeedProvider
import com.pressia.data.remote.OAuth
import com.pressia.data.remote.inoreaderAuth
import com.pressia.data.remote.InoreaderAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Registre des comptes connectés, jetons et sessions expirées.
 *
 * Extraits de `PressRepository` : les trois verrous qui protègent ces tables
 * ([accountMutex], [expiredMutex], [renewMutex]) vivent ici et nulle part ailleurs.
 * Toute opération qui modifie le registre est une lecture-modification-écriture de
 * `Prefs.ACCOUNTS` : deux séquences simultanées perdraient la première (compte ajouté pendant un
 * renouvellement) — elles passent donc toutes par [accountMutex].
 */
class AccountService(
    private val prefs: Prefs,
    private val providerFor: (String?) -> FeedProvider
) {
    /** Registre `Prefs.ACCOUNTS` : lecture-modification-écriture, donc toujours verrouillé. */
    private val accountMutex = Mutex()
    /** Sessions expirées (comptes en 401/403, plus le pseudo-compte `instapaper`). */
    private val expiredMutex = Mutex()
    /** Renouvellement Inoreader : la synchro lance plusieurs appels en parallèle, chacun en 401. */
    private val renewMutex = Mutex()
    /** Jeton neuf déjà obtenu pour un jeton expiré (les 401 parallèles le réutilisent). */
    private val renewedTokens = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, String>>()

    // ----- Registre -----

    private data class RegistryRead(val accounts: List<CloudAccount>, val unreadable: Boolean)

    /**
     * Lit le registre sans confondre un échec de déchiffrement avec un registre vide. Un échec
     * passager du Keystore marque [RegistryRead.unreadable] ; les écritures automatiques
     * s'arrêtent alors au lieu d'écraser des comptes encore récupérables. Un blob définitivement
     * indéchiffrable (sauvegarde d'un autre appareil) laisse au contraire repartir l'application.
     */
    private fun readRegistry(data: androidx.datastore.preferences.core.Preferences): RegistryRead {
        val rawAccounts = data[Prefs.ACCOUNTS]
        if (!rawAccounts.isNullOrBlank()) {
            when (val revealed = TokenVault.revealResult(rawAccounts)) {
                is TokenVault.Reveal.Ok -> {
                    val stored = AccountStore.parse(revealed.value)
                    if (stored.isNotEmpty()) return RegistryRead(stored, unreadable = false)
                }
                is TokenVault.Reveal.Unreadable ->
                    return RegistryRead(emptyList(), unreadable = !revealed.permanent)
            }
        }
        val provider = data[Prefs.PROVIDER] ?: LOCAL_PROVIDER
        if (provider == LOCAL_PROVIDER) return RegistryRead(emptyList(), unreadable = false)
        val rawToken = data[Prefs.TOKEN]
        if (rawToken.isNullOrBlank()) return RegistryRead(emptyList(), unreadable = false)
        return when (val revealed = TokenVault.revealResult(rawToken)) {
            is TokenVault.Reveal.Ok -> {
                val token = revealed.value?.takeIf { it.isNotBlank() }
                    ?: return RegistryRead(emptyList(), unreadable = false)
                RegistryRead(
                    listOf(CloudAccount(accountIdOf(provider, token), provider, token)),
                    unreadable = false
                )
            }
            is TokenVault.Reveal.Unreadable ->
                RegistryRead(emptyList(), unreadable = !revealed.permanent)
        }
    }

    /**
     * Tous les comptes externes connectés. L'ancien couple [Prefs.PROVIDER] / [Prefs.TOKEN] est
     * repris tel quel au premier lancement : un utilisateur déjà connecté ne perd donc rien.
     */
    suspend fun all(): List<CloudAccount> {
        val registry = readRegistry(prefs.data.first())
        if (registry.unreadable) {
            android.util.Log.e("PressIA", "registre des comptes illisible : lecture différée")
        }
        return registry.accounts
    }

    /** Lecture réservée aux écritures : refuse d'écraser un registre momentanément illisible. */
    private suspend fun writableAccounts(): List<CloudAccount> {
        val registry = readRegistry(prefs.data.first())
        if (registry.unreadable) {
            android.util.Log.e("PressIA", "registre des comptes illisible : écriture refusée")
            throw IllegalStateException("account_registry_unreadable")
        }
        return registry.accounts
    }

    /**
     * Reprend l'ancien couple [Prefs.PROVIDER] / [Prefs.TOKEN] dans le registre, une fois pour
     * toutes : sans cette écriture, le compte d'un utilisateur déjà connecté resterait invisible
     * dans l'écran Comptes.
     */
    suspend fun migrateLegacy() = accountMutex.withLock {
        val data = prefs.data.first()
        if (!data[Prefs.ACCOUNTS].isNullOrBlank()) return@withLock
        val provider = data[Prefs.PROVIDER] ?: return@withLock
        val token = TokenVault.reveal(data[Prefs.TOKEN])?.takeIf { it.isNotBlank() } ?: return@withLock
        if (isLocalProvider(provider)) return@withLock
        prefs.set(Prefs.ACCOUNTS, TokenVault.seal(AccountStore.encode(listOf(CloudAccount(accountIdOf(provider, token), provider, token)))))
    }

    /**
     * Enregistre (ou met à jour) un compte. Une reconnexion du même utilisateur (nouveau jeton)
     * remplace le jeton sur place au lieu d'ajouter une seconde ligne.
     *
     * [refreshToken] est le jeton de renouvellement OAuth : c'est lui qui permet de renouveler un
     * jeton d'accès expiré sans refaire la connexion.
     */
    suspend fun add(
        service: String,
        token: String,
        name: String = "",
        refreshToken: String = ""
    ): CloudAccount = withContext(Dispatchers.IO) {
        val svc = service.lowercase()
        val p = providerFor(svc)
        val userId = runCatching { p.userId(token) }.getOrDefault("")
        // Comptes préexistants sans identifiant distant (versions antérieures) : une seule
        // résolution chacun, persistée - sinon chaque reconnexion recréerait un doublon.
        // Les appels réseau se font **hors** d'`accountMutex` : il ne doit pas retenir le
        // registre pendant un délai réseau.
        val resolved = writableAccounts()
            .filter { it.service == svc && it.userId.isBlank() }
            .mapNotNull { acc ->
                runCatching { p.userId(acc.token) }.getOrNull()
                    ?.takeIf { it.isNotBlank() }?.let { acc.id to it }
            }
            .toMap()
        val account = accountMutex.withLock {
            var accounts = writableAccounts().map { acc ->
                resolved[acc.id]?.let { acc.copy(userId = it) } ?: acc
            }
            accounts = AccountStore.refreshToken(accounts, service, token, name, userId, refreshToken)
            val added = accounts.first { it.token == token && it.service == svc }
            prefs.set(Prefs.ACCOUNTS, TokenVault.seal(AccountStore.encode(accounts)))
            mirrorLegacy(accounts)
            added
        }
        // Une reconnexion du même service lève l'alerte des anciens jetons : l'utilisateur a
        // déjà agi, inutile de continuer à lui demander. Hors d'`accountMutex`, sous le verrou
        // propre à la table des sessions expirées.
        clearExpiredOfService(service)
        account
    }

    /**
     * Retire un compte du registre et rend les comptes restants (la purge des données est au
     * dépôt). Le couple historique [Prefs.PROVIDER] / [Prefs.TOKEN] s'efface **avant**
     * `ACCOUNTS` quand plus rien ne reste : c'est le repli de [all], et une coupure entre les
     * deux ferait réapparaître le compte supprimé.
     */
    suspend fun remove(accountId: String): List<CloudAccount> {
        val remaining = accountMutex.withLock {
            val accounts = writableAccounts().filterNot { it.id == accountId }
            // Tout sceller avant la moindre écriture : un échec du Keystore ne doit pas laisser
            // le registre et son miroir désaccordés.
            val sealedAccounts = TokenVault.seal(AccountStore.encode(accounts))
            val first = accounts.firstOrNull()
            val legacyProvider = first?.provider ?: LOCAL_PROVIDER
            val legacyToken = TokenVault.seal(first?.token.orEmpty())
            prefs.edit { m ->
                m[Prefs.PROVIDER] = legacyProvider
                m[Prefs.TOKEN] = legacyToken
                m[Prefs.ACCOUNTS] = sealedAccounts
            }
            accounts
        }
        clearExpired(accountId)
        return remaining
    }

    /** Vérifie que le registre restant peut être scellé avant une opération destructive. */
    suspend fun verifyRemovable(accountId: String) {
        val accounts = writableAccounts().filterNot { it.id == accountId }
        TokenVault.seal(AccountStore.encode(accounts))
        accounts.firstOrNull()?.let { TokenVault.seal(it.token) }
    }

    /**
     * Recopie le premier compte du registre dans les préférences historiques [Prefs.PROVIDER] /
     * [Prefs.TOKEN] : c'est le repli de [all] quand le registre est vide (installation d'avant le
     * multi-compte).
     */
    private suspend fun mirrorLegacy(accounts: List<CloudAccount>? = null) {
        val list = accounts ?: readRegistry(prefs.data.first()).accounts
        val first = list.firstOrNull()
        val provider = first?.provider ?: LOCAL_PROVIDER
        // Sceller avant d'écrire : le provider n'est plus modifié si le Keystore échoue.
        val token = TokenVault.seal(first?.token.orEmpty())
        prefs.edit { m ->
            m[Prefs.PROVIDER] = provider
            m[Prefs.TOKEN] = token
        }
    }

    /**
     * Remplace le registre en bloc (import de sauvegarde) et son miroir historique. Passe par
     * [accountMutex] comme toute écriture du registre : un renouvellement de jeton concurrent
     * serait sinon écrasé par la liste du fichier.
     */
    suspend fun replaceAll(accounts: List<CloudAccount>) = accountMutex.withLock {
        prefs.set(Prefs.ACCOUNTS, TokenVault.seal(AccountStore.encode(accounts)))
        mirrorLegacy(accounts)
    }

    /**
     * Écrit le miroir historique seul (sauvegarde d'avant le multi-compte, qui ne porte pas de
     * registre). [all] le relira comme un compte unique au prochain lancement.
     */
    suspend fun replaceMirror(provider: String?, token: String?) = accountMutex.withLock {
        val sealedToken = token?.let { TokenVault.seal(it) }
        prefs.edit { m ->
            provider?.let { m[Prefs.PROVIDER] = it }
            sealedToken?.let { m[Prefs.TOKEN] = it }
        }
    }

    // ----- Jetons -----

    /**
     * Les identifiants d'application publiés sont-ils acceptés pour ce compte ? Un vrai appel de
     * profil, **sans réécrire le jeton** (une connexion OAuth peut le renouveler au passage ;
     * [replaceToken] réécrirait l'ancien par-dessus).
     */
    suspend fun probe(accountId: String): Boolean = withContext(Dispatchers.IO) {
        val account = all().firstOrNull { it.id == accountId } ?: return@withContext false
        runCatching { providerFor(account.provider).profile(account.token) }.getOrNull() != null
    }

    /**
     * Remplace le jeton d'un compte **en place** : le compte garde son identité (donc ses
     * dossiers et ses articles), et le nouveau jeton est vérifié auprès du service avant d'être
     * écrit — refusé s'il n'est pas accepté ou s'il appartient à un autre utilisateur.
     * Renvoie le libellé du profil vérifié, ou null si le jeton a été refusé.
     */
    suspend fun replaceToken(accountId: String, token: String): String? =
        withContext(Dispatchers.IO) {
            val account = all().firstOrNull { it.id == accountId } ?: return@withContext null
            val p = providerFor(account.service)
            val newUserId = runCatching { p.userId(token) }.getOrNull().orEmpty()
            if (newUserId.isBlank()) return@withContext null          // jeton refusé
            if (account.userId.isNotBlank() && newUserId != account.userId) return@withContext null
            // `userId` vide (l'appel profil avait échoué à la connexion) ne dispense pas de la
            // garde : un jeton qui est déjà celui d'un **autre** compte du service est refusé.
            if (all().any {
                    it.id != accountId && it.service == account.service && it.userId == newUserId
                }) return@withContext null
            accountMutex.withLock {
                // Les deux lectures se font sous le verrou : un renouvellement de jeton concurrent
                // (même mutex) serait sinon écrasé par la liste lue juste avant.
                val accounts = all().toMutableList()
                val idx = accounts.indexOfFirst { it.id == accountId }
                if (idx < 0) return@withContext null
                // Un jeton de session web n'a pas de renouvellement : conserver l'ancien ferait
                // remplacer le jeton collé par l'utilisateur à la première expiration.
                val keepRefresh = account.service != "inoreader" ||
                    inoreaderAuth(token) !is InoreaderAuth.WebCookie
                accounts[idx] = accounts[idx].copy(
                    token = token,
                    userId = newUserId,
                    refreshToken = if (keepRefresh) accounts[idx].refreshToken else ""
                )
                prefs.set(Prefs.ACCOUNTS, TokenVault.seal(AccountStore.encode(accounts)))
                mirrorLegacy(accounts)
            }
            // Le jeton vient d'être validé : l'alerte « session expirée » n'a plus lieu d'être.
            clearExpired(accountId)
            runCatching { p.profile(token) }.getOrNull()?.takeIf { it.isNotBlank() }
        }

    /**
     * Renouvelle le jeton d'accès d'un compte Inoreader expiré (le jeton d'accès vit de l'ordre
     * de l'heure). Renvoie le jeton neuf, ou null si le renouvellement est impossible.
     *
     * [renewMutex] tient **toute** la séquence (lecture, appel réseau, écriture) et le jeton neuf
     * est gardé dix minutes : sans cela, les 401 parallèles renouvelaient chacun avec le même
     * jeton de rafraîchissement, et le premier invalidait les suivants.
     */
    suspend fun renewInoreaderToken(expiredToken: String): String? = withContext(Dispatchers.IO) {
        if (expiredToken.isBlank()) return@withContext null
        renewMutex.withLock {
            // Un autre appel a pu renouveler pendant l'attente du verrou : son jeton est prêt.
            renewedTokens[expiredToken]?.let { (at, fresh) ->
                if (System.currentTimeMillis() - at < 10 * 60_000L) return@withLock fresh
                renewedTokens.remove(expiredToken)
            }
            val account = all().firstOrNull {
                it.service == "inoreader" && it.token == expiredToken && it.refreshToken.isNotBlank()
            } ?: return@withLock null
            val d = prefs.data.first()
            val appId = d[Prefs.INOREADER_APP_ID]?.takeIf { it.isNotBlank() } ?: BuildConfig.INOREADER_APP_ID
            val appKey = TokenVault.reveal(d[Prefs.INOREADER_APP_KEY])?.takeIf { it.isNotBlank() } ?: BuildConfig.INOREADER_APP_KEY
            if (appId.isBlank() || appKey.isBlank()) return@withLock null
            val tokens = OAuth.inoreaderRefresh(account.refreshToken, appId, appKey) ?: return@withLock null
            // Le compte garde son identité : seul le jeton change, ses dossiers et ses articles
            // suivent. Le miroir historique (TOKEN) est remis à jour si le compte est actif.
            var stored = false
            accountMutex.withLock {
                val accounts = all().toMutableList()
                val idx = accounts.indexOfFirst { it.id == account.id }
                if (idx >= 0) {
                    accounts[idx] = accounts[idx].copy(
                        token = tokens.access,
                        // Sans nouveau jeton de renouvellement, on garde l'ancien (RFC 6749 §6 :
                        // il reste valable) — `OAuth.inoreaderRefresh` comble déjà le vide.
                        refreshToken = tokens.refresh
                    )
                    prefs.set(Prefs.ACCOUNTS, TokenVault.seal(AccountStore.encode(accounts)))
                    mirrorLegacy(accounts)
                    stored = true
                }
            }
            if (!stored) return@withLock null
            // Les 401 parallèles qui arrivent ensuite réutilisent ce jeton au lieu de renouveler
            // une seconde fois (et d'invalider celui-ci).
            if (renewedTokens.size > 32) renewedTokens.clear()
            renewedTokens[expiredToken] = System.currentTimeMillis() to tokens.access
            android.util.Log.i("PressIA", "Inoreader : jeton d'accès renouvelé pour ${account.id}")
            tokens.access
        }
    }

    // ----- Sessions expirées -----

    suspend fun expired(): Set<String> = expiredMutex.withLock { readExpired() }

    suspend fun markExpired(id: String) {
        val key = id.trim()
        if (key.isBlank()) return
        expiredMutex.withLock {
            val cur = readExpired()
            if (key in cur) return@withLock
            prefs.set(Prefs.EXPIRED_ACCOUNTS, encodeExpired(cur + key))
        }
    }

    suspend fun clearExpired(id: String) {
        val key = id.trim()
        if (key.isBlank()) return
        expiredMutex.withLock {
            val cur = readExpired()
            if (key !in cur) return@withLock
            prefs.set(Prefs.EXPIRED_ACCOUNTS, encodeExpired(cur - key))
        }
    }

    /** Oublie les alertes d'un service (reconnecté) : seuls ses comptes sont concernés. */
    suspend fun clearExpiredOfService(service: String) {
        expiredMutex.withLock { clearExpiredOfServiceLocked(service) }
    }

    /** Variante déjà sous [expiredMutex] (voir [clearExpiredOfService]). */
    private suspend fun clearExpiredOfServiceLocked(service: String) {
        val s = service.trim().lowercase()
        if (s.isBlank()) return
        val cur = readExpired()
        val kept = cur.filterNot { providerBase(it) == s }.toSet()
        if (kept.size == cur.size) return
        prefs.set(Prefs.EXPIRED_ACCOUNTS, encodeExpired(kept))
    }

    /**
     * Lecture de la table des sessions expirées. À prendre **dans** [expiredMutex] : les comptes
     * se synchronisent en parallèle, et deux lectures-écritures qui se chevauchent se perdent.
     */
    private suspend fun readExpired(): Set<String> =
        parseExpired(prefs.data.first()[Prefs.EXPIRED_ACCOUNTS])
}
