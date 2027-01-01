// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui
import androidx.compose.ui.res.stringResource

import com.pressia.R

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Un changement livré : sa date et son heure, son titre et, quand le commit en portait un, son
 * détail. L'heure ([time], `HH:mm`) est celle du commit : elle s'affiche sous la date et
 * départage deux changements du même jour.
 */
data class ChangelogItem(
    val date: String,
    val title: String,
    val detail: String? = null,
    val time: String? = null
) {
    fun titleIn(lang: String): String =
        changelogTranslation(changelogKey(date, time, title), lang)?.title ?: title

    fun detailIn(lang: String): String? =
        changelogTranslation(changelogKey(date, time, title), lang)?.detail ?: detail
}

/** Une version publiée et ses changements, du plus récent au plus ancien. */
data class ChangelogEntry(val version: String, val items: List<ChangelogItem>)

/**
 * Journal des modifications, du plus récent au plus ancien.
 *
 * **À tenir à jour** (voir AGENTS.md) : à chaque commit qui touche l'application, ajouter un
 * [ChangelogItem] en tête de l'entrée de la version courante, avec le titre et le corps du
 * message de commit. Le numéro de version, lui, avance tout seul au build suivant
 * (`version.properties`) ; c'est donc la version affichée par [ChangelogScreen] qu'il faut
 * reprendre dans l'entrée. L'historique d'avant le journal (208 commits) est dans
 * [changelogHistory], généré une fois depuis `git log` et à ne plus modifier — il n'est lu qu'à
 * l'ouverture de la page ([changelog] n'est pas une constante chargée au démarrage).
 */
