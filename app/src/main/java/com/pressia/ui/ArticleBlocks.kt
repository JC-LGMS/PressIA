// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.lifecycle.LifecycleEventObserver
import com.pressia.data.PressRepository
import com.pressia.data.readCapped
import com.pressia.data.local.ArticleEntity
import com.pressia.data.local.ThumbStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

fun stripHtml(html: String): String {
    return try { org.jsoup.Jsoup.parse(html).text().replace(Regex(" +"), " ").trim() } catch (_: Exception) { html }
}

/** Blocs de contenu ordonnés (texte / images / liens / vidéos / tableaux) pour un rendu fidèle. */
sealed interface ABlock {
    /** Genre d'un bloc de texte : c'est lui qui donne sa taille et sa place dans l'article. */
    enum class Kind { Body, Title1, Title2, Title3, Bullet, Quote, Caption }

    /**
     * Texte d'un bloc. Les liens qu'il contient sont **dans le flux** du texte : [links] donne
     * leurs plages (index dans [text]) et leur cible, au lieu d'un bloc à part qui ferait passer
     * le lien à la ligne au milieu de la phrase. [spans] porte la mise en forme en ligne (gras,
     * italique), qui ne coupe pas davantage le texte.
     */
    data class T(
        val text: String,
        val links: List<Link> = emptyList(),
        val spans: List<Span> = emptyList(),
        val kind: Kind = Kind.Body
    ) : ABlock
    data class I(val url: String) : ABlock
    /** Lien isolé, hors de tout paragraphe : bloc à part entière, faute de texte où le couler. */
    data class L(val text: String, val url: String) : ABlock
    /** Vidéo embarquée (balise <video>, ou <iframe> d'un hôte de vidéo). */
    data class V(val url: String, val poster: String?, val embed: Boolean = false) : ABlock
    /** Tableau : [head] est la ligne d'en-tête (`th`), vide quand le tableau n'en a pas. */
    data class Table(val head: List<String> = emptyList(), val rows: List<List<String>>) : ABlock

    /** Plage cliquable d'un texte : [start] inclus, [end] exclu, et l'URL qu'elle ouvre. */
    data class Link(val start: Int, val end: Int, val url: String)
    /** Plage de mise en forme (gras, italique, surlignage, soulignement, barré) d'un texte. */
    data class Span(
        val start: Int,
        val end: Int,
        val bold: Boolean = false,
        val italic: Boolean = false,
        val highlight: Boolean = false,
        val underline: Boolean = false,
        val strike: Boolean = false
    )
}

/** Tags qui font un bloc de texte : chacun est coulé d'un seul tenant, liens et styles compris. */
internal val ARTICLE_BLOCK_TAGS =
    setOf("p", "li", "h1", "h2", "h3", "h4", "h5", "h6", "pre", "blockquote", "figcaption")

/**
 * Texte envoyé à la traduction : chaque bloc sélectionné sur **sa propre ligne**, et un préfixe
 * Markdown pour ce qui n'est pas du texte courant — titre de l'article, intertitres, puces,
 * citations. Sans cela, tout part en un seul paragraphe et le traducteur ne distingue plus un
 * titre d'une phrase.
 *
 * La sélection ne transporte que du texte, sans son genre : on le retrouve en la reconnaissant
 * dans les blocs affichés, en avançant dans l'ordre du document (un même fragment présent deux
 * fois tombe ainsi sur le bon). Un fragment qu'on ne reconnaît pas reste du texte courant.
 *
 * Le titre n'est reconnu que sur le **premier** fragment, et seulement si le titre commence par
 * lui : c'est le premier texte de la page, quand la sélection l'inclut. Un mot du corps qui se
 * retrouve aussi dans le titre (fréquent) ne devient donc pas un titre.
 */
