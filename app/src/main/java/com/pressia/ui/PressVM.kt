// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pressia.data.PressRepository
import com.pressia.R
import com.pressia.appString
import com.pressia.data.BulkProgress
import com.pressia.data.FeedAdd
import com.pressia.data.FailedImage
import com.pressia.data.SEARCH_PAGE
import com.pressia.data.STREAM_PAGE
import com.pressia.data.imageFailureNote
import com.pressia.data.providerBase
import com.pressia.data.remote.savedByAccount
import com.pressia.data.remote.DiscoveredFeed
import com.pressia.data.remote.LocalRssFetcher
import com.pressia.data.isSyncFresh
import com.pressia.data.movedFolderOrder
import com.pressia.data.rateLimitMessage
import com.pressia.data.ReadingStats
import com.pressia.data.Rule
import com.pressia.data.StatsPeriod
import com.pressia.data.isLocalProvider
import com.pressia.data.backupReminderDue
import com.pressia.data.prefsFingerprint
import com.pressia.data.restoreAutoBackupIfEmpty
import com.pressia.data.writeAutoBackup
import com.pressia.data.local.*
import com.pressia.data.statsRange
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Périmètre d'une liste ou d'une recherche. [label] est fourni par l'appelant (nom du dossier ou
 * du flux, ou « tous les articles » déjà localisé) : pas de valeur par défaut, un littéral français
 * oublié ici s'afficherait dans toutes les langues.
 */
data class Scope(val feedId: String? = null, val categoryId: String? = null, val label: String)

/**
 * Résultat de l'ajout d'un flux, local ou chez un compte : ce qui a pu être fait, et le message
 * à afficher.
 *
 * Le message distingue les issues — URL refusée, flux refusé par le compte, déjà abonné, flux
 * synchronisé, flux ajouté mais vide — là où l'application annonçait toujours « flux ajouté et
 * synchronisé », y compris quand aucun article n'avait été reçu.
 */
data class FeedResult(val added: Boolean, val message: String)

/**
 * Périmètre affiché par l'écran Favoris : le jeu de favoris d'un côté (« mes étoiles », le tableau
 * « Read later » du compte, ou les deux réunis), le flux ou le dossier de l'autre. Les deux sont
 * affichés en permanence et modifiables sur place.
 *
 * Les deux jeux sont disjoints par construction : l'étoile est un état local de PressIA, le
 * tableau « Read later » appartient au compte.
 */
data class FavScope(
    val set: String,
    val scope: Scope
)

/** Libellé court du jeu de favoris, pour les sélecteurs. */
fun favSetRes(set: String): Int = when (set) {
    "later" -> R.string.fav_set_later
    "later_ino" -> R.string.fav_set_later_ino
    // FreshRSS nomme « favoris » son étiquette `starred` : la ligne porte son vocabulaire.
    "later_fr" -> R.string.fav_set_freshrss
    "later_mf" -> R.string.fav_set_miniflux
    "later_nb" -> R.string.fav_set_newsblur
    "all" -> R.string.fav_set_all
    else -> R.string.fav_set_app
}

/**
 * Valeur sûre d'un réglage de geste d'article : l'inconnu (vieille sauvegarde, saisie
 * extérieure) retombe sur le défaut au lieu de désactiver le geste en silence.
 */
fun articleGestureAction(raw: String, default: String, valid: List<String>): String =
    raw.takeIf { it in valid } ?: default

/** Actions du double-tap sur un article ouvert (voir `DOUBLE_TAP_ACTION`). */
val DOUBLE_TAP_IDS = listOf("readability", "star", "read", "share", "instapaper", "search", "none")

/** Actions des balayages dans un article ouvert (« older »/« newer » = navigation). */
val ARTICLE_SWIPE_IDS = listOf("older", "newer", "star", "read", "share", "instapaper", "search", "none")

/**
 * Nombre de non-lus d'un périmètre, pour le compteur affiché entre parenthèses à côté du titre
 * d'une liste : le flux lui-même, la somme de ses flux pour un dossier — un dossier fusionné
 * compris, `folderUnreads` portant les deux clés (voir `unreadByFolder`) — et tous les flux pour
 * « Tous les articles ». Pur et testé.
 */
fun scopeUnread(s: Scope, unreads: Map<String, Int>, folderUnreads: Map<String, Int>): Int = when {
    s.feedId != null -> unreads[s.feedId] ?: 0
    s.categoryId != null -> folderUnreads[s.categoryId] ?: 0
    else -> unreads.values.sum()
}

/** Icônes d'action proposées pour la barre d'un article ouvert, dans l'ordre canonique. */
val ARTICLE_ACTION_IDS = listOf("search", "star", "read", "share", "readability", "instapaper")

/** Icônes affichées par défaut : recherche, favoris, lu/non-lu, partage. */
const val ARTICLE_ACTIONS_DEFAULT = "search,star,read,share"

/** Libellé d'une action de geste d'article (double-tap, balayages), pour les réglages. */
fun articleNavRes(id: String): Int = when (id) {
    "older" -> R.string.opt_older
    "newer" -> R.string.opt_newer
    "readability" -> R.string.opt_readability
    "star" -> R.string.ui_favoris
    "read" -> R.string.opt_action_read
    "share" -> R.string.ui_partager
    "instapaper" -> R.string.ui_instapaper
    "search" -> R.string.ui_recherche
    else -> R.string.opt_action_none
}

/** Libellé d'une icône d'action d'article, pour les réglages. */
fun articleActionRes(id: String): Int = when (id) {
    "star" -> R.string.ui_favoris
    "read" -> R.string.opt_action_read
    "share" -> R.string.ui_partager
    "readability" -> R.string.opt_readability
    "instapaper" -> R.string.ui_instapaper
    "search" -> R.string.ui_recherche
    else -> R.string.opt_action_none
}

/**
 * Icônes activées, dans l'ordre d'affichage : inconnus et doublons ignorés (une sauvegarde
 * extérieure ne doit jamais faire tomber la barre d'actions).
 */
fun parseArticleActions(raw: String): List<String> =
    raw.split(",").map { it.trim() }.filter { it in ARTICLE_ACTION_IDS }.distinct()

/**
 * Articles « collants » gardés au plus : la requête du flux les lie un par un
 * (`id IN (:keepIds)`), et une longue session en accumulerait des milliers.
 */
const val KEEP_MAX = 400

/**
 * Plafond des identifiants chargés pour le balayage d'articles : au-delà, le geste s'arrête
 * (« pas d'article plus ancien ») au lieu de garder en mémoire le flux entier. La liste
 * affichée, elle, n'est pas plafonnée (elle pagine par [STREAM_PAGE]).
 */
const val SCAN_MAX = 4_000

/**
 * Taille maximale de l'annulation proposée. Au-delà, `undoOffer` garderait des dizaines de
 * milliers d'identifiants en mémoire (ViewModel) pour toute la page ; le marquage, lui, est
 * complet — seule l'annulation est omise (voir `offerUndo`).
 */
const val UNDO_MAX = 5_000

/** [current] plus [ids], borné à [max] : les derniers ajoutés restent (voir [KEEP_MAX]). */
fun keptIds(current: Set<String>, ids: Collection<String>, max: Int = KEEP_MAX): Set<String> =
    (current + ids).toList().takeLast(max).toSet()

class PressVM(val repo: PressRepository) : ViewModel() {
    val prefs = repo.prefs
    var scope by mutableStateOf(Scope(label = repo.appCtx.appString(R.string.nav_all_articles)))

    /**
     * Session de lecture vocale, portée par le ViewModel : elle survit au retour à la liste des
     * flux (le son continue) et reprend sur l'article qu'on ouvre ensuite. Libérée avec le
     * ViewModel.
     */
    val speech = ArticleSpeech(repo.appCtx)

    override fun onCleared() {
        speech.shutdown()
        super.onCleared()
    }
    /**
     * État de l'écran Recherche. Il vit ici (et non dans le composable) pour survivre à la
     * navigation : ouvrir un article ou passer par une autre page puis revenir doit retrouver la
     * requête et ses résultats, et ils ne disparaissent qu'à la fermeture de l'application (le
     * ViewModel meurt avec le processus).
     */
    var searchQuery by mutableStateOf("")
    /** Portée de la recherche (Tous les articles / un dossier / un flux). */
    var searchScope by mutableStateOf(Scope(label = repo.appCtx.appString(R.string.nav_all_articles)))
    /** Vrai une fois la portée initialisée sur celle du flux affiché (premier passage seulement). */
    private var searchScopeInit = false
    /** Faux par défaut : la recherche porte sur le titre, l'option ajoute le texte des articles. */
    var searchWithBody by mutableStateOf(false)
    var searchResults by mutableStateOf<List<ArticleEntity>>(emptyList())
    /** Nombre total de résultats de la recherche en cours (les pages, elles, arrivent par 200). */
    var searchTotal by mutableStateOf(0)
        private set
    /**
     * Filtre d'affichage des résultats : « seulement les non-lus » (œil de l'écran Recherche).
     * Mémorisé dans [Prefs.SEARCH_UNREAD_ONLY] comme l'œil des listes, et suivi en direct.
     */
    var searchUnreadOnly by mutableStateOf(false)
        private set
    /** Vrai dès qu'une recherche a été lancée : distingue « 0 résultat » de « pas encore cherché ». */
    var searchRan by mutableStateOf(false)
        private set
    var searchLoading by mutableStateOf(false)
        private set
    /**
     * Numéro de la recherche en cours : chaque `launchSearch` en prend un nouveau.
     *
     * L'annulation d'une coroutine est **coopérative** : le `finally` de la recherche annulée
     * peut s'exécuter après que la nouvelle a posé son drapeau — le spinner s'éteignait alors
     * pendant la recherche, et la garde de `loadMoreSearch` (qui s'appuie sur ce drapeau)
     * cessait de protéger, faisant perdre une page de résultats. Le numéro départage les deux.
     */
    private var searchGeneration = 0
    /** Dernière page atteinte (une page incomplète veut dire « fin des résultats »). */
    var searchDone by mutableStateOf(false)
        private set
    /**
     * Incrémenté à chaque nouvelle recherche : la liste des résultats est reconstruite (clé de
     * composition) et repart donc **en haut**, au lieu de garder le défilement de la précédente.
     */
    var searchEpoch by mutableStateOf(0)
        private set
    /** Recherche en cours : une nouvelle saisie annule la précédente (pas de résultat périmé). */
    private var searchJob: Job? = null
    /** Règles enregistrées (voir `data/Rules.kt`), suivies depuis DataStore. */
    var rules by mutableStateOf<List<Rule>>(emptyList())
    /** Identifiants Inoreader saisis pour le flux OAuth : en mémoire jusqu'à l'échange réussi. */
    var pendingInoreaderAppId: String? = null
    var pendingInoreaderAppKey: String? = null
    /** Règle en cours de modification : la page Recherche paramétrée la reprend à l'enregistrement. */
    var editingRule by mutableStateOf<Rule?>(null)
    /**
     * Identifiants du périmètre, dans l'ordre d'affichage : voisins du balayage de l'écran
     * article. Des identifiants, pas des articles — `SELECT *` chargeait 2000 articles complets,
     * HTML compris, à chaque rafraîchissement. Les listes, elles, sont réactives.
     */
    var scanIds by mutableStateOf<List<String>>(emptyList())
    /**
     * Voisins du balayage pour l'écran article qui va s'ouvrir : la liste réellement affichée
     * par l'écran appelant (Favoris), consommée une fois par [ArticleScreen]. Sans elle, le
     * balayage suit le périmètre du flux principal : un favori absent de ce périmètre n'a
     * aucun voisin, et le geste revenait en arrière au lieu de passer au favori suivant.
     */
    private var articleNeighbours: List<String>? = null
    fun openArticleWith(neighbours: List<String>) { articleNeighbours = neighbours }
    fun takeArticleNeighbours(): List<String>? = articleNeighbours
    /** Oublie les voisins préparés (consommés par une entrée de pile, voir `MainActivity`). */
    fun clearArticleNeighbours() { articleNeighbours = null }
    var categories by mutableStateOf<List<CategoryEntity>>(emptyList())
    /** Dossiers affichés (un par dossier, ou fusionnés entre comptes selon [mergeFolders]). */
    var folders by mutableStateOf<List<PressRepository.Folder>>(emptyList())
    var subs by mutableStateOf<List<SubscriptionEntity>>(emptyList())    /**
     * Synchronisations de premier plan en cours (manuelle, démarrage, favicons…).
     * Un compteur plutôt qu'un booléen : deux opérations parties ensemble ne doivent
     * pas éteindre l'indicateur à la première finie.
     */
    private var syncJobs by mutableStateOf(0)
    /** Une synchronisation est en cours (l'app ne synchronise que lorsqu'elle est ouverte). */
    val syncing: Boolean get() = syncJobs > 0
    /**
     * Un désabonnement est en cours : ses étapes gardent le bandeau, sinon les compteurs d'une
     * synchro voisine les effacent à chaque image téléchargée et l'on ne voit plus où en est
     * l'opération.
     */
    private var feedOp by mutableStateOf(false)
    var stats by mutableStateOf<ReadingStats?>(null)
    /** Années avec des données de lecture (sélecteur « par année »). */
    var statsYears by mutableStateOf<List<Int>>(emptyList())
    var dups by mutableStateOf<List<List<ArticleEntity>>>(emptyList())
    /** Cache feedId → provider des abonnements, pour `isSavedInAccount` (voir `providersFor`). */
    private var feedProviders: Map<String, String> = emptyMap()
    private var providersFor: List<SubscriptionEntity>? = null
    /** Services des comptes connectés, pour les articles d'un flux non suivi (voir `savedByAccount`). */
    private var services: Set<String> = emptySet()
    private var servicesFor: List<com.pressia.data.CloudAccount>? = null
    /** Dernier résultat de synchronisation (affiché en snackbar, puis effacé). */
    var syncMsg by mutableStateOf<String?>(null)
    /**
     * Rappel de sauvegarde à afficher (modale de `MainActivity`), null sinon. Posé au plus une
     * fois par mois par [maybeRemindBackup].
     */
    var backupReminder by mutableStateOf<String?>(null)
        private set
    /**
     * Avancement d'un marquage groupé poussé article par article (annulation d'un « tout marquer
     * lu », repli sans marquage de masse, menu « plus récents/anciens ») : la barre du bas le
     * montre. Voir `PressRepository.bulkProgress`.
     */
    val bulkProgress: StateFlow<BulkProgress?> = repo.bulkProgress
    /**
     * Images que la dernière synchro n'a pas récupérées, telles qu'affichées par la modale
     * « Voir le détail » du bandeau (copie : la passe suivante remet la liste du dépôt à zéro).
     */
    var imageFailures by mutableStateOf<List<FailedImage>>(emptyList())
        private set
    /**
     * Comptes dont la synchronisation a échoué (quota 429…) : couple libellé du compte → motif.
     * Le bandeau en donne un résumé, « Voir le détail » les nomme un par un — un échec ne doit pas
     * en cacher un autre quand plusieurs comptes tournent en parallèle.
     */
    var syncFailures by mutableStateOf<List<Pair<String, String>>>(emptyList())
        private set
    /**
     * Message final qui porte le détail (images manquantes ou comptes en échec) : seul cas où le
     * bandeau propose « Voir le détail ». Une seule modale porte les deux sections.
     */
    var detailMsg by mutableStateOf<String?>(null)
        private set
    /** Dernier résultat d'authentification OAuth (affiché sur l'écran Comptes). */
    var authMsg by mutableStateOf<String?>(null)
    /**
     * Mode « article complet » (Readability) épinglé pour la session : quand l'icône
     * Readability l'active, tous les articles ouverts passent en complet. Sauf réglage
     * « Readability persistant », la sortie de l'écran article le désépingle (voir
     * [onLeftArticle]) ; le désactiver manuellement le coupe aussitôt.
     */
    var readabilityOn by mutableStateOf(false)

