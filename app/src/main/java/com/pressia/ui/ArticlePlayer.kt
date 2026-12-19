// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui
import androidx.compose.ui.res.stringResource

import com.pressia.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.lifecycle.LifecycleEventObserver
import com.pressia.data.readCapped
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * URL de la page **d'intégration** YouTube : celle du mode « interface YouTube ».
 *
 * C'est le document que le site destine à être embarqué — pas d'en-tête, pas de commentaires, un
 * lecteur qui occupe la vue —, et ses contrôles (titre, son, sous-titres, réglages, ⤢, barre
 * d'avancée, temps) sont de **vrais éléments du document**, donc utilisables.
 *
 * La page `m.youtube.com/watch` ne convient pas à ce mode : présentée avec un User-Agent de
 * navigateur, elle se met en pause ~0,5 s après chaque `play()` — le lecteur se croit non visible
 * (`onVideoProgress` → `visibility.Xj()` → `pauseVideo`, pile relevée dans le player), et cela
 * même sans feuille de style de l'application et avec `backgroundable` forcé. La page
 * d'intégration, elle, joue normalement (vérifié en direct).
 */
fun youtubeEmbedUrl(videoId: String): String =
    "https://www.youtube.com/embed/$videoId"

/**
 * En-tête `Referer` du chargement.
 *
 * YouTube refuse l'intégration quand la requête ne porte pas de référent (« Erreur 152 » pour
 * un référent absent, « Erreur 153 » pour un référent invalide). Or un `loadUrl` **sans en-tête**
 * n'envoie aucun Referer (requête de premier niveau, sans page référente), et
 * `loadDataWithBaseURL` donne une **origine** mais pas de référent — la balise
 * `<meta name="referrer">` ne peut pas en inventer un. D'où `loadUrl(url, headers)` avec un
 * Referer explicite.
 */
fun youtubeReferer(): String =
    // YouTube refuse `www.youtube.com` comme référent d'une intégration (« Erreur 152 » : une page
    // YouTube ne peut pas intégrer une page YouTube), alors qu'il l'accepte depuis `m.youtube.com`
    // — vérifié en direct dans la WebView.
    "https://m.youtube.com/"

/**
 * User-Agent présenté à YouTube quand on veut **son** interface.
 *
 * Avec l'User-Agent de la WebView — que Chromium marque `wv`, comme tous les navigateurs
 * embarqués — YouTube livre une page réduite (202 nœuds, aucun `ytp-chrome-bottom`, aucun
 * bouton) : le lecteur, sans commandes, à charge pour l'application hôte de les poser. Avec un
 * User-Agent de navigateur, c'est la vraie page mobile (1493 nœuds, 28 boutons, roue, barre) —
 * mesuré sur le même appareil, la même URL. C'est ce que choisit le réglage « Interface
 * YouTube ».
 */
fun youtubeBrowserUserAgent(): String =
    "Mozilla/5.0 (Linux; Android 14; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) " +
        "Chrome/128.0.0.0 Mobile Safari/537.36"

/**
 * Script du mode « interface YouTube » : démarre la lecture demandée par l'appui sur l'affiche.
 *
 * La page d'intégration n'a pas d'autoplay : elle attend un geste dans la page. Ici, la lecture est
 * décidée par l'appui sur l'affiche — un geste de l'utilisateur —, et
 * `mediaPlaybackRequiresUserGesture = false` autorise la page à démarrer sans attendre un second
 * appui. On rétablit aussi le son, que YouTube coupe par défaut quand il n'a pas vu de geste. Le
 * lecteur n'existe qu'après le rendu progressif de la page : on réessaie tant qu'il ne joue pas.
 */
internal fun youtubeSiteScript(): String = """
(function () {
  var tries = 0;
  function reportPlaying(v) {
    if (window.PressIAHost && window.PressIAHost.playing) {
      try { window.PressIAHost.playing(!!(v && !v.paused && !v.ended)); } catch (e) {}
    }
  }
  if (!window.pressiaPlayingHooked) {
    window.pressiaPlayingHooked = true;
    ['play', 'playing', 'pause', 'ended'].forEach(function (name) {
      document.addEventListener(name, function (e) {
        if (e.target && e.target.tagName === 'VIDEO') reportPlaying(e.target);
      }, true);
    });
  }
  function start() {
    var pl = document.getElementById('movie_player');
    var v = document.querySelector('video');
    reportPlaying(v);
    if (!v && !pl) { if (tries++ < 60) setTimeout(start, 500); return; }
    try { if (pl && pl.unMute) pl.unMute(); } catch (e) {}
    try { if (pl && pl.playVideo) pl.playVideo(); } catch (e) {}
    if (v) {
      v.muted = false;
      try { v.volume = 1; } catch (e) {}
      if (v.paused) {
        try { var p = v.play(); if (p && p.catch) p.catch(function () {}); } catch (e) {}
      }
    }
    if ((!v || v.paused) && tries++ < 60) setTimeout(start, 500);
  }
  window.pressiaSite = start;
  // Plein écran : la WebView est déplacée par l'application (voir `PlayerFullscreen`), ce qui met
  // la page en pause. On retient l'état de lecture avant le déplacement, et `pressiaResume` la
  // relance une fois la vue en place.
  window.pressiaWant = false;
  window.pressiaToggleFull = function () {
    var v = document.querySelector('video');
    window.pressiaWant = !!(v && !v.paused && !v.ended);
    if (window.PressIAHost && window.PressIAHost.fullscreen) window.PressIAHost.fullscreen();
  };
  window.pressiaResume = function () {
    var v = document.querySelector('video');
    if (!v || !window.pressiaWant || v.ended) return;
    if (v.paused) start();
  };
  // YouTube a mesuré la page avant notre feuille de style : il se croit minuscule et reste en
  // « tiny mode » (aucun contrôle rendu). Un `resize` lui fait reprendre sa mise en page — un
  // seul ne suffit pas toujours, le lecteur étant monté progressivement.
  [0, 300, 1000, 2500, 5000].forEach(function (ms) {
    setTimeout(function () { window.dispatchEvent(new Event('resize')); }, ms);
  });
  // Le bouton ⤢ du site demande le plein écran au navigateur, refusé dans une WebView
  // (« Permissions check failed », constaté : il ne se passait rien). On le détourne vers
  // l'application, qui pose la vue en plein écran — le même chemin que le bouton de la barre.
  if (!window.pressiaSiteHooked) {
    window.pressiaSiteHooked = true;
    document.addEventListener('click', function (e) {
      var btn = e.target && e.target.closest ? e.target.closest('.fullscreen-icon') : null;
      if (!btn) return;
      e.preventDefault();
      e.stopPropagation();
      try {
        if (window.pressiaToggleFull) window.pressiaToggleFull();
        else if (window.PressIAHost && window.PressIAHost.fullscreen) {
          window.PressIAHost.fullscreen();
        }
      } catch (err) {}
    }, true);
  }
  start();
})()
""".trimIndent()

/**
 * Habillage du mode « interface YouTube » : le lecteur prend la place du bloc 16/9.
 *
 * La page chargée est la page d'intégration ([youtubeEmbedUrl]) : elle ne contient que le lecteur,
 * ses contrôles sont les siens, et rien n'est à masquer. On lui impose seulement la géométrie du
 * bloc, le fond noir et l'absence de gestes de défilement (un glissement horizontal est un appui
 * sur la barre d'avancée, pas un défilement).
 *
 * La géométrie n'est pas facultative : laissé à la hauteur de son conteneur, le lecteur peut se
 * croire minuscule et passer en « tiny mode » — il **ne rend alors aucun contrôle** (`ytp-tiny-mode`
 * dans le DOM, ni `.ytp-chrome-bottom` ni `#player-control-overlay` rempli : constaté sur la page
 * `watch`, une vidéo muette qu'on ne peut ni mettre en pause ni avancer). À la taille du bloc, ses
 * contrôles mobiles s'affichent et se placent d'eux-mêmes en bas de l'image. Changer la taille par
 * CSS ne suffit pas à le faire sortir du « tiny mode » : un `resize` est dispatché ensuite (voir
 * [youtubeSiteScript]).
 */
internal fun youtubeSiteCss(): String = listOf(
    "html,body{margin:0!important;padding:0!important;overflow:hidden!important;" +
        "background:#000!important;touch-action:none!important}",
    "#player-container-id,#player,#movie_player,.html5-video-player{" +
        "position:fixed!important;top:0!important;left:0!important;" +
        "width:100vw!important;height:56.25vw!important;margin:0!important;padding:0!important}",
    "video.video-stream{position:absolute!important;top:0!important;left:0!important;" +
        "width:100vw!important;height:56.25vw!important;object-fit:contain!important}",
    // Plein écran : la WebView est déplacée dans une vue plein écran (voir `PlayerFullscreen`) et
    // la page reçoit la classe `pressia-full`. Le lecteur couvre alors tout l'écran ; ses
    // contrôles, posés sur la fenêtre, suivent d'eux-mêmes.
    "html.pressia-full #player-container-id,html.pressia-full #player," +
        "html.pressia-full #movie_player,html.pressia-full .html5-video-player{" +
        "width:100vw!important;height:100vh!important}",
    "html.pressia-full video.video-stream{" +
        "width:100vw!important;height:100vh!important;object-fit:contain!important}",
).joinToString("")

/**
 * Script qui pose la feuille de style du lecteur ([youtubeSiteCss]) dans la page chargée.
 *
 * Rejoué plusieurs fois : YouTube remplace une partie du document après coup (rendu progressif
 * des composants), et une feuille de style posée trop tôt se retrouve détachée.
 */
internal fun youtubePlayerScript(css: String): String =
    "(function(){" +
        "var css=" + jsSingleQuoted(css) + ";" +
        "var apply=function(){" +
        "var s=document.getElementById('pressia-yt');" +
        "if(!s){s=document.createElement('style');s.id='pressia-yt';" +
        "(document.head||document.documentElement).appendChild(s);}" +
        "s.textContent=css;};" +
        "apply();setTimeout(apply,700);setTimeout(apply,2200);setTimeout(apply,5000);" +
        "})()"

/** Chaîne Kotlin -> littéral JavaScript entre apostrophes. */
internal fun jsSingleQuoted(value: String): String =
    "'" + value.replace("\\", "\\\\").replace("'", "\\'") + "'"

/**
 * Lecteur vidéo embarqué dans un article (balise <video> ou <iframe> YouTube/Vimeo…).
 *
 * Deux cas :
 *  - **fichier média** (balise <video>) : miniature (poster) cliquable, puis un
 *    [android.widget.VideoView] piloté par le cycle de vie Compose — pause sur ON_STOP/ON_DESTROY,
 *    arrêt complet à la sortie de la composition. La vidéo ne démarre jamais en autoplay
 *    (économie de données, respect du lecteur) ;
 *  - **page d'intégration** (balise <iframe>) : ce n'est pas un média, le lecteur intégré ne
 *    pourrait pas la lire. Pour **YouTube**, la vidéo est rejouée **dans l'application**, via une
 *    petite WebView qui charge la page d'intégration ([youtubeEmbedUrl]) ; pour les autres
 *    services (Vimeo, Dailymotion…), la miniature s'affiche et le tap ouvre la vidéo dans le
 *    navigateur externe.
 *
 * **Un seul pattern pour les deux** : l'affiche occupe le bloc, et c'est son tap qui crée le
 * lecteur ([android.widget.VideoView], ou [YoutubePlayer] — donc la WebView). Une vidéo jamais
 * lancée ne compose rien et ne charge rien ; l'état « en lecture » est tenu par l'écran article
 * ([playing] / [onPlay]) — il n'y en a qu'un pour tous les lecteurs de l'article.
 */
@Composable
fun VideoPlayer(
    url: String,
    poster: String?,
    embed: Boolean = false,
    playing: Boolean,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    articleTitle: String? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var videoView by remember { mutableStateOf<android.widget.VideoView?>(null) }
    // **Rien ne se lit ni ne se charge avant un appui** : l'affiche occupe le bloc, et c'est elle
    // qui crée le lecteur — `VideoView` pour un fichier média, `YoutubePlayer` (donc la WebView et
    // la page d'intégration) pour une vidéo YouTube. L'état est passé par l'appelant.

    // Intégration YouTube : lue dans l'application, via la WebView d'intégration.
    val youtubeId = remember(url) { if (embed) youtubeVideoId(url) else null }
    val watchUrl = remember(youtubeId) { youtubeId?.let { "https://www.youtube.com/watch?v=$it" } }

    // Titre (et chaîne) de la vidéo, sous le bloc : demandés à l'ouverture de l'article (oEmbed,
    // mis en cache), pas à la lecture - le titre sert d'indication avant tout appui et l'ouvre
    // dans YouTube, les deux habillent la notification pendant la lecture.
    var meta by remember(youtubeId) { mutableStateOf(youtubeId?.let { youtubeMetas[it] }) }
    LaunchedEffect(youtubeId) {
        if (youtubeId != null && meta == null) meta = youtubeMeta(youtubeId)
    }
    val title = meta?.title
    val author = meta?.author

    // Affiche : le tap lance la lecture dans l'application (YouTube, fichier média) ou ouvre la
    // vidéo dans le navigateur (autre service d'intégration, qui n'a pas de lecteur ici).
    val onTap: () -> Unit = if (youtubeId == null && embed) {
        { openUrl(context, url) }
    } else {
        { onPlay() }
    }

    Column(modifier = modifier) {
        if (youtubeId != null && playing) {
            // Lecteur YouTube : composé **seulement** à l'appui — une intégration que personne ne
            // regarde n'est ni composée ni chargée.
            YoutubePlayer(videoId = youtubeId, title = title, author = author, poster = poster)
        } else if (!playing) {
            // Affiche (poster) : tap pour lancer la lecture ou ouvrir la vidéo.
            VideoPoster(
                poster = poster,
                label = if (youtubeId != null) stringResource(R.string.video_read)
                else if (embed) stringResource(R.string.video_open) else stringResource(R.string.video_start),
                onTap = onTap,
                modifier = Modifier
                    .fillMaxSize()
                    .aspectRatio(16f / 9f)
            )
        } else {
            AndroidView(
                factory = { ctx ->
                    // La lecture démarre dans `onPrepared`, jamais juste après `setVideoURI` :
                    // avant la préparation, `start()` ne fait rien (ni son ni image) et la
                    // lecture ne revient jamais.
                    android.widget.VideoView(ctx).apply {
                        setOnPreparedListener { mp ->
                            mp.isLooping = false
                            // Écran éteint : le verrou partiel garde le son qui continue.
                            mp.setWakeMode(
                                ctx.applicationContext,
                                android.os.PowerManager.PARTIAL_WAKE_LOCK
                            )
                            start()
                            VideoPlaybackService.start(
                                ctx, title = articleTitle, art = poster
                            )
                        }
                        setOnCompletionListener { VideoPlaybackService.stop(ctx) }
                        setOnErrorListener { _, _, _ ->
                            VideoPlaybackService.stop(ctx)
                            false
                        }
                        setVideoURI(android.net.Uri.parse(url))
                        videoView = this
                        VideoPlaybackService.pauseAction = { pause() }
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .aspectRatio(16f / 9f)
                    .background(androidx.compose.ui.graphics.Color.Black)
            )
            // Cycle de vie : pause quand l'écran est quitté, arrêt complet à la destruction.
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                            val pm = context.getSystemService(android.os.PowerManager::class.java)
                            // Écran éteint : on laisse jouer le son au lieu de mettre en pause.
                            if (pm?.isInteractive != false) {
                                videoView?.pause()
                                VideoPlaybackService.stop(context)
                            }
                        }
                        androidx.lifecycle.Lifecycle.Event.ON_DESTROY -> {
                            videoView?.pause()
                            VideoPlaybackService.stop(context)
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    VideoPlaybackService.pauseAction = null
                    VideoPlaybackService.stop(context)
                    videoView?.stopPlayback()
                    videoView = null
                }
            }
        }
        // Le titre ouvre la vidéo dans YouTube ; sous le lecteur une fois lancé (il y partage la
        // ligne avec le bouton plein écran, voir [YoutubePlayer]).
        if (watchUrl != null && !playing) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                YoutubeTitleRow(title, watchUrl, modifier = Modifier.weight(1f))
            }
        }
    }
}

