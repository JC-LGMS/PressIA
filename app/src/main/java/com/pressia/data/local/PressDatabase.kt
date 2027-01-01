// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data.local

import androidx.room.*
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow

/**
 * Catégorie / dossier (Feedly category ou dossier local).
 *
 * [sortOrder] est l'ordre d'affichage choisi par l'utilisateur. Les comptes imposent leur propre
 * ordre (Feedly renvoie ses dossiers dans le sien) ; on ne l'écrit que pour les dossiers créés
 * dans PressIA, les autres restant ordonnés par libellé comme le compte les présente.
 */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val label: String,
    val provider: String = "local",
    val sortOrder: Int = 0
)

/** Abonnement / flux. Même convention d'ordre que [CategoryEntity.sortOrder]. */
@Entity(
    tableName = "subscriptions",
    foreignKeys = [ForeignKey(
        entity = CategoryEntity::class, parentColumns = ["id"],
        childColumns = ["categoryId"], onDelete = ForeignKey.SET_NULL
    )],
    indices = [Index("categoryId")]
)
data class SubscriptionEntity(
    @PrimaryKey val id: String, // feedId (feedly) ou URL (local)
    val title: String,
    val url: String = "",
    val siteUrl: String = "",
    val categoryId: String? = null,
    val iconUrl: String? = null,
    val unreadCount: Int = 0,
    val provider: String = "local",
    val sortOrder: Int = 0,
    /** Comptes qui suivent ce flux (identifiants de compte, un par ligne) ; un flux partagé a plusieurs entrées. */
    val followers: String = ""
)

/** Article mis en cache pour lecture hors-ligne. */
@Entity(
    tableName = "articles",
    indices = [Index("feedId"), Index("published"), Index("unread"), Index("starred"), Index("laterSaved"),
        // « Passés en lu sans ouvrir » (stats) filtre sur readAt : sans index, la sous-requête
        // balayait toute la table une fois par article lu.
        Index("readAt"),
        // Requête des images en attente : filtre sur imageCached + tri par published, servis
        // par l'index — les colonnes lourdes (summary/content) sont ensuite lues dans la table,
        // pour les seuls articles en attente (images du corps).
        Index(value = ["imageCached", "published", "imageUrl"]),
        // Nettoyage des miniatures (`allThumbUrls`, DISTINCT imageUrl) et cache Coil : sans cet
        // index, SQLite relisait toute la table, colonne content comprise.
        Index("imageUrl")]
)
data class ArticleEntity(
    @PrimaryKey val id: String, // entryId cloud ou hash lien
    val feedId: String,
    val title: String,
    val author: String? = null,
    val url: String = "",
    val summary: String? = null,   // extrait RSS
    val content: String? = null,   // HTML complet (ou extrait via Readability)
    val imageUrl: String? = null,
    val published: Long = 0L,
    val unread: Boolean = true,
    val starred: Boolean = false,
    /** Rangé par le compte dans son tableau « Read later » (à distinguer d'une étoile PressIA). */
    val laterSaved: Boolean = false,
    /**
     * Service dont le tableau « Read later » porte cet article (« feedly », « inoreader ») : les
     * deux comptes partagent le drapeau [laterSaved], sans quoi les filtres des Favoris ne
     * sauraient pas à qui l'attribuer. Vide tant que la provenance n'est pas connue (ligne
     * d'avant la migration, article d'un flux désabonné).
     */
    val laterProvider: String = "",
    val fullFetched: Boolean = false, // article complet extrait ?
    val imageCached: Boolean = false,
    val titleHash: String = "",  // pour déduplication
    val readAt: Long? = null,
    /**
     * Surbrillance posée par une règle de recherche active (voir `data/Rules.kt`) : recalculée à
     * chaque application des règles, donc jamais éditée à la main.
     */
    val highlighted: Boolean = false,
    /**
     * Titre du flux **au moment de l'enregistrement** : les listes lisent la source dans
     * `subscriptions`, or la ligne disparaît quand le flux est supprimé — les favoris d'un flux
     * désabonné perdaient alors leur provenance. Cette copie la conserve.
     */
    val feedTitle: String = "",
    /** Compte qui a écrit cette ligne (sert à router les actions d'un flux partagé). */
    val sourceAccount: String = ""
)

/** File de synchronisation bidirectionnelle : actions offline à pousser. */
@Entity(
    tableName = "sync_queue",
    // Toutes les lectures de la file filtrent sur `kind` (lus/non-lus en attente, favoris,
    // marquage de masse) ou trient sur `createdAt` (page de tête) : sans index, chaque appel
    // balayait la table entière.
    indices = [Index("createdAt"), Index("kind")]
)
data class SyncActionEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0L,
    val articleId: String,
    val kind: String, // "read" | "unread" | "save" | "unsave" | "markAllRead"
    val feedId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    // Colonne héritée du compteur d'essais supprimé (une ligne définitivement refusée est
    // maintenant retirée tout de suite). Conservée pour ne pas imposer une migration : plus
    // personne ne la lit ni ne l'écrit.
    val tries: Int = 0,
    /** Compte visé quand un flux est suivi par plusieurs comptes (route explicite). */
    val accountId: String? = null
)

/** Ligne de file réduite aux actions lu/non-lu (voir `undoneReadRows`). */
data class QueuedAction(
    val rowId: Long,
    val articleId: String,
    val kind: String,
    val createdAt: Long,
    val feedId: String? = null
)

/** Évènement de lecture pour les stats. */
@Entity(
    tableName = "reading_events",
    // articleId : jointure « cet article a-t-il été ouvert ? » (une fois par article lu dans les
    // stats) ; openedAt : toutes les bornes de période des statistiques.
    indices = [Index("articleId"), Index("openedAt")]
)
data class ReadingEventEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0L,
    val articleId: String,
    val feedId: String,
    val openedAt: Long = System.currentTimeMillis(),
    val durationSec: Int = 0,
    val completed: Boolean = false
)

