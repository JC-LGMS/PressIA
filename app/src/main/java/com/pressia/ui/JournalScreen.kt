// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui
import androidx.compose.ui.res.stringResource

import com.pressia.R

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
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    val entries = remember(query, all) {
        if (query.isBlank()) all
        else all.filter {
            ctx.getString(kindLabelRes(it.kind)).contains(query, ignoreCase = true) ||
                it.who.contains(query, ignoreCase = true) ||
                it.msg.contains(query, ignoreCase = true) ||
                (it.link?.contains(query, ignoreCase = true) == true)
        }
    }
    val listState = rememberLazyListState()
    // Nouvelle recherche : on repart du haut (la liste change de longueur sous les yeux).
    LaunchedEffect(query) { listState.scrollToItem(0) }
    val allCount = all.size
    SelectableArea {
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            query, { query = it },
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp),
            label = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            singleLine = true,
            trailingIcon = if (query.isBlank()) null else {
                {
                    IconButton({ query = "" }) { Icon(Icons.Filled.Close, stringResource(R.string.ui_effacer_la_recherche)) }
                }
            }
        )
        Text(
            when {
                query.isNotBlank() && entries.isEmpty() -> stringResource(R.string.journal_empty_query, query)
                query.isNotBlank() -> stringResource(R.string.journal_count_query, entries.size, query)
                allCount == 0 -> stringResource(R.string.journal_empty_all)
                else -> stringResource(R.string.journal_count_all, allCount)
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp)
        )
        HorizontalDivider()
        if (entries.isEmpty()) {
            Text(
                if (query.isBlank()) stringResource(R.string.journal_empty_all_sentence)
                else stringResource(R.string.journal_no_match),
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
            LocalDate.now() -> stringResource(R.string.today)
            LocalDate.now().minusDays(1) -> stringResource(R.string.yesterday)
            else -> day.format(
                java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM)
                    .withLocale(androidx.compose.ui.platform.LocalConfiguration.current.locales[0])
            )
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
    val time = java.text.DateFormat.getTimeInstance(
        java.text.DateFormat.SHORT,
        ctx.resources.configuration.locales[0]
    ).format(java.util.Date(e.at))
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Icon(icon, null, Modifier.size(18.dp).padding(top = 2.dp), tint = tint)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "${ctx.getString(kindLabelRes(e.kind))} · $time" + if (e.who.isNotBlank()) " · ${e.who}" else "",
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
                            toast(ctx, ctx.getString(R.string.ui_adresse_copiee))
                        }
                    )
                    IconButton({
                        copyLink(ctx, e.link)
                        toast(ctx, ctx.getString(R.string.ui_adresse_copiee))
                    }, Modifier.size(32.dp)) {
                        Icon(Icons.Filled.ContentCopy, stringResource(R.string.ui_copier_l_adresse), Modifier.size(16.dp))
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

private fun kindLabelRes(kind: String): Int = when (kind) {
    SyncLogKind.OK -> R.string.journal_kind_ok
    SyncLogKind.ERROR -> R.string.journal_kind_error
    SyncLogKind.IMAGE -> R.string.journal_kind_image
    SyncLogKind.QUEUE -> R.string.journal_kind_queue
    else -> R.string.journal_kind_event
}