/**
 * Balayage horizontal de l'écran article, avec une exception : le geste qui commence sur un
 * lecteur appartient au lecteur.
 *
 * `detectHorizontalDragGestures` consomme le geste dès que la course horizontale dépasse le
 * seuil : tirer la barre d'avancée d'une vidéo faisait alors passer à l'article suivant, et le
 * lecteur ne voyait jamais la fin de son geste. Ici, un geste né sur un lecteur est suivi
 * jusqu'au relâchement sans rien consommer ; les autres sont traités comme avant (seuil
 * horizontal, la course verticale reste au défilement).
 */
internal suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectArticleSwipe(
    onPlayer: () -> Boolean,
    /** Vrai si le balayage vertical a déjà pris le geste (un geste = un seul axe). */
    blocked: () -> Boolean,
    onStart: () -> Unit,
    onDrag: (androidx.compose.ui.input.pointer.PointerInputChange, Float) -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (onPlayer()) {
            // Doigt sur un lecteur : on laisse filer le flux tel quel.
            do {
                val event = awaitPointerEvent()
            } while (event.changes.any { it.pressed })
            return@awaitEachGesture
        }
        val slop = viewConfiguration.touchSlop
        var totalX = 0f
        var totalY = 0f
        var started = false
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            val dx = change.positionChange().x
            if (!started) {
                totalX += dx
                totalY += change.positionChange().y
                when {
                    // Course verticale : c'est le défilement de l'article, on rend la main.
                    kotlin.math.abs(totalY) > slop && kotlin.math.abs(totalY) > kotlin.math.abs(totalX) -> break
                    kotlin.math.abs(totalX) > slop -> {
                        // Le balayage vertical a déjà pris le geste : on ne fait pas les deux.
                        if (blocked()) break
                        started = true
                        change.consume()
                        onStart()
                        onDrag(change, totalX)
                        // La course d'amorçage est déjà comptée : ne pas la rejouer image par image.
                        totalX = 0f
                    }
                }
            } else {
                change.consume()
                onDrag(change, dx)
            }
        }
        if (started) onEnd() else onCancel()
    }
}

