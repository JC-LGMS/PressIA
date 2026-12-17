// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data.remote

import android.content.Context

import com.pressia.data.isAuthFailure
import com.pressia.data.local.ArticleEntity
import com.pressia.data.local.CategoryEntity
import com.pressia.data.local.SubscriptionEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit

/**
 * Identifiants d'articles par appel `markers` : 500 tient en ~38 Ko de corps et a été
 * **vérifié en direct** (500 identifiants dans un seul appel, 499 appliqués — un identifiant
 * ignoré par le serveur, ce qui arrive aussi hors lot). C'était 100 : un « tout marquer lu »
 * de 3 700 non-lus faisait 38 appels au lieu de 8.
 *
 * Un marqueur peut être accepté puis ignoré (HTTP 200, aucun effet) : ne jamais conclure du
 * code de retour que l'état a changé, et garder la réconciliation comme filet.
 */
private const val MARKER_CHUNK = 500

/**
 * Nombre d'entrées par page chez Feedly : **250 est le maximum documenté**, pour
 * `streams/contents` comme pour `streams/ids`. Au-delà, le serveur rogne en silence — le code
 * croyait paginer par 500 ou 1 000 et paginera de fait par 250.
 */
private const val FEEDLY_PAGE_MAX = 250

/**
 * Plafond de pages pour le tableau « Read later » : un serveur qui renvoie une continuation
 * cyclique, ou un tableau démesuré, ne doit pas bloquer la synchronisation indéfiniment
 * (200 pages ≈ 40 000 entrées, bien au-delà d'un usage réel).
 */
private const val LATER_MAX_PAGES = 200

/** Première `<img>` d'un HTML d'entrée : motif compilé une fois (il l'était par article). */
private val ENTRY_IMG_SRC = Regex("<img[^>]+src=[\"']([^\"']+)")

/**
 * Plancher de `newerThan` chez Feedly : la doc interdit une borne plus vieille que 31 jours
 * (« cannot be older than 31 days ago »). La fenêtre d'historique peut être réglée au-delà
 * d'un mois ; le filtre fin reste côté client (`withinHistory`), la tête n'a pas besoin
 * d'être bornée plus loin.
 */
const val FEEDLY_MAX_AGE_MS = 31L * 24 * 3600 * 1000

/**
 * `newerThan` borné à ce que Feedly accepte : jamais plus vieux que 31 jours. Une valeur
 * nulle ou négative reste nulle (pas de filtre). Pure, testée.
 */
fun feedlyNewerThan(newerThanMs: Long?, now: Long): Long? =
    newerThanMs?.takeIf { it > 0L }?.coerceAtLeast(now - FEEDLY_MAX_AGE_MS)

/**
 * Identifiants par `edit-tag` Inoreader : `i` est répétable, tout un lot de la file (une page
 * de 100) part en un appel — ~1,2 Ko de corps.
 */
private const val TAG_BATCH = 100

/** Non-lus par page de `stream/items/ids` : la pagination suit `continuation` sans plafond. */
private const val MARK_ALL_PAGE = 200

/**
 * Plafond d'identifiants énumérés pour un « tout marquer lu ».
 *
 * L'énumération garde en mémoire **tous** les identifiants trouvés (ils partent en paquets de
 * [MARKER_CHUNK]) : sans plafond, un compte très chargé accumulait des dizaines de milliers
 * d'identifiants et autant d'appels `POST /v3/markers`. Au-delà, les non-lus les plus anciens
 * restent non lus côté serveur — la réconciliation suivante les rouvre localement, donc le
 * marquage massif n'est jamais « faux », seulement partiel.
 */
private const val MARK_ALL_MAX_IDS = 100_000

/**
 * Charge utile d'un « tout marquer lu » Feedly : des marqueurs **par identifiant d'article**,
 * groupés par paquets de [MARKER_CHUNK]. Feedly accepte `type":"feeds"` — et `"categories"` —
 * puis les ignore : seul `type":"entries"` marque réellement les articles (voir
 * `FeedlyProvider.markAllRead`).
 */
fun feedlyMarkAllMarkers(unreadIds: Collection<String>): List<FeedlyMarkers> =
    unreadIds.chunked(MARKER_CHUNK).map { FeedlyMarkers("markAsRead", "entries", entryIds = it) }

/** Flux global d'un compte Feedly (vue « Tous les articles ») : null si l'identifiant est inconnu. */
fun feedlyGlobalStream(userId: String): String? =
    userId.takeIf { it.isNotBlank() }?.let { "user/$it/category/global.all" }

/**
 * Identifiant de flux prêt pour le **chemin** d'une URL (`stream/contents/…`) : `?` et `#` y
 * terminent le chemin et doivent être échappés. Les barres et les deux-points restent bruts
 * (Inoreader accepte cette forme, vérifié en direct). Pure, testée.
 */
internal fun escapedStreamPath(stream: String): String =
    stream.replace("?", "%3F").replace("#", "%23")

/**
 * Provider Feedly Cloud (OAuth2, endpoints gratuits v3).
 *
 * Choix structurant : **le tableau « Read later » du compte n'est jamais importé comme étoile
 * PressIA**. Feedly ne connaît qu'un seul état « enregistré » (`global.saved`), qui est son
 * tableau à lire plus tard ; le confondre avec les favoris de l'application faisait apparaître
 * les favoris de PressIA dans le filtre « Read later », et inversement. En revanche l'étoile
 * posée sur un article Feedly part vers ce tableau (`markSaved`) au lieu d'un favori local.
 */
/** Catégories d'un flux Feedly après un déplacement : la cible ajoutée, l'ancienne retirée, les autres gardées. */
internal fun movedFeedlyCategoryIds(current: List<String>, from: String?, to: String?): List<String> =
    (current.filter { it != from } + listOfNotNull(to)).distinct()

class FeedlyProvider(private val api: FeedlyService = FeedlyService.create()) : FeedProvider {
    override val id = "feedly"
    private fun auth(t: String?) = "OAuth ${t.orEmpty()}"

    /**
     * Feedly n'accepte l'alias `user/-/...` que sur certains endpoints : le flux global renvoie
     * 404. On récupère donc l'identifiant réel du compte via le profil et on le met en cache
     * **par jeton** : un cache unique pour le provider servirait l'identifiant d'un autre compte
     * dès que plusieurs sont connectés (le flux global de l'un chez l'autre).
     */
    private val userIds = java.util.concurrent.ConcurrentHashMap<String, String>()

    private suspend fun cachedUserId(token: String?): String {
        val key = token.orEmpty()
        if (key.isBlank()) return ""
        userIds[key]?.let { return it }
        val id = runCatching { api.profile(auth(token)).id?.takeIf { it.isNotBlank() } }.getOrNull()
        if (id != null) {
            // La clé est le **jeton**, qui change à chaque renouvellement (~1×/h chez
            // l'agrégateur) : sans borne, la map garderait une entrée morte par session pour la
            // vie du processus. Même remède que `renewedTokens` (PressRepository) : on vide
            // au-delà d'un seuil large, un appel profil étant négligeable.
            if (userIds.size > 32) userIds.clear()
            userIds[key] = id
        }
        return id.orEmpty()
    }

    /** Identifiant distant stable, sans le cache partagé (voir `cachedUserId`) : à la connexion,
     * le cache peut encore porter l'utilisateur précédent — un doublon manqué à cause d'un
     * cache serait exactement le bug visé. Un appel profil par connexion, négligeable. */
    override suspend fun userId(token: String?): String =
        runCatching { api.profile(auth(token)).id?.takeIf { it.isNotBlank() } }.getOrNull().orEmpty()

    override suspend fun categories(token: String?) =
        api.categories(auth(token)).map { CategoryEntity(id = it.id, label = it.label, provider = id) }

    override suspend fun subscriptions(token: String?) =
        api.subscriptions(auth(token)).map {
            SubscriptionEntity(id = it.id, title = it.title ?: it.id,
                siteUrl = it.website.orEmpty(), categoryId = it.categories.firstOrNull()?.id,
                iconUrl = it.iconUrl, provider = id, url = it.id)
        }

    /**
     * `POST /v3/subscriptions` sur un flux déjà abonné réécrit son abonnement : la liste des
     * dossiers envoyée **remplace** celle du serveur (vide = sans dossier). Le titre est
     * renvoyé tel quel, sinon Feedly le réinitialise au titre du flux.
     */
    override suspend fun moveSubscription(token: String?, feedId: String, title: String?, fromCategoryId: String?, to: CategoryEntity?) {
        // Feedly accepte plusieurs collections et `POST /v3/subscriptions` **remplace** la liste :
        // n'envoyer que la cible effaçait les autres collections du même flux. On relit
        // l'abonnement courant (action rare, un GET) pour les conserver.
        val current = api.subscriptions(auth(token)).firstOrNull { it.id == feedId }?.categories
            ?: throw IllegalStateException(com.pressia.AppLanguage.stringOr(com.pressia.R.string.feedly_subscription_not_found, "feedly : abonnement introuvable"))
        val keepIds = movedFeedlyCategoryIds(current.map { it.id }, fromCategoryId, to?.id)
        val cats = keepIds.map { id ->
            current.firstOrNull { it.id == id } ?: FeedlyCategory(id, to?.label ?: id)
        }
        api.updateSubscription(auth(token), FeedlySubscriptionUpdate(id = feedId, title = title, categories = cats))
    }

    /** `POST /v3/categories/<id>` avec le nouveau libellé : un appel, l'identifiant ne bouge pas. */
    override suspend fun renameCategory(token: String?, feeds: List<String>, from: CategoryEntity, to: String) {
        api.updateCategory(auth(token), from.id, FeedlyCategory(id = from.id, label = to))
    }

    /** `DELETE /v3/categories/<id>` : Feedly détache lui-même les flux restés dedans. */
    override suspend fun deleteCategory(token: String?, category: CategoryEntity, feeds: List<String>) {
        api.deleteCategory(auth(token), category.id)
    }

    /**
     * L'ordre des dossiers n'est pas dans `/v3/categories` (pas de rang) : Feedly le tient dans la
     * préférence `categoriesOrderingId`, un tableau JSON d'identifiants que son application web lit
     * pour ordonner ses collections. `POST /v3/preferences` attend une **table** `{clé: valeur}` :
     * la forme `{"name":…,"value":…}` répond 200 sans rien écrire (vérifié en direct). Guillemets et
     * barres inverses sont échappés, la valeur étant du JSON dans du JSON.
     */
    override suspend fun reorderCategories(token: String?, orderedIds: List<String>) {
        if (orderedIds.isEmpty()) return
        val value = orderedIds.joinToString(",", "[", "]") {
            "\"" + it.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
        }
        api.preferences(auth(token), mapOf("categoriesOrderingId" to value)).close()
    }

    /**
     * S'abonner et modifier passent par le même appel ; sans titre, Feedly reprend celui du flux
     * annoncé par son URL. L'identifiant d'un flux est `feed/<url>` (même convention que les
     * abonnements déjà reçus du serveur).
     */
    override suspend fun addSubscription(token: String?, url: String): String {
        val id = "feed/$url"
        api.updateSubscription(auth(token), FeedlySubscriptionUpdate(id = id))
        return id
    }

    override suspend fun removeSubscription(token: String?, feedId: String) {
        api.deleteSubscription(auth(token), feedId)
    }

