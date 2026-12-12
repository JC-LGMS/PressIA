// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
@file:OptIn(coil.annotation.ExperimentalCoilApi::class)

package com.pressia.ui
import androidx.compose.ui.res.stringResource

import com.pressia.R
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

/** Stats de lecture : périodes (jour / 7 j / 30 j / tout / année), temps par flux trié, ouvertures par jour. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(vm: PressVM) {
    var period by remember { mutableStateOf(StatsPeriod.WEEK) }
    var year by remember { mutableIntStateOf(0) }
    var sort by remember { mutableStateOf(FeedSort.TIME_DESC) }
    var confirmReset by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(period, year) { vm.loadStats(period, year) }
    val s = vm.stats
    val years = vm.statsYears
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.padding(horizontal = 8.dp, vertical = 8.dp).verticalScroll(scroll).fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatsPeriod.entries.forEach { p ->
                FilterChip(period == p && year == 0, { period = p; year = 0 }, { Text(stringResource(p.labelRes)) })
            }
        }
        if (years.size > 1) {
            Text(stringResource(R.string.ui_par_annee), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                years.take(6).forEach { y ->
                    FilterChip(year == y, { year = if (year == y) 0 else y }, { Text("$y") })
                }
            }
        }
        if (s == null) { CircularProgressIndicator(); return@Column }
        val rangeLabel = when {
            year > 0 -> stringResource(R.string.stats_year, year)
            period == StatsPeriod.ALL -> stringResource(R.string.stats_range_all)
            else -> stringResource(period.labelRes)
        }
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(fmtDuration(s.totalSeconds), style = MaterialTheme.typography.displaySmall)
                Text(stringResource(R.string.stats_total_time, rangeLabel))
                Text(
                    stringResource(R.string.stats_average, fmtDuration(s.avgSeconds)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Compté au premier plan seulement : le temps passé dans Chrome ou l'écran
                // éteint ne gonfle pas le total (voir ArticleScreen).
                Text(
                    stringResource(R.string.stats_only_foreground),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("${s.totalOpens}", stringResource(R.string.stats_articles_opened), Modifier.weight(1f))
            StatCard("${s.readWithoutOpening}", stringResource(R.string.stats_read_without_open), Modifier.weight(1f))
        }
        if (s.perCategory.isNotEmpty()) {
            Text(stringResource(R.string.ui_temps_par_dossier), style = MaterialTheme.typography.titleMedium)
            val maxCat = s.perCategory.maxOfOrNull { it.second } ?: 1
            s.perCategory.forEach { (label, secs) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(label, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(fmtDuration(secs))
                }
                LinearProgressIndicator(
                    progress = { (secs.toFloat() / maxCat).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (s.perFeed.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.ui_temps_par_flux), style = MaterialTheme.typography.titleMedium)
            }
            // Un seul bouton par grandeur : recliquer inverse le sens de tri et la flèche.
            val sortByTime = sort == FeedSort.TIME_DESC || sort == FeedSort.TIME_ASC
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = sortByTime,
                    onClick = { sort = if (sort == FeedSort.TIME_DESC) FeedSort.TIME_ASC else FeedSort.TIME_DESC },
                    label = { Text(stringResource(if (sort == FeedSort.TIME_ASC) FeedSort.TIME_ASC.labelRes else FeedSort.TIME_DESC.labelRes)) }
                )
                FilterChip(
                    selected = !sortByTime,
                    onClick = { sort = if (sort == FeedSort.OPENS_DESC) FeedSort.OPENS_ASC else FeedSort.OPENS_DESC },
                    label = { Text(stringResource(if (sort == FeedSort.OPENS_ASC) FeedSort.OPENS_ASC.labelRes else FeedSort.OPENS_DESC.labelRes)) }
                )
            }
            val sorted = sortFeeds(s.perFeed, sort)
            val maxFeed = sorted.maxOfOrNull { it.second.first }?.coerceAtLeast(1) ?: 1
            sorted.forEach { (label, v) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(prettyFeedTitle(label).take(40), modifier = Modifier.weight(1f), maxLines = 1)
                    Text(stringResource(R.string.stats_opens_value, fmtDuration(v.first), v.second))
                }
                LinearProgressIndicator(
                    progress = { (v.first.toFloat() / maxFeed).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        val totalEx = s.readabilityOk + s.readabilityKo
        if (totalEx > 0) {
            Text(stringResource(R.string.ui_extraction_des_articles_readability), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(
                    R.string.stats_readability_summary,
                    s.readabilityOk,
                    s.readabilityKo,
                    s.readabilityOk * 100 / totalEx
                ),
                style = MaterialTheme.typography.bodySmall
            )
        }
        // Détail journalier utile sur les courtes périodes seulement : inutile (et trompeur)
        // sur « depuis le début » ou une année entière.
        val showPerDay = year == 0 && (period == StatsPeriod.DAY || period == StatsPeriod.WEEK || period == StatsPeriod.MONTH)
        if (s.perDay.isNotEmpty() && showPerDay) {
            Text(stringResource(R.string.ui_ouvertures_par_jour), style = MaterialTheme.typography.titleMedium)
            val max = s.perDay.maxOfOrNull { it.second } ?: 1
            s.perDay.takeLast(31).forEach { (day, c) ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        dayLabelShort(day, androidx.compose.ui.platform.LocalConfiguration.current.locales[0]), fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(76.dp), maxLines = 1
                    )
                    LinearProgressIndicator(
                        progress = { c.toFloat() / max },
                        modifier = Modifier.weight(1f).height(10.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("$c", fontSize = 12.sp, modifier = Modifier.width(28.dp), maxLines = 1)
                }
            }
        }
        // Les traces de lecture ne partent plus avec un flux ou un compte supprimé : c'est donc
        // à l'utilisateur de décider quand les statistiques repartent de zéro. Confirmation
        // obligatoire, la remise à zéro étant irréversible.
        HorizontalDivider(Modifier.padding(top = 8.dp))
        OutlinedButton({ confirmReset = true }, Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.ui_remettre_les_statistiques_a_zero))
        }
        }
        ColumnPositionIndicator(scroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = ScrollBarInset))
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.ui_remettre_les_statistiques_a_zero_2)) },
            text = {
                Text(
                    stringResource(R.string.stats_reset_body)
                )
            },
            confirmButton = {
                TextButton({
                    confirmReset = false
                    scope.launch {
                        // Non annulable : quitter l'écran pendant l'opération laissait les
                        // évènements effacés sans la borne `STATS_SINCE` (compteurs incohérents).
                        withContext(NonCancellable) { vm.repo.resetStats() }
                        vm.loadStats(period, year)
                    }
                }) { Text(stringResource(R.string.ui_remettre_a_zero), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ confirmReset = false }) { Text(stringResource(R.string.ui_annuler)) } }
        )
    }
}

@Composable
internal fun StatCard(value: String, label: String, mod: Modifier) {
    Card(mod) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}
