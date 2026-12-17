// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data.remote

import com.pressia.data.CloudAccount
import com.pressia.data.local.ArticleEntity
import com.pressia.data.local.CategoryEntity
import com.pressia.data.local.ReconcileState
import com.pressia.data.local.SubscriptionEntity
import com.pressia.data.providerBase
import com.pressia.data.sameAccount

/** Contrat commun — permet Feedly, Inoreader (API compatibles) et RSS local. */
interface FeedProvider {
    val id: String // "feedly" | "inoreader" | "local"
    suspend fun categories(token: String?): List<CategoryEntity>
    suspend fun subscriptions(token: String?): List<SubscriptionEntity>
    /** Récupère les derniers articles d'un flux / catégorie / global.
     * [newerThanMs] (timestamp ms, Feedly `newerThan`) restreint côté serveur aux articles
     * plus récents : null = sans filtre (comportement d'avant). Seul Feedly l'honore pour
     * l'instant (Inoreader : sémantique `nt` non vérifiée en live, ignoré). */
    suspend fun stream(token: String?, feedId: String?, categoryId: String?, max: Int, continuation: String? = null, newerThanMs: Long? = null): StreamPage
    suspend fun markRead(token: String?, articleIds: List<String>)
    suspend fun markUnread(token: String?, articleIds: List<String>)
    /**
     * Marque lus tous les non-lus du périmètre, côté compte. L'implémentation doit **réellement**
     * atteindre le serveur : un appel accepté sans effet (HTTP 200 compris) est invisible pour
     * l'application, et la réconciliation suivante rouvre alors les articles marqués — le serveur
     * fait foi (cas Feedly, dont le marqueur de masse `type":"feeds"` est ignoré : voir
     * `FeedlyProvider.markAllRead`).
     */
    suspend fun markAllRead(token: String?, feedIds: List<String>)
    /**
     * « Tout marquer lu » sans périmètre de flux (vue « Tous les articles »). Défaut : non
     * supporté — l'appelant retombe alors sur un marquage article par article.
     */
    suspend fun markAllReadGlobal(token: String?) {}
    /**
     * Le fournisseur sait marquer en bloc ([markAllRead] / [markAllReadGlobal]) : sinon le
     * marquage part **article par article** (une action « read » par non-lu). Un compte qui
     * ignore les marqueurs de masse laisserait autrement la synchro suivante rouvrir les
     * articles marqués (le serveur ne les connaît pas).
     */
    val bulkMarkAllRead: Boolean get() = false
    /**
     * Range des articles dans le « à lire plus tard » du compte. Défaut : non supporté (état
     * local seul) — Feedly et Inoreader le mappent sur leur tableau (voir [providerUsesSaved]).
     */
    suspend fun markSaved(token: String?, articleIds: List<String>) {}
    /** Retire des articles du « à lire plus tard » du compte (défaut : non supporté). */
    suspend fun markUnsaved(token: String?, articleIds: List<String>) {}
    /** Infos du compte connecté (nom / e-mail) — null si l'API ne l'expose pas. */
    suspend fun profile(token: String?): String? = null
    /**
     * Identifiant distant stable du compte (profil), "" si inconnu ou non supporté : clé
     * anti-doublon à la connexion (voir `AccountStore.refreshToken`) — le jeton change à
     * chaque connexion, lui ne change jamais.
     */
    suspend fun userId(token: String?): String = ""
    /**
     * IDs des articles non-lus côté compte, pour réconcilier le lu/non-lu distant à la
     * synchronisation (lus ailleurs → passés en lus ; non lus ailleurs → rouverts). Chaque
     * service borne ce qu'il peut : Feedly à sa fenêtre d'auto-lecture (31 jours), Inoreader
     * sans borne (IDs seuls). Null = non supporté (flux locaux).
     * `complete` = faux si l'énumération a été plafonnée : dans ce cas on ne passe rien en lu
     * (des non-lus inconnus resteraient), on ne fait que rouvrir. Même prudence si le compte
     * est injoignable (ensemble vide + `complete = false`) : jamais de passage en lu massif
     * sur une erreur.
     */
    suspend fun unreadIds(token: String?, maxIds: Int = 5000): UnreadSet? = null
    /**
     * Événements de lecture depuis [sinceMs] — la voie **légère** de la réconciliation, quand
     * le service expose un delta (`GET /v3/markers/reads` chez Feedly) : entrées lues
     * ailleurs, entrées gardées non lues, et flux marqués lus avec leur date. Un appel au
     * lieu d'énumérer tous les non-lus.
     *
     * Null = non supporté ou refusé : l'appelant retombe sur [unreadIds], comportement
     * d'avant. Inoreader et FreshRSS n'ont pas d'équivalent (Google Reader expose les
     * compteurs, pas les événements).
     */
    suspend fun readMarks(token: String?, sinceMs: Long): ReadMarks? = null
    /**
     * Le service expose des événements de lecture ([readMarks]) : la réconciliation se fait
     * alors **par delta** à chaque passe (un appel léger), au lieu d'énumérer tous les non-lus.
     * Sert aussi à ne pas poser de repère chez un service qui n'a pas de delta.
     */
    val hasReadMarks: Boolean get() = false
    /**
     * Total des non-lus côté compte, en un appel léger : détecteur de changement pour la
     * réconciliation (voir `reconcileUnchanged`). Null = non supporté → réconciliation
     * complète à chaque fois.
     */
    suspend fun unreadTotal(token: String?): Int? = null
    /**
     * Non-lus par flux côté compte (`{feedId: count}`), en un appel léger : détecte les flux
     * sous-approvisionnés (le compte dit plus de non-lus que le local n'en connaît) pour les
     * rattraper avec les mêmes bornes, au lieu d'attendre une reconnexion. Null = non
     * supporté ou refusé → pas de rattrapage, la synchro suit son cours.
     */
    suspend fun unreadCountsByFeed(token: String?): Map<String, Int>? = null
    /**
     * Tableau « à lire plus tard » du compte, à distinguer des étoiles PressIA. Vide par défaut :
     * les flux RSS saisis à la main n'ont pas de compte, donc rien à y rattacher.
     * [max] est la taille de page : les implémentations paginent jusqu'à épuisement pour
     * tout prendre, quel que soit le volume du tableau.
     */
    suspend fun readLater(token: String?, max: Int = 500): List<ArticleEntity> = emptyList()
    /**
     * IDs du tableau « à lire plus tard » + exhaustivité, voie légère pour détecter un
     * changement sans télécharger les contenus. Null = non supporté ou refusé → le tableau
     * est redescendu en entier, comme avant.
     */
    suspend fun readLaterIds(token: String?, max: Int = 500): IdSet? = null
    /**
     * Range un flux dans un dossier du compte, côté serveur : sans cela un déplacement fait
     * dans l'application est défait à la synchronisation suivante, qui réécrit le dossier de
     * chaque flux avec ce que dit le compte.
     *
     * [fromCategoryId] est le dossier actuel du flux **sur le compte**, [to] le dossier visé
     * (null = sans dossier). Défaut : rien (RSS local, et services sans dossiers).
     */
    suspend fun moveSubscription(token: String?, feedId: String, title: String?, fromCategoryId: String?, to: CategoryEntity?) {}
    /**
     * Renomme un dossier côté serveur, sans quoi la synchronisation suivante rend son ancien nom.
     *
     * [feeds] sont les abonnements rangés dans le dossier : Google Reader n'a pas de renommage
     * d'étiquette, il faut y déplacer chaque flux ([from] → [to]) puis laisser l'ancienne
     * disparaître. Défaut : rien (RSS local).
     */
    suspend fun renameCategory(token: String?, feeds: List<String>, from: CategoryEntity, to: String) {}
    /**
     * Crée un dossier côté serveur (Miniflux, NewsBlur : identifiant attribué par le service) et
     * rend le dossier créé, ou null quand le service ne sait pas le créer directement (Feedly,
     * Inoreader et FreshRSS le créent en y rangeant un flux, voir [newFolderId]).
     */
    suspend fun createCategory(token: String?, label: String): CategoryEntity? = null
    /**
     * Supprime un dossier côté serveur ; les flux restent abonnés, sans dossier.
     *
     * Sans cet appel, la synchronisation suivante recréerait le dossier depuis le compte. Chez
     * Google Reader, retirer l'étiquette de chaque flux suffit : le service supprime celle qui
     * reste vide. Défaut : rien (RSS local).
     */
    suspend fun deleteCategory(token: String?, category: CategoryEntity, feeds: List<String>) {}
    /**
     * Pousse l'ordre des dossiers chez le compte, dans l'ordre où [orderedIds] les donne.
     *
     * Feedly le range dans une préférence du compte (voir `FeedlyProvider`) ; l'API Google Reader
     * d'Inoreader et de FreshRSS n'a pas d'ordre de dossiers. Défaut : rien.
     */
    suspend fun reorderCategories(token: String?, orderedIds: List<String>) {}
    /**
     * S'abonne à [url] et rend l'identifiant de l'abonnement créé (le dossier est posé ensuite,
     * par [moveSubscription]). Défaut : non supporté — l'appelant le dit, plutôt que d'écrire
     * une ligne locale que la synchronisation suivante effacerait.
     */
    suspend fun addSubscription(token: String?, url: String): String = throw UnsupportedOperationException(
        com.pressia.AppLanguage.stringOr(
            com.pressia.R.string.provider_add_unsupported,
            "ajout de flux non supporté ($id)",
            id
        )
    )
    /**
     * Retire un abonnement chez le service. Défaut : non supporté — la suppression locale seule
     * serait annulée à la synchronisation suivante, le flux reviendrait.
     */
    suspend fun removeSubscription(token: String?, feedId: String) {
        throw UnsupportedOperationException(
            com.pressia.AppLanguage.stringOr(
                com.pressia.R.string.provider_remove_unsupported,
                "désabonnement non supporté ($id)",
                id
            )
        )
    }
    /**
     * Une session web capturée (cookie de session d'une WebView) est-elle acceptée ?
     *
     * [tokens] : valeurs candidates tirées du cookie, dans l'ordre de préférence. Le
     * fournisseur essaie les schémas d'authentification qu'il connaît et renvoie la
     * première combinaison acceptée — la **vérification se fait par un vrai appel
     * API**, jamais sur une simple ressemblance : c'est elle qui dit si la session
     * est réellement exploitable.
     *
     * Défaut : non supporté (Feedly, RSS local : leur session web ne se transporte pas
     * ainsi).
     */
    suspend fun verifyWebSession(tokens: List<String>): WebSession? = null
}