internal fun translateSource(chunks: List<String>, title: String?, blocks: List<ABlock>): String {
    var from = 0
    var first = true
    val head = title?.trim()
    return chunks.map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n\n") { chunk ->
        val kind: ABlock.Kind? = when {
            first && head != null && head.startsWith(chunk) -> ABlock.Kind.Title1
            else -> {
                val i = (from until blocks.size).firstOrNull { at ->
                    (blocks[at] as? ABlock.T)?.text?.contains(chunk) == true
                }
                if (i != null) from = i + 1
                if (i == null) null else (blocks[i] as? ABlock.T)?.kind
            }
        }
        first = false
        when (kind) {
            ABlock.Kind.Title1 -> "# $chunk"
            ABlock.Kind.Title2 -> "## $chunk"
            ABlock.Kind.Title3 -> "### $chunk"
            ABlock.Kind.Bullet -> "- $chunk"
            ABlock.Kind.Quote -> "> $chunk"
            else -> chunk
        }
    }
}
/** Sélecteur des blocs de contenu : les conteneurs de texte, plus les médias et les tableaux. */
internal val ARTICLE_SELECTOR =
    (ARTICLE_BLOCK_TAGS + listOf("img", "video", "iframe", "table")).joinToString(", ")

/**
 * Profondeur maximale d'imbrication parcourue dans le HTML d'un article.
 *
 * Le HTML vient d'un flux tiers : des balises en ligne imbriquées à l'excès (quelques dizaines de
 * milliers de `<span>`, sous le plafond de 300 000 caractères) faisaient déborder la pile -
 * `StackOverflowError`, que le `catch` de [articleBlocks] n'attrape pas. Au-delà, le reste du
 * texte est lu d'un bloc. 100 niveaux couvrent tout ce qu'un rédacteur produit vraiment.
 */
internal const val MAX_NEST = 100

private val UNDERLINE_TAGS = setOf("u", "ins")
private val STRIKE_TAGS = setOf("s", "del", "strike")
private val UNDERLINE_STYLE = Regex("text-decoration[^;]*underline", RegexOption.IGNORE_CASE)
private val STRIKE_STYLE = Regex("text-decoration[^;]*line-through", RegexOption.IGNORE_CASE)

/**
 * Texte souligné ? Balises `u` et `ins`, ou style en ligne `text-decoration: underline` (les flux
 * emploient les deux ; Readability retire les styles, pas les balises). La détection remonte à
 * tous les descendants de l'élément.
 */
internal fun isUnderlined(el: org.jsoup.nodes.Element): Boolean =
    el.tagName() in UNDERLINE_TAGS || hasTextDecoration(el, "underline")

/** Texte barré ? Balises `s`, `del` et `strike`, ou style en ligne `line-through`. */
internal fun isStruck(el: org.jsoup.nodes.Element): Boolean =
    el.tagName() in STRIKE_TAGS || hasTextDecoration(el, "line-through")

/** Le style en ligne de l'élément demande-t-il ce trait (`underline`, `line-through`) ? */
internal fun hasTextDecoration(el: org.jsoup.nodes.Element, value: String): Boolean {
    val style = el.attr("style")
    if (style.isEmpty()) return false
    return when (value) {
        "underline" -> UNDERLINE_STYLE
        "line-through" -> STRIKE_STYLE
        else -> Regex("text-decoration[^;]*$value", RegexOption.IGNORE_CASE)
    }.containsMatchIn(style)
}

/**
 * Mise en forme en ligne en cours de parcours d'un conteneur : chaque morceau de texte est
 * enregistré avec elle, ce qui donne des plages qui ne se chevauchent pas.
 */
internal data class Inline(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val mark: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false
) {
    /** Y a-t-il quelque chose à rendre ? (sinon aucune plage n'est enregistrée) */
    val any get() = bold || italic || mark || underline || strike
}

/** Genre de bloc d'un conteneur de texte (voir [ARTICLE_BLOCK_TAGS]). */
internal fun blockKind(tag: String): ABlock.Kind = when (tag) {
    "h1" -> ABlock.Kind.Title1
    "h2" -> ABlock.Kind.Title2
    "h3", "h4", "h5", "h6" -> ABlock.Kind.Title3
    "li" -> ABlock.Kind.Bullet
    "blockquote" -> ABlock.Kind.Quote
    "figcaption" -> ABlock.Kind.Caption
    else -> ABlock.Kind.Body
}

