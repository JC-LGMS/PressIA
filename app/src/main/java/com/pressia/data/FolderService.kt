// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import com.pressia.data.PressRepository.Folder
import com.pressia.data.local.CategoryEntity
import com.pressia.data.local.PressDao
import com.pressia.data.local.SubscriptionEntity
import com.pressia.data.remote.FeedProvider
import com.pressia.data.remote.newFolderId
import com.pressia.data.remote.renamedFolderId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Dossiers : lecture, création, renommage, suppression, déplacement et ordre.
 *
 * Aucun verrou de synchronisation : Room sérialise les écritures, et chaque opération qui
 * part chez un compte (`pushRename`, `pushDelete`, `pushMove`, `reorderCategories`) le fait
 * **avant** d'écrire en local - la synchronisation suivante réécrit ces colonnes avec ce
 * que dit le service.
 *
 * [accounts] et [provider] sont les deux seules portes du dépôt : le registre des comptes
 * (sans son verrou) et la fabrique de fournisseur.
 */
class FolderService(
    private val dao: PressDao,
    private val accounts: suspend () -> List<CloudAccount>,
    private val provider: (String?) -> FeedProvider
) {
    // ----- Lecture locale -----
    suspend fun categories() = dao.categories()
    suspend fun subscriptions(catId: String? = null) =
        if (catId == null) dao.subscriptions() else dao.subscriptionsForCategory(catId)

    // ----- Dossiers (dossiers) -----


/**
 * Dossiers prêts à afficher dans l'écran Accueil et le drawer.
 *
 * L'ordre des dossiers est celui de `dao.categories()`, donc celui choisi par l'utilisateur ; le
 * tri alphabétique n'est plus refait ici, il est déjà appliqué en base (rang, puis libellé).
 *
 * [merge] = un seul dossier par nom commun à tous les comptes ; sinon un dossier par compte,
 * le compte étant ajouté au libellé pour que deux dossiers homonymes restent distincts.
 */
    suspend fun folders(merge: Boolean = true): List<Folder> {
        val cats = dao.categories()
        if (merge) {
            // `groupBy` conserve l'ordre du premier dossier de chaque groupe : un dossier fusionné
            // reste donc à la place de celui qui vient en premier, pas en fin de liste.
            return cats.groupBy { it.label.trim().lowercase() }
                .map { (key, group) ->
                    val id = if (group.size > 1) MERGED_PREFIX + key else group.first().id
                    Folder(id, group.first().label, group.map { it.id }, providersFor(group))
                }
        }
        // Non fusionné : le compte n'est ajouté au libellé que pour les noms homonymes, sinon
        // « RSS local / News » deviendrait illisible au quotidien. Les dossiers d'un même compte
        // restent dans l'ordre choisi ; c'est l'ordre des comptes qui est fixé.
        val homonymes = cats.groupBy { it.label.trim().lowercase() }.filterValues { it.size > 1 }.keys
        val labels = accountLabels()
        return cats.sortedBy { providerOrder(it.provider) }
            .map {
                val label = if (it.label.trim().lowercase() in homonymes) {
                    "${it.label} · ${labels[it.provider] ?: providerLabel(it.provider)}"
                } else it.label
                Folder(it.id, label, listOf(it.id), listOf(it.provider))
            }
    }

    /**
     * Libellé d'un compte pour distinguer des dossiers homonymes. Un service represented par un
     * seul compte s'affiche tel quel ; au-delà on suffixe par le nom du compte, sans quoi deux
     * comptes Feedly donneraient deux dossiers visuellement identiques.
     */
    private suspend fun accountLabels(): Map<String, String> {
        val accounts = accounts()
        val perService = accounts.groupingBy { it.service }.eachCount()
        return accounts.associate { acc ->
            val base = serviceLabel(acc.service)
            val sameService = perService[acc.service] ?: 0
            acc.id to if (sameService > 1 && acc.name.isNotBlank()) "$base · ${acc.name}" else base
        }
    }

    /** Libellé d'un compte, pour distinguer les dossiers homonymes quand on ne les fusionne pas. */
    private fun providerLabel(p: String?): String =
        if (isLocalProvider(p)) com.pressia.AppLanguage.stringOr(com.pressia.R.string.service_rss_local, "RSS local") else serviceLabel(providerBase(p))

    private fun providerOrder(p: String?): Int = when {
        isLocalProvider(p) -> 0
        providerBase(p) == "feedly" -> 1
        else -> 2
    }

    private fun providersFor(group: List<CategoryEntity>): List<String> = group.map { it.provider }.distinct()

    /**
     * Dossiers réellement couverts par un identifiant de dossier affiché : un dossier fusionné
     * (`merged:Nom`) englobe tous les dossiers homonymes, quel que soit le compte.
     */
    suspend fun resolveCategoryIds(catId: String?): List<String>? {
        if (catId == null) return null
        if (!catId.startsWith(MERGED_PREFIX)) return listOf(catId)
        val key = catId.removePrefix(MERGED_PREFIX)
        val ids = dao.categories().filter { it.label.trim().lowercase() == key }.map { it.id }
        return ids.ifEmpty { listOf(catId) }
    }

    /** Flux d'un dossier affiché (fusionné ou non). */
    suspend fun folderFeeds(catId: String): List<String> {
        val ids = resolveCategoryIds(catId).orEmpty()
        return if (ids.isEmpty()) emptyList() else dao.subscriptionsForCategories(ids).map { it.id }
    }

    /**
     * Crée un dossier, chez le compte [provider] quand il en est capable, sinon en local ;
     * renvoie son identifiant.
     */
    suspend fun createFolder(label: String, provider: String = LOCAL_PROVIDER): String? = withContext(Dispatchers.IO) {
        val name = label.trim().replace(Regex("\\s+"), " ")
        if (name.isEmpty()) return@withContext null
        if (!isLocalProvider(provider)) materializeFolder(provider, name)?.let { return@withContext it }
        // Même nom : le dossier existant est réutilisé. Deux dossiers homonymes se regroupent en
        // un dossier « fusionné », que l'application ne sait plus renommer ni supprimer — et
        // l'appelant, qui ne retrouvait pas l'identifiant rendu, annonçait « Dossier non créé ».
        dao.categories().firstOrNull {
            isLocalProvider(it.provider) && it.label.trim().lowercase() == name.lowercase()
        }?.let { return@withContext it.id }
        val slug = name.lowercase().replace("[^a-z0-9]+".toRegex(), "-").trim('-').ifEmpty { "dossier" }
        var id = ""
        var attempt = 0
        while (id.isEmpty() && attempt < 8) {
            val cand = "local-$slug-" + java.lang.Long.toHexString(System.nanoTime() and 0xffffff).take(5)
            if (dao.categoryExists(cand) == 0) id = cand
            attempt++
        }
        if (id.isEmpty()) return@withContext null
        dao.insertCategory(CategoryEntity(id = id, label = name, provider = LOCAL_PROVIDER))
        id
    }

    /**
     * Crée un dossier chez un compte, ou rend null quand ce n'est pas possible (service qui ne
     * garde pas de dossier vide, compte sans flux, compte disparu).
     *
     * Aucun agrégateur n'a d'appel « créer un dossier » : le dossier naît en y rangeant un flux.
     * Feedly garde un dossier vide, on y range donc un flux du compte puis on le remet à sa place
     * — deux appels, rien de visible pour l'utilisateur. Inoreader, lui, supprime une étiquette
     * dès qu'elle est vide (vérifié en direct) : le dossier y naîtra au premier flux rangé dedans
     * (voir [moveFeedsToFolder]), d'où le repli local.
     */
    private suspend fun materializeFolder(provider: String, name: String): String? {
        val account = accounts().firstOrNull { it.id == provider } ?: return null
        // Le compte a déjà un dossier de ce nom : le réutiliser, sinon chaque création en
        // ajouterait un homonyme.
        dao.categories()
            .firstOrNull { it.provider == provider && it.label.trim().equals(name, ignoreCase = true) }
            ?.let { return it.id }
        // Miniflux et NewsBlur créent un dossier vide directement (identifiant attribué par
        // le serveur) ; Feedly et Google Reader passent par un flux déplacé.
        if (providerBase(account.provider) != "feedly") {
            val created = createRemoteCategory(account, name)
            if (created != null) {
                dao.insertCategory(created.copy(provider = provider))
                return created.id
            }
            return null
        }
        val id = newFolderId(account.provider, account.userId, name) ?: return null
        val feed = dao.subscriptions().firstOrNull { it.provider == provider } ?: return null
        val target = CategoryEntity(id = id, label = name, provider = provider)
        val oldCategory = dao.categories().firstOrNull { it.id == feed.categoryId }
        if (!pushMove(feed, target)) return null
        // Retour du flux à sa place ; le déplacement part du dossier où on vient de le ranger
        // (l'ancien `feed.categoryId` est périmé : Feedly garderait alors le nouveau dossier en
        // plus de l'ancien).
        val back = pushMove(feed.copy(categoryId = target.id), oldCategory)
        if (!back) {
            // Le flux est resté dans le dossier créé chez Feedly : on retire ce dossier plutôt
            // que de laisser un dossier « vide » contenir un flux à la synchro suivante. Feedly
            // laisse alors le flux sans dossier : on le remet dans son dossier d'origine.
            val removed = runCatching {
                provider(account.provider).deleteCategory(account.token, target, listOf(feed.id))
                true
            }.getOrDefault(false)
            if (removed && oldCategory != null && !pushMove(feed.copy(categoryId = null), oldCategory)) {
                android.util.Log.w("PressIA", "dossier ${target.id} supprimé, flux ${feed.id} laissé sans dossier")
            }
            return null
        }
        dao.insertCategory(target)
        return id
    }

    /**
     * Dossier local portant le même nom qu'un dossier de compte, créé s'il n'existe pas.
     *
     * Indispensable pour deux raisons : ranger un flux RSS local dans un dossier qui n'existe
     * que chez Feedly doit rester possible sans rattacher le flux au compte (sinon son dossier
     * disparaît à la synchronisation suivante), et le mode « Séparer » doit alors montrer bien
     * deux dossiers homonymes — celui du compte et celui du flux local.
     */
    suspend fun localMirror(label: String): String? {
        val name = label.trim().replace(Regex("\\s+"), " ")
        if (name.isEmpty()) return null
        val key = name.lowercase()
        dao.categories().firstOrNull { isLocalProvider(it.provider) && it.label.trim().lowercase() == key }
            ?.let { return it.id }
        return createFolder(name)
    }

    /**
     * Renomme un dossier. Sur un dossier fusionné, toutes ses composantes sont renommées
     * ensemble — chez chaque compte d'abord, comme ci-dessous : en renommer une seule le
     * séparerait aussitôt du groupe.
     *
     * Un dossier de compte est renommé **chez le compte d'abord** : la synchronisation réécrit
     * les libellés avec ce que dit le service, donc un renommage local seul serait défait. Rend
     * false quand le compte refuse ; rien n'est alors écrit en local.
     */
    suspend fun renameFolder(id: String, label: String): Boolean = withContext(Dispatchers.IO) {
        val name = label.trim().replace(Regex("\\s+"), " ")
        if (name.isEmpty()) return@withContext false
        val cats = dao.categories()
        val targets = if (id.startsWith(MERGED_PREFIX)) {
            val key = id.removePrefix(MERGED_PREFIX)
            cats.filter { it.label.trim().lowercase() == key }
        } else cats.filter { it.id == id }
        // Pousser **toutes** les composantes d'abord, n'écrire en local que si tout est accepté :
        // un refus au second service laissait sinon le dossier à moitié renommé, avec un message
        // « refusé » contredit par l'état local.
        var ok = true
        val pushes = ArrayList<Triple<CategoryEntity, List<String>, String?>>()
        for (cat in targets) {
            if (!isLocalProvider(cat.provider)) {
                val account = accounts().firstOrNull { it.id == cat.provider }
                if (account != null) {
                    val feeds = dao.subscriptionsForCategory(cat.id).map { it.id }
                    // Refus : rétablit les comptes déjà renommés, sinon la synchronisation
                    // suivante séparerait le dossier fusionné que l'utilisateur voit encore en un.
                    if (!pushRename(account, cat, feeds, name)) {
                        pushes.forEach { (doneCat, doneFeeds, newId) ->
                            if (!isLocalProvider(doneCat.provider)) {
                                accounts().firstOrNull { it.id == doneCat.provider }?.let { done ->
                                    // L'état distant est déjà au nouveau nom : c'est de lui qu'on repart.
                                    val current = doneCat.copy(id = newId ?: doneCat.id, label = name)
                                    if (!pushRename(done, current, doneFeeds, doneCat.label)) {
                                        android.util.Log.w("PressIA", "retour arrière du renommage refusé par ${done.provider}")
                                    }
                                }
                            }
                        }
                        ok = false
                        break
                    }
                    // L'API Google Reader tire l'identifiant du nom : le dossier en change.
                    val newId = renamedFolderId(account.provider, cat.id, cat.label, name)
                    pushes += Triple(cat, feeds, if (newId != cat.id) newId else null)
                    continue
                }
            }
            pushes += Triple(cat, emptyList(), null)
        }
        if (ok) {
            pushes.forEach { (cat, feeds, newId) ->
                if (newId != null) {
                    dao.insertCategory(CategoryEntity(id = newId, label = name, provider = cat.provider))
                    feeds.chunked(500).forEach { dao.moveFeeds(it, newId) }
                    dao.deleteCategory(cat.id)
                } else {
                    dao.renameCategory(cat.id, name)
                }
            }
        }
        ok
    }

    /** Pousse le renommage d'un dossier chez son compte ; false quand le service refuse. */
    private suspend fun pushRename(account: CloudAccount, cat: CategoryEntity, feeds: List<String>, name: String): Boolean =
        try {
            provider(account.provider).renameCategory(account.token, feeds, cat, name)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("PressIA", "renommage refusé par ${account.provider} : ${e.message}")
            false
        }

    /**
     * Supprime un dossier ; les flux qu'il contenait restent abonnés et remontent dans
     * « Flux sans dossier ». Un dossier fusionné n'est supprimé que s'il n'appartient qu'à un compte.
     *
     * Un dossier de compte est supprimé **chez le compte d'abord** (la synchronisation le
     * recréerait sinon) : Feedly par `DELETE /v3/categories/<id>`, Inoreader et FreshRSS en
     * retirant l'étiquette de chaque flux. Rend false quand le compte refuse ; rien n'est alors
     * supprimé en local.
     */
    suspend fun deleteFolder(id: String, providers: List<String>, merged: Boolean): Boolean = withContext(Dispatchers.IO) {
        // Un dossier fusionné de plusieurs **comptes** reste refusé (une suppression par
        // compte). Les composantes locales, elles, n'ont aucun appel réseau : un dossier
        // fusionné local + compte se supprime donc normalement.
        if (merged && providers.filterNot { isLocalProvider(it) }.distinct().size > 1) return@withContext false
        // Un identifiant fusionné (`merged:Nom`) n'existe pas dans `categories` : il désigne un
        // ou plusieurs dossiers homonymes, y compris chez un seul compte (deux dossiers du même
        // nom). Les résoudre d'abord, sinon la suppression ne trouvait rien et rendait `true`
        // sans rien supprimer.
        val ids = resolveCategoryIds(id).orEmpty()
        val cats = dao.categories().filter { it.id in ids }
        if (cats.isEmpty()) return@withContext true
        // Pousser **toutes** les suppressions avant d'écrire : une boucle qui supprimait au fur
        // et à mesure laissait le premier dossier déjà effacé quand le second compte refusait,
        // et l'écran annonçait « refusé » sur un dossier à moitié disparu.
        val targets = ArrayList<Pair<CategoryEntity, List<String>>>()
        for (cat in cats) {
            val feeds = dao.subscriptionsForCategory(cat.id).map { it.id }
            if (!isLocalProvider(cat.provider)) {
                val account = accounts().firstOrNull { it.id == cat.provider }
                    ?: return@withContext false
                if (!pushDelete(account, cat, feeds)) {
                    android.util.Log.w("PressIA", "suppression de dossier interrompue : ${cat.id}")
                    return@withContext false
                }
            }
            targets += cat to feeds
        }
        targets.forEach { (cat, feeds) ->
            // Les flux contenus sont explicitement détachés : la clé étrangère les détachait de la
            // même façon, mais on veut un état net explicite et indépendant du ordre des requêtes.
            feeds.chunked(500).forEach { dao.moveFeeds(it, null) }
            dao.deleteCategory(cat.id)
        }
        true
    }

    /** Pousse la suppression d'un dossier chez son compte ; false quand le service refuse. */
    private suspend fun pushDelete(account: CloudAccount, cat: CategoryEntity, feeds: List<String>): Boolean =
        try {
            provider(account.provider).deleteCategory(account.token, cat, feeds)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("PressIA", "suppression de dossier refusée par ${account.provider} : ${e.message}")
            false
        }

    /**
     * Déplace des flux dans un dossier (ou les en sort avec [categoryId] à null).
     *
     * Un flux est toujours rangé dans un dossier de son propre compte. Sur un dossier
     * fusionné, chaque flux vise donc le dossier de son compte s'il en existe un, à défaut un
     * dossier homonyme qui lui est propre ; sans cela un flux RSS local rangé chez Feedly
     * verrait son dossier s'effacer à la synchronisation suivante.
     *
     * Pour un flux de compte, le déplacement part d'abord chez le service : la synchronisation
     * réécrit le dossier de chaque flux avec ce que dit le compte, donc un déplacement local
     * seul serait défait. Rend false si le compte a refusé, si les flux ont disparu ou si le
     * dossier visé n'existe plus — le flux reste alors où il est.
     */
    suspend fun moveFeedsToFolder(feedIds: List<String>, categoryId: String?): Boolean = withContext(Dispatchers.IO) {
        if (feedIds.isEmpty()) return@withContext false
        val subs = dao.subscriptions().filter { it.id in feedIds }.associateBy { it.id }
        if (subs.isEmpty()) return@withContext false
        if (categoryId == null) {
            if (!subs.values.all { pushMove(it, null) }) return@withContext false
            feedIds.chunked(500).forEach { dao.moveFeeds(it, null) }
            return@withContext true
        }
        val ids = resolveCategoryIds(categoryId).orEmpty()
        // Dossier supprimé entre-temps (ou groupe fusionné recomposé) : rien à déplacer, et
        // l'écran doit le dire au lieu de rendre « déplacé » sans écriture.
        if (ids.isEmpty()) return@withContext false
        val cats = dao.categories().filter { it.id in ids }
        // Un identifiant affiché peut ne plus exister (dossier fusionné recomposé, dossier
        // supprimé depuis un autre écran) : l'écrire tel quel dans `subscriptions.categoryId`
        // violait la clé étrangère et faisait planter l'application.
        if (cats.isEmpty()) return@withContext false
        var ok = true
        // Dossiers locaux remplacés par un dossier du compte, à retirer s'ils restent vides.
        val replaced = mutableSetOf<String>()
        feedIds.forEach { feedId ->
            val sub = subs[feedId]
            val owner = sub?.provider ?: LOCAL_PROVIDER
            // Même compte d'abord, même service ensuite, sinon le premier dossier du lot.
            val target = cats.firstOrNull { sameAccount(it.provider, owner) }
                ?: cats.firstOrNull { providerBase(it.provider) == providerBase(owner) }
                ?: cats.first()
            if (sameAccount(target.provider, owner) && sub != null) {
                if (!pushMove(sub, target)) { ok = false; return@forEach }
                dao.moveFeeds(listOf(feedId), target.id)
            } else {
                // Dossier d'un autre compte, ou dossier local : il n'existe pas chez le compte du
                // flux, qui réécrit le dossier à la synchronisation suivante — y laisser le flux
                // ne tenait donc qu'une passe. Le dossier est créé chez ce compte (les services le
                // créent en y rangeant le flux) ; un service qui ne sait pas le faire garde
                // l'ancien comportement, un dossier local homonyme.
                val created = if (sub != null) accountFolder(sub, target.label) else null
                if (sub != null && created != null && pushMove(sub, created)) {
                    dao.insertCategory(created)
                    dao.moveFeeds(listOf(feedId), created.id)
                    if (isLocalProvider(target.provider)) replaced += target.id
                } else {
                    dao.moveFeeds(listOf(feedId), localMirror(target.label))
                }
            }
        }
        // Un dossier local vidé par ce déplacement n'a plus lieu d'être : son équivalent chez le
        // compte le remplace. Laissé là, il resterait vide, visible en vue « Séparer » et
        // insupprimable (fusionné avec le dossier du compte, que `deleteFolder` refuse de toucher).
        replaced.forEach { if (dao.subscriptionsForCategory(it).isEmpty()) dao.deleteCategory(it) }
        ok
    }

    /**
     * Dossier de [label] chez le compte de [sub], créé s'il n'y existe pas encore.
     *
     * Rend null quand le flux n'a pas de compte ou quand le service ne sait pas créer de dossier
     * ([newFolderId]) : l'appelant range alors le flux dans un dossier local homonyme.
     */
    private suspend fun accountFolder(sub: SubscriptionEntity, label: String): CategoryEntity? {
        if (isLocalProvider(sub.provider)) return null
        val account = accounts().firstOrNull { it.id == sub.provider } ?: return null
        val name = label.trim().replace(Regex("\\s+"), " ")
        if (name.isEmpty()) return null
        // Le compte a déjà un dossier de ce nom : le réutiliser, sinon chaque déplacement créerait
        // un dossier homonyme de plus.
        dao.categories()
            .firstOrNull { it.provider == sub.provider && it.label.trim().equals(name, ignoreCase = true) }
            ?.let { return it }
        val id = newFolderId(account.provider, account.userId, name)
        if (id != null) return CategoryEntity(id = id, label = name, provider = sub.provider)
        return createRemoteCategory(account, name)?.copy(provider = sub.provider)
    }

    /** Crée un dossier chez le compte (Miniflux, NewsBlur) ; null quand le service refuse. */
    private suspend fun createRemoteCategory(account: CloudAccount, name: String): CategoryEntity? =
        try {
            provider(account.provider).createCategory(account.token, name)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("PressIA", "création de dossier refusée par ${account.provider} : ${e.message}")
            null
        }

    /**
     * Pousse le déplacement d'un flux sur son compte (voir [FeedProvider.moveSubscription]).
     * Rend false quand le service refuse : l'appelant laisse alors le flux en place, sinon la
     * synchronisation suivante le remettrait sans rien dire.
     */
    private suspend fun pushMove(sub: SubscriptionEntity, target: CategoryEntity?): Boolean {
        if (isLocalProvider(sub.provider)) return true
        // Flux d'un compte disparu entre-temps : rien à pousser, le déplacement local suffit.
        val account = accounts().firstOrNull { it.id == sub.provider } ?: return true
        return try {
            provider(account.provider)
                .moveSubscription(account.token, sub.id, sub.title, sub.categoryId, target)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("PressIA", "déplacement refusé par ${account.provider} : ${e.message}")
            false
        }
    }

    /**
     * Réécrit l'ordre des dossiers : [orderedIds] est la liste **affichée**, dans l'ordre, chaque
     * dossier fusionné y apportant ses plusieurs identifiants réels (voir [movedFolderOrder]).
     *
     * L'ordre part ensuite chez les comptes qui le tiennent (Feedly, via une préférence) : sans
     * cela leur propre application web garderait le sien. Un refus est journalisé, l'ordre local
     * restant valable — Inoreader et FreshRSS n'ont pas d'ordre de dossiers, ils ne reçoivent rien.
     */
    suspend fun setFolderOrder(orderedIds: List<String>) = withContext(Dispatchers.IO) {
        val owners = dao.categories().associate { it.id to it.provider }
        dao.reorderCategories(orderedIds)
        val accounts = accounts()
        orderedIds.groupBy { owners[it] ?: LOCAL_PROVIDER }.forEach { (owner, ids) ->
            val account = accounts.firstOrNull { it.id == owner } ?: return@forEach
            try {
                provider(account.provider).reorderCategories(account.token, ids)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("PressIA", "ordre des dossiers refusé par ${account.provider} : ${e.message}")
            }
        }
    }

    /**
     * Monte ou descend un flux d'une place dans la liste **affichée** : [categoryIds] porte les
     * identifiants réels du dossier (plusieurs quand il est fusionné entre comptes), [visible]
     * les flux dans l'ordre de l'écran (filtre « sans non-lus » compris).
     *
     * Le flux prend la place de son voisin visible, pas de son voisin en base : sur un dossier
     * fusionné, la liste d'un seul compte ne contient pas les flux de l'autre, et le déplacement
     * sautait par-dessus plusieurs lignes. Toute la liste est ensuite renumérotée (voir
     * [movedFeedOrder]), ce qui lève au passage les rangs égaux — flux d'un compte arrivés tous à
     * 0 — source des mêmes sauts.
     */
    suspend fun moveSubscription(
        feedId: String, delta: Int, categoryIds: List<String>?, visible: List<String>
    ) = withContext(Dispatchers.IO) {
        val list = if (categoryIds == null) dao.subscriptions().filter { it.categoryId == null }
        else dao.subscriptionsForCategories(categoryIds)
        movedFeedOrder(list.map { it.id }, feedId, delta, visible)
            ?.let { dao.reorderSubscriptions(it) }
    }

}