    override suspend fun stream(token: String?, feedId: String?, categoryId: String?, max: Int, continuation: String?, newerThanMs: Long?): StreamPage {
        val streamId = feedId ?: categoryId ?: feedlyGlobalStream(cachedUserId(token))
            // Profil injoignable : rendre une page vide la ferait passer pour une synchro réussie
            // (aucun échec enregistré, LAST_SYNC_AT avance, aucun nouvel article).
            ?: throw IllegalStateException("feedly : profil injoignable")
        // `newerThan` plus vieux que 31 jours est refusé par Feedly : la fenêtre d'historique
        // peut aller au-delà, mais la tête n'a pas à demander plus loin (le rattrapage filtre
        // côté client). Une date nulle reste nulle (pas de filtre).
        val newerThan = feedlyNewerThan(newerThanMs, System.currentTimeMillis())
        val s = api.stream(auth(token), streamId, count = max.coerceIn(1, FEEDLY_PAGE_MAX), cont = continuation, newerThan = newerThan)
        return StreamPage(articles = s.items.map { it.toEntity() }, continuation = s.continuation)
    }

    override suspend fun markRead(token: String?, articleIds: List<String>) {
        if (articleIds.isNotEmpty()) api.markers(auth(token), FeedlyMarkers("markAsRead", "entries", entryIds = articleIds))
    }
    override suspend fun markUnread(token: String?, articleIds: List<String>) {
        if (articleIds.isNotEmpty()) api.markers(auth(token), FeedlyMarkers("keepUnread", "entries", entryIds = articleIds))
    }
    /**
     * Marquage de masse d'un flux : Feedly n'honore **pas** ses propres marqueurs de masse.
     * `{"action":"markAsRead","type":"feeds","feedIds":[…]}` — avec ou sans `asOf` — comme
     * `type":"categories"` répondent HTTP 200 avec un corps vide **sans rien marquer**
     * (vérifié en direct sur un flux à 3 non-lus : `markers/counts` inchangé après l'appel).
     * Seul `type":"entries"` est réellement appliqué : on énumère donc les non-lus du flux
     * côté serveur et on les marque par paquets, comme un marquage à l'unité.
     *
     * Bénéfice au passage : les articles que le serveur croit encore non lus alors que
     * l'application les a marqués lus (marquage de masse d'une version précédente, tombé dans
     * le vide) sont rattrapés. Sans cette énumération, la synchro suivante les rouvrirait
     * localement, le serveur faisant foi.
     */
    override suspend fun markAllRead(token: String?, feedIds: List<String>) {
        feedIds.distinct().forEach { markStreamRead(token, it) }
    }
    /**
     * Feedly n'a pas de type « global » : tout le compte, c'est sa catégorie `global.all`,
     * marquée à l'unité comme un flux (voir [markAllRead]).
     */
    override val bulkMarkAllRead = true
    override suspend fun markAllReadGlobal(token: String?) {
        val streamId = feedlyGlobalStream(cachedUserId(token))
            ?: throw IllegalStateException("feedly : profil injoignable")
        markStreamRead(token, streamId)
    }

    /**
     * Marque lus les non-lus que le serveur connaît sur ce flux, par paquets d'identifiants
     * (`type":"entries"`, seule forme appliquée par Feedly). Rien à énumérer = rien à faire :
     * le marquage local, lui, est déjà à jour. L'énumération va **jusqu'à épuisement** (pas de
     * plafond) : un flux — ou le compte entier — à plus de 5000 non-lus laissait sinon les plus
     * anciens non lus côté serveur, rouverts par la réconciliation suivante.
     */
    private suspend fun markStreamRead(token: String?, streamId: String) {
        val ids = unreadIdsOfStream(token, streamId, MARK_ALL_MAX_IDS)
        if (ids.isEmpty()) return
        val payloads = feedlyMarkAllMarkers(ids)
        // L'identifiant du flux (une URL) ne part pas dans le journal : une adresse privée y
        // laisserait son jeton, lisible par toute application qui lit logcat.
        android.util.Log.d("PressIA", "feedly tout lu : ${ids.size} non-lus (${payloads.size} appels)")
        payloads.forEach { api.markers(auth(token), it) }
    }
    /**
     * Étoile d'un article Feedly = son « Read later » (`global.saved`, « starring » côté Google
     * Reader) : `markAsSaved` / `markAsUnsaved`, sans identifiant de compte à résoudre.
     */
    override suspend fun markSaved(token: String?, articleIds: List<String>) {
        if (articleIds.isEmpty()) return
        android.util.Log.d("PressIA", "feedly save (${articleIds.size})")
        api.markers(auth(token), FeedlyMarkers("markAsSaved", "entries", entryIds = articleIds))
    }
    override suspend fun markUnsaved(token: String?, articleIds: List<String>) {
        if (articleIds.isEmpty()) return
        android.util.Log.d("PressIA", "feedly unsave (${articleIds.size})")
        api.markers(auth(token), FeedlyMarkers("markAsUnsaved", "entries", entryIds = articleIds))
    }
    /** Tableau « Read later » du compte : le périmètre additionnel demandé pour les favoris. */
    override suspend fun readLater(token: String?, max: Int): List<ArticleEntity> {
        val scope = cachedUserId(token)
        if (scope.isBlank()) return emptyList()
        // Paginé jusqu'à épuisement : un grand tableau ne doit pas être tronqué à la page.
        val out = ArrayList<ArticleEntity>()
        var cont: String? = null
        val seen = HashSet<String>()
        var pages = 0
        while (pages++ < LATER_MAX_PAGES) {
            val s = api.stream(auth(token), "user/$scope/tag/global.saved", count = max.coerceIn(1, FEEDLY_PAGE_MAX), cont = cont)
            if (s.items.isEmpty()) break
            out += s.items.map { it.toEntity().copy(laterSaved = true) }
            val next = s.continuation
            if (next.isNullOrBlank() || !seen.add(next)) break
            cont = next
        }
        return out
    }
    /**
     * IDs seuls du tableau (même endpoint léger que les non-lus) : une page au même plafond
     * que les contenus (250, les plus récents d'abord des deux côtés) — au-delà
     * (continuation), `complete` est faux et on redescend tout, sans sauter.
     */
    override suspend fun readLaterIds(token: String?, max: Int): IdSet? {
        val scope = cachedUserId(token)
        if (scope.isBlank()) return null
        return runCatching {
            val ids = HashSet<String>()
            var cont: String? = null
            val seen = HashSet<String>()
            var pages = 0
            var complete = false
            while (pages++ < LATER_MAX_PAGES) {
                val page = api.streamIds(auth(token), "user/$scope/tag/global.saved", count = max.coerceIn(1, FEEDLY_PAGE_MAX), cont = cont)
                if (page.ids.isEmpty()) { complete = true; break }
                ids += page.ids
                val next = page.continuation
                if (next.isNullOrBlank()) { complete = true; break }
                if (!seen.add(next)) break
                cont = next
            }
            // Plafond de pages ou continuation cyclique : la liste est partielle, `complete`
            // reste faux et l'appelant redescend tout (voir le contrat de `readLaterIds`).
            IdSet(ids, complete)
        }.onFailure { if (it is CancellationException) throw it }.getOrNull()
    }
    /**
     * Non-lus du compte sur 30 jours (flux global, `unreadOnly`, du plus récent au plus ancien) :
     * sert à propager les lus / non lus d'ailleurs, y compris hors de la fenêtre récente
     * redescendue par la synchronisation. Voie légère d'abord (IDs seuls via `streams/ids`,
     * ~20x moins de données), repli sur le contenu si l'endpoint est refusé.
     */
    override suspend fun unreadIds(token: String?, maxIds: Int): UnreadSet? {
        // Profil inaccessible (401 transitoire…) : on ne sait RIEN des non-lus distants.
        // `complete = false` impérativement : avec `true` et un ensemble vide, la
        // réconciliation passerait tous les non-lus locaux en lus — perte visible des états
        // de lecture sur une simple erreur réseau. `false` ne fait que rouvrir, sans danger.
        val streamId = feedlyGlobalStream(cachedUserId(token)) ?: return UnreadSet(emptySet(), false)
        return unreadSetOfStream(token, streamId, maxIds)
    }

    /**
     * Événements de lecture depuis [sinceMs] (`GET /v3/markers/reads`) : le delta que Feedly
     * expose pour synchroniser l'état lu/non-lu. Un appel remplace l'énumération des non-lus
     * (14 pages pour un compte à 3 500 non-lus).
     *
     * Un échec rend `null` : l'appelant refait une réconciliation complète, comportement
     * d'avant — jamais de passage en lu massif sur une réponse douteuse. L'annulation, elle,
     * remonte (une synchro annulée ne doit pas continuer en tâche de fond).
     */
    override suspend fun readMarks(token: String?, sinceMs: Long): ReadMarks? =
        runCatching { api.readMarks(auth(token), sinceMs) }
            .onFailure { if (it is CancellationException) throw it }
            .map { m ->
                ReadMarks(
                    read = m.entries.toHashSet(),
                    keptUnread = m.unread.toHashSet(),
                    feeds = m.feeds
                        .filter { it.id.isNotBlank() && it.asOf > 0L }
                        .associate { it.id to it.asOf },
                    watermark = m.updated
                )
            }
            .getOrNull()

    override val hasReadMarks: Boolean get() = true

    /**
     * Non-lus d'un flux quelconque (global du compte, flux précis…), avec l'exhaustivité de
     * l'énumération : voie légère `streams/ids` d'abord, repli `streams/contents` si elle est
     * refusée.
     */
    private suspend fun unreadSetOfStream(token: String?, streamId: String, maxIds: Int): UnreadSet =
        runCatching { unreadIdsViaIds(token, streamId, maxIds) }
            .onSuccess { android.util.Log.d("PressIA", "feedly unreadIds via ids (${it.ids.size})") }
            .onFailure {
                // Ne jamais avaler l'annulation : le repli relancerait une pagination entière.
                if (it is CancellationException) throw it
                android.util.Log.d("PressIA", "feedly streams/ids refusé, repli contents")
            }
            .getOrNull() ?: unreadIdsViaContents(token, streamId, maxIds)

    /** IDs seuls, pour le marquage de masse (voir [markStreamRead] : énumération jusqu'à
     *  épuisement, `Int.MAX_VALUE`). */
    private suspend fun unreadIdsOfStream(token: String?, streamId: String, maxIds: Int): Set<String> =
        unreadSetOfStream(token, streamId, maxIds).ids

