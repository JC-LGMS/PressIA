// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ImageNotSupported
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pressia.data.SyncLogEvent
import com.pressia.data.SyncLogKind
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import android.content.ClipData

/**
 * Onglet « Synchronisation » : les **48 dernières heures** de synchronisation — passes réussies,
 * comptes et flux en échec (avec la cause), images non récupérées (avec la cause et leur adresse,
 * copiable) et lignes de la file montante refusées définitivement. Le journal vit dans DataStore
 * (`Prefs.SYNC_LOG`), borné à 48 h et 300 lignes (voir `data/SyncLog.kt`).
 *
 * Texte sélectionnable (mêmes actions que l'écran article) : une adresse d'image se cite souvent ;
 * le champ de recherche filtre les lignes (nature, compte, message, URL) et surligne le terme.
 */
@Composable
fun SyncJournalTab(vm: PressVM) {
    val all = vm.syncLog
    // Relecture à l'ouverture : le journal n'est pas un flux d'état, la synchro peut tourner
    // pendant qu'on est ailleurs.
    LaunchedEffect(Unit) { vm.loadSyncLog() }
    var query by remember { mutableStateOf("") }
    val entries = remember(query, all) {
        if (query.isBlank()) all
        else all.filter {
            kindLabel(it.kind).contains(query, ignoreCase = true) ||
                it.who.contains(query, ignoreCase = true) ||
                it.msg.contains(query, ignoreCase = true) ||
                (it.link?.contains(query, ignoreCase = true) == true)
        }
    }
    val listState = rememberLazyListState()
    // Nouvelle recherche : on repart du haut (la liste change de longueur sous les yeux).
    LaunchedEffect(query) { listState.scrollToItem(0) }
    val ctx = LocalContext.current
    val allCount = all.size
    SelectableArea {
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            query, { query = it },
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp),
            label = { Text("Rechercher…") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            singleLine = true,
            trailingIcon = if (query.isBlank()) null else {
                {
                    IconButton({ query = "" }) { Icon(Icons.Filled.Close, "effacer la recherche") }
                }
            }
        )
        Text(
            when {
                query.isNotBlank() && entries.isEmpty() -> "Aucun événement pour « $query »"
                query.isNotBlank() -> "${entries.size} événement(s) pour « $query »"
                allCount == 0 -> "Aucun événement sur les 48 dernières heures"
                else -> "$allCount événement(s) sur les 48 dernières heures, du plus récent au plus ancien"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp)
        )
        HorizontalDivider()
        if (entries.isEmpty()) {
            Text(
                if (query.isBlank()) "Aucun événement sur les 48 dernières heures."
                else "Aucun événement ne correspond : essayez un autre mot (compte, « image », « refus »…).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
        } else {
            Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    state = listState,
                    // Marge de fin pour la barre d'état et les boutons du bas, comme le journal.
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 14.dp, bottom = 32.dp)
                ) {
                    var lastDay: LocalDate? = null
                    // Clés stables ET uniques : sans elles, Compose appariait par position, et un
                    // changement de filtre posait l'en-tête d'un jour sur les lignes d'un autre.
                    // Le compteur d'occurrences évite une clé en double (deux lignes identiques à
                    // la même milliseconde), qui ferait planter la LazyColumn.
                    val seen = HashMap<String, Int>()
                    entries.forEach { e ->
                        val day = Instant.ofEpochMilli(e.at).atZone(ZoneId.systemDefault()).toLocalDate()
                        if (day != lastDay) {
                            lastDay = day
                            item(key = "day-${day.toEpochDay()}") { DayHeader(day) }
                        }
                        val base = "${e.at}-${e.kind}-${e.who}"
                        val n = (seen[base] ?: 0) + 1
                        seen[base] = n
                        item(key = "ev-$base-$n") { JournalRow(e, query, ctx) }
                    }
                }
                // Ascenseur : même gabarit que partout (ScrollBarWidth, à ScrollBarInset du bord).
                LazyListPositionIndicator(
                    listState,
                    Modifier.align(Alignment.TopEnd).fillMaxHeight()
                        .padding(top = 14.dp, bottom = 32.dp, end = ScrollBarInset)
                )
            }
        }
    }
    }
}

@Composable
private fun DayHeader(day: LocalDate) {
    Text(
        when (day) {
            LocalDate.now() -> "Aujourd'hui"
            LocalDate.now().minusDays(1) -> "Hier"
            else -> day.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        },
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
    )
}

@Composable
private fun JournalRow(e: SyncLogEvent, query: String, ctx: android.content.Context) {
    val (icon, tint) = when (e.kind) {
        SyncLogKind.OK -> Icons.Filled.CheckCircle to MaterialTheme.colorScheme.primary
        SyncLogKind.ERROR -> Icons.Filled.Error to MaterialTheme.colorScheme.error
        SyncLogKind.IMAGE ->
            Icons.Filled.ImageNotSupported to MaterialTheme.colorScheme.onSurfaceVariant
        SyncLogKind.QUEUE -> Icons.Filled.Block to MaterialTheme.colorScheme.tertiary
        else -> Icons.Filled.CheckCircle to Color.Unspecified
    }
    val time = DateTimeFormatter.ofPattern("HH:mm")
        .format(Instant.ofEpochMilli(e.at).atZone(ZoneId.systemDefault()))
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Icon(icon, null, Modifier.size(18.dp).padding(top = 2.dp), tint = tint)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "${kindLabel(e.kind)} · $time" + if (e.who.isNotBlank()) " · ${e.who}" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (e.msg.isNotBlank()) {
                Text(highlightTerm(e.msg, query), style = MaterialTheme.typography.bodySmall)
            }
            // Adresse de l'image manquante : touchée, elle est copiée (le libellé le dit).
            if (!e.link.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        highlightTerm(e.link, query),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).clickable {
                            copyLink(ctx, e.link)
                            toast(ctx, "Adresse copiée")
                        }
                    )
                    IconButton({
                        copyLink(ctx, e.link)
                        toast(ctx, "Adresse copiée")
                    }, Modifier.size(32.dp)) {
                        Icon(Icons.Filled.ContentCopy, "copier l'adresse", Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

private fun copyLink(ctx: android.content.Context, url: String) {
    ctx.getSystemService(android.content.ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText("URL", url))
}

private fun kindLabel(kind: String): String = when (kind) {
    SyncLogKind.OK -> "Synchro réussie"
    SyncLogKind.ERROR -> "Erreur de synchro"
    SyncLogKind.IMAGE -> "Image non récupérée"
    SyncLogKind.QUEUE -> "Refus de la file"
    else -> "Événement"
}
