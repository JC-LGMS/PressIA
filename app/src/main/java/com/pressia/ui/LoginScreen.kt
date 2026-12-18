// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

import com.pressia.R

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pressia.BuildConfig
import com.pressia.data.CloudAccount
import com.pressia.data.local.Prefs
import com.pressia.data.local.SubscriptionEntity
import com.pressia.data.remote.OAuth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Écran Comptes.
 *
 * Organisation retenue : trois sections — **agrégateur de flux RSS** (Feedly, Inoreader,
 * liste des comptes connectés), **flux RSS locaux**, puis **services tiers** (Instapaper).
 * C'est l'ordre qui répond à la question posée le plus souvent — « j'ai bien connecté ce
 * compte ? » — sans avoir à faire défiler l'écran.
 *
 * Plusieurs comptes peuvent être enregistrés, y compris plusieurs comptes du même service : chacun
 * garde ses dossiers et ses abonnements. Un seul est « actif » : c'est lui qui sert de référence
 * aux opérations courantes et à la première synchronisation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    vm: PressVM,
    onOAuth: (String) -> Unit,
    onFeedlySignIn: () -> Unit = {},
    onInoreaderSignIn: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var service by remember { mutableStateOf<String?>(null) }   // service en cours de connexion
    var inoreaderId by remember { mutableStateOf("") }
    var inoreaderKey by remember { mutableStateOf("") }
    var rssUrl by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    /** Découverte en cours pour l'URL saisie, et flux proposés quand la page en annonce plusieurs. */
    var rssBusy by remember { mutableStateOf(false) }
    var feedChoices by remember { mutableStateOf<List<com.pressia.data.remote.DiscoveredFeed>?>(null) }
    // FreshRSS : adresse du serveur, identifiant, mot de passe (rien n'est conservé sauf le
    // jeton rendu par le serveur, dans le compte).
    var frServer by remember { mutableStateOf("") }
    var frUser by remember { mutableStateOf("") }
    var frPass by remember { mutableStateOf("") }
    var frBusy by remember { mutableStateOf(false) }
    var frMsg by remember { mutableStateOf("") }
    /** Connexion à un serveur FreshRSS **en clair** : confirmation demandée (mot de passe en clair). */
    var frInsecure by remember { mutableStateOf(false) }
    // Miniflux : serveur, identifiant (facultatif si clé d'API), mot de passe ou clé d'API.
    var mfServer by remember { mutableStateOf("") }
    var mfUser by remember { mutableStateOf("") }
    var mfPass by remember { mutableStateOf("") }
    var mfBusy by remember { mutableStateOf(false) }
    var mfMsg by remember { mutableStateOf("") }
    var mfInsecure by remember { mutableStateOf(false) }
    // NewsBlur : identifiant et mot de passe (le cookie de session est conservé).
    var nbUser by remember { mutableStateOf("") }
    var nbPass by remember { mutableStateOf("") }
    var nbBusy by remember { mutableStateOf(false) }
    var nbMsg by remember { mutableStateOf("") }
    var instaUser by remember { mutableStateOf("") }
    var instaPass by remember { mutableStateOf("") }
    var instaBusy by remember { mutableStateOf(false) }
    var confirmInsta by remember { mutableStateOf(false) }
    val instaConnected by vm.instapaperUser.collectAsState()
    val instaMode by vm.instapaperMode.collectAsState()
    var localFeeds by remember { mutableStateOf<List<SubscriptionEntity>>(emptyList()) }
    var removing by remember { mutableStateOf<CloudAccount?>(null) }
    var removingFeed by remember { mutableStateOf<SubscriptionEntity?>(null) }
    /** Dialogue « Identifiants Inoreader » ouvert ? */
    var showInoreaderIds by remember { mutableStateOf(false) }
    /**
     * Identifiants d'application **effectivement employés** : préférences de l'utilisateur,
     * sinon valeurs par défaut (celles de l'extension officielle). Distincts des champs
     * `inoreaderId`/`inoreaderKey` ci-dessus, qui ne portent que ce que l'utilisateur a
     * saisi pour le flux OAuth.
     */
    var inoAppId by remember { mutableStateOf("") }
    var inoAppKey by remember { mutableStateOf("") }

    val accounts = vm.accounts
    /** Comptes Inoreader connectés : c'est l'un d'eux qui porte l'en-tête d'authentification (AUTH). */
    val inoAccounts = accounts.filter { it.service == "inoreader" }
    // Comptes à la session expirée : avertis avec réinvite (boutons de connexion existants).
    val expired by vm.expiredAccounts.collectAsState()

    /** Connexion à un serveur FreshRSS (déjà confirmée si le serveur est en clair). */
    fun frConnect() {
        frBusy = true; frMsg = ""
        vm.connectFreshRss(frServer, frUser, frPass) { err ->
            frBusy = false
            if (err == null) {
                frPass = ""
                service = null
                toast(ctx, ctx.getString(R.string.ui_compte_freshrss_connecte))
            } else {
                frMsg = err
            }
        }
    }

    fun mfConnect() {
        mfBusy = true; mfMsg = ""
        vm.connectMiniflux(mfServer, mfUser, mfPass) { err ->
            mfBusy = false
            if (err == null) {
                mfPass = ""
                service = null
                toast(ctx, ctx.getString(R.string.ui_compte_miniflux_connecte))
            } else {
                mfMsg = err
            }
        }
    }

    fun nbConnect() {
        nbBusy = true; nbMsg = ""
        vm.connectNewsBlur(nbUser, nbPass) { err ->
            nbBusy = false
            if (err == null) {
                nbPass = ""
                service = null
                toast(ctx, ctx.getString(R.string.ui_compte_newsblur_connecte))
            } else {
                nbMsg = err
            }
        }
    }

    LaunchedEffect(Unit) {
        val d = vm.repo.prefs.data.first()
        // Identifiants de l'application Inoreader de l'utilisateur (s'il en a enregistré une).
        // Vide par défaut : l'identifiant par défaut, celui de l'extension officielle, sert à
        // l'« authentification applicative » mais n'a pas notre URL de redirection déclarée —
        // le flux OAuth exigerait une application à lui.
        inoreaderId = d[Prefs.INOREADER_APP_ID]?.takeIf { it.isNotBlank() }.orEmpty()
        inoreaderKey = com.pressia.data.TokenVault.reveal(d[Prefs.INOREADER_APP_KEY]).orEmpty()
        // Valeurs employées pour les appels d'API : préférences, sinon valeurs par défaut.
        inoAppId = inoreaderId.ifBlank { BuildConfig.INOREADER_APP_ID }
        inoAppKey = inoreaderKey.ifBlank { BuildConfig.INOREADER_APP_KEY }
        localFeeds = vm.repo.localFeeds()
        vm.loadAccount()
    }
    // Les flux locaux sont affichés sous leur propre section : ils ne dépendent d'aucun compte.
    LaunchedEffect(vm.localFeeds) { localFeeds = vm.localFeeds }

    val loginScroll = rememberScrollState()
    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.padding(horizontal = 8.dp, vertical = 12.dp).verticalScroll(loginScroll).fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(stringResource(R.string.ui_agregateur_de_flux_rss), style = MaterialTheme.typography.titleMedium)

        // ---- Feedly ------------------------------------------------------------------------
        OutlinedButton(
            {
                service = "feedly"; msg = ""
                onFeedlySignIn()
            },
            Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.RssFeed, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.ui_se_connecter_avec_feedly))
        }
        Text(
            stringResource(R.string.login_feedly_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // ---- Inoreader ---------------------------------------------------------------------
        // Connexion « par session » : la page Inoreader s'ouvre dans l'application et le
        // cookie de session est récupéré automatiquement (même principe que Feedly).
        // C'est le chemin le plus simple : ni mot de passe saisi dans PressIA, ni
        // application Inoreader à enregistrer au préalable.
        OutlinedButton(
            { msg = ""; onInoreaderSignIn() },
            Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.RssFeed, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.ui_se_connecter_avec_inoreader))
        }
        Text(
            stringResource(R.string.login_inoreader_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // Identifiants employés : App ID, App Key et en-tête d'authentification. Affichables
        // et remplaçables — un compte Inoreader déclaré par l'utilisateur, ou les valeurs
        // de l'extension officielle du navigateur (valeurs par défaut).
        // Volontairement **discret** : ce n'est pas une action de connexion, c'est une
        // consultation technique. Un `TextButton` (et non un `OutlinedButton`, comme les
        // connexions aux agrégateurs) le distingue d'un coup d'œil.
        TextButton(
            { showInoreaderIds = true },
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            Icon(
                Icons.Filled.VpnKey, null, Modifier.size(15.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.ui_identifiants_inoreader),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // Connexion OAuth : chemin « avancé », qui exige une application Inoreader
        // enregistrée par le développeur, avec `pressia://oauth/inoreader` comme URL de
        // redirection. Les champs démarrent **vides** : l'identifiant par défaut (celui de
        // l'extension officielle, qui sert à l'authentification applicative) n'a pas notre
        // URL de redirection déclarée — Inoreader refuserait le retour.
        OutlinedButton(
            { service = if (service == "inoreader") null else "inoreader"; msg = "" },
            Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.RssFeed, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(if (service == "inoreader") R.string.login_oauth_cancel else R.string.login_oauth_start))
        }
        if (service == "inoreader") {
            OutlinedTextField(
                inoreaderId, { inoreaderId = it }, label = { Text(stringResource(R.string.ui_inoreader_app_id)) },
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )
            OutlinedTextField(
                inoreaderKey, { inoreaderKey = it }, label = { Text(stringResource(R.string.ui_inoreader_app_key)) },
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )
            Button({
                // Rien n'est écrit dans les préférences avant le succès de l'échange : un
                // identifiant faux casserait sinon tous les comptes Inoreader (403).
                vm.pendingInoreaderAppId = inoreaderId.trim()
                vm.pendingInoreaderAppKey = inoreaderKey.trim()
                onOAuth("inoreader")
            }, Modifier.fillMaxWidth(), enabled = inoreaderId.isNotBlank()) { Text(stringResource(R.string.ui_valider_et_connecter)) }
            Text(
                stringResource(R.string.login_oauth_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // ---- FreshRSS (serveur personnel) ---------------------------------------------------
        // Agrégateur auto-hébergé : pas de page de connexion à ouvrir ni d'OAuth, mais
        // l'adresse du serveur avec un identifiant et un mot de passe. PressIA n'en garde que
        // le jeton rendu par le serveur.
        OutlinedButton(
            { service = if (service == "freshrss") null else "freshrss"; frMsg = "" },
            Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Cloud, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (service == "freshrss") stringResource(R.string.login_freshrss_cancel)
                else stringResource(R.string.login_freshrss_connect)
            )
        }
        if (service == "freshrss") {
            OutlinedTextField(
                frServer, { frServer = it }, label = { Text(stringResource(R.string.ui_adresse_du_serveur)) },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("https://freshrss.exemple.org") },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri,
                    autoCorrectEnabled = false
                )
            )
            OutlinedTextField(
                frUser, { frUser = it }, label = { Text(stringResource(R.string.ui_identifiant)) },
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )
            OutlinedTextField(
                frPass, { frPass = it }, label = { Text(stringResource(R.string.ui_mot_de_passe)) },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
                )
            )
            Button(
                {
                    frMsg = ""
                    // Serveur en clair : le mot de passe et le jeton transiteraient en HTTP
                    // (la politique réseau de l'application autorise le clair globalement —
                    // Android ne sait pas le restreindre par hôte). On demande confirmation.
                    if (com.pressia.data.remote.freshRssIsCleartext(frServer)) frInsecure = true
                    else frConnect()
                },
                Modifier.fillMaxWidth(),
                enabled = frServer.isNotBlank() && frUser.isNotBlank() && frPass.isNotEmpty() && !frBusy
            ) { Text(stringResource(if (frBusy) R.string.login_connecting else R.string.ui_valider_et_connecter)) }
            if (frMsg.isNotBlank()) {
                Text(frMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Text(
                stringResource(R.string.login_freshrss_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // ---- Miniflux (serveur personnel) ---------------------------------------------------
        OutlinedButton(
            { service = if (service == "miniflux") null else "miniflux"; mfMsg = "" },
            Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Cloud, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (service == "miniflux") stringResource(R.string.login_miniflux_cancel)
                else stringResource(R.string.login_miniflux_connect)
            )
        }
        if (service == "miniflux") {
            OutlinedTextField(
                mfServer, { mfServer = it }, label = { Text(stringResource(R.string.ui_adresse_du_serveur)) },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("https://miniflux.exemple.org") },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri,
                    autoCorrectEnabled = false
                )
            )
            OutlinedTextField(
                mfUser, { mfUser = it }, label = { Text(stringResource(R.string.ui_identifiant)) },
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )
            OutlinedTextField(
                mfPass, { mfPass = it }, label = { Text(stringResource(R.string.ui_mot_de_passe)) },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
                )
            )
            Button(
                {
                    mfMsg = ""
                    if (com.pressia.data.remote.minifluxIsCleartext(mfServer)) mfInsecure = true
                    else mfConnect()
                },
                Modifier.fillMaxWidth(),
                enabled = mfServer.isNotBlank() && mfPass.isNotEmpty() && !mfBusy
            ) { Text(stringResource(if (mfBusy) R.string.login_connecting else R.string.ui_valider_et_connecter)) }
            if (mfMsg.isNotBlank()) {
                Text(mfMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Text(
                stringResource(R.string.login_miniflux_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // ---- NewsBlur ------------------------------------------------------------------------
        OutlinedButton(
            { service = if (service == "newsblur") null else "newsblur"; nbMsg = "" },
            Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.RssFeed, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (service == "newsblur") stringResource(R.string.login_newsblur_cancel)
                else stringResource(R.string.login_newsblur_connect)
            )
        }
        if (service == "newsblur") {
            OutlinedTextField(
                nbUser, { nbUser = it }, label = { Text(stringResource(R.string.ui_identifiant)) },
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )
            OutlinedTextField(
                nbPass, { nbPass = it }, label = { Text(stringResource(R.string.ui_mot_de_passe)) },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Password
                )
            )
            Button(
                { nbMsg = ""; nbConnect() },
                Modifier.fillMaxWidth(),
                enabled = nbUser.isNotBlank() && nbPass.isNotEmpty() && !nbBusy
            ) { Text(stringResource(if (nbBusy) R.string.login_connecting else R.string.ui_valider_et_connecter)) }
            if (nbMsg.isNotBlank()) {
                Text(nbMsg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Text(
                stringResource(R.string.login_newsblur_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // ---- comptes connectés : regroupés avec l'agrégateur ---------------------------------
        if (accounts.isNotEmpty()) {
            HorizontalDivider()
            Text(stringResource(R.string.ui_vos_comptes), style = MaterialTheme.typography.titleMedium)
            accounts.forEach { acc ->
                AccountRow(
                    account = acc,
                    feeds = vm.subs.count { it.provider == acc.id },
                    expired = acc.id in expired,
                    onRemove = { removing = acc }
                )
            }
        }

        // ---- flux RSS saisis à la main ------------------------------------------------------
        HorizontalDivider()
        Text(stringResource(R.string.ui_flux_rss_locaux), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.login_local_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            rssUrl, { rssUrl = it }, label = { Text(stringResource(R.string.ui_url_du_site_ou_du_flux_rss_atom)) },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri,
                autoCorrectEnabled = false
            )
        )
        Button(
            {
                val url = rssUrl.trim()
                scope.launch {
                    // L'URL d'un site est acceptée : ses flux annoncés sont cherchés, et choisis
                    // s'il y en a plusieurs (un agrégateur, lui, résoudrait l'adresse lui-même).
                    rssBusy = true
                    val found = vm.discoverFeeds(url)
                    rssBusy = false
                    when {
                        found.isEmpty() ->
                            toast(ctx, ctx.getString(R.string.ui_aucun_flux_rss_atom_trouve_a_cette_adresse))
                        found.size == 1 -> vm.addFeed(found[0].url) { res ->
                            msg = res.message
                            // Un flux déjà abonné (ou refusé) ne change rien : le toast le dit,
                            // l'URL saisie reste en place pour être corrigée.
                            if (res.added) rssUrl = "" else toast(ctx, res.message)
                        }
                        else -> feedChoices = found
                    }
                }
            },
            Modifier.fillMaxWidth(),
            // Désactivé pendant l'enregistrement + la première synchronisation (voir
            // `PressVM.localFeedAdding`) : le bouton se réactive tout seul à la fin.
            enabled = rssUrl.isNotBlank() && !vm.localFeedAdding && !rssBusy
        ) {
            if (vm.localFeedAdding || rssBusy) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(if (rssBusy) R.string.login_searching_feeds else R.string.login_adding))
            } else {
                RssAddIcon()
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.ui_ajouter_ce_flux))
            }
        }
        feedChoices?.let { feeds ->
            FeedPickDialog(
                feeds = feeds,
                onDismiss = { feedChoices = null },
                onConfirm = { urls ->
                    feedChoices = null
                    vm.addFeeds(urls) { res ->
                        msg = res.message
                        if (res.added) rssUrl = "" else toast(ctx, res.message)
                    }
                }
            )
        }

        if (localFeeds.isNotEmpty()) {
            localFeeds.forEach { f ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FeedAvatar(f, 24)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        prettyFeedTitle(f.title), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton({ removingFeed = f }) {
                        Icon(Icons.Filled.Delete, stringResource(R.string.ui_desabonner), Modifier.size(18.dp))
                    }
                }
            }
        }

        // (comptes connectés : voir « Agrégateur de flux RSS », plus haut)

        // ---- services tiers -------------------------------------------------------------------
        HorizontalDivider()
        Text(stringResource(R.string.ui_services_annexes), style = MaterialTheme.typography.titleMedium)
        // ---- Instapaper --------------------------------------------------------------------
        Text(stringResource(R.string.ui_instapaper), style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(R.string.login_instapaper_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (instaConnected.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Bookmark, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Text(
                    "Instapaper · $instaConnected", modifier = Modifier.weight(1f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                TextButton({ confirmInsta = true }) {
                    Text(stringResource(R.string.ui_deconnecter), color = MaterialTheme.colorScheme.error)
                }
            }
            if ("instapaper" in expired) {
                Text(
                    stringResource(R.string.login_instapaper_refused),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        } else {
            OutlinedTextField(
                instaUser, { instaUser = it }, label = { Text(stringResource(R.string.ui_identifiant_instapaper)) },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Email,
                    autoCorrectEnabled = false
                )
            )
            OutlinedTextField(
                instaPass, { instaPass = it }, label = { Text(stringResource(R.string.ui_mot_de_passe)) },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Password,
                    autoCorrectEnabled = false
                )
            )
            Button(
                {
                    instaBusy = true
                    vm.connectInstapaper(instaUser, instaPass) { message, connected ->
                        msg = message
                        toast(ctx, message)
                        // Le mot de passe est effacé une fois le compte accepté (pas sur le
                        // simple texte du message : c'est le résultat qui décide).
                        if (connected) instaPass = ""
                        instaBusy = false
                    }
                },
                Modifier.fillMaxWidth(),
                enabled = instaUser.isNotBlank() && instaPass.isNotEmpty() && !instaBusy
            ) { Text(stringResource(if (instaBusy) R.string.login_verifying else R.string.login_connect_instapaper)) }
        }
        // Les options d'envoi n'apparaissent qu'une fois le compte connecté : avant, seuls
        // l'identifiant, le mot de passe et le bouton de connexion sont visibles.
        if (instaConnected.isNotBlank()) {
        // ---- Mode d'envoi : direct, ou dossier + tags choisis à chaque fois (session web) ----
        Text(stringResource(R.string.ui_envoi_vers_instapaper), style = MaterialTheme.typography.titleSmall)
        InstaModeRow(instaMode == "direct", stringResource(R.string.login_instapaper_direct),
            stringResource(R.string.login_instapaper_direct_help),
            { vm.setInstapaperMode("direct") })
        InstaModeRow(instaMode == "choose", stringResource(R.string.login_instapaper_choose),
            stringResource(R.string.login_instapaper_choose_help),
            { vm.setInstapaperMode("choose") })
        }

        if (vm.authMsg?.isNotBlank() == true) {
            Text(vm.authMsg!!, color = MaterialTheme.colorScheme.primary)
        }
        if (msg.isNotBlank()) Text(msg, color = MaterialTheme.colorScheme.primary)
        }
        ColumnPositionIndicator(loginScroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = ScrollBarInset))
    }

    if (frInsecure) {
        AlertDialog(
            onDismissRequest = { frInsecure = false },
            title = { Text(stringResource(R.string.ui_connexion_non_chiffree)) },
            text = {
                Text(stringResource(R.string.login_http_warning))
            },
            confirmButton = {
                TextButton({
                    frInsecure = false
                    frConnect()
                }) { Text(stringResource(R.string.ui_se_connecter_quand_meme)) }
            },
            dismissButton = { TextButton({ frInsecure = false }) { Text(stringResource(R.string.ui_annuler)) } }
        )
    }
    if (mfInsecure) {
        AlertDialog(
            onDismissRequest = { mfInsecure = false },
            title = { Text(stringResource(R.string.ui_connexion_non_chiffree)) },
            text = { Text(stringResource(R.string.login_http_warning)) },
            confirmButton = {
                TextButton({
                    mfInsecure = false
                    mfConnect()
                }) { Text(stringResource(R.string.ui_se_connecter_quand_meme)) }
            },
            dismissButton = { TextButton({ mfInsecure = false }) { Text(stringResource(R.string.ui_annuler)) } }
        )
    }
    removingFeed?.let { f ->
        AlertDialog(
            onDismissRequest = { removingFeed = null },
            title = { Text(stringResource(R.string.ui_desabonner_ce_flux_2)) },
            text = {
                Text(stringResource(R.string.login_removed_feed_body, prettyFeedTitle(f.title)))
            },
            confirmButton = {
                TextButton({
                    val id = f.id
                    removingFeed = null
                    vm.deleteFeed(id)
                }) { Text(stringResource(R.string.unsubscribe_action), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ removingFeed = null }) { Text(stringResource(R.string.ui_annuler)) } }
        )
    }
    removing?.let { acc ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(stringResource(R.string.login_remove_account_title, acc.label)) },
            text = {
                Text(stringResource(R.string.login_remove_account_body))
            },
            confirmButton = {
                TextButton({
                    removing = null
                    vm.disconnectAccount(acc) { ok ->
                        toast(ctx, ctx.getString(if (ok) R.string.ui_compte_deconnecte else R.string.account_disconnect_failed))
                    }
                }) { Text(stringResource(R.string.ui_deconnecter), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ removing = null }) { Text(stringResource(R.string.ui_annuler)) } }
        )
    }
    if (confirmInsta) {
        AlertDialog(
            onDismissRequest = { confirmInsta = false },
            title = { Text(stringResource(R.string.ui_deconnecter_instapaper)) },
            text = {
                Text(stringResource(R.string.login_remove_instapaper_body))
            },
            confirmButton = {
                TextButton({
                    confirmInsta = false
                    vm.disconnectInstapaper()
                    instaUser = ""; instaPass = ""
                    toast(ctx, ctx.getString(R.string.ui_instapaper_deconnecte))
                }) { Text(stringResource(R.string.ui_deconnecter), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ confirmInsta = false }) { Text(stringResource(R.string.ui_annuler)) } }
        )
    }
    if (showInoreaderIds) {
        InoreaderIdsDialog(
            appId = inoAppId,
            appKey = inoAppKey,
            accounts = inoAccounts,
            onDismiss = { showInoreaderIds = false },
            onSave = { appId, appKey, auth, accountId ->
                scope.launch {
                    // Un identifiant égal à la valeur par défaut est stocké **vide** : la
                    // valeur par défaut reste ainsi vivante (elle peut être mise à jour) et
                    // l'écran montre toujours la même chose.
                    fun rawId(v: String) = if (v == BuildConfig.INOREADER_APP_ID) "" else v
                    fun rawKey(v: String) = if (v == BuildConfig.INOREADER_APP_KEY) "" else v
                    val before = vm.repo.prefs.data.first()
                    val prevId = before[Prefs.INOREADER_APP_ID].orEmpty()
                    val prevKey = com.pressia.data.TokenVault.reveal(before[Prefs.INOREADER_APP_KEY]).orEmpty()
                    suspend fun writeAppAuth(id: String, key: String) {
                        vm.repo.prefs.set(Prefs.INOREADER_APP_ID, id)
                        vm.repo.prefs.set(Prefs.INOREADER_APP_KEY, com.pressia.data.TokenVault.seal(key))
                        // Publication immédiate : l'API Inoreader exige ces en-têtes sur chaque
                        // appel, y compris la validation qui suit.
                        vm.repo.refreshInoreaderAppAuth()
                    }
                    try {
                        writeAppAuth(rawId(appId), rawKey(appKey))
                    } catch (_: Exception) {
                        toast(ctx, ctx.getString(R.string.connection_failed))
                        return@launch
                    }
                    val acc = inoAccounts.firstOrNull { it.id == accountId }
                    val newToken = auth.trim().takeIf { it.isNotBlank() && acc != null && it != acc.token }
                    // Un identifiant d'application faux est **global** à tous les comptes
                    // Inoreader : on le valide avec un vrai appel avant de le garder. Jeton
                    // nouveau → ce jeton ; sinon le jeton courant si la session n'est pas
                    // déjà marquée expirée (une session morte ne prouve rien sur les clés).
                    val accepted = when {
                        acc == null -> true
                        newToken != null -> runCatching {
                            vm.repo.accountService.replaceToken(acc.id, newToken)
                        }.getOrNull() != null
                        // Session déjà marquée morte : un profil échouerait pour elle, pas pour
                        // les clés. On enregistre sans prétendre les avoir validées.
                        acc.id in vm.expiredAccounts.value -> true
                        else -> vm.repo.accountService.probe(acc.id)
                    }
                    if (!accepted) {
                        // Rien n'est conservé : ni le jeton (s'il était nouveau), ni les
                        // identifiants d'application. Un App ID/Key refusé cassait sinon tous
                        // les comptes Inoreader, avec un message qui accusait le jeton.
                        runCatching { writeAppAuth(prevId, prevKey) }
                        inoAppId = prevId.ifBlank { BuildConfig.INOREADER_APP_ID }
                        inoAppKey = prevKey.ifBlank { BuildConfig.INOREADER_APP_KEY }
                        toast(
                            ctx,
                            if (newToken != null) ctx.getString(R.string.login_token_refused)
                            else ctx.getString(R.string.login_appids_refused)
                        )
                        return@launch
                    }
                    // Le miroir affiche toujours la valeur **effective** : les préférences
                    // stockent "" pour une valeur par défaut, mais rouvrir la boîte doit montrer
                    // l'identifiant réellement utilisé, pas des champs vides.
                    inoAppId = appId.ifBlank { BuildConfig.INOREADER_APP_ID }
                    inoAppKey = appKey.ifBlank { BuildConfig.INOREADER_APP_KEY }
                    if (newToken != null) {
                        vm.loadAccount()
                        toast(ctx, ctx.getString(R.string.ui_jeton_de_session_mis_a_jour))
                    } else {
                        toast(ctx, ctx.getString(R.string.ui_identifiants_inoreader_mis_a_jour))
                    }
                }
            }
        )
    }
}

/** Ligne d'un compte connecté : son nombre de flux et sa suppression. */
@Composable
private fun AccountRow(
    account: CloudAccount,
    feeds: Int,
    expired: Boolean,
    onRemove: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.RssFeed, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (account.name.isNotBlank()) "${account.label} · ${account.name}" else account.label,
                style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                pluralStringResource(R.plurals.login_account_feeds, feeds, feeds),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // Session expirée : l'utilisateur sait pourquoi rien n'arrive et que faire —
            // les boutons de connexion plus haut servent à reconnecter.
            if (expired) {
                Text(
                    stringResource(R.string.session_expired_reconnect),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        IconButton(onRemove) { Icon(Icons.Filled.Delete, stringResource(R.string.ui_deconnecter_2), Modifier.size(18.dp)) }
    }
}

/**
 * Choix du mode d'envoi Instapaper (bouton radio + aide) dans l'écran Comptes.
 */
@Composable
private fun InstaModeRow(selected: Boolean, title: String, help: String, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onSelect).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(help, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Traite un retour OAuth reçu par deep link (`pressia://oauth/feedly?code=…`), c'est-à-dire quand
 * le système relance l'application sur l'URL de redirection.
 *
 * Le compte est enregistré dans le registre multi-comptes — et pas seulement dans les anciennes
 * préférences — sinon il disparaissait au lancement suivant.
 */
suspend fun handleOAuthDeepLink(vm: PressVM, uri: android.net.Uri): String = try {
    handleOAuthDeepLinkInner(vm, uri)
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (_: Exception) {
    vm.repo.appCtx.getString(R.string.oauth_save_failed)
}

private suspend fun handleOAuthDeepLinkInner(vm: PressVM, uri: android.net.Uri): String {
    val service = OAuth.oauthService(uri.pathSegments, uri.getQueryParameter("provider"))
        ?: return vm.repo.appCtx.getString(R.string.login_oauth_unknown)
    val redirect = if (service == "feedly") BuildConfig.FEEDLY_REDIRECT_URI else BuildConfig.INOREADER_REDIRECT_URI
    val res = OAuth.parseRedirect(uri.toString(), "pressia://oauth")
    if (res == null) return vm.repo.appCtx.getString(R.string.login_oauth_unreadable)
    // Le `state` émis au départ doit revenir à l'identique : sans ce contrôle, un lien
    // `pressia://oauth` forgé par une autre application pouvait connecter un compte tiers.
    if (!OAuth.checkStateFor(service, res.state)) return vm.repo.appCtx.getString(R.string.login_oauth_state)
    res.error?.let { return vm.repo.appCtx.getString(R.string.login_oauth_denied, it) }
    val code = res.code?.takeIf { it.isNotBlank() } ?: return vm.repo.appCtx.getString(R.string.login_oauth_no_code)

    val d = vm.repo.prefs.data.first()
    // Inoreader : les deux jetons (accès + renouvellement) sont récupérés — le second
    // accompagne le compte et permet de renouveler le premier sans refaire la connexion.
    var refreshToken = ""
    val token = if (service == "feedly") {
        val id = d[Prefs.FEEDLY_CLIENT_ID]?.takeIf { it.isNotBlank() } ?: BuildConfig.FEEDLY_CLIENT_ID
        val secret = com.pressia.data.TokenVault.reveal(d[Prefs.FEEDLY_CLIENT_SECRET])
            ?.takeIf { it.isNotBlank() } ?: BuildConfig.FEEDLY_CLIENT_SECRET
        OAuth.feedlyToken(code, id, secret, redirect)
    } else {
        val id = vm.pendingInoreaderAppId?.takeIf { it.isNotBlank() }
            ?: d[Prefs.INOREADER_APP_ID]?.takeIf { it.isNotBlank() } ?: BuildConfig.INOREADER_APP_ID
        val key = vm.pendingInoreaderAppKey?.takeIf { it.isNotBlank() }
            ?: com.pressia.data.TokenVault.reveal(d[Prefs.INOREADER_APP_KEY])
                ?.takeIf { it.isNotBlank() } ?: BuildConfig.INOREADER_APP_KEY
        OAuth.inoreaderTokens(code, id, key, redirect)?.also { tokens ->
            refreshToken = tokens.refresh
            vm.repo.prefs.set(Prefs.INOREADER_APP_ID, if (id == BuildConfig.INOREADER_APP_ID) "" else id)
            vm.repo.prefs.set(
                Prefs.INOREADER_APP_KEY,
                com.pressia.data.TokenVault.seal(if (key == BuildConfig.INOREADER_APP_KEY) "" else key)
            )
            vm.repo.refreshInoreaderAppAuth()
            vm.pendingInoreaderAppId = null
            vm.pendingInoreaderAppKey = null
        }?.access
    }
    if (token.isNullOrBlank()) return vm.repo.appCtx.getString(R.string.login_oauth_exchange)
    vm.connectAccount(service, token, "", refreshToken)
    return vm.repo.appCtx.getString(R.string.login_connected, if (service == "feedly") "Feedly" else "Inoreader")
}