/**
 * Texte d'un bloc avec ses liens : chaque plage ([ABlock.Link]) devient une **plage stylée** —
 * couleur dominante et soulignée, comme les autres liens de l'application — et c'est
 * [ArticleTextBlock] qui les ouvre au tap (voir [detectLinkTap]).
 *
 * Ne pas revenir à `LinkAnnotation` : Compose pose alors un `combinedClickable` sur chaque lien,
 * qui prend le doigt (l'adresse s'ouvre même après un appui long) et empêche la sélection de texte
 * sous le lien. Le texte reste d'un seul tenant : c'est ce qui garde le lien dans la phrase au lieu
 * de le faire passer à la ligne. Construit une fois par texte ; la couleur du thème en fait partie.
 */
@Composable
internal fun blockText(b: ABlock.T, linkColor: Color, markColor: Color): AnnotatedString =
    remember(b, linkColor, markColor) {
    buildAnnotatedString {
        val text = b.text
        var at = 0
        b.links.sortedBy { it.start }.forEach { l ->
            val start = l.start.coerceIn(at, text.length)
            val end = l.end.coerceIn(start, text.length)
            if (start > at) append(text.substring(at, start))
            if (end > start) {
                val link = text.substring(start, end)
                append(link)
                addStyle(
                    SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
                    start,
                    start + link.length
                )
            }
            at = end
        }
        if (at < text.length) append(text.substring(at))
        // Mise en forme en ligne (gras, italique) : des annotations sur le texte déjà construit,
        // pour ne pas découper la phrase.
        b.spans.forEach { s ->
            val start = s.start.coerceIn(0, text.length)
            val end = s.end.coerceIn(start, text.length)
            if (end > start) addStyle(
                SpanStyle(
                    fontWeight = if (s.bold) FontWeight.Bold else null,
                    fontStyle = if (s.italic) FontStyle.Italic else null,
                    background = if (s.highlight) markColor else Color.Unspecified,
                    textDecoration = listOfNotNull(
                        if (s.underline) TextDecoration.Underline else null,
                        if (s.strike) TextDecoration.LineThrough else null
                    ).takeIf { it.isNotEmpty() }?.let { TextDecoration.combine(it) }
                ),
                start,
                end
            )
        }
    }
}

/**
 * Rendu d'un bloc de texte : le genre ([ABlock.Kind]) donne taille, graisse et place — un titre
 * n'est plus un paragraphe, une puce porte son point, une légende se centre en petit.
 */
@Composable
internal fun ArticleTextBlock(b: ABlock.T, linkColor: Color, size: Int) {
    val base = MaterialTheme.typography.bodyLarge
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val (fs, lh, style) = when (b.kind) {
        ABlock.Kind.Title1 -> Triple(size + 10, size + 16, base.copy(fontWeight = FontWeight.Bold))
        ABlock.Kind.Title2 -> Triple(size + 5, size + 11, base.copy(fontWeight = FontWeight.Bold))
        ABlock.Kind.Title3 -> Triple(size + 2, size + 8, base.copy(fontWeight = FontWeight.Bold))
        ABlock.Kind.Caption -> Triple(size - 2, size + 3, base.copy(color = muted))
        ABlock.Kind.Quote -> Triple(size, size + 6, base.copy(fontStyle = FontStyle.Italic))
        else -> Triple(size, size + 6, base)
    }
    val text = blockText(b, linkColor, MaterialTheme.colorScheme.primaryContainer)
    // Les liens sont de simples plages de texte : on les ouvre ici, au tap. Un détecteur maison
    // plutôt qu'une annotation de lien — celle-ci prend le doigt et l'appui long sur un lien ne
    // pourrait pas sélectionner le mot (voir `blockText`).
    val ctx = LocalContext.current
    var layout by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    val linkTaps = if (b.links.isEmpty()) Modifier else Modifier.pointerInput(b) {
        detectLinkTap { pos ->
            val offset = layout?.getOffsetForPosition(pos) ?: return@detectLinkTap
            b.links.firstOrNull { offset >= it.start && offset < it.end }
                ?.let { openUrl(ctx, it.url) }
        }
    }
    when (b.kind) {
        ABlock.Kind.Bullet -> Row(Modifier.padding(bottom = 8.dp).fillMaxWidth()) {
            Text("•", fontSize = fs.sp, style = style, modifier = Modifier.padding(end = 8.dp))
            Text(
                text, fontSize = fs.sp, lineHeight = lh.sp, style = style,
                modifier = Modifier.weight(1f).then(linkTaps),
                onTextLayout = { layout = it }
            )
        }
        ABlock.Kind.Caption -> Text(
            text, fontSize = fs.sp, lineHeight = lh.sp, style = style,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 8.dp).fillMaxWidth().then(linkTaps),
            onTextLayout = { layout = it }
        )
        // Plus d'air entre deux paragraphes (une ligne vide du flux), pas entre deux lignes
        // d'un même paragraphe ; un intertitre se détache aussi de ce qui précède.
        else -> Text(
            text, fontSize = fs.sp, lineHeight = lh.sp, style = style,
            modifier = Modifier
                .padding(top = if (b.kind == ABlock.Kind.Title3) 8.dp else 0.dp, bottom = 12.dp)
                .then(linkTaps),
            onTextLayout = { layout = it }
        )
    }
}

