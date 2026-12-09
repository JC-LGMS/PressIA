// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.pressia.data.Rule
import com.pressia.data.ruleActionsLabel
import com.pressia.data.ruleSearchLabel
import java.util.UUID

/**
 * Page « Règles » : les recherches enregistrées, leur état actif, leurs actions automatiques.
 * « Créer » et « Modifier » renvoient vers l'écran Recherche, paramétré avec la règle : c'est là
 * qu'on voit ses résultats et qu'on l'enregistre.
 */
@Composable
fun RulesScreen(vm: PressVM, onCreate: () -> Unit, onRun: (Rule) -> Unit, onEdit: (Rule) -> Unit) {
    val ctx = LocalContext.current
    val listState = rememberLazyListState()
    var toDelete by remember { mutableStateOf<Rule?>(null) }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(), state = listState,
            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 72.dp)
        ) {
            item {
                Button(onClick = onCreate, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Créer une règle")
                }
                Text(
                    "Une règle reprend une recherche (mots-clés, portée, texte ou titre). Active, elle " +
                        "s'applique après chaque synchronisation : marquer lu, ajouter aux favoris ou " +
                        "mettre en surbrillance les articles trouvés, et prévenir des nouveaux.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )
            }
            if (vm.rules.isEmpty()) {
                item {
                    Text(
                        "Aucune règle pour le moment.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            items(vm.rules, key = { it.id }) { rule ->
                RuleCard(
                    rule,
                    onActive = { vm.setRuleActive(rule.id, it) },
                    onRun = { onRun(rule) },
                    onEdit = { onEdit(rule) },
                    onDelete = { toDelete = rule }
                )
                Spacer(Modifier.height(4.dp))
            }
        }
        LazyListPositionIndicator(
            listState,
            Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = ScrollBarInset)
        )
    }
    toDelete?.let { rule ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Supprimer la règle ?") },
            text = { Text("« ${rule.name} » sera oubliée. Ses surbrillances partent à la prochaine synchronisation.") },
            confirmButton = {
                TextButton({
                    vm.deleteRule(rule.id)
                    toDelete = null
                    toast(ctx, "Règle supprimée")
                }) { Text("Supprimer") }
            },
            dismissButton = { TextButton({ toDelete = null }) { Text("Annuler") } }
        )
    }
}

@Composable
private fun RuleCard(
    rule: Rule,
    onActive: (Boolean) -> Unit,
    onRun: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    rule.name, Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Switch(checked = rule.active, onCheckedChange = onActive)
            }
            // Critères et actions sur la même ligne : la mention « Active » répétait
            // l'interrupteur et les actions avaient leur propre ligne, soit deux lignes de trop
            // par règle.
            Text(
                buildAnnotatedString {
                    append(ruleSearchLabel(rule))
                    ruleActionsLabel(rule)?.let {
                        withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                            append(" · $it")
                        }
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 8.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onRun, Modifier.height(36.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Filled.Search, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rechercher")
                }
                TextButton(
                    onEdit, Modifier.height(36.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) { Text("Modifier") }
                Spacer(Modifier.weight(1f))
                IconButton(onDelete, Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Delete, "supprimer la règle", Modifier.size(20.dp))
                }
            }
        }
    }
}

/**
 * Modale de règle, ouverte depuis l'écran Recherche : nom, actions automatiques, notification,
 * état actif. Les critères viennent de la recherche en cours (le résumé le rappelle) ; modifier la
 * recherche derrière la modale est impossible, elle les fige à son ouverture.
 */
@Composable
fun RuleDialog(
    initial: Rule?,
    query: String,
    scope: Scope,
    withBody: Boolean,
    onDismiss: () -> Unit,
    onSave: (Rule) -> Unit
) {
    // Une règle neuve reprend le texte cherché comme nom : le champ s'ouvrait vide alors que
    // c'est presque toujours ce qu'on y met (« nvidia », « RTX »…), il ne restait qu'à valider.
    var name by remember(initial) { mutableStateOf(initial?.name ?: query.trim()) }
    var markRead by remember(initial) { mutableStateOf(initial?.markRead ?: false) }
    var star by remember(initial) { mutableStateOf(initial?.star ?: false) }
    var highlight by remember(initial) { mutableStateOf(initial?.highlight ?: false) }
    var notify by remember(initial) { mutableStateOf(initial?.notify ?: false) }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }
    val valid = name.isNotBlank() && query.trim().length >= 2

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nouvelle règle" else "Modifier la règle") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    name, { name = it },
                    Modifier.fillMaxWidth(),
                    label = { Text("Nom de la règle") },
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    ruleSearchLabel(
                        Rule("", name, query, scope.feedId, scope.categoryId, scope.label, withBody)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Text("Quand la règle est active, après une synchronisation :", style = MaterialTheme.typography.labelLarge)
                RuleSwitch("Marquer les articles trouvés lus", markRead) { markRead = it }
                RuleSwitch("Les ajouter aux favoris", star) { star = it }
                RuleSwitch("Les mettre en surbrillance", highlight) { highlight = it }
                RuleSwitch("Signaler les nouveaux articles dans un bandeau", notify) { notify = it }
                RuleSwitch("Règle active", active) { active = it }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    onSave(
                        Rule(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            query = query.trim(),
                            feedId = scope.feedId,
                            categoryId = scope.categoryId,
                            scopeLabel = scope.label,
                            withBody = withBody,
                            markRead = markRead,
                            star = star,
                            highlight = highlight,
                            notify = notify,
                            active = active,
                            // Une règle neuve ne doit pas annoncer ses résultats déjà présents.
                            lastRunAt = initial?.lastRunAt
                                ?: System.currentTimeMillis()
                        )
                    )
                }
            ) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Annuler") } }
    )
}

@Composable
private fun RuleSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
