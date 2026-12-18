// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data.remote

import com.pressia.BuildConfig
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import okhttp3.MediaType.Companion.toMediaType
import java.util.concurrent.TimeUnit

// ---------- Feedly Cloud API (v3, niveau gratuit suffisant : categories/subscriptions/streams/markers) ----------
@Serializable data class FeedlyCategory(val id: String, val label: String)
@Serializable data class FeedlySubscription(val id: String, val title: String? = null, val website: String? = null, val categories: List<FeedlyCategory> = emptyList(), val iconUrl: String? = null)
/**
 * Abonnement envoyé au serveur (`POST /v3/subscriptions` sert à la fois à s'abonner et à
 * modifier) : `categories` **remplace** l'ensemble des dossiers du flux, vide = sans dossier.
 */
@Serializable data class FeedlySubscriptionUpdate(
    val id: String,
    val title: String? = null,
    val categories: List<FeedlyCategory> = emptyList()
)
@Serializable data class FeedlyEntryOrigin(val streamId: String? = null, val title: String? = null, val htmlUrl: String? = null)
@Serializable data class FeedlyContent(val content: String? = null, val direction: String? = null)
@Serializable data class FeedlyEntry(
    val id: String,
    val title: String? = null,
    val author: String? = null,
    val origin: FeedlyEntryOrigin? = null,
    val content: FeedlyContent? = null,
    val summary: FeedlyContent? = null,
    val alternate: List<FeedlyAlternate> = emptyList(),
    val visual: FeedlyVisual? = null,
    val published: Long = 0L,
    val unread: Boolean = true,
    val tags: List<FeedlyTag> = emptyList()
)
@Serializable data class FeedlyAlternate(val href: String? = null, val type: String? = null)
@Serializable data class FeedlyVisual(val url: String? = null)
@Serializable data class FeedlyTag(val id: String, val label: String? = null)
@Serializable data class FeedlyStream(val id: String, val items: List<FeedlyEntry> = emptyList(), val continuation: String? = null)
/** IDs seuls d'un flux : ~20x moins de données que le contenu, suffit à la réconciliation. */
@Serializable data class FeedlyIdList(val ids: List<String> = emptyList(), val continuation: String? = null)
/** Compteurs de non-lus : 1 appel léger, détecteur de changement pour la réconciliation. */
@Serializable data class FeedlyUnreadCount(val id: String = "", val count: Int = 0)
@Serializable data class FeedlyUnreadCounts(val unreadcounts: List<FeedlyUnreadCount> = emptyList())
/**
 * Événements de lecture du compte (`GET /v3/markers/reads`) : le delta que Feedly expose
 * pour synchroniser l'état lu/non-lu sans énumérer tous les non-lus.
 *
 * `entries` = entrées marquées **lues** depuis `newerThan` ; `unread` = entrées **gardées
 * non lues** ; `feeds` = flux marqués lus, avec la date du marqueur (`asOf`) ; `updated` =
 * date du dernier événement (repère du prochain appel).
 */
@Serializable data class FeedlyReadMarks(
    val entries: List<String> = emptyList(),
    val unread: List<String> = emptyList(),
    val feeds: List<FeedlyReadMarkFeed> = emptyList(),
    val updated: Long = 0L
)
@Serializable data class FeedlyReadMarkFeed(val id: String = "", val asOf: Long = 0L)
@Serializable data class FeedlyMarkers(val action: String, val type: String, val entryIds: List<String>? = null)
@Serializable data class FeedlyProfile(
    val id: String? = null,
    val userName: String? = null,
    val email: String? = null,
    @SerialName("login_name") val loginName: String? = null,
    val picture: String? = null
)

