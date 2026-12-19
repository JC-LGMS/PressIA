// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.data.local

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ds by preferencesDataStore(
    name = "pressia",
    // Un fichier tronqué ferait lever chaque lecture au démarrage : l'application ne
    // démarrerait plus, et « effacer les données » serait la seule sortie. On le remplace par
    // des préférences vides ; la copie automatique restaure comptes et favoris au lancement.
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

/** Entrée de préférence typée : permet la sauvegarde / restauration par nom. */
sealed class PrefEntry(val name: String) {
    class Bool(name: String, val key: Preferences.Key<Boolean>) : PrefEntry(name)
    class IntPref(name: String, val key: Preferences.Key<Int>) : PrefEntry(name)
    class LongPref(name: String, val key: Preferences.Key<Long>) : PrefEntry(name)
    class Str(name: String, val key: Preferences.Key<String>) : PrefEntry(name)
}

/** Réglages PressIA (miroir des prefs de Press + ajouts). */
class Prefs(private val ctx: Context) {
    companion object {
        val PROVIDER = stringPreferencesKey("provider") // repli historique : 1er compte du registre
        val TOKEN = stringPreferencesKey("token")

        /**
         * Comptes externes connectés, sérialisés en JSON ([AccountStore.encode]). Plusieurs comptes
         * du même service sont acceptés : chacun a son propre jeton, ses propres dossiers et ses
         * propres abonnements. Tous sont synchronisés ; il n'y a plus de « compte actif ».
         */
        val ACCOUNTS = stringPreferencesKey("accounts")
        val THEME = stringPreferencesKey("theme") // "system"|"light"|"dark"|"amoled" (legacy, remplacé par APPEARANCE/NIGHT_THEME)
        /** Apparence choisie dans le drawer : "auto" | "light" (jour) | "night" (nuit). */
        val APPEARANCE = stringPreferencesKey("appearance")
        /** Thème appliqué quand l'apparence est « nuit » : "dark" (sombre) | "amoled". */
        val NIGHT_THEME = stringPreferencesKey("night_theme")
        /**
         * Seuil de luminosité du mode automatique, en lux : à cette valeur **ou moins**, l'écran
         * passe en thème sombre (capteur de lumière). 1 lux par défaut.
         */
        val LIGHT_THRESHOLD = intPreferencesKey("light_threshold")
        /**
         * Délai de bascule du mode automatique, en secondes : la lumière doit rester du même côté
         * du seuil pendant ce temps. 3 s par défaut (voir [LIGHT_DELAY_DEFAULT]).
         */
        val LIGHT_DELAY = intPreferencesKey("light_delay")
        /** Délai de bascule du mode automatique par défaut, en secondes. */
        const val LIGHT_DELAY_DEFAULT = 3
        val ACCENT = stringPreferencesKey("accent") // "red"|"blue"|"green"|"violet"|"orange"|"pink"|"teal"
        val BG = stringPreferencesKey("background") // "default"|"white"|"black"|"sepia"|"grey"|"night"
        /**
         * Barre d'état (haut) : "auto" (noir quand le téléphone a des boutons de navigation en
         * bas, couleur de fond de l'application en navigation par geste), "black" ou "app".
         */
        val STATUS_BAR = stringPreferencesKey("status_bar")
        const val STATUS_BAR_AUTO = "auto"
        /**
         * Journal de synchronisation des 48 dernières heures (JSON, voir `data/SyncLog.kt`) : état
         * de l'appareil, comme `last_sync_at`, jamais exporté.
         */
        val SYNC_LOG = stringPreferencesKey("sync_log")
        /**
         * Configuration des widgets d'écran (JSON, voir `data/WidgetConfig.kt`) : l'apparence et
         * le périmètre voyagent dans la section « options » de la sauvegarde (les identifiants
         * de widgets restent ceux de l'appareil).
         */
        val WIDGET_CONFIGS = stringPreferencesKey("widget_configs")
        /** Règles de recherche automatique (JSON, voir `data/Rules.kt`) : section « Règles » de
         *  la sauvegarde, hors des options (choix indépendant). */
        val RULES = stringPreferencesKey("rules")
        val VIEW_MODE = stringPreferencesKey("view_mode") // "list"|"card"|"magazine"|"compact"
        /** Titre des articles sur 3 lignes dans la vue compacte (2 par défaut). */
        val COMPACT_THREE_LINES = booleanPreferencesKey("compact_three_lines")
        val FONT_SIZE = intPreferencesKey("font_size") // corps du texte article, sp 12..24
        val TITLE_FONT_SIZE = intPreferencesKey("title_font_size") // titres de liste, sp 12..24
        val ARTICLE_TITLE_SIZE = intPreferencesKey("article_title_size") // titre écran article, sp 12..28
        val DATE_FONT_SIZE = intPreferencesKey("date_font_size") // dates de liste, sp 10..16
        val TRAILING_ACTION = stringPreferencesKey("trailing_action") // "star"|"read"|"share"|"instapaper"|"none"
        /**
         * Icônes d'action de l'écran article, dans l'ordre d'affichage : identifiants séparés par
         * des virgules parmi "star"|"read"|"share"|"instapaper". Défaut : favoris, lu/non-lu, partage.
         */
        val ARTICLE_ACTIONS = stringPreferencesKey("article_actions")        /** Glissement d'un article vers la gauche : "star"|"read"|"share"|"instapaper"|"none". */
        /** Bouton « écouter l'article » (synthèse vocale du système) sur l'écran article. */
        val ARTICLE_SPEECH = booleanPreferencesKey("article_speech")
        /** Vitesse de la lecture vocale, en pourcentage (100 = 1×), mémorisée entre les articles. */
        val SPEECH_SPEED = intPreferencesKey("speech_speed")
        /** Voix de la lecture (nom de `TextToSpeech.getVoices`) ; vide = voix automatique. */
        val SPEECH_VOICE = stringPreferencesKey("speech_voice")
        /** Hauteur de la voix de lecture, en pourcentage (100 = normale). */
        val SPEECH_PITCH = intPreferencesKey("speech_pitch")
        /** Passer à l'article suivant (plus ancien) à la fin de la lecture, décoché par défaut. */
        val SPEECH_AUTO_NEXT = booleanPreferencesKey("speech_auto_next")
        val SWIPE_ACTION = stringPreferencesKey("swipe_action")
        /** Glissement d'un article vers la droite : mêmes options, défaut "read". */
        val SWIPE_RIGHT_ACTION = stringPreferencesKey("swipe_right_action")
        val HOME_SCREEN = stringPreferencesKey("home_screen") // "stream"|"subs"
        /** Ouverture d'un article : "internal" (vue dans PressIA) | "external" (navigateur). */
        val OPEN_MODE = stringPreferencesKey("open_mode")
        /**
         * Dossiers fusionnés entre comptes : vrai = un seul dossier par nom commun à tous les
         * comptes, faux = un dossier par compte (le nom du compte est ajouté).
         */
        val MERGE_FOLDERS = booleanPreferencesKey("merge_folders")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only")
        val MAX_ITEMS = intPreferencesKey("max_items") // taille max cache par flux
        /**
         * Mois calendaires d'historique (0 = sans limite de temps) : fenêtre remontée à la
         * connexion d'un compte **et** rétention des articles déjà en base — les plus vieux
         * que la fenêtre sont supprimés à chaque synchronisation, favoris et « Read later »
         * exceptés. Le quota par flux ([MAX_ITEMS]) reste un second garde-fou.
         */
        val HISTORY_MONTHS = intPreferencesKey("history_months")
        val IMAGES_OFFLINE = booleanPreferencesKey("images_offline")
        val SYNC_INTERVAL_MIN = intPreferencesKey("sync_interval_min") // 0 = manuel
        /** Fréquence de synchronisation par défaut, en minutes (fenêtre anti-doublon au lancement). */
        const val SYNC_INTERVAL_DEFAULT = 10
        /** Historique remonté par défaut, en mois calendaires (voir [HISTORY_MONTHS]) :
         * 1 mois, aligné sur la fenêtre au-delà de laquelle Feedly passe en lu (~31 j). */
        const val HISTORY_MONTHS_DEFAULT = 1
        /** Double-tap par défaut dans un article : Readability (voir [DOUBLE_TAP_ACTION]). */
        const val DOUBLE_TAP_DEFAULT = "readability"
        /** Balayage gauche par défaut dans un article : article plus ancien. */
        const val ARTICLE_SWIPE_LEFT_DEFAULT = "older"
        /** Balayage droit par défaut dans un article : article plus récent. */
        const val ARTICLE_SWIPE_RIGHT_DEFAULT = "newer"
        /** Balayage vers le haut (bas de l'article atteint) par défaut : article plus ancien. */
        const val ARTICLE_SWIPE_UP_DEFAULT = "older"
        /** Balayage vers le bas (haut de l'article atteint) par défaut : article plus récent. */
        const val ARTICLE_SWIPE_DOWN_DEFAULT = "newer"
        /**
         * Source des favicons : agrégateur (service Google, défaut) ou sites eux-mêmes
         * (`/favicon.ico`, en direct). L'icône fournie par le compte reste prioritaire
         * dans les deux cas.
         */
        val FAVICON_SOURCE = stringPreferencesKey("favicon_source")
        /**
         * Choix d'œil posés par périmètre (JSON `{clé: bool}`) : chaque flux rouvre avec son
         * dernier choix, flux (`feed:<id>`), dossier (`cat:<id>`) ou global (`all`). Absent =
         * non-lus seuls. Une entrée par périmètre visité, chaînes minuscules : pas de
         * migration à écrire, un JSON abîmé repart simplement du défaut.
         */
        val UNREAD_ONLY_BY_FEED = stringPreferencesKey("unread_only_by_feed")

        /** Œil de l'écran Recherche, mémorisé comme celui des listes (défaut : tous les résultats). */
        val SEARCH_UNREAD_ONLY = booleanPreferencesKey("search_unread_only")

        /** Synchronisation automatique au lancement de l'application. */
        val SYNC_ON_LAUNCH = booleanPreferencesKey("sync_on_launch")
        /**
         * Synchronisation en arrière-plan (WorkManager) : intervalle en heures, 1..24 ;
         * 0 (défaut) = aucune passe quand l'application est fermée.
         */
        val BACKGROUND_SYNC_HOURS = intPreferencesKey("background_sync_hours")
        /**
         * Notification système des nouveaux articles reçus par la synchro de fond
         * (false par défaut : Android 13+ demande la permission à l'activation).
         */
        val BACKGROUND_SYNC_NOTIFY = booleanPreferencesKey("background_sync_notify")
        /**
         * Feedly marque lu tout non-lu de plus de 31 jours. Vrai (défaut) : la synchronisation
         * conserve l'état non lu local au-delà de ce délai ; faux : l'état du service s'applique
         * et ces articles passent en lu.
         */
        val FEEDLY_KEEP_UNREAD = booleanPreferencesKey("feedly_keep_unread")
        /**
         * Instant (ms) de la dernière synchronisation complète réussie. Sert de garde-fou au
         * réglage précédent : sans lui, chaque ouverture de l'application relançait une
         * synchronisation, y compris quand on ne fait qu'y jeter un œil.
         *
         * État **propre à cet appareil** : hors [ENTRIES] et dans `NON_EXPORTED_PREFS`
         * (voir `Backup.kt`). Une sauvegarde restaurée ailleurs ne doit pas y importer la date de
         * l'appareil d'origine, qui ferait sauter ou relancer une synchro sans rapport.
         */
        val LAST_SYNC_AT = longPreferencesKey("last_sync_at")
        /**
         * Instant (ms) de la dernière sauvegarde exportée dans un fichier. Affiché sur l'écran
         * « Sauvegarde/Restauration », 0 = aucune. Posé à chaque export réussi, jamais à
         * l'import (restaurer n'est pas sauvegarder) — sauf restauration d'une sauvegarde qui le
         * contenait.
         */
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val LAST_BACKUP_META = stringPreferencesKey("last_backup_meta")
        /**
         * Instant (ms) du dernier export **ou** import réussi, 0 = aucun. C'est le point de
         * comparaison du rappel de sauvegarde ([BACKUP_CHECKPOINT_HASH] dit ce que les réglages
         * valaient alors), distinct de [LAST_BACKUP_AT] qui ne date que les exports (la date
         * affichée sur l'écran Sauvegarde ne doit pas mentir sur une restauration).
         */
        val BACKUP_CHECKPOINT = longPreferencesKey("backup_checkpoint")
        /** Empreinte des réglages au dernier export/import (voir `backupFingerprint`). */
        val BACKUP_CHECKPOINT_HASH = stringPreferencesKey("backup_checkpoint_hash")
        /** Instant (ms) du dernier rappel de sauvegarde affiché : au plus un par mois. */
        val BACKUP_NUDGE_AT = longPreferencesKey("backup_nudge_at")
        /**
         * Borne basse des statistiques de lecture (ms, 0 = depuis toujours). Posée par
         * « Remettre les statistiques à zéro » (voir `PressRepository.resetStats`) : tout ce
         * qui précède est ignoré, y compris les compteurs dérivés des articles. Les traces
         * elles-mêmes ne disparaissent plus avec un flux supprimé — sans quoi supprimer un
         * compte remettait les statistiques à zéro.
         */
        val STATS_SINCE = longPreferencesKey("stats_since")
        /** Échelle des libellés du drawer, en pourcentage de la taille du thème (80..140). */
        val DRAWER_TEXT_SCALE = intPreferencesKey("drawer_text_scale")
        /** Échelle des libellés dossier / flux de l'écran Accueil, en pourcentage (70..140). */
        val HOME_TEXT_SCALE = intPreferencesKey("home_text_scale")
        /** Masquer les flux sans aucun article non lu sur l'écran Accueil. */
        val HIDE_EMPTY_SUBS = booleanPreferencesKey("hide_empty_subs")
        /** Identifiants de dossiers repliés, séparés par des virgules (état conservé). */
        val COLLAPSED_FOLDERS = stringPreferencesKey("collapsed_folders")
        /** Périmètre des favoris : "app" (étoiles PressIA) | "later" (Read later) | "all" (les deux). */
        val STARRED_SCOPE = stringPreferencesKey("starred_scope")
        val TAP_FAVICON_READ = booleanPreferencesKey("tap_favicon_read")
        /** Marque lu un article dès qu'il dépasse la fine ligne en haut d'une liste qui défile au doigt. */
        val READ_ON_SCROLL = booleanPreferencesKey("read_on_scroll")
        /**
         * Readability persistant : si vrai, le mode « article complet » épinglé par son icône
         * survit au retour à l'accueil et ne se coupe que manuellement. Faux (défaut) : revenir
         * à l'accueil désépingle, chaque article s'ouvre ensuite en extrait RSS.
         */
        val READABILITY_STICKY = booleanPreferencesKey("readability_sticky")
        /**
         * Double-tap sur un article ouvert : "readability" (défaut) | "star" | "read" |
         * "share" | "instapaper" | "none".
         */
        val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
        /** Balayage gauche dans un article : "older" (article plus ancien, défaut) | action | "none". */
        val ARTICLE_SWIPE_LEFT = stringPreferencesKey("article_swipe_left")
        /** Balayage droit dans un article : "newer" (article plus récent, défaut) | action | "none". */
        val ARTICLE_SWIPE_RIGHT = stringPreferencesKey("article_swipe_right")
        /** Balayage vers le haut dans un article (une fois le bas atteint) : "older" (défaut) | action | "none". */
        val ARTICLE_SWIPE_UP = stringPreferencesKey("article_swipe_up")
        /** Balayage vers le bas dans un article (une fois le haut atteint) : "newer" (défaut) | action | "none". */
        val ARTICLE_SWIPE_DOWN = stringPreferencesKey("article_swipe_down")

        val INOREADER_APP_ID = stringPreferencesKey("inoreader_app_id")
        val INOREADER_APP_KEY = stringPreferencesKey("inoreader_app_key")
        val FEEDLY_CLIENT_ID = stringPreferencesKey("feedly_client_id")
        val FEEDLY_CLIENT_SECRET = stringPreferencesKey("feedly_client_secret")
        /**
         * Derniers totaux de non-lus par compte (JSON `{id: total}`), pour sauter la
         * réconciliation quand rien n'a changé. Cache dérivé, volontairement hors de
         * [ENTRIES] : une restauration refait une réconciliation complète, sans danger.
         */
        val RECONCILE_TOTALS = stringPreferencesKey("reconcile_totals")
        /**
         * Repère de réconciliation par delta, par compte (JSON `{id: timestamp ms}`) : date
         * des derniers événements de lecture appliqués (`markers/reads` chez Feedly). Sans
         * repère, la réconciliation énumère les non-lus (premier passage, ou fournisseur
         * qui n'expose pas de delta). Cache dérivé comme ci-dessus, hors sauvegarde : une
         * restauration doit refaire une passe complète.
         */
        val RECONCILE_MARKS = stringPreferencesKey("reconcile_marks")
        /**
         * Date de la dernière réconciliation **complète** par compte (JSON `{id: ms}`) : le
         * delta ne voit pas tout (un « garder non lu » posé sur une entrée n'apparaît pas
         * dans les événements de Feedly, vérifié en direct), d'où un contrôle complet
         * périodique qui corrige les états décalés. Cache dérivé, hors sauvegarde.
         */
        val RECONCILE_FULL_AT = stringPreferencesKey("reconcile_full_at")
        /**
         * Empreintes des tableaux « Read later » par compte (JSON `{id: sha256}`), pour sauter
         * l'import quand rien n'a changé. Cache dérivé comme ci-dessus, hors sauvegarde.
         */
        val READLATER_HASHES = stringPreferencesKey("readlater_hashes")
        /** Identifiant Instapaper (Simple API : le mot de passe est renvoyé à chaque appel). */
        val INSTAPAPER_USER = stringPreferencesKey("instapaper_user")
        /**
         * Mot de passe Instapaper, secret : chiffré au repos par `TokenVault` comme les jetons
         * des comptes, exporté seulement si l'utilisateur coche les jetons, et restauré seulement
         * dans ce cas (rescellé à l'arrivée).
         */
        val INSTAPAPER_PASS = stringPreferencesKey("instapaper_pass")
        /**
         * Envoi vers Instapaper : "direct" (API simple, sans dossier ni tag) ou "choose"
         * (dialogue dossier + tags à chaque envoi, via la session web du compte).
         */
        val INSTAPAPER_MODE = stringPreferencesKey("instapaper_mode")
        /**
         * Comptes à la session expirée (virgules, voir `encodeExpired`) : jeton révoqué côté
         * Feedly/Inoreader (401/403), identifiants Instapaper refusés. Posé à la détection,
         * retiré dès qu'un appel authentifié du compte réussit ou qu'il est reconnecté /
         * supprimé — jamais périmé, et auto-réparé par la prochaine synchronisation.
         */
        val EXPIRED_ACCOUNTS = stringPreferencesKey("expired_accounts")
        /**
         * Session web Instapaper active (dossiers + tags disponibles) : les cookies vivent dans la
         * WebView, ce drapeau ne fait que mémoriser le dernier état vérifié. À la moindre
         * expiration (401/403), une reconnexion silencieuse est tentée avec les identifiants
         * simples stockés, sinon l'utilisateur est renvoyé vers l'écran Comptes.
         */
        // (Plus de préférence : l'état de la session web vit dans les cookies de la WebView et
        // dans `EXPIRED_ACCOUNTS` — l'ancien drapeau `instapaper_web` n'était jamais relu.)

        /**
         * Identifiants d'articles mis en favori par une restauration de sauvegarde, rejoués à chaque
         * synchronisation. Indispensable : sur une installation vierge les articles n'existent pas encore
         * au moment de l'import, un simple UPDATE ne toucherait aucune ligne et les favoris seraient perdus.
         * Volontairement hors de [ENTRIES], et explicitement exclue de l'export : c'est un état
         * local d'attente, pas un réglage. La restaurer dans une sauvegarde n'aurait aucun sens.
         */
        val RESTORED_STARRED = stringPreferencesKey("restored_starred")

        /**
         * Identifiants d'articles lus des flux locaux, rejoués comme les favoris restaurés :
         * le lu/non-lu local n'existe nulle part ailleurs (ni serveur, ni export de contenu),
         * donc sans cette file une restauration rouvrirait tout. Lignes `feedId|articleId|readAt`,
         * le flux étant revérifié au rejeu (jamais de marquage vers un compte cloud).
         * Même statut que [RESTORED_STARRED] : hors [ENTRIES], jamais exporté.
         */
        val RESTORED_READ = stringPreferencesKey("restored_read")

        /**
         * Icônes de sites résolues (`feedId → URL lue dans le HTML`, voir `parseSiteIcon`) :
         * cache local de la source « en direct », re-résolu à chaque actualisation manuelle
         * des favicons. Même statut que [RESTORED_STARRED] : hors [ENTRIES], jamais exporté
         * (rouvrir un export sur un autre appareil re-résout, les icônes pouvant changer).
         */
        val FAVICON_RESOLVED = stringPreferencesKey("favicon_resolved")

        /**
         * Instant (ms) de la dernière passe de favicons menée à son terme (0 = jamais servie) :
         * avec [FAVICONS_FEEDS], c'est ce qui évite de relancer la passe à chaque
         * synchronisation — seules la première, un nouveau flux, un cache vidé et un
         * rafraîchissement mensuel la déclenchent (voir `faviconsDue`). Cache dérivé comme
         * [RECONCILE_TOTALS] : hors [ENTRIES], jamais exporté (une restauration refait la passe).
         */
        val FAVICONS_AT = longPreferencesKey("favicons_at")

        /**
         * Identifiants des abonnements couverts par la dernière passe de favicons
         * (voir [FAVICONS_AT]) : un flux absent de cette liste est un flux arrivé depuis, dont
         * l'icône n'a jamais été demandée. Même statut : hors [ENTRIES], jamais exporté.
         */
        val FAVICONS_FEEDS = stringPreferencesKey("favicons_feeds")

        /** Toutes les préférences, typées : sauvegarde / restauration par nom. */
        val ENTRIES: List<PrefEntry> = listOf(
            PrefEntry.Str("provider", PROVIDER), PrefEntry.Str("token", TOKEN),
            PrefEntry.Str("accounts", ACCOUNTS),
            PrefEntry.Str("theme", THEME), PrefEntry.Str("appearance", APPEARANCE),
            PrefEntry.Str("night_theme", NIGHT_THEME),
            PrefEntry.IntPref("light_threshold", LIGHT_THRESHOLD),
            PrefEntry.IntPref("light_delay", LIGHT_DELAY),
            PrefEntry.Str("accent", ACCENT),
            PrefEntry.Str("background", BG), PrefEntry.Str("status_bar", STATUS_BAR),
            PrefEntry.Str("view_mode", VIEW_MODE),
            PrefEntry.Bool("compact_three_lines", COMPACT_THREE_LINES),
            PrefEntry.IntPref("font_size", FONT_SIZE), PrefEntry.IntPref("title_font_size", TITLE_FONT_SIZE),
            PrefEntry.IntPref("article_title_size", ARTICLE_TITLE_SIZE), PrefEntry.IntPref("date_font_size", DATE_FONT_SIZE),
            PrefEntry.Str("trailing_action", TRAILING_ACTION), PrefEntry.Str("article_actions", ARTICLE_ACTIONS), PrefEntry.Str("swipe_action", SWIPE_ACTION),
            PrefEntry.Bool("article_speech", ARTICLE_SPEECH),
            PrefEntry.IntPref("speech_speed", SPEECH_SPEED),
            PrefEntry.Str("speech_voice", SPEECH_VOICE),
            PrefEntry.IntPref("speech_pitch", SPEECH_PITCH),
            PrefEntry.Bool("speech_auto_next", SPEECH_AUTO_NEXT),
            PrefEntry.Str("swipe_right_action", SWIPE_RIGHT_ACTION),
            PrefEntry.Str("home_screen", HOME_SCREEN),
            PrefEntry.Bool("wifi_only", WIFI_ONLY),
            PrefEntry.Str("open_mode", OPEN_MODE), PrefEntry.Bool("merge_folders", MERGE_FOLDERS),
            PrefEntry.IntPref("max_items", MAX_ITEMS), PrefEntry.Bool("images_offline", IMAGES_OFFLINE),
            PrefEntry.IntPref("history_months", HISTORY_MONTHS),
            PrefEntry.Str("favicon_source", FAVICON_SOURCE),
            PrefEntry.IntPref("sync_interval_min", SYNC_INTERVAL_MIN),
            PrefEntry.Str("unread_only_by_feed", UNREAD_ONLY_BY_FEED),
            PrefEntry.Bool("search_unread_only", SEARCH_UNREAD_ONLY),
            PrefEntry.Bool("sync_on_launch", SYNC_ON_LAUNCH),
            PrefEntry.IntPref("background_sync_hours", BACKGROUND_SYNC_HOURS),
            PrefEntry.Bool("background_sync_notify", BACKGROUND_SYNC_NOTIFY),
            PrefEntry.Bool("feedly_keep_unread", FEEDLY_KEEP_UNREAD),
            PrefEntry.LongPref("last_backup_at", LAST_BACKUP_AT),
            PrefEntry.Str("last_backup_meta", LAST_BACKUP_META),
            PrefEntry.LongPref("stats_since", STATS_SINCE),
            PrefEntry.IntPref("drawer_text_scale", DRAWER_TEXT_SCALE),
            PrefEntry.IntPref("home_text_scale", HOME_TEXT_SCALE),
            PrefEntry.Bool("hide_empty_subs", HIDE_EMPTY_SUBS),
            PrefEntry.Str("collapsed_folders", COLLAPSED_FOLDERS), PrefEntry.Str("starred_scope", STARRED_SCOPE),
            PrefEntry.Bool("tap_favicon_read", TAP_FAVICON_READ),
            PrefEntry.Bool("read_on_scroll", READ_ON_SCROLL),
            PrefEntry.Bool("readability_sticky", READABILITY_STICKY),
            PrefEntry.Str("double_tap_action", DOUBLE_TAP_ACTION),
            PrefEntry.Str("article_swipe_left", ARTICLE_SWIPE_LEFT),
            PrefEntry.Str("article_swipe_right", ARTICLE_SWIPE_RIGHT),
            PrefEntry.Str("article_swipe_up", ARTICLE_SWIPE_UP),
            PrefEntry.Str("article_swipe_down", ARTICLE_SWIPE_DOWN),
            PrefEntry.Str("inoreader_app_id", INOREADER_APP_ID), PrefEntry.Str("inoreader_app_key", INOREADER_APP_KEY),
            PrefEntry.Str("feedly_client_id", FEEDLY_CLIENT_ID), PrefEntry.Str("feedly_client_secret", FEEDLY_CLIENT_SECRET),
            PrefEntry.Str("instapaper_user", INSTAPAPER_USER), PrefEntry.Str("instapaper_pass", INSTAPAPER_PASS),
            PrefEntry.Str("instapaper_mode", INSTAPAPER_MODE),
            PrefEntry.Str("widget_configs", WIDGET_CONFIGS)
        )
    }

    val data get() = ctx.ds.data
    suspend fun <T> set(key: Preferences.Key<T>, v: T) { ctx.ds.updateData { it.toMutablePreferences().apply { set(key, v) }.toPreferences() } }

    /**
     * Écrit plusieurs réglages en **une seule** mise à jour de DataStore (donc une écriture de
     * fichier et une émission, au lieu d'une par clé). Les clés sont typées : une faute de nom
     * ne peut pas passer.
     */
    suspend fun edit(block: (MutablePreferences) -> Unit) {
        ctx.ds.updateData { it.toMutablePreferences().apply(block).toPreferences() }
    }

    fun <T> flow(key: Preferences.Key<T>, def: T): Flow<T> = data.map { it[key] ?: def }

    /**
     * Écrit une préférence à partir de son nom et d'une valeur JSON, et renvoie `true` si
     * l'écriture a eu lieu.
     *
     * Un nom inconnu de [ENTRIES] ou un type incompatible renvoie `false` au lieu de lever :
     * une sauvegarde est un fichier extérieur, il ne doit jamais faire tomber la restauration
     * entière à cause d'une entrée aberrante. Les entiers sont acceptés pour une clé
     * [PrefEntry.LongPref] et réciproquement, l'ordre de grandeur n'ayant pas d'importance pour
     * un compteur.
     */
    /** Écrit une préférence à partir de son nom (une seule écriture) — voir [setAll]. */
    suspend fun setByName(name: String, value: Any): Boolean = setAll(mapOf(name to value)) == 1

    /**
     * Écrit plusieurs préférences en **une seule** mise à jour de DataStore : un import de
     * réglages (~50 clés) réécrivait sinon le fichier et émettait un nouvel instantané par clé.
     */
    suspend fun setAll(values: Map<String, Any>): Int {
        var n = 0
        ctx.ds.updateData { prefs ->
            val m = prefs.toMutablePreferences()
            n = 0
            values.forEach { (name, value) ->
                val e = ENTRIES.firstOrNull { it.name == name } ?: return@forEach
                if (putPref(m, e, value)) n++
            }
            m.toPreferences()
        }
        return n
    }

    private fun putPref(m: MutablePreferences, e: PrefEntry, value: Any): Boolean = when (e) {
        is PrefEntry.Bool -> (value as? Boolean)?.let { m[e.key] = it; true } ?: false
        is PrefEntry.IntPref -> (value as? Number)?.toInt()?.let { m[e.key] = it; true } ?: false
        is PrefEntry.LongPref -> (value as? Number)?.toLong()?.let { m[e.key] = it; true } ?: false
        is PrefEntry.Str -> (value as? String)?.let { m[e.key] = it; true } ?: false
    }
}