fun changelog(): List<ChangelogEntry> = listOf(
    ChangelogEntry(
        "1.78",
        listOf(
            ChangelogItem(
                "2027-01-01",
                "Correctifs d'audit : défilement, recherche, sauvegarde et dates",
                "Corrections d'audit : le marquage au défilement ne marque plus sans défilement un article arrivé ou remis non lu ; le filtre « non-lus » de la recherche et des widgets de règle réaffiche favoris et « Read later » ; la sauvegarde restaure les `followers` des flux partagés ; la copie automatique n'est plus réécrite par le seul `lastRunAt` des règles et les règles sans action de masse n'énumèrent plus toute la base ; un registre de comptes momentanément illisible n'est plus écrasé ; supprimer le propriétaire d'un flux partagé garde la file du compte qui le reprend ; les liens et images relatifs d'un flux local sont résolus ; une entrée sans date reçoit la date de sa première synchronisation ; le widget antérieur à Android 12 ne lit plus sa configuration et ses articles en deux blocages ; quatre chaînes inutilisées sont retirées.",
                time = "22:34"
            )
        )
    ),
    ChangelogEntry(
        "1.77",
        listOf(
            ChangelogItem(
                "2026-12-19",
                "Correctifs d'audit : flux partagés, file et lecture",
                "- Flux partagé : lectures, étoiles et « tout marquer lu » partent vers chaque compte qui suit le flux (suivi mémorisé, compte d'origine par article) ; supprimer un compte garde les actions en attente du jumeau.\n- Marquages de masse : recherche, doublons et règles ne touchent plus favoris ni « Read later » ; « tout marquer lu » local reste une requête unique ; un compte expiré n'est plus appelé.\n- Synchro : la copie automatique suit l'ajout d'un flux, « Read later » ne retélécharge plus un service sans changement, et la création d'un dossier vide Feedly annule son déplacement si le retour échoue.\n- Interface : le lecteur YouTube n'expose plus son pont aux autres sites, le défilement groupe ses rafraîchissements, les images partagées ont un nom unique et le dialogue Instapaper ne demande qu'une session.\n- Tests : suivi des flux partagés, migration 12→13, opérations de dossiers et passe images.\n- Contrôles de l'audit : le retrait d'une étoile part vers tous les comptes du même service qui suivent le flux, la réconciliation lit les flux partagés suivis par le compte, un désabonnement partiel nettoie les abonnés et la file du compte retiré, vider le cache attend la fin d'une synchro et le dossier de partage ne garde qu'une image.",
                time = "09:12"
            )
        )
    ),
    ChangelogEntry(
        "1.76",
        listOf(
            ChangelogItem(
                "2026-12-19",
                "Marquer lu au défilement des listes",
                "Un nouveau réglage « Marquer lu au défilement » (Listes d'articles, coupé par défaut) passe en lu chaque article non lu qui dépasse un seuil situé à environ un article du haut lorsqu'on fait défiler une liste au doigt, favoris et « Read later » compris ; la vue magazine suit la même règle et rien n'est dessiné à l'écran. Les déplacements par les boutons haut/bas ne marquent rien, et l'état rejoint les comptes comme une lecture ordinaire.",
                time = "01:35"
            )
        )
    ),
    ChangelogEntry(
        "1.75",
        listOf(
            ChangelogItem(
                "2026-12-19",
                "Article : bouton Readability retiré, lien navigateur renforcé",
                "Le bouton Readability en bas de l'article est retiré ; le bouton « Ouvrir dans le navigateur » reçoit une bordure plus marquée et un texte semi-gras.",
                time = "00:31"
            ),
            ChangelogItem(
                "2026-12-18",
                "Accueil : marge à gauche des flux sans dossier",
                "Dans la page Accueil, les flux sans dossier reçoivent une marge à gauche de 10 dp.",
                time = "23:25"
            ),
            ChangelogItem(
                "2026-12-18",
                "Article : menu en haut à gauche et actions dans ⋮",
                "Dans un article ouvert, le raccourci du menu général passe en haut à gauche ; les icônes d'action configurées restent en haut à droite et les autres actions sont rangées dans un menu ⋮.",
                time = "23:18"
            ),
            ChangelogItem(
                "2026-12-18",
                "Réglages réorganisés en sommaire et barres compactes",
                "La page Réglages devient un sommaire de sept entrées (Général, Affichage, Listes d'articles, Dans un article, Lecture vocale, Hors-ligne & synchronisation, Stockage & favicons), chacune résumant sa valeur et ouvrant sa sous-page, et toutes ses barres adoptent la barre compacte des widgets.",
                time = "23:12"
            )
        )
    ),
    ChangelogEntry(
        "1.74",
        listOf(
            ChangelogItem(
                "2026-12-18",
                "Corrections d'audit : sessions web, sauvegarde et restauration",
                "Corrections des 13 premiers points de l'audit (le découpage de PressRepository, point 14, reste en analyse).\n\n" +
                    "- Sessions web : le profil WebView (cookies et localStorage Feedly/Inoreader) est exclu de la sauvegarde Google ; la déconnexion d'un compte efface les cookies du service (domaines compris) et le stockage des pages de connexion.\n" +
                    "- Comptes : suppression et OAuth ne plantent plus si le Keystore échoue ; le registre restant est scellé avant toute écriture et la déconnexion affiche un échec au lieu d'un faux succès.\n" +
                    "- Sauvegarde : import borné pour les réglages numériques (un `max_items` à 0 ne purge plus la bibliothèque), export avec jetons refusé si un secret chiffré est illisible, lus locaux restaurés dans une seule transaction.\n" +
                    "- Copie automatique : restauration sérialisée avec l'écriture (`ON_PAUSE`, workers de fond et widgets restaurent avant de synchroniser).\n" +
                    "- Vidéo : affiche de `<video>` résolue et filtrée http(s), décodée sous-échantillonnée (pas de bitmap pleine taille en mémoire).\n" +
                    "- Widgets : le bouton d'actualisation passe par un receiver non exporté et les erreurs de rendu sont isolées ; l'avancement de l'approvisionnement ne recule plus.\n" +
                    "- Réseau et OAuth : le cookie de session n'est plus envoyé lors d'une redirection vers un autre hôte, le cookie de domaine Inoreader est bien effacé, et un état OAuth consommé ne se rejoue plus.",
                time = "12:11"
            )
        )
    ),
    ChangelogEntry(
        "1.73",
        listOf(
            ChangelogItem(
                "2026-12-18",
                "Vidéo : lecture écran éteint, notification média complète et déverrouillage",
                "Lecture vidéo écran éteint : un service de premier plan `mediaPlayback` suit la lecture réelle des vidéos YouTube et des balises `<video>` et laisse le réseau disponible quand l'activité est arrêtée (sans lui Android coupe DNS et téléchargement, la vidéo s'arrêtait au bout du tampon), tandis qu'un verrou partiel garde le processeur éveillé. Sa notification est une carte média `MediaStyle` avec `MediaSessionCompat` — visible même sans `POST_NOTIFICATIONS` — qui affiche le titre de la vidéo, la chaîne, l'affiche et un bouton pause fonctionnel (le titre et le poster de l'article pour une `<video>` locale). Au réveil et au déverrouillage, la WebView reste visible tant que le lecteur est composé : YouTube ne se met plus en pause ; quitter l'application écran allumé le met toujours en pause, et le logo YouTube ouvre la page de lecture hors de la WebView.",
                time = "00:30"
            )
        )
    ),
    ChangelogEntry(
        "1.72",
        listOf(
            ChangelogItem(
                "2026-12-17",
                "Bouton descendre : l'arrêt compte les favoris et Read later",
                "Le bouton « descendre » des listes s'arrêtait au dernier non-lu en écartant les articles étoilés ou rangés dans « Read later » : il s'arrêtait donc au-dessus d'eux. Ils restent non lus après un marquage de masse, ils comptent désormais comme les autres et l'arrêt va jusqu'au dernier non-lu réel de la liste.",
                time = "23:33"
            )
        )
    ),
    ChangelogEntry(
        "1.71",
        listOf(
            ChangelogItem(
                "2026-12-17",
                "Lecture vidéo écran éteint et corrections d'audit",
                "Lecture vidéo écran éteint : le son continue écran éteint (verrou partiel libéré à la pause ou à la fin), le lecteur se met en pause quand on quitte l'application écran allumé, et le logo YouTube ouvre la page de lecture hors de la WebView ; corrections des 15 autres points de l'audit.\n\n" +
                    "- Réconciliation Feedly : un profil injoignable rend une énumération impossible et ne pose plus de repère ni de contrôle complet.\n" +
                    "- Read later : un contenu vide qui contredit des identifiants non vides ne vide plus le tableau, et supprimer un compte oublie son empreinte et ses caches de réconciliation.\n" +
                    "- Statistiques : une seule ligne par ouverture (mise à jour et insertion dans une transaction, sauvegarde unique après ON_STOP).\n" +
                    "- Marquage « tout lire » : un dossier mixte local + cloud marque les flux locaux directement et garde une ligne de masse par flux cloud.\n" +
                    "- Dossiers fusionnés : un renommage refusé rétablit l'ancien nom chez les comptes déjà renommés.\n" +
                    "- Affichage : dates, libellés et tri suivent la langue de l'application ; « Accueil » et « favori » sont traduits ; les bandeaux de règles s'ajoutent au lieu de s'écraser ; une passe de favicons refusée n'est plus retenue un mois.\n" +
                    "- Robustesse : un échec du Keystore refuse d'écrire des jetons en clair, les connexions Miniflux et NewsBlur lisent sous plafond, la configuration des widgets vérifie son fournisseur, le lint release est réactivé (avec formatage des chaînes corrigé) et 231 imports inutilisés sont retirés.",
                time = "23:17"
            )
        )
    ),
    ChangelogEntry(
        "1.70",
        listOf(
            ChangelogItem(
                "2026-12-17",
                "Flèche « descendre » : descente rapide et arrivée complète",
                "Sur une liste de plusieurs centaines d'articles, la flèche du bas attendait trois secondes et chargeait des pages inutiles avant de démarrer : la recherche d'un non-lu plus ancien comptait l'article déjà chargé le plus ancien comme « plus ancien ». Elle ne demande plus de page que lorsqu'il en manque vraiment, et la descente animée est bornée dans le temps comme la remontée, au lieu d'utiliser `animateScrollToItem` sur de longues listes.",
                time = "14:14"
            )
        )
    ),
    ChangelogEntry(
        "1.69",
        listOf(
            ChangelogItem(
                "2026-12-17",
                "Corrections d'audit : comptes, file montante, sauvegarde et affichage",
                "Corrections des 14 points de l'audit.\n\n" +
                    "- Flux et dossiers d'une ancienne base (propriétaire écrit « feedly ») rattachés au compte migré, pour que le propriétaire d'un flux partagé et la suppression d'un compte les retrouvent.\n" +
                    "- Sauvegarde : un fichier exporté sans jetons ne remplace plus les comptes de l'appareil.\n" +
                    "- SQLite : identifiants découpés par 500 dans les paquets d'images et les déplacements de flux ; la suppression d'un compte ne le retire du registre qu'une fois la base nettoyée.\n" +
                    "- File montante : l'annulation départage deux actions de la même milliseconde par l'ordre de la file, « tout marquer lu » n'envoie rien quand aucun article n'est marqué, et le rattrapage ne relit plus la file à chaque page.\n" +
                    "- Comptes : les 429 sont suivis par compte (deux comptes Inoreader ne s'écrasent plus), le dialogue des identifiants Inoreader permet de choisir le compte, et les bascules lecture/étoile rapides sont sérialisées.\n" +
                    "- Interface : « Hier » tient compte du changement d'heure, les formats de date sont mis en cache, les motifs de style de texte sont précompilés, et la saisie d'un serveur Miniflux/FreshRSS partage une seule normalisation d'adresse.",
                time = "09:14"
            )
        )
    ),
    ChangelogEntry(
        "1.68",
        listOf(
            ChangelogItem(
                "2026-12-17",
                "Ajout d'un flux depuis une vidéo ou un Short YouTube ou un tweet",
                "Coller l'URL d'une vidéo ou d'un Short YouTube dans l'ajout d'un flux ajoute le flux RSS de la chaîne qui la publie ; coller l'URL d'un tweet ajoute la timeline de son compte X, normalisée sur `x.com/<compte>`. Quand l'URL d'un tweet ne porte pas le pseudo (`x.com/i/status/…`), le relais fxtwitter retrouve son auteur. La résolution s'applique quel que soit le compte PressIA choisi (Local ou agrégateur) : un agrégateur reçoit l'adresse du flux résolu, et le choix du compte reste proposé quand plusieurs comptes sont configurés.",
                time = "02:20"
            )
        )
    ),
    ChangelogEntry(
        "1.67",
        listOf(
            ChangelogItem(
                "2026-12-17",
                "Miniflux et NewsBlur : deux agrégateurs cloud de plus",
                "Deux nouveaux services se connectent dans Comptes, avec dossiers, abonnements, lu/non-lu, favoris et marquage groupé annulable.\n\n" +
                    "- Miniflux : serveur auto-hébergé (API REST native), connexion par identifiant et mot de passe (une clé d'API à description unique est créée et seule celle-ci est conservée) ou par clé d'API ; dossiers créés, renommés et supprimés chez le compte (les flux sont déplacés vers un autre dossier avant, car supprimer un dossier efface aussi ses flux ; refusé si c'est le dernier dossier), flux ajoutés ou retirés chez le compte ; un déplacement vers « Flux sans dossier » est refusé (Miniflux range toujours dans un dossier).\n" +
                    "- NewsBlur : connexion par identifiant et mot de passe (seul le cookie de session est conservé), dossiers, flux, marquage lu/non-lu et favoris (« Saved stories ») synchronisés ; les dossiers imbriqués sont affichés au premier niveau et leur suppression est refusée.\n" +
                    "- Les deux services alimentent leur propre jeu de favoris (« Favoris - Miniflux », « Favoris - NewsBlur »), partagent l'identifiant de flux par URL avec les autres comptes (un même flux suivi par plusieurs comptes reste une seule ligne) et passent par les mêmes règles et la même synchronisation.",
                time = "01:39"
            )
        )
    ),
    ChangelogEntry(
        "1.66",
        listOf(
            ChangelogItem(
                "2026-12-17",
                "Audit de contrôle : flux partagés, ajout de flux, journal et migration Room",
                "Corrections des points restants de l'audit.\n\nUn flux partagé entre deux comptes garde désormais le dossier de son premier propriétaire même quand celui-ci ne l'a rangé dans aucun dossier (le dossier ne saute plus à chaque synchronisation). L'ajout d'un flux applique aussitôt les règles actives et rafraîchit les widgets. Un refus définitif en file est journalisé au libellé complet du compte, retrouvé par l'état du flux. Les widgets attendent la fin de leur rafraîchissement avant de rendre la main (plus de perte si le processus meurt juste après une lecture). Les statistiques par dossier précisent les homonymes par service, et un test instrumenté vérifie la chaîne complète des migrations Room v1 → v12.",
                time = "00:01"
            ),
            ChangelogItem(
                "2026-12-16",
                "Corrections d'audit : comptes, règles, widgets et statistiques",
                "Divers correctifs de fiabilité et d'affichage.\n\nLes identifiants d'application Inoreader saisis pour OAuth ne sont enregistrés qu'après un échange réussi : une saisie erronée ne casse plus tous les comptes Inoreader. Le registre des comptes ne garde plus son verrou pendant les appels réseau d'ajout, et le rattrapage d'un compte préserve le propriétaire d'un flux partagé. L'application des règles est sérialisée (surbrillances et notifications ne se chevauchent plus) et une notification de règle ouvre la bonne recherche au démarrage à froid. Les articles des flux locaux n'encombrent plus la file montante. Les widgets se mettent à jour après suppression d'un compte ou d'un flux et après la première synchro, et leurs rafraîchissements sont regroupés pendant la lecture rapide. Les statistiques par flux ne fusionnent plus deux flux homonymes et ne divisent plus par zéro. Les notifications de règle actualisent leur intention, deux libellés d'accessibilité sont traduits et le schéma Room est exporté.",
                time = "23:28"
            )
        )
    ),
    ChangelogEntry(
        "1.65",
        listOf(
            ChangelogItem(
                "2026-12-16",
                "Lecture vocale : la notification média réutilise l'activité ouverte",
                "Ouvrir l'article depuis la notification média pendant la lecture créait une seconde activité avec sa propre session de lecture inactive : la barre de lecture paraissait fermée et son bouton ne commandait pas la lecture en cours. `MainActivity` passe en `singleTop` dans le manifeste et l'intention de la notification prend un identifiant distinct : l'activité déjà ouverte reçoit l'appui et retrouve la session en cours.",
                time = "01:20"
            ),
            ChangelogItem(
                "2026-12-16",
                "Lecture vocale : la notification rouvre l'article sans couper la lecture, boutons réparés",
                "Toucher la notification média empilait une seconde activité (barre de lecture fermée, session neuve inactive) et une seconde page article dont la fermeture coupait la lecture : l'intention réutilise l'activité déjà ouverte et la navigation ne bouge pas quand l'article lu est déjà affiché. Les boutons précédent / lecture-pause / suivant de la notification passent par un récepteur propre à PressIA (le `MediaButtonReceiver` d'AndroidX exige un service média absent) : lecture, pause et changement d'article répondent de nouveau.",
                time = "01:13"
            ),
            ChangelogItem(
                "2026-12-16",
                "Lecture vocale : la carte média du volet n'est plus bloquée par la permission de notifications",
                "La lecture audio d'un article n'affichait ses commandes ni dans le volet des notifications ni dans la barre d'état quand l'application n'avait pas la permission de notifier (Android 13+) : PressIA ne la demande que pour les notifications de règles, et une garde de l'application bloquait la notification média pourtant exemptée par le système. Elle est désormais publiée sans cette condition ; le système ne l'affiche que si l'utilisateur n'a pas coupé les notifications de l'application.",
                time = "01:06"
            )
        )
    ),
    ChangelogEntry(
        "1.64",
        listOf(
            ChangelogItem(
                "2026-12-16",
                "Articles YouTube : vidéo en tête et description mise en forme",
                "Un flux de chaîne YouTube ne livre que la description : la vidéo n'est pas dans le HTML et l'article s'ouvrait sans elle. Elle est désormais prise dans le lien de l'entrée et affichée en tête de l'article, sans doublon quand le flux intègre déjà sa vidéo. La description, livrée en texte nu, garde ses paragraphes et ses sauts de ligne, ses lignes de séparation (____), ses adresses et hashtags cliquables (page du hashtag sur YouTube) et ses lignes d'intitulé isolées deviennent des intertitres ; le texte des articles respire un peu plus entre deux paragraphes.",
                time = "00:48"
            )
        )
    ),
    ChangelogEntry(
        "1.63",
        listOf(
            ChangelogItem(
                "2026-12-15",
                "Widgets d'écran : articles non lus, compteur et actualisation",
                "Deux widgets d'écran PressIA et leur actualisation.\n\n" +
                    "- Grand widget : les derniers articles non lus de tout, d'une règle, d'un flux ou d'un dossier, ou depuis X heures (1, 3, 6, 12 ou 24 h), dans une liste défilante ; apparence réglable (opacité, couleur de fond, couleur du texte, tailles des titres et des sources, arrondi 0 à 60 dp, titres sur 1, 2 ou 3 lignes, titre affiché ou non, 1 à 100 articles) ; titre libre.\n" +
                    "- Petit widget compteur : le nombre de non-lus de tout ou d'un flux / dossier, avec titre libre affichable ou non, police et taille de police réglables et la même apparence.\n" +
                    "- Actualisation : le bouton lance une vraie synchronisation en arrière-plan (WorkManager) et tourne jusqu'à la fin ; un article lu disparaît du widget, et les widgets se rafraîchissent après toute lecture, marquage ou synchronisation.\n" +
                    "- Configuration : un aperçu en direct et des réglages compacts ; les configurations de widgets voyagent dans la section Options de la sauvegarde.",
                time = "23:56"
            )
        )
    ),
    ChangelogEntry(
        "1.62",
        listOf(
            ChangelogItem(
                "2026-12-15",
                "Audit : sauvegarde chiffrée, pagination du balayage et corrections",
                "Corrections issues de l'audit complet du dépôt.\n\n" +
                    "- Sauvegarde : le registre des comptes et le jeton historique sont déchiffrés " +
                    "à l'export quand les jetons sont inclus, puis rescellés à l'import ; " +
                    "restaurer un fichier avec jetons fonctionne et ne vide plus les comptes locaux.\n" +
                    "- Feedly : le stockage web de la page de connexion est vidé à l'ouverture ; " +
                    "un ancien jeton ne reconnecte plus le compte précédent.\n" +
                    "- Session expirée : la mise à jour du registre des alertes prend son verrou " +
                    "dédié ; une connexion concurrente ne perd plus l'alerte d'un autre compte.\n" +
                    "- Articles : seules les URL http/https s'ouvrent hors de l'application (liens " +
                    "du corps et bouton « Ouvrir dans le navigateur »).\n" +
                    "- Réconciliation : un « tout marquer lu » encore en file n'est plus rouvert " +
                    "par le delta de lecture.\n" +
                    "- Balayage des articles : la liste des voisins est chargée par pages (plafonnée " +
                    "à 4 000 identifiants) au lieu de tout recharger à chaque bord.\n" +
                    "- Le repli Feedly par contenus est borné (pages et stagnation) ; les réponses " +
                    "FreshRSS, Instapaper et oEmbed sont lues sous plafond ; l'empreinte de la copie " +
                    "automatique suit la borne des lectures ; les Favoris repartent de la première " +
                    "page au changement de portée ; la clé du Keystore est gardée en mémoire ; les " +
                    "deux notifieurs partagent leur code et les imports morts sont retirés.\n" +
                    "- Import : un jeton non textuel dans le fichier est écarté au lieu de faire " +
                    "échouer la restauration.\n" +
                    "- Feedly : créer un dossier vide remet le flux dans son dossier d'origine sans " +
                    "le laisser aussi dans le nouveau.\n" +
                    "- Le mot de passe Instapaper et les clés d'application secrètes sont chiffrés " +
                    "au repos par le Keystore, déchiffrés à l'export avec les jetons et rescellés " +
                    "à l'import.\n" +
                    "- Lecture vocale : une erreur du moteur ferme la notification et libère la " +
                    "session média.\n" +
                    "- Journal : l'état d'un flux n'affiche plus l'erreur d'un autre compte.\n" +
                    "- Miniatures perdues : un retéléchargement en échec est retenté à la " +
                    "synchronisation suivante de la session.\n" +
                    "- Ouverture externe : un lien non web n'est plus marqué lu sans rien ouvrir ; " +
                    "les Favoris remettent leur pagination avant la requête et les imports morts " +
                    "de l'écran Stats sont retirés.",
                time = "02:28"
            )
        )
    ),
    ChangelogEntry(
        "1.61",
        listOf(
            ChangelogItem(
                "2026-12-15",
                "Notification des nouveaux articles reçus en arrière-plan",
                "La synchronisation en arrière-plan, silencieuse depuis son ajout, peut désormais " +
                    "annoncer ce qu'elle a récupéré.\n\n" +
                    "- Nouveau réglage dans Réglages, à côté de « Synchronisation en arrière-plan » : " +
                    "« Me notifier les nouveaux articles ». Une passe de fond qui reçoit au moins un " +
                    "nouvel article poste une notification système (« Nouveaux articles », avec leur " +
                    "nombre) ; un appui ouvre PressIA.\n" +
                    "- Coupé par défaut ; Android 13+ demande la permission à l'activation. La " +
                    "notification n'est pas postée si les notifications de l'application sont " +
                    "coupées dans le système.\n" +
                    "- Le réglage suit la sauvegarde et la restauration (`background_sync_notify`), " +
                    "et ne change pas les passes manuelles ni celles de l'application ouverte.",
                time = "01:33"
            )
        )
    ),
    ChangelogEntry(
        "1.60",
        listOf(
            ChangelogItem(
                "2026-12-15",
                "Règles par notification, jetons chiffrés, lecture pilotée depuis le volet",
                "Trois ajouts depuis la 1.58.\n\n" +
                    "- Les règles ont deux réglages distincts : le bandeau dans l'application, et " +
                    "une notification système (application fermée comprise) qui ouvre la recherche " +
                    "de la règle d'un appui. Android 13+ demande la permission à l'activation.\n" +
                    "- Les jetons des comptes sont chiffrés au repos par le Keystore Android : un " +
                    "fichier de préférences copié ne contient plus de jeton lisible. Une " +
                    "sauvegarde restaurée sur un autre appareil ne peut pas les déchiffrer — les " +
                    "comptes sont à reconnecter.\n" +
                    "- La lecture d'article se commande depuis le volet des notifications et " +
                    "l'écran verrouillé (lecture / pause, article précédent / suivant), avec le " +
                    "titre de l'article ; un appui sur la notification rouvre l'article lu. " +
                    "Elle continue écran verrouillé et application en arrière-plan, mais sans " +
                    "service de premier plan : elle s'arrête si Android ferme l'application.",
                time = "00:59"
            )
        )
    ),
    ChangelogEntry(
        "1.59",
        listOf(
            ChangelogItem(
                "2026-12-14",
                "Images : un article lu ne déclenche plus de téléchargement",
                "Les images d'un article déjà lu n'étaient plus montrées nulle part, mais la " +
                    "synchronisation continuait de les télécharger en arrière-plan : la passe " +
                    "retentait sans fin des adresses dont personne n'avait besoin, et les " +
                    "articles lus occupaient la file devant les non-lus.\n\n" +
                    "- La passe images ne prend plus que les articles non lus " +
                    "(`imageCached = 0 AND unread = 1`, pages suivantes comprises) ; le relevé " +
                    "des miniatures disparues du disque suit la même règle.\n" +
                    "- Les images d'un article lu arrivent à son ouverture, comme avant (fichier " +
                    "local s'il existe, réseau sinon).\n" +
                    "- Un article remis en non lu revient dans la file ; son drapeau " +
                    "`imageCached` peut rester à 0 tant qu'il est lu, sans rien bloquer.\n" +
                    "- Aucune migration : le filtre s'ajoute aux requêtes, l'index sur " +
                    "`imageCached` reste le même.",
                time = "01:39"
            )
        )
    ),
    ChangelogEntry(
        "1.58",
        listOf(
            ChangelogItem(
                "2026-12-14",
                "Sélection de texte : les actions passent par le menu du système",
                "Compose 1.12 dessine lui-même le menu de sélection : l'application le remplace " +
                    "désormais par le sien, qui reprend les entrées du système et y ajoute les " +
                    "siennes.\n\n" +
                    "- Le menu garde les commandes de texte du système et les actions des autres " +
                    "applications (le « Traduire » de Google Traduction, par exemple), puis y " +
                    "ajoute les trois actions de lecture : Rechercher dans l'application, " +
                    "Rechercher sur Internet, Traduire.\n" +
                    "- Ces actions n'arrivent que si le manifeste les déclare (`<queries>`) : " +
                    "depuis Android 11, le système masque les autres applications, et le menu " +
                    "n'en montrait aucune.\n" +
                    "- Le texte sélectionné est lu directement, sans passer par le " +
                    "presse-papiers.\n" +
                    "- La traduction garde la structure du texte : titre, intertitres, puces et " +
                    "citations partent chacun sur leur propre ligne, marqués comme tels.\n" +
                    "- La barre maison et le drapeau expérimental de Compose qui la maintenait " +
                    "disparaissent.",
                time = "01:20"
            )
        )
    ),
    ChangelogEntry(
        "1.57",
        listOf(
            ChangelogItem(
                "2026-12-12",
                "Sélection d'article : le menu reste après « Tout sélectionner »",
                "Le menu de sélection d'un article (appui long) se refermait dès « Tout " +
                    "sélectionner » : il fallait réappuyer sur le texte pour copier, chercher ou " +
                    "traduire. Il reste désormais affiché, posé sur la sélection complète, pour " +
                    "enchaîner directement sur une action.",
                time = "23:53"
            )
        )
    ),
    ChangelogEntry(
        "1.56",
        listOf(
            ChangelogItem(
                "2026-12-12",
                "Interface multilingue : six langues",
                "Traduction complète de l'interface, sur des ressources Android.\n\n" +
                    "- Langues ajoutées : anglais, espagnol, allemand, italien et portugais ; le " +
                    "français reste la langue d'origine. Toute l'interface passe par des " +
                    "ressources, messages de synchronisation et erreurs compris.\n" +
                    "- Réglages → « Langue » : système ou l'une des six langues. Android 13+ passe " +
                    "par `LocaleManager` (le choix apparaît aussi dans les réglages système) ; les " +
                    "versions précédentes par un miroir de préférences, tenu à jour en cours de " +
                    "session.\n" +
                    "- Dates, heures, tailles, durées et voix de lecture suivent la langue " +
                    "choisie ; le journal des modifications et les six README sont traduits aussi.",
                time = "23:25"
            )
        )
    ),
    ChangelogEntry(
        "1.55",
        listOf(
            ChangelogItem(
                "2026-12-11",
                "Audit : comptes et « Read later » extraits, quinze corrections",
                "Audit complet du dépôt, puis corrections.\n\n" +
                    "Découpage :\n" +
                    "- `AccountService` : registre des comptes, jetons, renouvellement Inoreader et " +
                    "sessions expirées ; ses trois verrous y vivent désormais.\n" +
                    "- `ReadLaterService` : tableau « Read later » des comptes, son empreinte et son " +
                    "verrou.\n" +
                    "- `PressRepository` ne touche plus directement aux comptes, aux sessions " +
                    "expirées ni aux empreintes « Read later » ; l'import de sauvegarde et la copie " +
                    "automatique passent par les services.\n\n" +
                    "Corrections :\n" +
                    "- Passe images lue par pages (curseur `published, id`) : la bibliothèque et " +
                    "toutes ses URL ne sont plus tenues en mémoire.\n" +
                    "- « Tout marquer lu » décide des favoris sous le verrou des articles ; " +
                    "l'annulation passe par le repère `readAt`, sans garder la liste, et les mises " +
                    "à jour ne touchent plus les articles déjà lus.\n" +
                    "- Renommage d'un dossier fusionné : arrêt au premier refus du compte.\n" +
                    "- Suppression d'un compte hors ligne : plus d'appels réseau en série sous le " +
                    "verrou de synchronisation.\n" +
                    "- Import OPML groupé : plus de balayages de table entière par flux.\n" +
                    "- Empreinte de la copie automatique calculée avant l'export.\n" +
                    "- Fin de synchronisation commune à la synchro normale et à la première " +
                    "connexion.\n" +
                    "- Compteur de nouveautés sans doublons, formateurs de date réutilisés par fil, " +
                    "code mort retiré.\n" +
                    "- Tests instrumentés : cycle de vie d'un compte (flux partagé, suppression, " +
                    "repli « Read later ») et annulation d'un marquage de masse.",
                time = "01:41"
            )
        )
    ),
    ChangelogEntry(
        "1.54",
        listOf(
            ChangelogItem(
                "2026-12-11",
                "Journal : encodage de l'entrée 1.50 corrigé",
                "Les accents de l'entrée 1.50 du journal (import de sauvegarde, images, œil, " +
                    "règles, ascenseur) étaient remplacés par le caractère de remplacement " +
                    "U+FFFD depuis son ajout : « fusionn? » au lieu de « fusionné ». Le texte " +
                    "est réécrit avec ses accents, et « œil » est rétabli.",
                time = "00:11"
            )
        )
    ),
    ChangelogEntry(
        "1.53",
        listOf(
            ChangelogItem(
                "2026-12-11",
                "Découpage interne : la passe images sort du dépôt",
                "Suite du découpage de la 1.51. `PressRepository` passe d'environ 4 020 à 3 780 " +
                    "lignes ; le verrou des images change de propriétaire.\n\n" +
                    "- `ImagePass` possède la passe images et son verrou : miniatures déclarées, " +
                    "images du corps, préchargement Coil, relevé des fichiers de vignettes " +
                    "manquants, échecs et compte rendu. Le dépôt garde `syncImagesSafely` en " +
                    "délégation et les propriétés `imageFailures` / `imagesInterrupted` lues par " +
                    "l'écran.\n" +
                    "- Le marquage « images de cet article présentes » touche la même ligne que " +
                    "`storeArticles` : il reste sous le verrou des articles, fourni par un callback " +
                    "(`markCached`). Le composant ne reçoit jamais `articlesMutex`.\n" +
                    "- Le journal de synchronisation et la permission réseau (« Images hors-ligne », " +
                    "« Wi-Fi uniquement ») sont injectés ; « Vider le cache » remet le relevé à zéro " +
                    "par `resetAudit()`.\n" +
                    "- Vérifié : 234 tests unitaires, 41 tests instrumentés (dont les deux tests de " +
                    "concurrence), APK debug et release.",
                time = "00:00"
            )
        )
    ),
    ChangelogEntry(
        "1.52",
        listOf(
            ChangelogItem(
                "2026-12-10",
                "Recherche : l'œil « non-lus » est mémorisé",
                "Le filtre de l'écran Recherche était perdu à chaque fermeture (il repartait sur " +
                    "« tous les résultats »). Il vit désormais dans la préférence " +
                    "`search_unread_only`, comme l'œil des listes : il survit au redémarrage et " +
                    "suit une sauvegarde.",
                "21:39"
            )
        )
    ),
    ChangelogEntry(
        "1.51",
        listOf(
            ChangelogItem(
                "2026-12-10",
                "Découpage interne : dossiers, recherche, stats, cache et favicons sortis du dépôt",
                "Refactorisation sans changement de comportement : `PressRepository` passe d'environ " +
                    "5 600 à 4 190 lignes, et les verrous restent chez lui.\n\n" +
                    "- Règles pures de synchro sorties dans `PressPlanning.kt` (fenêtres d'historique, " +
                    "file montante, dossiers, quotas) et `PressText.kt` (formats, stats, FTS) ; " +
                    "`buildDatabase` dans `Database.kt`. Aucun déplacement de verrou.\n" +
                    "- `FolderService` : dossiers (création chez le compte, renommage, suppression, " +
                    "déplacement, ordre) et lecture des abonnements. Reçoit le registre des comptes " +
                    "et la fabrique de fournisseur, pas leurs verrous.\n" +
                    "- `SearchService` (index FTS4 et SQL brut), `StatsService` (statistiques et remise " +
                    "à zéro), `DbMaintenance` (mesure du cache, `VACUUM`) et `FaviconService` (passe " +
                    "mensuelle, préchargement) : aucune prise de verrou de synchronisation.\n" +
                    "- Les méthodes publiques du dépôt sont conservées en délégations d'une ligne : " +
                    "l'interface et les tests instrumentés ne changent pas. `applyRules`, les articles " +
                    "(`articlesMutex`), la synchro et le registre des comptes restent dans le dépôt.\n" +
                    "- Vérifié : 234 tests unitaires, 39 tests instrumentés sur l'émulateur dédié, " +
                    "APK debug et release.\n\n" +
                    "Non retenu : découper la file montante et la passe images, qui possèdent les " +
                    "verrous `pushMutex` et `imagesMutex` ; ce sera une étape séparée, avec un test " +
                    "de concurrence.",
                time = "09:33"
            )
        )
    ),
    ChangelogEntry(
        "1.50",
        listOf(
            ChangelogItem(
                "2026-12-10",
                "Import de sauvegarde : comptes fusionnés, flux sans propriétaire écartés",
                "Corrections de l'audit du dépôt.\n\n" +
                    "- Import d'une sauvegarde avec jetons : le registre des comptes est " +
                    "**fusionné** avec celui de l'appareil au lieu d'être remplacé. Un compte " +
                    "connecté depuis la sauvegarde n'est plus effacé (ses flux restaient sans " +
                    "propriétaire : plus jamais synchronisés, et impossibles à " +
                    "« déconnecter »). Un flux de compte n'est importé que si son compte existe " +
                    "sur l'appareil ; son identifiant de compte suit celui de l'appareil quand " +
                    "le jeton a changé (même utilisateur). Tests ajoutés.\n" +
                    "- Passe images : le relevé des vignettes dont le fichier a disparu du disque " +
                    "n'a plus lieu à chaque synchronisation (deux `exists()` par URL sur toute " +
                    "la bibliothèque) mais une fois par lancement, ou après un vidage de cache.\n" +
                    "- Œil « non-lus seuls » : la préférence est écrite en une seule mise à jour " +
                    "DataStore ; deux bascules rapprochées sur deux flux ne perdent plus le " +
                    "choix de l'un.\n" +
                    "- Règles : l'effacement des surbrillances est sous le verrou des articles, " +
                    "comme leur pose (enregistrer une règle pendant une synchronisation pouvait " +
                    "reposer une marque effacée). La passe est couverte par un test sur une " +
                    "vraie base.\n" +
                    "- Ascenseur : une seule implémentation (article, listes, journal) ; celui du " +
                    "journal, resté sur l'ancien calcul en nombre d'éléments, compte désormais " +
                    "les pixels comme les autres.\n" +
                    "- Lecture vocale : cinq accesseurs jamais appelés retirés. Ouverture d'un " +
                    "article : une seule requête pour le nom du flux (deux avant). « Vider le " +
                    "cache » ne vide plus le cache d'images deux fois.",
                time = "00:36"
            ),
            ChangelogItem(
                "2026-12-09",
                "Read later : plus de marques perdues, « Tout marquer lu » plus annulé, flux locaux allégés",
                "Vérification des points de l'audit, puis corrections de ceux qui tenaient.\n\n" +
                    "- « Read later » : l'empreinte du tableau est vidée **avant** l'effacement des " +
                    "marques locales. Une coupure du processus entre les deux laissait les articles " +
                    "démarqués et l'empreinte inchangée, donc jamais réimportés — la liste restait " +
                    "vide jusqu'au moindre changement côté serveur.\n" +
                    "- Réconciliation : un « tout marquer lu » encore en file n'ouvre plus la " +
                    "réouverture des articles qu'il couvre. Le serveur ne l'a pas encore vu et les " +
                    "annonce non lus : les rouvrir annulait le geste de l'utilisateur quand l'envoi " +
                    "échouait (429, coupure, 5xx). Test étendu.\n" +
                    "- Flux locaux : le document XML n'est plus analysé deux fois (articles puis " +
                    "titre), et les motifs réguliers (image d'entrée, extension d'image, charset, " +
                    "première image d'une entrée de compte) sont compilés une fois au lieu d'une " +
                    "fois par article.\n" +
                    "- Flux locaux : deux entrées différentes qui tombent sur le même `hashCode` " +
                    "ne s'écrasent plus à l'enregistrement (la seconde est suffixée) ; une entrée " +
                    "réellement répétée garde le même identifiant.\n" +
                    "- Comptes X : la ponctuation qui suit une URL (« …/page). ») reste dans le " +
                    "texte au lieu de disparaître. Test ajouté.\n" +
                    "- Sauvegarde : `expired_accounts` retirée des options — elle était toujours " +
                    "filtrée à l'export comme à l'import, donc jamais écrite.\n\n" +
                    "Non retenu après vérification : la duplication de l'encodeur d'URL entre " +
                    "OAuth et Instapaper (l'un encode l'espace en `%20`, l'autre en `+`, pour un " +
                    "corps de formulaire), et l'absence de consommation du « unread » dans " +
                    "`undoneReadRows` (la file est vidée entre deux pages, l'état final reste " +
                    "juste).",
                time = "23:48"
            )
        )
    ),
    ChangelogEntry(
        "1.49",
        listOf(
            ChangelogItem(
                "2026-12-09",
                "Images AVIF : proxy refusé, repli sur l'origine et décodage",
                "FrAndroid sert ses images AVIF par un proxy de redimensionnement qui les " +
                    "refuse (HTTP 400) : la miniature était redemandée à chaque " +
                    "synchronisation et restait absente.\n\n" +
                    "- Une image AVIF que le proxy refuse (4xx) est redemandée à son origine, " +
                    "sans la requête de redimensionnement (`avifOriginUrl`, " +
                    "`avifOriginInterceptor`, appliqué à la passe des miniatures comme au cache " +
                    "des images du corps).\n" +
                    "- Décodage par `ImageDecoder` (Android 12+) au gabarit affiché, pour la " +
                    "miniature comme pour les images du corps (décodeur Coil) : " +
                    "`BitmapFactory` rend les dimensions d'une grande AVIF mais refuse son " +
                    "décodage, sous-échantillonné comme entier.\n" +
                    "- Avant Android 12 le format n'est pas connu du système : le détail des " +
                    "images non récupérées dit « AVIF non pris en charge ».\n" +
                    "- Limite : le décodeur AV1 de l'émulateur refuse les trames de plus de " +
                    "4 000 px de large (5000×3713 vérifié) ; l'image reste non récupérée.\n" +
                    "- Tests : détection d'un AVIF, adresse d'origine d'une AVIF derrière un " +
                    "proxy (et les cas où il n'y a rien à retenter).\n\n" +
                    "Vérifié sur l'émulateur : plus aucune ligne « HTTP 400 » pour les AVIF, " +
                    "une miniature AVIF de 640 Ko redécodée après suppression du fichier local, " +
                    "et l'image de 5000×3713 toujours refusée par le décodeur du système.",
                time = "17:24"
            )
        )
    ),
    ChangelogEntry(
        "1.48",
        listOf(
            ChangelogItem(
                "2026-12-09",
                "Recherche : estompage immédiat des articles lus, bandeau des règles vers la recherche",
                "Deux lenteurs de l'affichage lu/non-lu, dans les résultats de recherche et à " +
                    "l'ouverture d'un article.\n\n" +
                    "- Menu d'appui long « marquer lus les plus récents / les plus anciens » : " +
                    "l'action partait bien, mais les lignes des résultats de recherche " +
                    "restaient en gras. Cet écran affiche un instantané des résultats, qui ne " +
                    "suit pas le flux principal ; il est maintenant mis à jour sur place, avant " +
                    "même l'envoi au compte (qui l'aurait retardé de plusieurs secondes), et " +
                    "relu quand l'œil ne montre que les non-lus.\n" +
                    "- Ouvrir un article le marque lu **tout de suite**, avant l'analyse de son " +
                    "HTML : l'écriture attendait le décodage de la page (jusqu'à 300 Ko) et " +
                    "deux requêtes, si bien qu'en revenant vite à la liste la ligne restait en " +
                    "gras une seconde de plus avant de s'estomper.\n" +
                    "- Bandeau « Règle « X » : n nouveaux articles » : « Voir » ouvre désormais " +
                    "la **recherche de la règle** (sa requête, sa portée, l'option « inclure le " +
                    "texte ») au lieu de la page Règles. Chaque règle a **son propre bandeau** : " +
                    "« Voir » et la croix ne referment que celui-là, les autres restent ; le " +
                    "bandeau n'est plus effacé par une synchronisation sans nouveauté, qui le " +
                    "retirait parfois avant qu'on l'ait vu (et le texte ne dit plus « nouvelaux »). " +
                    "Il ne s'affiche plus que sur les listes de contenu — Accueil, dossier, flux, " +
                    "« Tous les articles » —, jamais par-dessus un article ou un écran utilitaire, " +
                    "et il passe **derrière le menu** quand le tiroir est ouvert (il s'y affichait " +
                    "par-dessus, boutons compris).\n" +
                    "- Bandeaux des règles : **trois et demi** à l'écran, le quatrième à moitié coupé " +
                    "montrant qu'il y en a d'autres — le reste au défilement (six règles " +
                    "notifiantes occupaient un tiers de la liste) ; ils se fondent en même " +
                    "temps que la page au retour sur une liste, au lieu d'apparaître avant elle. " +
                    "Fermer un bandeau n'allume plus l'effet d'appui sur un autre (Compose " +
                    "réutilisait l'emplacement du bandeau retiré pour son voisin).\n" +
                    "- Page Règles : une carte par règle raccourcie d'un quart — l'interrupteur " +
                    "porte seul l'état actif (la mention « Active » le répétait), critères et " +
                    "actions tiennent sur une ligne et les boutons sont à hauteur réduite.\n" +
                    "- Ascenseur : sur une page dont tous les éléments commencent à l'écran, le " +
                    "dernier fût-il coupé, il ne s'affichait jamais (sept cartes de règles se " +
                    "croyaient toutes visibles). Sa longueur tient maintenant compte des pixels, " +
                    "non du nombre d'éléments — la page Règles, les abonnements et le journal en " +
                    "profitent.\n" +
                    "- Nouvelle règle : le champ « Nom » s'ouvre avec le texte cherché déjà " +
                    "écrit, au lieu d'être vide (« nvidia », « RTX »… c'est presque toujours " +
                    "ce qu'on y met)."
            )
        )
    ),
    ChangelogEntry(
        "1.47",
        listOf(
            ChangelogItem(
                "2026-12-09",
                "Dépendances à jour et ressources élaguées à l'emballage",
                "Aucun changement à l'écran : ce sont les briques sous l'application qui suivent " +
                    "leur version courante, et l'APK release ne garde plus que les ressources " +
                    "réellement utilisées (lint : NotShrinkingResources).\n\n" +
                    "- AndroidX : core 1.19, lifecycle 2.11, activity 1.13, navigation 2.10, " +
                    "browser 1.10, DataStore 1.3, WorkManager 2.12 (tests : junit-ext 1.3, " +
                    "runner 1.7).\n" +
                    "- Réseau : Retrofit 3, OkHttp 5, kotlinx-serialization 1.13, coroutines 1.11. " +
                    "Comptes, synchro, images et tableaux « à lire plus tard » vérifiés en release.\n" +
                    "- Jsoup 1.24 : l'extraction Readability regroupait les paragraphes avec `+=` " +
                    "sur une liste de nœuds, forme que la nouvelle version type autrement ; le " +
                    "nœud est ajouté explicitement, comportement inchangé."
            ),
            ChangelogItem(
                "2026-12-08",
                "Désabonnement : un compte injoignable n'est plus pris pour un abonné",
                "La suppression d'un flux restait sans effet quand un compte ne répondait pas " +
                    "pendant l'opération (session expirée, quota atteint, synchro en cours) : " +
                    "PressIA prenait ce silence pour « ce compte suit le flux ».\n\n" +
                    "- Le flux passait alors pour « suivi par plusieurs comptes », avec un " +
                    "compte fantôme dans la fenêtre de choix. Le retrait partait vers un compte " +
                    "qui ne l'abonnait pas ; son refus annulait tout, y compris la suppression " +
                    "sur l'appareil, et le flux restait affiché.\n" +
                    "- Seuls les comptes qui ont **confirmé** suivre le flux sont désormais " +
                    "retenus. Le compte propriétaire de la ligne locale reste tenté quand une " +
                    "vérification a échoué, pour ne pas oublier de le retirer chez lui : un flux " +
                    "qu'il suit vraiment ne revient donc pas à la synchronisation suivante.\n" +
                    "- Le message ne parle plus d'un compte qu'on n'a pas pu interroger comme " +
                    "d'un abonné : un refus est désormais nommé pour le compte qui a " +
                    "réellement refusé."
            ),
            ChangelogItem(
                "2026-12-09",
                "Écouter l'article : lecture vocale, pause et vitesse",
                "**Une fois l'option activée**, un bouton casque en bas à droite de l'écran article " +
                    "ouvre la lecture par la synthèse vocale du système (le moteur TTS installé " +
                    "sur l'appareil) — rien n'est envoyé sur le réseau.\n\n" +
                    "- Le titre, les paragraphes et le contenu des tableaux sont lus ; " +
                    "images et vidéos restent muettes. Le texte est découpé en fins de phrase, si " +
                    "bien qu'aucun mot n'est coupé.\n" +
                    "- La barre de commandes propose lecture/pause, le **choix de la vitesse** dans " +
                    "une liste (paliers de 0,5× à 2×, mémorisé) et l'arrêt. À la fin de " +
                    "l'article, la barre reste ouverte et l'icône devient « relire » (la lecture " +
                    "ne se ferme plus toute seule). La pause arrête le moteur et reprend au début " +
                    "du morceau en cours (quelques phrases) : c'est la limite d'Android, qui " +
                    "n'expose pas de vraie pause.\n" +
                    "- **La voix se choisit** dans Réglages → Dans un article → « Voix de la " +
                    "lecture » : moteur affiché, filtres par langue, voix installées triées par " +
                    "qualité avec leur démarrage, leur mode (hors-ligne ou réseau), leur code de " +
                    "langue et leur identifiant, et un **extrait écoutable** pour chacune (à la " +
                    "vitesse et à la hauteur réglées). « Automatique », en tête et mis en avant, " +
                    "**indique la voix que le moteur désignera** (qualité, mode, identifiant) et " +
                    "pourquoi : c'est son choix par défaut pour la langue de l'appareil, que " +
                    "PressIA ne remplace pas.\n" +
                    "- La **hauteur de la voix** se règle aussi dans Réglages (0,8 à 1,2, 1,0 par " +
                    "défaut) et s'applique à tous les articles.\n" +
                    "- **Quitter l'article coupe le son tout de suite**, mais la session reste " +
                    "ouverte : ouvrir un autre article relance la lecture sur celui-ci.\n" +
                    "- Le réglage « **Enchaîner l'article suivant (plus ancien)** », décoché par " +
                    "défaut, annonce « Article suivant » et passe au suivant dans la liste à la " +
                    "fin de la lecture, jusqu'au dernier.\n" +
                    "- La langue est celle de l'appareil ; sans moteur de synthèse (ou sans voix " +
                    "pour cette langue), un message le dit.\n" +
                    "- L'option est **coupée par défaut** (Réglages → Dans un article → « Écouter " +
                    "l'article (synthèse vocale) ») : sans elle, l'écran article n'affiche aucun " +
                    "bouton casque.",
                time = "00:48"
            )
        )
    ),
    ChangelogEntry(
        "1.46",
        listOf(
            ChangelogItem(
                "2026-12-07",
                "Journal : le gras et le code des messages de commit sont rendus",
                "Les détails du journal reprennent les messages de commit, écrits en Markdown : " +
                    "les marqueurs restaient visibles autour de « 404 » et de « api.fxtwitter.com ». " +
                    "Le gras (entre doubles astérisques) s'affiche désormais en gras et le code " +
                    "(entre guillemets obliques) en police à chasse fixe ; un marqueur sans " +
                    "fermeture reste en clair. La recherche surligne toujours le terme sur le " +
                    "texte une fois nettoyé.",
                time = "17:19"
            ),
            ChangelogItem(
                "2026-12-07",
                "Informations du flux : adresses, provenance et état de synchronisation",
                "Le menu « ⋮ » d'un flux ne dit plus « État de la synchronisation » mais " +
                    "« Informations du flux » : la fenêtre ajoute, au-dessus de l'état (dernière " +
                    "réussite, dernière erreur et sa cause), le titre du flux, l'adresse de son " +
                    "site, l'adresse de son flux et sa provenance — « Flux local » ou le compte " +
                    "d'agrégateur. Les deux adresses sont des liens : elles s'ouvrent au " +
                    "navigateur. Le menu d'appui long d'un article mène aussi à ces " +
                    "informations (depuis « Tous les articles » comme des autres listes), et " +
                    "celui d'un flux depuis l'Accueil.",
                time = "16:39"
            ),
            ChangelogItem(
                "2026-12-07",
                "Compte X : deux nouvelles tentatives à l'ajout, puis une seule par passe",
                "Le relais `api.fxtwitter.com` rend parfois **404** alors que le compte existe " +
                    "(sa propre récupération chez X échoue par moments : mesuré 4 fois sur 10). " +
                    "PressIA prenait ce 404 pour définitif et annonçait « compte X introuvable », " +
                    "sans rien retenter — un flux ajouté restait alors vide.\n\n" +
                    "**À l'ajout d'un flux X**, la lecture retente désormais deux fois, à 1,5 s " +
                    "d'intervalle. Si le relais répond encore 404 après les trois essais, le message " +
                    "le dit : « compte X @… introuvable après 3 tentatives (compte inexistant ou " +
                    "relais X en échec) » — au lieu de faire croire à une adresse fausse.\n\n" +
                    "Les synchronisations suivantes, elles, n'essaient qu'**une fois** : les " +
                    "tentatives supplémentaires ne doivent pas multiplier les requêtes au relais à " +
                    "chaque passe. Les autres codes gardent leur sens (429 : trop de demandes ; " +
                    "5xx : échec du relais).",
                time = "16:02"
            ),
            ChangelogItem(
                "2026-12-07",
                "Sauvegarde : le fichier est lu avant le choix, et un import ne détruit plus rien",
                "**Restaurer** ouvre le fichier avant de demander quoi restaurer : la fenêtre " +
                    "n'affiche plus une liste standard mais les sections réellement présentes dans " +
                    "le fichier (« Options », « Statistiques », « Comptes et flux », « Favoris et " +
                    "lus », « Règles »), avec sa version et sa date, et indique si les jetons de " +
                    "connexion y sont ou non — la case « Inclure les jetons » de l'import, qui ne " +
                    "faisait rien, disparaît. Un fichier plus récent, tronqué ou étranger à " +
                    "PressIA est refusé avant toute écriture.\n\n" +
                    "Un import ne vide plus le journal de synchronisation (il n'est ni exporté ni " +
                    "restauré), et le miroir de compte (`provider`) n'est restauré qu'avec les " +
                    "jetons : un fichier venu d'un appareil sans compte ne peut plus faire croire " +
                    "au modèle qu'il est passé en RSS local et vider la file montante. Les lectures " +
                    "d'un fichier sans identifiant d'article sont écartées, le compte rendu ne " +
                    "compte que les états appliqués ou mis en attente, et un import interrompu le " +
                    "dit (« certaines sections ont pu être appliquées »).\n\n" +
                    "**Export** : écriture tronquante (`wt` — un fichier plus court ne laisse plus " +
                    "la fin de l'ancien) et sous le verrou de synchro (le fichier ne mélange plus " +
                    "deux états). La copie automatique pose son marqueur après une restauration " +
                    "Google réussie : une bibliothèque vidée ensuite ne ressuscite plus au " +
                    "lancement suivant.",
                time = "17:00"
            )
        )
    ),
    ChangelogEntry(
        "1.45",
        listOf(
            ChangelogItem(
                "2026-12-07",
                "Ajout d'un flux depuis l'URL d'un site, et « Rechercher dans l'application » réparé",
                "**Ajout d'un flux.** Coller l'adresse d'un site (et non celle de son flux) " +
                    "cherche désormais les flux que la page annonce, au lieu de répondre « pas un " +
                    "flux RSS ».\n\n" +
                    "- La découverte lit les déclarations standard du `<head>` " +
                    "(`<link rel=\"alternate\" type=\"application/rss+xml\">`, Atom et JSON Feed) ; " +
                    "les adresses relatives sont résolues contre la page (et son adresse finale " +
                    "après redirections), les doublons écartés.\n" +
                    "- Quand la page annonce **plusieurs** flux (articles, commentaires, podcast…), " +
                    "ils sont proposés à cocher, tous cochés d'emblée : on ajoute celui qu'on veut, " +
                    "ou plusieurs d'un coup.\n" +
                    "- Un flux déjà valide est ajouté directement (aucun choix à faire), et une " +
                    "page sans flux le dit clairement au lieu d'annoncer un ajout vide.\n" +
                    "- La découverte ne s'applique qu'aux **flux locaux** : Feedly, Inoreader et " +
                    "FreshRSS résolvent eux-mêmes l'adresse d'un site.\n" +
                    "- Pas de chemins conventionnels essayés (`/feed`, `/rss.xml`…) : chaque essai " +
                    "est une requête de plus sur un site qui n'a peut-être pas de flux du tout.\n\n" +
                    "**Rechercher dans l'application.** La préparation de l'écran Recherche " +
                    "(`prepareSearch`, ouverture depuis un menu) vide la requête précédente depuis " +
                    "la 1.44. L'action du menu de sélection écrivait pourtant le texte choisi " +
                    "**avant** d'appeler cette préparation : il était effacé, et `runSearch` " +
                    "sortait sans rien lancer — écran Recherche ouvert, champ vide, aucun " +
                    "résultat.\n\n" +
                    "Le texte de la sélection s'écrit maintenant après la préparation de la portée, " +
                    "puis la recherche part. Test instrumenté : appui long sur le corps, " +
                    "« Rechercher dans l'application », la ligne de résultats apparaît et le champ " +
                    "porte bien la sélection.",
                time = "01:14"
            )
        )
    ),
    ChangelogEntry(
        "1.44",
        listOf(
            ChangelogItem(
                "2026-12-07",
                "Audit : « tout marquer lu » n'était plus perdu, une synchro annulée ne se croit plus à jour",
                "Un audit complet du code a trouvé une vingtaine de défauts, corrigés ici.\n\n" +
                    "- « Tout marquer lu » (vue « Tous les articles ») part désormais sur **une " +
                    "ligne par compte** : un compte à session expirée garde la sienne en file " +
                    "jusqu'à sa reconnexion. Avant, la ligne unique était retirée dès qu'un seul " +
                    "compte avait répondu — le compte expiré n'apprenait jamais le marquage, et la " +
                    "réconciliation rouvrait à sa reconnexion tous les articles que l'utilisateur " +
                    "venait de marquer lus.\n" +
                    "- Une synchronisation **annulée** (déconnexion, changement de compte) ne " +
                    "continue plus son pipeline : elle ne se déclare plus « à jour », et la passe " +
                    "suivante n'est plus sautée.\n" +
                    "- Les flux locaux sont reçus **lot par lot** : un parc de flux locaux ne " +
                    "rendait plus des dizaines de milliers d'articles d'un coup (jusqu'à " +
                    "l'OutOfMemoryError). Le journal de bord des flux n'est plus écrasé par une " +
                    "passe qui se chevauche.\n" +
                    "- Les énumérations de non-lus sont **bornées** (pages et identifiants) : un " +
                    "serveur cyclique ne fait plus boucler « tout marquer lu » à l'infini.\n" +
                    "- Le « Read later » d'un service est effacé sur **tous** ses articles : un " +
                    "flux suivi par deux services gardait la marque de celui qui l'avait retirée.\n" +
                    "- La vignette d'une liste n'est plus cherchée sur le disque à chaque " +
                    "recomposition (elle l'était trois fois par ligne, sur le thread de l'interface).\n" +
                    "- La connexion à un serveur FreshRSS **en HTTP** demande confirmation : le " +
                    "mot de passe et le jeton y transitent en clair.\n" +
                    "- Le journal de synchronisation n'est plus exporté (il documentait « jamais " +
                    "exporté » mais sortait dans le fichier de sauvegarde).\n" +
                    "- **Accessibilité** : les vignettes et les images d'article, qui ouvrent la " +
                    "visionneuse, sont annoncées (« Image de l'article », « Image en plein écran ») " +
                    "au lieu de rester muettes.\n" +
                    "- **Inoreader** : un flux dont l'adresse porte `?` ou `#` (Google News, " +
                    "WordPress `?feed=…`) arrivait tronqué au serveur et ne remontait jamais ses " +
                    "articles ; les deux caractères sont désormais échappés dans le chemin.\n" +
                    "- **Dates des flux** : Atom (WordPress) écrit `updated` avant `published` ; " +
                    "c'est la publication qui fait foi, quel que soit l'ordre. Une date hors " +
                    "calendrier est laissée inconnue au lieu d'être glissée (2026-13-01 → 2027).\n" +
                    "- **Balayage d'article** : la liste de l'écran d'origine (Favoris, Recherche, " +
                    "Doublons) vit avec l'entrée de navigation — elle survit à un détour et ne " +
                    "sert plus au prochain article ouvert ailleurs.\n" +
                    "- **Read later** : l'effacement d'un service utilise l'index des favoris (il " +
                    "balayait toute la table, HTML compris) ; le marquage de masse et les listes " +
                    "envoyées en `IN (…)` sont découpés, et les requêtes d'un dossier passent par " +
                    "une sous-requête (plus de limite à ~1 000 flux).\n" +
                    "- Les **règles** posent leurs favoris en un lot (une écriture par paquet, une " +
                    "poussée) au lieu d'un aller-retour par article.\n" +
                    "- Un **article supprimé** pendant qu'on était ailleurs ramène à la liste au " +
                    "lieu de laisser un écran blanc ; le drapeau « doigt sur le lecteur » est " +
                    "remis à zéro quand le corps de l'article est remplacé.\n" +
                    "- Les crochets « Recherche » ouverts depuis un menu annulent la recherche en " +
                    "vol ; le compte des dossiers importés en OPML ne compte plus les dossiers " +
                    "réutilisés.\n" +
                    "- Divers : réponses OAuth fermées et **lues sous plafond**, état de sécurité " +
                    "OAuth propre à chaque service, frontière d'autorité sur le retour OAuth, " +
                    "lien OAuth non rejoué après une mort de processus, cache d'identifiant borné, " +
                    "échappement HTML complet, clés stables dans les listes du journal et des " +
                    "doublons, statut HTTP testé avant lecture du corps, recherche qui ne garde " +
                    "plus de requête périmée, œil et recherche ne se marchent plus dessus, un " +
                    "compte supprimé n'envoie plus ses actions en attente au compte jumeau, plus " +
                    "d'adresse de flux dans les journaux système.",
                time = "00:47"
            ),
        )
    ),
    ChangelogEntry(
        "1.43",
        listOf(
            ChangelogItem(
                "2026-12-06",
                "Favicons : une passe par mois, plus de reprise quotidienne",
                "Une icône absente du cache ne relance plus une passe de favicons tous les jours " +
                    "(un site qui n'en sert jamais la relançait indéfiniment, visible à la fin de " +
                    "chaque synchronisation) : la passe n'a lieu qu'à la première utilisation, à " +
                    "l'arrivée d'un flux, au cache vidé, une fois par mois, ou sur « Actualiser " +
                    "favicons ». Les icônes manquantes se rechargent seules à l'affichage des " +
                    "listes.",
                time = "01:33"
            ),
        )
    ),
    ChangelogEntry(
        "1.42",
        listOf(
            ChangelogItem(
                "2026-12-06",
                "Comptes X/Twitter : suivre un compte comme un flux local",
                "Une adresse x.com/<compte> (ou twitter.com) s'ajoute comme n'importe quel flux " +
                    "local et ses publications récentes deviennent des articles : texte, liens " +
                    "cliquables, photos et miniature de vidéo, auteur, date et lien vers la " +
                    "publication. X n'offre plus de flux RSS et son API demande un jeton payant : " +
                    "la lecture passe par le relais public api.fxtwitter.com, sans compte ni clé. " +
                    "Une seule page est lue par synchronisation (~20 publications), et un compte " +
                    "inconnu ou une limite de demandes est annoncée clairement.",
                time = "00:40"
            ),
            ChangelogItem(
                "2026-12-05",
                "Sauvegarde : les règles de recherche ont leur section",
                "L'écran Sauvegarde/Restauration propose « Règles de recherche automatique » comme " +
                    "choix à part entière, à l'export comme à l'import. Les options ne les emportent " +
                    "plus (décocher « Règles » les laisse donc de côté), un fichier plus ancien qui " +
                    "les rangeait avec les réglages reste lisible, et l'import fusionne par " +
                    "identifiant : les règles créées depuis la sauvegarde ne sont pas perdues. La " +
                    "copie automatique du téléphone (sauvegarde Google) les inclut aussi.",
                time = "23:49"
            ),
            ChangelogItem(
                "2026-12-05",
                "Article : le balayage au bout du flux s'annonce comme un retour",
                "Au dernier article d'une liste, le balayage vers le plus ancien (ou vers le plus " +
                    "récent depuis le premier) suit maintenant le doigt comme un vrai changement " +
                    "d'article et affiche l'icône de liste, au lieu de rester immobile " +
                    "sans rien annoncer. Le relâchement ramène à la liste, comme avant ; le message " +
                    "qui explique qu'il n'y a pas d'article de plus est conservé. Même chose pour les " +
                    "balayages haut et bas au bord de l'article.",
                time = "23:50"
            )
        )
    ),
    ChangelogEntry(
        "1.41",
        listOf(
            ChangelogItem(
                "2026-12-05",
                "Licence AGPL-3.0, en-têtes SPDX et écran des composants",
                "PressIA déclare sa licence : GNU AGPL-3.0 « seulement » (AGPL-3.0-only), en tête de " +
                    "chaque fichier source avec le nom et l'adresse de l'auteur, dans le README et sous " +
                    "le numéro de version de l'écran " +
                    "À propos (« Distribué sous GNU AGPL-3.0 »). Un sujet « Licences et code source » " +
                    "liste les bibliothèques assemblées et leur licence (Apache-2.0, MIT). " +
                    "CONTRIBUTING.md décrit la signature DCO exigée des contributions, nécessaire à la " +
                    "double licence AGPL / commerciale.",
                time = "00:55"
            )
        )
    ),
    ChangelogEntry(
        "1.40",
        listOf(
            ChangelogItem(
                "2026-12-05",
                "Règles de recherche automatique",
                "Nouvelle page « Règles » (menu) : une règle reprend une recherche (mots-clés, " +
                    "portée, titre seul ou titre + texte) sous un nom. Depuis l'écran Recherche, le " +
                    "bouton « Règle » l'enregistre ; la modale choisit les actions automatiques — " +
                    "passer les articles trouvés en lus, les ajouter aux favoris, les mettre en " +
                    "surbrillance — et une notification des nouveaux articles dans un bandeau. Les " +
                    "règles actives s'appliquent après chaque synchronisation ; « Rechercher » " +
                    "relance la recherche d'une règle et « Modifier » la rouvre paramétrée. La page " +
                    "permet de supprimer une règle et de l'activer ou la désactiver. Les articles " +
                    "en surbrillance portent un fond coloré dans toutes les listes. La recherche " +
                    "« titre seul » est corrigée (l'index FTS la faisait porter sur le texte " +
                    "complet) et la liste des résultats occupe toute la largeur, avec l'ascenseur " +
                    "au bord comme sur « Tous les articles ».",
                time = "00:20"
            )
        )
    ),
    ChangelogEntry(
        "1.39",
        listOf(
            ChangelogItem(
                "2026-12-04",
                "Journal : onglet Synchronisation (48 h) et état d'un flux",
                "La page du Journal (ouverte par le numéro de version) a deux onglets : " +
                    "« Modifications » (l'ancien journal des changements) et « Synchronisation » (les " +
                    "48 dernières heures : passes réussies, échecs de compte et de flux local avec " +
                    "leur cause, images non récupérées avec leur cause et leur adresse copiable d'un " +
                    "geste, refus définitifs de la file avec le pourquoi). L'onglet a un champ de " +
                    "recherche, du texte sélectionnable et un ascenseur ; le menu « ⋮ » d'un flux " +
                    "porte « État de la synchronisation » : dernière réussite, dernière erreur, son " +
                    "type et sa cause. Le lien « Journal » du menu disparaît.",
                time = "23:21"
            ),
            ChangelogItem(
                "2026-12-04",
                "Barres du haut : menu « ⋮ »",
                "Sur l'Accueil et sur « Tous les articles », « Actualiser », « Ajouter un flux » et " +
                    "« Nouveau dossier » passent dans un menu « ⋮ » ; la page d'un dossier ou d'un " +
                    "flux n'y met qu'« Actualiser ». L'œil lu/non-lu et le marquage groupé restent " +
                    "en icônes.",
                time = "23:21"
            ),
            ChangelogItem(
                "2026-12-04",
                "Favicons : une icône déclarée en SVG ne laisse plus l'avatar vide",
                "Dealabs (et d'autres sites) déclarent d'abord leur icône en SVG. AndroidSVG rend " +
                    "mal les couleurs CSS modernes qu'elle emploie (`color(display-p3 …)`), et " +
                    "l'image sortait transparente : l'avatar du flux restait vide. Le choix " +
                    "préfère maintenant un format bitmap (PNG, WebP, JPEG, GIF — `apple-touch-icon` " +
                    "compris) avant le SVG, puis l'icône déclarée et la plus grande taille. " +
                    "L'icône fournie par Feedly pour Dealabs répond 404 : c'est désormais le " +
                    "favicon du site qui est repris.",
                time = "23:21"
            )
        )
    ),
    ChangelogEntry(
        "1.38",
        listOf(
            ChangelogItem(
                "2026-12-04",
                "Audit 5 : sauvegarde restaurée, synchro, dossiers et recherche",
                "- Copie automatique : elle n'écrase plus la sauvegarde Google qui vient d'être " +
                    "rendue avant que la restauration ne l'ait lue (base vide et marqueur absent " +
                    "l'empêchent) — les flux locaux, favoris et lus locaux ne peuvent plus " +
                    "disparaître au premier passage en arrière-plan.\n\n" +
                "- Article complet : l'extraction Readability et son retour à l'extrait RSS passent " +
                    "sous le verrou des articles ; une synchro concurrente ne les écrase plus.\n\n" +
                "- Réconciliation lu/non-lu : ses écritures prennent le même verrou, pour qu'un " +
                    "approvisionnement parallèle ne rouvre pas les articles qu'elle vient de fermer.\n\n" +
                "- Suppression d'un dossier : tous les appels au compte partent avant la moindre " +
                    "écriture locale (plus de dossier à moitié supprimé quand le second refusait), " +
                    "et un dossier fusionné local + compte se supprime enfin.\n\n" +
                "- Article : le texte placé dans un <div> à côté d'une image n'est plus perdu.\n\n" +
                "- Favicons : source « en direct » par défaut (seuls les sites suivis sont " +
                    "contactés) ; l'agrégateur Google devient un choix explicite, avec un message " +
                    "sous l'option.\n\n" +
                "- Étoile : avec deux comptes du même service, le retrait d'un « Read later » part " +
                    "au compte propriétaire du flux au lieu du premier du service, et l'icône de " +
                    "l'écran article ne reste plus allumée après un retrait.\n\n" +
                "- Flux locaux : le corps n'est plus stocké deux fois (summary et content) ; le " +
                    "dossier des miniatures est listé une seule fois par synchro.\n\n" +
                "- Recherche : une saisie trop courte ou la croix vide les anciens résultats, et " +
                    "une recherche en vol est annulée au changement de portée ou de filtre.\n\n" +
                "- Performance : lire un article ne relit plus que les compteurs de non-lus (deux " +
                    "requêtes au lieu de huit), et « file non vide » se demande en une requête.\n\n" +
                "- Journal des modifications : l'en-tête d'une version affiche la date et l'heure " +
                    "de son dernier changement, comme annoncé.",
                time = "13:33"
            ),
            ChangelogItem(
                "2026-12-04",
                "Barres de titre à 54 dp",
                "L'espace entre la barre d'état et le haut du titre passe à environ 19 dp " +
                    "(24 dp avec la barre Material de 64 dp, 14 dp avec les 44 dp de la 1.37), et " +
                    "celui entre le titre et la liste ou le contenu de l'article suit.",
                time = "01:35"
            ),
            ChangelogItem(
                "2026-12-04",
                "Journal des modifications : recherche",
                "Un champ de recherche filtre les changements sur leur titre et leur détail, casse " +
                    "ignorée, et surligne le terme trouvé ; le décompte suit et la liste repart du " +
                    "haut à chaque recherche.",
                time = "01:35"
            ),
            ChangelogItem(
                "2026-12-04",
                "Menu : version sans la date de build",
                "Le pied du menu n'affiche plus que « v1.38 » (la date de build reste sur l'écran " +
                    "À propos) ; le numéro ouvre toujours le journal des modifications.",
                time = "01:35"
            ),
            ChangelogItem(
                "2026-12-04",
                "Recherche : nombre total de résultats",
                "L'écran Recherche affiche le nombre total de résultats (un comptage sur le même " +
                    "prédicat) au lieu de « 200+ … faites défiler » ; la liste continue de se " +
                    "charger par pages de 200 au défilement, et le compteur suit l'œil « non-lus ».",
                time = "01:35"
            ),
            ChangelogItem(
                "2026-12-04",
                "Vue compacte : favicon plus petit",
                "Le favicon passe de 24 à 20 dp dans la vue compacte ; la zone cliquable reste à " +
                    "28 dp.",
                time = "01:35"
            )
        )
    ),
    ChangelogEntry(
        "1.37",
        listOf(
            ChangelogItem(
                "2026-12-04",
                "Marges et ascenseurs harmonisés, double appui réparé",
                "- Bords de l'écran : les marges extérieures passent à la moitié - lignes " +
                    "d'articles (12 à 6 dp, magazine 8 à 4 dp), page article (16 à 8 dp), " +
                    "Recherche, Doublons, Réglages, Stats, Sauvegarde, À propos, Compte et tiroir " +
                    "(16 à 8 dp, 12 à 6 dp, 24 à 12 dp).\n\n" +
                "- Ascenseurs : tous au même gabarit (3 dp de large, à 1,5 dp du bord de " +
                    "l'écran) - celui des Statistiques, plus épais (4 dp), est aligné. Les pages " +
                    "À propos, Sauvegarde et Doublons en reçoivent un.\n\n" +
                "- La vue liste garde la marge interne de son composant Material (16 dp), non " +
                    "réglable dans cette version.\n\n" +
                "- Page article : le double appui retrouve son action (Readability par défaut). " +
                    "Depuis Compose 1.12, la sélection de texte prenait le second appui pour " +
                    "sélectionner le mot, et son menu remplaçait l'action. Le double appui sur une " +
                    "image garde aussi son action (l'appui simple ouvre la visionneuse), et un " +
                    "doigt sur un lecteur vidéo lui reste acquis.\n\n" +
                "- Sélection de texte : un appui à côté du menu le ferme et retire la " +
                    "sélection, d'un seul geste (il en fallait deux), et la page ne se rafraîchit " +
                    "plus au passage (elle était reconstruite pour effacer la sélection).\n\n" +
                "- Liens : un appui long sur un lien sélectionne le mot comme partout ailleurs ; " +
                    "il ouvrait l'adresse. Le menu de sélection ne saute plus de place en " +
                    "apparaissant.\n\n" +
                "- Barres système : nouveau réglage (Réglages → Affichage → Barre d'état) pour la " +
                    "peindre en noir ou avec la couleur de fond. En automatique, elle est noire " +
                    "quand le téléphone a des boutons de navigation en bas, et prend le fond de " +
                    "l'application en navigation par geste. Avec des boutons, l'application ne " +
                    "passe plus dessous ; en gestes, le bandeau de synchro remonte pour ne plus " +
                    "être rogné par la barre et les coins arrondis.\n\n" +
                "- Barres de titre plus basses (44 dp au lieu de 64) : l'espace entre la barre " +
                    "d'état et le titre, puis entre le titre et la liste ou le contenu de " +
                    "l'article, est réduit de moitié.\n\n" +
                "- Barre de progression de synchro : deux fois plus fine (3 dp), en surimpression " +
                    "juste sous la barre d'état (elle était cachée quand la barre d'état est noire) " +
                    "et elle ne fait plus descendre le titre pendant la synchronisation.",
                time = "01:21"
            )
        )
    ),
    ChangelogEntry(
        "1.36",
        listOf(
            ChangelogItem(
                "2026-12-03",
                "Pile à jour : Android 17 (SDK 37), AGP 9, Compose 1.12",
                "- Compilation : Gradle 9.9.1, AGP 9.5.1, Kotlin fourni par AGP, Compose 1.12.1 " +
                    "(BOM 2026.09.00), Material3 1.4 et Room 2.8.5 ; `compileSdk`/`targetSdk` " +
                    "passent de 34 à 37, `minSdk` reste 26.\n\n" +
                "- Sélection de texte : Compose 1.12 affichait son propre menu (« Copier », " +
                    "« Lire à voix haute ») à la place des actions de l'application ; le menu de " +
                    "PressIA (recherche dans l'app, recherche sur Internet, traduction) est " +
                    "rétabli.\n\n" +
                "- Vérifié à l'écran : listes, article, Readability, recherche, réglages, " +
                    "sélection, visionneuse, synchro Feedly/Inoreader, et l'APK release (R8).\n\n" +
                "- Audit du code : un HTML d'article trop imbriqué ne ferme plus l'application " +
                    "(profondeur bornée à 100 niveaux, le reste lu en texte brut) ; un échec " +
                    "d'écriture (disque plein) est journalisé au lieu de fermer l'app ; la passe " +
                    "images télécharge par paquets de 200 au lieu de lancer une coroutine par " +
                    "image. L'écran article est découpé (blocs, lecteur, écran) et les écrans " +
                    "secondaires en quatre fichiers.",
                time = "22:29"
            )
        )
    ),
    ChangelogEntry(
        "1.35",
        listOf(
            ChangelogItem(
                "2026-12-03",
                "Fiabilité : recherche, synchronisation et marquages",
                "- Recherche : index FTS4 (titre, auteur, résumé, corps) à la place d'un `LIKE` " +
                    "qui relisait le HTML de tous les articles ; les résultats arrivent par pages " +
                    "de 200, et une nouvelle saisie annule la recherche précédente.\n\n" +
                "- Synchronisation : une réponse d'abonnements **vide** alors que l'appareil en " +
                    "connaît est refusée, au lieu de supprimer tous les articles, étoiles et " +
                    "« Read later » du compte. Les échecs sont nommés par compte (deux comptes du " +
                    "même service ne se confondent plus), et la première connexion est plus " +
                    "rapide (rattrapage de trois flux à la fois).\n\n" +
                "- Lu/non-lu : les marquages groupés ne se perdent plus si une synchronisation " +
                    "les croise ; déconnecter un compte conserve les favoris locaux des flux " +
                    "encore suivis (et le « Read later » d'un autre service sur un flux partagé).\n\n" +
                "- Dossiers et imports de sauvegarde passent sous le verrou de synchronisation : " +
                    "plus de dossier créé puis réécrit par une passe en cours.\n\n" +
                "- Réseau : télécharger une image, un flux local ou une page s'arrête net quand " +
                    "l'opération est annulée (20 à 90 s de verrou retenu auparavant).\n\n" +
                "- Article : le HTML est analysé hors du fil principal (ouverture plus fluide), " +
                    "le lecteur YouTube n'a plus accès aux fichiers de l'appareil, et un titre " +
                    "imbriqué dans une citation garde son format.\n\n" +
                "- Statistiques : les traces de plus de trois ans partent au fil des synchros.\n\n" +
                "- Favicons : le compte des icônes manquantes n'est plus calculé à chaque " +
                    "synchronisation. Retraits au passage : un drapeau de session Instapaper " +
                    "jamais relu, un compteur de non-lus exporté pour rien, des champs de " +
                    "marqueurs Feedly ignorés par le service, et deux journaux de connexion " +
                    "Feedly qui parlaient encore en release.",
                time = "01:00"
            )
        )
    ),
    ChangelogEntry(
        "1.34",
        listOf(
            ChangelogItem(
                "2026-12-02",
                "Réglages : « Images hors-ligne » expliqué, et un article supprimé emporte ses images",
                "- Le préchargement des images (miniatures et corps des articles) est décrit " +
                    "sous son interrupteur ; coupé, les images ne viennent qu'à l'affichage et " +
                    "restent en cache, sans rien de prêt hors-ligne pour le reste.\n\n" +
                "- Un article retiré de la base (rétention, article sans flux, désabonnement, " +
                    "compte supprimé) ne laisse plus sa miniature ni ses images sur l'appareil : " +
                    "elles partent avec lui. Le texte et le HTML étaient déjà la ligne supprimée.",
                time = "20:41"
            )
        )
    ),
    ChangelogEntry(
        "1.33",
        listOf(
            ChangelogItem(
                "2026-12-02",
                "Audit 3 : flux fantôme, Read later partagé et compteurs",
                "- Désabonnement côté serveur : un flux n'est réaffecté à un autre compte que " +
                    "s'il est **vérifié** qu'il le suit encore ; une vérification impossible garde " +
                    "la ligne pour la passe suivante au lieu de supprimer ses articles et ses " +
                    "étoiles. Fin des allers-retours entre deux comptes du même service (et du " +
                    "VACUUM à chaque passe).\n\n" +
                "- Étoile : un article « Read later » d'un flux qu'on ne suit plus s'affiche enfin " +
                    "étoilé dans les listes et au détail, et son retrait part vers le bon compte " +
                    "au lieu de rester local.\n\n" +
                "- « Read later » : l'effacement d'une replongée est propre au service — un flux " +
                    "suivi par Feedly et Inoreader ne perd plus les marques de l'autre, et le " +
                    "retrait d'une étoile part vers le service qui porte le marquage. Les actions " +
                    "encore en file sont relues **après** l'import, dans l'ordre (la dernière " +
                    "gagne).\n\n" +
                "- File : un « tout marquer lu » ne vise plus un compte déjà expiré (il retenait " +
                    "la ligne et le bandeau « envoi des modifications » à chaque passe) ; deux " +
                    "lignes de la même milliseconde gardent leur ordre d'insertion.\n\n" +
                "- Lecture et étoile : la poussée de la file se fait hors du verrou des articles ; " +
                    "la synchronisation et les images n'attendent plus le réseau.\n\n" +
                "- Visionneuse : la copie locale (hors ligne) reste affichée ; un bouton « voir " +
                    "l'image d'origine », présent uniquement en plein écran, charge l'original à " +
                    "la demande et revient à la copie locale s'il est indisponible.\n\n" +
                "- Compteurs : le titre, le tiroir et les pastilles suivent une lecture tout de " +
                    "suite (instantané rafraîchi) au lieu d'attendre la synchronisation.\n\n" +
                "- Identifiants Inoreader : validés avant d'être enregistrés ; un App ID/Key " +
                    "refusé est annulé et les anciens sont conservés, au lieu de casser tous les " +
                    "comptes avec un message qui accusait le jeton.\n\n" +
                "- Dossiers Inoreader/FreshRSS : le renommage gère les noms contenant « / » " +
                    "(« TV / Films ») sans créer un dossier au mauvais nom.\n\n" +
                "- Stats : les fenêtres 7 et 30 jours sont en jours calendaires, sans décalage " +
                    "d'une heure au changement d'heure.\n\n" +
                "- Favoris : le message vide nomme le bon tableau (Inoreader, FreshRSS). " +
                    "Instapaper : la déconnexion demande confirmation.\n\n" +
                "- Flux local réparé : les articles, leurs lus et leurs étoiles sont conservés " +
                    "(réécriture des identifiants) au lieu d'être retéléchargés à neuf.\n\n" +
                "- Nettoyage : journal de diagnostic temporaire retiré.",
                time = "00:55"
            )
        )
    ),
    ChangelogEntry(
        "1.32",
        listOf(
            ChangelogItem(
                "2026-11-28",
                "Session expirée : la synchro s'arrête, et la reconnexion n'en lance plus deux",
                "- Compte déconnecté : une fois le refus reçu, la passe ne poursuit plus les " +
                    "images, le « Read later » et les favicons — elle s'arrête sur les articles et " +
                    "le bandeau annonce la reconnexion, au lieu de sembler continuer pour rien.\n\n" +
                "- Reconnexion : la passe en cours (lancée avec l'ancien jeton) est arrêtée avant " +
                    "de lancer la nouvelle, qui attend le verrou de synchronisation ; l'écran " +
                    "Comptes rouvert ne déclenche plus une troisième passe par-dessus.",
                time = "01:55"
            )
        )
    ),
    ChangelogEntry(
        "1.31",
        listOf(
            ChangelogItem(
                "2026-11-27",
                "Audit 2 : file sans compteur d'essais, désabonnement multi-comptes",
                "- File montante : plus de compteur d'essais ni de purge au plafond. Un refus " +
                    "explicite (4xx hors 401/403/408) retire la ligne tout de suite ; réseau, " +
                    "quota, session expirée et panne serveur (5xx) la laissent en file pour la " +
                    "reprise.\n\n" +
                "- Désabonnement : le flux est recherché chez **tous** les services ; suivi par " +
                    "plusieurs comptes, un dialogue demande desquels le retirer, et la ligne " +
                    "(articles, étoiles, lus) reste au compte survivant. La suppression d'un " +
                    "compte réaffecte de même les flux qu'un autre service suit encore.\n\n" +
                "- Réglages : une seule écriture DataStore par changement (35 avant) et un seul " +
                    "instantané à l'ouverture (35 collectes).\n\n" +
                "- Retour système sur un article : même garde-fou que la flèche (une sortie par " +
                    "entrée), tiroir refermé d'abord.\n\n" +
                "- Étoile : seuls les drapeaux sont relus, plus le HTML (jusqu'à 600 Ko par " +
                    "appui).\n\n" +
                "- Doublons : n'affiche plus l'annulation d'un marquage fait ailleurs.\n\n" +
                "- Cache : une seule mesure pour le total et le détail.",
                time = "00:01"
            )
        )
    ),
    ChangelogEntry(
        "1.30",
        listOf(
            ChangelogItem(
                "2026-11-26",
                "Accueil : le nombre de non-lus s'affiche jusqu'à 9999",
                "- Les pastilles des dossiers et des flux affichent le compte réel jusqu'à " +
                    "9 999 (et « 9999+ » au-delà) au lieu de s'arrêter à « 999+ ».",
                time = "16:44"
            )
        )
    ),
    ChangelogEntry(
        "1.29",
        listOf(
            ChangelogItem(
                "2026-11-26",
                "Réconciliation : non-lus Inoreader en IDs seuls, énumération Feedly bornée",
                "- Inoreader et FreshRSS : le contrôle complet des non-lus utilise `stream/items/ids` " +
                    "(200 identifiants par page) au lieu de `stream/contents` — la version précédente " +
                    "téléchargeait les articles entiers, HTML compris, pour n'en garder que les " +
                    "identifiants (913 non-lus : ~20 s et plusieurs mégaoctets).\n\n" +
                "- Feedly : l'énumération des non-lus est bornée à la fenêtre d'auto-lecture du " +
                    "service (31 jours), ce qui réduit le nombre de pages sans risquer de fermer " +
                    "un non-lu de 30 à 31 jours. Quand le plafond de 5 000 identifiants est " +
                    "atteint, l'énumération reste partielle et aucun article n'est passé en lu " +
                    "(le journal le signale) — le delta garde son rôle.",
                time = "00:01"
            ),
            ChangelogItem(
                "2026-11-26",
                "Audit : file de synchro, Readability, recherche et sauvegarde",
                "- File montante : seuls les refus définitifs usent le compteur d'essais ; les " +
                    "lignes au plafond sont purgées et les compteurs de réconciliation et de " +
                    "« Read later » les ignorent. Trois coupures réseau ne gèlent plus la " +
                    "réconciliation à vie.\n\n" +
                "- Readability : une bannière courte (120–199 caractères) redevient un blocage ; " +
                    "la règle de page garde les deux bornes (octets et texte), plus de corps vide " +
                    "mis en cache.\n\n" +
                "- Recherche : l'annulation revient pour le menu d'appui long et la bascule de " +
                    "l'œil ; la normalisation des apostrophes n'est appliquée que si la saisie en " +
                    "contient une (plus de copie de tout le HTML en recherche plein texte).\n\n" +
                "- Sauvegarde : l'import n'est plus annulable et les boutons se désactivent ; la " +
                    "copie automatique garde les lus sans date, borne « sans limite » à 12 mois et " +
                    "remet les garde-fous à zéro même quand l'import échoue (journalisé) ; les " +
                    "réglages sont restaurés en une seule écriture ; une entrée sans identifiant " +
                    "est ignorée.\n\n" +
                "- Comptes : déplacer un flux Feedly conserve ses autres collections ; Feedly, " +
                    "Inoreader, FreshRSS et Instapaper ont un délai total ; un échec du GET du " +
                    "jeton CSRF n'est plus une écriture sans jeton.\n\n" +
                "- Flux locaux : `description` et `content:encoded` ne sont plus concaténés. " +
                    "Interface : Doublons se met à jour au marquage lu, Favoris valide aussi le " +
                    "dossier, le toast de déplacement ne ment plus, le tiroir ne lit plus cinq " +
                    "états inutilisés.\n\n" +
                "- Tests : file d'essais, bannière courte, description + contenu, collections " +
                    "Feedly, apostrophes, borne 12 mois.",
                time = "01:30"
            )
        )
    ),
    ChangelogEntry(
        "1.28",
        listOf(
            ChangelogItem(
                "2026-11-25",
                "Recherche : apostrophes et « tout marquer lu » après une nouvelle recherche",
                "- Recherche : l'apostrophe typographique (`’`, celle des flux) et la droite (`'`, " +
                    "celle du clavier) se valent — « l'Asus » trouve « l’Asus » au lieu de zéro " +
                    "résultat. Les colonnes sont normalisées dans les deux requêtes de recherche.\n\n" +
                "- Après « tout marquer lu » sur une recherche, une nouvelle recherche repropose " +
                    "« marquer tous les résultats lus » : l'annulation de la précédente ne laisse " +
                    "plus la barre bloquée sur « Annuler ».",
                time = "23:43"
            )
        )
    ),
    ChangelogEntry(
        "1.27",
        listOf(
            ChangelogItem(
                "2026-11-25",
                "Audit : articles courts, Instapaper, copie automatique et APK allégé",
                "- Readability : un article court (moins de 120 caractères extraits) ou parlant de " +
                    "Cloudflare, d'un captcha ou d'un accès refusé n'est plus déclaré « site " +
                    "protégé » ; l'extrait court reste utilisable et n'est plus retéléchargé à " +
                    "chaque ouverture.\n\n" +
                "- Instapaper : une panne réseau n'est plus annoncée comme un mauvais mot de passe " +
                    "(« Connexion impossible : vérifiez le réseau »).\n\n" +
                "- Copie automatique : les lus sauvegardés s'arrêtent à la « Durée d'historique " +
                    "hors favoris » (les favoris restent sans limite), le JSON est compact, et la " +
                    "copie n'est plus réécrite quand rien n'a changé.\n\n" +
                "- Recherche : l'annulation ne s'affiche plus pour un marquage fait ailleurs. " +
                    "Favoris : un flux désabonné remet le périmètre sur « Tous les articles » au " +
                    "lieu d'une liste vide. Déplacement de flux : un dossier disparu entre-temps " +
                    "est signalé comme refusé, plus comme un succès.\n\n" +
                "- Providers : les annulations ne sont plus avalées par les replis non-lus et " +
                    "« Read later ».\n\n" +
                "- Build : R8 rétrécit enfin le code de l'application (`-keepnames` au lieu de " +
                    "`-keep`) ; l'APK release est plus petit. Nettoyage : paramètre `categoryId` " +
                    "mort de `syncDown`, deux commentaires périmés.",
                time = "23:27"
            )
        )
    ),
    ChangelogEntry(
        "1.26",
        listOf(
            ChangelogItem(
                "2026-11-25",
                "Audit complet : extraction, flux locaux, synchro et import corrigés",
                "- Article : l'extraction Readability refonctionne quand le serveur n'annonce pas " +
                    "de charset (frandroid, numerama, debian…) ; le corps de l'article précédent ne " +
                    "reste plus sous le titre du nouveau pendant un balayage ; sous « non-lus " +
                    "seuls », le balayage garde ses voisins et ne renvoie plus à la liste.\n\n" +
                "- Synchro : actualiser pendant une passe ne l'annule plus ; un profil Feedly " +
                    "injoignable est signalé comme un échec (plus de « terminé » vide) ; les " +
                    "clients cloud et les flux locaux ont un délai total ; le « Read later » est " +
                    "replongé par service (deux comptes du même service ne s'effacent plus) ; la " +
                    "réconciliation ne relit plus tous les non-lus à chaque paquet ; un lu ou une " +
                    "étoile posé pendant une réimportation n'est plus écrasé.\n\n" +
                "- Flux et comptes : une URL locale invalide n'arrête plus la synchro de tous les " +
                    "flux ; l'identifiant rendu par quickadd Inoreader est retenu ; un dossier " +
                    "fusionné n'est plus renommé à moitié.\n\n" +
                "- Données : import de sauvegarde transactionnel ; les statistiques de l'appareil " +
                    "ne sont plus masquées par `stats_since` importé seul ; Instapaper est " +
                    "réellement déconnecté (cookie hôte) ; les images panoramiques sont " +
                    "sous-échantillonnées (plus de bitmap à 29 Mo).\n\n" +
                "- Build : renommage des APK par variante (un build debug ne fabrique plus une " +
                    "fausse release) ; `local.properties` est lu pour les identifiants OAuth.\n\n" +
                "- Interface : la liste ne se recompose plus à chaque image de défilement ; " +
                    "l'export et l'import OPML passent hors du fil principal. `ReadingTimer` et " +
                    "deux requêtes DAO inutilisées sont supprimés.",
                time = "01:19"
            )
        )
    ),
    ChangelogEntry(
        "1.25",
        listOf(
            ChangelogItem(
                "2026-11-25",
                "Titre sur 3 lignes en vue compacte",
                "- Réglages → Listes d'articles : un interrupteur « Titre sur 3 lignes (vue " +
                    "compacte) » laisse le titre des articles s'étaler sur trois lignes au lieu " +
                    "de deux ; les autres vues ne changent pas.",
                time = "00:57"
            ),
            ChangelogItem(
                "2026-11-25",
                "Écran noir après un retour d'article trop rapide",
                "- Un article ne se dépile plus qu'une fois : deux retours rapprochés (molette " +
                    "très rapide, balayages en rafale) dépilaient l'article puis la liste sous " +
                    "lui, et l'écran restait noir jusqu'au redémarrage de l'application. Une " +
                    "pile de navigation vide rouvre désormais la page de départ.",
                time = "00:57"
            ),
            ChangelogItem(
                "2026-11-25",
                "Readability : Puissance Nintendo et News fr",
                "- Puissance Nintendo : l'extraction rendait le volet de connexion (10 <p> courts, " +
                    "masqué en CSS) à la place de l'article ; le corps, écrit en <div> nus, est " +
                    "désormais reconnu et les commentaires de fin d'article sont écartés.\n\n" +
                "- News fr (forums logic-sunrise) : c'était une réponse du fil qui était extraite, " +
                    "plus longue que le sujet ; le premier message du fil fait foi, et son texte " +
                    "sans paragraphes s'affiche quand même.",
                time = "00:57"
            ),
            ChangelogItem(
                "2026-11-25",
                "Un geste d'article, un seul axe",
                "- Un balayage gauche/droite commence : le contenu ne monte et ne descend plus " +
                    "pendant le geste, et le balayage haut/bas ne se déclenche plus en même " +
                    "temps (et inversement). Un geste diagonal suit l'axe dominant.",
                time = "00:57"
            ),
            ChangelogItem(
                "2026-11-25",
                "Journal : une seule date et heure par version",
                "- La date et l'heure d'une version s'affichent une fois, à côté de son numéro " +
                    "(celle de son dernier changement) ; les lignes de changements n'en portent " +
                    "plus, ce qui laisse toute la largeur au texte.",
                time = "00:57"
            )
        )
    ),
    ChangelogEntry(
        "1.24",
        listOf(
            ChangelogItem(
                "2026-11-24",
                "Audit : comptes, imports, synchronisation et recherche de sélection",
                "- Article : le menu de sélection du texte propose « Rechercher dans " +
                    "l'application » — la bibliothèque locale, dans le flux de l'article, lancée " +
                    "aussitôt.\n\n" +
                "- Comptes : supprimer un compte ne détruit plus un flux partagé avec un autre " +
                    "compte du même service (articles et étoiles locales conservés) et seules les " +
                    "images des articles supprimés quittent le cache — les autres flux gardent " +
                    "leurs images hors-ligne. Un compte reconnecté retrouve son tableau « Read " +
                    "later », et un jeton appartenant déjà à un autre compte du service est refusé " +
                    "même si l'identifiant stocké était vide.\n\n" +
                "- Sauvegarde : l'import lit le fichier choisi sous plafond (20 Mo, hors du fil " +
                    "principal) — un mauvais fichier ne ferme plus l'application ; l'OPML respecte " +
                    "le charset déclaré par le fichier ; la réparation d'un flux local se fait dans " +
                    "une transaction et l'échec d'écriture de la copie automatique est journalisé.\n\n" +
                "- Synchronisation : une continuation cyclique (serveur auto-hébergé) ne fait plus " +
                    "boucler « tout marquer lu » ni la réconciliation ; un tableau « Read later » " +
                    "tronqué par le plafond de pages n'est plus annoncé complet ; le total " +
                    "Inoreader ne compte plus les dossiers en double ; la poussée de la file relit " +
                    "une page au lieu de toute la file et interroge la base une fois par flux.\n\n" +
                "- Interface : Favoris a son propre compteur de pagination (défiler les favoris ne " +
                    "charge plus le flux principal en entier), une seule vidéo peut jouer à la fois, " +
                    "les identifiants Inoreader s'affichent réellement après enregistrement, le " +
                    "corps d'article ne se recompose plus à chaque image de balayage, et les barres " +
                    "de défilement passent toutes par le même dessin (le doublon est supprimé).\n\n" +
                "- Réglages : un DataStore corrompu est remplacé au lieu de faire planter chaque " +
                    "lancement ; la sonde Feedly espace et arrête ses essais ; la replanification de " +
                    "la synchro de fond et Instapaper ne perdent plus une annulation en silence.\n\n" +
                "- Tests : paquets de HTML, ordre des choix de portée, extension d'image copiée, " +
                    "jeton Feedly plausible, import d'abonnements tolérant.",
                time = "00:53"
            )
        )
    ),
    ChangelogEntry(
        "1.23",
        listOf(
            ChangelogItem(
                "2026-11-23",
                "Audit : synchronisation, lecture et réseau corrigés",
                "- Synchro : le renouvellement de jeton Inoreader est sérialisé (les 401 " +
                    "parallèles réutilisent le même jeton), la date de dernière synchro n'avance " +
                    "plus quand un compte a échoué, et les abonnements d'un premier chargement " +
                    "sont remplacés dans une transaction.\n\n" +
                "- Données lourdes : le HTML est relu par paquets dimensionnés (suppression d'un " +
                    "flux, préservation Readability, passe images), au lieu de 200 à 500 corps " +
                    "de 300 Ko qui saturaient la fenêtre de curseur Android.\n\n" +
                "- Recherche : « marquer tous les résultats lus » couvre toute la recherche, pas " +
                    "seulement les pages chargées à l'écran.\n\n" +
                "- Réglages : une synchro de fond restaurée est replanifiée tout de suite, et un " +
                    "changement de fréquence s'applique sans attendre la fin de l'ancien délai.\n\n" +
                "- Connexion : remplacer un jeton lève « session expirée », les identifiants " +
                    "Inoreader saisis s'appliquent aussi au worker de fond, et le retour OAuth " +
                    "n'accepte que Feedly et Inoreader.\n\n" +
                "- Lecture : une rotation ne compte plus une seconde visite (heure d'arrivée et " +
                    "temps déjà lu conservés, mise à jour sans jamais raccourcir la visite).\n\n" +
                "- Réseau : le charset déclaré par un flux est respecté, une entrée malformée " +
                    "n'emporte plus tout le flux, la pagination « Read later » est plafonnée, et " +
                    "une image trop lourde libère sa connexion.\n\n" +
                "- Interface : le journal et les réglages partagent une seule barre de défilement. " +
                    "Le renommage des APK ne recopie plus un fichier après une compilation cassée.",
                time = "23:44"
            )
        )
    ),
    ChangelogEntry(
        "1.22",
        listOf(
            ChangelogItem(
                "2026-11-22",
                "Session expirée annoncée tôt, et comptes à égalité",
                "- Session expirée : avec un seul compte connecté, le bandeau le signale dès le " +
                    "début de la synchronisation (et dès le refus reçu, s'il tombe en route) au " +
                    "lieu d'attendre le message final ; le raccourci « Reconnecter » est là tout " +
                    "de suite. Le bandeau ne se referme plus tout seul : il reste tant que la " +
                    "session n'est pas rétablie, et revient sur les écrans de contenu s'il a été " +
                    "fermé pour ouvrir la page de connexion.\n\n" +
                "- Plusieurs comptes : l'annonce attend la fin de la synchronisation des autres " +
                    "(leurs étapes défilent dans le même bandeau), puis reste affichée de la même " +
                    "façon.\n\n" +
                "- Comptes à égalité : plus de « compte actif » ni de bouton radio dans l'écran " +
                    "Comptes — chaque compte affiche son nombre de flux et tous sont synchronisés " +
                    "à chaque passe. La phrase « le compte actif est celui qui est synchronisé en " +
                    "premier » disparaît (elle était fausse : les comptes partent en parallèle). " +
                    "Le réglage interne `active_account` et le code mort qui l'accompagnait sont " +
                    "retirés ; le repli historique provider/token reste tenu par le premier " +
                    "compte.",
                time = "00:12"
            )
        )
    ),
    ChangelogEntry(
        "1.21",
        listOf(
            ChangelogItem(
                "2026-11-21",
                "Audit : sécurité des connexions, données des comptes et confort de lecture",
                "- Connexion : plus de cookie de session Inoreader dans les journaux et en-tête du " +
                    "compte masqué ; les pages de connexion ne chargent que du web (ni fichier, ni " +
                    "intent, ni javascript:), le retour OAuth fonctionne comme avant.\n\n" +
                "- Recherche : « % » et « _ » sont cherchés comme du texte ; l'étoile s'affiche et " +
                    "se retire dans les résultats.\n\n" +
                "- Flux locaux : une entrée sans date reste sans date, Atom retient le lien " +
                    "« alternate », une page HTML répondant 200 est signalée comme flux invalide, " +
                    "et les articles sont écrits par paquets (plus de plafond global entre flux).\n\n" +
                "- Historique : la pagination ne jette plus la page qui traverse la fenêtre — un " +
                    "flux Inoreader ou FreshRSS pouvait arriver vide.\n\n" +
                "- « À lire plus tard » : un tableau vidé chez le compte retire les marques " +
                    "locales, y compris pour les flux qu'on ne suit plus ; supprimer un compte " +
                    "n'efface plus celles du compte jumeau du même service.\n\n" +
                "- Abonnements : un flux suivi par deux comptes du même service garde un " +
                    "propriétaire stable et se désabonne chez tous ceux qui le suivent ; ajout et " +
                    "retrait passent sous le verrou de synchronisation.\n\n" +
                "- Lecture hors-ligne : une poussée ratée (quota, réseau) ne fait plus rouvrir les " +
                    "articles lus à la descente suivante.\n\n" +
                "- Article : chronomètre crédité au bon article, blocs vidéo propres à chaque " +
                    "article, une extraction terminée pendant un balayage n'écrase plus l'écran, " +
                    "découpage du texte hors du fil principal.\n\n" +
                "- Dossiers : renommer un dossier fusionné agit vraiment ; créer un nom existant le " +
                    "réutilise ; déconnexion nettoyée en une transaction, synchro en cours attendue.\n\n" +
                "- Confort : Favoris garde son jeu au démarrage, voisins de balayage corrects, " +
                    "« Vider le cache » confirmé, curseurs des Réglages enregistrés au relâchement, " +
                    "sonde Inoreader espacée et bornée.\n\n" +
                "- Sauvegardes : copie automatique sous verrou et anti-résurrection, format non " +
                    "entier refusé, préférences de l'appareil jamais restaurées, décision de " +
                    "restauration testée ; miniatures perdues nommées ; OPML sans caractères de " +
                    "contrôle.\n\n" +
                "- Build : vrai wrapper Gradle, deux dépendances inutilisées et deux préférences " +
                    "mortes retirées.",
                time = "00:47"
            )
        )
    ),
    ChangelogEntry(
        "1.20",
        listOf(
            ChangelogItem(
                "2026-11-18",
                "Synchronisation en arrière-plan, sans ouvrir l'application",
                "- Réglages → « Synchronisation en arrière-plan » : un curseur de 0 (désactivée, " +
                    "par défaut) à 24 heures, pour une passe automatique application fermée — " +
                    "mêmes articles, images et « Read later » que le bouton, sans rien à l'écran. " +
                    "Android décide du moment exact, et la passe saute si une synchronisation " +
                    "s'est bien finie il y a moins de l'intervalle choisi.\n\n" +
                    "- « Wi-Fi uniquement » s'applique aussi à ces passes : hors Wi-Fi, elles " +
                    "attendent le réseau.\n\n" +
                    "- Le temps de lecture des statistiques ne compte plus que l'application au " +
                    "premier plan : il s'arrête dès qu'on ouvre Chrome (ou qu'on éteint l'écran, " +
                    "ou qu'on passe à une autre application) et reprend au retour sur l'article. " +
                    "Un aller-retour reste une seule lecture, mais son temps — auparavant compté " +
                    "en entier, navigateur et nuit d'écran éteint compris — n'est plus gonflé.",
                time = "16:58"
            )
        )
    ),
    ChangelogEntry(
        "1.19",
        listOf(
            ChangelogItem(
                "2026-11-18",
                "Liste sans plantage, et balayages haut/bas qui se voient dans un article",
                "- Les listes ne lisent plus le texte des articles : seulement les informations " +
                    "affichées (titre, source, date, image, lu/non-lu, étoile). Une page de 200 " +
                    "articles portait les deux versions du texte, et la mémoire de lecture " +
                    "d'Android (environ 2 Mo) débordait : la ligne qui ne tenait plus était " +
                    "illisible et l'application se fermait. L'écran article relit, lui, le texte " +
                    "complet par son identifiant, comme avant.\n\n" +
                    "- Effet de bord bienvenu : la liste s'ouvre plus vite et occupe moins de " +
                    "mémoire, puisque les textes des articles ne sont plus chargés pour rien.\n\n" +
                    "- Dans un article, les balayages haut et bas emmènent la page avec le doigt, " +
                    "comme les balayages horizontaux : on voit que le geste va faire quelque " +
                    "chose avant de le relâcher. L'icône de ce qui va se déclencher s'affiche " +
                    "pendant le geste, dans les quatre sens : sombre tant que la course est trop " +
                    "courte, en couleur d'accentuation dès que le relâchement agira. Le seuil est " +
                    "de 300 px pour le haut et le bas, 120 px pour la gauche et la droite.\n\n" +
                    "- Sur du texte sélectionné, un appui à côté du menu le referme ; l'appui " +
                    "suivant retire la sélection, sans avoir à toucher les poignées.",
                time = "00:26"
            )
        )
    ),
    ChangelogEntry(
        "1.18",
        listOf(
            ChangelogItem(
                "2026-11-17",
                "Article complet, et flèche « descendre » jusqu'au plus ancien non lu",
                "- Une extraction ne prend plus une colonne « derniers articles » pour le corps : " +
                    "les blocs dont plus de la moitié du texte est fait de liens sont écartés. Sur " +
                    "MacGeneration, l'article du sondage AirPods affichait la liste des titres " +
                    "voisins.\n\n" +
                    "- Quand le conteneur retenu englobe l'article et sa colonne latérale, c'est " +
                    "l'article qui est gardé : la liste des derniers articles ne suit plus le " +
                    "texte à la fin.\n\n" +
                    "- La flèche « descendre » atteint le plus ancien non lu du flux entier, et non " +
                    "plus seulement de la page chargée : les pages suivantes sont demandées tant " +
                    "que la base annonce un non-lu plus ancien. Le deuxième appui va tout en bas, " +
                    "la flèche du haut toujours tout en haut.",
                time = "23:30"
            )
        )
    ),
    ChangelogEntry(
        "1.17",
        listOf(
            ChangelogItem(
                "2026-11-17",
                "Synchronisation : moins d'attente et moins de réseau",
                "- Les comptes et les flux locaux se synchronisent en même temps, le provisionnement " +
                    "des flux se fait trois à la fois et la réconciliation des états lus ne s'ajoute " +
                    "plus devant le reste. Un serveur qui ne répond pas n'est plus retenté (seuls un " +
                    "429 ou un 5xx le sont : eux ont répondu).\n\n" +
                    "- La tête ne redemande plus un mois d'articles et leur HTML : elle demande ce qui " +
                    "a pu changer depuis la dernière synchronisation, moins un jour de marge. Un " +
                    "historique réglé au-delà d'un mois ne demande plus à Feedly une date qu'il " +
                    "refuse (borne à 31 jours).\n\n" +
                    "- Lire plusieurs articles d'affilée ne déclenche plus une poussée réseau par " +
                    "article : une seule pour tout le lot.\n\n" +
                    "- Le balayage des miniatures orphelines ne passe qu'une fois par synchronisation, " +
                    "et son calcul des noms est tombé de 2,8 s à 40 ms : les vignettes déjà " +
                    "téléchargées gardent le même nom.\n\n" +
                    "- Les images se téléchargent en parallèle (la file d'OkHttp ne laissait que cinq " +
                    "requêtes par hôte), une vignette n'est plus lue entière en mémoire (décodage en " +
                    "flux), et un JPEG n'est plus scanné pour sa transparence : il ne peut pas en " +
                    "avoir.\n\n" +
                    "- La réconciliation des états lus suit les événements de lecture de Feedly : un " +
                    "appel au lieu de 12 à 15 pages, avec un contrôle complet toutes les six heures. " +
                    "Un article lu sur un autre appareil n'échappe plus au passage quand un nouvel " +
                    "article arrive en même temps.\n\n" +
                    "- Le marquage de masse part par paquets de 500 identifiants au lieu de 100 : " +
                    "cinq fois moins d'appels pour « tout marquer lu ».",
                time = "22:12"
            )
        )
    ),
    ChangelogEntry(
        "1.16",
        listOf(
            ChangelogItem(
                "2026-11-15",
                "Flux et dossiers : ajout, désabonnement, ordre",
                "- Une icône « ajouter un flux » (logo RSS et « + ») rejoint la barre de l'Accueil, " +
                    "le menu d'un dossier et l'écran Comptes. La fenêtre demande l'URL puis « Ajouter " +
                    "chez » : Local, ou le compte voulu. Feedly, Inoreader et FreshRSS sont abonnés " +
                    "pour de vrai — le flux part chez le compte avant d'être écrit sur l'appareil — et " +
                    "« Se désabonner », dans le menu d'un flux, le retire aussi du compte, sans quoi " +
                    "la synchronisation suivante le ramenait. Confirmation et résultat nomment le " +
                    "compte ; un refus ne laisse rien derrière lui.\n\n" +
                    "- Le désabonnement s'annonce dans le bandeau du bas, étape par étape (retrait chez " +
                    "le compte, puis suppression des articles et des images de l'appareil).\n\n" +
                    "- « Monter » et « Descendre » suivent la liste affichée, flux comme dossiers : un " +
                    "dossier fusionné (même nom sur deux comptes) ne bougeait pas, ou faisait sauter " +
                    "plusieurs lignes, et les flux masqués par le filtre « sans non-lus » sont " +
                    "désormais sautés proprement. L'ordre des dossiers part chez Feedly ; Inoreader " +
                    "n'en a pas.",
                time = "22:28"
            )
        )
    ),
    ChangelogEntry(
        "1.15",
        listOf(
            ChangelogItem(
                "2026-11-14",
                "Synchronisation : file débloquée, comptes en échec nommés",
                "- Hors ligne, marquer des articles lus ne tente plus le réseau article par article " +
                    "(un envoi groupé, puis la file.) Une erreur réseau ne fait plus retomber l'envoi " +
                    "à l'unité : seul un refus du service le justifie.\n\n" +
                    "- Un compte dont la session est morte ne bloque plus les autres : ses actions " +
                    "restent en file pour la reconnexion, la passe continue avec les comptes " +
                    "suivants, et le bandeau propose « Reconnecter ».\n\n" +
                    "- Un compte en échec (délai dépassé, DNS, HTTP 500) est nommé dans le message " +
                    "final au lieu d'annoncer « Synchronisation terminée ».\n\n" +
                    "- Une synchro remplacée (tirage répété vers le bas, déconnexion) n'affiche plus " +
                    "« Échec de synchronisation : vérifiez la connexion ».\n\n" +
                    "- Le registre des comptes est écrit sous verrou : une reconnexion et un " +
                    "renouvellement de jeton simultanés ne perdent plus l'un des deux.",
                time = "16:20"
            ),
            ChangelogItem(
                "2026-11-14",
                "Données : transactions, index, mémoire",
                "- Dossiers et abonnements d'un compte sont remplacés en une seule transaction : " +
                    "un processus tué entre l'effacement et la réinsertion ne laisse plus un compte " +
                    "sans abonnements ni des flux détachés de leurs dossiers.\n\n" +
                    "- Désabonnement d'un flux et déconnexion : l'ordre des suppressions ne laisse " +
                    "plus d'articles orphelins, et les articles sans flux sont retirés en fin de " +
                    "synchronisation.\n\n" +
                    "- Index manquants ajoutés (file de synchronisation, `imageUrl`) : migration " +
                    "9 → 10. La file n'est plus balayée en entier à chaque lecture, et le nettoyage " +
                    "des miniatures ne relit plus le HTML des articles.\n\n" +
                    "- Passe images, écran Doublons et restauration : les colonnes lourdes sont " +
                    "lues par paquets, et les listes d'identifiants découpées (limite SQLite des " +
                    "anciens Android).\n\n" +
                    "- La page d'un article est analysée une fois au lieu de trois, et le choix du " +
                    "corps se calcule en un parcours : plus de O(n²) sur les longues pages.\n\n" +
                    "- L'article complet extrait et la date de passage en lu survivent à la " +
                    "resynchronisation : « passés en lu sans ouvrir » ne retombe plus à zéro et " +
                    "l'extraction n'est plus à refaire.",
                time = "16:20"
            )
        )
    ),
    ChangelogEntry(
        "1.14",
        listOf(
            ChangelogItem(
                "2026-11-14",
                "Inoreader : les non-lus de plus de 30 jours ne se referment plus",
                "Inoreader balaie lui aussi les articles non lus : passé 30 jours, il les marque " +
                    "lus de lui-même, et son aide précise qu'un article plus vieux reste lu quoi " +
                    "qu'on fasse. PressIA applique donc la même borne que pour Feedly (31 jours) : " +
                    "au-delà, l'état local des articles déjà connus est conservé et la " +
                    "réconciliation ne les referme plus. FreshRSS et les flux locaux, qui ne " +
                    "balayent rien, restent sans borne. Le réglage « Garder non lu au-delà des " +
                    "31 jours » coupe ce garde-fou pour les deux services ; le service, lui, les " +
                    "tient de toute façon pour lus — c'est l'application qui les garde non lus.",
                time = "01:15"
            ),
            ChangelogItem(
                "2026-11-14",
                "Supprimer un dossier le supprime aussi chez le compte",
                "La corbeille du dossier ne touchait que les dossiers locaux : un dossier d'un " +
                    "compte restait sur le serveur et revenait à la synchronisation suivante. Elle " +
                    "part désormais chez le compte (Feedly supprime le dossier, Inoreader et " +
                    "FreshRSS en retirent l'étiquette de chaque flux, et le service efface celle " +
                    "qui reste vide). Les flux restent abonnés et repassent dans « Flux sans " +
                    "dossier ». Un refus du compte laisse le dossier en place et le dit.",
                time = "01:15"
            )
        )
    ),
    ChangelogEntry(
        "1.13",
        listOf(
            ChangelogItem(
                "2026-11-13",
                "Dossiers : créés chez le compte, déplacements qui tiennent",
                "- Déplacer un flux dans un dossier ne tenait que jusqu'à la synchronisation " +
                    "suivante, qui réécrivait son dossier avec ce que disait le compte : le " +
                    "déplacement part désormais chez le service (Feedly réécrit l'abonnement, " +
                    "Inoreader et FreshRSS changent l'étiquette), et un refus du compte laisse le " +
                    "flux en place avec un message. Un dossier qui n'existe que dans l'application " +
                    "est créé chez le compte du premier flux qu'on y range.\n\n" +
                    "- Créer un dossier demande **dans quel compte** il doit vivre dès qu'il y a un " +
                    "choix, et il y est créé vide (Feedly le garde ; Inoreader ne garde pas de " +
                    "dossier vide, il le reçoit au premier flux rangé dedans) ; le renommer part " +
                    "aussi chez le compte. Dans « Déplacer vers un dossier », le compte s'affiche " +
                    "en petit sous chaque dossier, en lignes plus serrées.",
                time = "00:38"
            )
        )
    ),
    ChangelogEntry(
        "1.12",
        listOf(
            ChangelogItem(
                "2026-11-12",
                "Flèche « descendre » : jusqu'au dernier article du flux",
                "- La liste des articles est paginée : la flèche du bas s'arrêtait au dernier " +
                    "article chargé (200), et il fallait la represser pour chaque page suivante. " +
                    "Elle demande maintenant les pages en descendant et se pose sur le dernier " +
                    "article du périmètre affiché (dossier, flux, Favoris, résultats de " +
                    "recherche). L'arrêt sur le dernier non-lu reste le premier appui, sauf " +
                    "quand plus aucun article lu ne suit. Vers le haut, rien ne change : les " +
                    "pages s'ajoutent en dessous, le haut de la liste est déjà le plus récent.",
                time = "23:54"
            )
        )
    ),
    ChangelogEntry(
        "1.11",
        listOf(
            ChangelogItem(
                "2026-11-12",
                "Durée d'historique : les articles plus vieux partent vraiment",
                "- « Durée d'historique hors favoris » ne bornait que ce que la synchronisation " +
                    "remontait : un article déjà enregistré y restait indéfiniment, seul le quota " +
                    "par flux le faisait partir. Le réglage est désormais une borne de rétention : " +
                    "à chaque synchronisation, les articles plus vieux que la fenêtre sont " +
                    "supprimés de l'application (favoris et « à lire plus tard » conservés, comme " +
                    "les articles sans date). Le texte d'aide du réglage le dit.",
                time = "23:21"
            )
        )
    ),
    ChangelogEntry(
        "1.10",
        listOf(
            ChangelogItem(
                "2026-11-12",
                "FreshRSS : serveur personnel pris en charge",
                "- Un troisième agrégateur : FreshRSS, auto-hébergé. Il se connecte par l'adresse " +
                    "de son serveur, un identifiant et un mot de passe (Comptes → Se connecter à " +
                    "un serveur FreshRSS), échangés contre le jeton de son API Google Reader — " +
                    "qui doit être active pour l'utilisateur ; le mot de passe n'est pas conservé. " +
                    "Tout le reste est commun avec Inoreader : dossiers, abonnements, articles, " +
                    "lu/non-lu poussé, marquage de masse réversible, miniatures et images, " +
                    "réconciliation, session expirée signalée avec retour sur Comptes. L'étoile " +
                    "PressIA écrit dans les favoris du serveur, et l'écran Favoris gagne " +
                    "l'ensemble « Favoris - FreshRSS ». Un serveur sans certificat se saisit avec " +
                    "« http:// » devant l'adresse.",
                time = "00:57"
            )
        )
    ),
    ChangelogEntry(
        "1.9",
        listOf(
            ChangelogItem(
                "2026-11-12",
                "Recherche de l'écran À propos : termes surlignés",
                "- La recherche retient un sujet dès que son titre ou son résumé contient le terme, " +
                    "et le terme y est maintenant surligné — toutes ses occurrences, casse ignorée. " +
                    "On voit donc d'un coup d'œil pourquoi un sujet est là, le mot n'apparaissant " +
                    "parfois qu'au bout du paragraphe. Le surlignage suit le thème et le fond choisi.",
                time = "00:10"
            )
        )
    ),
    ChangelogEntry(
        "1.8",
        listOf(
            ChangelogItem(
                "2026-11-12",
                "Import et export OPML des flux locaux",
                "- L'écran Sauvegarde/Restauration importe et exporte un fichier OPML, le format " +
                    "d'échange des abonnements RSS (Feedly, Inoreader, FreshRSS). Chaque flux du " +
                    "fichier devient un flux local, rangé dans son dossier — créé au besoin — et " +
                    "sa première synchronisation suit l'import. Un flux déjà abonné — chez un " +
                    "compte comme en local, même écrit autrement — est laissé tel quel et compté, " +
                    "si bien que réimporter l'export d'un service connecté ne crée aucun doublon. " +
                    "L'export écrit les flux locaux groupés par dossier, avec les entités XML " +
                    "échappées : les abonnements d'un compte n'y figurent pas, puisque le service " +
                    "sait déjà les exporter.",
                time = "00:02"
            )
        )
    ),
    ChangelogEntry(
        "1.7",
        listOf(
            ChangelogItem(
                "2026-11-11",
                "Rappel de sauvegarde quand des réglages ont changé",
                "- Une modale « Pense à sauvegarder » paraît au lancement quand des réglages ont " +
                    "changé depuis le dernier export ou import (à défaut depuis l'installation), au " +
                    "plus une fois par mois. Une installation neuve n'affiche rien : l'état du " +
                    "premier lancement sert de référence, et le rappel attend une vraie " +
                    "modification. L'empreinte des réglages est propre à l'appareil (options " +
                    "sauvegardées, sans les jetons ni l'état de session) ; exporter ou importer " +
                    "repose la référence, donc sauvegarder fait taire le rappel.",
                time = "23:36"
            )
        )
    ),
    ChangelogEntry(
        "1.6",
        listOf(
            ChangelogItem(
                "2026-11-11",
                "Journal des modifications : en-tête allégé",
                "- La page s'ouvre directement sur le décompte des changements : le titre, la " +
                    "version installée avec sa date de build et le rappel « Toucher le numéro de " +
                    "version… » sont retirés. La version reste accessible là où on la touchait " +
                    "(bas du tiroir, écran À propos), et le décompte des changements est toujours " +
                    "en tête de page.",
                time = "23:05"
            ),
            ChangelogItem(
                "2026-11-11",
                "Sauvegarde : un fichier d'un format plus récent est refusé",
                "- Le fichier de sauvegarde porte depuis toujours sa version de format " +
                    "(« backupVersion »), mais personne ne la lisait : une version ancienne de " +
                    "l'application restaurait un fichier récent en silence et en moins, les " +
                    "sections et les réglages qu'elle ne connaît pas étant simplement ignorés. " +
                    "Le format est maintenant vérifié à l'ouverture : au-delà de ce que cette " +
                    "version sait lire, l'import est refusé avec un message clair plutôt que " +
                    "partiellement appliqué, et ce message nomme la version qui a écrit le " +
                    "fichier comme la version courante (« sauvegarde de la version 1.9 " +
                    "(format 2) ; cette version-ci (1.6) ne sait pas la lire »). Un fichier sans " +
                    "ce champ reste accepté (ceux d'avant " +
                    "le versionnage valent la version 1). La copie automatique, elle, n'est " +
                    "simplement pas réimportée. Rien ne change pour les fichiers au format courant.",
                time = "23:05"
            ),
            ChangelogItem(
                "2026-11-11",
                "Avertissements de compilation corrigés",
                "- Les trente avertissements du compilateur sont traités : icônes déplacées vers leurs " +
                    "variantes « AutoMirrored » (flèche de retour, Readability, liste, annuler, " +
                    "ouvrir dans un navigateur, déplacer vers un dossier) — elles se retournent d'elles-" +
                    "mêmes en lecture droite-à-gauche —, `KeyboardOptions` construit avec " +
                    "`autoCorrectEnabled`, `LocalLifecycleOwner` lu depuis `lifecycle-runtime-compose` " +
                    "et opt-in déclaré là où le code emploie volontairement une API expérimentale " +
                    "(cache disque de Coil, `flatMapLatest`). Une condition devenue toujours vraie " +
                    "dans le plein écran vidéo est retirée. Rien ne change à l'écran.",
                time = "23:05"
            ),
            ChangelogItem(
                "2026-11-11",
                "Miniatures orphelines : nettoyage à chaque synchronisation",
                "- Les fichiers de `filesDir/thumbs` qu'aucun article ne réclame (image du flux " +
                    "remplacée, passe de téléchargement interrompue, article retiré hors des chemins " +
                    "qui purgeaient déjà) s'accumulaient jusqu'au prochain dépassement de quota. " +
                    "`gcThumbs()` passe désormais à la fin de chaque synchronisation, une fois la " +
                    "table des articles à jour, et le journal dit combien de fichiers il a retirés. " +
                    "Mesuré au premier passage : 10 fichiers.",
                time = "23:05"
            ),
            ChangelogItem(
                "2026-11-11",
                "Suppression d'un compte : ses favoris partent avec lui",
                "- Les articles du tableau « Read later » d'un compte supprimé gardaient le marquage " +
                    "du service : ceux d'un flux encore abonné (autre compte, flux local) restaient " +
                    "dans « Tous les favoris », et le jeu du service disparaissait du sélecteur " +
                    "faute de compte — ils n'étaient donc plus atteignables nulle part. La " +
                    "suppression du compte efface maintenant le marquage de son service " +
                    "(`clearLaterOf`). Vérifié sur une copie de la base : 20 favoris → 18, les deux " +
                    "articles Inoreader retirés.",
                time = "23:05"
            ),
            ChangelogItem(
                "2026-11-11",
                "Miniatures : les images transparentes gardent leur PNG",
                "- Une image dont les pixels sont vraiment transparents (logos, illustrations) est " +
                    "maintenant enregistrée en PNG au lieu d'être aplatie sur fond blanc en JPEG ; " +
                    "les autres restent en JPEG — une photo livrée en PNG RGBA opaque pèserait dix " +
                    "fois plus. Les deux extensions cohabitent dans le cache (`<empreinte>.jpg` ou " +
                    "`.png`) : recherche et nettoyage des orphelines connaissent les deux. Vérifié " +
                    "sur l'émulateur avec un logo transparent servi en local : miniature « .png » de " +
                    "264 octets ; un PNG opaque du même lot reste en « .jpg ».",
                time = "23:05"
            ),
            ChangelogItem(
                "2026-11-11",
                "Balayage d'un article à l'autre : la suite des voisins se charge au besoin",
                "- Les voisins du balayage s'arrêtaient au 400e article du périmètre alors que la " +
                    "liste en affiche jusqu'à 2000 : passé cette borne, le geste annonçait « pas " +
                    "d'article plus ancien » et revenait à la liste. En approchant du bout, la suite " +
                    "est demandée (400 identifiants de plus, la requête ne lit que les " +
                    "identifiants) jusqu'au plafond de la liste. Rien ne change dans les premiers " +
                    "articles.",
                time = "23:05"
            ),
            ChangelogItem(
                "2026-11-11",
                "Liste d'articles paginée : plus de plafond à 2000",
                "- La liste charge désormais 200 articles puis la page suivante en approchant du " +
                    "bas (flux principal comme Favoris), au lieu de tout charger d'un coup jusqu'à " +
                    "2000. Une grosse bibliothèque tient donc en mémoire par tranches, et le " +
                    "balayage d'un article à l'autre continue aussi loin que le périmètre va. " +
                    "Changer de flux, de filtre non-lus ou de jeu de favoris repart de la première " +
                    "page.",
                time = "23:05"
            ),
            ChangelogItem(
                "2026-11-11",
                "Vidéo : le lecteur ne se compose qu'à l'appui",
                "Le bloc vidéo suivait deux logiques : l'iframe YouTube composait d'emblée " +
                    "`YoutubePlayer` (avec son propre état « lecture lancée » et sa propre " +
                    "affiche), là où un fichier média attendait l'appui dans `VideoPlayer`. " +
                    "`VideoPlayer` porte maintenant l'affiche et le seul état de lecture pour les " +
                    "deux cas, et `YoutubePlayer` n'est composé — donc la WebView et la page " +
                    "d'intégration ne sont créées — qu'une fois le bloc touché. Une vidéo " +
                    "personne ne regarde ne charge plus rien. Le titre sous la vidéo reste " +
                    "affiché avant l'appui (il ouvre YouTube), et sa requête est la même qu'avant.",
                time = "23:05"
            )
        )
    ),
    ChangelogEntry(
        "1.5",
        listOf(
            ChangelogItem(
                "2026-11-11",
                "Balayages haut et bas dans un article : action réglable, navigation par défaut",
                "- En bas d'un article, un balayage vers le haut ouvre l'article plus ancien ; en " +
                    "haut, un balayage vers le bas ouvre l'article plus récent. Ailleurs, le geste " +
                    "continue de faire défiler l'article : il ne compte qu'une fois le bord atteint.\n" +
                    "- Ces deux sens se règlent comme les balayages gauche et droite (Réglages → Dans " +
                    "un article) : article plus ancien, article plus récent, Favoris, Lu/non-lu, " +
                    "Partager, Instapaper, Recherche ou Aucun. Sans article voisin dans ce sens, un " +
                    "message le dit et le retour ramène à la liste, comme pour les balayages " +
                    "gauche et droite.",
                time = "01:37"
            )
        )
    ),
    ChangelogEntry(
        "1.4",
        listOf(
            ChangelogItem(
                "2026-11-11",
                "Images : menu d'appui long (copier l'image), zoom au double appui dans la visionneuse",
                "- Dans un article comme dans l'image ouverte en plein écran, un appui long sur une " +
                    "image ouvre un menu : « Copier l'image », « Partager » et « Rechercher sur " +
                    "Internet » (Google Lens, qui cherche à partir de l'image). « Copier l'image » " +
                    "pose l'image elle-même sur le presse-papiers, et « Partager » envoie le fichier " +
                    "de l'image : elle se colle ou s'envoie comme une photo, sans passer par son " +
                    "adresse. L'appui simple continue d'ouvrir l'image en plein écran, et le double " +
                    "appui garde son action.\n" +
                    "- Visionneuse : le double appui zoome (2,5×), un second double appui dézoome, et " +
                    "un double appui maintenu puis glissé règle le zoom au doigt tant qu'il n'est " +
                    "pas relevé. Le déplacement d'une image zoomée suit désormais le doigt : il " +
                    "fallait tirer cinq fois plus loin à 5× (mesuré : 300 px de doigt = 300 px " +
                    "d'image).",
                time = "01:11"
            )
        )
    ),
    ChangelogEntry(
        "1.3",
        listOf(
            ChangelogItem(
                "2026-11-11",
                "Inoreader : tout marquer lu réversible, étoile = « Read later », Favoris par compte",
                "- « Tout marquer lu » n'emploie plus le « tout comme lu » de l'API Inoreader : ce dernier " +
                    "avance la borne du flux et le service refuse ensuite de rouvrir un article plus " +
                    "ancien, si bien que l'annulation ne tenait que jusqu'à la synchronisation suivante. " +
                    "Les articles non lus du périmètre sont marqués lus sur le serveur par lots : " +
                    "« Annuler » (pastille en bas ou flèche de la barre) les rouvre aussi côté Inoreader, " +
                    "et les étiquettes coûtent un appel par page de file au lieu d'un par article.\n" +
                    "- Un article Inoreader mis en favori rejoint le tableau « Read later » du compte " +
                    "(l'étiquette « starred », que le site Inoreader nomme « Read later ») ; le retirer " +
                    "l'en retire, et le tableau redescend à la synchronisation. Une étoile posée sur le " +
                    "site apparaît donc dans les Favoris, et inversement. Les favoris des flux locaux " +
                    "restent locaux.\n" +
                    "- Le filtre des Favoris distingue « À lire plus tard - Feedly » et « À lire plus tard - " +
                    "Inoreader » : chaque tableau ne montre que les articles de son compte, y compris " +
                    "ceux d'un flux désabonné. L'entrée n'apparaît que si le compte est connecté, et le " +
                    "déconnecter ramène le filtre à « Tous les favoris », qui reste la réunion des " +
                    "étoiles PressIA et des tableaux.\n" +
                    "- La provenance du tableau est rangée avec l'article (mise à jour de la base) : la " +
                    "synchronisation suivante réimporte une fois chaque tableau pour la poser.",
                time = "00:14"
            )
        )
    ),
    ChangelogEntry(
        "1.2",
        listOf(
            ChangelogItem(
                "2026-11-10",
                "Téléchargement des images : le compteur avance même quand une image échoue",
                "- Synchronisation, étape « Téléchargement des images… n/total » : le compteur " +
                    "n'avançait que sur les images réussies. Il se figeait donc au nombre de " +
                    "réussites (« 42/78 ») pendant que les images restantes épuisaient leur " +
                    "délai (30 s chacune, six à la fois) — la synchronisation semblait bloquée " +
                    "alors qu'elle avançait. Chaque image terminée compte désormais, échec " +
                    "compris, et le compteur atteint toujours le total ; les images non " +
                    "récupérées restent annoncées en fin de synchronisation, avec leur détail. " +
                    "Délai resserré : 5 s quand l'image ne répond pas, 20 s au total quand " +
                    "elle répond mais descend lentement. Le total, lui, est normal : il compte " +
                    "les images (une à deux par article), pas les articles.",
                time = "14:14"
            )
        )
    ),
    ChangelogEntry(
        "1.1",
        listOf(
            ChangelogItem(
                "2026-11-10",
                "Délai de bascule réglable, progression des marquages groupés, version 1.x",
                "- Mode automatique : le délai de bascule devient un réglage (1 à 20 s, 3 s par " +
                    "défaut, au lieu de 5 s fixes). Comme le seuil, il s'applique dès qu'on le " +
                    "modifie — l'écouteur du capteur n'était enregistré qu'une fois et gardait " +
                    "l'ancienne valeur jusqu'au redémarrage.\n" +
                    "- Marquage groupé qui part article par article (annulation d'un « tout marquer " +
                    "lu », compte sans marquage de masse, favoris exclus) : une barre en bas montre " +
                    "l'envoi au serveur dès 10 articles, une étape par compte (Feedly, Inoreader). " +
                    "Elle ne repart pas de zéro si l'on annule pendant l'envoi, et les marquages pas " +
                    "encore partis sont annulés — le serveur ne les voit jamais.\n" +
                    "- Version : le numéro avance désormais par version mineure (1.1, 1.2…) au lieu " +
                    "du correctif 1.0.x.",
                time = "02:12"
            )
        )
    ),
    ChangelogEntry(
        "1.0.53",
        listOf(
            ChangelogItem(
                "2026-11-10",
                "Menu de sélection au bon endroit, recherche complète, échecs de synchro détaillés",
                "- Menu de sélection : écart constant de 40 dp avec le doigt, au-dessus quand il y a " +
                    "la place, sinon dessous — il ne couvre plus la ligne touchée. Compose 1.7 " +
                    "fournit un rectangle de sélection décalé de ~65 dp vers le haut (mesuré à " +
                    "l'écran), d'où un menu posé plusieurs lignes trop haut.\n" +
                    "- Le même menu (copier, tout sélectionner, rechercher, traduire) sert aussi à " +
                    "l'À propos et au journal des modifications, dont le texte devient sélectionnable.\n" +
                    "- Recherche : les résultats arrivent par pages de 200 au défilement (le compte " +
                    "affiche « 200+ » tant qu'il en reste) ; l'état (requête, portée, option) survit " +
                    "à l'ouverture d'un article ; choisir une portée referme le panneau et relance " +
                    "la recherche en cours ; l'œil annonce « Seulement les non-lus » ou « Tous les " +
                    "résultats » ; après un marquage groupé, « annuler » reste visible même quand " +
                    "les lus sont masqués et rétablit la liste.\n" +
                    "- Fin de synchronisation : un échec par compte (session expirée, quota, réseau) " +
                    "est conservé et nommé, et le bouton « Voir le détail » ouvre une modale qui " +
                    "liste les comptes en échec et les images non récupérées.\n" +
                    "- En-tête d'article : le compte (Feedly, Inoreader, Local) est affiché à côté " +
                    "du nom du flux, en gris foncé — le nom du flux reste en couleur primaire.\n" +
                    "- Miniature d'article : la première image jointe est retenue (la dernière " +
                    "l'emportait, à rebours du flux).\n" +
                    "- Balayage d'article : la liste des voisins est bornée à 400 identifiants, " +
                    "comme les articles collants de la session.\n" +
                    "- WorkManager est retiré : plus rien ne planifie de synchronisation (elle ne " +
                    "tourne qu'application ouverte).",
                time = "00:55"
            )
        )
    ),
    ChangelogEntry(
        "1.0.52",
        listOf(
            ChangelogItem(
                "2026-11-09",
                "Feedly sans plafond, images par priorité, extraction neutre",
                "- Feedly « tout marquer lu » : l'énumération des non-lus va jusqu'à épuisement " +
                    "(plus de plafond à 5000) — un flux ou le compte entier au-delà laissait les " +
                    "plus anciens non lus côté serveur, rouverts à la synchronisation suivante.\n" +
                    "- Images : la file suit la priorité — article le plus récent d'abord, sa " +
                    "miniature puis les images de son corps — au lieu de toutes les miniatures " +
                    "puis tous les corps.\n" +
                    "- Extraction Readability : plus d'en-tête Referer « google.com » (il n'avait " +
                    "aucun motif) ; le titre YouTube (oEmbed) passe par le client partagé, avec " +
                    "un délai total au lieu d'aucun.\n" +
                    "- Feedly : l'identifiant de compte est mis en cache par jeton, plus dans un " +
                    "champ unique qui n'était jamais rempli et aurait mélangé deux comptes.",
                time = "00:05"
            )
        )
    ),
    ChangelogEntry(
        "1.0.51",
        listOf(
            ChangelogItem(
                "2026-11-08",
                "Images : détail des échecs, SVG, plafond de taille",
                "- Fin de synchronisation : « Images non récupérées : 3 images » avec un bouton " +
                    "« Voir le détail » — flux, article, cause et adresse de chaque image, liste " +
                    "défilante avec son indicateur ; toucher une adresse la copie (et la modale le " +
                    "confirme). Le bandeau reste 5 s quand il porte ce bouton.\n" +
                    "- Cause de chaque échec : code HTTP, délai dépassé, hôte introuvable, connexion " +
                    "coupée, image trop lourde, image vide ou illisible.\n" +
                    "- Les SVG sont pris en charge : miniatures, images du corps et favicons.\n" +
                    "- Plafond de 10 Mo sur toute image (le corps compris) et délai total de 30 s : " +
                    "les originales de 30 Mo servies par certains CDN sont coupées et annoncées " +
                    "« image trop lourde » au lieu de finir en « délai dépassé ».",
                time = "23:36"
            )
        )
    ),
    ChangelogEntry(
        "1.0.50",
        listOf(
            ChangelogItem(
                "2026-11-08",
                "Inoreader : « tout marquer lu », jeton de renouvellement, À propos",
                "- « Tout marquer comme lu » passe désormais par le bouton du site : marquage de masse côté " +
                    "Inoreader, un appel par flux, tout le compte pour la vue « Tous les articles » — le " +
                    "serveur est à jour tout de suite.\n" +
                    "- Renouvellement du jeton OAuth : le jeton de renouvellement renvoyé par Inoreader est " +
                    "toujours repris ; sans nouveau jeton, l'ancien reste valable (RFC 6749).\n" +
                    "- À propos : Inoreader apparaît dans la présentation et dans les fonctionnalités " +
                    "(marquage groupé, état lu/non lu) avec sa limite — une annulation de marquage groupé " +
                    "reste locale, le site ne rouvre pas un article plus ancien.",
                time = "11:15"
            )
        )
    ),
    ChangelogEntry(
        "1.0.49",
        listOf(
            ChangelogItem(
                "2026-11-08",
                "Nommage des APK : PressIA-<version>-<type>-<date>.apk",
                "Les APK de debug et release portent désormais un nom explicite " +
                    "incluant le numéro de version, le type (debug/release) et la date du build " +
                    "(ex. : PressIA-1.0.49-release-20261108.apk). Implémenté via la tâche " +
                    "renameApks branchée sur assemble* dans build.gradle.kts.",
                time = "10:30"
            )
        )
    ),
    ChangelogEntry(
        "1.0.48",
        listOf(
            ChangelogItem(
                "2026-11-08",
                "Thème auto sur la lumière, Réglages réorganisés, action Recherche, compte dans les menus",
                "- Mode automatique : avec un capteur de luminosité, le thème suit la lumière ambiante " +
                    "par rapport à un seuil réglable (Réglages → Affichage, 1 lux par défaut, curseur " +
                    "0–200 lux avec la luminosité actuelle affichée en direct) : à cette valeur ou " +
                    "moins, sombre ; au-dessus, clair. Il part sombre tant que le capteur n'a pas " +
                    "parlé, la première lecture s'applique immédiatement au démarrage, et les " +
                    "changements suivants attendent 5 secondes de conditions stables dans les deux " +
                    "sens — passage au sombre comme retour au clair. Sans capteur, le thème du " +
                    "système s'applique comme avant.\n" +
                    "- Réglages : deux blocs nets, « Listes d'articles » et « Dans un article » — " +
                    "les icônes d'action de l'écran article rejoignent le second.\n" +
                    "- Action « Recherche » partout où une action se choisit (bouton de raccourci, " +
                    "glissements, double-tap, balayages) ; elle ouvre la recherche sur le flux de " +
                    "l'article, et l'icône Recherche est ajoutée en tête des icônes d'action par " +
                    "défaut.\n" +
                    "- Menu d'appui long d'un dossier, d'un flux ou d'un article : entrée " +
                    "« Recherche » avec la portée de la ligne ; les entrées du menu d'article " +
                    "portent leur icône (loupe, flèches haut/bas).\n" +
                    "- Le compte du flux (ou « Local ») apparaît en tête de ces menus et, dans " +
                    "l'article, collé au nom du flux avec « - », même police et même couleur " +
                    "(« Mediapart - Feedly ») — seulement quand plusieurs comptes ou des flux " +
                    "locaux cohabitent ; sinon la mention est masquée.",
                time = "01:37"
            )
        )
    ),
    ChangelogEntry(
        "1.0.47",
        listOf(
            ChangelogItem(
                "2026-11-08",
                "Images : délai réseau ramené à 10 secondes",
                "Les téléchargements d'images attendaient jusqu'à 30 s (durée totale) avant " +
                    "d'abandonner : une seule image morte retenait la passe et la synchro. " +
                    "Miniatures (`ThumbStore`) comme images du corps et favicons (client OkHttp de " +
                    "Coil) sont désormais limitées à 10 s en connexion, en lecture et au total ; " +
                    "une image qui ne répond pas est comptée en échec et son flux est nommé dans le " +
                    "message de fin.",
                time = "00:24"
            )
        )
    ),
    ChangelogEntry(
        "1.0.46",
        listOf(
            ChangelogItem(
                "2026-11-08",
                "Images en timeout : les flux concernés sont nommés, la synchro reste réussie",
                "Une image qui n'arrive pas (timeout, 404…) ne fait plus passer la synchronisation " +
                    "pour un échec : les articles et le reste étant passés, l'heure de dernière " +
                    "synchronisation est mise à jour normalement, et le message de fin nomme les " +
                    "flux dont une image manque (« Images non récupérées : FrAndroid, … », quatre " +
                    "noms puis « et N autres flux »). La passe images elle-même est non bloquante : " +
                    "une erreur inattendue est signalée sans interrompre la synchro.",
                time = "00:15"
            )
        )
    ),
    ChangelogEntry(
        "1.0.45",
        listOf(
            ChangelogItem(
                "2026-11-07",
                "Vue liste : le bouton de raccourci reste à droite sur un article sans image",
                "Sur un article sans image, la vue liste déplaçait le rond lu/non-lu dans la place " +
                    "de l'image et retirait le bouton de raccourci du bord droit. La place vide " +
                    "montre désormais le favicon du flux (comme les vues carte et compacte) et le " +
                    "bouton de raccourci garde sa position à droite, quel que soit le réglage " +
                    "(lu/non-lu, favoris, partage, Instapaper).",
                time = "23:31"
            )
        )
    ),
    ChangelogEntry(
        "1.0.44",
        listOf(
            ChangelogItem(
                "2026-11-07",
                "Réglages encadrés et note replacée ; la recherche suit la vue des articles",
                "- Chaque réglage est désormais dans un fin liseré, avec son libellé, son option et " +
                    "son explication : la page se lit d'un coup d'œil, sans confondre un " +
                    "interrupteur avec le paragraphe voisin.\n" +
                    "- La note « Un seul réglage de volume… » ouvrait le milieu des interrupteurs de " +
                    "synchronisation ; elle est remontée sous le titre de sa section, où elle " +
                    "annonce le volume et la fréquence qu'on règle plus bas.\n" +
                    "- Les résultats de la Recherche suivent la vue choisie dans Réglages (compacte, " +
                    "liste, carte, magazine) au lieu d'être toujours en liste.",
                time = "23:15"
            )
        )
    ),
    ChangelogEntry(
        "1.0.43",
        listOf(
            ChangelogItem(
                "2026-11-07",
                "Liste d'articles : plus de fermeture sur un article au corps énorme (CursorWindow)",
                "Android lit les résultats SQLite par fenêtre d'environ 2 Mo : un seul article dont " +
                    "le HTML dépassait cette taille rendait la requête entière illisible — " +
                    "« Couldn't read row 54, col 0 from CursorWindow » — et l'application se " +
                    "fermait en affichant la liste. Le HTML est désormais plafonné à 300 000 " +
                    "caractères à l'écriture (corps du flux comme extraction Readability), et une " +
                    "migration coupe une fois les corps déjà enregistrés, pour les téléphones déjà " +
                    "touchés.",
                time = "22:56"
            )
        )
    ),
    ChangelogEntry(
        "1.0.42",
        listOf(
            ChangelogItem(
                "2026-11-07",
                "Un flux local déjà abonné est reconnu quelle que soit l'écriture de l'URL",
                "La comparaison se faisait sur l'URL exacte : la même adresse saisie avec " +
                    "« http:// » au lieu de « https:// », avec ou sans « www. », avec une barre " +
                    "finale en plus ou une casse différente, était acceptée comme un nouveau flux — " +
                    "deux lignes pour un seul flux, deux téléchargements, et les articles en double " +
                    "dans les listes. La clé de comparaison (feedUrlKey) ignore le schéma, le " +
                    "« www. » de tête, les barres finales et la casse : " +
                    "« HTTP://MiniMachines.NET/Feed/ » et « https://www.minimachines.net/feed » " +
                    "sont le même flux. Le port, le chemin et les paramètres restent dans la clé " +
                    "(en minuscules) : deux flux distincts d'un même hôte restent séparés.",
                time = "22:44"
            )
        )
    ),
    ChangelogEntry(
        "1.0.41",
        listOf(
            ChangelogItem(
                "2026-11-07",
                "Ajout d'un flux local dans un dossier fusionné : plus de plantage",
                "L'ajout écrivait le dossier choisi tel quel dans subscriptions.categoryId, alors " +
                    "qu'un dossier fusionné n'a pas d'identifiant en base (« merged:informatique ») : " +
                    "la clé étrangère refusait l'écriture et l'application se fermait " +
                    "(SQLiteConstraintException). L'ajout passe désormais par le déplacement commun " +
                    "(moveFeedsToFolder), qui retrouve le dossier réel du flux et le crée en local " +
                    "s'il n'existe que chez un compte ; un identifiant devenu inconnu ne fait " +
                    "simplement plus rien au lieu de faire planter la base.",
                time = "22:27"
            )
        )
    ),
    ChangelogEntry(
        "1.0.40",
        listOf(
            ChangelogItem(
                "2026-11-07",
                "Accueil : espace sous le dernier flux ; flux local déjà abonné ; synchro locale nommée",
                "- Accueil : 72 dp de marge en bas de la liste, le dernier flux ne passe plus sous " +
                    "les boutons haut/bas.\n" +
                    "- Ajout d'un flux local : une URL déjà abonnée ne fait plus rien (ni " +
                    "déplacement de dossier, ni resynchronisation) et le dit (toast dans Comptes, " +
                    "message sous le champ).\n" +
                    "- Synchro des flux locaux : le bandeau nomme le flux reçu au fil de l'eau " +
                    "(« Réception des articles… (flux locaux 2/3 : MiniMachines.net) ») et affiche " +
                    "le nombre d'images téléchargées, comme pour les agrégateurs.\n" +
                    "- AGENTS.md : chemin du JDK 17 complet (la copie 17.0.20.1 n'a plus javac).",
                time = "21:34"
            )
        )
    ),
    ChangelogEntry(
        "1.0.39",
        listOf(
            ChangelogItem(
                "2026-11-07",
                "Marquer lu : la file montante se vide enfin (réponses texte d'Inoreader)",
                "Les deux appels d'Inoreader qui répondent en texte brut — edit-tag (« OK ») et le " +
                    "jeton CSRF — étaient déclarés en String, donc confiés au convertisseur JSON : " +
                    "chaque poussée d'un lu échouait sur JsonDecodingException alors que le serveur " +
                    "avait bien appliqué le marquage. La ligne restait dans la file, réessayée à " +
                    "chaque synchro sans jamais aboutir, et le lu local était repris par la " +
                    "synchronisation suivante. edit-tag ne rend plus rien (Unit) et le jeton CSRF " +
                    "est lu en texte ; un échec de poussée est désormais journalisé au lieu de " +
                    "rester muet. Constaté en direct sur une session cookie Inoreader.",
                time = "16:15"
            )
        )
    ),
    ChangelogEntry(
        "1.0.38",
        listOf(
            ChangelogItem(
                "2026-11-07",
                "Dossiers et date de synchro perdus à chaque relance (copie automatique)",
                "La copie automatique était réimportée à chaque lancement dès qu'on n'avait ni flux " +
                    "local ni favori — cas d'un compte Feedly seul. Comme elle ne contient que les " +
                    "dossiers locaux, chaque flux du compte perdait son dossier (ils tombaient tous " +
                    "dans « Flux sans dossier ») et la date de dernière synchro repassait à " +
                    "« Jamais synchronisé » ; la synchro suivante les remettait en place. Elle n'est " +
                    "plus réimportée que si la base est vraiment vide (aucun abonnement, aucun " +
                    "favori), et le fichier ne contient plus que les flux locaux.",
                time = "00:21"
            )
        )
    ),
    ChangelogEntry(
        "1.0.37",
        listOf(
            ChangelogItem(
                "2026-11-06",
                "À propos à jour, journal plus large",
                "L'écran À propos crédite DeepSeek 4.1 Flash et indique Android 8.0 (API 26) comme " +
                    "minimum. Le résumé « Fonctionnalités et règles » a été relu et complété : " +
                    "synchronisation à la fréquence réglée tant que l'application est ouverte, " +
                    "mise en forme et tableaux de l'article, vidéos YouTube et iframes non vidéo, " +
                    "balayage qui suit la liste d'où l'on vient (Favoris, Recherche, Doublons), " +
                    "règle Feedly des 31 jours, sauvegarde Google, statistiques, identifiants " +
                    "Inoreader et flux locaux en HTTP. Dans le journal des modifications, le " +
                    "nombre de changements par version disparaît et la colonne de date se " +
                    "resserre au profit du texte.",
                time = "23:46"
            )
        )
    ),
    ChangelogEntry(
        "1.0.36",
        listOf(
            ChangelogItem(
                "2026-11-06",
                "Compose 1.7.8 et Material3 1.3.2 (plafond du SDK 34)",
                "Compose passe de 1.7.4 à 1.7.8 (BOM 2025.03.01) et Material3 de 1.3.1 à 1.3.2, " +
                    "les icônes Material suivent en 1.7.8 (dernière version publiée). C'est le " +
                    "maximum compatible avec compileSdk 34 : Compose 1.8 exige le SDK 35, " +
                    "Compose 1.12 le SDK 37 et AGP 9.1. Kotlin, AGP, Gradle et targetSdk sont " +
                    "inchangés, d'où aucun changement de comportement attendu.",
                time = "23:31"
            )
        )
    ),
    ChangelogEntry(
        "1.0.35",
        listOf(
            ChangelogItem(
                "2026-11-06",
                "File montante vidée jusqu'au bout, balayage Recherche et Doublons, plafonds",
                "La file des modifications en attente n'a plus de plafond de pages : elle est " +
                    "poussée jusqu'à ce qu'elle soit vide (un gros marquage groupé ne reste plus " +
                    "aux trois quarts en attente). Le balayage d'un article ouvert depuis la " +
                    "Recherche ou les Doublons suit désormais la liste de l'écran, comme les " +
                    "Favoris. Les titres de vidéos YouTube sont gardés en cache borné (200) au " +
                    "lieu de s'accumuler. Un flux ou une page dont la taille annoncée dépasse le " +
                    "plafond est refusé avant même d'être téléchargé. Le journal des modifications " +
                    "n'est plus construit qu'à l'ouverture de sa page.",
                time = "22:58"
            )
        )
    ),
    ChangelogEntry(
        "1.0.34",
        listOf(
            ChangelogItem(
                "2026-11-06",
                "Sauvegarde Google des données locales, balayage des favoris et nettoyages",
                "La sauvegarde Google garde les jetons de compte mais plus le contenu des " +
                    "articles : la base (HTML) et les miniatures sont exclues, sinon les 25 Mo " +
                    "de quota faisaient sauter la sauvegarde entière. Les flux RSS locaux, les " +
                    "favoris PressIA et les lus de ces flux sont recopiés dans un petit fichier " +
                    "(files/sauvegarde-auto.json), réécrit à chaque mise en arrière-plan et " +
                    "après chaque synchro, puis réimporté à la première ouverture après une " +
                    "restauration ; les garde-fous de synchro de l'ancienne base sont remis à " +
                    "zéro, sinon la première passe était jugée « récente » et sautée. Le " +
                    "balayage d'un article ouvert depuis les Favoris suit désormais la liste " +
                    "des favoris (il revenait en arrière au lieu de passer au favori suivant). " +
                    "Nettoyages : deux crochets JavaScript morts du lecteur YouTube, quatre " +
                    "méthodes DAO sans appelant, trois dépendances Paging inutilisées, " +
                    "identifiant impossible pour le dossier vide (NUL plutôt que chaîne vide), " +
                    "et readCapped déplacé dans data/Bytes.kt. La restauration d'un gros jeu de " +
                    "favoris est découpée par paquets de 500 (limite de variables SQLite des " +
                    "anciens Android).",
                time = "22:18"
            )
        )
    ),
    ChangelogEntry(
        "1.0.33",
        listOf(
            ChangelogItem(
                "2026-11-06",
                "Texte barré des articles",
                "Le texte barré s'affiche comme tel : balises <s>, <del> et <strike> des flux, " +
                    "et style en ligne line-through. Les deux traits (souligné et barré) se " +
                    "combinent dans la même plage.",
                time = "19:37"
            )
        )
    ),
    ChangelogEntry(
        "1.0.32",
        listOf(
            ChangelogItem(
                "2026-11-06",
                "Soulignement des articles",
                "Le texte souligné s'affiche comme tel : balises <u> et <ins> des flux, et style " +
                    "en ligne text-decoration: underline. La mise en forme ne coupe pas la " +
                    "phrase : c'est une plage du texte, comme le gras et l'italique.",
                time = "19:25"
            )
        )
    ),
    ChangelogEntry(
        "1.0.31",
        listOf(
            ChangelogItem(
                "2026-11-06",
                "Iframe non vidéo, tableaux lisibles et surlignage",
                "Une iframe d'article n'est plus prise pour une vidéo : seuls YouTube, Vimeo, " +
                    "Dailymotion et Twitch donnent un lecteur, les autres (carte d'un autre " +
                    "article, formulaire, commentaires) s'affichent en lien. Un tableau a " +
                    "désormais une ligne d'en-tête sur fond plus marqué et des lignes au fond " +
                    "alterné. Le surlignage des articles (balise <mark>) est rendu avec la " +
                    "couleur du thème.",
                time = "10:44"
            )
        )
    ),
    ChangelogEntry(
        "1.0.30",
        listOf(
            ChangelogItem(
                "2026-11-06",
                "Balises HTML des articles, extraction Next et échec Readability",
                "Le HTML du flux est mieux rendu : titres (h1 à h6), gras, italique, listes à " +
                    "puces, citations et légendes d'image ont leur style. Un tableau était perdu " +
                    "entièrement, il s'affiche désormais en lignes et colonnes, en-tête compris. " +
                    "Readability extrait le corps des articles de Next sans y mêler les " +
                    "commentaires. Et quand l'extraction échoue, l'article reste affiché dans sa " +
                    "version du flux RSS avec un message qui explique pourquoi (protection du " +
                    "site ou page injoignable) - au lieu de remplacer le texte par un extrait " +
                    "tronqué, et en relâchant l'épingle Readability.",
                time = "08:04"
            )
        )
    ),
    ChangelogEntry(
        "1.0.29",
        listOf(
            ChangelogItem(
                "2026-11-05",
                "Plafond de taille pour les flux et les pages d'articles",
                "Les corps de flux et les pages d'articles partaient entiers en mémoire, sans " +
                    "plafond : huit flux interrogés en parallèle, un serveur qui répond une " +
                    "archive ou un corps sans fin, et la synchro mourait en OutOfMemory. Le " +
                    "même plafond qu'une miniature s'applique désormais - 5 Mo pour un flux, " +
                    "8 Mo pour une page d'article - et un dépassement est un échec de " +
                    "récupération, journalisé pour le flux local concerné.",
                time = "09:53"
            )
        )
    ),
    ChangelogEntry(
        "1.0.28",
        listOf(
            ChangelogItem(
                "2026-11-05",
                "Minuterie de synchronisation au premier plan",
                "Le retour au premier plan resynchronisait, mais une application laissée ouverte " +
                    "au même écran ne se resynchronisait jamais non plus : la minuterie manquait. " +
                    "Tant que l'écran est visible, une boucle dort jusqu'à l'échéance du réglage " +
                    "« Fréquence de synchronisation » puis repasse par la même porte (option, " +
                    "sources et fraîcheur revérifiées), et attend la fin de la passe. Elle s'arrête " +
                    "quand l'application passe en arrière-plan ; fréquence « manuelle » : elle ne " +
                    "synchronise pas mais reste à l'écoute d'un changement de réglage. Une " +
                    "tentative en échec n'est pas retentée toutes les minutes.",
                time = "08:42"
            )
        )
    ),
    ChangelogEntry(
        "1.0.27",
        listOf(
            ChangelogItem(
                "2026-11-05",
                "Synchronisation au retour dans l'application",
                "La synchro automatique ne partait qu'à la création de l'activité : une " +
                    "application laissée en arrière-plan puis rouverte (processus toujours vivant) " +
                    "ne resynchronisait jamais, et « Dernière synchro » pouvait dater de la veille " +
                    "malgré un réglage à dix minutes. Chaque retour au premier plan repasse " +
                    "désormais par la même porte — option et fenêtre de fraîcheur revérifiées — et " +
                    "n'annule pas une synchro déjà en cours.",
                time = "08:11"
            )
        )
    ),
    ChangelogEntry(
        "1.0.26",
        listOf(
            ChangelogItem(
                "2026-11-05",
                "Vidéo : un seul lecteur, celui du site ; le retour fonctionne",
                "Le réglage « Vidéos YouTube » disparaît, et avec lui le lecteur maison : la vidéo " +
                    "se lit désormais sur la page d'intégration de YouTube, avec ses propres " +
                    "commandes (lecture, barre d'avancée, qualité, sous-titres) — et elle ne se met " +
                    "plus en pause toute seule quelques secondes après le début, ce que faisait la " +
                    "page de lecture (son lecteur se croit invisible). " +
                    "Autre correctif : quand la vidéo jouait, l'appui sur Retour était consommé " +
                    "avant l'application — il ne quittait plus l'article, et il arrêtait même la " +
                    "lecture au passage. La touche est maintenant rendue à l'application, en plein " +
                    "écran comme dans l'article : le plein écran se referme d'abord, l'article se " +
                    "quitte ensuite.",
                time = "00:55"
            )
        )
    ),
    ChangelogEntry(
        "1.0.25",
        listOf(
            ChangelogItem(
                "2026-11-04",
                "Statistiques indexées, rafraîchissement allégé",
                "« Passés en lu sans ouvrir » cherchait, pour chaque article lu, un évènement de " +
                    "lecture : la sous-requête balayait toute la table d'évènements, une fois par " +
                    "article. Les colonnes articles.readAt, reading_events.articleId et " +
                    "reading_events.openedAt sont indexées (base 6 → 7). Et chaque " +
                    "rafraîchissement chargeait 2000 articles complets, HTML compris, pour n'en " +
                    "garder que les identifiants du balayage : une requête d'identifiants seuls " +
                    "les fournit.",
                time = "08:58"
            )
        )
    ),
    ChangelogEntry(
        "1.0.24",
        listOf(
            ChangelogItem(
                "2026-11-04",
                "Inoreader, doublons et comptes parallèles : requêtes et verrous",
                "« Tout marquer lu » sur Inoreader demandait le jeton CSRF article par article, " +
                    "soit deux requêtes HTTP par article : il est demandé une fois pour la " +
                    "boucle. « Marquer lus tous les doublons » vidait la file de synchronisation " +
                    "une fois par doublon ; un seul envoi groupé la vide une fois. Enfin, des " +
                    "comptes synchronisés en parallèle perdaient des préférences (sessions " +
                    "expirées, totaux de réconciliation) : ces tables JSON de DataStore se " +
                    "modifient désormais sous verrou.",
                time = "08:06"
            )
        )
    ),
    ChangelogEntry(
        "1.0.23",
        listOf(
            ChangelogItem(
                "2026-11-04",
                "Dossier vide : plus aucun article ; articles collants bornés",
                "Un dossier sans flux affichait tous les articles de l'application : la requête " +
                    "prenait « dossier vide » pour « pas de dossier ». Il n'affiche plus rien, et " +
                    "« tout marquer lu » n'y marque plus tout le compte (même confusion). D'autre " +
                    "part, les articles gardés visibles après lecture pendant la session " +
                    "s'accumulaient sans limite, chacun lié un par un dans la requête : la liste " +
                    "est bornée à 400, les plus récents gardés.",
                time = "01:43"
            )
        )
    ),
    ChangelogEntry(
        "1.0.22",
        listOf(
            ChangelogItem(
                "2026-11-04",
                "Sélection : chercher et traduire ; Feedly garde ses non-lus",
                "Le menu de sélection d'un article offrait « Copier » et « Tout sélectionner » ; " +
                    "il ajoute « Rechercher sur Internet » et « Traduire », qui ouvrent le " +
                    "navigateur sur le texte sélectionné. Compose ne livre pas la sélection à ce " +
                    "menu : les deux actions la font copier, puis relisent le presse-papiers (le " +
                    "texte est donc copié au passage). Côté réglages, une option « Feedly : " +
                    "garder non lu au-delà de 31 jours », activée par défaut, empêche les " +
                    "synchronisations de fermer les articles que Feedly marque lus de lui-même " +
                    "passé ce délai : leur état non lu est conservé.",
                time = "01:27"
            )
        )
    ),
    ChangelogEntry(
        "1.0.21",
        listOf(
            ChangelogItem(
                "2026-11-03",
                "Retour sur un article : c'est bien celui qu'on avait laissé",
                "L'article affiché était une valeur unique de l'application, réécrite à chaque " +
                    "ouverture : après un détour par Favoris (ou la Recherche), revenir sur " +
                    "l'article ouvert auparavant rendait celui qu'on venait d'ouvrir depuis " +
                    "Favoris. Chaque entrée de navigation porte désormais son propre article, y " +
                    "compris celui atteint par balayage horizontal : le retour rend exactement " +
                    "l'article laissé à cet endroit. Le corrigé précédent s'applique toujours " +
                    "(retour depuis Favoris vers la page d'où l'on venait).",
                time = "00:04"
            )
        )
    ),
    ChangelogEntry(
        "1.0.20",
        listOf(
            ChangelogItem(
                "2026-11-02",
                "Retour depuis Favoris : l'article ne se rouvre plus",
                "Depuis Favoris, ouvrir un article puis revenir à la liste laissait l'article " +
                    "comme « dernière page de contenu » : le retour suivant, au lieu de rendre " +
                    "la page d'où l'on venait, dépilait vers une destination disparue puis la " +
                    "recréait — l'article se rouvrait. La cible du retour est maintenant lue " +
                    "dans la pile de navigation (la première page de contenu réellement située " +
                    "sous l'écran utilitaire), la mémoire de la dernière page ne servant que de " +
                    "secours. Ouvrir Favoris depuis un article y ramène toujours, comme avant.",
                time = "23:48"
            )
        )
    ),
    ChangelogEntry(
        "1.0.19",
        listOf(
            ChangelogItem(
                "2026-11-02",
                "Liste : le bouton haut remonte d'un trait",
                "Sur une très longue liste, le bouton « remonter en haut » avançait par étapes : " +
                    "chaque saut réestimait la hauteur des lignes et relançait l'animation, si " +
                    "bien que la course durait des dizaines de secondes et finissait article par " +
                    "article. La remontée est maintenant un défilement continu, à la vitesse " +
                    "maximale que la liste peut composer, borné dans le temps : quelques images " +
                    "suffisent quel que soit le nombre d'articles, puis la liste se pose " +
                    "exactement tout en haut. Les trois listes (articles, vue magazine, " +
                    "abonnements) en profitent.",
                time = "23:14"
            )
        )
    ),
    ChangelogEntry(
        "1.0.18",
        listOf(
            ChangelogItem(
                "2026-11-02",
                "Favoris : un article lu depuis la liste ne s'y invite plus",
                "La liste « collante » garde visibles les articles passés en lus pendant la " +
                    "session, pour qu'ils ne disparaissent pas sous le doigt. Cet égard ignorait " +
                    "le périmètre : l'article ouvert depuis « Tous les articles » réapparaissait " +
                    "donc en tête de Favoris alors qu'il n'y est pas étoilé. Les articles " +
                    "retenus ne sont plus dispensés que du filtre « non-lus seuls » : le flux " +
                    "affiché et le jeu de favoris s'appliquent aussi à eux.",
                time = "22:53"
            )
        )
    ),
    ChangelogEntry(
        "1.0.17",
        listOf(
            ChangelogItem(
                "2026-11-01",
                "Liste : l'appui long ne fait plus sauter la vue",
                "Le menu d'appui long (« marquer lus les plus récents / plus anciens ») écrivait " +
                    "en base AVANT de rendre les articles « collants ». Sous le filtre « non-lus " +
                    "seuls » (par défaut), la liste réactive les retirait donc le temps d'une " +
                    "émission, puis les réaffichait : les lignes disparaissaient et revenaient, " +
                    "et le défilement sautait de position au lieu de rester sur l'article " +
                    "regardé. Les identifiants sont maintenant ajoutés aux articles « collants » " +
                    "avant l'écriture, comme pour une lecture simple : ils restent en place, " +
                    "simplement estompés.",
                time = "16:31"
            )
        )
    ),
    ChangelogEntry(
        "1.0.16",
        listOf(
            ChangelogItem(
                "2026-11-01",
                "Vidéo YouTube : bouton plein écran à deux icônes",
                "Le bouton plein écran de la barre du lecteur ne se distinguait pas d'un coin " +
                    "de l'image : un carré vide, à peine plus clair en plein écran, et les " +
                    "commandes du site (CC, roue, ⤢, progression) s'affichaient par-dessus les " +
                    "nôtres dans le même coin une fois la vidéo assez grande — d'où des appuis " +
                    "qui réduisaient la vidéo au lieu de la mettre en pause, et d'autres qui la " +
                    "rétablissaient. Le bouton porte maintenant les deux icônes de " +
                    "l'application (agrandir / réduire) et devient rouge en plein écran, les " +
                    "commandes de YouTube sont masquées, et le mini-lecteur du site ne s'installe " +
                    "plus. Au passage, la lecture et l'arrêt passent par l'API du lecteur YouTube " +
                    "(comme ses boutons) : ils ne déclenchent plus de rechargement de la vidéo, " +
                    "et l'icône lecture/pause suit l'état réel du lecteur.",
                time = "02:00"
            )
        )
    ),
    ChangelogEntry(
        "1.0.15",
        listOf(
            ChangelogItem(
                "2026-10-31",
                "Vidéo YouTube : interface au choix, plein écran natif",
                "Un réglage « Vidéos YouTube » choisit la présentation du lecteur : « Contrôles " +
                    "PressIA » (défaut) garde la page de lecture, où YouTube livre un lecteur " +
                    "sans commandes et où l'image est composée de façon fiable — l'application " +
                    "pose les siennes (lecture/pause, ±10 s, barre, son, vitesses, boucle) ; " +
                    "« Interface YouTube » charge la page d'intégration avec un User-Agent de " +
                    "navigateur, et YouTube affiche alors ses propres contrôles, qui sont de " +
                    "vrais boutons. Le plein écran est désormais celui de l'application : la vue " +
                    "est déplacée sur toute la fenêtre, en paysage, sans recharger la page — donc " +
                    "sans relancer la vidéo —, et ✕ (ou Retour) la remet en place. En mode " +
                    "PressIA, un garde-fou empêche YouTube d'annuler la lecture au retour du " +
                    "plein écran : il ignorait chaque reprise, la vidéo restait bloquée en pause.",
                time = "10:42"
            )
        )
    ),
    ChangelogEntry(
        "1.0.14",
        listOf(
            ChangelogItem(
                "2026-10-31",
                "Article : liens dans le texte, texte sélectionnable",
                "Un lien du corps de l'article passait à la ligne : il formait un bloc à part au " +
                    "milieu d'une phrase. Un conteneur (p, li, titre, citation) est maintenant " +
                    "coulé d'un seul tenant, ses liens n'étant que des plages cliquables — " +
                    "couleur dominante, soulignées — dont le tap ouvre le navigateur. Seul un " +
                    "lien hors de tout paragraphe reste un bloc à part. Au passage, le texte en " +
                    "ligne (gras, italique, span) n'est plus perdu : il n'était ni texte, ni " +
                    "lien, ni média, et disparaissait du paragraphe. Le texte de l'article est " +
                    "par ailleurs sélectionnable (appui long) : poignées et « Copier / Tout " +
                    "sélectionner », sans gêner le balayage d'un article à l'autre.",
                time = "04:17"
            )
        )
    ),
    ChangelogEntry(
        "1.0.13",
        listOf(
            ChangelogItem(
                "2026-10-27",
                "Vidéo YouTube : des contrôles qui répondent",
                "Les contrôles du lecteur mobile YouTube sont peints sur un canevas : pause, " +
                    "réglages et barre d'avancée restaient sans effet, quel que soit l'endroit " +
                    "où l'on appuyait. Le lecteur reçoit désormais ses propres contrôles, en " +
                    "éléments réels de la page : un appui sur l'image met en pause ou reprend, " +
                    "un double appui à gauche/droite recule ou avance de 10 s, et une barre en " +
                    "bas donne lecture/pause, temps écoulé et durée, avancée (appui et " +
                    "glissement), son et réglages. Le menu des réglages propose la vitesse de " +
                    "lecture (0,5× à 2×) et la lecture en boucle. Le son reste actif même " +
                    "lorsque le lecteur le coupe de lui-même, sauf si on le coupe depuis la " +
                    "barre.",
                time = "20:50"
            )
        )
    ),
    ChangelogEntry(
        "1.0.12",
        listOf(
            ChangelogItem(
                "2026-10-27",
                "Vidéo YouTube : la barre d'avancée avance vraiment",
                "Sur le lecteur mobile, la barre d'avancée est peinte sur un canevas : " +
                    "aucun appui ni glissement ne produisait de recherche (au mieux l'image du " +
                    "temps visé, puis la lecture reprenait au temps précédent), et le document " +
                    "ne contient aucun élément de barre à rendre cliquable. Une barre propre au " +
                    "lecteur est donc injectée dans la page : elle reçoit les gestes directement " +
                    "(et non le navigateur, qui annulait le geste par un `pointercancel` dès " +
                    "quelques pixels de course) et déplace `video.currentTime`. Le bloc vidéo " +
                    "n'est plus peint en noir avant d'avoir sa taille — plus de trame noire sur " +
                    "tout l'écran à l'appui — et un doigt posé sur un lecteur n'est plus pris " +
                    "pour un balayage d'article.",
                time = "19:56"
            )
        )
    ),
    ChangelogEntry(
        "1.0.11",
        listOf(
            ChangelogItem(
                "2026-10-27",
                "Démarrage : le filtre « non-lus seuls » ne peut plus planter",
                "Le réglage du filtre était lu dans le constructeur du ViewModel : quand " +
                    "DataStore répond sans suspendre (préférences déjà en mémoire), " +
                    "l'affectation tombait pendant la construction, avant que l'état Compose " +
                    "n'existe — NullPointerException au démarrage. La propriété est déclarée " +
                    "avant le bloc d'initialisation, et la lecture de démarrage est désormais " +
                    "planifiée sur `Dispatchers.Main` sans `.immediate` : elle s'exécute après " +
                    "le constructeur, quel que soit l'ordre des déclarations. `loaded`, affecté " +
                    "par le premier remplissage, est remonté de la même façon.",
                time = "12:45"
            )
        )
    ),
    ChangelogEntry(
        "1.0.10",
        listOf(
            ChangelogItem(
                "2026-10-27",
                "Vidéo : plus de lecture à l'ouverture de l'article",
                "Le lecteur YouTube intégré démarrait tout seul : la page de lecture se lance " +
                    "d'elle-même une fois chargée, et la WebView était créée dès l'affichage de " +
                    "l'article — le son partait avant tout geste. Rien n'est désormais chargé " +
                    "sans appui : le bloc montre l'affiche de la vidéo, et c'est le tap qui " +
                    "ouvre le lecteur. Le délai de secours (20 s) ne court plus qu'à partir de " +
                    "ce tap, sinon il aurait déclaré l'échec pendant que l'affiche était encore " +
                    "affichée. L'affiche et le bouton sont maintenant un seul composant, " +
                    "partagé par le lecteur YouTube, la vidéo `<video>` et le repli « ouvrir " +
                    "sur YouTube ».",
                time = "08:39"
            )
        )
    ),
    ChangelogEntry(
        "1.0.9",
        listOf(
            ChangelogItem(
                "2026-10-26",
                "YouTube : l'image revient ; lecteur natif corrigé",
                "Le lecteur YouTube intégré affichait le son sans l'image : la page " +
                    "d'intégration (`youtube.com/embed/…`) alimente bien le décodeur vidéo, mais " +
                    "aucune image n'atteint l'écran — alors que la page de lecture " +
                    "(`m.youtube.com/watch`), document de premier niveau, rend la vidéo " +
                    "normalement dans la même WebView. C'est aussi ce que fait le tap sur le " +
                    "titre de l'intégration, et c'est ce qui fonctionnait. Le lecteur charge " +
                    "donc la page de lecture, habillée d'une feuille de style injectée qui " +
                    "masque l'en-tête et les contenus annexes et fixe le lecteur en haut : le " +
                    "bloc 16/9 ne montre que la vidéo. La lecture d'erreur lue dans la page, qui " +
                    "faisait basculer sur l'affiche, disparaît (elle se déclenchait à tort et " +
                    "ouvrait l'application YouTube). Enfin, le lecteur `<video>` natif " +
                    "démarrait avant sa préparation — donc jamais : il lance la lecture dans " +
                    "`onPrepared`, et n'est plus créé hors de la fenêtre.",
                time = "00:55"
            )
        )
    ),
    ChangelogEntry(
        "1.0.8",
        listOf(
            ChangelogItem(
                "2026-10-26",
                "Article : barre de défilement ; journal : barre plus fine",
                "L'écran article dessine enfin une barre de défilement au bord droit : un curseur " +
                    "dont la longueur est la part visible de l'article et la position " +
                    "l'avancement (calculés dans la phase de dessin, un défilement ne " +
                    "recompose rien). Largeur 3 dp, dans la marge de 16 dp du texte ; longueur " +
                    "minimale 36 dp pour rester visible sur un très long article ; rien n'est " +
                    "dessiné quand le texte tient à l'écran, ni pendant un balayage (l'icône du " +
                    "geste occupe ce bord). Celle du journal passe de 6 dp à 3 dp, pour le même " +
                    "repère discret.",
                time = "00:32"
            )
        )
    ),
    ChangelogEntry(
        "1.0.7",
        listOf(
            ChangelogItem(
                "2026-10-26",
                "Démarrage : plus de plantage du filtre « non-lus seuls »",
                "Le ViewModel affectait le filtre lu/non-lu avant que son état Compose ne " +
                    "soit créé : quand les préférences étaient déjà en mémoire (processus " +
                    "réveillé par la synchronisation, activité recréée), l'affectation se " +
                    "faisait pendant la construction et l'application plantait " +
                    "(NullPointerException). La propriété est désormais déclarée avant le " +
                    "bloc d'initialisation, avec la règle en commentaire.",
                time = "00:16"
            )
        )
    ),
    ChangelogEntry(
        "1.0.6",
        listOf(
            ChangelogItem(
                "2026-10-25",
                "Feedly : les vieux non-lus ne sont plus refermés par la synchro",
                "Feedly marque automatiquement en lu tous les articles non lus de plus de " +
                    "31 jours. L'état lu/non-lu du service n'est donc plus appliqué au-delà " +
                    "de ce délai : un article déjà connu garde son état local (lu ou non lu), " +
                    "et la réconciliation ne ferme plus les non-lus plus vieux que la " +
                    "fenêtre. Un article qui arrive pour la première fois garde l'état " +
                    "annoncé par le serveur.",
                time = "23:52"
            )
        )
    ),
    ChangelogEntry(
        "1.0.5",
        listOf(
            ChangelogItem(
                "2026-10-25",
                "Version : un incrément par évolution, pas par compilation",
                "Le numéro de version n'avance plus à chaque compilation : tant que " +
                    "l'évolution en cours n'est pas commitée, elle garde le numéro qu'elle a " +
                    "reçu au premier build. Corriger puis recompiler dix fois ne fait donc " +
                    "plus avancer de dix correctifs ; le commit suivant ouvre la version " +
                    "suivante.",
                time = "22:41"
            )
        )
    ),
    ChangelogEntry(
        "1.0.4",
        listOf(
            ChangelogItem(
                "2026-10-25",
                "Session expirée : raccourci « Reconnecter » dans le bandeau",
                "Le message de session expirée porte un bouton « Reconnecter » qui ouvre " +
                    "directement la page de connexion du service du compte concerné (Feedly, " +
                    "Inoreader), sans passer par Comptes ; Instapaper et un identifiant inconnu " +
                    "renvoient à Comptes. Le bandeau reste affiché 12 s au lieu de 4 s pour " +
                    "laisser le temps de toucher le raccourci.",
                time = "01:50"
            ),
            ChangelogItem(
                "2026-10-25",
                "Reconnexion d'un compte récent : synchro normale",
                "Une reconnexion (même compte, nouveau jeton) dont la dernière synchro réussie a " +
                    "moins d'un mois lance la synchronisation normale au lieu de la première " +
                    "synchronisation d'historique : l'historique est déjà en base. Un compte " +
                    "inconnu, ou resté plus d'un mois sans synchro, reprend la passe complète.",
                time = "01:50"
            ),
            ChangelogItem(
                "2026-10-25",
                "À propos : fonctionnalités et règles à jour",
                "Comptes Inoreader, reconnexion sans historique, raccourci de session expirée, " +
                    "recherche locale (titre par défaut, option texte, borne à 200 résultats, " +
                    "marquage annulable), doublons sur tous les non-lus, source des favoris " +
                    "conservée, et nouvelle entrée « Version et journal des modifications ».",
                time = "01:50"
            )
        )
    ),
    ChangelogEntry(
        "1.0.3",
        listOf(
            ChangelogItem(
                "2026-10-25",
                "Journal des modifications : barre de défilement",
                "Le journal affiche une barre de défilement au bord droit de la liste : la " +
                    "longueur du curseur indique la part visible des 200 et quelques changements. " +
                    "Elle n'apparaît que si la liste dépasse l'écran.",
                time = "01:41"
            )
        )
    ),
    ChangelogEntry(
        "1.0.1",
        listOf(
            ChangelogItem(
                "2026-10-25",
                "Journal des modifications : heure et minute sous chaque date",
                "Chaque changement du journal affiche désormais l'heure du commit (`HH:mm`) sous " +
                    "sa date, ce qui départage deux changements du même jour. L'historique a été " +
                    "régénéré avec ces horaires.",
                time = "01:34"
            )
        )
    ),
    ChangelogEntry(
        "1.0.0",
        listOf(
            ChangelogItem(
                "2026-10-25",
                "Journal des modifications",
                "Page accessible en touchant le numéro de version et la date de build (tiroir, " +
                    "À propos). Le numéro de version avance automatiquement à chaque modification " +
                    "de l'application : plus besoin d'y penser.",
                time = "01:29"
            )
        ) + changelogHistory()
    )
)

