// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui
import androidx.compose.ui.res.stringResource

import com.pressia.R

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.pressia.data.faviconUrlFor
import com.pressia.data.local.ArticleEntity
import com.pressia.data.local.SubscriptionEntity
import com.pressia.data.local.ThumbStore
import com.pressia.data.remote.cleanTitle
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Clic court uniquement : l'appui long est consommé sans rien déclencher.
 * Un simple [androidx.compose.foundation.clickable] déclencherait quand même l'ouverture
 * de l'article au relâchement après un appui long.
 */
@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.longPressInert(onClick: () -> Unit): Modifier =
    this.combinedClickable(onClick = onClick, onLongClick = {})

/**
 * Clic court + menu à l'appui long (corps des lignes d'articles). Les zones d'appui
 * spéciales (favicon, vignette) gardent [longPressInert] : l'appui long n'y ouvre rien.
 */
@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.longPressMenu(onClick: () -> Unit, onLongPress: () -> Unit): Modifier =
    this.combinedClickable(onClick = onClick, onLongClick = onLongPress)

/** Carte article — 4 vues : liste / carte / magazine / compacte (favicon, petits caractères). */
@Composable
fun ArticleRow(
    a: ArticleEntity,
    mode: String,
    trailing: String,
    tapFaviconRead: Boolean,
    titleSp: Int,
    dateSp: Int,
    feeds: Map<String, SubscriptionEntity>,
    onOpen: () -> Unit,
    onToggleRead: () -> Unit,
    onToggleStar: () -> Unit,
    showSource: Boolean = true,
    onInstapaper: () -> Unit = {},
    /** Action « Recherche » (Réglages) : ouvre la recherche sur le flux de cet article. */
    onSearch: () -> Unit = {},
    swipe: String = "star",
    swipeRight: String = "read",
    /** Menu d'appui long (« plus récents/anciens ») : fourni par la liste, vide par défaut. */
    onLongPress: () -> Unit = {},
    isHighlighted: Boolean = false,
    /** Vue compacte : titre sur 3 lignes au lieu de 2 (Réglages → Listes d'articles). */
    compactThreeLines: Boolean = false
) {
    val ctx = LocalContext.current
    // Lus bien estompés, mais encore lisibles.
    val alpha = if (a.unread) 1f else 0.48f
    val src = remember(a.feedId, a.feedTitle, feeds) {
        // Source : le flux s'il existe encore, sinon le titre figé avec l'article — les favoris
        // d'un flux supprimé gardent leur provenance —, sinon son identifiant.
        val sub = feeds[a.feedId]
        when {
            sub != null -> prettyFeedTitle(sub.title)
            a.feedTitle.isNotBlank() -> prettyFeedTitle(a.feedTitle)
            else -> prettyFeedTitle(a.feedId)
        }
    }
    // Titres déjà en base avec des entités HTML (« &nbsp; », …) : nettoyés à l'affichage.
    val untitledText = stringResource(R.string.untitled)
    val title = remember(a.title) { cleanTitle(a.title) }.ifBlank { untitledText }
    /**
     * Où vit le rond lu/non-lu : à gauche dans la vue magazine (sur la ligne de méta), à droite
     * partout ailleurs.
     *
     * Cette position commande aussi celle de l'étoile du swipe : elle doit apparaître exactement
     * là où le rond se trouvait, sinon le geste déplaçait l'information d'un bout à l'autre de la
     * ligne. La vue liste n'a **pas** de rond à gauche sur un article sans image : sa place
     * montre le favicon du flux, et le bouton de raccourci reste au bord droit comme sur les
     * autres lignes (un bouton déplacé à gauche se lisait comme un autre bouton, et il manquait
     * alors à droite).
     */
    val dotAtStart = mode == "magazine"
    /**
     * Effet d'un appui sur le favicon du flux ou sur la vignette de l'article, identique dans les
     * quatre vues. L'option « Favicon/miniature marque lu/non lu » éteinte ne doit laisser ni zone
     * morte ni écart avec le reste de la ligne : l'appui ouvre alors l'article, comme le titre.
     * [longPressInert] et non un simple [clickable], pour qu'un appui long n'ouvre rien ici
     * (le menu « plus récents/anciens » ne sort que du corps de la ligne).
     */
    val leadTap: () -> Unit = if (tapFaviconRead) ({ onToggleRead() }) else ({ onOpen() })
    // Pendant un glissement, le rond lu/non-lu laisse la place à l'étoile du geste (dessinée
    // derrière la ligne) : une seule étoile, jamais deux.
    // Quelle que soit l'action choisie pour cet emplacement (rond, partage, Instapaper, favori),
    // elle porte la même teinte discrète : l'accent reste réservé aux compteurs et aux états actifs.
    val trailTint = readDotTint()
    val trail: @Composable (Boolean) -> Unit = { swiping ->
        if (swiping) Unit else when (trailing) {
            "none" -> Unit
            // « read » est la seule action supprimée dans la vue magazine : le rond est déjà à
            // gauche. Ailleurs (y compris un article sans image de la vue liste) le bouton de
            // raccourci garde sa place au bord droit.
            "read" -> if (dotAtStart) Unit else Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                IconButton(onToggleRead, Modifier.size(30.dp)) {
                    Icon(
                        // Non lu = plein, lu = vide.
                        if (a.unread) Icons.Filled.Circle else Icons.Filled.RadioButtonUnchecked,
                        stringResource(if (a.unread) R.string.desc_mark_read else R.string.desc_mark_unread),
                        tint = trailTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            "share" -> IconButton({ shareArticle(ctx, a) }) { Icon(Icons.Filled.Share, stringResource(R.string.ui_partager), tint = trailTint) }
            "instapaper" -> IconButton(onInstapaper) { Icon(Icons.Filled.BookmarkAdd, stringResource(R.string.ui_envoyer_vers_instapaper), tint = trailTint) }
            "search" -> IconButton(onSearch) { Icon(Icons.Filled.Search, stringResource(R.string.search_content_desc), tint = trailTint) }
            "star" -> IconButton(onToggleStar) {
                Icon(
                    if (a.starred) Icons.Filled.Star else Icons.Filled.StarBorder,
                    if (a.starred) stringResource(R.string.desc_unstar) else stringResource(R.string.desc_star),
                    tint = trailTint
                )
            }
            else -> Unit
        }
    }
    /**
     * Gouttière tenue par l'action de fin. Elle sert à deux choses : la méta doit s'arrêter au bord
     * du bouton (et non en dessous), et l'étoile de swipe doit se superposer exactement à lui —
     * d'où une marge de (moitié de gouttière - 9 dp), les 9 dp étant le rayon de l'icône de 18 dp.
     */
    val trailW = when (trailing) { "read" -> 30.dp; "share", "instapaper", "star", "search" -> 48.dp; else -> 0.dp }
    // L'étoile est centrée sur la largeur totale de la ligne, bord droit à l'écran : sa marge doit
    // donc valoir le padding de la ligne + la moitié de gouttière - le rayon de l'icône (9 dp).
    // Sinon elle dérive d'autant vers l'extérieur que le padding.
    //
    // En magazine la ligne a un retrait de 12 dp à l'intérieur de la carte, elle-même posée à
    // 8 dp du bord : l'étoile doit tenir compte des deux pour se superposer au bouton de fin.
    val starEnd = when {
        mode == "compact" && trailW > 0.dp -> 12.dp + trailW / 2 - 9.dp
        mode == "magazine" && trailW > 0.dp -> 20.dp + trailW / 2 - 9.dp
        else -> 28.dp
    }
    val density = LocalDensity.current
    // Hauteur du bloc de méta, mesurée au rendu : elle permet de remonter l'étoile de swipe sur le
    // bloc titre, puisque la ligne compacte est plus haute que le titre.
    var metaH by remember(a.id) { mutableStateOf(0.dp) }
    val content: @Composable (Boolean, Boolean) -> Unit = { swiping, flipped ->
        // L'étoile de la méta ne s'efface pendant le geste que si le geste pilote les favoris,
        // dans un sens ou dans l'autre.
        val metaStar = a.starred && ((swipe != "star" && swipeRight != "star") || !swiping || !flipped)
    when (mode) {
        "compact" -> {
            Box(
                modifier = Modifier.fillMaxWidth().longPressMenu(onOpen, onLongPress)
                    .background(if (isHighlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else androidx.compose.ui.graphics.Color.Transparent)
            ) {
                Column(Modifier.padding(horizontal = 6.dp, vertical = 6.dp).alpha(alpha)) {

            // Favicon, titre et action de fin partagent le même Row centré : tout se cale sur les
            // lignes du titre seul, et non sur le centre de la ligne entière (titre + méta).
            Row(verticalAlignment = Alignment.CenterVertically) {
                // La zone cliquable garde 28 dp même quand le favicon rétrécit.
                Box(
                    Modifier.size(28.dp).longPressInert(leadTap),
                    contentAlignment = Alignment.Center
                ) { FeedAvatar(feeds[a.feedId], 20, a.feedTitle) }
                Spacer(Modifier.width(4.dp))
                Text(title, fontSize = titleSp.sp, lineHeight = (titleSp * 1.2f).sp,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.weight(1f),
                    maxLines = if (compactThreeLines) 3 else 2, overflow = TextOverflow.Ellipsis)
                trail(swiping)
            }
            // La méta est calée sur le titre : retrait du favicon à gauche, bord du bouton à
            // droite. Le onSizeChanged est après le padding, donc la hauteur relevée inclut l'écart.
            MetaLine(src, a.published, dateSp, metaStar,
                modifier = Modifier.padding(start = 32.dp, end = trailW, top = 3.dp)
                    .onSizeChanged { metaH = with(density) { it.height.toDp() } },
                showSource = showSource)
            }
        }
        }
        "magazine" -> {
            Box(
                modifier = Modifier.fillMaxWidth().padding(4.dp).longPressMenu(onOpen, onLongPress)
                    .background(if (isHighlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else androidx.compose.ui.graphics.Color.Transparent, shape = MaterialTheme.shapes.medium)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth()
                        .border(
                            width = if (isHighlighted) 2.dp else 0.dp,
                            color = if (isHighlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else androidx.compose.ui.graphics.Color.Transparent,
                            shape = MaterialTheme.shapes.medium
                        )
                ) {
            Column {
                // La bannière est la vignette de l'article : elle répond au même appui que le
                // favicon des autres vues.
                // Décrite : la vignette est cliquable (elle ouvre l'article ou marque lu) et
                // était annoncée « image » sans libellé.
                if (!a.imageUrl.isNullOrBlank()) AsyncImage(
                    thumbModel(ctx, a.imageUrl), stringResource(R.string.article_image_desc),
                    Modifier.fillMaxWidth().height(180.dp).alpha(alpha).longPressInert(leadTap),
                    contentScale = ContentScale.Crop
                )
                Text(title, Modifier.padding(12.dp), fontSize = titleSp.sp,
                    fontWeight = if (a.unread) FontWeight.Bold else FontWeight.Normal, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Row(Modifier.padding(horizontal = 12.dp).padding(bottom = 8.dp)
                        .onSizeChanged { metaH = with(density) { it.height.toDp() } },
                    verticalAlignment = Alignment.CenterVertically) {
                    // Le rond lu/non-lu vit à gauche dans la vue magazine (aucune vignette en
                    // tête de ligne pour le porter), et l'action de fin reste au bord droit :
                    // la méta occupe la place restante, sans quoi `fillMaxWidth` laisserait
                    // zéro largeur au bouton.
                    Icon(
                        if (a.unread) Icons.Filled.Circle else Icons.Filled.RadioButtonUnchecked,
                        stringResource(if (a.unread) R.string.desc_mark_read else R.string.desc_mark_unread),
                        tint = readDotTint(),
                        modifier = Modifier.size(14.dp).clickable(onClick = onToggleRead)
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) { MetaLine(src, a.published, dateSp, metaStar, showSource = showSource) }
                    trail(swiping)
                }
            }
        }
        }
        }
                "card" -> {
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp).longPressMenu(onOpen, onLongPress)
                    .background(if (isHighlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else androidx.compose.ui.graphics.Color.Transparent, shape = MaterialTheme.shapes.medium)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth()
                        .border(
                            width = if (isHighlighted) 2.dp else 0.dp,
                            color = if (isHighlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else androidx.compose.ui.graphics.Color.Transparent,
                            shape = MaterialTheme.shapes.medium
                        )
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!a.imageUrl.isNullOrBlank()) AsyncImage(
                            thumbModel(ctx, a.imageUrl), stringResource(R.string.article_image_desc),
                            Modifier.size(72.dp).alpha(alpha).longPressInert(leadTap),
                            contentScale = ContentScale.Crop
                        )
                        else Box(
                            Modifier.size(48.dp).longPressInert(leadTap),
                            contentAlignment = Alignment.Center
                        ) { FeedAvatar(feeds[a.feedId], 48, a.feedTitle) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, fontSize = titleSp.sp,
                                fontWeight = if (a.unread) FontWeight.Bold else FontWeight.Normal, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.alpha(alpha))
                            MetaLine(src, a.published, dateSp, metaStar, showSource = showSource)
                        }
                        trail(swiping)
                    }
                }
            }
        }
        else -> {
            Box(
                modifier = Modifier.fillMaxWidth().longPressMenu(onOpen, onLongPress)
                    .background(if (isHighlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else androidx.compose.ui.graphics.Color.Transparent)
            ) {
                ListItem(
                    modifier = Modifier.alpha(alpha).padding(vertical = 2.dp),
                    headlineContent = { Text(title, fontSize = titleSp.sp,
                        fontWeight = FontWeight.Normal, maxLines = 3, overflow = TextOverflow.Ellipsis) },
                    supportingContent = { MetaLine(src, a.published, dateSp, metaStar, showSource = showSource) },
                    leadingContent = {
                        if (!a.imageUrl.isNullOrBlank()) Box(Modifier.longPressInert(leadTap)) { AsyncImage(thumbModel(ctx, a.imageUrl), stringResource(R.string.article_image_desc), Modifier.size(56.dp), contentScale = ContentScale.Crop) }
                        // Sans image, la place montre le favicon du flux (comme les vues carte et
                        // compacte) : le rond lu/non-lu reste au bout de ligne, avec le bouton de
                        // raccourci — le déplacer ici le retirait du bord droit.
                        else Box(Modifier.size(48.dp).longPressInert(leadTap), contentAlignment = Alignment.Center) {
                            FeedAvatar(feeds[a.feedId], 40, a.feedTitle)
                        }
                    },
                    trailingContent = { trail(swiping) }
                )
            }
        }
    }
    }
    SwipeAction(a, swipe, swipeRight, onToggleStar, onToggleRead, { shareArticle(ctx, a) }, onInstapaper, onSearch, dotAtStart, starEnd, metaH, mode == "magazine", content)
}

/**
 * Balayage d'un article vers la gauche ou vers la droite : déclenche l'action choisie en
 * Réglages pour chaque sens (favori, lu/non-lu, partage, Instapaper) — ou rien si « Aucun ».
 *
 * Même fonctionnement des deux côtés : le bouton de fin disparaît dès le début du
 * glissement et laisse place à l'icône de l'action du sens en cours, qui reflète l'état
 * actuel ; dès que le seuil est franchi (144 px, course max 320 px) l'action bascule (une
 * seule fois par geste et par sens), et le bouton revient au relâchement. L'état du geste est stable (clé sur l'id
 * seul) pour que deux balayages d'affilée fonctionnent.
 *
 * [iconAtStart] place l'icône du côté du rond lu/non-lu, qui n'est pas toujours le même selon
 * la vue : l'icône apparaît ainsi exactement là où l'information a disparu. [iconEnd] est la
 * marge qui la superpose au bouton de fin, et [iconBottom] la hauteur à retrancher en bas pour
 * la remonter sur le seul bloc titre des vues où la ligne est plus haute que le titre.
 * [iconOnMeta] renverse ce dernier point pour la vue magazine : la hauteur retranchée est celle
 * de la ligne de méta, qui est alors **en bas** de la carte (bandeau + titre au-dessus).
 */
@Composable
private fun SwipeAction(
    a: ArticleEntity,
    action: String,
    actionRight: String,
    onToggleStar: () -> Unit,
    onToggleRead: () -> Unit,
    onShare: () -> Unit,
    onInstapaper: () -> Unit,
    onSearch: () -> Unit,
    iconAtStart: Boolean,
    iconEnd: Dp,
    iconBottom: Dp,
    iconOnMeta: Boolean,
    content: @Composable (Boolean, Boolean) -> Unit
) {
    if (action == "none" && actionRight == "none") {
        content(false, false)
        return
    }
    val primary = MaterialTheme.colorScheme.primary
    fun fireOf(act: String): () -> Unit = when (act) {
        "read" -> onToggleRead
        "share" -> onShare
        "instapaper" -> onInstapaper
        "search" -> onSearch
        else -> onToggleStar
    }
    val toggleLeft by rememberUpdatedState(fireOf(action))
    val toggleRight by rememberUpdatedState(fireOf(actionRight))
    var dx by remember(a.id, action, actionRight) { mutableFloatStateOf(0f) }
    var swiping by remember(a.id, action, actionRight) { mutableStateOf(false) }
    // Sens du geste qui a basculé : -1 gauche, +1 droite, 0 aucun (remis si on revient en arrière).
    var fired by remember(a.id, action, actionRight) { mutableIntStateOf(0) }
    val lo = if (action == "none") 0f else -320f
    val hi = if (actionRight == "none") 0f else 320f
    Box(
        Modifier.fillMaxWidth().pointerInput(a.id, action, actionRight) {
            detectHorizontalDragGestures(
                onDragStart = { swiping = true },
                onHorizontalDrag = { change, amount ->
                    change.consume()
                    dx = (dx + amount).coerceIn(lo, hi)
                    // Bascule dès le franchissement du seuil (et non au relâchement), une seule
                    // fois par geste et par sens : le drapeau est remis si l'utilisateur revient
                    // en arrière, ce qui autorise l'autre sens dans le même geste.
                    if (fired == 0) {
                        if (dx <= -144f) { fired = -1; toggleLeft() }
                        else if (dx >= 144f) { fired = 1; toggleRight() }
                    } else if (fired == -1 && dx > -144f) fired = 0
                    else if (fired == 1 && dx < 144f) fired = 0
                },
                onDragEnd = { dx = 0f; swiping = false; fired = 0 },
                onDragCancel = { dx = 0f; swiping = false; fired = 0 }
            )
        }
    ) {
        if (dx < -8f || dx > 8f) {
            val goingRight = dx > 0f
            val act = if (goingRight) actionRight else action
            // L'icône vit dans la bande **découverte** par le geste : à gauche quand on tire vers la
            // droite, à droite quand on tire vers la gauche. La placer du côté du rond (à gauche en
            // magazine) la cachait sous la ligne décalée : le geste ne montrait alors rien.
            val atStart = goingRight
            BoxWithConstraints(Modifier.matchParentSize()) {
                // Bande verticale de l'icône : le bloc titre (la ligne de méta est retranchée en
                // bas) ou, en magazine, la ligne de méta elle-même, qui est en bas de la carte.
                val bandTop = if (iconOnMeta) (maxHeight - iconBottom).coerceAtLeast(0.dp) else 0.dp
                val bandBottom = if (iconOnMeta) 0.dp else iconBottom
                Box(Modifier.matchParentSize().background(primary.copy(alpha = 0.18f)))
                Row(
                    Modifier.matchParentSize().padding(top = bandTop, bottom = bandBottom),
                    horizontalArrangement = if (atStart) Arrangement.Start else Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (icon, desc) = when (act) {
                        "read" -> (if (a.unread) Icons.Filled.Circle else Icons.Filled.RadioButtonUnchecked) to
                            (stringResource(if (a.unread) R.string.desc_mark_read else R.string.desc_mark_unread))
                        "share" -> Icons.Filled.Share to stringResource(R.string.ui_partager)
                        "instapaper" -> Icons.Filled.BookmarkAdd to stringResource(R.string.send_to_instapaper)
                        "search" -> Icons.Filled.Search to stringResource(R.string.search_content_desc)
                        else -> (if (a.starred) Icons.Filled.Star else Icons.Filled.StarBorder) to
                            (if (a.starred) stringResource(R.string.desc_unstar) else stringResource(R.string.desc_star))
                    }
                    Icon(
                        icon, desc,
                        tint = primary,
                        modifier = Modifier
                            .padding(
                                start = if (atStart) (if (iconAtStart) 22.dp else iconEnd) else 0.dp,
                                end = if (atStart) 0.dp else iconEnd
                            )
                            .size(18.dp)
                    )
                }
            }
        }
        // La méta ne perd son étoile que si le geste a basculé les favoris, dans un sens ou l'autre.
        val starFlipped = (fired == -1 && action == "star") || (fired == 1 && actionRight == "star")
        Box(Modifier.fillMaxWidth().graphicsLayer { translationX = dx }) { content(swiping, starFlipped) }
    }
}

/**
 * Ligne de méta d'un article : source à gauche (suivie d'une petite étoile si l'article est
 * favori), heure seule à droite.
 *
 * L'heure est ancrée au bord droit en plaçant le bloc source et son étoile dans un enfant qui
 * occupe toute la largeur restante. Les deux se partageant la largeur, une source courte laissait
 * l'heure dériver vers le centre.
 */
@Composable
private fun MetaLine(
    source: String,
    published: Long,
    dateSp: Int,
    starred: Boolean,
    modifier: Modifier = Modifier,
    showSource: Boolean = true
) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    // Interligne resserré : la méta tient dans une seule hauteur de ligne, sans le blanc que le
    // style du thème laisserait sous le texte.
    val lh = (dateSp * 1.15f).sp
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            if (showSource) {
                Text(
                    source, fontSize = dateSp.sp, lineHeight = lh, color = color,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            if (starred) {
                if (showSource) Spacer(Modifier.width(3.dp))
                Icon(
                    Icons.Filled.Star, stringResource(R.string.rule_action_star), tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size((dateSp + 2).dp)
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(fmtTime(published), fontSize = dateSp.sp, lineHeight = lh, color = color, maxLines = 1)
    }
}

/**
 * Couleur du rond lu / non lu — et, plus généralement, de l'action en bout de ligne.
 *
 * Le bouton doit rester discret : en sombre on prend le gris atténué natif du thème
 * (`outlineVariant`), bien en retrait du contour ; en clair, le contour assombri légèrement.
 * (Les interpolations fines vers `onSurface` — 0,4, 0,25, 0,15 — étaient mesurées justes à
 * l'écran mais imperceptibles à l'œil : ~10 points par canal.)
 */
@Composable
fun readDotTint(): Color {
    val cs = MaterialTheme.colorScheme
    return if (cs.background.luminance() < 0.5f) cs.outlineVariant
    else lerp(cs.outlineVariant, Color.Black, 0.07f)
}

/**
 * Modèle d'image pour une vignette de liste : le fichier local pré-téléchargé par la
 * synchronisation quand il existe, sinon l'URL (chargée paresseusement par Coil au scroll).
 *
 * `remember` autour du `stat` : le calcul est un SHA-1 plus deux `File.exists()`, soit trois
 * appels système par vignette — **sur le thread UI**, à chaque recomposition de la ligne.
 * Mémoïsé par URL, il ne se recalcule qu'au changement de vignette.
 *
 * shortcut: le résultat est figé pour une URL donnée. Un fichier apparu après la synchro
 * (miniature téléchargée pendant que la liste est affichée) ne sera donc pas servi depuis le
 * disque tant que l'URL n'aura pas changé — le cache disque de Coil sert la même image.
 */
@Composable
fun thumbModel(ctx: Context, url: String?): Any? {
    if (url.isNullOrBlank()) return null
    return remember(url) { ThumbStore.cachedFile(ctx, url) ?: url }
}

/**
 * Source des favicons choisie en réglages : lue une fois à la racine (MainActivity) et
 * descendue ici — les avatars n'ont pas accès au modèle, et la résolution doit rester
 * identique au pré-téléchargement ([PressRepository.syncFavicons]).
 */
val LocalFaviconDirect = compositionLocalOf { false }
/** Icônes de sites résolues (`feedId → URL`, voir `Prefs.FAVICON_RESOLVED`), même descente. */
val LocalFaviconResolved = compositionLocalOf { emptyMap<String, String>() }

/** Favicon de l'abonnement : icône fournie (Feedly/Inoreader), sinon favicon du site via son host, sinon initiale. */
fun feedFaviconUrl(sub: SubscriptionEntity?, direct: Boolean = false, resolved: String? = null): String? {
    if (sub == null) return null
    // Même résolution que le pré-téléchargement (PressRepository.refreshFavicons).
    return faviconUrlFor(sub.iconUrl, sub.siteUrl, sub.url, sub.id, direct, resolved ?: "")
}

/** Favicon de l'abonnement, sinon pastille avec l'initiale (100 % hors-ligne). */
@Composable
fun FeedAvatar(sub: SubscriptionEntity?, sizeDp: Int = 28, fallbackTitle: String? = null) {
    FeedAvatarContent(
        prettyFeedTitle(sub?.title ?: fallbackTitle),
        feedFaviconUrl(sub, LocalFaviconDirect.current, LocalFaviconResolved.current[sub?.id]), sizeDp
    )
}

/** Pastille avec l'initiale : repli quand il n'y a pas d'icône, ou quand elle ne charge pas. */
@Composable
private fun LetterAvatar(feedTitle: String?, sizeDp: Int) {
    val letter = prettyFeedTitle(feedTitle).firstOrNull()?.uppercase() ?: "•"
    val bg = MaterialTheme.colorScheme.primaryContainer
    Box(Modifier.size(sizeDp.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Text(letter, fontSize = (sizeDp / 2).sp, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
private fun FeedAvatarContent(feedTitle: String?, iconUrl: String?, sizeDp: Int = 28) {
    val s = sizeDp.dp
    if (!iconUrl.isNullOrBlank()) {
        // En thème sombre, les favicons clairs (fond blanc) agressent l'œil : on les assombrit.
        val night = MaterialTheme.colorScheme.background.luminance() < 0.5f
        // En échec (404 du `/favicon.ico` en direct, site injoignable…), l'initiale plutôt
        // que du vide : avant, l'avatar restait transparent.
        coil.compose.SubcomposeAsyncImage(
            model = iconUrl,
            contentDescription = feedTitle,
            modifier = Modifier.size(s).clip(CircleShape),
            contentScale = ContentScale.Crop,
            colorFilter = if (night) ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(0.78f, 0.78f, 0.78f, 1f) }) else null,
            error = { LetterAvatar(feedTitle, sizeDp) }
        )
    } else {
        LetterAvatar(feedTitle, sizeDp)
    }
}

private val dateTimeFormats = ThreadLocal.withInitial { java.util.HashMap<java.util.Locale, DateFormat>() }
private val timeFormats = ThreadLocal.withInitial { java.util.HashMap<java.util.Locale, DateFormat>() }
private val dayFormats = ThreadLocal.withInitial { java.util.HashMap<java.util.Locale, DateFormat>() }
private val fullDateTimeFormats = ThreadLocal.withInitial { java.util.HashMap<java.util.Locale, DateFormat>() }

private fun cachedFormat(
    cache: ThreadLocal<java.util.HashMap<java.util.Locale, DateFormat>>,
    locale: java.util.Locale,
    factory: () -> DateFormat
): DateFormat {
    val map = cache.get() ?: java.util.HashMap<java.util.Locale, DateFormat>().also { cache.set(it) }
    // Un DateFormat garde le fuseau de sa création : le rafraîchir pour suivre un
    // changement de fuseau système (voyage, heure d'été) sans le recréer.
    return (map[locale] ?: factory().also { map[locale] = it }).also {
        it.timeZone = java.util.TimeZone.getDefault()
    }
}

fun fmtDate(ts: Long, locale: java.util.Locale = com.pressia.AppLanguage.locale()): String = try {
    cachedFormat(dateTimeFormats, locale) {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, locale)
    }.format(Date(ts))
} catch (_: Exception) { "" }

/** Heure seule (« 14:32 ») : le jour est porté par l'en-tête de groupe du flux. */
fun fmtTime(ts: Long, locale: java.util.Locale = com.pressia.AppLanguage.locale()): String = try {
    cachedFormat(timeFormats, locale) { DateFormat.getTimeInstance(DateFormat.SHORT, locale) }.format(Date(ts))
} catch (_: Exception) { "" }

/** Date seule (« 5/10/26 »), sans l'heure. */
fun fmtDay(ts: Long, locale: java.util.Locale = com.pressia.AppLanguage.locale()): String = try {
    cachedFormat(dayFormats, locale) { DateFormat.getDateInstance(DateFormat.SHORT, locale) }.format(Date(ts))
} catch (_: Exception) { "" }

/**
 * Date et heure locales complètes (« 19/10/2026 à 11:53 ») : dernière synchronisation réussie
 * (menu) et dernière sauvegarde (écran Sauvegarde). [locale] est celle de l'application
 * (`AppLanguage.locale()`), pas forcément celle du système.
 */
fun fmtDateTime(ts: Long, locale: java.util.Locale = com.pressia.AppLanguage.locale()): String = try {
    cachedFormat(fullDateTimeFormats, locale) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
    }.format(Date(ts))
} catch (_: Exception) { "" }

/**
 * Informations d'un flux : titre, site, adresse du flux, provenance (local ou compte) puis, en
 * dessous, son état de synchronisation (dernière réussite, dernière erreur et sa cause).
 *
 * Ouvert par le menu d'un flux comme par l'appui long d'un article (celui de son flux). [feedId]
 * suffit ; [fallbackTitle] couvre un flux désabonné dont la ligne `subscriptions` a disparu
 * (favori d'un flux supprimé).
 */
@Composable
fun FeedInfoDialog(
    vm: PressVM,
    feedId: String,
    fallbackTitle: String? = null,
    onDismiss: () -> Unit
) {
    val sub = vm.subs.firstOrNull { it.id == feedId }
    val appLocale = com.pressia.AppLanguage.locale()
    var state by remember(feedId) { mutableStateOf<com.pressia.data.FeedSyncState?>(null) }
    LaunchedEffect(feedId) { state = vm.feedSyncState(feedId) }
    val title = prettyFeedTitle(sub?.title?.takeIf { it.isNotBlank() } ?: fallbackTitle)
        .ifBlank { prettyFeedTitle(feedId) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ui_informations_du_flux)) },
        text = {
            Column {
                if (title.isNotBlank()) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                }
                FeedInfoLine(stringResource(R.string.feed_info_site), sub?.siteUrl)
                // Feedly range l'adresse du flux derrière le préfixe de son identifiant.
                FeedInfoLine(stringResource(R.string.feed_info_feed), sub?.url?.removePrefix("feed/"))
                sub?.provider?.let { owner ->
                    Text(
                        if (com.pressia.data.isLocalProvider(owner)) stringResource(R.string.feed_info_local)
                        else stringResource(R.string.feed_info_account, com.pressia.data.feedAccountLabel(owner, vm.accounts)),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(8.dp))
                }
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                val s = state
                if (s == null) {
                    Text(stringResource(R.string.ui_lecture_du_journal))
                } else {
                    Text(stringResource(R.string.ui_derniere_reussite) + (s.lastOkAt?.let { fmtDateTime(it, appLocale) } ?: stringResource(R.string.feed_info_never)))
                    Spacer(Modifier.height(8.dp))
                    if (s.lastErrorAt != null) {
                        Text(stringResource(R.string.feed_info_last_error, fmtDateTime(s.lastErrorAt, appLocale)))
                        Text(
                            stringResource(R.string.feed_info_type, when (s.lastErrorKind) {
                                com.pressia.data.SyncLogKind.IMAGE -> stringResource(R.string.sync_kind_image)
                                com.pressia.data.SyncLogKind.QUEUE -> stringResource(R.string.sync_kind_queue)
                                com.pressia.data.SyncLogKind.ERROR -> stringResource(R.string.sync_kind_error_sync)
                                else -> stringResource(R.string.sync_kind_unknown)
                            }),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            s.lastError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(stringResource(R.string.ui_aucune_erreur_enregistree_sur_les_48_dernieres_h))
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text(stringResource(R.string.ui_fermer)) } }
    )
}

/** Ligne « libellé : valeur » du dialogue d'informations ; rien quand la valeur manque. Une
 * adresse (http/https) est un lien : elle s'ouvre au navigateur, en couleur primaire. */
@Composable
private fun FeedInfoLine(label: String, value: String?) {
    if (value.isNullOrBlank()) return
    val ctx = LocalContext.current
    val link = isWebUrl(value)
    Text(
        "$label : $value",
        style = MaterialTheme.typography.bodySmall,
        color = if (link) MaterialTheme.colorScheme.primary else Color.Unspecified,
        modifier = if (link) Modifier.clickable { openUrl(ctx, value) } else Modifier
    )
}

/** Clé de jour local (AAAA-MM-JJ) : sert à regrouper les articles par journée. */
fun dayKey(ts: Long): String {
    val c = java.util.Calendar.getInstance()
    c.timeInMillis = ts
    return "%04d-%02d-%02d".format(
        java.util.Locale.ROOT,
        c.get(java.util.Calendar.YEAR),
        c.get(java.util.Calendar.MONTH) + 1,
        c.get(java.util.Calendar.DAY_OF_MONTH)
    )
}

/** Libellé lisible d'une clé de jour : « Aujourd'hui », « Hier », sinon la date complète. */
fun dayLabel(
    key: String,
    now: Long = System.currentTimeMillis(),
    today: String = com.pressia.AppLanguage.stringOr(R.string.today, "Aujourd'hui"),
    yesterday: String = com.pressia.AppLanguage.stringOr(R.string.yesterday, "Hier"),
    locale: java.util.Locale = com.pressia.AppLanguage.locale()
): String {
    val previousDay = java.util.Calendar.getInstance().apply {
        timeInMillis = now
        add(java.util.Calendar.DAY_OF_YEAR, -1)
    }.timeInMillis
    return when (key) {
        dayKey(now) -> today
        dayKey(previousDay) -> yesterday
        else -> try {
            val p = key.split("-").map { it.toInt() }
            val c = java.util.Calendar.getInstance()
            c.clear(); c.set(p[0], p[1] - 1, p[2])
            DateFormat.getDateInstance(DateFormat.FULL, locale).format(c.time)
        } catch (_: Exception) { key }
    }
}

/** Deux URL d'image désignent-elles la même image (CDN, paramètres de requête, variantes de taille) ? */
fun isSameImage(a: String, b: String): Boolean {
    fun norm(u: String): String {
        var x = u.trim().substringBefore("?")
        if (x.startsWith("//")) x = "https:$x"
        x = x.substringAfter("://").removePrefix("www.")
        var f = x.substringAfterLast('/').lowercase()
        // Variantes de recadrage des CDN : « …__800_800__overflow.jpg », « …__800_800__2083-201.jpg ».
        f = f.replace(Regex("__\\d+_\\d+__[^.]*"), "")
        // Variantes de taille : « …-1024x495.webp », « …_350x230.jpg ».
        f = f.replace(Regex("[-_]\\d{2,4}x\\d{2,4}(?=\\.[a-z0-9]+$)"), "")
        return f
    }
    val na = norm(a); val nb = norm(b)
    return na.isNotBlank() && na == nb
}

/** Élément de liste groupé par jour (en-tête collant façon Press). */
sealed interface StreamItem {
    data class Day(val key: String, val label: String) : StreamItem
    data class Art(val article: ArticleEntity) : StreamItem
}

/** Articles (triés du plus récent au plus ancien) + en-têtes de jour intercalés. */
fun groupByDay(
    articles: List<ArticleEntity>,
    now: Long = System.currentTimeMillis(),
    today: String = com.pressia.AppLanguage.stringOr(R.string.today, "Aujourd'hui"),
    yesterday: String = com.pressia.AppLanguage.stringOr(R.string.yesterday, "Hier"),
    locale: java.util.Locale = com.pressia.AppLanguage.locale()
): List<StreamItem> {
    val out = ArrayList<StreamItem>(articles.size + 8)
    var last: String? = null
    articles.forEach { a ->
        val k = dayKey(a.published)
        if (k != last) { out += StreamItem.Day(k, dayLabel(k, now, today, yesterday, locale)); last = k }
        out += StreamItem.Art(a)
    }
    return out
}

/**
 * Partage affiché autour d'une ancre (ordre d'affichage = du plus récent au plus ancien) :
 * strictement plus récents avant, plus anciens après. L'ancre elle-même est exclue : un
 * « marquer lus les plus récents » ne touche pas l'article sous le doigt. Pur et testé.
 */
fun splitAround(ids: List<String>, anchorId: String): Pair<List<String>, List<String>> {
    val i = ids.indexOfFirst { it == anchorId }
    if (i < 0) return emptyList<String>() to emptyList<String>()
    return ids.take(i) to ids.drop(i + 1)
}

/**
 * Cible du bouton « descendre » : au 1er appui on s'arrête sur la fin des non-lus quand la
 * liste mélange lus et non-lus, au 2e (arrêt déjà atteint ou dépassé) on va tout en bas.
 * L'arrêt est calculé par [centeredStopIndex] : dès qu'on l'a atteint, `firstVisible < stop`
 * devient faux et l'appui suivant file en bas — sans état à mémoriser.
 * [lastUnread] vaut -1 sans non-lu pris en compte (tout en bas direct). Pur et testé.
 */
fun downTarget(firstVisible: Int, lastUnread: Int, last: Int, visibleCount: Int, stopAtUnread: Boolean): Int {
    if (!stopAtUnread || lastUnread < 0) return last
    val stop = centeredStopIndex(lastUnread, visibleCount)
    return if (firstVisible < stop) stop else last
}

/**
 * Pour que le dernier non-lu apparaisse au milieu de l'écran plutôt que collé en haut quand
 * des lus suivent : on vise un premier visible décalé d'un demi-écran avant lui. En fin de
 * liste le défilement bute avant (l'arrêt reste visible en bas) ; sans place devant on
 * retombe à 0 — auquel cas [downTarget] va directement en bas, le non-lu étant déjà visible.
 * Pur et testé.
 */
fun centeredStopIndex(lastUnread: Int, visibleCount: Int): Int =
    (lastUnread - visibleCount / 2).coerceAtLeast(0)

/**
 * Index paresseux du dernier non-lu (favoris et « Read later » compris : ils restent non lus
 * après un marquage de masse), en-têtes de jour ET intercalaires comptés : la LazyColumn
 * ajoute un espace avant chaque en-tête sauf le premier, donc l'index affiché dépasse celui
 * dans [items]. Vaut -1 si aucun. Pur et testé.
 */
fun lastUnreadLazyIndex(items: List<StreamItem>): Int {
    val p = items.indexOfLast { it is StreamItem.Art && it.article.unread }
    if (p < 0) return -1
    val gaps = items.subList(0, p).count { it is StreamItem.Day } -
        if (items.firstOrNull() is StreamItem.Day) 1 else 0
    return p + gaps.coerceAtLeast(0)
}

/**
 * Ce qu'une lecture de liste rend au défilement : ligne mesurée, articles non lus passés et
 * repères de la liste (`source` = le jeu d'articles, clé/décalage du premier élément visible)
 * pour ne réagir qu'à un vrai défilement, pas à une mutation de la liste.
 */
internal data class ScrollScan(
    val linePx: Int,
    val ids: List<String>,
    val source: List<ArticleEntity>? = null,
    val anchorKey: Any? = null,
    val anchorOffset: Int = 0
)

/**
 * Identifiants à marquer après un défilement : les articles devenus non lus au-dessus de la
 * ligne alors que l'ancre a bougé. Si la liste a changé entre-temps (marquage lu, synchro), il
 * faut en plus que l'article ait déjà été non lu dans la version précédente : une insertion, un
 * article remis non lu ou une ligne retirée ne marquent donc rien.
 */
internal fun freshScrollReadIds(
    prev: Set<String>,
    current: Set<String>,
    listChanged: Boolean,
    anchorMoved: Boolean,
    prevUnread: Set<String> = emptySet()
): List<String> {
    if (!anchorMoved) return emptyList()
    return current.filter { it !in prev && (!listChanged || it in prevUnread) }
}

/**
 * Identifiants non lus passés strictement au-dessus de [linePx] : tous ceux placés avant le
 * premier article encore visible, plus les articles visibles dont le bas est au-dessus de la
 * ligne (donc celui qui la chevauche exactement ne l'a pas encore franchie). [visible] porte
 * l'index dans [articles] et le bas en px depuis le haut du viewport. Pur et testé.
 */
internal fun pastLineIds(
    articles: List<ArticleEntity>,
    visible: List<Pair<Int, Int>>,
    linePx: Int
): List<String> {
    if (linePx <= 0 || visible.isEmpty()) return emptyList()
    val firstVisible = visible.minOf { it.first }
    val out = LinkedHashSet<String>()
    for (i in 0 until firstVisible.coerceAtMost(articles.size)) {
        val a = articles[i]
        if (a.unread) out.add(a.id)
    }
    for ((i, bottom) in visible) {
        if (bottom < linePx) {
            val a = articles.getOrNull(i) ?: continue
            if (a.unread) out.add(a.id)
        }
    }
    return out.toList()
}

/** Durée maximale de la remontée animée : au-delà, on se pose tout en haut (voir [animateToTop]). */
private const val TOP_REWIND_MS = 600L

/**
 * Remontée jusqu'en haut.
 *
 * `animateScrollToItem(0)` se comporte mal sur une très longue liste : il avance par étapes en
 * réestimant la hauteur moyenne des lignes, et chaque étape relance l'animation depuis l'arrêt.
 * Sur des centaines d'articles la course durait des dizaines de secondes et finissait « article
 * par article ». Ici la remontée est un défilement continu, à la vitesse maximale que la liste
 * peut composer (environ un écran par image) : la durée de la course dépend du nombre d'images
 * nécessaires pour composer les articles traversés, jamais d'étapes relancées. Elle est de plus
 * bornée dans le temps — passé [TOP_REWIND_MS] on se pose directement tout en haut — pour qu'un
 * appareil lent ne reste pas à défiler pendant vingt secondes.
 */
suspend fun LazyListState.animateToTop() {
    val start = System.currentTimeMillis()
    while (firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0) {
        if (System.currentTimeMillis() - start >= TOP_REWIND_MS) break
        scrollBy(-layoutInfo.viewportSize.height.coerceAtLeast(1).toFloat())
        withFrameNanos { }
    }
    scrollToItem(0)
}

/** Même remontée pour la vue magazine (grille d'articles). */
suspend fun LazyGridState.animateToTop() {
    val start = System.currentTimeMillis()
    while (firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0) {
        if (System.currentTimeMillis() - start >= TOP_REWIND_MS) break
        scrollBy(-layoutInfo.viewportSize.height.coerceAtLeast(1).toFloat())
        withFrameNanos { }
    }
    scrollToItem(0)
}

/**
 * Descente animée jusqu'à [target] (arrêt du bouton « bas ») : même bornage que la remontée,
 * `animateScrollToItem` mettant des dizaines de secondes sur des centaines d'articles. Passé
 * [TOP_REWIND_MS] on se pose directement sur la cible.
 */
suspend fun LazyListState.animateToItem(target: Int) {
    val start = System.currentTimeMillis()
    while (firstVisibleItemIndex < target) {
        if (System.currentTimeMillis() - start >= TOP_REWIND_MS) break
        scrollBy(layoutInfo.viewportSize.height.coerceAtLeast(1).toFloat())
        withFrameNanos { }
    }
    scrollToItem(target)
}

/** Même descente animée pour la vue magazine (grille d'articles). */
suspend fun LazyGridState.animateToItem(target: Int) {
    val start = System.currentTimeMillis()
    while (firstVisibleItemIndex < target) {
        if (System.currentTimeMillis() - start >= TOP_REWIND_MS) break
        scrollBy(layoutInfo.viewportSize.height.coerceAtLeast(1).toFloat())
        withFrameNanos { }
    }
    scrollToItem(target)
}

/** Attente d'une page de plus quand on descend au bas de la liste (voir [LazyListState.scrollToEnd]). */
private const val SCROLL_END_PAGE_WAIT_MS = 3000L

/**
 * Descente jusqu'au dernier article du périmètre, et pas seulement de la page chargée.
 *
 * La liste est paginée : se poser sur le dernier élément fait demander la page suivante
 * (`EndReachedEffect` → `loadMoreStream`). On attend donc que la liste grandisse et on
 * recommence ; sans croissance dans le délai, c'est la fin du périmètre (ou aucune page à
 * demander, `onEndReached` absent) et l'arrêt est bon. Chaque étape passe par [animateToItem],
 * même descente animée bornée que la remontée ([animateToTop]).
 */
suspend fun LazyListState.scrollToEnd() {
    while (true) {
        val n = layoutInfo.totalItemsCount
        if (n <= 0) return
        animateToItem(n - 1)
        // La page suivante arrive par Room, à la composition suivante.
        val grew = withTimeoutOrNull(SCROLL_END_PAGE_WAIT_MS) {
            snapshotFlow { layoutInfo.totalItemsCount }.first { it > n }
        }
        if (grew == null) return
    }
}

/** Même descente pour la vue magazine (grille d'articles). */
suspend fun LazyGridState.scrollToEnd() {
    while (true) {
        val n = layoutInfo.totalItemsCount
        if (n <= 0) return
        animateToItem(n - 1)
        val grew = withTimeoutOrNull(SCROLL_END_PAGE_WAIT_MS) {
            snapshotFlow { layoutInfo.totalItemsCount }.first { it > n }
        }
        if (grew == null) return
    }
}

/**
 * Charge les pages nécessaires pour connaître le plus ancien non lu du **périmètre**, et pas
 * seulement de la page déjà lue de la base : tant que le périmètre contient un non-lu plus
 * ancien que le dernier article chargé, la page suivante est demandée et l'on attend que la
 * liste grandisse (sans croissance dans le délai : fin du périmètre). [hasUnreadOlder] interroge
 * la base, seule à savoir ce que la liste n'a pas encore chargé ; `null` (écran Recherche, dont
 * les résultats n'ont pas de périmètre de flux) laisse l'arrêt sur les articles chargés.
 */
private suspend fun loadUntilReadBoundary(
    loadedCount: () -> Int,
    oldestLoaded: () -> ArticleEntity?,
    hasUnreadOlder: (suspend (ArticleEntity) -> Boolean)?,
    requestPage: () -> Unit
) {
    if (hasUnreadOlder == null) return
    while (true) {
        val oldest = oldestLoaded() ?: return
        if (!hasUnreadOlder(oldest)) return
        val n = loadedCount()
        requestPage()
        val grew = withTimeoutOrNull(SCROLL_END_PAGE_WAIT_MS) {
            snapshotFlow(loadedCount).first { it > n }
        }
        if (grew == null) return
    }
}

/** Nom d'origine lisible : « https://www.lemonde.fr/rss/une.xml » → « lemonde.fr ». */
fun prettyFeedTitle(title: String?): String {
    if (title.isNullOrBlank()) return ""
    val t = title.trim()
    return try {
        val host = java.net.URI(t).host
        if (host != null) host.removePrefix("www.") else t
    } catch (_: Exception) { t }
}

/**
 * Icône du drawer pour chaque menu, réaffichée à gauche du titre de la vue.
 * « Tous les articles » et les dossiers n'en ont pas (titre seul) ; un flux précis garde
 * uniquement son favicon ([FeedAvatar], géré par chaque écran).
 */
fun drawerIconFor(route: String): ImageVector? = when (route) {
    "home" -> Icons.Filled.Home
    "starred" -> Icons.Filled.Star
    "dedup" -> Icons.Filled.ContentCopy
    "search" -> Icons.Filled.Search
    "rules" -> Icons.Filled.Rule
    "stats" -> Icons.Filled.BarChart
    "settings" -> Icons.Filled.Settings
    "login" -> Icons.Filled.AccountCircle
    "backup" -> Icons.Filled.Save
    "about" -> Icons.Filled.Info
    "changelog" -> Icons.Filled.History
    else -> null
}

/** Titre de vue : icône du menu à gauche, libellé elliptique. */
@Composable
fun ViewTitle(icon: ImageVector?, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 19.sp)
    }
}

/**
 * Hauteur visible du bandeau de synchro (visuel de la snackbar, hors padding) : les boutons
 * haut/bas flottants s'en servent pour se soulever juste au-dessus quand il est affiché.
 * Nourri par le slot du SnackbarHost lui-même (`onSizeChanged` dans MainActivity) : 0 quand
 * masqué (réinitialisé à la fermeture, le slot démonté ne mesurant plus rien).
 */
val LocalBannerLift = compositionLocalOf { 0.dp }

/** Deux petits boutons en surimpression, en bas au centre : haut / bas de liste. */
@Composable
fun ScrollJumpOverlay(onTop: () -> Unit, onBottom: () -> Unit, modifier: Modifier = Modifier) {
    // Le bandeau applicatif recouvre le bas de l'écran : les boutons glissent juste
    // au-dessus quand il est visible (8 dp au-dessus du visuel : 12 de marge basse du
    // slot + 8 de respiration), animés pour suivre en douceur.
    val lift = LocalBannerLift.current
    val pad by animateDpAsState(if (lift > 0.dp) lift + 20.dp else 16.dp, label = "jump-lift")
    Row(
        modifier.fillMaxWidth().padding(bottom = pad),
        horizontalArrangement = Arrangement.Center
    ) {
        Surface(shadowElevation = 4.dp, shape = CircleShape) {
            Row {
                IconButton(onTop, Modifier.size(40.dp)) {
                    Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.ui_remonter_en_haut))
                }
                IconButton(onBottom, Modifier.size(40.dp)) {
                    Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.ui_descendre_en_bas))
                }
            }
        }
    }
}

