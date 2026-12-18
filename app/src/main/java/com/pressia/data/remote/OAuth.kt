// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data.remote

import com.pressia.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** OAuth Feedly (code flow) + Inoreader (OAuth2). Les secrets restent configurables en Réglages. */
object OAuth {
    /**
     * Client des échanges de jeton : délais bornés, **dont un plafond total**. Une réponse qui
     * débite par petits paquets ne déclenchait jamais le délai de lecture ; appelé sous
     * `renewMutex` pendant une synchro, il bloquait la passe et le verrou sans fin.
     */
    private val http = okhttp3.OkHttpClient.Builder()
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
        .callTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .build()
    /**
     * Encodage URL compatible JVM pure (testable sans framework Android).
     *
     * Surcharge `(String, Charset)` volontairement écartée : elle exige l'API 33 alors que
     * l'application démarre à l'API 26 (`NoSuchMethodError` sur Android 8 → 12L).
     */
    fun enc(s: String): String =
        java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    /**
     * Jeton anti-CSRF du flux OAuth (`state`) : généré au départ, vérifié au retour.
     * En mémoire seulement : un retour arrivant après la mort du processus ne peut de toute
     * façon pas aboutir, et un état inconnu est refusé.
     *
     * **Un état par service** : un seul état global était écrasé par le second flux OAuth
     * ouvert — le retour du premier était alors refusé (« état de sécurité absent ou
     * différent ») et l'utilisateur devait recommencer sa connexion.
     */
    @Volatile private var pendingState: String? = null
    @Volatile private var pendingStateInoreader: String? = null

    fun newState(): String = java.util.UUID.randomUUID().toString().replace("-", "")

    /** Mémorise un nouvel état pour l'URL d'authentification qui suit. */
    fun beginState(): String = newState().also { pendingState = it }

    /** Mémorise un nouvel état pour le flux Inoreader. */
    fun beginStateInoreader(): String = newState().also { pendingStateInoreader = it }

    /** L'état renvoyé par le fournisseur est-il celui qu'on a émis ? */
    fun checkState(state: String?): Boolean {
        val expected = pendingState ?: return false
        return state != null && state == expected
    }

    /** L'état renvoyé par Inoreader est-il celui qu'on a émis ? */
    fun checkStateInoreader(state: String?): Boolean {
        val expected = pendingStateInoreader ?: return false
        return state != null && state == expected
    }

    /**
     * L'état renvoyé est-il celui qu'on a émis, pour le service visé ? L'état est **consommé**
     * au premier usage : rejouer le même retour OAuth ne passe pas une seconde fois.
     *
     * Un état par service (voir `pendingState`) : les deux flux OAuth peuvent se chevaucher,
     * et un état global était écrasé par le second — le retour du premier était alors refusé.
     */
    fun checkStateFor(service: String, state: String?): Boolean {
        val inoreader = service == "inoreader"
        val ok = if (inoreader) checkStateInoreader(state) else checkState(state)
        if (ok) {
            if (inoreader) pendingStateInoreader = null else pendingState = null
        }
        return ok
    }

    /**
     * Service visé par un retour `pressia://oauth…`, ou null si le chemin n'en désigne aucun.
     * Fonction pure (testée) : une application tierce peut envoyer n'importe quel chemin, et
     * le handler ne doit accepter que les deux services connus.
     */
    fun oauthService(pathSegments: List<String>, providerParam: String?): String? {
        val s = pathSegments.firstOrNull()?.takeIf { it.isNotBlank() }
            ?: providerParam?.takeIf { it.isNotBlank() }
            ?: "feedly"
        return s.takeIf { it == "feedly" || it == "inoreader" }
    }

    fun feedlyAuthUrl(
        clientId: String,
        redirect: String = BuildConfig.FEEDLY_REDIRECT_URI,
        state: String = beginState()
    ): String {
        val scope = enc("https://cloud.feedly.com/subscriptions")
        return "https://feedly.com/v3/auth/auth?response_type=code&client_id=${enc(clientId)}" +
            "&redirect_uri=${enc(redirect)}&scope=$scope&state=${enc(state)}"
    }
    fun inoreaderAuthUrl(
        appId: String,
        redirect: String = BuildConfig.INOREADER_REDIRECT_URI,
        state: String = beginStateInoreader()
    ): String =
        "https://www.inoreader.com/oauth2/auth?client_id=${enc(appId)}" +
            "&redirect_uri=${enc(redirect)}&response_type=code&scope=read+write&state=${enc(state)}"