/**
 * Session web acceptée par un fournisseur.
 *
 * [token] est la valeur à stocker dans le compte : elle suffit à reproduire
 * l'authentification validée. [label] est le libellé du profil (« nom · e-mail »),
 * affiché dans l'écran Comptes.
 */
data class WebSession(val token: String, val label: String)

data class StreamPage(
    val articles: List<ArticleEntity>,
    val continuation: String? = null,
    /**
     * Nom de chaque flux tel que le serveur l'annonce (nom de la chaîne pour un flux RSS
     * local) : `feedId → titre`. Le dépôt s'en sert pour remplacer l'URL, seule étiquette
     * possible d'un flux saisi à la main, par le vrai nom du flux.
     */
    val feedTitles: Map<String, String> = emptyMap()
)

/**
 * Titres avec entités HTML (ex. «&nbsp;» sur Les Numériques) : en parseur XML, `&nbsp;`
 * n'est pas une entité XML valide donc Jsoup la laisse brute. On déséchappe, on retire
 * les éventuelles balises, on normalise les espaces insécables et doublons.
 */
/**
 * Espaces (retours et tabulations compris) ramenés à un seul : le texte d'un flux arrive
 * indenté, et deux espaces de suite se verraient au milieu d'une ligne.
 *
 * La regex est **compilée une fois** : `cleanTitle` est appelé par ligne de l'écran Doublons,
 * à chaque recomposition — une `Regex` reconstruite à chaque appel compiles un nouveau motif.
 */
