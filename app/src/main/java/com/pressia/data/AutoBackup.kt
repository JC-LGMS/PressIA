// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import com.pressia.data.local.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Copie de la sauvegarde de l'application, tenue à jour dans `files/`.
 *
 * C'est le seul endroit où vivent les flux RSS locaux, les favoris et les états de lecture une
 * fois la base exclue de la sauvegarde Google (elle porte le HTML des articles, qui la fait
 * dépasser le quota de 25 Mo — voir `res/xml/backup_rules.xml`). Le fichier, lui, reste petit :
 * c'est de la liste, pas du contenu.
 */
const val AUTO_BACKUP_NAME = "sauvegarde-auto.json"

/**
 * Sections de la copie automatique — exactement ce que la base exclue ne sauvegarde plus :
 * les dossiers et flux **locaux** (ceux des comptes se redécouvrent à la synchro), les favoris
 * PressIA et les articles lus des flux saisis à la main (voir [Sections.READ]), et les règles de
 * recherche (quelques kilo-octets). Jamais le contenu des articles.
 */
private val AUTO_SECTIONS = listOf(Sections.ACCOUNTS, Sections.READ, Sections.RULES)

/** Deux passes peuvent se croiser (arrière-plan et fin de synchro) : une seule écrit à la fois. */
private val autoBackupWrite = kotlinx.coroutines.sync.Mutex()

fun PressRepository.autoBackupFile(): File = File(appCtx.filesDir, AUTO_BACKUP_NAME)

/**
 * Marqueur « une copie a déjà été écrite sur cet appareil ». Il vit dans `noBackupFilesDir`,
 * jamais sauvegardé ni transféré : une vraie restauration Google arrive donc **sans** lui (base
 * absente, copie revenue, marqueur non), tandis qu'une bibliothèque vidée exprès le laisse en
 * place — c'est ce qui distingue les deux cas.
 */
fun PressRepository.autoBackupMarkFile(): File =
    File(appCtx.noBackupFilesDir, AUTO_BACKUP_NAME + ".ecrit")

/**
 * Empreinte de la dernière copie écrite, dans `noBackupFilesDir` (jamais sauvegardée) : un
 * contenu identique n'est pas réécrit. Le passage en arrière-plan réécrivait sinon la même copie
 * plusieurs fois par heure, pour un contenu qui n'avait pas changé.
 */
fun PressRepository.autoBackupHashFile(): File =
    File(appCtx.noBackupFilesDir, AUTO_BACKUP_NAME + ".somme")

/** Fenêtre de la copie automatique : 12 mois quand le réglage « Durée d'historique » est « sans limite » (0). */
internal fun autoBackupReadSince(nowMs: Long, months: Int): Long =
    historyCutoffMs(nowMs, if (months <= 0) 12 else months)

/**
 * Réécrit la copie automatique. Appelée quand l'application passe en arrière-plan et à la fin
 * d'une synchronisation : la sauvegarde Google tourne elle aussi écran éteint, une copie à jour
 * à ce moment-là est donc tout ce dont elle a besoin.
 *
 * Écriture par fichier temporaire : une copie tronquée (arrêt en pleine écriture) ne doit pas
 * remplacer la précédente, seule source des flux locaux.
 */
/** Retire `lastRunAt` (`l`), avancé à chaque passe de règles, de l'empreinte de la copie. */
internal fun rulesForSignature(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return runCatching {
        val arr = org.json.JSONArray(raw)
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.remove("l")
        arr.toString()
    }.getOrDefault(raw.orEmpty())
}

/**
 * Empreinte bon marché de ce que la copie emporterait, **avant** de le sérialiser.
 *
 * Les favoris et les lus locaux sont des milliers de lignes : les compter et lire leur `readAt`
 * maximal suffit à voir passer une lecture, un décochage ou une restauration.
 * `shortcut: deux états de même nombre et même longueur d'identifiants, au même `readAt` max,
 * ne sont pas distingués — la copie est réécrite au changement suivant.`
 * Les abonnements et dossiers locaux, eux, sont peu nombreux et hachés en entier : un
 * déplacement de dossier ou un renommage est donc vu.
 */