/** Gabarit commun de tous les ascenseurs : 3 dp de large, à 1,5 dp du bord de l'écran. */
internal val ScrollBarWidth = 3.dp
internal val ScrollBarInset = 1.5.dp

/**
 * Curseur de position pour une colonne défilante : même dessin que [ScrollBar] (les deux familles
 * d'indicateurs n'en font plus qu'une). Hauteur de fenêtre relevée à la composition ; l'état de
 * défilement est lu en phase de dessin, donc un défilement ne recompose pas la page.
 */
@Composable
fun ColumnPositionIndicator(
    state: ScrollState,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color? = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
) {
    BoxWithConstraints(modifier.width(ScrollBarWidth).padding(vertical = 8.dp)) {
        val viewportPx = with(LocalDensity.current) { maxHeight.toPx() }.coerceAtLeast(1f)
        ScrollBar(
            fraction = { viewportPx / (viewportPx + state.maxValue.coerceAtLeast(0)) },
            progress = { if (state.maxValue <= 0) 0f else state.value.toFloat() / state.maxValue },
            modifier = Modifier.fillMaxSize(),
            color = color,
            track = track
        )
    }
}

/**
 * Part visible d'une liste **en pixels** : compter les éléments visibles ne voit pas le dernier
 * élément à demi coupé, et une page dont tous les éléments commencent à l'écran (page Règles de
 * six cartes, la dernière rognée) se croyait entièrement visible, sans ascenseur du tout. La
 * hauteur d'un élément non composé est estimée par la moyenne des visibles.
 */