    /** Énumération par IDs seuls : pas de dates, donc jusqu'à épuisement ou plafond. */
    private suspend fun unreadIdsViaIds(token: String?, streamId: String, maxIds: Int): UnreadSet {
        val ids = HashSet<String>()
        var cont: String? = null
        var complete = false
        var stagnant = 0
        var pages = 0
        // Borne basse = fenêtre d'auto-lecture du service (31 j), **pas** 30 : un non-lu local
        // de 30 à 31 jours reste « fermable » (voir `closableUnread`) et doit donc figurer dans
        // l'ensemble distant, sinon il serait passé en lu à tort. Un serveur qui ignore le
        // paramètre garde l'ancien comportement.
        val newerThan = System.currentTimeMillis() - FEEDLY_AUTO_READ_AGE_MS
        // Plafond de pages : une énumération sans fin garderait tous les identifiants en
        // mémoire et enverrait autant de paquets de marqueurs. Au-delà, l'énumération est
        // partielle (`complete` reste faux) et l'on ne ferme pas d'articles dessus.
        while (ids.size < maxIds && pages++ < LATER_MAX_PAGES) {
            val before = ids.size
            val page = api.streamIds(
                auth(token), streamId, count = FEEDLY_PAGE_MAX,
                unreadOnly = true, cont = cont, newerThan = newerThan
            )
            if (page.ids.isEmpty()) { complete = true; break }
            ids += page.ids
            // Pages qui n'apportent rien de neuf : on sort au lieu de boucler.
            stagnant = if (ids.size == before) stagnant + 1 else 0
            val next = page.continuation
            if (next.isNullOrBlank()) { complete = true; break }
            // Continuation cyclique ou stagnation : l'énumération n'est pas complète, il ne
            // faut pas s'en servir pour fermer des articles.
            if (next == cont || stagnant >= 2) { complete = false; break }
            cont = next
        }
        return UnreadSet(ids, complete)
    }

    /**
     * Repli : on ne retient que les articles que le serveur dit non-lus, au cas où le filtre
     * serait ignoré ; on s'arrête dès qu'une page est entièrement plus vieille que la fenêtre
     * d'auto-lecture (31 j, même raison que ci-dessus).
     */
    private suspend fun unreadIdsViaContents(token: String?, streamId: String, maxIds: Int): UnreadSet {
        val cutoff = System.currentTimeMillis() - FEEDLY_AUTO_READ_AGE_MS
        val ids = HashSet<String>()
        val seen = HashSet<String>()
        var cont: String? = null
        var complete = false
        var stagnant = 0
        var pages = 0
        while (ids.size < maxIds && pages++ < LATER_MAX_PAGES) {
            val before = ids.size
            val s = api.stream(auth(token), streamId, count = FEEDLY_PAGE_MAX, unreadOnly = true, cont = cont)
            if (s.items.isEmpty()) { complete = true; break }
            s.items.filter { it.unread && publishedMs(it.published) >= cutoff }.forEach { ids += it.id }
            val oldest = s.items.minOf { publishedMs(it.published) }
            val next = s.continuation
            // Page entièrement hors fenêtre (dates renseignées) : les suivantes sont plus
            // vieilles, la fenêtre est couverte.
            if (oldest in 1 until cutoff) { complete = true; break }
            if (next.isNullOrBlank()) { complete = true; break }
            // Pages qui n'apportent rien de neuf : on sort au lieu de boucler.
            stagnant = if (ids.size == before) stagnant + 1 else 0
            // Continuation déjà vue (serveur cyclique) ou stagnation : on s'arrête, mais
            // l'énumération n'est pas complète — s'en servir pour fermer des articles serait
            // hasardeux. Le plafond de pages borne aussi une archive démesurée.
            if (!seen.add(next) || stagnant >= 2) { complete = false; break }
            cont = next
        }
        return UnreadSet(ids, complete)
    }

    /** Total des non-lus en un appel (`markers/counts`), pour le détecteur de changement. */
    override suspend fun unreadTotal(token: String?): Int? = runCatching {
        // La réponse porte **les flux, les dossiers et `global.all`** : additionner le tout
        // comptait plusieurs fois les mêmes non-lus (et ne pouvait donc jamais correspondre au
        // total retenu par la réconciliation). `global.all` est le total ; à défaut, les flux
        // seuls. Les compteurs d'un flux sont plafonnés à 1 000, le total ne l'est pas.
        val counts = api.unreadCounts(auth(token)).unreadcounts
        counts.firstOrNull { it.id.endsWith("/category/global.all") }?.count
            ?: counts.filter { it.id.startsWith("feed/") }.sumOf { it.count }
    }.getOrNull()
    /** Non-lus par flux (`markers/counts` donne aussi le détail : catégories et flux). */
    override suspend fun unreadCountsByFeed(token: String?): Map<String, Int>? = runCatching {
        api.unreadCounts(auth(token)).unreadcounts.associate { it.id to it.count }
    }.getOrNull()
    override suspend fun profile(token: String?): String? {
        val p = api.profile(auth(token))
        return listOfNotNull(p.userName?.takeIf { it.isNotBlank() }, p.email?.takeIf { it.isNotBlank() })
            .joinToString(" · ").takeIf { it.isNotBlank() }
    }

    private fun FeedlyEntry.toEntity(): ArticleEntity {
        val link = alternate.firstOrNull()?.href ?: origin?.htmlUrl.orEmpty()
        val html = content?.content ?: summary?.content
        val img = visual?.url ?: ENTRY_IMG_SRC.find(html.orEmpty())?.groupValues?.getOrNull(1)
        // Titre vide quand l'entrée n'en a pas : « sans titre » est une chaîne d'interface,
        // résolue à l'affichage — écrite en base, elle resterait dans la langue de la synchro.
        val t = cleanTitle(title)
        return ArticleEntity(id = id, feedId = origin?.streamId.orEmpty(), title = t,
            author = author, url = link, summary = summary?.content, content = html, imageUrl = img,
            published = published, unread = unread, starred = false,
            titleHash = dedupHash(t, link),
            // Source portée par l'entrée : elle survit à la suppression du flux et couvre les
            // articles du tableau « Read later » dont le flux n'est pas abonné.
            feedTitle = origin?.title.orEmpty())
    }
}

/**
 * Provider Inoreader (OAuth2 + API Google-Reader-like).
 *
 * Comme Feedly, son étiquette `starred` **est** le tableau « Read later » du compte (le site
 * l'appelle ainsi) : l'étoile PressIA d'un article Inoreader la pose ou la retire
 * (`markSaved` / `markUnsaved`), et le tableau redescend à la synchronisation. Les favoris des
 * autres flux restent un état local de l'application.
 */
open class InoreaderProvider(private val api: InoreaderService = InoreaderService.create()) : FeedProvider {
    open override val id = "inoreader"

    /**
     * Service d'API du compte.
     *
     * Inoreader a un serveur unique, donc un service unique. FreshRSS ([FreshRssProvider])
     * hérite de tout ce fournisseur et remplace seulement cette fabrique : le sien dépend de
     * l'adresse du serveur, que porte le jeton du compte.
     */
    protected open fun apiFor(token: String?): InoreaderService = api

    /**
     * Identifiant de flux tel qu'il part dans le **chemin** de `stream/contents/…`.
     *
     * L'API Google Reader attend cet identifiant encodé (`feed%2Fhttp%3A%2F%2F…`), mais le
     * chemin Retrofit est déclaré `encoded = true` : la valeur brute part telle quelle, et
     * Inoreader l'accepte (vérifié en direct). FreshRSS, lui, découpe le chemin sur les barres :
     * son fournisseur encode donc lui-même (voir [FreshRssProvider.streamPath]).
     *
     * `?` et `#` sont échappés : ce sont les deux caractères qui **terminent le chemin** dans une
     * URL, même avec `encoded = true`. Un flux dont l'adresse en porte (`feed/https://news.
     * google.com/rss?hl=fr`, WordPress `?feed=…`) était tronqué à la requête et ne remontait
     * jamais ses articles. Les autres appels passent l'identifiant en champ de formulaire, où il
     * est encodé normalement : eux ne voient pas `streamPath`.
     */
    protected open fun streamPath(stream: String): String = escapedStreamPath(stream)

    /**
     * En-têtes d'authentification d'un compte Inoreader.
     *
     * Un compte connecté par OAuth porte un jeton d'accès → `Authorization: GoogleLogin
     * auth=…`. Un compte connecté par la page Inoreader (WebView) porte l'en-tête `Cookie`
     * de la session web → `Cookie: al=…` (+ `ssid`…), **sans** `Authorization` : c'est
     * exactement ce que fait l'extension officielle du navigateur, et l'API l'accepte tel
     * quel sur tous les endpoints `reader/api/0/`.
     */
    protected open fun headers(token: String?): Map<String, String> = when (val a = inoreaderAuth(token)) {
        is InoreaderAuth.OAuth -> mapOf("Authorization" to inoreaderAuthHeader(a.token))
        is InoreaderAuth.WebCookie -> mapOf("Cookie" to a.cookie)
        null -> emptyMap()
    }

    /**
     * Renouvellement du jeton d'accès expiré.
     *
     * Appelé quand le serveur refuse le jeton (401) : renvoie un jeton neuf, ou null si le
     * renouvellement est impossible (pas de jeton de renouvellement enregistré, ou
     * renouvellement refusé). Câblé par le dépôt — c'est lui qui sait où lire et réécrire le
     * jeton de renouvellement, dans le registre des comptes.
     */
    @Volatile
    var renewToken: (suspend (String) -> String?)? = null

    /**
     * Appel API avec renouvellement si le jeton est refusé.
     *
     * Le jeton d'accès OAuth expire vite (de l'ordre de l'heure chez Inoreader) : sans
     * ce repli, chaque lecture de compte se heurterait à un 401 et le compte serait
     * déclaré « session expirée » alors qu'un simple renouvellement le ranime. Un seul
     * essai de renouvellement : au-delà, c'est que le compte est vraiment mort.
     */
    private suspend fun <T> call(token: String?, block: suspend (Map<String, String>) -> T): T {
        val h = headers(token)
        return try {
            block(h)
        } catch (e: CancellationException) {
            throw e   // une annulation ne doit jamais passer pour un jeton à renouveler
        } catch (e: Exception) {
            if (!isAuthFailure(e)) throw e
            // Seul un compte OAuth sait se renouveler (il a un refresh_token) : une
            // session web n'en a pas, `renewInoreaderToken` rend null et le 401 remonte.
            val fresh = renewToken?.invoke(token.orEmpty()) ?: throw e
            block(headers(fresh))
        }
    }

