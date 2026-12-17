// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data.remote

import com.pressia.data.local.ArticleEntity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Comptes X/Twitter lus comme un flux local.
 *
 * X ne publie plus de RSS et son API exige un jeton payant : les publications publiques passent
 * donc par le relais public api.fxtwitter.com (le même service que les liens « fixupx » du
 * partage). C'est un tiers, sans authentification ni clé.
 *
 * `shortcut:` une seule page est lue (~20 publications) et le relais peut limiter les demandes,
 * d'où un message explicite ; passer à l'API officielle ou à une instance Nitter si le service
 * disparaît.
 */

private val X_HOSTS = setOf(
    "x.com", "www.x.com", "mobile.x.com",
    "twitter.com", "www.twitter.com", "mobile.twitter.com"
)

/** Chemins de x.com qui ne désignent pas un compte. */
private val X_RESERVED = setOf(
    "i", "home", "explore", "search", "hashtag", "intent", "share", "settings", "login",
    "signup", "tos", "privacy", "notifications", "messages", "compose", "account", "about",
    "help", "download", "jobs"
)

private val X_HANDLE = Regex("[A-Za-z0-9_]{1,15}")

/**
 * Compte visé par une URL X/Twitter (`https://x.com/<compte>`), ou `null` si ce n'en est pas une.
 * Un chemin réservé (`x.com/home`, `x.com/i/...`) n'est pas un compte.
 */
fun xHandle(url: String): String? {
    val t = url.trim()
    val rest = if (t.contains("://")) t.substringAfter("://") else t
    val host = rest.substringBefore('/').substringBefore('?').substringBefore('#').lowercase()
    if (host !in X_HOSTS) return null
    val path = rest.substringAfter('/', "").substringBefore('?').substringBefore('#')
    val handle = path.substringBefore('/').removePrefix("@")
    if (handle.lowercase() in X_RESERVED) return null
    if (!X_HANDLE.matches(handle)) return null
    return handle
}

/**
 * Identifiant d'un tweet dans une URL X/Twitter (`/<compte>/status/<id>`, `/i/status/<id>`,
 * `/i/web/status/<id>`), ou `null`. Sert à retrouver le compte d'un tweet sans nom de compte.
 */
fun xStatusId(url: String): String? {
    val t = url.trim()
    val rest = if (t.contains("://")) t.substringAfter("://") else t
    val host = rest.substringBefore('/').substringBefore('?').substringBefore('#').lowercase()
    if (host !in X_HOSTS) return null
    val path = rest.substringAfter('/', "").substringBefore('?').substringBefore('#')
    val parts = path.split('/').filter { it.isNotEmpty() }
    val at = parts.indexOf("status")
    if (at < 0) return null
    return parts.getOrNull(at + 1)?.takeIf { id -> id.all { it.isDigit() } }
}

/** Compte (pseudo) qui a publié un tweet, lu dans la réponse `/2/status/<id>` du relais. */
fun xStatusAuthor(json: String): String? {
    val resp = runCatching { fxJson.decodeFromString<FxStatusEnvelope>(json) }.getOrNull()
    val handle = resp?.status?.author?.screenName?.trim() ?: return null
    if (handle.lowercase() in X_RESERVED || !X_HANDLE.matches(handle)) return null
    return handle
}

fun xTimelineUrl(handle: String): String = "https://api.fxtwitter.com/2/profile/$handle/statuses"

/** Réponse du relais, réduite à ce qui sert ici (les autres clés sont ignorées). */
@Serializable
private data class FxResponse(
    val code: Int = 0,
    val message: String? = null,
    val results: List<FxStatus> = emptyList()
)

@Serializable
private data class FxStatusEnvelope(val status: FxStatus? = null)

@Serializable
private data class FxStatus(
    val type: String = "",
    val url: String = "",
    val id: String = "",
    val text: String = "",
    val author: FxAuthor? = null,
    @SerialName("created_timestamp") val createdTimestamp: Long = 0L,
    val media: FxMedia? = null
)

@Serializable
private data class FxAuthor(
    @SerialName("screen_name") val screenName: String = "",
    val name: String = ""
)

@Serializable
private data class FxMedia(val all: List<FxMediaItem> = emptyList())

@Serializable
private data class FxMediaItem(
    val type: String = "",
    val url: String? = null,
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null
)

private val fxJson = Json { ignoreUnknownKeys = true }

/** Un flux X analysé : ses publications et le nom du compte. */
data class XTimeline(val articles: List<ArticleEntity>, val title: String?)

