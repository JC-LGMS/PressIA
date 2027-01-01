// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data

import com.pressia.BuildConfig
import com.pressia.appString
import androidx.room.withTransaction
import com.pressia.data.local.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Sauvegarde complète de PressIA dans un unique fichier JSON.
 *
 * L'utilisateur choisit ce qu'il veut inclure / restaurer :
 *  - [SECTION_PREFS]     toutes les options (thème, couleurs, polices, vues, hors-ligne…)
 *  - [SECTION_STATS]     les statistiques de lecture et d'extraction
 *  - [SECTION_ACCOUNTS]  les abonnements, avec leurs dossiers créés en local uniquement :
 *                         les dossiers des comptes (Feedly…) sont re-créés par la synchro
 *                         avec le bon rattachement, inutile de les figer dans le fichier
 *  - [SECTION_READ]      les favoris PressIA (étoiles locales, tous flux confondus) et les
 *                         articles lus des flux saisis à la main (rejoués à l'import)
 *  - [SECTION_RULES]     les règles de recherche automatique (nom, critères, actions, état)
 *
 * Les jetons de connexion (mots de passe d'API) ne sont jamais exportés par défaut : l'export
 * doit demander `includeTokens = true` explicitement. À l'import, c'est le champ `tokens` du
 * fichier qui décide (l'utilisateur n'a rien à cocher).
 */
object Sections {
    const val PREFS = "prefs"
    const val STATS = "stats"
    const val ACCOUNTS = "accounts"
    const val READ = "read"
    const val RULES = "rules"
    val ALL = listOf(PREFS, STATS, ACCOUNTS, READ, RULES)
}

/**
 * Version du format du fichier de sauvegarde. **À n'incrémenter que pour un changement
 * incompatible** : tant que le format ne fait que s'ajouter, l'ancien import lit ce qu'il connaît
 * et ignore le reste (section inconnue, clé de préférence absente de `Prefs`, champ surnuméraire).
 */
const val BACKUP_VERSION = 1

/** Plafond de lecture d'un fichier de sauvegarde (même garde que l'OPML) : un fichier choisi
 *  par erreur ne doit pas tenir en mémoire ni bloquer le fil principal. */
const val MAX_BACKUP_BYTES = 20 * 1024 * 1024

/**
 * Refuse un fichier écrit par un format plus récent que celui que cette version sait lire : sans
 * ce refus, une application plus ancienne restaurerait **silencieusement en moins** (sections et
 * clés qu'elle ne connaît pas ignorées, rapport comptant seulement ce qui a été appliqué). Un
 * fichier sans champ est d'avant le versionnage : version 1, comme lui. Le message remonte tel
 * quel à l'écran Sauvegarde (« Import impossible : … ») et nomme les deux versions en présence,
 * celle qui a écrit le fichier (`appVersionName`, mis à l'export) et celle qui le refuse.
 */
fun checkBackupFormat(root: JSONObject) {
    // Un format non entier (« 1.5 », « 2 » en texte) ne vient pas d'un export de PressIA :
    // `optInt` l'arrondissait et laissait passer une sauvegarde que cette version ne sait pas lire.
    val raw = root.opt("backupVersion")
    val format = if (raw == null || raw == JSONObject.NULL) 1 else {
        require(raw is Number && raw.toDouble() == raw.toInt().toDouble()) {
            com.pressia.AppLanguage.stringOr(
                com.pressia.R.string.backup_format_unreadable,
                "sauvegarde de format illisible ($raw) ; cette version-ci (${BuildConfig.VERSION_NAME}) ne sait pas la lire",
                raw, BuildConfig.VERSION_NAME
            )
        }
        (raw as Number).toInt()
    }
    require(format <= BACKUP_VERSION) {
        val author = root.optString("appVersionName").takeIf { it.isNotBlank() }
            ?: com.pressia.AppLanguage.stringOr(com.pressia.R.string.backup_unknown_author, "inconnue")
        com.pressia.AppLanguage.stringOr(
            com.pressia.R.string.backup_format_version,
            "sauvegarde de la version $author (format $format) ; cette version-ci (${BuildConfig.VERSION_NAME}) ne sait pas la lire",
            author, format, BuildConfig.VERSION_NAME
        )
    }
    // Les exports portent `app` depuis le premier commit : un JSON quelconque (ou d'une autre
    // application) ne doit pas être importé « à zéro » en effaçant au passage ce qu'il touche.
    require(root.optString("app") == "PressIA") {
        com.pressia.AppLanguage.stringOr(com.pressia.R.string.backup_not_pressia, "ce fichier n'est pas une sauvegarde PressIA")
    }
}

/**
 * Sections **réellement présentes** dans un fichier, dans l'ordre de [Sections.ALL] : l'écran
 * d'import ne propose que celles-là (cocher une section absente ne restaurerait rien, et le
 * fichier de l'utilisateur est seul juge de ce qu'il porte). Les sauvegardes d'avant la section
 * dédiée gardent leurs règles dans « options » : elles comptent comme « règles ».
 */
fun backupSectionsIn(root: JSONObject): List<String> = Sections.ALL.filter { id ->
    when (id) {
        Sections.RULES -> root.has(Sections.RULES) ||
            root.optJSONObject(Sections.PREFS)?.optString(Prefs.RULES.name)?.isNotBlank() == true
        else -> root.has(id)
    }
}

// ----- Rappel de sauvegarde (pur, testé) -----

/** Un mois : au plus un rappel par période. */
const val BACKUP_REMIND_MS = 30L * 24 * 60 * 60 * 1000

/**
 * Empreinte des réglages : ce que la sauvegarde emporterait, moins les mots de passe et l'état
 * transitoire (session expirée). Triée par clé (l'ordre d'un `Map` n'est pas garanti) puis
 * hachée : elle change dès qu'une option ou un abonnement change, et c'est tout ce que demande
 * le rappel — « des réglages ont changé depuis la dernière sauvegarde ».
 */
fun backupFingerprint(values: Map<String, Any?>): String {
    val settings = Prefs.ENTRIES.map { it.name }.toSet() - SECRET_PREFS - Prefs.EXPIRED_ACCOUNTS.name
    val text = values.filterKeys { it in settings }.toSortedMap()
        .entries.joinToString("\n") { "${it.key}=${it.value}" }
    val md = java.security.MessageDigest.getInstance("SHA-256")
    return md.digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it.toInt() and 0xff) }
}