    /** Résultat d'un retour OAuth : code d'autorisation, erreur (refus utilisateur…) et `state`. */
    data class RedirectResult(val code: String?, val error: String?, val state: String? = null)

    /** Parse `pressia://oauth/xxx?code=…` ou `…?error=access_denied`. Retourne null si ce n'est pas un retour OAuth. */
    fun parseRedirect(url: String, redirectBase: String): RedirectResult? {
        if (!url.startsWith(redirectBase)) return null
        // Frontière d'autorité : le préfixe doit être **suivi** de `/`, `?`, `#` ou de la fin.
        // Un simple `startsWith` acceptait `pressia://oauthxyz` pour la base `pressia://oauth`.
        // Sans conséquence en pratique (le `state` UUID reste exigé), mais une vérification de
        // préfixe n'est pas une vérification d'autorité.
        val next = url.getOrNull(redirectBase.length)
        if (next != null && next != '/' && next != '?' && next != '#') return null
        return try {
            val query = java.net.URI(url).rawQuery.orEmpty()
            val params = query.split("&").mapNotNull {
                val i = it.indexOf("=")
                if (i < 0) null else java.net.URLDecoder.decode(it.substring(0, i), "UTF-8") to
                    java.net.URLDecoder.decode(it.substring(i + 1), "UTF-8")
            }.toMap()
            RedirectResult(
                code = params["code"],
                error = params["error"] ?: params["error_description"],
                state = params["state"]
            )
        } catch (_: Exception) { RedirectResult(null, com.pressia.AppLanguage.stringOr(com.pressia.R.string.oauth_redirect_unreadable, "URL de retour illisible")) }
    }