interface FeedlyService {
    @GET("categories")
    suspend fun categories(@Header("Authorization") h: String): List<FeedlyCategory>
    @GET("subscriptions")
    suspend fun subscriptions(@Header("Authorization") h: String): List<FeedlySubscription>
    /** Abonnement ou modification : c'est aussi le chemin d'un déplacement de dossier (voir [FeedlySubscriptionUpdate]). */
    @POST("subscriptions")
    suspend fun updateSubscription(@Header("Authorization") h: String, @Body b: FeedlySubscriptionUpdate)
    /**
     * Désabonnement. Le chemin porte l'identifiant du flux (`feed/<url>`), dont les barres
     * doivent être encodées : `@Path` s'en charge, ne pas le déclarer `encoded`.
     */
    @DELETE("subscriptions/{id}")
    suspend fun deleteSubscription(@Header("Authorization") h: String, @Path("id") id: String)
    /**
     * Renomme un dossier. C'est la seule écriture de dossier que Feedly accepte :
     * `POST /v3/categories/<id>` répond 200 et **garde l'identifiant** (vérifié en direct).
     * Le chemin porte des barres, encodées par Retrofit.
     */
    @POST("categories/{id}")
    suspend fun updateCategory(@Header("Authorization") h: String, @Path("id") id: String, @Body b: FeedlyCategory)
    /** Supprime un dossier ; les flux qu'il contenait repassent sans dossier (vérifié en direct). */
    @DELETE("categories/{id}")
    suspend fun deleteCategory(@Header("Authorization") h: String, @Path("id") id: String)
    /**
     * Préférences du compte. C'est là que Feedly range l'ordre de ses dossiers
     * (`categoriesOrderingId`, tableau JSON d'identifiants) : `/v3/categories` n'a pas de rang et
     * `POST /v3/categories/<id>` ignore les champs d'ordre (vérifié en direct). Le corps est une
     * **table** `{"clé": valeur}` — la forme `{"name":…,"value":…}` répond 200 sans rien écrire,
     * elle crée deux préférences nommées « name » et « value » (vérifié). La réponse est un objet
     * JSON qu'on n'utilise pas : `ResponseBody`, jamais `Unit` (le convertisseur le refuserait).
     */
    @POST("preferences")
    suspend fun preferences(
        @Header("Authorization") h: String,
        @Body b: Map<String, String>
    ): ResponseBody
    /** Profil du compte connecté (nom / e-mail affichés dans l'écran Comptes). */
    @GET("profile")
    suspend fun profile(@Header("Authorization") h: String): FeedlyProfile
    /**
     * Flux d'articles. Feedly n'expose que la forme `streams/contents?streamId=…` : la variante
     * `streams/{id}/contents` répond 404 sur le niveau gratuit de l'API v3.
     */
    @GET("streams/contents")
    suspend fun stream(
        @Header("Authorization") h: String,
        @Query("streamId") streamId: String,
        @Query("count") count: Int = 100,
        @Query("ranked") ranked: String = "newest",
        @Query("unreadOnly") unreadOnly: Boolean = false,
        @Query("continuation") cont: String? = null,
        // Articles plus récents que ce timestamp (ms) : null = sans filtre.
        @Query("newerThan") newerThan: Long? = null
    ): FeedlyStream
    /**
     * IDs seuls (`streams/ids?streamId=…`, forme query comme `contents`, compatible niveau
     * gratuit — avec repli sur `contents` en cas de refus, voir `unreadIds`).
     */
    @GET("streams/ids")
    suspend fun streamIds(
        @Header("Authorization") h: String,
        @Query("streamId") streamId: String,
        @Query("count") count: Int = 250,
        @Query("unreadOnly") unreadOnly: Boolean = false,
        @Query("continuation") cont: String? = null,
        /** Borne basse (ms) : sans elle, la réconciliation énumère tout le backlog. */
        @Query("newerThan") newerThan: Long? = null
    ): FeedlyIdList
    /** Total des non-lus du compte, en un appel. */
    @GET("markers/counts")
    suspend fun unreadCounts(@Header("Authorization") h: String): FeedlyUnreadCounts
    /**
     * Événements de lecture depuis [newerThan] (le serveur prend 30 jours à défaut) : la
     * voie légère de la réconciliation — un appel au lieu d'énumérer tous les non-lus.
     */
    @GET("markers/reads")
    suspend fun readMarks(
        @Header("Authorization") h: String,
        @Query("newerThan") newerThan: Long?
    ): FeedlyReadMarks
    @POST("markers")
    suspend fun markers(@Header("Authorization") h: String, @Body b: FeedlyMarkers)