/**
 * Le rappel de sauvegarde est-il dû ? Seulement si des réglages ont changé depuis la référence
 * (dernier export/import, ou l'installation), qu'il y a quelque chose à sauvegarder et que le
 * dernier rappel date de plus d'un mois. Une application fraîchement installée n'est donc pas
 * rappelée : `settingsChanged` vaut faux tant que rien n'a bougé.
 */
fun backupReminderDue(now: Long, nudgeAt: Long, settingsChanged: Boolean, hasData: Boolean): Boolean =
    hasData && settingsChanged && (nudgeAt <= 0L || now - nudgeAt >= BACKUP_REMIND_MS)

/**
 * Préférences tenant un secret (mots de passe d'API) : jamais exportées / restaurées
 * automatiquement, seulement si l'utilisateur coche explicitement les jetons.
 */
val SECRET_PREFS = setOf("token", "accounts", "feedly_client_id", "feedly_client_secret", "inoreader_app_key", "instapaper_pass")

/** Préférences secrètes stockées chiffrées par [TokenVault] (à déchiffrer avant export). */
private val SEALED_PREFS = setOf("token", "accounts", "instapaper_pass", "inoreader_app_key", "feedly_client_secret")

/**
 * Préférences qui ne sont pas des réglages et ne doivent donc jamais sortir : la file
 * d'attente des favoris restaurés n'a de sens que sur l'appareil qui a déclenché la restauration,
 * les totaux de non-lus, empreintes Read later et icônes résolues sont des caches dérivés qu'une
 * restauration recalcule ou re-résout, et [Prefs.LAST_SYNC_AT] est le garde-fou de fraîcheur
 * **de cet appareil** (restaurer une date ancienne relançait ou sautait une synchro au hasard).
 * L'état du rappel de sauvegarde y est aussi : l'empreinte des réglages porte sur **cet**
 * appareil, la faire voyager la rendrait fausse ailleurs.
 */
val NON_EXPORTED_PREFS = setOf(
    Prefs.RESTORED_STARRED.name, Prefs.RESTORED_READ.name, Prefs.RECONCILE_TOTALS.name,
    Prefs.RECONCILE_MARKS.name, Prefs.RECONCILE_FULL_AT.name,
    Prefs.READLATER_HASHES.name, Prefs.FAVICON_RESOLVED.name,
    Prefs.FAVICONS_AT.name, Prefs.FAVICONS_FEEDS.name, Prefs.LAST_SYNC_AT.name,
    // Journal de synchronisation : état des 48 dernières heures de **cet** appareil (compte
    // concerné, cause d'échec, adresses des images non récupérées). Il était documenté
    // « jamais exporté » mais ne figurait pas ici : il sortait donc dans le fichier de
    // sauvegarde, section « Options ».
    Prefs.SYNC_LOG.name,
    // Miroir du registre des comptes (`<service>` du premier compte, ou « local ») : état
    // **dérivé**, tenu par les opérations de compte. Le restaurer depuis un autre appareil
    // laissait le miroir désigner un service absent — et l'observateur du modèle, croyant être
    // passé en local, vidait la file montante (voir `PressRepository.purgeQueue`).
    Prefs.PROVIDER.name,
    // État de cet appareil : une sauvegarde d'un téléphone où la session était morte ne doit
    // pas afficher « Reconnecter » sur un téléphone où elle est valide.
    Prefs.EXPIRED_ACCOUNTS.name,
    Prefs.BACKUP_CHECKPOINT.name, Prefs.BACKUP_CHECKPOINT_HASH.name, Prefs.BACKUP_NUDGE_AT.name
)

/** Comptes portés par une sauvegarde ; le champ `tokens` seul autorise leur lecture. */
internal fun backupFileAccounts(filePrefs: JSONObject?, hasTokens: Boolean): List<CloudAccount> =
    if (!hasTokens) emptyList()
    else AccountStore.parse(TokenVault.reveal(filePrefs?.optString(Prefs.ACCOUNTS.name)))

/**
 * Une préférence du fichier peut-elle être appliquée ? Les clés propres à l'appareil n'en
 * reviennent jamais ; un secret seulement si le fichier a été exporté avec les jetons.
 */
fun shouldRestorePref(key: String, hasTokens: Boolean): Boolean =
    key !in NON_EXPORTED_PREFS && (hasTokens || key !in SECRET_PREFS)