internal fun autoBackupSignature(
    provider: String,
    rules: String,
    starred: com.pressia.data.local.PressDao.BackupSignature,
    reads: com.pressia.data.local.PressDao.BackupSignature,
    subscriptions: List<com.pressia.data.local.SubscriptionEntity>,
    categories: List<com.pressia.data.local.CategoryEntity>
): String {
    val text = buildString {
        append(provider).append('\n').append(rulesForSignature(rules)).append('\n')
        append(starred.c).append(':').append(starred.lenSum).append(':').append(starred.maxAt).append('\n')
        append(reads.c).append(':').append(reads.lenSum).append(':').append(reads.maxAt).append('\n')
        subscriptions.sortedBy { it.id }.forEach { s ->
            append(s.id).append('|').append(s.title).append('|').append(s.categoryId)
                .append('|').append(s.sortOrder).append('\n')
        }
        categories.sortedBy { it.id }.forEach { c ->
            append(c.id).append('|').append(c.label).append('|').append(c.sortOrder).append('\n')
        }
    }
    return java.security.MessageDigest.getInstance("SHA-256")
        .digest(text.toByteArray())
        .joinToString("") { "%02x".format(it) }
}

suspend fun PressRepository.writeAutoBackup() = withContext(Dispatchers.IO) {
    autoBackupWrite.withLock {
        val dao = db.dao()
        // Base vide et copie jamais écrite sur cet appareil : c'est une restauration Google en
        // cours de reprise. Écrire maintenant la copie vide (et le marqueur `.ecrit`) ferait
        // refuser `restoreAutoBackupIfEmpty`, qui perdrait alors les flux locaux et les favoris.
        if (autoBackupWorthRestoring(dao.subscriptions().size, dao.starredCount(), autoBackupMarkFile().exists())) {
            return@withLock
        }
        runCatching {
            val target = autoBackupFile()
            val hashFile = autoBackupHashFile()
            // Empreinte **avant** la sérialisation : le passage en arrière-plan réécrivait sinon
            // tout l'export (favoris et lus, des milliers de lignes) pour un contenu identique.
            val data = prefs.data.first()
            // « Sans limite » (0) ne doit pas désarmer la borne de la copie : 12 mois.
            val months = data[Prefs.HISTORY_MONTHS] ?: Prefs.HISTORY_MONTHS_DEFAULT
            val readSince = autoBackupReadSince(System.currentTimeMillis(), months)
            val signature = autoBackupSignature(
                provider = data[Prefs.PROVIDER].orEmpty(),
                rules = data[Prefs.RULES].orEmpty(),
                starred = dao.starredSignature(),
                // Même borne que l'export : une lecture sortie de la fenêtre change l'empreinte
                // et la copie est réécrite sans elle.
                reads = dao.localReadSignature(readSince),
                subscriptions = dao.subscriptions().filter { isLocalProvider(it.provider) },
                categories = dao.categories().filter { isLocalProvider(it.provider) }
            )
            // Contenu identique à la dernière écriture : rien à refaire.
            if (target.exists() && hashFile.exists() && hashFile.readText() == signature) {
                autoBackupMarkFile().createNewFile()
                return@runCatching
            }
            // Flux locaux seulement : la base exclue de la sauvegarde Google ne contient de toute
            // façon que les leurs (dossiers locaux), et y mêler ceux des comptes les détacherait
            // de leurs dossiers au premier réimport.
            // Les lus ne sont gardés que dans la fenêtre « Durée d'historique hors favoris »
            // (les favoris, eux, restent sans limite) : sans cette borne la copie grossissait avec
            // tous les articles lus, et un dépassement du quota de 25 Mo ferait sauter la
            // sauvegarde Google entière.
            val json = exportJson(
                AUTO_SECTIONS, localFeedsOnly = true, readSinceMs = readSince, pretty = false
            )
            val tmp = File(target.parentFile, target.name + ".tmp")
            tmp.writeText(json)
            // Remplacement atomique : une copie tronquée (arrêt en pleine écriture) ne doit pas
            // remplacer la précédente, seule source des flux locaux.
            try {
                java.nio.file.Files.move(
                    tmp.toPath(), target.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE
                )
            } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
                // Certains systèmes de fichiers refusent le remplacement atomique : un
                // remplacement simple vaut mieux qu'une copie jamais réécrite.
                java.nio.file.Files.move(
                    tmp.toPath(), target.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING
                )
            }
            // La base a bien été vue par une écriture : une base vide désormais est un vidage
            // volontaire, pas une restauration Google (voir `autoBackupMarkFile`).
            autoBackupMarkFile().createNewFile()
            // Empreinte de ce qui vient d'être écrit : le prochain passage identique sautera.
            hashFile.writeText(signature)
        }.onFailure {
            // La copie automatique est la seule sauvegarde des flux locaux : un échec répété
            // laisserait une version périmée sans que personne ne le sache. Un simple log,
            // jamais une exception : une passe de fond ne doit pas casser la synchro.
            android.util.Log.w("PressIA", "copie automatique non écrite : ${it.message}")
        }
        Unit
    }
}

