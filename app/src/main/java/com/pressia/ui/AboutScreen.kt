// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
@file:OptIn(coil.annotation.ExperimentalCoilApi::class)

package com.pressia.ui
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.roundToInt
import com.pressia.data.FailedImage
import com.pressia.data.FeedSort
import com.pressia.data.MAX_BACKUP_BYTES
import com.pressia.data.MAX_OPML_BYTES
import com.pressia.data.Sections
import com.pressia.data.StatsPeriod
import com.pressia.data.dayLabelShort
import com.pressia.data.exportJson
import com.pressia.data.fmtDuration
import com.pressia.data.importJson
import com.pressia.data.markBackupPoint
import com.pressia.data.local.ArticleEntity
import com.pressia.data.local.Prefs
import com.pressia.data.readCapped
import com.pressia.data.sortFeeds
import com.pressia.ui.theme.toHex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Écran « À propos » : nom, version, description courte, bouton vers le code source,
 * puis résumé cherchable des fonctionnalités et règles de l'application. */
@Composable
fun AboutScreen(onChangelog: () -> Unit = {}) {
    val ctx = LocalContext.current
    val version = remember { appVersionName(ctx) }
    var query by remember { mutableStateOf("") }
    // Filtrage simple sur le titre et le texte : le résumé reste lisible sans quitter l'écran.
    val shown = remember(query) {
        if (query.isBlank()) ABOUT_TOPICS
        else ABOUT_TOPICS.filter {
            it.title.contains(query, ignoreCase = true) || it.body.contains(query, ignoreCase = true)
        }
    }
    // Texte sélectionnable (mêmes actions que l'écran article : copier, chercher, traduire) —
    // le résumé se cite souvent.
    val scroll = rememberScrollState()
    SelectableArea {
    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = androidx.compose.ui.res.painterResource(com.pressia.R.drawable.ic_launcher),
                contentDescription = null,
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(18.dp))
            )
            Spacer(Modifier.height(12.dp))
            Text("PressIA", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (!version.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                // Même geste que dans le tiroir : le numéro de version (avec sa date de build)
                // ouvre le journal des modifications.
                Text(
                    "Version $version", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable(onClick = onChangelog)
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                "Distribué sous GNU AGPL-3.0",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Lecteur RSS Android développé grâce à OpenCode, Muse Spark 1.3 free et " +
                    "DeepSeek 4.1 Flash par Jean-Cyril Poiraud (inspiré par Press) : Feedly, Inoreader, " +
                    "FreshRSS ou flux locaux, 100 % Jetpack Compose, lecture hors-ligne et article complet " +
                    "via Readability.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            // minSdk 26 (app/build.gradle.kts) : Android 8.0 Oreo.
            Text(
                "Nécessite Android 8.0 (API 26) ou plus récent.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            OutlinedButton({ openUrl(ctx, "https://github.com/JC-LGMS/PressIA-JCP") }) {
                Text("Code source")
            }
        }
        Spacer(Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(Modifier.height(16.dp))
        Text("Fonctionnalités et règles", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Rechercher…") },
            leadingIcon = { Icon(Icons.Filled.Search, null) }, singleLine = true
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (query.isBlank()) "${ABOUT_TOPICS.size} sujets"
            else "${shown.size} sujet(s) pour « $query »",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        if (shown.isEmpty()) {
            Text(
                "Aucun sujet ne correspond : essayez un autre mot (ex. « favoris », « hors-ligne », « sauvegarde »).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            shown.forEach { topic ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(highlightTerm(topic.title, query), style = MaterialTheme.typography.titleSmall)
                        Text(
                            highlightTerm(topic.body, query), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
    ColumnPositionIndicator(
        scroll,
        Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = ScrollBarInset)
    )
    }
    }
}

/** Un sujet du résumé « À propos » : titre court + règle ou fonctionnalité en une phrase. */
internal data class AboutTopic(val title: String, val body: String)

/**
 * Occurrences de [term] dans [text], casse ignorée — le même test que le filtre de la recherche,
 * qui retient un sujet dès que son titre ou son résumé le contient.
 */
fun termRanges(text: String, term: String): List<IntRange> {
    if (term.isEmpty()) return emptyList()
    val out = mutableListOf<IntRange>()
    var from = 0
    while (true) {
        val at = text.indexOf(term, from, ignoreCase = true)
        if (at < 0) return out
        out.add(at until at + term.length)
        from = at + term.length
    }
}

/** Texte du résumé avec le terme cherché surligné : on voit tout de suite pourquoi il est là. */
@Composable
internal fun highlightTerm(text: String, term: String): AnnotatedString {
    val background = MaterialTheme.colorScheme.primaryContainer
    return remember(text, term, background) {
        val ranges = termRanges(text, term)
        if (ranges.isEmpty()) AnnotatedString(text)
        else buildAnnotatedString {
            append(text)
            ranges.forEach { addStyle(SpanStyle(background = background), it.first, it.last + 1) }
        }
    }
}

/**
 * Ce que PressIA sait faire et les règles qu'elle applique, en langage utilisateur.
 * Chaque entrée reprend un comportement réel et vérifiable de l'application (voir l'écran
 * ou le réglage cité) : en ajouter un nouveau impose de vérifier le comportement d'abord.
 */
internal val ABOUT_TOPICS = listOf(
    AboutTopic(
        "Comptes : Feedly, Inoreader, FreshRSS, flux locaux",
        "Feedly et Inoreader se connectent sur leur page officielle intégrée (le jeton ou le cookie de " +
            "session est repris automatiquement), FreshRSS par l'adresse de son serveur avec un " +
            "identifiant et un mot de passe (l'API Google Reader du serveur doit être active), et les " +
            "flux RSS/Atom saisis à la main restent dans PressIA " +
            "sans compte (HTTP accepté comme HTTPS, un serveur qui répond 5xx ou 429 est retenté une fois, et " +
            "le flux prend le nom que son fichier annonce). Plusieurs comptes coexistent, l'actif est " +
            "synchronisé en premier ; reconnecter le " +
            "même utilisateur remplace son jeton sans doublon : dossiers, abonnements et articles restent. " +
            "Les identifiants d'application Inoreader (App ID, App Key, en-tête d'autorisation) se saisissent " +
            "et se remplacent dans Comptes. Une adresse de compte X/Twitter (x.com/<compte>, twitter.com " +
            "accepté) est lue comme un flux local : ses publications publiques récentes deviennent des " +
            "articles, par le relais api.fxtwitter.com — X ne propose plus de flux RSS."
    ),
    AboutTopic(
        "Ajouter ou retirer un flux",
        "L'icône « + » de la barre de l'Accueil — la même dans le menu d'un dossier et sur l'écran " +
            "Comptes — ouvre la fenêtre d'ajout : l'URL du flux, puis « Ajouter chez », c'est-à-dire " +
            "Local ou l'un des comptes connectés. Chez un agrégateur, l'abonnement part au compte " +
            "avant d'être écrit sur l'appareil : un refus est annoncé (« Ajout refusé par Inoreader : " +
            "l'URL est-elle celle d'un flux ? ») et ne laisse rien en base. Ajouté depuis un dossier, " +
            "le flux est rangé des deux côtés. « Se désabonner », dans le menu d'un flux, le retire " +
            "aussi du compte et supprime ses articles et ses images de l'appareil ; la confirmation " +
            "dit de quel compte il s'agit, et le bandeau du bas suit l'opération étape par étape " +
            "jusqu'à son résultat."
    ),
    AboutTopic(
        "Synchronisation : bouton, lancement, fréquence",
        "Le bouton d'actualisation, la synchronisation au lancement (désactivable) et le tirer-pour-actualiser " +
            "récupèrent la même chose : nouveaux articles, tableau « Read later » et images des articles " +
            "(miniature déclarée et images du corps, une seule requête par image même partagée ; un SVG est " +
            "accepté, une image au-delà de 10 Mo est écartée). Celles qui n'arrivent pas sont comptées en fin " +
            "de synchro — « Voir le détail » nomme le flux, l'article, la cause (404, délai dépassé, image " +
            "trop lourde…) et l'adresse, qu'un appui copie. Application " +
            "ouverte, la synchronisation repart d'elle-même à la fréquence réglée (10 minutes par défaut, " +
            "0 = manuelle) ; fermée, il n'y en a aucune. Les favicons, " +
            "eux, ne se téléchargent que lorsqu'ils manquent ou que le mois a passé : première synchronisation, " +
            "flux arrivé depuis, cache vidé, puis une fois par mois (et à la demande avec « Actualiser " +
            "favicons »). Sans compte ni flux, la synchro manuelle le dit au lieu de tourner à vide ; " +
            "hors-ligne, rien ne part. Le bas du menu rappelle la date et l'heure de la dernière " +
            "synchronisation réussie."
    ),
    AboutTopic(
        "Lecture hors-ligne et article complet",
        "Extraits, images et articles complets (extraits via Readability) sont conservés pour lire sans réseau. " +
            "« Images hors-ligne » et « Wi-Fi uniquement » règlent ce qui se télécharge et quand. Quand " +
            "l'extraction échoue (site protégé ou injoignable), l'article reste affiché dans sa version du " +
            "flux, avec un message qui dit pourquoi."
    ),
    AboutTopic(
        "Écran article : texte, tableaux, vidéos",
        "Le contenu du flux est mis en forme : titres, gras, italique, souligné, barré, surligné, listes, " +
            "citations, légendes et tableaux (en-tête et lignes alternées). Un lien reste dans sa phrase. " +
            "Le texte se sélectionne (appui long) avec deux actions en plus de Copier : « Rechercher sur " +
            "Internet » et « Traduire » ; le même menu sert dans À propos et dans le Journal des " +
            "modifications. Une vidéo YouTube se lit dans l'article (plein écran par le bouton " +
            "d'agrandir, titre sous le lecteur) ; une iframe qui n'est pas une vidéo — carte d'un autre " +
            "article, formulaire — s'affiche en lien, jamais comme un lecteur."
    ),
    AboutTopic(
        "Images : grand format sans re-téléchargement",
        "Toucher une image de l'article l'ouvre en plein écran (pincer pour zoomer, tap pour fermer). PressIA y " +
            "affiche la copie déjà téléchargée — la miniature conservée par la synchronisation, ou l'image du " +
            "corps servie par le cache disque : ouvrir une image ne redemande rien au réseau."
    ),
    AboutTopic(
        "Vues : compacte, liste, carte, magazine",
        "Quatre présentations au choix dans les réglages. L'œil ne montre que les non-lus, mémorisé par flux " +
            "et par dossier ; les boutons haut/bas longent la liste, et le bouton bas s'arrête d'abord au " +
            "dernier non-lu simple avant le tout bas (sauf Favoris et Read later)."
    ),
    AboutTopic(
        "Repères d'écran : compteurs et retour",
        "Le titre d'une liste annonce entre parenthèses le nombre d'articles non lus de son périmètre — " +
            "« Tous les articles (12) », un dossier, un flux — comme « Accueil (n) », et rien quand tout est " +
            "lu. Sur la liste d'un dossier ou d'un flux, le balayage vers la droite affiche une icône Accueil " +
            "dès le début du geste et ramène à l'accueil au relâchement ; un frôlement ne fait rien."
    ),
    AboutTopic(
        "Appui long : marquages groupés",
        "Un appui long sur un article propose « marquer lus les plus récents / les plus anciens », l'article " +
            "touché restant tel quel. Sur l'accueil, un appui long sur un flux ou sur un dossier ouvre le menu " +
            "de la ligne, où « Tout marquer comme lu » porte exactement le périmètre touché. Sur Inoreader, les " +
            "articles non lus sont marqués sur le serveur sans passer par le « tout comme lu » du site, qui lui " +
            "ne se défait pas : l'annulation y fonctionne donc aussi. Les favoris et le " +
            "Read later ne sont jamais touchés par ces marquages. Chaque marquage groupé (« tout marquer lu » " +
            "inclus) propose un bouton Annuler. Pendant l'envoi au compte, une barre en bas montre " +
            "l'avancement (« n/total », une étape par compte) ; annuler pendant l'envoi arrête les marquages " +
            "pas encore partis, et ceux déjà partis sont corrigés."
    ),
    AboutTopic(
        "Favoris et Read later : jamais marqués lus",
        "Pour Feedly et Inoreader, l'étoile de l'application est le « Read later » du compte — le " +
            "tableau du service (nommé « Read later » chez Inoreader), que son propre site alimente aussi — ; " +
            "ailleurs c'est un favori local. Le filtre des Favoris propose chaque tableau séparément " +
            "(« À lire plus tard - Feedly », « À lire plus tard - Inoreader ») et leur réunion avec les " +
            "étoiles PressIA (« Tous les favoris »), avec le périmètre de flux réglable. " +
            "Ni « tout marquer lu », ni le menu d'appui long, ni les doublons ne les font passer " +
            "en lu : « tout marquer lu » bascule à l'unité dès qu'un favori ou un Read later doit rester non lu. " +
            "Un favori garde aussi sa source (le nom du flux) figée avec lui, même si ce flux est supprimé ensuite."
    ),
    AboutTopic(
        "Gestes configurables",
        "Balayage vers la gauche ou la droite (favori, lu/non-lu, partage, Instapaper), bouton de fin de ligne, " +
            "icônes de l'écran article : tout se règle. Dans l'article ouvert, double-tap, balayage gauche " +
            "et balayage droit se choisissent aussi (navigation entre articles par défaut) ; les articles " +
            "parcourus sont ceux de la liste d'où l'on vient — le flux, mais aussi les Favoris, les résultats " +
            "de la Recherche et les Doublons ; au bout du parcours, continuer dans le même sens ramène " +
            "à la liste, geste et icône compris ; sur une image, " +
            "un simple tap l'ouvre en grand et un double-tap déclenche l'action réglée pour le double-tap. " +
            "Toucher le favicon ou la miniature marque lu sans ouvrir (désactivable)."
    ),
    AboutTopic(
        "Ouverture : PressIA, onglet, navigateur",
        "Dans PressIA (extrait hors-ligne, article complet au double-tap — configurable, Readability " +
            "par défaut — ou via l'icône Readability à activer dans les réglages), dans un onglet intégré, " +
            "ou directement dans le navigateur : le mode se choisit dans les réglages. Épinglé, le complet " +
            "s'applique à tous les articles ouverts ; sauf « Readability persistant », le retour à " +
            "l'accueil le coupe."
    ),
    AboutTopic(
        "Conservation : quota par flux et historique",
        "Seul le quota par flux (100 à 10 000 articles, 1 000 par défaut) limite la taille hors-ligne, avec une " +
            "fenêtre d'historique de 0 à 36 mois (0 = sans limite, 1 par défaut, appliqué à la première " +
            "connexion d'un compte). Les favoris sont toujours gardés ; une reconnexion récente ne " +
            "retélécharge pas cet historique."
    ),
    AboutTopic(
        "Recherche et doublons",
        "La recherche n'interroge que les articles déjà en base, sur le titre par défaut (auteur compris ; " +
            "« Inclure le texte » ajoute résumé et contenu) et se pagine par 200 : la suite arrive au " +
            "défilement, et le compteur l'annonce tant qu'il en reste. L'œil ne montre que les non-lus " +
            "(un toast le confirme), choisir une portée relance la recherche, la croix rouge vide la " +
            "requête et rend le clavier. Son état " +
            "survit à l'ouverture d'un article et au retour, jusqu'à la fermeture de l'application, et " +
            "« Marquer tous lus » s'annule. L'écran doublons compare « tous » les non lus et peut tout marquer " +
            "lu sauf le plus récent."
    ),
    AboutTopic(
        "Règles de recherche",
        "Une règle est une recherche enregistrée sous un nom, avec sa portée et l'option « texte ». " +
            "Depuis l'écran Recherche, le bouton « Règle » l'enregistre ; la modale choisit ce " +
            "qu'elle fait des articles trouvés (les marquer lus, les ajouter aux favoris, les mettre " +
            "en surbrillance) et si elle signale les nouveaux articles dans un bandeau. Une règle " +
            "active s'applique après chaque synchronisation ; la page Règles permet de la lancer, " +
            "de la modifier, de la désactiver ou de la supprimer. Les surbrillances sont recalculées " +
            "à chaque application : désactiver ou supprimer une règle retire les siennes. Les règles " +
            "vont dans la sauvegarde (section « Règles de recherche automatique ») et dans la copie " +
            "automatique du téléphone."
    ),
    AboutTopic(
        "Ce qui reste non lu",
        "Un article ouvert devient lu, et son retour en non lu est possible depuis l'en-tête de l'article. " +
            "Les agrégateurs balaient eux-mêmes les non-lus : Feedly au-delà de 31 jours, Inoreader " +
            "au-delà de 30. PressIA garde donc l'état local des articles plus vieux déjà connus — le " +
            "service, lui, les tient déjà pour lus. " +
            "Ce garde-fou se coupe dans Réglages, « Garder non lu au-delà des 31 jours ». " +
            "Partout ailleurs, un article passé en lu dans PressIA l'est aussi sur le site, " +
            "y compris par un marquage groupé. " +
            "Les favoris et le Read later ne sont jamais marqués lus en masse."
    ),
    AboutTopic(
        "Sauvegarde et restauration",
        "Un seul fichier : options, statistiques, abonnements, favoris/lus et règles de recherche, au " +
            "choix ; les jetons ne partent " +
            "que si on les inclut. L'export n'annonce « Sauvegarde effectuée » qu'après avoir vérifié ce qui " +
            "est réellement écrit dans le fichier. Restaurer deux fichiers d'affilée ne perd rien : les favoris " +
            "et les lus de flux locaux dont les articles ne sont pas encore arrivés s'ajoutent à ceux du " +
            "fichier précédent, en attente d'une synchronisation ; les règles du fichier sont fusionnées " +
            "avec celles déjà présentes (même identifiant : le fichier gagne). Seuls les dossiers créés en local sont " +
            "sauvegardés : ceux des comptes sont re-créés par la synchronisation. En plus, la sauvegarde " +
            "Google du téléphone garde les réglages et les jetons de compte, mais jamais le contenu des " +
            "articles (trop lourd pour son quota) : flux locaux, favoris, lus et règles sont recopiés dans un petit " +
            "fichier, réécrit en arrière-plan et après chaque synchronisation. PressIA rappelle de " +
            "sauvegarder au plus une fois par mois, et seulement si des réglages ont changé depuis la " +
            "dernière sauvegarde. Un fichier OPML s'importe et s'exporte aussi : les flux locaux avec " +
            "leurs dossiers, les abonnements d'un compte restant chez leur service (un flux déjà suivi " +
            "n'est pas dupliqué)."
    ),
    AboutTopic(
        "Cache, favicons, déconnexion",
        "« Vider le cache » supprime les images téléchargées et les articles complets extraits, mais garde les " +
            "articles (ré-extraits à l'ouverture) ; la synchronisation suivante reprend les images et les " +
            "favicons, redevenus dus. « Actualiser favicons » ne touche qu'aux favicons (source : agrégateur ou " +
            "sites en direct) et repart pour un mois. Le détail du cache " +
            "(« articles », « images », « miniatures ») est dans Réglages. " +
            "Se déconnecter supprime articles, miniatures, cache d'images et file d'attente du compte, et rend " +
            "l'espace libéré ; les statistiques de lecture, elles, sont conservées (remise à zéro depuis Stats)."
    ),
    AboutTopic(
        "Dossiers fusionnés ou séparés",
        "« Fusionner » regroupe les dossiers de même nom de tous les comptes comme dans Feedly ; « Séparer » " +
            "garde un dossier par compte pour ne jamais confondre deux comptes. Un dossier appartient à un " +
            "compte : déplacer un flux (menu de la ligne → « Déplacer vers un dossier ») part chez son " +
            "agrégateur, et un refus du compte est annoncé au lieu d'être défait à la synchronisation " +
            "suivante. Dans cette modale, le compte s'affiche en petit sous le nom de chaque dossier. " +
            "Créer un dossier demande où il doit vivre dès qu'il y a un choix (flux locaux et/ou plusieurs " +
            "comptes) : il naît vide chez le compte — Feedly le garde ; Inoreader ne garde pas de dossier " +
            "vide, il le reçoit au premier flux qu'on y range. Le renommer part chez le compte de la même " +
            "façon, qui réécrirait sinon son nom à la synchronisation suivante. Le supprimer aussi : le " +
            "dossier disparaît chez le compte, les flux restent abonnés et repassent dans « Flux sans " +
            "dossier ». Un dossier qui n'existe que " +
            "dans l'application est de même créé chez le compte du premier flux qu'on y range. " +
            "« Monter » et « Descendre » suivent la liste affichée — un dossier fusionné se déplace " +
            "donc comme un autre — et l'ordre des dossiers part chez Feedly, qui le garde pour son " +
            "application ; Inoreader n'a pas d'ordre de dossiers."
    ),
    AboutTopic(
        "Limites réseau et session expirée",
        "Trop de demandes d'affilée (erreur 429) affiche un message d'attente avec le délai demandé, jamais " +
            "confondu avec une session expirée. Une session morte est annoncée avec un raccourci " +
            "« Reconnecter » qui ouvre directement la page de connexion du compte concerné. Reconnecter un " +
            "compte déjà connu dont la dernière synchro réussie a moins d'un mois relance une synchronisation " +
            "normale, sans retélécharger tout l'historique."
    ),
    AboutTopic(
        "Statistiques de lecture",
        "L'écran Stats compte les articles ouverts, le temps de lecture par flux et les ouvertures par jour, sur " +
            "une journée, 7 jours, 30 jours, une année ou tout l'historique. Les traces de lecture survivent à la " +
            "suppression d'un flux ou d'un compte (elles s'affichent alors sous « Flux supprimé ») : la remise à " +
            "zéro est un bouton de cet écran, avec confirmation, et les compteurs repartent de là."
    ),
    AboutTopic(
        "Version et Journal",
        "Le numéro de version avance tout seul à chaque modification de l'application. Toucher le numéro de " +
            "version avec sa date de build — en bas du menu ou sur cet écran — ouvre le Journal : " +
            "l'onglet « Modifications » liste chaque changement livré, avec sa date, son heure et son " +
            "détail, depuis la première version ; l'onglet « Synchronisation » montre les 48 dernières " +
            "heures de synchronisation (réussites, erreurs et leurs causes, images manquantes et leur " +
            "adresse, refus de la file)."
    ),
    AboutTopic(
        "Apparence et confort de lecture",
        "Thème de nuit (sombre, AMOLED), accent, fond, quatre tailles de police, échelles du menu " +
            "et de l'accueil : tout est réglable et exporté avec la sauvegarde. L'apparence automatique " +
            "suit la lumière ambiante — seuil et délai de bascule (3 secondes par défaut) se règlent."
    ),
    AboutTopic(
        "Licences et code source",
        "PressIA est distribué sous GNU AGPL-3.0 « seulement » (et non « ou toute version ultérieure ») : " +
            "le code source accompagne chaque version publiée, sur le dépôt GitHub, et une licence " +
            "commerciale sans obligation de publication est délivrée sur demande. Les bibliothèques " +
            "assemblées dans l'application gardent leurs propres licences, compatibles : AndroidX, " +
            "Jetpack Compose, Room, DataStore, WorkManager, Kotlin et kotlinx, OkHttp, Retrofit, Coil, " +
            "AndroidSVG (Apache-2.0) et Jsoup (MIT) ; leurs mentions de copyright sont conservées."
    )
)