/** Tentative d'extraction complète (Readability) : suivi du taux de réussite. */
@Entity(tableName = "extract_events", indices = [Index("createdAt")])
data class ExtractEventEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0L,
    val articleId: String,
    val feedId: String,
    val ok: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface PressDao {
    // --- Catégories / subs ---
    /**
     * Les dossiers sont d'abord rangés par l'ordre choisi dans l'application, puis par libellé.
     * Le tri secondaire garde un affichage stable quand aucun ordre n'a été saisi : deux dossiers
     * importés d'un compte ne se réordonnent pas d'une synchronisation à l'autre.
     */
    @Query("SELECT * FROM categories ORDER BY sortOrder, label")
    suspend fun categories(): List<CategoryEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(c: List<CategoryEntity>)

    @Query("SELECT * FROM subscriptions ORDER BY sortOrder, title")
    suspend fun subscriptions(): List<SubscriptionEntity>
    @Query("SELECT * FROM subscriptions WHERE categoryId = :catId ORDER BY sortOrder, title")
    suspend fun subscriptionsForCategory(catId: String): List<SubscriptionEntity>
    @Query("SELECT * FROM subscriptions WHERE categoryId IN (:catIds) ORDER BY sortOrder, title")
    suspend fun subscriptionsForCategories(catIds: List<String>): List<SubscriptionEntity>

    /**
     * Réécrit l'ordre d'affichage des dossiers. Les identifiants sont rangés dans l'ordre voulu et
     * reçoivent leur rang : l'écriture se fait en une transaction pour qu'un ordre à moitié écrit
     * ne s'affiche jamais.
     */
    @Transaction
    suspend fun reorderCategories(ids: List<String>) {
        ids.forEachIndexed { i, id -> setCategoryOrder(id, i) }
    }

    @Query("UPDATE categories SET sortOrder = :order WHERE id = :id")
    suspend fun setCategoryOrder(id: String, order: Int)

    /** Idem pour les flux, tous dossiers confondus ou dans un seul d'entre eux. */
    @Transaction
    suspend fun reorderSubscriptions(ids: List<String>) {
        ids.forEachIndexed { i, id -> setSubscriptionOrder(id, i) }
    }

    @Query("UPDATE subscriptions SET sortOrder = :order WHERE id = :id")
    suspend fun setSubscriptionOrder(id: String, order: Int)

    // --- Dossiers (CRUD utilisateur) ---
    /** Identifiant d'un dossier local créé dans PressIA (jamaiscollision avec un id cloud). */
    @Query("SELECT COUNT(*) FROM categories WHERE id = :id")
    suspend fun categoryExists(id: String): Int
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(c: CategoryEntity)
    @Query("UPDATE categories SET label = :label WHERE id = :id")
    suspend fun renameCategory(id: String, label: String)
    @Query("UPDATE subscriptions SET categoryId = :categoryId WHERE id IN (:feedIds)")
    suspend fun moveFeeds(feedIds: List<String>, categoryId: String?)
    /**
     * Supprime un dossier. Les flux qu'il contenait ne sont pas supprimés : ils repassent
     * simplement dans « Flux sans dossier ».
     */
    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategory(id: String)
    /**
     * Vide les dossiers d'un seul compte. Les dossiers d'un autre compte sont intacts :
     * c'est ce qui permet d'organiser ses flux RSS locaux même en utilisant Feedly ensuite.
     */
    @Query("DELETE FROM categories WHERE provider = :provider")
    suspend fun clearCategoriesOf(provider: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubscriptions(s: List<SubscriptionEntity>)
    /** Ne retire que les flux d'un compte : les flux des autres comptes doivent survivre à sa synchronisation. */
    @Query("DELETE FROM subscriptions WHERE provider = :provider")
    suspend fun clearSubscriptionsOf(provider: String)
    /**
     * Réaffecte les flux d'un compte à un autre compte du **même service** (compte supprimé
     * dont le jumeau suit encore ces flux) : effacer la ligne effacerait aussi leurs articles
     * et leurs étoiles locales. La synchronisation du survivant retirera les flux qu'il ne
     * suit pas.
     */
    @Query("UPDATE subscriptions SET provider = :to WHERE provider = :from")
    suspend fun reassignSubscriptions(from: String, to: String)
    /** Variante pour les dossiers : migration des anciennes clés « feedly » sans dièse. */
    @Query("UPDATE categories SET provider = :to WHERE provider = :from")
    suspend fun reassignCategories(from: String, to: String)
    /** Retire un seul flux (désabonnement d'un flux local). */
    @Query("DELETE FROM subscriptions WHERE id = :feedId")
    suspend fun deleteSubscription(feedId: String)
    /**
     * Supprime un compte : ses dossiers, ses flux et les articles correspondants — **sauf** ceux
     * qui sont étoilés ou dans un « Read later ». Ces marques sont des états locaux (ou d'un
     * autre service) qu'aucune synchronisation ne rendrait : ils survivent à la déconnexion et
     * restent des orphelins visibles dans les Favoris (voir `deleteUnsavedOrphanArticles`).
     */
    @Query("DELETE FROM articles WHERE feedId IN (SELECT id FROM subscriptions WHERE provider = :provider) AND starred = 0 AND laterSaved = 0")
    suspend fun clearArticlesOf(provider: String)
    /**
     * Supprime les articles orphelins (flux désabonné, compte supprimé) **sauf** ceux qui sont
     * étoilés ou dans un « Read later » : ces marques sont des états locaux (ou d'un autre
     * service) qu'aucune synchronisation ne rendrait. Les autres n'ont plus de flux, mais
     * pollueraient le flux global et les non-lus.
     *
     * Ne jamais appeler pendant une synchronisation (une passe peut laisser des articles
     * transitoirement sans flux entre deux écritures) — uniquement sous verrou, sans écrivain
     * concurrent (déconnexion après annulation, fin de synchro).
     */
    @Query("DELETE FROM articles WHERE feedId NOT IN (SELECT id FROM subscriptions) AND starred = 0 AND laterSaved = 0")
    suspend fun deleteUnsavedOrphanArticles(): Int

    // --- Articles ---
    @Query("SELECT * FROM articles WHERE id = :id")
    suspend fun article(id: String): ArticleEntity?
    /**
     * [favScope] sélectionne le périmètre des favoris : "" = aucun filtre, "starred" = les étoiles
     * PressIA, "later" = le tableau « Read later » du compte **Feedly**, "later_ino" celui
     * d'Inoreader (leur étiquette `starred`), "later_fr" les **favoris** d'un serveur FreshRSS
     * (même étiquette), "all" = étoiles et tableaux réunis.
     *
     * Les deux tableaux portent le même drapeau [ArticleEntity.laterSaved] : c'est
     * [ArticleEntity.laterProvider], posé à l'import du tableau et à l'étoile, qui les sépare.
     *
     * Les ensembles sont disjoints : une étoile PressIA est un état local, le tableau
     * « Read later » appartient au compte. Un article peut être étoilé et enregistré — il a pu
     * être mis en favori sur l'appareil puis enregistré depuis un autre — d'où « tous ».
     */
    /**
     * Même périmètre que [streamFlow] pour le **flux principal seulement** (pas de jeu de
     * favoris : un écran à liste propre fournit la sienne via `openArticleWith`), mais **sans les
     * colonnes lourdes** : les identifiants seuls, dans l'ordre d'affichage. La liste de balayage
     * de l'écran article n'a besoin que de cela ; `SELECT *` y chargeait 2000 articles complets,
     * HTML compris, pour n'en garder que les identifiants.
     */
    @Query("SELECT id FROM articles WHERE ((:feedId IS NULL OR feedId = :feedId) AND (:catEmpty = 1 OR feedId IN (SELECT id FROM subscriptions WHERE categoryId IN (:catIds))) AND (:onlyUnread = 0 OR unread = 1)) OR (id IN (:keepIds) AND (:feedId IS NULL OR feedId = :feedId) AND (:catEmpty = 1 OR feedId IN (SELECT id FROM subscriptions WHERE categoryId IN (:catIds)))) ORDER BY published DESC, id DESC LIMIT :limit OFFSET :offset")
    suspend fun streamIds(feedId: String?, catIds: List<String>, catEmpty: Int, onlyUnread: Int, limit: Int, offset: Int, keepIds: List<String>): List<String>
    /**
     * Reste-t-il un non-lu **plus ancien** que l'article [id] (publié à [published]) dans ce
     * périmètre ? Le bouton « descendre » s'en sert : la liste n'étant lue que par tranches,
     * c'est cette question — et non `published` seul — qui dit si la borne du plus ancien non
     * lu est connue. Même filtre et même ordre que [streamFlow] (`published DESC, id DESC`),
     * l'article lui-même est exclu : `<=` seul répondait toujours vrai et rechargeait une page
     * de plus dans le vide (trois secondes d'attente avant de descendre).
     */
    @Query("SELECT EXISTS(SELECT 1 FROM articles WHERE (:feedId IS NULL OR feedId = :feedId) AND (:catEmpty = 1 OR feedId IN (SELECT id FROM subscriptions WHERE categoryId IN (:catIds))) AND (:onlyUnread = 0 OR unread = 1) AND (:favScope = '' OR (:favScope = 'starred' AND starred = 1) OR (:favScope = 'later' AND laterSaved = 1 AND laterProvider = 'feedly') OR (:favScope = 'later_ino' AND laterSaved = 1 AND laterProvider = 'inoreader') OR (:favScope = 'later_fr' AND laterSaved = 1 AND laterProvider = 'freshrss') OR (:favScope = 'later_mf' AND laterSaved = 1 AND laterProvider = 'miniflux') OR (:favScope = 'later_nb' AND laterSaved = 1 AND laterProvider = 'newsblur') OR (:favScope = 'all' AND (starred = 1 OR laterSaved = 1))) AND unread = 1 AND (published < :published OR (published = :published AND id < :id)))")
    suspend fun hasUnreadOlder(feedId: String?, catIds: List<String>, catEmpty: Int, onlyUnread: Int, favScope: String, published: Long, id: String): Boolean
    /** Même requête, réactive : la liste visible se rafraîchit dès que la sync insère des articles. */
    @Query("SELECT $ARTICLE_LIST_COLUMNS FROM articles WHERE (:feedId IS NULL OR feedId = :feedId) AND (:catEmpty = 1 OR feedId IN (SELECT id FROM subscriptions WHERE categoryId IN (:catIds))) AND (:onlyUnread = 0 OR unread = 1) AND (:favScope = '' OR (:favScope = 'starred' AND starred = 1) OR (:favScope = 'later' AND laterSaved = 1 AND laterProvider = 'feedly') OR (:favScope = 'later_ino' AND laterSaved = 1 AND laterProvider = 'inoreader') OR (:favScope = 'later_fr' AND laterSaved = 1 AND laterProvider = 'freshrss') OR (:favScope = 'later_mf' AND laterSaved = 1 AND laterProvider = 'miniflux') OR (:favScope = 'later_nb' AND laterSaved = 1 AND laterProvider = 'newsblur') OR (:favScope = 'all' AND (starred = 1 OR laterSaved = 1))) ORDER BY published DESC, id DESC LIMIT :limit OFFSET :offset")
    fun streamFlow(feedId: String?, catIds: List<String>, catEmpty: Int, onlyUnread: Int, favScope: String, limit: Int, offset: Int): Flow<List<ArticleEntity>>
    /**
     * Variante « collante » : les articles passés en lus pendant la session restent listés
     * tant qu'on reste dans le même flux ([keepIds]), au lieu de disparaître sous le nez.
     *
     * [keepIds] ne dispense que du filtre « non-lus seuls » : le périmètre (flux/dossier) et le
     * jeu de favoris s'appliquent aussi à ces articles. Sans cette répétition, un article ouvert
     * depuis « Tous les articles » restait « collant » et réapparaissait en tête de Favoris alors
     * qu'il n'est pas étoilé.
     */
    @Query("SELECT $ARTICLE_LIST_COLUMNS FROM articles WHERE ((:feedId IS NULL OR feedId = :feedId) AND (:catEmpty = 1 OR feedId IN (SELECT id FROM subscriptions WHERE categoryId IN (:catIds))) AND (:onlyUnread = 0 OR unread = 1) AND (:favScope = '' OR (:favScope = 'starred' AND starred = 1) OR (:favScope = 'later' AND laterSaved = 1 AND laterProvider = 'feedly') OR (:favScope = 'later_ino' AND laterSaved = 1 AND laterProvider = 'inoreader') OR (:favScope = 'later_fr' AND laterSaved = 1 AND laterProvider = 'freshrss') OR (:favScope = 'later_mf' AND laterSaved = 1 AND laterProvider = 'miniflux') OR (:favScope = 'later_nb' AND laterSaved = 1 AND laterProvider = 'newsblur') OR (:favScope = 'all' AND (starred = 1 OR laterSaved = 1)))) OR (id IN (:keepIds) AND (:feedId IS NULL OR feedId = :feedId) AND (:catEmpty = 1 OR feedId IN (SELECT id FROM subscriptions WHERE categoryId IN (:catIds))) AND (:favScope = '' OR (:favScope = 'starred' AND starred = 1) OR (:favScope = 'later' AND laterSaved = 1 AND laterProvider = 'feedly') OR (:favScope = 'later_ino' AND laterSaved = 1 AND laterProvider = 'inoreader') OR (:favScope = 'later_fr' AND laterSaved = 1 AND laterProvider = 'freshrss') OR (:favScope = 'later_mf' AND laterSaved = 1 AND laterProvider = 'miniflux') OR (:favScope = 'later_nb' AND laterSaved = 1 AND laterProvider = 'newsblur') OR (:favScope = 'all' AND (starred = 1 OR laterSaved = 1)))) ORDER BY published DESC, id DESC LIMIT :limit OFFSET :offset")
    fun streamFlowSticky(feedId: String?, catIds: List<String>, catEmpty: Int, onlyUnread: Int, favScope: String, limit: Int, offset: Int, keepIds: List<String>): Flow<List<ArticleEntity>>
    /**
     * Articles d'un widget d'écran, du plus récent au plus ancien : même périmètre que
     * [streamFlow], avec une borne de date ([since], 0 = pas de borne). Pas de colonnes lourdes.
     */
    @Query("SELECT $ARTICLE_LIST_COLUMNS FROM articles WHERE unread = 1 AND (:feedId IS NULL OR feedId = :feedId) AND (:catEmpty = 1 OR feedId IN (SELECT id FROM subscriptions WHERE categoryId IN (:catIds))) AND published >= :since ORDER BY published DESC LIMIT :limit")
    suspend fun widgetArticles(feedId: String?, catIds: List<String>, catEmpty: Int, since: Long, limit: Int): List<ArticleEntity>
    @Query("SELECT COUNT(*) FROM articles WHERE unread = 1 AND (:feedId IS NULL OR feedId = :feedId) AND (:catEmpty = 1 OR feedId IN (SELECT id FROM subscriptions WHERE categoryId IN (:catIds))) AND published >= :since")
    suspend fun widgetUnreadCount(feedId: String?, catIds: List<String>, catEmpty: Int, since: Long): Int
    @Query("SELECT COUNT(*) FROM articles WHERE feedId = :feedId")
    suspend fun articleCount(feedId: String): Int
    @Query("SELECT feedId AS feedId, COUNT(*) AS c FROM articles WHERE unread = 1 GROUP BY feedId")
    suspend fun unreadByFeed(): List<FeedUnread>
    @Query("SELECT * FROM subscriptions WHERE id = :feedId LIMIT 1")
    suspend fun subscription(feedId: String): SubscriptionEntity?
    /** Vide les articles d'un flux désabonné. */
    @Query("DELETE FROM articles WHERE feedId = :feedId")
    suspend fun deleteArticlesOfFeed(feedId: String)
    /**
     * Répare un flux local dont l'URL était sale **sans perdre ses articles** : l'identifiant
     * d'un article local commence par l'URL du flux ; seuls le préfixe et le feedId changent,
     * le suffixe (titre + lien) reste. [from] = longueur de l'ancienne URL + 1, position du
     * « : » qui sépare l'URL du suffixe (SQLite compte à partir de 1).
     */
    @Query("UPDATE articles SET feedId = :clean, id = :clean || substr(id, :from) WHERE feedId = :dirty")
    suspend fun rewriteArticlesFeed(dirty: String, clean: String, from: Int)
    @Query("UPDATE reading_events SET feedId = :clean, articleId = CASE WHEN articleId LIKE :dirty || ':%' THEN :clean || substr(articleId, :from) ELSE articleId END WHERE feedId = :dirty")
    suspend fun rewriteReadingEventsFeed(dirty: String, clean: String, from: Int)
    @Query("UPDATE extract_events SET feedId = :clean, articleId = CASE WHEN articleId LIKE :dirty || ':%' THEN :clean || substr(articleId, :from) ELSE articleId END WHERE feedId = :dirty")
    suspend fun rewriteExtractEventsFeed(dirty: String, clean: String, from: Int)
    @Query("UPDATE sync_queue SET feedId = :clean, articleId = CASE WHEN articleId LIKE :dirty || ':%' THEN :clean || substr(articleId, :from) ELSE articleId END WHERE feedId = :dirty")
    suspend fun rewriteQueueFeed(dirty: String, clean: String, from: Int)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArticles(a: List<ArticleEntity>)
    @Query("UPDATE articles SET unread = :unread, readAt = :readAt WHERE id = :id")
    suspend fun setRead(id: String, unread: Boolean, readAt: Long?)
    @Query("UPDATE articles SET starred = :starred WHERE id = :id")
    suspend fun setStarred(id: String, starred: Boolean)
    /**
     * Drapeaux locaux d'articles déjà connus, relus avant une réinsertion en une seule
     * requête : `upsertArticles` remplace la ligne entière, et sans cette relecture chaque
     * synchronisation effacerait les étoiles PressIA, le tableau « Read later » (que le
     * serveur ne connaît pas en tant que tels) et le suivi des miniatures (tout serait
     * retéléchargé à chaque fois).
     */
    @SuppressWarnings(androidx.room.RoomWarnings.CURSOR_MISMATCH)
    @Query("SELECT id, starred, laterSaved, laterProvider, imageCached, unread, readAt, imageUrl, feedTitle, fullFetched, highlighted, sourceAccount, published FROM articles WHERE id IN (:ids)")
    suspend fun flagsOf(ids: List<String>): List<ArticleFlags>
    /**
     * Corps HTML des seuls articles déjà extraits (Readability), relu à part : `flagsOf` ne
     * charge plus les colonnes lourdes, qui saturaient la fenêtre de curseur sur 500 lignes.
     */
    @Query("SELECT id, content FROM articles WHERE id IN (:ids) AND fullFetched = 1")
    suspend fun extractedContentOf(ids: List<String>): List<ArticleContent>
    /**
     * Oublie le « Read later » d'un service sur **tous** ses articles, quel que soit le flux.
     *
     * L'effacement se limitait aux flux d'un compte : or `subscriptions` ne porte **qu'une
     * ligne par flux** — un flux suivi par Feedly *et* Inoreader appartient à un seul des deux
     * comptes. La passe de l'autre service ne le voyait donc pas, et un article retiré de son
     * tableau gardait sa marque « À lire plus tard - [service] » indéfiniment.
     *
     * La provenance (`laterProvider`) est la seule référence fiable : elle dit **quel service**
     * a marqué l'article, indépendamment du possesseur de la ligne d'abonnement.
     *
     * Les lignes **sans provenance** (articles marqués avant la colonne, migration 8→9) ne
     * sont pas visées : on ne sait plus de quel service elles venaient, et les effacer
     * reviendrait à retirer les marques d'un service encore vivant. La passe qui suit repose
     * la provenance des articles encore dans le tableau.
     */
    @Query("UPDATE articles SET laterSaved = 0, laterProvider = '' WHERE laterSaved = 1 AND laterProvider = :service")
    suspend fun clearLaterOfService(service: String)
    /**
     * Oublie le « Read later » d'un service pour les articles des flux qui ne sont plus abonnés
     * du tout. Le tableau garde justement des articles de flux qu'on ne suit pas : sans cette
     * passe, un article retiré chez le service y restait marqué à vie (l'effacement de
     * [clearLaterOfService] ne voit que la provenance du service). Les flux d'un autre compte,
     * eux, restent dans `subscriptions`.
     */
    @Query("UPDATE articles SET laterSaved = 0, laterProvider = '' WHERE laterSaved = 1 AND laterProvider = :provider AND feedId NOT IN (SELECT id FROM subscriptions)")
    suspend fun clearLaterOrphans(provider: String)
    /** Provenance du « Read later » (voir [ArticleEntity.laterProvider]) pour les articles importés. */
    @Query("UPDATE articles SET laterProvider = :provider WHERE id IN (:ids)")
    suspend fun setLaterProvider(ids: List<String>, provider: String)
    /** Pose le marquage « Read later » (étoile optimiste, rattrapage de file). */
    @Query("UPDATE articles SET laterSaved = 1 WHERE id IN (:ids)")
    suspend fun markLaterSaved(ids: List<String>)
    /** Retire le marquage « Read later » (retrait optimiste, rattrapage de file). */
    @Query("UPDATE articles SET laterSaved = 0 WHERE id IN (:ids)")
    suspend fun unmarkLaterSaved(ids: List<String>)
    /**
     * Marque lu le périmètre : **seuls les non-lus** sont touchés, et leur `readAt` reçoit le
     * repère de l'opération. C'est ce repère qui permet d'annuler un gros marquage sans garder
     * des dizaines de milliers d'identifiants en mémoire (`idsReadAt`), et de ne pas réécrire la
     * date de lecture d'articles déjà lus (statistiques « passés en lu sans ouvrir »).
     */
    @Query("UPDATE articles SET unread = 0, readAt = :now WHERE unread = 1 AND feedId IN (:feedIds)")
    suspend fun markFeedsRead(feedIds: List<String>, now: Long): Int
    @Query("UPDATE articles SET unread = 0, readAt = :now WHERE unread = 1")
    suspend fun markAllRead(now: Long): Int
    /** Articles marqués lus par un marquage de masse (repère `readAt`), pour l'annulation. */
    @Query("SELECT id FROM articles WHERE readAt = :at")
    suspend fun idsReadAt(at: Long): List<String>
    @Query("SELECT id FROM articles WHERE readAt = :at AND feedId IN (:feedIds)")
    suspend fun idsReadAtInFeeds(at: Long, feedIds: List<String>): List<String>
    /** Plus grande date de lecture connue : le repère d'un marquage de masse reste unique. */
    @Query("SELECT IFNULL(MAX(readAt), 0) FROM articles")
    suspend fun maxReadAt(): Long
    /**
     * Un non-lu à ne **jamais** passer en lu en masse (étoile PressIA ou « Read later ») ?
     * `EXISTS` et non la liste : l'appelant ne teste que la vacuité, et matérialiser tous les
     * favoris d'un compte chargé coûtait une liste de dizaines de milliers d'identifiants.
     */
    @Query("SELECT EXISTS(SELECT 1 FROM articles WHERE unread = 1 AND (starred = 1 OR laterSaved = 1))")
    suspend fun hasExcludedUnread(): Boolean
    @Query("SELECT EXISTS(SELECT 1 FROM articles WHERE unread = 1 AND (starred = 1 OR laterSaved = 1) AND feedId IN (:feedIds))")
    suspend fun hasExcludedUnreadInFeeds(feedIds: List<String>): Boolean
    /** Non-lus marquables en masse (hors favoris/read later), mêmes variantes. */
    @Query("SELECT id FROM articles WHERE unread = 1 AND starred = 0 AND laterSaved = 0")
    suspend fun allMarkableIds(): List<String>
    @Query("SELECT id FROM articles WHERE unread = 1 AND starred = 0 AND laterSaved = 0 AND feedId IN (:feedIds)")
    suspend fun feedsMarkableIds(feedIds: List<String>): List<String>
    /** Compte seul, pour décider sans matérialiser une liste de dizaines de milliers d'ids. */
    @Query("SELECT COUNT(*) FROM articles WHERE unread = 1 AND starred = 0 AND laterSaved = 0")
    suspend fun allMarkableCount(): Int
    @Query("SELECT COUNT(*) FROM articles WHERE unread = 1 AND starred = 0 AND laterSaved = 0 AND feedId IN (:feedIds)")
    suspend fun feedsMarkableCount(feedIds: List<String>): Int
    /** Flux de chaque article (file de sync à l'unité, comme `setRead`). */
    @Query("SELECT id, feedId, sourceAccount FROM articles WHERE id IN (:ids)")
    suspend fun feedOfIds(ids: List<String>): List<ArticleFeed>
    /**
     * Réconciliation du lu/non-lu distant : non-lus locaux des flux d'un compte, pour les
     * comparer aux non-lus du compte (lus ailleurs → à passer en lus). La date est jointe
     * pour écarter les articles plus vieux que la fenêtre d'auto-lecture du service
     * (voir `beyondAutoRead`).
     */
    @Query("SELECT a.id AS id, a.unread AS unread, a.published AS published FROM articles a JOIN subscriptions s ON s.id = a.feedId WHERE (s.provider = :provider OR instr(char(10) || s.followers || char(10), char(10) || :provider || char(10)) > 0) AND a.unread = 1")
    suspend fun unreadStatesOfProvider(provider: String): List<ReconcileState>
    /**
     * États locaux des **seules** entrées demandées : la réconciliation complète lit les non-lus
     * du compte une fois ([unreadStatesOfProvider]) puis ces états par paquet, au lieu de
     * recharger tous les non-lus à chaque paquet.
     */
    @Query("SELECT a.id AS id, a.unread AS unread, a.published AS published FROM articles a JOIN subscriptions s ON s.id = a.feedId WHERE (s.provider = :provider OR instr(char(10) || s.followers || char(10), char(10) || :provider || char(10)) > 0) AND a.id IN (:ids)")
    suspend fun readStatesByIds(provider: String, ids: List<String>): List<ReconcileState>
    @Query("UPDATE articles SET unread = 0, readAt = :now WHERE id IN (:ids)")
    suspend fun markIdsRead(ids: List<String>, now: Long)
    @Query("UPDATE articles SET unread = 1, readAt = NULL WHERE id IN (:ids)")
    suspend fun markIdsUnread(ids: List<String>)
    /** Surbrillance des règles : recalculée entièrement à chaque application (voir `Rules.kt`). */
    @Query("UPDATE articles SET highlighted = 1 WHERE id IN (:ids)")
    suspend fun markHighlighted(ids: List<String>)
    @Query("UPDATE articles SET highlighted = 0 WHERE highlighted = 1")
    suspend fun clearHighlighted()
    /** Filtres des règles : n'agir que sur ce qui n'est pas déjà dans l'état voulu (pas de poussée inutile). */
    @Query("SELECT id FROM articles WHERE id IN (:ids) AND unread = 1 AND starred = 0 AND laterSaved = 0")
    suspend fun unreadIdsOf(ids: List<String>): List<String>
    @Query("SELECT id FROM articles WHERE id IN (:ids) AND starred = 0 AND laterSaved = 0")
    suspend fun unstarredIdsOf(ids: List<String>): List<String>
    @Query("UPDATE articles SET content = :html, fullFetched = 1 WHERE id = :id")
    suspend fun saveFullContent(id: String, html: String)

    /**
     * Enregistre le HTML extrait par Readability, la version du flux mise de côté au préalable.
     *
     * `content` peut déjà porter un HTML de flux plus riche que l'extrait RSS (flux « complets » :
     * le serveur livre le corps de l'article) ; l'écraser le ferait disparaître, et « Revenir à
     * l'extrait RSS » — maintenant ou après réouverture de l'article — retomberait sur le petit
     * extrait, article tronqué. Recopié dans `summary`, il reste retrouvable.
     * [fromFeed] est faux quand le contenu en place est déjà une extraction : rien à mettre de côté.
     */
    @Transaction
    suspend fun saveExtractedContent(id: String, html: String, fromFeed: Boolean) {
        if (fromFeed) keepRichestText(id)
        saveFullContent(id, html)
    }

    /** `summary` garde la plus riche des deux versions du flux (extrait RSS ou HTML du flux). */
    @Query("UPDATE articles SET summary = content WHERE id = :id AND content IS NOT NULL AND length(content) > IFNULL(length(summary), 0)")
    suspend fun keepRichestText(id: String)

    /**
     * Vide le cache Readability : l'extrait RSS (summary) redevient le contenu, à
     * ré-extraire au prochain double-tap. Les articles sont conservés, seul le HTML
     * extrait (volumineux) part.
     */
    @Query("UPDATE articles SET content = summary, fullFetched = 0 WHERE fullFetched = 1")
    suspend fun clearFullContents(): Int
    /**
     * Coupe « article complet » pour un article : la version du flux redevient son contenu et il
     * n'est plus marqué complet — sa réouverture affiche donc la même version qu'à l'appui sur
     * « Revenir à l'extrait RSS », même si la copie Readability attendait encore en base.
     */
    @Query("UPDATE articles SET content = :html, fullFetched = 0 WHERE id = :id")
    suspend fun revertFullContent(id: String, html: String)
    /**
     * Articles **non lus** dont les images restent à récupérer — miniature déclarée **et** images
     * du corps : les plus récents d'abord (ordre d'affichage), **par pages** ([limit]) pour que la
     * passe ne charge jamais toute la bibliothèque en mémoire. Les colonnes lourdes (`summary`,
     * `content`) sont lues à part, par paquets bornés (voir `mediaOfIds`).
     *
     * Un article déjà lu sort de la passe (`unread = 1`) : ses images ne sont plus téléchargées en
     * arrière-plan, elles arrivent à l'ouverture de l'article (`thumbModel` → réseau).
     */
    @Query(
        "SELECT id, feedId, feedTitle, title, imageUrl, url, published, " +
            "LENGTH(COALESCE(content, '')) + LENGTH(COALESCE(summary, '')) AS htmlSize " +
            "FROM articles WHERE imageCached = 0 AND unread = 1 " +
            "ORDER BY published DESC, id DESC LIMIT :limit"
    )
    suspend fun articlesPendingImages(limit: Int): List<PendingArticleImages>
    /**
     * Page suivante (curseur `(published, id)`, même ordre) : une page traitée ne revient pas,
     * même si une de ses images a échoué, ce qui évite de retomber sans fin sur la même ligne.
     */
    @Query(
        "SELECT id, feedId, feedTitle, title, imageUrl, url, published, " +
            "LENGTH(COALESCE(content, '')) + LENGTH(COALESCE(summary, '')) AS htmlSize " +
            "FROM articles WHERE imageCached = 0 AND unread = 1 AND (published < :afterPublished OR " +
            "(published = :afterPublished AND id < :afterId)) " +
            "ORDER BY published DESC, id DESC LIMIT :limit"
    )
    suspend fun articlesPendingImagesAfter(
        afterPublished: Long,
        afterId: String,
        limit: Int
    ): List<PendingArticleImages>
    /** Nombre d'articles non lus dont les images restent à récupérer (avancement de la passe). */
    @Query("SELECT COUNT(*) FROM articles WHERE imageCached = 0 AND unread = 1")
    suspend fun pendingImageCount(): Int
    /**
     * HTML des articles d'un paquet (voir [articlesPendingImages]) : la passe miniatures les lit
     * par paquets de 200 au lieu de charger **tous** les corps en mémoire d'un coup.
     */
    @Query("SELECT id, imageUrl, url, summary, content FROM articles WHERE id IN (:ids)")
    suspend fun mediaOfIds(ids: List<String>): List<ArticleMediaById>
    /** Toutes les miniatures déclarées : sert au nettoyage des fichiers locaux orphelins. */
    @Query("SELECT DISTINCT imageUrl FROM articles WHERE imageUrl IS NOT NULL AND imageUrl != ''")
    suspend fun allThumbUrls(): List<String>
    /**
     * Miniatures annoncées comme téléchargées (drapeau `imageCached`) d'articles **non lus**.
     *
     * Le drapeau peut mentir : le fichier a pu disparaître (purge, cache vidé à la main,
     * synchronisation interrompue). La comparaison avec le disque est faite par l'appelant —
     * une image déjà là n'est jamais retéléchargée. Un article lu est écarté, comme du reste de
     * la passe : sa miniature revient à l'affichage (`thumbModel` → réseau).
     */
    @Query("SELECT imageUrl, feedId, feedTitle, title FROM articles WHERE imageCached = 1 AND unread = 1 AND imageUrl IS NOT NULL AND imageUrl != '' GROUP BY imageUrl")
    suspend fun cachedThumbUrls(): List<CachedThumb>
    /**
     * Remplace l'URL d'un flux local par le nom qu'il annonce (nom de la chaîne YouTube).
     *
     * Le titre n'est écrasé que s'il est encore l'URL : un nom choisi par l'utilisateur ne
     * disparaît pas au premier passage du serveur.
     */
    @Query("UPDATE subscriptions SET title = :title WHERE id = :id AND (title = '' OR title = url)")
    suspend fun setFeedTitleRow(id: String, title: String): Int

    /** Titre d'origine recopié dans les articles du flux (voir [setFeedTitle]). */
    @Query("UPDATE articles SET feedTitle = :title WHERE feedId = :id AND (feedTitle = '' OR feedTitle = :id)")
    suspend fun setArticlesFeedTitle(id: String, title: String)

    /**
     * Nom du flux adopté : la ligne `subscriptions` **et** les articles déjà enregistrés, qui
     * portaient jusque-là l'URL pour toute source. Sans cette reprise, un article dont le flux est
     * ensuite supprimé gardait l'URL comme provenance au lieu du nom du site.
     */
    @androidx.room.Transaction
    suspend fun setFeedTitle(id: String, title: String) {
        if (setFeedTitleRow(id, title) > 0) setArticlesFeedTitle(id, title)
    }
    /**
     * Images d'un flux juste avant sa suppression : miniature déclarée et HTML du corps, d'où
     * sont tirées les images affichées dans les articles. Le balayage des fichiers locaux
     * ([ThumbStore.gc]) ne couvre que les miniatures déclarées ; le cache d'images Coil (images
     * pleine taille) a besoin des URLs, article par article.
     */
    /**
     * Tailles du HTML d'un flux, sans le lire : la suppression d'un flux lit ses articles par
     * paquets dont la somme tient sous la fenêtre de curseur Android (~2 Mo).
     */
    @Query(
        "SELECT id, LENGTH(COALESCE(content, '')) + LENGTH(COALESCE(summary, '')) AS size " +
            "FROM articles WHERE feedId = :feedId"
    )
    suspend fun articleHtmlSizesOfFeed(feedId: String): List<ArticleHtmlSize>
    /**
     * Même relevé pour des articles **désignés** (rétention, orphelins) : les tailles seules,
     * le HTML se lit ensuite par paquets qui tiennent sous la fenêtre de curseur Android.
     */
    @Query(
        "SELECT id, LENGTH(COALESCE(content, '')) + LENGTH(COALESCE(summary, '')) AS size " +
            "FROM articles WHERE id IN (:ids)"
    )
    suspend fun articleHtmlSizesOfIds(ids: List<String>): List<ArticleHtmlSize>
    /**
     * Articles sans flux, relevés **avant** leur suppression : leurs lignes parties, plus rien
     * ne dit quelles images retirer du cache. `unsavedOnly = 1` applique le filtre de
     * [deleteUnsavedOrphanArticles] (favoris et « Read later » conservés).
     */
    @Query(
        "SELECT id FROM articles WHERE feedId NOT IN (SELECT id FROM subscriptions) " +
            "AND (:unsavedOnly = 0 OR (starred = 0 AND laterSaved = 0))"
    )
    suspend fun orphanArticleIds(unsavedOnly: Int): List<String>
    /**
     * Marque les articles dont **toutes** les images sont là. Le marquage suit l'article et non
     * l'URL : un article dont une seule image du corps manque doit rester en attente, sinon elle
     * ne serait jamais reprise.
     */
    @Query("UPDATE articles SET imageCached = 1 WHERE id IN (:ids)")
    suspend fun markArticlesImagesCached(ids: List<String>)
    /** Cache vidé : tout est à récupérer à la prochaine synchronisation. */
    @Query("UPDATE articles SET imageCached = 0")
    suspend fun resetThumbsCached()
    /** Au moins un favori PressIA ? (garde de la restauration automatique, voir `AutoBackup.kt`.) */
    @Query("SELECT COUNT(*) FROM articles WHERE starred = 1")
    suspend fun starredCount(): Int
    /**
     * Flux dépassant le quota d'articles conservés (hors favoris et « Read later ») : seuls
     * ceux-là justifient une passe de suppression. Une requête au lieu d'une par flux à
     * chaque synchronisation — même résultat que le balayage complet (quota baissé,
     * désétoilage et approvisionnement compris, tous sans nouveaux articles).
     */
    @Query("SELECT feedId FROM articles WHERE starred = 0 AND laterSaved = 0 GROUP BY feedId HAVING COUNT(*) > :keep")
    suspend fun overQuotaFeedIds(keep: Int): List<String>
    /** Flux ayant des articles : détecte les abonnements jamais approvisionnés. */
    @Query("SELECT DISTINCT feedId FROM articles")
    suspend fun articleFeedIds(): List<String>
    /**
     * Trop-plein d'un flux au-delà du quota : les plus anciens d'abord (favoris et
     * « Read later » déjà exclus). OFFSET seul exige LIMIT -1 sous SQLite.
     */
    @Query("SELECT id FROM articles WHERE feedId = :feed AND starred = 0 AND laterSaved = 0 ORDER BY published DESC, id DESC LIMIT -1 OFFSET :keep")
    suspend fun overflowArticleIds(feed: String, keep: Int): List<String>
    /**
     * Articles sortis de la fenêtre d'historique : plus vieux que [cutoff], ni étoilés ni
     * « Read later », et de date connue (0 = âge inconnu, donc jamais expiré). Reprend les
     * conditions de [com.pressia.data.beyondHistory], qui les documente et se teste en JVM.
     */
    @Query("SELECT id FROM articles WHERE published > 0 AND published < :cutoff AND starred = 0 AND laterSaved = 0")
    suspend fun expiredArticleIds(cutoff: Long): List<String>
    /** Nombre d'articles comptés dans le quota par flux (hors favoris et « Read later »). */
    @Query("SELECT feedId AS feedId, COUNT(*) AS c FROM articles WHERE starred = 0 AND laterSaved = 0 GROUP BY feedId")
    suspend fun quotaCounts(): List<FeedCount>
    /** Suppression par paquets (limite de variables SQLite) du trop-plein par flux. */
    @Query("DELETE FROM articles WHERE id IN (:ids)")
    suspend fun deleteArticlesByIds(ids: List<String>): Int
    /**
     * Tous les articles non lus dont le titre normalisé apparaît plusieurs fois, du plus récent
     * au plus ancien. **Sans plafond** : un `LIMIT` sur les groupes les plus récents rendait
     * invisibles les doublons plus anciens (l'écran annonçait alors « aucun doublon »).
     *
     * Seules les colonnes affichées sont demandées : `content` et `summary` (des dizaines de
     * kilo-octets par ligne) n'ont aucune part dans cet écran, et `SELECT *` les chargeait tous
     * en mémoire.
     */
    @Query(
        "SELECT id, title, feedId, feedTitle, published, unread, titleHash, starred, laterSaved FROM articles " +
            "WHERE unread = 1 AND titleHash != '' AND titleHash IN (" +
            "SELECT titleHash FROM articles WHERE unread = 1 AND titleHash != '' " +
            "GROUP BY titleHash HAVING COUNT(*) > 1) ORDER BY published DESC, id DESC"
    )
    suspend fun unreadDuplicates(): List<DuplicateRow>

    // --- Recherche (index FTS4, voir `article_fts`) ---
    /**
     * Recherche brute construite par le dépôt : le SQL contient l'index `article_fts`, qui n'est
     * pas une entité Room (table virtuelle externe, DDL dans la migration et le callback).
     * `@RawQuery` évite la vérification de schéma ; les colonnes rendues sont celles d'une liste
     * (`ARTICLE_LIST_COLUMNS`, sans les deux HTML).
     */
    @RawQuery(observedEntities = [ArticleEntity::class])
    suspend fun rawSearch(query: SupportSQLiteQuery): List<ArticleEntity>

    /** Même requête, identifiants seuls (« tout marquer lu » sur les résultats, sans pagination). */
    @RawQuery(observedEntities = [ArticleEntity::class])
    suspend fun rawSearchIds(query: SupportSQLiteQuery): List<String>

    /** Même prédicat que [rawSearch], réduit au **nombre** de résultats (compteur de l'écran). */
    @RawQuery(observedEntities = [ArticleEntity::class])
    suspend fun rawCount(query: SupportSQLiteQuery): Int

    // --- Sync queue ---
    @Insert
    suspend fun enqueue(a: SyncActionEntity)
    @Insert
    suspend fun enqueueAll(actions: List<SyncActionEntity>)
    /**
     * Page de tête en **ignorant** les flux d'un compte hors jeu (session morte) : leurs lignes
     * restent dans la file pour la reconnexion, mais 100 lignes mortes en tête ne doivent pas
     * empêcher les autres comptes d'être poussés. [skipEmpty] = 1 quand [skipFeeds] est vide
     * (`NOT IN ()` est invalide en SQLite).
     */
    // `rowId` départage deux lignes de la même milliseconde : l'ordre de la file (et donc
    // l'ordre des actions d'un même article) doit rester celui de l'insertion.
    @Query("SELECT * FROM sync_queue WHERE (:skipEmpty = 1 OR (COALESCE(accountId, '') NOT IN (:skipFeeds) AND (COALESCE(accountId, '') != '' OR COALESCE(feedId, '') NOT IN (:skipFeeds)))) ORDER BY createdAt, rowId LIMIT 100")
    suspend fun pendingSyncExcept(skipFeeds: List<String>, skipEmpty: Int): List<SyncActionEntity>
    /** La file montante contient-elle au moins une ligne ? (`SELECT *` limité à 100 pour un booléen). */
    @Query("SELECT EXISTS(SELECT 1 FROM sync_queue)")
    suspend fun hasQueuedActions(): Int
    /**
     * Articles avec une action lu/non-lu en attente, **toute la file** : la réconciliation
     * doit les protéger en entier. Avec la page de [pendingSync] (100 lignes), un marquage
     * groupé de plusieurs centaines d'articles n'était protégé qu'en partie, et la
     * réconciliation rouvrait tout le reste (le serveur ne le connaissait pas encore).
     */
    @Query("SELECT articleId FROM sync_queue WHERE kind = 'read' OR kind = 'unread'")
    suspend fun pendingReadIds(): List<String>
    /**
     * File lu/non-lu depuis une borne : un « unread » plus ancien que la page poussée ne peut
     * pas la défaire (voir `undoneReadRows`), inutile de relire toute la file à chaque page.
     */
    @Query("SELECT rowId, articleId, kind, createdAt, feedId FROM sync_queue WHERE kind IN ('read', 'unread') AND createdAt >= :since")
    suspend fun pendingReadUnreadSince(since: Long): List<QueuedAction>
    /** Un marquage de masse attend d'être poussé ? (toute la file, même remarque.) */
    @Query("SELECT COUNT(*) FROM sync_queue WHERE kind = 'markAllRead'")
    suspend fun pendingMarkAllCount(): Int
    /** Étoiles « Read later » en attente, toute la file (même remarque que [pendingReadIds]). */
    /**
     * Actions « save » / « unsave » de la file, dans l'ordre d'insertion : après une
     * replongée du tableau, la **dernière** action par article l'emporte, y compris une
     * étoile posée pendant le téléchargement (lue après l'import, pas avant).
     */
    @Query("SELECT rowId, articleId, kind, createdAt, feedId FROM sync_queue WHERE kind IN ('save','unsave') ORDER BY createdAt, rowId")
    suspend fun pendingLaterActions(): List<QueuedAction>
    /** Retire plusieurs lignes d'un coup (une requête par paquet au lieu d'une par ligne). */
    @Query("DELETE FROM sync_queue WHERE rowId IN (:rowIds)")
    suspend fun dequeueAll(rowIds: List<Long>)
    /** Oublie les actions d'un compte supprimé : sans flux, elles partiraient chez un
     * compte survivant (voir `accountFor`), en pure perte. Ne jamais appeler avec une
     * liste vide (`IN ()` invalide) — l'appelant garde le cas courant. */
    @Query("DELETE FROM sync_queue WHERE feedId IN (:feedIds)")
    suspend fun deleteQueueOfFeeds(feedIds: List<String>): Int
    /** Actions explicitement routées vers un compte supprimé (sans toucher celles des autres). */
    @Query("DELETE FROM sync_queue WHERE accountId = :accountId")
    suspend fun deleteQueueOfAccount(accountId: String): Int
    /** Actions en file d'un compte retiré d'un flux : lignes de flux ou actions sur ses articles. */
    @Query("DELETE FROM sync_queue WHERE COALESCE(accountId, '') IN (:accountIds) AND (feedId = :feedId OR articleId IN (SELECT id FROM articles WHERE feedId = :feedId))")
    suspend fun deleteQueuedAccountActionsOfFeed(feedId: String, accountIds: List<String>): Int
    @Query("DELETE FROM sync_queue")
    suspend fun clearQueue()

    // --- Stats ---
    @Insert
    suspend fun logReading(e: ReadingEventEntity)
    /**
     * Met à jour la durée d'une lecture déjà écrite (même article, même ouverture) : le
     * chronomètre s'arrête quand l'application passe en arrière-plan et reprend au retour.
     * Rend 0 quand la ligne n'existe pas encore (premier enregistrement de la visite).
     *
     * `MAX` : après une rotation, le temps restauré peut repartir d'un total plus ancien que
     * celui déjà écrit - sans ce garde-fou, la seconde écriture raccourcissait la visite.
     */
    @Query("UPDATE reading_events SET durationSec = MAX(durationSec, :secs), completed = MAX(completed, :completed) WHERE articleId = :articleId AND openedAt = :openedAt")
    suspend fun updateReading(articleId: String, openedAt: Long, secs: Int, completed: Boolean): Int
    /** Mise à jour ou insertion dans une seule transaction : deux sauvegardes concurrentes
     *  de la même visite ne peuvent plus insérer deux lignes. */
    @Transaction
    suspend fun recordReading(articleId: String, feedId: String, openedAt: Long, secs: Int) {
        val completed = secs > 15
        if (updateReading(articleId, openedAt, secs, completed) == 0) {
            logReading(
                ReadingEventEntity(
                    articleId = articleId,
                    feedId = feedId,
                    openedAt = openedAt,
                    durationSec = secs,
                    completed = completed
                )
            )
        }
    }
    /** Bornes des lectures enregistrées : [0] = plus ancien, [1] = plus récent. */
    @Query("SELECT IFNULL(MIN(openedAt), 0) FROM reading_events")
    suspend fun firstReadingAt(): Long
    /** Années (AAAA) ayant au moins une lecture depuis [since], de la plus récente à la plus ancienne. */
    @Query("SELECT DISTINCT strftime('%Y', openedAt / 1000, 'unixepoch', 'localtime') AS y FROM reading_events WHERE openedAt >= :since ORDER BY y DESC")
    suspend fun readingYears(since: Long): List<String>
    @Query("SELECT COUNT(*) FROM reading_events WHERE openedAt BETWEEN :from AND :to")
    suspend fun readsBetween(from: Long, to: Long): Int
    /** Rétention des statistiques : les évènements plus vieux que la borne partent (voir `pruneStats`). */
    @Query("DELETE FROM reading_events WHERE openedAt < :cutoff")
    suspend fun pruneReadingEvents(cutoff: Long): Int
    @Query("DELETE FROM extract_events WHERE createdAt < :cutoff")
    suspend fun pruneExtractEvents(cutoff: Long): Int
    /** Ouvertures agrégées par jour local (« 2026-10-01 »). */
    @Query("SELECT strftime('%Y-%m-%d', openedAt / 1000, 'unixepoch', 'localtime') AS day, COUNT(*) AS c FROM reading_events WHERE openedAt BETWEEN :from AND :to GROUP BY day ORDER BY day")
    suspend fun readsPerLocalDay(from: Long, to: Long): List<LocalDayCount>
    /** Temps de lecture cumulé (secondes). */
    @Query("SELECT COALESCE(SUM(durationSec), 0) FROM reading_events WHERE openedAt BETWEEN :from AND :to")
    suspend fun secondsBetween(from: Long, to: Long): Int
    /** Temps de lecture par dossier (catégorie du flux). */
    @Query("SELECT s.categoryId AS categoryId, COALESCE(SUM(e.durationSec), 0) AS secs FROM reading_events e JOIN subscriptions s ON s.id = e.feedId WHERE e.openedAt BETWEEN :from AND :to AND s.categoryId IS NOT NULL GROUP BY s.categoryId ORDER BY secs DESC")
    suspend fun secondsByCategory(from: Long, to: Long): List<CategorySeconds>
    /** Temps de lecture par flux. */
    @Query("SELECT e.feedId AS feedId, COALESCE(SUM(e.durationSec), 0) AS secs, COUNT(*) AS c FROM reading_events e WHERE e.openedAt BETWEEN :from AND :to GROUP BY e.feedId ORDER BY secs DESC")
    suspend fun secondsByFeed(from: Long, to: Long): List<FeedSeconds>
    /** Articles passés en lu sans avoir été ouverts (marquage groupé, swipe, etc.). */
    @Query("SELECT COUNT(*) FROM articles a WHERE a.readAt IS NOT NULL AND a.readAt BETWEEN :from AND :to AND NOT EXISTS (SELECT 1 FROM reading_events e WHERE e.articleId = a.id)")
    suspend fun readWithoutOpeningBetween(from: Long, to: Long): Int

    // --- Extraction (Readability) ---
    @Insert
    suspend fun logExtract(e: ExtractEventEntity)
    @Query("SELECT ok, COUNT(*) AS c FROM extract_events WHERE createdAt BETWEEN :from AND :to GROUP BY ok")
    suspend fun extractStatsBetween(from: Long, to: Long): List<ExtractCount>

    // --- Sauvegarde / restauration ---
    @Query("SELECT * FROM reading_events")
    suspend fun allReadingEvents(): List<ReadingEventEntity>
    @Query("SELECT * FROM extract_events")
    suspend fun allExtractEvents(): List<ExtractEventEntity>
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertReadingEvents(e: List<ReadingEventEntity>)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExtractEvents(e: List<ExtractEventEntity>)
    @Query("DELETE FROM reading_events")
    suspend fun clearReadingEvents()
    @Query("DELETE FROM extract_events")
    suspend fun clearExtractEvents()
    /**
     * Clés naturelles des évènements déjà connus : une réimport du même fichier ne doit pas
     * dupliquer les stats (les lignes portent un identifiant auto-incrémenté, l'IGNORE seul
     * ne dédupliquerait jamais).
     */
    @Query("SELECT articleId, openedAt FROM reading_events")
    suspend fun readingKeys(): List<ReadingKey>
    @Query("SELECT articleId, createdAt FROM extract_events")
    suspend fun extractKeys(): List<ExtractKey>
    @Query("SELECT COUNT(*) AS c, IFNULL(SUM(LENGTH(id)),0) AS lenSum, IFNULL(MAX(IFNULL(readAt,0)),0) AS maxAt FROM articles WHERE starred = 1")
    suspend fun starredSignature(): BackupSignature
    @Query(
        "SELECT COUNT(*) AS c, IFNULL(SUM(LENGTH(a.id)),0) AS lenSum, " +
            "IFNULL(MAX(IFNULL(a.readAt,0)),0) AS maxAt FROM articles a " +
            "JOIN subscriptions s ON s.id = a.feedId WHERE s.provider = 'local' AND a.unread = 0 " +
            "AND (a.published <= 0 OR a.published >= :since)"
    )
    suspend fun localReadSignature(since: Long): BackupSignature
    /** Empreinte bon marché de la copie automatique (voir `AutoBackup`). */
    data class BackupSignature(val c: Long, val lenSum: Long, val maxAt: Long)
    /**
     * Sauvegarde des favoris.
     *
     * L'étoile PressIA étant un état local pour **tous** les flux (Feedly et Inoreader compris,
     * dont le tableau du compte est un ensemble distinct), elle est sauvegardée intégralement.
     */
    @Query("SELECT a.id AS id, a.unread AS unread, a.starred AS starred, a.readAt AS readAt, a.feedId AS feedId FROM articles a WHERE a.starred = 1")
    suspend fun starredStates(): List<ReadStateRow>
    /**
     * États lus des flux saisis à la main, pour la sauvegarde : seuls les lus sont exportés
     * (le non-lu est l'état d'arrivée), et seuls les flux locaux (le lu/non-lu cloud appartient
     * au service, qui le réimpose à la prochaine réconciliation de toute façon).
     */
    @Query("SELECT a.id AS id, a.feedId AS feedId, a.readAt AS readAt, a.published AS published FROM articles a JOIN subscriptions s ON s.id = a.feedId WHERE s.provider = 'local' AND a.unread = 0")
    suspend fun localReadStates(): List<LocalReadRow>
    /** Rejoue les favoris restaurés d'une sauvegarde sur les articles tout juste synchronisés. */
    @Query("UPDATE articles SET starred = 1 WHERE id IN (:ids)")
    suspend fun markStarred(ids: List<String>)
    /** Retire l'étoile locale d'un lot (application des règles : étoile rangée chez le compte). */
    @Query("UPDATE articles SET starred = 0 WHERE id IN (:ids)")
    suspend fun unmarkStarred(ids: List<String>)
    /** Quels de ces identifiants sont déjà présents en base (les autres arriveront plus tard). */
    @Query("SELECT id FROM articles WHERE id IN (:ids)")
    suspend fun existingIds(ids: List<String>): List<String>
}

data class FeedUnread(val feedId: String, val c: Int)data class LocalDayCount(val day: String, val c: Int)
data class CategorySeconds(val categoryId: String?, val secs: Int)
data class FeedSeconds(val feedId: String, val secs: Int, val c: Int)
data class ExtractCount(val ok: Boolean, val c: Int)
data class ReadStateRow(val id: String, val unread: Boolean, val starred: Boolean, val readAt: Long?, val feedId: String)
/** Articles comptés dans le quota par flux (voir [PressDao.quotaCounts]). */
data class FeedCount(val feedId: String, val c: Int)
/** État lu d'un article local à sauvegarder (voir [PressDao.localReadStates]). */
data class LocalReadRow(val id: String, val feedId: String, val readAt: Long?, val published: Long)

/** Ligne de l'écran Doublons : seules les colonnes affichées (voir [PressDao.unreadDuplicates]). */
data class DuplicateRow(
    val id: String,
    val title: String,
    val feedId: String,
    val feedTitle: String,
    val published: Long,
    val unread: Boolean,
    val titleHash: String,
    val starred: Boolean = false,
    val laterSaved: Boolean = false
)
/** Article dont les images restent à récupérer (voir [PressDao.articlesPendingImages]). */
data class PendingArticleImages(
    val id: String,
    val feedId: String = "",
    /** Titre du flux figé à l'enregistrement : sert à nommer le flux d'une image en échec. */
    val feedTitle: String = "",
    /** Titre de l'article : nomme l'image en échec dans le détail du bandeau de synchro. */
    val title: String = "",
    val imageUrl: String?,
    val url: String,
    /** Date de publication : curseur de pagination (la passe lit du plus récent au plus ancien). */
    val published: Long = 0L,
    /** Taille du HTML de la ligne, en caractères : borne la lecture des colonnes lourdes. */
    val htmlSize: Int = 0
)
/**
 * Miniature annoncée comme téléchargée (drapeau `imageCached`), avec de quoi nommer son
 * propriétaire si le fichier a disparu du disque et que le retéléchargement échoue.
 */
data class CachedThumb(
    val imageUrl: String,
    val feedId: String = "",
    val feedTitle: String = "",
    val title: String = ""
)
/** Médias d'un article relus par paquet pour la passe miniatures (voir [PressDao.mediaOfIds]). */
data class ArticleMediaById(val id: String, val imageUrl: String?, val url: String, val summary: String?, val content: String?)
/** Clé naturelle d'un évènement de lecture (voir [PressDao.readingKeys]). */
data class ReadingKey(val articleId: String, val openedAt: Long)
/** Clé naturelle d'une tentative d'extraction (voir [PressDao.extractKeys]). */
data class ExtractKey(val articleId: String, val createdAt: Long)

/** Corps d'un article extrait (voir [PressDao.extractedContentOf]). */
data class ArticleContent(val id: String, val content: String?)

/** Identifiant d'article avec la taille de son HTML (voir [PressDao.articleHtmlSizesOfFeed]). */
data class ArticleHtmlSize(val id: String, val size: Int = 0)

/** Drapeaux locaux d'un article déjà en base, relus avant réinsertion (voir [PressDao.flagsOf]). */
data class ArticleFlags(
    val id: String,
    val starred: Boolean,
    val laterSaved: Boolean,
    /** Service dont le tableau porte l'article (voir [ArticleEntity.laterProvider]). */
    val laterProvider: String = "",
    val imageCached: Boolean,
    /** État lu/non-lu et date de lecture : locaux pour un flux RSS sans compte (voir [mergeIncomingArticle]). */
    val unread: Boolean = true,
    val readAt: Long? = null,
    /**
     * Miniature connue de l'article : elle est conservée quand la nouvelle version n'en porte
     * pas (le champ « visual » de Feedly ne revient pas sur les entrées anciennes) — sans quoi
     * la vignette disparaissait de la liste à chaque synchronisation.
     */
    val imageUrl: String? = null,
    /** Titre du flux enregistré avec l'article : conservé si la nouvelle version n'en porte pas. */
    val feedTitle: String = "",
    /** Article complet déjà extrait (Readability) : son HTML est repris tel quel. */
    val fullFetched: Boolean = false,
    val content: String? = null,
    /** Surbrillance des règles, conservée à travers la resynchronisation (recalculée ensuite). */
    val highlighted: Boolean = false,
    val sourceAccount: String = "",
    /** Date de publication, ou de première synchronisation pour une entrée sans date. */
    val published: Long = 0L
)

/**
 * État lu d'un article pour la réconciliation distante (voir [PressDao.unreadStatesOfProvider])
 * avec sa date de publication : au-delà de la fenêtre d'auto-lecture du service, l'état
 * distant ne doit plus l'arbitrer.
 */
data class ReconcileState(val id: String, val unread: Boolean, val published: Long = 0L)
/** Flux d'articles connus (file de sync à l'unité, voir `markArticlesRead`). */
data class ArticleFeed(val id: String, val feedId: String, val sourceAccount: String = "")

/**
 * Plafond du HTML gardé par article (corps du flux ou extraction Readability), en caractères.
 *
 * Android lit les résultats SQLite par fenêtre de curseur d'environ 2 Mo : une **seule** ligne
 * plus grosse que la fenêtre ne peut pas être relue, et la requête entière échoue —
 * « Couldn't read row 54, col 0 from CursorWindow », constaté sur un téléphone avec la liste des
 * articles (`streamFlow`). Une page extraite peut pourtant peser jusqu'à 8 Mo
 * (`Readability.MAX_PAGE_BYTES`), et un flux livrer un corps énorme. 300 000 caractères tiennent
 * largement sous la fenêtre avec l'extrait (`summary`), et couvrent un très long article.
 */
const val MAX_ARTICLE_HTML = 300_000

/** Coupe un HTML d'article au plafond [MAX_ARTICLE_HTML] (null et textes courts inchangés). */
fun capArticleHtml(html: String?): String? =
    if (html == null || html.length <= MAX_ARTICLE_HTML) html else html.substring(0, MAX_ARTICLE_HTML)

/**
 * Colonnes d'une **liste** d'articles : toutes, sauf les deux HTML, rendus vides.
 *
 * Une liste ne les affiche jamais — l'écran article relit la ligne par son identifiant —, mais
 * une page de 200 articles les portait, et quelques lignes longues suffisaient à remplir la
 * fenêtre de curseur d'Android (~2 Mo) : la ligne qui ne tenait plus était illisible et
 * l'application se fermait en retirant un vieux favori (« Couldn't read row 54, col 0 »). Le
 * plafond de [MAX_ARTICLE_HTML] borne la taille d'**une** ligne, pas celle d'une page.
 */
internal const val ARTICLE_LIST_COLUMNS =
    "id, feedId, title, author, url, '' AS summary, '' AS content, imageUrl, published, " +
        "unread, starred, laterSaved, fullFetched, imageCached, titleHash, readAt, feedTitle, laterProvider, highlighted, sourceAccount"

/**
 * Index de recherche FTS4, **à contenu externe** (les textes ne sont pas dupliqués : l'index
 * renvoie le `rowid` de `articles`). Il n'est pas une entité Room (table virtuelle + triggers,
 * DDL posé ici) ; les requêtes passent par `@RawQuery`.
 *
 * Les triggers sont **BEFORE** pour les mises à jour et suppressions : l'index externe a besoin
 * des anciennes valeurs pour retirer ses termes, et la ligne de `articles` est encore celle
 * d'avant à ce moment. Un `INSERT OR REPLACE` (upsert) ne déclenche pas le trigger de
 * suppression : le dépôt retire donc les lignes d'index avant de réinsérer (voir `storeArticles`).
 */
private const val FTS_CREATE =
    "CREATE VIRTUAL TABLE IF NOT EXISTS `article_fts` USING fts4(" +
        "title, author, summary, content, content='articles', tokenize=unicode61)"

private val FTS_TRIGGERS = listOf(
    "CREATE TRIGGER IF NOT EXISTS `article_fts_ai` AFTER INSERT ON `articles` BEGIN " +
        "INSERT INTO `article_fts`(docid, title, author, summary, content) " +
        "VALUES (new.rowid, new.title, new.author, new.summary, new.content); END",
    "CREATE TRIGGER IF NOT EXISTS `article_fts_ad` BEFORE DELETE ON `articles` BEGIN " +
        "DELETE FROM `article_fts` WHERE docid = old.rowid; END",
    "CREATE TRIGGER IF NOT EXISTS `article_fts_au` BEFORE UPDATE OF title, author, summary, content ON `articles` BEGIN " +
        "DELETE FROM `article_fts` WHERE docid = old.rowid; " +
        "INSERT INTO `article_fts`(docid, title, author, summary, content) " +
        "VALUES (new.rowid, new.title, new.author, new.summary, new.content); END"
)

/** Installe l'index de recherche sur une base neuve (vide) ou migrée ([populate] = remplir). */
fun createArticleFts(db: SupportSQLiteDatabase, populate: Boolean) {
    db.execSQL(FTS_CREATE)
    FTS_TRIGGERS.forEach { db.execSQL(it) }
    // `rebuild` relit la table de contenu : c'est la commande prévue pour un index externe (une
    // insertion colonne par colonne laisserait l'index croire à des valeurs propres).
    if (populate) db.execSQL("INSERT INTO `article_fts`(article_fts) VALUES('rebuild')")
}

/** Callback de création : Room ne connaît pas `article_fts` (table virtuelle brute). */
val ARTICLE_FTS_CALLBACK = object : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        createArticleFts(db, populate = false)
    }
}