/**
 * Balayage vertical de l'écran article : il ne prend le geste que là où l'article ne peut pas
 * défiler — vers le haut quand le bas est atteint, vers le bas quand le haut l'est. Ailleurs le
 * geste reste au défilement, et un doigt posé sur un lecteur appartient au lecteur (même exception
 * que le balayage horizontal).
 *
 * Posé **après** `verticalScroll` dans la chaîne de modificateurs : dans le passage montant, il
 * voit l'évènement avant le défilement et peut donc lui prendre la course au bord de l'article.
 */
internal suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectArticleVerticalSwipe(
    onPlayer: () -> Boolean,
    atTop: () -> Boolean,
    atBottom: () -> Boolean,
    /** Vrai si le balayage horizontal a déjà pris le geste (un geste = un seul axe). */
    blocked: () -> Boolean,
    onStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        if (onPlayer()) {
            do {
                val event = awaitPointerEvent()
            } while (event.changes.any { it.pressed })
            return@awaitEachGesture
        }
        val slop = viewConfiguration.touchSlop
        var total = 0f
        var totalX = 0f
        var started = false
        while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            val dy = change.positionChange().y
            if (!started) {
                total += dy
                totalX += change.positionChange().x
                if (kotlin.math.abs(total) > slop) {
                    // Un geste = un axe : le balayage horizontal a déjà commencé, ou sa course
                    // domine → le geste vertical ne prend pas la main.
                    if (blocked() || kotlin.math.abs(totalX) > kotlin.math.abs(total)) break
                    // Vers le haut : seulement au bas de l'article ; vers le bas : seulement en
                    // haut. Sinon le défilement garde le geste (rien n'est consommé).
                    if (!(if (total < 0) atBottom() else atTop())) break
                    started = true
                    change.consume()
                    onStart()
                    onDrag(total)
                    total = 0f
                    totalX = 0f
                }
            } else {
                change.consume()
                onDrag(dy)
            }
        }
        if (started) onEnd() else onCancel()
    }
}

