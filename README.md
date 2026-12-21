# PressIA - lecteur RSS Android, successeur moderne de Press

**Français** · [English](README.en.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Italiano](README.it.md) · [Português](README.pt.md)

Lecteur RSS/Atom hors-ligne : Feedly, Inoreader,
FreshRSS, Miniflux, NewsBlur ou flux locaux, avec dossiers, lu/non-lu, favoris, article complet et
images conservés sur l'appareil.

## Ce que fait l'application

- **Comptes** : Feedly, Inoreader, FreshRSS, Miniflux, NewsBlur et flux RSS/Atom locaux ; plusieurs comptes à la fois.
- **Dossiers et flux** : créer, renommer, déplacer ou supprimer dossiers et abonnements ; une URL de vidéo YouTube ou de tweet suit sa chaîne ou son compte.
- **Lecture** : quatre présentations, tailles de texte réglables, thèmes clair, sombre, AMOLED ou automatique ; lus/non-lus, favoris et « Read later » suivent les comptes ; textes et images conservés hors-ligne.
- **Article complet** : extrait de la page complète à la demande, conservé et préservé à la synchronisation.
- **Sélection et recherche** : sélectionner un texte pour chercher dans l'application, sur Internet ou le traduire ; recherche locale, doublons et statistiques de lecture.
- **Vidéos** : lecteur YouTube intégré avec plein écran, vidéo en tête des articles de chaînes YouTube et fichiers vidéo des flux.
- **Écoute** : lecture à voix haute, commandes depuis le volet des notifications et l'écran verrouillé.
- **Règles** : appliquent automatiquement marquage lu, favori ou surlignage à une recherche enregistrée et signalent les nouveaux articles.
- **Confort de liste** : marquage lu au défilement, bouton « descendre » jusqu'au dernier non-lu, glissements et actions rapides configurables.
- **Synchronisation en arrière-plan** : optionnelle, à l'intervalle choisi, avec notification des nouveaux articles.
- **Sauvegarde** : export/import par sections, OPML pour les flux locaux et copie automatique dans la sauvegarde Google.
- **Widgets** : derniers articles non lus et compteur de non-lus, avec apparence et titre réglables.

### En détail

À l'usage : les dossiers peuvent être fusionnés entre comptes ou séparés, et leur ordre part chez Feedly ; l'ajout ou le retrait d'un flux s'applique aussi au compte choisi, et l'URL d'une vidéo YouTube ou d'un tweet ajoute le flux de sa chaîne ou de son compte X.

Un article ouvert garde son extrait et ses images hors-ligne ; la sélection de texte propose « Rechercher dans l'application », « Rechercher sur Internet » ou « Traduire », et le double-tap extrait l'article complet, conservé et préservé par les resynchronisations.

Les vidéos YouTube se lisent dans l'article avec plein écran et titre ; la lecture à voix haute se commande depuis le volet des notifications et l'écran verrouillé (pas de service de premier plan).

Les règles appliquent marquage lu, favori ou surbrillance et signalent les nouveaux articles par bandeau ou notification.

La recherche porte sur titre, auteur ou texte, avec doublons et statistiques de lecture (temps compté seulement au premier plan).

Hors-ligne, la file des lus et étoiles part au retour du réseau ; la synchro de fond optionnelle (1 à 24 h, Wi-Fi uniquement) peut notifier les nouveaux articles.

La sauvegarde exporte/importe par sections en JSON (20 Mo maximum, jetons optionnels), en OPML pour les flux locaux, avec copie automatique pour la sauvegarde Google ; les jetons des comptes sont chiffrés par le Keystore Android et à reconnecter sur un autre appareil.

Les widgets affichent les derniers non-lus (tout, une règle, un flux ou dossier, ou depuis 1/3/6/12/24 h) ou un compteur de non-lus, avec apparence et titre réglables et actualisation par une vraie synchronisation en arrière-plan.

## Structure

- `data/local` : Room (`categories`, `subscriptions`, `articles`, `sync_queue`,
  `reading_events`, `extract_events`) + DataStore `Prefs`.
- `data/remote` : contrat `FeedProvider` et ses implémentations
  (`FeedlyProvider`, `InoreaderProvider` — FreshRSS en hérite —, `MinifluxProvider`,
  `NewsBlurProvider`, `LocalProvider`), services Retrofit (`CloudApis.kt`), analyseur
  RSS/Atom (`LocalRssFetcher.kt`).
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
