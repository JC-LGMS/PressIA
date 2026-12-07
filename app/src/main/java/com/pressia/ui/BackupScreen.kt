// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
@file:OptIn(coil.annotation.ExperimentalCoilApi::class)

package com.pressia.ui
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.roundToInt
import com.pressia.data.FailedImage
import com.pressia.data.FeedSort
import com.pressia.data.MAX_BACKUP_BYTES
import com.pressia.data.MAX_OPML_BYTES
import com.pressia.data.Sections
import com.pressia.data.StatsPeriod
import com.pressia.data.backupSectionsIn
import com.pressia.data.checkBackupFormat
import com.pressia.data.dayLabelShort
import com.pressia.data.exportJson
import com.pressia.data.fmtDuration
import com.pressia.data.importJson
import com.pressia.data.markBackupPoint
import com.pressia.data.local.ArticleEntity
import com.pressia.data.local.Prefs
import com.pressia.data.readCapped
import com.pressia.data.sortFeeds
import com.pressia.ui.theme.toHex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Écran « Sauvegarde/Restauration » : export/import du fichier unique + date de dernière sauvegarde. */
@Composable
fun BackupScreen(vm: PressVM) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var showExportDialog by remember { mutableStateOf(false) }
    // Fichier d'import lu et vérifié, en attente du choix des sections réellement présentes.
    var pendingImport by remember { mutableStateOf<PendingImport?>(null) }
    var backupMsg by remember { mutableStateOf("") }
    // Import/export en cours : les boutons sont désactivés (un second import concurrent écrasait
    // les mêmes sections).
    var backupBusy by remember { mutableStateOf(false) }
    var exportSel by remember { mutableStateOf(Sections.ALL) }
    var exportTokens by remember { mutableStateOf(false) }
    // Date de la dernière sauvegarde exportée (0 = aucune) : suit le réglage en direct.
    val lastBackupAt by remember(vm.repo.prefs) {
        vm.repo.prefs.flow(Prefs.LAST_BACKUP_AT, 0L)
    }.collectAsState(initial = 0L)
    val lastBackupMeta by remember(vm.repo.prefs) {
        vm.repo.prefs.flow(Prefs.LAST_BACKUP_META, "")
    }.collectAsState(initial = "")

    // Import d'un fichier déjà lu et présenté à l'utilisateur : ni annulable (quitter l'écran au
    // milieu laissait une restauration à moitié appliquée) ni concurrent d'une synchro (une passe
    // en cours relit abonnements et articles et écraserait l'état restauré).
    suspend fun runImport(json: String, sections: List<String>, replace: Boolean) {
        backupBusy = true
        try {
            val r = withContext(NonCancellable) {
                vm.repo.withSyncLock {
                    vm.repo.importJson(json, sections, replace).also { vm.repo.markBackupPoint() }
                }
            }
            backupMsg = "Restauration terminée : ${r.prefs} option(s), ${r.accounts} élément(s) de compte, " +
                "${r.stats} statistique(s), ${r.read} favori(s), ${r.rules} règle(s)."
            // L'écran Réglages se recharge à sa prochaine ouverture (son LaunchedEffect) ; listes
            // et compte affichés suivent ici même, filtre œil y compris.
            vm.refresh(); vm.loadAccount(); vm.refreshUnreadOnly()
            // La synchro de fond restaurée doit être replanifiée tout de suite : sans cela elle
            // attendrait le prochain démarrage de l'application.
            val p = vm.repo.prefs.data.first()
            com.pressia.data.sync.BackgroundSyncWorker.schedule(
                ctx,
                p[Prefs.BACKGROUND_SYNC_HOURS] ?: 0,
                p[Prefs.WIFI_ONLY] ?: true
            )
            toast(ctx, "Restauration effectuée")
        } catch (e: Exception) {
            // Les sections s'appliquent l'une après l'autre (base puis DataStore), sans
            // transaction globale : après une erreur tardive, dire l'échec sèchement ferait croire
            // que rien n'a bougé. Rare (erreur disque), mais l'utilisateur doit le savoir.
            backupMsg = "Import impossible : ${e.message ?: e.javaClass.simpleName}. " +
                "Certaines sections ont pu être appliquées avant l'erreur."
            toast(ctx, "Restauration incomplète")
        } finally {
            backupBusy = false
        }
    }

    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) scope.launch {
            backupBusy = true
            try {
                // Sous le verrou de synchro, comme l'import : une passe de fond entre la section
                // comptes et la section lecture livrerait un fichier qui mélange deux états.
                val json = vm.repo.withSyncLock { vm.repo.exportJson(exportSel, exportTokens) }
                // Écriture vérifiée (voir writeBackupFile) : sans elle, un flux de sortie nul ou
                // tronqué laissait annoncer « Sauvegarde effectuée » alors qu'aucun fichier
                // n'existait — le pire des messages, puisqu'il décourage de recommencer.
                val written = withContext(Dispatchers.IO) { writeBackupFile(ctx, uri, json.toByteArray()) }
                // Restaurer n'est pas sauvegarder : seule une exportation réussie pose la date.
                val now = System.currentTimeMillis()
                vm.repo.prefs.set(Prefs.LAST_BACKUP_AT, now)
                try {
                    val meta = org.json.JSONObject().apply {
                        put("timestamp", now)
                        try {
                            put("appVersionName", com.pressia.BuildConfig.VERSION_NAME)
                            put("appVersionCode", com.pressia.BuildConfig.VERSION_CODE)
                        } catch (_: Exception) {}
                        put("sections", org.json.JSONArray(exportSel))
                        put("tokens", exportTokens)
                        // Une seule date de build : le lecteur accepte encore les anciens
                        // doublons (`apkBuildDate`, `date`), inutile de les réécrire.
                        try {
                            put("buildDate", com.pressia.BuildConfig.BUILD_TIME)
                        } catch (_: Exception) {
                            try {
                                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                                put("buildDate", sdf.format(java.util.Date(now)))
                            } catch (_: Exception) {}
                        }
                    }
                    vm.repo.prefs.set(Prefs.LAST_BACKUP_META, meta.toString())
                } catch (_: Exception) {}
                // Point de comparaison du rappel mensuel, posé **après** la date et la
                // métadonnée : elles font partie des réglages comparés.
                vm.repo.markBackupPoint(now)
                backupMsg = "Sauvegarde créée (${byteSizeText(written)})."
                toast(ctx, "Sauvegarde effectuée")
            } catch (e: Exception) {
                // Le message reste à l'écran : l'échec doit être lisible même si le toast manqué
                // (le message du bas est le compte rendu, le toast n'est que la confirmation).
                backupMsg = "Export impossible : ${e.message ?: e.javaClass.simpleName}"
                toast(ctx, "Sauvegarde non écrite")
            } finally {
                backupBusy = false
            }
        }
    }
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            backupBusy = true
            try {
                // Le fichier est lu et vérifié **avant** de proposer un choix : l'utilisateur voit
                // ce qu'il contient réellement (sections présentes, jetons) au lieu d'une liste
                // standard dont la moitié ne ferait rien. Lecture plafonnée hors du fil principal,
                // comme l'OPML (un document SAF adossé au cloud met des secondes à s'ouvrir).
                val pending = withContext(Dispatchers.IO) {
                    val json = ctx.contentResolver.openInputStream(uri)
                        ?.use { readCapped(it, MAX_BACKUP_BYTES) }?.toString(Charsets.UTF_8)
                        ?: throw Exception("fichier illisible ou plus de 20 Mo")
                    val root = try {
                        org.json.JSONObject(json)
                    } catch (_: Exception) {
                        // Un fichier qui n'est pas du JSON ne doit pas remonter une exception de
                        // parseur à l'utilisateur : c'est simplement le mauvais fichier.
                        throw Exception("ce fichier n'est pas une sauvegarde PressIA")
                    }
                    // Format, version et application vérifiés ici : un fichier refusé n'ouvre même
                    // pas le sélecteur de sections.
                    checkBackupFormat(root)
                    val available = backupSectionsIn(root)
                    if (available.isEmpty()) {
                        throw Exception("le fichier ne contient aucune section restaurable")
                    }
                    PendingImport(
                        json = json,
                        sections = available,
                        hasTokens = root.optBoolean("tokens", false),
                        summary = importSummary(root)
                    )
                }
                pendingImport = pending
            } catch (e: Exception) {
                backupMsg = "Import impossible : ${e.message ?: e.javaClass.simpleName}"
            } finally {
                backupBusy = false
            }
        }
    }
    val opmlExportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/x-opml")
    ) { uri ->
        if (uri != null) scope.launch {
            backupBusy = true
            try {
                val written = withContext(Dispatchers.IO) {
                    writeBackupFile(ctx, uri, vm.repo.exportOpml().toByteArray())
                }
                backupMsg = "OPML exporté (${byteSizeText(written)})."
                toast(ctx, "OPML exporté")
            } catch (e: Exception) {
                backupMsg = "Export OPML impossible : ${e.message ?: e.javaClass.simpleName}"
            } finally {
                backupBusy = false
            }
        }
    }
    val opmlImportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) scope.launch {
            backupBusy = true
            try {
                // Fichier choisi : lecture plafonnée **hors du fil principal** (un document SAF
                // adossé au cloud peut mettre des secondes à s'ouvrir).
                val bytes = withContext(Dispatchers.IO) {
                    ctx.contentResolver.openInputStream(uri)
                        ?.use { readCapped(it, MAX_OPML_BYTES) }
                } ?: throw Exception("fichier illisible ou plus de 2 Mo")
                // Le charset déclaré par le fichier fait foi (vieux exports en ISO-8859-1),
                // comme pour les flux RSS.
                val xml = withContext(Dispatchers.IO) {
                    com.pressia.data.remote.LocalRssFetcher.decodeFeed(bytes, null)
                }
                // Comme l'import JSON : une annulation au milieu ne doit pas laisser la moitié
                // des flux et dossiers écrits, ni croiser une passe de synchronisation.
                val r = withContext(NonCancellable) { vm.repo.withSyncLock { vm.repo.importOpml(xml) } }
                backupMsg = "OPML : ${r.added} flux ajouté(s), ${r.folders} dossier(s) créé(s)" +
                    (if (r.existing > 0) ", ${r.existing} déjà abonné(s)" else "") +
                    (if (r.invalid > 0) ", ${r.invalid} refusé(s)" else "") + "."
                vm.refresh(); vm.loadAccount()
                // Les nouveaux flux n'ont pas d'articles : la synchro qui suit les récupère.
                if (r.added > 0) vm.sync()
                toast(ctx, "OPML importé")
            } catch (e: Exception) {
                backupMsg = "Import OPML impossible : ${e.message ?: e.javaClass.simpleName}"
            } finally {
                backupBusy = false
            }
        }
    }

    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Sauvegarder ou restaurer en un seul fichier : les options, les statistiques, les comptes, " +
                "les favoris de vos flux RSS locaux et les règles de recherche. Vous choisissez ce que " +
                "vous voulez inclure.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (lastBackupAt > 0) {
            val metaInfo = buildString {
                append("Dernière sauvegarde : ${formatBackupAt(lastBackupAt)}")
                if (lastBackupMeta.isNotBlank()) {
                    try {
                        val m = org.json.JSONObject(lastBackupMeta)
                        val vname = m.optString("appVersionName")
                        val buildDate = m.optString("apkBuildDate").takeIf { it.isNotBlank() }
                            ?: m.optString("buildDate").takeIf { it.isNotBlank() }
                            ?: m.optString("date").takeIf { it.isNotBlank() }
                        if (vname.isNotBlank() && buildDate != null) {
                            append("\nVersion PressIA : $vname ($buildDate)")
                        } else if (vname.isNotBlank()) {
                            append("\nVersion PressIA : $vname")
                        } else if (buildDate != null) {
                            append("\nDate de build de l'APK : $buildDate")
                        }
                        val sections = m.optJSONArray("sections")
                        if (sections != null && sections.length() > 0) {
                            val list = mutableListOf<String>()
                            for (i in 0 until sections.length()) {
                                when (sections.getString(i)) {
                                    "prefs" -> list.add("Préférences")
                                    "stats" -> list.add("Statistiques")
                                    "accounts" -> list.add("Comptes/flux")
                                    "read" -> list.add("Favoris/lus")
                                    "rules" -> list.add("Règles")
                                    else -> list.add(sections.getString(i))
                                }
                            }
                            append("\nÉléments sauvegardés : ${list.joinToString(", ")}")
                        }
                        if (m.optBoolean("tokens", false)) {
                            append(" (avec jetons)")
                        }
                    } catch (_: Exception) {
                    }
                }
            }
            Text(metaInfo, style = MaterialTheme.typography.bodyMedium)
        } else {
            Text("Aucune sauvegarde pour l'instant", style = MaterialTheme.typography.bodyMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ showExportDialog = true }, enabled = !backupBusy) { Text("Sauvegarder…") }
            OutlinedButton(
                { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                enabled = !backupBusy
            ) { Text("Restaurer…") }
        }
        Text(
            "OPML : la liste des flux RSS locaux, dossiers compris, au format des autres lecteurs " +
                "(Feedly, Inoreader, FreshRSS). L'import crée des flux locaux ; les abonnements " +
                "d'un compte restent chez lui.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({
                opmlImportLauncher.launch(arrayOf("text/x-opml", "text/xml", "application/xml", "*/*"))
            }, enabled = !backupBusy) {
                Text("Importer un OPML…")
            }
            OutlinedButton(enabled = !backupBusy, onClick = {
                opmlExportLauncher.launch("pressia-flux-${stampNow()}.opml")
            }) { Text("Exporter en OPML…") }
        }
        if (backupMsg.isNotBlank()) Text(backupMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }
    ColumnPositionIndicator(
        scroll,
        Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = ScrollBarInset)
    )
    }
    if (showExportDialog) {
        SectionPickerDialog(
            title = "Sauvegarder dans un fichier",
            onDismiss = { showExportDialog = false },
            onConfirm = { sel, tokens, _ ->
                showExportDialog = false
                exportSel = sel; exportTokens = tokens
                exportLauncher.launch("pressia-sauvegarde-${stampNow()}.json")
            }
        )
    }
    pendingImport?.let { p ->
        SectionPickerDialog(
            title = "Restaurer depuis un fichier",
            subtitle = p.summary,
            available = p.sections,
            tokensInFile = p.hasTokens,
            extraCheck = "Remplacer les statistiques existantes",
            confirmLabel = "Restaurer",
            onDismiss = { pendingImport = null },
            onConfirm = { sel, _, replace ->
                pendingImport = null
                scope.launch { runImport(p.json, sel, replace) }
            }
        )
    }
}