    companion object {
        fun create(): FeedlyService {
            val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
            val builder = OkHttpClient.Builder()
                // Plafond **total** de l'appel : un serveur qui débite sa réponse par petits
                // paquets ne déclenche jamais le délai de lecture, et la synchro restait alors
                // bloquée, verrou tenu, jusqu'au redémarrage.
                .callTimeout(60, TimeUnit.SECONDS)
            // Journal d'URL **en debug seulement** : en release, chaque appel écrivait dans
            // logcat l'URL complète (identifiants de flux, streamId=user/<uid>/…), lisible par
            // toute application ayant READ_LOGS sur les anciens Android.
            if (BuildConfig.DEBUG) {
                builder.addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
            }
            val client = builder.build()
            return Retrofit.Builder().baseUrl("https://cloud.feedly.com/v3/")
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build().create(FeedlyService::class.java)
        }
    }
}

// ---------- Inoreader API (compatible Google Reader : /reader/api/0/...) ----------
/**
 * API Inoreader. L'authentification est portée par [headers] : `Authorization:
 * GoogleLogin auth=…` pour un jeton OAuth, `Cookie: al=…; ssid=…` pour une session web
 * capturée dans une WebView (mécanisme de l'extension officielle). Les deux formes
 * cohabitent sur les mêmes endpoints — c'est ce qui permet de garder un seul client.
 */
interface InoreaderService {
    @GET("reader/api/0/subscription/list")
    suspend fun subs(@HeaderMap h: Map<String, String>, @Query("output") o: String = "json"): InoreaderSubList
    @GET("reader/api/0/tag/list")
    suspend fun tags(@HeaderMap h: Map<String, String>, @Query("output") o: String = "json"): InoreaderTagList
    @GET("reader/api/0/stream/contents/{stream}")
    suspend fun stream(
        @HeaderMap h: Map<String, String>,
        @Path(value = "stream", encoded = true) stream: String,
        @Query("n") n: Int = 100,
        @Query("c") cont: String? = null,
        @Query("output") o: String = "json",
        /** État à exclure (ex. `user/-/state/com.google/read` = non-lus seuls). */
        @Query("xt") xt: String? = null
    ): InoreaderStream
    // Réponse texte (« OK »), pas du JSON : `Unit` laisse Retrofit la consommer tel quel.
    // Déclarée `String`, elle passait par le convertisseur kotlinx et levait une
    // JsonDecodingException — la ligne restait dans la file alors que le serveur avait
    // bien marqué l'article (constaté en direct sur une session cookie).
    //
    // `i` est **répétable** (l'API accepte une liste d'identifiants, courts ou `tag:…`) : un
    // lot de la file part en un appel. Vérifié en direct : 20 identifiants, `a` puis `r` →
    // compteur 20 → 0 → 20.
    @FormUrlEncoded @POST("reader/api/0/edit-tag")
    suspend fun editTag(
        @HeaderMap h: Map<String, String>,
        @Field("i") itemIds: List<String>,
        @Field("a") add: String? = null,
        @Field("r") remove: String? = null,
        @Field("T") token: String
    )
    /** Jeton CSRF : texte nu, d'où `ResponseBody` (le convertisseur JSON le refuserait). */
    @GET("reader/api/0/token")
    suspend fun token(@HeaderMap h: Map<String, String>): ResponseBody
    /**
     * Édition d'un abonnement : `ac` est l'action (« edit » ne touche ni au titre ni aux
     * articles), `a` ajoute le flux à un dossier et `r` l'en retire — identifiants de dossier du
     * compte. Réponse texte (« OK »), donc `Unit` comme [editTag].
     */
    @FormUrlEncoded @POST("reader/api/0/subscription/edit")
    suspend fun editSubscription(
        @HeaderMap h: Map<String, String>,
        @Field("s") stream: String,
        @Field("T") token: String,
        @Field("ac") action: String = "edit",
        @Field("a") add: String? = null,
        @Field("r") remove: String? = null
    )
    /**
     * Abonnement rapide (`subscription/quickadd`) : le serveur résout l'adresse et rend le flux
     * (`streamId`), ou `numResults = 0` quand ce n'est pas un flux. Réponse **JSON**, pas
     * « OK » : c'est ce qui permet de refuser un ajout sans objet au lieu de laisser en base
     * un flux fantôme que la synchronisation suivante effacerait.
     */
    @FormUrlEncoded @POST("reader/api/0/subscription/quickadd")
    suspend fun quickAdd(
        @HeaderMap h: Map<String, String>,
        @Field("quickadd") feed: String,
        @Field("T") token: String
    ): InoreaderQuickAdd
    /** Profil du compte connecté. */
    @GET("reader/api/0/user-info")
    suspend fun userInfo(@HeaderMap h: Map<String, String>): InoreaderUserInfo
    /** Compteurs de non-lus : 1 appel léger, détecteur de changement pour la réconciliation. */
    @GET("reader/api/0/unread-count")
    suspend fun unreadCount(
        @HeaderMap h: Map<String, String>,
        @Query("output") o: String = "json",
        @Query("all") all: Boolean = true
    ): InoreaderUnreadCounts
    /**
     * IDs seuls d'un flux (`stream/items/ids`) : détecteur de changement pour le tableau
     * « Starred », pendant léger de `stream/contents` (mêmes paramètres de fenêtre), et
     * énumération des non-lus (`xt` = étiquette lue) pour le marquage de masse réversible.
     */
    @GET("reader/api/0/stream/items/ids")
    suspend fun itemsIds(
        @HeaderMap h: Map<String, String>,
        @Query("s") stream: String,
        @Query("n") n: Int = 200,
        @Query("c") cont: String? = null,
        @Query("output") o: String = "json",
        @Query("xt") xt: String? = null
    ): InoreaderIdList

