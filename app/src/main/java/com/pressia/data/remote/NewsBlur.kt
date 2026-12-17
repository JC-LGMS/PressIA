// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

/**
 * NewsBlur : service cloud unique (`https://www.newsblur.com/`), authentification par le
 * cookie de session `newsblur_sessionid` rendu par `POST /api/login`.
 *
 * Le jeton stocké porte l'identifiant utilisateur et le cookie (`newsblur|uid|session`) : le
 * cookie seul ne dit pas quel compte il désigne, et l'identifiant entre dans le préfixe des
 * identifiants locaux. NewsBlur refuse une connexion sans User-Agent de navigateur (un
 * User-Agent vide ou « NativeHost ») : chaque requête en porte un.
 *
 * Pur (sauf [NewsBlur.login]) : testé en JVM.
 */

const val NEWSBLUR_PREFIX = "newsblur|"

/** User-Agent de navigateur exigé par `/api/login` (un vide ou « NativeHost » est refusé). */
const val NEWSBLUR_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

data class NewsBlurAuth(val userId: String, val sessionId: String)

fun newsBlurToken(userId: String, sessionId: String): String =
    NEWSBLUR_PREFIX + userId.trim() + "|" + sessionId.trim()

fun newsBlurAuth(stored: String?): NewsBlurAuth? {
    val s = stored?.trim().orEmpty()
    if (!s.startsWith(NEWSBLUR_PREFIX)) return null
    val rest = s.removePrefix(NEWSBLUR_PREFIX)
    val cut = rest.indexOf('|')
    if (cut <= 0 || cut == rest.length - 1) return null
    val uid = rest.substring(0, cut).trim()
    val session = rest.substring(cut + 1).trim()
    if (uid.isEmpty() || session.isEmpty()) return null
    return NewsBlurAuth(uid, session)
}

/** Préfixe des identifiants locaux d'un compte NewsBlur : `nb:<uid>:`. */
fun newsBlurPrefix(userId: String): String = "nb:${userId.trim()}:"

fun newsBlurLocalId(userId: String, remoteId: String): String =
    newsBlurPrefix(userId) + remoteId

fun newsBlurRemoteId(userId: String, localId: String): String =
    localId.removePrefix(newsBlurPrefix(userId))

/** Valeur du cookie `newsblur_sessionid` dans des en-têtes `Set-Cookie`, ou null. */
fun newsBlurSessionCookie(setCookies: List<String>): String? {
    for (raw in setCookies) {
        val first = raw.substringBefore(';')
        val name = first.substringBefore('=').trim()
        if (!name.equals("newsblur_sessionid", ignoreCase = true)) continue
        val value = first.substringAfter('=', "").trim()
        if (value.isNotEmpty()) return value
    }
    return null
}

/**
 * Dossiers NewsBlur ramenés au **premier niveau** : le JSON `folders` est une imbrication de
 * noms et de listes d'identifiants de flux ; PressIA n'a qu'un niveau, donc un dossier imbriqué
 * rattache ses flux au dossier racine qui le contient (limite assumée).
 */
fun newsBlurFolders(tree: JsonElement?): List<Pair<String, Set<Long>>> {
    val out = LinkedHashMap<String, MutableSet<Long>>()
    when (tree) {
        is JsonArray -> tree.forEach { el ->
            (el as? JsonObject)?.forEach { (name, value) ->
                out.getOrPut(name) { LinkedHashSet() } += newsBlurFeedIds(value)
            }
        }
        is JsonObject -> tree.forEach { (name, value) ->
            out.getOrPut(name) { LinkedHashSet() } += newsBlurFeedIds(value)
        }
        else -> {}
    }
    return out.map { it.key to it.value.toSet() }
}

/** Identifiants de flux contenus dans un nœud de l'arbre `folders` (nombres ou objets). */
private fun newsBlurFeedIds(el: JsonElement): Set<Long> {
    val out = LinkedHashSet<Long>()
    fun walk(e: JsonElement) {
        when (e) {
            is JsonPrimitive -> e.content.toLongOrNull()?.let { out += it }
            is JsonArray -> e.forEach { walk(it) }
            is JsonObject -> e.values.forEach { walk(it) }
        }
    }
    walk(el)
    return out
}

/** Un dossier de premier niveau contient-il des sous-dossiers ? */
fun newsBlurFolderNested(tree: JsonElement?, name: String): Boolean {
    val arr = tree as? JsonArray ?: return false
    for (el in arr) {
        val value = (el as? JsonObject)?.get(name) ?: continue
        fun nested(e: JsonElement): Boolean = when (e) {
            is JsonObject -> true
            is JsonArray -> e.any { it is JsonObject || nested(it) }
            else -> false
        }
        return nested(value)
    }
    return false
}

/** Flux → dossier de premier niveau (le premier qui le contient). */
fun newsBlurFeedFolders(tree: JsonElement?): Map<Long, String> {
    val out = HashMap<Long, String>()
    newsBlurFolders(tree).forEach { (name, ids) ->
        ids.forEach { id -> out.putIfAbsent(id, name) }
    }
    return out
}

