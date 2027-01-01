// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia

import com.pressia.data.favScopeArg
import com.pressia.data.isSyncFresh
import com.pressia.data.allSessionsDead
import com.pressia.data.readCapped
import com.pressia.data.chunkByHtmlSize
import com.pressia.data.toSubscriptionList
import com.pressia.ui.imageExtension
import com.pressia.ui.scrollBarFractionPx
import com.pressia.ui.scrollBarProgress
import com.pressia.ui.scopeEntries
import com.pressia.ui.sessionFrom
import com.pressia.data.movedFeedOrder
import com.pressia.data.movedFolderOrder
import com.pressia.ui.parseArticleActions
import com.pressia.ui.keptIds
import com.pressia.ui.KEEP_MAX
import com.pressia.data.local.PrefEntry
import com.pressia.data.local.Prefs
import com.pressia.data.local.MAX_ARTICLE_HTML
import com.pressia.data.local.capArticleHtml
import com.pressia.data.local.ThumbStore
import com.pressia.data.remote.OAuth
import okhttp3.ResponseBody.Companion.toResponseBody
import com.pressia.data.remote.feedlyGlobalStream
import com.pressia.data.remote.feedlyMarkAllMarkers
import com.pressia.data.remote.reconcileUnchanged
import com.pressia.data.remote.dedupHash
import com.pressia.data.remote.LocalRssFetcher
import com.pressia.data.remote.isSupportedFeedUrl
import com.pressia.data.remote.sanitizeFeedUrl
import com.pressia.data.remote.discoverFeedsInHtml
import com.pressia.data.mergeIncomingArticle
import com.pressia.data.serviceLabel
import com.pressia.data.remote.freshRssBaseUrl
import com.pressia.data.remote.freshRssToken
import com.pressia.data.remote.freshrssAuth
import com.pressia.data.OpmlFeed
import com.pressia.data.buildOpml
import com.pressia.data.escapeXml
import com.pressia.data.parseOpml
import com.pressia.data.remote.INOREADER_COOKIE_PREFIX
import com.pressia.data.remote.InoreaderAuth
import com.pressia.data.remote.inoreaderAuth
import com.pressia.data.remote.inoreaderAuthHeader
import com.pressia.data.remote.inoreaderCookieCandidates
import com.pressia.data.remote.inoreaderCookieHasSession
import com.pressia.data.remote.providerUsesSaved
import com.pressia.data.remote.savedByAccount
import com.pressia.data.remote.laterActionTarget
import com.pressia.data.remote.cleanTitle
import com.pressia.data.remote.escapedStreamPath
import com.pressia.data.ftsAll
import com.pressia.data.ftsColumn
import com.pressia.data.ftsTokens
import com.pressia.data.queueRefusalIsPermanent
import com.pressia.data.feedSurvivor
import com.pressia.data.followersOf
import com.pressia.data.feedKeeper
import com.pressia.data.FeedKeeper
import com.pressia.data.autoBackupReadSince
import com.pressia.data.historyCutoffMs
import com.pressia.data.remote.movedFeedlyCategoryIds
import com.pressia.data.shouldRestorePref
import com.pressia.data.remote.newFolderId
import com.pressia.data.remote.renamedFolderId
import com.pressia.data.readability.Readability
import com.pressia.ui.theme.toHex
import com.pressia.ui.ABlock
import com.pressia.ui.articleSpeechText
import com.pressia.ui.speechChunks
import com.pressia.ui.translateSource
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.*
import org.junit.Test

class PressLogicTest {
    @Test fun `readCapped lit en entier sous le plafond`() {
        val data = ByteArray(1000) { it.toByte() }
        val out = readCapped(java.io.ByteArrayInputStream(data), 10 * 1024)
        assertNotNull(out)
        assertArrayEquals(data, out)
    }
    @Test fun `readCapped refuse au-dela du plafond`() {
        val data = ByteArray(3000) { it.toByte() }
        assertNull(readCapped(java.io.ByteArrayInputStream(data), 1000))
    }
    @Test fun `plafond connu avant lecture par la taille annoncee`() {
        // Le plafond se voit dans l'en-tête `Content-Length` : inutile de télécharger 200 Mo.
        assertTrue(com.pressia.data.exceedsCap(200L * 1024 * 1024, 8 * 1024 * 1024))
        // Taille annoncée sous le plafond : on lit (une réponse sans en-tête vaut -1, inconnue).
        assertFalse(com.pressia.data.exceedsCap(1000, 8 * 1024 * 1024))
        assertFalse(com.pressia.data.exceedsCap(-1, 8 * 1024 * 1024))
        // Exactement au plafond : accepté, comme readCapped (qui refuse au-delà seulement).
        assertFalse(com.pressia.data.exceedsCap(8L * 1024 * 1024, 8 * 1024 * 1024))
    }
    @Test fun `reconcile sautee si rien n'a bouge`() {
        assertTrue(reconcileUnchanged(added = 0, hasPending = false, lastTotal = 42, currentTotal = 42))
    }
    @Test fun `reconcile rejouee au moindre changement`() {
        assertFalse(reconcileUnchanged(added = 1, hasPending = false, lastTotal = 42, currentTotal = 42))
        assertFalse(reconcileUnchanged(added = 0, hasPending = true, lastTotal = 42, currentTotal = 42))
        assertFalse(reconcileUnchanged(added = 0, hasPending = false, lastTotal = 42, currentTotal = 41))
        assertFalse(reconcileUnchanged(added = 0, hasPending = false, lastTotal = null, currentTotal = 42))
        assertFalse(reconcileUnchanged(added = 0, hasPending = false, lastTotal = 42, currentTotal = null))
    }
    @Test fun `reconciliation par delta applique les evenements`() {
        fun st(id: String, unread: Boolean) = com.pressia.data.local.ReconcileState(id, unread, 1000L)
        val local = listOf(st("1", true), st("2", false), st("3", true), st("4", false))
        // 1 lu ailleurs → passé en lu ; 2 gardé non lu ailleurs → rouvert ; 3 « gardé non
        // lu » alors qu'il est déjà non lu → rien ; 4 lu ailleurs mais déjà lu → rien ;
        // 9 inconnu localement → rien (il arrivera par le flux avec son état).
        val (read, unread) = com.pressia.data.remote.readMarksTargets(
            local,
            readIds = setOf("1", "4", "9"),
            keptUnreadIds = setOf("2", "3"),
            pending = emptySet()
        )
        assertEquals(setOf("1"), read)
        assertEquals(setOf("2"), unread)
        // Une action lu/non-lu encore en file n'est jamais écrasée : le serveur ne l'a pas vue.
        val (r2, u2) = com.pressia.data.remote.readMarksTargets(
            local, setOf("1"), setOf("2"), setOf("1", "2")
        )
        assertTrue(r2.isEmpty())
        assertTrue(u2.isEmpty())
        // Annoncé lu **et** gardé non lu dans la même fenêtre : l'ordre est inconnu, on ne
        // touche à rien (l'état local reste, la prochaine énumération tranchera).
        val (r3, u3) = com.pressia.data.remote.readMarksTargets(
            local, setOf("1", "2"), setOf("1", "2"), emptySet()
        )
        assertTrue(r3.isEmpty())
        assertTrue(u3.isEmpty())
        // « Tout marquer lu » encore en file : le serveur ne l'a pas vu, on ne rouvre rien
        // (le lu ailleurs, lui, reste appliqué).
        val (r4, u4) = com.pressia.data.remote.readMarksTargets(
            local, setOf("1"), setOf("2"), emptySet(), hasPendingMarkAll = true
        )
        assertEquals(setOf("1"), r4)
        assertTrue(u4.isEmpty())
    }

    @Test fun `repere du delta recule de la marge`() {
        fun w(updated: Long, now: Long = 1_000_000L) =
            com.pressia.data.remote.nextReadMarksWatermark(updated, now, overlapMs = 60_000L)
        // Dernier événement au moment de la passe, moins la marge (les rejeux sont sans effet).
        assertEquals(940_000L, w(1_000_000L))
        // Serveur muet (ou événement ancien) : l'heure locale fait avancer le repère, sinon
        // les derniers événements seraient rejoués à chaque synchronisation.
        assertEquals(940_000L, w(0L))
        assertEquals(940_000L, w(500_000L))
        // Serveur en avance sur l'appareil : sa date l'emporte, sinon ses événements seraient sautés.
        assertEquals(1_140_000L, w(1_200_000L))
    }

    @Test fun `newerThan feedly borne a trente et un jours`() {
        val now = 1_000_000_000_000L
        val day = 86_400_000L
        fun nt(t: Long?) = com.pressia.data.remote.feedlyNewerThan(t, now)
        // Date récente : telle quelle.
        assertEquals(now - day, nt(now - day))
        // Plus vieille que 31 jours : ramenée à la borne (Feedly refuse au-delà).
        assertEquals(now - 31 * day, nt(now - 60 * day))
        // Pas de filtre : null ou zéro restent nuls.
        assertNull(nt(null))
        assertNull(nt(0L))
    }

    @Test fun `controle complet du a six heures`() {
        val h = 3_600_000L
        fun due(now: Long, last: Long?) =
            com.pressia.data.remote.fullReconcileDue(now, last, intervalMs = 6 * h)
        // Aucun contrôle encore fait : dû.
        assertTrue(due(1_000_000_000L, null))
        assertTrue(due(1_000_000_000L, 0L))
        // Moins de six heures : pas encore ; six heures ou plus : dû.
        assertFalse(due(1_000_000_000L, 1_000_000_000L - h))
        assertTrue(due(1_000_000_000L, 1_000_000_000L - 6 * h))
    }

    @Test fun `lancement saute si synchro recente`() {
        // Fenêtre de 10 min : 5 min après, frais ; 15 min après, à refaire.
        assertTrue(isSyncFresh(lastMs = 1000L, nowMs = 1000L + 5 * 60_000L, windowMin = 10))
        assertFalse(isSyncFresh(lastMs = 1000L, nowMs = 1000L + 15 * 60_000L, windowMin = 10))
        // Jamais synchronisé : à faire. Fréquence manuelle (0) : toujours à faire.
        assertFalse(isSyncFresh(lastMs = 0L, nowMs = 1000L, windowMin = 10))
        assertFalse(isSyncFresh(lastMs = 1000L, nowMs = 1000L + 60_000L, windowMin = 0))
    }
    @Test fun `toutes les sessions mortes arretent la passe`() {
        // Un seul compte, expiré, aucun flux local : la suite (images, tableau, favicons)
        // n'a rien à récupérer.
        assertTrue(allSessionsDead(listOf("inoreader#a"), setOf("inoreader#a"), hasLocalFeeds = false))
        // Un flux local nourrit les images même sans compte cloud vivant.
        assertFalse(allSessionsDead(listOf("inoreader#a"), setOf("inoreader#a"), hasLocalFeeds = true))
        // Un compte vivant suffit.
        assertFalse(allSessionsDead(listOf("inoreader#a", "feedly#b"), setOf("inoreader#a"), hasLocalFeeds = false))
        // Aucun compte cloud : les flux locaux sont la seule source, on continue.
        assertFalse(allSessionsDead(emptyList(), emptySet(), hasLocalFeeds = false))
    }
    @Test fun `jeu favoris app mappe sur starred`() {
        assertEquals("starred", favScopeArg("app"))
        assertEquals("starred", favScopeArg("starred"))
        assertEquals("later", favScopeArg("later"))
        assertEquals("later_ino", favScopeArg("later_ino"))
        assertEquals("all", favScopeArg("all"))
        assertEquals("", favScopeArg(""))
        assertEquals("", favScopeArg("nimporte-quoi"))
    }
    @Test fun `icones article gardees en ordre sans doublons ni inconnus`() {
        assertEquals(listOf("star", "read", "share"), parseArticleActions("star,read,share"))
        assertEquals(listOf("share", "star"), parseArticleActions("share,star,share"))
        assertEquals(emptyList<String>(), parseArticleActions(""))
        assertEquals(listOf("read"), parseArticleActions("bazar,read"))
    }
    @Test fun `dedup hash identique pour même titre`() {
        val h1 = dedupHash("Hello World!", "https://ex.com/a?x=1")
        val h2 = dedupHash("hello  world ", "https://ex.com/a?y=2")
        assertEquals(h1.substringBefore(":"), h2.substringBefore(":"))
    }
    @Test fun `doublons groupes par titre, plus recent en tete`() {
        fun art(id: String, hash: String, published: Long) =
            com.pressia.data.local.ArticleEntity(id = id, feedId = "f", title = id, published = published, titleHash = hash)
        // Déjà triés du plus récent au plus ancien, comme la requête le rend.
        val groups = com.pressia.data.remote.groupDuplicates(
            listOf(
                art("a1", "T", 300), art("a2", "T", 200), art("b1", "U", 150),
                art("a3", "T", 100), art("c1", "V", 50)
            )
        )
        assertEquals(1, groups.size)
        assertEquals(listOf("a1", "a2", "a3"), groups[0].map { it.id })
        // Un titre non normalisé (hash vide) ne forme jamais de groupe, même répété.
        assertEquals(
            0,
            com.pressia.data.remote.groupDuplicates(listOf(art("x", "", 2), art("y", "", 1))).size
        )
    }
    @Test fun `rss parse extrait titre lien image`() {
        val xml = """<rss><channel><item><title>T1</title><link>https://ex.com/1</link><description><![CDATA[hello <img src="https://ex.com/i.jpg"/>]]></description></item></channel></rss>"""
        val arts = LocalRssFetcher.parse(xml, "feed1")
        assertEquals(1, arts.size)
        assertEquals("T1", arts[0].title)
        assertEquals("https://ex.com/i.jpg", arts[0].imageUrl)
    }

    @Test fun `une entree sans titre garde un titre vide`() {
        // « sans titre » est une chaîne d'interface : écrit en base, il restait dans la langue de
        // la synchronisation (et l'affichage ne pouvait plus le traduire). L'enregistrement garde
        // un titre vide, `ArticleRow` pose le libellé.
        val xml = """<rss><channel><item><link>https://ex.com/1</link><description>corps</description></item></channel></rss>"""
        assertEquals("", LocalRssFetcher.parse(xml, "feed1").single().title)
    }

    @Test fun `description et content encoded ne sont pas concaténés`() {
        // WordPress émet l'extrait (`description`) **et** le corps (`content:encoded`) : les
        // concaténer affichait l'accroche puis l'article entier, deux fois.
        val xml = """<rss><channel><item><title>T1</title><link>https://ex.com/1</link>
            <description><![CDATA[Resume court]]></description>
            <content:encoded><![CDATA[<p>Corps complet de l'article</p>]]></content:encoded>
            </item></channel></rss>"""
        val a = LocalRssFetcher.parse(xml, "feed1").single()
        assertTrue("le corps complet doit être gardé", a.summary.orEmpty().contains("Corps complet"))
        assertFalse("l'extrait ne doit pas être concaténé", a.summary.orEmpty().contains("Resume court"))
        // Un seul exemplaire du corps : `content` est réservé à l'extraction Readability
        // (`rssHtml` retombe sur lui si `summary` manque). Les deux champs à la même valeur
        // doublaient la taille en base pour les flux locaux.
        assertNull(a.content)
    }
    @Test fun `url de flux nettoyee des caracteres de controle`() {
        // Un NUL collé au clavier (invisible à l'écran) devenait `%00` dans la requête :
        // le serveur répondait 404 et le flux restait vide, sans message d'erreur.
        assertEquals(
            "https://www.youtube.com/feeds/videos.xml?channel_id=UC25t",
            sanitizeFeedUrl("https://www.youtube.com/feeds/videos.xml?channel_id=UC25t\u0000")
        )
        assertEquals("https://ex.com/flux.xml", sanitizeFeedUrl("  ex.com/flux.xml  "))
        assertEquals("http://10.0.2.2:8899/g1.xml", sanitizeFeedUrl("http://10.0.2.2:8899/g1.xml"))
        assertEquals("", sanitizeFeedUrl("\u0000  "))
        assertTrue(isSupportedFeedUrl(sanitizeFeedUrl("ex.com/flux.xml")))
        assertFalse(isSupportedFeedUrl("ftp://ex.com/flux.xml"))
    }
    @Test fun `decouverte des flux annonces par une page`() {
        // Le site déclare ses flux dans son `<head>` : c'est ce que lit la découverte quand on
        // colle l'URL du site. Adresses relatives résolues, doublons écartés.
        val html = """
            <html><head>
              <link rel="alternate" type="application/rss+xml" title="Articles" href="/feed">
              <link rel="alternate" type="application/atom+xml" title="Atom" href="https://ex.com/atom.xml">
              <link rel="alternate" type="application/rss+xml" title="Articles (bis)" href="/feed/">
              <link rel="stylesheet" href="/style.css">
              <link rel="alternate" hreflang="en" href="/en/">
            </head></html>
        """.trimIndent()
        val feeds = discoverFeedsInHtml(html, "https://ex.com/blog/")
        assertEquals(listOf("https://ex.com/feed", "https://ex.com/atom.xml"), feeds.map { it.url })
        assertEquals("Articles", feeds[0].title)
        // Page sans flux : rien à proposer.
        assertTrue(discoverFeedsInHtml("<html><head></head></html>", "https://ex.com/").isEmpty())
    }
    @Test fun `traduction, la structure des blocs est gardee`() {
        // La sélection ne transporte que du texte : le genre est retrouvé dans les blocs, en
        // avançant dans l'ordre du document (deux fois le même fragment ne se confond pas).
        val blocks = listOf(
            ABlock.T("Premier paragraphe du corps.", kind = ABlock.Kind.Body),
            ABlock.T("Un intertitre", kind = ABlock.Kind.Title2),
            ABlock.T("Second paragraphe du corps.", kind = ABlock.Kind.Body),
            ABlock.T("Une puce", kind = ABlock.Kind.Bullet),
            ABlock.T("Une citation", kind = ABlock.Kind.Quote),
            ABlock.T("Une légende", kind = ABlock.Kind.Caption)
        )
        val chunks = listOf(
            "Titre de l'article",
            "Premier paragraphe",
            "Un intertitre",
            "Second paragraphe",
            "Une puce",
            "Une citation",
            "Une légende"
        )
        assertEquals(
            "# Titre de l'article\n\n" +
                "Premier paragraphe\n\n" +
                "## Un intertitre\n\n" +
                "Second paragraphe\n\n" +
                "- Une puce\n\n" +
                "> Une citation\n\n" +
                "Une légende",
            translateSource(chunks, "Titre de l'article", blocks)
        )
        // Sans titre ni blocs (pages À propos, journal) : le texte, tel quel.
        assertEquals("un\n\ndeux", translateSource(listOf("un", "deux"), null, emptyList()))
    }

    @Test fun `traduction, un fragment repete tombe sur son propre bloc`() {
        // Deux blocs de même texte et de genres différents : le pointeur avance après chaque
        // trouvaille, sinon les deux fragments prendraient le genre du premier.
        val blocks = listOf(
            ABlock.T("En bref", kind = ABlock.Kind.Bullet),
            ABlock.T("En bref", kind = ABlock.Kind.Body)
        )
        assertEquals("- En bref\n\nEn bref", translateSource(listOf("En bref", "En bref"), null, blocks))
    }

    @Test fun `traduction, un mot du corps repris dans le titre n'est pas un titre`() {
        // Le titre est le premier texte de la page : seul le fragment qui l'ouvre en premier est
        // un titre. Ici le second fragment (« Nvidia ») ouvre bien le titre, mais il vient après
        // et c'est un mot du corps : il reste du texte courant.
        val blocks = listOf(
            ABlock.T("Nvidia", kind = ABlock.Kind.Body),
            ABlock.T("Le reste du corps.", kind = ABlock.Kind.Body)
        )
        assertEquals(
            "# Nvidia dévoile la RTX 6090\n\nNvidia",
            translateSource(
                listOf("Nvidia dévoile la RTX 6090", "Nvidia"),
                "Nvidia dévoile la RTX 6090, la carte à 2 000 euros",
                blocks
            )
        )
    }

    @Test fun `lecture vocale, texte lu et decoupage sous la limite`() {
        // Titre et auteur en tête ; images et vidéos muettes ; tableau lu cellule par cellule.
        val blocks = listOf(
            ABlock.T("Premier paragraphe."),
            ABlock.I("https://ex.com/i.jpg"),
            ABlock.V("https://ex.com/v.mp4", null),
            ABlock.Table(head = listOf("A", "B"), rows = listOf(listOf("1", "2"))),
            ABlock.T("Second paragraphe.")
        )
        val text = articleSpeechText("Titre", blocks)
        assertTrue(text.startsWith("Titre. "))
        assertTrue(text.contains("Premier paragraphe."))
        assertTrue(text.contains("A ; B ; 1 ; 2 ;"))
        assertFalse(text.contains("i.jpg"))
        // Découpage : aucun mot coupé, aucun morceau au-delà de la limite, ordre conservé.
        val long = (1..400).joinToString(" ") { "mot$it" }
        val chunks = speechChunks(long, max = 80)
        assertEquals(long, chunks.joinToString(" "))
        assertTrue(chunks.all { it.length <= 80 })
        // Une phrase plus longue que la limite est coupée à un espace, pas au milieu d'un mot.
        val one = "a".repeat(50) + " " + "b".repeat(50)
        assertTrue(speechChunks(one, max = 60).all { it.length <= 60 })
    }
    @Test fun `precision du compte seulement quand elle distingue`() {
        fun acc(id: String, name: String = "") =
            com.pressia.data.CloudAccount(id = id, provider = id.substringBefore('#'), token = "t", name = name)
        fun local(id: String) = com.pressia.data.local.SubscriptionEntity(id = id, title = id, provider = "local")
        // Un seul compte, aucun flux local : la mention n'apprend rien.
        assertFalse(com.pressia.data.showFeedAccount(listOf(acc("feedly#a")), emptyList()))
        // Uniquement des flux locaux : idem.
        assertFalse(com.pressia.data.showFeedAccount(emptyList(), listOf(local("l1"))))
        // Plusieurs comptes, ou un compte avec des flux locaux : à préciser.
        assertTrue(com.pressia.data.showFeedAccount(listOf(acc("feedly#a"), acc("inoreader#b")), emptyList()))
        assertTrue(com.pressia.data.showFeedAccount(listOf(acc("feedly#a")), listOf(local("l1"))))
        // Libellé : « Local », le service seul, ou complété du nom si deux comptes du même service.
        assertEquals("Local", com.pressia.data.feedAccountLabel("local", emptyList()))
        assertEquals("Feedly", com.pressia.data.feedAccountLabel("feedly#a", listOf(acc("feedly#a"))))
        assertEquals(
            "Feedly · moi@exemple.fr",
            com.pressia.data.feedAccountLabel(
                "feedly#a",
                listOf(acc("feedly#a", "moi@exemple.fr"), acc("feedly#b", "autre@exemple.fr"))
            )
        )
        // Création d'un dossier : le seul compte en hérite quand il n'y a que lui ; sinon
        // « Local » d'abord (défaut), puis chaque compte.
        assertEquals(
            listOf("feedly#a"),
            com.pressia.data.folderOwners(listOf(acc("feedly#a")), emptyList())
        )
        assertEquals(
            listOf("local", "feedly#a"),
            com.pressia.data.folderOwners(listOf(acc("feedly#a")), listOf(local("l1")))
        )
        assertEquals(
            listOf("local", "feedly#a", "inoreader#b"),
            com.pressia.data.folderOwners(listOf(acc("feedly#a"), acc("inoreader#b")), emptyList())
        )
        assertEquals(
            listOf("local"),
            com.pressia.data.folderOwners(emptyList(), listOf(local("l1")))
        )
    }

    @Test fun `note des images manquantes en fin de synchro`() {
        // Une image en timeout ne fait pas échouer la synchro : le message n'en donne que le
        // nombre, le détail passant par la modale « Voir le détail ».
        assertNull(com.pressia.data.imageFailureNote(0, interrupted = false))
        assertEquals(
            ". Images non récupérées : 1 image",
            com.pressia.data.imageFailureNote(1, interrupted = false)
        )
        assertEquals(
            ". Images non récupérées : 7 images",
            com.pressia.data.imageFailureNote(7, interrupted = false)
        )
        assertEquals(
            ". Images non récupérées (téléchargement interrompu)",
            com.pressia.data.imageFailureNote(0, interrupted = true)
        )
    }

    @Test fun `images les plus recentes d abord`() {
        // La file part article par article (les plus récents d'abord, ordre de la requête),
        // miniature puis corps ; une URL partagée n'est demandée qu'une fois.
        val work = com.pressia.data.pendingImageWork(
            perArticle = listOf(
                "a2" to listOf("https://x/t2.jpg", "https://x/b2.jpg"),
                "a1" to listOf("https://x/t1.jpg", "https://x/b1.jpg", "https://x/b2.jpg")
            ),
            lostThumbs = listOf("https://x/t0.jpg"),
            thumbs = setOf("https://x/t2.jpg", "https://x/t1.jpg", "https://x/t0.jpg")
        )
        assertEquals(
            listOf(
                "https://x/t2.jpg" to true, "https://x/b2.jpg" to false,
                "https://x/t1.jpg" to true, "https://x/b1.jpg" to false,
                "https://x/t0.jpg" to true
            ),
            work
        )
    }

    @Test fun `detection d un svg`() {
        // Un SVG (logo de flux) part chez AndroidSVG, pas chez BitmapFactory qui le refuse.
        fun svg(s: String) = com.pressia.data.local.isSvgImage(s.toByteArray())
        assertEquals(true, svg("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"8\" height=\"8\"/>"))
        assertEquals(true, svg("<?xml version=\"1.0\"?>\n<svg viewBox=\"0 0 8 8\"></svg>"))
        assertEquals(false, svg("\u00FF\u00D8\u00FF\u0000 quelque chose"))
    }