    companion object {
        /**
         * Service de l'API Google Reader.
         *
         * [baseUrl] est le serveur : celui d'Inoreader par défaut, celui d'un FreshRSS
         * (`https://freshrss.exemple.org/api/greader.php/`) pour ce fournisseur — l'API est la
         * même, seule l'adresse change.
         *
         * [appAuth] ajoute l'authentification **applicative** d'Inoreader (`AppId`/`AppKey`) :
         * elle n'a pas de sens chez FreshRSS, où l'utilisateur est seul maître de son serveur.
         */
        fun create(
            baseUrl: String = "https://www.inoreader.com/",
            appAuth: Boolean = true
        ): InoreaderService {
            val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
            val allowedHost = runCatching { java.net.URI(baseUrl).host }.getOrNull()
            val client = OkHttpClient.Builder()
                // Plafond total, comme Feedly : une réponse qui n'en finit pas ne doit pas tenir
                // la synchro (et son verrou) indéfiniment.
                .callTimeout(60, TimeUnit.SECONDS)
                // Le cookie de session voyage dans un en-tête manuel : ne jamais le suivre vers
                // un autre hôte si l'API répond une redirection.
                .addNetworkInterceptor { chain ->
                    val req = chain.request()
                    if (req.header("Cookie") != null && allowedHost != null && req.url.host != allowedHost) {
                        chain.proceed(req.newBuilder().removeHeader("Cookie").build())
                    } else chain.proceed(req)
                }
                // Authentification applicative Inoreader : exigée sur *chaque* appel, à côté
                // de l'authentification utilisateur (en-tête `Authorization`). Sans elle,
                // l'API répond 403 (« You are not sending the correct AppID and/or
                // AppSecret ») — c'est aussi ce que fait l'extension officielle du
                // navigateur, qui passe les mêmes valeurs en paramètre d'URL parce
                // qu'elle ne maîtrise pas les en-têtes.
                .addInterceptor { chain ->
                    val builder = chain.request().newBuilder()
                    val id = InoreaderAppAuth.appId.trim()
                    val key = InoreaderAppAuth.appKey.trim()
                    // En-têtes omis quand les identifiants manquent : une application sans
                    // identifiant enregistré ne peut de toute façon pas passer
                    // l'authentification applicative, et Inoreader répond 403 dans les
                    // deux cas — autant ne pas envoyer un en-tête vide.
                    if (appAuth && id.isNotEmpty() && key.isNotEmpty()) {
                        builder.header("AppId", id)
                        builder.header("AppKey", key)
                    }
                    chain.proceed(builder.build())
                }
                .build()
            return Retrofit.Builder().baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build().create(InoreaderService::class.java)
        }
    }
}