/**
 * Valeurs de préférences réellement applicables, tirées de la section « prefs » d'un fichier :
 * les clés propres à l'appareil et les secrets écartés (voir [shouldRestorePref]), comme les
 * valeurs d'un type inexploitable (objet, tableau, `null` — sauvegarde abîmée). Pure et testée :
 * c'est la règle qui protège les réglages et les jetons d'une restauration partielle.
 */
fun restorablePrefs(prefsJson: JSONObject?, hasTokens: Boolean): Map<String, Any> {
    if (prefsJson == null) return emptyMap()
    val out = LinkedHashMap<String, Any>()
    val keys = prefsJson.keys()
    while (keys.hasNext()) {
        val key = keys.next()
        val v = prefsJson.get(key)
        if (v !is Boolean && v !is Number && v !is String) continue
        if (!shouldRestorePref(key, hasTokens)) continue
        if (!validImportedPref(key, v)) continue
        out[key] = v
    }
    return out
}

/** Bornes des réglages numériques importés (même plage que l'écran Réglages). */
private val IMPORTED_INT_RANGES = mapOf(
    "max_items" to 50..10000,
    "history_months" to 0..36,
    "font_size" to 8..24,
    "title_font_size" to 8..24,
    "article_title_size" to 8..28,
    "date_font_size" to 8..16,
    "drawer_text_scale" to 70..140,
    "home_text_scale" to 70..140,
    "light_threshold" to 0..200,
    "light_delay" to 1..20,
    "speech_speed" to 50..200,
    "speech_pitch" to 80..120,
    "sync_interval_min" to 0..720,
    "background_sync_hours" to 0..24
)

/**
 * Une valeur numérique hors bornes (fichier abîmé ou modifié) est ignorée : garder `max_items = 0`
 * ferait purger tous les articles sauf un par flux à la synchro suivante.
 */
internal fun validImportedPref(key: String, value: Any): Boolean {
    val range = IMPORTED_INT_RANGES[key] ?: return true
    val n = value as? Number ?: return false
    val d = n.toDouble()
    if (!d.isFinite() || d != d.toInt().toDouble()) return false
    return d.toInt() in range
}

/** Article lu d'un flux local à rejouer après restauration (voir `RESTORED_READ`). */
data class RestoredRead(val feedId: String, val id: String, val readAt: Long?)

/**
 * Sérialise la file des favoris restaurés (identifiants d'articles, un par ligne).
 *
 * Une file, pas un réglage : elle porte les favoris d'une restauration dont les articles ne sont
 * pas encore arrivés (voir `RESTORED_STARRED`). Deux restaurations d'affilée doivent donc
 * **s'additionner** — écraser la file perdait les favoris du premier fichier, dont les articles
 * n'étaient pas encore là pour les porter en base.
 */
fun encodeRestoredStarred(ids: Collection<String>): String =
    ids.map { it.trim() }.filter { it.isNotBlank() }.distinct().joinToString("\n")

/** Parse [encodeRestoredStarred], tolérant (lignes vides ou espaces seuls ignorés). */
fun parseRestoredStarred(raw: String?): List<String> =
    raw.orEmpty().split("\n").map { it.trim() }.filter { it.isNotBlank() }.distinct()

/**
 * Sérialise une file de lus à rejouer, une entrée par ligne (`feedId|articleId|readAt`).
 * Découpage par la droite : les identifiants de flux (URL) comme d'articles peuvent
 * contenir des séparateurs, jamais en dernière position.
 */
fun encodeRestoredRead(rows: List<RestoredRead>): String = rows
    .filter { it.feedId.isNotBlank() && it.id.isNotBlank() }
    .joinToString("\n") { "${it.feedId}|${it.id}|${it.readAt ?: 0}" }

/** Parse [encodeRestoredRead], tolérant (lignes incomplètes ignorées, `readAt` absent → null). */
fun parseRestoredRead(raw: String?): List<RestoredRead> =
    raw.orEmpty().split("\n").mapNotNull { line ->
        val last = line.lastIndexOf('|')
        if (last < 0) return@mapNotNull null
        val readAt = line.substring(last + 1).trim().toLongOrNull()?.takeIf { it > 0 }
        val head = line.substring(0, last)
        val sep = head.lastIndexOf('|')
        if (sep < 0) return@mapNotNull null
        val feedId = head.substring(0, sep).trim()
        val id = head.substring(sep + 1).trim()
        if (feedId.isBlank() || id.isBlank()) null else RestoredRead(feedId, id, readAt)
    }

/** Résultat d'un import, pour l'affichage utilisateur. */
data class ImportReport(
    val prefs: Int = 0,
    val stats: Int = 0,
    val accounts: Int = 0,
    val read: Int = 0,
    val rules: Int = 0
) {
    val total: Int get() = prefs + stats + accounts + read + rules
}

/** Sérialise l'état demandé vers une chaîne JSON (pretty-print pour rester lisible à la main). */
suspend fun PressRepository.exportJson(
    sections: List<String>,
    includeTokens: Boolean = false,
    localFeedsOnly: Boolean = false,
    readSinceMs: Long = 0L,
    pretty: Boolean = true
): String = sauvegardeJson(sections, includeTokens, localFeedsOnly, readSinceMs, pretty)