/**
 * Appui simple sur un texte, sans rien consommer : les évènements continuent donc d'aller à la
 * sélection de Compose (appui long, poignées). Un `detectTapGestures` ne conviendrait pas — il
 * consomme l'appui et l'appui long sur un lien cesserait de sélectionner.
 */
internal suspend fun PointerInputScope.detectLinkTap(onTap: (Offset) -> Unit) {
    awaitEachGesture {
        val down = awaitPointerEvent(PointerEventPass.Initial)
            .changes.firstOrNull { it.pressed && !it.previousPressed } ?: return@awaitEachGesture
        var moved = false
        var upAt = 0L
        while (true) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes
                .firstOrNull { it.id == down.id } ?: return@awaitEachGesture
            if (change.pressed) {
                if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                    moved = true
                }
            } else {
                upAt = change.uptimeMillis
                break
            }
        }
        if (!moved && upAt - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis) {
            onTap(down.position)
        }
    }
}

/**
 * Tableau du corps : en-tête sur fond plus marqué, lignes alternées sur un fond plus clair,
 * filets fins, colonnes de largeur égale. Les fonds viennent de `onSurface` en transparence :
 * ils suivent donc le thème et la couleur de fond choisie (où `surfaceVariant` vaut le fond).
 */
@Composable
internal fun ArticleTable(t: ABlock.Table, size: Int) {
    val line = MaterialTheme.colorScheme.outlineVariant
    val headBg = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val rowBg = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, line, RoundedCornerShape(4.dp))
    ) {
        if (t.head.isNotEmpty()) {
            ArticleTableRow(t.head, header = true, size = size, tint = headBg)
            HorizontalDivider(color = line)
        }
        t.rows.forEachIndexed { i, row ->
            if (i > 0) HorizontalDivider(color = line)
            ArticleTableRow(row, header = false, size = size, tint = if (i % 2 == 1) rowBg else null)
        }
    }
}

