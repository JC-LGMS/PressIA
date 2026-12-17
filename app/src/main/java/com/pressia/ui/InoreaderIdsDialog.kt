// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui
import androidx.compose.ui.res.stringResource

import com.pressia.R

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.pressia.data.CloudAccount
import com.pressia.data.remote.InoreaderAuth
import com.pressia.data.remote.inoreaderAuth

/**
 * Identifiants Inoreader employés par l'application : **App ID**, **App Key** et
 * **AUTH** (l'authentification du compte connecté — jeton d'accès OAuth ou cookie de
 * session web).
 *
 * Les trois sont modifiables : l'App ID et l'App Key servent à l'« authentification
 * applicative » (exigée par l'API sur chaque appel), l'AUTH porte le jeton de session du
 * compte. Les valeurs secrètes sont masquées par défaut — un coup d'œil sur l'écran
 * d'un autre ne doit pas suffire à lire un jeton.
 *
 * L'en-tête réellement envoyé est rappelé sous le champ : c'est lui qui compte, et sa
 * forme dépend du type de compte (`Authorization: GoogleLogin auth=…` pour un jeton
 * OAuth, `Cookie: al=…` pour une session capturée dans la WebView).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InoreaderIdsDialog(
    appId: String,
    appKey: String,
    accounts: List<CloudAccount>,
    onDismiss: () -> Unit,
    onSave: (appId: String, appKey: String, auth: String, accountId: String?) -> Unit
) {
    var id by remember { mutableStateOf(appId) }
    var key by remember { mutableStateOf(appKey) }
    var selectedId by remember { mutableStateOf(accounts.firstOrNull()?.id.orEmpty()) }
    val account = accounts.firstOrNull { it.id == selectedId }
    var token by remember(selectedId) { mutableStateOf(account?.token.orEmpty()) }
    var showKey by remember { mutableStateOf(false) }
    var showToken by remember { mutableStateOf(false) }
    val hasAccount = account != null
    // Forme d'authentification déduite du champ : le rappel de l'en-tête envoyé et le
    // libellé s'y adaptent (jeton OAuth ou cookie de session web).
    val cred = inoreaderAuth(token)
    val isCookie = cred is InoreaderAuth.WebCookie

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ui_identifiants_inoreader)) },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    stringResource(R.string.inoreader_ids_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (accounts.size > 1) {
                    Text(
                        stringResource(R.string.ui_vos_comptes),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    accounts.forEach { acc ->
                        Row(
                            Modifier.fillMaxWidth().clickable { selectedId = acc.id },
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            RadioButton(selected = acc.id == selectedId, onClick = null)
                            Text(acc.name.ifBlank { acc.label }, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                OutlinedTextField(
                    value = id,
                    onValueChange = { id = it },
                    label = { Text(stringResource(R.string.ui_app_id)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                )
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text(stringResource(R.string.ui_app_key)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    visualTransformation = if (showKey) androidx.compose.ui.text.input.VisualTransformation.None
                    else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton({ showKey = !showKey }) {
                            Icon(
                                if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                stringResource(if (showKey) R.string.inoreader_key_hide else R.string.inoreader_key_show),
                                Modifier.size(18.dp)
                            )
                        }
                    }
                )
                if (hasAccount) {
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        label = { Text(if (isCookie) stringResource(R.string.ino_auth_cookie) else stringResource(R.string.ino_auth_token)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        visualTransformation = if (showToken) androidx.compose.ui.text.input.VisualTransformation.None
                        else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton({ showToken = !showToken }) {
                                Icon(
                                    if (showToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    if (showToken) stringResource(R.string.inoreader_token_hide) else stringResource(R.string.inoreader_token_show),
                                    Modifier.size(18.dp)
                                )
                            }
                        }
                    )
                    // L'en-tête réellement envoyé : c'est lui qui compte.
                    Text(
                        stringResource(R.string.inoreader_header_sent),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SelectionContainer {
                        Text(
                            when {
                                cred == null -> "…"
                                !showToken -> stringResource(R.string.inoreader_token_masked)
                                cred is InoreaderAuth.WebCookie -> "Cookie: " + cred.cookie
                                else -> "Authorization: GoogleLogin auth=" + (cred as InoreaderAuth.OAuth).token
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        stringResource(R.string.inoreader_replace_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        stringResource(R.string.inoreader_no_account),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton({
                onSave(id.trim(), key.trim(), token.trim(), account?.id)
                onDismiss()
            }) { Text(stringResource(R.string.ui_enregistrer)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.ui_annuler)) } }
    )
}
