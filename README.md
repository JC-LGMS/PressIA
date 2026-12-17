# PressIA - lecteur RSS Android, successeur moderne de Press

**Français** · [English](README.en.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Italiano](README.it.md) · [Português](README.pt.md)

Lecteur RSS/Atom 100 % Jetpack Compose, hors-ligne d'abord : Feedly, Inoreader,
FreshRSS, Miniflux, NewsBlur ou flux locaux, avec dossiers, lu/non-lu, favoris, article complet et
images conservés sur l'appareil.

## Ce que fait l'application

- **Comptes** : Feedly et Inoreader par leur page officielle intégrée (jeton de
  session ou cookie repris automatiquement), FreshRSS par l'adresse du serveur
  avec identifiant et mot de passe, Miniflux par l'adresse du serveur avec
  identifiant et mot de passe (ou une clé d'API), NewsBlur par identifiant et mot
  de passe, et des flux RSS/Atom saisis à la main, sans compte. Plusieurs comptes
  coexistent sans se confondre.
- **Dossiers** : fusionnés (même nom chez tous les comptes) ou séparés (un
  dossier par compte). Créer, renommer ou supprimer un dossier part chez le
  compte qui le porte ; l'application le crée chez lui au premier flux rangé
  dedans, et affiche le compte sous chaque dossier au déplacement. « Monter » et
  « Descendre » réordonnent l'écran, dossier fusionné compris, et l'ordre part
  chez Feedly (Inoreader n'a pas d'ordre de dossiers).
- **Flux** : une icône « + » (Accueil, menu d'un dossier, Comptes) ajoute un
  flux — local, ou chez le compte choisi : l'abonnement part au compte avant
  d'être écrit sur l'appareil, et un refus ne laisse rien. « Se désabonner » le
  retire aussi du compte, efface ses articles et ses images, et s'annonce dans le
  bandeau du bas, étape par étape. L'URL d'une vidéo ou d'un Short YouTube ajoute
  le flux de sa chaîne, celle d'un tweet celui de son compte X.
- **Lecture** : quatre vues (liste, carte, magazine, compacte - le titre de la
  compacte peut passer sur trois lignes), quatre tailles de
  police, thème clair/sombre/AMOLED et apparence automatique selon la lumière
  ambiante. La barre d'état prend la couleur du fond ou reste noire (noire par
  défaut quand le téléphone a des boutons de navigation). Un article ouvert est
  conservé hors-ligne (extrait du flux, images).
- **Sélection** : le texte d'un article se sélectionne (appui long) et le menu
  propose « Rechercher dans l'application » (bibliothèque locale, dans le flux de
  l'article), « Rechercher sur Internet » ou « Traduire ».
- **Article complet** : extraction Readability maison (Jsoup) au double-tap,
  conservée en base et préservée par les resynchronisations.
- **Vidéos** : YouTube lu dans l'article (lecteur intégré, plein écran de
  l'application, titre sous le lecteur) ; un flux de chaîne YouTube affiche sa
  vidéo en tête de l'article et sa description en paragraphes (liens et hashtags
  cliquables) ; un fichier vidéo d'un flux se lit dans la page.
- **Écouter un article** : le bouton casque lit le titre et le texte à voix haute ;
  lecture et pause, article précédent et suivant se commandent depuis le volet des
  notifications et l'écran verrouillé (carte média du système), un appui sur la
  notification rouvre l'article lu. Pas de service de premier plan : la lecture
  s'arrête si Android ferme l'application.
- **Règles** : une recherche enregistrée applique automatiquement ses actions
  (marquer lu, favori, surbrillance) après chaque synchronisation ; elle signale
  les nouveaux articles par un bandeau dans l'application ou une notification
  système qui ouvre sa recherche d'un appui (Android 13+ demande la permission).