private val TITLE_WS = Regex("\\s+")

fun cleanTitle(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return try {
        var t = org.jsoup.parser.Parser.unescapeEntities(raw, false)
        if ('<' in t && '>' in t) t = org.jsoup.Jsoup.parse(t).text()
        t.replace('\u00A0', ' ').replace(TITLE_WS, " ").trim()
    } catch (_: Exception) { raw.trim() }
}

/** Non-lus d'un compte + exhaustivité de l'énumération (voir [FeedProvider.unreadIds]). */
data class UnreadSet(val ids: Set<String>, val complete: Boolean)

/**
 * Événements de lecture d'un compte depuis un repère (voir [FeedProvider.readMarks]).
 *
 * [watermark] est la date du dernier événement côté serveur : elle devient le repère du
 * prochain appel (le recul appliqué par l'appelant rend le chevauchement inoffensif — les
 * événements rejoués sont sans effet).
 */
data class ReadMarks(
    val read: Set<String> = emptySet(),
    val keptUnread: Set<String> = emptySet(),
    val feeds: Map<String, Long> = emptyMap(),
    val watermark: Long = 0L
)

/**
 * Repère du prochain `markers/reads` : date du dernier événement annoncé par le serveur, ou
 * l'heure locale si elle est plus récente (une période calme doit faire avancer le repère,
 * sinon les derniers événements seraient rejoués à chaque passe), moins un [overlapMs] de
 * recul — les événements rejoués sont idempotents, et cette marge couvre un léger décalage
 * d'horloge. Si le serveur est en avance, sa date l'emporte : on ne saute pas ses événements.
 * Pure, testée.
 */