/**
 * États lus à sauvegarder : ceux encore dans la fenêtre « Durée d'historique hors favoris »
 * (`readSinceMs` = 0 : pas de fenêtre, tout est gardé). Les favoris, eux, sont exportés sans
 * limite d'âge — c'est la règle de rétention (`beyondHistory`). Cette borne est ce qui empêche
 * la copie automatique de grossir sans fin avec les lus des flux locaux.
 */
fun readStatesWithinHistory(rows: List<LocalReadRow>, readSinceMs: Long): List<LocalReadRow> =
    if (readSinceMs <= 0L) rows
    // Une date inconnue (0) n'est pas « hors historique » : la rétention les garde aussi
    // (`beyondHistory`), sinon leur état lu ne serait jamais sauvegardé.
    else rows.filter { it.published <= 0L || it.published >= readSinceMs }

suspend fun PressRepository.sauvegardeJson(
    sections: List<String>,
    includeTokens: Boolean = false,
    localFeedsOnly: Boolean = false,
    readSinceMs: Long = 0L,
    pretty: Boolean = true
): String = withContext(Dispatchers.IO) {
    val dao = db.dao()
    val root = JSONObject()
    // En-tête volontairement minimal : un lecteur n'a besoin que de `sections` (et de
    // `tokens`) pour restaurer, le reste n'est qu'informatif pour un humain qui ouvre le fichier.
    root.put("app", "PressIA")
    root.put("backupVersion", BACKUP_VERSION)
    val now = System.currentTimeMillis()
    root.put("generatedAt", now)
    try {
        root.put("appVersionName", BuildConfig.VERSION_NAME)
        root.put("appVersionCode", BuildConfig.VERSION_CODE)
        root.put("buildDate", BuildConfig.BUILD_TIME)
    } catch (_: Exception) {
    }
    root.put("sections", JSONArray(sections))
    if (includeTokens) root.put("tokens", true)

    fun revealOrFail(v: String): String {
        if (v.isEmpty()) return ""
        return TokenVault.reveal(v) ?: throw IllegalStateException(
            appCtx.appString(com.pressia.R.string.backup_secret_unreadable)
        )
    }
    if (Sections.PREFS in sections) {
        val o = JSONObject()
        prefs.data.first().asMap().forEach { (k, v) ->
            // Les règles ont leur propre section : les laisser aussi dans « options » rendrait
            // le choix « Règles » inopérant (elles reviendraient avec les préférences).
            if (k.name == Prefs.RULES.name) return@forEach
            // Les secrets ne sortent que si l'utilisateur a coché « jetons ».
            if (k.name in NON_EXPORTED_PREFS) return@forEach
            // Le registre et le jeton historique sont chiffrés au repos : le fichier choisi les
            // porte en clair (c'est ce qui permet de les restaurer sur un autre appareil).
            val out = if (includeTokens && k.name in SEALED_PREFS && v is String) revealOrFail(v) else v
            if (includeTokens || k.name !in SECRET_PREFS) o.put(k.name, jsonValue(out))
        }
        root.put(Sections.PREFS, o)
    }
    if (Sections.RULES in sections) {
        // Tableau d'objets relu par `decodeRules` à l'import : une règle abîmée est ignorée sans
        // faire échouer la sauvegarde entière.
        root.put(
            Sections.RULES,
            JSONArray(encodeRules(decodeRules(prefs.data.first()[Prefs.RULES])))
        )
    }
    if (Sections.ACCOUNTS in sections) {
        val o = JSONObject()
        o.put("provider", prefs.data.first()[Prefs.PROVIDER] ?: "local")
        if (includeTokens) {
            prefs.data.first()[Prefs.TOKEN]?.let { o.put("token", revealOrFail(it)) }
        }
        // Dossiers créés en local uniquement : ceux des comptes sont re-créés par la
        // synchro (voir `backupCategories`), avec le rattachement des flux.
        val keptCats = backupCategories(dao.categories())
        val keptIds = keptCats.map { it.id }.toSet()
        o.put("categories", JSONArray().apply {
            keptCats.forEach { c ->
                put(
                    JSONObject().put("id", c.id).put("label", c.label)
                        .put("provider", c.provider).put("sortOrder", c.sortOrder)
                )
            }
        })
        o.put("subscriptions", JSONArray().apply {
            // `unreadCount` est un cache recalculé par la synchro : pas exporté.
            // Un flux rangé dans un dossier non sauvegardé (compte) sort sans dossier :
            // la synchro lui rendra le sien, et un `categoryId` orphelin casserait l'import.
            backupSubscriptionsFor(dao.subscriptions(), keptIds, localFeedsOnly).forEach { s ->
                put(
                    JSONObject()
                        .put("id", s.id).put("title", s.title).put("url", s.url).put("siteUrl", s.siteUrl)
                        .put("categoryId", s.categoryId ?: JSONObject.NULL).put("iconUrl", s.iconUrl ?: JSONObject.NULL)
                        .put("provider", s.provider).put("sortOrder", s.sortOrder)
                        .put("followers", s.followers)
                )
            }
        })
        root.put(Sections.ACCOUNTS, o)
    }
    if (Sections.STATS in sections) {
        val o = JSONObject()
        o.put("reading", JSONArray().apply {
            dao.allReadingEvents().forEach { e ->
                put(
                    JSONObject()
                        .put("articleId", e.articleId).put("feedId", e.feedId)
                        .put("openedAt", e.openedAt).put("durationSec", e.durationSec).put("completed", e.completed)
                )
            }
        })
        o.put("extract", JSONArray().apply {
            dao.allExtractEvents().forEach { e ->
                put(
                    JSONObject()
                        .put("articleId", e.articleId).put("feedId", e.feedId)
                        .put("ok", e.ok).put("createdAt", e.createdAt)
                )
            }
        })
        root.put(Sections.STATS, o)
    }
    if (Sections.READ in sections) {
        // Étoiles (tous flux) + lus des flux locaux, sans limite d'âge : la rétention se
        // fait au quota par flux, les vieux articles lus peuvent survivre localement.
        val rows = HashMap<String, JSONObject>()
        dao.starredStates().forEach { r ->
            rows[r.id] = JSONObject()
                .put("id", r.id).put("unread", r.unread).put("starred", r.starred)
                .put("readAt", r.readAt ?: JSONObject.NULL).put("feedId", r.feedId)
        }
        readStatesWithinHistory(dao.localReadStates(), readSinceMs).forEach { r ->
            val o = rows.getOrPut(r.id) {
                JSONObject().put("id", r.id).put("unread", false).put("starred", false)
                    .put("readAt", JSONObject.NULL).put("feedId", r.feedId)
            }
            o.put("unread", false)
            if (r.readAt != null) o.put("readAt", r.readAt)
        }
        root.put(Sections.READ, JSONArray().apply {
            rows.values.sortedBy { it.optString("id") }.forEach { put(it) }
        })
    }
    if (pretty) root.toString(2) else root.toString()
}

