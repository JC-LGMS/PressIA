// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import android.content.Context
import com.pressia.data.local.PressDao
import com.pressia.data.local.ThumbStore
import com.pressia.data.local.imageFailureCause
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/** Nombre d'images lancées ensemble par la passe (voir [ImagePass.download]). */
private const val IMAGE_BATCH = 200

/**
 * Nombre d'articles lus par page. La passe ne tient donc jamais la bibliothèque entière : la
 * première synchronisation d'un gros compte chargeait toutes les lignes en attente et **toutes**
 * leurs URL (des dizaines de Mo) avant le premier téléchargement.
 */
private const val IMAGE_PAGE = 200

/**
 * Passe images : miniatures déclarées et images du corps, une seule passe à la fois.
 *
 * Ce composant possède son verrou : deux passes se chevauchaient à chaque synchro - le
 * pipeline en lançait une et le tableau « Read later », exécuté en parallèle, en
 * relançait une de son côté : les deux lisaient la même liste d'articles et
 * téléchargeaient deux fois les mêmes images. La seconde ne trouve plus rien à faire une
 * fois la première finie (les articles marqués sont déjà sortis de la file), elle rend
 * donc 0 aussitôt.
 *
 * Les articles sont lus **par pages** (`IMAGE_PAGE`) suivant un curseur `(published, id)` :
 * une page traitée ne revient pas, même si une image y a échoué (elle sera reprise à la passe
 * suivante). Une URL partagée par deux articles est demandée deux fois, mais la seconde réponse
 * vient du fichier local ou du cache disque de Coil — c'est le prix de la mémoire bornée.
 *
 * Le marquage « images de cet article présentes » passe par [markCached] : il touche la
 * même ligne que `storeArticles`, donc il est fait sous le verrou des articles par le
 * dépôt. Ce composant ne reçoit jamais `articlesMutex`.
 */