/** Fichier de restauration déjà lu et vérifié : ce que le sélecteur doit proposer. */
private data class PendingImport(
    val json: String,
    val sections: List<String>,
    val hasTokens: Boolean,
    val summary: String
)

/** En-tête du fichier : « PressIA 1.46 · sauvegarde du 07/12/2026 à 16:39 ». */
internal fun importSummary(root: org.json.JSONObject): String {
    val version = root.optString("appVersionName").takeIf { it.isNotBlank() }
    val at = root.optLong("generatedAt").takeIf { it > 0L }
    return listOfNotNull(
        version?.let { "PressIA $it" },
        at?.let { "sauvegarde du ${formatBackupAt(it)}" }
    ).joinToString(" · ").ifBlank { "sauvegarde PressIA" }
}

/** Date et heure locales courtes (« 14/10/2026 à 14:32 »), même forme que le menu et l'accueil. */
internal fun formatBackupAt(ts: Long): String = fmtDateTimeFr(ts)

/** Taille d'un fichier en clair : octets sous 1 Ko (un petit export ne s'arrondit pas à zéro). */
internal fun byteSizeText(bytes: Long): String =
    if (bytes < 1024) "$bytes octets" else "${bytes / 1024} Ko"

/**
 * Écrit la sauvegarde dans le document choisi par l'utilisateur et rend la taille réellement
 * présente sur le disque, en levant si rien d'exploitable n'a été écrit.
 *
 * Le document vient du sélecteur « Créer un fichier » : selon le fournisseur,
 * `openOutputStream` peut rendre null (application en échec, document disparu entre le choix et
 * l'écriture). Avale ce cas et l'écran annonçait « Sauvegarde effectuée » sans le moindre fichier
 * — le message le plus trompeur possible, puisqu'il décourage de recommencer (constaté). Relire
 * la taille par le descripteur ferme aussi le cas d'un flux accepté puis tronqué.
 */