/** Restaure les sections présentes dans [json] et présentes dans [sections]. [replaceStats] remplace les stats existantes. */
suspend fun PressRepository.importJson(
    json: String,
    sections: List<String>,
    replaceStats: Boolean = false
): ImportReport = restaurationJson(json, sections, replaceStats)

suspend fun PressRepository.restaurationJson(
    json: String,
    sections: List<String>,
    replaceStats: Boolean = false
): ImportReport = withContext(Dispatchers.IO) {
    val dao = db.dao()
    val root = JSONObject(json)
    checkBackupFormat(root)
    val hasTokens = root.optBoolean("tokens", false)
    var report = ImportReport()
    // Registre des comptes porté par le fichier (section « options », seulement avec les jetons).
    val filePrefs = root.optJSONObject(Sections.PREFS)
    val fileAccounts = backupFileAccounts(filePrefs, hasTokens)
    // Comptes de l'appareil : relus avant, puis après la fusion qui suit.
    var accountsNow = AccountStore.parse(TokenVault.reveal(prefs.data.first()[Prefs.ACCOUNTS]))

    if (Sections.PREFS in sections) {
        // La décision (clés de l'appareil, secrets, types inexploitables) est pure et testée ;
        // ici on ne fait plus qu'appliquer.
        // `stats_since` borne les statistiques **de l'appareil** : l'importer sans les
        // statistiques (section non cochée) masquait les lectures locales sans rien remplacer.
        // Le registre des comptes est retiré : il est **fusionné** plus bas, jamais écrasé.
        val values = restorablePrefs(filePrefs, hasTokens)
            .filterKeys { it != Prefs.STATS_SINCE.name || Sections.STATS in sections }
            .minus(Prefs.ACCOUNTS.name)
            .toMutableMap()
        // Secrets : déchiffrés s'ils viennent d'un ancien export déjà scellé, réécrits scellés sur
        // cet appareil (le registre des comptes, lui, est fusionné plus bas et scellé par
        // `replaceAll`). Une valeur non textuelle ou illisible est écartée au lieu de faire
        // échouer tout l'import.
        for (key in SEALED_PREFS) {
            if (key == Prefs.ACCOUNTS.name || key !in values) continue
            val plain = (values[key] as? String)?.let { TokenVault.reveal(it) }
            if (plain == null) values.remove(key) else values[key] = TokenVault.seal(plain)
        }
        // Une seule écriture DataStore : `setAll` applique toutes les clés d'un coup.
        report = report.copy(prefs = prefs.setAll(values))
        if (hasTokens && filePrefs?.has(Prefs.ACCOUNTS.name) == true) {
            // Un compte connecté depuis la sauvegarde reste connecté (voir [mergeAccounts]) :
            // l'écraser laissait ses flux sans propriétaire, donc définitivement hors synchro.
            accountsNow = mergeAccounts(accountsNow, fileAccounts)
            // Miroir historique : le premier compte du registre fusionné, jamais celui du fichier.
            accountService.replaceAll(accountsNow)
        }
    }

    root.optJSONObject(Sections.ACCOUNTS)?.let { o ->
        if (Sections.ACCOUNTS in sections) {
            // Les sauvegardes antérieures contenaient les dossiers des comptes : ignorés,
            // seule la synchro gère ces dossiers (voir `backupCategories`).
            val cats = o.optJSONArray("categories")?.toCategoryList().orEmpty()
                .filter { isLocalProvider(it.provider) }
            // Un flux de compte n'est importé que si son compte est là (voir
            // [importedSubscriptions]) : sans registre (fichier sans jetons), il n'aurait aucun
            // propriétaire et resterait vide pour toujours.
            val subs = importedSubscriptions(
                o.optJSONArray("subscriptions")?.toSubscriptionList().orEmpty(),
                accountsNow.mapTo(HashSet()) { it.id },
                accountRemap(fileAccounts, accountsNow)
            )
            // Une seule transaction : les dossiers et les flux restaurés arrivent ensemble (un
            // arrêt entre les deux laissait des flux détachés ou des dossiers vides).
            db.withTransaction {
                if (cats.isNotEmpty()) dao.upsertCategories(cats)
                if (subs.isNotEmpty()) {
                    // Un flux pointant vers un dossier absent (ancien fichier avec dossiers de
                    // compte, ou dossier local supprimé depuis) sort du dossier au lieu de
                    // casser l'import sur la clé étrangère - la synchro re-rattachera les flux
                    // des comptes, et le rattachement local manquant reste visible.
                    val known = dao.categories().map { it.id }.toSet()
                    val existingFollowers = dao.subscriptions().associate { it.id to it.followers }
                    dao.upsertSubscriptions(subs.map { s ->
                        val withFollowers = mergeFeedFollowers(
                            existingFollowers[s.id], *parseFeedFollowers(s.followers).toTypedArray()
                        )
                        (if (s.categoryId != null && s.categoryId !in known) s.copy(categoryId = null) else s)
                            .copy(followers = withFollowers)
                    })
                }
            }
            // Miroir de l'ancien compte : il ne désigne un service que si le fichier portait les
            // jetons (le registre des comptes rentre alors avec). Sans jetons, aucun compte n'est
            // restauré : écrire « feedly » ou « local » depuis le fichier laissait le miroir
            // désigner un service absent — l'observateur du modèle, croyant être passé en local,
            // vidait la file montante (voir `PressRepository.purgeQueue`).
            // Un registre dans le fichier a déjà été fusionné (section « options ») : ses deux
            // champs historiques ne servent qu'aux sauvegardes d'avant le multi-compte.
            val legacyMirror = filePrefs?.has(Prefs.ACCOUNTS.name) != true
            if (hasTokens && legacyMirror) {
                accountService.replaceMirror(
                    o.optString("provider").takeIf { it.isNotBlank() },
                    o.optString("token").takeIf { it.isNotBlank() }?.let { TokenVault.reveal(it) }
                )
            }
            report = report.copy(accounts = cats.size + subs.size)
        }
    }

    root.optJSONObject(Sections.STATS)?.let { o ->
        if (Sections.STATS in sections) {
            val reading = o.optJSONArray("reading")?.toReadingList().orEmpty()
            val extract = o.optJSONArray("extract")?.toExtractList().orEmpty()
            // Une seule transaction : vider puis n'insérer qu'une partie laissait les
            // statistiques perdues à moitié si le processus était tué entre les deux.
            db.withTransaction {
                if (replaceStats) { dao.clearReadingEvents(); dao.clearExtractEvents() }
                // En fusion on ne garde que l'inédit : réimporter le même fichier ne duplique rien.
                // Les clés sont lues une fois (le fichier et la base peuvent contenir des milliers
                // d'évènements, une requête par ligne coûterait trop cher).
                val knownReading = if (replaceStats) emptySet() else dao.readingKeys().mapTo(HashSet()) { it.articleId to it.openedAt }
                val knownExtract = if (replaceStats) emptySet() else dao.extractKeys().mapTo(HashSet()) { it.articleId to it.createdAt }
                val freshReading = reading.filter { e -> (e.articleId to e.openedAt) !in knownReading }
                    .distinctBy { e -> e.articleId to e.openedAt }
                val freshExtract = extract.filter { e -> (e.articleId to e.createdAt) !in knownExtract }
                    .distinctBy { e -> e.articleId to e.createdAt }
                if (freshReading.isNotEmpty()) dao.insertReadingEvents(freshReading)
                if (freshExtract.isNotEmpty()) dao.insertExtractEvents(freshExtract)
                report = report.copy(stats = freshReading.size + freshExtract.size)
            }
        }
    }

    root.optJSONArray(Sections.READ)?.let { arr ->
        if (Sections.READ in sections) {
            // La section ne contient plus que des favoris (flux RSS locaux) : on ne restaure
            // que l'étoile, l'état lu/non-lu des comptes cloud étant géré par le service lui-même.
            val starred = mutableSetOf<String>()
            val read = mutableListOf<RestoredRead>()
            // Lus appliqués tout de suite (article déjà là, flux local) : le compte rendu ne
            // compte que ce qui a un effet — une lecture d'un flux de compte est ignorée par
            // choix (le service fait foi) et ne doit pas s'annoncer comme restaurée.
            var appliedRead = 0
            // (flux, article, date) des lus à appliquer : l'existence et le flux de chaque
            // article sont vérifiés **par paquets** après la boucle, au lieu de deux requêtes
            // par ligne.
            val pendingRead = mutableListOf<Triple<String, String, Long?>>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                if (o.optBoolean("starred", false)) starred += id
                // `unread` explicite à faux uniquement : les sauvegardes d'avant les lus locaux
                // et les lignes sans flux vérifiable ne programment aucun marquage.
                if (o.has("unread") && !o.isNull("unread") && !o.optBoolean("unread", true)) {
                    val feedId = o.optString("feedId").trim()
                    if (feedId.isBlank()) continue
                    val readAt = if (o.has("readAt") && !o.isNull("readAt")) {
                        o.optLong("readAt").takeIf { it > 0 }
                    } else null
                    pendingRead += Triple(feedId, id, readAt)
                }
            }
            if (pendingRead.isNotEmpty()) {
                val existing = pendingRead.map { it.second }.chunked(500)
                    .flatMap { dao.existingIds(it) }.toSet()
                val feedOf = existing.toList().chunked(500)
                    .flatMap { dao.feedOfIds(it) }
                    .associate { it.id to it.feedId }
                val localFeeds = dao.subscriptions().filter { isLocalProvider(it.provider) }
                    .mapTo(HashSet()) { it.id }
                val toApply = ArrayList<Pair<String, Long?>>()
                pendingRead.forEach { (feedId, id, readAt) ->
                    if (id in existing) {
                        // Article déjà là : marquage immédiat si son flux est local, sinon oubli
                        // (un lu cloud serait rouvert par la prochaine réconciliation de toute façon).
                        // Passage direct par le DAO : `setRead` du dépôt enfilerait une poussée cloud.
                        if (feedOf[id] in localFeeds) toApply += id to readAt
                    } else {
                        read += RestoredRead(feedId, id, readAt)
                    }
                }
                if (toApply.isNotEmpty()) {
                    // Une seule transaction : un import de milliers de lus locaux ne doit pas
                    // enchaîner autant d'écritures SQLite individuelles.
                    db.withTransaction {
                        toApply.forEach { (id, readAt) -> dao.setRead(id, false, readAt) }
                    }
                    appliedRead += toApply.size
                }
            }
            if (starred.isNotEmpty()) {
                // Par paquets : une sauvegarde de plusieurs milliers de favoris dépasse la
                // limite de variables de SQLite (~999 sur les anciens Android).
                starred.chunked(500).forEach { dao.markStarred(it) }
                // Les favoris importés sont mémorisés : sur une installation neuve les articles
                // arrivent plus tard, et l'UPDATE ci-dessus n'aurait porté sur aucune ligne.
                // La file **s'additionne** : restaurer un second fichier alors que les articles
                // du premier ne sont pas encore arrivés ne doit pas perdre ses favoris — écraser
                // la file laissait la première restauration sans effet (constaté). Même traitement
                // que les lus locaux ci-dessous.
                val prev = parseRestoredStarred(prefs.data.first()[Prefs.RESTORED_STARRED])
                prefs.set(Prefs.RESTORED_STARRED, encodeRestoredStarred(prev + starred))
            }
            if (read.isNotEmpty()) {
                // Même attente que les étoiles : les articles locaux arrivent à la prochaine sync.
                val prev = parseRestoredRead(prefs.data.first()[Prefs.RESTORED_READ])
                prefs.set(Prefs.RESTORED_READ, encodeRestoredRead(prev + read))
            }
            report = report.copy(read = starred.size + read.size + appliedRead)
        }
    }

    // Les sauvegardes d'avant la section dédiée portaient les règles dans « options » : relues
    // ici pour ne pas les perdre, même si l'ancien fichier ne liste pas la section.
    val rawRules = root.optJSONArray(Sections.RULES)?.toString()
        ?: root.optJSONObject(Sections.PREFS)?.optString(Prefs.RULES.name)
    if (Sections.RULES in sections && !rawRules.isNullOrBlank()) {
        // Fusion par identifiant : une règle du fichier remplace la même règle locale, mais les
        // règles créées depuis la sauvegarde ne sont pas perdues (même esprit que les favoris).
        // Une entrée illisible est ignorée par `decodeRules`.
        val imported = decodeRules(rawRules)
        val current = decodeRules(prefs.data.first()[Prefs.RULES])
        prefs.set(Prefs.RULES, encodeRules(mergeRules(current, imported)))
        report = report.copy(rules = imported.size)
    }
    // Journal de synchronisation : état des 48 dernières heures de **cet** appareil. Il n'est ni
    // exporté ni restauré (voir `NON_EXPORTED_PREFS`) : un import ne doit donc **pas** le vider,
    // sinon restaurer une simple section « Règles » effaçait le diagnostic qu'on venait lire.

    report
}