internal fun scrollBarFractionPx(itemSizes: List<Int>, totalItems: Int, viewport: Int): Float {
    if (itemSizes.isEmpty() || totalItems <= 0 || viewport <= 0) return 0f
    val content = itemSizes.average() * totalItems
    return if (content <= 0.0) 0f else (viewport / content).toFloat().coerceIn(0f, 1f)
}

/** Avancement du premier élément visible, pour la position du curseur (0..1). */
internal fun scrollBarProgress(
    firstIndex: Int, firstOffset: Int, firstSize: Int, totalItems: Int, visibleItems: Int
): Float {
    if (visibleItems <= 0 || totalItems <= visibleItems) return 0f
    val inside = if (firstSize > 0) (firstOffset.toFloat() / firstSize).coerceIn(0f, 1f) else 0f
    return ((firstIndex + inside) / (totalItems - visibleItems).coerceAtLeast(1)).coerceIn(0f, 1f)
}

/** Curseur de position pour une [LazyColumn] : part visible et avancement du premier élément. */
@Composable
fun LazyListPositionIndicator(
    state: LazyListState,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color? = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
) {
    ScrollBar(
        fraction = {
            state.layoutInfo.let {
                scrollBarFractionPx(
                    it.visibleItemsInfo.map { item -> item.size },
                    it.totalItemsCount, it.viewportSize.height
                )
            }
        },
        progress = {
            state.layoutInfo.let { info ->
                val first = info.visibleItemsInfo.firstOrNull()
                if (first == null) 0f else scrollBarProgress(
                    state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset,
                    first.size, info.totalItemsCount, info.visibleItemsInfo.size
                )
            }
        },
        modifier = modifier.width(ScrollBarWidth).padding(vertical = 8.dp),
        color = color,
        track = track
    )
}