/**
 * Liste de hashes de NewsBlur : la réponse est tantôt une liste (`starred_story_hashes`),
 * tantôt un objet groupé par flux (`unread_feed_story_hashes`). Aplatit les deux formes.
 */
fun newsBlurHashList(el: JsonElement?): List<String> {
    val out = LinkedHashSet<String>()
    fun walk(e: JsonElement) {
        when (e) {
            is JsonPrimitive -> if (e.isString) e.content.takeIf { it.isNotBlank() }?.let { out += it }
            is JsonArray -> e.forEach { walk(it) }
            is JsonObject -> e.values.forEach { walk(it) }
        }
    }
    if (el != null) walk(el)
    return out.toList()
}

private val NEWSBLUR_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

/** Date d'un article NewsBlur en millisecondes : `story_timestamp` (secondes) sinon `story_date`. */
fun newsBlurDateMs(timestamp: Long?, date: String?): Long {
    if (timestamp != null && timestamp > 0L) return timestamp * 1000L
    val raw = date?.trim().orEmpty()
    if (raw.isEmpty()) return 0
    return runCatching {
        LocalDateTime.parse(raw, NEWSBLUR_DATE).toInstant(ZoneOffset.UTC).toEpochMilli()
    }.getOrDefault(0)
}

/**
 * Session refusée côté NewsBlur : un 403 Retrofit, que `isAuthFailure` reconnaît. Les
 * endpoints de lecture répondent sans décorateur d'authentification et servent le compte
 * public de la page d'accueil quand le cookie est mort : c'est l'identifiant rendu par
 * `/reader/feeds` qui doit correspondre à celui du compte (voir `NewsBlurProvider.feeds`).
 */
fun newsBlurAuthError(): Nothing = throw retrofit2.HttpException(
    retrofit2.Response.error<Unit>(403, "".toResponseBody("text/plain".toMediaType()))
)

private val NEWSBLUR_JSON = Json { ignoreUnknownKeys = true }

/**
 * Message d'erreur d'une réponse d'écriture NewsBlur, ou null si l'action a été acceptée.
 *
 * Les endpoints d'écriture répondent **HTTP 200** avec `{"code":-1,"message":…}` (ou une liste
 * d'objets dont un `code:-1`) quand ils refusent l'action : ignorée, la file montante retirait
 * une ligne que le serveur n'avait pas appliquée. Pure (JSON en texte), testée.
 */
fun newsBlurResponseError(body: String?): String? {
    val text = body?.trim().orEmpty()
    if (text.isEmpty()) return null
    val el = runCatching { NEWSBLUR_JSON.parseToJsonElement(text) }.getOrNull() ?: return null
    fun code(e: JsonElement): Int? =
        ((e as? JsonObject)?.get("code") as? JsonPrimitive)?.content?.toIntOrNull()
    fun msg(e: JsonElement): String? =
        ((e as? JsonObject)?.get("message") as? JsonPrimitive)?.contentOrNull
    val failed = when (el) {
        is JsonArray -> el.any { code(it) == -1 }
        else -> code(el) == -1
    }
    if (!failed) return null
    val message = when (el) {
        is JsonArray -> el.firstNotNullOfOrNull { msg(it) }
        else -> msg(el)
    }
    return "NewsBlur: " + (message ?: "action refused")
}

/** Vérifie une réponse d'écriture NewsBlur et lève si le service l'a refusée. */
fun newsBlurCheckResponse(body: ResponseBody) {
    newsBlurResponseError(body.string())?.let { throw IllegalStateException(it) }
}

data class NewsBlurConnect(val token: String, val label: String)

object NewsBlur {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Connexion par identifiant et mot de passe. Le cookie de session rendu par `/api/login`
     * est validé par un vrai appel (`/reader/feeds`, qui donne aussi l'identifiant utilisateur).
     * Le mot de passe n'est jamais conservé.
     */
    suspend fun login(user: String, password: String): NewsBlurConnect? =
        withContext(Dispatchers.IO) {
            val name = user.trim()
            if (name.isEmpty() || password.isEmpty()) return@withContext null
            val form = FormBody.Builder().add("username", name).add("password", password).build()
            val req = Request.Builder()
                .url("https://www.newsblur.com/api/login")
                .header("User-Agent", NEWSBLUR_USER_AGENT)
                .post(form)
                .build()
            val session = try {
                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@withContext null
                    val body = res.body?.byteStream()?.let { com.pressia.data.readCapped(it, 64 * 1024) }
                        ?.toString(Charsets.UTF_8) ?: return@withContext null
                    val code = JSONObject(body).optInt("code", -1)
                    if (code != 1) return@withContext null
                    newsBlurSessionCookie(res.headers("Set-Cookie")) ?: return@withContext null
                }
            } catch (_: Exception) {
                return@withContext null
            }
            val feeds = try {
                NewsBlurService.create().feeds("newsblur_sessionid=$session")
            } catch (_: Exception) {
                return@withContext null
            }
            val uid = feeds.userId?.toString()?.takeIf { it.isNotBlank() } ?: return@withContext null
            NewsBlurConnect(newsBlurToken(uid, session), name)
        }
}