/** Empreinte des réglages courants (voir [backupFingerprint]). */
suspend fun PressRepository.prefsFingerprint(): String =
    backupFingerprint(prefs.data.first().asMap().entries.associate { it.key.name to it.value })

/**
 * Pose le point de sauvegarde : appelé après un export **ou** un import réussi. C'est la
 * référence du rappel mensuel ; `LAST_BACKUP_AT`, lui, ne date que les exports (c'est la date
 * affichée sur l'écran Sauvegarde, qui ne doit pas annoncer une restauration).
 */
suspend fun PressRepository.markBackupPoint(at: Long = System.currentTimeMillis()) {
    prefs.set(Prefs.BACKUP_CHECKPOINT, at)
    prefs.set(Prefs.BACKUP_CHECKPOINT_HASH, prefsFingerprint())
}

// ----- Filtrage sauvegarde (pur, testé) -----

/**
 * Dossiers à sauvegarder : seulement ceux créés en local. Les dossiers des comptes
 * (Feedly…) appartiennent au service : la synchro les re-crée à la connexion, avec le
 * rattachement des flux — les figer dans le fichier ne servirait qu'à les dupliquer.
 */
fun backupCategories(cats: List<CategoryEntity>): List<CategoryEntity> =
    cats.filter { isLocalProvider(it.provider) }

