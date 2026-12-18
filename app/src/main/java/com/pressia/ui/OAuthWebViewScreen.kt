// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

import com.pressia.appString
import androidx.compose.ui.res.stringResource

import com.pressia.R

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.pressia.BuildConfig
import com.pressia.data.local.Prefs
import com.pressia.data.remote.OAuth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Authentification 100 % in-app (comme le Press d'origine et son FeedlyOAuthActivity) :
 * WebView intégrée → interception du retour `pressia://oauth/…` → échange code→token → compte enregistré.
 * Aucun navigateur externe nécessaire.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OAuthWebViewScreen(vm: PressVM, provider: String, onBack: () -> Unit, onDone: () -> Unit = onBack) {
    val scope = rememberCoroutineScope()
    var clientId by remember { mutableStateOf("") }
    var clientSecret by remember { mutableStateOf("") }
    var redirect by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }
    var started by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    // `state` anti-CSRF, régénéré après chaque tentative (un état est consommé au retour) :
    // le régénérer à chaque recomposition ferait diverger l'URL chargée de celle vérifiée.
    var oauthState by remember(provider) {
        mutableStateOf(if (provider == "feedly") OAuth.beginState() else OAuth.beginStateInoreader())
    }
    fun resetOAuthState() {
        oauthState = if (provider == "feedly") OAuth.beginState() else OAuth.beginStateInoreader()
    }

    fun authUrl(): String? {
        if (clientId.isBlank() || redirect.isBlank()) return null
        return if (provider == "feedly") OAuth.feedlyAuthUrl(clientId, redirect, oauthState)
        else OAuth.inoreaderAuthUrl(clientId, redirect, oauthState)
    }

    LaunchedEffect(provider) {
        val d = vm.repo.prefs.data.first()
        if (provider == "feedly") {
            clientId = d[Prefs.FEEDLY_CLIENT_ID]?.takeIf { it.isNotBlank() } ?: BuildConfig.FEEDLY_CLIENT_ID
            clientSecret = com.pressia.data.TokenVault.reveal(d[Prefs.FEEDLY_CLIENT_SECRET])
                ?.takeIf { it.isNotBlank() } ?: BuildConfig.FEEDLY_CLIENT_SECRET
            redirect = BuildConfig.FEEDLY_REDIRECT_URI
        } else {
            clientId = vm.pendingInoreaderAppId?.takeIf { it.isNotBlank() }
                ?: d[Prefs.INOREADER_APP_ID]?.takeIf { it.isNotBlank() } ?: BuildConfig.INOREADER_APP_ID
            clientSecret = vm.pendingInoreaderAppKey?.takeIf { it.isNotBlank() }
                ?: com.pressia.data.TokenVault.reveal(d[Prefs.INOREADER_APP_KEY])
                    ?.takeIf { it.isNotBlank() } ?: BuildConfig.INOREADER_APP_KEY
            redirect = BuildConfig.INOREADER_REDIRECT_URI
        }
        loaded = true
        // Page d'authentification chargée automatiquement : rien à saisir au préalable.
        if (authUrl() != null) started = true
        else error = vm.repo.appCtx.getString(R.string.oauth_missing_client)
    }

    fun finishWith(msg: String) {
        vm.authMsg = msg
        onDone()
    }

    fun onCode(code: String) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                // Les deux jetons sont récupérés pour Inoreader : le jeton de renouvellement
                // accompagne le compte, c'est lui qui permet de renouveler un jeton d'accès
                // expiré sans refaire la connexion. Les identifiants d'application ne sont
                // écrits qu'après un échange réussi : un App ID/Key faux ne doit pas casser
                // les comptes Inoreader existants.
                val tokens = if (provider == "feedly") null
                else OAuth.inoreaderTokens(code, clientId, clientSecret, redirect)
                val tok = if (provider == "feedly") OAuth.feedlyToken(code, clientId, clientSecret, redirect)
                else tokens?.access
                if (!tok.isNullOrBlank()) {
                    if (provider == "feedly") {
                        vm.repo.prefs.set(Prefs.FEEDLY_CLIENT_ID, clientId)
                        vm.repo.prefs.set(Prefs.FEEDLY_CLIENT_SECRET, com.pressia.data.TokenVault.seal(clientSecret))
                    } else {
                        // Valeur par défaut stockée vide : elle reste ainsi vivante.
                        vm.repo.prefs.set(
                            Prefs.INOREADER_APP_ID,
                            if (clientId == BuildConfig.INOREADER_APP_ID) "" else clientId
                        )
                        vm.repo.prefs.set(
                            Prefs.INOREADER_APP_KEY,
                            com.pressia.data.TokenVault.seal(
                                if (clientSecret == BuildConfig.INOREADER_APP_KEY) "" else clientSecret
                            )
                        )
                        vm.repo.refreshInoreaderAppAuth()
                        vm.pendingInoreaderAppId = null
                        vm.pendingInoreaderAppKey = null
                    }
                    // Passage par le registre de comptes : écrire seulement TOKEN/PROVIDER
                    // ferait perdre le compte dès que Prefs.ACCOUNTS existe.
                    vm.connectAccount(provider, tok, "", tokens?.refresh.orEmpty())
                    // Retour immédiat à la page des comptes dès le jeton récupéré : la
                    // première synchro part ensuite dans le scope du modèle (qui survit à la
                    // navigation), pas dans celui de cet écran (annulé dès sa sortie, ce qui
                    // avortait la synchro lancée ici avant). La synchro elle-même est lancée
                    // par connectAccount (puis l'historique), pas ici.
                    finishWith(
                        if (provider == "feedly") vm.repo.appCtx.appString(R.string.feedly_connected)
                        else vm.repo.appCtx.appString(R.string.inoreader_connected)
                    )
                } else {
                    error = vm.repo.appCtx.getString(R.string.oauth_exchange_failed, redirect)
                    resetOAuthState()
                    busy = false
                }
            } catch (e: Exception) {
                error = vm.repo.appCtx.getString(R.string.oauth_network_error, e.message ?: e.javaClass.simpleName)
                resetOAuthState()
                busy = false
            }
        }
    }

    fun handleUrl(url: String): Boolean {
        val res = OAuth.parseRedirect(url, redirect.ifBlank { "pressia://oauth" }) ?: return false
        // Retour d'une autre page / d'un autre onglet : on l'ignore sans rien afficher.
        if (!OAuth.checkStateFor(provider, res.state)) {
            resetOAuthState()
            error = vm.repo.appCtx.getString(R.string.oauth_state_refused)
            return true
        }
        if (!res.code.isNullOrBlank()) onCode(res.code)
        else {
            resetOAuthState()
            error = when (res.error) {
                null -> vm.repo.appCtx.getString(R.string.oauth_no_code)
                "access_denied", "access_denied " -> vm.repo.appCtx.getString(R.string.oauth_access_denied)
                else -> vm.repo.appCtx.getString(R.string.oauth_error, res.error)
            }
        }
        return true
    }

    Scaffold(
        topBar = {
                TopAppBar(
                    title = { Text(
                            if (provider == "feedly") stringResource(R.string.oauth_title_feedly)
                            else stringResource(R.string.oauth_title_inoreader),
                            fontSize = 19.sp
                        ) },
                    navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.ui_retour)) } },
                    actions = {
                        IconButton({ webView?.reload() }) { Icon(Icons.Filled.Refresh, stringResource(R.string.ui_recharger)) }
                    },
                    expandedHeight = 54.dp
                )
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            if (!loaded) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                return@Column
            }
            if (error != null) {
                Card(
                    Modifier.fillMaxWidth().padding(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) { Text(error!!, Modifier.padding(12.dp)) }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (started && authUrl() != null) {
                WebLoginView(
                    url = authUrl()!!,
                    redirectBase = redirect,
                    onRedirect = { handleUrl(it) },
                    onView = { webView = it }
                )
            } else if (!started) {
                Text(
                    stringResource(R.string.oauth_load_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebLoginView(url: String, redirectBase: String, onRedirect: (String) -> Boolean, onView: (WebView) -> Unit) {
    var firstLoad by remember(url) { mutableStateOf(true) }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                // Une page distante n'a pas à lire les fichiers de l'appareil.
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val u = request.url.toString()
                        if (onRedirect(u)) return true
                        // Seul le web se charge ici : ni `file://`, ni `intent://`, ni
                        // `javascript:` venus d'une page distante (les retours OAuth, eux, sont
                        // interceptés par `onRedirect` juste au-dessus).
                        return !isWebUrl(u)
                    }
                    @Suppress("DEPRECATION")
                    override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                        if (onRedirect(url)) return true
                        return !isWebUrl(url)
                    }
                }
                onView(this)
            }
        },
        onRelease = { wv ->
            // Une WebView non détruite garde un contexte, un moteur de rendu et des cookies :
            // une par connexion s'accumulait. `about:blank` d'abord, pour couper le chargement
            // en cours avant `destroy()`.
            wv.loadUrl("about:blank")
            wv.destroy()
        },
        update = { wv ->
            if (firstLoad) {
                firstLoad = false
                // Ne recharge pas si la WebView a déjà intercepté le retour OAuth (url custom scheme)
                val current = wv.url
                if (current == null || (!current.startsWith(redirectBase) && current != url)) {
                    wv.loadUrl(url)
                }
            }
        }
    )
}

/**
 * Seul le web se charge dans les WebView de connexion : une page distante qui renvoie un
 * `file://`, un `intent://` ou un `javascript:` n'a rien à y faire. Les retours OAuth
 * (`pressia://oauth`) sont interceptés **avant** cet appel, dans chaque `onRedirect`.
 */
internal fun isWebUrl(url: String): Boolean =
    url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)