/**
 * Écran « Journal », en deux onglets : les **modifications** (version par version, reprises des
 * messages de commit) et la **synchronisation** (les 48 dernières heures, voir `JournalScreen.kt`).
 */
@Composable
fun ChangelogScreen(vm: PressVM) {
    var tab by rememberSaveable { mutableStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.ui_modifications)) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.ui_synchronisation)) })
        }
        when (tab) {
            0 -> ChangelogTab()
            else -> SyncJournalTab(vm)
        }
    }
}

/** Onglet « Modifications » : la recherche, le décompte et les versions. */
@Composable
private fun ChangelogTab() {
    // Journal (et son historique de 208 entrées) construit **à l'ouverture de cette page**, et
    // seulement retenu tant qu'elle est affichée : la liste repart à la fermeture, rien ne reste
    // en mémoire pour une page consultée une fois.
    val entries = remember { changelog() }
    // Recherche : le terme filtre sur le titre et le détail, casse ignorée, et reste surligné
    // (`highlightTerm`) pour qu'on voie pourquoi la ligne est là.
    var query by remember { mutableStateOf("") }
    val lang = com.pressia.AppLanguage.locale().language
    val shown = remember(query, entries, lang) {
        if (query.isBlank()) entries.map { it to it.items }
        else entries.mapNotNull { entry ->
            val hits = entry.items.filter {
                it.titleIn(lang).contains(query, ignoreCase = true) ||
                    (it.detailIn(lang)?.contains(query, ignoreCase = true) == true)
            }
            if (hits.isEmpty()) null else entry to hits
        }
    }
    val total = remember(shown) { shown.sumOf { it.second.size } }
    val listState = rememberLazyListState()
    // Nouvelle recherche : on repart du haut (la liste change de longueur sous les yeux).
    LaunchedEffect(query) { listState.scrollToItem(0) }
    // Texte sélectionnable (mêmes actions que l'écran article : copier, chercher, traduire) :
    // les entrées du journal se citent souvent pour décrire une version.
    SelectableArea {
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            query, { query = it },
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp),
            label = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            singleLine = true,
            trailingIcon = if (query.isBlank()) null else {
                {
                    IconButton({ query = "" }) { Icon(Icons.Filled.Close, stringResource(R.string.ui_effacer_la_recherche)) }
                }
            }
        )
        Text(
            if (query.isBlank()) stringResource(R.string.changelog_counter_all, total)
            else if (total == 0) stringResource(R.string.changelog_none_query, query)
            else stringResource(R.string.changelog_counter_query, total, query),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp)
        )
        HorizontalDivider()
        // La liste et sa barre de défilement partagent le même espace : la barre se pose au bord
        // droit, sur la marge que le contenu laisse libre (contentPadding de fin), sans masquer
        // le texte.
        Box(Modifier.fillMaxSize()) {
            // Une ligne par changement : la liste reste paresseuse, l'historique fait plus de
            // 200 entrées et tout composer d'un coup serait inutilement coûteux.
            LazyColumn(
                Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 14.dp, bottom = 32.dp)
            ) {
                shown.forEach { (entry, items) ->
                    item {
                        // Une seule date/heure pour la version : celle du **dernier** changement
                        // qu'elle porte, c'est-à-dire du commit qui l'a close. Les changements
                        // d'une même version ne répètent donc plus de date à chaque ligne. Le
                        // filtre ne la change pas : elle vient de la version entière. Les
                        // changements sont rangés du plus récent au plus ancien : le dernier
                        // changement est donc le **premier** de la liste.
                        val stampDate = entry.items.firstOrNull()?.date.orEmpty()
                        val stampTime = entry.items.firstOrNull()?.time
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.changelog_version, entry.version),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (stampDate.isNotBlank()) Text(
                                if (stampTime.isNullOrBlank()) stampDate else "$stampDate $stampTime",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    items.forEach { change ->
                        item { ChangelogRow(change, query, lang) }
                    }
                    item {
                        Spacer(Modifier.height(18.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
            // Barre de défilement : posée au bord droit, sur la marge de fin (10 dp) du contenu.
            // 3 dp de large, comme celle de l'écran article : un repère de position, pas un
            // élément de décor.
            // Même indicateur que les listes d'articles (une seule implémentation) : il porte
            // la part visible calculée en pixels, pas en nombre d'éléments.
            LazyListPositionIndicator(
                listState,
                Modifier.align(Alignment.TopEnd)
                    .fillMaxHeight()
                    .padding(top = 14.dp, bottom = 32.dp, end = ScrollBarInset),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
        }
    }
    }
}

/** Un changement du journal : titre puis détail du commit. La date et l'heure sont portées par
 *  l'en-tête de la version, une seule fois. [query] surligne le terme cherché. */
@Composable
private fun ChangelogRow(item: ChangelogItem, query: String, lang: String) {
    val detail = item.detailIn(lang)
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(changelogText(item.titleIn(lang), query), style = MaterialTheme.typography.bodyMedium)
        if (!detail.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                changelogText(detail, query),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Texte du journal avec son Markdown léger rendu : les messages de commit emploient `**gras**`
 * et `` `code` ``, qui s'affichaient tels quels. Un marqueur sans fermeture reste en clair.
 * [query] est surligné sur le texte une fois les marqueurs retirés.
 */
@Composable
private fun changelogText(text: String, query: String): AnnotatedString {
    val background = MaterialTheme.colorScheme.primaryContainer
    return remember(text, query, background) {
        val (body, ranges) = markdownText(text)
        buildAnnotatedString {
            append(body)
            ranges.forEach { (range, code) ->
                addStyle(
                    if (code) SpanStyle(fontFamily = FontFamily.Monospace)
                    else SpanStyle(fontWeight = FontWeight.Bold),
                    range.first,
                    range.last + 1
                )
            }
            termRanges(body, query).forEach {
                addStyle(SpanStyle(background = background), it.first, it.last + 1)
            }
        }
    }
}

/**
 * Découpe un Markdown léger : le texte rendu, et les plages à styler — gras pour `**…**`, code
 * pour `` `…` `` (second membre du couple à vrai). Un marqueur sans fermeture reste en clair.
 */
internal fun markdownText(text: String): Pair<String, List<Pair<IntRange, Boolean>>> {
    val out = StringBuilder(text.length)
    val ranges = mutableListOf<Pair<IntRange, Boolean>>()
    var i = 0
    while (i < text.length) {
        val marker = when {
            text.startsWith("**", i) && text.indexOf("**", i + 2) > i + 2 -> "**"
            text[i] == '`' && text.indexOf('`', i + 1) > i + 1 -> "`"
            else -> null
        }
        if (marker == null) {
            out.append(text[i])
            i++
        } else {
            val end = text.indexOf(marker, i + marker.length)
            val start = out.length
            out.append(text, i + marker.length, end)
            ranges += (start until out.length) to (marker == "`")
            i = end + marker.length
        }
    }
    return out.toString() to ranges
}
