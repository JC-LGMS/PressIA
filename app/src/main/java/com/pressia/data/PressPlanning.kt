// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import com.pressia.data.local.ArticleEntity
import com.pressia.data.local.QueuedAction
import com.pressia.data.local.SubscriptionEntity
import com.pressia.data.local.SyncActionEntity
import com.pressia.data.remote.laterActionTarget
import com.pressia.data.remote.providerUsesSaved
import com.pressia.data.remote.publishedMs

/**
 * Convertit le jeu de favoris choisi dans l'UI en valeur attendue par les requêtes de favoris.
 *
 * L'UI et la préférence historique parlent de « app » ; la base ne connaît que « starred ».
 * Sans cette conversion, « Favoris PressIA » retombait sur « aucun filtre » et l'écran
 * Favoris affichait tous les articles au lieu des seuls étoilés.
 */
fun favScopeArg(set: String): String = when (set) {
    "later", "later_ino", "later_fr", "later_mf", "later_nb" -> set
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
    val locale = com.pressia.AppLanguage.locale()
    if (b < 1024) return com.pressia.AppLanguage.stringOr(com.pressia.R.string.size_bytes, "$b o", b)
    val kb = b / 1024.0
    if (kb < 1024) {
        val v = String.format(locale, "%.1f", kb)
        return com.pressia.AppLanguage.stringOr(com.pressia.R.string.size_kb, "$v Ko", v)
    }
    val v = String.format(locale, "%.1f", kb / 1024.0)
    return com.pressia.AppLanguage.stringOr(com.pressia.R.string.size_mb, "$v Mo", v)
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
        // `createdAt` seul ne suffit pas : deux actions dans la même milliseconde sont
        // départagées par `rowId` (même ordre que la requête de la file).
        val undo = unreads[read.articleId]?.firstOrNull {
            it.createdAt > read.createdAt || (it.createdAt == read.createdAt && it.rowId > read.rowId)
        }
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
    budget: Int = 250_000,
    maxItems: Int = 500
): List<List<String>> {
    val out = ArrayList<List<String>>()
    var cur = ArrayList<String>()
    var used = 0
    for ((id, size) in items) {
        val s = size.coerceAtLeast(0)
        // Le plafond de variables SQLite (~999 sur les anciens Android) s'applique aussi :
        // des articles vides (taille 0) ne doivent pas former un paquet de plusieurs milliers d'ID.
        if (cur.isNotEmpty() && (cur.size >= maxItems || used + s > budget)) {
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

/** Identifiants des comptes qui suivent un flux (lignes de [SubscriptionEntity.followers] + propriétaire). */
fun parseFeedFollowers(raw: String?): List<String> =
    raw.orEmpty().split('\n').map { it.trim() }.filter { it.isNotBlank() }.distinct()

fun mergeFeedFollowers(existing: String?, vararg ids: String?): String =
    (parseFeedFollowers(existing) + ids.mapNotNull { it?.trim() }.filter { it.isNotBlank() })
        .distinct().joinToString("\n")

fun removeFeedFollower(raw: String?, accountId: String): String =
    parseFeedFollowers(raw).filterNot { it == accountId }.joinToString("\n")

/** Comptes qui suivent [sub] : au moins son propriétaire, plus les jumeaux notés dans `followers`. */
fun feedFollowerAccounts(sub: SubscriptionEntity?, accounts: List<CloudAccount>): List<CloudAccount> {
    if (sub == null || isLocalProvider(sub.provider)) return emptyList()
    val ids = parseFeedFollowers(sub.followers).toSet() + sub.provider
    return accounts.filter { it.id in ids }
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
fun markAllReadRows(
    feedIds: List<String>,
    accountIds: List<String>,
    followersByFeed: Map<String, List<String>> = emptyMap()
): List<SyncActionEntity> {
    if (feedIds.isNotEmpty()) {
        val rows = ArrayList<SyncActionEntity>()
        feedIds.forEach { fid ->
            val followers = followersByFeed[fid].orEmpty().distinct()
            if (followers.isEmpty()) rows += SyncActionEntity(articleId = "", feedId = fid, kind = "markAllRead")
            else followers.forEach { accId ->
                rows += SyncActionEntity(articleId = "", feedId = fid, kind = "markAllRead", accountId = accId)
            }
        }
        return rows
    }
    if (accountIds.isEmpty())
        return listOf(SyncActionEntity(articleId = "", kind = "markAllRead"))
    return accountIds.map { SyncActionEntity(articleId = "", feedId = it, kind = "markAllRead") }
}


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
 * Compte sur lequel une étoile posée sur CET article doit agir : le compte qui a écrit la
 * ligne (sourceAccount) quand son service suit « Read later » et que la marque n'appartient pas
 * déjà à un autre service, sinon la règle historique [laterActionTarget]. Corrige les flux
 * partagés où l'article vient d'un autre compte que le propriétaire de la ligne.
 */
fun laterActionTargetForArticle(
    sourceAccountId: String?,
    feedOwnerId: String?,
    laterSaved: Boolean,
    laterProvider: String,
    accounts: List<CloudAccount>
): CloudAccount? {
    val src = sourceAccountId?.trim().orEmpty().takeIf { it.isNotBlank() }
        ?.let { id -> accounts.firstOrNull { it.id == id } }
    if (src != null && providerUsesSaved(src.id) &&
        (!laterSaved || laterProvider.isBlank() || providerBase(src.id) == laterProvider)
    ) return src
    return laterActionTarget(feedOwnerId, laterSaved, laterProvider, accounts)
}

/**
 * Destination d'une étoile posée sur un article : le **service** qui porte le marquage et la
 * **route** d'envoi (le flux quand il appartient à ce compte, sinon l'identifiant du compte —
 * seul moyen pour `accountFor` de savoir à qui l'action s'adresse).
 */
data class StarTarget(val route: String, val service: String)

/**
 * Comptes à qui un **retrait** d'étoile doit partir sur un flux partagé : le compte principal,
 * plus les comptes du même service qui suivent le flux (ou, si le flux n'est plus suivi, tous
 * ceux du service). Une marque « Read later » posée ou importée sur l'un ou l'autre des comptes
 * du service doit être retirée partout, sinon la replongée du tableau la remet. Pure, testée.
 */
fun starActionTargets(
    primary: CloudAccount,
    feedOwnerId: String?,
    feedFollowers: String?,
    accounts: List<CloudAccount>
): List<CloudAccount> {
    if (!providerUsesSaved(primary.id)) return emptyList()
    val base = providerBase(primary.id)
    val same = accounts.filter { providerUsesSaved(it.id) && providerBase(it.id) == base }
    val followed = same.filter {
        sameAccount(it.id, feedOwnerId) || parseFeedFollowers(feedFollowers).contains(it.id)
    }
    val pool = followed.ifEmpty { same }
    val wanted = (listOf(primary) + pool).map { it.id }.toSet()
    return (accounts + primary).filter { it.id in wanted }.distinctBy { it.id }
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
