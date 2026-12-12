// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pressia.R

/**
 * Drawer de PressIA.
 *
 * Deux principes retenus pour cette refonte :
 *  - **tout est scrollable**, y compris l'en-tête et les actions : un élément fixe en bas rendait
 *    le reste inaccessible sur un écran court ;
 *  - **la taille des libellés est réglable** ([com.pressia.data.local.Prefs.DRAWER_TEXT_SCALE]),
 *    100 % par défaut, donc aucun changement pour qui ne touche à rien.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PressDrawer(vm: PressVM, currentRoute: String, onNavigate: (String) -> Unit, onClose: () -> Unit) {
    val textScale by vm.drawerScale.collectAsState()

    // Un seul menu contextuel pour toute la colonne : chaque élément est désigné par une clé
    // composite, ce qui évite d'empiler un état par dossier et par flux.

    // 100 % = l'ancien 125 % : base relevée d'un quart (17,5 sp).
    val feedSp = (17.5f * textScale / 100f).coerceIn(11f, 25f)
    // Numéro de version affiché en bas du drawer, en petit.
    val ctx = LocalContext.current
    val version = remember { appVersionName(ctx, withBuildDate = false) }
    // Date de la dernière synchronisation **réussie** : `LAST_SYNC_AT` n'est écrit que sur un
    // succès du pipeline (jamais sur un échec), 0 = aucune synchro terminée sur cet appareil.
    val lastSyncAt by remember(vm.repo.prefs) {
        vm.repo.prefs.flow(com.pressia.data.local.Prefs.LAST_SYNC_AT, 0L)
    }.collectAsState(initial = 0L)

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.width(292.dp)
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 6.dp)
                .padding(top = 10.dp, bottom = 24.dp)
        ) {
            // ---- en-tête : icône de l'application, nom, puis actions en haut à droite ------
            // Le compteur de non-lus a été retiré : il était le seul élément de la colonne à ne
            // pas être une action, et chaque flux porte déjà son propre compteur.
            val appearance by vm.appearance.collectAsState()
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = androidx.compose.ui.res.painterResource(com.pressia.R.drawable.ic_launcher),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp).clip(RoundedCornerShape(7.dp))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "PressIA", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                AppearanceButton(Icons.Filled.BrightnessAuto, stringResource(R.string.drawer_appearance_auto), appearance == "auto") {
                    vm.setAppearance("auto")
                }
                AppearanceButton(Icons.Filled.LightMode, stringResource(R.string.drawer_appearance_light), appearance == "light") {
                    vm.setAppearance("light")
                }
                AppearanceButton(Icons.Filled.DarkMode, stringResource(R.string.drawer_appearance_night), appearance == "night") {
                    vm.setAppearance("night")
                }

            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider()
            Spacer(Modifier.height(6.dp))

            // ---- navigation principale ------------------------------------------------------
            val allArticlesLabel = stringResource(R.string.nav_all_articles)
            DrawerRow(Icons.Filled.Home, stringResource(R.string.nav_home), currentRoute == "home", feedSp) {
                onNavigate("home"); onClose()
            }
            // La liste à plat de tous les flux n'était atteignable que par le bouton retour depuis
            // un dossier : elle a maintenant sa propre entrée.
            DrawerRow(
                Icons.AutoMirrored.Filled.List, allArticlesLabel,
                currentRoute == "stream" && vm.scope.feedId == null && vm.scope.categoryId == null, feedSp
            ) {
                vm.switchScope(Scope(label = allArticlesLabel))
                onNavigate("stream"); onClose()
            }
            DrawerRow(Icons.Filled.Star, stringResource(R.string.ui_favoris), currentRoute == "starred", feedSp) {
                onNavigate("starred"); onClose()
            }
            DrawerRow(Icons.Filled.ContentCopy, stringResource(R.string.nav_duplicates), currentRoute == "dedup", feedSp) {
                onNavigate("dedup"); onClose()
            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider()
            Spacer(Modifier.height(6.dp))
            DrawerRow(Icons.Filled.Search, stringResource(R.string.ui_recherche), currentRoute == "search", feedSp) {
                onNavigate("search"); onClose()
            }
            DrawerRow(Icons.Filled.Rule, stringResource(R.string.nav_rules), currentRoute == "rules", feedSp) {
                onNavigate("rules"); onClose()
            }
            DrawerRow(Icons.Filled.BarChart, stringResource(R.string.nav_stats), currentRoute == "stats", feedSp) {
                onNavigate("stats"); onClose()
            }
            DrawerRow(Icons.Filled.Settings, stringResource(R.string.nav_settings), currentRoute == "settings", feedSp) {
                onNavigate("settings"); onClose()
            }
            DrawerRow(Icons.Filled.AccountCircle, stringResource(R.string.nav_accounts), currentRoute == "login", feedSp) {
                onNavigate("login"); onClose()
            }
            DrawerRow(Icons.Filled.Save, stringResource(R.string.nav_backup), currentRoute == "backup", feedSp) {
                onNavigate("backup"); onClose()
            }
            DrawerRow(Icons.Filled.Info, stringResource(R.string.nav_about), currentRoute == "about", feedSp) {
                onNavigate("about"); onClose()
            }
            Spacer(Modifier.height(6.dp))
            HorizontalDivider()
            Spacer(Modifier.height(6.dp))
            // Pied du menu : dernière synchro réussie (français), puis la version de l'app.
            Text(
                if (lastSyncAt > 0) stringResource(R.string.drawer_last_sync, fmtDateTime(lastSyncAt))
                else stringResource(R.string.drawer_never_synced),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            if (!version.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                // Le numéro de version ouvre le journal des modifications : c'est là qu'on
                // cherche « ce qui a changé ». La date de build, elle, reste sur l'écran À propos.
                Text(
                    "v$version",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth().clickable {
                        onNavigate("changelog")
                        onClose()
                    }
                )
            }
        }
    }
}


@Composable
private fun DrawerRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    fontSize: Float,
    onClick: () -> Unit
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(10.dp))
        Text(
            label,
            fontSize = fontSize.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AppearanceButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    IconButton(onClick = { onClick() }) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(20.dp))
    }
}