/**
 * Signale « un doigt est posé sur le lecteur » pendant toute la durée du geste.
 *
 * Le balayage horizontal de l'écran article enveloppe la colonne entière : sans ce repère,
 * tirer la barre d'avancée de la vidéo faisait passer à l'article suivant (constaté sur
 * l'émulateur) et le lecteur ne voyait jamais la fin de son geste. On observe la passe
 * [PointerEventPass.Initial] : l'événement arrive avant que la WebView ou le `MediaController`
 * ne le consomme, et rien n'est intercepté — le lecteur reste maître du geste.
 */
internal fun Modifier.playerGesture(active: MutableState<Boolean>) =
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val pressed = event.changes.any { it.pressed }
                if (pressed != active.value) active.value = pressed
            }
        }
    }

/**
 * Affiche d'une vidéo, en attendant un appui.
 *
 * Rien ne doit se lire sans geste : ce bloc montre l'image et le bouton de lecture, et c'est
 * l'appui qui décide de la suite (charger le lecteur, ou ouvrir la vidéo ailleurs).
 */
@Composable
internal fun VideoPoster(
    poster: String?,
    label: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .background(androidx.compose.ui.graphics.Color.Black)
            .clickable { onTap() },
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        if (poster != null) {
            coil.compose.AsyncImage(
                thumbModel(context, poster),
                null,
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop
            )
        }
        Icon(
            imageVector = Icons.Filled.PlayCircleFilled,
            contentDescription = label,
            tint = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(56.dp)
        )
    }
}

/** Activité qui héberge un contexte Compose (pour l'orientation et les barres système). */
internal fun android.content.Context.activityOrNull(): android.app.Activity? {
    var c: android.content.Context? = this
    while (c is android.content.ContextWrapper) {
        if (c is android.app.Activity) return c
        c = c.baseContext
    }
    return null
}

/**
 * Pont entre la page du lecteur et l'application : c'est par lui que le bouton plein écran de
 * nos contrôles demande le basculement.
 *
 * L'appeler depuis JavaScript est indispensable : l'API Fullscreen du navigateur est **refusée**
 * dans une WebView (« Permissions check failed », même sur un vrai geste et avec
 * `onShowCustomView` en place). Le plein écran est donc l'affaire de l'application — voir
 * [PlayerFullscreen].
 */
class PlayerJsBridge(
    private val onFullscreen: () -> Unit,
    private val onPlaying: (Boolean) -> Unit = {}
) {
    @android.webkit.JavascriptInterface
    fun fullscreen() = onFullscreen()

    @android.webkit.JavascriptInterface
    fun playing(playing: Boolean) = onPlaying(playing)
}

/**
 * Touche Retour pendant que le lecteur YouTube est affiché.
 *
 * Quand la vidéo joue, l'appui n'atteint **aucun** de nos gestionnaires de retour : ni la WebView,
 * ni la vue plein écran, ni le `BackHandler` de l'écran, ni le gestionnaire de l'activité
 * (`onBackPressed` n'est jamais appelé). Mesuré sur l'émulateur : `Activity.dispatchKeyEvent` voit
 * bien la touche, mais quelque chose dans la hiérarchie la consomme avant eux — en plein écran,
 * et aussi après un aller-retour en plein écran ; le même appui, vidéo en pause, passait
 * normalement. L'activité est le seul endroit qui la voie à coup sûr : tant que le lecteur est à
 * l'écran, elle la lui confie ([handler]), et celui-ci rend le comportement habituel — plein écran
 * d'abord, puis le retour normal. Hors du lecteur, `handler` vaut `null` et rien n'est intercepté.
 */
object PlayerBack {
    @Volatile
    var handler: (() -> Unit)? = null
}

/**
 * WebView du lecteur, qui **restitue la touche Retour à l'application**.
 *
 * Chromium consomme l'appui sur « retour » dès qu'un média joue : la touche n'atteint alors plus
 * l'activité, et le gestionnaire de retour de l'écran article ne se déclenche plus. Constaté :
 * vidéo lancée (ou seulement mise en pause — le lecteur reste actif), le retour ne quittait plus
 * l'article, et le décodeur était libéré au passage (`crMediaCodecBridge: Codec released`) au
 * lieu de sortir de l'écran. La touche est donc interceptée **ici**, avant Chromium, et confiée
 * au gestionnaire de retour de l'application : le plein écran se referme d'abord, l'article se
 * quitte ensuite — exactement comme sur les autres écrans.
 *
 * Le clavier logiciel, lui, garde la touche quand il est ouvert (elle le referme sans quitter
 * l'écran), et rien n'est intercepté si la WebView n'a pas de destinataire.
 */