/**
 * Transforme la réponse JSON du relais en articles. Pure : testable sans réseau.
 * [error] n'est posé que si la réponse ne porte aucune publication alors qu'elle annonce un échec.
 */
fun xTimeline(json: String, feedId: String, max: Int): LocalFeedFetch {
    val resp = runCatching { fxJson.decodeFromString<FxResponse>(json) }.getOrNull()
        ?: return LocalFeedFetch(feedId, error = com.pressia.AppLanguage.stringOr(com.pressia.R.string.x_response_unreadable, "réponse X illisible"))
    val statuses = resp.results.filter { it.type == "status" && it.id.isNotBlank() }
    val articles = statuses.mapNotNull { s ->
        val link = s.url.ifBlank { "https://x.com/i/status/${s.id}" }
        val title = xTitle(s)
        ArticleEntity(
            id = "$feedId:${s.id}",
            feedId = feedId,
            title = title,
            author = s.author?.name?.trim()?.takeIf { it.isNotBlank() },
            url = link,
            summary = xBody(s).ifBlank { null },
            imageUrl = xImage(s),
            published = s.createdTimestamp * 1000L,
            titleHash = dedupHash(title, link)
        )
    }.take(max)
    if (articles.isEmpty()) {
        val why = if (resp.code == 404) com.pressia.AppLanguage.stringOr(com.pressia.R.string.x_account_not_found, "compte X introuvable")
        else resp.message?.trim()?.takeIf { it.isNotBlank() }
        return LocalFeedFetch(feedId, error = why ?: com.pressia.AppLanguage.stringOr(com.pressia.R.string.x_no_publications, "compte X sans publication publique"))
    }
    val name = statuses.firstNotNullOfOrNull { it.author?.name?.trim()?.takeIf { n -> n.isNotBlank() } }
    return LocalFeedFetch(feedId, articles = articles, title = name?.let { "$it (X)" })
}

/** Première ligne de la publication, nettoyée et tronquée ; le pseudo à défaut. */
private fun xTitle(s: FxStatus): String {
    val line = s.text.lineSequence().map { it.trim() }.firstOrNull { it.isNotBlank() } ?: ""
    val clean = cleanTitle(line)
    if (clean.length > 120) return clean.take(117).trimEnd() + "…"
    if (clean.isNotBlank()) return clean
    val handle = s.author?.screenName?.trim()?.takeIf { it.isNotBlank() }
    return if (handle != null) "@$handle" else ""
}

/** Corps : le texte en paragraphes (URL et liens cliquables), puis les médias. */
private fun xBody(s: FxStatus): String {
    val sb = StringBuilder()
    s.text.trim().split(Regex("\\n{2,}")).forEach { para ->
        val p = linkify(para.trim()).replace("\n", "<br>")
        if (p.isNotBlank()) sb.append("<p>").append(p).append("</p>")
    }
    s.media?.all?.forEach { m ->
        val u = if (m.type == "photo") m.url else m.thumbnailUrl
        if (!u.isNullOrBlank()) sb.append("<p><img src=\"").append(escapeHtml(u)).append("\"></p>")
    }
    return sb.toString()
}

private fun xImage(s: FxStatus): String? = s.media?.all?.firstNotNullOfOrNull { m ->
    (if (m.type == "photo") m.url else m.thumbnailUrl)?.takeIf { it.isNotBlank() }
}

private val URL_RE = Regex("https?://\\S+")

private fun linkify(raw: String): String {
    val sb = StringBuilder()
    var last = 0
    for (m in URL_RE.findAll(raw)) {
        sb.append(escapeHtml(raw.substring(last, m.range.first)))
        val u = m.value.trimEnd('.', ',', ')', ';')
        sb.append("<a href=\"").append(escapeHtml(u)).append("\">").append(escapeHtml(u)).append("</a>")
        // Ponctuation rognée de l'URL (« …/a). ») : elle reste dans le texte. Sans cela, elle
        // disparaissait — la position de reprise sautait tout le motif trouvé.
        sb.append(escapeHtml(m.value.substring(u.length)))
        last = m.range.last + 1
    }
    sb.append(escapeHtml(raw.substring(last)))
    return sb.toString()
}

/**
 * Échappement HTML.
 *
 * La double quote et l'apostrophe sont échappées **aussi** : le texte est posé dans des
 * attributs (`src`, `href`), et une URL contenant un `"` sortait de l'attribut, injectant
 * des attributs dans le HTML stocké en base.
 */
private fun escapeHtml(s: String): String =
    s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&#39;")
