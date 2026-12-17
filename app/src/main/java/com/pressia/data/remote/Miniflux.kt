// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data.remote

import com.pressia.data.accountFingerprint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.time.Instant
import java.time.OffsetDateTime
import java.util.Base64
import java.util.concurrent.TimeUnit

/**
 * Miniflux : agrégateur **auto-hébergé** à API REST native (`/v1/`), sans API Google Reader.
 *
 * Le jeton du compte porte serveur, identifiant utilisateur et clé d'API
 * (`miniflux|<serveur>|<user_id>|<clé>`) : le serveur est propre à chaque compte, et
 * l'identifiant utilisateur entre dans le préfixe des identifiants locaux (deux serveurs
 * peuvent avoir un flux `1`). La connexion crée une **clé d'API** à partir de l'identifiant et
 * du mot de passe : le mot de passe n'est jamais conservé. Une clé existante peut être collée à
 * la place du mot de passe (champ identifiant laissé vide).
 *
 * Pur (sauf [Miniflux.login]) : testé en JVM.
 */

const val MINIFLUX_PREFIX = "miniflux|"

data class MinifluxAuth(val baseUrl: String, val userId: String, val apiKey: String)

/**
 * Adresse d'un serveur Miniflux ramenée à sa racine (`https://miniflux.exemple.org`), chemin
 * de base compris. Le schéma est ajouté quand il manque, les barres de fin et un `/v1` collé
 * en trop sont retirés (l'API l'ajoute elle-même : le doubler donnait un 404).
 */
fun minifluxBaseUrl(raw: String): String {
    var t = raw.trim()
    if (t.isEmpty()) return ""
    if (!t.contains("://")) t = "https://$t"
    val lower = t.lowercase()
    if (!lower.startsWith("http://") && !lower.startsWith("https://")) return ""
    val scheme = if (lower.startsWith("http://")) "http://" else "https://"
    var host = t.substring(scheme.length)
        .substringBefore('?').substringBefore('#')
        .trimEnd('/')
    if (host.endsWith("/v1")) host = host.dropLast(3).trimEnd('/')
    return if (host.isBlank()) "" else scheme + host
}

/** Le serveur Miniflux est-il en clair (HTTP) ? Même avertissement que pour FreshRSS. */
fun minifluxIsCleartext(server: String): Boolean =
    minifluxBaseUrl(server).startsWith("http://", ignoreCase = true)

fun minifluxToken(baseUrl: String, userId: String, apiKey: String): String =
    MINIFLUX_PREFIX + minifluxBaseUrl(baseUrl) + "|" + userId.trim() + "|" + apiKey.trim()

fun minifluxAuth(stored: String?): MinifluxAuth? {
    val s = stored?.trim().orEmpty()
    if (!s.startsWith(MINIFLUX_PREFIX)) return null
    val rest = s.removePrefix(MINIFLUX_PREFIX)
    val parts = rest.split('|', limit = 3)
    if (parts.size != 3) return null
    val base = minifluxBaseUrl(parts[0])
    val uid = parts[1].trim()
    val key = parts[2].trim()
    if (base.isEmpty() || uid.isEmpty() || key.isEmpty()) return null
    return MinifluxAuth(base, uid, key)
}

/**
 * Préfixe des identifiants locaux d'un compte Miniflux (flux, dossiers, articles) :
 * `mf:<empreinte du serveur+utilisateur>:`. Les identifiants Miniflux sont numériques et
 * propres à un serveur : sans préfixe, deux serveurs auraient chacun un flux `1` en collision.
 */
fun minifluxPrefix(baseUrl: String, userId: String): String =
    "mf:" + accountFingerprint(minifluxBaseUrl(baseUrl) + "|" + userId.trim()) + ":"

fun minifluxLocalId(baseUrl: String, userId: String, remoteId: String): String =
    minifluxPrefix(baseUrl, userId) + remoteId

/** Retire le préfixe local : rend l'identifiant numérique attendu par l'API. */
fun minifluxRemoteId(prefix: String, localId: String): String =
    localId.removePrefix(prefix)

/** Date RFC 3339 (`2026-12-01T10:00:00+01:00`, `…Z`) en millisecondes ; 0 si illisible. */
fun parseRfc3339Ms(raw: String?): Long {
    val s = raw?.trim().orEmpty()
    if (s.isEmpty()) return 0
    return runCatching { OffsetDateTime.parse(s).toInstant().toEpochMilli() }
        .recoverCatching { Instant.parse(s).toEpochMilli() }
        .getOrDefault(0)
}

data class MinifluxConnect(val token: String, val label: String)

object Miniflux {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Connexion à un serveur Miniflux.
     *
     * Avec un identifiant : HTTP Basic valide l'utilisateur (`GET /v1/me`), puis une clé d'API
     * est créée (`POST /v1/api-keys`, description unique « PressIA <instant> » : Miniflux refuse
     * deux clés de même description, une reconnexion échouerait sinon) et validée — le mot de
     * passe n'est pas conservé. Sans identifiant : [password] est une clé d'API existante,
     * validée par `GET /v1/me` (`X-Auth-Token`).
     */
    suspend fun login(server: String, user: String, password: String): MinifluxConnect? =
        withContext(Dispatchers.IO) {
            val base = minifluxBaseUrl(server)
            val name = user.trim()
            if (base.isEmpty() || password.isEmpty()) return@withContext null
            val key: String
            val me: Pair<String, String>
            if (name.isEmpty()) {
                me = me(base, "X-Auth-Token", password) ?: return@withContext null
                key = password
            } else {
                val basic = "Basic " + Base64.getEncoder().encodeToString("$name:$password".toByteArray())
                val first = me(base, "Authorization", basic) ?: return@withContext null
                val created = createKey(base, basic) ?: return@withContext null
                me = me(base, "X-Auth-Token", created) ?: return@withContext null
                key = created
                if (first.first != me.first) return@withContext null
            }
            MinifluxConnect(
                token = minifluxToken(base, me.first, key),
                label = me.second.ifBlank { name.ifBlank { "Miniflux" } }
            )
        }

    /** `GET /v1/me` avec l'en-tête d'authentification donné : (id, nom) ou null. */
    private fun me(base: String, header: String, value: String): Pair<String, String>? {
        val req = Request.Builder().url("$base/v1/me").header(header, value).get().build()
        return try {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return null
                val body = res.body?.string().orEmpty()
                val o = JSONObject(body)
                val id = o.optLong("id", 0L)
                if (id <= 0L) return null
                id.toString() to o.optString("username").trim()
            }
        } catch (_: Exception) {
            null
        }
    }

    /** `POST /v1/api-keys` (HTTP Basic) : rend la clé créée, seul moment où le serveur la donne. */
    private fun createKey(base: String, basic: String): String? {
        // Miniflux refuse une description déjà prise (« This API Key already exists ») : une
        // description fixe faisait échouer toute reconnexion après la première clé créée.
        val body = JSONObject().put("description", "PressIA " + System.currentTimeMillis()).toString()
        val req = Request.Builder()
            .url("$base/v1/api-keys")
            .header("Authorization", basic)
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
        return try {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return null
                val o = JSONObject(res.body?.string().orEmpty())
                o.optString("token").trim().takeIf { it.isNotEmpty() }
            }
        } catch (_: Exception) {
            null
        }
    }
}
