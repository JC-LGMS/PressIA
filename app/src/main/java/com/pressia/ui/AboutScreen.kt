// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
@file:OptIn(coil.annotation.ExperimentalCoilApi::class)

package com.pressia.ui
import androidx.compose.ui.res.stringResource

import com.pressia.R
import androidx.annotation.StringRes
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

/** Écran « À propos » : nom, version, description courte, bouton vers le code source,
 * puis résumé cherchable des fonctionnalités et règles de l'application. */
@Composable
fun AboutScreen(onChangelog: () -> Unit = {}) {
    val ctx = LocalContext.current
    val version = remember { appVersionName(ctx) }
    var query by remember { mutableStateOf("") }
    val topics = ArrayList<Pair<String, String>>(ABOUT_TOPICS.size)
    for (topic in ABOUT_TOPICS) topics += stringResource(topic.titleRes) to stringResource(topic.bodyRes)
    // Filtrage simple sur le titre et le texte : le résumé reste lisible sans quitter l'écran.
    val shown = remember(query, topics) {
        if (query.isBlank()) topics
        else topics.filter { (title, body) ->
            title.contains(query, ignoreCase = true) || body.contains(query, ignoreCase = true)
        }
    }
    // Texte sélectionnable (mêmes actions que l'écran article : copier, chercher, traduire) —
    // le résumé se cite souvent.
    val scroll = rememberScrollState()
    SelectableArea {
    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = androidx.compose.ui.res.painterResource(com.pressia.R.drawable.ic_launcher),
                contentDescription = null,
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(18.dp))
            )
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.ui_pressia), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (!version.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                // Même geste que dans le tiroir : le numéro de version (avec sa date de build)
                // ouvre le journal des modifications.
                Text(
                    stringResource(R.string.about_version, version), style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable(onClick = onChangelog)
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                stringResource(R.string.about_license),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.about_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            // minSdk 26 (app/build.gradle.kts) : Android 8.0 Oreo.
            Text(
                stringResource(R.string.about_android),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            OutlinedButton({ openUrl(ctx, "https://github.com/JC-LGMS/PressIA-JCP") }) {
                Text(stringResource(R.string.ui_code_source))
            }
        }
        Spacer(Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.ui_fonctionnalites_et_regles), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            query, { query = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (query.isBlank()) stringResource(R.string.about_topics_count, topics.size)
            else stringResource(R.string.about_search_count, shown.size, query),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        if (shown.isEmpty()) {
            Text(
                stringResource(R.string.about_no_match),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            shown.forEach { topic ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(highlightTerm(topic.first, query), style = MaterialTheme.typography.titleSmall)
                        Text(
                            highlightTerm(topic.second, query), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
    ColumnPositionIndicator(
        scroll,
        Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = ScrollBarInset)
    )
    }
    }
}

/** Un sujet du résumé « À propos » : titre court + règle ou fonctionnalité en une phrase. */
internal data class AboutTopic(@StringRes val titleRes: Int, @StringRes val bodyRes: Int)

/**
 * Occurrences de [term] dans [text], casse ignorée — le même test que le filtre de la recherche,
 * qui retient un sujet dès que son titre ou son résumé le contient.
 */
fun termRanges(text: String, term: String): List<IntRange> {
    if (term.isEmpty()) return emptyList()
    val out = mutableListOf<IntRange>()
    var from = 0
    while (true) {
        val at = text.indexOf(term, from, ignoreCase = true)
        if (at < 0) return out
        out.add(at until at + term.length)
        from = at + term.length
    }
}

/** Texte du résumé avec le terme cherché surligné : on voit tout de suite pourquoi il est là. */
@Composable
internal fun highlightTerm(text: String, term: String): AnnotatedString {
    val background = MaterialTheme.colorScheme.primaryContainer
    return remember(text, term, background) {
        val ranges = termRanges(text, term)
        if (ranges.isEmpty()) AnnotatedString(text)
        else buildAnnotatedString {
            append(text)
            ranges.forEach { addStyle(SpanStyle(background = background), it.first, it.last + 1) }
        }
    }
}

/**
 * Ce que PressIA sait faire et les règles qu'elle applique, en langage utilisateur.
 * Chaque entrée reprend un comportement réel et vérifiable de l'application (voir l'écran
 * ou le réglage cité) : en ajouter un nouveau impose de vérifier le comportement d'abord.
 */
internal val ABOUT_TOPICS = listOf(
    AboutTopic(R.string.about_1_title, R.string.about_1_body),
    AboutTopic(R.string.about_2_title, R.string.about_2_body),
    AboutTopic(R.string.about_3_title, R.string.about_3_body),
    AboutTopic(R.string.about_4_title, R.string.about_4_body),
    AboutTopic(R.string.about_5_title, R.string.about_5_body),
    AboutTopic(R.string.about_6_title, R.string.about_6_body),
    AboutTopic(R.string.about_7_title, R.string.about_7_body),
    AboutTopic(R.string.about_8_title, R.string.about_8_body),
    AboutTopic(R.string.about_9_title, R.string.about_9_body),
    AboutTopic(R.string.about_10_title, R.string.about_10_body),
    AboutTopic(R.string.about_11_title, R.string.about_11_body),
    AboutTopic(R.string.about_12_title, R.string.about_12_body),
    AboutTopic(R.string.about_13_title, R.string.about_13_body),
    AboutTopic(R.string.about_14_title, R.string.about_14_body),
    AboutTopic(R.string.about_15_title, R.string.about_15_body),
    AboutTopic(R.string.about_16_title, R.string.about_16_body),
    AboutTopic(R.string.about_17_title, R.string.about_17_body),
    AboutTopic(R.string.about_18_title, R.string.about_18_body),
    AboutTopic(R.string.about_19_title, R.string.about_19_body),
    AboutTopic(R.string.about_20_title, R.string.about_20_body),
    AboutTopic(R.string.about_21_title, R.string.about_21_body),
    AboutTopic(R.string.about_22_title, R.string.about_22_body),
    AboutTopic(R.string.about_23_title, R.string.about_23_body),
    AboutTopic(R.string.about_25_title, R.string.about_25_body),
    AboutTopic(R.string.about_24_title, R.string.about_24_body),
)