/**
 * Abonnements à sauvegarder : un flux rangé dans un dossier non sauvegardé (compte)
 * sort sans dossier (`categoryId = null`), sinon l'import casserait sur un rattachement
 * orphelin. La synchro rendra aux flux des comptes leur dossier.
 */
fun backupSubscriptions(subs: List<SubscriptionEntity>, keptCatIds: Set<String>): List<SubscriptionEntity> =
    subs.map { s -> if (s.categoryId != null && s.categoryId !in keptCatIds) s.copy(categoryId = null) else s }

/**
 * Abonnements portés par une copie de sauvegarde.
 *
 * [localFeedsOnly] est celui de la **copie automatique** : elle ne contient que les dossiers
 * locaux, donc les flux des comptes y perdaient leur dossier — réimportée, elle les détachait
 * tous. Le fichier choisi par l'utilisateur garde tous les flux (la synchro leur rend leur
 * dossier), la copie automatique ne garde que les flux locaux, qui sont les seuls à ne pas
 * revenir autrement.
 */
fun backupSubscriptionsFor(
    subs: List<SubscriptionEntity>,
    keptCatIds: Set<String>,
    localFeedsOnly: Boolean = false
): List<SubscriptionEntity> =
    backupSubscriptions(if (localFeedsOnly) subs.filter { isLocalProvider(it.provider) } else subs, keptCatIds)

