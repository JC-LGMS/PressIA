// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import com.pressia.appString

import android.content.Context
import com.pressia.data.local.PressDao
import com.pressia.data.local.Prefs
import com.pressia.data.local.SubscriptionEntity
import com.pressia.data.remote.awaitResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

/**
 * Favicons : passe mensuelle due, préchargement et résolution de l'icône déclarée par un
 * site. Aucun verrou de synchronisation ; l'étape du bandeau est publiée par [step] et la
 * permission réseau vient du dépôt ([imagesAllowed], réglages « Images hors-ligne » et
 * « Wi-Fi uniquement »).
 */
class FaviconService(
    private val ctx: Context,
    private val prefs: Prefs,
    private val dao: PressDao,
    private val imagesAllowed: suspend () -> Boolean,
    private val step: (String?) -> Unit
) {
    /**
     * Passe de favicons, **seulement si elle est due** — première passe de l'appareil, abonnement
     * arrivé depuis la dernière passe, ou rafraîchissement mensuel (voir [faviconsDue]). Une icône
     * absente ne la relance pas : l'affichage la réclame à la première liste, et le bouton
     * « Actualiser favicons » la force.
     *
     * C'est la décoration la moins volatile de l'application : la relancer à chaque
     * synchronisation coûtait des dizaines de requêtes pour des icônes inchangées. Une passe due
     * se retient ([Prefs.FAVICONS_AT] + [Prefs.FAVICONS_FEEDS]) ; une passe refusée par les
     * réglages (« Images hors-ligne » coupé, « Wi-Fi uniquement » hors Wi-Fi) ne se retient pas,
     * et reste donc due. Annonce son étape (voir `syncPipeline`).
     */
    suspend fun syncFaviconsIfNeeded(): Int {
        val subs = dao.subscriptions()
        if (subs.isEmpty()) return 0
        val data = prefs.data.first()
        val lastAt = data[Prefs.FAVICONS_AT] ?: 0L
        val previousIds = parseFaviconFeedIds(data[Prefs.FAVICONS_FEEDS])
        val currentIds = subs.map { it.id }.toSet()
        if (!faviconsDue(lastAt, System.currentTimeMillis(), previousIds, currentIds)) return 0
        step(com.pressia.AppLanguage.stringOr(com.pressia.R.string.sync_favicons_progress, "Récupération des favicons…"))
        val n = syncFavicons()
        // Une passe refusée (-1) n'a rien fait : la retenir la ferait sauter un mois entier.
        if (n >= 0) {
            prefs.set(Prefs.FAVICONS_AT, System.currentTimeMillis())
            prefs.set(Prefs.FAVICONS_FEEDS, encodeFaviconFeedIds(subs.map { it.id }))
        }
        return n
    }

    /**
     * Pré-télécharge les favicons de tous les abonnements (mise en cache disque Coil, sans
     * afficher). Renvoie le nombre récupéré, ou -1 si les réglages l'interdisent (images
     * hors-ligne coupées, ou Wi-Fi uniquement hors Wi-Fi).
     *
     * Quasi gratuit en synchro courante : les favicons déjà en cache disque ne repartent pas
     * sur le réseau, seuls les nouveaux abonnements téléchargent vraiment.
     */
    suspend fun syncFavicons(): Int = withContext(Dispatchers.IO) {
        if (!imagesAllowed()) return@withContext -1
        val loader = coil.Coil.imageLoader(ctx)
        // Même résolution qu'à l'affichage (voir feedFaviconUrl) : le réglage de source vaut
        // pour les deux, sinon le préchargement remplirait le cache d'URL jamais affichées.
        val direct = prefs.data.first()[Prefs.FAVICON_SOURCE] != FAVICON_SOURCE_AGGREGATOR
        val subs = dao.subscriptions()
        // Source directe : l'icône déclarée par chaque site (lue dans son HTML, en cache —
        // `/favicon.ico` seul ne suffit pas, beaucoup de sites n'en exposent pas et l'icône
        // du compte peut être périmée). Déjà résolus = réutilisés, sans nouveau téléchargement.
        // Écrit depuis plusieurs coroutines à la fois : une `HashMap` perdait des entrées.
        val resolved: MutableMap<String, String> =
            if (direct) java.util.concurrent.ConcurrentHashMap(
                parseResolved(prefs.data.first()[Prefs.FAVICON_RESOLVED])
            )
            else java.util.concurrent.ConcurrentHashMap()
        // En parallèle (borné) : des icônes de quelques Ko sur des hôtes variés — 1 par 1,
        // chaque favicon lent retardait tous les suivants.
        val permits = Semaphore(6)
        val done = AtomicInteger(0)
        coroutineScope {
            subs.map { sub ->
                async {
                    permits.withPermit {
                        val siteIcon = if (direct) {
                            resolved[sub.id] ?: resolveSiteIcon(sub)?.also { resolved[sub.id] = it }
                        } else null
                        val url = faviconUrlFor(sub.iconUrl, sub.siteUrl, sub.url, sub.id, direct, siteIcon) ?: return@async
                        // Préchargement Coil : télécharge et met en cache disque sans afficher.
                        val ok = runCatching {
                            loader.execute(coil.request.ImageRequest.Builder(ctx).data(url).build())
                        }.onFailure {
                            // Ni titre ni adresse : l'un comme l'autre peut porter un jeton.
                            android.util.Log.w("PressIA", "favicon non récupéré : ${it.message}")
                        }.getOrNull() is coil.request.SuccessResult
                        if (ok) done.incrementAndGet()
                    }
                }
            }.awaitAll()
        }
        if (direct) prefs.set(Prefs.FAVICON_RESOLVED, encodeResolved(resolved))
        val n = done.get()
        android.util.Log.i("PressIA", "favicons : $n/${subs.size}")
        n
    }

    private val iconHttp: okhttp3.OkHttpClient by lazy {
        okhttp3.OkHttpClient.Builder()
            .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .callTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    /**
     * Icône déclarée par le site de l'abonnement (`<link rel="icon">` de sa page d'accueil),
     * ou null. Ne lit que le début du HTML (les icônes vivent dans `<head>`) : rapide même
     * sur les pages lourdes. Échec silencieux (null) : l'appelant retombe sur l'icône du
     * compte puis `/favicon.ico`.
     */
    private suspend fun resolveSiteIcon(sub: SubscriptionEntity): String? = withContext(Dispatchers.IO) {
        val page = sitePageUrl(sub.siteUrl, sub.url, sub.id) ?: return@withContext null
        val html = runCatching {
            // `awaitResponse` et non `execute()` : l'appel bloquant ne réagit pas à
            // l'annulation, et le fil restait occupé jusqu'au `callTimeout` (15 s) après une
            // déconnexion en cours de passe.
            iconHttp.newCall(okhttp3.Request.Builder().url(page).header("User-Agent", "PressIA").get().build())
                .awaitResponse().use { res ->
                    if (!res.isSuccessful) return@withContext null
                    val stream = res.body?.byteStream() ?: return@withContext null
                    stream.use { s ->
                        val out = java.io.ByteArrayOutputStream(128 * 1024)
                        val buf = ByteArray(32 * 1024)
                        var total = 0
                        while (total < 128 * 1024) {
                            val n = s.read(buf, 0, minOf(buf.size, 128 * 1024 - total))
                            if (n < 0) break
                            out.write(buf, 0, n)
                            total += n
                        }
                        out.toByteArray().toString(Charsets.UTF_8)
                    }
                }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: return@withContext null
        runCatching { parseSiteIcon(html, page) }.getOrNull()
    }
}
