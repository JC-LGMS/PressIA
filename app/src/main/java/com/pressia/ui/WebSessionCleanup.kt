// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

import android.webkit.CookieManager
import android.webkit.WebStorage
import com.pressia.data.remote.INOREADER_COOKIE_HOSTS
import com.pressia.data.remote.INOREADER_SESSION_COOKIES

/** Hôtes où chercher le cookie de session Feedly après connexion. */
internal val FEEDLY_COOKIE_HOSTS = listOf(
    "https://feedly.com", "https://cloud.feedly.com", "https://www.feedly.com"
)

/**
 * Cookies de session Feedly. Le nom a changé au fil du temps (`feedly.authed` sur les comptes
 * récents, `feedly.session` sur les plus anciens) ; ils ne servent plus que de filet de sécurité,
 * le jeton réellement exploitable étant dans `localStorage`.
 */
internal val FEEDLY_SESSION_COOKIES = listOf("feedly.authed", "feedly.session")

/**
 * Expire les cookies visibles sur [hosts] (tous, ou seulement ceux de [names]) sur l'hôte **et**
 * sur les domaines parents : un cookie posé sur `.www.inoreader.com` n'est pas effacé par une
 * expiration *host-only* de même nom (deux entrées distinctes dans le CookieManager).
 */
internal fun clearWebSessionCookies(hosts: List<String>, names: Set<String>? = null) {
    val cm = runCatching { CookieManager.getInstance() }.getOrNull() ?: return
    hosts.forEach { url ->
        val header = runCatching { cm.getCookie(url) }.getOrNull().orEmpty()
        val host = runCatching { java.net.URI(url).host }.getOrNull().orEmpty()
        val parts = host.split('.').filter { it.isNotBlank() }
        val parent = if (parts.size >= 2) parts.takeLast(2).joinToString(".") else host
        header.split(";").map { it.trim().substringBefore('=').trim() }
            .filter { it.isNotEmpty() && (names == null || it.lowercase() in names) }
            .distinct()
            .forEach { name ->
                val variants = LinkedHashSet<String>()
                variants += "$name=; Max-Age=0; Path=/"
                if (host.isNotBlank()) {
                    variants += "$name=; Max-Age=0; Path=/; Domain=$host"
                    if (parts.size >= 3) variants += "$name=; Max-Age=0; Path=/; Domain=.$host"
                    if (parent != host) variants += "$name=; Max-Age=0; Path=/; Domain=.$parent"
                }
                variants.forEach { cookie -> runCatching { cm.setCookie(url, cookie) } }
            }
    }
    runCatching { cm.flush() }
}

/** Efface le `localStorage` des origines WebView de connexion. */
internal fun clearWebOrigins(origins: List<String>) {
    val storage = runCatching { WebStorage.getInstance() }.getOrNull() ?: return
    origins.forEach { origin -> runCatching { storage.deleteOrigin(origin) } }
}

/** Oublie la session Feedly (cookies, et `localStorage` des pages de connexion). */
internal fun clearFeedlyWebSession(namesOnly: Boolean = false) {
    clearWebSessionCookies(
        FEEDLY_COOKIE_HOSTS,
        if (namesOnly) FEEDLY_SESSION_COOKIES.map { it.lowercase() }.toSet() else null
    )
    clearWebOrigins(listOf("https://feedly.com", "https://www.feedly.com", "https://cloud.feedly.com"))
}

/** Oublie la session Inoreader (cookies, cookie de domaine `.www.inoreader.com` compris). */
internal fun clearInoreaderWebSession(namesOnly: Boolean = false) {
    clearWebSessionCookies(
        INOREADER_COOKIE_HOSTS,
        if (namesOnly) INOREADER_SESSION_COOKIES.map { it.lowercase() }.toSet() else null
    )
    clearWebOrigins(listOf("https://www.inoreader.com", "https://inoreader.com"))
}
