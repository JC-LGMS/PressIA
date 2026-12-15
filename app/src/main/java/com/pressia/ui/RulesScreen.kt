// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui
import androidx.compose.ui.res.stringResource

import com.pressia.R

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
                    Text(stringResource(R.string.ui_creer_une_regle))
                }
                Text(
                    stringResource(R.string.rules_intro),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )
            }
            if (vm.rules.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.rules_empty),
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
            title = { Text(stringResource(R.string.ui_supprimer_la_regle)) },
            text = { Text(stringResource(R.string.rule_delete_body, rule.name)) },
            confirmButton = {
                TextButton({
                    vm.deleteRule(rule.id)
                    toDelete = null
                    toast(ctx, ctx.getString(R.string.ui_regle_supprimee))
                }) { Text(stringResource(R.string.ui_supprimer)) }
            },
            dismissButton = { TextButton({ toDelete = null }) { Text(stringResource(R.string.ui_annuler)) } }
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
                    Text(stringResource(R.string.ui_rechercher_3))
                }
                TextButton(
                    onEdit, Modifier.height(36.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) { Text(stringResource(R.string.ui_modifier)) }
                Spacer(Modifier.weight(1f))
                IconButton(onDelete, Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Delete, stringResource(R.string.ui_supprimer_la_regle_2), Modifier.size(20.dp))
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
    // Permission des notifications (Android 13+), demandée quand « Notifier » est activé.
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val askNotifications = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { }
    var markRead by remember(initial) { mutableStateOf(initial?.markRead ?: false) }
    var star by remember(initial) { mutableStateOf(initial?.star ?: false) }
    var highlight by remember(initial) { mutableStateOf(initial?.highlight ?: false) }
    var notify by remember(initial) { mutableStateOf(initial?.notify ?: false) }
    var systemNotify by remember(initial) { mutableStateOf(initial?.systemNotify ?: false) }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }
    val valid = name.isNotBlank() && query.trim().length >= 2

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.rules_new else R.string.rules_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    name, { name = it },
                    Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.ui_nom_de_la_regle)) },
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
                Text(stringResource(R.string.ui_quand_la_regle_est_active_apres_une_synchronisat), style = MaterialTheme.typography.labelLarge)
                RuleSwitch(stringResource(R.string.rules_mark_read), markRead) { markRead = it }
                RuleSwitch(stringResource(R.string.rules_star), star) { star = it }
                RuleSwitch(stringResource(R.string.rules_highlight), highlight) { highlight = it }
                RuleSwitch(stringResource(R.string.rules_notify), notify) { notify = it }
                RuleSwitch(stringResource(R.string.rules_system_notify), systemNotify) {
                    systemNotify = it
                    // Android 13+ : sans cette permission, la notification système n'existe pas.
                    // On la demande au moment où l'utilisateur l'active, pas au lancement.
                    if (it && android.os.Build.VERSION.SDK_INT >= 33 &&
                        androidx.core.content.ContextCompat.checkSelfPermission(
                            ctx, android.Manifest.permission.POST_NOTIFICATIONS
                        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                RuleSwitch(stringResource(R.string.rules_active), active) { active = it }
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
                            systemNotify = systemNotify,
                            active = active,
                            // Une règle neuve ne doit pas annoncer ses résultats déjà présents.
                            lastRunAt = initial?.lastRunAt
                                ?: System.currentTimeMillis()
                        )
                    )
                }
            ) { Text(stringResource(R.string.ui_enregistrer)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.ui_annuler)) } }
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
