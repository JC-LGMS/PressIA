// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data.remote

import android.content.Context
import com.pressia.R
import com.pressia.appString

import com.pressia.data.local.ArticleEntity
import com.pressia.data.exceedsCap
import com.pressia.data.readCapped
import com.pressia.ui.youtubeVideoId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Résultat d'une récupération : les articles trouvés, le titre du flux, et la raison d'un
 * échec éventuel.
 *
 * L'échec était muet : un flux qui répond 404 ou une URL malformée renvoyait une liste vide,
 * indiscernable d'un flux réellement vide. L'application annonçait alors « flux ajouté et
 * synchronisé » sans un seul article.
 *
 * [title] est le nom du flux tel que le serveur l'annonce : nom de la chaîne pour YouTube,
 * nom du site pour un flux classique. C'est lui qui doit être affiché à la place de l'URL.
 */
data class LocalFeedFetch(
    val feedId: String = "",
    val articles: List<ArticleEntity> = emptyList(),
    val title: String? = null,
    val error: String? = null
)

/**
 * Nettoie une URL de flux saisie à la main.
 *
 * Deux aléas de saisie sont corrigés :
 *  - les **caractères de contrôle** (NUL, retour chariot…) : invisibles à l'écran, ils sont
 *    encodés en `%00` par le client HTTP et le serveur répond alors 404 — le flux « se
 *    synchronise » sans un seul article, sans le moindre message d'erreur. Un NUL collé par le
 *    clavier suffit à casser le flux ;
 *  - le **schéma absent** : `www.exemple.fr/flux.xml` devient `https://www.exemple.fr/flux.xml`.
 *
 * Le schéma n'est ajouté que s'il manque vraiment (pas de `://` du tout) : une URL d'un autre
 * protocole (`ftp://…`) est laissée telle quelle, pour être refusée par [isSupportedFeedUrl].
 */
fun sanitizeFeedUrl(raw: String): String {
    val cleaned = raw.filter { it.code >= 0x20 && it.code != 0x7F }.trim()
    if (cleaned.isEmpty()) return ""
    if (cleaned.contains("://")) return cleaned
    if (cleaned.startsWith("//")) return "https:$cleaned"
    return "https://$cleaned"
}

/** Une URL de flux exploitable : `http` ou `https`, rien d'autre. */
fun isSupportedFeedUrl(url: String): Boolean =
    url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)

/**
 * Clé d'identité d'un flux local : la même adresse écrite autrement donne la même clé.
 *
 * Le schéma (`http://` / `https://`), le `www.` de tête, les barres finales et la **casse** ne
 * distinguent pas deux flux — un serveur qui sert son RSS en clair le sert aussi en TLS,
 * `www.exemple.fr` et `exemple.fr` mènent au même site, et `/feed` comme `/Feed` sont la même
 * page pour la très grande majorité des serveurs. Sert au refus des doublons ; le port et les
 * paramètres restent comparés, en minuscules eux aussi.
 */
fun feedUrlKey(url: String): String {
    // Un compte X/Twitter est le même flux qu'on colle son adresse, celle de twitter.com ou
    // celle d'un de ses tweets : la clé ramène tout à `x.com/<compte>`.
    xHandle(url)?.let { return "x.com/${it.lowercase()}" }
    val t = url.trim()
    val rest = if (t.contains("://")) t.substringAfter("://") else t
    val host = rest.substringBefore('/')
    val tail = rest.substringAfter('/', "")
    val bare = if (host.startsWith("www.", ignoreCase = true)) host.substring(4) else host
    return (if (tail.isEmpty()) bare else "$bare/$tail").trimEnd('/').lowercase()
}

/** Un flux proposé par la découverte d'une page : son adresse et le nom qu'elle lui donne. */
data class DiscoveredFeed(val url: String, val title: String)