/**
 * Abonnements d'un fichier qui peuvent être écrits sur cet appareil. Un flux local toujours ;
 * celui d'un compte **seulement si ce compte est connecté** — sinon il resterait sans
 * propriétaire : jamais synchronisé, et l'écran Comptes ne peut pas le « déconnecter » puisqu'il
 * ne connaît pas ce compte. L'identifiant de compte du fichier est remplacé par celui de
 * l'appareil quand c'est le même utilisateur (voir [accountRemap]). Pure et testée.
 */
fun importedSubscriptions(
    subs: List<SubscriptionEntity>,
    knownAccounts: Set<String>,
    remap: Map<String, String> = emptyMap()
): List<SubscriptionEntity> = subs
    .map { s ->
        val provider = remap[s.provider] ?: s.provider
        val followers = parseFeedFollowers(s.followers).map { remap[it] ?: it }
        s.copy(provider = provider, followers = followers.joinToString("\n"))
    }
    .filter { isLocalProvider(it.provider) || it.provider in knownAccounts }

// ----- Conversions JSON -----

private fun jsonValue(v: Any?): Any = when (v) {
    null -> JSONObject.NULL
    is Boolean, is Int, is Long, is Float, is Double, is String -> v
    else -> v.toString()
}

private fun JSONArray.toCategoryList(): List<CategoryEntity> = (0 until length()).mapNotNull { i ->
    optJSONObject(i)?.let { o ->
        // Sans identifiant, la ligne ne désigne aucun dossier : l'insérer créait un dossier
        // fantôme (et un flux fantôme pour les abonnements).
        val id = o.optString("id").trim()
        if (id.isBlank()) return@let null
        CategoryEntity(
            id = id,
            label = o.optString("label"),
            provider = o.optString("provider", "local"),
            // Absent des sauvegardes antérieures à l'ordre des dossiers : repli sur 0, le tri
            // secondaire par libellé prend alors le relais.
            sortOrder = o.optInt("sortOrder")
        )
    }
}

/** Convertit la section « abonnements » d'un fichier de sauvegarde. Interne pour être testée
 *  en JVM (tolérance aux champs absents, renommés ou mal typés). */
internal fun JSONArray.toSubscriptionList(): List<SubscriptionEntity> = (0 until length()).mapNotNull { i ->
    optJSONObject(i)?.let { o ->
        val id = o.optString("id").trim()
        if (id.isBlank()) return@let null
        SubscriptionEntity(
            id = id,
            title = o.optString("title"),
            url = o.optString("url"),
            siteUrl = o.optString("siteUrl"),
            categoryId = o.optString("categoryId").takeIf { s -> s.isNotBlank() && s != "null" },
            iconUrl = o.optString("iconUrl").takeIf { s -> s.isNotBlank() && s != "null" },
            provider = o.optString("provider", "local"),
            sortOrder = o.optInt("sortOrder"),
            followers = o.optString("followers").takeIf { s -> s.isNotBlank() && s != "null" }.orEmpty()
        )
    }
}

private fun JSONArray.toReadingList(): List<ReadingEventEntity> = (0 until length()).mapNotNull { i ->
    optJSONObject(i)?.let {
        // Sans identifiant d'article, la ligne ne désigne aucune lecture : l'insérer faisait
        // compter une lecture fantôme dans les statistiques (fichier abîmé).
        val articleId = it.optString("articleId").trim()
        if (articleId.isBlank()) return@let null
        ReadingEventEntity(
            articleId = articleId,
            feedId = it.optString("feedId"),
            openedAt = it.optLong("openedAt"),
            durationSec = it.optInt("durationSec"),
            completed = it.optBoolean("completed")
        )
    }
}

private fun JSONArray.toExtractList(): List<ExtractEventEntity> = (0 until length()).mapNotNull { i ->
    optJSONObject(i)?.let {
        // Même règle que les lectures : une extraction sans article n'existe pas.
        val articleId = it.optString("articleId").trim()
        if (articleId.isBlank()) return@let null
        ExtractEventEntity(
            articleId = articleId,
            feedId = it.optString("feedId"),
            ok = it.optBoolean("ok"),
            createdAt = it.optLong("createdAt")
        )
    }
}