internal fun writeBackupFile(
    ctx: android.content.Context,
    uri: android.net.Uri,
    bytes: ByteArray
): Long {
    // « wt » et non « w » : certains fournisseurs (SAF adossé au cloud) rendent le document
    // existant sans le tronquer, et une sauvegarde plus courte laissait la fin de l'ancienne —
    // JSON illisible alors que le contrôle de taille, lui, passait.
    val out = ctx.contentResolver.openOutputStream(uri, "wt")
        ?: throw java.io.IOException("fichier impossible à ouvrir en écriture")
    out.use {
        it.write(bytes)
        it.flush()
    }
    // `statSize` vaut -1 quand le fournisseur ne sait pas la donner : ce n'est pas un échec pour
    // autant, le flux a été accepté et refermé sans erreur — on rend alors ce qu'on a écrit.
    val size = runCatching {
        ctx.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
    }.getOrDefault(-1L)
    if (size in 0 until bytes.size.toLong()) {
        throw java.io.IOException("écriture incomplète ($size/${bytes.size} octets)")
    }
    return if (size > 0) size else bytes.size.toLong()
}

/** Titre d'une section du détail (comptes, images) dans la liste défilante. */
@Composable
internal fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
    )
}

/** Horodatage court pour le nom du fichier de sauvegarde. */
internal fun stampNow(): String {
    val c = java.util.Calendar.getInstance()
    return "%04d%02d%02d-%02dh%02d".format(
        c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1,
        c.get(java.util.Calendar.DAY_OF_MONTH), c.get(java.util.Calendar.HOUR_OF_DAY),
        c.get(java.util.Calendar.MINUTE)
    )
}