- **Recherche locale** (titre, auteur, ou texte), **doublons** (titre normalisé,
  groupés, « tout sauf le plus récent »), **statistiques de lecture**
  (ouvertures, temps par flux, activité par jour, passés en lu sans ouvrir — le
  temps ne compte que l'application au premier plan).
- **Hors-ligne** : file montante des lus/étoiles poussée au retour du réseau,
  images et miniatures téléchargées sous plafond, réglages « Wi-Fi uniquement »,
  quota par flux et durée d'historique.
- **Synchro en arrière-plan** (option, coupée par défaut) : une passe toutes les
  X heures (1 à 24), application fermée — mêmes articles, images et « Read
  later » que le bouton, sans rien afficher sauf si « Me notifier les nouveaux
  articles » est activé : une notification système annonce alors les nouveaux
  articles reçus (Android 13+ demande la permission). Android décide du moment
  exact ; « Wi-Fi uniquement » devient une contrainte, la passe attend alors le
  réseau.
- **Sauvegarde** : export/import JSON par sections (réglages, stats, comptes,
  favoris et lus, jetons seulement si demandés), import plafonné à 20 Mo, OPML
  pour les flux locaux (charset du fichier respecté), et copie automatique
  silencieuse pour la sauvegarde Google du téléphone. Les jetons des comptes sont
  chiffrés sur l'appareil par le Keystore Android : une sauvegarde restaurée sur
  un autre appareil ne peut pas les déchiffrer et les comptes sont à reconnecter.
- **Widgets d'écran** : grand widget des derniers articles non lus (tout, une
  règle, un flux ou un dossier, ou depuis 1/3/6/12/24 h), défilant, et petit
  compteur de non-lus ; apparence réglable (opacité, couleurs, tailles, arrondi 0
  à 60 dp, titres sur 1 à 3 lignes), titre libre, actualisation par une vraie
  synchronisation en arrière-plan ; leurs configurations voyagent dans la
  section Options de la sauvegarde.

## Structure

- `data/local` : Room (`categories`, `subscriptions`, `articles`, `sync_queue`,
  `reading_events`, `extract_events`) + DataStore `Prefs`.
- `data/remote` : contrat `FeedProvider` et ses implémentations
  (`FeedlyProvider`, `InoreaderProvider` — FreshRSS en hérite —, `MinifluxProvider`,
  `NewsBlurProvider`, `LocalProvider`), services Retrofit (`CloudApis.kt`), analyseur
  RSS/Atom (`LocalRssFetcher.kt`), OAuth (`OAuth.kt`).
- `data` : `PressRepository` (synchro descendante et montante, file montante, rétention,
  application des règles), comptes (`AccountService.kt`, `Accounts.kt`), « Read later »
  (`ReadLaterService.kt`), dossiers (`FolderService.kt`), recherche (`SearchService.kt`),
  statistiques (`StatsService.kt`), cache et `VACUUM` (`DbMaintenance.kt`), favicons
  (`FaviconService.kt`), passe images (`ImagePass.kt`), règles pures de synchro
  (`PressPlanning.kt`, `PressText.kt`) et de base (`Database.kt`),
  sauvegarde (`Backup.kt`, `AutoBackup.kt`, `Opml.kt`), lectures plafonnées (`Bytes.kt`).
- `data/sync` : passe de fond périodique (`BackgroundSync.kt`, WorkManager).
- `data/readability` : extraction du corps d'article (Jsoup).
- `di/Locator.kt` : instanciation partagée du dépôt.
- `widget` : les deux widgets d'écran (`RemoteViews`, configuration Compose,
  actualisation WorkManager), et `data/WidgetConfig.kt` pour leur configuration.
- `ui` : Compose Material3 autour de `PressVM` (liste, article, abonnements,
  recherche, doublons, favoris, stats, réglages, comptes, journal).

Aucune vue XML pour les articles : les quatre présentations sont des branches
d'un même composable (`ArticleRow`) ; seuls les widgets d'écran ont leurs
gabarits XML (`res/layout/widget_*.xml`).