    override suspend fun categories(token: String?): List<CategoryEntity> {
        val tags = call(token) { h -> apiFor(token).tags(h) }
        return tags.tags.filter { it.id.contains("label/") || it.id.contains("folder/") }
            .map { CategoryEntity(id = it.id, label = it.label ?: it.id.substringAfterLast("/"), provider = id) }
    }
    override suspend fun subscriptions(token: String?): List<SubscriptionEntity> {
        val l = call(token) { h -> apiFor(token).subs(h) }
        return l.subscriptions.map {
            SubscriptionEntity(id = it.id, title = it.title, url = it.url.orEmpty(), siteUrl = it.htmlUrl.orEmpty(),
                categoryId = it.categories.firstOrNull()?.id, iconUrl = it.iconUrl, provider = id)
        }
    }
    /**
     * `subscription/edit` avec `ac=edit` : `a` ajoute le dossier, `r` retire l'ancien. Les
     * paramètres sont ceux de l'API Google Reader — `ac` est l'**action**, pas le dossier
     * (inversés, le serveur répond « OK » en créant un dossier nommé « edit »). FreshRSS
     * hérite de ce chemin (même API).
     */
    override suspend fun moveSubscription(token: String?, feedId: String, title: String?, fromCategoryId: String?, to: CategoryEntity?) {
        val add = to?.id
        val remove = fromCategoryId?.takeIf { it != add }
        if (add == null && remove == null) return
        call(token) { h ->
            apiFor(token).editSubscription(h, feedId, csrf(token, h), add = add, remove = remove)
        }
    }
    /**
     * L'API Google Reader n'a pas de renommage d'étiquette : chaque flux du dossier est ajouté à
     * l'étiquette au nouveau nom puis retiré de l'ancienne, que le service supprime une fois
     * vide (même chemin que le déplacement). FreshRSS hérite de ce comportement.
     */
    override suspend fun renameCategory(token: String?, feeds: List<String>, from: CategoryEntity, to: String) {
        val newId = renamedFolderId(id, from.id, from.label, to)
        if (newId == from.id) return
        val targets = feedsIn(token, from.id, feeds)
        if (targets.isEmpty()) return
        call(token) { h ->
            val t = csrf(token, h)
            targets.forEach { apiFor(token).editSubscription(h, it, t, add = newId, remove = from.id) }
        }
    }
    /**
     * Retire l'étiquette de chaque flux : l'API Google Reader n'a pas de suppression d'étiquette,
     * et le service efface celle qui reste vide (vérifié en direct chez Inoreader).
     */
    override suspend fun deleteCategory(token: String?, category: CategoryEntity, feeds: List<String>) {
        val targets = feedsIn(token, category.id, feeds)
        if (targets.isEmpty()) return
        call(token) { h ->
            val t = csrf(token, h)
            targets.forEach { apiFor(token).editSubscription(h, it, t, remove = category.id) }
        }
    }
    /**
     * Flux que le compte range dans [categoryId]. La liste **vient du serveur** : un flux peut y
     * porter plusieurs dossiers alors que la base locale n'en garde qu'un (`categories.firstOrNull`),
     * et retirer l'étiquette du seul dossier connu laissait l'ancienne en place côté service
     * (constaté : un dossier supprimé dans l'application revenait à la synchronisation suivante).
     */
    private suspend fun feedsIn(token: String?, categoryId: String, local: List<String>): List<String> =
        (local + call(token) { h -> apiFor(token).subs(h) }
            .subscriptions.filter { s -> s.categories.any { it.id == categoryId } }
            .map { it.id }).distinct()

    /**
     * `subscription/quickadd` : le serveur résout l'adresse et rend le flux, ou `numResults = 0`
     * quand ce n'en est pas un (refus explicite plutôt qu'un flux fantôme en base). Le dossier,
     * lui, est posé ensuite par `moveSubscription`. FreshRSS hérite du même chemin.
     */
    override suspend fun addSubscription(token: String?, url: String): String {
        val stream = "feed/$url"
        var created = stream
        call(token) { h ->
            val t = csrf(token, h)
            val added = apiFor(token).quickAdd(h, stream, t)
            if (added.numResults <= 0) throw IllegalStateException(added.error ?: com.pressia.AppLanguage.stringOr(com.pressia.R.string.feed_not_found, "flux introuvable"))
            // Le serveur rend le flux **résolu** (redirection, barre finale, http→https) : c'est
            // lui qui fait foi, sinon la ligne locale désigne un flux que le compte ne connaît
            // pas - zéro article reçu, dossier refusé, puis ligne supprimée à la passe suivante.
            created = added.streamId?.takeIf { it.isNotBlank() } ?: stream
        }
        return created
    }

    /** `subscription/edit` avec `ac=unsubscribe` : un appel, jeton CSRF de la session. */
    override suspend fun removeSubscription(token: String?, feedId: String) {
        call(token) { h ->
            apiFor(token).editSubscription(h, feedId, csrf(token, h), action = "unsubscribe")
        }
    }
    override suspend fun stream(token: String?, feedId: String?, categoryId: String?, max: Int, continuation: String?, newerThanMs: Long?): StreamPage {
        val stream = feedId ?: categoryId ?: "user/-/state/com.google/reading-list"
        // `newerThanMs` ignoré : l'équivalent Reader API (`nt`) n'est pas vérifié en live
        // (unité/sémantique incertaines) — le filtre par date reste client, comme avant.
        val s = call(token) { h -> apiFor(token).stream(h, streamPath(stream), n = max.coerceIn(1, 200), cont = continuation) }
        return StreamPage(s.items.map { it.toEntity() }, s.continuation)
    }
    /**
     * Jeton CSRF de la session, cherché avec le même en-tête que l'appel qu'il protège.
     * Un échec **remonte** : partir sans jeton ferait refuser l'écriture (401) et, pour une
     * session OAuth, la ferait déclarer expirée alors qu'elle est valide.
     */
    private suspend fun csrf(token: String?, h: Map<String, String>): String =
        apiFor(token).token(h).string().trim()

    private suspend fun tag(token: String?, ids: List<String>, add: String?, remove: String?) {
        if (ids.isEmpty()) return
        call(token) { h ->
            // Il vaut pour la session : le redemander à chaque article doublait les requêtes
            // (un GET token + un POST edit-tag par article).
            val t = csrf(token, h)
            // `i` est répétable : tout un lot de la file part en un seul appel.
            ids.distinct().chunked(TAG_BATCH).forEach { apiFor(token).editTag(h, it, add, remove, t) }
        }
    }
    override suspend fun markRead(t: String?, ids: List<String>) = tag(t, ids, READ_STATE, null)
    override suspend fun markUnread(t: String?, ids: List<String>) = tag(t, ids, null, READ_STATE)
    /**
     * Marquage de masse **réversible** : Inoreader a bien un bouton « Marquer tout comme lu »
     * (`mark-all-as-read`), mais il avance `firstitemmsec` du flux et l'API refuse ensuite
     * silencieusement de rouvrir un article plus ancien — « Annuler » ne vaudrait que pour
     * l'affichage local. On énumère donc les non-lus (`stream/items/ids`, `xt` = lue) et on
     * pose l'étiquette lue par lots : le retour en arrière repart exactement d'où l'on était
     * (20 → 0 → 20 vérifié en direct). Un dossier est marqué flux par flux par l'appelant.
     */
    override val bulkMarkAllRead = true
    override suspend fun markAllRead(t: String?, feedIds: List<String>) {
        feedIds.distinct().forEach { markStreamRead(t, it) }
    }
    override suspend fun markAllReadGlobal(t: String?) =
        markStreamRead(t, "user/-/state/com.google/reading-list")