/**
 * Identifiants d'application Inoreader (`AppId` / `AppKey`), injectés en en-tête sur
 * chaque appel d'API.
 *
 * Ils viennent de `local.properties` (donc de `BuildConfig`) et peuvent être
 * redéfinis par l'utilisateur dans les Réglages : d'où un détenteur mis à jour à chaud
 * plutôt qu'un en-tête figé à la construction du client Retrofit.
 */
object InoreaderAppAuth {
    @Volatile var appId: String = BuildConfig.INOREADER_APP_ID
    @Volatile var appKey: String = BuildConfig.INOREADER_APP_KEY
}

@Serializable data class InoreaderSub(val id: String, val title: String, val url: String? = null, val htmlUrl: String? = null, val categories: List<InoreaderCat> = emptyList(), val iconUrl: String? = null)
@Serializable data class InoreaderCat(val id: String, val label: String)
@Serializable data class InoreaderSubList(val subscriptions: List<InoreaderSub> = emptyList())
@Serializable data class InoreaderQuickAdd(
    val query: String? = null,
    val numResults: Int = 0,
    val streamId: String? = null,
    val error: String? = null
)
@Serializable data class InoreaderUserInfo(val userName: String? = null, val userEmail: String? = null, val userId: String? = null)
@Serializable data class InoreaderTagList(val tags: List<InoreaderTag> = emptyList())
@Serializable data class InoreaderTag(val id: String, val label: String? = null)
@Serializable data class InoreaderItem(
    val id: String,
    val title: String? = null,
    val author: String? = null,
    val canonical: List<InoreaderLink> = emptyList(),
    val alternate: List<InoreaderLink> = emptyList(),
    val summary: InoreaderContent? = null,
    val content: InoreaderContent? = null,
    val published: Long = 0L,
    val origin: InoreaderOrigin? = null,
    val categories: List<String> = emptyList()
)
@Serializable data class InoreaderLink(val href: String? = null)
@Serializable data class InoreaderContent(val content: String? = null, val direction: String? = null)
@Serializable data class InoreaderOrigin(val streamId: String? = null, val title: String? = null, val htmlUrl: String? = null)
@Serializable data class InoreaderStream(val id: String? = null, val items: List<InoreaderItem> = emptyList(), val continuation: String? = null)
@Serializable data class InoreaderIdRef(val id: String)
@Serializable data class InoreaderIdList(val itemRefs: List<InoreaderIdRef> = emptyList(), val continuation: String? = null)
@Serializable data class InoreaderUnreadItem(val id: String = "", val count: Int = 0)
@Serializable data class InoreaderUnreadCounts(val unreadcounts: List<InoreaderUnreadItem> = emptyList())