fun nextReadMarksWatermark(updated: Long, now: Long, overlapMs: Long = 5 * 60_000L): Long =
    (if (updated > now) updated else now) - overlapMs

/**
 * Intervalle du **contrôle complet** périodique d'un service à delta. Le delta ne voit pas
 * tout : un « garder non lu » posé sur une entrée n'apparaît pas dans les événements de
 * Feedly (vérifié en direct), et un état décalé pour une autre raison (poussée refusée,
 * geste fait hors ligne) ne se corrige que par l'énumération des non-lus.
 */
const val FULL_RECONCILE_MS = 6L * 3600 * 1000

/**
 * Un contrôle complet est-il dû ? Jamais de contrôle (repère absent) compte comme dû ; le
 * premier passage, lui, est déjà complet par construction. Pure, testée.
 */
fun fullReconcileDue(nowMs: Long, lastFullMs: Long?, intervalMs: Long = FULL_RECONCILE_MS): Boolean =
    lastFullMs == null || lastFullMs <= 0L || nowMs - lastFullMs >= intervalMs

/**
 * Cibles d'une réconciliation **par delta** (`markers/reads`) : entrées lues ailleurs encore
 * non lues ici, et entrées gardées non lues ailleurs déjà lues ici.
 *
 * [pending] (actions lu/non-lu encore en file) n'est jamais touché : le serveur est périmé
 * pour elles, il n'a pas encore vu le geste local. Les identifiants inconnus localement ne
 * font rien (ils seront importés par le flux). Pure, testée.
 */
fun readMarksTargets(
    local: List<ReconcileState>,
    readIds: Set<String>,
    keptUnreadIds: Set<String>,
    pending: Set<String>,
    hasPendingMarkAll: Boolean = false
): Pair<Set<String>, Set<String>> {
    // Annoncé lu **et** gardé non lu dans la même fenêtre : l'ordre des deux événements
    // n'est pas dans la réponse. On n'y touche pas — l'état local reste, et l'éventuelle
    // divergence sera corrigée par l'énumération qu'un marqueur de flux déclenche.
    val ambiguous = readIds intersect keptUnreadIds
    val toRead = HashSet<String>()
    val toUnread = HashSet<String>()
    local.forEach { s ->
        if (s.id in pending || s.id in ambiguous) return@forEach
        if (s.unread && s.id in readIds) toRead += s.id
        // Un « tout marquer lu » encore en file n'a pas été vu du serveur : rouvrir ses
        // articles localement annulerait le geste de l'utilisateur (même garde que
        // `computeReadReconciliation`).
        else if (!s.unread && !hasPendingMarkAll && s.id in keptUnreadIds) toUnread += s.id
    }
    return toRead to toUnread
}

/** IDs d'un tableau « à lire plus tard » + exhaustivité (voir [FeedProvider.readLaterIds]). */
data class IdSet(val ids: Set<String>, val complete: Boolean)

/**
 * Empreinte d'un tableau « à lire plus tard », pour sauter son import quand il n'a pas
 * changé. Triés avant hachage : l'ordre de renvoi du serveur ne doit pas déclencher un
 * réimport. Testable en JVM.
 */