## Comptes

**Feedly** : « Se connecter avec Feedly » ouvre la page officielle dans une
WebView ; le jeton de session est repris et vérifié, sans identifiant
d'application à créer.

**Inoreader** : même principe (page du site, cookie `al`), ou la connexion OAuth
si vous déclarez votre propre application (`pressia://oauth/inoreader`).
L'API exige aussi l'« authentification applicative » (`AppId`/`AppKey`), fournie
par défaut avec celles de l'extension officielle et remplaçables dans Comptes.

**FreshRSS** : adresse du serveur (API Google Reader active), identifiant et mot
de passe. Un serveur en HTTP simple se saisit avec `http://`.

**Miniflux** : adresse du serveur (API native active), identifiant et mot de passe —
une clé d'API est créée dans le compte et seule celle-ci est conservée —, ou une clé
d'API collée dans le champ du mot de passe avec l'identifiant laissé vide. Un serveur
en HTTP simple se saisit avec `http://`.

**NewsBlur** : identifiant et mot de passe ; seul le cookie de session rendu par le
service est conservé.

**Limites de ces deux services** : chez Miniflux, un flux reste toujours dans un
dossier (« Flux sans dossier » est refusé ; supprimer un dossier déplace d'abord ses
flux vers un autre dossier, et est refusé si c'est le dernier) ; chez NewsBlur, les
sous-dossiers sont affichés au premier niveau et la suppression d'un dossier qui en
contient est refusée. Un même flux suivi par plusieurs comptes reste une seule ligne.

## Langue

Réglages → Langue propose Système, Français, English, Español, Deutsch, Italiano
et Português. Sur Android 13+, le choix est aussi disponible dans les réglages
système de l'application ; sur les versions précédentes, il est stocké par
l'application. Les chaînes de l'interface vivent dans `values/` (référence
française), `values-en`, `values-es`, `values-de`, `values-it` et `values-pt` ;
une clé manquante est refusée par `TranslationsTest`.

## Build

```powershell
./gradlew :app:assembleDebug          # APK debug
./gradlew :app:testDebugUnitTest      # tests unitaires (JVM)
./gradlew :app:connectedDebugAndroidTest   # tests instrumentés (émulateur dédié)
```

Les tests instrumentés **vident la base et les préférences de l'application** : les lancer sur un
émulateur dédié, jamais sur celui qui porte vos comptes (voir `AGENTS.md`).

Min SDK 26, target/compile 37 (Android 17), AGP 9.5 / Gradle 9.9. Kotlin 2.2.10 fourni par AGP,
porté à 2.4.20 par les plugins Compose et sérialisation. Compose 1.12.1 (BOM 2026.09.00),
Material3 1.4, Room 2.8.5, DataStore 1.3, Coil 2.7 (SVG compris), WorkManager 2.12,
Retrofit 3.0 / OkHttp 5.5 / kotlinx-serialization 1.13, Jsoup 1.24.

## Version et journal

Le numéro de version avance à chaque modification livrée. Toucher le numéro de
version (bas du tiroir ou écran À propos) ouvre le journal des modifications,
qui liste chaque changement avec sa date, son heure et son détail.

## Licence

Copyright © 2026 Jean-Cyril Poiraud.

PressIA est distribué sous **GNU Affero General Public License v3.0, et rien
d'autre** — `AGPL-3.0-only`, pas « ou toute version ultérieure » (voir
`LICENSE`) : usage, modification et redistribution libres, à condition de
conserver les mentions de copyright et de mettre le code source correspondant à
disposition — y compris quand le logiciel est proposé en service réseau.

Un **usage commercial sans les obligations de l'AGPL** (intégration dans un
produit fermé, service en ligne sans publication des sources) demande une
**licence commerciale**, délivrée sur demande : voir `LICENSING.md`.