// ---------- Miniflux REST API (/v1/) ----------
@Serializable data class MinifluxUser(val id: Long = 0, val username: String = "")
@Serializable data class MinifluxCategory(val id: Long = 0, val title: String = "")
@Serializable data class MinifluxCategoryUpdate(
    val title: String? = null,
    @SerialName("hide_globally") val hideGlobally: Boolean? = null
)
@Serializable data class MinifluxFeed(
    val id: Long = 0,
    val title: String? = null,
    @SerialName("feed_url") val feedUrl: String? = null,
    @SerialName("site_url") val siteUrl: String? = null,
    val category: MinifluxCategory? = null
)
@Serializable data class MinifluxFeedUpdate(
    val title: String? = null,
    @SerialName("category_id") val categoryId: Long? = null
)
@Serializable data class MinifluxFeedCreate(
    @SerialName("feed_url") val feedUrl: String,
    @SerialName("category_id") val categoryId: Long? = null
)
@Serializable data class MinifluxFeedCreated(@SerialName("feed_id") val feedId: Long = 0)
@Serializable data class MinifluxCounters(
    val reads: Map<String, Int> = emptyMap(),
    val unreads: Map<String, Int> = emptyMap()
)
@Serializable data class MinifluxEnclosure(
    val url: String = "",
    @SerialName("mime_type") val mimeType: String = ""
)
@Serializable data class MinifluxEntryFeed(
    val id: Long = 0,
    val title: String? = null,
    @SerialName("feed_url") val feedUrl: String? = null
)
@Serializable data class MinifluxEntry(
    val id: Long = 0,
    @SerialName("feed_id") val feedId: Long = 0,
    val status: String = "unread",
    val title: String? = null,
    val url: String? = null,
    val content: String? = null,
    val author: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    val starred: Boolean = false,
    val enclosures: List<MinifluxEnclosure> = emptyList(),
    val feed: MinifluxEntryFeed? = null
)
@Serializable data class MinifluxEntries(
    val total: Int = 0,
    val entries: List<MinifluxEntry> = emptyList()
)
@Serializable data class MinifluxEntryIds(
    val total: Int = 0,
    @SerialName("entry_ids") val entryIds: List<Long> = emptyList()
)
@Serializable data class MinifluxEntriesUpdate(
    @SerialName("entry_ids") val entryIds: List<Long>,
    val status: String? = null,
    val starred: Boolean? = null
)

interface MinifluxService {
    @GET("me")
    suspend fun me(@Header("X-Auth-Token") token: String): MinifluxUser
    @GET("categories")
    suspend fun categories(@Header("X-Auth-Token") token: String): List<MinifluxCategory>
    @POST("categories")
    suspend fun createCategory(
        @Header("X-Auth-Token") token: String,
        @Body body: MinifluxCategoryUpdate
    ): MinifluxCategory
    @PUT("categories/{id}")
    suspend fun updateCategory(
        @Header("X-Auth-Token") token: String,
        @Path("id") id: Long,
        @Body body: MinifluxCategoryUpdate
    ): MinifluxCategory
    @DELETE("categories/{id}")
    suspend fun deleteCategory(@Header("X-Auth-Token") token: String, @Path("id") id: Long)
    @GET("feeds")
    suspend fun feeds(@Header("X-Auth-Token") token: String): List<MinifluxFeed>
    @POST("feeds")
    suspend fun createFeed(
        @Header("X-Auth-Token") token: String,
        @Body body: MinifluxFeedCreate
    ): MinifluxFeedCreated
    @PUT("feeds/{id}")
    suspend fun updateFeed(
        @Header("X-Auth-Token") token: String,
        @Path("id") id: Long,
        @Body body: MinifluxFeedUpdate
    ): MinifluxFeed
    @DELETE("feeds/{id}")
    suspend fun deleteFeed(@Header("X-Auth-Token") token: String, @Path("id") id: Long)
    @GET("feeds/counters")
    suspend fun counters(@Header("X-Auth-Token") token: String): MinifluxCounters
    @GET("entries")
    suspend fun entries(
        @Header("X-Auth-Token") token: String,
        @Query("status") status: String? = null,
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int? = null,
        @Query("order") order: String? = "published_at",
        @Query("direction") direction: String? = "desc",
        @Query("feed_id") feedId: Long? = null,
        @Query("category_id") categoryId: Long? = null,
        @Query("starred") starred: Boolean? = null,
        @Query("after") after: Long? = null
    ): MinifluxEntries
    @GET("entries/ids")
    suspend fun entryIds(
        @Header("X-Auth-Token") token: String,
        @Query("status") status: String? = null,
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int? = null,
        @Query("feed_id") feedId: Long? = null,
        @Query("category_id") categoryId: Long? = null,
        @Query("starred") starred: Boolean? = null
    ): MinifluxEntryIds
    @PUT("entries")
    suspend fun updateEntries(
        @Header("X-Auth-Token") token: String,
        @Body body: MinifluxEntriesUpdate
    )