/**
 * Sélecteur des sections à inclure dans la sauvegarde / à restaurer.
 *
 * [available] : sections proposées (l'import ne donne que celles **présentes dans le fichier**).
 * [tokensInFile] : à l'import, le fichier décide des jetons (`true`/`false`, simple note) ; laissé
 * à null, l'export propose la case à cocher.
 */
@Composable
internal fun SectionPickerDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: (sections: List<String>, includeTokens: Boolean, extra: Boolean) -> Unit,
    available: List<String> = Sections.ALL,
    subtitle: String? = null,
    tokensInFile: Boolean? = null,
    extraCheck: String? = null,
    confirmLabel: String = "Sauvegarder"
) {
    val labels = mapOf(
        Sections.PREFS to "Options (thème, couleurs, polices, vues…)",
        Sections.STATS to "Statistiques de lecture et d'extraction",
        Sections.ACCOUNTS to "Comptes et flux (abonnements, dossiers)",
        Sections.READ to "Favoris (étoiles) et lus des flux locaux",
        Sections.RULES to "Règles de recherche automatique"
    )
    var sel by remember { mutableStateOf(available) }
    var tokens by remember { mutableStateOf(false) }
    var extra by remember { mutableStateOf(false) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Card {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                available.forEach { id ->
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            sel = if (id in sel) sel - id else sel + id
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(id in sel, { sel = if (id in sel) sel - id else sel + id })
                        Text(labels[id] ?: id, Modifier.padding(start = 4.dp))
                    }
                }
                if (extraCheck != null) {
                    Row(
                        Modifier.fillMaxWidth().clickable { extra = !extra },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(extra, { extra = !extra })
                        Text(extraCheck, Modifier.padding(start = 4.dp))
                    }
                }
                if (tokensInFile == null) {
                    Row(
                        Modifier.fillMaxWidth().clickable { tokens = !tokens },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(tokens, { tokens = !tokens })
                        Text("Inclure les jetons de connexion", Modifier.padding(start = 4.dp))
                    }
                    Text(
                        "Les jetons de connexion sont des mots de passe : ne partagez le fichier qu'à une personne de confiance.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    // Ce que le fichier porte réellement : à l'import, aucune case ne changerait
                    // quoi que ce soit (c'est le champ `tokens` qui décide).
                    Text(
                        if (tokensInFile) {
                            "Jetons de connexion : inclus dans le fichier (les comptes sont restaurés)."
                        } else {
                            "Jetons de connexion : absents du fichier (les comptes ne sont pas restaurés)."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onDismiss) { Text("Annuler") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        { onConfirm(sel, tokens, extra) },
                        enabled = sel.isNotEmpty()
                    ) { Text(confirmLabel) }
                }
            }
        }
    }
}