    private suspend fun markStreamRead(token: String?, stream: String) {
        val ids = unreadIdsOf(token, stream)
        // Pas d'identifiant de flux dans le journal (URL, jeton possible) : le nombre suffit.
        android.util.Log.d("PressIA", "inoreader tout lu : ${ids.size} non-lus")
        tag(token, ids, READ_STATE, null)
    }
    /**
     * IDs non lus d'un flux, pagination suivie jusqu'à épuisement.
     *
     * Les mêmes garde-fous que [unreadIds] : un serveur cyclique (FreshRSS auto-hébergé) qui
     * rejoue une continuation différente à chaque page ferait boucler ici à l'infini, et la
     * liste — non bornée — grossirait sans fin. Le plafond de pages borne le coût.
     */
    private suspend fun unreadIdsOf(token: String?, stream: String): List<String> {
        val ids = LinkedHashSet<String>()
        val seen = HashSet<String>()
        var cont: String? = null
        var stagnant = 0
        var pages = 0
        while (pages++ < LATER_MAX_PAGES) {
            val before = ids.size
            val page = call(token) { h ->
                apiFor(token).itemsIds(h, stream, n = MARK_ALL_PAGE, cont = cont, xt = READ_STATE)
            }
            if (page.itemRefs.isEmpty()) break
            page.itemRefs.mapTo(ids) { it.id }
            // Pages sans rien de neuf (recouvrement, serveur cyclique) : on sort au lieu de
            // boucler.
            stagnant = if (ids.size == before) stagnant + 1 else 0
            val next = page.continuation
            if (next.isNullOrBlank()) break
            // Continuation cyclique : on s'arrête (le même garde que dans `unreadIds`).
            if (!seen.add(next) || stagnant >= 2) break
            cont = next
        }
        return ids.toList()
    }
    /**
     * Tableau « Read later » du compte : c'est l'étiquette `starred` d'Inoreader (son site la
     * nomme « Read later », titre du flux vérifié en direct). L'étoile PressIA y range
     * l'article, et le tableau redescend à la synchronisation comme celui de Feedly.
     */
    override suspend fun markSaved(token: String?, articleIds: List<String>) =
        tag(token, articleIds, SAVED_STATE, null)
    override suspend fun markUnsaved(token: String?, articleIds: List<String>) =
        tag(token, articleIds, null, SAVED_STATE)
    override suspend fun profile(token: String?): String? {
        val u = call(token) { h -> apiFor(token).userInfo(h) }
        return listOfNotNull(u.userName?.takeIf { it.isNotBlank() }, u.userEmail?.takeIf { it.isNotBlank() })
            .joinToString(" · ").takeIf { it.isNotBlank() }
    }
    /**
     * Une session web capturée (cookie de session d'une WebView) est-elle acceptée ?
     *
     * [cookieHeaders] : en-têtes `Cookie` candidats, dans l'ordre de préférence (voir
     * `inoreaderCookieCandidates`). Chacun est essayé en en-tête `Cookie` sur un vrai
     * appel `user-info` — **jamais sur une simple ressemblance** : c'est l'API qui dit
     * si la session est exploitable. On s'arrête au premier profil qui répond
     * (Inoreader compte les requêtes au quota, inutile d'insister).
     *
     * Le jeton stocké est préfixé `cookie:` : le fournisseur saura, à chaque appel
     * ultérieur, envoyer un en-tête `Cookie` plutôt qu'un `Authorization`.
     */
    override suspend fun verifyWebSession(cookieHeaders: List<String>): WebSession? {
        val appId = InoreaderAppAuth.appId.trim()
        val appKey = InoreaderAppAuth.appKey.trim()
        if (appId.isEmpty() || appKey.isEmpty()) return null
        for (raw in cookieHeaders) {
            for (cookie in inoreaderCookieCandidates(raw)) {
                val label = try {
                    api.userInfo(mapOf("Cookie" to cookie)).let { u ->
                        listOfNotNull(
                            u.userName?.takeIf { it.isNotBlank() },
                            u.userEmail?.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    ""
                }
                if (label.isNotBlank()) {
                    return WebSession(token = INOREADER_COOKIE_PREFIX + cookie, label = label)
                }
            }
        }
        return null
    }

    /**
     * Identifiant distant stable (voir l'interface) : `userId` du profil Inoreader. */
    override suspend fun userId(token: String?): String =
        runCatching { call(token) { h -> apiFor(token).userInfo(h) }.userId?.takeIf { it.isNotBlank() } }.getOrNull().orEmpty()
    /** Total des non-lus en un appel (`unread-count`), pour le détecteur de changement. */
    override suspend fun unreadTotal(token: String?): Int? = runCatching {
        // Seuls les flux comptent : la réponse inclut aussi les dossiers, qui doublent les
        // flux (même règle que côté Feedly).
        call(token) { h -> apiFor(token).unreadCount(h) }.unreadcounts
            .filter { it.id.startsWith("feed/") }
            .sumOf { it.count }
    }.getOrNull()
    /** Non-lus par flux (`unread-count` donne aussi le détail par flux). */
    override suspend fun unreadCountsByFeed(token: String?): Map<String, Int>? = runCatching {
        call(token) { h -> apiFor(token).unreadCount(h) }.unreadcounts.associate { it.id to it.count }
    }.getOrNull()
    /** Étoiles du compte (« Starred items » chez Inoreader, son « Read later »), paginées. */
    override suspend fun readLater(token: String?, max: Int): List<ArticleEntity> {
        val out = ArrayList<ArticleEntity>()
        var cont: String? = null
        val seen = HashSet<String>()
        var pages = 0
        while (pages++ < LATER_MAX_PAGES) {
            val s = call(token) { h -> apiFor(token).stream(h, streamPath(SAVED_STATE), n = max.coerceIn(1, 200), cont = cont) }
            if (s.items.isEmpty()) break
            out += s.items.map { it.toEntity().copy(laterSaved = true) }
            val next = s.continuation
            if (next.isNullOrBlank() || !seen.add(next)) break
            cont = next
        }
        return out
    }
    /**
     * IDs seuls des « Starred items » (voie légère, même plafond de 200 que les contenus,
     * les plus récents d'abord des deux côtés) — voir Feedly. Paginés jusqu'à épuisement
     * pour que l'empreinte couvre tout le tableau.
     */
    override suspend fun readLaterIds(token: String?, max: Int): IdSet? = runCatching {
        val ids = HashSet<String>()
        var cont: String? = null
        val seen = HashSet<String>()
        var pages = 0
        var complete = false
        while (pages++ < LATER_MAX_PAGES) {
            val page = call(token) { h -> apiFor(token).itemsIds(h, SAVED_STATE, n = max.coerceIn(1, 200), cont = cont) }
            if (page.itemRefs.isEmpty()) { complete = true; break }
            page.itemRefs.mapTo(ids) { it.id }
            val next = page.continuation
            if (next.isNullOrBlank()) { complete = true; break }
            if (!seen.add(next)) break
            cont = next
        }
        // Plafond de pages ou continuation cyclique : la liste est partielle, `complete` reste
        // faux et l'appelant redescend tout (voir le contrat de `readLaterIds`).
        IdSet(ids, complete)
    }.onFailure { if (it is CancellationException) throw it }.getOrNull()
    /**
     * Non-lus du compte (`reading-list` sans l'état « lu ») : **IDs seuls**
     * (`stream/items/ids`, 200 par page). La version « contenus » téléchargeait les articles
     * entiers, HTML compris, pour n'en garder que les identifiants — 913 non-lus coûtaient
     * 20 s et plusieurs mégaoctets. Pagination suivie jusqu'à épuisement ou [maxIds].
     *
     * La fenêtre de 30 jours n'est plus appliquée ici : elle bornait la pagination, pas la
     * décision (le passage en lu est déjà limité aux non-lus locaux de la fenêtre
     * d'auto-lecture, voir `closableUnread`).
     */
    override suspend fun unreadIds(token: String?, maxIds: Int): UnreadSet? {
        val ids = HashSet<String>()
        val seen = HashSet<String>()
        var cont: String? = null
        var complete = false
        var stagnant = 0
        var pages = 0
        while (ids.size < maxIds && pages++ < LATER_MAX_PAGES) {
            val before = ids.size
            val page = call(token) { h ->
                apiFor(token).itemsIds(
                    h, "user/-/state/com.google/reading-list",
                    n = MARK_ALL_PAGE, cont = cont, xt = READ_STATE
                )
            }
            if (page.itemRefs.isEmpty()) { complete = true; break }
            page.itemRefs.mapTo(ids) { it.id }
            // Pages sans rien de neuf (recouvrement, serveur cyclique) : on sort au lieu de
            // boucler, en laissant `complete` faux.
            stagnant = if (ids.size == before) stagnant + 1 else 0
            val next = page.continuation
            if (next.isNullOrBlank()) { complete = true; break }
            // Recouvrement ou continuation cyclique : partiel, jamais « complet » — on ne
            // ferme pas d'articles sur une énumération douteuse.
            if (!seen.add(next) || stagnant >= 2) { complete = false; break }
            cont = next
        }
        android.util.Log.d("PressIA", "inoreader unreadIds via ids (${ids.size})")
        return UnreadSet(ids, complete)
    }

    companion object {
        const val READ_STATE = "user/-/state/com.google/read"
        /** Tableau « Read later » du compte (nom donné par Inoreader à cette étiquette). */
        const val SAVED_STATE = "user/-/state/com.google/starred"
    }

    private fun InoreaderItem.toEntity(): ArticleEntity {
        val link = (canonical + alternate).firstOrNull()?.href.orEmpty()
        val html = content?.content ?: summary?.content
        val img = ENTRY_IMG_SRC.find(html.orEmpty())?.groupValues?.getOrNull(1)
        val tt = cleanTitle(title)
        return ArticleEntity(id = id, feedId = origin?.streamId.orEmpty(), title = tt,
            author = author, url = link, summary = summary?.content, content = html, imageUrl = img,
            // Inoreader (API Reader) date en secondes, Feedly en millisecondes : même
            // normalisation que la réconciliation et la fenêtre d'historique.
            published = publishedMs(published), unread = !categories.contains(READ_STATE),
            starred = false,
            titleHash = dedupHash(tt, link),
            // Même raison que côté Feedly : la source vient de l'entrée, pas seulement de
            // l'abonnement (tableau « à lire plus tard », flux supprimé depuis).
            feedTitle = origin?.title.orEmpty())
    }
}

/**
 * Provider Miniflux : API REST native `/v1/` d'un serveur **auto-hébergé** (voir `Miniflux.kt`
 * pour le jeton et la connexion). Chaque flux appartient obligatoirement à un dossier : Miniflux
 * n'a pas de « sans dossier ».
 */
class MinifluxProvider(
    private val serviceFactory: (String) -> MinifluxService = { MinifluxService.create(it) }
) : FeedProvider {
    override val id = "miniflux"

    /** Un service par serveur : l'adresse d'un Miniflux est propre à chaque compte. */
    private val services = java.util.concurrent.ConcurrentHashMap<String, MinifluxService>()

    /** Liste des flux par compte (URL ↔ id numérique), gardée quelques minutes. */
    private val feedsCache = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, List<MinifluxFeed>>>()
    private val feedsMutex = Mutex()

    private fun auth(token: String?): MinifluxAuth =
        minifluxAuth(token) ?: throw IllegalArgumentException("Miniflux: invalid account token")

    private fun api(a: MinifluxAuth): MinifluxService =
        services.getOrPut(a.baseUrl) { serviceFactory("${a.baseUrl}/v1/") }

    private fun prefix(a: MinifluxAuth): String = minifluxPrefix(a.baseUrl, a.userId)

    private fun feedsKey(a: MinifluxAuth): String = a.baseUrl + "|" + a.userId

    private fun localFeedId(a: MinifluxAuth, f: MinifluxFeed): String =
        sharedFeedId(f.feedUrl, minifluxLocalId(a.baseUrl, a.userId, f.id.toString()))

    /**
     * Flux du compte, en cache court et en appel unique : la synchro demande abonnements,
     * compteurs et articles en parallèle, et chaque appel `/v1/feeds` coûte une requête.
     */
    private suspend fun feeds(a: MinifluxAuth, fresh: Boolean): List<MinifluxFeed> {
        val key = feedsKey(a)
        val now = System.currentTimeMillis()
        val hit = feedsCache[key]
        if (!fresh && hit != null && now - hit.first < PROVIDER_FEEDS_TTL_MS) return hit.second
        return feedsMutex.withLock {
            val t = System.currentTimeMillis()
            val cur = feedsCache[key]
            if (cur != null && (t - cur.first < PROVIDER_FEEDS_REFRESH_MS || (!fresh && t - cur.first < PROVIDER_FEEDS_TTL_MS))) {
                return@withLock cur.second
            }
            val list = api(a).feeds(a.apiKey)
            feedsCache[key] = t to list
            list
        }
    }

    private suspend fun resolveFeedId(a: MinifluxAuth, localId: String, fresh: Boolean): Long? {
        val p = prefix(a)
        if (localId.startsWith(p)) return minifluxRemoteId(p, localId).toLongOrNull()
        val url = feedIdUrl(localId) ?: return null
        val key = feedUrlKey(url)
        return feeds(a, fresh).firstOrNull { feedUrlKey(it.feedUrl.orEmpty()) == key }?.id
    }

    override suspend fun categories(token: String?): List<CategoryEntity> {
        val a = auth(token); val p = prefix(a)
        return api(a).categories(a.apiKey).map {
            CategoryEntity(id = p + it.id, label = it.title, provider = id)
        }
    }

    override suspend fun subscriptions(token: String?): List<SubscriptionEntity> {
        val a = auth(token); val p = prefix(a)
        return feeds(a, fresh = true).map { f ->
            val url = f.feedUrl.orEmpty()
            SubscriptionEntity(
                id = localFeedId(a, f),
                title = f.title?.takeIf { it.isNotBlank() } ?: url,
                url = url,
                siteUrl = f.siteUrl.orEmpty(),
                categoryId = f.category?.let { p + it.id },
                iconUrl = null,
                provider = id
            )
        }
    }

    override suspend fun createCategory(token: String?, label: String): CategoryEntity? {
        val a = auth(token)
        val name = label.trim().replace(Regex("\\s+"), " ")
        if (name.isEmpty()) return null
        val c = api(a).createCategory(a.apiKey, MinifluxCategoryUpdate(title = name))
        return CategoryEntity(id = prefix(a) + c.id, label = c.title.ifBlank { name }, provider = id)
    }

    override suspend fun renameCategory(token: String?, feeds: List<String>, from: CategoryEntity, to: String) {
        val a = auth(token)
        val cid = minifluxRemoteId(prefix(a), from.id).toLongOrNull() ?: return
        api(a).updateCategory(a.apiKey, cid, MinifluxCategoryUpdate(title = to.trim()))
    }

    override suspend fun deleteCategory(token: String?, category: CategoryEntity, feeds: List<String>) {
        val a = auth(token)
        val p = prefix(a)
        val cid = minifluxRemoteId(p, category.id).toLongOrNull() ?: return
        val s = api(a)
        // Miniflux supprime aussi les flux et leurs articles avec le dossier : on déplace
        // d'abord les flux vers un autre dossier. Sans autre dossier, on refuse.
        val target = s.categories(a.apiKey).firstOrNull { it.id != cid }
            ?: throw IllegalStateException("Miniflux: cannot delete the last category without deleting its feeds")
        val list = feeds(a, fresh = true)
        val localRemote = feeds.mapNotNull { local -> list.firstOrNull { localFeedId(a, it) == local }?.id }
        val moving = (list.filter { it.category?.id == cid }.map { it.id } + localRemote).distinct()
        moving.forEach { s.updateFeed(a.apiKey, it, MinifluxFeedUpdate(categoryId = target.id)) }
        s.deleteCategory(a.apiKey, cid)
    }

    override suspend fun moveSubscription(token: String?, feedId: String, title: String?, fromCategoryId: String?, to: CategoryEntity?) {
        val a = auth(token)
        // Miniflux n'a pas de flux sans dossier : refuser (l'appelant annonce un refus) plutôt
        // que d'écrire un état local que la synchro suivante déferait.
        if (to == null) throw UnsupportedOperationException("Miniflux: feed without category not supported")
        val fid = resolveFeedId(a, feedId, fresh = true)
            ?: throw IllegalStateException("Miniflux: feed not found")
        val target = to.id.let { minifluxRemoteId(prefix(a), it).toLongOrNull() }
            ?: throw IllegalStateException("Miniflux: invalid category")
        api(a).updateFeed(a.apiKey, fid, MinifluxFeedUpdate(categoryId = target))
    }

    override suspend fun addSubscription(token: String?, url: String): String {
        val a = auth(token)
        val created = api(a).createFeed(a.apiKey, MinifluxFeedCreate(feedUrl = url))
        if (created.feedId <= 0L) throw IllegalStateException("Miniflux: feed not created")
        feedsCache.remove(feedsKey(a))
        val f = feeds(a, fresh = true).firstOrNull { it.id == created.feedId }
        return f?.let { localFeedId(a, it) }
            ?: sharedFeedId(url, minifluxLocalId(a.baseUrl, a.userId, created.feedId.toString()))
    }

    override suspend fun removeSubscription(token: String?, feedId: String) {
        val a = auth(token)
        val fid = resolveFeedId(a, feedId, fresh = true) ?: return
        api(a).deleteFeed(a.apiKey, fid)
        feedsCache.remove(feedsKey(a))
    }

    override suspend fun stream(
        token: String?, feedId: String?, categoryId: String?, max: Int,
        continuation: String?, newerThanMs: Long?
    ): StreamPage {
        val a = auth(token); val p = prefix(a)
        val remoteFeed = feedId?.let { resolveFeedId(a, it, fresh = false) ?: return StreamPage(emptyList()) }
        val remoteCategory = categoryId?.let { minifluxRemoteId(p, it).toLongOrNull() ?: return StreamPage(emptyList()) }
        val limit = max.coerceIn(1, 1000)
        val offset = continuation?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val list = feeds(a, fresh = false)
        val localIds = list.associate { it.id to localFeedId(a, it) }
        val page = api(a).entries(
            a.apiKey,
            limit = limit,
            offset = offset.takeIf { it > 0 },
            feedId = remoteFeed,
            categoryId = remoteCategory,
            after = newerThanMs?.takeIf { it > 0L }?.let { it / 1000 }
        )
        val next = if (page.entries.isNotEmpty() && offset + page.entries.size < page.total) {
            (offset + page.entries.size).toString()
        } else null
        return StreamPage(page.entries.map { it.toEntity(p, localIds) }, next)
    }

    private suspend fun setStatus(token: String?, ids: List<String>, status: String) {
        if (ids.isEmpty()) return
        val a = auth(token); val p = prefix(a)
        ids.mapNotNull { minifluxRemoteId(p, it).toLongOrNull() }.distinct()
            .chunked(MINIFLUX_BATCH)
            .forEach { api(a).updateEntries(a.apiKey, MinifluxEntriesUpdate(entryIds = it, status = status)) }
    }

    override suspend fun markRead(token: String?, articleIds: List<String>) = setStatus(token, articleIds, "read")
    override suspend fun markUnread(token: String?, articleIds: List<String>) = setStatus(token, articleIds, "unread")

    /** Non-lus distants (IDs seuls), paginés par la limite d'`entries/ids` (10 000 max). */
    private suspend fun unreadRemoteIds(
        token: String?, feedScope: Long?, categoryScope: Long?, maxIds: Int
    ): Pair<List<Long>, Boolean> {
        val a = auth(token); val s = api(a)
        val ids = ArrayList<Long>()
        var offset = 0
        var pages = 0
        var complete = false
        while (ids.size < maxIds && pages++ < LATER_MAX_PAGES) {
            val limit = minOf(MINIFLUX_IDS_MAX, maxIds - ids.size)
            val page = s.entryIds(
                a.apiKey,
                status = "unread",
                limit = limit,
                offset = offset.takeIf { it > 0 },
                feedId = feedScope,
                categoryId = categoryScope
            )
            if (page.entryIds.isEmpty()) { complete = true; break }
            ids += page.entryIds
            offset += page.entryIds.size
            if (offset >= page.total || page.entryIds.size < limit) { complete = true; break }
        }
        return ids to complete
    }

    override suspend fun unreadIds(token: String?, maxIds: Int): UnreadSet? {
        val a = auth(token); val p = prefix(a)
        val (ids, complete) = unreadRemoteIds(token, null, null, maxIds)
        android.util.Log.d("PressIA", "miniflux unreadIds (${ids.size})")
        return UnreadSet(ids.mapTo(HashSet()) { p + it }, complete)
    }

    /**
     * Marquage de masse **réversible** : on énumère les non-lus puis on les passe en lus par
     * `PUT /v1/entries` par lots. `mark-all-as-read` existe mais ne dit pas ce qu'il a marqué ;
     * l'énumération permet à « Annuler » de rouvrir exactement les mêmes articles.
     */
    override val bulkMarkAllRead = true

    override suspend fun markAllRead(token: String?, feedIds: List<String>) {
        if (feedIds.isEmpty()) return
        val a = auth(token); val p = prefix(a)
        val marked = ArrayList<String>()
        feedIds.distinct().forEach { fid ->
            val remote = resolveFeedId(a, fid, fresh = false) ?: return@forEach
            val (ids, _) = unreadRemoteIds(token, feedScope = remote, categoryScope = null, maxIds = MINIFLUX_MARK_ALL_MAX)
            ids.mapTo(marked) { p + it }
        }
        android.util.Log.d("PressIA", "miniflux tout lu : ${marked.size} non-lus")
        setStatus(token, marked, "read")
    }

    override suspend fun markAllReadGlobal(token: String?) {
        val a = auth(token); val p = prefix(a)
        val (ids, _) = unreadRemoteIds(token, null, null, MINIFLUX_MARK_ALL_MAX)
        android.util.Log.d("PressIA", "miniflux tout lu (global) : ${ids.size} non-lus")
        setStatus(token, ids.map { p + it }, "read")
    }

    override suspend fun markSaved(token: String?, articleIds: List<String>) = setStarred(token, articleIds, true)
    override suspend fun markUnsaved(token: String?, articleIds: List<String>) = setStarred(token, articleIds, false)

    private suspend fun setStarred(token: String?, ids: List<String>, starred: Boolean) {
        if (ids.isEmpty()) return
        val a = auth(token); val p = prefix(a)
        ids.mapNotNull { minifluxRemoteId(p, it).toLongOrNull() }.distinct()
            .chunked(MINIFLUX_BATCH)
            .forEach { api(a).updateEntries(a.apiKey, MinifluxEntriesUpdate(entryIds = it, starred = starred)) }
    }

    /** Étoiles du compte (signets Miniflux), paginées. */
    override suspend fun readLater(token: String?, max: Int): List<ArticleEntity> {
        val a = auth(token); val p = prefix(a)
        val limit = max.coerceIn(1, 1000)
        val localIds = feeds(a, fresh = false).associate { it.id to localFeedId(a, it) }
        val out = ArrayList<ArticleEntity>()
        var offset = 0
        var pages = 0
        while (pages++ < LATER_MAX_PAGES) {
            val page = api(a).entries(
                a.apiKey, limit = limit, offset = offset.takeIf { it > 0 }, starred = true
            )
            if (page.entries.isEmpty()) break
            out += page.entries.map { it.toEntity(p, localIds).copy(laterSaved = true) }
            offset += page.entries.size
            if (page.entries.size < limit || offset >= page.total) break
        }
        return out
    }

    override suspend fun readLaterIds(token: String?, max: Int): IdSet? = runCatching {
        val a = auth(token); val p = prefix(a); val s = api(a)
        val limit = max.coerceIn(1, MINIFLUX_IDS_MAX)
        val ids = HashSet<String>()
        var offset = 0
        var pages = 0
        var complete = false
        while (pages++ < LATER_MAX_PAGES) {
            val page = s.entryIds(a.apiKey, limit = limit, offset = offset.takeIf { it > 0 }, starred = true)
            if (page.entryIds.isEmpty()) { complete = true; break }
            page.entryIds.mapTo(ids) { p + it }
            offset += page.entryIds.size
            if (offset >= page.total || page.entryIds.size < limit) { complete = true; break }
        }
        IdSet(ids, complete)
    }.onFailure { if (it is CancellationException) throw it }.getOrNull()

    override suspend fun unreadTotal(token: String?): Int? = runCatching {
        val a = auth(token)
        api(a).entryIds(a.apiKey, status = "unread", limit = 1).total
    }.getOrNull()

    override suspend fun unreadCountsByFeed(token: String?): Map<String, Int>? = runCatching {
        val a = auth(token); val p = prefix(a)
        val byId = feeds(a, fresh = false).associate { it.id.toString() to localFeedId(a, it) }
        api(a).counters(a.apiKey).unreads.mapNotNull { (k, v) ->
            ((byId[k] ?: (p + k)) to v)
        }.toMap()
    }.getOrNull()

    override suspend fun profile(token: String?): String? = runCatching {
        val a = auth(token)
        api(a).me(a.apiKey).username.trim().takeIf { it.isNotEmpty() }
    }.getOrNull()

    override suspend fun userId(token: String?): String =
        minifluxAuth(token)?.let { "${it.baseUrl}#${it.userId}" }.orEmpty()

    private fun MinifluxEntry.toEntity(p: String, feedLocalIds: Map<Long, String>): ArticleEntity {
        val html = content.orEmpty()
        val img = enclosures.firstOrNull { it.mimeType.startsWith("image/") }?.url?.takeIf { it.isNotBlank() }
            ?: ENTRY_IMG_SRC.find(html)?.groupValues?.getOrNull(1)
        val t = cleanTitle(title)
        val link = url.orEmpty()
        val fid = feed?.id?.takeIf { it > 0 } ?: feedId
        val localFeed = feedLocalIds[fid]
            ?: feed?.feedUrl?.takeIf { it.isNotBlank() }?.let { sharedFeedId(it, p + fid) }
            ?: (p + fid)
        return ArticleEntity(
            id = p + id,
            feedId = localFeed,
            title = t,
            author = author,
            url = link,
            summary = null,
            content = content,
            imageUrl = img,
            published = parseRfc3339Ms(publishedAt),
            unread = status != "read",
            starred = false,
            titleHash = dedupHash(t, link),
            feedTitle = feed?.title.orEmpty()
        )
    }
}

/**
 * Provider NewsBlur : API web (`/reader/`) d'un service unique. Voir `NewsBlur.kt` pour le
 * jeton, le cookie de session et la connexion. Le `folders` de NewsBlur est un arbre imbriqué :
 * il est ramené au premier niveau (limite assumée) car PressIA n'a qu'un niveau de dossiers.
 */
class NewsBlurProvider(private val api: NewsBlurService = NewsBlurService.create()) : FeedProvider {
    override val id = "newsblur"

    /**
     * Réponse `/reader/feeds` (flux + dossiers + compteurs), gardée quelques minutes. Clé =
     * identifiant utilisateur, pas le jeton : une reconnexion change de session mais pas de
     * compte, et un cache par jeton accumulait les anciennes entrées.
     */
    private val cache = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, NewsBlurFeeds>>()
    private val feedsMutex = Mutex()

    private fun auth(token: String?): NewsBlurAuth =
        newsBlurAuth(token) ?: throw IllegalArgumentException("NewsBlur: invalid account token")

    private fun cookie(a: NewsBlurAuth) = "newsblur_sessionid=${a.sessionId}"
    private fun prefix(a: NewsBlurAuth) = newsBlurPrefix(a.userId)

    private fun invalidate(token: String?) {
        newsBlurAuth(token)?.let { cache.remove(it.userId) }
    }

    /**
     * Appel unique et compteurs frais : `updateCounts=true` recalcule les non-lus du compte
     * (sans lui NewsBlur garde les anciens `ps/nt/ng`), et le verrou fait attendre les appels
     * parallèles de la synchro au lieu de refaire chacun la même requête lourde.
     */
    private suspend fun feeds(token: String?, fresh: Boolean): NewsBlurFeeds {
        val a = auth(token)
        val key = a.userId
        val now = System.currentTimeMillis()
        val hit = cache[key]
        if (hit != null && (now - hit.first < PROVIDER_FEEDS_REFRESH_MS || (!fresh && now - hit.first < PROVIDER_FEEDS_TTL_MS))) {
            return hit.second
        }
        return feedsMutex.withLock {
            val t = System.currentTimeMillis()
            val cur = cache[key]
            if (cur != null && (t - cur.first < PROVIDER_FEEDS_REFRESH_MS || (!fresh && t - cur.first < PROVIDER_FEEDS_TTL_MS))) {
                return@withLock cur.second
            }
            val res = api.feeds(cookie(a), includeFavicons = false, updateCounts = true)
            // Cookie mort : NewsBlur sert le compte public de la page d'accueil (pas de 403 sur
            // les lectures) ; l'identifiant rendu ne correspond plus à celui du compte.
            if (res.userId != null && res.userId.toString() != a.userId) newsBlurAuthError()
            cache[key] = t to res
            res
        }
    }

    private fun feedIdOf(key: String, feed: NewsBlurFeed): Long? =
        feed.id.takeIf { it > 0 } ?: key.toLongOrNull()

    private fun localFeedId(a: NewsBlurAuth, fid: Long, url: String?): String =
        sharedFeedId(url, newsBlurLocalId(a.userId, fid.toString()))

    private suspend fun resolveFeedId(token: String?, a: NewsBlurAuth, localId: String, fresh: Boolean): Long? {
        newsBlurRemoteId(a.userId, localId).toLongOrNull()?.let { return it }
        val url = feedIdUrl(localId) ?: return null
        val key = feedUrlKey(url)
        return feeds(token, fresh).feeds.entries.firstOrNull { (_, f) ->
            val u = f.feedAddress.orEmpty()
            u.isNotBlank() && feedUrlKey(u) == key
        }?.let { (k, f) -> feedIdOf(k, f) }
    }

    private suspend fun feedIndex(token: String?, extra: Map<String, NewsBlurFeed> = emptyMap()): Map<Long, NewsBlurFeed> {
        val out = HashMap<Long, NewsBlurFeed>()
        extra.forEach { (k, f) -> feedIdOf(k, f)?.let { out[it] = f } }
        feeds(token, fresh = false).feeds.forEach { (k, f) -> feedIdOf(k, f)?.let { out[it] = f } }
        return out
    }

    override suspend fun categories(token: String?): List<CategoryEntity> {
        val a = auth(token); val p = prefix(a)
        return newsBlurFolders(feeds(token, fresh = true).folders).map { (name, _) ->
            CategoryEntity(id = p + name, label = name, provider = id)
        }
    }

    override suspend fun subscriptions(token: String?): List<SubscriptionEntity> {
        val a = auth(token); val p = prefix(a)
        val res = feeds(token, fresh = true)
        val folders = newsBlurFeedFolders(res.folders)
        return res.feeds.mapNotNull { (key, f) ->
            val fid = feedIdOf(key, f) ?: return@mapNotNull null
            val url = f.feedAddress ?: ""
            SubscriptionEntity(
                id = localFeedId(a, fid, f.feedAddress),
                title = f.feedTitle?.takeIf { it.isNotBlank() } ?: url.ifBlank { f.feedLink.orEmpty() },
                url = url.ifBlank { f.feedLink.orEmpty() },
                siteUrl = f.feedLink.orEmpty(),
                categoryId = folders[fid]?.let { p + it },
                iconUrl = f.faviconUrl,
                provider = id
            )
        }
    }

    override suspend fun createCategory(token: String?, label: String): CategoryEntity? {
        val a = auth(token)
        val name = label.trim().replace(Regex("\\s+"), " ")
        if (name.isEmpty()) return null
        val res = api.addFolder(cookie(a), name)
        if (res.code != 1) throw IllegalStateException("NewsBlur: folder not created")
        invalidate(token)
        return CategoryEntity(id = prefix(a) + name, label = name, provider = id)
    }

    override suspend fun renameCategory(token: String?, feeds: List<String>, from: CategoryEntity, to: String) {
        val a = auth(token)
        newsBlurCheckResponse(api.renameFolder(cookie(a), from.label, to.trim(), inFolder = ""))
        invalidate(token)
    }

    override suspend fun deleteCategory(token: String?, category: CategoryEntity, feeds: List<String>) {
        val a = auth(token)
        val res = feeds(token, fresh = true)
        val folder = category.label
        if (newsBlurFolderNested(res.folders, folder)) {
            throw IllegalStateException("NewsBlur: nested folder deletion not supported")
        }
        val inFolder = (newsBlurFolders(res.folders).firstOrNull { it.first == folder }?.second.orEmpty().toMutableSet())
        inFolder += newsBlurFeedFolders(res.folders).filterValues { it == folder }.keys
        // NewsBlur supprime aussi les abonnements du dossier : on sort d'abord les flux, et un
        // déplacement refusé arrête la suppression (sinon les flux restants seraient désabonnés).
        inFolder.forEach {
            newsBlurCheckResponse(api.moveFeed(cookie(a), it, inFolder = folder, toFolder = ""))
        }
        newsBlurCheckResponse(api.deleteFolder(cookie(a), folder, inFolder = ""))
        invalidate(token)
    }

    override suspend fun moveSubscription(token: String?, feedId: String, title: String?, fromCategoryId: String?, to: CategoryEntity?) {
        val a = auth(token)
        val fid = resolveFeedId(token, a, feedId, fresh = true)
            ?: throw IllegalStateException("NewsBlur: feed not found")
        val from = fromCategoryId?.let { newsBlurRemoteId(a.userId, it) } ?: ""
        val target = to?.let { newsBlurRemoteId(a.userId, it.id) } ?: ""
        if (from == target) return
        newsBlurCheckResponse(api.moveFeed(cookie(a), fid, inFolder = from, toFolder = target))
        invalidate(token)
    }

    override suspend fun addSubscription(token: String?, url: String): String {
        val a = auth(token)
        val res = api.addUrl(cookie(a), url)
        val fid = res.feed?.id
        if (res.code != 1 || fid == null || fid <= 0) {
            throw IllegalStateException("NewsBlur: " + (res.message ?: "feed not added"))
        }
        invalidate(token)
        val added = feeds(token, fresh = true).feeds.entries
            .firstOrNull { (k, f) -> feedIdOf(k, f) == fid }?.value
        return localFeedId(a, fid, added?.feedAddress ?: url)
    }

    override suspend fun removeSubscription(token: String?, feedId: String) {
        val a = auth(token)
        val fid = resolveFeedId(token, a, feedId, fresh = true) ?: return
        val folder = newsBlurFeedFolders(feeds(token, fresh = false).folders)[fid].orEmpty()
        newsBlurCheckResponse(api.deleteFeed(cookie(a), fid, inFolder = folder))
        invalidate(token)
    }

    override suspend fun stream(
        token: String?, feedId: String?, categoryId: String?, max: Int,
        continuation: String?, newerThanMs: Long?
    ): StreamPage {
        val a = auth(token); val p = prefix(a)
        val limit = max.coerceIn(1, 100)
        val index = feedIndex(token)
        if (feedId != null) {
            val fid = resolveFeedId(token, a, feedId, fresh = false) ?: return StreamPage(emptyList())
            val page = continuation?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val r = api.feedStories(cookie(a), fid, page = page, limit = limit)
            val out = r.stories.filter { it.story_hash.isNotBlank() }.map { it.toEntity(p, index) }
            return StreamPage(out, if (r.hasMore) (page + 1).toString() else null)
        }
        val res = feeds(token, fresh = false)
        val folderFeeds = newsBlurFolders(res.folders)
        val scopeIds: List<Long> = if (categoryId != null) {
            val folder = newsBlurRemoteId(a.userId, categoryId)
            folderFeeds.firstOrNull { it.first == folder }?.second.orEmpty().sorted()
        } else {
            res.feeds.keys.mapNotNull { it.toLongOrNull() }
                .ifEmpty { folderFeeds.flatMap { it.second } }
                .distinct()
                .sorted()
        }
        val parts = continuation?.split(':', limit = 2)
        val page = parts?.getOrNull(0)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val feedIds = parts?.getOrNull(1)?.split(',')?.mapNotNull { it.toLongOrNull() }
            ?.takeIf { it.isNotEmpty() } ?: scopeIds
        if (feedIds.isEmpty()) return StreamPage(emptyList())
        // shortcut: le « River of News » de NewsBlur est limité (3 articles, page 1) pour un
        // compte gratuit ; l'historique par flux (backfill) reste complet. À revoir si l'API
        // expose un équivalent non bridé.
        val r = api.riverStories(cookie(a), feedIds, page = page, limit = limit)
        val out = r.stories.filter { it.story_hash.isNotBlank() }.map { it.toEntity(p, index) }
        val next = if (r.hasMore) "${page + 1}:${feedIds.joinToString(",")}" else null
        return StreamPage(out, next)
    }

    private fun hashesFor(a: NewsBlurAuth, ids: List<String>): List<String> =
        ids.map { newsBlurRemoteId(a.userId, it) }.filter { it.isNotBlank() }.distinct()

    override suspend fun markRead(token: String?, articleIds: List<String>) {
        val a = auth(token)
        hashesFor(a, articleIds).chunked(NEWSBLUR_BATCH).forEach {
            newsBlurCheckResponse(api.markHashesRead(cookie(a), it))
        }
    }

    override suspend fun markUnread(token: String?, articleIds: List<String>) {
        val a = auth(token)
        hashesFor(a, articleIds).chunked(NEWSBLUR_BATCH).forEach {
            newsBlurCheckResponse(api.markHashUnread(cookie(a), it))
        }
    }

    override val bulkMarkAllRead = true

    override suspend fun markAllRead(token: String?, feedIds: List<String>) {
        val a = auth(token)
        val ids = feedIds.mapNotNull { resolveFeedId(token, a, it, fresh = false) }.distinct()
        if (ids.isEmpty()) return
        ids.chunked(NEWSBLUR_BATCH).forEach {
            newsBlurCheckResponse(api.markFeedsRead(cookie(a), it))
        }
    }

    override suspend fun markAllReadGlobal(token: String?) {
        val a = auth(token)
        newsBlurCheckResponse(api.markAllRead(cookie(a), days = 0))
    }

    override suspend fun markSaved(token: String?, articleIds: List<String>) {
        val a = auth(token)
        hashesFor(a, articleIds).chunked(NEWSBLUR_BATCH).forEach {
            newsBlurCheckResponse(api.markStarred(cookie(a), it))
        }
    }

    override suspend fun markUnsaved(token: String?, articleIds: List<String>) {
        val a = auth(token)
        hashesFor(a, articleIds).chunked(NEWSBLUR_BATCH).forEach {
            newsBlurCheckResponse(api.markUnstarred(cookie(a), it))
        }
    }

    override suspend fun readLater(token: String?, max: Int): List<ArticleEntity> {
        val a = auth(token); val p = prefix(a)
        feeds(token, fresh = true)
        val out = ArrayList<ArticleEntity>()
        var page = 1
        var pages = 0
        while (pages++ < LATER_MAX_PAGES) {
            val r = api.starredStories(cookie(a), page = page, limit = NEWSBLUR_BATCH)
            if (r.stories.isEmpty()) break
            val index = feedIndex(token, r.feeds)
            out += r.stories.filter { it.story_hash.isNotBlank() }
                .map { it.toEntity(p, index).copy(laterSaved = true) }
            if (r.stories.size < NEWSBLUR_BATCH) break
            page++
        }
        return out
    }

    override suspend fun readLaterIds(token: String?, max: Int): IdSet? = runCatching {
        val a = auth(token); val p = prefix(a)
        feeds(token, fresh = true)
        val r = api.starredHashes(cookie(a))
        IdSet(newsBlurHashList(r.hashes).mapTo(HashSet()) { p + it }, true)
    }.onFailure { if (it is CancellationException) throw it }.getOrNull()

    override suspend fun unreadIds(token: String?, maxIds: Int): UnreadSet? {
        val a = auth(token); val p = prefix(a)
        feeds(token, fresh = true)
        val hashes = newsBlurHashList(api.unreadHashes(cookie(a)).unread)
        val complete = hashes.size < maxIds
        val ids = hashes.take(maxIds).mapTo(HashSet()) { p + it }
        android.util.Log.d("PressIA", "newsblur unreadIds (${ids.size})")
        return UnreadSet(ids, complete)
    }

    override suspend fun unreadTotal(token: String?): Int? = runCatching {
        feeds(token, fresh = true).feeds.values.sumOf { it.ps + it.nt + it.ng }
    }.getOrNull()

    override suspend fun unreadCountsByFeed(token: String?): Map<String, Int>? = runCatching {
        val a = auth(token); val p = prefix(a)
        val res = feeds(token, fresh = true)
        res.feeds.mapNotNull { (k, f) ->
            val fid = feedIdOf(k, f) ?: return@mapNotNull null
            localFeedId(a, fid, f.feedAddress) to (f.ps + f.nt + f.ng)
        }.toMap()
    }.getOrNull()

    override suspend fun userId(token: String?): String = newsBlurAuth(token)?.userId.orEmpty()

    private fun NewsBlurStory.toEntity(p: String, index: Map<Long, NewsBlurFeed>): ArticleEntity {
        val fid = (feedId ?: story_hash.substringBefore(':').toLongOrNull()) ?: 0L
        val html = content ?: originalContent
        val link = permalink?.takeIf { it.isNotBlank() }
            ?: storyUrl?.takeIf { it.isNotBlank() }
            ?: id?.takeIf { it.startsWith("http") }.orEmpty()
        val t = cleanTitle(title)
        val img = ENTRY_IMG_SRC.find(html.orEmpty())?.groupValues?.getOrNull(1)
        val f = index[fid]
        val localFeed = f?.let { sharedFeedId(it.feedAddress, p + fid) } ?: (p + fid)
        return ArticleEntity(
            id = p + story_hash,
            feedId = localFeed,
            title = t,
            author = author,
            url = link,
            summary = null,
            content = html,
            imageUrl = img,
            published = newsBlurDateMs(timestamp, date),
            unread = readStatus != 1,
            starred = false,
            titleHash = dedupHash(t, link),
            feedTitle = feedTitle?.takeIf { it.isNotBlank() } ?: f?.feedTitle.orEmpty()
        )
    }
}

private const val MINIFLUX_BATCH = 500
private const val MINIFLUX_IDS_MAX = 10_000
private const val MINIFLUX_MARK_ALL_MAX = 100_000
private const val NEWSBLUR_BATCH = 100
private const val PROVIDER_FEEDS_TTL_MS = 5 * 60_000L
private const val PROVIDER_FEEDS_REFRESH_MS = 2_000L

/**
 * Provider FreshRSS : l'API Google Reader d'un serveur **auto-hébergé**.
 *
 * Tout le travail (dossiers, abonnements, articles, lu/non-lu, étoiles, marquage de masse,
 * compteurs, profil) est celui d'Inoreader — mêmes endpoints, mêmes réponses. Deux choses
 * changent, et c'est tout ce que cette classe remplace :
 * - le **serveur**, que porte le jeton du compte (`freshrss|<serveur>|<auth>`) : un service
 *   Retrofit par serveur, mis en cache ;
 * - l'**authentification** : un simple `Authorization: GoogleLogin auth=…` — pas de cookie de
 *   session web (la connexion se fait par identifiant et mot de passe, voir [FreshRss.login])
 *   et pas d'authentification applicative (`AppId`/`AppKey`, propres à Inoreader).
 *
 * L'étoile PressIA est l'étiquette `starred` de FreshRSS, ses « favoris » — voir
 * [providerUsesSaved].
 */
class FreshRssProvider : InoreaderProvider() {
    override val id = "freshrss"

    /** Un service par serveur : l'adresse d'un FreshRSS est propre à chaque compte. */
    private val services = java.util.concurrent.ConcurrentHashMap<String, InoreaderService>()

    override fun headers(token: String?): Map<String, String> =
        freshrssAuth(token)?.let { mapOf("Authorization" to inoreaderAuthHeader(it.token)) }
            ?: emptyMap()

    override fun apiFor(token: String?): InoreaderService {
        val base = freshrssAuth(token)?.baseUrl ?: return super.apiFor(token)
        return services.getOrPut("$base/api/greader.php/") {
            InoreaderService.create("$base/api/greader.php/", appAuth = false)
        }
    }

    /**
     * FreshRSS découpe le chemin sur les barres : l'identifiant d'un flux
     * (`feed/http://…/rss`) doit donc y arriver encodé, comme le veut l'API Google Reader.
     */
    override fun streamPath(stream: String): String =
        java.net.URLEncoder.encode(stream, "UTF-8").replace("+", "%20")

    /** Rien à capturer : FreshRSS ne se connecte pas par une session web dans l'application. */
    override suspend fun verifyWebSession(tokens: List<String>): WebSession? = null
}

/**
 * Provider 100 % local : N flux RSS/Atom saisis par l'utilisateur, sans cloud.
 *
 * Les flux et les rappels sont des **paramètres de l'appel** (`LocalFeeds`), pas des champs
 * mutables : le fournisseur est un singleton, et deux passes qui se chevauchent (passe de
 * fond + ajout d'un flux local) écrasaient le compteur de bandeau de la première.
 */
class LocalProvider(private val ctx: Context? = null) : FeedProvider {
    override val id = "local"
    override suspend fun categories(token: String?) = emptyList<CategoryEntity>()
    override suspend fun subscriptions(token: String?) = emptyList<SubscriptionEntity>()
    override suspend fun stream(token: String?, feedId: String?, categoryId: String?, max: Int, continuation: String?, newerThanMs: Long?): StreamPage =
        StreamPage(emptyList())

    /**
     * Flux locaux à interroger et rappels de la passe.
     *
     * @param feeds flux à interroger (déjà filtrés sur le fournisseur « local »)
     * @param retryX404 deux nouvelles tentatives sur un compte X qui répond 404 (ajout seulement)
     * @param onFeed appelé à chaque flux terminé (libellé, rang, total)
     * @param onError appelé à chaque flux en échec (identifiant, libellé, cause)
     */
    data class LocalFeeds(
        val feeds: List<SubscriptionEntity> = emptyList(),
        val retryX404: Boolean = false,
        val onFeed: ((label: String, done: Int, total: Int) -> Unit)? = null,
        val onError: (suspend (feedId: String, label: String, error: String) -> Unit)? = null
    )

    /**
     * Articles des flux locaux, **flux par flux** : chaque flux est écrit dès qu'il est reçu.
     *
     * Le plafond est **par flux** (`fetch(max)`) : un `take(max)` global triait tous les flux
     * ensemble et laissait de côté les articles des flux les moins bavards.
     *
     * Les lots partent **dès qu'un flux est prêt** (`channelFlow`, un par flux), pas après les
     * avoir tous attendus : un parc de flux locaux rendait sinon des dizaines de milliers
     * d'articles (des centaines de Mo de HTML) à la fois, jusqu'à l'`OutOfMemoryError` sur un
     * flux hostile. Le dépôt écrit chaque lot au fil de l'eau.
     */
    fun streamFlow(local: LocalFeeds, feedId: String?, max: Int): Flow<LocalBatch> = channelFlow {
        val targets = if (feedId != null) local.feeds.filter { it.id == feedId } else local.feeds
        // En parallèle (8 flux à la fois) : en séquentiel, un seul flux lent (timeout 15 s)
        // retardait tous les autres. L'ordre d'arrivée n'importe pas, la base trie.
        // Aucun plafond sur le nombre de flux : un compte sans cloud peut en avoir autant que
        // voulu, le parallélisme borné suffit à tenir le rythme (un `take(30)` en laissait
        // silencieusement une partie sans articles).
        val permits = Semaphore(8)
        val done = java.util.concurrent.atomic.AtomicInteger(0)
        targets.forEach { f ->
            launch {
                permits.withPermit {
                    val res = LocalRssFetcher.fetch(f.url.ifBlank { f.id }, f.id, max, local.retryX404, ctx)
                    // Un flux qui échoue ne doit pas disparaître dans le silence : c'est
                    // ainsi qu'une URL enregistrée avec un caractère parasite restait invisible.
                    // L'adresse ne part pas dans le journal (jeton possible) : le journal des
                    // synchronisations, lui, garde l'identifiant pour l'écran d'état du flux.
                    val err = res.error
                    if (err != null) {
                        // Le détail (qui peut citer l'adresse) va au journal des synchronisations,
                        // avec l'identifiant du flux ; logcat reste générique.
                        android.util.Log.w("PressIA", "flux local en échec")
                        local.onError?.invoke(f.id, f.title.ifBlank { f.id }, err)
                    }
                    local.onFeed?.invoke(f.title.ifBlank { f.id }, done.incrementAndGet(), targets.size)
                    // Le titre du flux part **avant** ses articles : c'est lui qui remplace
                    // l'URL dans la provenance figée des articles à l'enregistrement.
                    res.title?.takeIf { it.isNotBlank() }?.let {
                        send(LocalBatch(emptyList(), mapOf(res.feedId to it)))
                    }
                    if (res.articles.isNotEmpty()) send(LocalBatch(res.articles, emptyMap()))
                }
            }
        }
    }

    override suspend fun markRead(token: String?, articleIds: List<String>) {}
    override suspend fun markUnread(token: String?, articleIds: List<String>) {}
    override suspend fun markAllRead(token: String?, feedIds: List<String>) {}
}

/**
 * Lot d'articles de flux locaux : des articles et les titres de flux annoncés avec eux.
 *
 * Le découpage en lots est ce qui borne la mémoire : le dépôt écrit chaque lot dès qu'il
 * arrive, au lieu d'attendre la liste complète (qui pouvait valoir des centaines de mégaoctets
 * de HTML).
 */
data class LocalBatch(
    val articles: List<ArticleEntity>,
    val feedTitles: Map<String, String> = emptyMap()
)