fun readLaterHash(ids: Set<String>): String {
    val sha = java.security.MessageDigest.getInstance("SHA-256")
    ids.sorted().forEach { sha.update(it.toByteArray(Charsets.UTF_8)); sha.update(0) }
    return sha.digest().joinToString("") { "%02x".format(it) }
}

/**
 * Marquage lu automatique de Feedly : tout non-lu de plus de 31 jours passe en lu côté
 * service, sans que l'utilisateur l'ait ouvert.
 */
const val FEEDLY_AUTO_READ_AGE_MS = 31L * 24 * 3600 * 1000

/**
 * Idem chez Inoreader, à 30 jours : son aide le dit noir sur blanc (« un article de plus de
 * 30 jours reste lu quoi qu'on fasse »), et un article plus vieux ne se rouvre plus.
 */
const val INOREADER_AUTO_READ_AGE_MS = 30L * 24 * 3600 * 1000

/**
 * Âge au-delà duquel un service marque de lui-même les articles en lus (31 jours chez Feedly,
 * 30 chez Inoreader), ou null quand son état lu/non-lu reste fiable sans limite (flux locaux,
 * FreshRSS — serveur qu'on administre soi-même).
 *
 * Passé ce délai, « lu » côté service ne dit plus que l'utilisateur a lu l'article : la
 * synchronisation ne doit donc pas en tenir compte (voir [beyondAutoRead]).
 */
fun autoReadAgeMs(providerId: String): Long? = when (providerId) {
    "feedly" -> FEEDLY_AUTO_READ_AGE_MS
    "inoreader" -> INOREADER_AUTO_READ_AGE_MS
    else -> null
}

/**
 * L'étoile de l'application pilote le tableau « à lire plus tard » du **compte** au lieu d'un
 * favori local : Feedly (`tag/global.saved`) et Inoreader, dont l'étiquette `starred` est ce
 * tableau — son site l'appelle « Read later » (titre du flux vérifié en direct). Chez FreshRSS,
 * l'étiquette `starred` est la liste des **favoris** du serveur, et l'étoile y écrit donc
 * directement.
 */
fun providerUsesSaved(provider: String?): Boolean =
    providerBase(provider) in setOf("feedly", "inoreader", "freshrss", "miniflux", "newsblur")

/**
 * L'étoile d'un article doit-elle agir sur un tableau « Read later » de compte ?
 *
 * [feedProvider] est le compte du flux quand il est encore abonné ; `null` sinon. Dans ce cas,
 * c'est la provenance posée sur l'article ([laterProvider]) qui décide — mais seulement si un
 * compte de ce service est encore connecté ([accountServices]) : sans lui, il n'y a rien à
 * retirer, et l'étoile reste locale. Pur, testé.
 */
fun savedByAccount(
    feedProvider: String?,
    laterProvider: String,
    accountServices: Set<String>
): Boolean =
    if (feedProvider != null) providerUsesSaved(feedProvider)
    else providerUsesSaved(laterProvider) && laterProvider in accountServices

/**
 * Compte sur lequel l'étoile d'un article doit agir.
 *
 * Priorité au service qui porte **déjà** le marquage : un flux peut être suivi par deux
 * services, la ligne `subscriptions` n'appartient qu'à l'un, et retirer l'étoile chez le
 * propriétaire du flux laissait la marque de l'autre en place. Ensuite le compte du flux
 * (nouvelle étoile), puis, pour un flux non suivi, le premier compte du service indiqué par
 * la provenance. Null = aucune marque de compte possible, l'étoile reste locale.
 * Pure et testée.
 */
fun laterActionTarget(
    feedOwnerId: String?,
    laterSaved: Boolean,
    laterProvider: String,
    accounts: List<CloudAccount>
): CloudAccount? {
    if (laterSaved && laterProvider.isNotBlank()) {
        // Le compte du flux d'abord quand il est du même service : avec deux comptes du même
        // agrégateur, prendre « le premier du service » envoyait le retrait à un compte qui ne
        // portait pas la marque (il répond OK sans rien retirer, et la replongée du tableau la
        // remettait). Sans compte propriétaire, on retombe sur le premier du service.
        val owner = feedOwnerId?.let { o -> accounts.firstOrNull { sameAccount(it.id, o) } }
        if (owner != null && owner.service == laterProvider) return owner
        accounts.firstOrNull { providerUsesSaved(it.id) && it.service == laterProvider }?.let { return it }
    }
    feedOwnerId?.let { owner ->
        accounts.firstOrNull { sameAccount(it.id, owner) }?.let { return it }
    }
    return laterProvider.takeIf { it.isNotBlank() }
        ?.let { svc -> accounts.firstOrNull { providerUsesSaved(it.id) && it.service == svc } }
}