/** Curseur de position pour une grille magazine : même calcul, sur la hauteur du premier élément. */
@Composable
fun LazyGridPositionIndicator(state: LazyGridState, modifier: Modifier = Modifier) {
    ScrollBar(
        fraction = {
            state.layoutInfo.let {
                scrollBarFractionPx(
                    it.visibleItemsInfo.map { item -> item.size.height },
                    it.totalItemsCount, it.viewportSize.height
                )
            }
        },
        progress = {
            state.layoutInfo.let { info ->
                val first = info.visibleItemsInfo.firstOrNull()
                if (first == null) 0f else scrollBarProgress(
                    state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset,
                    first.size.height, info.totalItemsCount, info.visibleItemsInfo.size
                )
            }
        },
        modifier = modifier.width(ScrollBarWidth).padding(vertical = 8.dp),
        color = MaterialTheme.colorScheme.primary,
        track = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
    )
}

/**
 * Signale l'approche du bas de la liste ([onEnd]) : l'écran Recherche charge alors la page
 * suivante. Rien quand [onEnd] est nul (listes complètes, aucun appel superflu).
 */
@Composable
private fun EndReachedEffect(lastVisibleIndex: () -> Int, total: Int, onEnd: (() -> Unit)?) {
    if (onEnd == null) return
    LaunchedEffect(total) {
        snapshotFlow(lastVisibleIndex).collect { last ->
            if (total > 0 && last >= total - 4) onEnd()
        }
    }
}