class ImagePass(
    private val ctx: Context,
    private val dao: PressDao,
    private val markCached: suspend (List<String>) -> Unit,
    private val imagesAllowed: suspend () -> Boolean,
    private val logFailure: suspend (FailedImage, String?) -> Unit
) {
    /** Une seule passe à la fois : voir la note de classe. */
    private val mutex = Mutex()
    /**
     * Le contrôle « fichier de vignette disparu du disque » a-t-il déjà eu lieu depuis le
     * lancement (ou depuis un vidage de cache) ? Il relève toutes les URLs marquées en cache et
     * fait deux `exists()` par URL : le refaire à chaque synchronisation coûtait des dizaines de
     * milliers d'appels système pour un résultat identique, sur une grosse bibliothèque.
     */
    @Volatile private var thumbsAudited = false

    /**
     * Miniatures perdues dont le retéléchargement a échoué : reprises à la passe suivante de
     * la même session (l'audit du disque, lui, n'a lieu qu'une fois).
     */
    private var retryLostThumbs: List<com.pressia.data.local.CachedThumb> = emptyList()

    /**
     * Images que la dernière passe n'a pas pu récupérer, l'article d'où chacune vient : un
     * timeout, un 404 ou une image illisible ne fait **pas** échouer la synchronisation - le
     * message final n'en donne que le nombre et le bandeau propose le détail. Vide = tout est
     * passé.
     */
    @Volatile var failures: List<FailedImage> = emptyList()
        private set

    /** La passe s'est interrompue sur une erreur inattendue : dite au message final. */
    @Volatile var interrupted: Boolean = false
        private set

    /**
     * Récupère les images manquantes des articles — la miniature déclarée par le flux **et** les
     * images du corps —, les articles les plus récents d'abord, page par page (voir [IMAGE_PAGE]).
     * Inactif si « Images hors-ligne » est coupé, ou si « Wi-Fi uniquement » est actif hors
     * Wi-Fi/Ethernet.
     *
     * [onProgress] reçoit les **articles** traités et le total en attente (un article sans image
     * compte aussi : il est marqué aussitôt). Le palier est temporel à l'intérieur d'une page.
     */
    private suspend fun sync(onProgress: ((done: Int, total: Int) -> Unit)? = null): Int =
        mutex.withLock { syncLocked(onProgress) }

    /**
     * Passe images **non bloquante** : une erreur inattendue (base, verrou, réponse illisible) est
     * journalisée et signalée au message final, mais ne fait pas échouer la synchronisation.
     */
    suspend fun syncSafely(onProgress: ((done: Int, total: Int) -> Unit)? = null) {
        runCatching { sync(onProgress) }.onFailure { e ->
            if (e is CancellationException) throw e
            interrupted = true
            android.util.Log.e("PressIA", "images non récupérées", e)
        }
    }

    /** Corps de [sync], sous son verrou (voir [mutex]) : jamais deux passes en parallèle. */
    private suspend fun syncLocked(onProgress: ((done: Int, total: Int) -> Unit)? = null): Int =
        withContext(Dispatchers.IO) {
            // Résultat de la passe précédente : chaque passe repart d'une ardoise propre.
            failures = emptyList()
            interrupted = false
            if (!imagesAllowed()) return@withContext 0
            // Miniatures annoncées comme téléchargées dont le fichier a disparu (purge, cache vidé
            // à la main, synchronisation interrompue) : le drapeau seul ne suffit pas.
            val lostThumbs = if (thumbsAudited) retryLostThumbs else {
                thumbsAudited = true
                dao.cachedThumbUrls().filter { ThumbStore.cachedFile(ctx, it.imageUrl) == null }
                    .also { retryLostThumbs = it }
            }
            val lostThumbUrls = lostThumbs.map { it.imageUrl }
            val pendingTotal = dao.pendingImageCount()
            if (pendingTotal == 0 && lostThumbUrls.isEmpty()) return@withContext 0
            val (maxW, maxH) = ThumbStore.maxThumbSize(ctx)
            val permits = Semaphore(6)
            val allFailures = ArrayList<FailedImage>()
            var processed = 0
            onProgress?.invoke(0, pendingTotal)
            // Parcours par curseur `(published, id)` : page traitée = page oubliée, même en cas
            // d'échec d'image (reprise à la passe suivante, sans bloquer les plus anciennes).
            var after: Pair<Long, String>? = null
            var logged = 0
            while (true) {
                val page = if (after == null) {
                    dao.articlesPendingImages(IMAGE_PAGE)
                } else {
                    dao.articlesPendingImagesAfter(after.first, after.second, IMAGE_PAGE)
                }
                if (page.isEmpty()) break
                val last = page.last()
                after = last.published to last.id
                val pageFailures = processPage(page, maxW, maxH, permits) { n, totalWork ->
                    // Avancement intra-page : les articles ne sont marqués qu'à la fin, mais le
                    // compteur ne doit pas rester figé pendant le téléchargement d'une page.
                    if (onProgress != null) {
                        val pageDone = if (totalWork <= 0) 0
                        else (n.toLong() * page.size / totalWork).toInt()
                        onProgress((processed + pageDone).coerceAtMost(pendingTotal), pendingTotal)
                    }
                }
                processed += page.size
                // Journal : une ligne par image manquante (article et cause), 50 au plus par passe.
                pageFailures.forEach { (f, feedId) ->
                    allFailures += f
                    if (logged++ < 50) logFailure(f, feedId)
                }
                onProgress?.invoke(processed.coerceAtMost(pendingTotal), pendingTotal)
            }
            // Une miniature perdue n'appartient à aucun article en attente (son article est
            // marqué « images là ») : elle se traite à part.
            if (lostThumbUrls.isNotEmpty()) {
                val reasons = download(lostThumbUrls.map { it to true }, maxW, maxH, permits)
                val failed = lostThumbUrls.indices
                    .mapNotNull { i -> reasons[i]?.let { lostThumbUrls[i] to it } }
                    .toMap()
                lostThumbs.forEach { t -> failed[t.imageUrl]?.let {
                    allFailures += FailedImage(
                        t.feedTitle.ifBlank { t.feedId },
                        t.title.ifBlank { t.imageUrl },
                        t.imageUrl,
                        it
                    )
                } }
                // Seules celles qui ont encore échoué restent à reprendre à la passe suivante.
                retryLostThumbs = lostThumbs.filter { failed.containsKey(it.imageUrl) }
            }
            failures = allFailures.distinctBy { it.url }
            processed
        }

    /**
     * Traite une page d'articles : relève leurs images, les télécharge, marque ceux dont **toutes**
     * les images sont là. Rend les échecs de la page, avec l'identifiant de flux de la miniature
     * déclarée quand l'URL fautive est celle-là (les images du corps n'en ont pas).
     */
    private suspend fun processPage(
        rows: List<com.pressia.data.local.PendingArticleImages>,
        maxW: Int,
        maxH: Int,
        permits: Semaphore,
        onTick: ((done: Int, total: Int) -> Unit)? = null
    ): List<Pair<FailedImage, String?>> {
        val byId = rows.associateBy { it.id }
        // URLs attendues, article par article (miniature déclarée puis corps), relevées une seule
        // fois. Colonnes lourdes relues par paquets dont la somme du HTML tient sous la fenêtre
        // de curseur Android (~2 Mo).
        val perArticle = ArrayList<Pair<String, List<String>>>(rows.size)
        chunkByHtmlSize(rows.map { it.id to it.htmlSize }).forEach { chunk ->
            val media = dao.mediaOfIds(chunk).associateBy { it.id }
            chunk.forEach { id ->
                val m = media[id]
                val row = byId.getValue(id)
                perArticle += id to articleImageUrls(row.imageUrl, m?.content, m?.summary, row.url)
            }
        }
        val thumbs = rows.mapNotNull { r ->
            r.imageUrl?.trim()?.takeIf { it.startsWith("http") }
        }.toHashSet()
        // Ordre = priorité : la requête rend les articles les plus récents d'abord, et pour
        // chacun sa miniature puis les images de son corps.
        val work = pendingImageWork(perArticle, emptyList(), thumbs)
        if (work.isEmpty()) {
            // Articles sans image : marqués tout de suite, sinon leur HTML serait relu à chaque
            // synchronisation sans rien à faire.
            markCached(rows.map { it.id })
            return emptyList()
        }
        val reasons = download(work, maxW, maxH, permits, onTick)
        // Marquage groupé, article par article : un article dont une seule image manque reste
        // en attente (elle serait sinon jamais reprise). Une requête par paquet.
        val okUrls = work.indices.filter { reasons[it] == null }
            .mapTo(HashSet()) { work[it].first }
        val complete = perArticle.filter { (_, urls) ->
            urls.all { it in okUrls || ThumbStore.cachedFile(ctx, it) != null }
        }.mapTo(HashSet()) { (id, _) -> id }
        markCached(complete.toList())
        // Images en échec, rattachées à leur article avec leur cause.
        val failed = work.indices.mapNotNull { i -> reasons[i]?.let { work[i].first to it } }.toMap()
        val out = ArrayList<Pair<FailedImage, String?>>()
        perArticle.forEach { (id, urls) ->
            val row = byId[id] ?: return@forEach
            val feed = row.feedTitle.ifBlank { row.feedId }
            val title = row.title.ifBlank { row.url }
            urls.forEach { url ->
                failed[url]?.let {
                    out += FailedImage(feed, title, url, it) to
                        row.feedId.takeIf { _ -> url == row.imageUrl?.trim() }
                }
            }
        }
        return out
    }

    /**
     * Télécharge une liste bornée `(url, estMiniature)` : six requêtes à la fois, par paquets de
     * [IMAGE_BATCH]. Rend, dans l'ordre, la cause d'échec de chaque URL (`null` = présente).
     */
    private suspend fun download(
        work: List<Pair<String, Boolean>>,
        maxW: Int,
        maxH: Int,
        permits: Semaphore,
        onTick: ((done: Int, total: Int) -> Unit)? = null
    ): List<String?> {
        val doneCount = AtomicInteger(0)
        val lastPublish = AtomicLong(0L)
        val total = work.size
        val results = ArrayList<String?>(total)
        work.chunked(IMAGE_BATCH).forEach { batch ->
            results += coroutineScope {
                batch.map { (url, isThumb) ->
                    async {
                        val reason = permits.withPermit {
                            if (isThumb) ThumbStore.fetch(ctx, url, maxW, maxH)
                            // Image du corps déjà présente en local (miniature d'un autre article,
                            // image partagée) : rien à demander.
                            else if (ThumbStore.cachedFile(ctx, url) != null) null
                            else prefetchImage(url)
                        }
                        if (onTick != null) {
                            val n = doneCount.incrementAndGet()
                            if (n == total) {
                                onTick(n, total)
                            } else {
                                val now = android.os.SystemClock.uptimeMillis()
                                val prev = lastPublish.get()
                                // ~5 affichages/s quel que soit le débit (même garde qu'avant).
                                if (now - prev >= 200 && lastPublish.compareAndSet(prev, now)) {
                                    onTick(n, total)
                                }
                            }
                        }
                        reason
                    }
                }.awaitAll()
            }
        }
        return results
    }

    /**
     * Précharge une image dans le cache disque de Coil, sans l'afficher (même mécanisme que les
     * favicons). La taille demandée est minuscule à dessein : c'est le cache **disque** qui
     * évite la requête à l'affichage.
     *
     * Rend `null` en cas de succès, sinon la cause courte de l'échec (« HTTP 404 », « délai
     * dépassé »…).
     */
    private suspend fun prefetchImage(url: String): String? {
        val result = runCatching {
            coil.Coil.imageLoader(ctx).execute(
                coil.request.ImageRequest.Builder(ctx)
                    .data(url)
                    .memoryCachePolicy(coil.request.CachePolicy.DISABLED)
                    .size(coil.size.Size(1, 1))
                    .build()
            )
        }.getOrElse {
            // Jamais avaler l'annulation : `execute` est suspendable, et une annulation
            // (déconnexion en cours de passe) deviendrait une « cause d'échec d'image ».
            if (it is CancellationException) throw it
            return imageFailureCause(it, ctx)
        }
        if (result is coil.request.SuccessResult) return null
        val e = (result as? coil.request.ErrorResult)?.throwable
        // Coil enveloppe une réponse non 2xx : le code HTTP est plus parlant que « échec ».
        return (e as? coil.network.HttpException)?.response?.code
            ?.let { "HTTP $it" }
            ?: imageFailureCause(e, ctx)
    }

    /** Remise à zéro au début d'une passe de synchronisation (message final). */
    fun reset() {
        failures = emptyList()
        interrupted = false
    }

    /** Un vidage de cache impose de relever de nouveau les fichiers manquants. */
    fun resetAudit() {
        thumbsAudited = false
        retryLostThumbs = emptyList()
    }
}