internal class PlayerWebView(context: android.content.Context) : android.webkit.WebView(context) {
    /** Gestionnaire de retour de l'application (`OnBackPressedDispatcher`), appelé sur ACTION_UP. */
    var onBack: (() -> Unit)? = null

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        val back = onBack
        if (back != null && event.keyCode == android.view.KeyEvent.KEYCODE_BACK) {
            if (event.action == android.view.KeyEvent.ACTION_UP) back()
            // Les deux appuis sont consommés : sans cela Chromium reçoit la touche qu'il
            // attendait et arrête la lecture au lieu de quitter l'article. Sans destinataire,
            // en revanche, on ne touche à rien (le comportement d'origine reste possible).
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    // Écran éteint : la fenêtre passe invisible et Chromium annonce `visibilityState = hidden`
    // à la page, ce qui fait mettre YouTube en pause. Le lecteur doit continuer à jouer (et
    // rester visible au réveil, verrouillage compris) : c'est l'application qui le met en pause
    // quand on la quitte écran allumé, par `wv.onPause()` (voir [YoutubePlayer]).
    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(android.view.View.VISIBLE)
    }
}

/**
 * Une navigation du lecteur intégré qui doit sortir de l'application : le bouton YouTube du
 * lecteur (logo en bas à droite) et le titre mènent à la page de lecture. Elle s'ouvre avec
 * `ACTION_VIEW` — donc dans l'application YouTube quand elle est installée.
 */
internal fun youtubeWatchNavigation(url: String): Boolean {
    val u = runCatching { java.net.URI(url.trim()) }.getOrNull() ?: return false
    val host = (u.host ?: "").lowercase().removePrefix("www.").removePrefix("m.")
    if (host != "youtube.com" && host != "youtu.be" && host != "youtube-nocookie.com") return false
    val path = u.path.orEmpty()
    return !path.startsWith("/embed/") && !path.startsWith("/v/")
}

/**
 * Plein écran du lecteur : la **WebView elle-même** est déplacée dans une vue posée sur la
 * fenêtre, puis remise à sa place.
 *
 * Pourquoi déplacer la vue et non en créer une autre : recharger la page relancerait la vidéo au
 * début, avec un nouveau tampon. Ici, c'est la même page, au même instant de lecture ; la vue
 * change seulement de parent. Compose ne s'en aperçoit pas — le bloc garde sa place, vide, et
 * reprend la vue en sortant.
 */
internal class PlayerFullscreen {
    private var frame: android.widget.FrameLayout? = null
    private var target: android.view.View? = null
    private var holder: android.view.ViewGroup? = null
    private var holderParams: android.view.ViewGroup.LayoutParams? = null
    private var onExit: () -> Unit = {}

    val active: Boolean get() = frame != null

    /** @return vrai si la vue est bien passée en plein écran (voir l'appelant, qui remet sinon
     *  l'état à « réduit » — un état plein écran sans vue plein écran laissait le bouton bloqué). */
    fun enter(
        ctx: android.content.Context,
        root: android.view.ViewGroup?,
        view: android.view.View,
        exit: () -> Unit
    ): Boolean {
        if (active || root == null) return false
        val parent = view.parent as? android.view.ViewGroup ?: return false
        holder = parent
        holderParams = view.layoutParams
        target = view
        onExit = exit
        parent.removeView(view)
        val d = ctx.resources.displayMetrics.density
        val screen = android.widget.FrameLayout(ctx).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            addView(
                view,
                android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
            // Sortie visible : les barres système sont masquées, et la barre du lecteur n'est pas
            // toujours là (mode « interface YouTube », page en chargement). En haut **à gauche** :
            // les contrôles du site occupent le coin droit (son, sous-titres, réglages), et la
            // croix y recouvrait la roue des réglages.
            addView(
                android.widget.TextView(ctx).apply {
                    text = "✕"
                    contentDescription = ctx.getString(R.string.ui_quitter_le_plein_ecran)
                    setTextColor(android.graphics.Color.WHITE)
                    textSize = 20f
                    gravity = android.view.Gravity.CENTER
                    setBackgroundColor(0x99000000.toInt())
                    setOnClickListener { onExit() }
                },
                android.widget.FrameLayout.LayoutParams(
                    (44 * d).toInt(), (44 * d).toInt(),
                    android.view.Gravity.TOP or android.view.Gravity.START
                ).apply {
                    topMargin = (10 * d).toInt()
                    leftMargin = (10 * d).toInt()
                }
            )
        }
        root.addView(
            screen,
            android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        frame = screen
        return true
    }

    /** Revient au bloc de l'article (la vue retrouve son parent Compose). */
    fun exit() {
        if (!active) return
        val screen = frame ?: return
        val view = target
        val parent = holder
        val params = holderParams
        frame = null
        target = null
        holder = null
        holderParams = null
        onExit = {}
        if (view != null) screen.removeView(view)
        (screen.parent as? android.view.ViewGroup)?.removeView(screen)
        if (view != null && parent != null) {
            parent.addView(
                view, params ?: android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }
    }

    /**
     * Sortie sans remise en place : l'écran article se ferme, la WebView va être détruite et ne
     * doit pas rester posée sur la fenêtre.
     */
    fun release() {
        val screen = frame
        frame = null
        holder = null
        holderParams = null
        onExit = {}
        val view = target
        target = null
        if (view != null) screen?.removeView(view)
        (screen?.parent as? android.view.ViewGroup)?.removeView(screen)
    }
}

/**
 * Informations d'une vidéo YouTube obtenues par oEmbed : titre et chaîne.
 *
 * **Borné** comme les autres caches de session : un parcours d'articles vidéo en accumulait un
 * par vidéo rencontrée, pour la vie du processus. Au-delà de [YOUTUBE_TITLES_MAX], les entrées
 * les moins récemment demandées partent (LRU par accès) ; une entrée oubliée se redemande, elle
 * n'est pas perdue.
 */
internal data class YoutubeMeta(val title: String, val author: String?)

internal const val YOUTUBE_TITLES_MAX = 200
internal val youtubeMetas: MutableMap<String, YoutubeMeta> =
    java.util.Collections.synchronizedMap(
        object : LinkedHashMap<String, YoutubeMeta>(16, 0.75f, true) {
            override fun removeEldestEntry(
                eldest: MutableMap.MutableEntry<String, YoutubeMeta>?
            ): Boolean = size > YOUTUBE_TITLES_MAX
        }
    )

/**
 * Informations d'une vidéo YouTube, par oEmbed - la seule source publique qui ne réclame pas de
 * clé d'API. Silencieux en cas d'échec (hors-ligne, vidéo retirée) : le bloc garde alors un lien
 * générique, et la lecture se comporte comme avant.
 */
private suspend fun youtubeMeta(videoId: String): YoutubeMeta? {
    youtubeMetas[videoId]?.let { return it }
    val fetched = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            val embed = java.net.URLEncoder.encode(
                "https://www.youtube.com/watch?v=$videoId", "UTF-8"
            )
            val req = okhttp3.Request.Builder()
                .url("https://www.youtube.com/oembed?url=$embed&format=json")
                .header("User-Agent", youtubeBrowserUserAgent())
                .build()
            // Client partagé (celui de Readability) : délais globaux, annulation réelle - un
            // HttpURLConnection n'en avait aucun et retenait un fil jusqu'au bout.
            com.pressia.data.readability.Readability.http.newCall(req).execute().use { r ->
                if (!r.isSuccessful) return@use null
                val body = r.body?.byteStream()?.let { com.pressia.data.readCapped(it, 64 * 1024) }
                    ?.toString(Charsets.UTF_8).orEmpty()
                val json = org.json.JSONObject(body)
                val title = json.optString("title").trim().takeIf { it.isNotEmpty() }
                    ?: return@use null
                val author = json.optString("author_name").trim().takeIf { it.isNotEmpty() }
                YoutubeMeta(title, author)
            }
        }.getOrNull()
    }
    if (fetched != null) youtubeMetas[videoId] = fetched
    return fetched
}