/**
 * Réimporte la copie automatique quand elle est la seule chose qui reste : c'est le cas d'une
 * première ouverture après une restauration Google (la base n'est pas revenue, ce fichier-là
 * si). Rend vrai si une restauration a eu lieu.
 *
 * Deux gardes, ensemble : **aucun abonnement et aucun favori** en base, et **aucune copie déjà
 * écrite** sur cet appareil (voir [autoBackupMarkFile]). La seconde ferme le trou de la
 * première : retirer le dernier flux ou favori puis forcer l'arrêt avant l'écriture de fond
 * laissait l'ancien fichier en place, et la bibliothèque vidée revenait au lancement suivant.
 * La synchronisation des comptes peut tourner avant sans gêner : elle ne crée ni flux local ni
 * favori PressIA.
 *
 * Les articles, eux, n'arrivent qu'avec la synchronisation des flux : favoris et lus sont donc
 * mis en file (`RESTORED_STARRED`, `RESTORED_READ`) et rejoués à leur arrivée, exactement comme
 * pour la restauration manuelle.
 *
 * Le garde « base vide » refuse aussi une bibliothèque vivante composée d'un seul compte
 * (Feedly) sans favori : le fichier ne contient que les dossiers **locaux**, et chaque flux du
 * compte perdait alors son dossier jusqu'à la fin de la synchro suivante. Pur, testé.
 */
fun autoBackupWorthRestoring(
    subscriptions: Int,
    starred: Int,
    alreadyWritten: Boolean
): Boolean = subscriptions == 0 && starred == 0 && !alreadyWritten

suspend fun PressRepository.restoreAutoBackupIfEmpty(): Boolean = autoBackupWrite.withLock {
    withContext(Dispatchers.IO) {
        val dao = db.dao()
        if (!autoBackupWorthRestoring(
                dao.subscriptions().size, dao.starredCount(), autoBackupMarkFile().exists()
            )
        ) return@withContext false
        val file = autoBackupFile()
        if (!file.exists()) return@withContext false
        val json = runCatching { file.readText() }.getOrNull() ?: return@withContext false
        val imported = runCatching { importJson(json, AUTO_SECTIONS) }
        imported.onFailure {
            // Sans trace, un échec laissait l'application vide sans que rien ne l'explique.
            android.util.Log.w("PressIA", "copie automatique non importée : ${it.message}")
        }
        // Caches et garde-fous calculés sur la base qui n'est pas revenue : ils mentent, et deux
        // d'entre eux bloqueraient la reprise. La fraîcheur de synchro ferait sauter la première
        // passe (bibliothèque vide à l'écran), et l'empreinte « Read later » ferait sauter l'import
        // du tableau alors que la base ne le contient plus. Remis à zéro **même si l'import a
        // échoué** : sinon `LAST_SYNC_AT` revenu de Google fige l'application vide, sans synchro.
        prefs.set(Prefs.LAST_SYNC_AT, 0L)
        clearReconcileCaches()
        clearReadLaterHashes()
        // Journal de synchronisation : le DataStore revenu de Google porte les 48 dernières heures de
        // **l'autre** appareil, et l'import ne le touche pas (clé propre à l'appareil). Le vider ici
        // est le seul endroit où un journal étranger arrive réellement.
        clearSyncLog()
        // La copie a été vue par une écriture sur cet appareil : une base vide désormais est un
        // vidage volontaire. Sans ce marqueur, supprimer tous les flux avant la prochaine passe de
        // fond laissait `writeAutoBackup` refuser d'écrire, et l'ancienne copie ressuscitait la
        // bibliothèque au lancement suivant.
        if (imported.isSuccess) autoBackupMarkFile().createNewFile()
        // shortcut: la copie n'est pas réécrite ici — les articles ne sont pas encore revenus, et
        // l'écrire maintenant effacerait les lus/favoris en attente. Elle l'est à la fin de la
        // synchro, une fois la file rejouée ; un article jamais revenu (sorti du flux) perd son
        // état, et il faudrait alors fusionner la file dans l'export.
        imported.isSuccess
    }
}