    /**
     * Sortie de la vue article : sauf « Readability persistant », le mode complet épinglé
     * retombe — les articles suivants s'ouvrent en extrait RSS jusqu'à réactivation.
     *
     * Le balayage d'un article à l'autre ne quitte pas l'écran (même destination) : le mode y
     * survit, comme demandé. Sont donc concernés aussi bien le retour à la liste, l'accueil ou
     * un dossier que le passage par un écran utilitaire (Favoris, Réglages…).
     */
    suspend fun onLeftArticle() {
        if (prefs.data.first()[Prefs.READABILITY_STICKY] != true) readabilityOn = false
    }
    /** Compteurs de non-lus par flux (feedId → count), pour l'écran Accueil et le drawer. */
    var unreads by mutableStateOf<Map<String, Int>>(emptyMap())
    /** Non-lus agrégés par dossier affiché (drawer). */
    var folderUnreads by mutableStateOf<Map<String, Int>>(emptyMap())
    /** Comptes externes connectés (plusieurs comptes par service possibles). */
    var accounts by mutableStateOf<List<com.pressia.data.CloudAccount>>(emptyList())

    /** Journal de synchronisation des 48 dernières heures, relu à l'ouverture de l'écran Journal. */
    var syncLog by mutableStateOf<List<com.pressia.data.SyncLogEvent>>(emptyList())
        private set

    suspend fun loadSyncLog() {
        syncLog = repo.syncLog()
    }

    /**
     * État de synchronisation d'un flux pour son menu : dernière passe réussie (globale) et
     * dernière erreur qui le vise, tirées du journal — par son identifiant, ou par le libellé de
     * son compte quand l'échec porte sur la passe entière.
     */
    suspend fun feedSyncState(feedId: String): com.pressia.data.FeedSyncState {
        val label = subs.firstOrNull { it.id == feedId }
            ?.let { com.pressia.data.feedAccountLabel(it.provider, accounts) }
        return com.pressia.data.feedSyncState(repo.syncLog(), feedId, label)
    }
    /** Dossiers repliés : la flèche et son état survivent à l'application. */
    var collapsedFolders by mutableStateOf<Set<String>>(emptySet())
    /** Flux RSS saisis à la main, pour l'écran Comptes. */
    var localFeeds by mutableStateOf<List<SubscriptionEntity>>(emptyList())
    /**
     * Ajout d'un flux RSS local en cours (téléchargement de la première page + première
     * synchronisation) : l'écran Comptes désactive son bouton pendant ce temps, sinon un second
     * appui relançait tout l'enregistrement pour rien.
     */
    var localFeedAdding by mutableStateOf(false)
        private set

    /** Apparence choisie dans le drawer : auto / jour / nuit. */
    val appearance: StateFlow<String> = prefs.flow(Prefs.APPEARANCE, "auto").stateIn(viewModelScope, SharingStarted.Eagerly, "auto")
    /** Thème retenu en mode nuit : sombre ou AMOLED (choisi dans les Réglages). */
    val nightTheme: StateFlow<String> = prefs.flow(Prefs.NIGHT_THEME, "dark").stateIn(viewModelScope, SharingStarted.Eagerly, "dark")
    /** Seuil de luminosité du mode automatique, en lux : sombre à cette valeur ou moins. */
    val lightThreshold: StateFlow<Int> = prefs.flow(Prefs.LIGHT_THRESHOLD, 1)
        .stateIn(viewModelScope, SharingStarted.Eagerly, 1)
    /** Délai de bascule du mode automatique, en secondes (voir [Prefs.LIGHT_DELAY_DEFAULT]). */
    val lightDelay: StateFlow<Int> = prefs.flow(Prefs.LIGHT_DELAY, Prefs.LIGHT_DELAY_DEFAULT)
        .stateIn(viewModelScope, SharingStarted.Eagerly, Prefs.LIGHT_DELAY_DEFAULT)
    /** Barre d'état noire ou couleur du fond : "auto" | "black" | "app" (voir [Prefs.STATUS_BAR]). */
    val statusBar: StateFlow<String> = prefs.flow(Prefs.STATUS_BAR, Prefs.STATUS_BAR_AUTO)
        .stateIn(viewModelScope, SharingStarted.Eagerly, Prefs.STATUS_BAR_AUTO)
    /**
     * Thème effectif. Le drawer ne choisit plus qu'entre trois apparences ; « nuit » applique le
     * thème nocturne défini dans les Réglages (AMOLED par défaut = Sombre).
     */
    val theme: StateFlow<String> = combine(appearance, nightTheme) { app, night ->
        when (app) {
            "light" -> "light"
            "night" -> if (night == "amoled") "amoled" else "dark"
            else -> "system"
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, "system")
    /**
     * Service du premier compte du registre, « local » quand il n'y en a aucun : c'est le miroir
     * historique tenu par `PressRepository.mirrorLegacyAccount`. Sert à vider la file montante
     * quand le dernier compte disparaît (plus personne à qui pousser ses actions).
     */
    val provider: StateFlow<String> = prefs.flow(Prefs.PROVIDER, "local").stateIn(viewModelScope, SharingStarted.Eagerly, "local")
    val accent: StateFlow<String> = prefs.flow(Prefs.ACCENT, "red").stateIn(viewModelScope, SharingStarted.Eagerly, "red")
    val bg: StateFlow<String> = prefs.flow(Prefs.BG, "default").stateIn(viewModelScope, SharingStarted.Eagerly, "default")
    val viewMode: StateFlow<String> = prefs.flow(Prefs.VIEW_MODE, "list").stateIn(viewModelScope, SharingStarted.Eagerly, "list")
    val compactThreeLines: StateFlow<Boolean> = prefs.flow(Prefs.COMPACT_THREE_LINES, false).stateIn(viewModelScope, SharingStarted.Eagerly, false)
    /** Bouton « écouter l'article » (TTS système) sur l'écran article, coupé par défaut. */
    val articleSpeech: StateFlow<Boolean> = prefs.flow(Prefs.ARTICLE_SPEECH, false).stateIn(viewModelScope, SharingStarted.Eagerly, false)
    /** Vitesse de la lecture vocale en pourcentage (100 = 1×), mémorisée. */
    val speechSpeed: StateFlow<Int> = prefs.flow(Prefs.SPEECH_SPEED, 100).stateIn(viewModelScope, SharingStarted.Eagerly, 100)

    fun setSpeechSpeed(percent: Int) = viewModelScope.launch { prefs.set(Prefs.SPEECH_SPEED, percent) }
    /** Voix de la lecture vocale (nom du moteur ; vide = voix automatique). */
    val speechVoice: StateFlow<String> = prefs.flow(Prefs.SPEECH_VOICE, "").stateIn(viewModelScope, SharingStarted.Eagerly, "")
    /** Hauteur de la voix en pourcentage (100 = normale), mémorisée. */
    val speechPitch: StateFlow<Int> = prefs.flow(Prefs.SPEECH_PITCH, 100).stateIn(viewModelScope, SharingStarted.Eagerly, 100)

    /** Enchaînement automatique sur l'article suivant (plus ancien), décoché par défaut. */
    val speechAutoNext: StateFlow<Boolean> = prefs.flow(Prefs.SPEECH_AUTO_NEXT, false).stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val fontSize: StateFlow<Int> = prefs.flow(Prefs.FONT_SIZE, 16).stateIn(viewModelScope, SharingStarted.Eagerly, 16)
    val titleFont: StateFlow<Int> = prefs.flow(Prefs.TITLE_FONT_SIZE, 16).stateIn(viewModelScope, SharingStarted.Eagerly, 16)
    val articleTitle: StateFlow<Int> = prefs.flow(Prefs.ARTICLE_TITLE_SIZE, 19).stateIn(viewModelScope, SharingStarted.Eagerly, 19)
    val dateFont: StateFlow<Int> = prefs.flow(Prefs.DATE_FONT_SIZE, 12).stateIn(viewModelScope, SharingStarted.Eagerly, 12)
    val trailingAction: StateFlow<String> = prefs.flow(Prefs.TRAILING_ACTION, "read").stateIn(viewModelScope, SharingStarted.Eagerly, "read")
    /** Icônes d'action mises en avant dans la barre de l'écran article, dans l'ordre choisi. */
    val articleActions: StateFlow<List<String>> = prefs.flow(Prefs.ARTICLE_ACTIONS, ARTICLE_ACTIONS_DEFAULT)
        .map { parseArticleActions(it) }.stateIn(viewModelScope, SharingStarted.Eagerly, parseArticleActions(ARTICLE_ACTIONS_DEFAULT))
    /** Double-tap sur un article ouvert : readability (défaut) | star | read | share | instapaper | none. */
    val doubleTapAction: StateFlow<String> = prefs.flow(Prefs.DOUBLE_TAP_ACTION, Prefs.DOUBLE_TAP_DEFAULT)
        .map { articleGestureAction(it, Prefs.DOUBLE_TAP_DEFAULT, DOUBLE_TAP_IDS) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Prefs.DOUBLE_TAP_DEFAULT)
    /** Balayage gauche dans un article : older (défaut, article plus ancien) | action | none. */
    val articleSwipeLeft: StateFlow<String> = prefs.flow(Prefs.ARTICLE_SWIPE_LEFT, Prefs.ARTICLE_SWIPE_LEFT_DEFAULT)
        .map { articleGestureAction(it, Prefs.ARTICLE_SWIPE_LEFT_DEFAULT, ARTICLE_SWIPE_IDS - "newer") }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Prefs.ARTICLE_SWIPE_LEFT_DEFAULT)
    /** Balayage droit dans un article : newer (défaut, article plus récent) | action | none. */
    val articleSwipeRight: StateFlow<String> = prefs.flow(Prefs.ARTICLE_SWIPE_RIGHT, Prefs.ARTICLE_SWIPE_RIGHT_DEFAULT)
        .map { articleGestureAction(it, Prefs.ARTICLE_SWIPE_RIGHT_DEFAULT, ARTICLE_SWIPE_IDS - "older") }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Prefs.ARTICLE_SWIPE_RIGHT_DEFAULT)
    /** Balayage vers le haut dans un article (bas atteint) : older (défaut) | action | none. */
    val articleSwipeUp: StateFlow<String> = prefs.flow(Prefs.ARTICLE_SWIPE_UP, Prefs.ARTICLE_SWIPE_UP_DEFAULT)
        .map { articleGestureAction(it, Prefs.ARTICLE_SWIPE_UP_DEFAULT, ARTICLE_SWIPE_IDS - "newer") }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Prefs.ARTICLE_SWIPE_UP_DEFAULT)
    /** Balayage vers le bas dans un article (haut atteint) : newer (défaut) | action | none. */
    val articleSwipeDown: StateFlow<String> = prefs.flow(Prefs.ARTICLE_SWIPE_DOWN, Prefs.ARTICLE_SWIPE_DOWN_DEFAULT)
        .map { articleGestureAction(it, Prefs.ARTICLE_SWIPE_DOWN_DEFAULT, ARTICLE_SWIPE_IDS - "older") }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Prefs.ARTICLE_SWIPE_DOWN_DEFAULT)
    /** Glissement d'un article vers la gauche : "star" (défaut) | "read" | "share" | "instapaper" | "none". */
    val swipeAction: StateFlow<String> = prefs.flow(Prefs.SWIPE_ACTION, "star").stateIn(viewModelScope, SharingStarted.Eagerly, "star")
    /** Glissement d'un article vers la droite : mêmes options, "read" par défaut. */
    val swipeRightAction: StateFlow<String> = prefs.flow(Prefs.SWIPE_RIGHT_ACTION, "read").stateIn(viewModelScope, SharingStarted.Eagerly, "read")
    /** Identifiant Instapaper connecté, vide si aucun (le mot de passe reste dans les prefs). */
    val instapaperUser: StateFlow<String> = prefs.flow(Prefs.INSTAPAPER_USER, "").stateIn(viewModelScope, SharingStarted.Eagerly, "")
    /** Envoi Instapaper : "direct" (API simple) ou "choose" (dossier + tags via API v2). */
    val instapaperMode: StateFlow<String> = prefs.flow(Prefs.INSTAPAPER_MODE, "direct").stateIn(viewModelScope, SharingStarted.Eagerly, "direct")
    /**
     * Comptes à la session expirée (voir `EXPIRED_ACCOUNTS`) : l'écran Comptes les signale avec
     * une réinvite à reconnecter, et la synchro l'annonce au lieu d'un vague échec réseau.
     */
    val expiredAccounts: StateFlow<Set<String>> = prefs.flow(Prefs.EXPIRED_ACCOUNTS, "")
        .map { com.pressia.data.parseExpired(it) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())
    /**
     * Article en attente de sa destination Instapaper (mode « choose ») : tant qu'il est non nul,
     * le dialogue dossier + tags est affiché. Positionné par [askInstapaperTarget], effacé à
     * l'envoi ou à l'annulation.
     */
    var instapaperPickerFor by mutableStateOf<ArticleEntity?>(null)
    /**
     * Page d'accueil de démarrage (« subs » = Accueil, « stream » = Tous les articles).
     * Initialement **null** : DataStore répond de façon asynchrone, et l'ancien défaut « subs »
     * exposé dès la première composition faisait démarrer sur « Accueil » même quand le réglage
     * disait « Tous les articles » (valeur par défaut figée par `remember`, bug signalé).
     */
    val homeScreen: StateFlow<String?> = prefs.flow(Prefs.HOME_SCREEN, "subs").stateIn(viewModelScope, SharingStarted.Eagerly, null)
    /** Ouverture d'un article : « internal » (lecture dans PressIA) ou « external » (navigateur). */
    val openMode: StateFlow<String> = prefs.flow(Prefs.OPEN_MODE, "internal").stateIn(viewModelScope, SharingStarted.Eagerly, "internal")
    /** Un compte de ce service (« feedly », « inoreader ») est-il connecté ? */
    fun hasAccount(service: String): Boolean = accounts.any { providerBase(it.id) == service }
    /** Le jeu de favoris choisi a-t-il encore un compte pour l'alimenter ? */
    fun favSetAvailable(set: String): Boolean = when (set) {
        "later" -> hasAccount("feedly")
        "later_ino" -> hasAccount("inoreader")
        "later_fr" -> hasAccount("freshrss")
        "later_mf" -> hasAccount("miniflux")
        "later_nb" -> hasAccount("newsblur")
        else -> true
    }
    /** Faux = un dossier par compte même si les noms se ressemblent. */
    val mergeFolders: StateFlow<Boolean> = prefs.flow(Prefs.MERGE_FOLDERS, true).stateIn(viewModelScope, SharingStarted.Eagerly, true)
    /** Jeu de favoris retenu par l'écran Favoris : « app » (étoiles) | « later » (Read later) | « all ». */
    val favSet: StateFlow<String> = prefs.flow(Prefs.STARRED_SCOPE, "all").stateIn(viewModelScope, SharingStarted.Eagerly, "all")
    /** Masquage des flux sans article non lu, pour l'écran Accueil (indépendant du drawer). */
    val hideEmptySubs: StateFlow<Boolean> = prefs.flow(Prefs.HIDE_EMPTY_SUBS, false).stateIn(viewModelScope, SharingStarted.Eagerly, false)
    /** Échelle des libellés du drawer, en pourcentage. */
    val tapFaviconRead: StateFlow<Boolean> = prefs.flow(Prefs.TAP_FAVICON_READ, true).stateIn(viewModelScope, SharingStarted.Eagerly, true)
    /** Marquer lu au défilement des listes (coupé par défaut). */
    val readOnScroll: StateFlow<Boolean> = prefs.flow(Prefs.READ_ON_SCROLL, false).stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val drawerScale: StateFlow<Int> = prefs.flow(Prefs.DRAWER_TEXT_SCALE, 100).stateIn(viewModelScope, SharingStarted.Eagerly, 100)
    /** Échelle des libellés dossier / flux de l'écran Accueil, en pourcentage. */
    val homeScale: StateFlow<Int> = prefs.flow(Prefs.HOME_TEXT_SCALE, 100).stateIn(viewModelScope, SharingStarted.Eagerly, 100)
    /** Synchronisation automatique au lancement de l'application. */
    val syncOnLaunch: StateFlow<Boolean> = prefs.flow(Prefs.SYNC_ON_LAUNCH, true).stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /**
     * Filtre « non-lus seuls » du périmètre courant : chaque flux rouvre avec son dernier
     * choix d'œil ([Prefs.UNREAD_ONLY_BY_FEED]) ; un périmètre jamais réglé repart sur
     * « non-lus seuls ». L'écran Favoris garde son propre filtre local, hors persistance.
     *
     * **Déclaré avant `init`** : `refreshUnreadOnly()` y est appelé, et un `launch` sur
     * `Dispatchers.Main.immediate` peut s'exécuter *pendant* la construction (DataStore répond
     * sans suspendre quand ses préférences sont déjà lues dans ce processus). Déclaré plus bas,
     * son délégué `mutableStateOf` était encore nul et l'application plantait au démarrage
     * (NullPointerException dans `setUnreadOnly`).
     */
    var unreadOnly by mutableStateOf(true)

    /**
     * Relecture du filtre « non-lus seuls » en cours (`refreshUnreadOnly`).
     *
     * Elle part en arrière-plan et peut revenir **après** que l'utilisateur a changé le
     * filtre lui-même (l'œil) : elle annulait alors son choix, et l'œil rebasculait sans
     * qu'aucun geste de sa parte. `setUnreadOnly` l'annule avant d'écrire.
     */
    private var unreadOnlyJob: Job? = null

    /** Vrai une fois le premier remplissage terminé : avant, vide = « pas encore chargé ». */
    var loaded by mutableStateOf(false)
        private set

    init {
        // Tout ce qui est appelé ici s'exécute pendant la construction : `viewModelScope` est
        // `Dispatchers.Main.immediate`, donc un `launch` dont le corps ne suspend pas (DataStore
        // déjà chargé, `MutableStateFlow` avec valeur) tourne dans la foulée. Les propriétés
        // qu'il assigne doivent donc être déclarées **plus haut** que ce bloc.
        viewModelScope.launch { migrateAppearance() }
        viewModelScope.launch { migrateArticleActions() }
        // Règles de recherche : la page Règles et l'écran Recherche suivent DataStore.
        viewModelScope.launch { repo.rulesFlow.collect { rules = it } }
        // Œil de l'écran Recherche, mémorisé comme celui des listes.
        viewModelScope.launch { prefs.flow(Prefs.SEARCH_UNREAD_ONLY, false).collect { searchUnreadOnly = it } }
        // Identifiants d'application Inoreader (`AppId` / `AppKey`) : l'API les exige sur
        // chaque appel, en plus de l'authentification utilisateur. Ils sont publiés au
        // démarrage (l'utilisateur peut les redéfinir dans les Réglages) — sans eux,
        // toute lecture de compte Inoreader se heurte à un 403.
        viewModelScope.launch { repo.refreshInoreaderAppAuth() }
        // Étapes publiées par le pipeline partagé (manuel, lancement) : le bandeau
        // les suit quel que soit le déclencheur. Les nulls (fin de passe, voir les
        // `finally` du dépôt) sont ignorés : sans cela l'écran rouvert plus tard dans le
        // même processus rejouait la dernière étape en bandeau.
        viewModelScope.launch {
            repo.syncStep.collect { step ->
                if (step == null || feedOp) return@collect
                // Compte unique à la session expirée : l'étape en cours ne doit pas masquer le
                // message (ni le raccourci « Reconnecter »), qui vaut pour toute la passe.
                // `cloudExpired` : une session Instapaper refusée n'est pas une panne de la
                // synchronisation des comptes — elle ne doit pas prendre le bandeau.
                syncMsg = if (accounts.size == 1 && cloudExpired(expiredAccounts.value).isNotEmpty()) {
                    EXPIRED_SESSION_MSG
                } else step
            }
        }
        // Session expirée : avec un seul compte, le bandeau le dit **dès** que la passe commence
        // (ou dès le 401 reçu), sans attendre le message final ; il reste ensuite affiché tant
        // que la reconnexion n'a pas eu lieu. Avec plusieurs comptes, les autres continuent de
        // défiler dans le même bandeau : on garde l'annonce pour la fin de leur synchro.
        viewModelScope.launch {
            expiredAccounts.collect { expired ->
                if (cloudExpired(expired).isEmpty()) {
                    // Session rétablie (ou compte retiré) : le message persistant s'efface.
                    if (!syncing && syncMsg == EXPIRED_SESSION_MSG) syncMsg = null
                } else if (syncing && accounts.size == 1) {
                    syncMsg = EXPIRED_SESSION_MSG
                }
            }
        }
        // Contenu stocké modifié en cours de route (abonnements approvisionnés, fin de passe
        // articles ou « Read later ») : l'accueil et les compteurs suivent sans attendre la
        // fin de la synchronisation. Les listes d'articles, elles, sont déjà réactives.
        viewModelScope.launch { repo.listsChanged.collect { refreshNow() } }
        // Les dossiers suivent le réglage fusion / séparation : la liste est reconstruite à chaque changement.
        viewModelScope.launch { mergeFolders.collect { folders = repo.folders(it) } }
        // Dossiers repliés : conservés d'une session à l'autre.
        viewModelScope.launch {
            collapsedFolders = prefs.flow(Prefs.COLLAPSED_FOLDERS, "").first()
                .split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()
        }
        // Dernier compte retiré : plus rien à pousser, on vide la file.
        // `drop(1)` : l'état initial de `provider` est « local » tant que la préférence n'est
        // pas lue. Sans ce filtre, la file était vidée à *chaque* création du ViewModel — donc
        // à chaque démarrage : les actions en attente (marquage groupé, lecture hors-ligne)
        // ne partaient jamais, et la synchronisation suivante rouvrait les articles.
        viewModelScope.launch {
            // Le miroir peut valoir « local » après une restauration alors que des comptes sont
            // connectés : c'est le registre qui décide, pas ce miroir dérivé. Sans ce garde, un
            // fichier venu d'un appareil sans compte vidait la file montante (lectures hors-ligne
            // jamais poussées, articles rouverts par la réconciliation).
            provider.drop(1).collect { p ->
                if (isLocalProvider(p) && repo.accountService.all().isEmpty()) repo.purgeQueue()
            }
        }
        // Filtre du périmètre de démarrage : sans cela l'œil partirait du défaut global.
        //
        // `Dispatchers.Main` **sans** `.immediate` : la tâche est planifiée pour la boucle
        // suivante, donc après la fin du constructeur. `viewModelScope` étant en
        // `Main.immediate`, un corps qui ne suspend pas (DataStore répond sans suspendre
        // quand ses préférences sont déjà lues dans ce processus) s'exécutait *pendant* la
        // construction et affectait `unreadOnly` avant que son délégué `mutableStateOf` ne
        // soit créé : plantage au démarrage (NullPointerException dans `setUnreadOnly`),
        // constaté sur téléphone. L'ordre des déclarations est désormais correct ; ce
        // décalage garantit en plus qu'aucun autre réglage lu ici ne puisse être pris en
        // défaut de la même façon.
        viewModelScope.launch(Dispatchers.Main) { refreshUnreadOnly() }
    }

    /** Apparence choisie dans le drawer : auto / jour / nuit. */
    fun setAppearance(value: String) = viewModelScope.launch { prefs.set(Prefs.APPEARANCE, value) }

    /** Replie ou déplie un dossier (drawer et écran Accueil partagent le même état). */
    fun toggleFolder(folderId: String) {
        val next = if (folderId in collapsedFolders) collapsedFolders - folderId else collapsedFolders + folderId
        collapsedFolders = next
        viewModelScope.launch { prefs.set(Prefs.COLLAPSED_FOLDERS, next.sorted().joinToString(",")) }
    }

    fun isCollapsed(folderId: String): Boolean = folderId in collapsedFolders

    /**
     * Ancienne version : un seul réglage [Prefs.THEME] valait à la fois apparence et thème nocturne.
     * On le convertit une seule fois en [Prefs.APPEARANCE] + [Prefs.NIGHT_THEME], sans changer
     * d'apparence ni de couleurs pour l'utilisateur.
     */
    private suspend fun migrateAppearance() {
        val d = prefs.data.first()
        if (d.contains(Prefs.APPEARANCE)) return
        when (d[Prefs.THEME] ?: "system") {
            "light" -> prefs.set(Prefs.APPEARANCE, "light")
            "dark" -> prefs.set(Prefs.APPEARANCE, "night")
            "amoled" -> {
                prefs.set(Prefs.APPEARANCE, "night")
                prefs.set(Prefs.NIGHT_THEME, "amoled")
            }
            else -> prefs.set(Prefs.APPEARANCE, "auto")
        }
    }

    /**
     * L'icône « Recherche » est ajoutée en tête des icônes d'action de l'écran article : une
     * configuration restée à l'ancien défaut (favoris, lu/non-lu, partage) reçoit le nouveau.
     * Un choix explicite de l'utilisateur n'est pas touché (et retirer Recherche reste possible).
     */
    private suspend fun migrateArticleActions() {
        val d = prefs.data.first()
        if (d[Prefs.ARTICLE_ACTIONS] == "star,read,share") {
            prefs.set(Prefs.ARTICLE_ACTIONS, ARTICLE_ACTIONS_DEFAULT)
        }
    }