    /** Échange code→token Feedly (réseau sur IO : jamais sur le thread d'appel). */
    suspend fun feedlyToken(code: String, clientId: String, secret: String, redirect: String = BuildConfig.FEEDLY_REDIRECT_URI): String? =
        withContext(Dispatchers.IO) {
            try {
                val body = okhttp3.FormBody.Builder()
                    .add("code", code).add("client_id", clientId).add("client_secret", secret)
                    .add("redirect_uri", redirect).add("grant_type", "authorization_code").build()
                val req = okhttp3.Request.Builder().url("https://feedly.com/v3/auth/token").post(body).build()
                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        android.util.Log.w("PressIA", "Feedly échange refusé : HTTP ${resp.code}")
                        return@use null
                    }
                    val txt = tokenBody(resp)
                    Regex("\"access_token\"\\s*:\\s*\"([^\"]+)\"").find(txt)?.groupValues?.getOrNull(1)
                }
            } catch (_: Exception) { null }
        }

    /**
     * Plafond de lecture d'une réponse d'échange de jeton : le corps est un JSON minuscule.
     * Sans plafond, une réponse Redirect (ou un service malveillant) ferait monter la chaîne
     * en mémoire sans borne.
     */
    private const val MAX_TOKEN_BODY = 64 * 1024

    /**
     * Corps d'une réponse d'échange de jeton, **lu sous plafond** : `body.string()` lit tout
     * avant qu'on ne tronque, ce qui ne bornait rien. Un dépassement vaut corps vide (aucun
     * jeton) — une réponse de cette taille n'en porte pas.
     */
    private fun tokenBody(resp: okhttp3.Response): String {
        val stream = resp.body?.byteStream() ?: return ""
        return com.pressia.data.readCapped(stream, MAX_TOKEN_BODY)?.toString(Charsets.UTF_8).orEmpty()
    }

    /**
     * Jeton OAuth d'un service : le jeton d'accès (cour) et le jeton de renouvellement
     * (long, seule voie pour obtenir un jeton neuf sans refaire la connexion).
     */
    data class Tokens(val access: String, val refresh: String = "")

    /**
     * Échange code→jetons Inoreader : les **deux** jetons sont récupérés.
     *
     * Ne garder que le jeton d'accès condamnerait le compte à l'expiration (de l'ordre de
     * l'heure chez Inoreader) : sans le jeton de renouvellement, il faudrait refaire toute
     * la procédure de connexion.
     */
    suspend fun inoreaderTokens(
        code: String,
        appId: String,
        appKey: String,
        redirect: String = BuildConfig.INOREADER_REDIRECT_URI
    ): Tokens? = withContext(Dispatchers.IO) {
        try {
            val body = okhttp3.FormBody.Builder()
                .add("code", code).add("client_id", appId).add("client_secret", appKey)
                .add("redirect_uri", redirect).add("grant_type", "authorization_code").build()
            val req = okhttp3.Request.Builder().url("https://www.inoreader.com/oauth2/token").post(body).build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    android.util.Log.w("PressIA", "Inoreader échange refusé : HTTP ${resp.code}")
                    return@use null
                }
                val txt = tokenBody(resp)
                parseTokens(txt)
            }
        } catch (_: Exception) { null }
    }

    /**
     * Renouvellement du jeton d'accès Inoreader (`grant_type=refresh_token`).
     *
     * Inoreader peut ne pas renvoyer de jeton de renouvellement : l'ancien est alors
     * conservé (il reste valable).
     */
    suspend fun inoreaderRefresh(
        refreshToken: String,
        appId: String,
        appKey: String
    ): Tokens? = withContext(Dispatchers.IO) {
        try {
            val body = okhttp3.FormBody.Builder()
                .add("grant_type", "refresh_token").add("refresh_token", refreshToken)
                .add("client_id", appId).add("client_secret", appKey).build()
            val req = okhttp3.Request.Builder().url("https://www.inoreader.com/oauth2/token").post(body).build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    android.util.Log.w("PressIA", "Inoreader renouvellement refusé : HTTP ${resp.code}")
                    return@use null
                }
                val txt = tokenBody(resp)
                parseTokens(txt)?.let { if (it.refresh.isBlank()) it.copy(refresh = refreshToken) else it }
            }
        } catch (_: Exception) { null }
    }

    /** Parse une réponse JSON de jetons OAuth (`access_token`, `refresh_token`). */
    internal fun parseTokens(txt: String): Tokens? {
        val access = Regex("\"access_token\"\\s*:\\s*\"([^\"]+)\"").find(txt)?.groupValues?.getOrNull(1)
        if (access.isNullOrBlank()) return null
        val refresh = Regex("\"refresh_token\"\\s*:\\s*\"([^\"]+)\"").find(txt)?.groupValues?.getOrNull(1).orEmpty()
        return Tokens(access, refresh)
    }

    /**
     * Génère un vérificateur PKCE (RFC 7636) : 32 octets aléatoires en base64url (43 caractères).
     * Pur JVM, testable sans Android.
     */
    fun pkceVerifier(): String {
        val bytes = ByteArray(32)
        java.security.SecureRandom().nextBytes(bytes)
        return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    /** Défi S256 correspondant à un vérificateur PKCE (base64url sans padding). */
    fun pkceChallenge(verifier: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(verifier.toByteArray(java.nio.charset.StandardCharsets.US_ASCII))
        return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }

    /**
     * Échange code→token Feedly en PKCE (client public, sans secret) : c'est nous qui détenons
     * le vérificateur, donc nous qui échangeons — la page `feedly.com/i/login` ne sait pas le
     * faire pour un code qu'elle n'a pas initié (`token_exchange_error` sinon).
     */
    suspend fun feedlyTokenPkce(code: String, verifier: String, redirect: String): String? =
        withContext(Dispatchers.IO) {
            try {
                val body = okhttp3.FormBody.Builder()
                    .add("code", code).add("client_id", "feedly")
                    .add("code_verifier", verifier)
                    .add("redirect_uri", redirect).add("grant_type", "authorization_code").build()
                val req = okhttp3.Request.Builder().url("https://feedly.com/v3/auth/token").post(body).build()
                http.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        android.util.Log.w("PressIA", "Feedly échange PKCE refusé : HTTP ${resp.code}")
                        return@use null
                    }
                    val txt = tokenBody(resp)
                    val token = Regex("\"access_token\"\\s*:\\s*\"([^\"]+)\"").find(txt)?.groupValues?.getOrNull(1)
                    if (token.isNullOrBlank()) {
                        // Jamais le corps : si c'est un jeton mais que la forme n'est pas reconnue,
                        // il partait tel quel dans logcat (`txt.take(200)`).
                        android.util.Log.w("PressIA", "Feedly échange PKCE sans jeton")
                    }
                    token?.takeIf { it.isNotBlank() }
                }
            } catch (e: Exception) {
                android.util.Log.w("PressIA", "Feedly échange PKCE impossible : ${e.javaClass.simpleName}")
                null
            }
        }
}