    companion object {
        fun create(baseUrl: String): MinifluxService {
            val json = Json {
                ignoreUnknownKeys = true
                coerceInputValues = true
                explicitNulls = false
            }
            val client = OkHttpClient.Builder()
                .callTimeout(60, TimeUnit.SECONDS)
                .build()
            return Retrofit.Builder().baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build().create(MinifluxService::class.java)
        }
    }
}

// ---------- NewsBlur API (/reader/, /api/) ----------
@Serializable data class NewsBlurFeed(
    val id: Long = 0,
    @SerialName("feed_title") val feedTitle: String? = null,
    @SerialName("feed_address") val feedAddress: String? = null,
    @SerialName("feed_link") val feedLink: String? = null,
    @SerialName("favicon_url") val faviconUrl: String? = null,
    val ps: Int = 0,
    val nt: Int = 0,
    val ng: Int = 0,
    val active: Boolean = true
)
@Serializable data class NewsBlurFeeds(
    val feeds: Map<String, NewsBlurFeed> = emptyMap(),
    val folders: JsonElement? = null,
    @SerialName("user_id") val userId: Long? = null
)
@Serializable data class NewsBlurStory(
    val story_hash: String = "",
    @SerialName("story_feed_id") val feedId: Long? = null,
    @SerialName("story_title") val title: String? = null,
    @SerialName("story_content") val content: String? = null,
    @SerialName("story_original_content") val originalContent: String? = null,
    @SerialName("story_author") val author: String? = null,
    @SerialName("story_permalink") val permalink: String? = null,
    @SerialName("story_url") val storyUrl: String? = null,
    @SerialName("story_date") val date: String? = null,
    @SerialName("story_timestamp") val timestamp: Long? = null,
    val id: String? = null,
    @SerialName("read_status") val readStatus: Int? = null,
    @SerialName("feed_title") val feedTitle: String? = null,
    val starred: Boolean? = null
)
@Serializable data class NewsBlurStories(
    val stories: List<NewsBlurStory> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false
)
@Serializable data class NewsBlurStarred(
    val stories: List<NewsBlurStory> = emptyList(),
    val feeds: Map<String, NewsBlurFeed> = emptyMap()
)
@Serializable data class NewsBlurHashResponse(
    @SerialName("unread_feed_story_hashes") val unread: JsonElement? = null
)
@Serializable data class NewsBlurStarredHashes(
    @SerialName("starred_story_hashes") val hashes: JsonElement? = null
)
@Serializable data class NewsBlurAddedFeed(val id: Long? = null)
@Serializable data class NewsBlurAddResult(
    val code: Int = 0,
    val message: String? = null,
    val feed: NewsBlurAddedFeed? = null
)
@Serializable data class NewsBlurFolderResult(val code: Int = 0, val message: String? = null)