@Composable
internal fun ArticleTableRow(cells: List<String>, header: Boolean, size: Int, tint: Color?) {
    Row(
        Modifier.fillMaxWidth().then(if (tint != null) Modifier.background(tint) else Modifier)
    ) {
        cells.forEach { c ->
            Text(
                c,
                fontSize = (size - 1).sp,
                lineHeight = (size + 3).sp,
                fontWeight = if (header) FontWeight.Bold else null,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

fun articleBlocks(html: String, baseUrl: String): List<ABlock> {
    return try {
        val doc = org.jsoup.Jsoup.parse(html, baseUrl)
        // Certains flux livrent le texte nu, hors de toute balise de bloc (« …texte…<br><img …> »,
        // cas des Numériques) : le sélecteur ne trouverait que l'image et l'article s'afficherait
        // sans son corps. Ces nœuds texte sont enveloppés dans un paragraphe pour suivre le même
        // chemin que les autres, à leur place dans le document.
        // Tout texte hors d'un bloc (sous un `<div>`, un `<span>`…) est enveloppé dans un
        // paragraphe : le sélecteur ne prend que les blocs, et ce texte était perdu dès que le
        // conteneur portait aussi une image (`<div>texte<img></div>` n'affichait que l'image ;
        // le repli « texte seul » ne s'applique que si rien d'autre n'est sorti). Un texte dont
        // un ancêtre est déjà un bloc, ou un lien isolé (rendu par le repli ci-dessous), n'est
        // pas touché : l'envelopper dupliquerait ou casserait son rendu.
        val blockTags = ARTICLE_BLOCK_TAGS + "table"
        doc.body()?.getAllElements()?.forEach { el ->
            val tag = el.tagName()
            if (tag in blockTags || tag == "a" || tag == "script" || tag == "style" ||
                tag == "noscript" || tag == "template"
            ) return@forEach
            val texts = el.childNodes().filterIsInstance<org.jsoup.nodes.TextNode>()
                .filter { it.text().isNotBlank() }
            if (texts.isEmpty()) return@forEach
            if (el.parents().any { it.tagName() in blockTags || it.tagName() == "a" }) return@forEach
            texts.forEach { it.replaceWith(org.jsoup.nodes.Element("p").text(it.text())) }
        }
        val out = mutableListOf<ABlock>()
        val seen = mutableSetOf<String>()
        fun abs(u: String): String? {
            var x = u.trim()
            if (x.startsWith("//")) x = "https:$x"
            if (!isWebUrl(x)) return null
            if (!seen.add(x)) return null
            return x
        }
        // Détecte une URL YouTube embed et en extrait l'identifiant de vidéo pour une miniature
        // d'affiche (poster) si aucune n'est fournie.
        fun youtubePoster(url: String): String? = youtubePosterUrl(url)
        // Espaces (retours et tabulations compris) ramenés à un seul : le texte d'un flux arrive
        // indenté, et deux espaces de suite se verraient au milieu d'une ligne.
        val ws = Regex("\\s+")
        // L'URL d'un lien, absolue et exploitable dans un navigateur. Elle n'entre pas dans `seen`
        // (contrairement aux médias) : le même lien revient légitimement dans le texte, et le
        // dédoublonner amputerait la phrase.
        fun linkUrl(u: String): String? {
            var x = u.trim()
            if (x.startsWith("//")) x = "https:$x"
            return x.takeIf { isWebUrl(it) }
        }
        // Un conteneur de texte (p, li, h…, blockquote) est coulé **d'un seul tenant** : le texte
        // et ses liens forment un unique bloc, un lien n'étant qu'une plage cliquable — un bloc à
        // part le ferait passer à la ligne au milieu d'une phrase. Les médias rencontrés (img,
        // video, iframe) coupent le texte : ce qui précède est publié, le média prend sa place, la
        // suite reprend. La mise en forme en ligne (strong, em, span…) ne coupe rien.
        fun processFlow(root: org.jsoup.nodes.Element, kind: ABlock.Kind = blockKind(root.tagName())) {
            val sb = StringBuilder()
            val links = mutableListOf<ABlock.Link>()
            val spans = mutableListOf<ABlock.Span>()
            // Publie le texte accumulé. Les plages sont recalculées après rognage : celles
            // enregistrées valent pour la chaîne brute, espaces de tête compris.
            fun flush(k: ABlock.Kind) {
                val raw = sb.toString()
                val start = raw.indexOfFirst { !it.isWhitespace() }
                if (start < 0) { sb.clear(); links.clear(); spans.clear(); return }
                val text = raw.trim()
                val kept = links.mapNotNull { l ->
                    val s = (l.start - start).coerceIn(0, text.length)
                    val e = (l.end - start).coerceIn(0, text.length)
                    if (e > s) ABlock.Link(s, e, l.url) else null
                }
                val styled = spans.mapNotNull { sp ->
                    val s = (sp.start - start).coerceIn(0, text.length)
                    val e = (sp.end - start).coerceIn(0, text.length)
                    if (e > s) sp.copy(start = s, end = e) else null
                }
                out += ABlock.T(text, kept, styled, k)
                sb.clear(); links.clear(); spans.clear()
            }
            // Texte d'un élément en ligne, espaces compris : `wholeText` (et non `text`, que jsoup
            // rogne des deux côtés) permet de recoller le texte de part et d'autre d'un lien sans
            // souder les mots - « Voir notre article pour la suite. » garde ses espaces.
            fun inlineText(el: org.jsoup.nodes.Element, depth: Int = 0): String {
                // Balises en ligne imbriquées à l'excès (flux hostile ou généré) : au-delà de
                // [MAX_NEST], le reste est lu en texte brut. La récursion déborderait la pile
                // (StackOverflowError, qui n'est pas une Exception : le catch de
                // [articleBlocks] ne l'attrape pas et l'application se fermerait).
                if (depth > MAX_NEST) return el.text()
                val raw = StringBuilder()
                el.childNodes().forEach { n ->
                    when {
                        n is org.jsoup.nodes.TextNode -> raw.append(n.wholeText)
                        n is org.jsoup.nodes.Element -> raw.append(inlineText(n, depth + 1))
                    }
                }
                return ws.replace(raw, " ")
            }
            /**
             * Ajoute un morceau de texte et rend la plage qu'il occupe, blancs de bord exclus.
             * Un seul blanc au raccord : les morceaux voisins en portent chacun un (« Voir » +
             * « notre article » + « pour la suite. » ne doit pas donner de double espace).
             */
            fun appendText(s: String): Pair<Int, Int> {
                var t = ws.replace(s, " ")
                if (t.isNotEmpty() && t.first().isWhitespace() && (sb.isEmpty() || sb.last().isWhitespace())) {
                    t = t.trimStart()
                }
                val at = sb.length
                sb.append(t)
                var lo = at
                var hi = sb.length
                while (lo < hi && sb[lo].isWhitespace()) lo++
                while (hi > lo && sb[hi - 1].isWhitespace()) hi--
                return lo to hi
            }
            /**
             * Parcourt un conteneur. La mise en forme ([style]) vient des éléments en ligne
             * rencontrés au-dessus (strong, em, mark, u, s…) et des styles en ligne : chaque
             * morceau de texte est enregistré avec le style en cours, ce qui donne des plages qui
             * ne se chevauchent pas.
             */
            fun walk(el: org.jsoup.nodes.Element, kind: ABlock.Kind, style: Inline, depth: Int = 0) {
                // Même garde que [inlineText] : au-delà de [MAX_NEST], le texte est publié d'un
                // coup, sans mise en forme, plutôt que de récurser jusqu'à la pile.
                if (depth > MAX_NEST) {
                    appendText(el.text())
                    return
                }
                // Le style porté par l'élément lui-même s'ajoute à celui hérité du parent.
                val st = style.copy(
                    mark = style.mark || el.tagName() == "mark",
                    underline = style.underline || isUnderlined(el),
                    strike = style.strike || isStruck(el)
                )
                el.childNodes().forEach { node ->
                    when {
                        node is org.jsoup.nodes.TextNode -> {
                            val (lo, hi) = appendText(node.wholeText)
                            if (hi > lo && st.any) spans += ABlock.Span(lo, hi, st.bold, st.italic, st.mark, st.underline, st.strike)
                        }
                        node is org.jsoup.nodes.Element -> when (node.tagName()) {
                            "br" -> sb.append('\n')
                            "a" -> {
                                val t = inlineText(node, depth + 1)
                                if (t.isNotBlank()) {
                                    val (lo, hi) = appendText(t)
                                    if (hi > lo) {
                                        if (st.any) spans += ABlock.Span(lo, hi, st.bold, st.italic, st.mark, st.underline, st.strike)
                                        linkUrl(node.absUrl("href").ifBlank { node.attr("href") })
                                            ?.let { links += ABlock.Link(lo, hi, it) }
                                    }
                                }
                            }
                            "img" -> {
                                flush(kind)
                                abs(node.absUrl("src").ifBlank { node.attr("src") })?.let { out += ABlock.I(it) }
                            }
                            "video" -> {
                                flush(kind)
                                val poster = node.attr("poster").takeIf { it.isNotBlank() }
                                abs(node.absUrl("src").ifBlank { node.attr("src") })?.let { out += ABlock.V(it, poster) }
                            }
                            "iframe" -> {
                                flush(kind)
                                abs(node.absUrl("src").ifBlank { node.attr("src") })?.let {
                                    if (isVideoEmbed(it)) out += ABlock.V(it, youtubePoster(it), embed = true)
                                    else out += embedLink(node, it)
                                }
                            }
                            // Sous-bloc (un <p> dans un <li>, deux <p> dans une citation) : chacun
                            // reste un bloc de texte à part, sans être recollé au précédent. Il
                            // garde le genre du parent (une puce reste une puce) sauf si la balise
                            // impose le sien (un <h3> dans une citation est un titre).
                            in ARTICLE_BLOCK_TAGS -> {
                                flush(kind)
                                // Le genre du sous-bloc s'applique à **son** texte : un <h3>
                                // dans une citation reste un titre (les deux flush ci-dessous
                                // publiaient sinon le titre avec le genre de la citation).
                                val inner = blockKind(node.tagName()).takeIf { it != ABlock.Kind.Body } ?: kind
                                walk(node, inner, st, depth + 1)
                                flush(inner)
                            }
                            "strong", "b" -> walk(node, kind, st.copy(bold = true), depth + 1)
                            "em", "i", "cite" -> walk(node, kind, st.copy(italic = true), depth + 1)
                            else -> walk(node, kind, st, depth + 1)
                        }
                    }
                }
            }
            walk(root, kind, Inline())
            flush(kind)
        }
        // Médias et liens isolés (hors conteneur de texte) : leur propre bloc.
        fun processBlock(el: org.jsoup.nodes.Element) {
            when (el.tagName()) {
                "img" -> {
                    val u = el.absUrl("src").ifBlank { el.attr("src") }
                    abs(u)?.let { out += ABlock.I(it) }
                }
                "a" -> {
                    val t = el.text().trim()
                    val href = el.absUrl("href").ifBlank { el.attr("href") }
                    if (t.length >= 2) linkUrl(href)?.let { out += ABlock.L(t, it) }
                }
                "video" -> {
                    // Affiche : attribut `poster` uniquement (une <source> est le média, pas une image).
                    val poster = el.attr("poster").takeIf { it.isNotBlank() }
                    val src = el.absUrl("src").ifBlank { el.attr("src") }
                    val u = abs(src)
                    if (u != null) out += ABlock.V(u, poster)
                }
                "iframe" -> {
                    val src = el.absUrl("src").ifBlank { el.attr("src") }
                    abs(src)?.let {
                        // Une iframe n'est pas forcément une vidéo : MiniMachines y met une carte
                        // vers un autre de ses articles (wp-embedded-content). Seuls les hôtes de
                        // vidéo ont droit au bloc lecteur ; les autres deviennent un lien, sinon
                        // l'article montrait un lecteur noir pour une page qui n'en est pas une.
                        if (isVideoEmbed(it)) out += ABlock.V(it, youtubePoster(it), embed = true)
                        else out += embedLink(el, it)
                    }
                }
                // Tableau : une ligne par <tr>, l'en-tête étant la première quand elle porte des
                // <th>. Les cellules sont lues en texte (une cellule peut contenir un paragraphe).
                "table" -> {
                    val trs = el.select("tr")
                    val head = trs.firstOrNull()?.takeIf { it.select("th").isNotEmpty() }
                    val rows = trs.map { tr -> tr.select("th, td").map { c -> c.text().trim() } }
                        .filter { row -> row.any { it.isNotBlank() } }
                    if (rows.isNotEmpty()) {
                        out += if (head != null) ABlock.Table(rows.first(), rows.drop(1))
                        else ABlock.Table(rows = rows)
                    }
                }
                // Conteneur de texte : coulé d'un seul tenant, liens compris.
                else -> processFlow(el)
            }
        }
        // Un conteneur de texte imbriqué dans un autre (un <p> dans un <li>) est déjà pris par son
        // parent : le sélectionner en plus dupliquerait son texte. Un tableau en fait autant de
        // ses cellules.
        fun isNestedBlock(el: org.jsoup.nodes.Element): Boolean =
            el.parents().any { it.tagName() in ARTICLE_BLOCK_TAGS || it.tagName() == "table" }
        doc.body()?.select(ARTICLE_SELECTOR)?.forEach { el ->
            if (el.tagName() !in ARTICLE_BLOCK_TAGS || !isNestedBlock(el)) processBlock(el)
        }
        // Les <a>, <img>, <video>, <iframe> isolés au niveau du corps (hors conteneur de bloc)
        // sont aussi pris en compte.
        doc.body()?.children()?.filterIsInstance<org.jsoup.nodes.Element>()?.forEach { el ->
            when (el.tagName()) {
                "a", "img", "video", "iframe" -> processBlock(el)
            }
        }
        // Un flux de chaîne YouTube ne livre que la description : la vidéo n'est nulle part dans
        // le HTML, et l'article s'ouvrait sans elle. Le lien de l'entrée, lui, la donne.
        if (out.none { it is ABlock.V }) youtubeVideoId(baseUrl)?.let {
            out.add(0, ABlock.V(youtubeEmbedUrl(it), youtubePosterUrl(baseUrl), embed = true))
        }
        if (out.isEmpty()) listOf(ABlock.T(stripHtml(html))) else out
    } catch (_: Exception) { listOf(ABlock.T(stripHtml(html))) }
}

/**
 * Une iframe porte-t-elle une vidéo ?
 *
 * Seuls YouTube (toutes ses écritures, reconnues par [youtubeVideoId]) et les lecteurs vidéo
 * connus ont droit au bloc lecteur. Tout le reste — carte d'un autre article, formulaire,
 * commentaires — est une page intégrée, rendue comme un simple lien : l'article affichait sinon
 * un lecteur noir pour une iframe qui n'est pas une vidéo.
 */
fun isVideoEmbed(url: String): Boolean {
    if (youtubeVideoId(url) != null) return true
    val host = runCatching { java.net.URI(url.trim()) }.getOrNull()?.host
        ?.removePrefix("www.").orEmpty()
    return listOf("vimeo.com", "dailymotion.com", "twitch.tv").any { host == it || host.endsWith(".$it") }
}

/** Lien d'une iframe qui n'est pas une vidéo : son titre, à défaut la page visée. */
internal fun embedLink(el: org.jsoup.nodes.Element, url: String): ABlock.L {
    val title = el.attr("title").trim().takeIf { it.isNotEmpty() }
    return ABlock.L(title ?: (runCatching { java.net.URI(url.trim()).host }.getOrNull() ?: url), url)
}

/**
 * Identifiant d'une vidéo YouTube, quelle que soit la forme de l'URL.
 *
 * Les flux emploient toutes les écritures : `youtube.com/embed/<id>` (iframe),
 * `youtu.be/<id>`, `youtube.com/watch?v=<id>`, `youtube.com/shorts/<id>`,
 * `youtube.com/v/<id>`. L'identifiant suffit à reconstruire l'intégration et l'affiche.
 */
fun youtubeVideoId(url: String): String? {
    val u = runCatching { java.net.URI(url.trim()) }.getOrNull() ?: return null
    val host = (u.host ?: "").lowercase().removePrefix("www.").removePrefix("m.").removePrefix("music.")
    val path = u.path.orEmpty()
    val id = when {
        host == "youtu.be" -> path.trimStart('/').substringBefore('/')
        host.endsWith("youtube.com") || host.endsWith("youtube-nocookie.com") -> {
            val p = path
            val fromPath = p.substringAfter("/embed/").takeIf { it.length != p.length }
                ?: p.substringAfter("/shorts/").takeIf { it.length != p.length }
                ?: p.substringAfter("/v/").takeIf { it.length != p.length }
            fromPath?.substringBefore('?')?.substringBefore('/')
                ?: u.query?.substringAfter("v=")?.substringBefore('&')
        }
        else -> null
    }
    // Un identifiant YouTube fait 11 caractères ; on écarte les reliquats (URL de chaîne, etc.).
    return id?.takeIf { it.length == 11 }
}

/** Image d'affiche d'une vidéo YouTube (hqdefault), ou null si l'URL n'en est pas une. */
fun youtubePosterUrl(url: String): String? =
    youtubeVideoId(url)?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }
