// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
@file:OptIn(coil.annotation.ExperimentalCoilApi::class)

package com.pressia.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.room.Room
import androidx.room.withTransaction
import androidx.sqlite.db.SimpleSQLiteQuery
import com.pressia.BuildConfig
import com.pressia.data.local.*
import com.pressia.data.readability.Readability
import com.pressia.data.remote.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Préfixe des identifiants de dossiers fusionnés (voir [PressRepository.folders]) :
 * les flux et le drawer n'ont ainsi qu'un seul identifiant à manipuler par dossier affiché.
 */
const val MERGED_PREFIX = "merged:"

/** Taille d'une page de résultats de recherche (l'écran en charge une autre au défilement). */
const val SEARCH_PAGE = 200

/** Taille d'une page de la liste d'articles (le bas de liste en demande une de plus). */
const val STREAM_PAGE = 200

/**
 * Rétention des statistiques, en mois : les traces de lecture et d'extraction plus vieilles
 * partent au fil des synchros. Sans elle, les deux tables grossissaient indéfiniment (une ligne
 * par ouverture, à vie) et l'export « statistiques » avec elles. Trois ans couvrent largement
 * l'historique affiché ; la remise à zéro manuelle reste plus radicale.
 */
const val STATS_KEEP_MONTHS = 36

/** Nombre d'images lancées ensemble par la passe images (voir `syncImagesLocked`). */
private const val IMAGE_BATCH = 200

/**
 * Libellé des lectures rattachées à un flux qui n'existe plus (compte supprimé, désabonnement) :
 * leurs traces sont conservées pour que les statistiques ne repartent pas de zéro, et l'écran
 * Stats les regroupe sous ce nom faute de titre en base.
 */
private const val DELETED_FEED_LABEL = "Flux supprimé"

/**
 * Convertit le jeu de favoris choisi dans l'UI en valeur attendue par les requêtes de favoris.
 *
 * L'UI et la préférence historique parlent de « app » ; la base ne connaît que « starred ».
 * Sans cette conversion, « Favoris PressIA » retombait sur « aucun filtre » et l'écran
 * Favoris affichait tous les articles au lieu des seuls étoilés.
 */
fun favScopeArg(set: String): String = when (set) {
    "later", "later_ino", "later_fr" -> set
    "all" -> "all"
    // L'UI et la préférence historique parlent de « app » ; la base ne connaît que « starred ».
    "app", "starred" -> "starred"
    // "" = écran de flux ordinaire : aucun filtre de favori. Sans ce cas, la valeur retombait sur
    // "starred" et le flux de lecture n'affichait plus que les articles étoilés.
    else -> ""
}

/**
 * Vrai si une synchronisation finie à [lastMs] suffit encore : moins de [windowMin] minutes.
 * Fenêtre nulle ou négative (fréquence « manuelle ») : jamais frais, on synchronise dès que
 * l'option de lancement est active. Utilisée au lancement : une synchro récente suffit,
 * on ne refait pas le travail deux fois.
 */
fun isSyncFresh(lastMs: Long, nowMs: Long, windowMin: Int): Boolean =
    lastMs > 0L && windowMin > 0 && nowMs - lastMs < windowMin * 60_000L

/**
 * Toutes les sessions cloud sont-elles expirées, sans un flux local pour prendre le relais ?
 * Vrai : les étapes d'après la réception (images, « Read later », favicons) n'ont rien à
 * récupérer, la passe s'arrête là. Au moins un flux local, ou aucun compte cloud : faux
 * (les flux locaux se nourrissent sans compte).
 */
fun allSessionsDead(accountIds: List<String>, expiredIds: Set<String>, hasLocalFeeds: Boolean): Boolean =
    accountIds.isNotEmpty() && !hasLocalFeeds && accountIds.all { it in expiredIds }

/**
 * Rafraîchissement périodique des favicons : une passe complète par mois (30 jours). Les icônes
 * ne changent presque jamais, et un passage sur tous les abonnements à chaque synchronisation
 * coûtait des dizaines de requêtes pour rien.
 */
const val FAVICONS_REFRESH_MS = 30L * 24 * 60 * 60 * 1000

/**
 * Faut-il lancer une passe de favicons maintenant ? Réponse : première passe de l'appareil,
 * rafraîchissement mensuel, ou abonnement arrivé depuis la dernière passe (le cache vidé remet
 * aussi la passe à zéro, voir `clearImages`).
 *
 * Une icône absente n'est **pas** un déclencheur : un site qui n'en sert jamais relançait sinon
 * une passe complète tous les jours (visible à la fin de chaque synchro), alors que l'affichage
 * la réclame de lui-même à la première liste. « Actualiser favicons » la force.
 *
 * Sans aucun abonnement, jamais : il n'y a rien à récupérer. Pur et testé.
 */
fun faviconsDue(
    lastAt: Long,
    now: Long,
    previousIds: Set<String>,
    currentIds: Set<String>
): Boolean {
    if (currentIds.isEmpty()) return false
    if (lastAt <= 0L) return true
    if (now - lastAt >= FAVICONS_REFRESH_MS) return true
    return currentIds.any { it !in previousIds }
}

/** Découpe la liste d'identifiants de [Prefs.FAVICONS_FEEDS] (un par ligne). */
fun parseFaviconFeedIds(raw: String?): Set<String> =
    raw.orEmpty().split('\n').map { it.trim() }.filter { it.isNotBlank() }.toSet()

/**
 * Encode la liste d'identifiants de [Prefs.FAVICONS_FEEDS]. Une ligne par identifiant : les
 * identifiants d'abonnements cloud (`feedly#ab12:tech/x`) comme les URL de flux locaux peuvent
 * contenir des virgules, jamais un saut de ligne.
 */
fun encodeFaviconFeedIds(ids: Collection<String>): String =
    ids.map { it.trim() }.filter { it.isNotBlank() }.distinct().sorted().joinToString("\n")

/**
 * Début de la fenêtre d'historique à la connexion : 1 mois vaut exactement 31 jours
 * (fenêtre au-delà de laquelle Feedly passe en lu), 2 mois et plus sont calendaires
 * (même jour du mois). Zéro ou négatif = sans limite de temps (0 ms : aucun article
 * n'est plus vieux).
 */
fun historyCutoffMs(nowMs: Long, months: Int): Long {
    if (months <= 0) return 0L
    if (months == 1) return nowMs - 31L * 24 * 3600 * 1000
    val c = java.util.Calendar.getInstance()
    c.timeInMillis = nowMs
    c.add(java.util.Calendar.MONTH, -months)
    return c.timeInMillis
}

/**
 * Fenêtre serveur (`newerThan`) pour un historique de [months] mois et son [cutoffMs] :
 * 1 mois (31 jours fixes, le défaut rapide) part directement à Feedly, qui coupe côté
 * serveur au lieu de nous faire paginer jusqu'au cutoff. Au-delà, null : le filtre reste
 * client (sémantique serveur non validée pour les autres fenêtres). Pur, testé.
 */
fun historyNewerThan(months: Int, cutoffMs: Long): Long? = if (months == 1) cutoffMs else null

/**
 * Borne basse de la **tête** (le flux global demandé à chaque synchronisation) : ce qui a pu
 * changer depuis la dernière synchronisation, moins un jour de marge (article publié pendant la
 * passe précédente, fuseaux, horloges des serveurs), et jamais plus vieux que la fenêtre
 * d'historique. Le rattrapage flux par flux reste le filet : c'est lui qui remonte l'historique
 * manquant, avec sa propre borne ([historyNewerThan]).
 *
 * `null` = aucune borne : première synchronisation (rien de connu) ou fenêtre sans limite.
 * Demander « depuis un mois » à chaque passe ramenait 500 articles avec leur HTML pour rien.
 * Pur, testé.
 */
fun headNewerThan(
    lastSyncMs: Long?,
    cutoffMs: Long,
    marginMs: Long = 24L * 3600 * 1000
): Long? {
    if (lastSyncMs == null || lastSyncMs <= 0L) return cutoffMs.takeIf { it > 0L }
    val since = lastSyncMs - marginMs
    return if (cutoffMs > 0L) maxOf(since, cutoffMs) else since
}

/**
 * Article sorti de la fenêtre d'historique : plus vieux que [cutoffMs], et ni étoilé ni
 * « Read later » — la durée est « hors favoris ». Une date inconnue (0) n'expire jamais.
 *
 * C'est la règle de la **rétention** (voir `PressRepository.pruneArticles`, qui la reprend en
 * SQL sur toute la base) autant que du filtrage à l'entrée : `dao.expiredArticleIds` doit
 * rester d'accord avec ces conditions.
 */
fun beyondHistory(a: ArticleEntity, cutoffMs: Long): Boolean =
    cutoffMs > 0L && publishedMs(a.published) in 1 until cutoffMs && !a.starred && !a.laterSaved

/**
 * Ne garde que les articles dans la fenêtre d'historique — sauf déjà connus (contenu à
 * rafraîchir) ou marqués (favoris, « Read later » : la durée est « hors favoris », et la
 * taille les exempte de toute façon). Sans date (0), on garde : l'âge est inconnu, pas
 * dépassé. Fenêtre nulle (sans limite) : tout passe.
 */
fun withinHistory(
    articles: List<ArticleEntity>,
    cutoffMs: Long,
    known: Set<String>
): List<ArticleEntity> {
    if (cutoffMs <= 0L) return articles
    return articles.filter { a -> a.id in known || !beyondHistory(a, cutoffMs) }
}

/**
 * Octets formatés pour l'affichage (« 12,4 Mo », voir `cacheInfo`) : un seul formatage pour
 * le total et le détail, sinon « 17,3 Mo » et « 17.3 Mo » coexisteraient selon l'écran.
 */
fun formatCacheBytes(b: Long): String {
    if (b < 1024) return "$b o"
    val kb = b / 1024.0
    if (kb < 1024) return String.format(java.util.Locale.FRANCE, "%.1f Ko", kb)
    return String.format(java.util.Locale.FRANCE, "%.1f Mo", kb / 1024.0)
}

/**
 * Flux d'un compte sans aucun article : jamais approvisionnés (le global ne couvre que les
 * flux déjà connus au moment de la connexion). Vide quand le compte n'a encore aucun
 * article du tout — c'est alors l'approvisionnement global qui s'en charge, pas encore passé.
 */
fun discoverFeeds(subIds: List<String>, knownIds: Set<String>): List<String> =
    if (subIds.any { it in knownIds }) subIds.filter { it !in knownIds } else emptyList()

/**
 * Flux désabonnés côté compte : présents avant, absents après. Leurs articles partent avec
 * eux (voir syncAccount) — sinon ils survivraient comme orphelins visibles partout.
 */
fun removedFeeds(before: Set<String>, after: Set<String>): Set<String> = before - after

/**
 * Découpe la file montante en segments de lignes **consécutives** de même sorte, dans l'ordre
 * de la file (`createdAt`, voir `pendingSync`) : `pushQueue` pousse chaque segment en un appel,
 * en respectant la chronologie.
 *
 * Ne jamais regrouper par sorte sur toute la file : l'ordre des actions d'un même article
 * (ou d'un `markAllRead` face aux `unread` d'une annulation) serait inversé, et le serveur
 * finirait sur l'état le plus ancien. Les lignes « star » / « unstar » d'anciennes versions
 * sont écartées (état local : rien à pousser, juste à vider).
 */
fun syncActionRuns(actions: List<SyncActionEntity>): List<List<SyncActionEntity>> {
    val runs = mutableListOf<MutableList<SyncActionEntity>>()
    actions.filter { it.kind != "star" && it.kind != "unstar" }.forEach { a ->
        val last = runs.lastOrNull()
        if (last != null && last.first().kind == a.kind) last.add(a) else runs.add(mutableListOf(a))
    }
    return runs
}

/**
 * Lignes à jeter parce que **défaites avant d'être parties** : une annulation enfile un
 * `unread` après le `read` qu'elle annule ; tant que le `read` est encore en file, le serveur
 * n'a jamais vu le « lu » — inutile de l'envoyer puis de le défaire. On retire donc les deux
 * (le `read` et son `unread`), et les envois restants sont ceux des lectures **déjà** parties.
 *
 * [page] est la page de file sur le point d'être poussée, [queued] toute la file lue/non-lue
 * (l'`unread` peut être sur une autre page). Un `unread` antérieur au `read` (marquage non-lu
 * puis lu) ne défait rien : il reste, et la chronologie garde le dernier état.
 */
fun undoneReadRows(page: List<QueuedAction>, queued: List<QueuedAction>): Set<Long> {
    val unreads = queued.filter { it.kind == "unread" }.groupBy { it.articleId }
    val drop = mutableSetOf<Long>()
    page.filter { it.kind == "read" }.forEach { read ->
        val undo = unreads[read.articleId]?.firstOrNull { it.createdAt >= read.createdAt }
        if (undo != null) {
            drop += read.rowId
            drop += undo.rowId
        }
    }
    return drop
}

/**
 * Découpe des identifiants en paquets dont la **somme du HTML** reste sous [budget]
 * caractères. Un paquet fixe de 200 lignes de 300 Ko dépassait la fenêtre de curseur
 * Android (~2 Mo) et faisait échouer la requête entière. Pure et testée.
 */
internal fun chunkByHtmlSize(
    items: List<Pair<String, Int>>,
    budget: Int = 250_000
): List<List<String>> {
    val out = ArrayList<List<String>>()
    var cur = ArrayList<String>()
    var used = 0
    for ((id, size) in items) {
        val s = size.coerceAtLeast(0)
        if (cur.isNotEmpty() && used + s > budget) {
            out += cur
            cur = ArrayList()
            used = 0
        }
        cur += id
        used += s
    }
    if (cur.isNotEmpty()) out += cur
    return out
}

/**
 * Résultat de l'ajout d'un flux, local ou chez un compte.
 *
 * [AlreadyExists] évite deux dégâts de l'ancien `upsert` : le flux était rangé dans le
 * dossier demandé (déplacé au passage) et sa première synchronisation était relancée en
 * entier, alors que rien ne manquait. [Refused] : le compte a refusé l'abonnement, rien n'a
 * bougé.
 */
sealed interface FeedAdd {
    data class Added(val id: String) : FeedAdd
    data object AlreadyExists : FeedAdd
    data object InvalidUrl : FeedAdd
    data object Refused : FeedAdd
}

/** Compte rendu d'un import OPML : ce qui est entré, ce qui était déjà là, ce qui a été refusé. */
data class OpmlImport(
    val added: Int,
    val existing: Int,
    val invalid: Int,
    val folders: Int
)

/**
 * Cibles d'un segment de « tout marquer lu » : les flux listés, et/ou tout le compte.
 *
 * Une ligne **sans flux** (`feedId` nul ou vide) est un « tout le compte » (vue « Tous les
 * articles »), pas une ligne à jeter : c'est justement ce que l'ancien vidage faisait, si bien
 * que le marquage global n'atteignait jamais le serveur et que la synchro suivante rouvrait
 * les articles.
 */
data class MarkAllReadPush(
    val feedIds: List<String>,
    val global: Boolean,
    /**
     * Compte **seul** visé par la ligne (marquage global éclaté en une ligne par compte,
     * voir `markAllReadRows`). `null` pour une ligne globale ou par flux.
     */
    val accountId: String? = null
) {
    /**
     * Rien à pousser : la ligne ne vise ni un flux, ni un compte, ni l'ensemble des comptes.
     *
     * Une ligne **par compte** n'a pas de flux, mais elle a une cible : elle n'est donc pas
     * « vide ». Sans cette distinction, la ligne était retirée de la file sans jamais être
     * poussée, et le compte ne recevait pas le marquage.
     */
    val nothing: Boolean get() = feedIds.isEmpty() && !global && accountId == null
}

/**
 * Lecture d'un segment de file « markAllRead ».
 *
 * Une ligne dont le `feedId` est un **identifiant de compte** vise ce compte seul : c'est la
 * forme éclatée d'un marquage global (voir `markAllReadRows`). La poussée groupe les lignes
 * **par compte** avant de les découper en segments (voir `pushPage`) : un tel segment ne
 * contient donc qu'une ligne, et son `feedId` est l'identifiant du compte.
 *
 * [accountIds] est l'ensemble des identifiants de compte connus : sans lui, un `feedId` qui
 * serait un flux ne pourrait pas être distingué d'un identifiant de compte.
 */
fun markAllReadPush(
    rows: List<SyncActionEntity>,
    accountIds: Set<String> = emptySet()
): MarkAllReadPush {
    val scoped = rows.firstOrNull { it.feedId != null && it.feedId in accountIds }?.feedId
    val feedIds = rows.mapNotNull { it.feedId?.takeIf { it.isNotBlank() && it != scoped } }.distinct()
    return MarkAllReadPush(
        feedIds = feedIds,
        global = rows.any { it.feedId.isNullOrBlank() },
        accountId = scoped
    )
}

/**
 * Lignes de file d'un « tout marquer lu ».
 *
 * Un marquage **global** (vue « Tous les articles ») est éclaté en **une ligne par compte** :
 * chaque compte reçoit la sienne, servie et retirée indépendamment. Une ligne unique pour
 * tous les comptes était retirée dès que l'un d'eux avait répondu — un compte à session
 * expirée n'apprenait jamais le marquage, et la réconciliation rouvrait à sa reconnexion
 * tous les articles que l'utilisateur venait de marquer lus.
 *
 * La ligne porte l'identifiant du compte dans `feedId` (convention déjà employée par les
 * actions « Read later » d'un flux non suivi, voir `accountFor`) : `markAllReadPush` la lit
 * alors comme un flux, d'où le traitement à part dans la branche « markAllRead » de la
 * poussée.
 *
 * Pure et testée : sans compte cloud, la ligne globale reste **une seule ligne** (elle ne
 * visait que des flux locaux, dont l'état de lecture est local).
 */
fun markAllReadRows(feedIds: List<String>, accountIds: List<String>): List<SyncActionEntity> {
    if (feedIds.isNotEmpty())
        return feedIds.map { SyncActionEntity(articleId = "", feedId = it, kind = "markAllRead") }
    if (accountIds.isEmpty())
        return listOf(SyncActionEntity(articleId = "", kind = "markAllRead"))
    return accountIds.map { SyncActionEntity(articleId = "", feedId = it, kind = "markAllRead") }
}

/** Nombre de lignes de file à partir duquel un marquage groupé affiche la barre du bas. */
private const val PUSH_BAR_MIN = 10

/**
 * Le serveur refuse-t-il cette ligne **définitivement** ?
 *
 * Seul un refus 4xx explicite (identifiant inconnu, argument invalide) ne réussira jamais : la
 * ligne est alors jetée tout de suite, sans compteur d'essais — la garder la ferait repasser à
 * chaque synchronisation et bloquerait les suivantes (`pushQueue` s'arrête quand plus rien ne
 * part). Tout le reste est **transitoire** et la ligne reste en file : réseau (`IOException`),
 * quota (429), session expirée (401/403) et panne serveur (5xx).
 */
internal fun queueRefusalIsPermanent(e: Throwable, rateLimited: Boolean): Boolean {
    if (rateLimited || e is java.io.IOException || isAuthFailure(e)) return false
    var c: Throwable? = e
    while (c != null) {
        // 408 = délai côté serveur : transitoire, comme un délai réseau.
        if (c is retrofit2.HttpException) return c.code() in 400..499 && c.code() != 408
        val next = c.cause
        if (next == null || next === c) break
        c = next
    }
    // Pas de réponse HTTP : une erreur de décodage ou un invariant cassé ne se répare pas en
    // réessayant.
    return true
}

/**
 * Compte qui **garde** le flux après un désabonnement partiel : le premier des [followers] qui
 * n'est pas dans [removed], ou null quand tous ont été retirés (la ligne et ses articles partent
 * alors). Pur : la décision du dépôt s'y ramène, le dialogue de l'écran ne fait que la nourrir.
 */
internal fun feedSurvivor(followers: List<PressRepository.FeedFollower>, removed: Set<String>): String? =
    followers.firstOrNull { it.accountId !in removed }?.accountId

/**
 * Abonnés retenus pour un désabonnement : ceux que les comptes ont **confirmés**, plus, quand un
 * compte n'a pas pu être interrogé ([failed]), le compte **propriétaire** de la ligne locale — le
 * laisser de côté l'oublierait chez lui et le flux reviendrait à la synchro suivante. Un compte
 * dont la réponse est arrivée n'est jamais supposé abonné : l'inventer affichait un « suivi par
 * plusieurs comptes » fantôme, et le retrait des vrais comptes échouait ensuite sur le fantôme,
 * si bien que rien n'était supprimé. Pur, testé.
 */
internal fun followersOf(
    confirmed: List<PressRepository.FeedFollower>,
    failed: Set<String>,
    owner: String?,
    feedId: String
): List<PressRepository.FeedFollower> =
    if (failed.isEmpty() || owner == null || confirmed.any { it.accountId == owner }) confirmed
    else confirmed + PressRepository.FeedFollower(owner, feedId)

/** Que faire d'un flux qui a disparu chez un compte, selon les autres comptes ? */
sealed interface FeedKeeper {
    /** Un compte suit encore le flux de façon **certaine** : la ligne lui est confiée. */
    data class Account(val accountId: String) : FeedKeeper
    /** Au moins un compte n'a pas pu être interrogé : garder la ligne, réessayer plus tard. */
    data object Unknown : FeedKeeper
    /** Tous les comptes ont répondu : plus personne ne suit le flux. */
    data object Delete : FeedKeeper
}

/**
 * Décision pour un flux désabonné : un **suivi connu** l'emporte, une vérification
 * impossible impose de garder (surtout pas de supprimer les articles et les étoiles locales
 * d'un flux qu'un compte suit peut-être encore), et sinon la ligne part. Pur, testé.
 *
 * [followers] = (identifiant du compte, suit-il ce flux ? — null quand l'appel a échoué).
 */
internal fun feedKeeper(followers: List<Pair<String, Boolean?>>): FeedKeeper {
    followers.firstOrNull { it.second == true }?.let { return FeedKeeper.Account(it.first) }
    return if (followers.any { it.second == null }) FeedKeeper.Unknown else FeedKeeper.Delete
}

/**
 * Avancement d'un marquage groupé qui part **article par article** vers le compte ([done] sur
 * [total]) : la barre du bas le montre. Voir `PressRepository.bulkProgress`.
 */
data class BulkProgress(val done: Int, val total: Int)


/**
 * Comptes cloud servis par le marquage « tout le compte » d'un segment.
 *
 * Une ligne **sans flux** vaut pour **tous** les comptes cloud, pas seulement celui de la ligne :
 * rattachée au premier, elle laissait les articles des autres non lus côté serveur, que la
 * réconciliation suivante rouvrait localement. Pur (aucun réseau), testé.
 *
 * Une ligne **par compte** (identifiant du compte dans `feedId`, voir `markAllReadRows`) ne
 * vise que ce compte — même expiré : la ligne attend sa reconnexion.
 */
fun markAllReadTargets(
    push: MarkAllReadPush,
    accounts: List<CloudAccount>,
    expiredIds: Set<String> = emptySet()
): List<CloudAccount> {
    push.accountId?.let { id ->
        return accounts.filter { it.id == id }
    }
    return if (push.global) accounts.filterNot { it.id in expiredIds } else emptyList()
}

/**
 * Destination d'une étoile posée sur un article : le **service** qui porte le marquage et la
 * **route** d'envoi (le flux quand il appartient à ce compte, sinon l'identifiant du compte —
 * seul moyen pour `accountFor` de savoir à qui l'action s'adresse). `null` = étoile locale
 * (flux RSS, ou compte sans « Read later »).
 *
 * Pure et testée : c'est la décision de `setStarred`, réutilisée par l'application des règles
 * en lot (`starArticles`).
 */
data class StarTarget(val route: String, val service: String)

fun starTargetFor(
    feedId: String,
    feedOwner: String?,
    laterSaved: Boolean,
    laterProvider: String,
    accounts: List<CloudAccount>
): StarTarget? {
    val target = laterActionTarget(feedOwner, laterSaved, laterProvider, accounts) ?: return null
    if (!providerUsesSaved(target.id)) return null
    val ownerAccount = feedOwner?.let { o -> accounts.firstOrNull { sameAccount(it.id, o) } }
    val route = if (ownerAccount?.id == target.id) feedId else target.id
    return StarTarget(route, providerBase(target.id))
}

/**
 * Flux sous-approvisionnés à rattraper : le compte dit plus de non-lus que le local n'en
 * connaît, alors que le flux n'a pas atteint son quota (il reste de la place pour
 * l'historique manquant). Un flux au quota est exclu : la taille supprime au-delà du
 * quota de toute façon, le rattrapage n'y changerait rien.
 * Les flux déjà couverts par la découverte ([discoverFeeds]) sont exclus par l'appelant.
 */
fun laggingFeeds(
    serverUnread: Map<String, Int>,
    localUnread: Map<String, Int>,
    quota: Map<String, Int>,
    keep: Int
): List<String> = serverUnread
    .filter { (id, count) -> count > (localUnread[id] ?: 0) && (quota[id] ?: 0) < keep }
    .keys.toList()

/**
 * Flux saturé : le quota est atteint et la page n'apporte rien à rafraîchir — inutile
 * d'aller chercher plus vieux, tout serait jeté. Un flux jamais rempli ou dont la page
 * recroise du connu continue (rafraîchissement du contenu).
 */
fun feedSaturated(count: Int, keep: Int, hasKnown: Boolean): Boolean =
    count >= keep && !hasKnown

/**
 * Ne garde que les articles à insérer sans dépasser le quota par flux : au-delà de [keep]
 * articles comptés pour un flux, les suivants sont sautés (la taille les supprimerait de
 * toute façon). Les compteurs [counts] (issus de [PressDao.quotaCounts]) sont incrémentés
 * au fil de l'acceptation ; les articles déjà connus ou marqués (favoris, « Read later »)
 * passent toujours — les connus pour rafraîchir leur contenu, les marqués car la taille
 * les exempte de toute façon.
 */
fun capByQuota(
    articles: List<ArticleEntity>,
    counts: MutableMap<String, Int>,
    known: Set<String>,
    keep: Int
): List<ArticleEntity> = articles.filter { a ->
    if (a.id in known || a.starred || a.laterSaved) true
    else {
        // `compute` : plusieurs flux sont provisionnés en parallèle, une lecture puis une
        // écriture en deux temps laissait perdre des incréments (table concurrente).
        var accepted = false
        counts.compute(a.feedId) { _, current ->
            val v = current ?: 0
            if (v < keep) {
                accepted = true
                v + 1
            } else v
        }
        accepted
    }
}

/**
 * Ordre d'une liste de flux après un déplacement d'une place : [all] dans l'ordre en base,
 * [visible] dans l'ordre de l'écran (le filtre « sans non-lus » en cache une partie), le flux
 * prenant la place de son voisin **visible**. Rend `null` quand il n'y a rien à faire (flux
 * absent, ou bout de liste atteint).
 */
fun movedFeedOrder(
    all: List<String>, feedId: String, delta: Int, visible: List<String>
): List<String>? {
    val index = all.indexOf(feedId)
    val from = visible.indexOf(feedId)
    val to = from + delta
    if (index < 0 || from < 0 || to !in visible.indices) return null
    val moved = all.toMutableList()
    val item = moved.removeAt(index)
    val anchor = moved.indexOf(visible[to])
    if (anchor < 0) return null
    moved.add(if (delta > 0) anchor + 1 else anchor, item)
    return moved
}

/**
 * Ordre des identifiants de dossiers après un déplacement d'une place dans la liste affichée :
 * [groups] porte, pour chaque dossier affiché, ses identifiants réels (plusieurs quand il fusionne
 * les dossiers homonymes de deux comptes), aplatis dans l'ordre voulu. Rend `null` quand il n'y a
 * rien à faire (bout de liste).
 */
fun movedFolderOrder(groups: List<List<String>>, from: Int, delta: Int): List<String>? {
    val to = from + delta
    if (from !in groups.indices || to !in groups.indices) return null
    val moved = groups.toMutableList()
    moved.add(to, moved.removeAt(from))
    return moved.flatten()
}

/**
 * Repository offline-first façon Press :
 * - lecture depuis Room (hors-ligne OK)
 * - sync descendante : cloud/RSS → Room (limitée par taille max)
 * - sync montante : file sync_queue poussée au retour réseau (lu/star)
 */