@Database(
    entities = [CategoryEntity::class, SubscriptionEntity::class, ArticleEntity::class, SyncActionEntity::class, ReadingEventEntity::class, ExtractEventEntity::class],
    version = 13, exportSchema = true
)
abstract class PressDatabase : RoomDatabase() {
    abstract fun dao(): PressDao

    companion object {
        /** v1 → v2 : table de suivi des extractions Readability (aucune donnée existante perdue). */
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `extract_events` (" +
                        "`rowId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`articleId` TEXT NOT NULL, `feedId` TEXT NOT NULL, " +
                        "`ok` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_extract_events_createdAt` ON `extract_events` (`createdAt`)")
            }
        }

        /**
         * v2 → v3 : marquage « Read later » des comptes, distinct de l'étoile PressIA. Les articles
         * déjà enregistrés restent intacts, la colonne simplement vaut 0 par défaut.
         */
        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `articles` ADD COLUMN `laterSaved` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_articles_laterSaved` ON `articles` (`laterSaved`)")
            }
        }

        /**
         * v3 → v4 : ordre d'affichage des dossiers et des flux.
         *
         * Les colonnes valent 0 par défaut, ce qui reproduit exactement l'ordre antérieur (tri par
         * libellé puis par titre) : personne ne voit ses dossiers changer de place au mise à jour.
         * L'ordre saisi par l'utilisateur s'écrit ensuite par-dessus.
         */
        val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `categories` ADD COLUMN `sortOrder` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `subscriptions` ADD COLUMN `sortOrder` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * v4 → v5 : index couvrant pour les miniatures en attente (`imageCached`, `published`,
         * `imageUrl`). La requête ne lit plus que l'index — étroit — au lieu de balayer la table
         * et ses gros contenus HTML. Aucune donnée touchée.
         */
        val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_articles_imageCached_published_imageUrl` ON `articles` (`imageCached`, `published`, `imageUrl`)")
            }
        }

        /**
         * v5 → v6 : titre du flux recopié dans l'article (`feedTitle`). Les listes affichent la
         * source à partir de `subscriptions` ; quand un flux est supprimé, ses favoris perdaient
         * leur provenance. La colonne est remplie d'après les abonnements connus, pour que les
         * articles déjà en base en profitent aussi.
         */
        val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `articles` ADD COLUMN `feedTitle` TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "UPDATE `articles` SET `feedTitle` = COALESCE(" +
                        "(SELECT `title` FROM `subscriptions` s WHERE s.`id` = `articles`.`feedId`), '') " +
                        "WHERE `feedTitle` = ''"
                )
            }
        }

        /**
         * v6 → v7 : index des statistiques. « Passés en lu sans ouvrir » cherche, pour chaque
         * article lu, un évènement de lecture portant son identifiant : sans ces index, la
         * sous-requête balayait toute la table une fois par article.
         */
        val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_articles_readAt` ON `articles` (`readAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reading_events_articleId` ON `reading_events` (`articleId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reading_events_openedAt` ON `reading_events` (`openedAt`)")
            }
        }

        /**
         * v7 → v8 : plafonne le HTML déjà en base. Les limites s'appliquent désormais à
         * l'écriture ([capArticleHtml]), mais un corps enregistré avant peut dépasser la fenêtre
         * de curseur d'Android et faire planter n'importe quelle liste d'articles. La coupe est
         * faite une fois ; un article extrait repassera par Readability (plafonné lui aussi) à sa
         * prochaine ouverture.
         */
        val MIGRATION_7_8 = object : androidx.room.migration.Migration(7, 8) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "UPDATE articles SET content = substr(content, 1, $MAX_ARTICLE_HTML), " +
                        "fullFetched = 0 WHERE length(content) > $MAX_ARTICLE_HTML"
                )
                db.execSQL(
                    "UPDATE articles SET summary = substr(summary, 1, $MAX_ARTICLE_HTML) " +
                        "WHERE length(summary) > $MAX_ARTICLE_HTML"
                )
            }
        }
        /**
         * v8 → v9 : provenance du tableau « Read later » (Feedly ou Inoreader), pour que le
         * filtre des Favoris puisse montrer l'un sans l'autre. Les lignes existantes gardent
         * une provenance vide : la synchronisation suivante la repose en réimportant chaque
         * tableau (rien n'est perdu, elles restent visibles dans « Tous les favoris »).
         */
        val MIGRATION_8_9 = object : androidx.room.migration.Migration(8, 9) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `articles` ADD COLUMN `laterProvider` TEXT NOT NULL DEFAULT ''")
            }
        }
        /**
         * v9 → v10 : index manquants. La file de synchronisation était balayée en entier à chaque
         * lecture (filtre `kind`, tri `createdAt`) et le nettoyage des miniatures
         * (`DISTINCT imageUrl`) relisait toute la table, colonne `content` comprise, faute d'un
         * index sur `imageUrl` que l'index composite ne remplace pas.
         */
        val MIGRATION_9_10 = object : androidx.room.migration.Migration(9, 10) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_articles_imageUrl` ON `articles` (`imageUrl`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_queue_createdAt` ON `sync_queue` (`createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_queue_kind` ON `sync_queue` (`kind`)")
            }
        }

        /**
         * v10 → v11 : index de recherche FTS4 (à contenu externe) sur titre, auteur, résumé et
         * corps. La recherche `LIKE '%…%'` scannait le HTML de tous les articles ; l'index est
         * rempli une fois ici, puis tenu par les triggers (voir `createArticleFts`).
         */
        val MIGRATION_10_11 = object : androidx.room.migration.Migration(10, 11) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                createArticleFts(db, populate = true)
            }
        }

        /** v11 → v12 : surbrillance des articles visés par une règle de recherche. */
        val MIGRATION_11_12 = object : androidx.room.migration.Migration(11, 12) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `articles` ADD COLUMN `highlighted` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** v12 -> v13 : suivi des comptes d'un flux partage (followers), compte d'origine de
         *  l'article (sourceAccount) et route de compte explicite dans la file (accountId). */
        val MIGRATION_12_13 = object : androidx.room.migration.Migration(12, 13) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `subscriptions` ADD COLUMN `followers` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `articles` ADD COLUMN `sourceAccount` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `sync_queue` ADD COLUMN `accountId` TEXT")
            }
        }

        /** Toutes les migrations dans l'ordre, pour l'ouverture et les tests de migration. */
        val ALL_MIGRATIONS: Array<androidx.room.migration.Migration> = arrayOf(
            MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6,
            MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11,
            MIGRATION_11_12, MIGRATION_12_13
        )
    }
}