interface NewsBlurService {
    @GET("reader/feeds")
    suspend fun feeds(
        @Header("Cookie") cookie: String,
        @Query("include_favicons") includeFavicons: Boolean = false,
        @Query("update_counts") updateCounts: Boolean = true
    ): NewsBlurFeeds
    @GET("reader/feed/{id}")
    suspend fun feedStories(
        @Header("Cookie") cookie: String,
        @Path("id") feedId: Long,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100,
        @Query("order") order: String = "newest",
        @Query("read_filter") readFilter: String = "all",
        @Query("include_hidden") includeHidden: Boolean = true,
        @Query("include_story_content") includeContent: Boolean = true
    ): NewsBlurStories
    @FormUrlEncoded @POST("reader/river_stories")
    suspend fun riverStories(
        @Header("Cookie") cookie: String,
        @Field("feeds") feeds: List<Long>,
        @Field("page") page: Int = 1,
        @Field("limit") limit: Int = 100,
        @Field("order") order: String = "newest",
        @Field("read_filter") readFilter: String = "all",
        @Field("include_hidden") includeHidden: Boolean = true,
        @Field("include_story_content") includeContent: Boolean = true
    ): NewsBlurStories
    @GET("reader/starred_stories")
    suspend fun starredStories(
        @Header("Cookie") cookie: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100,
        @Query("order") order: String = "newest",
        @Query("read_filter") readFilter: String = "all"
    ): NewsBlurStarred
    @GET("reader/starred_story_hashes")
    suspend fun starredHashes(@Header("Cookie") cookie: String): NewsBlurStarredHashes
    @GET("reader/unread_story_hashes")
    suspend fun unreadHashes(@Header("Cookie") cookie: String): NewsBlurHashResponse
    @FormUrlEncoded @POST("reader/mark_story_hashes_as_read")
    suspend fun markHashesRead(
        @Header("Cookie") cookie: String,
        @Field("story_hash") hashes: List<String>
    ): ResponseBody
    @FormUrlEncoded @POST("reader/mark_story_hash_as_unread")
    suspend fun markHashUnread(
        @Header("Cookie") cookie: String,
        @Field("story_hash") hashes: List<String>
    ): ResponseBody
    @FormUrlEncoded @POST("reader/mark_story_hash_as_starred")
    suspend fun markStarred(
        @Header("Cookie") cookie: String,
        @Field("story_hash") hashes: List<String>
    ): ResponseBody
    @FormUrlEncoded @POST("reader/mark_story_hash_as_unstarred")
    suspend fun markUnstarred(
        @Header("Cookie") cookie: String,
        @Field("story_hash") hashes: List<String>
    ): ResponseBody
    @FormUrlEncoded @POST("reader/mark_feed_as_read")
    suspend fun markFeedsRead(
        @Header("Cookie") cookie: String,
        @Field("feed_id") feedIds: List<Long>,
        @Field("direction") direction: String = "older"
    ): ResponseBody
    @FormUrlEncoded @POST("reader/mark_all_as_read")
    suspend fun markAllRead(
        @Header("Cookie") cookie: String,
        @Field("days") days: Int = 0
    ): ResponseBody
    @FormUrlEncoded @POST("reader/move_feed_to_folder")
    suspend fun moveFeed(
        @Header("Cookie") cookie: String,
        @Field("feed_id") feedId: Long,
        @Field("in_folder") inFolder: String,
        @Field("to_folder") toFolder: String
    ): ResponseBody
    @FormUrlEncoded @POST("reader/rename_folder")
    suspend fun renameFolder(
        @Header("Cookie") cookie: String,
        @Field("folder_name") oldName: String,
        @Field("new_folder_name") newName: String,
        @Field("in_folder") inFolder: String = ""
    ): ResponseBody
    @FormUrlEncoded @POST("reader/delete_folder")
    suspend fun deleteFolder(
        @Header("Cookie") cookie: String,
        @Field("folder_name") folderName: String,
        @Field("in_folder") inFolder: String = ""
    ): ResponseBody
    @FormUrlEncoded @POST("reader/add_folder")
    suspend fun addFolder(
        @Header("Cookie") cookie: String,
        @Field("folder") folder: String
    ): NewsBlurFolderResult
    @FormUrlEncoded @POST("reader/add_url")
    suspend fun addUrl(
        @Header("Cookie") cookie: String,
        @Field("url") url: String
    ): NewsBlurAddResult
    @FormUrlEncoded @POST("reader/delete_feed")
    suspend fun deleteFeed(
        @Header("Cookie") cookie: String,
        @Field("feed_id") feedId: Long,
        @Field("in_folder") inFolder: String = ""
    ): ResponseBody

    companion object {
        fun create(): NewsBlurService {
            val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
            val builder = OkHttpClient.Builder()
                .callTimeout(60, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val req = chain.request().newBuilder()
                        .header("User-Agent", NEWSBLUR_USER_AGENT)
                        .build()
                    chain.proceed(req)
                }
            if (BuildConfig.DEBUG) {
                builder.addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
            }
            return Retrofit.Builder().baseUrl("https://www.newsblur.com/")
                .client(builder.build())
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build().create(NewsBlurService::class.java)
        }
    }
}