class PressRepository(
    private val ctx: Context,
    val db: PressDatabase,
    val prefs: Prefs,
    private val feedly: FeedProvider = FeedlyProvider(),
    private val inoreader: InoreaderProvider = InoreaderProvider(),
    private val freshrss: FreshRssProvider = FreshRssProvider(),
    private val local: LocalProvider = LocalProvider()
) {
    /** Contexte applicatif. */
    val appCtx: Context get() = ctx.applicationContext
    private val dao get() = db.dao()

    /**
     * Branchement du renouvellement du jeton Inoreader.
     *
     * Le provider sait qu'il doit renouveler (il voit le 401), mais c'est le dépôt qui
     * détient le jeton de renouvellement — il est dans le registre des comptes, avec le
     * compte. D'où ce raccord : le dépôt est le seul à savoir où le lire et où le
     * réécrire.
     */
    init {
        inoreader.renewToken = { expired -> renewInoreaderToken(expired) }
    }

    /**
     * Verrou partagé de synchronisation (bouton, lancement : même processus,
     * donc un Mutex suffit). Une seule synchro effective à la fois : les déclenchements
     * concurrents s'exécutent en file, et chacun revérifie la fraîcheur une fois le verrou
     * acquis — le second constate que le premier vient de synchroniser et saute son tour.
     */
    private val syncMutex = Mutex()
    /**
     * Sérialise la lecture puis l'écriture des articles entre `storeArticles` et les gestes de
     * l'utilisateur : la relève des drapeaux (`flagsOf`) et l'upsert ne sont pas atomiques, et un
     * lu/étoile posé entre les deux était écrasé par la ligne reconstruite d'avant — définitif
     * pour un flux local, qu'aucun serveur ne rétablit.
     */
    private val articlesMutex = Mutex()
    /** Sérialise la mise à jour des empreintes (lecture-modification-écriture d'une map JSON). */
    private val hashMutex = Mutex()
    /** Idem pour la table des sessions expirées (comptes synchronisés en parallèle). */
    private val expiredMutex = Mutex()
    /**
     * Verrou de la passe images. Deux passes se chevauchaient à chaque synchro — le pipeline en
     * lance une et le tableau « Read later », exécuté en parallèle, en relançait une de son côté :
     * les deux lisaient la même liste d'articles et téléchargeaient deux fois les mêmes images.
     * La seconde ne trouve plus rien à faire une fois la première finie (les articles marqués
     * sont déjà sortis de la file), elle rend donc 0 aussitôt.
     */
    private val imagesMutex = Mutex()
    /**
     * Verrou de la file montante. `pushQueue` part de sept endroits (lecture d'un article,
     * étoile, « tout marquer lu », marquages à l'unité et leurs annulations, pipeline, synchro
     * de connexion) et seuls les deux derniers tiennent [syncMutex] : deux appels qui se
     * chevauchaient relisaient la **même** page de file (la lecture précède la poussée, qui
     * dure un aller-retour réseau) et poussaient deux fois les mêmes lignes, chacun annonçant
     * le total de la file dans le log (« file: N lignes poussées », N compté deux fois).
     * Un verrou dédié, et non [syncMutex] : `syncPipeline` le détient déjà quand il appelle
     * `pushQueue`, un Mutex n'étant pas réentrant, ce serait un interblocage.
     */
    private val pushMutex = Mutex()
    /**
     * Une action utilisateur a demandé une poussée pendant qu'une passe tient [pushMutex] :
     * la passe en cours repassera la file **une fois** de plus à la fin, au lieu de laisser
     * chaque action lancer sa propre passe (voir `schedulePush`).
     *
     * Un `Channel` confluent et non un drapeau : avec un drapeau, l'appelant qui posait
     * `true` pendant que la passe consommait le sien repartait sans être Remembered — la
     * ligne restait en file jusqu'à la synchro suivante. Le canal conserve la demande.
     */
    private val pushAgain = kotlinx.coroutines.channels.Channel<Unit>(Channel.CONFLATED)
    /**
     * Verrou du registre des comptes ([Prefs.ACCOUNTS]) : toute écriture est une
     * lecture-modification-écriture (reconnexion, renouvellement de jeton, suppression), et
     * deux séquences qui se chevauchent perdent la première — un compte ajouté pendant un
     * renouvellement disparaissait du registre. Même motif que [hashMutex] et [expiredMutex].
     */
    private val accountMutex = Mutex()
    /**
     * Verrou du renouvellement Inoreader : la synchro lance plusieurs appels en parallèle, et
     * sur un jeton expiré chacun reçoit un 401. Sans ce verrou, ils renouvelaient tous avec le
     * même jeton de rafraîchissement — le premier renouvellement invalidait les suivants.
     */
    private val renewMutex = Mutex()
    /** Jeton neuf déjà obtenu pour un jeton expiré (les 401 parallèles le réutilisent). */
    private val renewedTokens = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, String>>()

    suspend fun <T> withSyncLock(block: suspend () -> T): T = syncMutex.withLock { block() }
    /**
     * Variante non bloquante : exécute [block] sous verrou, ou rend null sans attendre si une
     * synchro est déjà en cours (le déclenchement manuel est alors annulé, pas mis en queue).
     */
    suspend fun <T> tryWithSyncLock(block: suspend () -> T): T? {
        if (!syncMutex.tryLock()) return null
        try { return block() } finally { syncMutex.unlock() }
    }

    // ----- Comptes -----

    /**
     * Remplace le jeton d'un compte connecté, **en place**.
     *
     * Le compte garde son identité — son `id`, donc ses dossiers, ses abonnements et ses
     * articles (ils sont rattachés à cet identifiant) : seul le jeton change, comme lors
     * d'une reconnexion.
     *
     * Le nouveau jeton est vérifié auprès du service avant d'être écrit : refusé s'il
     * n'est pas accepté, et refusé aussi s'il appartient à un **autre** utilisateur — un
     * jeton valide mais étranger ne doit pas s'emparer des données du compte.
     *
     * Renvoie le libellé du profil vérifié, ou null si le jeton a été refusé.
     */
    /**
     * Les identifiants d'application publiés sont-ils acceptés pour ce compte ? Un vrai appel
     * de profil, **sans réécrire le jeton** (une connexion OAuth peut le renouveler au passage ;
     * `replaceAccountToken` réécrirait l'ancien par-dessus). Sert avant d'enregistrer un
     * App ID/Key Inoreader : il est global à tous les comptes du service.
     */
    suspend fun probeAccount(accountId: String): Boolean = withContext(Dispatchers.IO) {
        val account = cloudAccounts().firstOrNull { it.id == accountId } ?: return@withContext false
        runCatching { providerFor(account.provider).profile(account.token) }.getOrNull() != null
    }

    suspend fun replaceAccountToken(accountId: String, token: String): String? =
        withContext(Dispatchers.IO) {
            val account = cloudAccounts().firstOrNull { it.id == accountId } ?: return@withContext null
            val p = providerFor(account.service)
            val newUserId = runCatching { p.userId(token) }.getOrNull().orEmpty()
            if (newUserId.isBlank()) return@withContext null          // jeton refusé
            if (account.userId.isNotBlank() && newUserId != account.userId) return@withContext null
            // `userId` vide (l'appel profil avait échoué à la connexion) ne dispense pas de la
            // garde : un jeton qui est déjà celui d'un **autre** compte du service est refusé.
            if (cloudAccounts().any {
                    it.id != accountId && it.service == account.service && it.userId == newUserId
                }) return@withContext null
            accountMutex.withLock {
            // Les deux lectures se font sous le verrou : un renouvellement de jeton concurrent
            // (même mutex) serait sinon écrasé par la liste lue juste avant.
            val accounts = cloudAccounts().toMutableList()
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
            prefs.set(Prefs.ACCOUNTS, AccountStore.encode(accounts))
            // Le miroir historique (TOKEN/PROVIDER) suit le premier compte du registre.
            mirrorLegacyAccount(accounts)
            }
            // Le jeton vient d'être validé : l'alerte « session expirée » n'a plus lieu d'être,
            // même si la prochaine synchro n'a pas encore eu lieu.
            clearAccountExpired(accountId)
            runCatching { p.profile(token) }.getOrNull()?.takeIf { it.isNotBlank() }
        }

    /**
     * Tous les comptes externes connectés. L'ancien couple [Prefs.PROVIDER] / [Prefs.TOKEN] est
     * repris tel quel au premier lancement : un utilisateur déjà connecté ne perd donc rien et se
     * retrouve avec un registre contenant son compte.
     */
    suspend fun cloudAccounts(): List<CloudAccount> {
        val stored = AccountStore.parse(prefs.data.first()[Prefs.ACCOUNTS])
        if (stored.isNotEmpty()) return stored
        val data = prefs.data.first()
        val provider = data[Prefs.PROVIDER] ?: LOCAL_PROVIDER
        val token = data[Prefs.TOKEN]?.takeIf { it.isNotBlank() }
        if (provider == LOCAL_PROVIDER || token == null) return emptyList()
        return listOf(CloudAccount(accountIdOf(provider, token), provider, token))
    }

    /**
     * Reprend l'ancien couple [Prefs.PROVIDER] / [Prefs.TOKEN] dans le registre, une fois pour
     * toutes. Sans cette écriture, le compte d'un utilisateur déjà connecté resterait invisible
     * dans l'écran Comptes : le registre est vide et le repli de [cloudAccounts] ne sert qu'au
     * bon fonctionnement interne.
     */
    suspend fun migrateLegacyAccount() = accountMutex.withLock {
        val data = prefs.data.first()
        if (!data[Prefs.ACCOUNTS].isNullOrBlank()) return@withLock
        val provider = data[Prefs.PROVIDER] ?: return@withLock
        val token = data[Prefs.TOKEN]?.takeIf { it.isNotBlank() } ?: return@withLock
        if (isLocalProvider(provider)) return@withLock
        val account = CloudAccount(accountIdOf(provider, token), provider, token)
        prefs.set(Prefs.ACCOUNTS, AccountStore.encode(listOf(account)))
    }

    /**
     * Enregistre (ou met à jour) un compte et en fait le compte actif. Une reconnexion du
     * même utilisateur (nouveau jeton) remplace le jeton sur place au lieu d'ajouter une
     * seconde ligne : deux fois le même compte est interdit (dossiers et flux dupliqués).
     *
     * [refreshToken] est le jeton de renouvellement OAuth : il accompagne le compte dans le
     * registre. C'est lui qui permet de renouveler un jeton d'accès expiré sans refaire la
     * connexion — sans lui, le compte meurt à l'expiration.
     */
    suspend fun addAccount(
        service: String,
        token: String,
        name: String = "",
        refreshToken: String = ""
    ): CloudAccount = withContext(Dispatchers.IO) {
        val svc = service.lowercase()
        val p = providerFor(svc)
        val userId = runCatching { p.userId(token) }.getOrDefault("")
        accountMutex.withLock {
        var accounts = cloudAccounts()
        // Comptes préexistants sans identifiant distant (versions antérieures) : une seule
        // résolution chacun, persistée — sinon chaque reconnexion recréerait un doublon
        // que le rapprochement ne verrait pas.
        accounts.filter { it.service == svc && it.userId.isBlank() }.forEach { acc ->
            runCatching { p.userId(acc.token) }.getOrNull()?.takeIf { it.isNotBlank() }?.let { uid ->
                accounts = accounts.map { if (it.id == acc.id) it.copy(userId = uid) else it }
            }
        }
        accounts = AccountStore.refreshToken(accounts, service, token, name, userId, refreshToken)
        val account = accounts.first { it.token == token && it.service == svc }
        prefs.set(Prefs.ACCOUNTS, AccountStore.encode(accounts))
        mirrorLegacyAccount(accounts)
        // Une reconnexion du même service lève l'alerte des anciens jetons : l'utilisateur a
        // déjà agi, inutile de continuer à lui demander.
        clearExpiredOfService(service)
        account
        }
    }

    /**
     * Renouvelle le jeton d'accès d'un compte Inoreader expiré.
     *
     * Le jeton d'accès OAuth expire vite (de l'ordre de l'heure chez Inoreader) : sans le
     * jeton de renouvellement, chaque lecture de compte se heurterait à un 401 et le compte
     * serait déclaré « session expirée » alors qu'un simple renouvellement le ranime. Le
     * jeton de renouvellement accompagne le compte dans le registre — d'où sa lecture ici.
     *
     * Renvoie le jeton neuf, ou null si le renouvellement est impossible (aucun jeton de
     * renouvellement enregistré, ou renouvellement refusé par Inoreader).
     */
    suspend fun renewInoreaderToken(expiredToken: String): String? = withContext(Dispatchers.IO) {
        if (expiredToken.isBlank()) return@withContext null
        renewMutex.withLock {
            // Un autre appel a pu renouveler pendant l'attente du verrou : son jeton est prêt.
            renewedTokens[expiredToken]?.let { (at, fresh) ->
                if (System.currentTimeMillis() - at < 10 * 60_000L) return@withLock fresh
                renewedTokens.remove(expiredToken)
            }
            val account = cloudAccounts().firstOrNull {
                it.service == "inoreader" && it.token == expiredToken && it.refreshToken.isNotBlank()
            } ?: return@withLock null
            val d = prefs.data.first()
            val appId = d[Prefs.INOREADER_APP_ID]?.takeIf { it.isNotBlank() } ?: BuildConfig.INOREADER_APP_ID
            val appKey = d[Prefs.INOREADER_APP_KEY]?.takeIf { it.isNotBlank() } ?: BuildConfig.INOREADER_APP_KEY
            if (appId.isBlank() || appKey.isBlank()) return@withLock null
            val tokens = OAuth.inoreaderRefresh(account.refreshToken, appId, appKey) ?: return@withLock null
            // Le compte garde son identité : seul le jeton change, ses dossiers et ses articles
            // suivent. Le miroir historique (TOKEN) est remis à jour si le compte est actif.
            var stored = false
            accountMutex.withLock {
                val accounts = cloudAccounts().toMutableList()
                val idx = accounts.indexOfFirst { it.id == account.id }
                if (idx >= 0) {
                    accounts[idx] = accounts[idx].copy(
                        token = tokens.access,
                        // Sans nouveau jeton de renouvellement, on garde l'ancien (RFC 6749 §6 :
                        // il reste valable) — `OAuth.inoreaderRefresh` comble déjà le vide par le
                        // jeton envoyé.
                        refreshToken = tokens.refresh
                    )
                    prefs.set(Prefs.ACCOUNTS, AccountStore.encode(accounts))
                    // Le miroir historique (PROVIDER/TOKEN) suit le premier compte du registre.
                    mirrorLegacyAccount(accounts)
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

    /**
     * Supprime un compte : ses dossiers, ses flux et les articles mis en cache disparaissent.
     * Les autres comptes — y compris un compte du même service — n'en pâtissent pas.
     *
     * Ordre voulu : registre, base, préférences, fichiers. Les suppressions SQL sont rapides ;
     * le ménage des fichiers est lent (milliers de miniatures) et passe en dernier pour
     * qu'une interruption ne laisse que des fichiers orphelins (inoffensifs, repris par le
     * prochain nettoyage) au lieu d'abonnements fantômes. Le cache Coil (favicons, images
     * plein format des articles) part aussi : sans cela « Cache utilisé » restait
     * plein de Mo orphelins après la déconnexion. Idem pour la file de sync du compte :
     * sans flux, ses actions partiraient chez un compte survivant, en pure perte.
     * Les préférences héritées suivent,
     * et c'est indispensable : [Prefs.TOKEN] est le repli de [cloudAccounts] quand le registre
     * est vide. Un jeton laissé en place après la suppression ferait réapparaître le compte
     * supprimé à la prochaine lecture ; à l'inverse, [Prefs.PROVIDER] pouvait désigner un
     * service alors que [Prefs.TOKEN] appartenait encore à l'ancien compte.
     */
    suspend fun deleteAccount(accountId: String) = withContext(Dispatchers.IO) {
        accountMutex.withLock {
            val accounts = cloudAccounts().filterNot { it.id == accountId }
            // Le repli de [cloudAccounts] passe par TOKEN/PROVIDER quand le registre est vide :
            // ils s'effacent **avant** lui, sinon une coupure entre les deux ferait
            // réapparaître le compte supprimé.
            if (accounts.isEmpty()) {
                prefs.set(Prefs.PROVIDER, LOCAL_PROVIDER)
                prefs.set(Prefs.TOKEN, "")
            }
            prefs.set(Prefs.ACCOUNTS, AccountStore.encode(accounts))
        }
        clearAccountExpired(accountId)
        // Flux du compte **avant** toute réaffectation : leur file montante doit partir avec
        // eux. Après, les lignes confiées à un survivant ne sont plus retrouvées, et leurs
        // actions (lues, étoiles) partaient vers un compte qui ne connaît pas ces articles.
        val feedsBefore = dao.subscriptions().filter { it.provider == accountId }.map { it.id }
        // Un flux peut être partagé avec un autre compte du même service (une seule ligne,
        // possédée par le premier synchronisé) : l'effacer emporterait ses articles et ses
        // étoiles locales, que le jumeau suit toujours. On réaffecte la ligne au survivant ;
        // sa propre synchro la retirera s'il ne suit plus le flux.
        val survivor = cloudAccounts().firstOrNull {
            it.service == providerBase(accountId) && it.id != accountId
        }
        if (survivor != null) {
            dao.reassignSubscriptions(accountId, survivor.id)
        } else {
            // Même identifiant de flux chez deux services (`feed/<url>`) : un flux du compte
            // supprimé peut être suivi par un compte d'un **autre** service. L'effacer
            // emporterait ses articles et ses étoiles locales alors que l'autre le suit
            // toujours ; la ligne est confiée à ce compte, dont la passe retirera le flux s'il
            // ne le suit plus.
            val rows = dao.subscriptions().filter { it.provider == accountId }
            if (rows.isNotEmpty()) {
                // Une lecture des abonnements par autre compte : action rare, autant la faire
                // une fois pour tous les flux du compte supprimé.
                val followed = cloudAccounts().filter { it.id != accountId }.map { acc ->
                    acc.id to runCatching {
                        providerFor(acc.provider).subscriptions(acc.token)
                            .mapTo(HashSet()) { feedUrlKey(it.id) }
                    }.getOrNull()
                }
                rows.forEach { row ->
                    val key = feedUrlKey(row.id)
                    when (val keeper = feedKeeper(followed.map { it.first to it.second?.contains(key) })) {
                        is FeedKeeper.Account ->
                            dao.upsertSubscriptions(listOf(row.copy(provider = keeper.accountId)))
                        // Vérification impossible : la ligne est confiée à un compte restant,
                        // dont la passe la retirera (vérification faite) si personne ne le suit
                        // — au lieu de perdre tout de suite ses étoiles et ses lus locaux.
                        FeedKeeper.Unknown -> followed.firstOrNull()?.let {
                            dao.upsertSubscriptions(listOf(row.copy(provider = it.first)))
                        }
                        FeedKeeper.Delete -> {}
                    }
                }
            }
        }
        // Flux du compte avant leur effacement (ceux qu'un survivant n'a pas repris) : leurs
        // images partent avec leurs articles. Les traces de lecture, elles, restent (voir plus
        // bas) : les statistiques ne repartent pas de zéro avec un compte supprimé.
        val feedsOfAccount = dao.subscriptions().filter { it.provider == accountId }.map { it.id }
        // Images des articles qui vont partir, relevées avant la suppression (même motif que
        // `purgeFeed`) : seules celles-là sont purgées du cache Coil, les autres flux gardent
        // leurs images hors-ligne (`imageCached` restant à 1, elles ne reviendraient jamais).
        val images = feedsOfAccount.flatMap { feed -> imagesOf(dao.articleHtmlSizesOfFeed(feed)) }
        // Les orphelins d'avant (flux retiré sans ses articles, résidu de passe interrompue)
        // partent dans la même transaction : leurs images se relèvent aussi avant. Seuls les
        // orphelins **non enregistrés** partent : un « Read later » d'un flux non suivi (ou une
        // étoile locale) survit à la déconnexion d'un compte.
        val orphanImages = imagesOf(htmlSizesOf(dao.orphanArticleIds(unsavedOnly = 1)))
        // Six écritures qui doivent aller ensemble : le registre (DataStore) est déjà vidé, donc
        // une coupure au milieu laisserait des flux et des articles qu'aucun compte ne réclame,
        // et que plus aucun nettoyage ne reprendrait.
        db.withTransaction {
            dao.clearArticlesOf(accountId)
            // Par paquets : un compte de plus de 999 flux dépassait la limite de variables.
            dao.subscriptionsForCategories(
                dao.categories().filter { it.provider == accountId }.map { it.id }
            ).map { it.id }.chunked(500).forEach { dao.moveFeeds(it, null) }
            dao.clearSubscriptionsOf(accountId)
            // Après l'effacement des abonnements : les articles dont le flux n'est plus suivi
            // perdent la provenance de ce service (ceux d'un autre service la gardent, la
            // colonne `laterProvider` les sépare). Placé avant, il ne voyait pas les flux qu'on
            // vient de retirer et laissait leur « Read later » en place.
            dao.clearLaterOrphans(providerBase(accountId))
            dao.clearCategoriesOf(accountId)
            // Puis les orphelins d'avant (flux retiré sans ses articles, résidu de passe
            // interrompue) : sans flux, ils pollueraient sinon le global et les non-lus. La
            // variante **sûre** épargne les favoris et le « Read later » d'un flux non suivi —
            // ceux d'un autre compte, notamment, ne doivent pas disparaître avec celui-ci.
            dao.deleteUnsavedOrphanArticles()
        }
        // Les traces de lecture et d'extraction **restent** : elles ne servent qu'aux
        // statistiques, qui ne doivent pas repartir de zéro parce qu'un compte est supprimé
        // (au plus leurs lectures s'affichent sous « Flux supprimé »). Seule la file montante
        // du compte part avec lui — y compris les lignes « par compte » du marquage global,
        // qui portent son identifiant dans `feedId`.
        (feedsBefore + accountId).distinct().chunked(500).forEach { dao.deleteQueueOfFeeds(it) }

        // Le registre est lu plus bas (`accounts`) : relu ici, hors du verrou, il pourrait avoir
        // changé entre-temps. On reprend donc la liste écrite.
        val remaining = cloudAccounts()
        // Deux comptes du même service : le marquage est rangé par service, si bien que
        // `clearLaterOrphans` ci-dessus a pu retirer du survivant une marque d'article non
        // abonné. Son empreinte part donc, sinon la passe suivante le croirait inchangé et ne
        // réimporterait jamais son tableau.
        val twinIds = remaining.filter { it.service == providerBase(accountId) }.map { it.id }.toSet()
        if (twinIds.isNotEmpty()) hashMutex.withLock {
            val o = org.json.JSONObject()
            // L'empreinte du compte supprimé part aussi : reconnecté avec le même jeton, il
            // retrouve le même identifiant et l'ancienne empreinte ferait sauter l'import de son
            // tableau « Read later » (liste vide jusqu'au moindre changement côté serveur).
            readLaterHashes().filterKeys { it != accountId && it !in twinIds }.forEach { (k, v) -> o.put(k, v) }
            prefs.set(Prefs.READLATER_HASHES, o.toString())
        }
        // Le miroir historique (PROVIDER/TOKEN) repasse au premier compte restant, s'il en
        // reste : sans cela il désignerait un compte supprimé.
        if (remaining.isNotEmpty()) mirrorLegacyAccount(remaining)
        // Fichiers en dernier (lent, tuable sans casse) : ne restent au pire que des orphelins.
        // Miniatures devenues orphelines, puis images pleine taille des articles partis — les
        // URLs encore réclamées par un autre flux restent en cache.
        val keptThumbs = gcThumbs()
        purgeImages((images + orphanImages).distinct().filterNot { it in keptThumbs })
        // Puis la base, dont les articles viennent de partir : sans VACUUM le fichier garde
        // les pages libérées et « Cache utilisé » ne bouge pas d'un octet.
        vacuum()
        // La copie automatique est réécrite : vide, elle ne ressuscitera pas la bibliothèque
        // qu'on vient de supprimer au prochain lancement (`restoreAutoBackupIfEmpty`).
        writeAutoBackup()
    }

    /**
     * Sessions expirées (voir `EXPIRED_ACCOUNTS`) : identifiants de comptes cloud en 401/403,
     * plus le pseudo-compte `"instapaper"` (mot de passe refusé, API simple comme session web).
     * L'écran Comptes les affiche avec une réinvite à reconnecter ; un appel authentifié réussi
     * retire le drapeau aussitôt.
     */
    suspend fun expiredAccounts(): Set<String> = expiredMutex.withLock { readExpired() }

    /**
     * Lecture de la table des sessions expirées. À prendre **dans** [expiredMutex] : les comptes
     * se synchronisent en parallèle, et deux lectures-écritures qui se chevauchent se perdent
     * (la seconde réécrit la table lue avant la modification de la première).
     */
    private suspend fun readExpired(): Set<String> =
        parseExpired(prefs.data.first()[Prefs.EXPIRED_ACCOUNTS])

    suspend fun markAccountExpired(id: String) {
        val key = id.trim()
        if (key.isBlank()) return
        expiredMutex.withLock {
            val cur = readExpired()
            if (key in cur) return@withLock
            prefs.set(Prefs.EXPIRED_ACCOUNTS, encodeExpired(cur + key))
        }
    }

    suspend fun clearAccountExpired(id: String) {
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
        val s = service.trim().lowercase()
        if (s.isBlank()) return
        expiredMutex.withLock {
            val cur = readExpired()
            val kept = cur.filterNot { providerBase(it) == s }.toSet()
            if (kept.size == cur.size) return@withLock
            prefs.set(Prefs.EXPIRED_ACCOUNTS, encodeExpired(kept))
        }
    }

    /**
     * Recopie le premier compte du registre dans les préférences historiques [Prefs.PROVIDER] /
     * [Prefs.TOKEN] : c'est le repli de [cloudAccounts] quand le registre est vide (installation
     * d'avant le multi-compte). Il n'y a plus de « compte actif » : le registre fait foi, et
     * **tous** les comptes sont synchronisés.
     */
    private suspend fun mirrorLegacyAccount(accounts: List<CloudAccount>? = null) {
        val list = accounts
            ?: AccountStore.parse(prefs.data.first()[Prefs.ACCOUNTS])
        val first = list.firstOrNull()
        prefs.set(Prefs.PROVIDER, first?.provider ?: LOCAL_PROVIDER)
        prefs.set(Prefs.TOKEN, first?.token.orEmpty())
    }

    /** Provider d'un service donné (« feedly », « inoreader », « freshrss », « local »). */
    private fun providerFor(service: String?): FeedProvider = when (service) {
        "feedly" -> feedly
        "inoreader" -> inoreader
        "freshrss" -> freshrss
        else -> local
    }

    /** Provider du compte actif, ou le fournisseur RSS local quand aucun compte n'est connecté. */
    suspend fun maxItems(): Int = prefs.data.first()[Prefs.MAX_ITEMS] ?: 1000

    /**
     * Taille d'une page de l'approvisionnement initial. **250** est le maximum accepté par
     * Feedly (`streams/contents` comme `streams/ids`) ; Inoreader plafonne de son côté à 200
     * et reçoit donc la même valeur, sans conséquence.
     */
    private val pageSize = 250

    /**
     * Plafond de sécurité de l'approvisionnement ([backfillArticles]) : borne le nombre d'articles
     * lus lors d'une connexion, pour qu'un compte de plusieurs années d'archives ne bloque pas
     * l'application pendant un temps indéterminé. Assez large pour qu'aucun compte réel ne
     * l'atteigne — il s'agit d'un garde-fou, pas d'une limite de conception.
     */
    private val backfillSafetyCap = 20000
    // ----- Lecture locale -----
    suspend fun categories() = dao.categories()
    suspend fun subscriptions(catId: String? = null) =
        if (catId == null) dao.subscriptions() else dao.subscriptionsForCategory(catId)

    // ----- Dossiers (dossiers) -----

    /** Un dossier affiché : un seul, ou le regroupement de dossiers homonymes de plusieurs comptes. */
    data class Folder(
        /** Identifiant utilisé par l'UI : l'id réel, ou « merged:Nom ». */
        val id: String,
        val label: String,
        /** Identifiants réellement stockés (plusieurs si le dossier est fusionné). */
        val ids: List<String>,
        /** Comptes owners : sert à distinguer deux « News » quand les dossiers sont séparés. */
        val providers: List<String>
    ) {
        val merged: Boolean get() = ids.size > 1
    }

/**
 * Dossiers prêts à afficher dans l'écran Accueil et le drawer.
 *
 * L'ordre des dossiers est celui de `dao.categories()`, donc celui choisi par l'utilisateur ; le
 * tri alphabétique n'est plus refait ici, il est déjà appliqué en base (rang, puis libellé).
 *
 * [merge] = un seul dossier par nom commun à tous les comptes ; sinon un dossier par compte,
 * le compte étant ajouté au libellé pour que deux dossiers homonymes restent distincts.
 */
    suspend fun folders(merge: Boolean = true): List<Folder> {
        val cats = dao.categories()
        if (merge) {
            // `groupBy` conserve l'ordre du premier dossier de chaque groupe : un dossier fusionné
            // reste donc à la place de celui qui vient en premier, pas en fin de liste.
            return cats.groupBy { it.label.trim().lowercase() }
                .map { (key, group) ->
                    val id = if (group.size > 1) MERGED_PREFIX + key else group.first().id
                    Folder(id, group.first().label, group.map { it.id }, providersFor(group))
                }
        }
        // Non fusionné : le compte n'est ajouté au libellé que pour les noms homonymes, sinon
        // « RSS local / News » deviendrait illisible au quotidien. Les dossiers d'un même compte
        // restent dans l'ordre choisi ; c'est l'ordre des comptes qui est fixé.
        val homonymes = cats.groupBy { it.label.trim().lowercase() }.filterValues { it.size > 1 }.keys
        val labels = accountLabels()
        return cats.sortedBy { providerOrder(it.provider) }
            .map {
                val label = if (it.label.trim().lowercase() in homonymes) {
                    "${it.label} · ${labels[it.provider] ?: providerLabel(it.provider)}"
                } else it.label
                Folder(it.id, label, listOf(it.id), listOf(it.provider))
            }
    }

    /**
     * Libellé d'un compte pour distinguer des dossiers homonymes. Un service represented par un
     * seul compte s'affiche tel quel ; au-delà on suffixe par le nom du compte, sans quoi deux
     * comptes Feedly donneraient deux dossiers visuellement identiques.
     */
    private suspend fun accountLabels(): Map<String, String> {
        val accounts = cloudAccounts()
        val perService = accounts.groupingBy { it.service }.eachCount()
        return accounts.associate { acc ->
            val base = serviceLabel(acc.service)
            val sameService = perService[acc.service] ?: 0
            acc.id to if (sameService > 1 && acc.name.isNotBlank()) "$base · ${acc.name}" else base
        }
    }

    /** Libellé d'un compte, pour distinguer les dossiers homonymes quand on ne les fusionne pas. */
    private fun providerLabel(p: String?): String =
        if (isLocalProvider(p)) "RSS local" else serviceLabel(providerBase(p))

    private fun providerOrder(p: String?): Int = when {
        isLocalProvider(p) -> 0
        providerBase(p) == "feedly" -> 1
        else -> 2
    }

    private fun providersFor(group: List<CategoryEntity>): List<String> = group.map { it.provider }.distinct()

    /**
     * Dossiers réellement couverts par un identifiant de dossier affiché : un dossier fusionné
     * (`merged:Nom`) englobe tous les dossiers homonymes, quel que soit le compte.
     */
    suspend fun resolveCategoryIds(catId: String?): List<String>? {
        if (catId == null) return null
        if (!catId.startsWith(MERGED_PREFIX)) return listOf(catId)
        val key = catId.removePrefix(MERGED_PREFIX)
        val ids = dao.categories().filter { it.label.trim().lowercase() == key }.map { it.id }
        return ids.ifEmpty { listOf(catId) }
    }

    /** Flux d'un dossier affiché (fusionné ou non). */
    suspend fun folderFeeds(catId: String): List<String> {
        val ids = resolveCategoryIds(catId).orEmpty()
        return if (ids.isEmpty()) emptyList() else dao.subscriptionsForCategories(ids).map { it.id }
    }

    /**
     * Crée un dossier, chez le compte [provider] quand il en est capable, sinon en local ;
     * renvoie son identifiant.
     */
    suspend fun createFolder(label: String, provider: String = LOCAL_PROVIDER): String? = withContext(Dispatchers.IO) {
        val name = label.trim().replace(Regex("\\s+"), " ")
        if (name.isEmpty()) return@withContext null
        if (!isLocalProvider(provider)) materializeFolder(provider, name)?.let { return@withContext it }
        // Même nom : le dossier existant est réutilisé. Deux dossiers homonymes se regroupent en
        // un dossier « fusionné », que l'application ne sait plus renommer ni supprimer — et
        // l'appelant, qui ne retrouvait pas l'identifiant rendu, annonçait « Dossier non créé ».
        dao.categories().firstOrNull {
            isLocalProvider(it.provider) && it.label.trim().lowercase() == name.lowercase()
        }?.let { return@withContext it.id }
        val slug = name.lowercase().replace("[^a-z0-9]+".toRegex(), "-").trim('-').ifEmpty { "dossier" }
        var id = ""
        var attempt = 0
        while (id.isEmpty() && attempt < 8) {
            val cand = "local-$slug-" + java.lang.Long.toHexString(System.nanoTime() and 0xffffff).take(5)
            if (dao.categoryExists(cand) == 0) id = cand
            attempt++
        }
        if (id.isEmpty()) return@withContext null
        dao.insertCategory(CategoryEntity(id = id, label = name, provider = LOCAL_PROVIDER))
        id
    }

    /**
     * Crée un dossier chez un compte, ou rend null quand ce n'est pas possible (service qui ne
     * garde pas de dossier vide, compte sans flux, compte disparu).
     *
     * Aucun agrégateur n'a d'appel « créer un dossier » : le dossier naît en y rangeant un flux.
     * Feedly garde un dossier vide, on y range donc un flux du compte puis on le remet à sa place
     * — deux appels, rien de visible pour l'utilisateur. Inoreader, lui, supprime une étiquette
     * dès qu'elle est vide (vérifié en direct) : le dossier y naîtra au premier flux rangé dedans
     * (voir [moveFeedsToFolder]), d'où le repli local.
     */
    private suspend fun materializeFolder(provider: String, name: String): String? {
        val account = cloudAccounts().firstOrNull { it.id == provider } ?: return null
        if (providerBase(account.provider) != "feedly") return null
        // Le compte a déjà un dossier de ce nom : le réutiliser, sinon chaque création en
        // ajouterait un homonyme.
        dao.categories()
            .firstOrNull { it.provider == provider && it.label.trim().equals(name, ignoreCase = true) }
            ?.let { return it.id }
        val id = newFolderId(account.provider, account.userId, name) ?: return null
        val feed = dao.subscriptions().firstOrNull { it.provider == provider } ?: return null
        val target = CategoryEntity(id = id, label = name, provider = provider)
        if (!pushMove(feed, target)) return null
        // Retour du flux à sa place ; s'il échoue, la synchronisation suivante le replacera.
        pushMove(feed, dao.categories().firstOrNull { it.id == feed.categoryId })
        dao.insertCategory(target)
        return id
    }

    /**
     * Dossier local portant le même nom qu'un dossier de compte, créé s'il n'existe pas.
     *
     * Indispensable pour deux raisons : ranger un flux RSS local dans un dossier qui n'existe
     * que chez Feedly doit rester possible sans rattacher le flux au compte (sinon son dossier
     * disparaît à la synchronisation suivante), et le mode « Séparer » doit alors montrer bien
     * deux dossiers homonymes — celui du compte et celui du flux local.
     */
    private suspend fun localMirror(label: String): String? {
        val name = label.trim().replace(Regex("\\s+"), " ")
        if (name.isEmpty()) return null
        val key = name.lowercase()
        dao.categories().firstOrNull { isLocalProvider(it.provider) && it.label.trim().lowercase() == key }
            ?.let { return it.id }
        return createFolder(name)
    }

    /**
     * Renomme un dossier. Sur un dossier fusionné, toutes ses composantes sont renommées
     * ensemble — chez chaque compte d'abord, comme ci-dessous : en renommer une seule le
     * séparerait aussitôt du groupe.
     *
     * Un dossier de compte est renommé **chez le compte d'abord** : la synchronisation réécrit
     * les libellés avec ce que dit le service, donc un renommage local seul serait défait. Rend
     * false quand le compte refuse ; rien n'est alors écrit en local.
     */
    suspend fun renameFolder(id: String, label: String): Boolean = withContext(Dispatchers.IO) {
        val name = label.trim().replace(Regex("\\s+"), " ")
        if (name.isEmpty()) return@withContext false
        val cats = dao.categories()
        val targets = if (id.startsWith(MERGED_PREFIX)) {
            val key = id.removePrefix(MERGED_PREFIX)
            cats.filter { it.label.trim().lowercase() == key }
        } else cats.filter { it.id == id }
        // Pousser **toutes** les composantes d'abord, n'écrire en local que si tout est accepté :
        // un refus au second service laissait sinon le dossier à moitié renommé, avec un message
        // « refusé » contredit par l'état local.
        var ok = true
        val pushes = ArrayList<Triple<CategoryEntity, List<String>, String?>>()
        targets.forEach { cat ->
            if (!isLocalProvider(cat.provider)) {
                val account = cloudAccounts().firstOrNull { it.id == cat.provider }
                if (account != null) {
                    val feeds = dao.subscriptionsForCategory(cat.id).map { it.id }
                    if (!pushRename(account, cat, feeds, name)) { ok = false; return@forEach }
                    // L'API Google Reader tire l'identifiant du nom : le dossier en change.
                    val newId = renamedFolderId(account.provider, cat.id, cat.label, name)
                    pushes += Triple(cat, feeds, if (newId != cat.id) newId else null)
                    return@forEach
                }
            }
            pushes += Triple(cat, emptyList(), null)
        }
        if (ok) {
            pushes.forEach { (cat, feeds, newId) ->
                if (newId != null) {
                    dao.insertCategory(CategoryEntity(id = newId, label = name, provider = cat.provider))
                    dao.moveFeeds(feeds, newId)
                    dao.deleteCategory(cat.id)
                } else {
                    dao.renameCategory(cat.id, name)
                }
            }
        }
        ok
    }

    /** Pousse le renommage d'un dossier chez son compte ; false quand le service refuse. */
    private suspend fun pushRename(account: CloudAccount, cat: CategoryEntity, feeds: List<String>, name: String): Boolean =
        try {
            providerFor(account.provider).renameCategory(account.token, feeds, cat, name)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("PressIA", "renommage refusé par ${account.provider} : ${e.message}")
            false
        }

    /**
     * Supprime un dossier ; les flux qu'il contenait restent abonnés et remontent dans
     * « Flux sans dossier ». Un dossier fusionné n'est supprimé que s'il n'appartient qu'à un compte.
     *
     * Un dossier de compte est supprimé **chez le compte d'abord** (la synchronisation le
     * recréerait sinon) : Feedly par `DELETE /v3/categories/<id>`, Inoreader et FreshRSS en
     * retirant l'étiquette de chaque flux. Rend false quand le compte refuse ; rien n'est alors
     * supprimé en local.
     */
    suspend fun deleteFolder(id: String, providers: List<String>, merged: Boolean): Boolean = withContext(Dispatchers.IO) {
        // Un dossier fusionné de plusieurs **comptes** reste refusé (une suppression par
        // compte). Les composantes locales, elles, n'ont aucun appel réseau : un dossier
        // fusionné local + compte se supprime donc normalement.
        if (merged && providers.filterNot { isLocalProvider(it) }.distinct().size > 1) return@withContext false
        // Un identifiant fusionné (`merged:Nom`) n'existe pas dans `categories` : il désigne un
        // ou plusieurs dossiers homonymes, y compris chez un seul compte (deux dossiers du même
        // nom). Les résoudre d'abord, sinon la suppression ne trouvait rien et rendait `true`
        // sans rien supprimer.
        val ids = resolveCategoryIds(id).orEmpty()
        val cats = dao.categories().filter { it.id in ids }
        if (cats.isEmpty()) return@withContext true
        // Pousser **toutes** les suppressions avant d'écrire : une boucle qui supprimait au fur
        // et à mesure laissait le premier dossier déjà effacé quand le second compte refusait,
        // et l'écran annonçait « refusé » sur un dossier à moitié disparu.
        val targets = ArrayList<Pair<CategoryEntity, List<String>>>()
        for (cat in cats) {
            val feeds = dao.subscriptionsForCategory(cat.id).map { it.id }
            if (!isLocalProvider(cat.provider)) {
                val account = cloudAccounts().firstOrNull { it.id == cat.provider }
                    ?: return@withContext false
                if (!pushDelete(account, cat, feeds)) return@withContext false
            }
            targets += cat to feeds
        }
        targets.forEach { (cat, feeds) ->
            // Les flux contenus sont explicitement détachés : la clé étrangère les détachait de la
            // même façon, mais on veut un état net explicite et indépendant du ordre des requêtes.
            dao.moveFeeds(feeds, null)
            dao.deleteCategory(cat.id)
        }
        true
    }

    /** Pousse la suppression d'un dossier chez son compte ; false quand le service refuse. */
    private suspend fun pushDelete(account: CloudAccount, cat: CategoryEntity, feeds: List<String>): Boolean =
        try {
            providerFor(account.provider).deleteCategory(account.token, cat, feeds)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("PressIA", "suppression de dossier refusée par ${account.provider} : ${e.message}")
            false
        }

    /**
     * Déplace des flux dans un dossier (ou les en sort avec [categoryId] à null).
     *
     * Un flux est toujours rangé dans un dossier de son propre compte. Sur un dossier
     * fusionné, chaque flux vise donc le dossier de son compte s'il en existe un, à défaut un
     * dossier homonyme qui lui est propre ; sans cela un flux RSS local rangé chez Feedly
     * verrait son dossier s'effacer à la synchronisation suivante.
     *
     * Pour un flux de compte, le déplacement part d'abord chez le service : la synchronisation
     * réécrit le dossier de chaque flux avec ce que dit le compte, donc un déplacement local
     * seul serait défait. Rend false si le compte a refusé, si les flux ont disparu ou si le
     * dossier visé n'existe plus — le flux reste alors où il est.
     */
    suspend fun moveFeedsToFolder(feedIds: List<String>, categoryId: String?): Boolean = withContext(Dispatchers.IO) {
        if (feedIds.isEmpty()) return@withContext false
        val subs = dao.subscriptions().filter { it.id in feedIds }.associateBy { it.id }
        if (subs.isEmpty()) return@withContext false
        if (categoryId == null) {
            if (!subs.values.all { pushMove(it, null) }) return@withContext false
            dao.moveFeeds(feedIds, null)
            return@withContext true
        }
        val ids = resolveCategoryIds(categoryId).orEmpty()
        // Dossier supprimé entre-temps (ou groupe fusionné recomposé) : rien à déplacer, et
        // l'écran doit le dire au lieu de rendre « déplacé » sans écriture.
        if (ids.isEmpty()) return@withContext false
        val cats = dao.categories().filter { it.id in ids }
        // Un identifiant affiché peut ne plus exister (dossier fusionné recomposé, dossier
        // supprimé depuis un autre écran) : l'écrire tel quel dans `subscriptions.categoryId`
        // violait la clé étrangère et faisait planter l'application.
        if (cats.isEmpty()) return@withContext false
        var ok = true
        // Dossiers locaux remplacés par un dossier du compte, à retirer s'ils restent vides.
        val replaced = mutableSetOf<String>()
        feedIds.forEach { feedId ->
            val sub = subs[feedId]
            val owner = sub?.provider ?: LOCAL_PROVIDER
            // Même compte d'abord, même service ensuite, sinon le premier dossier du lot.
            val target = cats.firstOrNull { sameAccount(it.provider, owner) }
                ?: cats.firstOrNull { providerBase(it.provider) == providerBase(owner) }
                ?: cats.first()
            if (sameAccount(target.provider, owner) && sub != null) {
                if (!pushMove(sub, target)) { ok = false; return@forEach }
                dao.moveFeeds(listOf(feedId), target.id)
            } else {
                // Dossier d'un autre compte, ou dossier local : il n'existe pas chez le compte du
                // flux, qui réécrit le dossier à la synchronisation suivante — y laisser le flux
                // ne tenait donc qu'une passe. Le dossier est créé chez ce compte (les services le
                // créent en y rangeant le flux) ; un service qui ne sait pas le faire garde
                // l'ancien comportement, un dossier local homonyme.
                val created = if (sub != null) accountFolder(sub, target.label) else null
                if (sub != null && created != null && pushMove(sub, created)) {
                    dao.insertCategory(created)
                    dao.moveFeeds(listOf(feedId), created.id)
                    if (isLocalProvider(target.provider)) replaced += target.id
                } else {
                    dao.moveFeeds(listOf(feedId), localMirror(target.label))
                }
            }
        }
        // Un dossier local vidé par ce déplacement n'a plus lieu d'être : son équivalent chez le
        // compte le remplace. Laissé là, il resterait vide, visible en vue « Séparer » et
        // insupprimable (fusionné avec le dossier du compte, que `deleteFolder` refuse de toucher).
        replaced.forEach { if (dao.subscriptionsForCategory(it).isEmpty()) dao.deleteCategory(it) }
        ok
    }

    /**
     * Dossier de [label] chez le compte de [sub], créé s'il n'y existe pas encore.
     *
     * Rend null quand le flux n'a pas de compte ou quand le service ne sait pas créer de dossier
     * ([newFolderId]) : l'appelant range alors le flux dans un dossier local homonyme.
     */
    private suspend fun accountFolder(sub: SubscriptionEntity, label: String): CategoryEntity? {
        if (isLocalProvider(sub.provider)) return null
        val account = cloudAccounts().firstOrNull { it.id == sub.provider } ?: return null
        val name = label.trim().replace(Regex("\\s+"), " ")
        if (name.isEmpty()) return null
        // Le compte a déjà un dossier de ce nom : le réutiliser, sinon chaque déplacement créerait
        // un dossier homonyme de plus.
        dao.categories()
            .firstOrNull { it.provider == sub.provider && it.label.trim().equals(name, ignoreCase = true) }
            ?.let { return it }
        val id = newFolderId(account.provider, account.userId, name) ?: return null
        return CategoryEntity(id = id, label = name, provider = sub.provider)
    }

    /**
     * Pousse le déplacement d'un flux sur son compte (voir [FeedProvider.moveSubscription]).
     * Rend false quand le service refuse : l'appelant laisse alors le flux en place, sinon la
     * synchronisation suivante le remettrait sans rien dire.
     */
    private suspend fun pushMove(sub: SubscriptionEntity, target: CategoryEntity?): Boolean {
        if (isLocalProvider(sub.provider)) return true
        // Flux d'un compte disparu entre-temps : rien à pousser, le déplacement local suffit.
        val account = cloudAccounts().firstOrNull { it.id == sub.provider } ?: return true
        return try {
            providerFor(account.provider)
                .moveSubscription(account.token, sub.id, sub.title, sub.categoryId, target)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("PressIA", "déplacement refusé par ${account.provider} : ${e.message}")
            false
        }
    }

    /**
     * Réécrit l'ordre des dossiers : [orderedIds] est la liste **affichée**, dans l'ordre, chaque
     * dossier fusionné y apportant ses plusieurs identifiants réels (voir [movedFolderOrder]).
     *
     * L'ordre part ensuite chez les comptes qui le tiennent (Feedly, via une préférence) : sans
     * cela leur propre application web garderait le sien. Un refus est journalisé, l'ordre local
     * restant valable — Inoreader et FreshRSS n'ont pas d'ordre de dossiers, ils ne reçoivent rien.
     */
    suspend fun setFolderOrder(orderedIds: List<String>) = withContext(Dispatchers.IO) {
        val owners = dao.categories().associate { it.id to it.provider }
        dao.reorderCategories(orderedIds)
        val accounts = cloudAccounts()
        orderedIds.groupBy { owners[it] ?: LOCAL_PROVIDER }.forEach { (owner, ids) ->
            val account = accounts.firstOrNull { it.id == owner } ?: return@forEach
            try {
                providerFor(account.provider).reorderCategories(account.token, ids)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("PressIA", "ordre des dossiers refusé par ${account.provider} : ${e.message}")
            }
        }
    }

    /**
     * Monte ou descend un flux d'une place dans la liste **affichée** : [categoryIds] porte les
     * identifiants réels du dossier (plusieurs quand il est fusionné entre comptes), [visible]
     * les flux dans l'ordre de l'écran (filtre « sans non-lus » compris).
     *
     * Le flux prend la place de son voisin visible, pas de son voisin en base : sur un dossier
     * fusionné, la liste d'un seul compte ne contient pas les flux de l'autre, et le déplacement
     * sautait par-dessus plusieurs lignes. Toute la liste est ensuite renumérotée (voir
     * [movedFeedOrder]), ce qui lève au passage les rangs égaux — flux d'un compte arrivés tous à
     * 0 — source des mêmes sauts.
     */
    suspend fun moveSubscription(
        feedId: String, delta: Int, categoryIds: List<String>?, visible: List<String>
    ) = withContext(Dispatchers.IO) {
        val list = if (categoryIds == null) dao.subscriptions().filter { it.categoryId == null }
        else dao.subscriptionsForCategories(categoryIds)
        movedFeedOrder(list.map { it.id }, feedId, delta, visible)
            ?.let { dao.reorderSubscriptions(it) }
    }

    /** Identifiants du périmètre, dans l'ordre d'affichage (liste de balayage de l'écran article). */
    suspend fun streamIds(
        feedId: String?, catId: String?, unreadOnly: Boolean, limit: Int = 2000, offset: Int = 0,
        keepIds: List<String> = emptyList()
    ): List<String> {
        val (catIds, catEmpty) = catScope(catId)
        return dao.streamIds(feedId, catIds, catEmpty, if (unreadOnly) 1 else 0, limit, offset, keepIds)
    }

    /**
     * Reste-t-il un non-lu plus ancien que [published] dans le périmètre ? Le bouton
     * « descendre » charge les pages tant que c'est vrai (voir `loadUntilReadBoundary`).
     */
    suspend fun hasUnreadOlder(
        feedId: String?, catId: String?, unreadOnly: Boolean, favScope: String = "", published: Long
    ): Boolean {
        val (catIds, catEmpty) = catScope(catId)
        return dao.hasUnreadOlder(
            feedId, catIds, catEmpty, if (unreadOnly) 1 else 0, favScopeArg(favScope), published
        )
    }
    /**
     * Flux du flux de lecture : la liste affichée se met à jour toute seule quand la
     * synchronisation insère de nouveaux articles.
     */
    fun streamFlow(feedId: String?, catId: String?, unreadOnly: Boolean, favScope: String = "", limit: Int = STREAM_PAGE, offset: Int = 0): Flow<List<ArticleEntity>> =
        scopeFlow(catId, unreadOnly, favScope) { cats, empty, un, fav ->
            dao.streamFlow(feedId, cats, empty, un, fav, limit, offset)
        }

    /** Idem, en gardant visibles les articles listés puis passés en lus ([keepIds]). */
    fun streamFlow(feedId: String?, catId: String?, unreadOnly: Boolean, favScope: String, keepIds: Set<String>, limit: Int = STREAM_PAGE, offset: Int = 0): Flow<List<ArticleEntity>> =
        scopeFlow(catId, unreadOnly, favScope) { cats, empty, un, fav ->
            dao.streamFlowSticky(feedId, cats, empty, un, fav, limit, offset, keepIds.toList())
        }

    /**
     * Résout le périmètre (dossier éventuellement fusionné) avant d'ouvrir le flux réactif :
     * sans cela un dossier affichait tous les flux au lieu des siens.
     */
    private fun <T> scopeFlow(
        catId: String?, unreadOnly: Boolean, favScope: String,
        block: (List<String>, Int, Int, String) -> Flow<T>
    ): Flow<T> = flow {
        val (catIds, catEmpty) = catScope(catId)
        emitAll(
            block(catIds, catEmpty, if (unreadOnly) 1 else 0, favScopeArg(favScope))
        )
    }

    /**
     * Périmètre dossier des requêtes d'articles : **identifiants de dossiers** (plusieurs
     * quand le dossier affiché en fusionne), et `1` pour « aucun dossier demandé ».
     *
     * Les requêtes résolvent les flux par sous-requête (`categoryId IN (…)`) plutôt que par
     * une liste d'identifiants de flux : un dossier de plus de 999 flux dépassait la limite de
     * variables de SQLite sur les anciens Android, et la liste des flux était relue à chaque
     * requête.
     *
     * Un dossier **sans flux** rend une liste impossible plutôt que `([] , 1)` : le drapeau
     * « pas de dossier » se confondait avec « dossier vide », et un dossier vide affichait donc
     * tous les articles de l'application (liste, recherche).
     *
     * L'identifiant impossible est `NUL` : aucun identifiant de dossier ne peut le porter, et
     * `IN ()` est invalide en SQLite.
     */
    private suspend fun catScope(catId: String?): Pair<List<String>, Int> =
        if (catId == null) emptyList<String>() to 1
        else resolveCategoryIds(catId).orEmpty().ifEmpty { listOf("\u0000") } to 0

    suspend fun article(id: String) = dao.article(id)
    /**
     * Drapeaux d'un article (étoile, « Read later », provenance) **sans relire son HTML** : une
     * bascule d'étoile n'a pas à charger jusqu'à 600 Ko de corps pour trois booléens.
     */
    suspend fun flags(id: String): ArticleFlags? = withContext(Dispatchers.IO) {
        dao.flagsOf(listOf(id)).firstOrNull()
    }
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
        val query = searchQuery(q, feedId, catId, withBody, unreadOnly = true, 0, 0, idsOnly = true)
            ?: return emptyList()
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
        newerThanMs: Long? = null
    ): SimpleSQLiteQuery? {
        val tokens = ftsTokens(q)
        if (tokens.isEmpty()) return null
        val (catIds, catEmpty) = catScope(catId)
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

    // ----- Règles de recherche automatique (voir `data/Rules.kt`) -----

    private val rulesMutex = Mutex()
    /** Bandeau des règles : « Règle « X » : 2 nouveaux articles », posé après une synchro. */
    val ruleNotice = MutableStateFlow<List<RuleNotice>?>(null)
    val rulesFlow: Flow<List<Rule>> = prefs.flow(Prefs.RULES, "").map { decodeRules(it) }

    private suspend fun storedRules(): List<Rule> =
        decodeRules(prefs.data.first()[Prefs.RULES])

    /** Enregistre (ou remplace par identifiant) une règle ; l'ordre de la liste est conservé. */
    suspend fun saveRule(rule: Rule) = rulesMutex.withLock {
        val all = storedRules()
        val next = if (all.any { it.id == rule.id }) all.map { if (it.id == rule.id) rule else it }
        else all + rule
        prefs.set(Prefs.RULES, encodeRules(next))
    }

    suspend fun deleteRule(id: String) = rulesMutex.withLock {
        prefs.set(Prefs.RULES, encodeRules(storedRules().filterNot { it.id == id }))
    }

    suspend fun setRuleActive(id: String, active: Boolean) = rulesMutex.withLock {
        prefs.set(
            Prefs.RULES,
            encodeRules(storedRules().map { if (it.id == id) it.copy(active = active) else it })
        )
    }

    /**
     * Applique les règles **actives** : marquage lu, favori et surbrillance sur les articles
     * trouvés, puis notification des articles publiés depuis leur dernier passage.
     *
     * La surbrillance est **recalculée entièrement** (effacée puis reposée par les règles
     * actives) : désactiver ou supprimer une règle retire donc ses marques à la passe suivante,
     * sans avoir à retenir quelle règle avait marqué quel article.
     *
     * Appelée après chaque synchronisation (pipeline, première connexion) et à l'enregistrement
     * d'une règle. Jamais fatale : l'appelant enveloppe l'appel dans `runCatching`.
     */
    suspend fun applyRules(): List<RuleNotice> = withContext(Dispatchers.IO) {
        val all = storedRules()
        // Effacé même sans règle : supprimer la dernière règle doit retirer ses surbrillances
        // (la requête ne touche que les lignes marquées). Sous le verrou des articles, comme
        // leur pose : sans lui, un enregistrement de règle pendant une synchronisation pouvait
        // reposer une marque effacée.
        articlesMutex.withLock { dao.clearHighlighted() }
        if (all.isEmpty()) return@withContext emptyList()
        val active = all.filter { it.active }
        val now = System.currentTimeMillis()
        val notices = ArrayList<RuleNotice>()
        active.forEach { rule ->
            val ids = searchAllIds(rule.query, rule.feedId, rule.categoryId, rule.withBody)
            if (rule.markRead && ids.isNotEmpty()) {
                val todo = ids.chunked(500).flatMap { dao.unreadIdsOf(it) }
                if (todo.isNotEmpty()) markArticlesRead(todo)
            }
            if (rule.star && ids.isNotEmpty()) {
                // Évite une « save » poussée à chaque synchronisation pour des articles déjà
                // favoris : `starArticles` suppose l'article pas encore favori, l'appelant filtre.
                val todo = ids.chunked(500).flatMap { dao.unstarredIdsOf(it) }
                if (todo.isNotEmpty()) starArticles(todo)
            }
            if (rule.highlight && ids.isNotEmpty()) {
                articlesMutex.withLock { ids.chunked(500).forEach { dao.markHighlighted(it) } }
            }
            if (rule.notify) {
                val fresh = searchCount(
                    rule.query, rule.feedId, rule.categoryId, rule.withBody,
                    newerThanMs = rule.lastRunAt
                )
                if (fresh > 0) notices += RuleNotice(rule, fresh)
            }
        }
        if (active.isNotEmpty()) {
            val done = active.mapTo(HashSet()) { it.id }
            rulesMutex.withLock {
                prefs.set(
                    Prefs.RULES,
                    encodeRules(storedRules().map { if (it.id in done) it.copy(lastRunAt = now) else it })
                )
            }
        }
        // Un bandeau déjà affiché n'est **pas** effacé par une passe sans nouveauté : les
        // synchronisations s'enchaînent (minuterie, retour au premier plan) et la seconde
        // l'aurait retiré avant qu'on le voie. Il part quand l'utilisateur le ferme.
        if (notices.isNotEmpty()) ruleNotice.value = notices
        notices
    }

    // ----- Actions utilisateur (optimiste + file de sync sauf en local) -----
    suspend fun setRead(id: String, unread: Boolean) = withContext(Dispatchers.IO) {
        // Sous le verrou des articles : un upsert concurrent (`storeArticles`) relit les drapeaux
        // puis réécrit la ligne, et écraserait cette bascule.
        val queued = articlesMutex.withLock {
            // Projection légère : `dao.article` est un SELECT * et chargeait jusqu'à 600 Ko de HTML
            // à chaque bascule lu/non-lu, pour le seul `feedId`.
            val a = dao.feedOfIds(listOf(id)).firstOrNull() ?: return@withLock false
            dao.setRead(id, unread, if (!unread) System.currentTimeMillis() else null)
            // Sans aucun compte connecté, la file montante n'a aucun sens : l'état reste local.
            if (cloudAccounts().isNotEmpty()) {
                dao.enqueue(SyncActionEntity(articleId = id, feedId = a.feedId, kind = if (unread) "unread" else "read"))
                true
            } else false
        }
        // Hors du verrou : la poussée fait du réseau (toute la file peut partir d'ici) et
        // retenait sinon `storeArticles` et le marquage des images pendant des secondes.
        // Fusionnée avec la passe en cours (voir `schedulePush`).
        if (queued) schedulePush()
    }
    /**
     * Bascule un favori.
     *
     * L'étoile reste un état **local**, jamais poussé vers le compte — sauf pour un article
     * Feedly ou Inoreader : ces comptes ne connaissent qu'un seul état « enregistré » (leur
     * tableau « Read later » — chez Inoreader c'est l'étiquette `starred`, que son site nomme
     * « Read later »), donc l'étoile y est rangée (`save` / `unsave` en file, comme le
     * lu/non-lu) au lieu d'un favori local. Les flux locaux gardent l'étoile locale.
     */
    suspend fun setStarred(id: String, starred: Boolean) = withContext(Dispatchers.IO) {
        // Même verrou que `setRead` : un upsert concurrent écraserait l'étoile.
        val queued = articlesMutex.withLock {
            val a = dao.feedOfIds(listOf(id)).firstOrNull() ?: return@withLock false
            val accounts = cloudAccounts()
            val owner = dao.subscription(a.feedId)?.provider
            val flags = dao.flagsOf(listOf(id)).firstOrNull()
            // Le compte visé par l'étoile : le service qui porte déjà le marquage s'il y en
            // a un (flux partagé : le retrait doit partir chez lui), sinon le compte du flux.
            // Voir `laterActionTarget`.
            val target = laterActionTarget(
                owner, flags?.laterSaved == true, flags?.laterProvider.orEmpty(), accounts
            )
            if (target != null && providerUsesSaved(target.id)) {
                // Pas de favori local pour ces comptes (leur étoile = « Read later »), mais on
                // efface aussi l'étoile locale héritée d'avant : sinon elle ne part plus jamais.
                dao.setStarred(id, false)
                if (starred) {
                    dao.markLaterSaved(listOf(id))
                    dao.setLaterProvider(listOf(id), providerBase(target.id))
                } else {
                    dao.unmarkLaterSaved(listOf(id))
                }
                // Le flux reste la cible quand l'étoile va à son compte ; sinon la ligne porte
                // l'identifiant du compte, seul moyen pour `accountFor` de savoir à qui
                // l'action s'adresse (flux non suivi, ou autre service sur un flux partagé).
                val ownerAccount = owner?.let { o -> accounts.firstOrNull { sameAccount(it.id, o) } }
                val route = if (ownerAccount?.id == target.id) a.feedId else target.id
                dao.enqueue(SyncActionEntity(articleId = id, feedId = route, kind = if (starred) "save" else "unsave"))
                true
            } else {
                dao.setStarred(id, starred)
                false
            }
        }
        // Hors du verrou : voir `setRead` (la poussée peut vider toute la file et fait du réseau).
        if (queued) schedulePush()
    }

    /**
     * Pose l'étoile sur un lot d'articles dont **aucun n'est déjà favori** (application des
     * règles) : une seule passe sous verrou, des écritures par paquets et **une** poussée, au
     * lieu d'un `setStarred` par article (trois requêtes, une mise en file et une poussée
     * potentielle chacun). La décision par article reste celle de `laterActionTarget` /
     * `providerUsesSaved`.
     *
     * Les articles d'un compte à « Read later » sont rangés dans son tableau et mis en file ;
     * ceux des flux locaux (et des comptes sans tableau) reçoivent l'étoile PressIA.
     */
    suspend fun starArticles(ids: List<String>) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        var queued = 0
        articlesMutex.withLock {
            val accounts = cloudAccounts()
            val feeds = ids.chunked(500).flatMap { dao.feedOfIds(it) }.associate { it.id to it.feedId }
            val owners = dao.subscriptions().associate { it.id to it.provider }
            val flags = ids.chunked(500).flatMap { dao.flagsOf(it) }.associateBy { it.id }
            val local = ArrayList<String>()
            // Route d'envoi (flux de son compte, ou identifiant du compte) + service → articles.
            val cloud = LinkedHashMap<StarTarget, MutableList<String>>()
            ids.forEach { id ->
                val feedId = feeds[id] ?: return@forEach
                val f = flags[id]
                val target = starTargetFor(
                    feedId, owners[feedId], f?.laterSaved == true, f?.laterProvider.orEmpty(), accounts
                )
                if (target == null) local += id else cloud.getOrPut(target) { ArrayList() } += id
            }
            local.chunked(500).forEach { dao.markStarred(it) }
            cloud.forEach { (target, list) ->
                list.chunked(500).forEach { chunk ->
                    // Même règle que `setStarred` : pas de favori local pour ces comptes.
                    dao.unmarkStarred(chunk)
                    dao.markLaterSaved(chunk)
                    dao.setLaterProvider(chunk, target.service)
                    dao.enqueueAll(chunk.map {
                        SyncActionEntity(articleId = it, feedId = target.route, kind = "save")
                    })
                }
                queued += list.size
            }
        }
        // Hors du verrou : une seule poussée pour tout le lot (voir `schedulePush`).
        if (queued > 0) schedulePush()
    }

    suspend fun markAllRead(feedIds: List<String>) = withContext(Dispatchers.IO) {
        // readAt alimenté aussi pour les marquages groupés : permet de distinguer
        // « passé en lu sans ouvrir l'article » d'une vraie ouverture (stats).
        val now = System.currentTimeMillis()
        // Les favoris / « read later » ne passent jamais en lu, ni ici ni côté compte : un
        // marquage par flux les passerait en lus distants, et la réconciliation les passerait
        // alors en lus locaux au tour suivant. S'il y en a parmi les non-lus du périmètre, on
        // marque à l'unité (poussée article par article, même protection que les lectures
        // simples) au lieu du marquage par flux.
        val excluded = excludedUnreadIds(feedIds)
        // Même repli à l'unité quand le compte ne sait pas pousser un marquage de masse
        // (voir `FeedProvider.bulkMarkAllRead`) : un marquage poussé dans le vide serait
        // rouvert par la réconciliation suivante.
        val bulk = bulkMarkAllReadAvailable(feedIds)
        if (excluded.isEmpty() && bulk) {
            // Sous le verrou des articles : un `storeArticles` concurrent relit les drapeaux puis
            // réécrit la ligne entière, et annulerait ce marquage (définitif pour un flux local,
            // qu'aucun serveur ne rétablit).
            articlesMutex.withLock {
                if (feedIds.isEmpty()) dao.markAllRead(now)
                // Par paquets : un dossier de plus de 999 flux dépassait la limite de
                // variables de SQLite.
                else feedIds.chunked(500).forEach { dao.markFeedsRead(it, now) }
                // Un marquage global part sur **une ligne par compte** (voir `markAllReadRows`) :
                // un compte à session expirée garde ainsi la sienne en file jusqu'à sa
                // reconnexion, au lieu de voir le marquage global retiré après le seul
                // compte joignable.
                val accountIds = if (feedIds.isEmpty()) cloudAccounts().map { it.id } else emptyList()
                dao.enqueueAll(markAllReadRows(feedIds, accountIds))
            }
            // Hors du verrou : la poussée fait du réseau. Pas de barre de progression : elle
            // compte des **lignes** de file (une par flux ou par compte) alors que le marquage
            // en couvre des milliers d'un coup — un total en articles ne bougerait jamais.
            pushQueue()
            return@withContext
        }
        // Même découpage par paquets pour l'énumération et le repli à l'unité.
        markArticlesRead(markableIds(feedIds))
    }

    /**
     * Marquage de masse poussable ? Vrai si **tous** les comptes concernés savent le faire
     * (voir `FeedProvider.bulkMarkAllRead`) : sans ça, on marque article par article, seule
     * façon de ne pas perdre le marquage sur un compte qui ignore les marqueurs de masse.
     */
    private suspend fun bulkMarkAllReadAvailable(feedIds: List<String>): Boolean {
        if (cloudAccounts().isEmpty()) return false
        val services = if (feedIds.isEmpty()) cloudAccounts().map { it.service }
        else feedIds.mapNotNull { dao.subscription(it)?.provider }.map { providerBase(it) }
        return services.isNotEmpty() && services.distinct().all { providerFor(it).bulkMarkAllRead }
    }

    /**
     * Non-lus à ne **jamais** passer en lus en masse (favoris et « Read later »), par paquets
     * d'identifiants de flux : un dossier de plus de 999 flux dépassait la limite de variables
     * de SQLite.
     */
    private suspend fun excludedUnreadIds(feedIds: List<String>): List<String> =
        if (feedIds.isEmpty()) dao.allUnreadExcludedIds()
        else feedIds.chunked(500).flatMap { dao.feedsUnreadExcludedIds(it) }

    /** Non-lus marquables en masse du périmètre, par paquets (voir [excludedUnreadIds]). */
    private suspend fun markableIds(feedIds: List<String>): List<String> =
        if (feedIds.isEmpty()) dao.allMarkableIds()
        else feedIds.chunked(500).flatMap { dao.feedsMarkableIds(it) }

    /**
     * Marque des articles lus à l'unité (menu « plus récents/anciens », repli du « tout
     * marquer lu » quand des favoris/read later traînent). Les favoris/read later n'y entrent
     * jamais : filtrés par l'appelant via l'étoile effective (voir `starState`), et poussés
     * article par article côté compte — sinon un marquage de flux les passerait en lus
     * distants et la réconciliation les repasserait en lus au tour suivant.
     */
    suspend fun markArticlesRead(ids: List<String>) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        // Mise à jour et mise en file sous le verrou des articles : `storeArticles` lit les
        // drapeaux puis remplace la ligne entière, et un marquage glissé entre les deux serait
        // perdu (irréparable pour un flux local). La poussée reste dehors : elle fait du réseau.
        val rows = articlesMutex.withLock {
            ids.chunked(500).forEach { dao.markIdsRead(it, now) }
            if (cloudAccounts().isEmpty()) 0 else {
                val actions = ids.chunked(500).flatMap { chunk ->
                    val feeds = dao.feedOfIds(chunk).associate { it.id to it.feedId }
                    chunk.map { SyncActionEntity(articleId = it, feedId = feeds[it].orEmpty(), kind = "read") }
                }
                dao.enqueueAll(actions)
                actions.size
            }
        }
        if (rows > 0) pushWithProgress(rows)
    }
    /**
     * Inverse de [markArticlesRead] (bouton « Annuler » après un marquage groupé) : les
     * articles repassent en non-lus localement et côté compte (file « unread »), avec la
     * même granularité à l'unité — jamais de passage en lu massif dans l'autre sens.
     */
    suspend fun markArticlesUnread(ids: List<String>) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        // Même verrou que [markArticlesRead] (voir sa remarque).
        val rows = articlesMutex.withLock {
            ids.chunked(500).forEach { dao.markIdsUnread(it) }
            if (cloudAccounts().isEmpty()) 0 else {
                val actions = ids.chunked(500).flatMap { chunk ->
                    val feeds = dao.feedOfIds(chunk).associate { it.id to it.feedId }
                    chunk.map { SyncActionEntity(articleId = it, feedId = feeds[it].orEmpty(), kind = "unread") }
                }
                dao.enqueueAll(actions)
                actions.size
            }
        }
        if (rows > 0) pushWithProgress(rows)
    }
    /**
     * Pousse la file en publiant l'avancement dans [bulkProgress] à partir de [PUSH_BAR_MIN]
     * lignes (en deçà, la barre clignoterait pour rien).
     *
     * La page de file reste à 100 lignes : c'est un **envoi groupé** par page, pas un appel par
     * article — la découper pour faire avancer la barre multiplierait les appels réseau sans
     * nécessité. L'avancement suit donc les envois réels.
     *
     * **Annulation en cours de marquage** : une seconde opération (l'« Annuler » d'un marquage
     * groupé) rejoint la barre au lieu de la remettre à zéro — son total s'ajoute et les lignes
     * déjà parties restent comptées. Sans cela, la barre se vidait, se remplissait jusqu'à
     * l'ancien total et y restait pleine pendant que la file continuait de grossir.
     */
    private suspend fun pushWithProgress(rows: Int) {
        if (rows < PUSH_BAR_MIN) {
            pushQueue()
            return
        }
        synchronized(bulkBarLock) {
            if (bulkBarUsers == 0) { bulkBarTotal = 0; bulkBarDone = 0 }
            bulkBarUsers++
            bulkBarTotal += rows
        }
        publishBulkProgress(0)
        try {
            pushQueue { added -> publishBulkProgress(added) }
        } finally {
            synchronized(bulkBarLock) {
                bulkBarUsers--
                if (bulkBarUsers == 0) bulkProgress.value = null
            }
        }
    }

    /** Ajoute les lignes réellement parties (jamais plus que le total annoncé) et publie. */
    private fun publishBulkProgress(added: Int) {
        synchronized(bulkBarLock) {
            bulkBarDone = (bulkBarDone + added).coerceAtMost(bulkBarTotal)
            bulkProgress.value = BulkProgress(bulkBarDone, bulkBarTotal)
        }
    }
    /** Non-lus marquables en masse du périmètre (voir `markAllRead`) : l'annulation sait quoi rouvrir. */
    suspend fun allMarkableIds(): List<String> = withContext(Dispatchers.IO) { markableIds(emptyList()) }
    /** Variante par flux (voir `markAllRead`). */
    suspend fun feedsMarkableIds(feedIds: List<String>): List<String> = withContext(Dispatchers.IO) {
        markableIds(feedIds)
    }
    /**
     * Enregistre une lecture, ou complète celle en cours.
     *
     * Le chronomètre de l'écran article s'arrête quand l'application passe en arrière-plan
     * (Chrome, écran éteint) et reprend au retour : chaque arrêt écrit le total de la visite sous
     * la même ouverture ([openedAt], l'heure d'arrivée sur l'article), sinon un aller-retour
     * compterait deux lectures pour un seul article. Seul le temps au premier plan est compté.
     */
    suspend fun logReading(articleId: String, feedId: String, openedAt: Long, durationSec: Int) {
        val done = dao.updateReading(articleId, openedAt, durationSec, durationSec > 15)
        if (done == 0) {
            dao.logReading(
                ReadingEventEntity(
                    articleId = articleId,
                    feedId = feedId,
                    openedAt = openedAt,
                    durationSec = durationSec,
                    completed = durationSec > 15
                )
            )
        }
    }

    // ----- Article complet (double-tap) -----
    /** Issue d'une demande d'article complet : l'écran en tire le message affiché. */
    enum class FullOutcome { OK, BLOCKED, FAILED }

    /**
     * [html] n'est renseigné que sur [FullOutcome.OK] : en cas d'échec l'écran reste sur la version
     * du flux (voir `feedHtml`), plutôt que d'afficher un extrait tronqué ou un cache vérolé.
     */
    data class FullFetch(val html: String?, val outcome: FullOutcome = FullOutcome.FAILED)

    suspend fun ensureFull(id: String): FullFetch = withContext(Dispatchers.IO) {
        val a = dao.article(id) ?: return@withContext FullFetch(null, FullOutcome.OK)
        if (a.fullFetched && Readability.isUsableFull(a.content)) {
            return@withContext FullFetch(a.content, FullOutcome.OK)
        }
        if (a.url.isBlank()) return@withContext FullFetch(null, FullOutcome.BLOCKED)
        return@withContext when (val r = Readability.fetchFullResult(a.url)) {
            is Readability.FullResult.Ok -> {
                // La version du flux est mise de côté avant d'être écrasée (voir le DAO) : c'est
                // elle que « Revenir à l'extrait RSS » doit retrouver, pas le petit extrait.
                // Le HTML est plafonné : une page de plusieurs Mo en base ferait échouer toute
                // lecture de la ligne (fenêtre de curseur d'Android, ~2 Mo).
                val html = capArticleHtml(r.html) ?: r.html
                // Sous le verrou des articles : `storeArticles` relit les drapeaux puis
                // remplace la ligne entière, et écraserait cette extraction (Readability
                // « disparaît » quand on ouvre un article pendant une synchro).
                articlesMutex.withLock { dao.saveExtractedContent(id, html, fromFeed = !a.fullFetched) }
                dao.logExtract(ExtractEventEntity(articleId = id, feedId = a.feedId, ok = true))
                FullFetch(html, FullOutcome.OK)
            }
            is Readability.FullResult.Blocked -> {
                // Purge une extraction vérolée restée en cache — mais pas un contenu de flux :
                // un flux « complet » en donne plus que l'extrait RSS, et le remplacer par lui
                // perdrait le corps de l'article (cas de Next).
                val summary = a.summary
                if (a.fullFetched && !summary.isNullOrBlank()) {
                    articlesMutex.withLock { dao.revertFullContent(id, summary) }
                }
                dao.logExtract(ExtractEventEntity(articleId = id, feedId = a.feedId, ok = false))
                FullFetch(null, FullOutcome.BLOCKED)
            }
            is Readability.FullResult.Failed -> {
                dao.logExtract(ExtractEventEntity(articleId = id, feedId = a.feedId, ok = false))
                FullFetch(null, FullOutcome.FAILED)
            }
        }
    }

    /**
     * Coupe « article complet » d'un article : la version du flux redevient son contenu (voir
     * ArticleScreen). L'annulation vaut pour les réouvertures de CET article — le mode épinglé
     * par l'icône, lui, est celui de la session et reste piloté par `readabilityOn`.
     */
    suspend fun revertFullContent(id: String, html: String) = withContext(Dispatchers.IO) {
        // Même verrou que `ensureFull` : une resynchronisation qui relit les drapeaux puis
        // réécrit la ligne annulerait la coupe (l'extrait reviendrait à la réouverture).
        articlesMutex.withLock { dao.revertFullContent(id, html) }
    }

    // ----- Sync descendante -----

    /**
     * Un réseau utilisable est-il disponible ? Sans lui, une synchronisation ne peut
     * rien récupérer — l'appelant affiche « pas de réseau » au lieu d'échouer en vague.
     */
    fun isOnline(): Boolean {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Étape de synchronisation en cours, manuelle ou lancement ; `null` = aucune.
     * Le modèle la recopie dans `syncMsg` (en ignorant les nulls)
     * pour le bandeau : une seule source pour les étapes, quel que soit l'appelant.
     * Remis à null en fin de passe (voir les `finally`) : sans cela un écran rouvert
     * dans le même processus rejouait la dernière étape.
     * Écrit depuis des fils IO (StateFlow thread-safe), lu sur le fil principal.
     */
    val syncStep = MutableStateFlow<String?>(null)

    /**
     * Listes à rafraîchir : émis quand le contenu stocké change sous les pieds de l'interface
     * (abonnements approvisionnés, fin de passe articles ou « Read later »), pour que l'accueil
     * et les compteurs suivent sans attendre la fin de la synchronisation. Le modèle collecte
     * et relance son remplissage — sans effet sur le bandeau, qui suit [syncStep].
     */
    val listsChanged = MutableSharedFlow<Unit>(extraBufferCapacity = 16)

    /**
     * Avancement d'un marquage groupé qui part **article par article** vers le compte :
     * annulation d'un « tout marquer lu » (toujours à l'unité), repli quand le service ne sait pas
     * marquer en masse, menu « plus récents/anciens ». La barre du bas le montre ; nul en dehors
     * de ces opérations, et muet en deçà de [PUSH_BAR_MIN] lignes.
     */
    val bulkProgress = MutableStateFlow<BulkProgress?>(null)

    /** Opérations qui tiennent la barre ouverte, total annoncé et lignes déjà parties. */
    private val bulkBarLock = Any()
    private var bulkBarUsers = 0
    private var bulkBarTotal = 0
    private var bulkBarDone = 0

    /** Signale que les listes doivent se rafraîchir (voir [listsChanged]). Ne suspend jamais. */
    fun pokeLists() {
        listsChanged.tryEmit(Unit)
    }

    /**
     * Échecs de la synchronisation en cours, **un par compte** (libellé → motif) : plusieurs
     * comptes synchronisent en parallèle, et un seul champ « dernier 429 » perdait les autres
     * (le message final n'en nommait qu'un). Le bandeau résume, « Voir le détail » les liste.
     * Rempli depuis des fils IO, vidé au début de chaque pipeline.
     */
    private val rateFailures = java.util.concurrent.ConcurrentHashMap<String, RateLimit>()

    /** Copie stable pour l'interface (le message final et la modale de détail). */
    val syncFailures: Map<String, RateLimit> get() = rateFailures.toMap()

    /**
     * Images que la dernière passe ([syncImages]) n'a pas pu récupérer, l'article d'où chacune
     * vient : un timeout, un 404 ou une image illisible ne fait **pas** échouer la
     * synchronisation — l'heure de synchro est mise à jour, le message final n'en donne que le
     * nombre et le bandeau propose le détail. Vide = tout est passé.
     */
    @Volatile var imageFailures: List<FailedImage> = emptyList()
        private set

    /** La passe images s'est interrompue sur une erreur inattendue : dite au message final. */
    @Volatile var imagesInterrupted: Boolean = false
        private set

    /** Relevé des vignettes manquantes déjà fait : il coûte une vérification disque par URL. */
    @Volatile private var thumbsAudited = false

    /**
     * Mémorise un 429 (avec son `Retry-After`) sans avaler l'erreur : les échecs par compte
     * restent contenus, mais le message final dira que la synchro n'a pas pu avoir lieu.
     */
    fun noteRateLimit(e: Throwable, service: String) {
        rateLimitOf(e, service)?.let { rateFailures[service] = it }
    }

    /**
     * Comptes dont la synchronisation a **échoué** à la dernière passe (identifiant de compte →
     * cause courte) : un délai dépassé, une erreur DNS ou un HTTP 500 sur un compte comptait zéro
     * article, et la synchro annonçait « Synchronisation terminée » comme si tout était passé.
     * La clé est l'**identifiant** et non le libellé : deux comptes du même service se
     * masquaient l'un l'autre.
     */
    private val failuresByAccount = java.util.concurrent.ConcurrentHashMap<String, String>()
    val accountFailures: Map<String, String> get() = failuresByAccount.toMap()

    /** Verrou du journal : lecture-modification-écriture de [Prefs.SYNC_LOG]. */
    private val syncLogMutex = Mutex()

    /**
     * Ajoute une ligne au journal de synchronisation (48 heures, voir `data/SyncLog.kt`). Un échec
     * d'écriture est avalé : un journal ne doit jamais faire échouer une passe.
     */
    suspend fun logSync(
        kind: String,
        who: String,
        msg: String,
        feedId: String? = null,
        link: String? = null
    ) {
        runCatching {
            syncLogMutex.withLock {
                val now = System.currentTimeMillis()
                val current = decodeSyncLog(prefs.data.first()[Prefs.SYNC_LOG])
                prefs.set(
                    Prefs.SYNC_LOG,
                    encodeSyncLog(
                        appendSyncLog(current, SyncLogEvent(now, kind, who, feedId, msg, link), now)
                    )
                )
            }
        }
    }

    /** Journal des 48 dernières heures, du plus récent au plus ancien. */
    suspend fun syncLog(): List<SyncLogEvent> {
        val now = System.currentTimeMillis()
        return decodeSyncLog(runCatching { prefs.data.first()[Prefs.SYNC_LOG] }.getOrNull())
            .filter { it.at >= now - SYNC_LOG_KEEP_MS }
            .sortedByDescending { it.at }
    }

    /** Cause courte d'un échec de compte, pour le message final. */
    private fun syncFailureCause(e: Throwable): String = when (e) {
        is java.net.SocketTimeoutException -> "délai dépassé"
        is java.io.IOException -> "réseau indisponible"
        is retrofit2.HttpException -> "HTTP ${e.code()}"
        else -> e::class.java.simpleName.ifBlank { "erreur" }
    }

    /**
     * De quoi synchroniser ? Un compte cloud ou au moins un abonnement (local ou orphelin).
     * Sans source, la synchronisation de lancement ne part pas : premier démarrage ou après
     * déconnexion, elle n'aurait rien à récupérer.
     */
    suspend fun hasSources(): Boolean = cloudAccounts().isNotEmpty() || dao.subscriptions().isNotEmpty()

    /**
     * Toutes les sessions cloud sont-elles marquées expirées, sans un seul flux local pour
     * prendre le relais ? Les étapes qui suivent la réception (images, « Read later »,
     * favicons) n'auraient alors rien à récupérer : le tableau répondrait 401 à nouveau.
     * Le passage par les articles, lui, reste fait — c'est lui qui lève le drapeau quand le
     * service répond de nouveau.
     */
    private suspend fun allCloudSessionsExpired(): Boolean {
        val accounts = cloudAccounts()
        return allSessionsDead(
            accountIds = accounts.map { it.id },
            expiredIds = expiredAccounts(),
            hasLocalFeeds = dao.subscriptions().any { isLocalProvider(it.provider) }
        )
    }

    /**
     * Pipeline de synchronisation complet, commun à tous les déclencheurs : file
     * montante, articles (+ taille), puis miniatures et « Read later » en parallèle,
     * et favicons — **quand la passe est due** (voir [faviconsDue] : première fois, abonnement
     * arrivé depuis, cache vidé, une fois par mois), ce qui rend l'étape inoffensive au
     * lancement comme au bouton, et seulement s'il y a des abonnements.
     * Publie les étapes dans [syncStep] au fil de l'eau et recule
     * [Prefs.LAST_SYNC_AT] en cas de succès (lève en cas d'échec, comme avant).
     * Le verrou partagé, l'indicateur et le message final restent à l'appelant
     * (verrou déjà acquis ici).
     *
     * Images et « Read later » partent ensemble : le Read later est bref (1 appel
     * par compte) et silencieux — le bandeau garde le compteur des images. Le
     * [supervisorScope] préserve la sémantique d'échec séquentielle : chaque branche
     * va au bout, la première exception remonte et annule le succès (pas de
     * [Prefs.LAST_SYNC_AT]) — sans qu'un échec des images n'interrompe le tableau,
     * ni l'inverse. La taille ayant déjà eu lieu dans [syncDown], aucun article que le
     * Read later marque ne peut être supprimé entre-temps.
     */
    suspend fun syncPipeline(): Int {
        // Un seul pipeline à la fois (verrou partagé) : ces drapeaux sont ceux de la synchro
        // en cours, lus par le message final.
        rateFailures.clear()
        failuresByAccount.clear()
        // Passe précédente : le message final ne doit pas reparler de ses flux en échec.
        imageFailures = emptyList()
        imagesInterrupted = false
        val t0 = System.currentTimeMillis()
        try {
        if (hasPendingSync()) syncStep.value = "Envoi des modifications…"
        val tPush = System.currentTimeMillis()
        pushQueue()
        val tDown = System.currentTimeMillis()
        syncStep.value = "Réception des articles…"
        val n = syncDown(withThumbs = false, onSource = { src -> syncStep.value = "Réception des articles… ($src)" })
        val tImg = System.currentTimeMillis()
        // Session morte et rien de local : les images, le tableau « Read later » et les
        // favicons ne récupéreraient rien (le tableau répondrait 401 à nouveau). La passe
        // s'arrête sur les articles, et le bandeau annonce la reconnexion.
        val deadSession = allCloudSessionsExpired()
        val withThumbs = !deadSession && imagesAllowed()
        if (withThumbs) syncStep.value = "Téléchargement des images…"
        if (!deadSession) supervisorScope {
            val thumbs = async {
                if (withThumbs) syncImagesSafely { done, total -> syncStep.value = "Téléchargement des images… $done/$total" }
            }
            val later = async { syncReadLater() }
            thumbs.await()
            later.await()
        }
        // Règles de recherche actives : après la réception, sur la base à jour (voir `applyRules`).
        // Jamais avaler l'annulation : une synchro annulée (déconnexion, changement de compte)
        // continuerait son pipeline et poserait `LAST_SYNC_AT`, jugeant la bibliothèque à jour
        // alors qu'elle ne l'est pas — la passe suivante serait alors sautée.
        try { applyRules() } catch (e: CancellationException) { throw e } catch (_: Exception) { }
        val tFav = System.currentTimeMillis()
        if (withThumbs) syncFaviconsIfNeeded()
        // Toute synchro bien finie recule le garde-fou : le lancement suivant saute si
        // elle date de moins de X minutes. Un compte en échec ne compte pas comme réussi :
        // sinon un retry du worker se croit frais et saute la passe.
        if (failuresByAccount.isEmpty()) {
            prefs.set(Prefs.LAST_SYNC_AT, System.currentTimeMillis())
        }
        // Journal (48 heures) : la réussite globale, ou une ligne par compte en échec avec sa cause.
        if (failuresByAccount.isEmpty()) {
            logSync(SyncLogKind.OK, "", "Synchronisation terminée")
        } else {
            val labels = cloudAccounts().associate { it.id to it.label }
            failuresByAccount.forEach { (id, cause) ->
                logSync(SyncLogKind.ERROR, labels[id] ?: id, cause)
            }
        }
        // Copie automatique (flux locaux, favoris, lus) : c'est elle que la sauvegarde Google
        // emporte, la base en étant exclue. Réécrite après chaque passe réussie.
        writeAutoBackup()
        // Chronométrage par phase (poussée, descente, images+tableau, favicons) : la descente
        // et les images dominent à tour de rôle selon les nouveautés — sans lui on optimise à l'aveugle.
        android.util.Log.i("PressIA", "pipeline: montée=${tDown - tPush}ms descente=${tImg - tDown}ms images+tableau=${tFav - tImg}ms favicons=${System.currentTimeMillis() - tFav}ms total=${System.currentTimeMillis() - t0}ms")
        return n
        } finally {
            // Plus aucune étape : sans cela l'écran rouvert plus tard dans le même processus
            // rejouait la dernière étape en bandeau (« Récupération des favicons… »).
            // Le message final passe par `syncMsg` (qui ignore les nulls), pas d'interruption.
            syncStep.value = null
        }
    }

    /**
     * Récupère les articles de tous les comptes et renvoie le **nombre de nouveaux articles**
     * enregistrés, pas le total reçu : annoncer « 240 articles récupérés » à chaque
     * synchronisation alors que tout était déjà connu rend le message illisible.
     *
     * Chaque compte est traité séparément avec son propre jeton et ses propres dossiers.
     *
     * [onSource] annonce chaque source contactée (« flux locaux », « Feedly »…) : le bandeau
     * précise ainsi d'où viennent les articles. Appelé depuis des fils IO (comme [onProgress]
     * de [syncImages]) ; les comptes cloud partent en parallèle, l'ordre varie.
     */
    suspend fun syncDown(feedId: String? = null, withThumbs: Boolean = true, onSource: ((String) -> Unit)? = null, retryX404: Boolean = false): Int = withContext(Dispatchers.IO) {
        val max = maxItems()
        val t0 = System.currentTimeMillis()
        var added = 0
        // Comptes cloud et flux locaux partent **ensemble** : les flux locaux étaient attendus
        // avant les comptes, si bien qu'un flux injoignable (15 s de délai) retardait toute la
        // synchro des comptes. Les écritures concurrentes sont sérialisées par Room, et le
        // verrou de synchro couvre les champs partagés du fournisseur local.
        val owner = feedId?.let { dao.subscription(it)?.provider }
        added += coroutineScope {
            val localJob = async {
                // Flux RSS saisis à la main : sans compte, donc toujours synchronisés.
                runCatching {
                    // Seuls les flux « local » : les abonnements d'un compte ont une URL de flux
                    // interne (« feed/… ») que le lecteur local ne sait pas interroger.
                    val localFeeds = repairLocalFeeds(dao.subscriptions().filter { isLocalProvider(it.provider) })
                    if (localFeeds.isNotEmpty()) onSource?.invoke("flux locaux")
                    // Les flux et les rappels sont des **paramètres de la passe**, pas des champs
                    // d'un singleton : deux passes qui se chevauchent (passe de fond + ajout d'un
                    // flux local) n'écrasaient plus le compteur de bandeau de la première.
                    val localPass = LocalProvider.LocalFeeds(
                        feeds = localFeeds,
                        // Uniquement à l'ajout d'un flux : le relais X répond parfois 404 à tort
                        // (voir LocalRssFetcher.fetchX). Les passes ordinaires n'essaient qu'une fois.
                        retryX404 = retryX404,
                        // Un flux nommé au fil de la réception : sans cela le bandeau restait sur
                        // « flux locaux » pendant que plusieurs dizaines de flux défilaient.
                        onFeed = { label, done, total ->
                            syncStep.value = "Réception des articles… (flux locaux $done/$total : $label)"
                        },
                        // Flux en échec : une ligne du journal par flux, avec son identifiant.
                        onError = { id, label, err -> logSync(SyncLogKind.ERROR, label, err, id) }
                    )
                    var n = 0
                    // Les articles arrivent **lot par lot** : le dépôt les écrit au fil de l'eau.
                    // Avant, tous les flux étaient concatenés en une seule liste — un parc de
                    // flux locaux pouvait alors rendre des dizaines de milliers d'articles
                    // (des centaines de Mo de HTML) d'un coup.
                    local.streamFlow(localPass, feedId, max).collect { batch ->
                        // Nom du flux : il remplace l'URL, seule étiquette possible d'un flux
                        // saisi à la main (« youtube.com » → « Talks with a Spy »).
                        batch.feedTitles.forEach { (id, title) -> dao.setFeedTitle(id, title) }
                        // keepRead : le flux RSS ne porte aucun état de lecture, tout article
                        // déjà connu garde donc son lu/non-lu local (voir `storeArticles`).
                        // Par paquets : sans plafond, un lot peut rendre des milliers
                        // d'articles (mémoire et transaction).
                        n += batch.articles.chunked(500).sumOf { storeArticles(it, keepRead = true) }
                    }
                    android.util.Log.i("PressIA", "flux locaux : ${localFeeds.size} flux interrogés, $n articles")
                    n
                }.onFailure {
                    // Ne jamais avaler l'annulation (déconnexion en cours de passe).
                    if (it is CancellationException) throw it
                    android.util.Log.e("PressIA", "sync local failed", it)
                }.getOrDefault(0)
            }
            // Comptes cloud en parallèle : chacun a son jeton et ses propres dossiers, et les
            // écritures concurrentes sont sérialisées par Room. Sur un flux précis, seul le
            // compte qui le détient est interrogé.
            val accounts = cloudAccounts()
            // Libellé **du compte** (et non du service) : deux comptes Feedly doivent rester
            // distinguables dans l'avancement comme dans le rapport d'échec.
            val labels = accounts.associate { it.id to feedAccountLabel(it.id, accounts) }
            val cloudAdded = accounts
                .filter { owner == null || sameAccount(owner, it.id) }
                .map { account ->
                    async {
                        val label = labels[account.id] ?: account.label
                        onSource?.invoke(label)
                        // Avancement de la réception par flux (découverte d'un flux jamais
                        // approvisionné, puis rattrapage des flux en retard) : c'est la partie
                        // longue d'un compte, et sans compteur le bandeau semble figé. Le pas est
                        // celui du compte ; plusieurs comptes en parallèle partagent le bandeau,
                        // comme l'étape elle-même.
                        val step: (Int, Int) -> Unit = { d, t ->
                            syncStep.value = "Réception des articles… ($label, flux $d/$t)"
                        }
                        runCatching { syncAccount(account, feedId, max, step) }
                            .onFailure {
                                // Ne jamais avaler l'annulation : sinon la synchro
                                // « annulée » continue en tâche de fond (résurrection
                                // d'articles après une déconnexion, verrou jamais rendu).
                                if (it is CancellationException) throw it
                                noteRateLimit(it, account.label)
                                // Clé = identifiant du compte : le libellé du service seul
                                // faisait écraser l'échec d'un compte Feedly par l'autre.
                                failuresByAccount[account.id] = syncFailureCause(it)
                                android.util.Log.e("PressIA", "sync ${account.id} failed", it)
                            }
                            .getOrDefault(0)
                    }
                }.awaitAll().sum()
            localJob.await() + cloudAdded
        }
        // Bloc de fin, décomposé (une ligne de log par passe) : ces quatre opérations balaient
        // toutes la table `articles`, dont les lignes portent le HTML du corps — un seul chiffre
        // global ne disait pas laquelle pesait, et c'est ce qu'il faut savoir avant de fusionner
        // les scans (quotaCounts, overQuotaFeedIds, expiredArticleIds, orphelins).
        var tTail = System.currentTimeMillis()
        replayRestoredStarred()
        replayRestoredRead()
        val msReplay = System.currentTimeMillis() - tTail
        tTail = System.currentTimeMillis()
        val prunedImages = pruneArticles()
        val msPrune = System.currentTimeMillis() - tTail
        tTail = System.currentTimeMillis()
        // Articles sans flux (passe interrompue, flux retiré hors des chemins qui purgent) :
        // ils restaient visibles dans le global et les non-lus, sans compte pour les expliquer.
        // Favoris et « Read later » d'un flux non abonné sont exclus : le tableau d'un compte en
        // contient, et ils n'ont pas à disparaître à la première synchronisation. Leurs images
        // se relèvent avant la suppression : après, plus rien ne les réclame.
        val orphanImages = imagesOf(htmlSizesOf(dao.orphanArticleIds(unsavedOnly = 1)))
        dao.deleteUnsavedOrphanArticles()
        val msOrphans = System.currentTimeMillis() - tTail
        tTail = System.currentTimeMillis()
        // Fichiers de miniatures qu'aucun article ne réclame (URL d'image remplacée, passe
        // interrompue, suppression faite hors des chemins qui purgent eux-mêmes) : la fin de
        // synchro est le moment où la table des articles est fraîche. **Seule** passe du
        // balayage ici : `pruneArticles` ne le fait plus (il listait le dossier deux fois de
        // suite quand la taille avait supprimé quelque chose). Les images pleine taille des
        // articles partis suivent dans le cache Coil.
        val keptThumbs = gcThumbs()
        purgeImages((prunedImages + orphanImages).filterNot { it in keptThumbs })
        val msThumbs = System.currentTimeMillis() - tTail
        android.util.Log.i(
            "PressIA",
            "syncDown fin: rejeux=${msReplay}ms taille=${msPrune}ms orphelins=${msOrphans}ms " +
                "miniatures=${msThumbs}ms (total=${msReplay + msPrune + msOrphans + msThumbs}ms)"
        )
        // Listes et compteurs à jour avant la (longue) passe miniatures : l'accueil n'attend
        // pas la fin de la synchronisation. Les listes d'articles, elles, sont réactives.
        pokeLists()
        // Les images peuvent être sorties pour annoncer leur propre étape (synchro manuelle) :
        // par défaut elles suivent les articles, comme avant. Le compteur s'affiche aussi ici
        // (ajout d'un flux local), sinon la première synchronisation restait muette des minutes.
        if (withThumbs) syncImagesSafely { done, total -> syncStep.value = "Téléchargement des images… $done/$total" }
        android.util.Log.i("PressIA", "syncDown: $added nouveaux en ${System.currentTimeMillis() - t0} ms")
        added
    }

    /**
     * Le « Wi-Fi uniquement » bloque-t-il les téléchargements ? Vrai si le réglage est actif
     * et que le réseau courant n'est ni Wi-Fi ni Ethernet.
     */
    fun isWifiOnlyBlocked(wifiOnly: Boolean): Boolean {
        if (!wifiOnly) return false
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return true
        return !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && !caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    /**
     * Téléchargement d'images autorisé en ce moment ? Faux si « Images hors-ligne » est coupé,
     * ou si « Wi-Fi uniquement » est actif hors Wi-Fi/Ethernet : même une passe manuelle sur
     * données mobiles ne doit pas vider le forfait.
     */
    suspend fun imagesAllowed(): Boolean {
        val data = prefs.data.first()
        if (data[Prefs.IMAGES_OFFLINE] == false) return false
        return !isWifiOnlyBlocked(data[Prefs.WIFI_ONLY] ?: true)
    }

    /**
     * Récupère les images manquantes des articles — la miniature déclarée par le flux **et** les
     * images du corps —, les articles les plus récents d'abord, sans borne : la première
     * synchronisation télécharge tout le stock (c'est normal qu'elle soit lente), les suivantes
     * ne récupèrent que les nouveautés. Y compris tout le stock après un vidage du cache, le
     * suivi [ArticleEntity.imageCached] ayant alors été réinitialisé.
     *
     * La miniature déclarée va dans [ThumbStore] : un fichier au gabarit, jamais évincé, que
     * l'écran article affiche en priorité (voir `thumbModel`) — le retélécharger n'aurait aucun
     * sens. Les images du corps vont dans le cache disque de Coil, comme les favicons
     * ([prefetchImage]) : ce sont des images pleine taille, en trop grand nombre pour un fichier
     * dédié, et Coil les sert ensuite sans requête à l'affichage. Une URL déjà servie par un
     * fichier local est donc sautée, et une URL partagée par plusieurs articles n'est demandée
     * qu'une fois (l'attente du réseau reste bornée à six requêtes à la fois).
     *
     * Inactif si « Images hors-ligne » est coupé, ou si « Wi-Fi uniquement » est actif hors
     * Wi-Fi/Ethernet : une passe manuelle sur données mobiles ne doit pas vider le forfait.
     * Idempotent : seules les URLs manquantes sont téléchargées.
     *
     * [onProgress] est appelé sur le fil IO avec le nombre déjà téléchargé et le total —
     * d'abord `0/total` dès le départ (le total est connu aussitôt la requête faite), puis au
     * plus toutes les 200 ms, et toujours à la fin. Le palier est temporel plutôt que par
     * nombre : ~5 affichages/s quel que soit le débit — ni inondation du bandeau quand les
     * fichiers répondent aussitôt (déjà en cache), ni compteur figé quand le réseau traîne.
     * Seules les réussites incrémentent : des URL en échec ou lentes retardent les paliers,
     * mais le total s'affiche sans attendre.
     */
    private suspend fun syncImages(onProgress: ((done: Int, total: Int) -> Unit)? = null): Int =
        imagesMutex.withLock { syncImagesLocked(onProgress) }

    /**
     * Passe images **non bloquante** : une erreur inattendue (base, verrou, réponse illisible) est
     * journalisée et signalée au message final, mais ne fait pas échouer la synchronisation.
     * Les timeouts d'une image, eux, sont déjà comptés dans [imageFailures] ; l'heure de
     * synchro doit avancer dès lors que les articles et le reste sont passés.
     */
    private suspend fun syncImagesSafely(onProgress: ((done: Int, total: Int) -> Unit)? = null) {
        runCatching { syncImages(onProgress) }.onFailure { e ->
            if (e is CancellationException) throw e
            imagesInterrupted = true
            android.util.Log.e("PressIA", "images non récupérées", e)
        }
    }

    /**
     * Corps de [syncImages], sous son verrou (voir [imagesMutex]) : jamais deux passes en
     * parallèle sur les mêmes articles.
     */
    private suspend fun syncImagesLocked(onProgress: ((done: Int, total: Int) -> Unit)? = null): Int = withContext(Dispatchers.IO) {
        // Résultat de la passe précédente : chaque passe repart d'une ardoise propre.
        imageFailures = emptyList()
        imagesInterrupted = false
        if (!imagesAllowed()) return@withContext 0
        val rows = dao.articlesPendingImages()
        // Miniatures annoncées comme téléchargées dont le fichier a disparu (purge, cache vidé
        // à la main, synchronisation interrompue) : le drapeau seul ne suffit pas, sans ce
        // contrôle la vignette ne revenait jamais. Une fois par lancement : sur une grosse
        // bibliothèque, ce relevé complet coûtait plus que tout le reste de la passe.
        val lostThumbs = if (thumbsAudited) emptyList() else {
            thumbsAudited = true
            dao.cachedThumbUrls().filter { ThumbStore.cachedFile(ctx, it.imageUrl) == null }
        }
        val lostThumbUrls = lostThumbs.map { it.imageUrl }
        if (rows.isEmpty() && lostThumbs.isEmpty()) return@withContext 0
        // URLs attendues, article par article (miniature déclarée puis corps) : relevées une
        // seule fois, elles servent au téléchargement comme au marquage final. Les colonnes
        // lourdes (summary, content) sont relues **par paquets de 200** : charger le HTML de
        // toute la file d'un coup (des milliers d'articles) tenait des centaines de Mo en RAM.
        val perArticle = ArrayList<Pair<String, List<String>>>(rows.size)
        val byId = rows.associateBy { it.id }
        // Paquets bornés par la taille du HTML (et non par un nombre fixe) : 200 lignes de
        // 300 Ko saturaient la fenêtre de curseur Android (~2 Mo).
        chunkByHtmlSize(rows.map { it.id to it.htmlSize }).forEach { chunk ->
            val media = dao.mediaOfIds(chunk).associateBy { it.id }
            chunk.forEach { id ->
                val m = media[id]
                val row = byId.getValue(id)
                perArticle += id to articleImageUrls(row.imageUrl, m?.content, m?.summary, row.url)
            }
        }
        val thumbs = (rows.mapNotNull { r -> r.imageUrl?.trim()?.takeIf { it.startsWith("http") } } + lostThumbUrls).toHashSet()
        // Ordre = priorité : la requête rend les articles les plus récents d'abord, et pour
        // chacun sa miniature puis les images de son corps. Deux tas (toutes les miniatures,
        // puis tous les corps) reléguaient les images du dernier article derrière celles de la
        // veille, alors que six téléchargements seulement tournent à la fois.
        val work = pendingImageWork(perArticle, lostThumbUrls, thumbs)
        if (work.isEmpty()) {
            // Articles sans image : marqués tout de suite, sinon leur HTML serait relu à chaque
            // synchronisation sans rien à faire.
            markImagesCached(rows.map { it.id })
            return@withContext 0
        }
        val total = work.size
        onProgress?.invoke(0, total)
        val (maxW, maxH) = ThumbStore.maxThumbSize(ctx)
        val permits = Semaphore(6)
        // Images **terminées** (réussies ou non) : un échec compte aussi, sinon le compteur se
        // fige sur « 42/78 » pendant que les images restantes épuisent leur délai (30 s chacune,
        // six à la fois) et la synchronisation semble bloquée alors qu'elle avance.
        val doneCount = AtomicInteger(0)
        // Dernier affichage publié (horloge monotone) : les 6 téléchargements parallèles
        // partagent ce garde-fou via compareAndSet, sans verrou.
        val lastPublish = AtomicLong(0L)
        val done = ArrayList<String?>(work.size)
        // Téléchargement **par paquets** : la liste `work` peut porter plusieurs milliers
        // d'adresses (première synchro d'un gros compte), et un `async` par URL lançait autant de
        // coroutines que d'images avant d'attendre la première — le `Semaphore(6)` borne le
        // réseau, pas la mémoire. Les paquets gardent l'ordre de priorité de `work`.
        work.chunked(IMAGE_BATCH).forEach { batch ->
            done += coroutineScope {
                batch.map { (url, isThumb) ->
                    async {
                        val reason = permits.withPermit {
                            if (isThumb) ThumbStore.fetch(ctx, url, maxW, maxH)
                            // Image du corps déjà présente en local (miniature d'un autre article,
                            // image partagée) : rien à demander.
                            else if (ThumbStore.cachedFile(ctx, url) != null) null
                            else prefetchImage(url)
                        }
                        if (onProgress != null) {
                            val n = doneCount.incrementAndGet()
                            if (n == total) {
                                onProgress(n, total)
                            } else {
                                val now = android.os.SystemClock.uptimeMillis()
                                val prev = lastPublish.get()
                                if (now - prev >= 200 && lastPublish.compareAndSet(prev, now)) {
                                    onProgress(n, total)
                                }
                            }
                        }
                        reason
                    }
                }.awaitAll()
            }
        }
        onProgress?.invoke(doneCount.get().coerceAtMost(total), total)
        // Marquage groupé, article par article : un article dont une seule image manque reste
        // en attente (elle serait sinon jamais reprise). Une requête par paquet.
        val okUrls = work.filterIndexed { i, _ -> done[i] == null }.mapTo(HashSet()) { it.first }
        val complete = perArticle.filter { (_, urls) ->
            urls.all { it in okUrls || ThumbStore.cachedFile(ctx, it) != null }
        }.mapTo(HashSet()) { (id, _) -> id }
        markImagesCached(complete.toList())
        // Images en échec, rattachées à leur article avec leur cause : le message de fin de
        // synchro n'en donne que le nombre, la modale « Voir le détail » les nomme — la
        // synchronisation, elle, reste réussie.
        val failed = work.indices.mapNotNull { i -> done[i]?.let { work[i].first to it } }.toMap()
        // Une miniature perdue, retéléchargée en échec, n'appartient à aucun article de la file
        // (son article est marqué « images là ») : ses échecs se nomment par la ligne de la base.
        val lostFailures = lostThumbs.mapNotNull { t ->
            failed[t.imageUrl]?.let {
                FailedImage(t.feedTitle.ifBlank { t.feedId }, t.title.ifBlank { t.imageUrl }, t.imageUrl, it)
            }
        }
        imageFailures = (perArticle.flatMap { (id, urls) ->
            val row = byId[id] ?: return@flatMap emptyList()
            val feed = row.feedTitle.ifBlank { row.feedId }
            val title = row.title.ifBlank { row.url }
            urls.mapNotNull { url -> failed[url]?.let { FailedImage(feed, title, url, it) } }
        } + lostFailures).distinctBy { it.url }
        // Journal : une ligne par image manquante (article et cause), rattachée à son flux quand
        // la miniature le permet — les images du corps n'ont pas de flux dans cette passe.
        val feedOfThumb = HashMap<String, String>()
        byId.forEach { (_, r) ->
            r.imageUrl?.takeIf { it.isNotBlank() }?.let { feedOfThumb[it] = r.feedId }
        }
        imageFailures.take(50).forEach { f ->
            logSync(SyncLogKind.IMAGE, f.feed, "${f.title} — ${f.cause}", feedOfThumb[f.url], f.url)
        }
        done.count { it == null }
    }

    /**
     * Précharge une image dans le cache disque de Coil, sans l'afficher (même mécanisme que les
     * favicons). La taille demandée est minuscule à dessein : c'est le cache **disque** qui
     * évite la requête à l'affichage, et il garde les octets d'origine quelle que soit la taille
     * demandée ; le décodage n'a donc pas à porter l'image entière, et le cache mémoire (borné)
     * n'a rien à retenir d'une image que personne n'a encore regardée.
     *
     * Rend `null` en cas de succès, sinon la cause courte de l'échec (« HTTP 404 », « délai
     * dépassé »…), reprise dans le détail de fin de synchro.
     */
    private suspend fun prefetchImage(url: String): String? {
        val result = runCatching {
            coil.Coil.imageLoader(ctx).execute(
                coil.request.ImageRequest.Builder(ctx)
                    .data(url)
                    .memoryCachePolicy(coil.request.CachePolicy.DISABLED)
                    .size(coil.size.Size(1, 1))
                    .build()
            )
        }.getOrElse {
            // Jamais avaler l'annulation : `execute` est suspendable, et une annulation
            // (déconnexion en cours de passe) deviendrait une « cause d'échec d'image » —
            // la passe images continuerait au lieu de s'arrêter, sous son verrou.
            if (it is CancellationException) throw it
            return imageFailureCause(it)
        }
        if (result is coil.request.SuccessResult) return null
        val e = (result as? coil.request.ErrorResult)?.throwable
        // Coil enveloppe une réponse non 2xx : le code HTTP est plus parlant que « échec ».
        return (e as? coil.network.HttpException)?.response?.code
            ?.let { "HTTP $it" }
            ?: imageFailureCause(e)
    }

    /**
     * Première synchronisation d'un compte nouvellement connecté, en un seul passage.
     *
     * L'historique remonte flux par flux depuis le plus récent ([backfillArticles], bornes
     * quota / fenêtre / plafond) : le récent est inclus, aucune synchro préalable ne
     * retélécharge les mêmes pages. Suivent la vérification des flux ([provisionHistory] :
     * un flux dont la première page est vide restait sinon vide jusqu'à la prochaine
     * synchro), puis ce que la synchro faisait en plus — file montante d'abord (actions
     * hors-ligne en attente), réconciliation du lu/non-lu, rejeux de restauration, taille,
     * puis miniatures + « Read later » en parallèle et favicons — avec un seul récit au
     * bandeau et un seul [Prefs.LAST_SYNC_AT].
     *
     * Seul le compte connecté est couvert : les autres comptes et les flux locaux suivent
     * leur rythme (synchros manuelle / lancement), sans repasser par le réseau ici.
     * Le verrou partagé est tenu pendant toute la passe : une synchro manuelle entre-temps
     * est refusée (« déjà en cours ») au lieu de s'entrelacer.
     */
    suspend fun initialSync(accountId: String): Int = withSyncLock {
        withContext(Dispatchers.IO) {
            try {
            rateFailures.clear()
            failuresByAccount.clear()
            val account = cloudAccounts().firstOrNull { it.id == accountId } ?: return@withContext 0
            if (hasPendingSync()) syncStep.value = "Envoi des modifications…"
            pushQueue()
            syncStep.value = "Réception des articles…"
            val (n, backfillUnread) = backfillArticles(account)
            // Vérification des flux (découverte + rattrapage, mêmes bornes) : à la connexion,
            // un flux muet reste sinon vide — et ses non-lus avec.
            syncStep.value = "Vérification des flux…"
            val prefsData = prefs.data.first()
            val keep = (prefsData[Prefs.MAX_ITEMS] ?: 1000).coerceAtLeast(1)
            val cutoff = historyCutoffMs(System.currentTimeMillis(), prefsData[Prefs.HISTORY_MONTHS] ?: Prefs.HISTORY_MONTHS_DEFAULT)
            val counts = dao.quotaCounts().associate { it.feedId to it.c }.toMutableMap()
            val subs = dao.subscriptions().filter { sameAccount(it.provider, account.id) }
            // Compteurs déjà remontés par le backfill si joignables : pas de 3e appel au même
            // endpoint (sinon `provisionHistory` les récupère lui-même, avec son nouvel essai).
            // Fenêtre serveur comme le backfill : à 1 mois, Feedly coupe côté serveur.
            val newerThanInit = historyNewerThan(prefsData[Prefs.HISTORY_MONTHS] ?: Prefs.HISTORY_MONTHS_DEFAULT, cutoff)
            val (provAdded, serverTotal) = provisionHistory(account, subs, counts, keep, cutoff, backfillUnread, newerThanInit) { d, t ->
                syncStep.value = "Vérification des flux… $d/$t"
            }
            val completed = n + provAdded
            syncStep.value = "Réconciliation…"
            reconcileAccount(account, completed, serverTotal)
            replayRestoredStarred()
            replayRestoredRead()
            // Même ordre que la synchro normale : la taille avant les miniatures (ni images
            // pour des lignes aussitôt supprimées), listes à jour avant la longue passe.
            syncStep.value = "Application de la rétention…"
            val prunedImages = pruneArticles()
            // Une seule passe de balayage des miniatures par synchro (voir `pruneArticles`,
            // qui ne le fait plus lui-même), puis les images des articles partis.
            val keptThumbs = gcThumbs()
            purgeImages(prunedImages.filterNot { it in keptThumbs })
            pokeLists()
            val withThumbs = imagesAllowed()
            if (withThumbs) syncStep.value = "Téléchargement des images…"
            supervisorScope {
                val thumbs = async {
                    if (withThumbs) syncImagesSafely { done, total -> syncStep.value = "Téléchargement des images… $done/$total" }
                }
                val later = async { syncReadLater() }
                thumbs.await()
                later.await()
            }
            // Règles de recherche actives : même application qu'en fin de pipeline, et jamais
            // d'annulation avalée (voir `syncPipeline`).
            try { applyRules() } catch (e: CancellationException) { throw e } catch (_: Exception) { }
            if (withThumbs) syncFaviconsIfNeeded()
            if (failuresByAccount.isEmpty()) {
                prefs.set(Prefs.LAST_SYNC_AT, System.currentTimeMillis())
            }
            // Journal : même ligne de réussite/échec que la fin du pipeline (première connexion).
            if (failuresByAccount.isEmpty()) {
                logSync(SyncLogKind.OK, "", "Synchronisation terminée (première connexion)")
            } else {
                val labels = cloudAccounts().associate { it.id to it.label }
                failuresByAccount.forEach { (id, cause) ->
                    logSync(SyncLogKind.ERROR, labels[id] ?: id, cause)
                }
            }
            // Même copie automatique qu'en fin de pipeline : une première connexion est longue,
            // et une application tuée avant le prochain passage en arrière-plan laisserait la
            // sauvegarde Google avec une copie vide.
            writeAutoBackup()
            completed
            } finally {
                // Voir syncPipeline : aucune étape ne doit survivre à la passe.
                syncStep.value = null
            }
        }
    }

    /**
     * Réconciliation du lu/non-lu distant d'un compte : les articles ne redescendent que par
     * fenêtre récente, les lus / non lus d'ailleurs plus anciens n'y figureraient jamais sans
     * elle — d'où la comparaison aux non-lus du compte sur 30 jours (borné : au-delà, on ne
     * fait que rouvrir, jamais passer en lu à l'aveugle — de toute façon le local ne conserve
     * que ça, et Feedly marque lu à 31 j). Énumération sautée si la passe n'a rien apporté,
     * sans action locale en attente et total distant inchangé : 1 appel léger au lieu de N
     * pages (voir `reconcileUnchanged`). Partagée par la synchro normale et la première
     * synchronisation (qui remonte l'historique en un seul passage).
     */
    private suspend fun reconcileAccount(account: CloudAccount, added: Int, total: Int? = null) {
        val p = providerFor(account.provider)
        runCatching {
            // Total mutualisé quand l'appelant a déjà les compteurs par flux (même endpoint
            // que `unreadTotal`, voir levier 2) : sinon un appel dédié, comme avant. Seuls les
            // flux comptent (la réponse inclut aussi les dossiers, qui doublent les flux) : la
            // première passe après ce changement refait une réconciliation complète, sans danger.
            val t = total ?: p.unreadTotal(account.token)
            val pending = hasPendingSync()
            val last = reconcileTotals()[account.id]
            // Repère du delta. Il n'existe pas encore au premier passage (ou après une
            // restauration) : cette passe-là énumère les non-lus pour poser l'état de départ.
            val since = if (p.hasReadMarks) reconcileMarks()[account.id] else null
            // Contrôle complet périodique : le delta ne voit pas tout (un « garder non lu »
            // sur une entrée n'est pas dans les événements de Feedly, vérifié en direct).
            val now = System.currentTimeMillis()
            val fullDue = p.hasReadMarks && since != null &&
                com.pressia.data.remote.fullReconcileDue(now, reconcileFullAt()[account.id])
            // À partir du moment où le delta est disponible, il tourne **à chaque passe** :
            // un appel léger vaut mieux que le test « total inchangé », qui manquait un lu
            // ailleurs compensé par un nouvel article (total identique, état local faux —
            // constaté en direct). Le test reste pour l'énumération, qui est coûteuse.
            if (since == null && com.pressia.data.remote.reconcileUnchanged(added, pending, last, t)) {
                android.util.Log.i("PressIA", "reconcile ${account.id} sauté (total $t inchangé)")
            } else {
                // Voie légère d'abord : les **événements de lecture** depuis le dernier repère
                // (`markers/reads` chez Feedly) — un appel au lieu d'énumérer tous les non-lus
                // (14 pages pour ce compte). Sans repère (première passe, fournisseur sans
                // delta), l'énumération complète sert de point de départ, puis le repère est posé.
                val marks = if (since != null && !fullDue) p.readMarks(account.token, since) else null
                // Un marqueur de **flux** (« tout marquer lu » posé ailleurs) ne donne pas la
                // liste des entrées : seule l'énumération complète sait lesquelles sont encore
                // non lues, et elle corrige au passage les états locaux décalés. Les marqueurs
                // de masse restent rares ; le delta reprend à la passe suivante.
                val delta = marks != null && marks.feeds.isEmpty()
                // `applied` : l'état local a réellement été mis à jour. Une énumération ratée
                // (compte injoignable) ne doit ni poser de repère ni retenir un total — la
                // passe suivante doit revoir ce qu'elle n'a pas vu.
                var applied = false
                val (read, unread) = if (delta) {
                    reconcileFromMarks(account, marks!!).also { applied = true }
                } else {
                    val full = reconcileReadState(account)
                    if (full != null) applied = true
                    when {
                        marks != null -> android.util.Log.i(
                            "PressIA",
                            "reconcile ${account.id} : ${marks.feeds.size} marqueur(s) de flux, " +
                                "passe complète"
                        )
                        fullDue -> android.util.Log.i(
                            "PressIA",
                            "reconcile ${account.id} : contrôle complet périodique"
                        )
                    }
                    full ?: (0 to 0)
                }
                if (applied) {
                    // Repère suivant : date du dernier événement annoncé, ou l'heure locale
                    // quand le serveur n'en donne pas (passe complète après un échec du delta).
                    // Réservé aux services à delta : un service qui n'en a pas n'interroge
                    // jamais `readMarks`, et un repère y serait inutile.
                    if (p.hasReadMarks) {
                        storeReconcileMark(
                            account.id,
                            nextReadMarksWatermark(marks?.watermark ?: 0L, now)
                        )
                        if (!delta) storeReconcileFullAt(account.id, now)
                    }
                    if (t != null) storeReconcileTotal(account.id, t)
                }
                if (read > 0 || unread > 0) android.util.Log.i("PressIA", "reconcile ${account.id}: $read passés en lus, $unread rouverts")
            }
        }.onFailure {
            if (it is CancellationException) throw it
            noteRateLimit(it, account.label)
            android.util.Log.e("PressIA", "reconcile ${account.id} failed", it)
        }
    }

    /**
     * Réconciliation **par delta** : applique les événements de lecture du compte aux seules
     * entrées qu'ils nomment. Aucune énumération, aucune hypothèse sur le reste du compte.
     *
     * Entrées lues ailleurs → passées en lus si encore non lues ici ; « gardées non lues »
     * ailleurs → rouvertes si lues ici. Les actions encore en file ne sont jamais touchées
     * (le serveur ne les a pas vues : c'est [readMarksTargets] qui tranche). Les identifiants
     * inconnus localement ne font rien — l'article arrivera par le flux avec son état.
     */
    private suspend fun reconcileFromMarks(account: CloudAccount, marks: ReadMarks): Pair<Int, Int> {
        val startedAt = System.currentTimeMillis()
        val pending = dao.pendingReadIds().toSet()
        val ids = (marks.read + marks.keptUnread).toList()
        // États locaux des seules entrées annoncées, par paquets : une entrée inconnue ne
        // remonte pas, et rien n'est lu au-delà de ce que le serveur a nommé.
        val states = ids.chunked(500).flatMap { dao.readStatesByIds(account.id, it) }
        val (toRead, toUnread) = readMarksTargets(states, marks.read, marks.keptUnread, pending)
        // Sous le verrou des articles : le provisionnement (`storeArticles`, en parallèle du
        // compte) relit puis réécrit `unread`/`readAt` de la ligne entière, et déferait ce
        // marquage — l'article resterait non lu jusqu'au contrôle complet périodique.
        if (toRead.isNotEmpty() || toUnread.isNotEmpty()) articlesMutex.withLock {
            if (toRead.isNotEmpty()) {
                val now = System.currentTimeMillis()
                toRead.chunked(500).forEach { dao.markIdsRead(it, now) }
            }
            if (toUnread.isNotEmpty()) toUnread.chunked(500).forEach { dao.markIdsUnread(it) }
        }
        android.util.Log.i(
            "PressIA",
            "reconcileReadState ${account.id} : delta ${System.currentTimeMillis() - startedAt}ms " +
                "(${marks.read.size} lus, ${marks.keptUnread.size} gardés non lus de loin : " +
                "${toRead.size} passés en lus, ${toUnread.size} rouverts, ${pending.size} en file)"
        )
        return toRead.size to toUnread.size
    }

    /**
     * Compteurs de non-lus par flux du compte, restreints à ses abonnements. Null si
     * l'appel échoue (le rattrapage est sauté, pas la synchro) — voir l'essai unique
     * dans [provisionHistory] : sous la rafale de la connexion, cet appel flanche parfois.
     */    private suspend fun fetchServerUnread(
        account: CloudAccount,
        subIds: Set<String>
    ): Map<String, Int>? =
        runCatching { providerFor(account.provider).unreadCountsByFeed(account.token) }
            .onFailure {
                if (it is CancellationException) throw it
                noteRateLimit(it, account.label)
                android.util.Log.w("PressIA", "rattrapage ${account.id} : compteurs injoignables ($it)")
            }
            .getOrNull()?.filterKeys { it in subIds }

    /**
     * Approvisionne l'historique manquant d'un compte : découverte des flux jamais vus +
     * rattrapage des flux sous-approvisionnés (dont repli dossier quand le flux propre est
     * muet), mêmes bornes partout (quota, fenêtre, plafond). Silencieux (récit nul) :
     * l'appelant tient le bandeau. Renvoie les nouveaux articles.
     * Partagé par la synchro normale et la première synchronisation : un flux dont la
     * première page est vide à la connexion est réparé dans la même passe, pas à la
     * synchro suivante.
     */
    private suspend fun provisionHistory(
        account: CloudAccount,
        subs: List<SubscriptionEntity>,
        counts: MutableMap<String, Int>,
        keep: Int,
        cutoff: Long,
        prefetched: Map<String, Int>? = null,
        newerThanMs: Long? = null,
        onFeed: ((done: Int, total: Int) -> Unit)? = null
    ): Pair<Int, Int?> {
        val startedAt = System.currentTimeMillis()
        var added = 0
        val folders = subs.mapNotNull { s -> s.categoryId?.let { s.id to it } }.toMap()
        val subIds = subs.map { it.id }.toSet()
        // Compteurs déjà récupérés par l'appelant (tête parallèle, même endpoint qu'avant) :
        // sinon un appel dédié + un nouvel essai, comme avant.
        var serverUnread = prefetched
        if (serverUnread == null) {
            serverUnread = fetchServerUnread(account, subIds)
            if (serverUnread == null) {
                // Compteurs injoignables sous la rafale (constaté à la connexion : la passe
                // manuelle suivante les obtient sans faute) — un seul nouvel essai après une
                // courte pause, sinon le rattrapage sauterait en silence. Annulable (déconnexion).
                kotlinx.coroutines.delay(3000)
                serverUnread = fetchServerUnread(account, subIds)
            }
        }
        // Repli dossier seulement si le serveur signale des non-lus manquants (levier 4) :
        // ratisser tout un dossier pour un flux à zéro ne rapporte rien (constaté +110/14000
        // lus pour un seul flux). Compteurs absents : repli autorisé (comportement d'avant).
        val localUnread = serverUnread?.let { dao.unreadByFeed().associate { r -> r.feedId to r.c } }.orEmpty()
        val allowFallback = { feedId: String ->
            serverUnread == null || (serverUnread[feedId] ?: 0) > (localUnread[feedId] ?: 0)
        }
        val fresh = discoverFeeds(subs.map { it.id }, dao.articleFeedIds().toSet())
        // Provisionnement flux par flux **en parallèle borné** (trois à la fois) : la passe
        // était séquentielle, un flux lent (page de 100 articles, réseau qui traîne) retardait
        // tous les suivants. Les compteurs de quota passent dans une table concurrente
        // (`capByQuota` y incrémente de façon atomique), `added` et l'avancement du bandeau
        // sont mis à jour sous verrou.
        val quota = java.util.concurrent.ConcurrentHashMap(counts)
        val gate = Semaphore(3)
        val addedMutex = Mutex()
        val feedsDone = AtomicInteger(0)
        suspend fun provisionOne(feedId: String, total: Int, report: Boolean): Int {
            val (a, s) = gate.withPermit {
                healFeed(account, feedId, folders[feedId], quota, keep, cutoff,
                    allowFallback = allowFallback, newerThanMs = newerThanMs)
            }
            addedMutex.withLock { added += a }
            onFeed?.invoke(feedsDone.incrementAndGet(), total)
            if (report) android.util.Log.i("PressIA", "rattrapage ${account.id} : +$a/$s")
            return a
        }
        // Compteur de flux (découverte + rattrapage sans chevauchement : le rattrapage exclut
        // les découverts) : l'appelant affiche « x/y » s'il tient le bandeau, sinon silencieux
        // (plusieurs comptes partagent le même bandeau en synchro normale).
        // Le total est celui de la phase en cours — le rattrapage n'est connu qu'après (il dépend
        // des compteurs mis à jour par la découverte) : « 1/3 » puis « 4/5 » reste croissant et
        // finit sur le vrai total, là où un total figé au nombre d'abonnements annonçait « 3/42 »
        // puis s'arrêtait.
        if (fresh.isNotEmpty()) {
            android.util.Log.i("PressIA", "découverte ${account.id} : ${fresh.size} flux à approvisionner")
            coroutineScope {
                fresh.map { id -> async { provisionOne(id, fresh.size, false) } }.awaitAll()
            }
        }
        // Flux sous-approvisionnés (page vide transitoire, passe interrompue) : le compte
        // dit plus de non-lus que le local n'en connaît. Flux au quota exclus (voir
        // laggingFeeds), déjà découverts aussi. Rien à faire dans le cas courant (une
        // différence de cartes en mémoire + un appel compteurs léger).
        if (serverUnread == null) {
            android.util.Log.w("PressIA", "rattrapage ${account.id} : compteurs toujours injoignables, passé (prochaine synchro)")
        } else if (serverUnread.isNotEmpty()) {
            val lagging = laggingFeeds(serverUnread, localUnread, quota, keep)
                .filter { it !in fresh }
            if (lagging.isNotEmpty()) {
                android.util.Log.i("PressIA", "rattrapage ${account.id} : ${lagging.size} flux en retard, historique remonté")
                coroutineScope {
                    // healFeed refait la passe par flux (rapide si déjà connue) puis le repli :
                    // le +A/L distingue un compteur fantôme d'un vrai manque.
                    lagging.map { id -> async { provisionOne(id, fresh.size + lagging.size, true) } }.awaitAll()
                }
            }
        }
        android.util.Log.i(
            "PressIA",
            "provision ${account.id} : ${System.currentTimeMillis() - startedAt}ms " +
                "(${subs.size} abonnements, +$added articles)"
        )
        return added to serverUnread?.values?.sum()
    }

    /** Synchronise un compte : flux d'articles, puis dossiers, abonnements (dont articles
     * et miniatures des flux désabonnés), historique des flux découverts et rattrapage des
     * flux sous-approvisionnés si vue globale. [onFeed] fait avancer le bandeau flux par flux
     * (voir `syncDown`), silencieux depuis la première synchronisation qui a son propre récit. */
    private suspend fun syncAccount(
        account: CloudAccount,
        feedId: String?,
        max: Int,
        onFeed: ((done: Int, total: Int) -> Unit)? = null
    ): Int {
        try {
            val p = providerFor(account.provider)
            if (feedId != null) {
                // Périmètre restreint : le flux seul, comme avant (ni dossiers ni compteurs).
                val only = p.stream(account.token, feedId, null, max)
                val added = storeArticles(only.articles, keepReadBeforeMs = cutoffFor(p.id))
                // Le jeton a parlé : la session est bonne, on oublie une éventuelle alerte.
                clearAccountExpired(account.id)
                return added
            }
            // Vue globale : les 4 appels indépendants partent ensemble (flux récent, dossiers,
            // abonnements, compteurs) — latence du plus lent, pas somme (levier 1). Un échec
            // annule ses voisins et remonte comme avant (même traitement auth en bas) ; seul un
            // jeton mort gaspille 3 appels légers, cas rare.
            // Les compteurs servent deux fois (réconciliation + rattrapage) : un seul appel au
            // même endpoint au lieu de `unreadTotal` + `unreadCountsByFeed` (levier 2).
            // Fenêtre serveur lue avant la tête : à 1 mois (31 j), Feedly coupe côté serveur.
            val prefsHead = prefs.data.first()
            val monthsHead = prefsHead[Prefs.HISTORY_MONTHS] ?: Prefs.HISTORY_MONTHS_DEFAULT
            val cutoffHead = historyCutoffMs(System.currentTimeMillis(), monthsHead)
            // La tête ne redemande que ce qui a pu changer depuis la dernière passe (moins un
            // jour de marge) : « depuis un mois » ramenait 500 articles et leur HTML à chaque
            // synchronisation. Le rattrapage flux par flux reste le filet (voir `headNewerThan`).
            val newerThanHead = headNewerThan(prefsHead[Prefs.LAST_SYNC_AT], cutoffHead)
            // Bornes du rattrapage, elles, sur la fenêtre d'historique (31 j chez Feedly : le
            // service coupe côté serveur).
            val newerThan = historyNewerThan(monthsHead, cutoffHead)
            var msStream = 0L; var msCats = 0L; var msSubs = 0L; var msCounts = 0L
            val page: StreamPage
            val cats: List<CategoryEntity>
            val subs: List<SubscriptionEntity>
            val rawCounts: Map<String, Int>?
            coroutineScope {
                val dPage = async {
                    val s = System.currentTimeMillis()
                    p.stream(account.token, null, null, max, newerThanMs = newerThanHead).also { msStream = System.currentTimeMillis() - s }
                }
                val dCats = async {
                    val s = System.currentTimeMillis()
                    p.categories(account.token).map { it.copy(provider = account.id) }
                        .also { msCats = System.currentTimeMillis() - s }
                }
                val dSubs = async {
                    val s = System.currentTimeMillis()
                    p.subscriptions(account.token).map { it.copy(provider = account.id) }
                        .also { msSubs = System.currentTimeMillis() - s }
                }
                val dCounts = async {
                    val s = System.currentTimeMillis()
                    runCatching { p.unreadCountsByFeed(account.token) }
                        .onFailure {
                            if (it is CancellationException) throw it
                            noteRateLimit(it, account.label)
                        }
                        .getOrNull().also { msCounts = System.currentTimeMillis() - s }
                }
                page = dPage.await(); cats = dCats.await(); subs = dSubs.await(); rawCounts = dCounts.await()
            }
            // Sécurité : une liste d'abonnements **vide** alors que l'appareil en connaît pour ce
            // compte n'est pas un désabonnement, c'est une réponse douteuse (panne, réponse JSON
            // sans le champ, liste partielle). La passe est refusée : sans ce garde-fou, la
            // réconciliation des flux « disparus » supprimait tous les articles, étoiles et
            // « Read later » du compte. Pour vider réellement un compte, on le déconnecte.
            val knownSubs = dao.subscriptions().count { sameAccount(it.provider, account.id) }
            if (subs.isEmpty() && knownSubs > 0) {
                throw IllegalStateException(
                    "abonnements vides côté service alors que $knownSubs sont connus — passe refusée"
                )
            }
            var added = storeArticles(page.articles, keepReadBeforeMs = cutoffFor(p.id))
            val subIds = subs.map { it.id }.toSet()
            val serverUnread = rawCounts?.filterKeys { it in subIds }
            android.util.Log.i(
                "PressIA",
                "sync ${account.id} tête: flux=${msStream}ms dossiers=${msCats}ms abos=${msSubs}ms " +
                    "compteurs=${msCounts}ms (${if (serverUnread != null) "mutualisés" else "repliés"}, " +
                    "depuis=${newerThanHead?.let { "${(System.currentTimeMillis() - it) / 3_600_000}h" } ?: "toujours"})"
            )
            // Réconciliation **en parallèle** du provisionnement : elle n'écrit que des états
            // lu/non-lu, le provisionnement n'écrit que des articles, et aucun des deux ne lit
            // ce que l'autre écrit. Les enchaîner ajoutait l'énumération des non-lus distants
            // (1 à 3 s) devant la partie longue de la synchro.
            return coroutineScope {
                val reconcileJob = async { reconcileAccount(account, added, serverUnread?.values?.sum()) }
                replaceCategories(account.id, cats)
                // On ne retire que les flux de ce compte : ceux des autres comptes, et surtout
                // les flux RSS locaux ajoutés à la main, doivent survivre.
                // Même raison que pour les dossiers : le rang choisi par l'utilisateur est réinjecté,
                // sinon la réinsertion le remettrait à zéro et l'ordre saisi disparaîtrait.
                val current = dao.subscriptions()
                val ranks = current.associate { it.id to it.sortOrder }
                val owners = current.associateBy { it.id }
                val gone = removedFeeds(
                    current.filter { sameAccount(it.provider, account.id) }.map { it.id }.toSet(),
                    subs.map { it.id }.toSet()
                )
                // Remplacement atomique : une coupure entre l'effacement et la réinsertion laissait
                // le compte sans abonnements (et leurs articles sans flux).
                db.withTransaction {
                    dao.clearSubscriptionsOf(account.id)
                    dao.upsertSubscriptions(subs.map { s ->
                        // Même flux suivi par deux comptes du même service : l'identifiant distant
                        // est le même, il n'y a qu'une ligne. Le premier propriétaire le reste —
                        // le réécrire à chaque passe faisait changer la mention du compte sous le
                        // flux et renvoyait le désabonnement au seul dernier synchronisé.
                        val owner = owners[s.id]?.takeIf { !sameAccount(it.provider, account.id) }
                        s.copy(
                            sortOrder = ranks[s.id] ?: 0,
                            provider = owner?.provider ?: s.provider,
                            categoryId = owner?.categoryId ?: s.categoryId
                        )
                    })
                }
                // Flux désabonnés côté compte : leurs articles partent avec eux (sinon orphelins
                // visibles partout : global, non-lus, favoris), avec leurs HTML extraits
                // (Readability, colonne content), puis leurs miniatures orphelines. Les traces de
                // lecture/extraction restent : les statistiques ne repartent pas de zéro parce
                // qu'un flux a disparu côté serveur (voir deleteAccount).
                // Rien à faire dans le cas courant (ensemble vide : une différence en mémoire).
                if (gone.isNotEmpty()) {
                    // Flux partagé avec un autre compte (même service ou non, même identifiant
                    // `feed/<url>`) : une **seule** lecture d'abonnements par autre compte, puis
                    // `feedKeeper` tranche. Un suivi connu garde la ligne ; une vérification
                    // impossible la garde aussi (au prochain passage) au lieu de détruire les
                    // articles et les étoiles locales d'un flux peut-être encore suivi.
                    val followed = cloudAccounts()
                        .filter { it.id != account.id }
                        .map { acc ->
                            acc.id to runCatching {
                                providerFor(acc.provider).subscriptions(acc.token)
                                    .mapTo(HashSet()) { feedUrlKey(it.id) }
                            }.getOrNull()
                        }
                    var purged = false
                    val removedImages = ArrayList<String>()
                    gone.forEach { id ->
                        val key = feedUrlKey(id)
                        val row = owners[id]
                        when (val keeper = feedKeeper(followed.map { it.first to it.second?.contains(key) })) {
                            is FeedKeeper.Account -> row?.let {
                                dao.upsertSubscriptions(listOf(it.copy(provider = keeper.accountId)))
                            }
                            FeedKeeper.Unknown -> {
                                // La ligne a été effacée par `clearSubscriptionsOf` : on la
                                // repose telle quelle, le compte actuel la reprendra à la passe
                                // suivante (même vérification, réseau revenu).
                                android.util.Log.i(
                                    "PressIA",
                                    "désabonnement ${account.id} : $id gardé (vérification impossible)"
                                )
                                row?.let { dao.upsertSubscriptions(listOf(it)) }
                            }
                            FeedKeeper.Delete -> {
                                android.util.Log.i("PressIA", "désabonnement ${account.id} : $id retiré, articles supprimés")
                                // Images relevées avant la suppression des lignes (voir `imagesOf`).
                                removedImages += imagesOf(dao.articleHtmlSizesOfFeed(id))
                                dao.deleteArticlesOfFeed(id)
                                purged = true
                            }
                        }
                    }
                    // Seulement si des articles sont partis : une ligne gardée (vérification
                    // impossible) ne doit pas déclencher un VACUUM à chaque synchronisation.
                    if (purged) {
                        // Seules les URLs encore réclamées sont épargnées : la requête suffit,
                        // le listing du dossier (`gcThumbs`) est fait une fois en fin de passe
                        // par `syncDown` — le refaire ici listait 6 000 fichiers deux fois.
                        val keptThumbs = dao.allThumbUrls().toHashSet()
                        purgeImages(removedImages.filterNot { it in keptThumbs })
                        vacuum()
                    }
                }
                // Flux jamais approvisionnés (abonnés côté compte après la connexion) : leur
                // historique ne viendrait jamais par la fenêtre récente — passe dédiée, mêmes
                // bornes que l'approvisionnement global (quota, fenêtre, plafond). Les nouveaux
                // comptent dans le total. Le bandeau « Réception des articles… » suit le compteur
                // de flux ([onFeed]), cette passe étant la partie longue d'un compte.
                val prefsData = prefsHead
                val keep = (prefsData[Prefs.MAX_ITEMS] ?: 1000).coerceAtLeast(1)
                val cutoff = historyCutoffMs(System.currentTimeMillis(), monthsHead)
                val counts = dao.quotaCounts().associate { it.feedId to it.c }.toMutableMap()
                added += provisionHistory(account, subs, counts, keep, cutoff, serverUnread, newerThan, onFeed).first
                // Son échec est déjà avalé et journalisé par `reconcileAccount` : l'attendre ne
                // peut pas faire échouer la synchro.
                reconcileJob.await()
                // Le jeton a parlé : la session est bonne, on oublie une éventuelle alerte.
                clearAccountExpired(account.id)
                added
            }
        } catch (e: Exception) {
            // 401/403 = session morte : on lève le drapeau pour l'écran Comptes, puis on
            // laisse l'appelant compter zéro (comportement inchangé pour le reste).
            if (isAuthFailure(e)) markAccountExpired(account.id)
            throw e
        }
    }

    /**
     * Derniers totaux de non-lus par compte (détecteur de changement de la réconciliation).
     * Cache dérivé hors sauvegarde : une restauration refait une passe complète, sans danger.
     */
    private suspend fun reconcileTotals(): Map<String, Int> = runCatching {
        val raw = prefs.data.first()[Prefs.RECONCILE_TOTALS].orEmpty()
        if (raw.isBlank()) return@runCatching emptyMap<String, Int>()
        val o = org.json.JSONObject(raw)
        o.keys().asSequence().associateWith { o.optInt(it) }
    }.getOrDefault(emptyMap())

    /** Écriture de la table : même mutex que les empreintes (lecture-modification-écriture d'une
     *  map JSON, et les comptes se synchronisent en parallèle). */
    private suspend fun storeReconcileTotal(accountId: String, total: Int) = hashMutex.withLock {
        val o = org.json.JSONObject()
        (reconcileTotals() + (accountId to total)).forEach { (k, v) -> o.put(k, v) }
        prefs.set(Prefs.RECONCILE_TOTALS, o.toString())
    }

    /**
     * Repère de réconciliation par delta, par compte (`{id: ms}`) : date des derniers
     * événements de lecture appliqués. Cache dérivé hors sauvegarde, comme les totaux.
     */
    private suspend fun reconcileMarks(): Map<String, Long> = runCatching {
        val raw = prefs.data.first()[Prefs.RECONCILE_MARKS].orEmpty()
        if (raw.isBlank()) return@runCatching emptyMap<String, Long>()
        val o = org.json.JSONObject(raw)
        o.keys().asSequence().associateWith { o.optLong(it) }
    }.getOrDefault(emptyMap())

    /** Même mutex que [storeReconcileTotal] : les comptes se synchronisent en parallèle. */
    private suspend fun storeReconcileMark(accountId: String, atMs: Long) = hashMutex.withLock {
        val o = org.json.JSONObject()
        (reconcileMarks() + (accountId to atMs)).forEach { (k, v) -> o.put(k, v) }
        prefs.set(Prefs.RECONCILE_MARKS, o.toString())
    }

    /** Date du dernier contrôle complet (voir [fullReconcileDue]), par compte. */
    private suspend fun reconcileFullAt(): Map<String, Long> = runCatching {
        val raw = prefs.data.first()[Prefs.RECONCILE_FULL_AT].orEmpty()
        if (raw.isBlank()) return@runCatching emptyMap<String, Long>()
        val o = org.json.JSONObject(raw)
        o.keys().asSequence().associateWith { o.optLong(it) }
    }.getOrDefault(emptyMap())

    private suspend fun storeReconcileFullAt(accountId: String, atMs: Long) = hashMutex.withLock {
        val o = org.json.JSONObject()
        (reconcileFullAt() + (accountId to atMs)).forEach { (k, v) -> o.put(k, v) }
        prefs.set(Prefs.RECONCILE_FULL_AT, o.toString())
    }

    /**
     * Cache dérivé hors sauvegarde : une restauration refait un import complet, sans danger.
     */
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
     * (`ArticleEntity.laterProvider`, migration 8→9) : les empreintes enregistrées sans lui
     * ne correspondent plus, donc chaque tableau redescend une fois et ses lignes reçoivent
     * leur service — y compris celles des flux désabonnés, que rien d'autre ne nomme.
     */
    private fun savedHash(account: CloudAccount, ids: Set<String>): String =
        com.pressia.data.remote.readLaterHash(ids) + "|" + providerFor(account.provider).id

    /**
     * Fenêtre d'auto-lecture du service (31 jours chez Feedly, 30 chez Inoreader), ou null quand
     * le réglage « Garder non lu au-delà des 31 jours » est coupé : l'état lu/non-lu du service
     * fait alors foi, même au-delà du délai. Le réglage vaut pour tous les services qui balaient.
     */
    private suspend fun cutoffFor(providerId: String): Long? {
        if (autoReadAgeMs(providerId) == null) return null
        val keep = prefs.data.first()[Prefs.FEEDLY_KEEP_UNREAD] ?: true
        return if (keep) autoReadCutoff(providerId) else null
    }

    /**
     * Propage le lu/non-lu distant : les articles lus ailleurs (hors fenêtre récente) passent en
     * lus, ceux rouverts ailleurs repassent en non-lus.
     *
     * Les actions locales non poussées gagnent toujours : le serveur est périmé pour elles
     * (file « read » / « unread », ou « markAllRead » en attente qui interdit tout passage en lu).
     *
     * Au-delà de la fenêtre d'auto-lecture du service (31 jours chez Feedly, 30 chez Inoreader,
     * voir [autoReadCutoff]), l'état distant ne dit plus ce que l'utilisateur a lu : les articles
     * plus vieux ne sont donc **pas** passés en lus — ils gardent leur état local. Sans cette
     * borne, chaque synchronisation refermait les vieux non-lus que Feedly a balayés tout seul.
     * Renvoie (passés en lus, rouverts).
     */
    suspend fun reconcileReadState(account: CloudAccount, maxIds: Int = 5000): Pair<Int, Int>? = withContext(Dispatchers.IO) {
        val startedAt = System.currentTimeMillis()
        val p = providerFor(account.provider)
        // Null = énumération impossible : rien n'a été appliqué, et l'appelant ne doit pas
        // poser de repère (il sauterait les événements que cette passe n'a pas vus).
        val remote = p.unreadIds(account.token, maxIds) ?: return@withContext null
        if (!remote.complete) {
            // Plafond atteint : le jeu distant est partiel, donc aucun passage en lu ne sera
            // appliqué (voir computeReadReconciliation). Le dire, sinon la passe semble avoir
            // travaillé pour rien.
            android.util.Log.w(
                "PressIA",
                "reconcile ${account.id} : énumération incomplète (${remote.ids.size} non-lus, " +
                    "plafond $maxIds) — aucun passage en lu"
            )
        }
        // Toute la file, pas seulement la page de `pendingSync` : sinon un marquage groupé
        // plus gros qu'une page n'était protégé qu'en partie et la réconciliation rouvrait
        // les articles dont l'action attendait encore (le serveur ne les avait pas vus).
        val pendingIds = dao.pendingReadIds().toSet()
        val hasPendingMarkAll = dao.pendingMarkAllCount() > 0
        // Une seule passe par paquet (plafond ~999 variables) au lieu de deux requêtes :
        // les paires (id, unread) se répartissent ensuite entre les deux ensembles purs.
        // Sans ID distant, `IN ()` serait invalide : on retombe sur les seuls non-lus locaux
        // (qui suffisent : rien à rouvrir quand le compte n'a aucun non-lu).
        // Une seule lecture des non-lus locaux, puis les IDs distants par paquet : l'ancienne
        // requête (`readStatesOfProvider`) renvoyait **tous** les non-lus du compte à chaque
        // paquet de 500, soit des dizaines de milliers de lignes relues pour deux évènements.
        val localUnreadRows = dao.unreadStatesOfProvider(account.id)
        val states = if (remote.ids.isEmpty()) {
            localUnreadRows
        } else {
            (localUnreadRows + remote.ids.chunked(500).flatMap { dao.readStatesByIds(account.id, it) })
                .distinctBy { it.id }
        }
        val cutoff = cutoffFor(p.id)
        val localUnread = closableUnread(states, cutoff)
        val localReadAmongRemote = states.filter { !it.unread }.map { it.id }.toSet()
        if (cutoff != null) {
            val spared = states.count { it.unread && beyondAutoRead(it.published, cutoff) }
            if (spared > 0) {
                android.util.Log.i(
                    "PressIA",
                    "reconcile ${account.id} : $spared non-lus hors fenêtre d'auto-lecture laissés tels quels"
                )
            }
        }
        val split = computeReadReconciliation(localUnread, remote.ids, localReadAmongRemote, pendingIds, remote.complete, hasPendingMarkAll)
        var read = 0
        var unread = 0
        // Même verrou que `reconcileFromMarks` : le provisionnement écrit les mêmes colonnes
        // en parallèle, et la ligne reconstruite écraserait ce marquage.
        if (split.markRead.isNotEmpty() || split.markUnread.isNotEmpty()) articlesMutex.withLock {
            if (split.markRead.isNotEmpty()) {
                val now = System.currentTimeMillis()
                split.markRead.chunked(500).forEach { dao.markIdsRead(it, now); read += it.size }
            }
            if (split.markUnread.isNotEmpty()) {
                split.markUnread.chunked(500).forEach { dao.markIdsUnread(it); unread += it.size }
            }
        }
        android.util.Log.i(
            "PressIA",
            "reconcileReadState ${account.id} : ${System.currentTimeMillis() - startedAt}ms " +
                "(${remote.ids.size} non-lus distants, $read passés en lus, $unread rouverts)"
        )
        read to unread
    }

    /**
     * Remontée d'historique flux par flux, page après page (moteur de [initialSync]).
     *
     * La récupération ne ramène que ce qui sera gardé : au plus le quota par flux
     * (« Articles conservés ») et jamais plus vieux que la fenêtre d'historique
     * (« Historique remonté », mois calendaires, 0 = sans limite) — le plafond de sécurité
     * borne le tout en absolu. Chaque flux s'arrête dès son quota atteint (sans recroiser
     * que du déjà-connu à rafraîchir) : pas de pages téléchargées pour être aussitôt jetées.
     * Le périmètre reste large parce que les synchronisations suivantes ne redescendent que
     * la fenêtre la plus récente : ce qui n'est pas pris ici n'arrivera jamais. On suit
     * [StreamPage.continuation] jusqu'à épuisement, en gardant [pageSize] articles
     * par page — la limite de l'API. Sans abonnement connu, repli sur une passe globale.
     * La taille et les miniatures sont à l'appelant ([initialSync]) : sans la taille d'abord,
     * on téléchargerait les images de lignes aussitôt supprimées.
     *
     * Chaque passe s'arrête dans cinq cas, tous sûrs : quota du flux atteint sans rien de
     * nouveau à rafraîchir, plus de jeton de continuation, 3 pages vides d'affilée (une
     * isolée ne vaut pas un flux vide : le compte hoquette parfois), une page entièrement
     * plus vieille que la fenêtre d'historique, ou [safetyCap] articles lus au total. Ce dernier garde la mémoire et le
     * temps de calcul bornés sur un compte des années d'archives ; il est assez large pour
     * qu'aucun compte réel ne l'atteigne.
     */
    private suspend fun backfillArticles(account: CloudAccount): Pair<Int, Map<String, Int>?> = withContext(Dispatchers.IO) {
        try {
            val p = providerFor(account.provider)
            // Dossiers et abonnements en parallèle (même esprit que la tête de `syncAccount`).
            val (cats, subs) = coroutineScope {
                val dCats = async { p.categories(account.token).map { it.copy(provider = account.id) } }
                val dSubs = async { p.subscriptions(account.token).map { it.copy(provider = account.id) } }
                dCats.await() to dSubs.await()
            }
            // Même garde que `syncAccount` : une réponse vide alors que des abonnements sont
            // connus est refusée (une coupure laissait sinon la base et les articles partir).
            val knownSubs = dao.subscriptions().count { sameAccount(it.provider, account.id) }
            if (subs.isEmpty() && knownSubs > 0) {
                throw IllegalStateException(
                    "abonnements vides côté service alors que $knownSubs sont connus — passe refusée"
                )
            }
            replaceCategories(account.id, cats)
            val ranks = dao.subscriptions().associate { it.id to it.sortOrder }
            // Effacement et réinsertion dans une seule transaction : un processus tué entre
            // les deux laissait le compte sans abonnements (même motif que `syncAccount`).
            db.withTransaction {
                dao.clearSubscriptionsOf(account.id)
                dao.upsertSubscriptions(subs.map { s -> s.copy(sortOrder = ranks[s.id] ?: 0) })
            }
            // Les flux sont connus dès maintenant : l'accueil les affiche sans attendre les
            // milliers d'articles qui suivent.
            pokeLists()
            // Compteurs serveur en un appel (même endpoint que la réconciliation et le
            // rattrapage suivants) : le repli dossier n'est tenté que pour les flux qui en ont
            // besoin (levier 4). Absents : repli autorisé partout (comportement d'avant).
            val serverUnread = fetchServerUnread(account, subs.map { it.id }.toSet())
            val localUnread = serverUnread?.let { dao.unreadByFeed().associate { r -> r.feedId to r.c } }.orEmpty()
            val allowFallback = { feedId: String ->
                serverUnread == null || (serverUnread[feedId] ?: 0) > (localUnread[feedId] ?: 0)
            }

        var added = 0
        var seen = 0
        var authFailed = false
        // Quota et fenêtre temporelle : l'approvisionnement n'insère jamais au-delà du
        // quota par flux (la taille le supprimerait aussitôt), ni plus vieux que le réglage
        // d'historique — le plafond de sécurité reste le garde-fou absolu.
        val prefsData = prefs.data.first()
        val keep = (prefsData[Prefs.MAX_ITEMS] ?: 1000).coerceAtLeast(1)
        val cutoff = historyCutoffMs(System.currentTimeMillis(), prefsData[Prefs.HISTORY_MONTHS] ?: Prefs.HISTORY_MONTHS_DEFAULT)
        val counts = dao.quotaCounts().associate { it.feedId to it.c }.toMutableMap()
        // Fenêtre serveur (1 mois = 31 j) : Feedly coupe côté serveur, moins de pages lues.
        val newerThan = historyNewerThan(prefsData[Prefs.HISTORY_MONTHS] ?: Prefs.HISTORY_MONTHS_DEFAULT, cutoff)
        if (newerThan != null) android.util.Log.i("PressIA", "backfill ${account.id} : newerThan serveur actif")
        // Progression (lus / plafond, jamais l'inverse : le total réel est inconnu d'avance,
        // chaque passe s'arrête avant si épuisée). Toujours annoncée : l'unique appelant
        // ([initialSync]) tient le bandeau pour cette passe (la découverte en synchro passe
        // par [backfillPages] avec un récit nul, elle reste silencieuse). `base` cumule les
        // flux précédents : le compteur ne repart jamais de zéro en cours de route.
        fun progress(base: Int, feedDone: Int, feedTotal: Int): (Int) -> Unit = { seenNow ->
            syncStep.value = "Récupération de l'historique… ${minOf(base + seenNow, backfillSafetyCap)}/$backfillSafetyCap (flux $feedDone/$feedTotal)"
        }
        val feeds = subs.map { it.id }
        if (feeds.isEmpty()) {
            // Sans abonnement connu : passe globale historique (rien à perdre, rien à arrêter).
            val (a, s, f) = backfillPages(account, null, counts, keep, cutoff, progress(0, 0, 1), newerThan)
            added += a; seen += s; authFailed = f
        } else {
            val folders = subs.mapNotNull { s -> s.categoryId?.let { s.id to it } }.toMap()
            // Parallèle borné (3), comme le rattrapage de `provisionHistory` : un flux lent ne
            // retarde plus tous les suivants — sur 200 abonnements, la première connexion
            // passait d'un temps linéaire à celui des trois flux les plus lents par vague.
            // Les compteurs de quota deviennent concurrents et les totaux passent par des
            // atomes ; le plafond de sécurité est approximatif (il ne coupe plus au flux exact).
            val quota = java.util.concurrent.ConcurrentHashMap(counts)
            val gate = Semaphore(3)
            val seenTotal = AtomicInteger(0)
            val authDown = java.util.concurrent.atomic.AtomicBoolean(false)
            val addedMutex = Mutex()
            coroutineScope {
                feeds.mapIndexed { i, feedId ->
                    async {
                        if (seenTotal.get() >= backfillSafetyCap) return@async
                        val base = seenTotal.get()
                        gate.withPermit {
                            val (a, s, f) = healFeed(
                                account, feedId, folders[feedId], quota, keep, cutoff,
                                progress(base, i + 1, feeds.size), allowFallback, newerThan
                            )
                            addedMutex.withLock { added += a }
                            seenTotal.addAndGet(s)
                            if (f) authDown.set(true)
                        }
                    }
                }.awaitAll()
            }
            seen = seenTotal.get()
            authFailed = authDown.get()
        }
        android.util.Log.i("PressIA", "backfill ${account.id}: $added articles, $seen lus")
        // Pas d'alerte si tout a parlé, sauf si une page a justement calé en 401/403.
        // Taille, miniatures et « Read later » : à l'appelant (voir initialSync).
        if (!authFailed) clearAccountExpired(account.id)
        added to serverUnread
        } catch (e: Exception) {
            if (isAuthFailure(e)) markAccountExpired(account.id)
            throw e
        }
    }

    /**
     * Repli par dossier pour un flux dont le flux propre rend vide ([backfillPages] +0/0) :
     * remonte le flux du DOSSIER page après page et ne garde que les lignes du flux visé
     * (mêmes bornes quota / fenêtre / plafond, même retour). Le global prouve qu'un index
     * par flux peut être muet alors que le contenu existe — le dossier suit un autre
     * chemin. Silencieux (récit nul) : seul le rattrapage l'appelle.
     * Stoppe aussi après 10 pages sans ligne du flux (déplacé, autre dossier) : un flux
     * clairsemé dans un dossier prolifique ne doit pas faire marcher toute la catégorie.
     */
    private suspend fun backfillCategoryForFeed(
        account: CloudAccount,
        feedId: String,
        categoryId: String,
        counts: MutableMap<String, Int>,
        keep: Int,
        cutoff: Long,
        newerThanMs: Long? = null
    ): Triple<Int, Int, Boolean> {
        val p = providerFor(account.provider)
        var added = 0
        var seen = 0
        var missingStreak = 0
        var continuation: String? = null
        var authFailed = false
        // Lus une fois pour toute la pagination : la file ne change pas pendant la passe.
        val pendingReads = dao.pendingReadIds().toSet()
        while (seen < backfillSafetyCap) {
            val page = runCatching { p.stream(account.token, null, categoryId, pageSize, continuation, newerThanMs) }
                .onFailure {
                    if (it is CancellationException) throw it
                    noteRateLimit(it, account.label)
                    android.util.Log.e("PressIA", "backfill ${account.id} page failed", it)
                    if (isAuthFailure(it)) {
                        authFailed = true
                        markAccountExpired(account.id)
                    }
                }
                .getOrNull() ?: break
            val next = page.continuation
            val advanced = !next.isNullOrBlank() && next != continuation
            val mine = page.articles.filter { it.feedId == feedId }
            if (mine.isEmpty()) {
                if (advanced && ++missingStreak <= 10) { continuation = next; continue }
                break
            }
            missingStreak = 0
            if (cutoff > 0) {
                // La page est triée du plus récent au plus ancien : on ne s'arrête que si son
                // article **le plus récent** est déjà hors fenêtre (page entièrement plus
                // vieille). Avec la date la plus ancienne, une page qui traversait la borne
                // était jetée en entier, articles dans la fenêtre compris.
                val newest = page.articles.maxOf { publishedMs(it.published) }
                if (newest in 1 until cutoff) break
            }
            val known = mine.map { it.id }.chunked(500).flatMap { dao.existingIds(it) }.toSet()
            val fresh = withinHistory(mine, cutoff, known)
            added += storeArticles(
                capByQuota(fresh, counts, known, keep),
                keepReadBeforeMs = cutoffFor(p.id),
                pendingReads = pendingReads
            )
            seen += page.articles.size
            if (feedSaturated(counts[feedId] ?: 0, keep, mine.any { it.id in known })) break
            if (!advanced) break
            continuation = next
        }
        return Triple(added, seen, authFailed)
    }

    /**
     * Passe d'historique d'un flux + repli dossier s'il est muet (voir
     * [backfillCategoryForFeed]). Renvoie (nouveaux, lus, échec d'authentification).
     * Un flux sans aucune page lue est anormal (soit vraiment vide, soit page vide
     * transitoire) : visible dans le log, puis réparé aussitôt si son dossier est connu —
     * sans attendre les compteurs serveur (injoignables une fois sous la rafale de
     * connexion). [onProgress] suit la passe par flux ; le repli reste silencieux.
     */
    private suspend fun healFeed(
        account: CloudAccount,
        feedId: String,
        categoryId: String?,
        counts: MutableMap<String, Int>,
        keep: Int,
        cutoff: Long,
        onProgress: ((seen: Int) -> Unit)? = null,
        allowFallback: (String) -> Boolean = { true },
        newerThanMs: Long? = null
    ): Triple<Int, Int, Boolean> {
        val (a, s, f) = backfillPages(account, feedId, counts, keep, cutoff, onProgress, newerThanMs)
        if (a != 0 || s != 0) return Triple(a, s, f)
        android.util.Log.i("PressIA", "backfill ${account.id} : un flux sans article (0 lu)")
        if (categoryId == null) return Triple(a, s, f)
        // Le serveur ne signale aucun non-lu manquant pour ce flux : son dossier n'apporterait
        // rien, on saute le ratissage (voir `allowFallback`).
        if (!allowFallback(feedId)) {
            android.util.Log.i("PressIA", "rattrapage ${account.id} : repli dossier sauté (compteur serveur à 0)")
            return Triple(a, s, f)
        }
        val (fa, fs, ff) = backfillCategoryForFeed(account, feedId, categoryId, counts, keep, cutoff, newerThanMs)
        android.util.Log.i("PressIA", "rattrapage ${account.id} : repli dossier +$fa/$fs")
        return Triple(a + fa, s + fs, f || ff)
    }

    /**
     * Pages d'historique pour un périmètre (première synchro, ou un flux nouvellement
     * découvert ou en retard) : mêmes bornes partout — quota par flux, fenêtre d'historique,
     * plafond de sécurité — et mêmes garanties (jamais d'avalage d'annulation, 429 signalé,
     * pages vides isolées suivies jusqu'à 3 d'affilée). [onProgress] reçoit les articles lus
     * au fil de l'eau (bandeau) ; null = silencieux (le récit courant du bandeau reste).
     * Renvoie (nouveaux, lus, échec d'authentification).
     */
    private suspend fun backfillPages(
        account: CloudAccount,
        feedId: String?,
        counts: MutableMap<String, Int>,
        keep: Int,
        cutoff: Long,
        onProgress: ((seen: Int) -> Unit)? = null,
        newerThanMs: Long? = null
    ): Triple<Int, Int, Boolean> {
        val p = providerFor(account.provider)
        var added = 0
        var seen = 0
        var emptyStreak = 0
        var continuation: String? = null
        var authFailed = false
        while (seen < backfillSafetyCap) {
            // `getOrNull` et non `getOrElse` : sortir de la boucle depuis une lambda inline
            // (`break`) est une fonctionnalité expérimentale de Kotlin.
            val page = runCatching { p.stream(account.token, feedId, null, pageSize, continuation, newerThanMs) }
                .onFailure {
                    if (it is CancellationException) throw it
                    noteRateLimit(it, account.label)
                    android.util.Log.e("PressIA", "backfill ${account.id} page failed", it)
                    if (isAuthFailure(it)) {
                        authFailed = true
                        markAccountExpired(account.id)
                    }
                }
                .getOrNull() ?: break
            val next = page.continuation
            // Jeton neuf (ni absent ni identique : il ferait boucler la même page) ?
            val advanced = !next.isNullOrBlank() && next != continuation
            if (page.articles.isEmpty()) {
                // Page vide isolée avec un jeton neuf : le compte hoquette parfois, et une
                // page vide ne vaut pas un flux vide — on suit le jeton, au plus 3 vides
                // d'affilée, sinon une première page vide transitoire effaçait tout un flux
                // en silence. Au-delà, c'est vraiment la fin.
                if (advanced && ++emptyStreak <= 3) { continuation = next; continue }
                break
            }
            emptyStreak = 0
            // Pages triées du plus récent au plus ancien : une page entièrement plus vieille
            // que la fenêtre termine (même motif que la réconciliation).
            if (cutoff > 0) {
                val newest = page.articles.maxOf { publishedMs(it.published) }
                if (newest in 1 until cutoff) break
            }
            val known = page.articles.map { it.id }.chunked(500).flatMap { dao.existingIds(it) }.toSet()
            // Hors favoris : les lignes plus vieilles que la fenêtre sautent (sauf déjà
            // connues ou marquées, voir withinHistory).
            val fresh = withinHistory(page.articles, cutoff, known)
            added += storeArticles(capByQuota(fresh, counts, known, keep), keepReadBeforeMs = cutoffFor(p.id))
            seen += page.articles.size
            onProgress?.invoke(seen)
            // Passe par flux : quota atteint sans rien de nouveau à rafraîchir — les pages
            // suivantes (plus vieilles) seraient intégralement jetées. En passe globale les
            // flux se mélangent : on ne peut pas conclure, on continue.
            if (feedId != null && feedSaturated(counts[feedId] ?: 0, keep, page.articles.any { it.id in known })) break
            // Jeton épuisé ou identique (même page en boucle) : fin de la passe.
            if (!advanced) break
            continuation = next
        }
        return Triple(added, seen, authFailed)
    }

    /**
     * Enregistre les articles et renvoie combien étaient inconnus. L'identification passe par lots :
     * SQLite refuse au-delà de ~999 variables liées dans une requête `IN`.
     *
     * Les drapeaux de favoris sont **préservés** : `upsertArticles` remplace la ligne entière, et
     * les étoiles PressIA comme le tableau « Read later » sont des états locaux qu'aucun flux
     * distant ne renvoie. Seule exception : un article qui arrive explicitement marqué
     * `laterSaved` (import du tableau du compte) gagne ce drapeau, sans jamais le perdre.
     *
     * [keepRead] préserve en plus l'état lu/non-lu des articles déjà connus, pour les flux RSS
     * locaux : le fichier du flux ne porte aucune information de lecture, donc chaque
     * resynchronisation les repassait tous en non lus. Les comptes cloud gardent l'inverse —
     * l'état distant fait foi (la file montante a déjà été poussée avant la descente) —, sauf
     * pour les articles plus vieux que la fenêtre d'auto-lecture du service ([keepReadBeforeMs],
     * 31 jours chez Feedly) : là, le « lu » distant ne veut plus dire « lu par l'utilisateur ».
     */
    private suspend fun storeArticles(
        articles: List<ArticleEntity>,
        keepRead: Boolean = false,
        keepReadBeforeMs: Long? = null,
        pendingReads: Set<String>? = null
    ): Int = articlesMutex.withLock {
        storeArticlesLocked(articles, keepRead, keepReadBeforeMs, pendingReads)
    }

    /** Corps de [storeArticles], verrou des articles déjà pris. */
    private suspend fun storeArticlesLocked(
        articles: List<ArticleEntity>,
        keepRead: Boolean,
        keepReadBeforeMs: Long?,
        pendingReads: Set<String>?
    ): Int {
        if (articles.isEmpty()) return 0
        val known = HashSet<String>()
        val prev = HashMap<String, ArticleFlags>()
        // Une seule requête par paquet (drapeaux + existence) au lieu de trois : les
        // drapeaux ne portent que sur des lignes existantes, leurs IDs suffisent.
        articles.map { it.id }.chunked(500).forEach { chunk ->
            dao.flagsOf(chunk).forEach {
                known += it.id
                prev[it.id] = it
            }
        }
        // Le HTML des articles extraits est relu à part, par très petits paquets : 500 corps
        // de 300 Ko ne tiennent pas dans la fenêtre de curseur (~2 Mo).
        prev.values.filter { it.fullFetched }.map { it.id }.chunked(3).forEach { chunk ->
            dao.extractedContentOf(chunk).forEach { c ->
                prev[c.id]?.let { prev[c.id] = it.copy(content = c.content) }
            }
        }
        // Source de l'article, figée à l'enregistrement : la ligne `subscriptions` peut disparaître
        // (désabonnement) et l'article garder son origine — c'est ce que lisent les favoris.
        val needsTitle = articles.any { it.feedTitle.isBlank() }
        val feedTitles = if (needsTitle) dao.subscriptions().associate { it.id to it.title } else emptyMap()
        val tagged = if (needsTitle) {
            articles.map { a -> if (a.feedTitle.isBlank()) a.copy(feedTitle = feedTitles[a.feedId].orEmpty()) else a }
        } else articles
        // Le HTML est plafonné à l'écriture : une ligne plus grosse que la fenêtre de curseur
        // d'Android (~2 Mo) rend la liste d'articles illisible (crash « CursorWindow »).
        val capped = tagged.map { a ->
            a.copy(summary = capArticleHtml(a.summary), content = capArticleHtml(a.content))
        }
        // Lectures encore dans la file montante : la descente ne doit pas les défaire (voir
        // mergeIncomingArticle). Un appelant qui écrit en boucle (paginations) la lit une fois
        // et la passe ; sinon une requête par écriture.
        val pending = pendingReads ?: dao.pendingReadIds().toSet()
        val merged = capped.map { a ->
            mergeIncomingArticle(a, prev[a.id], keepRead, keepReadBeforeMs, pending)
        }
        val fresh = merged.count { it.id !in known }
        // `upsertArticles` est un INSERT OR REPLACE : il ne déclenche pas le trigger de
        // suppression de l'index FTS (les termes de l'ancienne version resteraient, et le rowid
        // pouvait être réutilisé). On retire donc d'abord les lignes d'index des identifiants
        // réinsérés — les anciennes valeurs sont encore dans `articles` — puis on remplace, le
        // trigger d'insertion réindexant les nouvelles.
        db.withTransaction {
            merged.map { it.id }.chunked(500).forEach { chunk ->
                val placeholders = chunk.joinToString(",") { "?" }
                db.openHelper.writableDatabase.execSQL(
                    "DELETE FROM article_fts WHERE docid IN " +
                        "(SELECT rowid FROM articles WHERE id IN ($placeholders))",
                    chunk.toTypedArray()
                )
            }
            dao.upsertArticles(merged)
        }
        return fresh
    }

    /** Images d'un article marquées téléchargées, sous le verrou des articles (voir `storeArticles`). */
    private suspend fun markImagesCached(ids: List<String>) = articlesMutex.withLock {
        ids.chunked(500).forEach { dao.markArticlesImagesCached(it) }
    }

    /**
     * Réécrit les dossiers d'un compte sans perdre les affectations de flux.
     *
     * `subscriptions.categoryId` référence `categories.id` avec ON DELETE SET NULL : effacer les
     * dossiers d'un compte détachait donc de fait les flux, y compris ceux d'autres comptes qui
     * y étaient rangés — cas d'un flux RSS local rangé dans un dossier Feedly. On mémorise donc
     * les affectations avant, et on restaure après réinsertion celles qui se sont volatilisées.
     *
     * L'ordre choisi par l'utilisateur est lui aussi mémorisé : les dossiers arrivent du compte
     * avec un rang nul, et une réinsertion naïve remettrait tous les dossiers dans l'ordre
     * alphabétique à chaque synchronisation.
     */
    private suspend fun replaceCategories(accountId: String, incoming: List<CategoryEntity>) {
        val before = dao.subscriptions().mapNotNull { s -> s.categoryId?.let { s.id to it } }.toMap()
        val labels = dao.categories().associate { it.id to it.label }
        val ranks = dao.categories().associate { it.id to it.sortOrder }
        val present = incoming.map { it.id }.toSet()
        // Une seule transaction : effacement, réinsertion et restauration des affectations.
        // Hors transaction, un processus tué entre les deux laissait tous les flux détachés
        // (ON DELETE SET NULL) — le rangement manuel était perdu.
        db.withTransaction {
            dao.clearCategoriesOf(accountId)
            dao.upsertCategories(incoming.map { c -> c.copy(sortOrder = ranks[c.id] ?: 0) })
            // Regroupé par dossier visé : un déplacement par dossier au lieu d'un par flux.
            val moves = HashMap<String?, MutableList<String>>()
            dao.subscriptions().forEach { s ->
                val wanted = before[s.id] ?: return@forEach
                if (s.categoryId == wanted) return@forEach
                val restored = when {
                    wanted in present -> wanted
                    // Le dossier visé n'existe plus côté compte : on le recrée chez les flux locaux
                    // pour ne pas perdre l'organisation saisie par l'utilisateur.
                    isLocalProvider(s.provider) -> localMirror(labels[wanted].orEmpty())
                    else -> null
                }
                if (s.categoryId != restored) moves.getOrPut(restored) { mutableListOf() } += s.id
            }
            moves.forEach { (target, ids) -> dao.moveFeeds(ids, target) }
        }
    }

    /**
     * Actualise le tableau « Read later » des comptes. Le marquage est propre au compte et
     * indépendant des étoiles PressIA : un article peut être dans l'un, l'autre, ou les deux.
     */
    suspend fun syncReadLater(): Int = withContext(Dispatchers.IO) {
        val accounts = cloudAccounts()
        if (accounts.isEmpty()) return@withContext 0
        val added = coroutineScope {
            // Une replongée **par service** : deux comptes du même service partagent les lignes
            // `subscriptions`, si bien que l'effacement de l'un emportait les marques que l'autre
            // venait de poser — et l'empreinte « inchangé » de celui-ci les laissait perdues.
            accounts.groupBy { providerBase(it.id) }.values.map { group ->
                async { syncReadLaterService(group) }
            }.awaitAll().sum()
        }
        // Pas de passe miniatures ici : les appelants (pipeline, première synchronisation) en
        // lancent déjà une en parallèle, et un second passage simultané doublait les
        // téléchargements. `pokeLists` suffit pour faire suivre le tableau.
        // Le tableau a changé : les favoris suivent sans attendre la fin du pipeline.
        pokeLists()
        added
    }

    /**
     * Replonge le tableau d'un service : une seule fois pour ses comptes, puisque leurs flux
     * partagent les mêmes lignes. Si un compte échoue **avant** l'effacement, rien n'est touché :
     * on ne saurait pas quelles marques lui appartenaient.
     */
    private suspend fun syncReadLaterService(group: List<CloudAccount>): Int {
        val provider = providerFor(group.first().provider)
        // Une étoile encore en file interdit le saut par empreinte : le serveur n'est pas à
        // jour de ce geste. La file est relue **avant** pour cette décision seulement.
        val idSets = HashMap<String, IdSet?>()
        var allUnchanged = dao.pendingLaterActions().isEmpty()
        // Voie légère d'abord : mêmes IDs qu'au dernier import (liste complète, rien en attente)
        // = rien à redescendre — ni contenus, ni stockage, ni miniatures (la passe avec compteur
        // couvre déjà les miniatures des articles). Un appel IDs réussi prouve la session.
        for (account in group) {
            try {
                val idSet = provider.readLaterIds(account.token)
                idSets[account.id] = idSet
                if (idSet != null) clearAccountExpired(account.id)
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
                noteRateLimit(e, account.label)
                android.util.Log.e("PressIA", "read later ${account.id} failed", e)
                if (isAuthFailure(e)) markAccountExpired(account.id)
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
                // Liste vide sans IDs : état inconnu (endpoint refusé), on ne touche à rien.
                if (items.isEmpty() && idSets[account.id] == null) return 0
                if (items.isNotEmpty()) clearAccountExpired(account.id)
                tables[account.id] = items
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                noteRateLimit(e, account.label)
                android.util.Log.e("PressIA", "read later ${account.id} failed", e)
                if (isAuthFailure(e)) markAccountExpired(account.id)
                return 0
            }
        }
        // Un article retiré du tableau ne doit pas rester marqué : on repart d'un tableau vierge,
        // une seule fois pour le service, puis on repose celui de chaque compte. L'effacement
        // est **propre au service** : un flux suivi par deux services ne perd pas les marques
        // de l'autre (leur passe « inchangée » ne les réimporterait pas).
        //
        // L'effacement porte sur **tous** les articles marqués par ce service
        // (`clearLaterOfService`), pas sur les flux du compte : `subscriptions` ne porte
        // qu'une ligne par flux, et un flux suivi par Feedly *et* Inoreader appartient à un
        // seul des deux comptes. La passe de l'autre service ne le voyait donc pas, et un
        // article retiré de son tableau gardait sa marque « À lire plus tard - [service] »
        // indéfiniment.
        //
        // Cela couvre aussi les articles des flux qu'on ne suit plus (le tableau en garde par
        // nature) : plus besoin de la seconde passe `clearLaterOrphans`, qui ne visait qu'eux.
        //
        // L'empreinte est vidée **avant** l'effacement : une coupure du processus entre les deux
        // laissait les marques perdues et l'empreinte inchangée, donc jamais réimportées — la
        // liste « Read later » restait vide. Vide, elle force la replongée suivante ; elle est
        // reposée à la fin de l'import.
        group.forEach { storeReadLaterHash(it.id, "") }
        dao.clearLaterOfService(provider.id)
        var added = 0
        for (account in group) {
            val items = tables[account.id].orEmpty()
            added += storeArticles(items, keepReadBeforeMs = cutoffFor(provider.id))
            // Le tableau redescendu est marqué de son service : c'est ce qui sépare
            // « À lire plus tard - Feedly » de celui d'Inoreader dans les Favoris.
            // Paquets de 500 : un tableau de plusieurs milliers d'identifiants dépasse
            // la limite de variables SQLite des anciens Android.
            items.map { it.id }.chunked(500).forEach {
                dao.setLaterProvider(it, provider.id)
            }
            storeReadLaterHash(account.id, savedHash(account, items.map { it.id }.toSet()))
        }
        // Étoiles posées ou retirées pendant la replongée : la file est relue **après**
        // l'import (une étoile arrivée pendant le téléchargement n'était pas dans la liste
        // lue au début), et appliquée dans l'ordre : la dernière action par article gagne.
        dao.pendingLaterActions().forEach { a ->
            if (a.kind == "save") dao.markLaterSaved(listOf(a.articleId))
            else dao.unmarkLaterSaved(listOf(a.articleId))
        }
        return added
    }

    /**
     * Rétention, deux bornes : le réglage « Articles conservés par flux » (au-delà du
     * quota, les plus anciens de chaque flux partent — favoris et « Read later »
     * conservés), et la « Durée d'historique hors favoris » (plus vieux que la fenêtre,
     * même exclusion). Seuls les flux en dépassement de quota sont balayés (détectés en
     * une requête) : les autres ne peuvent pas avoir gonflé, inutile de les vérifier à
     * chaque synchronisation.
     *
     * Rend les images des articles partis : leurs lignes une fois supprimées, plus rien ne
     * dit quelles entrées retirer du cache disque (voir l'appelant).
     */
    private suspend fun pruneArticles(): List<String> {
        val keep = maxItems().coerceAtLeast(1)
        var deleted = 0
        // URLs relevées **avant** chaque suppression : le cache Coil ne s'interroge pas.
        val gone = ArrayList<String>()
        dao.overQuotaFeedIds(keep).forEach { feed ->
            dao.overflowArticleIds(feed, keep).chunked(500).forEach { ids ->
                gone += imagesOf(dao.articleHtmlSizesOfIds(ids))
                deleted += dao.deleteArticlesByIds(ids)
            }
        }
        if (deleted > 0) {
            android.util.Log.i("PressIA", "pruneArticles: $deleted articles au-delà du quota ($keep/flux)")
        }
        // L'historique est une borne de **rétention** et pas seulement de synchronisation :
        // sans cette passe, les articles déjà en base survivaient à la fenêtre (le filtrage
        // d'entrée les exempte dès qu'ils sont connus) et ne partaient qu'au quota.
        val months = prefs.data.first()[Prefs.HISTORY_MONTHS] ?: Prefs.HISTORY_MONTHS_DEFAULT
        val cutoff = historyCutoffMs(System.currentTimeMillis(), months)
        var expired = 0
        if (cutoff > 0L) {
            dao.expiredArticleIds(cutoff).chunked(500).forEach { ids ->
                gone += imagesOf(dao.articleHtmlSizesOfIds(ids))
                expired += dao.deleteArticlesByIds(ids)
            }
            if (expired > 0) {
                android.util.Log.i("PressIA", "pruneArticles: $expired articles hors historique ($months mois)")
            }
        }
        // Pas de `gcThumbs` ici : les deux appelants (fin de `syncDown`, fin de `initialSync`)
        // le font eux-mêmes, une seule fois — le faire ici listait le dossier des miniatures
        // deux fois de suite quand la taille avait supprimé quelque chose.
        // Rétention des statistiques : deux tables qui ne faisaient que grossir (une ligne par
        // ouverture et par extraction), et l'export les emportait en entier.
        val statsCutoff = historyCutoffMs(System.currentTimeMillis(), STATS_KEEP_MONTHS)
        if (statsCutoff > 0L) {
            dao.pruneReadingEvents(statsCutoff)
            dao.pruneExtractEvents(statsCutoff)
        }
        return gone.distinct()
    }

    /** Supprime les miniatures dont plus aucun article n'a besoin ; rend les URLs encore réclamées. */
    private suspend fun gcThumbs(): Set<String> {
        // Décomposé (catalogue puis disque) : c'est la passe la plus lourde du bloc de fin, et
        // savoir laquelle des deux pèse décide du remède (requête ou listing).
        val t0 = System.currentTimeMillis()
        val urls = dao.allThumbUrls()
        val tUrls = System.currentTimeMillis()
        val keep = urls.flatMapTo(HashSet()) { ThumbStore.thumbFileNames(it) }
        val tQuery = System.currentTimeMillis()
        val removed = ThumbStore.gc(ctx, keep)
        android.util.Log.i(
            "PressIA",
            "gcThumbs: requete=${tUrls - t0}ms (${urls.size} urls) noms=${tQuery - tUrls}ms " +
                "(${keep.size} noms) disque=${System.currentTimeMillis() - tQuery}ms" +
                if (removed > 0) " ($removed orphelines retirées)" else ""
        )
        return urls.toHashSet()
    }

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
    private suspend fun vacuum() = withContext(Dispatchers.IO) {
        runCatching {
            db.openHelper.writableDatabase.execSQL("VACUUM")
            db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
            // VACUUM peut renuméroter les rowid d'une table sans clé INTEGER : l'index FTS4
            // (docid = rowid) serait alors décalé. On le reconstruit depuis la table de contenu.
            db.openHelper.writableDatabase.execSQL("INSERT INTO article_fts(article_fts) VALUES('rebuild')")
        }.onFailure { android.util.Log.w("PressIA", "VACUUM impossible : ${it.message}") }
    }

    /**
     * Rejoue les favoris venus d'une restauration de sauvegarde sur les articles désormais présents.
     * Seuls ceux qui sont effectivement arrivés sont retirés de la mémoire, les autres attendront
     * une synchronisation ultérieure.
     */
    private suspend fun replayRestoredStarred() {
        val pending = parseRestoredStarred(prefs.flow(Prefs.RESTORED_STARRED, "").first())
        if (pending.isEmpty()) return
        // Paquets de 500 : la file peut porter des milliers d'identifiants après une
        // restauration, et SQLite n'accepte pas autant de variables sur les anciens Android.
        val arrived = pending.chunked(500).flatMap { dao.existingIds(it) }.toSet()
        if (arrived.isEmpty()) return
        arrived.chunked(500).forEach { dao.markStarred(it) }
        val stillWaiting = pending - arrived
        prefs.set(Prefs.RESTORED_STARRED, encodeRestoredStarred(stillWaiting))
    }

    /**
     * Rejoue les lus locaux venus d'une restauration, sur le même principe : seuls les articles
     * arrivés dont le flux est (toujours) local sont passés en lus, directement par le DAO pour
     * ne jamais enfiler de poussée cloud. Les autres attendent, les flux cloud sont oubliés.
     */
    private suspend fun replayRestoredRead() {
        val pending = parseRestoredRead(prefs.flow(Prefs.RESTORED_READ, "").first())
        if (pending.isEmpty()) return
        val arrived = pending.map { it.id }.chunked(500).flatMap { dao.existingIds(it) }.toSet()
        if (arrived.isEmpty()) return
        // Une requête pour tout le paquet : deux requêtes par ligne (article puis flux)
        // balayaient la base autant de fois qu'il y avait d'articles restaurés.
        val localFeeds = dao.subscriptions().filter { isLocalProvider(it.provider) }.mapTo(HashSet()) { it.id }
        val feedOf = arrived.toList().chunked(500)
            .flatMap { dao.feedOfIds(it) }
            .associate { it.id to it.feedId }
        pending.filter { it.id in arrived }.forEach { r ->
            if (feedOf[r.id] in localFeeds) dao.setRead(r.id, false, r.readAt)
        }
        val stillWaiting = pending.filter { it.id !in arrived }
        prefs.set(Prefs.RESTORED_READ, encodeRestoredRead(stillWaiting))
    }

    // ----- Sync montante (file bidirectionnelle) -----

/**
     * Pousse les actions en attente vers le bon compte. L'action est rattachée au compte qui détient
     * le flux concerné, pas au compte actif : sans cela, un article d'un second compte Feedly
     * serait marqué lu chez le mauvais compte.
 *
 * Les favorites ne figurent plus dans la file : l'étoile PressIA est locale. Les éventuelles
 * lignes « star » / « unstar » laissées par une version antérieure sont simplement vidées.
 * Seules les étoiles d'articles Feedly y transitent (« save » / « unsave » → « Read later »).
 */
    /** File montante non vide ? (pour n'annoncer l'envoi que s'il a vraiment lieu). */
    suspend fun hasPendingSync(): Boolean = withContext(Dispatchers.IO) {
        dao.hasQueuedActions() > 0
    }

    /**
     * Pousse la file montante, sous verrou (voir [pushMutex]) : deux appels concurrents
     * attendent leur tour au lieu de repousser les mêmes lignes. [onProgress] reçoit le nombre de
     * lignes traitées après chaque page (marquage groupé : barre du bas).
     */
    suspend fun pushQueue(onProgress: ((done: Int) -> Unit)? = null): Int =
        pushMutex.withLock {
            // La demande « repousse la file » est consommée : elle est replacée en fin de passe.
            pushAgain.tryReceive()
            var n = pushQueueUnlocked(onProgress)
            // Une action utilisateur a demandé une poussée pendant celle-ci : une seule reprise,
            // pas une par action (voir `schedulePush`).
            while (pushAgain.tryReceive().isSuccess) n += pushQueueUnlocked(onProgress)
            n
        }

    /**
     * Poussée demandée par une action utilisateur (article lu, étoile) : **fusionnée** avec la
     * passe en cours.
     *
     * Chaque lecture appelait `pushQueue` : lire vingt articles en rafale faisait vingt passes
     * sérialisées par [pushMutex], donc vingt allers-retours réseau. Ici, une passe déjà en
     * cours repassera la file à la fin (un seul drapeau, pas un par action) et l'appelant
     * n'attend pas son tour quand c'est le cas. Hors passe en cours, la poussée se fait
     * normalement : la file peut porter une ligne arrivée juste après la dernière lecture de la
     * passe précédente, et elle ne doit pas attendre la synchro suivante.
     */
    suspend fun schedulePush() {
        // La demande est **conservée** même si une passe est en cours : c'est elle qui la
        // reprend en fin de passe. Le canal est confluent : plusieurs actions n'en font
        // qu'une.
        pushAgain.trySend(Unit)
        if (pushMutex.isLocked) return
        pushMutex.withLock {
            // La demande a pu être consommée par la passe qu'on vient de côtoyer : la file est
            // alors vide pour nous, et `pushQueueUnlocked` rend 0 sans réseau.
            pushAgain.tryReceive()
            pushQueueUnlocked()
            while (pushAgain.tryReceive().isSuccess) pushQueueUnlocked()
        }
    }

    private suspend fun pushQueueUnlocked(onProgress: ((done: Int) -> Unit)? = null): Int =
        withContext(Dispatchers.IO) {
        // Hors ligne, chaque envoi échouerait : sans cette sortie, dix articles lus tapaient
        // le réseau (et son délai d'échec) une fois par article. Les lignes restent en file.
        if (!isOnline()) return@withContext 0
        val accounts = cloudAccounts()
        var done = 0
        var pages = 0
        // Flux des comptes dont la session est morte (401), et **identifiants de ces comptes** :
        // leurs lignes restent en file pour la reconnexion, mais elles sortent du périmètre de
        // cette passe — cent lignes mortes en tête empêchaient sinon les autres comptes d'être
        // poussés, et la synchro ne pouvait plus rien avancer du tout. L'identifiant du compte
        // figure aussi dans `feedId` d'une action « Read later » d'un flux non suivi (voir
        // `setStarred`) : la même exclusion s'y applique.
        val skipped = expiredAccounts().toHashSet()
        // L'avancement suit chaque lot réellement envoyé, pas la seule page : une page peut
        // couvrir **deux comptes** (deux envois distincts), ou plusieurs sortes d'actions, et
        // la barre doit avancer à chacun — sans requête supplémentaire, c'est le découpage de
        // la file qui le donne.
        fun report(added: Int) {
            if (added <= 0) return
            done += added
            // Le rappel reçoit le **lot** parti (et non le cumul de cet appel) : deux opérations
            // qui se chevauchent (marquage puis annulation) additionnent ainsi leurs lignes.
            onProgress?.invoke(added)
        }
        // La file se sert par pages (`pendingSync` en rend 100) : on les enchaîne **jusqu'à ce
        // qu'elle soit vide**. Chaque tour retire au moins une ligne (ou n'en retire aucune, et
        // on s'arrête) : un marquage groupé de plusieurs milliers d'articles part en entier, au
        // lieu de rester aux trois quarts dans la file et d'être rouvert par la synchro suivante.
        while (true) {
            val pending = dao.pendingSyncExcept(
                skipped.toList(), if (skipped.isEmpty()) 1 else 0
            )
            if (pending.isEmpty()) break
            val before = done
            // Annulation d'un marquage pendant la poussée : la lecture pas encore partie et son
            // « non lu » sortent de la file (le serveur n'a jamais vu le lu) — voir
            // [undoneReadRows]. Ce qui est déjà parti garde son « non lu » et sera corrigé.
            val undone = undoneReadRows(
                pending.map { QueuedAction(it.rowId, it.articleId, it.kind, it.createdAt) },
                // Borné au haut de page : un « unread » plus ancien qu'elle ne peut pas la
                // défaire, relire toute la file à chaque page coûtait des dizaines de milliers
                // de lignes sur un marquage groupé.
                dao.pendingReadUnreadSince(pending.minOf { it.createdAt })
            )
            val toSend = if (undone.isEmpty()) pending else pending.filterNot { it.rowId in undone }
            if (undone.isNotEmpty()) {
                android.util.Log.i("PressIA", "file: annulation, ${undone.size} lignes retirées")
                undone.chunked(500).forEach { dao.dequeueAll(it) }
                report(undone.size)
            }
            if (accounts.isEmpty()) {
                // Plus aucun compte cloud : la file n'a plus de destinataire, on la vide.
                toSend.map { it.rowId }.chunked(500).forEach { dao.dequeueAll(it) }
                report(toSend.size)
            } else if (toSend.isNotEmpty()) {
                pushPage(toSend, accounts, ::report)
            }
            // Rien n'a pu partir (réseau en échec, quota atteint, session morte) : rejouer la
            // même page n'apporterait rien. Un compte dont la session vient d'être déclarée
            // morte est écarté, et la file continue avec les autres : sans cela, ses lignes
            // en tête bloquaient toute la file jusqu'à la reconnexion.
            if (done == before) {
                val dead = expiredAccounts()
                val deadFeeds = if (dead.isEmpty()) emptyList()
                else dao.subscriptions().filter { it.provider in dead }.map { it.id }
                val fresh = deadFeeds.filter { it !in skipped }
                if (fresh.isEmpty()) break
                skipped += fresh
                continue
            }
            pages++
        }
        if (done > 0) android.util.Log.i("PressIA", "file: $done lignes traitées ($pages pages)")
        done
    }

    /**
     * Pousse une page de la file (voir [pushQueue]) vers le compte de chaque action.
     * [onDropped] reçoit le nombre de lignes traitées (poussées ou vidées) **après chaque
     * envoi** : un groupe par compte, donc une étape de la barre par agrégateur concerné.
     */
    private suspend fun pushPage(
        pending: List<SyncActionEntity>,
        accounts: List<CloudAccount>,
        onDropped: (Int) -> Unit
    ) {
        // Regroupées par compte, puis poussées dans l'ordre de la file par segments de même
        // sorte : 1 appel réseau par segment (les API acceptent des listes) au lieu d'1 par
        // article — une file hors-ligne de 50 lus part en 1 appel.
        //
        // Résolution du compte mémoïsée par flux : `accountFor` interroge la base une fois par
        // ligne, et une page de 100 lignes d'un même flux faisait 100 requêtes identiques.
        val accountCache = HashMap<String, CloudAccount?>()
        suspend fun accountOf(a: SyncActionEntity): CloudAccount? {
            val key = a.feedId ?: a.articleId
            if (accountCache.containsKey(key)) return accountCache[key]
            return accountFor(a, accounts).also { accountCache[key] = it }
        }
        val groups = LinkedHashMap<CloudAccount?, MutableList<SyncActionEntity>>()
        pending.forEach { a -> groups.getOrPut(accountOf(a)) { mutableListOf() } += a }
        groups.forEach { (account, actions) ->
            // Flux local (ou compte retiré) : rien à pousser, la ligne part — la garder la
            // ferait réessayer à chaque synchro sans jamais pouvoir aboutir.
            if (account == null) {
                actions.map { it.rowId }.chunked(500).forEach { dao.dequeueAll(it) }
                onDropped(actions.size)
                return@forEach
            }
            val p = providerFor(account.provider)
            suspend fun drop(rows: List<SyncActionEntity>) {
                rows.map { it.rowId }.chunked(500).forEach { dao.dequeueAll(it) }
                onDropped(rows.size)
                clearAccountExpired(account.id)
            }
            suspend fun postpone(rows: List<SyncActionEntity>, e: Throwable) {
                android.util.Log.w("PressIA", "file: ${rows.size} ${rows.firstOrNull()?.kind} reportée : ${e::class.java.simpleName} ${e.message}")
                noteRateLimit(e, account.label)
                if (isAuthFailure(e)) markAccountExpired(account.id)
                // Refus définitif (4xx explicite) : aucun nouvel essai ne le changera. La ligne
                // est jetée tout de suite — la garder la ferait retenter à chaque passe et
                // bloquerait les suivantes. Une erreur transitoire (réseau, quota, session,
                // panne serveur 5xx) laisse la ligne en file pour la prochaine synchronisation.
                if (queueRefusalIsPermanent(e, rateLimitOf(e, account.label) != null)) {
                    android.util.Log.w(
                        "PressIA",
                        "file: ${rows.size} ${rows.firstOrNull()?.kind} refusée(s) définitivement, retirée(s)"
                    )
                    // Journal : le refus et sa cause (le service a dit non, la ligne est jetée).
                    logSync(
                        SyncLogKind.QUEUE, account.label,
                        "${rows.size} × ${rows.firstOrNull()?.kind} : ${syncFailureCause(e)}"
                    )
                    rows.map { it.rowId }.chunked(500).forEach { dao.dequeueAll(it) }
                    onDropped(rows.size)
                }
            }
            // Un lot en échec retombe à l'unité (ancien comportement) : un seul identifiant
            // rejeté ne bloque pas le lot. Sauf session morte ou quota : réessayer à l'unité
            // n'apporterait rien (et aggraverait le 429) — on reporte tout le lot.
            suspend fun flushRows(rows: List<SyncActionEntity>, call: suspend (List<String>) -> Unit) {
                if (rows.isEmpty()) return
                runCatching { call(rows.map { it.articleId }) }
                    .onSuccess { drop(rows) }
                    .onFailure {
                        if (it is CancellationException) throw it
                        if (isAuthFailure(it) || rateLimitOf(it, account.label) != null ||
                            it is java.io.IOException) {
                            // Session morte, quota ou réseau : réessayer à l'unité ne peut pas
                            // réussir et multipliait les requêtes (hors ligne, dix articles lus
                            // déclenchaient ainsi un appel par article). Seul un refus HTTP
                            // (4xx) justifie le repli à l'unité, pour isoler l'identifiant fautif.
                            postpone(rows, it)
                        } else {
                            rows.forEach { row ->
                                val one = listOf(row)
                                runCatching { call(listOf(row.articleId)) }
                                    .onSuccess { drop(one) }
                                    .onFailure { e ->
                                        if (e is CancellationException) throw e
                                        postpone(one, e)
                                    }
                            }
                        }
                    }
            }
            // États locaux d'anciennes versions : rien à pousser, juste à vider.
            val legacy = actions.filter { it.kind == "star" || it.kind == "unstar" }
            legacy.map { it.rowId }.chunked(500).forEach { dao.dequeueAll(it) }
            if (legacy.isNotEmpty()) onDropped(legacy.size)
            // Vidage DANS L'ORDRE DE LA FILE (createdAt), segment par segment : voir
            // `syncActionRuns`. Un regroupement par sorte inverserait les actions d'un même
            // article — et surtout un `markAllRead` en attente repartirait APRÈS les `unread`
            // d'un « Annuler », réécrivant l'annulation côté serveur.
            syncActionRuns(actions).forEach { run ->
                when (run.first().kind) {
                    "read" -> flushRows(run) { p.markRead(account.token, it) }
                    "unread" -> flushRows(run) { p.markUnread(account.token, it) }
                    "save" -> flushRows(run) { p.markSaved(account.token, it) }
                    "unsave" -> flushRows(run) { p.markUnsaved(account.token, it) }
                    // « Tout marquer lu » : un appel par flux (liste acceptée) et/ou un appel
                    // « tout le compte » quand la ligne est **globale** (vue « Tous les
                    // articles ») : la jeter sans réseau perdait silencieusement le marquage.
                    //
                    // Une ligne globale est **éclatée en une ligne par compte** à l'enfilement
                    // (voir `markAllReadRows`) : chaque compte reçoit alors la sienne, servie
                    // et retirée indépendamment. Avant, la ligne partait pour tous les comptes
                    // joignables à la fois et était retirée dès que l'un d'eux avait répondu :
                    // un compte à session expirée n'apprenait jamais le marquage, et la
                    // réconciliation rouvrait à sa reconnexion tous les articles que
                    // l'utilisateur venait de marquer lus.
                    "markAllRead" -> {
                        val push = markAllReadPush(run, accounts.map { it.id }.toSet())
                        // Un compte déjà marqué expiré répondrait 401 : le viser garderait la
                        // ligne en file à chaque passe (« envoi des modifications » sans fin).
                        // On sert les comptes joignables et on retire la ligne ; si **tous**
                        // sont expirés, elle attend la reconnexion sans aucun appel réseau.
                        val expired = expiredAccounts()
                        val targets = markAllReadTargets(push, accounts, expired)
                        if (push.nothing) drop(run)
                        else if (push.global && targets.isEmpty()) {
                            // Rien à joindre : la ligne reste (le bandeau « session expirée »
                            // est déjà affiché). Le compte la recevra à sa reconnexion.
                        } else runCatching {
                            if (push.feedIds.isNotEmpty()) p.markAllRead(account.token, push.feedIds)
                            // « Tout le compte » : une ligne **globale** vise tous les comptes
                            // cloud joignables ; une ligne **par compte** ne vise que lui.
                            // Un échec reporte la ligne entière — le marquage est idempotent,
                            // les comptes déjà servis le seront à nouveau sans dommage.
                            targets.forEach { acc ->
                                runCatching { providerFor(acc.provider).markAllReadGlobal(acc.token) }
                                    .onSuccess { clearAccountExpired(acc.id) }
                                    .onFailure { e ->
                                        if (e is CancellationException) throw e
                                        noteRateLimit(e, acc.label)
                                        if (isAuthFailure(e)) markAccountExpired(acc.id)
                                        throw e
                                    }
                            }
                        }
                            .onSuccess { drop(run) }
                            .onFailure {
                                if (it is CancellationException) throw it
                                postpone(run, it)
                            }
                    }
                    // Sorte inconnue (file d'une version plus récente) : rien à pousser, on la
                    // vide pour ne pas bloquer celles qui suivent.
                    else -> drop(run)
                }
            }
        }
    }

    /**
     * Compte responsable d'une action en attente, déduit du flux puis de l'article.
     *
     * `null` = **rien à pousser** : action d'un flux qui n'appartient à aucun compte cloud
     * (RSS local, ou flux désabonné depuis). Elle est alors vidée sans réseau — l'état local
     * est déjà à jour. Sans ça, elle partait au premier compte cloud, qui recevait des
     * identifiants d'articles qu'il ne connaît pas (rejet, ligne en échec à chaque synchro).
     */
    private suspend fun accountFor(action: SyncActionEntity, accounts: List<CloudAccount>): CloudAccount? {
        // Action d'un tableau « Read later » d'un flux non suivi : la ligne porte l'identifiant
        // du compte à la place d'un flux (il n'y a pas d'abonnement pour le retrouver).
        action.feedId?.let { f -> accounts.firstOrNull { it.id == f }?.let { return it } }
        val feedId = action.feedId ?: action.articleId.takeIf { it.isNotBlank() }?.let { dao.article(it)?.feedId }
        // Sans flux : « tout le compte » (vue « Tous les articles »), ou état d'un article dont
        // le flux n'est plus connu. La ligne est traitée avec le premier compte (`pushPage`
        // pousse alors le marquage global à **tous** les comptes, voir la branche
        // « markAllRead ») : n'importe lequel fait l'affaire comme porteur du groupe.
        if (feedId.isNullOrBlank()) return accounts.first()
        val owner = dao.subscription(feedId)?.provider
        if (isLocalProvider(owner)) return null
        // Compte du flux : identifiant complet (« feedly#xxx »), ou service seul sur une base
        // écrite par une version antérieure (« feedly ») → premier compte de ce service.
        return accounts.firstOrNull { sameAccount(it.id, owner) }
            ?: accounts.firstOrNull { providerBase(it.id) == providerBase(owner) }
    }

    /** Vide la file de synchronisation (bascule cloud → RSS local). */
    suspend fun purgeQueue() = withContext(Dispatchers.IO) {
        android.util.Log.i("PressIA", "file montante vidée (RSS local)")
        dao.clearQueue()
    }

    suspend fun unreadByFeed(): Map<String, Int> =
        dao.unreadByFeed().associate { it.feedId to it.c }

    /**
     * Non-lus agrégés par dossier affiché (drawer). Un dossier fusionné additionne ses
     * dossiers d'origine ; un flux sans dossier n'apparaît pas.
     */
    suspend fun unreadByFolder(): Map<String, Int> {
        val perFeed = unreadByFeed()
        val subs = dao.subscriptions()
        val perCat = HashMap<String, Int>()
        subs.forEach { s ->
            val catId = s.categoryId ?: return@forEach
            perCat[catId] = (perCat[catId] ?: 0) + (perFeed[s.id] ?: 0)
        }
        val cats = dao.categories()
        val out = HashMap<String, Int>()
        cats.forEach { cat ->
            val n = perCat[cat.id] ?: 0
            out[cat.id] = n
            // Les dossiers homonymes d'un dossier fusionné partagent le compteur.
            val key = MERGED_PREFIX + cat.label.trim().lowercase()
            out[key] = (out[key] ?: 0) + n
        }
        return out
    }
    /** Abonnement d'un flux : son titre sert de nom (affiché sous le titre article). */
    suspend fun subscription(feedId: String): SubscriptionEntity? = dao.subscription(feedId)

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
        "articles ${formatCacheBytes(b.dbBytes)} · images ${formatCacheBytes(b.coilBytes)} · " +
            "miniatures ${formatCacheBytes(b.thumbsBytes)}"

    /**
     * Vide le cache : images (miniatures + cache Coil) et HTML extraits via Readability.
     * Les articles sont conservés avec leur extrait RSS : seul le suivi des images est
     * réinitialisé (la prochaine synchronisation récupère les images des articles
     * conservés), et la prochaine ouverture en mode complet ré-extrait l'article.
     */
    suspend fun clearCache() = clearImages()

    /**
     * Ne vide que les images et les extractions (force le re-téléchargement). Les images
     * d'articles sont récupérées à la prochaine synchronisation, les favicons à la
     * synchronisation suivante — la passe est remise à zéro ici, donc due immédiatement
     * (voir [faviconsDue]) ; [refreshFavicons] la refait tout de suite sans attendre.
     * Les contenus extraits repartent de l'extrait RSS au prochain double-tap.
     */
    suspend fun clearImages() = withContext(Dispatchers.IO) {
        ThumbStore.clear(ctx)
        dao.resetThumbsCached()
        dao.clearFullContents()
        runCatching { coil.Coil.imageLoader(ctx).diskCache?.clear() }
        // Le cache vidé emporte les favicons : la passe redevient due, sans attendre le délai
        // d'une nouvelle tentative (voir `faviconsDue`).
        prefs.set(Prefs.FAVICONS_AT, 0L)
        prefs.set(Prefs.FAVICONS_FEEDS, "")
        // La prochaine passe images relèvera de nouveau les fichiers manquants.
        thumbsAudited = false
    }

    /**
     * Passe de favicons, **seulement si elle est due** — première passe de l'appareil, abonnement
     * arrivé depuis la dernière passe, ou rafraîchissement mensuel (voir [faviconsDue]). Une icône
     * absente ne la relance pas : l'affichage la réclame à la première liste, et le bouton
     * « Actualiser favicons » la force.
     *
     * C'est la décoration la moins volatile de l'application : la relancer à chaque
     * synchronisation coûtait des dizaines de requêtes pour des icônes inchangées. Une passe due
     * se retient ([Prefs.FAVICONS_AT] + [Prefs.FAVICONS_FEEDS]) ; une passe refusée par les
     * réglages (« Images hors-ligne » coupé, « Wi-Fi uniquement » hors Wi-Fi) ne se retient pas,
     * et reste donc due. Annonce son étape (voir `syncPipeline`).
     */
    private suspend fun syncFaviconsIfNeeded(): Int {
        val subs = dao.subscriptions()
        if (subs.isEmpty()) return 0
        val data = prefs.data.first()
        val lastAt = data[Prefs.FAVICONS_AT] ?: 0L
        val previousIds = parseFaviconFeedIds(data[Prefs.FAVICONS_FEEDS])
        val currentIds = subs.map { it.id }.toSet()
        if (!faviconsDue(lastAt, System.currentTimeMillis(), previousIds, currentIds)) return 0
        syncStep.value = "Récupération des favicons…"
        val n = syncFavicons()
        // Une passe refusée (-1) n'a rien fait : la retenir la ferait sauter un mois entier.
        if (n >= 0) {
            prefs.set(Prefs.FAVICONS_AT, System.currentTimeMillis())
            prefs.set(Prefs.FAVICONS_FEEDS, encodeFaviconFeedIds(subs.map { it.id }))
        }
        return n
    }

    /**
     * Pré-télécharge les favicons de tous les abonnements (mise en cache disque Coil, sans
     * afficher). Renvoie le nombre récupéré, ou -1 si les réglages l'interdisent (images
     * hors-ligne coupées, ou Wi-Fi uniquement hors Wi-Fi).
     *
     * Quasi gratuit en synchro courante : les favicons déjà en cache disque ne repartent pas
     * sur le réseau, seuls les nouveaux abonnements téléchargent vraiment.
     */
    suspend fun syncFavicons(): Int = withContext(Dispatchers.IO) {
        if (!imagesAllowed()) return@withContext -1
        val loader = coil.Coil.imageLoader(ctx)
        // Même résolution qu'à l'affichage (voir feedFaviconUrl) : le réglage de source vaut
        // pour les deux, sinon le préchargement remplirait le cache d'URL jamais affichées.
        val direct = prefs.data.first()[Prefs.FAVICON_SOURCE] != FAVICON_SOURCE_AGGREGATOR
        val subs = dao.subscriptions()
        // Source directe : l'icône déclarée par chaque site (lue dans son HTML, en cache —
        // `/favicon.ico` seul ne suffit pas, beaucoup de sites n'en exposent pas et l'icône
        // du compte peut être périmée). Déjà résolus = réutilisés, sans nouveau téléchargement.
        // Écrit depuis plusieurs coroutines à la fois : une `HashMap` perdait des entrées.
        val resolved: MutableMap<String, String> =
            if (direct) java.util.concurrent.ConcurrentHashMap(
                parseResolved(prefs.data.first()[Prefs.FAVICON_RESOLVED])
            )
            else java.util.concurrent.ConcurrentHashMap()
        // En parallèle (borné) : des icônes de quelques Ko sur des hôtes variés — 1 par 1,
        // chaque favicon lent retardait tous les suivants.
        val permits = Semaphore(6)
        val done = AtomicInteger(0)
        coroutineScope {
            subs.map { sub ->
                async {
                    permits.withPermit {
                        val siteIcon = if (direct) {
                            resolved[sub.id] ?: resolveSiteIcon(sub)?.also { resolved[sub.id] = it }
                        } else null
                        val url = faviconUrlFor(sub.iconUrl, sub.siteUrl, sub.url, sub.id, direct, siteIcon) ?: return@async
                        // Préchargement Coil : télécharge et met en cache disque sans afficher.
                        val ok = runCatching {
                            loader.execute(coil.request.ImageRequest.Builder(ctx).data(url).build())
                        }.onFailure {
                            // Ni titre ni adresse : l'un comme l'autre peut porter un jeton.
                            android.util.Log.w("PressIA", "favicon non récupéré : ${it.message}")
                        }.getOrNull() is coil.request.SuccessResult
                        if (ok) done.incrementAndGet()
                    }
                }
            }.awaitAll()
        }
        if (direct) prefs.set(Prefs.FAVICON_RESOLVED, encodeResolved(resolved))
        val n = done.get()
        android.util.Log.i("PressIA", "favicons : $n/${subs.size}")
        n
    }

    private val iconHttp: okhttp3.OkHttpClient by lazy {
        okhttp3.OkHttpClient.Builder()
            .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .callTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    /**
     * Icône déclarée par le site de l'abonnement (`<link rel="icon">` de sa page d'accueil),
     * ou null. Ne lit que le début du HTML (les icônes vivent dans `<head>`) : rapide même
     * sur les pages lourdes. Échec silencieux (null) : l'appelant retombe sur l'icône du
     * compte puis `/favicon.ico`.
     */
    private suspend fun resolveSiteIcon(sub: SubscriptionEntity): String? = withContext(Dispatchers.IO) {
        val page = sitePageUrl(sub.siteUrl, sub.url, sub.id) ?: return@withContext null
        val html = runCatching {
            // `awaitResponse` et non `execute()` : l'appel bloquant ne réagit pas à
            // l'annulation, et le fil restait occupé jusqu'au `callTimeout` (15 s) après une
            // déconnexion en cours de passe.
            iconHttp.newCall(okhttp3.Request.Builder().url(page).header("User-Agent", "PressIA").get().build())
                .awaitResponse().use { res ->
                    if (!res.isSuccessful) return@withContext null
                    val stream = res.body?.byteStream() ?: return@withContext null
                    stream.use { s ->
                        val out = java.io.ByteArrayOutputStream(128 * 1024)
                        val buf = ByteArray(32 * 1024)
                        var total = 0
                        while (total < 128 * 1024) {
                            val n = s.read(buf, 0, minOf(buf.size, 128 * 1024 - total))
                            if (n < 0) break
                            out.write(buf, 0, n)
                            total += n
                        }
                        out.toByteArray().toString(Charsets.UTF_8)
                    }
                }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: return@withContext null
        runCatching { parseSiteIcon(html, page) }.getOrNull()
    }

    /**
     * Rafraîchit les favicons maintenant : les entrées de favicons sont retirées du cache disque
     * (et seulement elles — les images d'articles que [syncImages] y a préchargées restent en
     * place), puis toutes les icônes sont re-téléchargées. Ne touche ni aux articles ni aux
     * miniatures. Renvoie le nombre de favicons récupérés, ou -1 si les réglages l'interdisent
     * (images hors-ligne coupées, ou Wi-Fi uniquement hors Wi-Fi) : rien n'est alors effacé.
     * Étapes dans [syncStep], comme les pipelines (remis à null en fin, voir `syncPipeline`).
     */
    suspend fun refreshFavicons(): Int = withSyncLock {
        withContext(Dispatchers.IO) {
            try {
                if (!imagesAllowed()) return@withContext -1
                // Les URLs d'icônes **telles qu'elles étaient en cache** : la même résolution
                // que `syncFavicons`/l'affichage, avec les icônes résolues encore en préférences.
                val prefsHead = prefs.data.first()
                val direct = prefsHead[Prefs.FAVICON_SOURCE] != FAVICON_SOURCE_AGGREGATOR
                val resolved = parseResolved(prefsHead[Prefs.FAVICON_RESOLVED])
                purgeImages(
                    dao.subscriptions().mapNotNull { sub ->
                        faviconUrlFor(sub.iconUrl, sub.siteUrl, sub.url, sub.id, direct, resolved[sub.id])
                    }
                )
                // Les icônes résolues aussi : une refonte du site change son icône, l'ancienne
                // résolue serait périmée — tout est redécouvert (voir `syncFavicons`).
                prefs.set(Prefs.FAVICON_RESOLVED, "")
                syncStep.value = "Favicons en cours…"
                val n = syncFavicons()
                // La passe vient d'être refaite de zéro : elle compte comme celle du mois, et
                // couvre les abonnements présents maintenant.
                prefs.set(Prefs.FAVICONS_AT, System.currentTimeMillis())
                prefs.set(Prefs.FAVICONS_FEEDS, encodeFaviconFeedIds(dao.subscriptions().map { it.id }))
                n
            } finally {
                syncStep.value = null
            }
        }
    }

    // ----- Déduplication -----
    /**
     * Groupes de doublons **non lus**, sur **toute** la base : un groupe ne retient que ses
     * articles encore non lus, et compte au moins deux entrées (sinon ce n'est plus un doublon,
     * et « tout marquer lu sauf le + récent » vide bien l'écran).
     */
    suspend fun duplicateGroups(): List<List<ArticleEntity>> = withContext(Dispatchers.IO) {
        // Ligne réduite aux colonnes de l'écran : `content`/`summary` n'y servent à rien et
        // `SELECT *` les chargeait pour tous les doublons.
        groupDuplicates(dao.unreadDuplicates().map {
            ArticleEntity(
                id = it.id, feedId = it.feedId, title = it.title, feedTitle = it.feedTitle,
                published = it.published, unread = it.unread, titleHash = it.titleHash
            )
        })
    }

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
        vacuum()
    }

    suspend fun stats(from: Long, to: Long): ReadingStats = withContext(Dispatchers.IO) {
        // Une remise à zéro borne le bas de la période : rien de ce qui précède n'est compté,
        // pas même les articles marqués lus avant elle.
        val f = statsLowerBound(from, statsSince())
        val total = dao.readsBetween(f, to)
        val perDay = dao.readsPerLocalDay(f, to)
        val seconds = dao.secondsBetween(f, to)
        val quick = dao.readWithoutOpeningBetween(f, to)
        val titles = dao.subscriptions().associateBy({ it.id }, { it.title })
        val cats = dao.categories().associateBy({ it.id }, { it.label })
        val perCategory = dao.secondsByCategory(f, to)
            .map { (cats[it.categoryId] ?: it.categoryId.orEmpty()) to it.secs }
            .filter { it.first.isNotBlank() }
        // Les traces d'un flux supprimé sont conservées (les stats ne repartent pas de zéro avec
        // un compte) : sans titre en base, ses lectures se regroupent sous un même libellé.
        val perFeed = dao.secondsByFeed(f, to)
            .groupBy { titles[it.feedId] ?: DELETED_FEED_LABEL }
            .map { (label, rows) -> label to (rows.sumOf { it.secs } to rows.sumOf { it.c }) }
            .sortedByDescending { it.second.first }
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

    // ----- Compte -----
    /** Flux RSS saisis localement (provider « local » uniquement). */
    suspend fun localFeeds(): List<SubscriptionEntity> =
        dao.subscriptions().filter { isLocalProvider(it.provider) }.sortedBy { it.title.lowercase() }

    /**
     * Combien d'articles un flux contient-il ?
     *
     * Sert à distinguer « flux synchronisé » de « flux ajouté mais vide » : une URL fausse
     * (ou abîmée par un caractère parasite) ne renvoyait aucun article, et l'application
     * annonçait quand même une synchronisation réussie.
     */
    suspend fun countArticlesOfFeed(feedId: String): Int =
        withContext(Dispatchers.IO) { dao.articleCount(feedId) }

    /**
     * Répare les flux RSS locaux dont l'URL porte un caractère parasite (un NUL collé au
     * clavier, invisible à l'écran).
     *
     * L'identifiant d'un flux local **est** son URL : un NUL dedans rendait la ligne
     * inutilisable — la requête partait avec `%00` (404 côté serveur, aucun article), et la
     * suppression du flux visait une ligne tronquée au lieu de la bonne. La ligne est donc
     * remplacée par sa version propre.
     *
     * Les articles, eux, sont **conservés** : leur identifiant est « url:hash », et seuls le
     * préfixe et le `feedId` changent. Les effacer puis les retélécharger (comme avant) les
     * faisait repartir non lus, sans étoile ni `readAt`. Les traces de lecture, d'extraction
     * et la file suivent la même réécriture. Si une ligne **propre** du même flux existe déjà,
     * elle gagne (titre, dossier) et les articles de la ligne sale partent — cas rare de deux
     * versions saisies, où la fusion des états demanderait un arbitrage article par article.
     *
     * Les écritures vont ensemble : une coupure laissait sinon la ligne supprimée et les
     * articles rattachés à une URL qui n'existe plus.
     */
    private suspend fun repairLocalFeeds(subs: List<SubscriptionEntity>): List<SubscriptionEntity> {
        var result = subs
        for (s in subs) {
            if (!isLocalProvider(s.provider)) continue
            val clean = sanitizeFeedUrl(s.id)
            if (clean == s.id || clean.isEmpty()) continue
            // L'adresse ne part pas dans le journal (une URL de flux peut porter un jeton).
            android.util.Log.w("PressIA", "flux local : URL réparée")
            // Un titre déjà remplacé par le nom du flux est conservé ; l'URL seule disparaît.
            val title = s.title.takeIf { it.isNotBlank() && it != s.id } ?: clean
            val fixed = s.copy(id = clean, title = title, url = clean, siteUrl = clean)
            val keptClean = db.withTransaction {
                if (dao.subscription(clean) != null) {
                    // Une ligne propre du même flux existe déjà : on garde la sienne.
                    dao.deleteArticlesOfFeed(s.id)
                    dao.deleteSubscription(s.id)
                    true
                } else {
                    // La ligne sale a été supprimée par la synchronisation ; on repose ses
                    // articles sous le préfixe propre, avec leur état local intact.
                    val from = s.id.length + 1
                    dao.rewriteArticlesFeed(s.id, clean, from)
                    dao.rewriteReadingEventsFeed(s.id, clean, from)
                    dao.rewriteExtractEventsFeed(s.id, clean, from)
                    dao.rewriteQueueFeed(s.id, clean, from)
                    dao.deleteSubscription(s.id)
                    dao.upsertSubscriptions(listOf(fixed))
                    false
                }
            }
            result = result.filterNot { it.id == s.id } + if (keptClean) emptyList() else listOf(fixed)
        }
        return result
    }

    /**
     * Ajoute un flux RSS saisi à la main, éventuellement rangé dans un dossier. L'identifiant
     * est l'URL elle-même : PressIA n'attribue pas d'identifiant fictif, ce qui garde la
     * correspondance avec les URL affichées dans les écrans de compte.
     *
     * L'URL est nettoyée avant d'être enregistrée ([sanitizeFeedUrl]) : un caractère de
     * contrôle collé au clavier (NUL, invisible à l'écran) transformait la requête en
     * `…%00`, le serveur répondait 404, et le flux restait vide sans le moindre message.
     * Une URL d'un autre protocole que http(s) est refusée.
     */
    suspend fun addLocalFeed(url: String, folderId: String? = null): FeedAdd = withContext(Dispatchers.IO) {
        val link = sanitizeFeedUrl(url)
        if (link.isEmpty() || !isSupportedFeedUrl(link)) return@withContext FeedAdd.InvalidUrl
        // Même adresse écrite autrement (http/https, barre finale) = même flux — **quel que soit
        // le compte qui le suit déjà** : ajouté en local, il créerait une seconde ligne et
        // afficherait chaque article deux fois. Ne rien toucher, ni dossier ni articles reçus.
        val key = feedUrlKey(link)
        if (dao.subscriptions().any { feedUrlKey(it.id) == key }) {
            return@withContext FeedAdd.AlreadyExists
        }
        dao.upsertSubscriptions(
            listOf(SubscriptionEntity(id = link, title = link, url = link, siteUrl = link, provider = LOCAL_PROVIDER))
        )
        // Par le chemin commun : un dossier affiché peut être fusionné (`merged:…`), et son
        // identifiant n'existe pas dans `categories` — l'écrire tel quel faisait planter
        // l'application sur la clé étrangère.
        if (folderId != null) moveFeedsToFolder(listOf(link), folderId)
        FeedAdd.Added(link)
    }

    /**
     * Ajoute un flux, chez soi ([accountId] nul ou « local ») ou chez un compte d'agrégateur,
     * éventuellement rangé dans [folderId].
     *
     * Chez un compte, l'abonnement part **avant** l'écriture locale : si le service refuse, rien
     * ne bouge et l'appelant le dit — même règle que le déplacement d'un flux, sinon la
     * synchronisation suivante effacerait une ligne que le compte ne connaît pas.
     */
    suspend fun addFeed(url: String, folderId: String? = null, accountId: String? = null): FeedAdd =
        withContext(Dispatchers.IO) {
            if (isLocalProvider(accountId)) return@withContext addLocalFeed(url, folderId)
            val link = sanitizeFeedUrl(url)
            if (link.isEmpty() || !isSupportedFeedUrl(link)) return@withContext FeedAdd.InvalidUrl
            // Déjà abonné ailleurs (autre compte, flux local) : même règle que l'import OPML.
            if (dao.subscriptions().any { feedUrlKey(it.id) == feedUrlKey(link) }) {
                return@withContext FeedAdd.AlreadyExists
            }
            val account = cloudAccounts().firstOrNull { it.id == accountId }
                ?: return@withContext FeedAdd.Refused
            val id = try {
                providerFor(account.provider).addSubscription(account.token, link)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("PressIA", "ajout refusé par ${account.provider} : ${e.message}")
                return@withContext FeedAdd.Refused
            }
            dao.upsertSubscriptions(
                listOf(SubscriptionEntity(id = id, title = link, url = link, siteUrl = link, provider = account.id))
            )
            // Le dossier par le chemin commun : un dossier d'un autre compte (ou local) n'existe
            // pas chez ce compte et y est alors créé (voir moveFeedsToFolder).
            if (folderId != null) moveFeedsToFolder(listOf(id), folderId)
            FeedAdd.Added(id)
        }

    /**
     * Importe un fichier OPML : chaque flux devient un abonnement RSS **local**, rangé dans son
     * dossier (créé s'il n'existe pas). Un flux déjà abonné — chez un compte aussi bien que dans
     * les flux locaux, l'identifiant d'un abonnement de compte portant son URL (`feed/…`) — est
     * laissé tel quel : ni déplacé, ni resynchronisé, comme à la saisie à la main. Sans cela,
     * importer l'export d'un service déjà connecté créait un flux local en double de chacun de
     * ses abonnements. Les articles n'arrivent pas ici : la synchro qui suit les récupère.
     */
    suspend fun importOpml(xml: String): OpmlImport = withContext(Dispatchers.IO) {
        val feeds = parseOpml(xml)
        require(feeds.isNotEmpty()) { "aucun flux dans ce fichier" }
        val known = dao.subscriptions().filter { it.id.contains("://") }
            .map { feedUrlKey(it.id) }.toMutableSet()
        val folders = mutableMapOf<String, String?>()
        var created = 0
        var added = 0
        var existing = 0
        var invalid = 0
        for (f in feeds) {
            val link = sanitizeFeedUrl(f.url)
            if (link.isEmpty() || !isSupportedFeedUrl(link)) {
                invalid++
                continue
            }
            if (!known.add(feedUrlKey(link))) {
                existing++
                continue
            }
            dao.upsertSubscriptions(
                listOf(
                    SubscriptionEntity(
                        id = link, title = f.title ?: link, url = link, siteUrl = link,
                        provider = LOCAL_PROVIDER
                    )
                )
            )
            val folder = f.folder?.takeIf { it.isNotBlank() }
            if (folder != null) {
                val id = folders.getOrPut(folder.lowercase()) {
                    // Un dossier homonyme peut déjà exister (import précédent, dossier saisi à
                    // la main) : seul un dossier réellement **créé** se compte.
                    val existed = dao.categories().any {
                        isLocalProvider(it.provider) && it.label.trim().equals(folder.trim(), ignoreCase = true)
                    }
                    localMirror(folder).also { if (it != null && !existed) created++ }
                }
                if (id != null) moveFeedsToFolder(listOf(link), id)
            }
            added++
        }
        OpmlImport(added = added, existing = existing, invalid = invalid, folders = created)
    }

    /**
     * Flux RSS locaux au format OPML, dossiers compris. Les abonnements d'un compte n'y sont
     * pas : ils appartiennent au service, qui sait déjà les exporter, et les réimporter ici
     * créerait des flux locaux en double.
     */
    suspend fun exportOpml(): String = withContext(Dispatchers.IO) {
        val cats = dao.categories().filter { isLocalProvider(it.provider) }.associateBy { it.id }
        val subs = dao.subscriptions().filter { isLocalProvider(it.provider) }
        buildOpml(subs.map { OpmlFeed(it.id, it.title, it.categoryId?.let(cats::get)?.label) })
    }

    /**
     * Abonnement distant d'un flux chez un compte : l'identifiant **exact** à retirer chez ce
     * service (le `feed/<url>` local peut différer par le schéma ou les barres finales) et le
     * compte qui le porte.
     */
    data class FeedFollower(val accountId: String, val remoteId: String)

    /**
     * Comptes qui suivent déjà ce flux chez leur service, **tous agrégateurs confondus**.
     *
     * L'identifiant d'un abonnement est `feed/<url>` chez Feedly comme chez Inoreader : deux
     * services suivant le même blog ne donnent qu'une ligne locale, et se fier au seul
     * propriétaire laissait le flux abonné chez l'autre — il revenait à la synchro suivante.
     *
     * Une vérification impossible (réseau, session, quota) ne garde que le compte **propriétaire
     * de la ligne locale** : le retrait échouera et le dira, ce qui vaut mieux que d'oublier un
     * abonnement qu'on croyait retiré. Un autre compte est alors omis, jamais supposé abonné :
     * l'inventer faisait apparaître un « suivi par plusieurs comptes » fantôme, et un flux retiré
     * du seul compte coché restait attribué à ce fantôme au lieu d'être supprimé.
     */
    suspend fun feedFollowers(feedId: String): List<FeedFollower> = withContext(Dispatchers.IO) {
        val key = feedUrlKey(feedId)
        val accounts = cloudAccounts()
        val owner = dao.subscription(feedId)?.provider?.takeIf { id -> accounts.any { it.id == id } }
        val confirmed = mutableListOf<FeedFollower>()
        val failed = mutableSetOf<String>()
        accounts.forEach { acc ->
            val found = runCatching {
                providerFor(acc.provider).subscriptions(acc.token)
                    .filter { feedUrlKey(it.id) == key }
                    .map { FeedFollower(acc.id, it.id) }
            }.onFailure {
                if (it is CancellationException) throw it
            }.getOrNull()
            if (found == null) failed += acc.id else confirmed += found
        }
        followersOf(confirmed, failed, owner, feedId)
    }

    /**
     * Désabonne un flux : chez les comptes [from] d'abord (sinon la synchronisation suivante le
     * ramènerait), puis sur l'appareil — mais seulement si plus aucun compte ne le suit.
     *
     * [survivorId] : un autre compte suit encore ce flux. La ligne locale lui est réaffectée et
     * garde ses articles, ses étoiles et ses lus ; le flux reste affiché avec ce compte. Sans
     * survivant, la ligne, ses articles et ses images partent. Rend false quand un compte refuse
     * le retrait — rien n'est alors supprimé localement.
     *
     * [onStep] reçoit les étapes (retrait chez le compte, purge locale) : le bandeau les affiche,
     * un désabonnement chez un agrégateur prenant le temps d'un aller-retour réseau.
     */
    suspend fun deleteFeed(
        feedId: String,
        from: List<FeedFollower> = emptyList(),
        survivorId: String? = null,
        onStep: ((String) -> Unit)? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val sub = dao.subscription(feedId) ?: return@withContext false
        val accounts = cloudAccounts()
        val targets = from.filter { f -> accounts.any { it.id == f.accountId } }
        if (targets.isNotEmpty()) {
            val where = targets.joinToString(", ") { feedAccountLabel(it.accountId, accounts) }
            onStep?.invoke("Retrait du flux chez $where…")
            targets.forEach { f ->
                val account = accounts.first { it.id == f.accountId }
                try {
                    providerFor(account.provider).removeSubscription(account.token, f.remoteId)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    android.util.Log.w("PressIA", "désabonnement refusé par ${account.provider} : ${e.message}")
                    return@withContext false
                }
            }
        }
        if (survivorId != null && accounts.any { it.id == survivorId }) {
            // Un autre compte le suit encore : garder la ligne (et son contenu) en la lui
            // confiant. Sa propre passe rétablira le dossier si besoin.
            dao.upsertSubscriptions(listOf(sub.copy(provider = survivorId)))
            return@withContext true
        }
        purgeFeed(feedId, onStep)
        true
    }

    /**
     * Désabonne un flux, ses articles et ses HTML extraits, puis les miniatures devenues
     * orphelines (même motif que le désabonnement en synchro : sinon les images du flux supprimé
     * resteraient sur disque, sans article pour les réclamer), et ses images pleine taille du
     * cache Coil. Ses traces de lecture ne partent pas (elles nourrissent les statistiques, qui
     * survivent à un désabonnement comme à une suppression de compte).
     */
    private suspend fun purgeFeed(feedId: String, onStep: ((String) -> Unit)? = null) {
        onStep?.invoke("Suppression des articles et des images de l'appareil…")
        // URLs d'images relevées avant la suppression des lignes : miniature déclarée et images
        // du corps (HTML complet ou extrait). Les images des autres flux partageant une URL
        // restent en cache — le filtre est appliqué plus bas, une fois les articles partis.
        val images = imagesOf(dao.articleHtmlSizesOfFeed(feedId))
        // Les articles d'abord, l'abonnement ensuite (même ordre que deleteAccount), et le tout
        // dans une transaction : une coupure entre les deux laissait des articles sans flux.
        db.withTransaction {
            dao.deleteArticlesOfFeed(feedId)
            dao.deleteSubscription(feedId)
        }
        // Actions de lecture encore en file pour ce flux : elles n'ont plus d'article à viser.
        dao.deleteQueueOfFeeds(listOf(feedId))
        // Seules les images sans plus aucun article pour les réclamer sont retirées.
        val keptThumbs = gcThumbs()
        purgeImages(images.filterNot { it in keptThumbs })
        // Le fichier de base garde sinon les pages libérées par les articles partis.
        vacuum()
        // Sans flux ni favori, la copie automatique ne doit plus rien contenir : sinon la
        // restauration automatique ressusciterait le flux supprimé au prochain lancement.
        writeAutoBackup()
    }

    /**
     * Images d'articles (miniature déclarée et corps), relevées **avant** leur suppression :
     * les lignes parties, plus rien ne dit quelles entrées retirer du cache. Le HTML se lit par
     * paquets dont la somme tient sous la fenêtre de curseur Android.
     */
    private suspend fun imagesOf(sizes: List<ArticleHtmlSize>): List<String> =
        chunkByHtmlSize(sizes.map { it.id to it.size })
            .flatMap { dao.mediaOfIds(it) }
            .flatMap { m -> articleImageUrls(m.imageUrl, m.content, m.summary, m.url) }
            .distinct()

    /**
     * Tailles de HTML d'une liste d'identifiants, par paquets : `IN (…)` refuse plus de 999
     * variables sur les anciens Android, et une liste d'orphelins n'a pas de plafond.
     */
    private suspend fun htmlSizesOf(ids: List<String>): List<ArticleHtmlSize> =
        ids.chunked(500).flatMap { dao.articleHtmlSizesOfIds(it) }

    /**
     * Retire du cache disque Coil les URLs données : images d'un flux supprimé (bannière en
     * pleine taille, images du corps) ou entrées de favicons d'une actualisation. `gcThumbs` ne
     * couvre que les fichiers de miniatures de [ThumbStore] ; tout ce que Coil range sous une URL
     * y échappe — sans cette passe ces entrées resteraient sur l'appareil, invisibles mais bien
     * présentes.
     *
     * shortcut: une image du corps encore affichée par un autre article est purgée aussi (elle
     * sera retéléchargée) ; un index des URLs du corps serait à ajouter si cela pesait.
     */
    private suspend fun purgeImages(urls: List<String>) {
        if (urls.isEmpty()) return
        val cache = coil.Coil.imageLoader(appCtx).diskCache ?: return
        val n = urls.count { url -> runCatching { cache.remove(url) }.getOrDefault(false) }
        android.util.Log.i("PressIA", "cache Coil : $n/${urls.size} entrées retirées")
    }

    /**
     * Vérifie un cookie de session Feedly (page de connexion Feedly ouverte dans l'application).
     * Renvoie le nom de compte si le jeton est valide, null sinon.
     */
    suspend fun verifyFeedlySession(token: String): String? = withContext(Dispatchers.IO) {
        runCatching { feedly.profile(token)?.takeIf { it.isNotBlank() } }.getOrNull()
    }

    /**
     * Session web Inoreader (cookie de session capturé dans une WebView) acceptée ?
     *
     * [tokens] : valeurs candidates tirées du cookie, dans l'ordre de préférence. La
     * validation se fait par un **vrai appel API** (`user-info`) : c'est elle qui dit
     * si la session est exploitable, pas l'allure du jeton. Renvoie la session
     * validée (jeton + libellé du profil) ou null.
     */
    suspend fun verifyInoreaderWebSession(tokens: List<String>): WebSession? =
        withContext(Dispatchers.IO) { inoreader.verifyWebSession(tokens) }

    /**
     * Identifiants d'application Inoreader (`AppId` / `AppKey`), exigés par l'API sur
     * chaque appel.
     *
     * Ils sont lus des préférences (l'utilisateur peut les redéfinir dans les Réglages)
     * et/publiés dans [InoreaderAppAuth], lu par l'intercepteur du client Retrofit.
     * Sans identifiant enregistré, l'API répond 403 : on le signale plutôt que de
     * laisser une synchro échouer sans explication.
     */
    suspend fun refreshInoreaderAppAuth(): Boolean = withContext(Dispatchers.IO) {
        val d = prefs.data.first()
        val id = d[Prefs.INOREADER_APP_ID]?.takeIf { it.isNotBlank() } ?: BuildConfig.INOREADER_APP_ID
        val key = d[Prefs.INOREADER_APP_KEY]?.takeIf { it.isNotBlank() } ?: BuildConfig.INOREADER_APP_KEY
        InoreaderAppAuth.appId = id.trim()
        InoreaderAppAuth.appKey = key.trim()
        InoreaderAppAuth.appId.isNotEmpty() && InoreaderAppAuth.appKey.isNotEmpty()
    }
}

/**
 * URLs absolues des images d'un HTML d'article (corps, extrait), résolues contre [baseUrl].
 * Même repérage que l'affichage (`articleBlocks`) : sert à purger le cache d'images d'un flux
 * supprimé, où les images du corps comptent autant que la vignette déclarée par le flux.
 */
fun htmlImageUrls(html: String?, baseUrl: String): List<String> {
    if (html.isNullOrBlank()) return emptyList()
    return try {
        org.jsoup.Jsoup.parse(html, baseUrl).select("img[src]").mapNotNull { el ->
            val raw = el.absUrl("src").ifBlank { el.attr("src") }.trim()
            val abs = if (raw.startsWith("//")) "https:$raw" else raw
            abs.takeIf { it.startsWith("http") }
        }.distinct()
    } catch (_: Exception) {
        emptyList()
    }
}

/**
 * Toutes les images d'un article, dans l'ordre d'affichage : la miniature déclarée par le flux
 * (`imageUrl`, bandeau de liste et image de tête) puis les images du corps — extrait RSS et HTML
 * complet extrait. Même repérage que l'affichage ([articleBlocks]) et que le nettoyage d'un flux
 * supprimé. Les URLs non `http` (data:, relatives) sont écartées : elles ne se mettent pas en
 * cache sous une clé d'URL.
 */
fun articleImageUrls(
    imageUrl: String?,
    content: String?,
    summary: String?,
    baseUrl: String
): List<String> = buildList {
    imageUrl?.trim()?.takeIf { it.startsWith("http") }?.let(::add)
    addAll(htmlImageUrls(content, baseUrl))
    addAll(htmlImageUrls(summary, baseUrl))
}.distinct()

/**
 * File de téléchargement des images, dans l'ordre de priorité : article par article (la requête
 * les rend du plus récent au plus ancien), sa miniature déclarée puis les images de son corps ;
 * les miniatures perdues ferment la marche. `true` = miniature (fichier `ThumbStore`), `false` =
 * image du corps (cache disque de Coil). Une URL partagée n'est demandée qu'une fois. Pure, testée.
 */
fun pendingImageWork(
    perArticle: List<Pair<String, List<String>>>,
    lostThumbs: List<String>,
    thumbs: Set<String>
): List<Pair<String, Boolean>> =
    (perArticle.flatMap { it.second } + lostThumbs).distinct().map { it to (it in thumbs) }

/**
 * Reporte sur un article resynchronisé les drapeaux que seul l'appareil connaît : étoile
 * PressIA, « Read later » du compte (que l'article peut apporter sans jamais le perdre) et
 * suivi des miniatures — sans quoi chaque insertion (REPLACE) les effacerait, et tout serait
 * retéléchargé. [keepRead] ajoute l'état lu/non-lu, qui n'a de sens localement que pour un flux
 * RSS sans compte : le fichier du flux ne le porte pas, l'écraser repassait tous ses articles
 * en non lus à chaque synchronisation. [keepReadBeforeMs] le préserve aussi, mais seulement pour
 * les articles publiés avant cette date : chez Feedly, un non-lu de plus de 31 jours est marqué
 * lu par le service lui-même, donc l'état distant n'y reflète plus une lecture de l'utilisateur.
 */
fun mergeIncomingArticle(
    incoming: ArticleEntity,
    prev: ArticleFlags?,
    keepRead: Boolean,
    keepReadBeforeMs: Long? = null,
    pendingReads: Set<String> = emptySet()
): ArticleEntity {
    if (prev == null) return incoming
    // Lecture encore dans la file montante : la descente ne doit pas la défaire (le serveur ne
    // l'a pas encore reçue). Sinon un envoi raté (quota, réseau) rouvrait les articles lus.
    val keepLocalRead = keepRead || beyondAutoRead(incoming.published, keepReadBeforeMs) ||
        incoming.id in pendingReads
    return incoming.copy(
        starred = prev.starred,
        laterSaved = prev.laterSaved || incoming.laterSaved,
        // Provenance du tableau : sans elle, l'article sortait du filtre « À lire plus tard »
        // de son compte à la première resynchronisation du flux (voir `laterProvider`).
        laterProvider = incoming.laterProvider.ifBlank { prev.laterProvider },
        imageCached = prev.imageCached,
        // La miniature ne se perd pas au retour du serveur : Feedly ne renvoie son champ
        // « visual » que sur les entrées récentes, et une entrée rejouée sans image effaçait
        // celle déjà affichée — la vignette disparaissait de la liste à chaque synchronisation.
        imageUrl = incoming.imageUrl ?: prev.imageUrl,
        // Même raison pour la source : l'article garde le titre de son flux même si celui-ci a
        // été supprimé depuis (les favoris d'un flux désabonné gardent leur provenance).
        feedTitle = incoming.feedTitle.ifBlank { prev.feedTitle },
        // L'article complet extrait par Readability survit à la resynchronisation : sans cela
        // chaque passe rendait le petit extrait du flux et l'extraction (le HTML, sa taille en
        // base) était à refaire à la prochaine ouverture.
        fullFetched = prev.fullFetched,
        content = if (prev.fullFetched) prev.content ?: incoming.content else incoming.content,
        // La surbrillance est recalculée après la passe (voir `applyRules`) : la perdre ici
        // ferait clignoter les listes pendant la synchronisation.
        highlighted = prev.highlighted,
        // readAt date le passage en lu **local** (statistiques « passés en lu sans ouvrir ») :
        // le service ne le transporte pas, donc le réécrire avec l'entrée distante l'effaçait à
        // chaque synchro et le compteur retombait à zéro. Il ne part que si l'article est
        // rouvert ailleurs.
        unread = if (keepLocalRead) prev.unread else incoming.unread,
        readAt = when {
            keepLocalRead -> prev.readAt
            incoming.unread -> null
            else -> incoming.readAt ?: prev.readAt
        }
    )
}

/**
 * Note du message de fin de synchro quand des images manquent : `null` si tout est passé.
 *
 * Une image en timeout (ou en 404) ne fait **pas** échouer la synchronisation : l'heure de
 * synchro avance quand les articles et le reste sont passés, et la note ne donne que le
 * **nombre** d'images concernées — le détail (flux, article, adresse) est proposé à part par le
 * bandeau (« Voir le détail »). Pure, testée.
 */
fun imageFailureNote(count: Int, interrupted: Boolean): String? = when {
    interrupted -> ". Images non récupérées (téléchargement interrompu)"
    count > 0 -> ". Images non récupérées : $count image${if (count > 1) "s" else ""}"
    else -> null
}

/** Image qu'une passe de synchronisation n'a pas pu récupérer : d'où elle vient, son adresse
 * exacte et la cause courte de l'échec — de quoi remplir le détail du bandeau de fin de synchro. */
data class FailedImage(val feed: String, val title: String, val url: String, val cause: String)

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

fun buildDatabase(ctx: Context): PressDatabase =
    Room.databaseBuilder(ctx, PressDatabase::class.java, "pressia.db")
        .addMigrations(
            PressDatabase.MIGRATION_1_2, PressDatabase.MIGRATION_2_3,
            PressDatabase.MIGRATION_3_4, PressDatabase.MIGRATION_4_5, PressDatabase.MIGRATION_5_6,
            PressDatabase.MIGRATION_6_7, PressDatabase.MIGRATION_7_8, PressDatabase.MIGRATION_8_9,
            PressDatabase.MIGRATION_9_10, PressDatabase.MIGRATION_10_11,
            PressDatabase.MIGRATION_11_12
        )
        // Table virtuelle FTS4 + triggers : Room ne les connaît pas (voir `createArticleFts`).
        .addCallback(com.pressia.data.local.ARTICLE_FTS_CALLBACK)
        .build()
