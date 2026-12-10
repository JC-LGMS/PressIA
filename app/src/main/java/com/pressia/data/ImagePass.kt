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

/** Nombre d'images lancées ensemble par la passe (voir `syncLocked`). */
private const val IMAGE_BATCH = 200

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
     * Images que la dernière passe n'a pas pu récupérer, l'article d'où chacune vient : un
     * timeout, un 404 ou une image illisible ne fait **pas** échouer la synchronisation -
     * l'heure de synchro est mise à jour, le message final n'en donne que le nombre et le
     * bandeau propose le détail. Vide = tout est passé.
     */
    @Volatile var failures: List<FailedImage> = emptyList()
        private set

    /** La passe s'est interrompue sur une erreur inattendue : dite au message final. */
    @Volatile var interrupted: Boolean = false
        private set

    /**
     * Récupère les images manquantes des articles — la miniature déclarée par le flux **et** les
     * images du corps —, les articles les plus récents d'abord, sans borne : la première
     * synchronisation télécharge tout le stock (c'est normal qu'elle soit lente), les suivantes
     * ne récupèrent que les nouveautés. Y compris tout le stock après un vidage du cache, le
     * suivi [ArticleEntity.imageCached] ayant alors été réinitialisé.
     *
     * La miniature déclarée va dans [ThumbStore] : un fichier au gabarit, jamais évincé, que
     * l'écran article affiche en priorité (voir `thumbModel`) — le retélécharger n'aurait aucun
     * sens. Les images du corps vont dans le cache disque de Coil, comme les favicons
     * ([prefetchImage]) : ce sont des images pleine taille, en trop grand nombre pour un fichier
     * dédié, et Coil les sert ensuite sans requête à l'affichage. Une URL déjà servie par un
     * fichier local est donc sautée, et une URL partagée par plusieurs articles n'est demandée
     * qu'une fois (l'attente du réseau reste bornée à six requêtes à la fois).
     *
     * Inactif si « Images hors-ligne » est coupé, ou si « Wi-Fi uniquement » est actif hors
     * Wi-Fi/Ethernet : une passe manuelle sur données mobiles ne doit pas vider le forfait.
     * Idempotent : seules les URLs manquantes sont téléchargées.
     *
     * [onProgress] est appelé sur le fil IO avec le nombre déjà téléchargé et le total —
     * d'abord `0/total` dès le départ (le total est connu aussitôt la requête faite), puis au
     * plus toutes les 200 ms, et toujours à la fin. Le palier est temporel plutôt que par
     * nombre : ~5 affichages/s quel que soit le débit — ni inondation du bandeau quand les
     * fichiers répondent aussitôt (déjà en cache), ni compteur figé quand le réseau traîne.
     * Seules les réussites incrémentent : des URL en échec ou lentes retardent les paliers,
     * mais le total s'affiche sans attendre.
     */
    private suspend fun sync(onProgress: ((done: Int, total: Int) -> Unit)? = null): Int =
        mutex.withLock { syncLocked(onProgress) }

    /**
     * Passe images **non bloquante** : une erreur inattendue (base, verrou, réponse illisible) est
     * journalisée et signalée au message final, mais ne fait pas échouer la synchronisation.
     * Les timeouts d'une image, eux, sont déjà comptés dans [failures] ; l'heure de
     * synchro doit avancer dès lors que les articles et le reste sont passés.
     */
    suspend fun syncSafely(onProgress: ((done: Int, total: Int) -> Unit)? = null) {
        runCatching { sync(onProgress) }.onFailure { e ->
            if (e is CancellationException) throw e
            interrupted = true
            android.util.Log.e("PressIA", "images non récupérées", e)
        }
    }

    /**
     * Corps de [sync], sous son verrou (voir [mutex]) : jamais deux passes en
     * parallèle sur les mêmes articles.
     */
    private suspend fun syncLocked(onProgress: ((done: Int, total: Int) -> Unit)? = null): Int = withContext(Dispatchers.IO) {
        // Résultat de la passe précédente : chaque passe repart d'une ardoise propre.
        failures = emptyList()
        interrupted = false
        if (!imagesAllowed()) return@withContext 0
        val rows = dao.articlesPendingImages()
        // Miniatures annoncées comme téléchargées dont le fichier a disparu (purge, cache vidé
        // à la main, synchronisation interrompue) : le drapeau seul ne suffit pas, sans ce
        // contrôle la vignette ne revenait jamais. Une fois par lancement (voir [thumbsAudited]) :
        // sur une grosse bibliothèque, ce relevé complet coûtait plus que tout le reste de la
        // passe, pour un résultat qui ne change pas d'une synchronisation à l'autre.
        val lostThumbs = if (thumbsAudited) emptyList() else {
            thumbsAudited = true
            dao.cachedThumbUrls().filter { ThumbStore.cachedFile(ctx, it.imageUrl) == null }
        }
        val lostThumbUrls = lostThumbs.map { it.imageUrl }
        if (rows.isEmpty() && lostThumbs.isEmpty()) return@withContext 0
        // URLs attendues, article par article (miniature déclarée puis corps) : relevées une
        // seule fois, elles servent au téléchargement comme au marquage final. Les colonnes
        // lourdes (summary, content) sont relues **par paquets de 200** : charger le HTML de
        // toute la file d'un coup (des milliers d'articles) tenait des centaines de Mo en RAM.
        val perArticle = ArrayList<Pair<String, List<String>>>(rows.size)
        val byId = rows.associateBy { it.id }
        // Paquets bornés par la taille du HTML (et non par un nombre fixe) : 200 lignes de
        // 300 Ko saturaient la fenêtre de curseur Android (~2 Mo).
        chunkByHtmlSize(rows.map { it.id to it.htmlSize }).forEach { chunk ->
            val media = dao.mediaOfIds(chunk).associateBy { it.id }
            chunk.forEach { id ->
                val m = media[id]
                val row = byId.getValue(id)
                perArticle += id to articleImageUrls(row.imageUrl, m?.content, m?.summary, row.url)
            }
        }
        val thumbs = (rows.mapNotNull { r -> r.imageUrl?.trim()?.takeIf { it.startsWith("http") } } + lostThumbUrls).toHashSet()
        // Ordre = priorité : la requête rend les articles les plus récents d'abord, et pour
        // chacun sa miniature puis les images de son corps. Deux tas (toutes les miniatures,
        // puis tous les corps) reléguaient les images du dernier article derrière celles de la
        // veille, alors que six téléchargements seulement tournent à la fois.
        val work = pendingImageWork(perArticle, lostThumbUrls, thumbs)
        if (work.isEmpty()) {
            // Articles sans image : marqués tout de suite, sinon leur HTML serait relu à chaque
            // synchronisation sans rien à faire.
            markCached(rows.map { it.id })
            return@withContext 0
        }
        val total = work.size
        onProgress?.invoke(0, total)
        val (maxW, maxH) = ThumbStore.maxThumbSize(ctx)
        val permits = Semaphore(6)
        // Images **terminées** (réussies ou non) : un échec compte aussi, sinon le compteur se
        // fige sur « 42/78 » pendant que les images restantes épuisent leur délai (30 s chacune,
        // six à la fois) et la synchronisation semble bloquée alors qu'elle avance.
        val doneCount = AtomicInteger(0)
        // Dernier affichage publié (horloge monotone) : les 6 téléchargements parallèles
        // partagent ce garde-fou via compareAndSet, sans verrou.
        val lastPublish = AtomicLong(0L)
        val done = ArrayList<String?>(work.size)
        // Téléchargement **par paquets** : la liste `work` peut porter plusieurs milliers
        // d'adresses (première synchro d'un gros compte), et un `async` par URL lançait autant de
        // coroutines que d'images avant d'attendre la première — le `Semaphore(6)` borne le
        // réseau, pas la mémoire. Les paquets gardent l'ordre de priorité de `work`.
        work.chunked(IMAGE_BATCH).forEach { batch ->
            done += coroutineScope {
                batch.map { (url, isThumb) ->
                    async {
                        val reason = permits.withPermit {
                            if (isThumb) ThumbStore.fetch(ctx, url, maxW, maxH)
                            // Image du corps déjà présente en local (miniature d'un autre article,
                            // image partagée) : rien à demander.
                            else if (ThumbStore.cachedFile(ctx, url) != null) null
                            else prefetchImage(url)
                        }
                        if (onProgress != null) {
                            val n = doneCount.incrementAndGet()
                            if (n == total) {
                                onProgress(n, total)
                            } else {
                                val now = android.os.SystemClock.uptimeMillis()
                                val prev = lastPublish.get()
                                if (now - prev >= 200 && lastPublish.compareAndSet(prev, now)) {
                                    onProgress(n, total)
                                }
                            }
                        }
                        reason
                    }
                }.awaitAll()
            }
        }
        onProgress?.invoke(doneCount.get().coerceAtMost(total), total)
        // Marquage groupé, article par article : un article dont une seule image manque reste
        // en attente (elle serait sinon jamais reprise). Une requête par paquet.
        val okUrls = work.filterIndexed { i, _ -> done[i] == null }.mapTo(HashSet()) { it.first }
        val complete = perArticle.filter { (_, urls) ->
            urls.all { it in okUrls || ThumbStore.cachedFile(ctx, it) != null }
        }.mapTo(HashSet()) { (id, _) -> id }
        markCached(complete.toList())
        // Images en échec, rattachées à leur article avec leur cause : le message de fin de
        // synchro n'en donne que le nombre, la modale « Voir le détail » les nomme — la
        // synchronisation, elle, reste réussie.
        val failed = work.indices.mapNotNull { i -> done[i]?.let { work[i].first to it } }.toMap()
        // Une miniature perdue, retéléchargée en échec, n'appartient à aucun article de la file
        // (son article est marqué « images là ») : ses échecs se nomment par la ligne de la base.
        val lostFailures = lostThumbs.mapNotNull { t ->
            failed[t.imageUrl]?.let {
                FailedImage(t.feedTitle.ifBlank { t.feedId }, t.title.ifBlank { t.imageUrl }, t.imageUrl, it)
            }
        }
        failures = (perArticle.flatMap { (id, urls) ->
            val row = byId[id] ?: return@flatMap emptyList()
            val feed = row.feedTitle.ifBlank { row.feedId }
            val title = row.title.ifBlank { row.url }
            urls.mapNotNull { url -> failed[url]?.let { FailedImage(feed, title, url, it) } }
        } + lostFailures).distinctBy { it.url }
        // Journal : une ligne par image manquante (article et cause), rattachée à son flux quand
        // la miniature le permet — les images du corps n'ont pas de flux dans cette passe.
        val feedOfThumb = HashMap<String, String>()
        byId.forEach { (_, r) ->
            r.imageUrl?.takeIf { it.isNotBlank() }?.let { feedOfThumb[it] = r.feedId }
        }
        failures.take(50).forEach { f ->
            logFailure(f, feedOfThumb[f.url])
        }
        done.count { it == null }
    }

    /**
     * Précharge une image dans le cache disque de Coil, sans l'afficher (même mécanisme que les
     * favicons). La taille demandée est minuscule à dessein : c'est le cache **disque** qui
     * évite la requête à l'affichage, et il garde les octets d'origine quelle que soit la taille
     * demandée ; le décodage n'a donc pas à porter l'image entière, et le cache mémoire (borné)
     * n'a rien à retenir d'une image que personne n'a encore regardée.
     *
     * Rend `null` en cas de succès, sinon la cause courte de l'échec (« HTTP 404 », « délai
     * dépassé »…), reprise dans le détail de fin de synchro.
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
            // (déconnexion en cours de passe) deviendrait une « cause d'échec d'image » —
            // la passe images continuerait au lieu de s'arrêter, sous son verrou.
            if (it is CancellationException) throw it
            return imageFailureCause(it)
        }
        if (result is coil.request.SuccessResult) return null
        val e = (result as? coil.request.ErrorResult)?.throwable
        // Coil enveloppe une réponse non 2xx : le code HTTP est plus parlant que « échec ».
        return (e as? coil.network.HttpException)?.response?.code
            ?.let { "HTTP $it" }
            ?: imageFailureCause(e)
    }

    /** Remise à zéro au début d'une passe de synchronisation (message final). */
    fun reset() {
        failures = emptyList()
        interrupted = false
    }

    /** Un vidage de cache impose de relever de nouveau les fichiers manquants. */
    fun resetAudit() {
        thumbsAudited = false
    }
}