/**
 * Marque lus les articles non lus qui dépassent le seuil situé à environ un article du haut.
 * Toute variation de la position les signale, y compris l'élan d'un glissement et la dernière
 * image avant l'arrêt : l'ancienne session liée au geste en ratait une partie dès que le doigt
 * se levait. Les boutons haut/bas suspendent ce suivi ([enabled] à faux) le temps de leur
 * déplacement, pour ne rien marquer sur un saut. Les envois sont regroupés par 120 ms et le
 * reliquat part à la sortie.
 */
@Composable
private fun AutoReadOnScroll(
    enabled: Boolean,
    scan: (Int) -> ScrollScan?,
    onMark: (List<String>) -> Unit
) {
    var linePx by remember { mutableIntStateOf(0) }
    val scanNow by rememberUpdatedState(scan)
    val markNow by rememberUpdatedState(onMark)
    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        var initialized = false
        var prev = emptySet<String>()
        var prevSource: List<ArticleEntity>? = null
        var prevAnchorKey: Any? = null
        var prevAnchorOffset = 0
        val pending = LinkedHashSet<String>()
        var flush: Job? = null
        try {
            kotlinx.coroutines.coroutineScope {
                snapshotFlow { scanNow(linePx) }.collect { res ->
                    if (res == null) return@collect
                    if (linePx == 0 && res.linePx > 0) linePx = res.linePx
                    val current = res.ids.toHashSet()
                    // Première image (ouverture, réactivation) : simple prise de repère, les
                    // articles déjà au-dessus du seuil ne sont pas marqués rétroactivement.
                    if (!initialized) {
                        initialized = true
                        prev = current
                        prevSource = res.source
                        prevAnchorKey = res.anchorKey
                        prevAnchorOffset = res.anchorOffset
                        return@collect
                    }
                    val listChanged = res.source !== prevSource
                    val anchorMoved = res.anchorKey != prevAnchorKey || res.anchorOffset != prevAnchorOffset
                    val prevUnread = if (listChanged && anchorMoved) {
                        prevSource?.filter { it.unread }?.mapTo(HashSet()) { it.id }.orEmpty()
                    } else emptySet()
                    val fresh = freshScrollReadIds(prev, current, listChanged, anchorMoved, prevUnread)
                    if (fresh.isNotEmpty()) {
                        pending += fresh
                        if (flush == null || !flush!!.isActive) {
                            flush = launch {
                                delay(120)
                                val batch = pending.toList()
                                pending.clear()
                                if (batch.isNotEmpty()) markNow(batch)
                            }
                        }
                    }
                    prev = current
                    prevSource = res.source
                    prevAnchorKey = res.anchorKey
                    prevAnchorOffset = res.anchorOffset
                }
            }
        } finally {
            if (pending.isNotEmpty()) markNow(pending.toList())
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ArticleList(
    articles: List<ArticleEntity>,
    mode: String,
    onOpen: (ArticleEntity) -> Unit,
    vm: PressVM,
    showSource: Boolean = true,
    /**
     * Arrêt à la fin des non-lus au 1er appui sur « bas » (voir [downTarget]). Faux pour les
     * Favoris et le tableau « Read later », qui vont toujours tout en bas directement.
     */
    stopAtUnread: Boolean = true,
    /**
     * Reste-t-il un non-lu plus ancien que cet article dans le périmètre ? Fourni par l'écran
     * (`PressVM.hasUnreadOlder` pour un flux, rien pour les résultats de recherche) : le bouton
     * « descendre » charge les pages tant que c'est vrai, afin de viser le plus ancien non lu du
     * flux entier et pas seulement de la page déjà lue de la base.
     */
    hasUnreadOlder: (suspend (ArticleEntity) -> Boolean)? = null,
    /** Ouvre la recherche sur le flux d'un article (action « Recherche », menu d'appui long). */
    onSearch: ((ArticleEntity) -> Unit)? = null,
    /**
     * Appelé quand le défilement approche du dernier article : l'écran Recherche s'en sert pour
     * charger la page suivante (voir [PressVM.loadMoreSearch]).
     */
    onEndReached: (() -> Unit)? = null
) {
    val trailing by vm.trailingAction.collectAsState()
    // Page suivante, relue à chaque recomposition : la lambda porte la taille de la liste
    // affichée, or la descente en charge plusieurs à la suite (voir loadUntilReadBoundary).
    val endReachedNow by rememberUpdatedState(onEndReached)
    val swipe by vm.swipeAction.collectAsState()
    val swipeRight by vm.swipeRightAction.collectAsState()
    val tapFaviconRead by vm.tapFaviconRead.collectAsState()
    val titleSp by vm.titleFont.collectAsState()
    val dateSp by vm.dateFont.collectAsState()
    val compactThreeLines by vm.compactThreeLines.collectAsState()
    val readOnScroll by vm.readOnScroll.collectAsState()
    val feeds = remember(vm.subs) { vm.subs.associateBy { it.id } }
    val articleIndexById = remember(articles) { articles.withIndex().associate { (i, a) -> a.id to i } }
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val sendScope = rememberCoroutineScope()
    // Article sous le doigt (appui long) : le menu « plus récents/anciens » s'ouvre.
    var menuFor by remember { mutableStateOf<ArticleEntity?>(null) }
    // Flux dont le dialogue « Informations du flux » est ouvert (menu d'appui long).
    var infoFor by remember { mutableStateOf<ArticleEntity?>(null) }
    // Point d'appui en px overlay, observé passivement (ne consomme rien : clic, appui long
    // et balayage gardent leur arbitrage). Écrit hors composition, converti à l'ouverture.
    var pressPx by remember { mutableStateOf(Offset.Zero) }
    var menuAt by remember { mutableStateOf(DpOffset.Unspecified) }
    val row: @Composable (ArticleEntity) -> Unit = { a ->
        val star = vm.starState(a)
        ArticleRow(a.copy(starred = star), mode, trailing, tapFaviconRead, titleSp, dateSp, feeds,
            { onOpen(a) }, { vm.setRead(a.id, !a.unread) }, { vm.setStar(a.id, !star) },
            showSource = showSource,
            onInstapaper = { sendScope.launch { vm.sendOrAskInstapaper(a) { toast(ctx, it) } } },
            onSearch = { onSearch?.invoke(a) },
            swipe = swipe, swipeRight = swipeRight,
            onLongPress = {
                menuFor = a
                menuAt = with(density) { DpOffset(pressPx.x.toDp(), pressPx.y.toDp()) }
            },
            isHighlighted = a.highlighted || menuFor?.id == a.id,
            compactThreeLines = compactThreeLines)
    }
    if (mode == "magazine") {
        val gridState = rememberLazyGridState()
        val scope = rememberCoroutineScope()
        // Vrai pendant un saut programmé (boutons haut/bas) : ces déplacements ne marquent rien.
        var autoReadPaused by remember { mutableStateOf(false) }
        EndReachedEffect(
            { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 },
            articles.size, onEndReached
        )
        // Position du dernier non-lu (la grille n'a pas d'en-têtes : index direct).
        val unreadStopPos = remember(articles, stopAtUnread) {
            if (stopAtUnread) articles.indexOfLast { it.unread } else -1
        }
        // Valeurs vivantes : la descente charge des pages, donc la liste et l'arrêt changent
        // pendant l'action — la lambda du bouton, elle, garde la composition qui l'a créée.
        val articlesNow by rememberUpdatedState(articles)
        val unreadStopNow by rememberUpdatedState(unreadStopPos)
        Box(
            Modifier.fillMaxSize()
                // Point d'appui du futur appui long : observé sans consommer, pour ancrer
                // le menu sous le doigt (voir `menuAt`). Le haut sert au même calcul.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        pressPx = awaitFirstDown(requireUnconsumed = false).position
                    }
                }
        ) {
            LazyVerticalGrid(
                GridCells.Adaptive(280.dp), contentPadding = PaddingValues(4.dp),
                state = gridState,
                // Remplit l'écran même si peu d'articles : la zone vide sous le dernier
                // reste ainsi couverte par la grille, et le tirage vers le bas y est capté
                // (sinon le geste ne touche rien et le PullToRefreshBox ne le voit pas).
                modifier = Modifier.fillMaxSize()
            ) {
                items(articles, key = { it.id }) { a -> row(a) }
            }
            AutoReadOnScroll(
                enabled = readOnScroll && !autoReadPaused,
                scan = { linePx ->
                    val vis = gridState.layoutInfo.visibleItemsInfo.mapNotNull { item ->
                        if (item.index !in articles.indices) null
                        else Triple(item.index, item.offset.y + item.size.height, item.size.height)
                    }
                    if (vis.isEmpty()) null else {
                        val line = if (linePx > 0) linePx else vis.minBy { it.first }.third
                        val anchor = gridState.layoutInfo.visibleItemsInfo.minByOrNull { it.index }
                        ScrollScan(
                            line, pastLineIds(articles, vis.map { it.first to it.second }, line),
                            source = articles,
                            anchorKey = anchor?.key,
                            anchorOffset = anchor?.offset?.y ?: 0
                        )
                    }
                },
                onMark = { vm.markScrolledRead(it) }
            )
            if (articles.size > 3) {
                ScrollJumpOverlay(
                    onTop = {
                        scope.launch {
                            autoReadPaused = true
                            try { gridState.animateToTop() } finally { delay(120); autoReadPaused = false }
                        }
                    },
                    onBottom = {
                        scope.launch {
                            autoReadPaused = true
                            try {
                                // Le plus ancien non lu du flux entier : les pages qui peuvent en
                                // contenir un sont chargées avant de calculer l'arrêt.
                                if (stopAtUnread) loadUntilReadBoundary(
                                    { articlesNow.size },
                                    { articlesNow.lastOrNull() },
                                    hasUnreadOlder,
                                    { endReachedNow?.invoke() }
                                )
                                val info = gridState.layoutInfo
                                val last = (info.totalItemsCount - 1).coerceAtLeast(0)
                                val target = downTarget(
                                    gridState.firstVisibleItemIndex, unreadStopNow, last,
                                    info.visibleItemsInfo.size, stopAtUnread
                                )
                                // L'arrêt sur le dernier non-lu est la fin du flux quand rien de lu ne
                                // suit : on va alors jusqu'au dernier article du périmètre, en
                                // chargeant les pages (voir scrollToEnd), pas jusqu'à celle chargée.
                                val toEnd = target >= last || unreadStopNow < 0 || unreadStopNow >= last
                                if (toEnd && onEndReached != null) gridState.scrollToEnd()
                                else gridState.animateToItem(target)
                            } finally {
                                delay(120)
                                autoReadPaused = false
                            }
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
            LazyGridPositionIndicator(
                gridState,
                Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = ScrollBarInset)
            )
            ArticleLongPressMenu(articles, menuFor, menuAt, { gridState.layoutInfo.viewportSize }, vm, onSearch, { infoFor = it }) { menuFor = null }
        }
    } else {
        val now = remember(articles) { System.currentTimeMillis() }
        val todayLabel = stringResource(R.string.today)
        val yesterdayLabel = stringResource(R.string.yesterday)
        val appLocale = com.pressia.AppLanguage.locale()
        val grouped = remember(articles, now, todayLabel, yesterdayLabel, appLocale) {
            groupByDay(articles, now, todayLabel, yesterdayLabel, appLocale)
        }
        val listState = rememberLazyListState()
        val scope = rememberCoroutineScope()
        // Vrai pendant un saut programmé (boutons haut/bas) : ces déplacements ne marquent rien.
        var autoReadPaused by remember { mutableStateOf(false) }
        EndReachedEffect(
            { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 },
            grouped.size, onEndReached
        )
        // Position du dernier non-lu, en-têtes de jour ET intercalaires inclus (voir
        // lastUnreadLazyIndex).
        val unreadStopPos = remember(grouped, stopAtUnread) {
            if (stopAtUnread) lastUnreadLazyIndex(grouped) else -1
        }
        // Valeurs vivantes (voir la branche magazine).
        val articlesNow by rememberUpdatedState(articles)
        val unreadStopNow by rememberUpdatedState(unreadStopPos)
        Box(
            Modifier.fillMaxSize()
                // Point d'appui du futur appui long (voir la branche magazine).
                .pointerInput(Unit) {
                    awaitEachGesture {
                        pressPx = awaitFirstDown(requireUnconsumed = false).position
                    }
                }
        ) {
            LazyColumn(
                state = listState,
                // Remplit l'écran même si peu d'articles : la zone vide sous le dernier
                // reste couverte par la liste, et le tirage vers le bas y est capté.
                modifier = Modifier.fillMaxSize().testTag("articleList"),
                // Les boutons haut/bas flottent en bas au centre : en vues liste et compacte, un
                // espace sous le dernier article l'empêche d'être masqué par eux.
                contentPadding = PaddingValues(
                    bottom = if (mode == "list" || mode == "compact") 72.dp else 0.dp
                )
            ) {
                grouped.forEachIndexed { i, si ->
                    when (si) {
                        is StreamItem.Day -> {
                            // Respiration entre le dernier article et le jour suivant. L'écart est un
                            // élément de la liste et non un padding de l'en-tête : celui-ci est collant,
                            // un padding haut laisserait un trou au-dessus de lui quand il se colle.
                            if (i > 0) item(key = "gap-${si.key}") { Spacer(Modifier.height(8.dp)) }
                            stickyHeader(key = "day-${si.key}") { DayHeader(si.label) }
                        }
                        is StreamItem.Art -> item(key = "art-${si.article.id}") { row(si.article) }
                    }
                }
            }
            AutoReadOnScroll(
                enabled = readOnScroll && !autoReadPaused,
                scan = { linePx ->
                    val vis = listState.layoutInfo.visibleItemsInfo.mapNotNull { item ->
                        val key = item.key as? String ?: return@mapNotNull null
                        if (!key.startsWith("art-")) return@mapNotNull null
                        val idx = articleIndexById[key.removePrefix("art-")] ?: return@mapNotNull null
                        Triple(idx, item.offset + item.size, item.size)
                    }
                    if (vis.isEmpty()) null else {
                        val line = if (linePx > 0) linePx else vis.minBy { it.first }.third
                        val anchor = listState.layoutInfo.visibleItemsInfo.firstOrNull()
                        ScrollScan(
                            line, pastLineIds(articles, vis.map { it.first to it.second }, line),
                            source = articles,
                            anchorKey = anchor?.key,
                            anchorOffset = anchor?.offset ?: 0
                        )
                    }
                },
                onMark = { vm.markScrolledRead(it) }
            )
            if (articles.size > 3) {
                ScrollJumpOverlay(
                    onTop = {
                        scope.launch {
                            autoReadPaused = true
                            try { listState.animateToTop() } finally { delay(120); autoReadPaused = false }
                        }
                    },
                    onBottom = {
                        scope.launch {
                            autoReadPaused = true
                            try {
                                // Voir la branche magazine : pages chargées jusqu'à connaître le plus
                                // ancien non lu du périmètre.
                                if (stopAtUnread) loadUntilReadBoundary(
                                    { articlesNow.size },
                                    { articlesNow.lastOrNull() },
                                    hasUnreadOlder,
                                    { endReachedNow?.invoke() }
                                )
                                val info = listState.layoutInfo
                                val last = (info.totalItemsCount - 1).coerceAtLeast(0)
                                val target = downTarget(
                                    listState.firstVisibleItemIndex, unreadStopNow, last,
                                    info.visibleItemsInfo.size, stopAtUnread
                                )
                                // L'arrêt sur le dernier non-lu est la fin du flux quand rien de lu ne
                                // suit : on va alors jusqu'au dernier article du périmètre, en
                                // chargeant les pages (voir scrollToEnd), pas jusqu'à celle chargée.
                                val toEnd = target >= last || unreadStopNow < 0 || unreadStopNow >= last
                                if (toEnd && onEndReached != null) listState.scrollToEnd()
                                else listState.animateToItem(target)
                            } finally {
                                delay(120)
                                autoReadPaused = false
                            }
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
            LazyListPositionIndicator(
                listState,
                Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = ScrollBarInset)
            )
            ArticleLongPressMenu(articles, menuFor, menuAt, { listState.layoutInfo.viewportSize }, vm, onSearch, { infoFor = it }) { menuFor = null }
        }
    }
    infoFor?.let { a -> FeedInfoDialog(vm, a.feedId, a.feedTitle, onDismiss = { infoFor = null }) }
}

/** Hauteur estimée du menu d'appui long (3 options d'une ligne, compte en tête compris) : sert à
 * le basculer au-dessus du doigt en bas de liste. Bornée à l'écran dans tous les cas. */
private val MENU_EST_H = 200.dp
/** Largeur estimée du menu (libellés complets + compteurs) : sert à le décaler à gauche
 * quand il dépasserait du bord droit — le texte reste entier, le menu ne commence juste
 * pas exactement au point d'appui. */
private val MENU_EST_W = 330.dp

/**
 * Menu d'appui long sur un article : « marquer lus les plus récents / plus anciens »
 * (ordre d'affichage, ancre exclue). Ne touche jamais les favoris ni le « Read later »
 * (voir `starState`), comme le « tout marquer lu ». Dessiné en surimpression explicite
 * (pas de Popup : son positionnement propre plaçait le menu ~300 px trop haut) : bord haut
 * juste sous le point d'appui ([at], coords overlay), au-dessus du doigt en bas de liste.
 * Le balayage reste prioritaire sur le geste.
 */
@Composable
private fun BoxScope.ArticleLongPressMenu(
    articles: List<ArticleEntity>,
    anchor: ArticleEntity?,
    at: DpOffset,
    // Lu **seulement** quand le menu s'ouvre : passé en valeur, `layoutInfo` abonnait la
    // composition d'`ArticleList` à chaque mesure et refaisait la liste à chaque pixel défilé.
    viewport: () -> IntSize,
    vm: PressVM,
    onSearch: ((ArticleEntity) -> Unit)?,
    onFeedInfo: (ArticleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val article = anchor ?: return
    if (at == DpOffset.Unspecified) return
    val viewportPx = viewport()
    val density = LocalDensity.current
    val ids = remember(articles) { articles.map { it.id } }
    val (newerIds, olderIds) = remember(ids, article.id) { splitAround(ids, article.id) }
    // Non-lus seuls, jamais les favoris/read later : l'ancre et les exclus restent non lus.
    val newer = remember(articles, newerIds) {
        val byId = articles.associateBy { it.id }
        newerIds.mapNotNull { byId[it] }.filter { it.unread && !vm.starState(it) }.map { it.id }
    }
    val older = remember(articles, olderIds) {
        val byId = articles.associateBy { it.id }
        olderIds.mapNotNull { byId[it] }.filter { it.unread && !vm.starState(it) }.map { it.id }
    }
    fun send(sel: List<String>) {
        onDismiss()
        if (sel.isEmpty()) return
        // `markIdsRead` propose l'annulation (bouton « Annuler ») : pas de toast en double.
        vm.markIdsRead(sel)
    }
    val (vpW, vpH) = with(density) { viewportPx.width.toDp() to viewportPx.height.toDp() }
    val below = at.y + 8.dp + MENU_EST_H <= vpH
    // Abscisse : au point d'appui, sauf si le menu (texte complet) dépasserait à droite —
    // il se décale alors à gauche pour rester entier et visible.
    val xDp = at.x.coerceIn(8.dp, (vpW - 8.dp - MENU_EST_W).coerceAtLeast(8.dp))
    // Ordonnée : bord haut juste sous le doigt, ou juste au-dessus en bas de liste
    // (au plus près du point d'appui).
    val yDp = if (below) at.y + 8.dp else (at.y - 8.dp - MENU_EST_H).coerceAtLeast(0.dp)
    // Largeur adaptée au contenu (bornée à l'écran), pas étirée jusqu'au bord.
    val maxWDp = (vpW - 8.dp - xDp).coerceAtLeast(200.dp)
    val xPx = with(density) { xDp.toPx() }
    val yPx = with(density) { yDp.toPx() }
    androidx.activity.compose.BackHandler(enabled = true, onBack = onDismiss)
    // Fond qui ferme au toucher, puis carte placée au pixel près (coords overlay).
    Box(
        Modifier.fillMaxSize().clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onDismiss
        )
    ) {
        Surface(
            modifier = Modifier.offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                .widthIn(max = maxWDp),
            shape = MaterialTheme.shapes.extraSmall,
            // Fond neutre (pas de teinte dominante) + ombre portée.
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp
        ) {
            Column(
                Modifier.width(IntrinsicSize.Max).padding(vertical = 8.dp)
            ) {
                // Compte du flux en tête du menu, quand la précision apprend quelque chose
                // (plusieurs comptes, ou compte + flux locaux) : voir `showFeedAccount`.
                if (com.pressia.data.showFeedAccount(vm.accounts, vm.localFeeds)) {
                    val provider = vm.subs.firstOrNull { it.id == article.feedId }?.provider
                    Text(
                        com.pressia.data.feedAccountLabel(provider, vm.accounts),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                MenuRow(stringResource(R.string.menu_search), true, Icons.Filled.Search) { onDismiss(); onSearch?.invoke(article) }
                MenuRow(stringResource(R.string.ui_informations_du_flux), true, Icons.Filled.Info) { onDismiss(); onFeedInfo(article) }
                MenuRow(stringResource(R.string.menu_mark_read_newer, newer.size), newer.isNotEmpty(), Icons.Filled.KeyboardArrowUp) { send(newer) }
                MenuRow(stringResource(R.string.menu_mark_read_older, older.size), older.isNotEmpty(), Icons.Filled.KeyboardArrowDown) { send(older) }
            }
        }
    }
}

/** Ligne du menu d'appui long, au gabarit des options Material (48 dp, une seule ligne) :
 * icône discrète puis libellé. La colonne impose `IntrinsicSize.Max` : les lignes restent pleine
 * largeur cliquable sans étirer la carte (un `fillMaxWidth` seul dans une colonne enveloppante
 * prendrait toute la largeur max). */
@Composable
private fun MenuRow(
    label: String,
    enabled: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Box(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .alpha(if (enabled) 1f else 0.38f),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                icon, null,
                Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(12.dp))
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** Séparateur de jour collant en tête de groupe. */
@Composable
private fun DayHeader(label: String) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Text(
            label, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}

/** Partage système d'un article (comme Press). */
fun shareArticle(ctx: android.content.Context, a: ArticleEntity) {
    val t = cleanTitle(a.title).ifBlank { ctx.getString(R.string.untitled) }
    val i = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, t)
        putExtra(Intent.EXTRA_TEXT, "$t\n${a.url}")
    }
    ctx.startActivity(Intent.createChooser(i, ctx.getString(R.string.share_article)))
}

/**
 * Bus de toasts applicatifs : la position du toast système est imposée par Android
 * (setGravity sans effet depuis l'API 30), donc toast() affiche un bandeau maison
 * remonté au-dessus du snackbar, consommé par MainActivity.
 */
object ToastBus {
    private var nextId = 0L
    var current by mutableStateOf<Pair<Long, String>?>(null)
        private set
    fun post(msg: String) {
        nextId++
        current = nextId to msg
    }
    fun clear(id: Long) {
        if (current?.first == id) current = null
    }
}

/** Petit toast applicatif, remonté au-dessus du bandeau (voir ToastBus). */
fun toast(ctx: android.content.Context, msg: String) {
    ToastBus.post(msg)
}

/**
 * Échelle d'animation système (0 = animations coupées : option développeur, accessibilité ou
 * économie d'énergie). Les animations Compose se figent alors (une rotation à 360° retombe à
 * 0°) : l'indicateur de synchronisation doit avoir un repli qui n'en dépend pas.
 */
private fun animatorScale(ctx: Context): Float = runCatching {
    android.provider.Settings.Global.getFloat(
        ctx.contentResolver,
        android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f
    )
}.getOrDefault(1f)

/**
 * Bouton de synchronisation : l'icône pivote tant qu'une synchronisation a lieu
 * (manuelle, démarrage, favicons) — l'app ne synchronise que lorsqu'elle est ouverte.
 * Animations coupées : pulsation manuelle (`delay`, insensible à l'échelle) au lieu
 * de la rotation.
 */
@Composable
fun SyncButton(vm: PressVM, description: String = stringResource(R.string.desc_refresh), onClick: () -> Unit = { vm.sync() }) {
    IconButton(onClick) {
        if (vm.syncing) {
            val ctx = LocalContext.current
            if (remember { animatorScale(ctx) } > 0f) {
                val angle by rememberInfiniteTransition(label = "sync").animateFloat(
                    initialValue = 0f, targetValue = 360f,
                    animationSpec = infiniteRepeatable(tween(1000, easing = LinearEasing)),
                    label = "spin"
                )
                Icon(Icons.Filled.Refresh, description, Modifier.graphicsLayer { rotationZ = angle })
            } else {
                // Pas d'API d'animation : on tourne par pas (recomposition pilotée par `delay`,
                // insensible à l'échelle), même vitesse qu'en mode animé (~1 tour/s).
                var angle by remember { mutableFloatStateOf(0f) }
                LaunchedEffect(Unit) {
                    while (true) {
                        kotlinx.coroutines.delay(40)
                        angle = (angle + 15f) % 360f
                    }
                }
                Icon(Icons.Filled.Refresh, description, Modifier.graphicsLayer { rotationZ = angle })
            }
        } else {
            Icon(Icons.Filled.Refresh, description)
        }
    }
}

/**
 * Curseur de défilement vertical — Compose n'en dessine pas. [fraction] est la part visible du
 * contenu, [progress] son avancement (0..1). Les deux sont lus dans la phase de dessin : un
 * défilement ne recompose pas la page. [track] null = pas de piste (indicateur discret).
 */
@Composable
internal fun ScrollBar(
    fraction: () -> Float,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color,
    minThumb: Dp = 36.dp,
    track: Color? = null
) {
    Canvas(modifier) {
        val f = fraction()
        if (f <= 0f || f >= 1f) return@Canvas
        val radius = size.width / 2f
        val round = androidx.compose.ui.geometry.CornerRadius(radius, radius)
        track?.let { drawRoundRect(color = it, size = size, cornerRadius = round) }
        val thumb = (size.height * f)
            .coerceIn(minThumb.toPx().coerceAtMost(size.height), size.height)
        val y = (size.height - thumb) * progress().coerceIn(0f, 1f)
        drawRoundRect(
            color = color,
            topLeft = Offset(0f, y),
            size = androidx.compose.ui.geometry.Size(size.width, thumb),
            cornerRadius = round
        )
    }
}

/**
 * Barre de chargement de synchronisation : un trait de 3 dp, en surimpression sous la barre
 * d'état. Animations coupées : balayage maison (la version M3 démarre en retrait du bord et avance
 * par à-coups) — un segment qui part du bord gauche et grandit en continu, sans API d'animation.
 */
@Composable
fun SyncProgress() {
    val ctx = LocalContext.current
    if (remember { animatorScale(ctx) } > 0f) {
        LinearProgressIndicator(Modifier.fillMaxWidth().height(3.dp))
    } else {
        var f by remember { mutableFloatStateOf(0f) }
        LaunchedEffect(Unit) {
            while (true) {
                kotlinx.coroutines.delay(60)
                f = if (f >= 1f) 0f else f + 0.04f
            }
        }
        Box(
            Modifier.fillMaxWidth().height(3.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        ) {
            Box(
                Modifier.fillMaxHeight().fillMaxWidth(f)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

/**
 * Icône « ajouter un flux » : le logo RSS et un « + » dans le coin, pour la distinguer d'une
 * simple actualisation. [description] est nulle quand un libellé l'accompagne déjà (menu).
 */
@Composable
fun RssAddIcon(description: String? = null, modifier: Modifier = Modifier) {
    Box(modifier.size(24.dp)) {
        Icon(Icons.Filled.RssFeed, description, Modifier.fillMaxSize())
        Icon(
            Icons.Filled.AddCircle, null,
            Modifier.size(12.dp).align(Alignment.BottomEnd),
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

/** Barre de réglage compacte : piste fine (3 dp), petit curseur, hauteur réduite. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CompactSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val primary = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().height(22.dp),
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        thumb = {
            Box(
                Modifier.size(14.dp).clip(CircleShape).background(primary)
            )
        },
        track = { state ->
            Canvas(Modifier.fillMaxWidth().height(14.dp)) {
                val trackH = 3.dp.toPx()
                val y = (size.height - trackH) / 2f
                val r = CornerRadius(trackH / 2f, trackH / 2f)
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(0f, y),
                    size = Size(size.width, trackH),
                    cornerRadius = r
                )
                val frac = state.coercedValueAsFraction.coerceIn(0f, 1f)
                if (frac > 0f) {
                    drawRoundRect(
                        color = primary,
                        topLeft = Offset(0f, y),
                        size = Size(size.width * frac, trackH),
                        cornerRadius = r
                    )
                }
            }
        }
    )
}

/** Nom de version affiché (drawer, écran À propos) : suit le `versionName` du build.
 *  [withBuildDate] ajoute la date du build entre parenthèses ; le menu s'en passe (le numéro seul
 *  suffit à ouvrir le journal), l'écran À propos la garde. */
fun appVersionName(ctx: Context, withBuildDate: Boolean = true): String? = runCatching {
    val pm = ctx.packageManager
    val pkg = ctx.packageName
    val info = if (android.os.Build.VERSION.SDK_INT >= 33) {
        pm.getPackageInfo(pkg, android.content.pm.PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(pkg, 0)
    }
    val version = info.versionName
    if (!withBuildDate) return@runCatching version
    val buildDate = try { com.pressia.BuildConfig.BUILD_TIME } catch (_: Exception) {
        java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.ROOT)
            .format(java.util.Date(info.lastUpdateTime))
    }
    "$version ($buildDate)"
}.getOrNull()