/** Identifiant de la chaîne propriétaire d'une vidéo, lu dans la page mobile YouTube. */
private val YT_CHANNEL_ID = Regex(""""channelId"\s*:\s*"(UC[A-Za-z0-9_-]{22})"""")

fun youtubeChannelIdFromVideoPage(html: String): String? =
    YT_CHANNEL_ID.find(html)?.groupValues?.get(1)

fun youtubeChannelFeedUrl(channelId: String): String =
    "https://www.youtube.com/feeds/videos.xml?channel_id=$channelId"

private val DESC_URL = Regex("https?://[^\\s<>]+")
private val DESC_HASHTAG = Regex("(?<![\\p{L}\\p{N}_#])#[\\p{L}\\p{N}_]{2,}")
private val DESC_SEPARATOR = Regex("^[_\\-─═=]{3,}$")

/** Échappe le texte nu d'une description pour l'insérer dans le HTML affiché par l'article. */
private fun escapeDescription(s: String): String = buildString(s.length) {
    for (c in s) when (c) {
        '&' -> append("&amp;")
        '<' -> append("&lt;")
        '>' -> append("&gt;")
        '"' -> append("&quot;")
        else -> append(c)
    }
}

/** Texte hors URL : échappé, les hashtags pointant vers la page du hashtag sur YouTube. */
private fun linkifyHashtags(segment: String): String {
    val out = StringBuilder()
    var at = 0
    for (m in DESC_HASHTAG.findAll(segment)) {
        val tag = m.value
        val query = java.net.URLEncoder.encode(tag.drop(1).lowercase(), "UTF-8")
        out.append(escapeDescription(segment.substring(at, m.range.first)))
        out.append("<a href=\"https://www.youtube.com/hashtag/").append(query).append("\">")
            .append(escapeDescription(tag)).append("</a>")
        at = m.range.last + 1
    }
    out.append(escapeDescription(segment.substring(at)))
    return out.toString()
}

/** Une ligne de description, texte échappé, adresses web et hashtags cliquables. */
private fun linkifyDescriptionLine(line: String): String {
    val out = StringBuilder()
    var at = 0
    for (m in DESC_URL.findAll(line)) {
        var url = m.value.trimEnd('.', ',', ';', ':', '!', '?', '»', '…')
        if (url.endsWith(")") && url.count { it == '(' } < url.count { it == ')' }) url = url.dropLast(1)
        out.append(linkifyHashtags(line.substring(at, m.range.first)))
        out.append("<a href=\"").append(escapeDescription(url)).append("\">")
            .append(escapeDescription(url)).append("</a>")
        at = m.range.first + url.length
    }
    out.append(linkifyHashtags(line.substring(at)))
    return out.toString()
}

/**
 * Description d'une vidéo YouTube (`media:description`) mise en forme pour l'écran article.
 *
 * Le flux la livre en texte nu, retours à la ligne compris : le `text()` de Jsoup les écrasait
 * en un seul paragraphe, et tout le déroulé (sommaire, liens, sources) s'affichait d'un bloc.
 * Un bloc séparé par des lignes vides devient un paragraphe (ses lignes gardées par `<br>`), les
 * lignes de séparation restent une légende centrée, les adresses et hashtags sont cliquables et
 * une ligne d'intitulé isolée devient un intertitre.
 */
internal fun mediaDescriptionHtml(raw: String): String {
    val lines = raw.replace("\r\n", "\n").replace('\r', '\n').lines().map { it.trim() }
    val paragraphs = mutableListOf<String>()
    val block = mutableListOf<String>()
    fun isHeading(line: String): Boolean {
        if (line.startsWith("#") || line.length > 60 || line.last() in ".!?…") return false
        if (DESC_URL.containsMatchIn(line)) return false
        if (line.endsWith(":")) return true
        val letters = line.filter { it.isLetter() }
        if (letters.isNotEmpty() && letters.count { it.isUpperCase() } * 10 >= letters.length * 6) return true
        return line.any { it.isHighSurrogate() || it.code in 0x2600..0x27BF }
    }
    fun flush() {
        if (block.isEmpty()) return
        val heading = block.size == 1 && isHeading(block[0])
        paragraphs += if (heading) {
            "<h3>${linkifyDescriptionLine(block[0])}</h3>"
        } else {
            "<p>${block.joinToString("<br>") { linkifyDescriptionLine(it) }}</p>"
        }
        block.clear()
    }
    for (line in lines) {
        when {
            line.isEmpty() -> flush()
            // Les lignes de séparation restent visibles, en légende centrée et discrète.
            DESC_SEPARATOR.matches(line) -> {
                flush()
                paragraphs += "<figcaption>${escapeDescription(line)}</figcaption>"
            }
            else -> block += line
        }
    }
    flush()
    return paragraphs.joinToString("")
}

/**
 * Flux annoncés par une page HTML (`<link rel="alternate" type="application/rss+xml">`, et ses
 * variantes Atom et JSON Feed). C'est la déclaration standard : les navigateurs et les
 * agrégateurs s'en servent pour proposer le flux d'un site.
 *
 * Les adresses relatives sont résolues contre [pageUrl] (et contre `<base href>` s'il y en a un),
 * puis dédoublonnées par [feedUrlKey] : le même flux déclaré deux fois ne s'affiche qu'une fois.
 */
fun discoverFeedsInHtml(html: String, pageUrl: String): List<DiscoveredFeed> {
    val doc = Jsoup.parse(html, pageUrl)
    val seen = HashSet<String>()
    return doc.select("link[href]").mapNotNull { el ->
        val rel = el.attr("rel").lowercase().split(' ', '\t', '\n')
        if ("alternate" !in rel) return@mapNotNull null
        val type = el.attr("type").lowercase()
        if (!type.contains("rss") && !type.contains("atom") && !type.contains("feed+json")) {
            return@mapNotNull null
        }
        val href = el.absUrl("href").ifBlank { el.attr("href").trim() }
        if (!isSupportedFeedUrl(href) || !seen.add(feedUrlKey(href))) return@mapNotNull null
        DiscoveredFeed(href, el.attr("title").trim().ifBlank { href })
    }
}

/** Récupère directement un flux RSS/Atom — indépendant de tout cloud (ni Feedly Pro, ni quota). */
object LocalRssFetcher {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
        // Plafond total : un flux qui débite par petits paquets ne déclenchait jamais le délai
        // de lecture, et retenait toute la synchro locale.
        .callTimeout(90, java.util.concurrent.TimeUnit.SECONDS)
        .build()
    private const val UA = "Mozilla/5.0 (Linux; Android 14; PressIA) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"
    /** User-Agent strictement navigateur, exigé par le relais X (voir [fetchX]). */
    private const val X_UA = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36"

    /**
     * Plafond du corps d'un flux. Huit flux sont interrogés en parallèle : un serveur qui
     * répond une archive ou un flux sans fin (URL hostile, configuration cassée) faisait
     * gonfler la mémoire jusqu'à l'`OutOfMemoryError` en pleine synchronisation. Un vrai flux
     * tient largement sous cette taille ; au-delà, la récupération est un échec.
     */
    private const val MAX_FEED_BYTES = 5 * 1024 * 1024

    /** Motifs compilés une fois : ils servaient par entrée (un flux de 500 articles = 500 compilations). */
    private val IMG_SRC = Regex("<img[^>]+src=[\"']([^\"']+)")
    private val IMG_EXT = Regex("\\.(jpe?g|png|gif|webp|bmp|avif)(\\?|$)", RegexOption.IGNORE_CASE)
    private val XML_ENCODING = Regex("""encoding\s*=\s*["']([A-Za-z0-9._-]+)["']""")

    /**
     * [retryX404] : deux nouvelles tentatives sur un compte X qui répond 404. Réservé à l'ajout
     * d'un flux — le relais y répond parfois à tort ; les passes suivantes gardent une tentative
     * simple, pour ne pas multiplier les requêtes à chaque synchro.
     */
    suspend fun fetch(
        feedUrl: String,
        feedId: String,
        max: Int,
        retryX404: Boolean = false,
        ctx: Context? = null
    ): LocalFeedFetch = withContext(Dispatchers.IO) {
        // L'URL est nettoyée avant la requête : une URL enregistrée avec un caractère parasite
        // (NUL collé au clavier) reste ainsi exploitable, sans obliger l'utilisateur à la ressaisir.
        val url = sanitizeFeedUrl(feedUrl)
        if (url.isEmpty()) return@withContext LocalFeedFetch(feedId, error = ctx?.appString(R.string.local_url_empty) ?: "URL vide")
        if (!isSupportedFeedUrl(url)) return@withContext LocalFeedFetch(feedId, error = ctx?.appString(R.string.local_unsupported, url) ?: "protocole non supporté : $url")
        // Compte X/Twitter : pas de RSS, la timeline publique passe par le relais (XTimeline).
        xHandle(url)?.let { return@withContext fetchX(it, feedId, max, retryX404, ctx) }
        // Une URL enregistrée peut être invalide pour OkHttp (`https://`, hôte avec espace) :
        // construire la requête **hors** du try faisait remonter l'IllegalArgumentException et
        // abandonnait toute la synchro des flux locaux, à chaque passe.
        val req = try {
            Request.Builder().url(url).header("User-Agent", UA).build()
        } catch (_: IllegalArgumentException) {
            return@withContext LocalFeedFetch(feedId, error = ctx?.appString(R.string.local_url_invalid, url) ?: "URL invalide : $url")
        }
        var error: String? = null
        // Un serveur qui répond 500 ou 429 (YouTube le fait régulièrement) n'a pas de réponse
        // définitive : on retente une fois. Un 404, lui, veut dire que l'URL est fausse —
        // insister ne servirait à rien.
        for (attempt in 1..2) {
            try {
                client.newCall(req).awaitResponse().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body ?: return@withContext LocalFeedFetch(feedId, error = ctx?.appString(R.string.local_empty_response) ?: "réponse vide")
                        // Taille annoncée au-delà du plafond : inutile de la télécharger.
                        if (exceedsCap(body.contentLength(), MAX_FEED_BYTES)) {
                            return@withContext LocalFeedFetch(feedId, error = ctx?.appString(R.string.local_too_large, MAX_FEED_BYTES / 1024 / 1024)
                                ?: "flux trop volumineux (plus de ${MAX_FEED_BYTES / 1024 / 1024} Mo)")
                        }
                        val bytes = readCapped(body.byteStream(), MAX_FEED_BYTES)
                            ?: return@withContext LocalFeedFetch(feedId, error = ctx?.appString(R.string.local_too_large, MAX_FEED_BYTES / 1024 / 1024)
                                ?: "flux trop volumineux (plus de ${MAX_FEED_BYTES / 1024 / 1024} Mo)")
                        // L'en-tête HTTP ne dit souvent pas l'encodage : le flux le déclare
                        // lui-même (`<?xml encoding="ISO-8859-1"?>`), sinon tout est mojibake.
                        val xml = decodeFeed(bytes, body.contentType()?.charset())
                        val parsed = parseFeed(xml, feedId)
                        // Une page HTML servie en 200 n'est pas un flux : sans titre de racine
                        // ni entrée, c'est l'URL qui est fausse, pas un flux vide.
                        if (parsed.articles.isEmpty() && parsed.title == null) {
                            return@withContext LocalFeedFetch(feedId, error = ctx?.appString(R.string.local_not_feed) ?: "réponse inattendue (pas un flux RSS/Atom)")
                        }
                        return@withContext LocalFeedFetch(feedId, parsed.articles.take(max), parsed.title)
                    }
                    error = "HTTP ${resp.code}"
                    if (resp.code != 429 && resp.code !in 500..599) return@withContext LocalFeedFetch(feedId, error = error)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                // Le serveur n'a **rien** répondu (DNS, connexion refusée, délai) : il n'y a pas
                // de réponse à retenter, et une seconde tentative coûtait le délai du client
                // (15 s) puis 1,5 s d'attente pour un flux mort — un flux injoignable n'a rien
                // à signaler au-delà de son échec.
                val why = "${e.javaClass.simpleName} : ${e.message ?: (ctx?.appString(R.string.local_no_detail) ?: "sans détail")}"
                // L'adresse du flux ne part pas dans le journal : une URL privée y laisserait
                // son jeton, lisible par toute application qui lit logcat.
                android.util.Log.i("PressIA", "flux local injoignable : $why")
                return@withContext LocalFeedFetch(feedId, error = why)
            } catch (e: Exception) {
                error = "${e.javaClass.simpleName} : ${e.message ?: (ctx?.appString(R.string.local_no_detail) ?: "sans détail")}"
            }
            if (attempt < 2) delay(1500)
        }
        LocalFeedFetch(feedId, error = error)
    }

    /**
     * Flux qu'une adresse peut donner : l'adresse elle-même si c'est déjà un flux, sinon ceux
     * que la page annonce ([discoverFeedsInHtml]).
     *
     * Une page qui n'annonce rien, qui répond une erreur ou qui dépasse le plafond rend une
     * liste vide : l'appelant le dit, plutôt que d'annoncer un ajout qui ne donnera aucun
     * article. Pas de chemins conventionnels essayés (`/feed`, `/rss.xml`…) : chaque essai est
     * une requête de plus sur un site qui n'a peut-être pas de flux du tout.
     */
    suspend fun discover(pageUrl: String, resolveOnly: Boolean = false): List<DiscoveredFeed> = withContext(Dispatchers.IO) {
        val url = sanitizeFeedUrl(pageUrl)
        if (url.isEmpty() || !isSupportedFeedUrl(url)) return@withContext emptyList()
        // Vidéo ou Short YouTube : le flux est celui de la chaîne qui le publie.
        youtubeVideoId(url)?.let { videoId ->
            return@withContext resolveYouTubeChannel(videoId)?.let { listOf(it) } ?: emptyList()
        }
        // Compte X (ou tweet dont le chemin porte le compte) : la timeline du compte est le flux.
        xHandle(url)?.let { handle ->
            val account = "https://x.com/$handle"
            return@withContext listOf(DiscoveredFeed(account, "@$handle"))
        }
        // Tweet sans compte dans l'URL (x.com/i/status/...) : le relais donne son auteur.
        xStatusId(url)?.let { id ->
            val handle = resolveXStatusAuthor(id) ?: return@withContext emptyList()
            return@withContext listOf(DiscoveredFeed("https://x.com/$handle", "@$handle"))
        }
        // Pour un agrégateur, une adresse ordinaire lui est rendue telle quelle (il la résout).
        if (resolveOnly) return@withContext listOf(DiscoveredFeed(url, url))
        val req = try {
            Request.Builder().url(url).header("User-Agent", UA).build()
        } catch (_: IllegalArgumentException) {
            return@withContext emptyList()
        }
        try {
            client.newCall(req).awaitResponse().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val body = resp.body ?: return@withContext emptyList()
                if (exceedsCap(body.contentLength(), MAX_FEED_BYTES)) return@withContext emptyList()
                val bytes = readCapped(body.byteStream(), MAX_FEED_BYTES) ?: return@withContext emptyList()
                val text = decodeFeed(bytes, body.contentType()?.charset())
                // Adresse finale après redirections : c'est elle qui résout les liens relatifs,
                // et c'est elle qu'on enregistre si c'est déjà un flux (moins de détours ensuite).
                val finalUrl = resp.request.url.toString()
                val asFeed = parseFeed(text, finalUrl)
                if (asFeed.title != null) return@withContext listOf(DiscoveredFeed(finalUrl, asFeed.title))
                discoverFeedsInHtml(text, finalUrl)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.i("PressIA", "découverte du flux : ${e.javaClass.simpleName}")
            emptyList()
        }
    }

    /** Texte d'une URL sous plafond, ou `null` (échec, refus, corps trop gros) — hors annulation. */
    private suspend fun getText(url: String, userAgent: String): String? {
        val req = try {
            Request.Builder().url(url).header("User-Agent", userAgent).header("Accept", "application/json").build()
        } catch (_: IllegalArgumentException) {
            return null
        }
        return try {
            client.newCall(req).awaitResponse().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body ?: return@use null
                if (exceedsCap(body.contentLength(), MAX_FEED_BYTES)) return@use null
                readCapped(body.byteStream(), MAX_FEED_BYTES)?.let { String(it, Charsets.UTF_8) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    /** Chaîne d'une vidéo YouTube : le flux RSS/Atom de la chaîne, avec son identifiant. */
    private suspend fun resolveYouTubeChannel(videoId: String): DiscoveredFeed? {
        val page = getText("https://www.youtube.com/watch?v=$videoId", X_UA) ?: return null
        val channelId = youtubeChannelIdFromVideoPage(page) ?: return null
        return DiscoveredFeed(youtubeChannelFeedUrl(channelId), "YouTube")
    }

    /** Compte d'un tweet sans pseudo dans l'URL, lu par le relais fxtwitter. */
    private suspend fun resolveXStatusAuthor(statusId: String): String? =
        getText("https://api.fxtwitter.com/2/status/$statusId", X_UA)?.let(::xStatusAuthor)

    /** Timeline publique d'un compte X : le relais rend du JSON, pas du RSS (voir [xTimeline]). */
    private suspend fun fetchX(handle: String, feedId: String, max: Int, retryX404: Boolean, ctx: Context?): LocalFeedFetch {
        val req = try {
            Request.Builder().url(xTimelineUrl(handle))
                // Le relais refuse un User-Agent qui n'est pas celui d'un navigateur (404) :
                // le nôtre porte « PressIA » et n'est donc pas accepté ici.
                .header("User-Agent", X_UA)
                .header("Accept", "application/json")
                .build()
        } catch (_: IllegalArgumentException) {
            return LocalFeedFetch(feedId, error = ctx?.appString(R.string.local_x_invalid, handle) ?: "URL invalide : @$handle")
        }
        // À l'ajout, le relais rend aussi 404 quand sa propre récupération chez X échoue par
        // moments (constaté en direct : 4 essais sur 10) : deux nouvelles tentatives évitent
        // d'annoncer un compte qui existe. Une passe normale n'essaie qu'une fois — c'est
        // `retryX404`. Un 429, lui, ne se retente jamais : il demande d'attendre.
        val attempts = if (retryX404) 3 else 1
        for (attempt in 1..attempts) {
            var code = 0
            val result = try {
                client.newCall(req).awaitResponse().use { resp ->
                    code = resp.code
                    // Statut testé **avant** de lire le corps : un 404/429 n'a rien à lire, et le
                    // lire quand même coûtait jusqu'à MAX_FEED_BYTES pour un résultat dont on ne
                    // veut pas. C'est l'ordre des autres méthodes du fichier.
                    if (!resp.isSuccessful) {
                        LocalFeedFetch(
                            feedId,
                            error = when (resp.code) {
                                404 -> ctx?.appString(R.string.local_x_not_found, handle, attempts)
                                    ?: "compte X @$handle introuvable après $attempts tentative(s) (compte inexistant ou relais X en échec)"
                                429 -> ctx?.appString(R.string.local_x_rate_limited)
                                    ?: "X : trop de demandes, réessayer plus tard"
                                else -> ctx?.appString(R.string.local_x_http, resp.code) ?: "X : HTTP ${resp.code}"
                            }
                        )
                    } else {
                        val body = resp.body ?: return LocalFeedFetch(feedId, error = ctx?.appString(R.string.local_empty_response) ?: "réponse vide")
                        val bytes = readCapped(body.byteStream(), MAX_FEED_BYTES)
                            ?: return LocalFeedFetch(feedId, error = ctx?.appString(R.string.local_x_too_large) ?: "réponse trop volumineuse")
                        xTimeline(String(bytes, Charsets.UTF_8), feedId, max)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                val why = "${e.javaClass.simpleName} : ${e.message ?: (ctx?.appString(R.string.local_no_detail) ?: "sans détail")}"
                android.util.Log.i("PressIA", "compte X @$handle : $why")
                LocalFeedFetch(feedId, error = why)
            } catch (e: Exception) {
                LocalFeedFetch(feedId, error = "${e.javaClass.simpleName} : ${e.message ?: (ctx?.appString(R.string.local_no_detail) ?: "sans détail")}")
            }
            if (code == 404 && attempt < attempts) {
                delay(1500)
                continue
            }
            return result
        }
        return LocalFeedFetch(feedId, error = ctx?.appString(R.string.local_x_none) ?: "X : aucune réponse")
    }

    /** Parse via Jsoup (mode XML) : gère CDATA, RSS 2.0 et Atom, testable en JVM pure. */
    /** Un flux analysé : ses articles et le nom qu'il annonce (chaîne YouTube, site…). */
    data class ParsedFeed(val articles: List<ArticleEntity>, val title: String?)

    /**
     * Analyse complète : les articles **et** le titre du flux.
     *
     * Le titre est celui de la racine (`<feed>` en Atom, `<channel>` en RSS) — pas celui d'une
     * entrée : c'est le nom de la chaîne (YouTube) ou du site, ce qui doit être affiché à la
     * place de l'URL dans les listes.
     */
    /**
     * Décode le corps d'un flux : BOM, charset de l'en-tête HTTP, puis déclaration XML du
     * document, puis UTF-8. Sans la déclaration, un flux `text/xml` sans charset en
     * ISO-8859-1 s'affichait entièrement mojibaké.
     */
    fun decodeFeed(bytes: ByteArray, headerCharset: java.nio.charset.Charset?): String {
        when {
            bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() &&
                bytes[2] == 0xBF.toByte() -> return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
            bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ->
                return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
            bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() ->
                return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        headerCharset?.let { return String(bytes, it) }
        val head = String(bytes, 0, minOf(bytes.size, 256), Charsets.ISO_8859_1)
        XML_ENCODING
            .find(head)?.groupValues?.getOrNull(1)?.let { name ->
                runCatching { java.nio.charset.Charset.forName(name) }.getOrNull()
                    ?.let { return String(bytes, it) }
            }
        return String(bytes, Charsets.UTF_8)
    }

    private fun feedBaseUrl(feedId: String?): String =
        feedId?.trim().orEmpty().takeIf { it.startsWith("http://") || it.startsWith("https://") }.orEmpty()

    /** Résout une adresse relative contre le flux (ou la page de l'article) ; brute si impossible. */
    private fun resolveFeedUrl(base: String, raw: String?): String {
        val s = raw?.trim().orEmpty()
        if (s.isEmpty() || base.isBlank()) return s
        return try {
            val u = java.net.URI(s)
            if (u.isAbsolute) s else java.net.URI(base).resolve(u).toString()
        } catch (_: Exception) {
            s
        }
    }

    fun parseFeed(xml: String, feedId: String): ParsedFeed {
        val doc = try {
            Jsoup.parse(xml, feedBaseUrl(feedId), Parser.xmlParser())
        } catch (_: Exception) { null } ?: return ParsedFeed(emptyList(), null)
        // Un seul document pour les articles et le titre : les analyser deux fois coûtait le
        // double du travail sur un gros flux (des mégaoctets de XML à chaque synchronisation).
        return ParsedFeed(parse(doc, feedId), feedTitle(doc))
    }

    /** Articles d'un flux, sans le titre : décode et analyse le document une fois. */
    fun parse(xml: String, feedId: String): List<ArticleEntity> =
        try {
            parse(Jsoup.parse(xml, feedBaseUrl(feedId), Parser.xmlParser()), feedId)
        } catch (_: Exception) { emptyList() }

    /**
     * Titre de la racine (`<feed>` en Atom, `<channel>` en RSS) — pas celui d'une entrée : c'est
     * le nom de la chaîne (YouTube) ou du site, ce qui doit être affiché à la place de l'URL.
     * Nettoyé ; null s'il manque ou si le document est illisible.
     */
    private fun feedTitle(doc: org.jsoup.nodes.Document): String? = try {
        val root = doc.allElements.firstOrNull {
            it.tagName().equals("feed", ignoreCase = true) || it.tagName().equals("rss", ignoreCase = true)
        }
        val holder = root?.children()?.firstOrNull { it.tagName().equals("channel", ignoreCase = true) } ?: root
        holder?.children()
            ?.firstOrNull { it.tagName().equals("title", ignoreCase = true) }
            ?.text()?.trim()?.takeIf { it.isNotBlank() }
            ?.let { cleanTitle(it) }
    } catch (_: Exception) { null }

    private fun parse(doc: org.jsoup.nodes.Document, feedId: String): List<ArticleEntity> {
        val baseUrl = doc.baseUri().ifBlank { feedBaseUrl(feedId) }
        return try {
            val items = doc.allElements.filter {
                it.tagName().equals("item", ignoreCase = true) || it.tagName().equals("entry", ignoreCase = true)
            }
            // Identifiants déjà attribués dans ce document (voir plus bas, collision de hashCode).
            val used = HashMap<String, String>()
            items.mapNotNull { el ->
                // Une seule entrée malformée ne doit pas jeter tout le flux : elle est ignorée,
                // les autres passent.
                runCatching {
                var title = ""; var link = ""; var desc = ""; var full = ""; var author = ""
                var mediaDesc: String? = null
                var pub = 0L; var pubKnown = false; var updated = 0L; var img: String? = null
                el.children().forEach { c ->
                    when (c.tagName().lowercase()) {
                        "title" -> title = c.text().trim()
                        "link" -> {
                            val rel = c.attr("rel").trim().lowercase()
                            val href = c.attr("href").trim()
                            val raw = href.ifBlank { c.text().trim() }
                            val candidate = resolveFeedUrl(baseUrl, raw)
                            // Atom donne plusieurs `<link>` par entrée (self, enclosure,
                            // alternate) : la page de l'article est l'`alternate` (ou le lien
                            // sans `rel`). Le dernier du document gagnait et pointait ailleurs.
                            if (link.isBlank() && candidate.isNotBlank() &&
                                (rel.isEmpty() || rel == "alternate")
                            ) link = candidate
                        }
                        "description", "summary" -> desc += c.text()
                        // `content:encoded` (WordPress) et `content` (Atom) portent le corps
                        // complet ; les concaténer à la description affichait l'accroche puis
                        // l'article entier, deux fois.
                        "content", "content:encoded" -> full += c.text()
                        "author" -> author = c.selectFirst("name")?.text()?.trim() ?: c.text().trim()
                        "dc:creator" -> author = c.text().trim()
                        // La **publication** fait foi, quel que soit l'ordre du document : Atom
                        // (WordPress) écrit `<updated>` avant `<published>`, et prendre « la
                        // première date rencontrée » datait un vieux billet réédité d'aujourd'hui.
                        // `updated` n'est qu'un repli.
                        "pubdate", "published", "dc:date" ->
                            if (!pubKnown) parseDate(c.text().trim())?.let { pub = it; pubKnown = true }
                        "updated" -> if (updated == 0L) parseDate(c.text().trim())?.let { updated = it }
                        // Plusieurs pièces jointes possibles (podcast + photos) : la **première
                        // image** fait la miniature ; la dernière rencontrée la remplaçait, au
                        // gré de l'ordre du fichier.
                        "enclosure" ->
                            if (img == null && c.attr("type").startsWith("image") && c.hasAttr("url"))
                                img = resolveFeedUrl(baseUrl, c.attr("url"))
                    }
                }
                // Médias de l'entrée, où qu'ils soient : YouTube les niche dans `media:group`,
                // hors du parcours des enfants directs — sans ce passage, la miniature et la
                // description de chaque vidéo restaient vides.
                el.getAllElements().forEach { c ->
                    when (c.tagName().lowercase()) {
                        "media:thumbnail" ->
                            if (img == null) resolveFeedUrl(baseUrl, c.attr("url")).takeIf { it.isNotBlank() }?.let { img = it }
                        "media:content" -> if (img == null) {
                            val raw = c.attr("url").trim()
                            val u = resolveFeedUrl(baseUrl, raw)
                            // `media:content` porte aussi la vidéo elle-même (YouTube y met un
                            // lecteur Flash) : seule une vraie image est retenue.
                            if (raw.isNotBlank() && looksLikeImage(c.attr("type"), raw)) img = u
                        }
                        // Texte nu (YouTube) : `wholeText` garde les retours à la ligne, que
                        // `text()` écrasait en un seul paragraphe.
                        "media:description" -> if (desc.isBlank() && mediaDesc == null) {
                            mediaDesc = c.wholeText().trim().takeIf { it.isNotBlank() }
                        }
                    }
                }
                // Une entrée sans date garde `published = 0` ici : le dépôt lui donne la date de
                // la première synchronisation, conservée ensuite (voir `storeArticles`), sinon
                // elle passerait pour une nouveauté à chaque passe.
                if (title.isBlank() && link.isBlank()) return@mapNotNull null
                // Corps : le contenu complet quand il existe, sinon l'extrait du flux.
                val body = full.ifBlank {
                    if (desc.isNotBlank()) desc else mediaDesc?.let(::mediaDescriptionHtml).orEmpty()
                }
                val pageBase = link.ifBlank { baseUrl }
                val image = img?.let { resolveFeedUrl(baseUrl, it) }
                    ?: IMG_SRC.find(body)?.groupValues?.getOrNull(1)?.let { resolveFeedUrl(pageBase, it) }
                    ?: IMG_SRC.find(el.html())?.groupValues?.getOrNull(1)?.let { resolveFeedUrl(pageBase, it) }
                // Les titres RSS arrivent avec des entités HTML (« &nbsp; », « &amp; », …).
                // Une entrée sans titre garde un titre **vide** : le libellé « sans titre » est
                // une chaîne d'interface, résolue à l'affichage (`ArticleRow`), jamais en base —
                // sinon il y resterait dans la langue de la synchronisation.
                val clean = cleanTitle(title)
                // Identifiant = empreinte du couple (titre, lien). Deux entrées **différentes**
                // peuvent tomber sur le même `hashCode` (« Aa » / « BB ») : la seconde écrasait la
                // première à l'enregistrement. On suffixe alors la collision ; une entrée
                // réellement répétée (même titre, même lien) garde le même identifiant et
                // s'écrase comme avant.
                val base = "$feedId:${(title + link).hashCode()}"
                val key = title + "\u0001" + link
                val id = if (used[base] == null || used[base] == key) {
                    used[base] = key
                    base
                } else {
                    var n = 2
                    while (used["$base#$n"] != null) n++
                    "$base#$n".also { used[it] = key }
                }
                ArticleEntity(
                    id = id,
                    feedId = feedId,
                    title = clean,
                    author = author.ifBlank { null },
                    url = link,
                    // Le corps du flux vit dans `summary` **seulement** : `content` est réservé à
                    // l'extraction Readability (`fullFetched`), et `rssHtml` retombe dessus quand
                    // `summary` manque. Écrire les deux à la même valeur doublait la taille de la
                    // base pour les flux locaux (le corps est souvent l'essentiel de la ligne).
                    summary = body.ifBlank { null },
                    imageUrl = image,
                    published = if (pubKnown) pub else updated,
                    titleHash = dedupHash(clean, link)
                )
                }.getOrNull()
            }
        } catch (_: Exception) { emptyList() }
    }

    /** Une URL d'image ? Type MIME image (jpeg, png…), ou — à défaut — extension connue. */
    private fun looksLikeImage(type: String, url: String): Boolean {
        if (type.startsWith("image", ignoreCase = true)) return true
        if (type.isNotBlank()) return false
        return IMG_EXT.containsMatchIn(url)
    }

    private fun parseDate(s: String): Long? {
        if (s.isBlank()) return null
        try { return java.time.Instant.parse(s).toEpochMilli() } catch (_: Exception) {}
        // RFC-822 / RSS pubDate, avec ou sans jour de semaine. Les formateurs sont réutilisés
        // **par fil** (SimpleDateFormat n'est pas thread-safe) : un flux de 500 entrées en
        // créait 1 500 à chaque synchronisation.
        val core = s.substringAfter(", ", s).trim()
        for (f in DATE_FORMATS.get() ?: return null) {
            try {
                return f.format.parse(if (f.dateOnly) s else core)?.time
            } catch (_: Exception) { }
        }
        return null
    }

    /** Un formateur et sa façon de lire la chaîne (date seule, ou date-heure déjà émondée). */
    private class DateFormat(val format: SimpleDateFormat, val dateOnly: Boolean)

    private val DATE_FORMATS = object : ThreadLocal<List<DateFormat>>() {
        override fun initialValue(): List<DateFormat> = listOf(
            "dd MMM yyyy HH:mm:ss Z" to false,
            "dd MMM yyyy HH:mm:ss z" to false,
            "yyyy-MM-dd" to true
        ).map { (pattern, dateOnly) ->
            DateFormat(
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("GMT")
                    // Sans stricte, « 2026-13-01 » devient janvier 2027 et « 32 Jun » le
                    // 2 juillet : une date inventée trie, retient et purge au mauvais moment.
                    isLenient = false
                },
                dateOnly
            )
        }
    }
}