/**
 * Titre de la vidéo, sous le lecteur : un appui l'ouvre dans YouTube.
 *
 * Le titre vient d'oEmbed ; tant qu'il n'est pas là (ou s'il est introuvable), la ligne porte un
 * libellé générique — elle reste le chemin vers YouTube, et le bloc ne saute pas de hauteur
 * quand le titre arrive.
 */
@Composable
internal fun YoutubeTitleRow(title: String?, watchUrl: String, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val color = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { openUrl(ctx, watchUrl) }
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.AutoMirrored.Filled.OpenInNew,
            stringResource(R.string.open_in_youtube),
            tint = color,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            title ?: stringResource(R.string.article_open_youtube),
            style = MaterialTheme.typography.bodySmall,
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Bouton plein écran, à côté du titre (masqué pendant le plein écran, où la page en affiche un). */
@Composable
internal fun FullscreenToggle(on: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(30.dp).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            if (on) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
            if (on) stringResource(R.string.ui_quitter_le_plein_ecran) else stringResource(R.string.fullscreen),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Lecteur YouTube **dans l'application** : une WebView charge la page d'**intégration**
 * ([youtubeEmbedUrl]), où joue le lecteur officiel, avec **ses** contrôles (titre, son,
 * sous-titres, réglages, ⤢, barre d'avancée, temps).
 *
 * C'est la seule présentation : la page de lecture `m.youtube.com/watch`, servie à un User-Agent de
 * navigateur, se met en pause ~0,5 s après chaque `play()` (le lecteur se croit non visible,
 * `onVideoProgress` → `visibility.Xj()` → `pauseVideo`) et n'a d'ailleurs, en WebView `wv`, ni image
 * ni commandes utilisables ; en WebView `wv` elle se met en pause aussi toute seule en cours de
 * lecture. L'intégration, elle, joue normalement et ses commandes sont de **vrais éléments du
 * document** — il n'y a donc rien à poser à la place.
 *
 * Points d'attention :
 *  - **le lecteur n'existe qu'à l'appui** : [VideoPlayer] montre l'affiche et ne compose ce
 *    composable (donc la WebView et la page) qu'une fois le bloc touché ; [youtubeSiteScript]
 *    démarre alors la lecture (la page, elle, n'a pas d'autoplay) ;
 *  - JavaScript et le stockage local sont nécessaires au lecteur YouTube ;
 *  - `mediaPlaybackRequiresUserGesture = false` : sans cela, Chromium refuse de démarrer la
 *    lecture d'une vidéo déclenchée par la page ;
 *  - la page est chargée par `loadUrl(url, headers)` avec un **Referer** explicite (voir
 *    [youtubeReferer]) : un chargement sans en-tête n'en envoie aucun ;
 *  - la page est **habillée** par [youtubePlayerScript] avec [youtubeSiteCss] : géométrie du bloc
 *    16/9, fond noir, pas de défilement ;
 *  - la WebView est **détruite** à la sortie (`onRelease`) : une WebView non détruite garde un
 *    contexte, un moteur de rendu et des cookies — une par article s'accumulerait ;
 *  - le zoom et le scroll horizontal sont désactivés : la WebView est dans une colonne
 *    défilable et les gestes de l'écran article (balayage vers l'article précédent/suivant)
 *    doivent rester disponibles ;
 *  - la WebView est une [PlayerWebView], qui **rend la touche Retour à l'application** : Chromium
 *    la consomme dès qu'un média joue, et l'écran ne se quittait alors plus.
 *
 * Le titre ([title], venu de [VideoPlayer] : même ligne qu'avant la lecture) est affiché sous le
 * lecteur et l'ouvre dans YouTube, et le plein écran place réellement le lecteur sur tout l'écran
 * ([PlayerFullscreen]) — l'API Fullscreen de la page, elle, est refusée par la WebView.
 */
@Composable
fun YoutubePlayer(
    videoId: String,
    title: String?,
    poster: String?,
    modifier: Modifier = Modifier,
    author: String? = null
) {
    val context = LocalContext.current
    val titleNow by rememberUpdatedState(title)
    val authorNow by rememberUpdatedState(author)
    val artUrl = remember(poster, videoId) {
        poster ?: "https://img.youtube.com/vi/$videoId/hqdefault.jpg"
    }
    val artNow by rememberUpdatedState(artUrl)
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    // Gestionnaire de retour de l'application : la touche Retour est rendue à l'application par
    // [PlayerWebView], Chromium la consommant dès qu'un média joue.
    val backDispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current
        ?.onBackPressedDispatcher
    // Racine de la fenêtre : c'est là que se pose la vue plein écran.
    val rootView = androidx.compose.ui.platform.LocalView.current.rootView
        as? android.view.ViewGroup
    // Le lecteur n'est composé qu'une fois l'affiche touchée (voir [VideoPlayer]) : la page se
    // charge donc à ce moment-là, et pas à l'ouverture de l'article.
    var failed by remember(videoId) { mutableStateOf(false) }
    var loaded by remember(videoId) { mutableStateOf(false) }
    var fullscreen by remember(videoId) { mutableStateOf(false) }
    var webView by remember { mutableStateOf<android.webkit.WebView?>(null) }
    val playerUrl = remember(videoId) { youtubeEmbedUrl(videoId) }
    val watchUrl = remember(videoId) { "https://www.youtube.com/watch?v=$videoId" }
    val screen = remember { PlayerFullscreen() }
    val pm = remember(context) { context.getSystemService(android.os.PowerManager::class.java) }
    val playingNow = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    val disposed = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    val wakeLock = remember {
        java.util.concurrent.atomic.AtomicReference<android.os.PowerManager.WakeLock?>(null)
    }
    fun releaseWake() {
        wakeLock.getAndSet(null)?.takeIf { it.isHeld }?.release()
    }
    fun syncWake() {
        synchronized(wakeLock) {
            val hold = !disposed.get() && pm != null && !pm.isInteractive && playingNow.get()
            if (!hold) {
                releaseWake()
            } else if (wakeLock.get() == null) {
                val lock = pm.newWakeLock(
                    android.os.PowerManager.PARTIAL_WAKE_LOCK, "pressia:video"
                )
                lock.setReferenceCounted(false)
                lock.acquire(3 * 60 * 60 * 1000L)
                wakeLock.set(lock)
            }
        }
    }

    // Filet de sécurité : si la page n'a pas fini de charger (réseau coupé, WebView muette), on
    // propose l'ouverture dans le navigateur au lieu d'un écran noir.
    LaunchedEffect(videoId) {
        kotlinx.coroutines.delay(20_000)
        if (!loaded) failed = true
    }

    // Plein écran : la WebView change de parent, l'écran passe en paysage, les barres système
    // s'effacent, et la page reçoit la classe `pressia-full` (voir [youtubeSiteCss]) pour que
    // l'image occupe toute la hauteur au lieu du seul 16/9.
    LaunchedEffect(fullscreen) {
        val act = context.activityOrNull()
        val wv = webView
        if (fullscreen) {
            // L'application est seule à savoir où en est la vue : si le déplacement échoue (vue
            // détachée au moment du geste), l'état ne doit pas rester « plein écran » sans vue
            // plein écran — c'est ce qui laissait le bouton dans le mauvais sens en permanence.
            val entered = wv != null && screen.enter(context, rootView, wv) { fullscreen = false }
            if (!entered) {
                // Rien à déplacer (vue détachée) : ne pas basculer quand même en paysage ni
                // cacher les barres — on voyait sinon un aller-retour d'un frame.
                fullscreen = false
                return@LaunchedEffect
            } else {
                wv.evaluateJavascript(
                    "document.documentElement.classList.add('pressia-full');" +
                        "window.pressiaFull=true;" +
                        "window.dispatchEvent(new Event('resize'));",
                    null
                )
            }
            act?.requestedOrientation =
                android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            act?.window?.let { w ->
                androidx.core.view.WindowCompat.getInsetsController(w, w.decorView).apply {
                    systemBarsBehavior =
                        androidx.core.view.WindowInsetsControllerCompat
                            .BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                }
            }
        } else {
            if (wv != null) {
                wv.evaluateJavascript(
                    "document.documentElement.classList.remove('pressia-full');" +
                        "window.pressiaFull=false;" +
                        // La page a été mise à la taille de l'écran par la classe : sans cet
                        // événement, YouTube garde sa mise en page plein écran dans le bloc.
                        "window.dispatchEvent(new Event('resize'));",
                    null
                )
            }
            screen.exit()
            act?.requestedOrientation =
                android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            act?.window?.let { w ->
                androidx.core.view.WindowCompat.getInsetsController(w, w.decorView)
                    .show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            }
        }
        // Reprise : détacher la WebView coupe le média et YouTube le laisse en pause. On redemande
        // la lecture après coup, plusieurs fois — la page rétablit parfois son état un instant
        // plus tard (changement de segment, reprise du rendu).
        val player = webView
        if (player != null) {
            listOf(150L, 600L, 1500L, 3000L).forEach { wait ->
                kotlinx.coroutines.delay(wait)
                player.evaluateJavascript("if(window.pressiaResume){window.pressiaResume()}", null)
            }
        }
    }

    // Retour : quitter le plein écran d'abord, quitter l'article ensuite. La touche est confiée à
    // l'activité tant que le lecteur est à l'écran (voir [PlayerBack]) : la hiérarchie de vues la
    // consomme quand la vidéo joue, et aucun de nos gestionnaires ne la recevrait.
    DisposableEffect(failed) {
        PlayerBack.handler = if (!failed) {
            {
                if (fullscreen) fullscreen = false
                else backDispatcher?.onBackPressed()
            }
        } else {
            null
        }
        onDispose { PlayerBack.handler = null }
    }

    // La vue plein écran est posée sur la fenêtre, hors de la composition : elle ne part pas
    // toute seule, et l'orientation doit être rendue au système.
    DisposableEffect(Unit) {
        onDispose {
            PlayerBack.handler = null
            screen.release()
            val act = context.activityOrNull()
            act?.requestedOrientation =
                android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            act?.window?.let { w ->
                androidx.core.view.WindowCompat.getInsetsController(w, w.decorView)
                    .show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(androidx.compose.ui.graphics.Color.Black)
                .clipToBounds()
        ) {
            when {
                // Repli : l'affiche de la vidéo, un tap l'ouvre dans YouTube (navigateur externe).
                failed -> VideoPoster(
                    poster = poster,
                    label = stringResource(R.string.article_open_youtube),
                    onTap = { openUrl(context, watchUrl) },
                    modifier = Modifier.fillMaxSize()
                )
                else -> AndroidView(
                    factory = { ctx ->
                        val wv = PlayerWebView(ctx).apply {
                            // Chromium consomme la touche Retour dès qu'un média joue (voir
                            // [PlayerWebView]) : elle est rendue au gestionnaire de l'application.
                            onBack = { backDispatcher?.onBackPressed() }
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            // Une page distante n'a pas à lire les fichiers de l'appareil (défaut
                            // permissif avant l'API 30) : même garde que les WebView de connexion.
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            // Le lecteur du site (ses commandes) n'est servi qu'à un User-Agent
                            // de navigateur : la WebView le marque `wv` sinon.
                            settings.userAgentString = youtubeBrowserUserAgent()
                            settings.setSupportZoom(false)
                            settings.builtInZoomControls = false
                            settings.displayZoomControls = false
                            isHorizontalScrollBarEnabled = false
                            isVerticalScrollBarEnabled = false
                            // Fond **transparent**, pas noir : au moment où elle est créée, la
                            // WebView n'a pas encore la taille de son bloc et peint alors tout
                            // l'écran en noir (constaté : une image entièrement noire à l'appui).
                            // Le noir vient de la boîte qui l'entoure, et de la page elle-même
                            // (`background:#000`, voir [youtubeSiteCss]).
                            setBackgroundColor(android.graphics.Color.TRANSPARENT)
                            // Bouton ⤢ du lecteur du site : c'est l'application qui réalise le
                            // plein écran (voir [PlayerJsBridge]).
                            addJavascriptInterface(
                                PlayerJsBridge(
                                    onFullscreen = { scope.launch { fullscreen = !fullscreen } },
                                    onPlaying = { playing ->
                                        playingNow.set(playing)
                                        // Service de premier plan : sans lui, Android coupe le
                                        // réseau une fois l'activité arrêtée écran éteint, et
                                        // YouTube s'arrête au bout du tampon.
                                        if (playing) {
                                            VideoPlaybackService.start(
                                                context, titleNow, authorNow, artNow
                                            )
                                        } else {
                                            VideoPlaybackService.stop(context)
                                        }
                                        syncWake()
                                    }
                                ),
                                "PressIAHost"
                            )
                            webViewClient = object : android.webkit.WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: android.webkit.WebView,
                                    request: android.webkit.WebResourceRequest
                                ): Boolean {
                                    if (!request.isForMainFrame) return false
                                    val url = request.url?.toString() ?: return false
                                    if (youtubeWatchNavigation(url)) {
                                        openUrl(view.context, url)
                                        return true
                                    }
                                    // Le pont JavaScript reste réservé aux pages YouTube : toute
                                    // autre destination sort de l'application. (La page peut
                                    // s'ouvrir dans une autre application sans le pont.)
                                    val host = runCatching { android.net.Uri.parse(url).host }.getOrNull()
                                        ?.lowercase()?.removePrefix("www.").orEmpty()
                                    val allowed = host == "youtube.com" || host.endsWith(".youtube.com") ||
                                        host == "youtube-nocookie.com" || host.endsWith(".youtube-nocookie.com") ||
                                        host == "youtu.be"
                                    if (allowed) return false
                                    if (isWebUrl(url)) openUrl(view.context, url)
                                    return true
                                }
                                override fun onPageFinished(view: android.webkit.WebView, url: String) {
                                    view.post {
                                        loaded = true
                                        // La page reçoit son habillage (géométrie du bloc, fond
                                        // noir, gestes) puis son script de démarrage.
                                        view.evaluateJavascript(
                                            youtubePlayerScript(youtubeSiteCss()),
                                            null
                                        )
                                        view.evaluateJavascript(youtubeSiteScript(), null)
                                        if (fullscreen) {
                                            view.evaluateJavascript(
                                                "document.documentElement.classList.add('pressia-full');" +
                                                    "window.pressiaFull=true;" +
                                                    "window.dispatchEvent(new Event('resize'));",
                                                null
                                            )
                                        }
                                    }
                                }
                            }
                            // En-tête Referer explicite : un chargement de premier niveau n'en envoie aucun.
                            loadUrl(playerUrl, mapOf("Referer" to youtubeReferer()))
                        }
                        webView = wv
                        // La WebView est confiée à un hôte que Compose mesure et pose : le
                        // `AndroidViewHolder` de Compose replace directement la vue d'une
                        // `AndroidView` à chaque passe de mise en page, même déplacée en plein
                        // écran (elle reprenait la taille du bloc 16/9, le reste de l'écran
                        // restant noir). En déplaçant la WebView **dans** cet hôte, Compose ne
                        // touche plus qu'à l'hôte, vide pendant le plein écran.
                        android.widget.FrameLayout(ctx).apply {
                            addView(
                                wv,
                                android.widget.FrameLayout.LayoutParams(
                                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    onRelease = {
                        // La vue plein écran ne doit pas survivre à la WebView qui la fournit.
                        screen.release()
                        val wv = webView
                        webView = null
                        wv?.let {
                            // `about:blank` d'abord : la WebView est dans une colonne défilable, la
                            // stopper avant sa destruction évite qu'elle continue de charger en
                            // arrière-plan.
                            it.stopLoading()
                            it.loadUrl("about:blank")
                            it.destroy()
                        }
                    }
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            YoutubeTitleRow(title, watchUrl, modifier = Modifier.weight(1f))
            if (!failed) FullscreenToggle(fullscreen) {
                val wv = webView
                if (wv == null) {
                    fullscreen = !fullscreen
                } else {
                    // La page retient l'état de lecture avant le déplacement (voir
                    // `pressiaToggleFull`) ; sans page prête, on bascule directement.
                    wv.evaluateJavascript(
                        "(function(){if(window.pressiaToggleFull){window.pressiaToggleFull();}" +
                            "else if(window.PressIAHost){window.PressIAHost.fullscreen();}})()",
                        null
                    )
                }
            }
        }
    }

    // Si le titre, la chaîne ou l'affiche arrive après le début de la lecture, la notification suit.
    LaunchedEffect(title, author, artUrl) {
        if (playingNow.get()) VideoPlaybackService.start(context, title, author, artUrl)
    }

    // Action du bouton pause de la carte média : met en pause le lecteur YouTube de la WebView.
    DisposableEffect(webView) {
        val wv = webView
        VideoPlaybackService.pauseAction = {
            wv?.evaluateJavascript(
                "(function(){var p=document.getElementById('movie_player');" +
                    "if(p&&p.pauseVideo)p.pauseVideo();" +
                    "var v=document.querySelector('video');if(v&&!v.paused)v.pause();})()",
                null
            )
        }
        onDispose {
            if (webView == wv) VideoPlaybackService.pauseAction = null
        }
    }

    // Cycle de vie : la lecture YouTube se met en pause quand on quitte l'application (écran
    // allumé), et reprend au retour. Écran éteint, elle continue : le verrou partiel garde le
    // processeur éveillé pour le son.
    DisposableEffect(lifecycleOwner, webView) {
        disposed.set(false)
        val wv = webView
        val observer = LifecycleEventObserver { _, event ->
            if (wv == null) return@LifecycleEventObserver
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                    if (pm?.isInteractive != false) {
                        wv.onPause()
                        VideoPlaybackService.stop(context)
                    }
                    syncWake()
                }
                androidx.lifecycle.Lifecycle.Event.ON_START,
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> {
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) wv.onResume()
                    syncWake()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            synchronized(wakeLock) {
                disposed.set(true)
                releaseWake()
            }
            VideoPlaybackService.pauseAction = null
            VideoPlaybackService.stop(context)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}