    @Test fun `detection d une avif`() {
        // Boîte ftyp + marque : c'est ce qui distingue un AVIF d'un JPEG ou d'un HEIF.
        fun avif(prefix: ByteArray) = com.pressia.data.local.isAvifImage(prefix)
        val header = byteArrayOf(0x00, 0x00, 0x00, 0x20, 0x66, 0x74, 0x79, 0x70)
        assertEquals(true, avif(header + "avif".toByteArray()))
        assertEquals(true, avif(header + "avis".toByteArray()))
        assertEquals(false, avif(header + "heic".toByteArray()))
        assertEquals(false, avif(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0x00)))
    }

    @Test fun `une avif derriere un proxy repart de l origine`() {
        // Le proxy de redimensionnement répond 400 sur les AVIF ; l'origine les sert.
        fun origin(u: String?) = com.pressia.data.local.avifOriginUrl(u.orEmpty())
        // Forme Photon : l'hôte d'origine est le premier segment du chemin, la requête signée
        // (redimensionnement) ne vaut que pour le proxy.
        assertEquals(
            "https://images.frandroid.com/wp-content/uploads/2026/12/x.avif",
            origin("https://img.frandroid.com/images.frandroid.com/wp-content/uploads/2026/12/x.avif?resize=1600,900&key=abc")
        )
        assertEquals(
            "https://images.ex.com/a.avif",
            origin("https://img.ex.com/images.ex.com/a.avif")
        )
        // Rien à retenter : une JPEG du proxy, une AVIF sans proxy, une adresse illisible.
        assertEquals(null, origin("https://img.frandroid.com/images.frandroid.com/a.jpg?resize=1600,900"))
        assertEquals(null, origin("https://images.ex.com/a.avif"))
        assertEquals(null, origin("pas une url"))
    }

    @Test fun `transparence seulement si le format peut en porter`() {
        // Scanner les pixels d'un JPEG est du travail perdu : il n'a pas de canal alpha.
        fun may(type: String?, head: ByteArray = ByteArray(0)) =
            com.pressia.data.local.formatMayHaveAlpha(type, head)
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0x00)
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x00)
        val gif = "GIF89a".toByteArray()
        // L'en-tête HTTP fait foi quand il est là.
        assertEquals(false, may("image/jpeg", png))
        assertEquals(false, may("image/jpg; charset=binary", png))
        assertEquals(true, may("image/png", jpeg))
        assertEquals(true, may("image/webp", jpeg))
        // Type muet : les premiers octets décident, un JPEG se reconnaît à FF D8 FF.
        assertEquals(false, may(null, jpeg))
        assertEquals(false, may("application/octet-stream", jpeg))
        assertEquals(true, may(null, png))
        assertEquals(true, may(null, gif))
        // Rien de reconnaissable : on scanne (un logo aplati coûte plus qu'un scan).
        assertEquals(true, may(null, ByteArray(0)))
        assertEquals(true, may(null, byteArrayOf(1, 2, 3)))
    }

    @Test fun `cause d une image en echec`() {
        // Le détail de fin de synchro nomme la cause : un code HTTP, un délai, un hôte mort.
        fun cause(e: Throwable?) = com.pressia.data.local.imageFailureCause(e)
        assertEquals("délai dépassé", cause(java.net.SocketTimeoutException()))
        // Délai total d'un appel OkHttp (« timeout ») : une image lourde, pas une panne.
        assertEquals("délai dépassé", cause(java.io.InterruptedIOException("timeout")))
        assertEquals("hôte introuvable", cause(java.net.UnknownHostException("x")))
        assertEquals("connexion coupée", cause(java.net.SocketException()))
        assertEquals("connexion impossible", cause(java.io.IOException()))
        // Au-delà du plafond de 10 Mo, c'est la taille le problème, pas le réseau.
        assertEquals("image trop lourde", cause(com.pressia.data.local.ImageTooLargeException()))
        assertEquals("échec", cause(null))
    }

    @Test fun `html d article plafonne a l ecriture`() {
        // Une ligne plus grosse que la fenêtre de curseur d'Android (~2 Mo) rend la requête
        // illisible : « Couldn't read row 54, col 0 from CursorWindow » sur la liste d'articles.
        assertNull(capArticleHtml(null))
        assertEquals("court", capArticleHtml("court"))
        assertEquals("", capArticleHtml(""))
        val long = "a".repeat(MAX_ARTICLE_HTML + 10)
        assertEquals(MAX_ARTICLE_HTML, capArticleHtml(long)!!.length)
        assertEquals(MAX_ARTICLE_HTML, capArticleHtml("a".repeat(MAX_ARTICLE_HTML))!!.length)
    }

    @Test fun `meme flux ecrit avec http ou une barre finale`() {
        // Même adresse, autre écriture : c'est le même flux, l'ajout doit être refusé comme
        // doublon (une base porte l'une, la saisie arrive avec l'autre).
        val ref = com.pressia.data.remote.feedUrlKey("https://www.minimachines.net/feed")
        assertEquals(ref, com.pressia.data.remote.feedUrlKey("http://www.minimachines.net/feed/"))
        assertEquals(ref, com.pressia.data.remote.feedUrlKey("https://www.minimachines.net/feed//"))
        assertEquals(ref, com.pressia.data.remote.feedUrlKey("HTTPS://www.minimachines.net/feed"))
        // Avec ou sans « www. » : même site, même flux.
        assertEquals(ref, com.pressia.data.remote.feedUrlKey("https://minimachines.net/feed"))
        assertEquals(ref, com.pressia.data.remote.feedUrlKey("HTTP://WWW.minimachines.net/feed/"))
        // La casse non plus ne distingue deux flux.
        assertEquals(ref, com.pressia.data.remote.feedUrlKey("https://WWW.MiniMachines.NET/FEED"))
        // Le chemin, lui, reste distinct : deux flux peuvent cohabiter sur le même hôte.
        assertNotEquals(ref, com.pressia.data.remote.feedUrlKey("https://www.minimachines.net/actu/feed"))
        // Un abonnement de compte porte son URL derrière « feed/ » : la même clé en sort, ce qui
        // fait qu'un OPML réimporté ne double pas un flux déjà suivi chez un agrégateur.
        assertEquals(ref, com.pressia.data.remote.feedUrlKey("feed/https://www.minimachines.net/feed"))
        assertEquals(ref, com.pressia.data.remote.feedUrlKey("feed/http://www.minimachines.net/feed/"))
    }
    @Test fun `atom youtube - miniature et description dans media group`() {
        // YouTube niche ses médias dans `media:group` : le parcours des enfants directs ne les
        // voyait pas — la miniature et le résumé de chaque vidéo restaient vides.
        val xml = """<?xml version="1.0" encoding="UTF-8"?>
<feed xmlns:yt="http://www.youtube.com/xml/schemas/2015" xmlns:media="http://search.yahoo.com/mrss/" xmlns="http://www.w3.org/2005/Atom">
 <title>Chaine</title>
 <entry>
  <id>yt:video:abc</id>
  <title>Une video</title>
  <link rel="alternate" href="https://www.youtube.com/watch?v=abc"/>
  <author><name>Chaine</name></author>
  <published>2026-10-21T16:19:38+00:00</published>
  <updated>2026-10-21T18:06:20+00:00</updated>
  <media:group>
   <media:content url="https://www.youtube.com/v/abc?version=3" type="application/x-shockwave-flash" width="640" height="390"/>
   <media:thumbnail url="https://i4.ytimg.com/vi/abc/hqdefault.jpg" width="480" height="360"/>
   <media:description>Le resume de la video</media:description>
  </media:group>
 </entry>
</feed>"""
        val arts = LocalRssFetcher.parse(xml, "yt")
        assertEquals(1, arts.size)
        assertEquals("Une video", arts[0].title)
        assertEquals("https://www.youtube.com/watch?v=abc", arts[0].url)
        // Le lecteur Flash de `media:content` n'est pas une image : c'est la vignette qui gagne.
        assertEquals("https://i4.ytimg.com/vi/abc/hqdefault.jpg", arts[0].imageUrl)
        assertEquals("<p>Le resume de la video</p>", arts[0].summary)
        // La date de publication prime sur la date de modification.
        assertEquals(java.time.Instant.parse("2026-10-21T16:19:38Z").toEpochMilli(), arts[0].published)
    }
    @Test fun `description youtube - paragraphes, liens et intertitres`() {
        // Le flux livre la description en texte nu, retours à la ligne compris : elle doit
        // rester lisible (paragraphes, sauts de ligne, liens cliquables, séparateurs retirés).
        val desc = "Intro &amp; news\n\n🛒 BOUTIQUE 🛒\n______\n- Offre ► https://ex.com/a.\n- Suite\n\n#Tag1 #Tag2\nMerci !"
        val xml = """<?xml version="1.0" encoding="UTF-8"?>
<feed xmlns:media="http://search.yahoo.com/mrss/" xmlns="http://www.w3.org/2005/Atom">
 <entry><title>V</title><link rel="alternate" href="https://www.youtube.com/watch?v=dQw4w9WgXcQ"/>
  <media:group><media:description>$desc</media:description></media:group>
 </entry>
</feed>"""
        val html = LocalRssFetcher.parse(xml, "yt").single().summary.orEmpty()
        assertTrue(html.contains("<p>Intro &amp; news</p>"))
        // Une ligne d'intitulé isolée devient un intertitre ; le séparateur reste, en légende.
        assertTrue(html.contains("<h3>🛒 BOUTIQUE 🛒</h3>"))
        assertTrue(html.contains("<figcaption>______</figcaption>"))
        // Les lignes d'un même bloc gardent leur retour et l'adresse devient un lien.
        assertTrue(html.contains(
            "<p>- Offre ► <a href=\"https://ex.com/a\">https://ex.com/a</a>.<br>- Suite</p>"
        ))
        // Les hashtags ouvrent leur page YouTube (minuscules) ; le # collé à une URL n'en fait pas un.
        assertTrue(html.contains(
            "<p><a href=\"https://www.youtube.com/hashtag/tag1\">#Tag1</a> " +
                "<a href=\"https://www.youtube.com/hashtag/tag2\">#Tag2</a><br>Merci !</p>"
        ))
        // Le rendu de l'article retrouve les blocs et le lien cliquable.
        val blocks = com.pressia.ui.articleBlocks(html, "https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        assertTrue(blocks.any { it is com.pressia.ui.ABlock.V })
        val body = blocks.filterIsInstance<com.pressia.ui.ABlock.T>()
        assertTrue(body.any { it.kind == com.pressia.ui.ABlock.Kind.Title3 && it.text == "🛒 BOUTIQUE 🛒" })
        assertTrue(body.any { b -> b.links.any { it.url == "https://ex.com/a" } && b.text.contains("\n") })
    }
    @Test fun `titre du flux youtube - nom de la chaine`() {
        // Le titre de la racine est le nom de la chaîne : c'est lui qui doit être affiché à la
        // place de l'URL (« youtube.com »), seule étiquette possible d'un flux saisi à la main.
        val xml = """<?xml version="1.0" encoding="UTF-8"?>
<feed xmlns:yt="http://www.youtube.com/xml/schemas/2015" xmlns="http://www.w3.org/2005/Atom">
 <title>Talks with a Spy</title>
 <entry><id>yt:video:abc</id><title>Une video</title>
  <link rel="alternate" href="https://www.youtube.com/watch?v=abc"/></entry>
</feed>"""
        val parsed = LocalRssFetcher.parseFeed(xml, "yt")
        assertEquals("Talks with a Spy", parsed.title)
        assertEquals(1, parsed.articles.size)
        // Le titre d'une entrée ne se confond pas avec celui du flux.
        assertEquals("Une video", parsed.articles[0].title)
    }
    @Test fun `titre du flux rss classique - nom du site`() {
        val xml = """<rss><channel><title>Le Comptoir du Hardware</title>
            <item><title>T1</title><link>https://ex.com/1</link></item></channel></rss>"""
        assertEquals("Le Comptoir du Hardware", LocalRssFetcher.parseFeed(xml, "f1").title)
    }
    @Test fun `la vignette connue est conservee quand le flux ne la renvoie plus`() {
        // Feedly ne renvoie son champ « visual » que sur les entrées récentes : une entrée rejouée
        // sans image effaçait celle déjà affichée, et la vignette disparaissait de la liste à
        // chaque synchronisation.
        val stored = com.pressia.data.local.ArticleEntity(
            id = "a1", feedId = "f1", title = "T1", imageUrl = "https://ex.com/i.jpg")
        val prev = com.pressia.data.local.ArticleFlags(
            id = "a1", starred = false, laterSaved = false, imageCached = true,
            imageUrl = "https://ex.com/i.jpg")
        val sansImage = stored.copy(imageUrl = null)
        assertEquals("https://ex.com/i.jpg", mergeIncomingArticle(sansImage, prev, false).imageUrl)
        // Une image nouvelle remplace l'ancienne.
        val nouvelle = stored.copy(imageUrl = "https://ex.com/j.jpg")
        assertEquals("https://ex.com/j.jpg", mergeIncomingArticle(nouvelle, prev, false).imageUrl)
        // Sans état antérieur, l'article entrant fait foi.
        assertNull(mergeIncomingArticle(sansImage, null, false).imageUrl)
    }
    @Test fun `readability garde le contenu principal`() {
        val html = "<html><body><nav>menu</nav><article><p>un</p><p>deux trois quatre cinq six sept huit neuf dix onze douze</p><p>encore du texte long pour scorer</p></article></body></html>"
        val out = Readability.extract(html, "https://ex.com")
        assertTrue(out.contains("deux"))
    }
    @Test fun `readability next - le corps du post, pas les commentaires`() {
        // Page Next : le corps est dans #next-single-post, les commentaires dans un autre
        // conteneur (`article` les englobe tous et ramenait 37 810 car. pour 4 811 de vrai corps).
        val comments = (1..6).joinToString("") { "<p>Commentaire $it, avis d'un lecteur sur la taxe.</p>" }
        val html = """<html><body><article>
            <div class="next-comments" id="comments">$comments</div>
            <div id="next-single-post">
                <p>Premier paragraphe du corps de l'article, avec le contenu journalistique.</p>
                <p>Second paragraphe du corps, lui aussi détaillé et informatif.</p>
                <h3>Un sous-titre du corps</h3>
                <ul><li>Un point de la liste</li></ul>
            </div>
        </article></body></html>"""
        val out = Readability.extract(html, "https://next.ink/264997/x/")
        assertTrue("le corps doit être extrait", out.contains("Premier paragraphe du corps"))
        assertTrue("les titres et listes du corps suivent", out.contains("sous-titre"))
        assertFalse("les commentaires ne doivent pas être extraits", out.contains("Commentaire"))
    }
    @Test fun `readability prefere le corps d'article au formulaire newsletter (cas Frandroid)`() {
        // `article-content--has-sidebar` contient « sidebar » : le filtre anti-bruit ne doit pas
        // l'écarter, sinon c'est le formulaire newsletter (texte « consentement ») qui gagne et
        // l'extraction est classée « mur de consentement » puis bloquée.
        val body = (1..6).joinToString("") { "<p>Paragraphe $it du vrai article Frandroid avec du contenu journalistique détaillé et informatif.</p>" }
        val html = """<html><body><article class="container">
            <div class="columns"><div class="column container-with-sidebar">
            <div class="article-content article-content--has-sidebar">$body</div>
            <div class="mb-5 mt-4-mobile mt-4"><p>Votre newsletter personnalisée</p><p>Les données transmises par le biais de ce formulaire sont destinées à Humanoid afin de vous informer de nos actualités. Nous utilisons des cookies pour la prospection commerciale et vous pouvez retirer votre consentement à tout moment. Pour plus d'informations, lisez notre politique de protection des données.</p></div>
            </div></div></article></body></html>"""
        val out = Readability.extract(html, "https://www.frandroid.com/")
        assertTrue("le vrai corps doit être extrait", out.contains("vrai article Frandroid"))
        assertFalse("la newsletter ne doit pas être extraite", out.contains("newsletter personnalisée"))
        assertFalse(Readability.isConsentWallText(org.jsoup.Jsoup.parse(out).text()))
    }
    @Test fun `readability ecarte une colonne de titres (densite de liens)`() {
        // Cas MacGeneration : la colonne « derniers articles » a beaucoup de <p> courts (des
        // titres) et gagnait le comptage. Plus de la moitié de son texte est en liens : elle
        // doit être écartée, sinon c'est elle qui est extraite à la place de l'article.
        val teasers = (1..12).joinToString("") {
            "<article class=\"teaser\"><a href=\"/t$it\"><p>Titre $it de la colonne</p></a></article>"
        }
        val html = """<html><body><main class="w-full"><div class="grid">
            <article class="post">
                <p>Premier paragraphe du vrai article MacGeneration, avec du contenu journalistique.</p>
                <p>Deuxième paragraphe du vrai article, également informatif et détaillé.</p>
                <p>Troisième paragraphe du vrai article pour tenir la distance.</p>
            </article>
            <div class="news-sidebar"><div class="teasers-grid">$teasers</div></div>
        </div></main></body></html>"""
        val out = Readability.extract(html, "https://www.macg.co/")
        assertTrue("le corps doit être extrait", out.contains("Premier paragraphe du vrai article"))
        assertFalse("la colonne ne doit pas être extraite", out.contains("Titre 1 de la colonne"))
    }

    @Test fun `readability prefere l'article au volet de connexion (cas p-nintendo)`() {
        // Le volet de connexion masqué en CSS a 10 <p> courts et gagnait le score générique :
        // l'extraction ne rendait que « Connectez-vous… ». Le corps est dans un <div> nu.
        val modal = (1..10).joinToString("") { "<p>Ligne de connexion $it, courte.</p>" }
        val body = "Le corps de l'article, écrit en div nu, avec du texte long et informatif. ".repeat(10)
        val html = """<html><body>
            <div id="myModal" class="reveal-modal"><div class="box monpn auth">$modal</div></div>
            <article><h1>Un titre d'article</h1><p>Le chapeau de l'article.</p>
                <div>$body<br>Une seconde ligne du corps.</div></article>
            </body></html>"""
        val out = Readability.extract(html, "https://www.p-nintendo.com/")
        assertTrue("le corps de l'article doit être extrait", out.contains("Le corps de l'article"))
        assertFalse("le volet de connexion ne doit pas l'être", out.contains("Ligne de connexion"))
        // Texte nu rendu en paragraphes, sinon l'écran article le perdrait.
        assertTrue("le texte nu devient un paragraphe", out.contains("<p>Le corps de l'article"))
    }

    @Test fun `readability forums - premier message du sujet, pas une reponse`() {
        // Fil Invision (« News fr ») : le sujet est le premier message ; les réponses, plus
        // longues (5 <p>), gagnaient le score générique. Le premier message est en texte nu.
        val news = "La news du sujet, en texte nu, sans paragraphe. ".repeat(8)
        val replies = (1..5).joinToString("") {
            "<p>Réponse $it du fil, plus longue et détaillée que la news.</p>"
        }
        val html = """<html><body><div id="content">
            <div class="post" id="post-1"><div>$news</div></div>
            <div class="topic_reply"><div class="post" id="post-2">$replies</div></div>
            </div></body></html>"""
        val out = Readability.extract(html, "https://www.logic-sunrise.com/")
        assertTrue("le premier message doit être extrait", out.contains("La news du sujet"))
        assertFalse("les réponses ne doivent pas l'être", out.contains("Réponse 1 du fil"))
        assertTrue("le texte nu devient un paragraphe", out.contains("<p>La news du sujet"))
    }

    @Test fun `readability prefere le corps a son conteneur avec colonne`() {        // Peu de titres : le conteneur `main` garde une densité de liens acceptable et gagne au
        // score. Le <article> qui porte la moitié de son texte doit alors être préféré — sinon
        // les « derniers articles » de la colonne suivent l'article.
        val teasers = (1..3).joinToString("") {
            "<article class=\"teaser\"><a href=\"/t$it\"><p>Titre $it de la colonne</p></a></article>"
        }
        val html = """<html><body><main class="w-full"><div class="grid">
            <article class="post">
                <p>Premier paragraphe du vrai article, avec du contenu journalistique.</p>
                <p>Deuxième paragraphe du vrai article, également informatif.</p>
                <p>Troisième paragraphe du vrai article pour tenir la distance.</p>
            </article>
            <div class="news-sidebar"><div class="teasers-grid">$teasers</div></div>
        </div></main></body></html>"""
        val out = Readability.extract(html, "https://www.macg.co/")
        assertTrue("le corps doit être extrait", out.contains("Premier paragraphe du vrai article"))
        assertFalse("la colonne ne doit pas suivre l'article", out.contains("Titre 1 de la colonne"))
    }

    @Test fun `page anti-robot detectee comme bloquee`() {
        val html = "<html><body><div><p>A required part of this site couldn't load. " +
            "This may be due to a browser extension, network issues, or browser settings.</p></div></body></html>"
        assertTrue(Readability.isBlockedPage(html))
        // Apostrophe typographique (cas réel Le Monde)
        val html2 = html.replace("couldn't", "couldn’t")
        assertTrue(Readability.isBlockedPage(html2))
        assertFalse(Readability.isUsableFull("<div><p>$html</p></div>"))
    }
    @Test fun `vrai article non detecte comme bloque`() {
        val paras = (1..30).joinToString("") { "<p>Paragraphe $it avec du contenu journalistique assez long pour simuler un article réel et dépasser le seuil de détection.</p>" }
        val html = "<html><body><article><h1>Titre</h1>$paras</article></body></html>"
        assertFalse(Readability.isBlockedPage(html))
    }
    @Test fun `article court parlant de cloudflare n'est pas bloque`() {
        // Un vrai article de 2 500 caractères sur une panne Cloudflare a des paragraphes : un
        // marqueur isolé ne doit plus suffire à le déclarer bloqué (les murs anti-robot n'ont
        // pas cette structure).
        val paras = (1..6).joinToString("") {
            "<p>Cloudflare a subi une panne ce matin, et les sites clients ont répondu une erreur $it. " +
                "L'incident a duré environ trente minutes avant un retour progressif à la normale.</p>"
        }
        val html = "<html><body><article><h1>Panne Cloudflare</h1>$paras</article></body></html>"
        assertFalse(Readability.isBlockedPage(html))
    }
    @Test fun `un extrait court reste utilisable`() {
        // Une brève réelle de 150 caractères ne doit plus être rejetée comme « page bloquée ».
        val breve = "La liaison ferroviaire a repris ce matin après deux jours d'interruption. " +
            "Les trains circulent à nouveau avec un léger retard, selon la compagnie."
        assertTrue(Readability.isUsableFull("<p>$breve</p>"))
    }
    @Test fun `backup des lus borne a l'historique`() {
        val rows = listOf(
            com.pressia.data.local.LocalReadRow("a", "f", null, 1_000L),
            com.pressia.data.local.LocalReadRow("b", "f", null, 5_000L),
            // Date inconnue : la rétention la garde, la copie doit la garder aussi.
            com.pressia.data.local.LocalReadRow("c", "f", null, 0L)
        )
        // Fenêtre illimitée : tout part.
        assertEquals(listOf("a", "b", "c"), com.pressia.data.readStatesWithinHistory(rows, 0L).map { it.id })
        // Fenêtre à 2 000 : le vieux lu n'est plus sauvegardé, la date inconnue reste.
        assertEquals(listOf("b", "c"), com.pressia.data.readStatesWithinHistory(rows, 2_000L).map { it.id })
        // « Sans limite » (0) : la copie automatique est bornée à 12 mois.
        val now = 1_700_000_000_000L
        assertEquals(historyCutoffMs(now, 12), autoBackupReadSince(now, 0))
        assertEquals(historyCutoffMs(now, 3), autoBackupReadSince(now, 3))
    }
    @Test fun `boilerplate paywall detecte`() {
        val paywall = "La suite est réservée à nos abonnés. Votre carte bancaire a expiré. " +
            "La suite est réservée à nos abonnés. Déjà abonné ? Se connecter. " +
            "Envie de lire la suite ? Abonnez-vous pour profiter en intégralité de tous nos articles. " +
            "Abonnez-vous pour profiter en intégralité. " +
            "Texte de remplissage supplémentaire pour dépasser trois cents caractères sans ajouter de vrai contenu journalistique. ".repeat(3)
        assertTrue(Readability.isPaywalledText(paywall))
        assertFalse(Readability.isUsableFull("<div>$paywall</div>"))
    }
    @Test fun `vrai article utilisable comme complet`() {
        val paras = (1..10).joinToString("") { "<p>Paragraphe $it avec du vrai contenu journalistique détaillé et informatif sur l'actualité du jour.</p>" }
        assertTrue(Readability.isUsableFull("<div>$paras</div>"))
        assertFalse(Readability.isPaywalledText("Court extrait RSS sans appel à l'abonnement."))
    }
    @Test fun `mur de consentement cookies detecte`() {
        val consent = "Les données transmises par le biais du présent formulaire sont destinées à Humanoid " +
            "afin de vous informer de nos actualités. Ce contenu est bloqué car vous n'avez pas accepté les cookies et autres traceurs. " +
            "Vous gardez la possibilité de retirer votre consentement à tout moment. " +
            "Nous utilisons des cookies pour la prospection commerciale et la gestion de la relation client. " +
            "Pour plus d'informations, nous vous invitons à lire notre politique de protection des données. ".repeat(2)
        assertTrue(Readability.isConsentWallText(consent))
        assertFalse(Readability.isUsableFull("<div>$consent</div>"))
    }
    @Test fun `bannière de consentement courte reste bloquée`() {
        // 120–199 caractères : `isUsableFull` accepte désormais ce format, donc le détecteur de
        // consentement doit descendre au même plancher, sinon la bannière devenait le corps.
        val short = "Nous utilisons des cookies et autres traceurs pour mesurer l'audience. " +
            "Gérer les options de consentement ou j'accepte tout. Politique de protection des données."
        assertTrue(Readability.isConsentWallText(short))
        assertFalse(Readability.isUsableFull("<div>$short</div>"))
    }
    @Test fun `urls oauth bien formees`() {
        val f = OAuth.feedlyAuthUrl("CID", "pressia://oauth/feedly")
        assertTrue(f.contains("feedly.com/v3/auth/auth") && f.contains("client_id=CID"))
        val i = OAuth.inoreaderAuthUrl("APP", "pressia://oauth/inoreader")
        assertTrue(i.contains("inoreader.com/oauth2/auth") && i.contains("client_id=APP"))
    }
    @Test fun `parse redirect oauth`() {
        val ok = OAuth.parseRedirect("pressia://oauth/feedly?code=ABC123&state=feedly", "pressia://oauth/feedly")
        assertEquals("ABC123", ok?.code)
        assertNull(OAuth.parseRedirect("https://feedly.com/", "pressia://oauth/feedly"))
        val denied = OAuth.parseRedirect("pressia://oauth/feedly?error=access_denied", "pressia://oauth/feedly")
        assertEquals("access_denied", denied?.error)
        // Frontière d'autorité : le préfixe ne suffit pas, le caractère suivant doit être une
        // séparateur (`/`, `?`, `#`) ou la fin de l'URL. Un `startsWith` seul acceptait
        // `pressia://oauthxyz` pour la base `pressia://oauth`.
        assertNull(OAuth.parseRedirect("pressia://oauthxyz?code=A", "pressia://oauth"))
        assertNull(OAuth.parseRedirect("pressia://oauth/feedlyEVIL?code=A", "pressia://oauth/feedly"))
        // Les formes légitimes passent.
        assertEquals("A", OAuth.parseRedirect("pressia://oauth?code=A", "pressia://oauth")?.code)
        assertNotNull(OAuth.parseRedirect("pressia://oauth/feedly", "pressia://oauth/feedly"))
    }
    @Test fun `retour oauth accepte seulement les deux services`() {
        assertEquals("feedly", OAuth.oauthService(listOf("feedly"), null))
        assertEquals("inoreader", OAuth.oauthService(emptyList(), "inoreader"))
        assertEquals("feedly", OAuth.oauthService(emptyList(), null))
        // Une application tierce peut envoyer n'importe quel chemin : il est refusé.
        assertNull(OAuth.oauthService(listOf("autre"), null))
        assertNull(OAuth.oauthService(emptyList(), "https://exemple.test"))
    }

    // ---- Session Inoreader capturée dans une WebView ------------------------------------
    @Test fun `auth inoreader - cookie prefixe contre jeton oauth`() {
        // Un jeton préfixé `cookie:` est une session web.
        assertEquals(
            InoreaderAuth.WebCookie("al=abc; ssid=def"),
            inoreaderAuth(INOREADER_COOKIE_PREFIX + "al=abc; ssid=def")
        )
        // Un en-tête Cookie collé à la main, sans préfixe, est reconnu à sa forme.
        assertEquals(InoreaderAuth.WebCookie("al=abc; ssid=def"), inoreaderAuth("al=abc; ssid=def"))
        // Un jeton OAuth reste un jeton OAuth, même avec un `=` de remplissage.
        assertEquals(InoreaderAuth.OAuth("ya29.abc=="), inoreaderAuth("ya29.abc=="))
        assertNull(inoreaderAuth(null))
        assertNull(inoreaderAuth("  "))
        assertNull(inoreaderAuth(INOREADER_COOKIE_PREFIX))
    }
    @Test fun `cookies de session - al reconnu, drapeaux ecartes`() {
        val header = "al=aaaaaaaaaaaaaaaa; ssid=bbbbbbbbbbbbbbbb; _ga=GA1.1.123; pl=1"
        assertTrue(inoreaderCookieHasSession(header))
        assertFalse(inoreaderCookieHasSession("_ga=GA1.1.123; _gcl_au=1.1.9"))
        assertFalse(inoreaderCookieHasSession("al="))
        assertFalse(inoreaderCookieHasSession(null))
        // Candidats : l'en-tête complet d'abord, puis la vue réduite aux cookies de session.
        val cands = inoreaderCookieCandidates(header)
        assertEquals(header, cands[0])
        assertEquals("al=aaaaaaaaaaaaaaaa; ssid=bbbbbbbbbbbbbbbb", cands[1])
    }
    @Test fun `candidats cookie - vide ou sans session`() {
        assertTrue(inoreaderCookieCandidates(null).isEmpty())
        assertTrue(inoreaderCookieCandidates("").isEmpty())
        // Que des cookies publicitaires : l'en-tête complet reste le seul candidat.
        assertEquals(listOf("_ga=GA1.1.1"), inoreaderCookieCandidates("_ga=GA1.1.1"))
    }
    @Test fun `en-tete auth oauth inoreader au schema Reader`() {
        assertEquals("GoogleLogin auth=abc123", inoreaderAuthHeader("abc123"))
    }
    private fun httpError(code: Int): retrofit2.HttpException {
        val body = "".toResponseBody(null)
        return retrofit2.HttpException(retrofit2.Response.error<String>(code, body))
    }
    @Test fun `echec auth detecte 401 et 403`() {
        assertTrue(com.pressia.data.isAuthFailure(httpError(401)))
        assertTrue(com.pressia.data.isAuthFailure(httpError(403)))
        // Le reste est transitoire : pas d'alerte à reconnecter.
        assertFalse(com.pressia.data.isAuthFailure(httpError(404)))
        assertFalse(com.pressia.data.isAuthFailure(httpError(500)))
        assertFalse(com.pressia.data.isAuthFailure(java.io.IOException("coupure")))
        // Retrofit enveloppe souvent l'erreur d'origine.
        assertTrue(com.pressia.data.isAuthFailure(RuntimeException("x", httpError(401))))
    }

    private fun httpError429(vararg headers: Pair<String, String>): retrofit2.HttpException {
        val raw = okhttp3.Response.Builder()
            .code(429).message("Too Many Requests").protocol(okhttp3.Protocol.HTTP_1_1)
            .request(okhttp3.Request.Builder().url("https://cloud.feedly.com/v3/streams/contents").build())
            .apply { headers.forEach { (name, value) -> header(name, value) } }
            .build()
        return retrofit2.HttpException(
            retrofit2.Response.error<String>("".toResponseBody(null), raw)
        )
    }

    @Test fun `limite de debit detecte 429 et son delai`() {
        val hit = com.pressia.data.rateLimitOf(httpError429("Retry-After" to "120"), "Feedly")
        assertEquals(com.pressia.data.RateLimit("Feedly", 120L, "Retry-After"), hit)
        // Format réel de Feedly : pas de Retry-After, mais X-RateLimit-Reset (secondes).
        val feedly = com.pressia.data.rateLimitOf(
            httpError429("X-RateLimit-Limit" to "100000", "X-RateLimit-Count" to "100000", "X-RateLimit-Reset" to "23841"),
            "Feedly"
        )
        assertEquals(com.pressia.data.RateLimit("Feedly", 23841L, "X-RateLimit-Reset"), feedly)
        // Les deux présents : le standard gagne.
        val both = com.pressia.data.rateLimitOf(
            httpError429("Retry-After" to "60", "X-RateLimit-Reset" to "23841"), "Feedly"
        )
        assertEquals(com.pressia.data.RateLimit("Feedly", 60L, "Retry-After"), both)
        // Sans header ou illisible : 429 avéré, délai inconnu.
        assertEquals(com.pressia.data.RateLimit("Feedly", null, null), com.pressia.data.rateLimitOf(httpError429(), "Feedly"))
        assertEquals(com.pressia.data.RateLimit("Feedly", null, null), com.pressia.data.rateLimitOf(httpError429("X-RateLimit-Reset" to "soon"), "Feedly"))
        // Ni 429 ni enveloppé : rien à signaler (et jamais confondu avec un échec d'auth).
        assertNull(com.pressia.data.rateLimitOf(httpError(403), "Feedly"))
        assertNull(com.pressia.data.rateLimitOf(java.io.IOException("coupure"), "Feedly"))
        assertFalse(com.pressia.data.isAuthFailure(httpError429("Retry-After" to "120")))
        // Enveloppé : retrouvé via la chaîne des causes.
        assertEquals(com.pressia.data.RateLimit("Inoreader", 30L, "Retry-After"), com.pressia.data.rateLimitOf(RuntimeException("x", httpError429("Retry-After" to "30")), "Inoreader"))
    }

    @Test fun `message de limite avec delai du header`() {
        val withDelay = com.pressia.data.rateLimitMessage("Feedly", 120L, "Retry-After")
        assertTrue(withDelay.contains("Feedly") && withDelay.contains("429"))
        assertTrue(withDelay.contains("120") && withDelay.contains("2 min"))
        assertTrue(withDelay.contains("impossible"))
        val reset = com.pressia.data.rateLimitMessage("Feedly", 23841L, "X-RateLimit-Reset")
        assertTrue(reset.contains("X-RateLimit-Reset") && reset.contains("23841"))
        assertTrue(reset.contains("6 h"))
        val short = com.pressia.data.rateLimitMessage("Feedly", 20L, "Retry-After")
        assertTrue(short.contains("20 s"))
        val unknown = com.pressia.data.rateLimitMessage("Feedly", null, null)
        assertTrue(unknown.contains("429") && unknown.contains("quelques minutes"))
    }

    @Test fun `accueil vide quand tout est lu et filtre`() {
        val subs = listOf(
            com.pressia.data.local.SubscriptionEntity(id = "a", title = "A"),
            com.pressia.data.local.SubscriptionEntity(id = "b", title = "B")
        )
        // Aucun abonnement : autre message (« Aucun abonnement »), pas celui-ci.
        assertFalse(com.pressia.ui.allFeedsRead(emptyList(), emptyMap()))
        // Compteurs absents = zéro (carte pas encore chargée) : tout est lu.
        assertTrue(com.pressia.ui.allFeedsRead(subs, emptyMap()))
        assertTrue(com.pressia.ui.allFeedsRead(subs, mapOf("a" to 0, "b" to 0)))
        // Un seul non-lu suffit à remplir la page.
        assertFalse(com.pressia.ui.allFeedsRead(subs, mapOf("a" to 0, "b" to 3)))
    }
    @Test fun `comptes expires aller-retour`() {
        assertEquals("", com.pressia.data.encodeExpired(emptySet()))
        assertEquals("a#1,b#2", com.pressia.data.encodeExpired(setOf("b#2", "a#1", " ", "b#2")))
        assertEquals(setOf("a#1", "b#2"), com.pressia.data.parseExpired("a#1,b#2"))
        assertEquals(setOf("instapaper"), com.pressia.data.parseExpired(" instapaper ,,"))
        assertTrue(com.pressia.data.parseExpired(null).isEmpty())
        // Les pseudo-comptes Instapaper ne portent pas de dièse : le filtre par service
        // (reconnecté) ne les touche pas.
        assertEquals("instapaper", com.pressia.data.providerBase("instapaper"))
        assertEquals("feedly", com.pressia.data.providerBase("feedly#ab12"))
    }
    @Test fun `session web instapaper parsee (dossiers, tags, cle)`() {
        val s = com.pressia.data.remote.InstapaperWeb.parseSession(
            """{"user":{"id":42,"folders":[{"id":0,"title":"Home"},{"id":99,"title":"Recettes"}],"tags":[{"id":7,"name":"Cuisine","count":3}],"formKey":"FK"}}"""
        )
        assertEquals(listOf(com.pressia.data.remote.InstapaperWeb.Folder(99, "Recettes")), s?.folders)
        assertEquals(listOf(com.pressia.data.remote.InstapaperWeb.Tag(7, "Cuisine", 3)), s?.tags)
        assertEquals("FK", s?.formKey)
        // Variante snake_case + sans utilisateur = déconnecté.
        val s2 = com.pressia.data.remote.InstapaperWeb.parseSession(
            """{"user":{"folders":[],"tags":[],"form_key":"SK"}}"""
        )
        assertEquals("SK", s2?.formKey)
        assertNull(com.pressia.data.remote.InstapaperWeb.parseSession("""{"user":null}"""))
        assertNull(com.pressia.data.remote.InstapaperWeb.parseSession("pas du json"))
    }
    @Test fun `reponse post_v6 parsee (id, dossiers, tags)`() {
        val s = com.pressia.data.remote.InstapaperWeb.parseSaved(
            """{"bookmark_id":12345,"folders":[{"id":99,"name":"Recettes"}],"all_tags":[{"id":7,"name":"Cuisine","count":3}]}"""
        )
        assertEquals(12345L, s?.bookmarkId)
        assertEquals(listOf(com.pressia.data.remote.InstapaperWeb.Folder(99, "Recettes")), s?.folders)
        assertEquals(listOf(com.pressia.data.remote.InstapaperWeb.Tag(7, "Cuisine", 3)), s?.tags)
        assertNull(com.pressia.data.remote.InstapaperWeb.parseSaved("""{"bookmark_id":0}"""))
    }
    @Test fun `corps post_v6 et tags comme l'extension`() {
        val b = com.pressia.data.remote.InstapaperWeb.saveBody("https://x/y?a=b", "T+t")
        assertTrue(b.startsWith("gr=1&") && b.contains("u=https%3A%2F%2Fx%2Fy%3Fa%3Db") && b.contains("t=T%2Bt"))
        assertTrue(b.endsWith("&b="))
        val xsrf = com.pressia.data.remote.InstapaperWeb.extractXsrf(
            """<form action="/user/login" method="post"><input type="hidden" name="_xsrf" value="2|abc|def"/>"""
        )
        assertEquals("2|abc|def", xsrf)
        assertEquals("k2", com.pressia.data.remote.InstapaperWeb.formKey("a=1; form_key=k2; b=3", "IGNOREE"))
        assertEquals("SK", com.pressia.data.remote.InstapaperWeb.formKey("", "SK"))
        assertNull(com.pressia.data.remote.InstapaperWeb.formKey("", null))
    }
    @Test fun `action tags du site en JSON`() {
        // Le corps vient de la vraie fonction utilisée par l'envoi (et non d'un JSON recopié).
        val o = com.pressia.data.remote.InstapaperWeb.tagsBody(12345, listOf("Cuisine"))
        val action = org.json.JSONObject(o).getJSONArray("actions").getJSONObject(0)
        assertEquals("tags", action.getString("action"))
        assertEquals(12345L, action.getLong("bookmark_id"))
        assertEquals("Cuisine", action.getJSONArray("add_tags").getJSONObject(0).getString("name"))
    }
    @Test fun `mode instapaper persiste`() {        assertTrue("instapaper_mode" in entryNames())
        // Le drapeau de session web a été retiré : l'état vit dans les cookies de la WebView.
        assertFalse("instapaper_web" in entryNames())
        // Ni clé ni jeton : la session web n'a rien à protéger dans la sauvegarde.
        assertFalse("instapaper_token" in entryNames())
        assertFalse("instapaper_client_id" in entryNames())
    }
    @Test fun `pkce verificateur et defi bien formes`() {
        val v1 = OAuth.pkceVerifier()
        val v2 = OAuth.pkceVerifier()
        // 32 octets en base64url : 43 caractères, alphabet restreint, jamais deux fois pareil.
        assertEquals(43, v1.length)
        assertTrue(v1.matches(Regex("[A-Za-z0-9\\-_]{43}")))
        assertNotEquals(v1, v2)
        // Défi S256 stable et au bon format.
        val c = OAuth.pkceChallenge(v1)
        assertEquals(43, c.length)
        assertEquals(c, OAuth.pkceChallenge(v1))
        assertNotEquals(c, OAuth.pkceChallenge(v2))
    }
    @Test fun `couleur hex parsee utilisable`() {
        val c = com.pressia.ui.theme.parseHexColor("#FAFAFA")
        assertNotNull(c)
        // La couleur parsée doit supporter luminance() : avec le constructeur ULong elle était
        // corrompue et plantait (ArrayIndexOutOfBounds) au premier usage dans le thème.
        assertTrue(c!!.red > 0.97f && c.green > 0.97f && c.blue > 0.97f)
        assertTrue(c.luminance() > 0.9f)
        assertEquals("#FAFAFA", c.toHex())
        assertNull(com.pressia.ui.theme.parseHexColor("pas une couleur"))
        assertNull(com.pressia.ui.theme.parseHexColor("#12345"))
        // Le fond par défaut du thème jour est #D0D0CE.
        assertEquals("#D0D0CE", com.pressia.ui.theme.BACKGROUNDS.first { it.id == "default" }.light?.toHex())
    }
    @Test fun `nom de flux lisible`() {
        assertEquals("lemonde.fr", com.pressia.ui.prettyFeedTitle("https://www.lemonde.fr/rss/une.xml"))
        assertEquals("Mon blog", com.pressia.ui.prettyFeedTitle("Mon blog"))
        assertEquals("", com.pressia.ui.prettyFeedTitle(null))
    }
    @Test fun `favicon direct lit l icone declaree du site`() {
        // Tête réelle de Frandroid : plusieurs icônes (48, 192), apple-touch-icon, ms-tile
        // et splash screens → la 192 déclarée `rel="icon"` gagne.
        val head = "<link rel=\"manifest\" href=\"/pwa-manifest.json\">" +
            "<link rel=\"icon\" href=\"https://images.frandroid.com/x/cropped-60x60.png\" sizes=\"48x48\" />" +
            "<link rel=\"icon\" href=\"https://images.frandroid.com/x/cropped-192x192.png\" sizes=\"192x192\" />" +
            "<link rel=\"apple-touch-icon\" href=\"https://images.frandroid.com/x/cropped-180x180.png\" />" +
            "<link rel=\"mask-icon\" href=\"https://ex.com/mask.svg\" color=\"#000\" />" +
            "<meta name=\"msapplication-TileImage\" content=\"https://ex.com/tile.png\" />"
        assertEquals("https://images.frandroid.com/x/cropped-192x192.png",
            com.pressia.data.parseSiteIcon(head, "https://www.frandroid.com/"))
        // Href relatif + apple seule en repli.
        assertEquals("https://ex.com/icons/i.png",
            com.pressia.data.parseSiteIcon("<link REL=\"Apple-Touch-Icon\" href=\"/icons/i.png\">", "https://ex.com/blog/"))
        assertEquals("https://ex.com/blog/favicon.png",
            com.pressia.data.parseSiteIcon("<link rel='icon' href='favicon.png'>", "https://ex.com/blog/"))
        // Tête réelle de Dealabs : icônes SVG (clair/sombre), un ICO, et un apple-touch-icon PNG.
        // Le rendu SVG abandonnait l'image (couleurs CSS modernes) ; le PNG doit gagner.
        val dealabs = "<link rel=\"icon\" type=\"image/svg+xml\" href=\"/favicon.svg?v=2\" media=\"(prefers-color-scheme: light)\">" +
            "<link rel=\"icon\" type=\"image/svg+xml\" href=\"/favicon-dark.svg?v=2\" media=\"(prefers-color-scheme: dark)\">" +
            "<link rel=\"icon\" href=\"/favicon.ico?v=2\">" +
            "<link rel=\"apple-touch-icon\" href=\"https://www.dealabs.com/assets/img/appicon_cbea2.png\">"
        assertEquals("https://www.dealabs.com/assets/img/appicon_cbea2.png",
            com.pressia.data.parseSiteIcon(dealabs, "https://www.dealabs.com/"))
        // Rien de déclarable : null (l'appelant retombe sur l'icône du compte / /favicon.ico).
        assertNull(com.pressia.data.parseSiteIcon("<link rel=\"stylesheet\" href=\"/s.css\">", "https://ex.com/"))
        assertNull(com.pressia.data.parseSiteIcon("pas du html", "https://ex.com/"))
        // Ordre direct : résolue > compte > /favicon.ico ; cache aller-retour.
        assertEquals("https://site.com/real.png",
            com.pressia.data.directIconUrl("https://site.com/real.png", "https://cdn.com/old.png", "site.com"))
        assertEquals("https://cdn.com/old.png",
            com.pressia.data.directIconUrl(null, "https://cdn.com/old.png", "site.com"))
        assertEquals("https://site.com/favicon.ico",
            com.pressia.data.directIconUrl(null, null, "site.com"))
        val map = mapOf("a" to "https://x.com/i.png")
        assertEquals(map, com.pressia.data.parseResolved(com.pressia.data.encodeResolved(map)))
        assertTrue(com.pressia.data.parseResolved("corrompu").isEmpty())
        // Le compte garde la priorité en agrégateur, la résolue en direct.
        val sub = com.pressia.data.local.SubscriptionEntity(
            id = "f1", title = "x", url = "https://site.com/rss", siteUrl = "https://site.com",
            iconUrl = "https://cdn.com/old.png")
        assertEquals("https://cdn.com/old.png", com.pressia.ui.feedFaviconUrl(sub))
        assertEquals("https://site.com/real.png",
            com.pressia.ui.feedFaviconUrl(sub, direct = true, resolved = "https://site.com/real.png"))
    }
    @Test fun `favicon depuis host`() {
        val sub = com.pressia.data.local.SubscriptionEntity(
            id = "https://www.lemonde.fr/rss/une.xml", title = "x",
            url = "https://www.lemonde.fr/rss/une.xml", siteUrl = "https://www.lemonde.fr")
        assertEquals("https://www.google.com/s2/favicons?domain=lemonde.fr&sz=128",
            com.pressia.ui.feedFaviconUrl(sub))
        val withIcon = sub.copy(iconUrl = "https://ex.com/i.png")
        assertEquals("https://ex.com/i.png", com.pressia.ui.feedFaviconUrl(withIcon))
        assertNull(com.pressia.ui.feedFaviconUrl(null))
    }
    @Test fun `blocs article texte et images`() {
        val html = "<p>Intro.</p><p><img src=\"https://ex.com/a.jpg\"/></p><p>Suite du texte.</p>"
        val blocks = com.pressia.ui.articleBlocks(html, "https://ex.com")
        assertTrue(blocks.any { it is com.pressia.ui.ABlock.T && (it as com.pressia.ui.ABlock.T).text.contains("Intro") })
        assertTrue(blocks.any { it is com.pressia.ui.ABlock.I && (it as com.pressia.ui.ABlock.I).url == "https://ex.com/a.jpg" })
    }
    @Test fun `blocs article - liens dans le flux du texte`() {
        // Un lien du flux (YouTube, article lié…) reste DANS le paragraphe : c'est une plage
        // cliquable du texte, pas un bloc à part — un bloc à part le ferait passer à la ligne au
        // milieu de la phrase.
        val html = "<p>Voir <a href=\"https://ex.com/article\">notre article</a> pour la suite.</p>"
        val blocks = com.pressia.ui.articleBlocks(html, "https://ex.com")
        assertEquals(1, blocks.size)
        val t = blocks.filterIsInstance<com.pressia.ui.ABlock.T>().first()
        assertEquals("Voir notre article pour la suite.", t.text)
        assertEquals(1, t.links.size)
        val l = t.links.first()
        assertEquals("notre article", t.text.substring(l.start, l.end))
        assertEquals("https://ex.com/article", l.url)
        // Un lien hors de tout paragraphe, lui, n'a pas de texte où se couler : bloc à part.
        val lonely = com.pressia.ui.articleBlocks(
            "<a href=\"https://ex.com/seul\">un lien seul</a>", "https://ex.com"
        )
        assertEquals("https://ex.com/seul", lonely.filterIsInstance<com.pressia.ui.ABlock.L>().first().url)
    }
    @Test fun `blocs article - texte en ligne et sous-blocs`() {
        // La mise en forme en ligne ne coupe pas le texte (son contenu était perdu : un <strong>
        // dans un paragraphe n'était ni texte, ni lien, ni média).
        val html = "<p>Un <strong>mot gras</strong>, un <em>mot italique</em> et " +
            "<span>une <a href=\"https://ex.com/x\">adresse</a></span>.</p>"
        val inline = com.pressia.ui.articleBlocks(html, "https://ex.com")
        assertEquals(1, inline.size)
        val t = inline.filterIsInstance<com.pressia.ui.ABlock.T>().first()
        assertEquals("Un mot gras, un mot italique et une adresse.", t.text)
        assertEquals("adresse", t.text.substring(t.links.first().start, t.links.first().end))
        // Un paragraphe dans un élément de liste est déjà pris par son parent : il ne doit pas
        // être compté deux fois.
        val nested = com.pressia.ui.articleBlocks("<ul><li><p>Un seul</p></li></ul>", "https://ex.com")
        assertEquals(1, nested.size)
        assertEquals("Un seul", nested.filterIsInstance<com.pressia.ui.ABlock.T>().first().text)
        // Deux paragraphes dans une citation restent deux blocs.
        val quoted = com.pressia.ui.articleBlocks("<blockquote><p>Un</p><p>Deux</p></blockquote>", "https://ex.com")
        assertEquals(2, quoted.size)
        // Un sous-bloc garde **son** genre : un <h3> dans une citation reste un titre (le genre
        // du parent ne doit pas écraser celui de la balise).
        val titleInQuote = com.pressia.ui.articleBlocks(
            "<blockquote><h3>Titre interne</h3><p>Texte</p></blockquote>", "https://ex.com"
        ).filterIsInstance<com.pressia.ui.ABlock.T>().first { it.text == "Titre interne" }
        assertEquals(com.pressia.ui.ABlock.Kind.Title3, titleInQuote.kind)
    }
    @Test fun `blocs article - genres de bloc et styles en ligne`() {
        // Le genre du bloc vient de la balise : un titre n'est pas un paragraphe, une puce porte
        // son point, une légende d'image se centre sous la photo.
        val html = "<h1>Titre 1</h1><h2>Titre 2</h2><h4>Titre 4</h4><ul><li>Point</li></ul>" +
            "<figure><img src=\"https://ex.com/a.jpg\"/><figcaption>Légende</figcaption></figure>" +
            "<blockquote>Citation</blockquote>"
        val blocks = com.pressia.ui.articleBlocks(html, "https://ex.com")
        fun kindOf(text: String) = blocks.filterIsInstance<com.pressia.ui.ABlock.T>()
            .first { it.text.contains(text) }.kind
        assertEquals(com.pressia.ui.ABlock.Kind.Title1, kindOf("Titre 1"))
        assertEquals(com.pressia.ui.ABlock.Kind.Title2, kindOf("Titre 2"))
        assertEquals(com.pressia.ui.ABlock.Kind.Title3, kindOf("Titre 4"))
        assertEquals(com.pressia.ui.ABlock.Kind.Bullet, kindOf("Point"))
        assertEquals(com.pressia.ui.ABlock.Kind.Caption, kindOf("Légende"))
        assertEquals(com.pressia.ui.ABlock.Kind.Quote, kindOf("Citation"))
        // Le gras et l'italique sont des plages du texte, pas des blocs à part.
        val styled = com.pressia.ui.articleBlocks(
            "<p>Un <strong>gras</strong> et un <em>italique</em>.</p>", "https://ex.com"
        ).filterIsInstance<com.pressia.ui.ABlock.T>().first()
        assertEquals("Un gras et un italique.", styled.text)
        assertEquals(2, styled.spans.size)
        val bold = styled.spans.first { it.bold }
        assertEquals("gras", styled.text.substring(bold.start, bold.end))
        val italic = styled.spans.first { it.italic }
        assertEquals("italique", styled.text.substring(italic.start, italic.end))
        // Le surlignage est une plage du texte, comme le gras et l'italique.
        val marked = com.pressia.ui.articleBlocks("<p>Un <mark>mot</mark> surligné.</p>", "https://ex.com")
            .filterIsInstance<com.pressia.ui.ABlock.T>().first()
        val hl = marked.spans.single { it.highlight }
        assertEquals("mot", marked.text.substring(hl.start, hl.end))
        // Le soulignement vient de la balise `u`/`ins` ou d'un style en ligne.
        val underlined = com.pressia.ui.articleBlocks(
            "<p>Un <u>souligne</u> et un <span style=\"text-decoration: underline\">par style</span>.</p>",
            "https://ex.com"
        ).filterIsInstance<com.pressia.ui.ABlock.T>().first()
        val ul = underlined.spans.filter { it.underline }
        assertEquals(2, ul.size)
        assertEquals(listOf("souligne", "par style"), ul.map { underlined.text.substring(it.start, it.end) })
        // Le barré vient des balises `s`/`del` ou du style `line-through`.
        val struck = com.pressia.ui.articleBlocks(
            "<p>Un <del>barre</del>, un <s>obsolete</s> et un " +
                "<span style=\"text-decoration: line-through\">par style</span>.</p>",
            "https://ex.com"
        ).filterIsInstance<com.pressia.ui.ABlock.T>().first()
        assertEquals(
            listOf("barre", "obsolete", "par style"),
            struck.spans.filter { it.strike }.map { struck.text.substring(it.start, it.end) }
        )
        // Souligné et barré à la fois (style qui demande les deux traits) : une seule plage.
        val both = com.pressia.ui.articleBlocks(
            "<p><span style=\"text-decoration: underline line-through\">deux</span></p>", "https://ex.com"
        ).filterIsInstance<com.pressia.ui.ABlock.T>().first().spans.single()
        assertTrue(both.underline && both.strike)
    }
    @Test fun `blocs article - tableau`() {
        // Un tableau était perdu entièrement : il devient un bloc, en-tête (th) à part.
        val html = "<p>Avant</p><table><tr><th>Col A</th><th>Col B</th></tr>" +
            "<tr><td>1</td><td>2</td></tr><tr><td>3</td><td>4</td></tr></table>"
        val blocks = com.pressia.ui.articleBlocks(html, "https://ex.com")
        val table = blocks.filterIsInstance<com.pressia.ui.ABlock.Table>().single()
        assertEquals(listOf("Col A", "Col B"), table.head)
        assertEquals(listOf(listOf("1", "2"), listOf("3", "4")), table.rows)
        // Sans <th>, tout est dans les lignes.
        val plain = com.pressia.ui.articleBlocks(
            "<table><tr><td>a</td><td>b</td></tr></table>", "https://ex.com"
        ).filterIsInstance<com.pressia.ui.ABlock.Table>().single()
        assertTrue(plain.head.isEmpty())
        assertEquals(listOf(listOf("a", "b")), plain.rows)
    }
    @Test fun `blocs article - video et iframe youtube`() {
        // Balise <video> : l'URL est celle de la vidéo, le poster est l'affiche.
        val html = "<p>Intro</p><video poster=\"https://ex.com/p.jpg\" src=\"https://ex.com/v.mp4\"></video>"
        val blocks = com.pressia.ui.articleBlocks(html, "https://ex.com")
        val video = blocks.filterIsInstance<com.pressia.ui.ABlock.V>().firstOrNull()
        assertNotNull(video)
        assertEquals("https://ex.com/v.mp4", video!!.url)
        assertEquals("https://ex.com/p.jpg", video.poster)
        // Iframe YouTube : l'identifiant de la vidéo sert à construire la miniature d'affiche.
        // (Un identifiant YouTube fait 11 caractères — le test en utilise un réaliste.)
        val yt = com.pressia.ui.articleBlocks(
            "<iframe src=\"https://www.youtube.com/embed/dQw4w9WgXcQ\"></iframe>", "https://ex.com"
        ).filterIsInstance<com.pressia.ui.ABlock.V>().firstOrNull()
        assertNotNull(yt)
        assertEquals("https://www.youtube.com/embed/dQw4w9WgXcQ", yt!!.url)
        assertEquals("https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg", yt.poster)
        // Une iframe est une PAGE web, pas un média : le lecteur intégré ne pourrait pas la lire,
        // le tap doit donc ouvrir le navigateur (drapeau `embed`).
        assertTrue(yt.embed)
        // Une balise <video>, elle, pointe un fichier média : lecteur intégré.
        assertFalse(video!!.embed)
        // Une iframe n'est pas forcément une vidéo : MiniMachines y met la carte d'un autre de ses
        // articles (`wp-embedded-content`), avec son titre. Elle doit donner un lien, pas un
        // lecteur noir que le tap ouvrirait dans le navigateur.
        val card = com.pressia.ui.articleBlocks(
            "<iframe src=\"https://www.minimachines.net/actu/x-141/embed#?secret=abc\" " +
                "title=\"MSI Cubi NUC WCG, un MiniPC Wildcat Lake\"></iframe>",
            "https://ex.com"
        )
        assertTrue(card.none { it is com.pressia.ui.ABlock.V })
        val link = card.filterIsInstance<com.pressia.ui.ABlock.L>().single()
        assertEquals("MSI Cubi NUC WCG, un MiniPC Wildcat Lake", link.text)
        assertTrue(link.url.startsWith("https://www.minimachines.net/actu/x-141/embed"))
        // Un vrai hôte de vidéo (Vimeo) garde, lui, le bloc lecteur.
        assertTrue(
            com.pressia.ui.articleBlocks("<iframe src=\"https://player.vimeo.com/video/123\"></iframe>", "https://ex.com")
                .any { it is com.pressia.ui.ABlock.V }
        )
        // Flux d'une chaîne YouTube : le corps n'est que la description, sans iframe. La vidéo
        // vient du lien de l'entrée (page de lecture) et prend la tête de l'article.
        val fromChannel = com.pressia.ui.articleBlocks(
            "Une description de vidéo.", "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        )
        val chVideo = fromChannel.first() as com.pressia.ui.ABlock.V
        assertEquals("https://www.youtube.com/embed/dQw4w9WgXcQ", chVideo.url)
        assertTrue(chVideo.embed)
        assertEquals("Une description de vidéo.", (fromChannel[1] as com.pressia.ui.ABlock.T).text)
        // Un article qui intègre déjà sa vidéo n'en reçoit pas une seconde.
        assertEquals(
            1,
            com.pressia.ui.articleBlocks(
                "<iframe src=\"https://www.youtube.com/embed/dQw4w9WgXcQ\"></iframe>",
                "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
            ).count { it is com.pressia.ui.ABlock.V }
        )
    }
    @Test fun `l'identifiant de chaine est lu dans la page d'une video youtube`() {
        val html = """<html><script>var p = {"videoId":"dQw4w9WgXcQ","channelId":"UCuAXFkgsw1L7xaCfnd5JJOw"};</script></html>"""
        assertEquals(
            "UCuAXFkgsw1L7xaCfnd5JJOw",
            com.pressia.data.remote.youtubeChannelIdFromVideoPage(html)
        )
        assertNull(com.pressia.data.remote.youtubeChannelIdFromVideoPage("<html></html>"))
        assertEquals(
            "https://www.youtube.com/feeds/videos.xml?channel_id=UCuAXFkgsw1L7xaCfnd5JJOw",
            com.pressia.data.remote.youtubeChannelFeedUrl("UCuAXFkgsw1L7xaCfnd5JJOw")
        )
    }
    @Test fun `identifiant youtube - toutes les formes d'url`() {
        // Les flux emploient toutes les écritures : il faut en extraire l'identifiant pour
        // rejouer la vidéo DANS l'application (WebView d'intégration) et pour son affiche.
        assertEquals("dQw4w9WgXcQ", com.pressia.ui.youtubeVideoId("https://www.youtube.com/embed/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", com.pressia.ui.youtubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", com.pressia.ui.youtubeVideoId("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", com.pressia.ui.youtubeVideoId("https://www.youtube.com/shorts/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", com.pressia.ui.youtubeVideoId("https://m.youtube.com/embed/dQw4w9WgXcQ?autoplay=1"))
        assertEquals("dQw4w9WgXcQ", com.pressia.ui.youtubeVideoId("https://WWW.YOUTUBE.COM/watch?v=dQw4w9WgXcQ"))
        // Ce n'est pas une vidéo YouTube : pas d'identifiant.
        assertNull(com.pressia.ui.youtubeVideoId("https://vimeo.com/123456"))
        assertNull(com.pressia.ui.youtubeVideoId("https://ex.com/embed/abc"))
        // L'affiche se déduit de l'identifiant.
        assertEquals("https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
            com.pressia.ui.youtubePosterUrl("https://www.youtube.com/embed/dQw4w9WgXcQ"))
        // Le lecteur est la page d'**intégration** de YouTube, dont les contrôles sont de vrais
        // éléments du document. C'est la seule présentation : la page `watch`, elle, se met en
        // pause toute seule (son lecteur se croit non visible) et n'offre aucun contrôle
        // utilisable en WebView.
        assertEquals("https://www.youtube.com/embed/dQw4w9WgXcQ",
            com.pressia.ui.youtubeEmbedUrl("dQw4w9WgXcQ"))
        // Le référent porte l'hôte historique de la page de lecture : YouTube refuse
        // `www.youtube.com` comme référent d'une intégration (« Erreur 152 »).
        assertEquals("https://m.youtube.com/", com.pressia.ui.youtubeReferer())
        // Habillage : le bloc 16/9 ne doit montrer que le lecteur.
        assertTrue(
            com.pressia.ui.youtubePlayerScript(com.pressia.ui.youtubeSiteCss())
                .contains("position:fixed")
        )
        assertTrue(com.pressia.ui.youtubeSiteCss().contains("56.25vw"))
        // L'interface du site (ses commandes) n'est servie qu'à un User-Agent de navigateur : la
        // WebView se présente avec celui-ci, pas avec le sien (`wv`).
        assertTrue(com.pressia.ui.youtubeBrowserUserAgent().contains("Chrome/"))
        assertFalse(com.pressia.ui.youtubeBrowserUserAgent().contains("wv"))
    }
    @Test fun `lecteur youtube - demarrage et plein ecran`() {
        val js = com.pressia.ui.youtubeSiteScript()
        // La page d'intégration n'a pas d'autoplay : la lecture vient de l'appui sur l'affiche.
        assertTrue(js.contains("playVideo"))
        assertTrue(js.contains("unMute"))
        // Le ⤢ du site demande le plein écran au navigateur, refusé dans une WebView : il est
        // détourné vers l'application, qui déplace la vue.
        assertTrue(js.contains("fullscreen-icon"))
        assertTrue(js.contains("PressIAHost"))
        // Déplacer la WebView coupe le média : l'état de lecture est retenu et la reprise
        // redemandée après coup (voir `PlayerFullscreen`).
        assertTrue(js.contains("pressiaResume"))
        // Le lecteur signale lecture/pause pour que le verrou écran éteint suive vraiment l'état.
        assertTrue(js.contains("PressIAHost.playing"))
        assertTrue(com.pressia.ui.youtubeSiteCss().contains("pressia-full"))
        // Le logo YouTube du lecteur mène à la page de lecture : elle sort dans l'application
        // YouTube, alors que l'intégration et sa géométrie restent dans la WebView.
        assertTrue(com.pressia.ui.youtubeWatchNavigation("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(com.pressia.ui.youtubeWatchNavigation("https://youtu.be/dQw4w9WgXcQ"))
        assertFalse(com.pressia.ui.youtubeWatchNavigation("https://www.youtube.com/embed/dQw4w9WgXcQ"))
        assertFalse(com.pressia.ui.youtubeWatchNavigation("https://consent.youtube.com/m?continue=1"))
    }
    @Test fun `blocs article texte nu conserve`() {
        // Flux qui livre le corps hors balise de bloc, relevé en vrai sur Les Numériques : nœuds
        // texte de premier niveau, un <br>, l'image, un autre <br>, la suite. Le texte doit
        // rester des deux côtés de l'image, dans l'ordre du document (avant le correctif, le
        // sélecteur ne trouvait que l'image et l'article s'affichait sans son corps).
        val html = "Notre comparatif de 204 voitures accueille le test de la voiture.<br>" +
            "<img src=\"https://ex.com/b.jpg\"><br>" +
            "Le bilan reste néanmoins assez positif au regard du tarif."
        val blocks = com.pressia.ui.articleBlocks(html, "https://ex.com")
        assertEquals(3, blocks.size)
        assertTrue(blocks[0] is com.pressia.ui.ABlock.T && (blocks[0] as com.pressia.ui.ABlock.T).text.startsWith("Notre comparatif"))
        assertTrue(blocks[1] is com.pressia.ui.ABlock.I && (blocks[1] as com.pressia.ui.ABlock.I).url == "https://ex.com/b.jpg")
        assertTrue(blocks[2] is com.pressia.ui.ABlock.T && (blocks[2] as com.pressia.ui.ABlock.T).text.contains("bilan"))
    }
    @Test fun `blocs article texte sous un div avec image`() {
        // Même défaut, un niveau plus bas : le texte est dans un `<div>` avec l'image (pas des
        // nœuds texte de premier niveau). Le sélecteur ne prenait que l'image, et l'article
        // s'affichait sans son corps.
        val html = "<div>Le corps de l'article commence ici." +
            "<img src=\"https://ex.com/b.jpg\">Et se termine là.</div>"
        val blocks = com.pressia.ui.articleBlocks(html, "https://ex.com")
        assertEquals(3, blocks.size)
        assertTrue(blocks[0] is com.pressia.ui.ABlock.T && (blocks[0] as com.pressia.ui.ABlock.T).text.startsWith("Le corps"))
        assertTrue(blocks[1] is com.pressia.ui.ABlock.I && (blocks[1] as com.pressia.ui.ABlock.I).url == "https://ex.com/b.jpg")
        assertTrue(blocks[2] is com.pressia.ui.ABlock.T && (blocks[2] as com.pressia.ui.ABlock.T).text.contains("termine"))
    }
    @Test fun `articles regroupes par jour avec entete`() {
        val now = 1_760_000_000_000L
        val day = 86_400_000L
        fun art(id: String, ts: Long) = com.pressia.data.local.ArticleEntity(
            id = id, feedId = "f", title = id, published = ts
        )
        val list = listOf(
            art("a", now - 1000L),
            art("b", now - 2000L),
            art("c", now - day - 1000L),
            art("d", now - day - 2000L)
        )
        val grouped = com.pressia.ui.groupByDay(list, now)
        // 2 en-têtes de jour + 4 articles
        assertEquals(6, grouped.size)
        val days = grouped.filterIsInstance<com.pressia.ui.StreamItem.Day>()
        assertEquals(2, days.size)
        assertEquals("Aujourd'hui", days[0].label)
        assertEquals(com.pressia.ui.dayKey(now - day), days[1].key)
        // les articles restent dans l'ordre
        assertEquals(listOf("a", "b", "c", "d"),
            grouped.filterIsInstance<com.pressia.ui.StreamItem.Art>().map { it.article.id })
    }
    @Test fun `libelle de jour relatif`() {
        val now = 1_760_000_000_000L
        assertEquals("Aujourd'hui", com.pressia.ui.dayLabel(com.pressia.ui.dayKey(now), now))
        assertEquals("Hier", com.pressia.ui.dayLabel(com.pressia.ui.dayKey(now - 86_400_000L), now))
    }
    @Test fun `libelle de jour relatif gere le passage a l heure d ete`() {
        val old = java.util.TimeZone.getDefault()
        try {
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Europe/Paris"))
            // 30 mars 2026 00:30 CEST : le 29 mars n'a duré que 23 heures.
            val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Paris")).apply {
                clear(); set(2026, java.util.Calendar.MARCH, 30, 0, 30, 0)
            }
            val now = cal.timeInMillis
            val yesterdayKey = com.pressia.ui.dayKey(
                java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Europe/Paris")).apply {
                    clear(); set(2026, java.util.Calendar.MARCH, 29, 12, 0, 0)
                }.timeInMillis
            )
            assertEquals("Hier", com.pressia.ui.dayLabel(yesterdayKey, now))
        } finally {
            java.util.TimeZone.setDefault(old)
        }
    }
    @Test fun `formats de date caches suivent le fuseau systeme`() {
        val old = java.util.TimeZone.getDefault()
        try {
            val ts = 1_767_268_800_000L // 1er janvier 2026 12:00 UTC
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("UTC"))
            val utc = com.pressia.ui.fmtTime(ts, java.util.Locale.FRANCE)
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Europe/Paris"))
            val paris = com.pressia.ui.fmtTime(ts, java.util.Locale.FRANCE)
            assertTrue(utc != paris)
        } finally {
            java.util.TimeZone.setDefault(old)
        }
    }
    @Test fun `image du flux déjà presente detectee comme doublon`() {
        assertTrue(com.pressia.ui.isSameImage("https://cdn.ex.com/photo.jpg?w=800", "https://cdn.ex.com/photo.jpg"))
        assertTrue(com.pressia.ui.isSameImage("//cdn.ex.com/photo.jpg", "https://www.cdn.ex.com/photo.jpg"))
        assertFalse(com.pressia.ui.isSameImage("https://cdn.ex.com/photo.jpg", "https://cdn.ex.com/autre.jpg"))
        assertFalse(com.pressia.ui.isSameImage("", "https://cdn.ex.com/photo.jpg"))
        // Variantes de recadrage (Les Numériques) et de taille (Next) : même photo que l'original,
        // la vignette du flux ne doit pas s'afficher en plus de l'image déjà dans le contenu.
        assertTrue(com.pressia.ui.isSameImage(
            "https://cdn.lesnumeriques.com/optim/native/26/262116/e4cbdc58-shokz__800_800__overflow.jpg",
            "https://cdn.lesnumeriques.com/optim/native/26/262116/e4cbdc58-shokz.jpg"))
        assertTrue(com.pressia.ui.isSameImage(
            "https://next.ink/wp-content/uploads/2026/10/Bd-givre-titre-1024x495.webp",
            "https://next.ink/wp-content/uploads/2026/10/Bd-givre-titre.webp"))
        // Deux photos différentes restent différentes (un simple suffixe n'est pas une variante).
        assertFalse(com.pressia.ui.isSameImage(
            "https://cdn.ex.com/photo-350x230.jpg", "https://cdn.ex.com/photo-2.jpg"))
    }
    @Test fun `version du flux preferee a l'extrait court`() {
        val base = com.pressia.data.local.ArticleEntity(
            id = "a", feedId = "f", title = "t",
            summary = "extrait court", content = "<p>" + "x".repeat(400) + "</p>")
        // Flux « complet » : son HTML est déjà lisible en entier, il fait foi.
        assertEquals(base.content, com.pressia.ui.feedHtml(base))
        // Flux qui ne donne qu'un petit extrait : c'est l'extrait qui s'affiche.
        val thin = base.copy(content = "<p>court</p>")
        assertEquals("extrait court", com.pressia.ui.feedHtml(thin))
        // Extraction en base : la version du flux mise de côté dans `summary` reprend la main.
        assertEquals("extrait court", com.pressia.ui.feedHtml(base.copy(fullFetched = true)))
    }
    @Test fun `duree de lecture lisible`() {
        assertEquals("0 s", com.pressia.data.fmtDuration(0))
        assertEquals("42 s", com.pressia.data.fmtDuration(42))
        assertEquals("4 min 05 s", com.pressia.data.fmtDuration(245))
        assertEquals("2 h 07 min", com.pressia.data.fmtDuration(7620))
    }
    @Test fun `periode stats`() {
        val now = 1_760_000_000_000L
        val day = com.pressia.data.startOfDay(now)
        // Aujourd'hui : depuis minuit, jusqu'à maintenant
        val d = com.pressia.data.statsRange(com.pressia.data.StatsPeriod.DAY, now = now)
        assertEquals(day, d[0]); assertEquals(now, d[1])
        // 7 jours : 7 jours glissants incluant aujourd'hui (minuit - 6 j)
        assertEquals(day - 6L * 86400_000L, com.pressia.data.statsRange(com.pressia.data.StatsPeriod.WEEK, now = now)[0])
        assertEquals(day - 29L * 86400_000L, com.pressia.data.statsRange(com.pressia.data.StatsPeriod.MONTH, now = now)[0])
        // Depuis le début : 1re lecture, ou 0 si l'app n'a jamais enregistré de lecture
        assertEquals(1_700_000_000_000L, com.pressia.data.statsRange(com.pressia.data.StatsPeriod.ALL, now = now, first = 1_700_000_000_000L)[0])
        assertEquals(0L, com.pressia.data.statsRange(com.pressia.data.StatsPeriod.ALL, now = now, first = 0L)[0])
        // L'année est prioritaire sur la période. `now` vaut octobre 2025 :
        // sur 2025 (année en cours) la borne haute est ramenée à maintenant.
        val c = java.util.Calendar.getInstance()
        c.clear(); c.set(2025, 0, 1, 0, 0, 0)
        val current = com.pressia.data.statsRange(com.pressia.data.StatsPeriod.WEEK, year = 2025, now = now)
        assertEquals(c.timeInMillis, current[0]); assertEquals(now, current[1])
        // Sur une année passée : borne haute = 1er janvier suivant moins 1 ms
        c.clear(); c.set(2024, 0, 1, 0, 0, 0)
        val past = com.pressia.data.statsRange(com.pressia.data.StatsPeriod.WEEK, year = 2024, now = now)
        assertEquals(c.timeInMillis, past[0])
        c.clear(); c.set(2025, 0, 1, 0, 0, 0)
        assertEquals(c.timeInMillis - 1, past[1])
        assertEquals("7d", com.pressia.data.StatsPeriod.of("7d").id)
        assertEquals(com.pressia.data.StatsPeriod.WEEK, com.pressia.data.StatsPeriod.of("inconnu"))
    }

    @Test fun `periode stats en jours calendaires malgre l heure d ete`() {
        val zone = java.util.TimeZone.getDefault()
        try {
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Europe/Paris"))
            // 28 octobre 2026, 12:00 heure de Paris : la fenetre de 7 jours traverse le
            // retour a l'heure d'hiver (25 octobre). Elle doit commencer le 22 a 00:00,
            // pas a 01:00 comme le faisait la soustraction de 6 x 24 h.
            val c = java.util.Calendar.getInstance()
            c.clear(); c.set(2026, java.util.Calendar.OCTOBER, 28, 12, 0, 0)
            val now = c.timeInMillis
            c.add(java.util.Calendar.DAY_OF_YEAR, -6)
            val expected = com.pressia.data.startOfDay(c.timeInMillis)
            assertEquals(
                expected,
                com.pressia.data.statsRange(com.pressia.data.StatsPeriod.WEEK, now = now)[0]
            )
            val old = com.pressia.data.startOfDay(now) - 6L * 86_400_000L
            assertEquals(expected + 3_600_000L, old)
        } finally {
            java.util.TimeZone.setDefault(zone)
        }
    }
    @Test fun `tri des flux par temps ou ouvertures`() {
        val f = listOf("a" to (10 to 1), "b" to (30 to 5), "c" to (20 to 3))
        assertEquals(listOf("b", "c", "a"), com.pressia.data.sortFeeds(f, com.pressia.data.FeedSort.TIME_DESC).map { it.first })
        assertEquals(listOf("a", "c", "b"), com.pressia.data.sortFeeds(f, com.pressia.data.FeedSort.TIME_ASC).map { it.first })
        assertEquals(listOf("b", "c", "a"), com.pressia.data.sortFeeds(f, com.pressia.data.FeedSort.OPENS_DESC).map { it.first })
        assertEquals(listOf("a", "c", "b"), com.pressia.data.sortFeeds(f, com.pressia.data.FeedSort.OPENS_ASC).map { it.first })
    }
    @Test fun `libelle court de jour stats`() {
        assertEquals("jeu. 1/10", com.pressia.data.dayLabelShort("2026-10-01", java.util.Locale.FRANCE))
        // Le mois passe devant en anglais (sinon « 1/10 » se lit 10 janvier).
        assertEquals("Thu 10/1", com.pressia.data.dayLabelShort("2026-10-01", java.util.Locale.ENGLISH))
        assertTrue(com.pressia.data.dayLabelShort("n-importe").contains("n-importe"))
    }
    @Test fun `sections de sauvegarde et secrets`() {
        assertEquals(listOf("prefs", "stats", "accounts", "read", "rules"), com.pressia.data.Sections.ALL)
        // Les secrets ne sont jamais exportés implicitement. Le jeton de renouvellement vit dans
        // le JSON « accounts » (lui aussi secret), pas dans une préférence « refresh ».
        assertTrue("token" in com.pressia.data.SECRET_PREFS)
        assertTrue("accounts" in com.pressia.data.SECRET_PREFS)
        assertTrue("feedly_client_secret" in com.pressia.data.SECRET_PREFS)
        assertFalse("theme" in com.pressia.data.SECRET_PREFS)
    }

    @Test fun `etat local jamais exporte`() {
        // La file des favoris restaurés n'est pas un réglage : elle ne doit pas sortir, et son
        // absence dans ENTRIES garantit qu'elle ne peut pas être réimportée par un nom.
        assertTrue("restored_starred" in com.pressia.data.NON_EXPORTED_PREFS)
        assertFalse("restored_starred" in entryNames())
        // Idem pour la file des lus locaux restaurés.
        assertTrue("restored_read" in com.pressia.data.NON_EXPORTED_PREFS)
        assertFalse("restored_read" in entryNames())
        // Idem pour les caches dérivés : totaux de non-lus, empreintes Read later et icônes
        // de sites résolues — recalculés ou re-résolus après restauration, jamais exportés.
        listOf("reconcile_totals", "readlater_hashes", "favicon_resolved").forEach {
            assertTrue("$it ne doit pas sortir", it in com.pressia.data.NON_EXPORTED_PREFS)
            assertFalse("$it ne doit pas être réimportable", it in entryNames())
        }
        // Idem pour la mémoire de la passe de favicons (date + abonnements couverts) : une
        // restauration refait la passe, ces deux clés ne doivent pas voyager.
        listOf("favicons_at", "favicons_feeds").forEach {
            assertTrue("$it ne doit pas sortir", it in com.pressia.data.NON_EXPORTED_PREFS)
            assertFalse("$it ne doit pas être réimportable", it in entryNames())
        }
        // Date de la dernière synchro réussie : garde-fou de fraîcheur propre à l'appareil. Elle
        // ne doit ni sortir (une sauvegarde partagée emportait la date de l'autre appareil) ni
        // rentrer (la restauration sautait ou relançait une synchro sans rapport).
        assertTrue("last_sync_at ne doit pas sortir", "last_sync_at" in com.pressia.data.NON_EXPORTED_PREFS)
        assertFalse("last_sync_at ne doit pas être réimportable", "last_sync_at" in entryNames())
        // État du rappel de sauvegarde : l'empreinte porte sur les réglages de **cet** appareil,
        // la faire voyager la rendrait fausse ailleurs.
        listOf("backup_checkpoint", "backup_checkpoint_hash", "backup_nudge_at").forEach {
            assertTrue("$it ne doit pas sortir", it in com.pressia.data.NON_EXPORTED_PREFS)
            assertFalse("$it ne doit pas être réimportable", it in entryNames())
        }
        // Journal de synchronisation : état des 48 h de **cet** appareil. Il sortait dans la section
        // « Options » malgré la documentation, et un import le vidait (l'audit l'a constaté).
        assertTrue("sync_log ne doit pas sortir", "sync_log" in com.pressia.data.NON_EXPORTED_PREFS)
        // Miroir du registre des comptes : état dérivé, jamais restauré (un import d'un appareil
        // sans compte faisait croire au modèle qu'il était passé en local, et la file montante
        // était vidée).
        assertTrue("provider ne doit pas sortir", "provider" in com.pressia.data.NON_EXPORTED_PREFS)
        // Aucun secret ne doit être doublement classé, sinon les deux filtres se contredisent.
        assertTrue(com.pressia.data.SECRET_PREFS.intersect(com.pressia.data.NON_EXPORTED_PREFS).isEmpty())
    }

    @Test fun `rappel de sauvegarde seulement apres un changement de reglages`() {
        val jour = 24 * 60 * 60 * 1000L
        val now = 1_800_000_000_000L
        // Rien à sauvegarder : jamais de rappel.
        assertFalse(com.pressia.data.backupReminderDue(now, 0, settingsChanged = true, hasData = false))
        // Application fraîchement installée, réglages inchangés : rien, même sans sauvegarde.
        assertFalse(com.pressia.data.backupReminderDue(now, 0, false, true))
        // Réglages changés depuis la référence (installation ou dernier export/import) : rappel.
        assertTrue(com.pressia.data.backupReminderDue(now, 0, true, true))
        // Déjà rappelé il y a moins d'un mois : silence, même si les réglages ont encore changé.
        assertFalse(com.pressia.data.backupReminderDue(now, now - 10 * jour, true, true))
        // Un mois après le dernier rappel, il revient tant que rien n'est sauvegardé.
        assertTrue(com.pressia.data.backupReminderDue(now, now - 31 * jour, true, true))
        // L'âge de la sauvegarde n'y suffit plus : sans changement de réglages, pas de rappel.
        assertFalse(com.pressia.data.backupReminderDue(now, now - 40 * jour, false, true))
    }

    @Test fun `empreinte des reglages`() {
        val base = mapOf("theme" to "dark", "view_mode" to "card")
        // Stable : l'empreinte ne dépend pas de l'ordre de lecture des préférences.
        assertEquals(
            com.pressia.data.backupFingerprint(base),
            com.pressia.data.backupFingerprint(base.toList().reversed().toMap())
        )
        // Une option de ENTRIES qui change : empreinte différente.
        assertNotEquals(
            com.pressia.data.backupFingerprint(base),
            com.pressia.data.backupFingerprint(base + ("theme" to "light"))
        )
        // Ni les secrets ni l'état transitoire ne comptent (une session expirée déclencherait
        // sinon le rappel pour rien).
        assertEquals(
            com.pressia.data.backupFingerprint(base),
            com.pressia.data.backupFingerprint(base + ("token" to "x") + ("expired_accounts" to "[]"))
        )
        // Une clé hors ENTRIES (cache de synchro, état du rappel) ne compte pas non plus.
        assertEquals(
            com.pressia.data.backupFingerprint(base),
            com.pressia.data.backupFingerprint(base + ("last_sync_at" to 1L))
        )
    }

    @Test fun `sauvegarde d'un format plus recent refusee`() {
        // Un fichier écrit par une version future : refusé, plutôt que restauré en moins sans
        // rien dire (sections et clés inconnues ignorées). Le message nomme les deux versions.
        val futur = org.json.JSONObject()
            .put("backupVersion", com.pressia.data.BACKUP_VERSION + 1)
            .put("appVersionName", "1.9")
        val e = assertThrows(IllegalArgumentException::class.java) {
            com.pressia.data.checkBackupFormat(futur)
        }
        assertTrue(e.message!!.contains("1.9"))
        assertTrue(e.message!!.contains(com.pressia.BuildConfig.VERSION_NAME))
        // Sans version d'auteur (fichier trafiqué), le message le dit au lieu de mentir.
        val anonyme = org.json.JSONObject().put("backupVersion", com.pressia.data.BACKUP_VERSION + 1)
        val e2 = assertThrows(IllegalArgumentException::class.java) {
            com.pressia.data.checkBackupFormat(anonyme)
        }
        assertTrue(e2.message!!.contains("inconnue"))
        // Le format courant passe, et l'absence de champ vaut 1 (fichiers d'avant le versionnage).
        com.pressia.data.checkBackupFormat(org.json.JSONObject().put("backupVersion", com.pressia.data.BACKUP_VERSION).put("app", "PressIA"))
        com.pressia.data.checkBackupFormat(org.json.JSONObject().put("app", "PressIA"))
        // Un JSON quelconque (autre application, fichier fabriqué) est refusé : l'accepter
        // importait « à zéro » en touchant les réglages.
        val etranger = assertThrows(IllegalArgumentException::class.java) {
            com.pressia.data.checkBackupFormat(org.json.JSONObject().put("app", "Autre").put("backupVersion", 1))
        }
        assertTrue(etranger.message!!.contains("PressIA"))
        assertThrows(IllegalArgumentException::class.java) {
            com.pressia.data.checkBackupFormat(org.json.JSONObject().put("backupVersion", 1))
        }
    }

    @Test fun `favoris restaures additionnes entre deux imports`() {
        // Un premier fichier, dont les articles ne sont pas encore arrivés.
        val premier = listOf("a:1", "a:2")
        val file = com.pressia.data.encodeRestoredStarred(premier)
        assertEquals(premier, com.pressia.data.parseRestoredStarred(file))
        // Un second import alors que la file est encore en attente : elle s'additionne, sans
        // doublon, au lieu d'écraser (l'écrasement perdait les favoris du premier fichier).
        val second = listOf("b:7", "a:2")
        val fusion = com.pressia.data.parseRestoredStarred(file) + second
        val merged = com.pressia.data.parseRestoredStarred(com.pressia.data.encodeRestoredStarred(fusion))
        assertEquals(listOf("a:1", "a:2", "b:7"), merged)
        // File vide ou abîmée : jamais de ligne fantôme.
        assertTrue(com.pressia.data.parseRestoredStarred(null).isEmpty())
        assertTrue(com.pressia.data.parseRestoredStarred("\n  \n").isEmpty())
        assertEquals("", com.pressia.data.encodeRestoredStarred(listOf("", "  ")))
    }

    @Test fun `favicons seulement quand c'est du`() {
        val jour = 24 * 60 * 60 * 1000L
        val maintenant = 1_700_000_000_000L
        val ids = setOf("a", "b")
        // Première passe de l'appareil : due, même avec tout en cache.
        assertTrue(com.pressia.data.faviconsDue(0L, maintenant, emptySet(), ids))
        // Rien de nouveau, mois non écoulé : pas de passe.
        assertFalse(com.pressia.data.faviconsDue(maintenant - jour, maintenant, ids, ids))
        // Un flux arrivé depuis la dernière passe : due.
        assertTrue(com.pressia.data.faviconsDue(maintenant - jour, maintenant, setOf("a"), ids))
        // Rafraîchissement mensuel.
        assertTrue(com.pressia.data.faviconsDue(maintenant - 30 * jour, maintenant, ids, ids))
        assertFalse(com.pressia.data.faviconsDue(maintenant - 29 * jour, maintenant, ids, ids))
        // Aucun abonnement : jamais de passe, même la première fois.
        assertFalse(com.pressia.data.faviconsDue(0L, maintenant, emptySet(), emptySet()))
        // Le marqueur d'abonnements couverts fait l'aller-retour (un par ligne).
        val encoded = com.pressia.data.encodeFaviconFeedIds(listOf("b", "a", "a"))
        assertEquals("a\nb", encoded)
        assertEquals(setOf("a", "b"), com.pressia.data.parseFaviconFeedIds(encoded))
        assertTrue(com.pressia.data.parseFaviconFeedIds(null).isEmpty())
    }

    @Test fun `compteur de non lus du perimetre affiche`() {
        val unreads = mapOf("f1" to 3, "f2" to 4)
        val folders = mapOf("d1" to 7, "merged:x" to 2)
        // Un flux : son propre compteur.
        assertEquals(3, com.pressia.ui.scopeUnread(com.pressia.ui.Scope(feedId = "f1", label = ""), unreads, folders))
        assertEquals(0, com.pressia.ui.scopeUnread(com.pressia.ui.Scope(feedId = "inconnu", label = ""), unreads, folders))
        // Un dossier, fusionné compris : le total du dossier.
        assertEquals(7, com.pressia.ui.scopeUnread(com.pressia.ui.Scope(categoryId = "d1", label = ""), unreads, folders))
        assertEquals(2, com.pressia.ui.scopeUnread(com.pressia.ui.Scope(categoryId = "merged:x", label = ""), unreads, folders))
        // « Tous les articles » : la somme des flux, comme le compteur de l'accueil.
        assertEquals(7, com.pressia.ui.scopeUnread(com.pressia.ui.Scope(label = ""), unreads, folders))
    }

    @Test fun `sauvegarde ne garde que les dossiers locaux`() {
        val cats = listOf(
            com.pressia.data.local.CategoryEntity("d1", "Perso", "local"),
            com.pressia.data.local.CategoryEntity("feedly#ab12:tech", "Tech", "feedly#ab12"),
            com.pressia.data.local.CategoryEntity("inoreader#cd34:dev", "Dev", "inoreader#cd34")
        )
        assertEquals(listOf("d1"), com.pressia.data.backupCategories(cats).map { it.id })
    }

    @Test fun `sauvegarde detache les flux des dossiers non sauvegardes`() {
        val subs = listOf(
            com.pressia.data.local.SubscriptionEntity("u1", "Blog", "https://a.fr/rss", categoryId = "d1", provider = "local"),
            com.pressia.data.local.SubscriptionEntity("f1", "Cloud", "https://b.fr/rss", categoryId = "feedly#ab12:tech", provider = "feedly#ab12"),
            com.pressia.data.local.SubscriptionEntity("u2", "Seul", "https://c.fr/rss", categoryId = null, provider = "local")
        )
        val out = com.pressia.data.backupSubscriptions(subs, setOf("d1")).associateBy { it.id }
        assertEquals("d1", out.getValue("u1").categoryId)
        assertNull(out.getValue("f1").categoryId)
        assertNull(out.getValue("u2").categoryId)
    }

    @Test fun `formatCacheBytes en francais`() {
        assertEquals("512 o", com.pressia.data.formatCacheBytes(512))
        assertEquals("68,0 Ko", com.pressia.data.formatCacheBytes(68L * 1024))
        assertEquals("17,3 Mo", com.pressia.data.formatCacheBytes((17.3 * 1024 * 1024).toLong()))
    }

    @Test fun `entrees de preferences sans doublon et sans trou connu`() {
        val names = entryNames()
        assertEquals("un nom de préférence ne doit être déclaré qu'une fois", names.size, names.toSet().size)
        // last_sync_at est un état de l'appareil, pas un réglage : il est volontairement absent
        // d'ENTRIES et exclu de l'export (voir `etat local jamais exporte`).
        assertFalse("last_sync_at ne doit pas être réimportable", "last_sync_at" in names)
        // Les trois OAuth / comptes que l'écran de connexion renseigne doivent rester exportables
        // (leur secret est filtré séparément, leur identifiant public est destiné à être partagé).
        listOf("inoreader_app_id", "feedly_client_id", "accounts").forEach {
            assertTrue("$it doit figurer dans ENTRIES", it in names)
        }
        // Réglage exporté : l'historique remonté doit survivre à une restauration.
        assertTrue("history_months doit figurer dans ENTRIES", "history_months" in names)
        // Seuil et délai de bascule du mode automatique : réglages utilisateur, ils survivent
        // à une restauration.
        assertTrue("light_threshold doit figurer dans ENTRIES", "light_threshold" in names)
        assertTrue("light_delay doit figurer dans ENTRIES", "light_delay" in names)
        assertTrue("status_bar doit figurer dans ENTRIES", "status_bar" in names)
        // Les règles ont leur propre section de sauvegarde : elles doivent être absentes des
        // options, sinon décocher « Règles » les restaurerait quand même.
        assertFalse("rules ne doit pas figurer dans ENTRIES", "rules" in names)
        assertEquals("auto", Prefs.STATUS_BAR_AUTO)
        assertEquals(3, Prefs.LIGHT_DELAY_DEFAULT)
        // Défaut d'historique : 1 mois, aligné sur la fenêtre Feedly (~31 j au-delà = lu).
        assertEquals(1, Prefs.HISTORY_MONTHS_DEFAULT)
        // Réglage exporté : la source des favicons doit survivre à une restauration.
        assertTrue("favicon_source doit figurer dans ENTRIES", "favicon_source" in names)
        // Filtre œil mémorisé par flux : ses choix posés doivent survivre à une restauration.
        assertTrue("unread_only_by_feed doit figurer dans ENTRIES", "unread_only_by_feed" in names)
        // Œil de l'écran Recherche : mémorisé lui aussi, il doit survivre à une restauration.
        assertTrue("search_unread_only doit figurer dans ENTRIES", "search_unread_only" in names)
        // Métadonnée exportée : la date de dernière sauvegarde survit à une restauration.
        assertTrue("last_backup_at doit figurer dans ENTRIES", "last_backup_at" in names)
        assertTrue(Prefs.ENTRIES.any { it is PrefEntry.LongPref && it.name == "last_backup_at" })
        // Réglage exporté : la persistance du mode Readability doit survivre à une restauration.
        assertTrue("readability_sticky doit figurer dans ENTRIES", "readability_sticky" in names)
        // Lecture vocale (coupée par défaut) : l'option doit suivre une sauvegarde.
        assertTrue("article_speech doit figurer dans ENTRIES", "article_speech" in names)
        // Vitesse mémorisée de la lecture vocale : elle suit aussi la sauvegarde.
        assertTrue("speech_speed doit figurer dans ENTRIES", "speech_speed" in names)
        // Voix et hauteur de la lecture vocale : elles suivent aussi la sauvegarde.
        assertTrue("speech_voice doit figurer dans ENTRIES", "speech_voice" in names)
        assertTrue("speech_pitch doit figurer dans ENTRIES", "speech_pitch" in names)
        // Enchaînement automatique : l'option suit aussi la sauvegarde.
        assertTrue("speech_auto_next doit figurer dans ENTRIES", "speech_auto_next" in names)
        // Réglages exportés : les gestes d'article doivent survivre à une restauration.
        listOf("double_tap_action", "article_swipe_left", "article_swipe_right",
            "article_swipe_up", "article_swipe_down").forEach {
            assertTrue("$it doit figurer dans ENTRIES", it in names)
        }
        // Borne de remise à zéro des stats : une sauvegarde restaurée doit la retrouver, sinon
        // les statistiques effacées réapparaîtraient avec les traces restaurées.
        assertTrue("stats_since doit figurer dans ENTRIES", "stats_since" in names)
        assertTrue(Prefs.ENTRIES.any { it is PrefEntry.LongPref && it.name == "stats_since" })
        // Réglage exporté : l'intervalle de la synchro de fond doit survivre à une restauration
        // (le travail planifié, lui, est replanifié au démarrage).
        assertTrue("background_sync_hours doit figurer dans ENTRIES", "background_sync_hours" in names)
        assertTrue("background_sync_notify doit figurer dans ENTRIES", "background_sync_notify" in names)
    }

    @Test fun `borne basse des stats apres remise a zero`() {
        // Sans remise à zéro (0), la période demandée reste la borne.
        assertEquals(1000L, com.pressia.data.statsLowerBound(1000L, 0L))
        assertEquals(0L, com.pressia.data.statsLowerBound(0L, 0L))
        // Remise à zéro postérieure au début de la période : elle prend le dessus.
        assertEquals(2000L, com.pressia.data.statsLowerBound(1000L, 2000L))
        // Remise à zéro antérieure : la période demandée reste la borne.
        assertEquals(2000L, com.pressia.data.statsLowerBound(2000L, 1000L))
    }

    /**
     * Garde-fou automatique : toute clé déclarée dans [Prefs] doit être soit exportée avec les
     * réglages ([Prefs.ENTRIES]), soit exclue en connaissance de cause (`NON_EXPORTED_PREFS`) ;
     * les règles ont leur propre section. Une clé ajoutée et oubliée des deux échoue ici.
     */
    @Test fun `toute preference declaree a un statut de sauvegarde`() {
        val keyType = androidx.datastore.preferences.core.Preferences.Key::class.java
        val keys = Prefs::class.java.declaredFields
            .filter { keyType.isAssignableFrom(it.type) }
            .map {
                it.isAccessible = true
                (it.get(null) as androidx.datastore.preferences.core.Preferences.Key<*>).name
            }
        assertTrue("réflexion muette : ${keys.size} clé(s) lue(s)", keys.size >= 60)
        val covered = entryNames() + com.pressia.data.NON_EXPORTED_PREFS + Prefs.RULES.name
        assertEquals(emptyList<String>(), keys.filter { it !in covered })
    }

    private fun entryNames(): Set<String> = Prefs.ENTRIES.map { it.name }.toSet()

    @Test fun `lus restaures aller-retour tolerant`() {
        val rows = listOf(
            com.pressia.data.RestoredRead("https://exemple.fr/rss", "https://exemple.fr/rss:123", 1700000000000L),
            com.pressia.data.RestoredRead("feed/x", "feed/x:-99", null)
        )
        val back = com.pressia.data.parseRestoredRead(com.pressia.data.encodeRestoredRead(rows))
        assertEquals(rows, back)
        // Lignes abîmées ignorées, `readAt` absent ou nul → null, espaces rognés.
        assertEquals(
            listOf(
                com.pressia.data.RestoredRead("f", "a", null),
                com.pressia.data.RestoredRead("f", "a", null),
                com.pressia.data.RestoredRead("f", "a", 42)
            ),
            com.pressia.data.parseRestoredRead("f|a|\nbroken\nf|a|0\n  f  |  a  | 42 ")
        )
        assertTrue(com.pressia.data.parseRestoredRead(null).isEmpty())
        assertTrue(com.pressia.data.parseRestoredRead("").isEmpty())
        // Identifiants ou flux vides : jamais programmés.
        assertEquals("", com.pressia.data.encodeRestoredRead(listOf(com.pressia.data.RestoredRead("", "a", null))))
    }

    // ----- Registre multi-comptes -----

    @Test fun `identifiant de compte stable et distinct`() {
        val a = com.pressia.data.accountIdOf("feedly", "tok-1")
        // Le même jeton donne toujours le même compte : une reconnexion ne crée pas de doublon.
        assertEquals(a, com.pressia.data.accountIdOf("feedly", "tok-1"))
        // Deux comptes du même service ne se confondent jamais.
        assertNotEquals(a, com.pressia.data.accountIdOf("feedly", "tok-2"))
        assertNotEquals(a, com.pressia.data.accountIdOf("inoreader", "tok-1"))
        assertTrue(a.startsWith("feedly#"))
    }

    @Test fun `cle de proprietaire lue jusqu'au service`() {
        assertEquals("feedly", com.pressia.data.providerBase("feedly#ab12cd34"))
        assertEquals("inoreader", com.pressia.data.providerBase("inoreader#0011"))
        assertEquals(com.pressia.data.LOCAL_PROVIDER, com.pressia.data.providerBase(null))
        assertEquals(com.pressia.data.LOCAL_PROVIDER, com.pressia.data.providerBase("  "))
        // Les flux saisis à la main ne sont jamais assimilés à un compte.
        assertTrue(com.pressia.data.isLocalProvider(null))
        assertTrue(com.pressia.data.isLocalProvider("local"))
        assertFalse(com.pressia.data.isLocalProvider("feedly#ab12"))
        assertTrue(com.pressia.data.sameAccount("feedly#ab12", "feedly#ab12"))
        assertFalse(com.pressia.data.sameAccount("feedly#ab12", "feedly#cd34"))
        assertFalse(com.pressia.data.sameAccount(null, "feedly#ab12"))
        // Flux partagé : le premier propriétaire est conservé, y compris sans dossier.
        val partage = com.pressia.data.local.SubscriptionEntity(
            id = "feed/x", title = "X", categoryId = "cat-b", provider = "feedly#b"
        )
        val premier = com.pressia.data.local.SubscriptionEntity(
            id = "feed/x", title = "X", categoryId = null, provider = "feedly#a", sortOrder = 3
        )
        val conserve = com.pressia.data.preserveSharedFeedOwner(partage, premier, "feedly#b", 7)
        assertEquals("feedly#a", conserve.provider)
        assertNull(conserve.categoryId)
        assertEquals(7, conserve.sortOrder)
        val propre = com.pressia.data.preserveSharedFeedOwner(
            partage,
            com.pressia.data.local.SubscriptionEntity(
                id = "feed/x", title = "X", categoryId = "cat-b", provider = "feedly#b"
            ),
            "feedly#b",
            4
        )
        assertEquals("cat-b", propre.categoryId)
        assertEquals("feedly#b", propre.provider)
        assertEquals(4, propre.sortOrder)
        // Ancienne base : le propriétaire « feedly » seul est le compte migré, pas un intrus.
        val legacy = com.pressia.data.preserveSharedFeedOwner(
            partage,
            com.pressia.data.local.SubscriptionEntity(
                id = "feed/x", title = "X", categoryId = null, provider = "feedly"
            ),
            "feedly#b",
            5
        )
        assertEquals("feedly#b", legacy.provider)
        assertEquals(5, legacy.sortOrder)
    }

    @Test fun `flux partage - abonnes fusionnes, retires et comptes`() {
        val merged = com.pressia.data.mergeFeedFollowers("a\nb", "c", "b", "")
        assertEquals(listOf("a", "b", "c"), com.pressia.data.parseFeedFollowers(merged))
        assertEquals("a\nc", com.pressia.data.removeFeedFollower(merged, "b"))
        val accounts = listOf(
            com.pressia.data.CloudAccount("feedly#a", "feedly", "t1", userId = "u1"),
            com.pressia.data.CloudAccount("feedly#b", "feedly", "t2", userId = "u2"),
            com.pressia.data.CloudAccount("inoreader#c", "inoreader", "t3", userId = "u3")
        )
        val sub = com.pressia.data.local.SubscriptionEntity(
            id = "feed/x", title = "X", provider = "feedly#a", followers = "feedly#a\nfeedly#b\ninoreader#c"
        )
        assertEquals(listOf("feedly#a", "feedly#b", "inoreader#c"),
            com.pressia.data.feedFollowerAccounts(sub, accounts).map { it.id })
        val rows = com.pressia.data.markAllReadRows(
            listOf("feed/x"), emptyList(), mapOf("feed/x" to listOf("feedly#a", "feedly#b"))
        )
        assertEquals(listOf("feedly#a", "feedly#b"), rows.map { it.accountId })
        assertEquals(listOf("feed/x", "feed/x"), rows.map { it.feedId })
    }

    @Test fun `etoile d un flux partage vise le compte source`() {
        val feedlyA = com.pressia.data.CloudAccount("feedly#a", "feedly", "t1", userId = "u1")
        val inoB = com.pressia.data.CloudAccount("inoreader#b", "inoreader", "t2", userId = "u2")
        val accounts = listOf(feedlyA, inoB)
        val target = com.pressia.data.laterActionTargetForArticle(
            "inoreader#b", "feedly#a", false, "", accounts
        )
        assertEquals(inoB, target)
        // Une marque déjà portée par un autre service reste chez lui.
        val kept = com.pressia.data.laterActionTargetForArticle(
            "feedly#a", "feedly#a", true, "inoreader", accounts
        )
        assertEquals(inoB, kept)
    }

    @Test fun `registre de comptes aller-retour`() {
        val accounts = listOf(
            com.pressia.data.CloudAccount("feedly#aa", "feedly", "t1", "moi@ex.com"),
            com.pressia.data.CloudAccount("inoreader#bb", "inoreader", "t2", "")
        )
        val back = com.pressia.data.AccountStore.parse(com.pressia.data.AccountStore.encode(accounts))
        assertEquals(accounts, back)
        // Registre vide ou corrompu : aucun compte, plutôt qu'une exception au démarrage.
        assertTrue(com.pressia.data.AccountStore.parse(null).isEmpty())
        assertTrue(com.pressia.data.AccountStore.parse("[]").isEmpty())
        assertTrue(com.pressia.data.AccountStore.parse("pas du json").isEmpty())
        assertTrue(com.pressia.data.AccountStore.parse("""[{"provider":"","token":"x"}]""").isEmpty())
        // Deux lignes de même identifiant n'en font qu'une.
        assertEquals(1, com.pressia.data.AccountStore.parse(
            """[{"id":"feedly#aa","provider":"feedly","token":"t1"},{"id":"feedly#aa","provider":"feedly","token":"t1"}]"""
        ).size)
    }

    @Test fun `jeton de renouvellement conserve et remplace`() {
        // Le jeton de renouvellement accompagne le compte : il doit survivre à l'aller-retour.
        val acc = com.pressia.data.CloudAccount("inoreader#bb", "inoreader", "t1", "moi@ex.com", "uid-1", "refresh-1")
        val back = com.pressia.data.AccountStore.parse(com.pressia.data.AccountStore.encode(listOf(acc)))
        assertEquals("refresh-1", back[0].refreshToken)
        assertEquals(acc, back[0])
        // Un refresh vide conserve celui déjà enregistré (une reconnexion par cookie n'en
        // apporte pas) ; un refresh fourni le remplace.
        val kept = com.pressia.data.AccountStore.refreshToken(
            listOf(acc), "inoreader", "t2", "moi@ex.com", "uid-1")
        assertEquals("refresh-1", kept[0].refreshToken)
        assertEquals("t2", kept[0].token)
        // L'identité du compte est conservée : ses dossiers et ses articles suivent.
        assertEquals(acc.id, kept[0].id)
        val replaced = com.pressia.data.AccountStore.refreshToken(
            listOf(acc), "inoreader", "t3", "moi@ex.com", "uid-1", "refresh-2")
        assertEquals("refresh-2", replaced[0].refreshToken)
    }

    @Test fun `jetons oauth parses`() {
        val both = com.pressia.data.remote.OAuth.parseTokens(
            """{"access_token":"AAA","refresh_token":"RRR","expires_in":3600}""")
        assertEquals("AAA", both?.access)
        assertEquals("RRR", both?.refresh)
        // Inoreader peut ne pas renvoyer de refresh_token : il reste vide, l'ancien est
        // conservé par l'appelant.
        val noRefresh = com.pressia.data.remote.OAuth.parseTokens("""{"access_token":"AAA"}""")
        assertEquals("AAA", noRefresh?.access)
        assertEquals("", noRefresh?.refresh)
        // Sans jeton d'accès, la réponse est inutilisable.
        assertNull(com.pressia.data.remote.OAuth.parseTokens("""{"error":"invalid_grant"}"""))
        assertNull(com.pressia.data.remote.OAuth.parseTokens(""))
    }

    @Test fun `ajout et rafraichissement de jeton`() {
        val one = listOf(com.pressia.data.CloudAccount("feedly#aa", "feedly", "t1", "moi@ex.com"))
        // Même jeton : on ne duplique pas, on met juste à jour le nom.
        val same = com.pressia.data.AccountStore.refreshToken(one, "feedly", "t1", "autre@ex.com")
        assertEquals(1, same.size)
        assertEquals("autre@ex.com", same[0].name)
        // Nouveau jeton sans identifiant distant : impossible de dire si c'est le même
        // utilisateur — un second compte distinct, l'ancien est conservé (voir le test suivant).
        val two = com.pressia.data.AccountStore.refreshToken(same, "feedly", "t2", "pro@ex.com")
        assertEquals(2, two.size)
        assertEquals(2, two.count { it.service == "feedly" })
        assertNotEquals(two[0].id, two[1].id)
        // upsert remplace la ligne de même identifiant.
        val replaced = com.pressia.data.AccountStore.upsert(two, two[0].copy(name = "renomme"))
        assertEquals(2, replaced.size)
        assertEquals("renomme", replaced.first { it.id == two[0].id }.name)
    }

    @Test fun `pas deux fois le meme compte`() {
        val one = listOf(com.pressia.data.CloudAccount("feedly#aa", "feedly", "t1", "moi@ex.com", "uid-1"))
        // Reconnexion du même utilisateur (nouveau jeton) : le jeton remplace l'ancien sur
        // place — même identité, donc dossiers et abonnements suivent sans migration.
        val same = com.pressia.data.AccountStore.refreshToken(one, "feedly", "t2", "moi@ex.com", "uid-1")
        assertEquals(1, same.size)
        assertEquals("feedly#aa", same[0].id)
        assertEquals("t2", same[0].token)
        // Un autre utilisateur du même service coexiste : pas de fusion abusive.
        val two = com.pressia.data.AccountStore.refreshToken(same, "feedly", "t3", "autre@ex.com", "uid-2")
        assertEquals(2, two.size)
        // Sans identifiant distant des deux côtés : on ne devine rien, deux lignes.
        val blanks = com.pressia.data.AccountStore.refreshToken(
            listOf(com.pressia.data.CloudAccount("feedly#aa", "feedly", "t1")),
            "feedly", "t2"
        )
        assertEquals(2, blanks.size)
        // L'identifiant distant survit à l'aller-retour JSON (et son absence vaut "").
        val back = com.pressia.data.AccountStore.parse(com.pressia.data.AccountStore.encode(same))
        assertEquals("uid-1", back[0].userId)
        assertEquals("", com.pressia.data.AccountStore.parse("""[{"provider":"feedly","token":"t1"}]""")[0].userId)
    }

    @Test fun `restauration - le registre des comptes est fusionne, jamais ecrase`() {
        fun acc(id: String, service: String, userId: String = "") =
            com.pressia.data.CloudAccount(id, service, "t-$id", "n", userId)
        // L'appareil suit Feedly (u1) et Inoreader (u2) ; le fichier date d'avant Inoreader et
        // porte un jeton Feedly plus ancien (autre empreinte) pour le meme utilisateur.
        val local = listOf(acc("feedly#nouveau", "feedly", "u1"), acc("inoreader#b", "inoreader", "u2"))
        val file = listOf(acc("feedly#vieux", "feedly", "u1"), acc("freshrss#c", "freshrss", "u3"))
        val merged = com.pressia.data.mergeAccounts(local, file)
        // Inoreader n'est pas perdu, Freshrss (absent de l'appareil) est ajoute, et le compte
        // de l'appareil garde son jeton (le plus recent).
        assertEquals(3, merged.size)
        assertEquals("t-feedly#nouveau", merged.first { it.id == "feedly#nouveau" }.token)
        assertTrue(merged.any { it.id == "inoreader#b" })
        assertTrue(merged.any { it.id == "freshrss#c" })
        // Un flux importe du fichier reste chez le compte de l'appareil (meme utilisateur).
        val remap = com.pressia.data.accountRemap(file, merged)
        assertEquals("feedly#nouveau", remap["feedly#vieux"])
        assertEquals("freshrss#c", remap["freshrss#c"])
    }

    @Test fun `restauration - un flux de compte absent n est pas importe`() {
        fun sub(id: String, provider: String) =
            com.pressia.data.local.SubscriptionEntity(id = id, title = "t", provider = provider)
        val file = listOf(
            sub("https://site/feed", "local"),
            sub("feed/https://a", "feedly#vieux"),
            sub("feed/https://b", "feedly#absent")
        )
        val kept = com.pressia.data.importedSubscriptions(
            file,
            knownAccounts = setOf("feedly#nouveau"),
            remap = mapOf("feedly#vieux" to "feedly#nouveau")
        )
        // Le flux local et celui du compte connecte restent (avec l'identifiant de l'appareil) ;
        // celui dont le compte n'existe pas est ecarte : il ne se synchroniserait jamais.
        assertEquals(listOf("https://site/feed", "feed/https://a"), kept.map { it.id })
        assertEquals(
            setOf("local", "feedly#nouveau"),
            kept.map { it.provider }.toSet()
        )
    }

    @Test fun `partage autour d une ancre exclut l ancre`() {
        val ids = listOf("n2", "n1", "x", "o1", "o2")
        val (newer, older) = com.pressia.ui.splitAround(ids, "x")
        // Ordre d'affichage = du plus récent au plus ancien : avant = plus récents.
        assertEquals(listOf("n2", "n1"), newer)
        assertEquals(listOf("o1", "o2"), older)
        // Ancre en tête / en queue : un côté vide (option désactivée dans le menu).
        assertEquals(emptyList<String>(), com.pressia.ui.splitAround(ids, "n2").first)
        assertEquals(emptyList<String>(), com.pressia.ui.splitAround(ids, "o2").second)
        // Ancre inconnue : rien des deux côtés, jamais tout cocher par erreur.
        assertEquals(emptyList<String>() to emptyList<String>(), com.pressia.ui.splitAround(ids, "zz"))
    }
    @Test fun `bouton bas s arrete au milieu des non-lus`() {
        // Liste mixte, écran de 10 : 1er appui depuis le haut → arrêt centré sur le dernier
        // non-lu (20 - 5 = 15), 2e appui (arrêt atteint) → tout en bas, sans état mémorisé.
        assertEquals(15, com.pressia.ui.downTarget(0, 20, 29, 10, true))
        assertEquals(29, com.pressia.ui.downTarget(15, 20, 29, 10, true))
        // Déjà au-delà de l'arrêt (défilement manuel) : tout en bas direct.
        assertEquals(29, com.pressia.ui.downTarget(16, 20, 29, 10, true))
        // Dernier non-lu déjà visible (arrêt 0) : tout en bas direct, pas d'arrêt inutile.
        assertEquals(29, com.pressia.ui.downTarget(0, 3, 29, 10, true))
        // Aucun non-lu, ou arrêt coupé (favoris / read later) : tout en bas direct.
        assertEquals(29, com.pressia.ui.downTarget(0, -1, 29, 10, true))
        assertEquals(29, com.pressia.ui.downTarget(0, 20, 29, 10, false))
        // Centrage : demi-écran avant, plancher 0.
        assertEquals(15, com.pressia.ui.centeredStopIndex(20, 10))
        assertEquals(0, com.pressia.ui.centeredStopIndex(3, 10))
    }

    @Test fun `retour d un ecran utilitaire vise le contenu en dessous`() {
        // Favoris ouvert depuis l'accueil, puis l'article quitte par le retour : le retour
        // suivant depuis Favoris doit rendre l'accueil — l'article n'est plus dans la pile.
        assertEquals("home", com.pressia.contentReturnTarget(listOf("home", "starred")))
        // Favoris ouvert depuis l'article (tiroir) : il est toujours sous l'utilitaire.
        assertEquals("article", com.pressia.contentReturnTarget(listOf("home", "starred", "article", "starred")))
        // Un dossier/flux sous l'utilitaire est retrouve.
        assertEquals("stream", com.pressia.contentReturnTarget(listOf("home", "stream", "starred")))
        // Deux utilitaires empiles : on saute etapes et articles deja quittes.
        assertEquals("home", com.pressia.contentReturnTarget(listOf("home", "starred", "settings")))
        // Route a parametre : la base suffit.
        assertEquals("home", com.pressia.contentReturnTarget(listOf("home", "oauth/feedly")))
        // Rien sous l'utilitaire : l'appelant garde sa derniere page de contenu.
        assertEquals(null, com.pressia.contentReturnTarget(listOf("changelog")))
    }

    @Test fun `index paresseux du dernier non-lu compte les intercalaires`() {
        val day = 86_400_000L
        val now = System.currentTimeMillis()
        fun art(id: String, daysAgo: Long, unread: Boolean) =
            com.pressia.data.local.ArticleEntity(id = id, feedId = "f", title = id, published = now - daysAgo * day, unread = unread)
        // Jour 1 : 2 non-lus ; jour 2 : 1 lu puis 1 non-lu.
        val items = com.pressia.ui.groupByDay(listOf(
            art("a", 0, true), art("b", 0, true),
            art("c", 3, false), art("d", 3, true)
        ), now)
        // Groupés : [Jour, a, b, Jour, c, d] → affichés : [Jour, a, b, espace, Jour, c, d] : d en 6.
        assertEquals(6, com.pressia.ui.lastUnreadLazyIndex(items))
        // Tout lu : -1 (le bouton va tout en bas direct).
        val lus = com.pressia.ui.groupByDay(listOf(art("a", 0, false), art("b", 3, false)), now)
        assertEquals(-1, com.pressia.ui.lastUnreadLazyIndex(lus))
        // Un non-lu étoilé ou « read later » compte comme les autres : il reste non lu après un
        // marquage de masse, et le bouton doit s'arrêter dessus (d en 6, pas b en 2).
        assertEquals(6, com.pressia.ui.lastUnreadLazyIndex(items))
    }

    @Test fun `defilement passe en lu au dessus de la ligne`() {
        fun art(id: String, unread: Boolean) =
            com.pressia.data.local.ArticleEntity(id = id, feedId = "f", title = id, published = 1, unread = unread)
        val articles = listOf(art("a", true), art("b", true), art("c", true), art("d", false), art("e", true))
        // a n'est plus visible (au-dessus), b a franchi la ligne, c la touche exactement (pas
        // encore franchie), d est lu, e est en dessous.
        val visible = listOf(1 to 80, 2 to 100, 3 to 250, 4 to 340)
        assertEquals(listOf("a", "b"), com.pressia.ui.pastLineIds(articles, visible, 100))
        // Rien à franchir sans ligne mesurée ou sans article visible.
        assertEquals(emptyList<String>(), com.pressia.ui.pastLineIds(articles, visible, 0))
        assertEquals(emptyList<String>(), com.pressia.ui.pastLineIds(articles, emptyList(), 100))
        // Un article lu au-dessus ne revient pas en file.
        assertEquals(listOf("a"), com.pressia.ui.pastLineIds(listOf(art("a", true), art("b", false)), listOf(1 to 80), 100))
    }

    @Test fun `libelle du jeu de favoris`() {
        val app = com.pressia.ui.favSetRes("app")
        // Une valeur inconnue retombe sur les étoiles plutôt que d'afficher un libellé vide.
        assertEquals(app, com.pressia.ui.favSetRes("inconnu"))
        assertNotEquals(app, com.pressia.ui.favSetRes("later"))
        assertNotEquals(com.pressia.ui.favSetRes("later"), com.pressia.ui.favSetRes("later_ino"))
        assertNotEquals(com.pressia.ui.favSetRes("later_ino"), com.pressia.ui.favSetRes("later_fr"))
    }

    @Test fun `reconciliation lu-non-lu distant`() {
        val localUnread = setOf("a", "b", "c")
        val remoteUnread = setOf("b", "d")
        // `a` lu ailleurs → en lu ; `d` rouvert ailleurs → en non-lu.
        val r = com.pressia.data.remote.computeReadReconciliation(
            localUnread, remoteUnread, setOf("d"), emptySet(), true, false
        )
        assertEquals(setOf("a", "c"), r.markRead)
        assertEquals(setOf("d"), r.markUnread)
        // Énumération plafonnée : on rouvre mais on ne passe rien en lu à l'aveugle.
        val capped = com.pressia.data.remote.computeReadReconciliation(
            localUnread, remoteUnread, setOf("d"), emptySet(), false, false
        )
        assertTrue(capped.markRead.isEmpty())
        assertEquals(setOf("d"), capped.markUnread)
        // Actions locales non poussées : jamais écrasées (ni lu distant, ni rouverture).
        val pend = com.pressia.data.remote.computeReadReconciliation(
            localUnread, remoteUnread, setOf("b"), setOf("b", "c"), true, false
        )
        assertEquals(setOf("a"), pend.markRead)
        assertTrue(pend.markUnread.isEmpty())
        // « Tout marquer lu » en attente : aucun passage en lu distant en attendant la pousse —
        // et aucune réouverture non plus, le serveur annonçant non lus les articles que ce
        // marquage couvre (les rouvrir annulerait le geste de l'utilisateur).
        val mall = com.pressia.data.remote.computeReadReconciliation(
            localUnread, remoteUnread, emptySet(), emptySet(), true, true
        )
        assertTrue(mall.markRead.isEmpty())
        val mallUnread = com.pressia.data.remote.computeReadReconciliation(
            localUnread, remoteUnread, setOf("b", "c"), emptySet(), true, true
        )
        assertTrue(mallUnread.markUnread.isEmpty())
    }

    @Test fun `newerThan seulement pour 1 mois`() {
        // 1 mois (31 j, le défaut rapide) : le cutoff part à Feedly tel quel.
        val cutoff = 1_700_000_000_000L
        assertEquals(cutoff, com.pressia.data.historyNewerThan(1, cutoff))
        // Au-delà (calendaires) et sans limite : filtre client uniquement.
        assertNull(com.pressia.data.historyNewerThan(2, cutoff))
        assertNull(com.pressia.data.historyNewerThan(36, cutoff))
        assertNull(com.pressia.data.historyNewerThan(0, cutoff))
    }

    @Test fun `tete demandee depuis la derniere synchro`() {
        val day = 24L * 3600 * 1000
        val now = 1_700_000_000_000L
        val cutoff = now - 31 * day
        // Rien de connu (premiere synchro) : la fenetre d'historique, comme avant.
        assertEquals(cutoff, com.pressia.data.headNewerThan(null, cutoff))
        assertEquals(cutoff, com.pressia.data.headNewerThan(0L, cutoff))
        // Derniere synchro recente : depuis elle, moins un jour de marge.
        assertEquals(now - 2 * day, com.pressia.data.headNewerThan(now - day, cutoff))
        // Derniere synchro tres ancienne : la fenetre d'historique l'emporte (on ne remonte pas
        // plus loin qu'elle, le rattrapage par flux s'en charge).
        assertEquals(cutoff, com.pressia.data.headNewerThan(now - 90 * day, cutoff))
        // Fenetre sans limite : la borne reste celle de la derniere synchro.
        assertEquals(now - day, com.pressia.data.headNewerThan(now, 0L))
        // Marge reglable (les tests n'attendent pas 24 h).
        assertEquals(now - 7 * day, com.pressia.data.headNewerThan(now, 0L, 7 * day))
    }

    @Test fun `action de geste inconnue retombe sur le defaut`() {
        assertEquals("readability", com.pressia.ui.articleGestureAction("readability", "readability", com.pressia.ui.DOUBLE_TAP_IDS))
        assertEquals("older", com.pressia.ui.articleGestureAction("bidule", "older", com.pressia.ui.ARTICLE_SWIPE_IDS - "newer"))
        assertEquals("newer", com.pressia.ui.articleGestureAction("", "newer", com.pressia.ui.ARTICLE_SWIPE_IDS - "older"))
    }

    @Test fun `fenetre d'historique en mois calendaires`() {
        // 14 oct. 2026, midi UTC : fields lus dans le même fuseau des deux côtés.
        val cal = java.util.Calendar.getInstance()
        cal.clear(); cal.set(2026, java.util.Calendar.OCTOBER, 14, 12, 0, 0)
        val now = cal.timeInMillis
        // 0 ou négatif = sans limite.
        assertEquals(0L, com.pressia.data.historyCutoffMs(now, 0))
        assertEquals(0L, com.pressia.data.historyCutoffMs(now, -3))
        // 1 mois = 31 jours fixes (fenêtre Feedly), pas le mois calendaire.
        assertEquals(now - 31L * 24 * 3600 * 1000, com.pressia.data.historyCutoffMs(now, 1))
        // 12 mois : même jour un an plus tôt (mois calendaires, pas 365 jours).
        val cut12 = java.util.Calendar.getInstance()
        cut12.timeInMillis = com.pressia.data.historyCutoffMs(now, 12)
        assertEquals(2025, cut12.get(java.util.Calendar.YEAR))
        assertEquals(java.util.Calendar.OCTOBER, cut12.get(java.util.Calendar.MONTH))
        assertEquals(14, cut12.get(java.util.Calendar.DAY_OF_MONTH))
        // 2 mois : mois calendaires, jour conservé (14 août 2026).
        val cut2 = java.util.Calendar.getInstance()
        cut2.timeInMillis = com.pressia.data.historyCutoffMs(now, 2)
        assertEquals(2026, cut2.get(java.util.Calendar.YEAR))
        assertEquals(java.util.Calendar.AUGUST, cut2.get(java.util.Calendar.MONTH))
        assertEquals(14, cut2.get(java.util.Calendar.DAY_OF_MONTH))
    }

    private fun art(
        id: String,
        feed: String,
        starred: Boolean = false,
        laterSaved: Boolean = false,
        published: Long = 0L
    ) = com.pressia.data.local.ArticleEntity(
        id = id, feedId = feed, title = "t$id",
        starred = starred, laterSaved = laterSaved, published = published
    )

    @Test fun `saturation d'un flux au quota`() {
        // Quota atteint sans rien à rafraîchir : les pages suivantes seraient jetées.
        assertTrue(com.pressia.data.feedSaturated(count = 100, keep = 100, hasKnown = false))
        // Quota non atteint, ou page recroisant du connu : on continue.
        assertFalse(com.pressia.data.feedSaturated(count = 99, keep = 100, hasKnown = false))
        assertFalse(com.pressia.data.feedSaturated(count = 100, keep = 100, hasKnown = true))
        assertFalse(com.pressia.data.feedSaturated(count = 0, keep = 100, hasKnown = false))
    }

    @Test fun `decouverte des flux jamais approvisionnes`() {
        // Compte déjà provisionné : seuls les flux sans articles partent en rattrapage.
        assertEquals(
            listOf("neuf"),
            com.pressia.data.discoverFeeds(listOf("vieux", "neuf"), setOf("vieux", "autre"))
        )
        // Aucun article nulle part : c'est l'approvisionnement global qui s'en charge.
        assertTrue(com.pressia.data.discoverFeeds(listOf("a", "b"), emptySet()).isEmpty())
        // Rien de neuf : rien à faire.
        assertTrue(com.pressia.data.discoverFeeds(listOf("a"), setOf("a")).isEmpty())
    }

    @Test fun `flux desabonnes detectes par difference`() {
        assertEquals(setOf("vieux"), com.pressia.data.removedFeeds(setOf("vieux", "garde"), setOf("garde")))
        // Rien de parti : rien à supprimer (cas courant, coût nul).
        assertTrue(com.pressia.data.removedFeeds(setOf("a"), setOf("a", "b")).isEmpty())
        assertTrue(com.pressia.data.removedFeeds(emptySet(), setOf("a")).isEmpty())
    }

    @Test fun `file montante poussee dans l'ordre`() {
        val rows = listOf(
            com.pressia.data.local.SyncActionEntity(articleId = "a1", feedId = "f", kind = "read"),
            com.pressia.data.local.SyncActionEntity(articleId = "a2", feedId = "f", kind = "read"),
            com.pressia.data.local.SyncActionEntity(articleId = "a3", feedId = "f", kind = "unread"),
            com.pressia.data.local.SyncActionEntity(articleId = "vieux", feedId = "f", kind = "star"),
            com.pressia.data.local.SyncActionEntity(articleId = "", feedId = "f", kind = "markAllRead")
        )
        val runs = com.pressia.data.syncActionRuns(rows)
        // Lignes consécutives de même sorte : 2 lus → 1 appel. Les étoiles locales ne partent pas.
        assertEquals(listOf("read", "unread", "markAllRead"), runs.map { it.first().kind })
        assertEquals(listOf("a1", "a2"), runs[0].map { it.articleId })
        // L'ordre chronologique est conservé : l'« Annuler » (« unread » ajouté après un
        // « markAllRead » encore en file) part APRÈS lui, sinon le serveur repasserait tout en lu.
        val undone = rows + com.pressia.data.local.SyncActionEntity(articleId = "a3", feedId = "f", kind = "unread")
        assertEquals(
            listOf("read", "unread", "markAllRead", "unread"),
            com.pressia.data.syncActionRuns(undone).map { it.first().kind }
        )
        assertTrue(com.pressia.data.syncActionRuns(emptyList()).isEmpty())
    }

    @Test fun `annulation en cours de marquage retire les lectures pas encore parties`() {
        fun row(id: Long, article: String, kind: String, at: Long) =
            com.pressia.data.local.QueuedAction(rowId = id, articleId = article, kind = kind, createdAt = at)
        // a2 et a3 sont encore en file (a3 sur la page suivante), l'Annuler a enfilé leur
        // « unread » après leur « read » : les quatre lignes sortent, rien ne partira.
        val page = listOf(row(1, "a2", "read", 100), row(2, "a3", "read", 100))
        val queued = page + listOf(row(3, "a2", "unread", 200), row(4, "a3", "unread", 200))
        assertEquals(setOf(1L, 2L, 3L, 4L), com.pressia.data.undoneReadRows(page, queued))
        // Un « unread » ANTÉRIEUR au « read » (marqué non lu puis lu) ne défait rien : le
        // dernier état est « lu » et les deux lignes partent dans l'ordre.
        val older = listOf(row(5, "a4", "unread", 50), row(6, "a4", "read", 100))
        assertTrue(com.pressia.data.undoneReadRows(listOf(older[1]), older).isEmpty())
        // Aucun « unread » en face : la lecture part normalement.
        assertTrue(
            com.pressia.data.undoneReadRows(listOf(row(7, "a5", "read", 100)), listOf(row(7, "a5", "read", 100))).isEmpty()
        )
        // Même milliseconde : seul un « unread » postérieur (rowId plus grand) annule le read.
        assertTrue(
            com.pressia.data.undoneReadRows(
                listOf(row(2, "a6", "read", 100)),
                listOf(row(1, "a6", "unread", 100), row(2, "a6", "read", 100))
            ).isEmpty()
        )
        assertEquals(
            setOf(3L, 4L),
            com.pressia.data.undoneReadRows(
                listOf(row(3, "a7", "read", 100)),
                listOf(row(3, "a7", "read", 100), row(4, "a7", "unread", 100))
            )
        )
    }

    @Test fun `tout marquer lu visait les flux et le compte`() {
        fun row(feed: String?) =
            com.pressia.data.local.SyncActionEntity(articleId = "", feedId = feed, kind = "markAllRead")
        // Vue « Tous les articles » : ligne SANS flux = tout le compte. Elle était jetée sans
        // réseau, donc le marquage n'atteignait jamais le serveur et la synchro le rouvrait.
        val global = com.pressia.data.markAllReadPush(listOf(row(null)))
        assertTrue(global.global)
        assertTrue(global.feedIds.isEmpty())
        assertFalse(global.nothing)
        // Vue flux / dossier : la liste des flux, une seule fois chacun.
        val byFeeds = com.pressia.data.markAllReadPush(listOf(row("a"), row("b"), row("a")))
        assertEquals(listOf("a", "b"), byFeeds.feedIds)
        assertFalse(byFeeds.global)
        // Les deux côte à côte (tout le compte puis un flux) : les deux appels partent.
        val both = com.pressia.data.markAllReadPush(listOf(row(null), row("a")))
        assertEquals(listOf("a"), both.feedIds)
        assertTrue(both.global)
        // Ligne d'une version antérieure (flux blanc) : tout le compte aussi, pas un rejet.
        assertTrue(com.pressia.data.markAllReadPush(listOf(row(""))).global)
        // Aucune cible : rien à pousser (la ligne sera simplement vidée).
        assertTrue(com.pressia.data.markAllReadPush(emptyList()).nothing)
    }

    @Test fun `copie automatique restauree seulement sur une base vide`() {
        // Une bibliothèque vivante (les flux d'un compte, aucun favori) ne doit PAS déclencher
        // l'import de la copie automatique : elle ne contient que les dossiers locaux, donc
        // l'importer détachait chaque flux de son dossier, et la date de synchro repassait à
        // « jamais synchronisé » à chaque lancement.
        assertTrue(com.pressia.data.autoBackupWorthRestoring(0, 0, alreadyWritten = false))
        assertFalse(com.pressia.data.autoBackupWorthRestoring(27, 0, alreadyWritten = false))
        assertFalse(com.pressia.data.autoBackupWorthRestoring(0, 3, alreadyWritten = false))
        // Base vide mais copie déjà écrite sur cet appareil : la bibliothèque a été vidée
        // exprès (arrêt forcé avant l'écriture de fond), l'ancien fichier ne la ressuscite pas.
        assertFalse(com.pressia.data.autoBackupWorthRestoring(0, 0, alreadyWritten = true))
    }

    @Test fun `copie automatique ne garde que les flux locaux`() {
        fun sub(id: String, provider: String, cat: String?) = com.pressia.data.local.SubscriptionEntity(
            id = id, title = id, url = "https://ex.com/$id", provider = provider, categoryId = cat
        )
        val subs = listOf(sub("f1", "feedly:acc", "c-feedly"), sub("l1", "local", null))
        // Copie automatique : les flux de compte en sortent (la synchro les rendra).
        assertEquals(
            listOf("l1"),
            com.pressia.data.backupSubscriptionsFor(subs, emptySet(), localFeedsOnly = true).map { it.id }
        )
        // Fichier choisi par l'utilisateur : tout est gardé, un dossier non sauvegardé (compte)
        // laisse simplement le flux sans dossier (la synchro le rattachera).
        val manual = com.pressia.data.backupSubscriptionsFor(subs, emptySet())
        assertEquals(listOf("f1", "l1"), manual.map { it.id })
        assertNull(manual.first { it.id == "f1" }.categoryId)
    }

    @Test fun `tout marquer lu part vers tous les comptes cloud`() {
        fun row(feed: String?) =
            com.pressia.data.local.SyncActionEntity(articleId = "", feedId = feed, kind = "markAllRead")
        fun account(id: String) = com.pressia.data.CloudAccount(
            id = id, provider = "feedly", token = "t-$id", name = id
        )
        val accounts = listOf(account("a"), account("b"), account("c"))
        // Ligne sans flux (« Tout les articles ») : le marquage global part vers **tous** les
        // comptes cloud. Rattaché au premier seulement, il laissait les articles des autres non
        // lus côté serveur, que la réconciliation suivante rouvrait.
        assertEquals(accounts, com.pressia.data.markAllReadTargets(
            com.pressia.data.markAllReadPush(listOf(row(null))), accounts
        ))
        // Vue d'un flux : c'est l'appel par flux qui part (au compte de la ligne), aucun marquage
        // global — sinon « tout marquer lu » d'un flux marquerait tout le compte.
        assertTrue(com.pressia.data.markAllReadTargets(
            com.pressia.data.markAllReadPush(listOf(row("f1"))), accounts
        ).isEmpty())
        // Aucun compte cloud (tout en RSS local) : rien à servir, la ligne sera vidée.
        assertTrue(com.pressia.data.markAllReadTargets(
            com.pressia.data.markAllReadPush(listOf(row(null))), emptyList()
        ).isEmpty())
        // Compte déjà expiré : ne pas le viser (401 et ligne retenue à chaque passe), servir
        // les autres. Tous expirés : aucune cible — la ligne attend la reconnexion.
        assertEquals(
            listOf(accounts[0], accounts[2]),
            com.pressia.data.markAllReadTargets(
                com.pressia.data.markAllReadPush(listOf(row(null))), accounts, setOf("b")
            )
        )
        assertTrue(com.pressia.data.markAllReadTargets(
            com.pressia.data.markAllReadPush(listOf(row(null))), accounts, setOf("a", "b", "c")
        ).isEmpty())
    }

    @Test fun `tout marquer lu global part sur une ligne par compte`() {
        fun row(feed: String?) =
            com.pressia.data.local.SyncActionEntity(articleId = "", feedId = feed, kind = "markAllRead")
        fun account(id: String) = com.pressia.data.CloudAccount(
            id = id, provider = "feedly", token = "t-$id", name = id
        )
        val accounts = listOf(account("a"), account("b"))
        val ids = accounts.map { it.id }

        // Une ligne globale est **éclatée** en une ligne par compte : un compte à session
        // expirée garde ainsi la sienne en file jusqu'à sa reconnexion. Avant, la ligne unique
        // partait pour tous les comptes joignables et était retirée dès que l'un d'eux avait
        // répondu — le compte expiré n'apprenait jamais le marquage, et la réconciliation
        // rouvrait à sa reconnexion tous les articles que l'utilisateur venait de marquer lus.
        val rows = com.pressia.data.markAllReadRows(emptyList(), ids)
        assertEquals(2, rows.size)
        assertEquals(ids.toSet(), rows.map { it.feedId }.toSet())
        assertTrue(rows.all { it.kind == "markAllRead" && it.articleId.isEmpty() })

        // Chaque ligne vise **son** compte : la poussée groupe les lignes par compte avant de
        // les pousser, donc une ligne par compte.
        rows.forEach { r ->
            val push = com.pressia.data.markAllReadPush(listOf(r), ids.toSet())
            assertEquals(r.feedId, push.accountId)
            assertTrue(push.global.not())
            assertTrue(push.feedIds.isEmpty())
            // La ligne a une cible : elle n'est pas « vide » et ne doit pas être retirée de la
            // file sans avoir été poussée (le compte ne recevrait jamais le marquage).
            assertTrue(push.nothing.not())
            assertEquals(listOf(accounts.first { it.id == r.feedId }), com.pressia.data.markAllReadTargets(push, accounts))
        }

        // Une ligne globale (sans flux) n'est pas « vide » : elle vise tous les comptes.
        assertTrue(com.pressia.data.markAllReadPush(listOf(row(null)), ids.toSet()).nothing.not())
        // Une ligne par flux non plus : elle a une cible.
        assertTrue(com.pressia.data.markAllReadPush(listOf(row("f1")), ids.toSet()).nothing.not())

        // Un compte **expiré** reste ciblé par sa ligne : elle attend sa reconnexion.
        val expiredPush = com.pressia.data.markAllReadPush(listOf(rows[0]), ids.toSet())
        assertEquals(listOf(accounts[0]), com.pressia.data.markAllReadTargets(expiredPush, accounts, setOf("a")))

        // Sans compte cloud (tout en RSS local) : une seule ligne, son état de lecture est local.
        assertEquals(1, com.pressia.data.markAllReadRows(emptyList(), emptyList()).size)

        // Un marquage **par flux** n'est pas éclaté : une ligne par flux.
        val perFeed = com.pressia.data.markAllReadRows(listOf("f1", "f2"), ids)
        assertEquals(2, perFeed.size)
        assertEquals(listOf("f1", "f2"), perFeed.map { it.feedId })
    }

    @Test fun `tout marquer lu Feedly passe par les identifiants`() {
        // Feedly accepte puis ignore ses marqueurs de masse (« feeds », « categories ») :
        // HTTP 200, corps vide, compteurs inchangés (constaté en direct sur un flux à 3
        // non-lus). Le marquage doit donc partir article par article, par paquets — sinon la
        // synchro suivante rouvre tout, le serveur faisant foi.
        val ids = (1..1200).map { "entry-$it" }
        val payloads = feedlyMarkAllMarkers(ids)
        // Paquets de 500 (vérifié en direct) : 500 + 500 + 200.
        assertEquals(3, payloads.size)
        assertEquals(listOf(500, 500, 200), payloads.map { it.entryIds!!.size })
        payloads.forEach {
            assertEquals("markAsRead", it.action)
            assertEquals("entries", it.type)
            // Payload réduit aux identifiants : les champs « feeds »/« categories » (ignorés
            // par Feedly) ont été retirés du modèle.
            assertNotNull(it.entryIds)
        }
        assertEquals(ids, payloads.flatMap { it.entryIds!! })
        // Rien à marquer : aucun appel, pas un marqueur vide qui part dans le vide.
        assertTrue(feedlyMarkAllMarkers(emptyList()).isEmpty())
    }

    @Test fun `flux global Feedly exige un identifiant de compte`() {
        assertEquals("user/u1/category/global.all", feedlyGlobalStream("u1"))
        assertNull(feedlyGlobalStream(""))
        assertNull(feedlyGlobalStream("  "))
    }

    @Test fun `flux en retard a rattraper`() {
        // Le compte dit 13 non-lus, le local n'en connaît que 3 avec de la place : à remonter.
        assertEquals(
            listOf("mini"),
            com.pressia.data.laggingFeeds(
                mapOf("mini" to 13, "monde" to 104),
                mapOf("mini" to 3, "monde" to 104),
                mapOf("mini" to 3, "monde" to 500),
                keep = 1000
            )
        )
        // À jour ou au quota (la taille annulerait le rattrapage) : rien.
        assertTrue(
            com.pressia.data.laggingFeeds(
                mapOf("ok" to 5, "plein" to 99),
                mapOf("ok" to 5, "plein" to 0),
                mapOf("plein" to 1000),
                keep = 1000
            ).isEmpty()
        )
        // Sans aucune ligne locale : à rattraper aussi (l'appelant exclut ceux que la
        // découverte vient déjà de couvrir dans la même passe).
        assertEquals(
            listOf("vide"),
            com.pressia.data.laggingFeeds(mapOf("vide" to 7), emptyMap(), emptyMap(), keep = 1000)
        )
    }

    @Test fun `fenetre d'historique hors favoris`() {
        val now = cal(2026, java.util.Calendar.OCTOBER, 14)
        val cutoff = com.pressia.data.historyCutoffMs(now, 1) // 13 sept. 2026 (31 jours)
        fun ms(y: Int, m: Int, d: Int) = cal(y, m, d)
        val articles = listOf(
            art("recent", "f", published = ms(2026, java.util.Calendar.OCTOBER, 1)),
            art("vieux", "f", published = ms(2026, java.util.Calendar.JANUARY, 5)),
            art("vieux-star", "f", starred = true, published = ms(2025, java.util.Calendar.MARCH, 2)),
            art("vieux-later", "f", laterSaved = true, published = ms(2025, java.util.Calendar.MARCH, 2)),
            art("vieux-connu", "f", published = ms(2025, java.util.Calendar.MARCH, 2)),
            art("sans-date", "f")
        )
        val kept = com.pressia.data.withinHistory(articles, cutoff, setOf("vieux-connu"))
        assertEquals(listOf("recent", "vieux-star", "vieux-later", "vieux-connu", "sans-date"), kept.map { it.id })
        // Fenêtre nulle (sans limite) : tout passe, même le vieux.
        assertEquals(
            articles.map { it.id },
            com.pressia.data.withinHistory(articles, 0L, emptySet()).map { it.id }
        )
        // La retention (suppression en base) suit la meme regle, sans l'exemption des articles
        // deja connus : c'est elle qui fait partir un vieil article deja enregistre.
        val expired = articles.filter { com.pressia.data.beyondHistory(it, cutoff) }.map { it.id }
        assertEquals(listOf("vieux", "vieux-connu"), expired)
        // Sans limite, rien n'expire.
        assertTrue(articles.none { com.pressia.data.beyondHistory(it, 0L) })
    }

    private fun cal(y: Int, m: Int, d: Int): Long {
        val c = java.util.Calendar.getInstance()
        c.clear(); c.set(y, m, d, 12, 0, 0)
        return c.timeInMillis
    }

    @Test fun `plafond du quota par flux a l'import`() {
        val counts = mutableMapOf("f" to 1)
        // Quota de 2 avec 1 déjà compté : un seul inédit accepté, le suivant saute ;
        // déjà connu et étoile passent toujours (contenu rafraîchi, drapeau préservé).
        val kept = com.pressia.data.capByQuota(
            listOf(art("n1", "f"), art("n2", "f"), art("old", "f"), art("s", "f", starred = true)),
            counts, setOf("old"), keep = 2
        )
        assertEquals(listOf("n1", "old", "s"), kept.map { it.id })
        assertEquals(2, counts["f"])
        // Autre flux : compteur indépendant.
        val other = com.pressia.data.capByQuota(listOf(art("x", "g")), mutableMapOf(), emptySet(), keep = 2)
        assertEquals(listOf("x"), other.map { it.id })
    }

    @Test fun `publishedMs comprend secondes et millisecondes`() {
        assertEquals(1_760_000_000_000L, com.pressia.data.remote.publishedMs(1_760_000_000_000L))
        assertEquals(1_760_000_000_000L, com.pressia.data.remote.publishedMs(1_760_000_000L))
        assertEquals(0L, com.pressia.data.remote.publishedMs(0L))
    }

    @Test fun `empreinte du tableau read later`() {
        val h = com.pressia.data.remote.readLaterHash(setOf("b", "a"))
        // Déterministe, insensible à l'ordre, SHA-256 hexadécimal.
        assertEquals(h, com.pressia.data.remote.readLaterHash(setOf("a", "b")))
        assertTrue(h.matches(Regex("[0-9a-f]{64}")))
        // Un ajout, un retrait ou le vide changent l'empreinte (sinon le saut raterait).
        assertNotEquals(h, com.pressia.data.remote.readLaterHash(setOf("a", "b", "c")))
        assertNotEquals(h, com.pressia.data.remote.readLaterHash(setOf("a")))
        assertNotEquals(h, com.pressia.data.remote.readLaterHash(emptySet()))
    }

    @Test fun `nom de miniature stable par url`() {
        val n1 = com.pressia.data.local.ThumbStore.thumbFileName("https://ex.com/a.jpg")
        val n2 = com.pressia.data.local.ThumbStore.thumbFileName("https://ex.com/a.jpg")
        val n3 = com.pressia.data.local.ThumbStore.thumbFileName("https://ex.com/b.jpg")
        // Même URL = même fichier (plusieurs articles partagent le téléchargement).
        assertEquals(n1, n2)
        assertNotEquals(n1, n3)
        assertTrue(n1.endsWith(".jpg"))
        // SHA-1 hexadécimal : pas de séparateur, pas de casse ambiguë.
        assertTrue(n1.dropLast(4).matches(Regex("[0-9a-f]{40}")))
        // Valeur exacte : les vignettes déjà téléchargées portent ce nom, il ne doit pas changer
        // (la table hexadécimale remplace `"%02x".format`, même résultat à la lettre près).
        assertEquals("10b27a03030921815150cfbac8ae8af77253397b.jpg", n1)
        // Une image transparente est rangée en PNG : même empreinte, autre extension, et les deux
        // noms sont proposés (le cache doit retrouver l'un comme l'autre).
        val png = com.pressia.data.local.ThumbStore.thumbFileName("https://ex.com/a.jpg", "png")
        assertTrue(png.endsWith(".png"))
        assertEquals(n1.dropLast(4), png.dropLast(4))
        assertEquals(
            listOf(n1, png),
            com.pressia.data.local.ThumbStore.thumbFileNames("https://ex.com/a.jpg")
        )
    }

    @Test fun `sous-echantillonnage cale dans le gabarit`() {
        val s = com.pressia.data.local.ThumbStore.sampleSize(4000, 3000, 1080, 500)
        assertEquals(4, s)
        // Puissance de 2.
        assertTrue(s >= 1 && (s and (s - 1)) == 0)
        // Le décodé reste au plus à 2× le gabarit dans les deux dimensions (pas de pixels
        // inventés à la mise à l'échelle finale).
        assertTrue(4000 / s <= 1080 * 2 && 3000 / s <= 500 * 2)
        // Une image panoramique est bien réduite : l'ancienne règle (« les deux dimensions »)
        // la laissait en pleine résolution, ~29 Mo par bitmap.
        assertEquals(8, com.pressia.data.local.ThumbStore.sampleSize(12000, 600, 1080, 1080))
        assertTrue(12000 / 8 <= 1080 * 2)
        // Petite image : pas de réduction.
        assertEquals(1, com.pressia.data.local.ThumbStore.sampleSize(100, 100, 1080, 500))
        assertEquals(1, com.pressia.data.local.ThumbStore.sampleSize(0, 0, 1080, 500))
    }

    @Test fun `dimensions finales gardent le ratio`() {
        // Paysage : largeur du gabarit, hauteur proportionnelle.
        assertEquals(1080 to 500, com.pressia.data.local.ThumbStore.fitSize(2160, 1000, 1080, 500))
        // Portrait : hauteur du gabarit, largeur proportionnelle.
        assertEquals(250 to 500, com.pressia.data.local.ThumbStore.fitSize(1000, 2000, 1080, 500))
        // Plus petit que le gabarit : jamais agrandi (pas de pixels inventés).
        assertEquals(56 to 56, com.pressia.data.local.ThumbStore.fitSize(56, 56, 1080, 500))
    }

    @Test fun `favicon prefere l icone du compte puis le host`() {
        // Icône fournie par le compte : telle quelle.
        assertEquals(
            "https://example.com/icon.png",
            com.pressia.data.faviconUrlFor("https://example.com/icon.png", "https://www.frandroid.com/x", null, null)
        )
        // Sinon service Google sur le host (www. retiré).
        assertEquals(
            "https://www.google.com/s2/favicons?domain=frandroid.com&sz=128",
            com.pressia.data.faviconUrlFor(null, "https://www.frandroid.com/articles", null, null)
        )
        // Sans host exploitable : null (l'UI affiche l'initiale).
        assertNull(com.pressia.data.faviconUrlFor(null, null, null, "pas une url"))
    }

    private fun flags(
        id: String = "a", starred: Boolean = false, later: Boolean = false,
        cached: Boolean = false, unread: Boolean = true, readAt: Long? = null,
        laterProvider: String = ""
    ) = com.pressia.data.local.ArticleFlags(id, starred, later, laterProvider, cached, unread, readAt)

    @Test fun `resync d un flux local garde l etat lu`() {
        // Le fichier du flux ne porte aucun état de lecture : sans préservation, chaque
        // synchronisation repassait en non lus tous les articles déjà lus.
        val incoming = com.pressia.data.local.ArticleEntity(id = "a", feedId = "feed", title = "T")
        val prev = flags(unread = false, readAt = 1234L)
        val kept = com.pressia.data.mergeIncomingArticle(incoming, prev, keepRead = true)
        assertFalse(kept.unread)
        assertEquals(1234L, kept.readAt)
        // Un article rouvert localement (unread = true) le reste aussi : l'article fait foi.
        val reopened = com.pressia.data.mergeIncomingArticle(incoming, flags(unread = true, readAt = null), keepRead = true)
        assertTrue(reopened.unread)
        assertNull(reopened.readAt)
    }

    @Test fun `resync d un compte cloud garde l etat distant`() {
        // Compte connecté : le serveur fait foi (la file montante a déjà été poussée avant).
        val incoming = com.pressia.data.local.ArticleEntity(id = "a", feedId = "feed", title = "T", unread = false)
        val kept = com.pressia.data.mergeIncomingArticle(incoming, flags(unread = true), keepRead = false)
        assertFalse(kept.unread)
    }

    @Test fun `resync garde la date de passage en lu et l article complet`() {
        // readAt date la lecture locale (statistique « passés en lu sans ouvrir ») : le serveur
        // ne le transporte pas, donc l'écraser à chaque synchro remettait ce compteur à zéro.
        val incoming = com.pressia.data.local.ArticleEntity(id = "a", feedId = "feed", title = "T", unread = false)
        val kept = com.pressia.data.mergeIncomingArticle(incoming, flags(unread = false, readAt = 1234L), keepRead = false)
        assertEquals(1234L, kept.readAt)
        // Rouvert ailleurs (ou marqué non lu dans l'app) : ce n'est plus « passé en lu ».
        val reopened = com.pressia.data.local.ArticleEntity(id = "a", feedId = "feed", title = "T", unread = true)
        assertNull(
            com.pressia.data.mergeIncomingArticle(reopened, flags(unread = false, readAt = 1234L), keepRead = false).readAt
        )
        // Article complet extrait par Readability : son HTML survit à la resynchronisation,
        // sans quoi chaque passe rendait le petit extrait du flux.
        val fromFeed = com.pressia.data.local.ArticleEntity(id = "a", feedId = "feed", title = "T", content = "flux")
        val full = com.pressia.data.local.ArticleFlags(
            id = "a", starred = false, laterSaved = false, imageCached = true,
            fullFetched = true, content = "complet"
        )
        val merged = com.pressia.data.mergeIncomingArticle(fromFeed, full, keepRead = false)
        assertTrue(merged.fullFetched)
        assertEquals("complet", merged.content)
    }

    @Test fun `une lecture encore en file resiste a la descente`() {
        // La poussée a échoué (quota, réseau) : la ligne « read » attend toujours. La descente
        // ne doit pas rouvrir l'article avec l'état non lu du serveur.
        val incoming = com.pressia.data.local.ArticleEntity(id = "a", feedId = "feed", title = "T", unread = true)
        val kept = com.pressia.data.mergeIncomingArticle(
            incoming, flags(unread = false, readAt = 1234L), keepRead = false, pendingReads = setOf("a")
        )
        assertFalse(kept.unread)
        assertEquals(1234L, kept.readAt)
        // Sans ligne en attente, l'état du serveur reprend la main : comportement d'avant.
        val plain = com.pressia.data.mergeIncomingArticle(
            incoming, flags(unread = false, readAt = 1234L), keepRead = false
        )
        assertTrue(plain.unread)
    }

    @Test fun `resync garde etoiles read later et miniatures`() {
        val incoming = com.pressia.data.local.ArticleEntity(id = "a", feedId = "feed", title = "T")
        val kept = com.pressia.data.mergeIncomingArticle(
            incoming, flags(starred = true, later = true, cached = true), keepRead = false
        )
        assertTrue(kept.starred)
        assertTrue(kept.laterSaved)
        assertTrue(kept.imageCached)
        // Article inconnu : rien à reporter, la ligne arrive telle quelle.
        assertEquals(incoming, com.pressia.data.mergeIncomingArticle(incoming, null, keepRead = true))
    }

    @Test fun `images d un corps HTML resolues et dedupliquees`() {
        val html = """<p>texte</p><img src="/relatif.jpg"><img src="https://ex.com/abs.jpg">
            <img src="//cdn.ex.com/proto.jpg"><img src="https://ex.com/abs.jpg"><img src="data:image/png;base64,AAA">"""
        assertEquals(
            listOf("https://ex.com/relatif.jpg", "https://ex.com/abs.jpg", "https://cdn.ex.com/proto.jpg"),
            com.pressia.data.htmlImageUrls(html, "https://ex.com/article")
        )
        assertEquals(emptyList<String>(), com.pressia.data.htmlImageUrls(null, "https://ex.com"))
        assertEquals(emptyList<String>(), com.pressia.data.htmlImageUrls("   ", "https://ex.com"))
    }

    @Test fun `toutes les images d un article, miniature declaree puis corps`() {
        // La miniature déclarée par le flux vient en tête (c'est elle qui sert de bannière), puis
        // les images du corps : c'est cette liste qui est téléchargée à la synchronisation.
        assertEquals(
            listOf(
                "https://ex.com/miniature.jpg",
                "https://ex.com/corps-1.jpg",
                "https://ex.com/corps-2.jpg",
                "https://ex.com/corps-3.jpg"
            ),
            com.pressia.data.articleImageUrls(
                "https://ex.com/miniature.jpg",
                """<p>texte</p><img src="/corps-1.jpg"><img src="https://ex.com/corps-2.jpg">""",
                """<img src="/corps-3.jpg">""",
                "https://ex.com/a"
            )
        )
        // Une même URL (miniature reprise dans le corps) ne compte qu'une fois ; une miniature
        // relative ou absente est ignorée : elle ne se met pas en cache sous une clé d'URL.
        assertEquals(
            listOf("https://ex.com/thumb.jpg", "https://ex.com/corps-1.jpg"),
            com.pressia.data.articleImageUrls(
                "https://ex.com/thumb.jpg",
                """<img src="https://ex.com/thumb.jpg"><img src="https://ex.com/corps-1.jpg">""",
                null,
                "https://ex.com/a"
            )
        )
        assertEquals(listOf("https://ex.com/corps-1.jpg"), com.pressia.data.articleImageUrls("/miniature.jpg", """<img src="https://ex.com/corps-1.jpg">""", null, "https://ex.com/a"))
        assertEquals(emptyList<String>(), com.pressia.data.articleImageUrls(null, null, "  ", "https://ex.com/a"))
    }

    @Test fun `articles collants bornes, les derniers gardes`() {
        // Une longue session en accumulerait des milliers : la requête les lie un par un.
        val all = keptIds(emptySet(), (1..KEEP_MAX + 5).map { "a$it" })
        assertEquals(KEEP_MAX, all.size)
        assertEquals("a6", all.first())
        assertEquals("a${KEEP_MAX + 5}", all.last())
        // Un identifiant déjà gardé ne fait pas sortir les plus anciens.
        assertEquals(listOf("x", "y"), keptIds(setOf("x", "y"), listOf("x")).toList())
        assertEquals(setOf("x"), keptIds(setOf("x"), emptyList()))
        assertEquals(listOf("y"), keptIds(setOf("x", "y"), emptyList(), max = 1).toList())
    }

    @Test fun `lecture plus tard du compte, feedly et inoreader seulement`() {
        // L'étoile pilote le tableau du compte (clé d'appropriation complète ou service seul).
        assertTrue(providerUsesSaved("feedly"))
        assertTrue(providerUsesSaved("feedly#e20273de"))
        assertTrue(providerUsesSaved("inoreader#1f526b58"))
        assertFalse(providerUsesSaved("local"))
        assertFalse(providerUsesSaved(""))
        assertFalse(providerUsesSaved(null))
    }

    @Test fun `identifiant de dossier apres renommage`() {
        // Feedly garde l'identifiant (POST sur le meme dossier, verifie en direct).
        assertEquals("user/u/category/abc", renamedFolderId("feedly", "user/u/category/abc", "Ancien", "Nouveau"))
        assertEquals("user/u/category/abc", renamedFolderId("feedly#ab12", "user/u/category/abc", "Ancien", "Nouveau"))
        // Google Reader nomme ses etiquettes : l'identifiant suit le nouveau nom.
        assertEquals("user/1/label/Nouveau", renamedFolderId("inoreader", "user/1/label/Ancien", "Ancien", "Nouveau"))
        assertEquals("user/-/label/Favoris", renamedFolderId("freshrss", "user/-/label/Read later", "Read later", "Favoris"))
        // Nom contenant « / » : l'identifiant porte le libelle entier, pas son dernier morceau.
        assertEquals(
            "user/1/label/Series",
            renamedFolderId("inoreader", "user/1/label/TV / Films", "TV / Films", "Series")
        )
        assertEquals(
            "user/1/label/TV / Documentaires",
            renamedFolderId("inoreader", "user/1/label/TV / Films", "TV / Films", "TV / Documentaires")
        )
    }

    @Test fun `identifiant de dossier a creer selon le service`() {
        // Aucun agregateur n'a d'appel « creer un dossier » : il nait en y rangeant un flux.
        // Feedly garde l'identifiant fourni, d'ou l'UUID tire ici et reutilise tel quel en base.
        val fy = newFolderId("feedly", "44d0f79f", "Bon plan")!!
        assertTrue(fy.startsWith("user/44d0f79f/category/"))
        java.util.UUID.fromString(fy.substringAfterLast('/'))   // leve si ce n'est pas un UUID
        assertNotEquals(fy, newFolderId("feedly", "44d0f79f", "Bon plan"))
        // Google Reader (Inoreader, FreshRSS) : le dossier est une etiquette du compte.
        assertEquals("user/1003656126/label/Informatique", newFolderId("inoreader", "1003656126", " Informatique "))
        assertEquals("user/-/label/Actualites", newFolderId("freshrss#abc", "-", "Actualites"))
        // Sans compte, ou sans identifiant distant : rien a creer chez le service.
        assertNull(newFolderId("local", "-", "X"))
        assertNull(newFolderId("feedly", "", "X"))
        assertNull(newFolderId("feedly", null, "X"))
        assertNull(newFolderId("feedly", "uid", "   "))
    }

    @Test fun `opml aller-retour avec dossiers et caracteres speciaux`() {
        val feeds = listOf(
            OpmlFeed("https://a.example/feed?a=1&b=2", "A & B \"cite\"", "Actualites"),
            OpmlFeed("https://b.example/rss", "Sans dossier", null),
            OpmlFeed("https://c.example/atom", "Techno", "Techno & co")
        )
        val parsed = parseOpml(buildOpml(feeds, "Mes flux & plus"))
        // Meme ordre, memes noms, memes dossiers : le fichier est relu comme il a ete ecrit.
        assertEquals(feeds, parsed)
        // Les entites sont bien echappees dans le fichier lui-meme.
        assertTrue(buildOpml(feeds).contains("A &amp; B &quot;cite&quot;"))
    }

    @Test fun `opml dossier imbrique retient le plus proche et ignore le reste`() {        val xml = """<?xml version="1.0"?>
            <opml version="1.0"><body>
              <outline text="Parent">
                <outline text="Enfant">
                  <outline text="Flux" xmlUrl="https://x.example/feed" htmlUrl="https://x.example"/>
                </outline>
              </outline>
              <outline text="Direct" xmlurl="https://y.example/feed"/>
              <outline text="Dossier vide"/>
            </body></opml>"""
        // PressIA n'a qu'un niveau : le dossier retenu est le parent immediat, et un outline
        // sans xmlUrl n'est pas un flux (dossier vide compris).
        assertEquals(
            listOf(
                OpmlFeed("https://x.example/feed", "Flux", "Enfant"),
                OpmlFeed("https://y.example/feed", "Direct", null)
            ),
            parseOpml(xml)
        )
        // Fichier sans flux, ou pas un OPML du tout : liste vide, que l'appelant annonce.
        assertTrue(parseOpml("<opml><body><outline text=\"rien\"/></body></opml>").isEmpty())
        assertTrue(parseOpml("").isEmpty())
        assertEquals("a &amp; &lt;b&gt; &quot;c&quot; &apos;d&apos;", escapeXml("a & <b> \"c\" 'd'"))
    }

    @Test fun `surlignage du terme cherche dans A propos`() {
        // Meme regle que le filtre : casse ignoree, toutes les occurrences.
        assertEquals(listOf(0 until 4, 15 until 19), com.pressia.ui.termRanges("OPML et encore opml", "opml"))
        // Terme vide ou absent : aucune plage (une plage vide ferait boucler le surlignage).
        assertTrue(com.pressia.ui.termRanges("OPML", "").isEmpty())
        assertTrue(com.pressia.ui.termRanges("OPML", "rss").isEmpty())
        // Un terme qui chevaucherait sa propre repetition n'est pas compte deux fois.
        assertEquals(listOf(0 until 2), com.pressia.ui.termRanges("aaa", "aa"))
    }

    @Test fun `freshrss adresse du serveur et jeton du compte`() {
        // Le schema manque souvent a la saisie : on l'ajoute.
        assertEquals("https://freshrss.exemple.org", freshRssBaseUrl("freshrss.exemple.org"))
        // Barres de fin, adresse complete des reglages, casse du schema : meme serveur.
        assertEquals("https://freshrss.exemple.org", freshRssBaseUrl("https://freshrss.exemple.org/"))
        assertEquals("https://freshrss.exemple.org", freshRssBaseUrl(" https://freshrss.exemple.org/api/greader.php/ "))
        assertEquals("http://10.0.2.2:8898", freshRssBaseUrl("http://10.0.2.2:8898/"))
        // Un autre protocole ou une adresse vide ne menent nulle part.
        assertEquals("", freshRssBaseUrl("ftp://freshrss.exemple.org"))
        assertEquals("", freshRssBaseUrl("https://"))
        assertEquals("", freshRssBaseUrl("   "))
        // Le jeton stocke porte le serveur : relu, il redonne les deux morceaux.
        val stored = freshRssToken("freshrss.exemple.org/", "jc/abc=123")
        assertEquals("freshrss|https://freshrss.exemple.org|jc/abc=123", stored)
        assertEquals("https://freshrss.exemple.org", freshrssAuth(stored)?.baseUrl)
        assertEquals("jc/abc=123", freshrssAuth(stored)?.token)
        // Jeton d'un autre service, ou morceau manquant : illisible, jamais devine.
        assertEquals(null, freshrssAuth("cookie:al=xyz"))
        assertEquals(null, freshrssAuth("freshrss|https://freshrss.exemple.org|"))
        assertEquals(null, freshrssAuth("freshrss||abc"))
        assertEquals(null, freshrssAuth(null))
    }

    @Test fun `freshrss est un agregateur a part entiere`() {
        // Libelle du compte, etoile poussee au serveur (etiquette `starred` = ses favoris).
        assertEquals("FreshRSS", serviceLabel("freshrss"))
        assertTrue(providerUsesSaved("freshrss"))
        assertTrue(providerUsesSaved("freshrss#1f526b58"))
        // Pas de marquage lu automatique cote serveur : l'etat local reste fiable sans borne.
        assertEquals(null, com.pressia.data.remote.autoReadAgeMs("freshrss"))
    }

    @Test fun `deplacement d'un flux dans un dossier fusionne`() {
        // Dossier de deux comptes : l'ordre affiche melange les deux listes (rang puis titre).
        val all = listOf("a", "b", "x", "c", "d")
        val visible = all
        assertEquals(listOf("b", "a", "x", "c", "d"), movedFeedOrder(all, "a", 1, visible))
        assertEquals(listOf("a", "x", "b", "c", "d"), movedFeedOrder(all, "b", 1, visible))
        // Le premier ne monte pas, le dernier ne descend pas : rien a ecrire.
        assertEquals(null, movedFeedOrder(all, "a", -1, visible))
        assertEquals(null, movedFeedOrder(all, "d", 1, visible))
    }

    @Test fun `deplacement saute les flux masques sans non-lus`() {
        // `b` et `c` sont masques par le filtre : descendre `a` le pose apres `x`.
        val all = listOf("a", "b", "c", "x", "d")
        val visible = listOf("a", "x", "d")
        assertEquals(listOf("b", "c", "x", "a", "d"), movedFeedOrder(all, "a", 1, visible))
        assertEquals(listOf("x", "a", "b", "c", "d"), movedFeedOrder(all, "x", -1, visible))
    }

    @Test fun `deplacement d'un dossier fusionne`() {
        // Dossier fusionne = plusieurs identifiants reels derriere un seul affiche.
        val groups = listOf(listOf("a1", "a2"), listOf("b"), listOf("c1", "c2"))
        // Descendre le premier dossier amene ses deux identifiants apres « b ».
        assertEquals(listOf("b", "a1", "a2", "c1", "c2"), movedFolderOrder(groups, 0, 1))
        // Le dernier ne descend pas, le premier ne monte pas.
        assertEquals(null, movedFolderOrder(groups, 2, 1))
        assertEquals(null, movedFolderOrder(groups, 0, -1))
    }

    @Test fun `recherche fts - mots, prefixes et ponctuation`() {
        // La ponctuation separe les mots comme le tokenizer : l'apostrophe typographique et la
        // droite donnent les memes mots, et les jokers de LIKE ne sont plus des motifs.
        assertEquals(listOf("l", "article"), ftsTokens("l’article"))
        assertEquals(listOf("l", "article"), ftsTokens("l'article"))
        assertEquals(listOf("100"), ftsTokens("100%"))
        assertEquals(listOf("a", "b"), ftsTokens("a_b"))
        assertEquals(emptyList<String>(), ftsTokens("% %%"))
        // Chaque mot est un prefixe, cite (un mot-cle FTS comme « or » reste un mot).
        assertEquals("\"alpha\"* \"beta\"*", ftsAll(listOf("alpha", "beta")))
        // FTS4 n'accepte la portee de colonne que sous la forme `colonne:mot*` (voir `ftsColumn`)
        assertEquals("title:or*", ftsColumn("title", listOf("or")))
        assertEquals("author:alpha* author:beta*", ftsColumn("author", listOf("alpha", "beta")))
    }

    @Test fun `curseur de defilement - part visible et avancement`() {
        // En haut : 0 ; en bas (premier visible = dernier départ possible) : 1.
        assertEquals(0f, scrollBarProgress(0, 0, 100, 100, 10), 1e-6f)
        assertEquals(0f, scrollBarProgress(0, 0, 100, 5, 5), 1e-6f)
        assertEquals(1f, scrollBarProgress(90, 0, 100, 100, 10), 1e-6f)
        // À mi-chemin de la première ligne : (0 + 0,5) / (100 - 10).
        assertEquals(0.5f / 90f, scrollBarProgress(0, 50, 100, 100, 10), 1e-6f)
        // Part visible en pixels : six cartes de 300 px dont la dernière commence à l'écran,
        // fenêtre de 1000 px → trois cartes et demie visibles, pas six (c'était le défaut).
        assertEquals(1000f / 1800f, scrollBarFractionPx(List(6) { 300 }, 6, 1000), 1e-6f)
        assertEquals(1f, scrollBarFractionPx(List(6) { 100 }, 6, 1000), 1e-6f)
        assertEquals(0f, scrollBarFractionPx(emptyList(), 6, 1000), 1e-6f)
    }

    @Test fun `file, seul un refus explicite jette la ligne`() {
        // Panne serveur (5xx), réseau, quota et session expirée : rien ne presse, la ligne reste
        // en file — la jeter perdrait le marquage, que la réconciliation rouvrirait ensuite.
        assertFalse(queueRefusalIsPermanent(java.io.IOException("offline"), rateLimited = false))
        assertFalse(queueRefusalIsPermanent(RuntimeException("429"), rateLimited = true))
        assertFalse(queueRefusalIsPermanent(httpError(429), rateLimited = true))
        assertFalse(queueRefusalIsPermanent(httpError(500), rateLimited = false))
        assertFalse(queueRefusalIsPermanent(RuntimeException("x", httpError(503)), rateLimited = false))
        assertFalse(queueRefusalIsPermanent(httpError(408), rateLimited = false))
        assertFalse(queueRefusalIsPermanent(httpError(401), rateLimited = false))
        assertFalse(queueRefusalIsPermanent(httpError(403), rateLimited = false))
        // Refus explicite : identifiant inconnu, argument invalide. Aucun essai ne le changera.
        assertTrue(queueRefusalIsPermanent(httpError(400), rateLimited = false))
        assertTrue(queueRefusalIsPermanent(httpError(404), rateLimited = false))
        assertTrue(queueRefusalIsPermanent(IllegalArgumentException("id refusé"), rateLimited = false))
    }

    @Test fun `desabonnement partiel garde le flux chez le compte restant`() {
        val feedly = com.pressia.data.PressRepository.FeedFollower("feedly#a", "feed/https://ex.fr/rss")
        val ino = com.pressia.data.PressRepository.FeedFollower("inoreader#b", "feed/http://ex.fr/rss")
        // Un seul compte coché : l'autre garde la ligne (articles, étoiles et lus conservés).
        assertEquals("inoreader#b", feedSurvivor(listOf(feedly, ino), setOf("feedly#a")))
        // Tous cochés : plus personne ne le suit, la ligne et ses articles partent.
        assertNull(feedSurvivor(listOf(feedly, ino), setOf("feedly#a", "inoreader#b")))
        // Choix portant un compte inconnu : le flux reste chez les deux.
        assertEquals("feedly#a", feedSurvivor(listOf(feedly, ino), setOf("autre#x")))
        assertNull(feedSurvivor(emptyList(), setOf("feedly#a")))
    }

    @Test fun `flux disparu - suivi connu, verifie impossible ou plus suivi`() {
        // Un compte qui suit encore le flux de façon certaine le garde.
        assertEquals(FeedKeeper.Account("b"), feedKeeper(listOf("a" to false, "b" to true)))
        // Un compte injoignable interdit de conclure : la ligne est gardée, pas supprimée.
        assertEquals(FeedKeeper.Unknown, feedKeeper(listOf("a" to false, "b" to null)))
        // Un suivi connu l'emporte sur un compte injoignable (priorité au certain).
        assertEquals(FeedKeeper.Account("a"), feedKeeper(listOf("a" to true, "b" to null)))
        // Tous ont répondu et personne ne le suit : la ligne part.
        assertEquals(FeedKeeper.Delete, feedKeeper(listOf("a" to false, "b" to false)))
        assertEquals(FeedKeeper.Delete, feedKeeper(emptyList()))
    }

    @Test fun `desabonnement - un compte injoignable n est pas un abonne`() {
        val feedly = com.pressia.data.PressRepository.FeedFollower("feedly#a", "feed/https://ex.fr/rss")
        val ino = com.pressia.data.PressRepository.FeedFollower("inoreader#b", "feed/https://ex.fr/rss")
        // Toutes les réponses sont arrivées : seuls les vrais abonnés sont retirés.
        assertEquals(listOf(feedly), followersOf(listOf(feedly), emptySet(), "feedly#a", "feed/x"))
        // Un compte en échec (session expirée, quota) n'est jamais inventé abonné : seul le
        // propriétaire de la ligne est repris, pour ne pas oublier de le retirer chez lui.
        assertEquals(
            listOf(feedly),
            followersOf(listOf(feedly), setOf("inoreader#b"), "feedly#a", "feed/x")
        )
        // Échec du propriétaire lui-même, aucun abonné confirmé : il est tenté quand même.
        assertEquals(
            listOf(com.pressia.data.PressRepository.FeedFollower("feedly#a", "feed/x")),
            followersOf(emptyList(), setOf("feedly#a"), "feedly#a", "feed/x")
        )
        // Ligne sans compte (flux local) : rien à retirer.
        assertEquals(emptyList<Any>(), followersOf(emptyList(), setOf("feedly#a"), null, "feed/x"))
        // Abonné confirmé ailleurs, propriétaire déjà présent : pas de doublon.
        assertEquals(
            listOf(ino),
            followersOf(listOf(ino), setOf("inoreader#b"), "inoreader#b", "feed/x")
        )
    }

    @Test fun `etoile read later d un flux non suivi`() {
        // Flux encore abonné : son compte décide, une provenance périmée ne change rien.
        assertTrue(savedByAccount("inoreader#a", "feedly", setOf("feedly", "inoreader")))
        assertFalse(savedByAccount("local", "feedly", setOf("feedly")))
        // Flux non suivi : la provenance posée sur l'article décide, si le service est connecté.
        assertTrue(savedByAccount(null, "feedly", setOf("feedly")))
        assertFalse(savedByAccount(null, "feedly", emptySet()))
        assertFalse(savedByAccount(null, "", setOf("feedly")))
    }

    @Test fun `cible de l etoile pour un flux partage`() {
        val feedly = com.pressia.data.CloudAccount("feedly#a", "feedly", "t1")
        val ino = com.pressia.data.CloudAccount("inoreader#b", "inoreader", "t2")
        // Nouvelle etoile sur un flux abonne : le compte du flux.
        assertEquals(feedly, laterActionTarget("feedly#a", false, "", listOf(feedly, ino)))
        // Marquage importe d'Inoreader sur un flux possede par Feedly : Inoreader recoit le retrait.
        assertEquals(ino, laterActionTarget("feedly#a", true, "inoreader", listOf(feedly, ino)))
        // Flux non suivi : le service de la provenance.
        assertEquals(ino, laterActionTarget(null, false, "inoreader", listOf(feedly, ino)))
        // Aucun service connu : etoile locale.
        assertNull(laterActionTarget(null, false, "", listOf(feedly, ino)))
        // Deux comptes du meme service : le retrait part au compte proprietaire du flux, pas au
        // premier du service (qui repond OK sans rien retirer, et le favori revient).
        val feedly2 = com.pressia.data.CloudAccount("feedly#b", "feedly", "t3")
        assertEquals(feedly2, laterActionTarget("feedly#b", true, "feedly", listOf(feedly, feedly2)))
    }

    @Test fun `retrait d etoile partage vise tous les comptes du service`() {
        val feedlyA = com.pressia.data.CloudAccount("feedly#a", "feedly", "t1")
        val feedlyB = com.pressia.data.CloudAccount("feedly#b", "feedly", "t2")
        val ino = com.pressia.data.CloudAccount("inoreader#c", "inoreader", "t3")
        val accounts = listOf(feedlyA, feedlyB, ino)
        // Flux partagé suivi par les deux comptes Feedly : le retrait part chez les deux.
        assertEquals(
            listOf(feedlyA, feedlyB),
            com.pressia.data.starActionTargets(
                feedlyA, "feedly#a", "feedly#a\nfeedly#b", accounts
            )
        )
        // Flux non suivi (tableau d'un compte) : tous les comptes du service.
        assertEquals(
            listOf(feedlyA, feedlyB),
            com.pressia.data.starActionTargets(feedlyB, null, "", accounts)
        )
        // Un flux sans compte (ou un service sans « Read later ») ne vise personne.
        val local = com.pressia.data.CloudAccount("local", "local", "t")
        assertEquals(
            emptyList<com.pressia.data.CloudAccount>(),
            com.pressia.data.starActionTargets(local, "local", "", listOf(local))
        )
    }

    @Test fun `la fusion garde le compte source de la ligne existante`() {
        val prev = com.pressia.data.local.ArticleFlags(
            id = "a1", starred = false, laterSaved = false, imageCached = false,
            sourceAccount = "feedly#a"
        )
        val incoming = com.pressia.data.local.ArticleEntity(
            id = "a1", feedId = "feed/x", title = "T", url = "https://x.invalid/1",
            sourceAccount = "feedly#b"
        )
        assertEquals(
            "feedly#a",
            com.pressia.data.mergeIncomingArticle(incoming, prev, keepRead = false).sourceAccount
        )
    }

    @Test fun `deplacement feedly garde les autres collections`() {
        // Un flux rangé dans « Tech » et « News » : le déplacer vers « Lu » doit garder « News ».
        assertEquals(
            listOf("news", "lu"),
            movedFeedlyCategoryIds(listOf("news", "tech"), from = "tech", to = "lu")
        )
        // Sortie de dossier : seule l'ancienne part, les autres restent.
        assertEquals(listOf("news"), movedFeedlyCategoryIds(listOf("news", "tech"), from = "tech", to = null))
        // Cible déjà présente : pas de doublon.
        assertEquals(listOf("news"), movedFeedlyCategoryIds(listOf("news", "tech"), from = "tech", to = "news"))
    }

    @Test fun `restauration des preferences selon jetons et cles locales`() {
        // Réglage ordinaire : restauré.
        assertTrue(shouldRestorePref("view_mode", hasTokens = false))
        // Jeton : seulement si le fichier a été exporté avec.
        assertFalse(shouldRestorePref("token", hasTokens = false))
        assertTrue(shouldRestorePref("token", hasTokens = true))
        // Cache propre à l'appareil : jamais, même avec les jetons.
        assertFalse(shouldRestorePref(Prefs.LAST_SYNC_AT.name, hasTokens = true))
    }

    @Test fun `format de sauvegarde non entier refuse`() {
        // « 1.5 » n'est pas un export de PressIA : arrondi à 1, il serait accepté à tort.
        val batard = org.json.JSONObject().put("backupVersion", 1.5)
        val e = assertThrows(IllegalArgumentException::class.java) {
            com.pressia.data.checkBackupFormat(batard)
        }
        assertTrue(e.message!!.contains("1.5"))
    }

    @Test fun `etat oauth compare a celui emis`() {
        // Sans etat emis, rien n'est accepte (un retour non sollicite est ignore).
        assertFalse(OAuth.checkState(null))
        assertFalse(OAuth.checkState("abc"))
        val state = OAuth.beginState()
        assertTrue(OAuth.checkState(state))
        assertFalse(OAuth.checkState(state + "x"))
        assertFalse(OAuth.checkState(null))
    }

    @Test fun `etat oauth est propre a chaque service`() {
        // Deux flux qui se chevauchent : un etat global etait ecrase par le second, et le
        // retour du premier etait refuse (« etat de securite absent ou different »).
        val feedlyState = OAuth.beginState()
        val inoState = OAuth.beginStateInoreader()
        assertTrue(OAuth.checkStateFor("feedly", feedlyState))
        assertTrue(OAuth.checkStateFor("inoreader", inoState))
        // L'etat d'un service n'est pas accepte par l'autre.
        assertFalse(OAuth.checkStateFor("inoreader", feedlyState))
        assertFalse(OAuth.checkStateFor("feedly", inoState))
        // Un etat deja consomme ne se rejoue pas.
        assertFalse(OAuth.checkStateFor("feedly", feedlyState))
        assertFalse(OAuth.checkStateFor("inoreader", inoState))
    }

    @Test fun `affiche video sous echantillonnee`() {
        assertEquals(1, com.pressia.ui.videoArtSampleSize(192, 192))
        assertEquals(1, com.pressia.ui.videoArtSampleSize(384, 384))
        assertEquals(2, com.pressia.ui.videoArtSampleSize(385, 385))
        assertEquals(2, com.pressia.ui.videoArtSampleSize(768, 768))
        assertEquals(32, com.pressia.ui.videoArtSampleSize(12000, 12000))
        assertEquals(1, com.pressia.ui.videoArtSampleSize(0, 0))
    }

    @Test fun `serveur freshrss en clair signale`() {
        // Le mot de passe et le jeton d'authentification transitent en clair sur un serveur
        // HTTP : la connexion doit le signaler (une confirmation est demandee).
        assertTrue(com.pressia.data.remote.freshRssIsCleartext("http://freshrss.exemple.org"))
        // Schema absent : `freshRssBaseUrl` suppose HTTPS, donc la connexion est chiffree.
        assertFalse(com.pressia.data.remote.freshRssIsCleartext("freshrss.exemple.org"))
        assertFalse(com.pressia.data.remote.freshRssIsCleartext("https://freshrss.exemple.org"))
        assertFalse(com.pressia.data.remote.freshRssIsCleartext(""))
    }

    @Test fun `journal de synchronisation jamais exporte`() {
        // Le journal des 48 heures est un etat de l'appareil : il documentait « jamais
        // exporte » mais ne figurait pas dans la liste des exclusions — il sortait donc dans
        // le fichier de sauvegarde, section « Options ».
        assertTrue(Prefs.SYNC_LOG.name in com.pressia.data.NON_EXPORTED_PREFS)
        assertFalse(shouldRestorePref(Prefs.SYNC_LOG.name, hasTokens = true))
        // Le filtre d'export est le meme : la section « Options » ne doit pas le laisser passer.
        val exported = org.json.JSONObject()
            .put(Prefs.SYNC_LOG.name, "[{\"t\":1,\"k\":\"err\",\"w\":\"Inoreader\",\"m\":\"échec\"}]")
            .put(Prefs.LAST_SYNC_AT.name, 123L)
            .put("view_mode", "list")
        val kept = com.pressia.data.restorablePrefs(exported, hasTokens = false)
        assertFalse("le journal ne doit pas sortir", Prefs.SYNC_LOG.name in kept)
        assertFalse("last_sync_at ne doit pas sortir", Prefs.LAST_SYNC_AT.name in kept)
        assertTrue("un reglage ordinaire doit sortir", "view_mode" in kept)
    }

    @Test fun `titre de flux nettoye des entites et balises`() {
        assertEquals("", cleanTitle(null))
        assertEquals("", cleanTitle("   "))
        assertEquals("Le Comptoir du Hardware", cleanTitle("Le Comptoir&nbsp;du  Hardware"))
        assertEquals("Titre simple", cleanTitle("<b>Titre</b> simple"))
        assertEquals("A & B", cleanTitle("A &amp; B"))
    }

    @Test fun `atom choisit le lien alternate, pas le self`() {
        val xml = """<feed xmlns="http://www.w3.org/2005/Atom">
            <entry>
                <title>Entree</title>
                <link rel="self" href="https://ex.com/feed"/>
                <link rel="alternate" href="https://ex.com/article"/>
                <link rel="enclosure" href="https://ex.com/audio.mp3"/>
            </entry>
        </feed>"""
        val arts = LocalRssFetcher.parse(xml, "f")
        assertEquals(1, arts.size)
        assertEquals("https://ex.com/article", arts[0].url)
        // Le parsing laisse une entree sans date a 0 ; le depot lui donne ensuite la date de sa
        // premiere synchronisation, conservee aux passes suivantes (voir withSyncDate).
        assertEquals(0L, arts[0].published)
    }

    @Test fun `restauration ne retient que les preferences sures`() {
        // La décision est pure (restorablePrefs) : une régression qui laisserait passer un
        // secret ou une clé de l'appareil casserait ce test, pas la suite entière.
        val o = org.json.JSONObject(
            """{"view_mode":"list","token":"secret","last_sync_at":42,"wifi_only":true,
                "objet":{"a":1},"rien":null}"""
        )
        val sans = com.pressia.data.restorablePrefs(o, hasTokens = false)
        assertEquals("list", sans["view_mode"])
        assertEquals(true, sans["wifi_only"])
        assertFalse("token" in sans)          // secret : ignoré sans les jetons
        assertFalse("last_sync_at" in sans)   // clé propre à l'appareil
        assertFalse("objet" in sans)          // type inexploitable (sauvegarde abîmée)
        assertFalse("rien" in sans)
        // Avec les jetons, le secret revient ; la clé de l'appareil, jamais.
        val avec = com.pressia.data.restorablePrefs(o, hasTokens = true)
        assertEquals("secret", avec["token"])
        assertFalse("last_sync_at" in avec)
    }

    @Test fun `opml ecarte les caracteres de controle`() {
        // Un titre porteur d'une entité numérique (&#1;) donnerait un fichier XML 1.0 invalide,
        // que le lecteur d'en face refuserait en entier.
        val xml = com.pressia.data.buildOpml(
            listOf(com.pressia.data.OpmlFeed("https://ex.com/rss", "Titre\u0001 & Cie", null))
        )
        assertFalse(xml.contains('\u0001'))
        assertEquals(
            "Titre & Cie",
            org.jsoup.Jsoup.parse(xml, "", org.jsoup.parser.Parser.xmlParser())
                .selectFirst("outline")?.attr("text")
        )
    }

    // ----- Garde-fous des corrections d'audit -----

    @Test fun `atom date la publication meme ecrite apres updated`() {
        // WordPress (Atom) écrit `<updated>` **avant** `<published>` : prendre « la première
        // date rencontrée » datait un vieux billet réédité d'aujourd'hui.
        val xml = """<?xml version="1.0" encoding="UTF-8"?>
<feed xmlns="http://www.w3.org/2005/Atom"><entry>
  <id>a1</id><title>T</title><link rel="alternate" href="https://ex.com/a"/>
  <updated>2026-10-21T18:06:20Z</updated>
  <published>2026-10-21T16:19:38Z</published>
</entry></feed>"""
        val arts = LocalRssFetcher.parse(xml, "f")
        assertEquals(
            java.time.Instant.parse("2026-10-21T16:19:38Z").toEpochMilli(),
            arts.first().published
        )
    }

    @Test fun `date impossible laissee sans date`() {
        // Une date hors calendrier ne doit pas être glissée (2026-13-01 → janvier 2027).
        val xml = """<rss><channel><item><title>T</title><link>https://ex.com/a</link>
            <pubDate>Mon, 32 Jun 2026 10:00:00 +0000</pubDate></item></channel></rss>"""
        assertEquals(0L, LocalRssFetcher.parse(xml, "f").first().published)
    }

    @Test fun `chemin inoreader - les separateurs d url sont echappes`() {
        // `?` et `#` terminent le chemin même avec `encoded = true` : un flux dont l'adresse en
        // porte était tronqué et ne remontait jamais ses articles.
        assertEquals(
            "feed/https://news.google.com/rss%3Fhl=fr&gl=FR",
            escapedStreamPath("feed/https://news.google.com/rss?hl=fr&gl=FR")
        )
        assertEquals("feed/http://ex.com/a%23b", escapedStreamPath("feed/http://ex.com/a#b"))
        // Les barres et les deux-points restent bruts (forme acceptée par Inoreader).
        assertEquals("feed/https://ex.com/rss", escapedStreamPath("feed/https://ex.com/rss"))
    }

    @Test fun `paquets de html bornes par la taille`() {
        // Un article énorme occupe son paquet, même seul (jamais coupé).
        assertEquals(listOf(listOf("a")), chunkByHtmlSize(listOf("a" to 300_000)))
        // Deux petits tiennent ensemble.
        assertEquals(listOf(listOf("a", "b")), chunkByHtmlSize(listOf("a" to 100, "b" to 100)))
        // Le dépassement du budget ouvre un nouveau paquet.
        assertEquals(
            listOf(listOf("a"), listOf("b")),
            chunkByHtmlSize(listOf("a" to 200_000, "b" to 100_000))
        )
        assertTrue(chunkByHtmlSize(emptyList()).isEmpty())
        // Le nombre d'identifiants est plafonné même quand le HTML est vide (limite SQLite).
        val many = (1..600).map { "id$it" to 0 }
        val chunks = chunkByHtmlSize(many)
        assertEquals(listOf(500, 100), chunks.map { it.size })
    }

    @Test fun `choix de portee suit l ordre de l accueil`() {
        val f1 = com.pressia.data.PressRepository.Folder("d1", "Dossier A", listOf("d1"), listOf("local"))
        val f2 = com.pressia.data.PressRepository.Folder("d2", "Dossier B", listOf("d2"), listOf("local"))
        val e1 = com.pressia.data.local.SubscriptionEntity("u1", "Flux 1", categoryId = "d1", sortOrder = 2)
        val e2 = com.pressia.data.local.SubscriptionEntity("u2", "Flux 2", categoryId = "d1", sortOrder = 1)
        val orphan = com.pressia.data.local.SubscriptionEntity("u3", "Sans dossier", categoryId = null)
        val entries = scopeEntries(listOf(f1, f2), listOf(e1, e2, orphan))
        // Dossiers dans l'ordre, chacun suivi de ses flux triés, puis les flux sans dossier.
        assertEquals(
            listOf("d1", "u2", "u1", "d2", "u3"),
            entries.map { it.scope.categoryId ?: it.scope.feedId }
        )
    }

    @Test fun `extension de l image copiee d apres ses octets`() {
        assertEquals("png", imageExtension(byteArrayOf(0x89.toByte(), 0, 0, 0, 0, 0, 0, 0, 0)))
        assertEquals("gif", imageExtension(byteArrayOf('G'.code.toByte(), 0, 0, 0, 0, 0, 0, 0, 0)))
        val webp = ByteArray(13).also { it[0] = 'R'.code.toByte(); it[8] = 'W'.code.toByte() }
        assertEquals("webp", imageExtension(webp))
        assertEquals("jpg", imageExtension(byteArrayOf(0xFF.toByte(), 0xD8.toByte())))
    }

    @Test fun `jeton feedly seulement plausible`() {
        val token = "a".repeat(50)
        assertEquals(token, sessionFrom("feedly.authed=$token"))
        // Un drapeau court n'est pas un jeton ; un en-tête collé avec espaces non plus.
        assertNull(sessionFrom("feedly.authed=1"))
        assertNull(sessionFrom("feedly.authed=" + "a b".repeat(30)))
        assertEquals(token, sessionFrom("autre=1; feedly.session=\"$token\""))
        assertNull(sessionFrom(null))
    }

    @Test fun `abonnements d une sauvegarde tolere champs absents`() {
        val arr = org.json.JSONArray()
            .put(org.json.JSONObject().put("id", "u1").put("title", "T"))
            .put(org.json.JSONObject().put("id", "u2").put("title", "T2").put("categoryId", "null"))
            .put(org.json.JSONObject().put("title", "Sans id"))
            .put(org.json.JSONObject.NULL)
        val subs = arr.toSubscriptionList()
        assertEquals(2, subs.size)
        // Champs absents : défauts de l'entité, pas d'exception.
        assertEquals("local", subs[0].provider)
        assertNull(subs[0].categoryId)
        assertEquals(0, subs[0].sortOrder)
        // La chaîne « null » d'anciennes versions vaut absence de dossier.
        assertNull(subs[1].categoryId)
    }

    @Test fun `fusion d'un article resynchronise - extraction, lecture en file, fenetre d'auto-lecture`() {
        val published = 1_700_000_000_000L
        val prev = com.pressia.data.local.ArticleFlags(
            id = "a1", starred = false, laterSaved = false, imageCached = true,
            unread = false, readAt = 1_000L, fullFetched = true,
            content = "<p>corps extrait</p>"
        )
        val incoming = com.pressia.data.local.ArticleEntity(
            id = "a1", feedId = "f1", title = "T1", content = "<p>petit extrait</p>",
            published = published, unread = true
        )

        // Le service ne renvoie que l'extrait : l'extraction Readability survit, sinon elle
        // serait à refaire à chaque synchronisation.
        val kept = mergeIncomingArticle(incoming, prev, keepRead = false)
        assertTrue(kept.fullFetched)
        assertEquals("<p>corps extrait</p>", kept.content)

        // Une lecture encore dans la file montante n'est pas défaite par la descente.
        val queued = mergeIncomingArticle(incoming, prev, keepRead = false, pendingReads = setOf("a1"))
        assertFalse(queued.unread)
        assertEquals(1_000L, queued.readAt)

        // Hors file, l'état du serveur fait foi : l'article est rouvert.
        assertTrue(kept.unread)
        assertNull(kept.readAt)

        // Au-delà de la fenêtre d'auto-lecture du service (article plus vieux que la borne), le
        // « lu » distant ne prouve plus une lecture : l'état local reste.
        val old = mergeIncomingArticle(
            incoming, prev, keepRead = false, keepReadBeforeMs = published + 1
        )
        assertFalse(old.unread)
        assertEquals(1_000L, old.readAt)
    }

    @Test fun `un HTML d'article trop imbrique ne fait pas deborder la pile`() {
        // Un flux hostile peut livrer 20 000 <span> imbriques dans un paragraphe, sous le plafond
        // de 300 000 caractères. Avant MAX_NEST, `walk`/`inlineText` récursaient jusqu'au
        // StackOverflowError - une Error que le catch de `articleBlocks` n'attrape pas : l'app se
        // fermait à l'ouverture de l'article.
        val depth = 20_000
        val html = "<p>" + "<span>".repeat(depth) + "texte final" + "</span>".repeat(depth) + "</p>"
        val blocks = com.pressia.ui.articleBlocks(html, "https://ex.com")
        assertTrue(blocks.isNotEmpty())
        assertTrue(blocks.joinToString(" ") { it.toString() }.contains("texte final"))
    }

    @Test fun `marquage au defilement ignore les mutations de liste et exige un mouvement`() {
        // Rien de neuf au-dessus de la ligne : aucun marquage.
        assertEquals(
            emptyList<String>(),
            com.pressia.ui.freshScrollReadIds(setOf("a"), setOf("a"), listChanged = false, anchorMoved = true)
        )
        // Un nouvel identifiant au-dessus de la ligne ne compte que si la liste n'a pas changé et
        // que l'ancre a bougé : une insertion, un article remis non lu ou un retrait ne marquent rien.
        assertEquals(
            listOf("b"),
            com.pressia.ui.freshScrollReadIds(setOf("a"), setOf("a", "b"), listChanged = false, anchorMoved = true)
        )
        assertEquals(
            emptyList<String>(),
            com.pressia.ui.freshScrollReadIds(setOf("a"), setOf("a", "b"), listChanged = true, anchorMoved = true)
        )
        // Après un marquage lu ou une synchro pendant le défilement, b reste marquable s'il était
        // déjà non lu dans la liste précédente.
        assertEquals(
            listOf("b"),
            com.pressia.ui.freshScrollReadIds(
                setOf("a"), setOf("a", "b"), listChanged = true, anchorMoved = true, prevUnread = setOf("a", "b")
            )
        )
        assertEquals(
            emptyList<String>(),
            com.pressia.ui.freshScrollReadIds(setOf("a"), setOf("a", "b"), listChanged = false, anchorMoved = false)
        )
    }

    @Test fun `article sans date recoit la date de synchronisation puis la conserve`() {
        val at = 1_700_000_000_000L
        val incoming = com.pressia.data.local.ArticleEntity(id = "a", feedId = "f", title = "T", published = 0L)
        val first = com.pressia.data.withSyncDate(incoming, null, at)
        assertEquals(at, first.published)
        val prev = com.pressia.data.local.ArticleFlags(
            id = "a", starred = false, laterSaved = false, imageCached = false, published = at
        )
        val next = com.pressia.data.withSyncDate(incoming, prev, at + 60_000L)
        assertEquals("la date de première synchro ne bouge plus", at, next.published)
        val dated = incoming.copy(published = at - 5_000L)
        assertEquals(at - 5_000L, com.pressia.data.withSyncDate(dated, prev, at).published)
    }

    @Test fun `followers d un flux importe remappes vers les comptes de l appareil`() {
        val file = listOf(
            com.pressia.data.local.SubscriptionEntity(
                id = "feed/https://ex.fr/rss", title = "T", provider = "feedly#vieux",
                followers = "feedly#vieux\ninoreader#b"
            )
        )
        val kept = com.pressia.data.importedSubscriptions(
            file,
            knownAccounts = setOf("feedly#nouveau", "inoreader#b"),
            remap = mapOf("feedly#vieux" to "feedly#nouveau")
        )
        assertEquals("feedly#nouveau\ninoreader#b", kept.single().followers)
        assertEquals("feedly#nouveau", kept.single().provider)
    }
}