/**
 * Identifiant d'un dossier **à créer** chez le service, ou null quand il ne sait pas le faire.
 *
 * Aucun agrégateur n'a d'appel « créer un dossier » : le dossier naît en y rangeant un flux.
 * Chez Feedly, `POST /v3/subscriptions` avec un `category` inconnu crée le dossier **avec
 * l'identifiant fourni** (vérifié en direct) — d'où l'UUID tiré ici, qui sert ensuite tel quel
 * en base. Un dossier vide s'obtient en y rangeant un flux puis en le retirant (voir
 * `PressRepository.materializeFolder`) : `POST /v3/categories` n'accepte aucune création. Inoreader
 * et FreshRSS créent l'étiquette au premier `subscription/edit` qui l'ajoute
 * (`a=user/<uid>/label/<nom>`).
 */
fun newFolderId(service: String, userId: String?, label: String): String? {
    val uid = userId?.trim().orEmpty()
    val name = label.trim()
    if (uid.isEmpty() || name.isEmpty()) return null
    return when (providerBase(service)) {
        "feedly" -> "user/$uid/category/${java.util.UUID.randomUUID()}"
        "inoreader", "freshrss" -> "user/$uid/label/$name"
        else -> null
    }
}

/**
 * Identifiant d'un dossier après renommage. Feedly garde le sien (`POST /v3/categories/<id>`,
 * vérifié en direct) ; l'API Google Reader, elle, nomme ses étiquettes
 * (`user/<uid>/label/<nom>`) : l'identifiant suit donc le nouveau nom, d'où le recalcul. Pure,
 * testée.
 */
fun renamedFolderId(service: String, id: String, oldLabel: String, label: String): String {
    // Feedly et Miniflux gardent l'identifiant du dossier ; NewsBlur nomme ses dossiers et
    // l'identifiant local (`nb:<uid>:<nom>`) suit donc le nouveau nom.
    when (providerBase(service)) {
        "feedly", "miniflux" -> return id
        "newsblur" -> {
            val parts = id.split(":", limit = 3)
            return if (parts.size == 3) "${parts[0]}:${parts[1]}:$label" else id
        }
    }
    // L'identifiant porte le libellé **entier** : un nom contenant « / » (« TV / Films »)
    // cassait `substringBeforeLast('/')`, qui ne retirait que le dernier morceau.
    val prefix = if (oldLabel.isNotEmpty() && id.endsWith(oldLabel)) {
        id.dropLast(oldLabel.length)
    } else {
        id.substringBeforeLast('/') + "/"
    }
    return prefix + label
}

/**
 * Identifiant local d'un abonnement de service : l'URL du flux sous la forme `feed/<url>`
 * (convention Feedly/Google Reader), pour que le même flux suivi par plusieurs comptes ou
 * services tienne en une ligne et que les contrôles de flux partagé le retrouvent ; repli sur
 * [fallback] quand l'API n'annonce pas d'URL.
 */
fun sharedFeedId(url: String?, fallback: String): String {
    val u = url?.trim().orEmpty()
    return if (u.isNotEmpty()) "feed/$u" else fallback
}

/** URL portée par un identifiant `feed/<url>`, ou null (article, dossier, identifiant opaque). */
fun feedIdUrl(feedId: String?): String? {
    val id = feedId?.trim().orEmpty()
    if (!id.startsWith("feed/")) return null
    return id.removePrefix("feed/").trim().takeIf { it.isNotEmpty() }
}

/** Date limite de la fenêtre d'auto-lecture d'un service, ou null s'il n'en a pas. */
fun autoReadCutoff(providerId: String, now: Long = System.currentTimeMillis()): Long? =
    autoReadAgeMs(providerId)?.let { now - it }

/**
 * L'article est-il plus vieux que la fenêtre d'auto-lecture ? Une date inconnue (0) ne compte
 * pas comme ancienne : faute de savoir, on laisse la synchronisation faire son travail.
 */
fun beyondAutoRead(published: Long, cutoffMs: Long?): Boolean =
    cutoffMs != null && publishedMs(published) in 1 until cutoffMs

/**
 * Non-lus locaux que l'état distant peut encore fermer : ceux publiés dans la fenêtre
 * d'auto-lecture du service (ou tous quand [cutoffMs] est nul). Au-delà, le « lu » du service
 * ne prouve pas une lecture de l'utilisateur — ils gardent leur état local.
 */
fun closableUnread(states: List<ReconcileState>, cutoffMs: Long?): Set<String> =
    states.filter { it.unread && !beyondAutoRead(it.published, cutoffMs) }.map { it.id }.toSet()

/** `published` en ms, qu'il soit exprimé en secondes (Inoreader) ou en ms (Feedly). */
fun publishedMs(published: Long): Long =
    if (published in 1 until 1_000_000_000_000L) published * 1000 else published

/** Résultat de la réconciliation : IDs à passer en lus / à rouvrir localement. */
data class ReadReconciliation(val markRead: Set<String>, val markUnread: Set<String>)

/**
 * Faut-il sauter la réconciliation ? Oui si la sync n'a rien apporté, qu'aucune action
 * locale n'est en attente et que le total distant est identique au précédent : l'énumération
 * complète (N pages) ne trouverait rien.
 *
 * Limite connue : un « lu ailleurs » exactement compensé par un « rouvert ailleurs » (total
 * inchangé, deux vieux articles) passe inaperçu jusqu'au prochain changement — cas
 * rarissime, et auto-réparé dès que le total bouge ou qu'un article arrive.
 */
fun reconcileUnchanged(added: Int, hasPending: Boolean, lastTotal: Int?, currentTotal: Int?): Boolean =
    added == 0 && !hasPending && lastTotal != null && currentTotal != null && lastTotal == currentTotal

/**
 * Partie pure de la réconciliation lu/non-lu distant (testable en JVM).
 *
 * [localUnread] = non-lus locaux du compte, [remoteUnread] = non-lus du compte,
 * [localReadAmongRemote] = lus locaux parmi les non-lus du compte, [pendingIds] = articles
 * avec une action locale non poussée (jamais écrasés : le serveur est périmé pour eux).
 */
fun computeReadReconciliation(
    localUnread: Set<String>,
    remoteUnread: Set<String>,
    localReadAmongRemote: Set<String>,
    pendingIds: Set<String>,
    remoteComplete: Boolean,
    hasPendingMarkAll: Boolean
): ReadReconciliation {
    val markRead =
        if (remoteComplete && !hasPendingMarkAll) (localUnread - remoteUnread - pendingIds)
        else emptySet()
    // Même garde pour la réouverture : un « tout marquer lu » encore en file n'a pas été vu du
    // serveur, qui annonce donc ces articles non lus. Les rouvrir annulait le marquage de
    // l'utilisateur, puis le laissait annulé si l'envoi échouait (429, coupure, 5xx).
    val markUnread = if (hasPendingMarkAll) emptySet() else localReadAmongRemote - pendingIds
    return ReadReconciliation(markRead, markUnread)
}

/** Normalisation pour déduplication. */
fun dedupHash(title: String, url: String): String {
    val t = title.lowercase().replace(Regex("[^a-z0-9àâäéèêëîïôöùûüÿç ]"), "").replace(Regex("\\s+"), " ").trim()
    return "${t.hashCode()}:${url.substringAfter("://").substringBefore("?").hashCode()}"
}

/**
 * Regroupe par [ArticleEntity.titleHash] des articles **déjà triés du plus récent au plus
 * ancien**. L'ordre des groupes suit la première apparition (donc le titre le plus récent
 * d'abord) et chaque groupe garde son article le plus récent en tête : c'est lui que « tout
 * marquer lu sauf le + récent » épargne. Un titre non normalisé ne forme jamais de groupe.
 */
fun groupDuplicates(articles: List<ArticleEntity>): List<List<ArticleEntity>> =
    articles.filter { it.titleHash.isNotBlank() }
        .groupBy { it.titleHash }
        .values
        .filter { it.size > 1 }