/**
 * Articles à garder visibles dans le flux courant : passés en lus pendant la session, ils ne
 * disparaissent pas de la liste tant qu'on reste dans le même flux (ils sont oubliés au changement de flux).
 */
    private val keepIds = MutableStateFlow<Set<String>>(emptySet())

    /**
     * Articles « collants » après ajout de [ids], bornés à [KEEP_MAX] (les plus récents gardés) :
     * la requête du flux les lie un par un (`id IN (:keepIds)`), une session entière en
     * accumulerait des milliers.
     */
    private fun keep(ids: Collection<String>) {
        keepIds.value = keptIds(keepIds.value, ids)
    }

    /** Change de flux (flux, catégorie ou « Tous les articles ») : la liste « collante » repart à zéro. */
    fun switchScope(s: Scope) {
        if (s.feedId != scope.feedId || s.categoryId != scope.categoryId) {
            keepIds.value = emptySet()
            scanIds = emptyList()  // vide l'écran immédiatement, évite le flash du flux précédent
            resetStreamPages()
        }
        // Changer de périmètre (ou quitter la page), c'est abandonner l'annulation en cours :
        // elle ne porte que sur le marquage qu'on vient de voir.
        dismissUndo()
        scope = s
        refreshUnreadOnly()
    }

    /**
     * Oublie les articles « collants » : passés en lus pendant la session, ils disparaissent
     * de la liste dès que le filtre « non-lus seuls » est réactivé (œil). Sans cela, réactiver
     * le filtre gardait les lus à l'écran via la requête collante et l'œil semblait inopérant.
     */
    fun clearKept() {
        keepIds.value = emptySet()
    }

    private fun unreadScopeKey(s: Scope): String = when {
        s.feedId != null -> "feed:${s.feedId}"
        s.categoryId != null -> "cat:${s.categoryId}"
        else -> "all"
    }

    /**
     * Recharge le filtre du périmètre courant (démarrage, changement de flux, import).
     *
     * La relecture est **annulable** : elle part en arrière-plan et peut revenir après que
     * l'utilisateur a changé le filtre lui-même (l'œil) — elle annulait alors son choix,
     * sans qu'aucun geste de sa parte. `unreadOnlyJob` permet à `setUnreadOnly` de la
     * suspendre.
     */
    fun refreshUnreadOnly() {
        unreadOnlyJob?.cancel()
        val expectedKey = unreadScopeKey(scope)
        val job = viewModelScope.launch {
            val data = prefs.data.first()
            val per: Boolean? = runCatching {
                val o = org.json.JSONObject(data[Prefs.UNREAD_ONLY_BY_FEED].orEmpty())
                if (o.has(expectedKey)) o.optBoolean(expectedKey) else null
            }.getOrNull()
            // Un changement de flux pendant la lecture DataStore ne doit pas appliquer
            // l'ancien réglage au nouveau périmètre.
            if (unreadScopeKey(scope) == expectedKey) unreadOnly = per ?: true
        }
        unreadOnlyJob = job
    }

    /** Pose le filtre du périmètre courant (œil), sans toucher aux autres flux. */
    fun setUnreadOnly(next: Boolean) = viewModelScope.launch {
        // Une relecture en vol (démarrage, changement de flux) écraserait le choix de
        // l'utilisateur : elle est annulée avant l'écriture.
        unreadOnlyJob?.cancel()
        // Même « collant » que le flux principal : réactiver le filtre oublie les lus.
        if (next) clearKept()
        resetStreamPages()
        val key = unreadScopeKey(scope)
        // Une seule mise à jour DataStore : lire puis réécrire la table hors verrou perdait le
        // choix d'un autre périmètre basculé entre-temps (le fichier est lu puis réécrit entier).
        prefs.edit { m ->
            val o = runCatching { org.json.JSONObject(m[Prefs.UNREAD_ONLY_BY_FEED].orEmpty()) }
                .getOrDefault(org.json.JSONObject())
            o.put(key, next)
            m[Prefs.UNREAD_ONLY_BY_FEED] = o.toString()
        }
        unreadOnly = next
        refreshNow()
    }

    /**
     * Flux du flux affiché : la liste se rafraîchit toute seule dès que la synchronisation
     * (bouton ou tâche d'arrière-plan) enregistre de nouveaux articles, sans rechargement manuel.
     * [fav] n'est fourni que par l'écran Favoris, qui a son propre périmètre.
     */
    /**
     * Liste réactive du périmètre courant, paginée : [streamLimit] grandit quand le bas de liste
     * est atteint (`loadMoreStream`). Le flux est relancé à chaque page (Room re-émet), donc seuls
     * les articles déjà parcourus sont chargés, HTML compris.
     */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun streamList(onlyUnread: Boolean, fav: FavScope? = null): Flow<List<ArticleEntity>> {
        val s = fav?.scope ?: scope
        val kind = if (fav == null) "" else fav.set
        // Compteurs distincts : défiler les Favoris agrandissait la limite de la liste du flux
        // principal, qui rechargeait alors des centaines de lignes d'un coup au retour.
        val limit = if (fav == null) streamLimit else favLimit
        return combine(keepIds, limit) { keep, l -> keep to l }
            .flatMapLatest { (keep, l) ->
                repo.streamFlow(s.feedId, s.categoryId, onlyUnread, kind, keep, l)
            }
    }

    /** Dernière page demandée : chaque bas de liste en ajoute une (voir [loadMoreStream]). */
    private val streamLimit = MutableStateFlow(STREAM_PAGE)
    /** Compteur de pagination propre aux Favoris (voir [streamList]). */
    private val favLimit = MutableStateFlow(STREAM_PAGE)
    /** Réinitialise la pagination des Favoris (changement de flux, de dossier ou d'œil). */
    fun resetFavoritesPages() { favLimit.value = STREAM_PAGE }

    /**
     * Bas de liste atteint : demande une page de plus. [shown] compte les articles déjà arrivés ;
     * plus court que la page demandée, c'est qu'il n'y a plus rien à charger — ce qui ignore
     * aussi les appels tardifs, avant que la page demandée n'ait été reçue.
     */
    fun loadMoreStream(shown: Int, fav: Boolean = false) {
        val limit = if (fav) favLimit else streamLimit
        if (shown < limit.value) return
        limit.value += STREAM_PAGE
    }

    /**
     * Reste-t-il un non-lu plus ancien que cet article dans le périmètre affiché ? Le bouton
     * « descendre » s'en sert pour charger les pages jusqu'au plus ancien non lu du flux, et pas
     * seulement de la page déjà lue de la base (voir `ArticleList`).
     */
    suspend fun hasUnreadOlder(published: Long, id: String): Boolean =
        repo.hasUnreadOlder(scope.feedId, scope.categoryId, unreadOnly, published = published, id = id)

    /** Changement de périmètre ou de filtre : la liste repart de la première page. */
    private fun resetStreamPages() {
        streamLimit.value = STREAM_PAGE
        favLimit.value = STREAM_PAGE
    }

    /** Verrouille / déverrouille l'indicateur (toujours appariés, en `finally`). */
    private fun lockSync() { syncJobs++ }
    private fun unlockSync() { syncJobs = (syncJobs - 1).coerceAtLeast(0) }

    fun refresh() = viewModelScope.launch { refreshNow() }

    /**
     * Copie automatique (flux locaux, favoris, lus des flux locaux) réécrite dans `files/` :
     * c'est elle que la sauvegarde Google emporte, la base en étant exclue. Appelée quand
     * l'application passe en arrière-plan ; la fin de synchro l'écrit aussi (voir `AutoBackup.kt`).
     */
    fun autoBackup() = viewModelScope.launch {
        // Même verrou que la synchro et les imports : un passage en arrière-plan pendant une
        // restauration ou un import ne doit pas réécrire la copie avec un état intermédiaire.
        repo.withSyncLock { repo.writeAutoBackup() }
    }

    /**
     * Rappel de sauvegarde, au plus une fois par mois : rien depuis un mois (ou jamais), ou des
     * réglages changés depuis le dernier export/import. La date du rappel est posée **à
     * l'affichage** : fermer la fenêtre ne le fait pas revenir le lendemain.
     */
    fun maybeRemindBackup() = viewModelScope.launch {
        if (backupReminder != null) return@launch
        val values = repo.prefs.data.first()
        val now = System.currentTimeMillis()
        val print = repo.prefsFingerprint()
        // Première ouverture (installation, ou version d'avant le rappel) : l'état présent est
        // la référence et rien n'est rappelé — des réglages « modifiés depuis » n'existent pas
        // encore. Le rappel attendra une modification réelle.
        val reference = values[Prefs.BACKUP_CHECKPOINT_HASH].orEmpty()
        if (reference.isEmpty()) {
            repo.prefs.set(Prefs.BACKUP_CHECKPOINT_HASH, print)
            return@launch
        }
        val nudgeAt = values[Prefs.BACKUP_NUDGE_AT] ?: 0L
        if (!backupReminderDue(now, nudgeAt, reference != print, repo.hasSources())) return@launch
        repo.prefs.set(Prefs.BACKUP_NUDGE_AT, now)
        val saved = values[Prefs.BACKUP_CHECKPOINT] ?: 0L
        backupReminder = if (saved <= 0L) {
            repo.appCtx.appString(R.string.backup_reminder_changed)
        } else {
            repo.appCtx.appString(
                R.string.backup_reminder_since,
                fmtDateTime(saved)
            )
        }
    }

    /** Ferme la modale de rappel (après un export ou « Plus tard »). */
    fun dismissBackupReminder() { backupReminder = null }

    /** Remplit l'état local depuis la base (version suspendable de [refresh]). */
    private suspend fun refreshNow() {
        try {
        // Un compte connecté avant la version multi-comptes doit être repris avant d'être listé.
        repo.accountService.migrateLegacy()
        repo.normalizeLegacyProviders()
        categories = repo.categories()
        folders = repo.folders(mergeFolders.value)
        subs = repo.subscriptions()
        unreads = repo.unreadByFeed()
        folderUnreads = repo.unreadByFolder(unreads)
        // Borné à KEEP_MAX : la requête rend les identifiants légers (pas le HTML), et le
        // balayage de l'écran article charge la suite par pages (`moreScanIds`) en approchant
        // du bout, jusqu'à SCAN_MAX.
        // `keepIds` : l'article ouvert vient d'être marqué lu et sort du filtre « non-lus » ;
        // sans lui, le balayage perdait ses voisins en fin de fenêtre.
        scanIds = repo.streamIds(
            scope.feedId, scope.categoryId, unreadOnly, limit = KEEP_MAX,
            keepIds = keepIds.value.toList()
        )
        accounts = repo.accountService.all()
        localFeeds = repo.localFeeds()
        } finally {
            loaded = true
        }
    }

    /** Compteurs de non-lus seuls (lecture d'un article) : deux requêtes, pas le rafraîchissement complet. */
    private suspend fun refreshUnreadCounts() {
        unreads = repo.unreadByFeed()
        folderUnreads = repo.unreadByFolder(unreads)
    }

    /** Bascule « masquer les flux sans dossier », pour l'écran Accueil. */
    fun toggleHideEmptySubs() = viewModelScope.launch {
        prefs.set(Prefs.HIDE_EMPTY_SUBS, !hideEmptySubs.value)
    }

    /** Non-lus du périmètre affiché, pour le compteur du titre (voir [scopeUnread]). */
    fun unreadCountFor(s: Scope = scope): Int = scopeUnread(s, unreads, folderUnreads)

    /**
     * Page suivante des voisins de balayage du périmètre courant (identifiants seuls, pas le
     * HTML) : [current] éléments déjà chargés, on demande la tranche `OFFSET current`. Au-delà
     * de [SCAN_MAX], on ne charge plus rien (l'appelant cesse de demander).
     */
    suspend fun moreScanIds(current: Int, keep: String? = null): List<String> {
        if (current >= SCAN_MAX) return emptyList()
        val limit = minOf(KEEP_MAX, SCAN_MAX - current)
        val page = repo.streamIds(
            scope.feedId, scope.categoryId, unreadOnly,
            limit = limit, offset = current,
            keepIds = (keepIds.value + listOfNotNull(keep)).toList()
        )
        if (page.isNotEmpty()) android.util.Log.i("PressIA", "balayage : voisins $current → ${current + page.size}")
        return page
    }

    /**
     * Un flux suivi par plusieurs comptes (dialogue « desquels le retirer ? ») : chaque compte
     * trouvé chez son service, avec l'identifiant distant à retirer chez lui.
     */
    data class UnsubPrompt(
        val feedId: String,
        val title: String,
        val followers: List<PressRepository.FeedFollower>
    )

    /** Comptes à interroger (dialogue « retirer de quels comptes ? »). */
    var unsubPrompt by mutableStateOf<UnsubPrompt?>(null)
        private set

    /**
     * Désabonnement d'un flux (chez son compte s'il en a un). Un même flux peut être suivi par
     * **plusieurs comptes, y compris de services différents** (un seul identifiant `feed/<url>`
     * pour une seule ligne locale) : on demande alors desquels le retirer, au lieu de n'en
     * nettoyer qu'un et de le voir revenir à la synchronisation suivante. Les étapes s'affichent
     * dans le bandeau du bas, comme une synchro.
     */
    fun deleteFeed(feedId: String) = viewModelScope.launch {
        val sub = subs.firstOrNull { it.id == feedId }
        // Un flux local n'appartient à aucun compte : rien à demander, rien à pousser (et pas
        // d'appel réseau, qui, hors ligne, ferait passer chaque compte pour un abonné).
        val followers = if (sub == null || isLocalProvider(sub.provider)) emptyList()
        else repo.withSyncLock { repo.feedFollowers(feedId) }
        if (followers.size > 1) {
            unsubPrompt = UnsubPrompt(
                feedId,
                subs.firstOrNull { it.id == feedId }?.title.orEmpty(),
                followers
            )
            return@launch
        }
        performDeleteFeed(feedId, followers, followers)
    }

    /** Le dialogue a tranché : retirer le flux des seuls comptes cochés. */
    fun confirmDeleteFeed(chosen: Set<String>) = viewModelScope.launch {
        val p = unsubPrompt ?: return@launch
        unsubPrompt = null
        val from = p.followers.filter { it.accountId in chosen }
        if (from.isEmpty()) return@launch
        performDeleteFeed(p.feedId, from, p.followers)
    }

    fun cancelUnsubPrompt() { unsubPrompt = null }

    /**
     * Retire le flux des comptes [from]. Si un autre compte de [followers] le suit encore, la
     * ligne locale lui est confiée et le flux reste affiché ; sinon articles et images partent.
     */
    private suspend fun performDeleteFeed(
        feedId: String,
        from: List<PressRepository.FeedFollower>,
        followers: List<PressRepository.FeedFollower>
    ) {
        val survivorId = com.pressia.data.feedSurvivor(
            followers, from.mapTo(HashSet()) { it.accountId }
        )
        val label = from.joinToString(", ") { com.pressia.data.feedAccountLabel(it.accountId, accounts) }
        lockSync()
        feedOp = true
        val ok = try {
            // Sous le verrou : la synchronisation lit les abonnements puis les réécrit en bloc,
            // un retrait qui se glisse entre les deux serait annulé par la réinsertion.
            repo.withSyncLock {
                repo.deleteFeed(feedId, from, survivorId) { syncMsg = it }
            }
        } finally {
            feedOp = false
            unlockSync()
        }
        refreshNow()
        syncMsg = when {
            !ok -> if (label.isBlank()) repo.appCtx.appString(R.string.unsubscribe_refused)
            else repo.appCtx.appString(R.string.unsubscribe_refused_by, label)
            survivorId != null -> repo.appCtx.appString(
                R.string.feed_removed_from,
                label,
                com.pressia.data.feedAccountLabel(survivorId, accounts)
            )
            else -> repo.appCtx.appString(R.string.feed_unsubscribed)
        }
    }

    /**
     * Flux qu'une adresse peut donner : l'adresse elle-même si c'est déjà un flux, sinon ceux
     * que la page du site annonce (voir [LocalRssFetcher.discover]).
     */
    suspend fun discoverFeeds(url: String, resolveOnly: Boolean = false): List<DiscoveredFeed> =
        LocalRssFetcher.discover(url, resolveOnly)

    /** Ajoute un flux (voir [addFeeds]). */
    fun addFeed(
        url: String,
        folderId: String? = null,
        accountId: String? = null,
        done: (FeedResult) -> Unit = {}
    ) = addFeeds(listOf(url), folderId, accountId, done)

    /**
     * Ajoute des flux et les synchronise une première fois : chez soi ([accountId] nul ou
     * « local ») ou chez le compte choisi. [localFeedAdding] couvre toute l'opération
     * (enregistrement + première sync) : le bouton de l'écran Comptes reste désactivé jusque-là,
     * `done` étant appelé dans tous les cas (échec compris).
     *
     * La première synchronisation est annoncée comme les autres (bandeau + snackbar, dès qu'une
     * URL valide est reconnue) : sans cela l'ajout restait muet pendant tout le premier
     * téléchargement, alors qu'il peut durer (flux de plusieurs centaines d'articles).
     *
     * Le retour dit ce qui s'est **vraiment** passé : un flux ajouté mais resté vide (URL
     * fausse, serveur injoignable) n'est plus présenté comme une synchronisation réussie. La
     * découverte peut proposer plusieurs flux d'un même site : ils s'ajoutent à la suite et
     * leurs messages sont joints.
     */
    fun addFeeds(
        urls: List<String>,
        folderId: String? = null,
        accountId: String? = null,
        done: (FeedResult) -> Unit = {}
    ) = viewModelScope.launch {
        if (localFeedAdding) {
            done(FeedResult(false, repo.appCtx.appString(R.string.add_in_progress)))
            return@launch
        }
        localFeedAdding = true
        var added = false
        val messages = mutableListOf<String>()
        try {
            urls.forEach { url ->
                // Sous le verrou : même raison que pour le retrait (les abonnements d'un compte
                // sont remplacés en bloc à chaque passe).
                when (val res = repo.withSyncLock { repo.addFeed(url, folderId, accountId) }) {
                    FeedAdd.InvalidUrl ->
                        messages += repo.appCtx.appString(R.string.add_invalid_url)
                    FeedAdd.AlreadyExists ->
                        messages += repo.appCtx.appString(R.string.add_already)
                    FeedAdd.Refused -> messages += repo.appCtx.appString(
                        R.string.add_refused_by,
                        com.pressia.data.feedAccountLabel(accountId, accounts)
                    )
                    is FeedAdd.Added -> {
                        val link = res.id
                        val where = if (com.pressia.data.isLocalProvider(accountId)) ""
                        else repo.appCtx.appString(
                            R.string.add_where_suffix,
                            com.pressia.data.feedAccountLabel(accountId, accounts)
                        )
                        lockSync()
                        try {
                            syncMsg = repo.appCtx.appString(R.string.sync_new_feed)
                            // Chez un compte, une passe complète : la passe ciblée ne relit pas les
                            // abonnements, et le flux garderait l'URL pour nom (au lieu de son titre)
                            // jusqu'à la synchro suivante.
                            val target = if (com.pressia.data.isLocalProvider(accountId)) link else null
                            // Sous le verrou de synchro, comme le pipeline : le provider local porte
                            // ses flux et son rappel d'avancement dans des champs partagés, une passe
                            // qui se chevauche les écraserait (flux ajouté pendant une synchro).
                            // target non nul = ajout d'un flux local : le seul cas qui retente un 404 X.
                            repo.withSyncLock {
                                repo.syncDown(target, retryX404 = target != null)
                                // Même fin que le pipeline : les règles actives s'appliquent au
                                // nouveau flux et les widgets le voient tout de suite.
                                try {
                                    repo.applyRules()
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                }
                                try {
                                    com.pressia.widget.refreshAllWidgets(repo.appCtx)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                }
                            }
                            val n = repo.countArticlesOfFeed(link)
                            messages += if (n > 0) repo.appCtx.appString(R.string.add_ok, where, n)
                            else repo.appCtx.appString(R.string.add_empty, where)
                            added = true
                        } finally {
                            unlockSync()
                        }
                    }
                }
            }
        } finally {
            refreshNow()
            localFeedAdding = false
            done(FeedResult(added, messages.joinToString(" ").ifEmpty { repo.appCtx.appString(R.string.add_failed) }))
        }
    }

    // ----- Dossiers -----
    /** Crée un dossier (chez le compte choisi quand il le peut) et rouvre l'écran sur la liste à jour. */
    fun createFolder(
        label: String,
        provider: String = com.pressia.data.LOCAL_PROVIDER,
        onCreated: (PressRepository.Folder?) -> Unit = {}
    ) = viewModelScope.launch {
        // Sous le verrou de synchro : une passe qui a déjà lu les dossiers les réécrit après
        // coup, et le dossier créé (ou déplacé) reviendrait en arrière.
        val id = repo.withSyncLock { repo.createFolder(label, provider) }
        refreshNow()
        // Un dossier dont le nom fusionne avec un homonyme d'un autre compte n'a plus son
        // identifiant pour identifiant affiché (`merged:…`) : on le retrouve par ses composantes.
        onCreated(id?.let { real -> folders.firstOrNull { it.id == real || real in it.ids } })
    }

    fun renameFolder(folder: PressRepository.Folder, label: String, onDone: (Boolean) -> Unit = {}) = viewModelScope.launch {
        // `folder.id` porte le préfixe `merged:` pour un dossier fusionné : c'est ce qui permet
        // au dépôt de renommer tous ses dossiers locaux d'un coup.
        val ok = repo.withSyncLock { repo.renameFolder(folder.id, label) }
        refreshNow()
        onDone(ok)
    }

    fun deleteFolder(folder: PressRepository.Folder, onDone: (Boolean) -> Unit = {}) = viewModelScope.launch {
        val ok = repo.withSyncLock { repo.deleteFolder(folder.id, folder.providers, folder.merged) }
        // On sort du dossier supprimé pour ne pas rester sur un écran vide.
        if (ok && (scope.categoryId == folder.id || scope.categoryId in folder.ids)) {
            switchScope(Scope(label = repo.appCtx.appString(R.string.nav_all_articles)))
        }
        refreshNow()
        onDone(ok)
    }

    /**
     * Déplace un flux dans un dossier (ou hors de tout dossier avec [folder] à null).
     *
     * Le déplacement part chez le compte : s'il est refusé, le flux reste en place et le
     * bandeau le dit (un déplacement local seul serait défait à la synchronisation suivante).
     */
    fun moveFeed(
        feedId: String,
        folder: PressRepository.Folder?,
        onDone: (Boolean) -> Unit = {}
    ) = viewModelScope.launch {
        val ok = repo.withSyncLock { repo.moveFeedsToFolder(listOf(feedId), folder?.id) }
        if (!ok) {
            syncMsg = repo.appCtx.appString(R.string.sync_move_refused)
        }
        onDone(ok)
        refreshNow()
    }

    /**
     * Monte ou descend un dossier d'une place dans la liste affichée, puis rafraîchit l'écran.
     *
     * La liste est celle de [folders] : un dossier fusionné n'a pas d'identifiant à lui, c'est
     * donc cette liste qui dit où il passe (voir `movedFolderOrder`). Le rafraîchissement attend
     * la fin de l'écriture : sans cela, la liste se recomposait avec l'ancien ordre et le dossier
     * revenait à sa place initiale sous le doigt de l'utilisateur.
     */
    fun moveFolder(folder: PressRepository.Folder, delta: Int) = viewModelScope.launch {
        val from = folders.indexOfFirst { it.id == folder.id }
        movedFolderOrder(folders.map { it.ids }, from, delta)?.let { order ->
            repo.withSyncLock { repo.setFolderOrder(order) }
        }
        refreshNow()
    }

    /**
     * Idem pour un flux, dans la liste affichée : [categoryIds] = les identifiants du dossier
     * (plusieurs s'il est fusionné entre comptes, `null` pour « Flux sans dossier »), [visible] =
     * les flux dans l'ordre de l'écran.
     */
    fun moveFeedOrder(
        feedId: String, delta: Int, categoryIds: List<String>?, visible: List<String>
    ) = viewModelScope.launch {
        repo.withSyncLock { repo.moveSubscription(feedId, delta, categoryIds, visible) }
        refreshNow()
    }

    /**
     * Synchronisation complète, en attente du résultat : file montante, nouveaux articles de
     * tous les comptes et flux locaux, puis tableau « Read later » — le même contenu quel que
     * soit le déclencheur (bouton, lancement). [sync] en est la version non bloquant.
     *
     * Tente le verrou partagé [PressRepository.withSyncLock] sans attendre : si une synchro
     * est déjà en cours (lancement ou manuelle), la demande est annulée et le
     * message le dit.
     *
     * Sans source (ni compte ni flux), on ne lance même pas le pipeline : il n'y aurait
     * que des étapes à vide — dont « Récupération des favicons… » pour zéro abonnement.
     * Le message le dit au lieu d'un succès aveugle.
     *
     * Chaque grande étape est publiée dans [syncMsg] (bandeau) au fil de l'eau, pour suivre
     * l'avancement ; le message final (nouveautés, fin ou échec) reste celui rendu ici.
     *
     * Le message ne parle que des **nouveaux** articles : le nombre d'articles déjà connus n'apporte
     * rien à l'utilisateur et masquait le seul chiffre utile.
     */
    suspend fun syncNow(): String {
        // Pas de file d'attente pour le manuel : si une synchro est déjà en cours, la demande
        // est annulée au lieu de retélécharger derrière — la flèche tourne déjà, inutile
        // d'empiler.
        if (!repo.isOnline()) return repo.appCtx.appString(R.string.sync_no_network)
        if (!repo.hasSources()) return repo.appCtx.appString(R.string.sync_no_sources)
        return repo.tryWithSyncLock { doSyncNow() } ?: repo.appCtx.appString(R.string.sync_already)
    }

    /** Corps de [syncNow] : le pipeline partagé, verrou déjà acquis (voir aussi [syncOnLaunch]). */
    private suspend fun doSyncNow(): String {
        lockSync()
        try {
            return finishSync(repo.syncPipeline())
        } catch (e: CancellationException) {
            // Une synchro remplacée (tirage répété, déconnexion) n'est pas un échec : elle est
            // annulée, et la suivante parlera. Sans ce relais, l'annulation s'affichait comme
            // « Échec de synchronisation : vérifiez la connexion ».
            throw e
        } catch (e: Exception) {
            return failSync()
        } finally {
            unlockSync()
        }
    }

    /**
     * Sessions expirées qui concernent un **compte cloud** : `EXPIRED_ACCOUNTS` contient aussi
     * le pseudo-compte `instapaper` (mot de passe refusé), qui n'empêche pas la synchro et ne
     * doit donc pas afficher « Session expirée : reconnectez le compte ».
     */
    private fun cloudExpired(expired: Set<String>): Set<String> =
        expired.filterTo(HashSet()) { id -> accounts.any { it.id == id } }

    private suspend fun hasExpiredCloudAccount(): Boolean {
        val expired = repo.accountService.expired()
        if (expired.isEmpty()) return false
        val cloudIds = repo.accountService.all().mapTo(HashSet()) { it.id }
        return expired.any { it in cloudIds }
    }

    /**
     * Fin commune manuel/lancement : affiche le résultat et rend le message du bandeau.
     */
    private suspend fun finishSync(n: Int): String {
        // Refresh attendu, et non lancé en arrière-plan : sans cela on pouvait annoncer
        // « connecté » en revenant sur des listes encore vides.
        refreshNow()
        // Les échecs par compte sont avalés par la sync (les autres comptes passent quand
        // même) : si un jeton est mort, on le dit au lieu d'annoncer un succès aveugle.
        // Le bandeau y joint le raccourci « Reconnecter » (voir EXPIRED_SESSION_MSG).
        // Une session Instapaper refusée ne compte pas ici (voir `hasExpiredCloudAccount`).
        if (hasExpiredCloudAccount()) return EXPIRED_SESSION_MSG
        // Un 429 quelque part dans le pipeline : la synchro n'a rien pu récupérer (ou pas
        // tout) — le dire avec le délai du serveur plutôt qu'un succès aveugle. Un compte par
        // entrée : deux comptes en échec ne doivent pas se masquer l'un l'autre.
        val fails = repo.syncFailures
        val ctx = repo.appCtx
        val rlMsg = when {
            fails.isEmpty() -> null
            fails.size == 1 -> fails.values.first().let {
                rateLimitMessage(it.service, it.retryAfterSec, it.header, repo.appCtx)
            }
            else -> ctx.appString(R.string.sync_accounts_quota, fails.size)
        }
        // Les échecs sont indexés par identifiant de compte : on les nomme avec la précision
        // utile (« Feedly · travail ») au lieu du seul service, qui confondait deux comptes.
        val accountsNow = repo.accountService.all()
        val accountLabels = accountsNow.associate { it.id to com.pressia.data.feedAccountLabel(it.id, accountsNow) }
        fun failureName(id: String) = accountLabels[id] ?: id
        val base = when {
            n > 0 -> "$n " + ctx.appString(
                if (n > 1) R.string.sync_new_article_many else R.string.sync_new_article_one
            )
            rlMsg != null -> rlMsg
            // Un compte en échec (délai, DNS, HTTP 500) n'apporte aucun article : annoncer
            // « Synchronisation terminée » faisait passer une passe vide pour une réussite.
            repo.accountFailures.isNotEmpty() ->
                ctx.appString(
                    R.string.sync_incomplete_detail,
                    repo.accountFailures.entries.joinToString(", ") {
                        ctx.appString(R.string.sync_failed_account, failureName(it.key), it.value)
                    }
                )
            else -> ctx.appString(R.string.sync_done)
        }
        var msg = if (rlMsg != null && n > 0) "$base. $rlMsg" else base
        if (n > 0 && repo.accountFailures.isNotEmpty()) {
            msg += " · " + repo.accountFailures.entries.joinToString(", ") {
                ctx.appString(R.string.sync_failed_account, failureName(it.key), it.value)
            }
        }
        // Détail des échecs (comptes) : la modale « Voir le détail » les nomme un par un.
        syncFailures = fails.map { (id, rl) ->
            failureName(id) to rateLimitMessage(rl.service, rl.retryAfterSec, rl.header, repo.appCtx)
        }
        // Images manquantes : la synchro reste réussie (l'heure a été mise à jour), le message
        // n'en donne que le nombre ; le bandeau propose alors « Voir le détail » (modale).
        msg += imageFailureNote(repo.imageFailures.size, repo.imagesInterrupted).orEmpty()
        imageFailures = repo.imageFailures
        detailMsg = if (fails.isEmpty() && repo.imageFailures.isEmpty()) null else msg
        return msg
    }

    /** Échec commun manuel/lancement : une session connue comme expirée mérite mieux
     * qu'un vague problème de connexion. */
    private suspend fun failSync(): String {
        if (hasExpiredCloudAccount()) return EXPIRED_SESSION_MSG
        return repo.appCtx.appString(R.string.sync_failed)
    }

    /** Déclenche [syncNow] en tâche de fond et publie le résultat dans [syncMsg]. */
    fun sync() {
        // Une passe déjà en cours n'est **pas** annulée par une actualisation : elle tiendrait
        // encore le verrou le temps de s'arrêter, la nouvelle demande échouerait alors
        // (« déjà en cours ») et plus rien ne tournait. La déconnexion, elle, annule exprès.
        // La passe de connexion/reconnexion compte comme une passe en cours : elle est
        // lancée hors de [syncJob] (voir [connectAccount]).
        if (syncJob?.isActive == true || backfillJob?.isActive == true) {
            syncMsg = repo.appCtx.appString(R.string.sync_already)
            return
        }
        launchSync { syncMsg = syncNow() }
    }

    /**
     * Une seule synchro effective à la fois, même entre déclencheurs : une nouvelle demande
     * annule la précédente au lieu d'empiler (même sémantique que « déjà en cours », sans
     * redémarrage visible quand il n'y a rien à annuler). Indispensable aussi à la
     * déconnexion, qui doit stopper tout travail avant de supprimer.
     */
    private var syncJob: Job? = null
    private fun launchSync(block: suspend () -> Unit) {
        syncJob?.cancel()
        syncJob = viewModelScope.launch { block() }
    }

    /**
     * Minuterie du premier plan : une application laissée ouverte au même écran ne se
     * resynchronisait jamais non plus. Tant que l'écran est visible ([stopSyncTicker] sur
     * `ON_PAUSE`), elle se réveille à l'échéance du réglage « Fréquence de synchronisation » et
     * repasse par [syncOnLaunch], qui revérifie option, sources et fraîcheur. Fréquence
     * « manuelle » (0) : la boucle continue à veiller, sinon repasser à une fréquence depuis
     * Réglages ne redémarrerait jamais la minuterie (aucun `ON_RESUME` sur cet écran).
     */
    private var syncTicker: Job? = null
    fun startSyncTicker() {
        if (syncTicker?.isActive == true) return
        syncTicker = viewModelScope.launch {
            // Date de la dernière tentative : `LAST_SYNC_AT` n'avance qu'en cas de succès, une
            // synchro en échec serait donc retentée à chaque réveil (un appel par minute).
            var attemptedAt = 0L
            while (true) {
                val window = prefs.flow(Prefs.SYNC_INTERVAL_MIN, Prefs.SYNC_INTERVAL_DEFAULT).first()
                if (window <= 0) {
                    delay(60_000L)
                    continue
                }
                val last = maxOf(prefs.flow(Prefs.LAST_SYNC_AT, 0L).first(), attemptedAt)
                val dueIn = last + window * 60_000L - System.currentTimeMillis()
                if (dueIn > 0L) {
                    // Réveil au plus tard toutes les minutes : un changement de fréquence dans
                    // Réglages s'applique sans attendre la fin de l'ancien délai (12 h).
                    delay(minOf(dueIn, 60_000L))
                    continue
                }
                if (!repo.isOnline()) {
                    // Pas de réseau : rien à tenter, mais on revient voir — la synchro
                    // manuelle et le retour au premier plan restent les déclencheurs normaux.
                    delay(60_000L)
                    continue
                }
                attemptedAt = System.currentTimeMillis()
                syncOnLaunch()
                // Attend la passe déclenchée : la date n'est reculée qu'à sa fin, sans quoi la
                // boucle repartait aussitôt, l'échéance semblant toujours passée.
                syncJob?.join()
            }
        }
    }
    fun stopSyncTicker() {
        syncTicker?.cancel()
        syncTicker = null
    }

    /**
     * Synchronisation à l'ouverture : exactement la même que la manuelle ([syncNow]).
     *
     * Appelée à **chaque retour au premier plan** (MainActivity), pas seulement à la création de
     * l'activité : une application laissée en arrière-plan puis rouverte ne resynchronisait
     * jamais, si bien que « Dernière synchro » pouvait dater de la veille malgré un réglage à
     * dix minutes.
     *
     * Elle n'a lieu que si l'option est active, qu'il y a de quoi synchroniser (compte ou
     * flux — sinon premier démarrage ou après déconnexion : rien à récupérer, silence total)
     * et qu'aucune synchro bien finie ne date de moins de X minutes (X = réglage
     * « Fréquence de synchronisation »). Sinon elle est totalement silencieuse : option
     * coupée, aucune source ou synchro récente = rien n'est récupéré (ni réseau, ni message,
     * ni animation) — le [refresh] qui suit dans MainActivity suffit à remplir les listes
     * depuis le cache.
     *
     * Le lancement ne précharge pas les favicons plus que le bouton : la passe n'a lieu que
     * lorsqu'elle est due (voir `faviconsDue`), sinon les icônes déjà en cache se rechargent à
     * l'affichage sans requête.
     *
     * Option et fraîcheur sont revérifiées sous le verrou partagé (l'app ne synchronise
     * que lorsqu'elle est ouverte : pas d'autre déclencheur concurrent).
     */
    fun syncOnLaunch() {
        // Un travail déjà en cours (synchro manuelle, synchro du lancement précédent, ou
        // passe de connexion/reconnexion) : le relancer l'annulerait au milieu — il recule
        // lui-même `LAST_SYNC_AT` à sa fin.
        if (syncJob?.isActive == true || backfillJob?.isActive == true) return
        launchSync {
            repo.withSyncLock {
                // Restauration Google d'abord : la base n'est pas revenue, donc les garde-fous
                // qu'elle portait non plus. À faire avant de juger la fraîcheur, sinon la
                // première passe est sautée (bibliothèque vide à l'écran) et les lus/favoris
                // attendent la suivante.
                if (repo.restoreAutoBackupIfEmpty()) refreshNow()
                val prefs = repo.prefs
                // Lecture directe du réglage, pas du StateFlow : au démarrage celui-ci vaut encore son
                // initial (vrai) tant que le DataStore n'a pas émis — l'option coupée serait ignorée.
                if (prefs.flow(Prefs.SYNC_ON_LAUNCH, true).first()) {
                    val last = prefs.flow(Prefs.LAST_SYNC_AT, 0L).first()
                    val windowMin = prefs.flow(Prefs.SYNC_INTERVAL_MIN, Prefs.SYNC_INTERVAL_DEFAULT).first()
                    val now = System.currentTimeMillis()
                    val ageMin = if (last > 0L) (now - last) / 60_000L else -1L
                    if (isSyncFresh(last, now, windowMin)) {
                        android.util.Log.i("PressIA", "sync au lancement sautée (dernière synchro il y a $ageMin min, fenêtre $windowMin min)")
                    } else if (!repo.hasSources()) {
                        android.util.Log.i("PressIA", "sync au lancement sautée (aucune source : ni compte ni flux)")
                    } else {
                        android.util.Log.i("PressIA", "sync au lancement (dernière synchro il y a $ageMin min, fenêtre $windowMin min)")
                        // Même contenu, mêmes indicateurs et même message que la synchro manuelle
                        // (nouveautés, fin ou échec) : le verrou d'indicateur est requis comme
                        // dans doSyncNow, sinon ni flèche ni bandeau bleu pendant la synchro.
                        lockSync()
                        try {
                            syncMsg = try {
                                if (!repo.isOnline()) repo.appCtx.appString(R.string.sync_no_network)
                                else finishSync(repo.syncPipeline())
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                failSync()
                            }
                        } finally {
                            unlockSync()
                        }
                    }
                }
            }
        }
    }
    /** Sérialise les bascules lecture/étoile : deux appuis rapides ne doivent pas se croiser
     *  sur Dispatchers.IO et finir dans l'ordre inverse. */
    private val userActionMutex = Mutex()

    fun setRead(id: String, unread: Boolean) = viewModelScope.launch {
        userActionMutex.withLock {
            // Passer en lu : rendre l'article « collant » AVANT l'écriture - la réémission du flux
            // qui suit l'écriture le trouve déjà gardé, sinon la ligne disparaissait puis
            // réapparaissait (filtre non-lus + pas encore collant entre les deux émissions).
            // Repasser en non-lu : l'oublier APRÈS l'écriture, pour la raison symétrique.
            if (!unread) keep(listOf(id))
            // Une erreur de base (disque plein, base verrouillée) ne doit pas fermer l'application :
            // l'état local n'a pas été écrit, la synchro suivante ramènera celui du serveur.
            try {
                repo.setRead(id, unread)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("PressIA", "lecture non enregistrée : ${e.message}")
                return@withLock
            }
            if (unread) keepIds.value = keepIds.value - id
            // La liste de recherche ne s'alimente pas du flux principal : sans ce report, son rond
            // lu/non-lu y resterait celui d'avant le tap.
            searchResults = searchResults.map { if (it.id == id) it.copy(unread = unread) else it }
            // Écran Doublons visible : le groupe doit suivre (l'article lu sort du groupe), sinon la
            // ligne et le compteur restent affichés comme si l'appui avait échoué.
            if (dupsActive && !unread) dups = repo.duplicateGroups()
            // Compteurs du titre, du tiroir et des pastilles : `unreads` est un instantané, et
            // `repo.setRead` n'émet pas `listsChanged`. Sans ce rappel, le nombre restait à sa
            // valeur d'avant la lecture jusqu'à la synchronisation suivante. Seuls les compteurs
            // sont relus : `refreshNow()` rejouait huit requêtes (catégories, dossiers, flux,
            // identifiants de balayage…) pour un seul article lu.
            refreshUnreadCounts()
        }
    }
    fun setStar(id: String, star: Boolean) = viewModelScope.launch {
        userActionMutex.withLock {
            // Même garde que `setRead` : une écriture refusée ne doit pas fermer l'application.
            try {
                repo.setStarred(id, star)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("PressIA", "étoile non enregistrée : ${e.message}")
                return@withLock
            }
            // La liste de recherche ne s'alimente pas du flux principal : sans ce report, l'étoile
            // y restait celle d'avant le tap (et un second appui ne pouvait plus la retirer).
            // La base dit ce qui a réellement été posé (étoile locale, ou « Read later » du compte) ;
            // ses seuls drapeaux sont relus, pas le corps HTML de l'article.
            val f = repo.flags(id) ?: return@withLock
            searchResults = searchResults.map {
                if (it.id == id) {
                    it.copy(starred = f.starred, laterSaved = f.laterSaved, laterProvider = f.laterProvider)
                } else it
            }
        }
    }
    /** Article d'un compte dont l'étoile est le « Read later » (Feedly, Inoreader). */
    fun isSavedInAccount(a: ArticleEntity): Boolean {
        // Recherche linéaire évitée : `starState` est appelé pour chaque ligne de chaque liste,
        // et reparcourait toute la liste des abonnements à chaque article. La table est
        // reconstruite quand `subs` change d'identité (chaque rafraîchissement).
        val list = subs
        if (providersFor !== list) {
            feedProviders = list.associate { it.id to it.provider }
            providersFor = list
        }
        // Article du tableau d'un flux qu'on ne suit plus : la provenance posée sur l'article
        // décide (voir `savedByAccount`) — sans elle, il s'affichait sans étoile et son
        // marquage ne pouvait jamais être retiré.
        val accountList = accounts
        if (servicesFor !== accountList) {
            services = accountList.mapTo(HashSet()) { it.service }
            servicesFor = accountList
        }
        return savedByAccount(feedProviders[a.feedId], a.laterProvider, services)
    }
    /** Étoile affichée : étoile locale, ou « Read later » du compte. */
    fun starState(a: ArticleEntity): Boolean = a.starred || (isSavedInAccount(a) && a.laterSaved)
    /**
     * Journalise une lecture (viewModelScope : survit à la fermeture de l'écran article).
     * [openedAt] est l'heure d'arrivée sur l'article : elle identifie la visite, dont la durée
     * s'allonge à chaque retour au premier plan.
     */
    fun logReading(articleId: String, feedId: String, openedAt: Long, durationSec: Int) = viewModelScope.launch {
        repo.logReading(articleId, feedId, openedAt, durationSec)
    }
    fun markAllRead() = viewModelScope.launch {
        val folder = scope.categoryId
        val ids = when {
            scope.feedId != null -> listOf(scope.feedId!!)
            folder != null -> repo.folderFeeds(folder)
            else -> emptyList()
        }
        // Un dossier sans flux n'a aucun article : liste vide n'y vaut pas « tout le compte ».
        if (folder != null && ids.isEmpty()) return@launch
        val total = repo.countMarkable(ids)
        if (total in 1..UNDO_MAX) {
            // IDs de l'annulation (favoris/read later exclus) retenus en mémoire : petite
            // opération, et la pastille apparaît dès l'appui (avant la poussée réseau).
            val marked = if (ids.isEmpty()) repo.allMarkableIds() else repo.feedsMarkableIds(ids)
            offerUndo(marked)
            repo.markAllRead(ids)
        } else {
            // Gros marquage : l'annulation passe par le **repère** `readAt` rendu par le dépôt,
            // sans garder la liste (voir `offerBulkUndo`). Elle apparaît après l'écriture.
            val at = repo.markAllRead(ids)
            if (at != null) offerBulkUndo(at, ids, total)
        }
        // Tout est lu : rien à garder « collant », sinon la liste « non-lus seuls » restait pleine.
        keepIds.value = emptySet()
        refresh()
    }

    /**
     * « Tout marquer lu » sur un périmètre choisi ailleurs que dans la liste courante : l'appui
     * long sur un flux ou un dossier de l'accueil (voir `SubscriptionsScreen`). Même mécanique que
     * [markAllRead] — annulation proposée, rien de « collant » ensuite — mais le périmètre est
     * celui de la ligne touchée, pas celui de l'écran ouvert. Une liste vide ne déclenche rien :
     * il n'y a pas de « tout le compte » implicite ici.
     */
    fun markAllReadFor(feedIds: List<String>) = viewModelScope.launch {
        if (feedIds.isEmpty()) return@launch
        val total = repo.countMarkable(feedIds)
        if (total in 1..UNDO_MAX) {
            offerUndo(repo.feedsMarkableIds(feedIds))
            repo.markAllRead(feedIds)
        } else {
            val at = repo.markAllRead(feedIds)
            if (at != null) offerBulkUndo(at, feedIds, total)
        }
        refresh()
    }
    /**
     * Marque des articles lus à l'unité (menu d'appui long « plus récents/anciens ») : gardés
     * visibles (collants, comme une lecture simple qui ne fait pas disparaître la ligne).
     */
    fun markIdsRead(ids: List<String>) = viewModelScope.launch {
        if (ids.isEmpty()) return@launch
        // Même ordre que « tout marquer lu » : l'annulation est proposée avant la poussée.
        offerUndo(ids)
        // Rendre les articles « collants » AVANT l'écriture, exactement comme [setRead] : sous
        // le filtre « non-lus seuls » (par défaut), la réémission du flux qui suit l'écriture
        // les retirait de la liste le temps que `keepIds` soit mis à jour — les lignes
        // disparaissaient puis revenaient, et la liste sautait de position au lieu de rester
        // sur place. Ils restent donc visibles à leur place, simplement estompés.
        keep(ids)
        // L'écran Recherche affiche un instantané (`searchResults`), pas le flux principal :
        // sans ce report, les lignes marquées restaient en gras au lieu de s'estomper. La mise
        // à jour est faite tout de suite, avant l'écriture, pour la même raison que [setRead] —
        // `markArticlesRead` attend la poussée réseau au compte, qui la retarderait de secondes.
        val marked = ids.toHashSet()
        searchResults = searchResults.map { if (it.id in marked) it.copy(unread = false) else it }
        repo.markArticlesRead(ids)
        // Œil « non-lus » : les lignes marquées doivent sortir de la liste, et le compteur suivre.
        if (searchRan && searchUnreadOnly) reloadSearch()
        refresh()
    }

    /**
     * Marque lus les articles passés au-dessus de la ligne de défilement : silencieux (pas
     * d'annulation ni de barre), mais garde les lignes visibles et fait suivre recherche,
     * doublons et compteurs comme [setRead].
     */
    fun markScrolledRead(ids: List<String>) = viewModelScope.launch {
        if (ids.isEmpty()) return@launch
        keep(ids)
        val marked = ids.toHashSet()
        searchResults = searchResults.map { if (it.id in marked) it.copy(unread = false) else it }
        val queued = try {
            repo.markScrolledRead(ids)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("PressIA", "lecture au défilement non enregistrée : ${e.message}")
            return@launch
        }
        if (dupsActive) dups = repo.duplicateGroups()
        if (searchRan && searchUnreadOnly) reloadSearch()
        refreshUnreadCounts()
        if (queued > 0) launch(kotlinx.coroutines.Dispatchers.IO) { repo.schedulePush() }
    }

    // ----- Écran Recherche -----

    /** Portée initiale de la recherche : celle du flux affiché, au premier passage seulement. */
    fun initSearchScope() {
        if (searchScopeInit) return
        searchScopeInit = true
        searchScope = scope
    }

    /**
     * Ouvre la recherche sur un périmètre venu d'ailleurs (menu d'appui long d'un dossier, d'un
     * flux ou d'un article, action « Recherche ») : la portée est posée avant l'écran, qui ne la
     * remplace donc pas par celle du flux courant.
     */
    fun prepareSearch(s: Scope) {
        // Une recherche encore en vol écrirait ses résultats après le vidage ci-dessous : elle
        // est annulée, et sa génération périmée au cas où elle ne verrait pas l'annulation.
        searchJob?.cancel()
        searchGeneration++
        searchScopeInit = true
        searchScope = s
        searchResults = emptyList()
        searchTotal = 0
        searchRan = false
        searchDone = false
        // La requête précédente est effacée : l'écran s'ouvrait sur le texte de la dernière
        // recherche avec **zéro** résultat (les résultats viennent d'être vidés), et le
        // clavier ne s'ouvrait pas non plus — l'utilisateur devait repérer et vider le texte
        // à la main. Un appelant qui apporte sa propre requête (recherche dans un article) doit
        // donc l'écrire **après** cet appel.
        searchQuery = ""
    }

    /**
     * Changement de portée : les résultats affichés ne correspondent plus au libellé, ils sont
     * donc oubliés (il faut relancer la recherche). C'est le seul cas, avec [setSearchBody],
     * où l'on efface — la navigation, elle, les conserve.
     */
    fun selectSearchScope(s: Scope) {
        searchJob?.cancel()
        searchScope = s
        searchResults = emptyList()
        searchTotal = 0
        searchRan = false
        searchDone = false
    }

    /** Option « inclure le texte » : même raison, les résultats en cours deviennent faux. */
    fun setSearchBody(on: Boolean) {
        if (searchWithBody == on) return
        searchJob?.cancel()
        searchWithBody = on
        searchResults = emptyList()
        searchTotal = 0
        searchRan = false
        searchDone = false
    }

    /** Lance la recherche (base locale) et repart du haut de la liste. */
    fun runSearch() {
        // Vraie nouvelle recherche : l'annulation du marquage précédent ne porte plus sur ces
        // résultats (la bascule de l'œil, elle, la conserve : voir `showOnlyUnread`).
        if (undoOffer?.origin == "search") dismissUndo()
        launchSearch { mine -> runSearchNow(mine, bumpEpoch = true) }
    }

    /**
     * Une seule recherche à la fois : une nouvelle saisie (ou un « charger plus ») annule la
     * précédente. Sans cela, une requête lente lancée avant une autre pouvait écrire ses
     * résultats après elle : le texte affiché ne correspondait plus à la liste.
     */
    private fun launchSearch(block: suspend (Int) -> Unit) {
        searchJob?.cancel()
        searchGeneration++
        val mine = searchGeneration
        searchJob = viewModelScope.launch { block(mine) }
    }

    private suspend fun runSearchNow(mine: Int, bumpEpoch: Boolean = true) {
        val q = searchQuery.trim()
        // Deux caractères au minimum : une lettre seule ramenait la moitié de la bibliothèque.
        // Sortir sans rien vider laissait les résultats de la requête précédente affichés sous
        // un texte qui n'est plus le leur (action « rechercher » du clavier, non désactivée).
        if (q.length < 2) {
            searchResults = emptyList()
            searchTotal = 0
            searchRan = false
            searchDone = false
            return
        }
        searchLoading = true
        try {
            if (bumpEpoch) { searchResults = emptyList(); searchDone = false }
            // Relecture (après un marquage) : on redemande exactement la fenêtre déjà affichée,
            // pour ne pas perdre la position. Nouvelle recherche : première page seulement.
            val limit = if (bumpEpoch) SEARCH_PAGE else maxOf(SEARCH_PAGE, searchResults.size)
            // Le total vient d'un COUNT sur le même prédicat (pas des lignes) : il suit l'œil
            // « non-lus » et se recalcule à chaque passe, sans toucher à la pagination.
            searchTotal = repo.searchCount(
                q, searchScope.feedId, searchScope.categoryId, searchWithBody,
                unreadOnly = searchUnreadOnly
            )
            val rows = repo.search(
                q, searchScope.feedId, searchScope.categoryId, searchWithBody,
                unreadOnly = searchUnreadOnly, limit = limit, offset = 0
            )
            // Une recherche plus récente a pris la place : celle-ci est périmée, ses résultats
            // ne doivent pas écraser ceux de la nouvelle.
            if (mine != searchGeneration) return
            searchResults = rows
            searchDone = rows.size < limit
            searchRan = true
            // Nouvelle recherche : la liste repart en haut. Une relecture (marquage groupé) garde
            // la position, l'utilisateur n'a pas relancé de recherche.
            if (bumpEpoch) searchEpoch++
        } finally {
            // Seul le drapeau de la recherche **courante** s'éteint : celui d'une recherche
            // annulée ne doit pas masquer le spinner de la suivante.
            if (mine == searchGeneration) searchLoading = false
        }
    }

    /** Œil de l'écran Recherche : ne montrer que les non-lus (relance la recherche en cours). */
    fun showOnlyUnread(on: Boolean) {
        if (searchUnreadOnly == on) return
        searchUnreadOnly = on
        viewModelScope.launch { prefs.set(Prefs.SEARCH_UNREAD_ONLY, on) }
        // Même recherche, autre filtre : l'annulation d'un marquage sur ces résultats reste
        // visible (les articles marqués lus sortent de la liste, c'est elle qui les ramène).
        if (searchRan) launchSearch { mine -> runSearchNow(mine, bumpEpoch = true) }
    }

    /** Croix du champ de recherche : vide la requête (et les résultats qui allaient avec). */
    fun clearSearch() {
        // Une recherche encore en vol ne doit pas reposer ses résultats sur un champ vidé.
        searchJob?.cancel()
        searchQuery = ""
        searchResults = emptyList()
        searchTotal = 0
        searchRan = false
        searchDone = false
    }

    /**
     * Ouvre la page Recherche sur les critères d'une règle et lance la recherche :
     * « Lancer la recherche » de la page Règles, et le retour d'une modification.
     */
    fun runRule(rule: Rule) {
        editingRule = null
        applyRuleSearch(rule)
    }

    /** Modification d'une règle : la page Recherche est paramétrée avec elle, prête à l'enregistrer. */
    fun beginRuleEdit(rule: Rule) {
        editingRule = rule
        applyRuleSearch(rule)
    }

    /** Création : la page Recherche garde sa requête courante, la règle part d'elle. */
    fun beginNewRule() { editingRule = null }

    fun cancelRuleEdit() { editingRule = null }

    fun saveRule(rule: Rule) {
        // La règle enregistrée reste celle qu'on modifie : rouvrir « Enregistrer » montre ses
        // options. Avant, `editingRule` retombait à null et le bouton ouvrait une règle **neuve**
        // aux options par défaut — on croyait que l'enregistrement n'avait rien gardé. « Annuler »
        // quitte la modification.
        editingRule = rule
        viewModelScope.launch {
            repo.saveRule(rule)
            // Application immédiate (surbrillance comprise) : la règle neuve se voit sans attendre
            // une synchronisation. `lastRunAt` est posé à sa création, rien n'est donc annoncé.
            runCatching { repo.applyRules() }
        }
    }

    fun deleteRule(id: String) {
        viewModelScope.launch {
            repo.deleteRule(id)
            if (editingRule?.id == id) editingRule = null
            runCatching { repo.applyRules() }
        }
    }

    fun setRuleActive(id: String, active: Boolean) {
        viewModelScope.launch {
            repo.setRuleActive(id, active)
            runCatching { repo.applyRules() }
        }
    }

    /** Ferme le bandeau d'une règle, ou tous quand [ruleId] est nul. */
    fun dismissRuleNotice(ruleId: String? = null) {
        val notices = repo.ruleNotice.value ?: return
        repo.ruleNotice.value = if (ruleId == null) null
        else notices.filterNot { it.rule.id == ruleId }.takeIf { it.isNotEmpty() }
    }

    private fun applyRuleSearch(rule: Rule) {
        // Même règle que `ruleSearchLabel` : le libellé de « tous les articles » suit la langue.
        val scopeLabel = if (rule.feedId == null && rule.categoryId == null) {
            repo.appCtx.appString(R.string.nav_all_articles)
        } else rule.scopeLabel
        prepareSearch(Scope(rule.feedId, rule.categoryId, scopeLabel))
        searchQuery = rule.query
        searchWithBody = rule.withBody
        runSearch()
    }

    /** Page suivante de résultats, au défilement en bas de l'écran Recherche. */
    fun loadMoreSearch() {
        // Le garde est posé **avant** `launchSearch` : sinon un second appel au bas de liste
        // annulerait la page en cours (et cette page serait perdue, l'offset n'ayant pas bougé).
        if (searchLoading || searchDone || !searchRan) return
        val q = searchQuery.trim()
        if (q.length < 2) return
        launchSearch { mine ->
            searchLoading = true
            try {
                val rows = repo.search(
                    q, searchScope.feedId, searchScope.categoryId, searchWithBody,
                    unreadOnly = searchUnreadOnly, limit = SEARCH_PAGE, offset = searchResults.size
                )
                // Une recherche plus récente a pris la place : cette page est périmée, elle ne
                // doit pas s'ajouter aux résultats de la nouvelle.
                if (mine != searchGeneration) return@launchSearch
                // Une synchronisation peut insérer un résultat en tête entre deux pages : l'offset
                // décale alors la tranche et répète une ligne déjà chargée. Le dédoublonnage évite
                // une clé en double dans la LazyColumn (plantage) ; un résultat sauté revient à la
                // page suivante.
                val known = searchResults.mapTo(HashSet()) { it.id }
                searchResults = searchResults + rows.filter { it.id !in known }
                searchDone = rows.size < SEARCH_PAGE
            } finally {
                // Seul le drapeau de la recherche **courante** s'éteint (voir `searchGeneration`).
                if (mine == searchGeneration) searchLoading = false
            }
        }
    }

    /**
     * Rejoue la recherche en cours après un changement d'état lu/non-lu : les lignes affichées
     * portent leur propre état, sans cette relecture elles garderaient l'ancien.
     */
    private fun reloadSearch() {
        if (searchRan) launchSearch { mine -> runSearchNow(mine, bumpEpoch = false) }
    }

    /**
     * « Marquer tous lus » sur les résultats affichés (écran Recherche), annulable comme les
     * autres marquages groupés : [offerUndo] avant l'écriture, [undoMarkRead] pour revenir.
     */
    fun markAllSearchRead() = viewModelScope.launch {
        // Toute la recherche, pas seulement les pages déjà chargées à l'écran.
        val q = searchQuery.trim()
        val ids = if (q.length < 2) emptyList() else repo.searchUnreadIds(
            q, searchScope.feedId, searchScope.categoryId, searchWithBody
        )
        if (ids.isEmpty()) return@launch
        offerUndo(ids, origin = "search")
        repo.markArticlesRead(ids)
        keep(ids)
        refresh()
        reloadSearch()
    }
    /**
     * Proposition d'annulation d'un marquage groupé (« tout marquer lu », menu appui long).
     *
     * Les identifiants sont soit portés en clair ([ids], petite opération ou liste déjà en
     * mémoire — recherche, doublons), soit **relus** au moment de l'annulation par le repère
     * [markedAt] posé sur `readAt` ([feedIds] en est le périmètre). Le second cas ne garde donc
     * aucune liste en mémoire pendant toute la session.
     */
    data class UndoOffer(
        val ids: List<String>,
        val label: String,
        val origin: String = "",
        val count: Int = ids.size,
        val markedAt: Long? = null,
        val feedIds: List<String> = emptyList()
    )
    var undoOffer by mutableStateOf<UndoOffer?>(null)
        private set
    /**
     * Pastille d'annulation en bas d'écran : elle, elle s'efface au bout de quelques secondes
     * (voir MainActivity). L'annulation elle-même ([undoOffer]) reste disponible tant qu'on
     * n'a pas quitté la page — via le bouton de la barre du haut.
     */
    var undoPillVisible by mutableStateOf(false)
        private set
    /** Propose l'annulation : vide = rien à annuler, pas de bouton. */
    fun offerUndo(ids: List<String>, origin: String = "") {
        // Les listes explicites au-delà de UNDO_MAX ne sont pas retenues : elles sont déjà en
        // mémoire pour l'opération, pas pour toute la session. Les marquages de masse passent par
        // `offerBulkUndo` (repère `readAt`), sans liste.
        undoOffer = if (ids.isEmpty() || ids.size > UNDO_MAX) null else UndoOffer(
            ids,
            if (ids.size == 1) repo.appCtx.appString(R.string.marked_read_one) else repo.appCtx.appString(R.string.marked_read_many, ids.size),
            origin
        )
        undoPillVisible = undoOffer != null
    }
    /** Annulation d'un marquage de masse : [markedAt] identifie les articles par leur `readAt`. */
    private fun offerBulkUndo(markedAt: Long, feedIds: List<String>, count: Int) {
        undoOffer = UndoOffer(
            ids = emptyList(),
            label = if (count == 1) repo.appCtx.appString(R.string.marked_read_one) else repo.appCtx.appString(R.string.marked_read_many, count),
            count = count,
            markedAt = markedAt,
            feedIds = feedIds
        )
        undoPillVisible = true
    }
    /** Efface la pastille (délai écoulé) sans abandonner l'annulation (voir `undoOffer`). */
    fun dismissUndoPill() {
        undoPillVisible = false
    }
    /** Abandonne l'annulation (changement de page, annulation consommée, autre marquage). */
    fun dismissUndo() {
        undoOffer = null
        undoPillVisible = false
    }
    /** Annule le marquage : les articles repassent en non-lus, ici et côté compte. */
    fun undoMarkRead() = viewModelScope.launch {
        val o = undoOffer ?: return@launch
        dismissUndo()
        val ids = o.markedAt?.let { repo.idsMarkedRead(it, o.feedIds) } ?: o.ids
        if (ids.isEmpty()) return@launch
        repo.markArticlesUnread(ids)
        keepIds.value = keepIds.value - ids.toSet()
        refresh()
        // Écran Doublons : les groupes rouverts doivent réapparaître dans la liste affichée.
        if (dupScanned) dups = repo.duplicateGroups()
        // Écran Recherche : les résultats affichés doivent retrouver leur état non lu.
        reloadSearch()
    }
    /** Travail stats en cours : une période choisie juste après une autre ne doit pas être écrasée. */
    private var statsJob: Job? = null
    fun loadStats(period: StatsPeriod = StatsPeriod.WEEK, year: Int = 0) {
        statsJob?.cancel()
        statsJob = viewModelScope.launch {
            val now = System.currentTimeMillis()
            val first = repo.firstReadingAt()
            val r = statsRange(period, year, now, first)
            statsYears = repo.statsYears()
            stats = repo.stats(r[0], r[1])
        }
    }
    /** Aucune analyse au démarrage de l'écran : le scan ne part que sur demande explicite. */
    var dupScanned by mutableStateOf(false)
    /**
     * L'écran Doublons est-il affiché ? Seul lui a besoin de recalculer `dups` quand un article
     * est marqué lu ; le faire à chaque lecture de liste coûterait une requête sur tous les
     * non-lus à chaque ligne.
     */
    var dupsActive by mutableStateOf(false)
    /** Version attendable : l'écran n'annonce « terminé » qu'une fois la liste posée. */
    suspend fun loadDupsNow() {
        dups = repo.duplicateGroups()
        dupScanned = true
    }
    fun loadAccount() = viewModelScope.launch {
        repo.accountService.migrateLegacy()
        accounts = repo.accountService.all()
        localFeeds = repo.localFeeds()
    }

    /** Marque comme lus tous les doublons sauf le plus récent de chaque groupe. */
    fun markAllDupsRead() = viewModelScope.launch {
        val ids = dups.flatMap { group -> group.drop(1).map { it.id } }
        if (ids.isEmpty()) return@launch
        // Même mécanique que « tout marquer lu » : l'annulation est proposée avant l'écriture,
        // sinon le marquage de masse de l'écran Doublons était le seul sans retour possible.
        // Origine « dedup » : l'écran n'affiche que *son* annulation, pas celle d'un marquage
        // fait ailleurs (elle resterait sinon proposée au-dessus des doublons).
        offerUndo(ids, origin = "dedup")
        // Un seul enqueueAll et une seule poussée paginée (repo.setRead, lui, repoussait la file
        // à chaque article : la file était vidée une fois par doublon).
        repo.markArticlesRead(ids)
        dups = repo.duplicateGroups()
        refreshNow()
    }

    // ----- Images -----
    /**
     * Actualisation des favicons en cours (bouton Réglages). Tourne dans le scope du
     * modèle, donc survit à la navigation : quitter l'écran n'interrompt plus le travail
     * (le scope d'écran précédent annulait tout en silence : bouton figé et jamais de toast).
     */
    var refreshingFavicons by mutableStateOf(false)
        private set
    /**
     * Actualise les favicons avec progression dans le bandeau (syncMsg) : l'indicateur
     * est allumé pour le mode persistant (étapes en direct, message final sans
     * fermeture/réouverture). Le travail vit dans le modèle et survit à la navigation.
     */
    fun refreshFavicons() = viewModelScope.launch {
        if (refreshingFavicons) return@launch
        if (!repo.isOnline()) { syncMsg = repo.appCtx.appString(R.string.sync_no_network_refresh); return@launch }
        refreshingFavicons = true
        lockSync()
        val n = try {
            syncMsg = repo.appCtx.appString(R.string.sync_refreshing_favicons)
            repo.refreshFavicons().also { refreshNow() }
        } finally {
            unlockSync()
            refreshingFavicons = false
        }
        syncMsg = if (n < 0) repo.appCtx.appString(R.string.sync_images_disabled)
        else repo.appCtx.appString(R.string.sync_favicons_done, n)
    }

    // ----- Favoris -----
    fun setFavSet(set: String) = viewModelScope.launch { resetStreamPages(); prefs.set(Prefs.STARRED_SCOPE, set) }

    // ----- Comptes -----
    /**
     * Connecte le compte Instapaper : les identifiants sont validés par `/api/authenticate`
     * avant d'être conservés (l'identifiant part en sauvegarde, jamais le mot de passe).
     *
     * La session web (dossiers + tags) est ouverte en arrière-plan dans la foulée, avec les
     * mêmes identifiants : en mode « choisir à chaque envoi », tout est prêt sans second bouton.
     */
    fun connectInstapaper(user: String, pass: String, done: (String, Boolean) -> Unit) = viewModelScope.launch {
        val u = user.trim()
        if (u.isBlank() || pass.isEmpty()) {
            done(repo.appCtx.appString(R.string.instapaper_credentials_required), false)
            return@launch
        }
        val res = try {
            com.pressia.data.remote.Instapaper.authenticate(u, pass)
        } catch (_: Exception) {
            com.pressia.data.remote.Instapaper.AuthResult.NetworkError
        }
        when (res) {
            com.pressia.data.remote.Instapaper.AuthResult.Ok -> {
                val sealed = runCatching { com.pressia.data.TokenVault.seal(pass) }.getOrNull()
                if (sealed == null) {
                    done(repo.appCtx.appString(R.string.connection_failed), false)
                    return@launch
                }
                prefs.set(Prefs.INSTAPAPER_USER, u)
                prefs.set(Prefs.INSTAPAPER_PASS, sealed)
                repo.accountService.clearExpired("instapaper")
                done(repo.appCtx.appString(R.string.instapaper_connected), true)
                // Session web en arrière-plan : silencieuse, le drapeau sert au mode « choose ».
                try {
                    withWebSession()
                } catch (_: Exception) { /* réessayée au premier envoi */ }
            }
            com.pressia.data.remote.Instapaper.AuthResult.NetworkError ->
                done(repo.appCtx.appString(R.string.connection_failed), false)
            com.pressia.data.remote.Instapaper.AuthResult.Refused ->
                done(repo.appCtx.appString(R.string.credentials_refused), false)
        }
    }

    /** Déconnecte Instapaper : identifiants, mot de passe et session web sont effacés. */
    fun disconnectInstapaper() = viewModelScope.launch {
        prefs.set(Prefs.INSTAPAPER_USER, "")
        prefs.set(Prefs.INSTAPAPER_PASS, "")
        repo.accountService.clearExpired("instapaper")
        repo.accountService.clearExpired("instapaper_web")
        try {
            com.pressia.data.remote.InstapaperWeb.logout()
        } catch (_: Exception) { /* cookies déjà partis */ }
    }

    /**
     * Envoie un article vers Instapaper (Simple API `/api/add`). Le titre affiché est nettoyé
     * comme dans les listes ; sans compte connecté, le message renvoie vers l'écran Comptes.
     */
    fun sendToInstapaper(article: ArticleEntity, done: (String) -> Unit) = viewModelScope.launch {
        val user = prefs.flow(Prefs.INSTAPAPER_USER, "").first()
        val pass = com.pressia.data.TokenVault.reveal(prefs.flow(Prefs.INSTAPAPER_PASS, "").first()).orEmpty()
        if (user.isBlank() || pass.isEmpty()) {
            done(repo.appCtx.appString(R.string.instapaper_not_connected))
            return@launch
        }
        val url = article.url
        if (url.isBlank()) {
            done(repo.appCtx.appString(R.string.no_link))
            return@launch
        }
        val title = com.pressia.data.remote.cleanTitle(article.title).ifBlank { repo.appCtx.appString(R.string.untitled) }
        val res = com.pressia.data.remote.Instapaper.add(user, pass, url, title)
        // Mot de passe refusé = session expirée : l'écran Comptes le signale avec réinvite.
        if (res == com.pressia.data.remote.Instapaper.AddResult.InvalidCredentials) repo.accountService.markExpired("instapaper")
        else if (res == com.pressia.data.remote.Instapaper.AddResult.Ok) repo.accountService.clearExpired("instapaper")
        done(
            when (res) {
                com.pressia.data.remote.Instapaper.AddResult.Ok ->
                    repo.appCtx.appString(R.string.sent_instapaper)
                com.pressia.data.remote.Instapaper.AddResult.BadRequest ->
                    repo.appCtx.appString(R.string.instapaper_refused)
                com.pressia.data.remote.Instapaper.AddResult.InvalidCredentials ->
                    repo.appCtx.appString(R.string.instapaper_reauth)
                com.pressia.data.remote.Instapaper.AddResult.ServerError ->
                    repo.appCtx.appString(R.string.instapaper_unavailable)
                com.pressia.data.remote.Instapaper.AddResult.NetworkError ->
                    repo.appCtx.appString(R.string.send_impossible)
            }
        )
    }

    /** Mémorise le mode d'envoi Instapaper : "direct" (sans dossier ni tag) ou "choose" (à chaque fois). */
    fun setInstapaperMode(mode: String) = viewModelScope.launch {
        prefs.set(Prefs.INSTAPAPER_MODE, if (mode == "choose") "choose" else "direct")
    }

    /**
     * Point d'entrée unique des boutons / swipes Instapaper : envoi direct en mode « direct »,
     * ouverture du dialogue dossier + tags en mode « choose » ([instapaperPickerFor]).
     */
    fun sendOrAskInstapaper(article: ArticleEntity, done: (String) -> Unit) {
        if (instapaperMode.value == "choose") instapaperPickerFor = article
        else sendToInstapaper(article, done)
    }

    /** Ferme le dialogue dossier + tags sans envoyer. */
    fun cancelInstapaperPicker() { instapaperPickerFor = null }

    /**
     * Session web Instapaper utilisable : vérifie `user_session`, sinon tente une reconnexion
     * silencieuse avec les identifiants du compte simple. Le drapeau est recalé à chaque appel.
     *
     * Seul un refus net lève l'alerte « session expirée » : une panne réseau ou l'absence
     * d'identifiants n'ont rien à reconnecter et restent silencieuses.
     */
    suspend fun withWebSession(): Boolean {
        if (com.pressia.data.remote.InstapaperWeb.session() != null) {
            repo.accountService.clearExpired("instapaper")
            repo.accountService.clearExpired("instapaper_web")
            return true
        }
        val user = prefs.data.first()[Prefs.INSTAPAPER_USER].orEmpty()
        val pass = com.pressia.data.TokenVault.reveal(prefs.data.first()[Prefs.INSTAPAPER_PASS]).orEmpty()
        if (user.isBlank() || pass.isEmpty()) return false
        // `login` lève en cas de panne réseau (pas d'alerte) et renvoie faux si refusé.
        val ok = try {
            com.pressia.data.remote.InstapaperWeb.login(user, pass)
        } catch (_: Exception) {
            return false
        }
        // Refus net avec les identifiants mémorisés : c'est le mot de passe stocké qui est
        // mauvais, donc l'alerte visible du compte (« instapaper ») est levée.
        if (ok) {
            repo.accountService.clearExpired("instapaper")
            repo.accountService.clearExpired("instapaper_web")
        } else {
            repo.accountService.markExpired("instapaper")
        }
        return ok
    }

    /** Dossiers du compte Instapaper (liste d'accueil exclue : c'est le choix « Accueil »). */
    suspend fun instapaperFolders(): List<com.pressia.data.remote.InstapaperWeb.Folder> {
        val s = try {
            com.pressia.data.remote.InstapaperWeb.session()
        } catch (_: Exception) { null }
        if (s != null) return s.folders
        if (!withWebSession()) return emptyList()
        return try {
            com.pressia.data.remote.InstapaperWeb.session()?.folders.orEmpty()
        } catch (_: Exception) { emptyList() }
    }

    /** Tags du compte, les plus utilisés d'abord. */
    suspend fun instapaperTags(): List<com.pressia.data.remote.InstapaperWeb.Tag> {
        val s = try {
            com.pressia.data.remote.InstapaperWeb.session()
        } catch (_: Exception) { null }
        if (s != null) return s.tags
        if (!withWebSession()) return emptyList()
        return try {
            com.pressia.data.remote.InstapaperWeb.session()?.tags.orEmpty()
        } catch (_: Exception) { emptyList() }
    }

    /** Crée un dossier Instapaper, null si refusé (titre déjà pris). */
    suspend fun createInstapaperFolder(title: String): com.pressia.data.remote.InstapaperWeb.Folder? {
        if (title.isBlank()) return null
        val s = try {
            com.pressia.data.remote.InstapaperWeb.session()
        } catch (_: Exception) { null }
        val sess = s ?: if (!withWebSession()) return null else try {
            com.pressia.data.remote.InstapaperWeb.session()
        } catch (_: Exception) { null }
        val key = com.pressia.data.remote.InstapaperWeb.formKey(
            com.pressia.data.remote.InstapaperWeb.cookieHeader(), sess?.formKey
        )
        return try {
            com.pressia.data.remote.InstapaperWeb.createFolder(title.trim(), key)
        } catch (_: Exception) { null }
    }

    /**
     * Envoie un article vers Instapaper web : enregistrement (`post_v6`, comme l'extension),
     * puis rangement dans le dossier et pose des tags. Sans session, le message renvoie vers
     * l'écran Comptes.
     */
    fun sendToInstapaperTarget(article: ArticleEntity, folderId: Long?, tags: List<String>, done: (String) -> Unit) = viewModelScope.launch {
        instapaperPickerFor = null
        val url = article.url
        if (url.isBlank()) {
            done(repo.appCtx.appString(R.string.no_link))
            return@launch
        }
        val title = com.pressia.data.remote.cleanTitle(article.title).ifBlank { repo.appCtx.appString(R.string.untitled) }
        suspend fun attempt(): String {
            val (res, saved) = try {
                com.pressia.data.remote.InstapaperWeb.save(url, title)
            } catch (_: Exception) {
                Pair(com.pressia.data.remote.InstapaperWeb.SendResult.NetworkError, null)
            }
            return when (res) {
                com.pressia.data.remote.InstapaperWeb.SendResult.Ok -> {
                    val id = saved!!.bookmarkId
                    // Le rangement et les tags peuvent échouer séparément : l'article est bien
                    // enregistré, mais annoncer « envoyé » tout court laissait croire que le
                    // dossier et les tags étaient posés alors que le service avait répondu non.
                    val moved = if (folderId != null && folderId != 0L) {
                        runCatching { com.pressia.data.remote.InstapaperWeb.move(id, folderId) }
                            .getOrDefault(false)
                    } else true
                    val tagged = if (tags.isEmpty()) true else runCatching {
                        val sess = try {
                            com.pressia.data.remote.InstapaperWeb.session()
                        } catch (_: Exception) { null }
                        // La pose des tags demande la clé anti-CSRF (cookie `form_key` ou session).
                        val key = com.pressia.data.remote.InstapaperWeb.formKey(
                            com.pressia.data.remote.InstapaperWeb.cookieHeader(), sess?.formKey
                        )
                        com.pressia.data.remote.InstapaperWeb.addTags(id, tags, key)
                    }.getOrDefault(false)
                    when {
                        moved && tagged -> repo.appCtx.appString(R.string.sent_instapaper)
                        !moved && !tagged -> repo.appCtx.appString(R.string.sent_instapaper_nofolder_notags)
                        !moved -> repo.appCtx.appString(R.string.sent_instapaper_nofolder)
                        else -> repo.appCtx.appString(R.string.sent_instapaper_notags)
                    }
                }
                com.pressia.data.remote.InstapaperWeb.SendResult.Expired -> "EXPIRED"
                com.pressia.data.remote.InstapaperWeb.SendResult.Refused -> repo.appCtx.appString(R.string.instapaper_refused)
                com.pressia.data.remote.InstapaperWeb.SendResult.ServerError -> repo.appCtx.appString(R.string.instapaper_unavailable)
                com.pressia.data.remote.InstapaperWeb.SendResult.NetworkError -> repo.appCtx.appString(R.string.send_impossible)
            }
        }
        var msg = attempt()
        // Session expirée en cours de route : une reconnexion silencieuse puis un seul nouvel essai.
        if (msg == "EXPIRED") {
            msg = if (withWebSession()) attempt() else "EXPIRED"
            if (msg == "EXPIRED") msg = repo.appCtx.appString(R.string.instapaper_reconnect)
        }
        done(msg)
    }
    /**
     * Connecte un compte et le rend actif, en un seul passage.
     *
     * La première synchronisation remonte l'historique depuis le plus récent
     * ([PressRepository.initialSync], bornes quota / fenêtre / plafond) : le récent est
     * inclus, pas de synchro préalable qui retéléchargerait les mêmes pages. L'application
     * reste utilisable pendant la passe (listes réactives + un seul récit au bandeau), avec
     * un seul message final. Une synchro manuelle entre-temps est refusée (« déjà en
     * cours »), comme pendant une synchro normale.
     *
     * Un seul approvisionnement à la fois : une reconnexion rapide annule le précédent.
     */
    private var backfillJob: Job? = null

    /**
     * Fenêtre pendant laquelle une reconnexion se contente d'une **synchro normale** plutôt que
     * de la synchronisation d'historique d'une première connexion : un mois.
     */
    private val reconnectFullHistoryMs = 30L * 24 * 60 * 60 * 1000

    /**
     * Dernière synchronisation réussie de cet appareil date-t-elle de moins d'un mois ?
     *
     * `LAST_SYNC_AT` n'est écrit que sur une synchro menée à son terme (voir `syncPipeline`) :
     * c'est le repère de fraîcheur de la base locale. Il est global à l'application, pas par
     * compte — suffisant ici : la reconnexion retrouve les articles déjà en base, et le
     * réapprovisionnement de la synchro normale couvre les flux en retard.
     */
    private suspend fun lastSyncIsRecent(): Boolean {
        val last = repo.prefs.flow(Prefs.LAST_SYNC_AT, 0L).first()
        return last > 0L && System.currentTimeMillis() - last < reconnectFullHistoryMs
    }

    /**
     * Enregistre un compte connecté et lance sa première synchronisation.
     *
     * [refreshToken] est le jeton de renouvellement OAuth : il accompagne le compte dans le
     * registre et lui permet de renouveler son jeton d'accès expiré sans refaire la
     * connexion.
     *
     * Une **reconnexion** (même compte, nouveau jeton : `AccountStore.refreshToken` conserve
     * l'identifiant) dont la dernière synchro réussie a moins d'un mois ne repart pas de zéro :
     * la synchro normale suffit, l'historique est déjà en base. Sans ce garde-fou, chaque
     * reconnexion rejouait le long approvisionnement d'une première connexion. Un compte
     * inconnu, ou resté plus d'un mois sans synchro (base peut-être vidée, quotas, fenêtre
     * d'historique), reprend la synchronisation d'historique complète.
     */
    fun connectAccount(service: String, token: String, name: String = "", refreshToken: String = "") {
        backfillJob?.cancel()
        backfillJob = viewModelScope.launch {
            // Identité des comptes déjà connus, relevée AVANT l'enregistrement : une
            // reconnexion conserve l'identifiant du compte, un compte neuf en reçoit un autre.
            val known = repo.accountService.all().mapTo(HashSet()) { it.id }
            val connected = try {
                repo.accountService.add(service, token, name, refreshToken)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                syncMsg = repo.appCtx.appString(R.string.connection_failed)
                return@launch
            }
            val reconnected = connected.id in known
            refreshNow()
            // La passe en cours a été lancée avec l'ancien jeton : elle est condamnée.
            // L'arrêter évite deux synchros visibles en même temps, et l'attente du verrou
            // qu'elle tient encore.
            syncJob?.cancel()
            syncJob?.join()
            lockSync()
            try {
                syncMsg = try {
                    if (!repo.isOnline()) repo.appCtx.appString(R.string.sync_no_network)
                    // Verrou partagé : une passe concurrente (lancement, worker) ne doit pas
                    // tourner en même temps que celle de la reconnexion.
                    else if (reconnected && lastSyncIsRecent()) finishSync(repo.withSyncLock { repo.syncPipeline() })
                    else finishSync(repo.initialSync(connected.id))
                } catch (e: CancellationException) {
                    // Déconnexion pendant la passe : ne pas annoncer d'échec, juste s'arrêter.
                    throw e
                } catch (e: Exception) {
                    failSync()
                }
            } finally {
                unlockSync()
                refreshNow()
            }
        }
    }
    /**
     * Connexion d'un serveur FreshRSS : identifiant et mot de passe, puis le jeton du compte
     * (adresse du serveur + jeton d'accès, voir [com.pressia.data.remote.FreshRss]) est
     * enregistré comme celui d'un agrégateur, avec sa première synchronisation.
     *
     * `onDone` reçoit le message d'échec, ou null quand le compte est connecté.
     */
    fun connectFreshRss(server: String, user: String, password: String, onDone: (String?) -> Unit) =
        viewModelScope.launch {
            val res = com.pressia.data.remote.FreshRss.login(server, user, password)
            if (res == null) {
                onDone(repo.appCtx.appString(R.string.freshrss_connection_error))
                return@launch
            }
            connectAccount("freshrss", res.token, res.label)
            onDone(null)
        }

    /** Connexion à un serveur Miniflux (identifiant + mot de passe, ou clé d'API en mot de passe). */
    fun connectMiniflux(server: String, user: String, password: String, onDone: (String?) -> Unit) =
        viewModelScope.launch {
            val res = com.pressia.data.remote.Miniflux.login(server, user, password)
            if (res == null) {
                onDone(repo.appCtx.appString(R.string.miniflux_connection_error))
                return@launch
            }
            connectAccount("miniflux", res.token, res.label)
            onDone(null)
        }

    /** Connexion à NewsBlur (identifiant et mot de passe, session par cookie). */
    fun connectNewsBlur(user: String, password: String, onDone: (String?) -> Unit) =
        viewModelScope.launch {
            val res = com.pressia.data.remote.NewsBlur.login(user, password)
            if (res == null) {
                onDone(repo.appCtx.appString(R.string.newsblur_connection_error))
                return@launch
            }
            connectAccount("newsblur", res.token, res.label)
            onDone(null)
        }

    fun disconnectAccount(
        acc: com.pressia.data.CloudAccount,
        onDone: (Boolean) -> Unit = {}
    ) = viewModelScope.launch {
        // Stoppe tout travail en cours (synchro, approvisionnement) puis supprime sous verrou :
        // sinon leurs écritures resurrectent des articles après le ménage — compteur, listes
        // et favoris fantômes. L'attente est bornée : l'annulation débloque vite le verrou.
        backfillJob?.cancel()
        backfillJob?.join()
        syncJob?.cancel()
        // L'annulation ne suffit pas : la passe peut être entre deux écritures. Sans attendre sa
        // fin, la déconnexion supprimait le compte pendant qu'elle réinscrivait ses articles.
        syncJob?.join()
        try {
            repo.withSyncLock { repo.deleteAccount(acc.id) }
            // La session WebView du service n'est plus utilisable après la déconnexion : on
            // l'oublie aussi, sinon les cookies/localStorage survivent au compte (et aux backups).
            when (acc.service) {
                "feedly" -> clearFeedlyWebSession()
                "inoreader" -> clearInoreaderWebSession()
            }
            refreshNow()
            onDone(true)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            syncMsg = repo.appCtx.appString(R.string.account_disconnect_failed)
            refreshNow()
            onDone(false)
        }
    }
}
