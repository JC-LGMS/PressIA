# PressIA — notes pour les agents

Ce fichier est la mémoire d'ingénierie du projet : les règles qui ne se devinent pas dans le
code, et surtout celles qu'un bug a coûtées. **Une ligne = un piège déjà rencontré** : ne pas
l'effacer parce qu'elle paraît évidente.

Trois conventions : le **gras** marque un invariant ; « constaté » et les chiffres datent le
bug qui a produit la règle ; `shortcut:` marque une limite assumée (dernière section).

## Sommaire

1. [Projet](#projet) — pile, contraintes de build, carte des modules
2. [Travailler ici](#travailler-ici) — compiler, tester, version et journal, avant de
   commiter, release, licence
3. [Machine](#machine) — chemins de cette machine, émulateur, pilotage par adb
4. [Sources et synchronisation](#sources-et-synchronisation) — comptes, flux locaux,
   dossiers, file montante, réconciliation, planification
5. [Dans un article](#dans-un-article) — blocs HTML, sélection, images, vidéos
6. [Images et miniatures](#images-et-miniatures) — passe images, cache, hors-ligne
7. [Données et cache](#données-et-cache) — Room, plafonds, Readability, rétention,
   sauvegardes
8. [Interface](#interface) — navigation, listes, recherche, règles, réglages
9. [Étendre](#étendre) — ajouter un agrégateur cloud, FreshRSS
10. [Limites assumées](#limites-assumées)

## Projet

Lecteur RSS Android (Feedly / Inoreader / flux locaux). **100 % Jetpack Compose** : il n'existe
aucun `res/layout`, aucun ViewHolder/Adapter, aucun `viewBinding` — sauf les **deux** gabarits du
widget d'écran (`res/layout/widget_articles.xml`, `widget_row.xml`), un widget ne pouvant pas être
en Compose sans Glance. Les 4 vues articles
(`list` / `card` / `magazine` / `compact`) sont des branches d'un `when (mode)` dans
`ArticleRow` (`app/src/main/java/com/pressia/ui/Components.kt`).

Les écrans sont découpés par job, pas par taille : `ui/ArticleScreen.kt` (l'écran article, la
sélection et la visionneuse), `ui/ArticleBlocks.kt` (HTML → blocs : `ABlock`, `articleBlocks`,
aide YouTube pure), `ui/ArticlePlayer.kt` (lecteur vidéo, WebView YouTube, plein écran),
`ui/ExtraScreens.kt` (recherche, doublons), puis `ui/SettingsScreen.kt`, `ui/StatsScreen.kt`,
`ui/BackupScreen.kt` et `ui/AboutScreen.kt`. Chercher une fonction dans le mauvais fichier est le
seul coût du découpage ; ne pas regrouper « pour aller plus vite ».

- package / applicationId : `com.pressia`
- activité launcher : `com.pressia.MainActivity`
- compileSdk / targetSdk 37, minSdk 26
- AGP 9.5.1, Gradle 9.9.1, KSP 2.3.15. **Kotlin est intégré à AGP** (KGP 2.2.10 par défaut) ;
  le compilateur Compose et la sérialisation sont déclarés en **2.4.20**, ce qui tire KGP 2.4.20
  (AGP 9.5 accepte tout KGP ≥ 2.2.10). Même pile qu'Etwow (`C:\Perso\Projets\Android\Etwow`).
- Compose : BOM `2026.09.00` (UI **1.12.1**), Material3 **1.4.0** (la version vient du BOM, ne
  plus l'épingler). Une seule dépendance reste figée : `material-icons-extended:1.7.8`, plus
  publiée au-delà.
- **Ne jamais appliquer `org.jetbrains.kotlin.android`** : AGP 9 fournit le compilateur Kotlin et
  le plugin échouerait (« Cannot add extension with name 'kotlin' »). Pas de bloc `kotlinOptions`
  non plus : `jvmTarget` suit `compileOptions.targetCompatibility` (17).
- KSP 2.3+ exige KGP ≥ 2.3.20 et seul KSP ≥ 2.3.1 connaît le Kotlin intégré (« Using
  kotlin.sourceSets DSL … is not allowed with built-in Kotlin » avec la version imposée par
  AGP 9.5, 2.2.10-2.0.2). Room 2.8.5 est le premier Room qui va avec.
- tests unitaires en JVM dans `app/src/test/java/com/pressia/` (`PressLogicTest.kt`,
  `FeedlyAutoReadTest.kt`, `ReconnectShortcutTest.kt`, `LocalFeedDateTest.kt`, `RulesTest.kt`,
  `SyncLogTest.kt`, `BackupAuditTest.kt`, `ChangelogMarkdownTest.kt`, `ChangelogI18nTest.kt`, `AppLanguageTest.kt`,
  `XTimelineTest.kt`) et
  **tests instrumentés** dans `app/src/androidTest/java/com/pressia/` (navigation, retour, tiroir,
  sélection, gestes, visionneuse, concurrence — voir « Tests instrumentés »)

### Carte des modules `data/`

`PressRepository` reste le gros du dépôt (synchro descendante et montante, file montante,
rétention, application des règles). Les services extraits (1.51 → 1.55) :

| Fichier | Rôle |
|---|---|
| `ImagePass.kt` | passe images : miniatures, images du corps, son verrou |
| `AccountService.kt` | registre des comptes, jetons, renouvellement, sessions expirées (ses trois verrous) |
| `ReadLaterService.kt` | tableau « Read later » des comptes, son empreinte et son verrou |
| `FaviconService.kt` | favicons (passe mensuelle, préchargement) |
| `SearchService.kt` | index FTS4 et SQL brut |
| `StatsService.kt` | statistiques, remise à zéro |
| `DbMaintenance.kt` | mesure du cache, `VACUUM` |
| `FolderService.kt` | dossiers : création chez le compte, ordre, déplacement |
| `PressPlanning.kt`, `PressText.kt` | règles pures : fenêtres, quotas, formats, FTS |
| `Backup.kt`, `AutoBackup.kt`, `Opml.kt` | exports, copie automatique, OPML |
| `Bytes.kt` | lectures plafonnées |

### État du découpage

Fait : les services ci-dessus, `ImagePass` et son verrou (1.53, deux tests de concurrence), puis
`AccountService` et `ReadLaterService` (1.55). Chaque service possède ses verrous : le dépôt ne
touche plus directement à `ACCOUNTS`, `EXPIRED_ACCOUNTS` ni `READLATER_HASHES`. Reste, si le
découpage reprend : la file montante (`pushQueue`, `pushMutex`) et le rebranchement de l'interface.
La synchro descendante et `applyRules` restent volontairement dans le dépôt.

## Travailler ici

### Compilation et tests

```powershell
& $g :app:compileDebugKotlin --console=plain --offline    # vérif rapide après une modif
& $g :app:assembleDebug     --console=plain --offline    # APK debug
& $g :app:assembleRelease   --console=plain --offline    # APK release
& $g :app:testDebugUnitTest --console=plain --offline    # tests unitaires
& $g :app:connectedDebugAndroidTest --console=plain --offline   # tests instrumentés (émulateur)
```

#### Tests instrumentés (`app/src/androidTest`)

- **AVD dédié obligatoire.** Les tests vident la base et les préférences de `com.pressia` avant
  chacun (le dépôt n'a pas de point d'injection : on amorce le vrai Room + DataStore) : les lancer
  sur l'émulateur du quotidien effacerait comptes et articles. L'AVD **`Pixel_Test`** a été créé à
  la main (`avdmanager` absent du SDK) en recopiant `Pixel_10.ini`/`config.ini` dans
  `~/.android/avd/Pixel_Test.*` ; il se lance sans fenêtre :
  `emulator -avd Pixel_Test -port 5556 -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -no-snapshot`,
  puis `$env:ANDROID_SERIAL = "emulator-5556"` (sinon Gradle teste **tous** les appareils connectés).
- **Espresso 3.8.0-alpha04 est imposé** dans `androidTestImplementation` : sur l'API 37 de
  l'image, `InputManager.getInstance()` n'existe plus et Compose appelle `Espresso.onIdle()` à
  chaque synchronisation (`NoSuchMethodException` sur tous les tests, y compris en 3.7.0).
- Le socle (`AppTest`) amorce la base **avant** de lancer l'activité
  (`createEmptyComposeRule()` + `ActivityScenario`, pas `createAndroidComposeRule` qui lance trop
  tôt), coupe la synchro (`sync_interval_min = 0`) et écarte le rappel de sauvegarde. Les
  **règles** (`rules`) sont vidées aussi : elles vivent dans DataStore et s'appliqueraient au
  test suivant. `RulesScreenTest` couvre création → page Règles → « Rechercher » → suppression,
  et la modification depuis la page ; la modale se cible par `isDialog()` (un second champ de
  saisie et un second « Enregistrer » vivent derrière elle). `BackupRulesTest` passe par le dépôt :
  section `rules` exportée, absente des options, et fusion à l'import.
- **Le tiroir est toujours composé**, même fermé (hors cadre) : `exists()` voit « Accueil »,
  « Réglages », « Favoris »… Une assertion d'écran passe donc par `awaitDisplayed` /
  `awaitNotDisplayed` (visibilité), jamais par `awaitText` seul — sinon un retour raté reste vert.
- Trois repères seulement dans le code : `testTag("articleList")` (la liste), `"articleImage"` (une
  image d'article) et `"viewerImage"` (la visionneuse). Le reste se cible par texte, d'où des
  assertions **exactes** : le compteur de recherche vaut `« 1 résultat(s) · Tous les articles »`.
- Une image de test passe par un petit serveur HTTP de boucle locale (`startImageServer`) :
  `abs()` et `heroUrl` n'acceptent que `http(s)`, une URL `file://` n'est jamais rendue.
- L'œil lu/non-lu est mémorisé par périmètre dans DataStore : `resetApp` remet
  `UNREAD_ONLY_BY_FEED` à vide, sinon un test laisse l'œil ouvert au suivant.
- Un appui tactile sur une puce en bas de l'écran tombe dans la zone de geste système : après
  `performScrollTo`, passer par `performSemanticsAction(OnClick)` (cas de « Vue des articles »).
- Un corps d'article de moins de `MIN_ARTICLE_CHARS` (120) n'est pas « utilisable » : `feedHtml`
  retombe sur l'extrait RSS (`isUsableFull`). Le corps amorcé doit donc être assez long.
- **Le double appui s'injecte à la main** (`click(); advanceEventTime(120); click()`) : le
  `doubleClick()` de Compose attend `doubleTapDelayMillis`, tombe sur la fenêtre de 300 ms du
  détecteur (`detectDoubleTapInitial`, passes `Initial`) et n'ouvre pas le menu de sélection. Deux
  tests le couvrent : le texte (l'action réglée part, aucun menu `Copier`) et l'image (l'action
  part, la visionneuse ne s'ouvre pas — laisser passer le délai avant de vérifier).
- **Verrou des articles** (`SyncConcurrencyTest`) : une boucle de gestes (étoile, puis lecture)
  tourne pendant deux synchronisations d'un faux Feedly (`MAX_ITEMS` relevé à 5 000 pour que rien
  ne soit élagué ; le titre du flux, que seule la fusion remplit, prouve que la fusion a eu lieu).
  Sans `articlesMutex` la moitié des gestes est perdue — `upsertArticles` réécrit la ligne
  entière : 15 étoiles sur 121 et 14 lectures sur 122, mesuré. Les échecs remontent par
  `invokeOnCompletion` : un `runCatching` trop large rendrait le test vert alors que le geste a
  été écrasé.

APK produits (nommage personnalisé dans `build.gradle.kts`) :
- `app/build/outputs/apk/debug/PressIA-<version>-debug-<date>.apk`
- `app/build/outputs/apk/release/PressIA-<version>-release-<date>.apk`

Le renommage est effectué par une tâche **par variante** (`renameDebugApk`, `renameReleaseApk` ; hook `finalizedBy assemble*`) qui s'exécute après l'assemblage. Une tâche unique copiant les deux APK nommait l'APK resté d'un build antérieur avec la version courante : après un build release suivi d'un build debug qui incrémente, on obtenait une « release » qui ne contenait pas ce code. Chaque tâche porte un `onlyIf` sur l'échec de son assemblage (`finalizedBy` s'exécute **aussi après un échec**) et ne copie que son propre APK. Exemple : `PressIA-1.0.49-debug-20261108.apk`.

### Version et journal des modifications

- **Le numéro avance tout seul, une fois par évolution.** `app/build.gradle.kts` compare
  l'empreinte de `app/src/main` + du script à `sourceHash` dans `version.properties` : si elle a
  changé, `versionName` passe à la mineure suivante (`1.1`, `1.2`, … — deux composants, plus de
  correctif à trois chiffres depuis la 1.1) et `versionCode` augmente de 1, **avant** que
  `defaultConfig` ne les lise.
  - **Un incrément = une modification terminée, pas une compilation.** Corriger, rebuilder,
    revérifier laisse la version en place : seul le **premier** build d'une évolution
    l'incrémente. Le signal est le commit — le script interroge
    `git diff --quiet HEAD -- version.properties` ; tant que ce fichier porte un incrément non
    commité, la version est conservée (log : « conservée (incrément en attente de commit) »).
    Après le commit, la modification suivante ouvre la version suivante.
  - L'empreinte est réécrite **à chaque** build, même sans incrément : le fichier commité décrit
    exactement les sources commitées, sinon le build suivant incrémenterait à tort.
  - **Ce que couvre l'empreinte** : `app/src/main/**` (Kotlin, `res/`, manifeste…) et
    `app/build.gradle.kts` — pas les tests (`app/src/test`), ni la racine du projet (build.gradle
    racine, wrapper, `local.properties`), ni ce fichier : les toucher ne change rien à la version.
  - Ne jamais retoucher les numéros à la main.
- **Déroulé d'une évolution** (l'ordre compte) :
  1. modifier les sources et compiler autant que nécessaire : le premier build incrémente, les
     suivants conservent ;
  2. écrire l'entrée du journal (voir ci-dessous) ;
  3. **recompiler après la dernière édition** : `version.properties` doit décrire les sources
     telles qu'elles seront commitées, sinon le build suivant les verra changées et ouvrira une
     version de plus, sans rien de neuf derrière ;
  4. installer, vérifier à l'écran, puis commiter sources + journal + `version.properties`
     **ensemble** : un commit = une version.
- **Évolution abandonnée** après l'incrément (tout annulé) : rendre `version.properties` au
  commité (`git restore version.properties`) puis recompiler ; sinon le fichier porte un numéro
  pour un changement qui n'existe pas.
- **Ce que l'application affiche** : « v1.6 » sous le tiroir, et « v1.6 (2026-11-11 23:04) » sur
  l'écran À propos (le journal, lui, n'a plus d'en-tête : il s'ouvre sur la recherche et le décompte
  des changements). `appVersionName(ctx, withBuildDate = false)` pour le tiroir, la forme par défaut
  pour À propos. Le numéro vient du `PackageManager`, la date de `BuildConfig.BUILD_TIME` — donc du
  **build de l'APK**, pas du commit. Un APK construit avant la dernière édition montre une date plus
  ancienne, et c'est ce qui le trahit. La date n'apparaît plus dans le menu.
- **Journal des modifications** (`ui/Changelog.kt`, écran `ChangelogScreen`) : ouvert en touchant
  le numéro de version en bas du tiroir ou sur l'écran À propos. **À
  chaque commit qui touche l'application, ajouter un `ChangelogItem`** (date, heure du commit,
  titre, détail = le message de commit) **en tête de la version courante** de `changelog()`
  (`Changelog.kt` ; l'historique de 208 commits est à part, dans `changelogHistory()` de
  `ChangelogHistory.kt`, jamais édité) :
  compléter l'entrée existante si la version n'a pas changé, en créer une si le build l'a déjà
  incrémentée. **Chaque entrée doit aussi exister en anglais, espagnol, allemand, italien et
  portugais** dans `ui/ChangelogI18nEn.kt`, `ChangelogI18nEs.kt`, `ChangelogI18nDe.kt`,
  `ChangelogI18nIt.kt` et `ChangelogI18nPt.kt` (clé `date|heure|titre français`, titre et
  détail ; repli français) : `ChangelogI18nTest` échoue
  sinon. Ajouter l'entrée à la main dans le fichier de chaque langue, à la clé exacte.
  **Modifier un titre français change la clé** : la traduction retombe en français et le test le
  dit ; une traduction **abrégée** se voit au nombre de puces `- ` du détail, que le test compare
  au français (constaté : l'anglais de la 1.56 en manquait trois) ; une reformulation, elle, ne se
  voit pas : il faut relire les cinq langues dans le même commit.
  Un commit sans entrée laisse la page mentir sur ce qui a changé. **L'heure est
  celle du commit**, pas celle du build : la noter en dernier, puis recompiler une fois
  (l'incrément en cours est conservé) — deux entrées écrites trop tôt avaient une minute
  d'avance. **Contrôler l'écran après l'installation** (le nombre de changements doit augmenter) :
  un APK produit avant l'édition du journal affiche encore l'ancienne liste, et c'est le seul
  signal. La page n'affiche **qu'une date et une heure par version**, dans l'en-tête de la
  version : celles de son **dernier** changement (le commit qui la clôt). Les lignes de
  changements n'en portent plus, ce qui laisse toute la largeur au texte.
  **La page a un champ de recherche** : il filtre les changements sur le titre et le détail (casse
  ignorée), surligne le terme (`highlightTerm`, le même que l'écran À propos), met le décompte à
  jour et ramène la liste en haut ; l'en-tête d'une version garde la date du dernier changement de
  la version **entière**, pas du sous-ensemble filtré.
- **Un commit qui ne touche ni `app/src/main` ni `app/build.gradle.kts`** (tests, documentation,
  outillage — ce fichier compris) **ne change ni la version ni le journal** : l'empreinte ne
  couvre que ces sources, et la page ne consigne que ce qui est livré dans l'APK.
- **Ajouter des tests instrumentés ne crée pas de version.** `app/src/androidTest` n'est pas dans
  l'empreinte, mais une **dépendance de test** passe par `app/build.gradle.kts`, qui l'est : le
  build ouvrirait alors une mineure pour du code non livré. Dans ce cas seulement, laisser le build
  réécrire `sourceHash`, puis remettre `versionName`/`versionCode` à leur valeur commitée (même
  geste qu'une correction de journal, sans entrée au journal).
- L'historique initial (208 commits, jusqu'au 2026-10-25) est dans `ui/ChangelogHistory.kt`,
  généré depuis `git log` : **ne plus le modifier**. Seuls les commits qui touchent `app/src/main`
  ou `app/build.gradle.kts` y figurent (ni tests, ni documentation, ni outillage).

### Traductions (règle du projet)

- **Toute chaîne visible ajoutée en français doit avoir ses traductions dans le même commit** :
  `res/values-en`, `res/values-es`, `res/values-de`, `res/values-it` et `res/values-pt`. Une
  chaîne française modifiée (texte, ponctuation, arguments) doit être retraduite dans les cinq
  fichiers au même moment.
- `res/values/strings.xml` est la **référence française** ; `TranslationsTest` refuse une clé
  absente ou inconnue dans une traduction, une quantité de pluriel différente, un texte vide et
  des arguments de format (`%1$s`, `%2$d`) qui ne correspondent pas. Il vérifie aussi que
  `SUPPORTED_LANGUAGES` (`SupportedLanguages.kt`), `res/xml/locales_config.xml` et les dossiers
  `values-*` disent la même chose (le français est `values/`, il n'y a pas de `values-fr`).
- `NoHardcodedFrenchTest` attrape les littéraux français passés directement à un composable
  (`Text`, `Icon`, `AsyncImage`, `toast`, `contentDescription`, `MenuRow`, `SectionTitle`,
  `FavChoiceRow`, `StatCard`…) **et** aux messages de la couche données (`error =`, `throw`,
  `onStep`, `LocalFeedFetch`…) dans **tout le paquet**, journal excepté : un nouveau texte
  visible passe par une ressource. Il remplace les interpolations (`$x`, `${…}`) par du vide
  avant de juger, suit les lignes qui **continuent** une chaîne concaténée et ignore ce qui reste
  technique. Reste grossier (pas d'analyse sémantique, un texte anglais en dur lui échappe).
- `ReadmeParityTest` compare les six README (nombre de sections `##` et de blocs de code) et
  vérifie que chacun renvoie aux cinq autres : une section ajoutée dans une langue doit exister
  dans les cinq autres.
- Les textes sans traduction possible (commentaires, logs, clés techniques, noms de services)
  restent hors de `strings.xml` et ne sont pas traduits. Les **entrées du journal des
  modifications** sont, elles, toutes traduites : un fichier par langue
  (`ui/ChangelogI18nEn.kt`, `ChangelogI18nEs.kt`, `ChangelogI18nDe.kt`, `ChangelogI18nIt.kt`,
  `ChangelogI18nPt.kt`) porte, par entrée (clé `date|heure|titre français`), le titre et le
  détail ; `ChangelogI18n.kt` ne garde que la clé et l'accès. Un fichier à part par langue n'est
  pas décoratif : seule la table de la langue affichée est initialisée à la première ouverture du
  journal (~430 Ko au lieu de ~2,6 Mo pour les cinq). `ChangelogI18nTest` refuse une entrée sans
  ses cinq traductions.
- La langue se choisit dans **Réglages → Langue**, une **liste déroulante** (`AppLanguage`) :
  Android 13+ passe par
  `LocaleManager`, les versions précédentes par le miroir de préférences appliqué dans
  `attachBaseContext`. Un message produit hors composition passe par `Context.appString(...)`,
  jamais par `getString` du contexte brut. **Le contexte applicatif retenu par `AppLanguage`
  vient de `load`, pas de `applicationContext`** : pendant `Application.attachBaseContext` il est
  nul (le framework n'affecte `mApplication` qu'après), et `stringOr`/`locale()` resteraient au
  français dans un processus sans activité (worker de synchro) — d'où le repli `?: ctx`. Le
  contexte **applicatif** n'est pas enveloppé (`PressIAApp` : `super.attachBaseContext(base)`) :
  ses ressources restent celles du système, et `PressRepository.appCtx` l'enveloppe à la demande.
  Sans cela, un changement de langue en cours de session (Android 12 et antérieurs : seule
  l'activité est recréée) laissait les messages de `finishSync` et des écrans de connexion dans
  l'ancienne langue jusqu'à la mort du processus. La langue
  **n'est pas dans `Prefs.ENTRIES`** : c'est un
  état de l'appareil (comme le réglage système), pas un réglage transporté par une sauvegarde.
  Elle n'est pas dans la sauvegarde Google non plus : un transfert d'appareil repart dans la
  langue du système (le miroir `pressia_language.xml` est exclu dans `backup_rules.xml` et
  `backup_content.xml`).
- **Un libellé d'interface n'est pas une donnée** : le périmètre d'une règle (`Rule.scopeLabel`)
  est relu à l'affichage quand il s'agit de « tous les articles » (`ruleSearchLabel`,
  `applyRuleSearch`) ; les dossiers et flux, eux, gardent leur nom d'origine. Le `Scope` du
  ViewModel aussi : il survit à la recréation d'activité d'un changement de langue, donc son
  `label` reste dans l'ancienne langue — l'affichage passe par `Scope.labelInApp()`.
- **La langue est relue à chaque `ON_RESUME`** (`AppLanguage.load` dans `MainActivity.onResume`) :
  un changement fait depuis les réglages système (API 33+) ne laissait sinon les messages hors
  composition (bandeaux, causes d'échec) dans l'ancienne langue jusqu'au prochain lancement.
- **Les formateurs prennent leur locale de `AppLanguage.locale()`**, jamais de
  `Locale.getDefault()` : dates (`fmtDate`/`fmtTime`/`fmtDay`/`fmtDateTime`), libellés de vitesse,
  `dayLabel`, `groupByDay` et tailles de cache. Un défaut système affichait « Dernière synchro »
  ou « 17,3 Mo » dans la langue du téléphone (constaté). En mode « système » sur un téléphone dont
  la langue n'est pas traduite, `locale()` rend le **français** (langue que les ressources
  affichent) : des dates italiennes sous des textes français faisaient deux langues dans le même
  écran. `dayLabelShort` (statistiques) prend l'**ordre jour/mois de la locale** — le mois d'abord
  en anglais, sinon « 1/10 » s'y lit 10 janvier. Les nombres **techniques** (clé de jour,
  horodatage du nom de sauvegarde) passent par `Locale.ROOT` : les chiffres arabe-indiens d'une
  telle locale donneraient des clés et des noms de fichiers non ASCII.
- Les tailles de cache passent par les ressources `size_bytes`/`size_kb`/`size_mb` : « o/Ko/Mo »
  était écrit en dur avec `Locale.FRANCE`.
- La voix de lecture suit `AppLanguage.locale()` :
  un texte de l'interface allemande était lu avec la voix française du téléphone. « Automatique »
  n'impose pas `defaultVoice` (la voix du téléphone) : la langue posée décide, et l'écran le dit —
  mais il **relâche** la voix choisie à la main (`defaultVoice` s'il parle la langue de
  l'application, sinon `setLanguage`), sinon le moteur la gardait jusqu'au redémarrage.
- `TranslationsTest` refuse une traduction **identique au français** (liste `sameIn` pour les
  noms propres et mots réellement identiques, à compléter), vérifie les arguments de format des
  pluriels et accepte `%s`, `%d`, `%1$.2f`.
- L'**allemand tutoie** (`du`, `dein`) : pas de « Sie » dans une chaîne d'interface (quatre
  chaînes y étaient passées). L'italien et le portugais européen tutoient aussi (`tu`), pas de
  « Lei » ni de « você ».
- **Un message localisé n'est pas un protocole** : `EXPIRED_SESSION_MSG` est un marqueur
  technique (`__expired_session__`), jamais affiché — l'écran le remplace par `sync_expired` dans
  la langue courante. Une phrase française comme valeur de signal ressortirait telle quelle le
  jour où un écran affiche `syncMsg` brut.
- `AppLanguageTest` couvre `normalizeLanguage` (code inconnu → système) et la locale de repli.
- Limite assumée : modifier le texte français d'une chaîne ou d'un détail du journal **ne se
  détecte pas** (aucune empreinte du texte source) ; la règle est de mettre les cinq traductions
  à jour dans le même commit.
- Les six README (`README.md`, `README.en.md`, `README.es.md`, `README.de.md`, `README.it.md`,
  `README.pt.md`) suivent la même règle : une fonctionnalité documentée est décrite dans les six
  langues.

### Avant de commiter

L'ordre compte : sources → builds (le premier incrémente la version, les suivants la
conservent) → entrée de journal → **recompiler** (`version.properties` doit décrire les sources
telles qu'elles seront commitées) → installer et vérifier à l'écran → commit des sources, du
journal et de `version.properties` **ensemble**. L'heure du journal est celle du commit : la
noter en dernier, puis recompiler une fois. Un commit qui ne touche ni `app/src/main` ni
`app/build.gradle.kts` (tests, documentation, outillage) ne change ni la version ni le journal.
`git status` doit être propre après le commit.

### Commit automatique

`.opencode/plugins/autocommit.js` (API des plugins OpenCode 2.x) sait commit + push tout seul
(`git add -A`, message `Auto-commit <date>`) à chaque `session.idle`, mais il est **désactivé**
(`ENABLED = false` en tête du fichier ; le réactiver demande un redémarrage d'OpenCode). Un commit
manuel avec un vrai message reste la règle quand l'utilisateur le demande.

### Publication d'une release

**Ne jamais `git push` ni créer de release GitHub sans que l'utilisateur le demande
explicitement** — à chaque fois : un commit ou une release précédemment demandés ne valent pas
accord pour la suite.

**Chaque push qui livre du code s'accompagne d'une release GitHub** (`v<versionName>`) :
`assembleRelease` (R8), puis `gh release create v1.30
app/build/outputs/apk/release/PressIA-1.30-release-<date>.apk --title "PressIA 1.30"
--notes-file <notes>` avec un résumé en français des changements de la version. L'APK est signé
avec la clé debug du projet : le dire dans les notes. Vérifier avant `git push` que
`version.properties` est bien celui des sources poussées (un `assembleRelease` le réécrit sans
changer le numéro). Un push de documentation seule (tests, README, ce fichier) ne change pas de
version : pas de release à créer.

### Licence

- Le dépôt est distribué sous **GNU AGPL-3.0 « seulement »** (`AGPL-3.0-only`), avec une licence
  commerciale sur demande (voir `LICENSING.md`). `LICENSE` est le texte officiel : ne jamais le
  modifier.
- Tout nouveau fichier source porte ses deux en-têtes SPDX en première ligne, avec la syntaxe du
  langage : `SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>` puis
  `SPDX-License-Identifier: AGPL-3.0-only`. Un XML les place juste après `<?xml … ?>`, un HTML
  après `<!doctype html>`, un script après son éventuel shebang ; JSON, lockfiles, binaires et
  fichiers générés n'en reçoivent pas. Les autres langages suivent leur syntaxe (`#`, `/* */`, `-- `).
- Une dépendance ajoutée doit rester compatible (Apache-2.0, MIT, BSD) : une licence copyleft
  incompatible (GPL-2.0-only, CC BY-NC…) rendrait la double licence impossible.
- Une contribution extérieure exige la signature DCO (`git commit -s`, voir `CONTRIBUTING.md`) :
  elle rend le code relicenciable sous l'une ou l'autre des deux licences.
- Le code d'un tiers (fork, extrait, bibliothèque) n'est jamais relicencié.

## Machine

### Chaîne d'outils (spécifique à cette machine)

`gradle` **n'est pas dans le PATH**, mais le wrapper est **réel** depuis le commit `6fdc785` :
`gradlew.bat`, `gradle-wrapper.jar` et `gradle-wrapper.properties` sont dans le dépôt, et
`./gradlew` (comme le dit le `README.md`) marche — il télécharge la distribution 9.9.1 au premier
appel. Un JDK 17 doit être dans `JAVA_HOME`. Sur cette machine la distribution **9.9.1** est déjà
présente (`~\.gradle\wrapper\dists\gradle-9.9.1-bin\<haché>\gradle-9.9.1\bin\gradle.bat`, installée
par Etwow) : l'appeler directement évite le téléchargement. Les copies du dossier temporaire ne
servent plus que de secours :

| Outil | Chemin |
|---|---|
| JDK 17 | `%LOCALAPPDATA%\Temp\opencode\tools\jdk-17.0.21+9` (la copie `jdk-17.0.20.1+1` n'a plus `javac`, KSP échoue : « does not provide the required capabilities: [JAVA_COMPILER] ») |
| Gradle | `.\gradlew.bat` (wrapper, 9.9.1) — ou la distribution 9.9.1 déjà présente (voir plus bas) |
| Android SDK | `%LOCALAPPDATA%\Android\Sdk` (cf. `local.properties`) |
| adb | `%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe` |
| emulator | `%LOCALAPPDATA%\Android\Sdk\emulator\emulator.exe` (AVD **Pixel_10**) |

Le SDK, `adb` et l'émulateur restent hors du dépôt. **Le dossier temporaire est vidé de temps à
autre** (constaté le 31/10 : seul le JDK restait) : plus rien d'indispensable n'y vit côté Gradle,
la distribution 9.9.1 du dépôt de distributions fait le travail (voir ci-dessous).

**Le JDK aussi peut être amputé** (constaté le 15/11 : `jlink.exe` puis `jmod.exe` avaient disparu,
et `:app:compileDebugJavaWithJavac` échouait sur `JdkImageTransform` — « jlink executable … does not
exist »). Les recopier depuis Android Studio, ils s'annoncent en 17.0.21 et suffisent :

```powershell
Copy-Item "C:\Program Files\Android\Android Studio\jbr\bin\jlink.exe" `
          "$env:LOCALAPPDATA\Temp\opencode\tools\jdk-17.0.21+9\bin\" -Force
Copy-Item "C:\Program Files\Android\Android Studio\jbr\bin\jmod.exe" `
          "$env:LOCALAPPDATA\Temp\opencode\tools\jdk-17.0.21+9\bin\" -Force
```

Le `jbr` d'Android Studio est lui-même un JDK 25 (`java -version`), que Gradle 9.9 ne sait pas
piloter : ne pas le prendre comme `JAVA_HOME`, seulement ses deux outils.

Préambule PowerShell avant tout appel Gradle :

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Temp\opencode\tools\jdk-17.0.21+9"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
$g = ".\gradlew.bat"   # vrai wrapper ; hors ligne, préférer la distribution 9.9.1 (voir plus bas)
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
```

`--offline` marche tant que le cache Gradle (`~/.gradle`) est complet. S'il manque un plugin ou une
dépendance de test (`serialization`, `junit`, `org.json`…), relancer **une fois sans** `--offline` :
le cache se complète, puis on revient au hors-ligne.

### Émulateur et pilotage de l'app (adb + UIAutomator)

Un émulateur est souvent déjà démarré sur `emulator-5554`. Sinon :

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Pixel_10
& $adb devices                                          # état des appareils
```

Installer / (re)lancer / logs :

```powershell
& $g :app:installDebug --console=plain --offline        # échoue si aucun émulateur lancé
& $adb install -r app/build/outputs/apk/debug/app-debug.apk              # variante manuelle
& $adb shell am start -n com.pressia/.MainActivity      # (re)lance l'app
& $adb logcat --pid=(& $adb shell pidof com.pressia)    # logs de l'app
```

Dumper l'interface (script utilitaire, équivalent aux deux commandes suivantes) :

```powershell
pwsh -NoLogo -NoProfile -File "$env:LOCALAPPDATA\Temp\opencode\dump.ps1"
& $adb -s emulator-5554 shell uiautomator dump /sdcard/ui.xml
& $adb -s emulator-5554 pull /sdcard/ui.xml "$env:LOCALAPPDATA\Temp\ui.xml"
```

`$env:LOCALAPPDATA\Temp\ui.xml` contient l'arborescence de l'écran courant. Repérer un node
par son text / content-desc / resource-id, calculer le centre de son bounds, puis :

```powershell
& $adb -s emulator-5554 shell input tap <X> <Y>
& $adb -s emulator-5554 shell input keyevent KEYCODE_BACK
& $adb -s emulator-5554 shell input swipe 540 1400 540 400 300
& $adb -s emulator-5554 shell "am force-stop com.pressia; monkey -p com.pressia -c android.intent.category.LAUNCHER 1"
```

Méthodologie : dump après chaque action, attendre 1–3 s selon la transition, re-dumper.
L'ordre de grandeur du dump identifie l'écran : menu contextuel (DropdownMenu) ≈ 4 KB, liste
d'articles 35–45 KB, détail d'article (WebView) 45–50 KB.

Pour **chronométrer** une animation, `uiautomator dump` est inadapté : il attend l'inactivité de
l'interface (2–4 s). Utiliser `screencap -p /sdcard/x.png` + `pull` (~400–700 ms par capture, à
soustraire du temps mesuré) ou une trace `logcat` temporaire, retirée avant le commit.

**La pile de navigation n'est pas un état d'écran.** `nav.currentBackStack` est un `StateFlow`
depuis Navigation 2.7 (lire `.value`) ; les arguments d'écran y sont conservés par entrée, ce qui
sert à vérifier un parcours retour (voir `contentReturnTarget` et `ARTICLE_ID`).

#### Simuler un appui long (long-press)

`input swipe X Y X Y DURATION` (même départ et arrivée) est parfois pris pour un simple tap.

1. **`input motionevent DOWN` / `UP`** — le plus fiable :

   ```powershell
   & $adb -s emulator-5554 shell "input motionevent DOWN 540 473"
   Start-Sleep -Seconds 2
   & $adb -s emulator-5554 shell "input motionevent UP 540 473"
   ```

2. **Warm-up obligatoire** après `am force-stop` : le ComposeView n'enregistre pas les gestes
   longs tout de suite. Faire un `input tap` + `KEYCODE_BACK` **avant** de tenter le long-press :

   ```powershell
   & $adb -s emulator-5554 shell "input tap 540 473"            # warm-up
   Start-Sleep -Seconds 2
   & $adb -s emulator-5554 shell input keyevent KEYCODE_BACK    # retour liste
   Start-Sleep -Seconds 2
   & $adb -s emulator-5554 shell "input swipe 540 473 540 473 3000"
   ```

3. Relancer sans `force-stop` avec `monkey -p com.pressia -c android.intent.category.LAUNCHER 1`
   (plus rapide, le warm-up est déjà fait si l'app était au premier plan).

**Touches dans une WebView : viser ~90 px plus bas.** `input tap` atterrit environ 90 px trop
haut dans le contenu web (constaté : le bouton gris « Sign in with Google » se prenait pour le vert
« Sign in with Email » juste en dessous). La WebView n'expose aucun node (opaque pour
uiautomator) : passer par capture d'écran (`screencap` + `read` du PNG, 1:1 avec l'écran
1080×2424) et compenser `tap(X, Y+90)`. Champs hauts tolérants ; boutons ~80 px : rater = page
voisine. Revenir par la flèche retour de l'app, jamais `KEYCODE_BACK` dans une page web (il risque
de quitter l'écran au lieu de fermer le clavier) ; pour replier le clavier, toucher une zone
neutre.

**Flux RSS locaux : HTTP en clair autorisé** (`app/src/main/res/xml/network_security_config.xml`,
`base-config cleartextTrafficPermitted="true"`, référencé par le manifeste). Un flux servi en HTTP
— serveur de test de l'émulateur (`10.0.2.2:8899`), FreshRSS/Miniflux auto-hébergé, blog encore en
http — est donc lu normalement. Le drapeau est dans le fichier de politique réseau (et non dans un
attribut du manifeste) parce qu'Android ne sait pas restreindre cette permission aux seules adresses
privées. Un petit serveur Python maison (`ThreadingHTTPServer` sur `0.0.0.0:8899`, flux `/fN.xml`
+ images `/img/N.jpg`) suffit pour les tests : il compte les requêtes par URL, ce qui vérifie en
direct « une seule requête par image » et « tous les flux interrogés ».

**L'APK release est signé avec la clé debug** (`build.gradle.kts` : `release { signingConfig =
signingConfigs.getByName("debug") }`). Conséquence pratique : un APK **debug** s'installe par-dessus
l'application release avec `adb install -r` **sans perdre les données** (même signature), et devient
`run-as`-able → lecture directe de `databases/pressia.db` (`adb exec-out run-as com.pressia cat
databases/pressia.db > copie.db` puis lecture en Python ; pas de `sqlite3` sur l'image de
l'émulateur). Une app **release** installée, elle, ne l'est pas (`run-as: package not debuggable`).

**R8 élague le code de l'application** (`proguard-rules.pro` : `-keepnames class com.pressia.**`,
et non `-keep`, qui annulait tout rétrécissement). Toute modification de ce fichier exige un test
release **complet** : lancement, synchro Feedly/Inoreader (kotlinx.serialization passe par
réflexion), « Read later » et import JSON — un sérialiseur manquant ne casse qu'en release.
L'APK release est passé de 3,09 à 2,92 Mo en 1.27.

## Sources et synchronisation

### Comptes et API

- Les champs de config OAuth (`FEEDLY_CLIENT_ID`, `INOREADER_APP_ID`, …) sont lus dans
  `local.properties` ou l'environnement. **Feedly n'en a pas besoin** : sa connexion passe par la
  page officielle intégrée (`FeedlySignInScreen`, identifiants saisis sur feedly.com, jeton de
  session récupéré automatiquement) — ne pas conclure qu'un compte distant ne peut pas
  s'authentifier sous prétexte que ces champs sont vides.
- **Identifiants d'application Inoreader (`AppId` / `AppKey`) : ce n'est pas un OAuth, c'est
  l'« authentification applicative »**, exigée par l'API sur *chaque* appel, à côté de
  l'authentification utilisateur (403 sinon). Par défaut ce sont ceux de l'extension officielle du
  navigateur (`build.gradle.kts`) : `1000001524` / `uxILTlPQilTphfcf4xwBEspL_0EDaUZL` — publics
  par construction, identiques dans tous les bundles de l'extension, et suffisants pour l'API.
  `local.properties` ou l'environnement les remplacent (application déclarée par le développeur).
  Ils sont publiés dans `InoreaderAppAuth` et injectés en en-tête par l'intercepteur du client
  Retrofit (`CloudApis`), **omis quand ils manquent** (le refus serait le même).
  - Conséquence : le flux **OAuth** Inoreader exige, lui, une application *à soi* (URL de
    redirection `pressia://oauth/inoreader` déclarée) — l'identifiant par défaut n'a pas notre
    redirection, Inoreader refuserait le retour. D'où les champs de l'écran Comptes qui démarrent
    **vides** : c'est à l'utilisateur de saisir les siens.
- **Inoreader : connexion « par session »** (`InoreaderSignInScreen`, comme Feedly) : la page
  `www.inoreader.com` s'ouvre dans une WebView, l'utilisateur s'y connecte, et l'en-tête `Cookie`
  **que le navigateur enverrait à l'API** est lu (`CookieManager.getCookie(<url API>)` : seuls les
  cookies du domaine et du chemin, `HttpOnly` compris — `document.cookie` ne les montre pas).
  C'est le mécanisme de l'extension officielle Inoreader pour navigateur, transposé en application
  native ; la connexion est **automatique** dès que le cookie apparaît (sonde de 1,2 s, essai
  au plus toutes les 4 s), les boutons « Je suis connecté » / « Réessayer » ne font que forcer.
  - Le cookie **porteur est `al`** (domaine `.www.inoreader.com`, `HttpOnly`) — pas `SID`.
    Vérifié en direct : `al` seul authentifie `reader/api/0/user-info` (200), `ssid` seul est
    refusé (401). `ssid` est un cookie de **session** (non persistant) : c'est le texte de l'en-tête
    stocké dans le compte qui garde la session utilisable après fermeture de l'application ; il
    finit par expirer, d'où la reconnexion.
  - L'API est appelée **comme l'extension le fait** : en-tête `Cookie` complet, `AppId`/`AppKey` à
    côté (intercepteur), **sans** en-tête `Authorization`. `inoreaderAuth` (pur, testé) classe le
    jeton du compte : `InoreaderAuth.WebCookie` (préfixe `cookie:`, ou forme d'un en-tête `Cookie`)
    → `Cookie: al=…`, `InoreaderAuth.OAuth` → `Authorization: GoogleLogin auth=…`.
    `InoreaderProvider.headers` fait la traduction et `InoreaderService` prend un `@HeaderMap` (les
    deux formes passent par le même client).
  - Candidats : `inoreaderCookieCandidates` (pur, testé) rend l'en-tête complet puis la vue réduite
    aux cookies de session (`al`, `ssid`, `bsid`), `al` en tête — Inoreader compte les requêtes au
    quota. La validation se fait par un **vrai appel API** (`user-info`), jamais sur une simple
    ressemblance. `inoreaderCookieHasSession` évite de lancer un appel (compté) tant que le bac ne
    porte aucun cookie de session. Le « connexion bloquée ? » ne se déclenche que si le
    **formulaire de connexion a disparu** (`input[type=password]`) sans cookie lisible : sinon il
    s'agirait d'un utilisateur en train de saisir ses identifiants. Le flux OAuth reste disponible
    (Comptes → « Connexion OAuth Inoreader »).
  - **Identifiants employés, affichables et remplaçables** (Comptes → « Identifiants Inoreader » →
    `InoreaderIdsDialog`) : App ID, App Key et l'AUTH du compte connecté — `Authorization:
    GoogleLogin auth=…` pour un compte OAuth, `Cookie: al=…` pour une session web (le libellé du
    champ et l'en-tête affiché suivent la forme reconnue par `inoreaderAuth`). Les valeurs secrètes
    sont **masquées par défaut** (bouton œil). Un identifiant
    égal à la valeur par défaut est stocké **vide** : la valeur par défaut reste ainsi vivante.
    `AccountService.replaceToken` remplace le jeton **en place** — le compte garde son
    `id`, donc ses dossiers, ses abonnements et ses articles — et **refuse** un jeton que le
    service n'accepte pas ou qui appartient à un autre utilisateur. Une fois le jeton validé, il
    **lève aussi le drapeau « session expirée »** du compte, et vide le jeton de renouvellement
    quand le nouveau jeton est un cookie web (un renouvellement OAuth écraserait sinon le jeton
    collé par l'utilisateur). Les App ID/Key saisis sont **validés avant enregistrement** (profil
    avec le jeton courant, ou le jeton nouveau) : un refus annule l'écriture et rétablit les
    anciens, au lieu de casser tous les comptes Inoreader avec un message qui accusait le jeton.
  - **Renouvellement du jeton OAuth** : le jeton d'accès expire vite (de l'ordre de l'heure chez
    Inoreader). `OAuth.inoreaderTokens` récupère les **deux** jetons (accès + renouvellement) ; le
    second accompagne le compte dans le registre (`CloudAccount.refreshToken`, sérialisé avec le
    compte — donc couvert par `SECRET_PREFS`). `InoreaderProvider.call` enveloppe chaque appel
    API : sur 401, il renouvelle **une seule fois** et rejoue l'appel ; sans cela le compte serait
    déclaré « session expirée » alors qu'un simple renouvellement le ranime.
    `PressRepository.renewInoreaderToken` fait le renouvellement (il est le seul à savoir où lire
    et réécrire le jeton de renouvellement) et **conserve l'identité du compte** : ses dossiers et
    ses articles suivent. Un `CancellationException` n'est **jamais** confondu avec un jeton à
    renouveler. Le renouvellement tient `renewMutex` sur **toute** la séquence (lecture, appel
    réseau, écriture) et garde le jeton neuf dix minutes pour les 401 parallèles : sans cela, les
    quatre appels lancés par `syncAccount` renouvelaient chacun avec le même jeton de
    rafraîchissement, et le premier invalidait les suivants.
  - **Identifiants d'application au démarrage du worker** : `BackgroundSyncWorker` appelle
    `refreshInoreaderAppAuth()` avant sa passe. Un processus lancé uniquement par WorkManager ne
    crée pas `PressVM` (qui le fait à sa construction) : sans cet appel, les identifiants saisis
    par l'utilisateur étaient ignorés et Inoreader répondait 403, donc « session expirée ».
  - **Le jeton CSRF (`api.token`) vaut pour la session** : `InoreaderProvider.tag` le demande une
    fois par lot (`markRead` / `markUnread`), pas par article — sinon chaque article coûtait deux
    requêtes (GET token + POST edit-tag).
- **Miniflux et NewsBlur** (`Miniflux.kt`, `NewsBlur.kt`, fournisseurs dans `Providers.kt`) :
  serveurs hors API Google Reader, jetons `miniflux|<serveur>|<uid>|<clé>` et
  `newsblur|<uid>|<session>`. L'identifiant **local** d'un abonnement est `feed/<url>` (comme
  Feedly/Google Reader) pour que les flux partagés entre comptes se rejoignent ; articles et
  dossiers restent préfixés par compte (`mf:<empreinte>:`, `nb:<uid>:`). Miniflux : la clé d'API
  est créée à la connexion avec une description unique (Miniflux refuse deux clés homonymes :
  une description fixe bloquait toute reconnexion) ; un flux a toujours un dossier (déplacement
  sans dossier refusé ; suppression d'un dossier : ses flux partent vers un autre dossier,
  refusée si c'est le dernier). NewsBlur : `/reader/feeds` est mis en cache par utilisateur
  (2 s de fraîcheur, un seul appel à la fois) avec `update_counts=true` pour des compteurs
  justes ; les réponses d'écriture HTTP 200 `code:-1` sont vérifiées (`newsBlurCheckResponse`)
  et un échec de déplacement arrête la suppression du dossier ; les dossiers imbriqués sont
  aplatis au premier niveau et leur suppression est refusée.
- **Tables JSON de DataStore** (sessions expirées, empreintes « read later », totaux de
  réconciliation) : lecture-modification-écriture, donc **jamais sans verrou** (`expiredMutex`,
  `hashMutex`). Les comptes se synchronisent en parallèle : sans lui, deux écritures qui se
  chevauchent perdent la première (préférence disparue).
- **Un DataStore corrompu est remplacé** (`ReplaceFileCorruptionHandler { emptyPreferences() }`,
  `Prefs.kt`) : un fichier tronqué faisait lever chaque lecture au démarrage — plantage en boucle,
  sans autre sortie que « effacer les données » (qui emporte aussi les jetons). La copie
  automatique restaure comptes et favoris au lancement suivant.
- **Le registre des comptes est sous `accountMutex`, dans `AccountService`** : `add`,
  `remove`, `renewInoreaderToken`, `replaceToken`, `replaceAll` et `migrateLegacy` font tous
  `all()` → mutation → `prefs.set(ACCOUNTS)` ; deux séquences simultanées perdaient la première
  (compte ajouté pendant un renouvellement). Le miroir `PROVIDER`/`TOKEN` s'écrit **dans le même
  verrou**. `remove` efface `PROVIDER`/`TOKEN` **avant** `ACCOUNTS` quand plus rien ne reste (le
  repli de `all()` les relit quand le registre est vide). Les sessions expirées ont leur propre
  verrou (`expiredMutex`) et le renouvellement Inoreader le sien (`renewMutex`, avec le jeton neuf
  gardé dix minutes) : ordre de prise `renewMutex → accountMutex → expiredMutex`, jamais l'inverse.
  **Les jetons sont chiffrés au repos** (`TokenVault`, `data/TokenVault.kt`) : `ACCOUNTS` et le
  miroir `TOKEN` sont écrits `seal(...)` et relus `reveal(...)`, avec une clé AES-GCM du **Keystore
  Android** (alias `pressia-tokens`, jamais sauvegardée). Une valeur encore en clair (installation
  d'avant) passe telle quelle et sera chiffrée au prochain enregistrement. Conséquence assumée :
  une sauvegarde Google restaurée sur un **autre** appareil ne peut pas les déchiffrer —
  `reveal` rend `null`, l'application repart sans compte, à reconnecter. Un Keystore en échec
  laisse la valeur en clair plutôt que d'empêcher l'enregistrement d'un compte. Couvert par
  `TokenVaultTest` (instrumenté : aller-retour, IV différent à chaque chiffrement, valeur
  illisible → `null`).
  Supprimer un compte **réaffecte au jumeau** les flux qu'il suit encore : deux comptes du même
  service partagent une seule ligne `subscriptions`, possédée par le premier synchronisé, et
  l'effacer emportait les articles et les étoiles **locales** de l'autre (`reassignSubscriptions`,
  même règle dans la branche « désabonné côté serveur » ; la passe du survivant retire les flux
  qu'il ne suit pas). Quand le flux peut aussi être suivi par un compte d'un **autre** service, la
  vérification interroge les autres comptes — **sauf hors ligne**, où elle est déclarée impossible
  sans appel (la ligne est gardée pour la passe suivante) : sinon un appel par compte, chacun avec
  son délai, bloquait la suppression verrou de synchro tenu. Le cache Coil n'est plus vidé en
  entier : seules les images des articles supprimés sont purgées (même motif que `purgeFeed`), les
  autres flux gardent leurs images hors-ligne.
- **Journalisation** : l'intercepteur OkHttp de Feedly n'existe qu'en `BuildConfig.DEBUG` (en
  release il écrivait les URLs complètes, `streamId=user/<uid>/…`), et l'échange PKCE de Feedly
  ne journalise plus le corps d'une réponse sans jeton reconnu (c'était le jeton lui-même sur
  200 caractères).

### Flux RSS locaux

- **L'identifiant d'un flux local EST son URL.** Un caractère de contrôle collé au clavier (NUL,
  invisible à l'écran) rendait la ligne inutilisable : OkHttp l'encodait en `%00`, YouTube
  répondait **404**, et l'app annonçait « flux ajouté et synchronisé » avec **zéro article** —
  l'échec était muet (`fetch` renvoyait une liste vide, `runCatching` avalait l'erreur).
  `sanitizeFeedUrl` (`data/remote/LocalRssFetcher.kt`) nettoie l'URL **à l'entrée** (retrait des
  caractères de contrôle, ajout de `https://` si le schéma manque) et **à la requête** (un flux
  déjà enregistré reste donc exploitable) ; `isSupportedFeedUrl` refuse `ftp://` etc.
  `PressRepository.repairLocalFeeds` (début de `syncDown`) remplace une ligne sale par sa version
  propre : la ligne est supprimée **sur l'identifiant exact** (SQLite compare les octets, NUL
  inclus — Room préserve le NUL dans le binding, il n'y a pas de troncature), ses articles sont
  **réécrits** (préfixe d'identifiant et `feedId`, plus les évènements de lecture/extraction et la
  file), puis le flux est réenregistré **dans une transaction** : lus, étoiles et « Read later »
  des articles survivent. Une ligne propre homonyme déjà présente gagne (les articles de la ligne
  sale partent, faute d'arbitrage article par article). Sans cette réparation, un flux sale et son
  jumeau propre donnaient **deux fois les mêmes articles**.
- `LocalProvider` ne doit interroger que les flux `provider = "local"` : les abonnements d'un
  compte portent une URL interne (`feed/…`) que le lecteur local ne sait pas interroger (il
  essayait, échouait, et le signalait à chaque synchro).
- **Pas de plafond sur le nombre de flux locaux** : `LocalProvider.stream` les interroge tous, en
  parallèle bornée (8 à la fois). Un `take(n)` en laissait silencieusement une partie sans
  articles (constaté avec 32 flux : 30 servis seulement).
- **Le nom du flux remplace l'URL dans les listes.** Un flux saisi à la main n'a pour étiquette
  que son URL — d'où « youtube.com ». `LocalRssFetcher.parseFeed` rend le **titre de la racine**
  (`<feed>` en Atom, `<channel>` en RSS : le nom de la chaîne YouTube, le nom du site), et
  `PressRepository` l'écrit dans `subscriptions.title` (`setFeedTitle`, qui n'écrase que si le
  titre est encore l'URL). Le titre d'une **entrée** ne se confond pas avec celui du flux.
- **Un flux qui répond 5xx ou 429 est retenté** (une fois, 1,5 s d'attente) : YouTube le fait
  régulièrement, et un 404 — lui — signifie que l'URL est fausse (insister ne sert à rien). Une
  **`IOException` n'est jamais retentée** : le serveur n'a rien répondu (DNS, connexion refusée,
  délai), il n'y a pas de réponse à réessayer, et une seconde tentative coûtait le délai du client
  puis 1,5 s de plus pour un flux mort.
- **Les flux locaux partent en même temps que les comptes** (`syncDown` : un `async` par côté) :
  ils étaient interrogés avant, si bien qu'un flux injoignable retardait toute la réception des
  comptes alors que rien ne les lie (Room sérialise les écritures).
- **Les médias d'une entrée Atom peuvent être imbriqués** : YouTube met sa miniature et sa
  description dans `<media:group>`, hors du parcours des enfants directs → ni vignette ni résumé.
  `parse` parcourt donc toute la descendance (`getAllElements`). `media:content` n'est retenu comme
  image que s'il est **une image** (YouTube y met son lecteur Flash, `type` non image) : sans ce
  filtre la miniature devient une URL de lecteur, non téléchargable.
- **La description d'une chaîne YouTube garde sa mise en forme** : `media:description` est lu par
  `wholeText()` (jamais `text()`, qui écrase les retours à la ligne en un seul paragraphe), puis
  `mediaDescriptionHtml` reconstruit le HTML avant stockage dans `summary` : un bloc séparé par
  une ligne vide devient un `<p>` (ses lignes gardées par `<br>`), une ligne de séparation
  (`____`) reste un `<figcaption>`, les adresses sont des liens et les hashtags pointent vers
  `https://www.youtube.com/hashtag/<tag>` (minuscules, encodé), et une ligne d'intitulé isolée
  (courte, sans URL, finissant par `:` ou en majuscules / emoji / ponctuation) devient un `<h3>`.
  Le résumé existant n'est réécrit qu'à la synchro suivante du flux.
- **Date : la première trouvée l'emporte.** `published` (publication) passe avant `updated`
  (modification) dans l'ordre du document → c'est la date de publication qui est retenue.
- **Encodage : le charset déclaré par le flux fait foi.** `decodeFeed` essaie le BOM, puis
  l'en-tête HTTP, puis la déclaration `<?xml encoding=…>`, puis UTF-8. Beaucoup de serveurs
  annoncent `text/xml` **sans** charset : convertir en UTF-8 avant Jsoup affichait tout le flux
  en mojibake. Readability passe désormais les octets à Jsoup (`Jsoup.parse(InputStream, …)`),
  qui lit aussi le `<meta charset>`.
- **Une entrée malformée n'emporte plus le flux.** Chaque item de `LocalRssFetcher.parse` est
  parsé sous `runCatching` ; une exception isolée l'ignore au lieu de rendre `emptyList()` pour
  tout le flux (l'écran annonçait alors « pas un flux RSS »).
- **Un flux local vide doit se dire** : `LocalFeedResult` (VM) distingue « URL refusée », « flux
  synchronisé (n articles) » et « flux ajouté mais aucun article reçu » ; l'échec HTTP est
  journalisé (`flux local <id> : HTTP 404`). La suppression d'un flux local est décrite plus bas
  (`deleteLocalFeed`).
- **Un corps de flux ou une page d'article est lu sous plafond** (`readCapped`, dans
  `data/Bytes.kt` ; même helper pour les miniatures) : 5 Mo pour un flux (`LocalRssFetcher.MAX_FEED_BYTES`), 8 Mo pour une
  page d'article (`Readability.MAX_PAGE_BYTES`). Huit flux sont interrogés en parallèle, et une
  page peut être énorme (archive, réponse sans fin, URL hostile) : sans plafond, la synchro
  mourait en `OutOfMemoryError`. Un dépassement est un **échec de récupération** (erreur
  journalisée côté flux local, `FullResult.Failed` côté Readability). Le corps est décodé avec
  le charset du `Content-Type`, jamais par `body.string()`, qui lit tout. `readCapped` lit
  jusqu'au bout d'un flux plus petit que le plafond (il ne s'arrête qu'au-delà) et ne connaît pas
  la taille à l'avance : quand le serveur l'annonce, `exceedsCap(body.contentLength(), …)` échoue
  **avant** la lecture, aux trois appelants (miniature, flux, page).
- Flux RSS locaux (`provider = "local"`, identifiant = l'URL) : leur état lu est **purement local**
  (aucun serveur ne le renvoie). `syncDown` appelle donc `storeArticles(…, keepRead = true)` pour
  eux : `upsertArticles` remplace la ligne entière, et sans ce drapeau chaque synchronisation
  repassait tous les articles du flux en non lus. Les comptes cloud gardent l'inverse (l'état
  distant fait foi) — voir `mergeIncomingArticle`, où `unread`/`readAt` ne sont repris que si
  `keepRead`. Toute nouvelle écriture d'articles locaux doit passer par ce chemin.
- **Synchro des flux locaux** : `LocalProvider.onFeed` est appelé à chaque flux reçu (8 en
  parallèle, compteur des flux terminés) et `syncDown` en fait « Réception des articles… (flux
  locaux 2/3 : MiniMachines.net) ». `addLocalFeed` passe par `repo.withSyncLock` (le provider local
  porte ses flux et ce rappel dans des champs partagés) et `syncDown` remet `onFeed` à `null` dans
  un `finally` — sinon une passe en échec laissait le rappel écrire dans le bandeau suivant. Les
  miniatures de `syncDown(withThumbs = true)` (ajout d'un
  flux) publient leur compteur dans `syncStep` comme le pipeline — sans cela la première synchro
  restait muette pendant le téléchargement des images.

### Dossiers et abonnements

- Toute suppression est **confirmée** : corbeille d'un flux local (`LoginScreen`, dialogue
  « Désabonner ce flux ? ») comme « Déconnecter » un compte. Les menus de flux des abonnements ne
  suppriment pas (déplacer / monter / descendre) — une nouvelle action destructrice doit passer par
  un dialogue.
- Ajout d'un flux local : sa **première synchronisation est annoncée** (`lockSync()` + `syncMsg`
  dans `PressVM.addLocalFeed`, appels appariés en `finally`), et `localFeedAdding` couvre
  l'enregistrement **et** cette sync (bouton désactivé, `done` appelé dans tous les cas) — sans
  quoi l'ajout restait muet pendant le premier téléchargement et un second appui relançait tout.
  `SubscriptionsScreen` (ajout dans un dossier) ferme sa boîte de dialogue et signale par un toast.
  Une URL **déjà abonnée** ne fait rien (`LocalFeedAdd.AlreadyExists` : ni déplacement de dossier,
  ni resynchronisation) et le dit — toast dans Comptes, message sous le champ. La comparaison
  passe par `feedUrlKey` (`LocalRssFetcher`) : schéma, `www.` de tête, barres finales et casse
  ne distinguent pas deux flux (le port et les paramètres restent comparés, en minuscules).
  Le rangement passe par `moveFeedsToFolder`, jamais par `dao.moveFeeds` direct : un dossier
  **fusionné** s'appelle `merged:…` et n'existe pas dans `categories`, l'écrire tel quel violait
  la clé étrangère et fermait l'application. `moveFeedsToFolder` ne déplace plus vers un
  identifiant inconnu (dossier supprimé ailleurs, flux disparu) : il rend `false`, que l'écran
  signale comme un refus au lieu d'annoncer un déplacement sans effet.
- **Déplacer un flux part chez le compte** (`FeedProvider.moveSubscription`, appelé par
  `moveFeedsToFolder`) : la synchronisation réécrit `subscriptions.categoryId` avec ce que dit le
  service, donc un déplacement local seul revenait en arrière à la passe suivante. Feedly réécrit
  l'abonnement (`POST /v3/subscriptions` : `categories` **remplace** l'ensemble, vide = sans
  dossier ; le titre part avec, sinon Feedly le réinitialise au titre du flux) ; Inoreader et
  FreshRSS passent par `subscription/edit`, où `ac` est l'**action** (`edit`), `a` ajoute le
  dossier et `r` le retire, avec les identifiants du compte (honorés tels quels, l'alias
  `user/-/label/…` marche aussi). Inverser `ac` et `a` répond « OK » en créant un dossier nommé
  « edit » (constaté en direct) : ce sont les paramètres de l'API Google Reader. Un dossier d'un
  autre compte, ou local, n'a pas d'équivalent chez le service : le flux reçoit alors un dossier
  local homonyme, comme avant. Si le service refuse, le déplacement local n'est pas écrit et le
  bandeau le dit (« Déplacement refusé par le compte »), au lieu de repartir en silence à la
  synchronisation suivante.
- **Un dossier qui n'existe que localement (ou chez un autre compte) est créé chez le compte du
  flux** (`accountFolder` → `newFolderId`, `data/remote/FeedProvider.kt`, testé). Aucun agrégateur
  n'a d'appel « créer un dossier » : il naît en y rangeant un flux, et le déplacement emprunte
  donc le même chemin que `moveSubscription` — Feedly `POST /v3/subscriptions` avec un
  `category` inconnu, Inoreader/FreshRSS `subscription/edit` `a=user/<uid>/label/<nom>`.
  Deux particularités vérifiées en direct : **Feedly garde l'identifiant fourni** (d'où l'UUID
  tiré par `newFolderId`, réutilisé tel quel en base — le dossier revient identique à la
  synchronisation suivante) et **n'accepte aucun appel de création** (`POST /v3/categories/<id>`
  répond `400 unknown category`, `POST /v3/categories` `400 missing id key`) : c'est le
  déplacement qui le crée (voir la puce suivante pour un dossier vide). Un dossier du compte
  portant déjà ce nom est réutilisé, sinon
  chaque déplacement créerait un homonyme de plus. `DELETE /v3/categories/<id encodé>` supprime
  un dossier chez Feedly (les barres doivent être en `%2F`), mais l'application n'a pas d'action
  pour le faire : la gestion des dossiers du compte reste celle du service.
- **Créer un dossier vide** (icône « nouveau dossier » de l'Accueil) demande **dans quel compte**
  dès qu'il y a un choix (`folderOwners`, pur, testé : le seul compte connecté quand il n'y a pas
  de flux local, sinon « Local » puis chaque compte, le premier coché). Le dossier est alors créé
  chez le compte : `materializeFolder` y range **un flux du compte puis le remet à sa place** —
  c'est le seul moyen, aucun agrégateur n'ayant d'appel « créer un dossier » (Feedly `POST
  /v3/categories` répond `400 missing id key`, avec ou sans identifiant dans le corps). Feedly
  garde le dossier vide ; **Inoreader supprime une étiquette dès qu'elle est vide** (vérifié en
  direct), FreshRSS n'a pas été vérifié : pour eux le dossier est créé **localement** et rejoint
  le compte au premier flux qu'on y range (`moveFeedsToFolder`), ce que le message final dit.
- **Renommer un dossier** part chez le compte (`FeedProvider.renameCategory`) : Feedly
  `POST /v3/categories/<id>` avec le nouveau libellé (200, **l'identifiant est conservé** —
  vérifié en direct), Inoreader/FreshRSS par un `subscription/edit` **par flux** (`a` nouvelle
  étiquette, `r` ancienne), faute de renommage d'étiquette dans l'API Google Reader. L'identifiant
  d'un dossier Google Reader porte le nom (`user/<uid>/label/<nom>`) : `renamedFolderId` (pur,
  testé) le recalcule à partir de l'**ancien libellé** (un nom contenant « / », « TV / Films »,
  serait sinon rogné au dernier morceau) et le dossier local est recréé avec ses flux. Un refus du compte laisse le
  nom en place et le dit (« Renommage refusé par le compte »). Un dossier fusionné n'est renommé
  que dans ses parties locales : les comptes gardent leur nom.
- **Supprimer un dossier** part aussi chez le compte (`deleteFolder` → `FeedProvider.deleteCategory`) :
  Feedly `DELETE /v3/categories/<id>` (200 même sur un dossier plein, les flux repassent sans
  dossier — vérifié en direct), Inoreader/FreshRSS en retirant l'étiquette de chaque flux
  (`subscription/edit` `r=`), le service effaçant celle qui reste vide. Les flux restent abonnés
  et repassent dans « Flux sans dossier » ; un refus laisse le dossier en place
  (« Suppression refusée par le compte »). Un dossier fusionné de plusieurs comptes reste refusé
  (une suppression par compte).
- **La modale « Déplacer vers un dossier » affiche le compte sous chaque dossier** (petit, grisé)
  dès que la précision distingue (`showFeedAccount`) : un dossier fusionné en montre plusieurs
  (« Inoreader · Feedly »). Les lignes sont compactes (`MoveTargetRow`, pas des `ListItem` : à
  deux lignes, ils laissaient un grand vide entre les dossiers).
- **L'ajout d'un flux part chez le compte** (`FeedProvider.addSubscription` : Feedly
  `POST /v3/subscriptions` sur `feed/<url>`, Inoreader/FreshRSS `subscription/quickadd` puis
  `subscription/edit` avec le jeton CSRF). La fenêtre « Ajouter un flux » — barre de l'Accueil,
  menu d'un dossier, écran Comptes, même icône `RssAddIcon` — demande l'URL puis la cible
  (`FeedAdd`, `PressVM.addFeed(url, folderId, accountId)`), pousse chez le compte **avant**
  d'écrire en local et n'écrit rien si le service refuse. Le dossier n'entre pas dans
  l'abonnement : la ligne est écrite puis rangée par `moveFeedsToFolder`.
- **Se désabonner retire le flux du compte** (`FeedProvider.removeSubscription`), sans quoi la
  synchronisation suivante le ramenait. `PressVM.deleteFeed` passe par
  `repo.deleteFeed(feedId, onStep)`, qui publie ses étapes dans le bandeau (« Retrait du flux chez
  Feedly… », « Suppression des articles et des images… », puis le résultat) : `feedOp` empêche les
  compteurs d'une synchro voisine de les écraser, et l'échec nomme le compte (`feedAccountLabel`).
  La purge efface articles, miniatures et images du cache, jamais les traces de lecture.
- **L'ordre affiché fait foi** : `movedFeedOrder` / `movedFolderOrder` (purs, testés) déplacent
  l'élément d'une place dans la liste **de l'écran** — un dossier fusionné y apporte ses plusieurs
  identifiants, et les flux masqués par « sans non-lus » sont sautés — puis toute la liste est
  renumérotée. L'ancien échange de rangs sur la liste d'un seul compte laissait le flux bloqué ou
  le faisait sauter par-dessus plusieurs lignes.
  - **Chez Feedly, l'ordre des dossiers n'est pas dans `/v3/categories`** (aucun rang, et
    `POST /v3/categories/<id>` ignore les champs d'ordre) : il vit dans la préférence de compte
    `categoriesOrderingId`, un tableau JSON d'identifiants que lit son application web.
    `FeedProvider.reorderCategories` la pousse par `POST /v3/preferences`, dont le corps est une
    **table** `{"clé": valeur}` : la forme `{"name":…,"value":…}` répond 200 **sans rien écrire**
    et crée deux préférences nommées « name » et « value » (constaté en direct, puis nettoyées).
    Inoreader et FreshRSS n'ont pas d'ordre de dossiers : le défaut ne fait rien.
- **Synchro des flux locaux** : `LocalProvider.onFeed` est appelé à chaque flux reçu (8 en
  parallèle, compteur des flux terminés) et `syncDown` en fait « Réception des articles… (flux
  locaux 2/3 : MiniMachines.net) ». `addLocalFeed` passe par `repo.withSyncLock` (le provider local
  porte ses flux et ce rappel dans des champs partagés) et `syncDown` remet `onFeed` à `null` dans
  un `finally` — sinon une passe en échec laissait le rappel écrire dans le bandeau suivant. Les
  miniatures de `syncDown(withThumbs = true)` (ajout d'un
  flux) publient leur compteur dans `syncStep` comme le pipeline — sans cela la première synchro
  restait muette pendant le téléchargement des images.

### File montante

- File montante : `pendingSync()` est une **page** (`LIMIT 100`), pas la file. Tout code qui
  raisonne sur « les actions en attente » doit passer par une requête dédiée (`pendingReadIds`,
  `pendingMarkAllCount`, `pendingSavedIds`, `pendingUnsavedIds`) ; `pushQueue` enchaîne les pages
  **jusqu'à ce que la file soit vide** (pas de plafond de pages : chaque tour retire au moins une
  ligne, sinon il s'arrête). Ne jamais vider la file sur un état initial de `provider`
  (`drop(1)`), et une ligne sans flux vaut « tout le compte », pas « à jeter » — `pushPage` la
  pousse à **tous** les comptes cloud (branche « markAllRead », cibles données par
  `markAllReadTargets`, fonction pure testée), le premier ne servant qu'à porter le groupe
  (`accountFor`) : la rattacher au seul premier laissait les articles des autres non lus côté
  serveur, rouverts par la réconciliation suivante. `pendingReadUnreadSince` borne le relevé des
  lectures annulées au haut de page, et `pushPage` mémoïse le compte par flux : une page de 100
  lignes d'un même flux faisait 100 requêtes identiques.
- `pushQueue` passe par `pushMutex` — pas `syncMutex`, non réentrant, que `syncPipeline` détient
  déjà quand il appelle la file. Sans ce verrou, deux appels qui se chevauchent (lecture d'un
  article et pipeline, par exemple) relisaient la même page avant qu'elle ne se vide et poussaient
  deux fois les mêmes lignes.
- **Les poussées d'une action utilisateur sont fusionnées** (`schedulePush`, appelé par `setRead`
  et `setStarred`) : lire vingt articles en rafale déclenchait vingt poussées sérialisées par
  `pushMutex`, donc vingt allers-retours réseau l'un après l'autre. Une passe déjà en cours pose
  `pushAgain` (un `AtomicBoolean`, pas un drapeau par action) et repassera la file **une fois** à
  la fin ; l'appelant n'attend pas son tour (`isLocked` → retour immédiat). Mesuré : six articles
  lus d'affilée donnent « file: 6 lignes traitées (6 pages) » en une passe, au lieu de six passes
  d'une ligne. « Tout marquer lu » et les marquages groupés gardent `pushQueue` (barre de
  progression, annulation).
- **La file ne se bloque plus sur un compte expiré ni sur le réseau** : `pushQueue` sort tôt si
  `!isOnline()` (sinon dix articles lus tentaient dix envois), et quand une page ne retire aucune
  ligne, les flux des comptes dont la session vient d'être déclarée morte sont **écartés**
  (`pendingSyncExcept`, liste `skipped` reconstruite depuis `AccountService.expired()`) : leurs lignes
  restent pour la reconnexion, les comptes suivants passent, et `finishSync` annonce
  « Reconnecter ». Un échec **réseau** (`IOException`) reporte le lot au lieu de retomber article
  par article (`flushRows`) : le repli à l'unité est réservé aux refus HTTP, qui seuls peuvent
  désigner un identifiant fautif. `dequeueAll` vide une page en une requête.

### Marquages de masse et étoiles

- **Marquage groupé article par article : barre de progression en bas** (`BulkProgress`,
  `PressRepository.bulkProgress`). À partir de `PUSH_BAR_MIN` = 10 lignes,
  `markArticlesRead` / `markArticlesUnread` passent par `pushWithProgress`, qui publie
  `(done, total)` après chaque page (`pushQueue(onProgress)`) et remet le flux à `null` dans un
  `finally` — c'est ce qui couvre « tout marquer lu » replié à l'unité (compte sans marquage de
  masse, favoris exclus) et son annulation. En deçà de 10, rien ne s'affiche (la barre
  clignoterait pour deux ou trois articles).
  **Aucun appel réseau en plus** : la page de file reste à 100 lignes et un envoi groupé par
  page (`markRead` / `markUnread` acceptent une liste) — la découper pour faire avancer la barre
  multiplierait les appels. **L'avancement suit chaque envoi réel** : `pushPage` reçoit
  `onDropped` et le rappelle après chaque lot (un groupe **par compte**, donc une étape par
  agrégateur concerné ; aussi après chaque reprise à l'unité). Une sélection qui couvre Feedly
  et Inoreader avance donc en deux étapes, sans requête supplémentaire.
  **Deux opérations qui se chevauchent** (marquage puis « Annuler » pendant la poussée) ne font
  qu'une barre : `bulkBarUsers` / `bulkBarTotal` / `bulkBarDone` sont partagés, la seconde
  **ajoute son total** sans remettre l'avancement à zéro, et `report` transmet le **lot** parti
  (pas un cumul par appel) pour que les deux poussées s'additionnent. Vérifié : `0/82` →
  `0/164` → `82/164` → `164/164`, au lieu de « se vide puis reste pleine ». La barre ne se ferme
  qu'à la dernière opération.
  **L'annulation annule les envois pas encore partis** : à chaque page, `undoneReadRows` retire
  de la file les « read » encore en attente qui ont un « unread » plus récent (l'Annuler), avec
  cet « unread » — le serveur n'a jamais vu le lu, rien n'est envoyé. Ce qui était déjà parti
  garde son « unread » et sera corrigé. Un « unread » antérieur au « read » ne défait rien
  (marqué non lu puis lu : les deux partent dans l'ordre). La page en cours d'envoi au moment du
  tap ne peut pas être stoppée (elle est déjà sur le réseau). Mesuré sur 136 articles : 100 lus
  partis, 36 lus + 36 non-lus retirés, 100 non-lus envoyés (200 lignes au lieu de 272).
  `MainActivity` anime le compteur (`animateIntAsState`, 400 ms) : le nombre rejoint la valeur
  réelle sans la dépasser. Le total peut inclure d'autres lignes déjà en file, d'où
  `done.coerceAtMost(total)`.
- **« Tout marquer lu » décide sous le verrou des articles.** `markAllRead` relève la présence de
  favoris/« Read later » (`hasExcludedUnread`, un `EXISTS` : la liste complète des favoris n'est
  plus matérialisée pour un test de vacuité) et décide du marquage de masse **dans**
  `articlesMutex`. Décidé avant, un article étoilé entre la lecture et l'écriture était compris
  dans le lot et passait en lu. Le repli à l'unité prend sa liste (`markableIds`) sous le même
  verrou (`markReadLocked`) et pousse dehors : le réseau ne retient pas le verrou.
  **L'annulation d'un gros marquage ne garde pas la liste** : `markAllRead` rend le repère
  `readAt` posé (strictement supérieur à toute date connue, sous le verrou) et
  `idsMarkedRead(at, feedIds)` relit les articles au moment de l'annulation. Les mises à jour
  de masse ne touchent **que les non-lus** (`WHERE unread = 1`) : le repère ne désigne donc que
  les articles réellement marqués, et la date de lecture des articles déjà lus n'est plus
  réécrite (statistiques « passés en lu sans ouvrir »). Les listes **explicites** (recherche,
  doublons, menu « plus récents/anciens ») restent bornées à `UNDO_MAX` (5 000) : elles sont
  déjà en mémoire pour l'opération, mais ne sont pas retenues pour toute la session au-delà.
- Marquage de masse Feedly : `POST /v3/markers` accepte `type":"feeds"` (ou `"categories"`, avec ou
  sans `asOf`) puis les **ignore** — HTTP 200, corps vide, `markers/counts` inchangé (vérifié en
  direct). Seul `type":"entries"` marque vraiment : `FeedlyProvider.markAllRead` /
  `markAllReadGlobal` énumèrent donc les non-lus du flux (`streams/ids`, **250 identifiants par
  page**, le maximum documenté), **jusqu'à épuisement** : la pagination suit `continuation` sans
  plafond, un flux ou un compte à plus de 5000 non-lus laissait sinon les plus anciens non lus
  côté serveur, rouverts par la réconciliation suivante. Bonus : ça rattrape les articles que le
  serveur croit encore non lus alors que l'app les a marqués lus, que la réconciliation suivante
  rouvrirait sinon. Les marqueurs partent par **paquets de 500** (`MARKER_CHUNK`, ~38 Ko) : vérifié
  en direct sur 500 identifiants (HTTP 200, 499 appliqués — un identifiant ignoré, ce qui arrive
  aussi hors lot), soit 8 appels pour 3 700 non-lus au lieu de 38. Ne pas « optimiser » ce chemin
  en un appel de masse `type":"feeds"`, il est ignoré.
  - **`count` : 250 maximum** (`streams/contents` et `streams/ids`) ; au-delà le serveur rogne en
    silence. `FEEDLY_PAGE_MAX` porte la valeur, `pageSize` aussi (Inoreader plafonne à 200 et
    reçoit la même valeur, sans conséquence).
  - **`newerThan` ne peut pas être plus vieux que 31 jours** : `feedlyNewerThan` borne la tête
    (`FEEDLY_MAX_AGE_MS`), utile quand « Durée d'historique » dépasse un mois ; le filtrage fin
    reste côté client (`withinHistory`).
- Feedly, identifiant de compte : `cachedUserId` le met en cache **par jeton**
  (`ConcurrentHashMap`), pas dans un champ unique — plusieurs comptes connectés se seraient
  servi le flux global l'un de l'autre. `userId(token)` (connexion) reste sans cache.
- Marquage de masse Inoreader : **pas** `mark-all-as-read`. Ce bouton du site (`POST
  reader/api/0/mark-all-as-read`, `s`, `ts` en secondes, `T`) marque tout ce qui est plus ancien
  que `ts` — **omettre `ts` ou le mettre à 0 revient à maintenant** — et il avance
  `firstitemmsec` du flux. Or l'API **ne rouvre que les articles plus récents que
  `firstitemmsec`** : pour un article plus ancien, `edit-tag` avec `r=read` répond `OK` et
  **n'applique rien**, sans le dire (vérifié sur un même flux, deux articles de part et d'autre
  de la borne : celui d'avant garde son étiquette lue, celui d'après la perd et reçoit `fresh`).
  L'app n'emploie donc pas `mark-all-as-read` : elle énumère les non-lus (`stream/items/ids`
  avec `xt` = étiquette lue, pagination suivie jusqu'à épuisement) puis pose l'étiquette lue par
  `edit-tag` — `i` est **répétable**, tout un lot de la file (100) part en un appel, la borne ne
  bouge pas, et « Annuler » repart exactement d'où l'on était (vérifié : 5 → 0 → 5 et 20 → 0 →
  20). Limite qui reste, la même que sur le site : un article déjà plus ancien que
  `firstitemmsec` (après un « tout comme lu » fait ailleurs) ne se rouvre pas.
  Un dossier est marqué flux par flux par l'appelant ; un compte connecté par cookie porte un
  jeton CSRF vide, et l'API l'accepte.
- **L'étoile d'un article Inoreader est son « Read later »** : l'étiquette
  `user/-/state/com.google/starred` — le flux qu'elle désigne s'intitule « Read later » (vérifié
  en direct ; le flux `saved`, lui, est le « Reading List » des pages web enregistrées, autre
  chose). `InoreaderProvider.markSaved` / `markUnsaved` la posent et la retirent par `edit-tag`,
  et `readLater` / `readLaterIds` la redescendent comme `tag/global.saved` chez Feedly. Les quatre
  boucles de pagination sont plafonnées (`LATER_MAX_PAGES`, 200) et suivent les continuations déjà
  vues : une réponse cyclique ne bloque plus la synchronisation.
  `providerUsesSaved` (pure, testée) dit quels services suivent ce chemin : `setStarred` et
  `PressVM.starState` s'y réfèrent — ne pas remettre « feedly » en dur. Sur un flux suivi par
  **deux services**, l'étoile agit sur le service qui porte **déjà** le marquage
  (`laterActionTarget`, pure, testée), pas sur le propriétaire de la ligne `subscriptions` ; la
  ligne de file porte alors l'identifiant du compte, reconnu par `accountFor`. Les favoris des flux
  locaux restent locaux. Chez **FreshRSS**, la même étiquette `starred` est sa liste de
  **favoris** (son site ne parle pas de « Read later ») : même chemin, jeu `later_fr` et libellé
  « Favoris - FreshRSS » à part.
  **Le service d'un tableau est rangé avec l'article** (`articles.laterProvider`, colonne ajoutée
  par `MIGRATION_8_9`) : c'est ce qui sépare les filtres « À lire plus tard - Feedly » et
  « - Inoreader » des Favoris, y compris pour les articles d'un flux **désabonné** — filtrer sur
  `subscriptions` en laissait 15 sur 19 dans « tous seulement ». La provenance est posée à
  l'étoile (`setStarred`) et à chaque import de tableau (`ReadLaterService.sync()`), préservée par
  `mergeIncomingArticle` ; l'empreinte du tableau (`savedHash`) porte le **service**, ce qui force
  une réimportation unique après la migration 8→9 (sans elle, un tableau « inchangé » ne se
  réattribuait jamais). L'effacement d'une replongée est **propre au service**
  (`clearLaterOfService(service)`, qui s'appuie sur `laterProvider` et l'index des favoris) : sur
  un flux partagé, l'autre service garde ses marques ; les
  actions « save/unsave » encore en file sont relues **après** l'import, dans l'ordre.
  **Supprimer le compte efface ce marquage** (`deleteAccount` → `clearLaterOrphans(providerBase(id))`) :
  un article d'un flux encore abonné (autre compte du même service, flux local) **garde** son
  marquage ; seuls les articles dont le flux n'est plus abonné le perdent. Les articles qui n'étaient là que pour ce
  tableau s'en vont ensuite avec `deleteOrphanArticles`. L'étoile PressIA, elle, reste : c'est un
  état local, sans compte. L'**empreinte** du compte supprimé part aussi : reconnecté avec le même
  jeton (même identifiant), l'ancienne empreinte aurait fait sauter l'import de son tableau
  « Read later » — liste vide jusqu'au moindre changement côté serveur.

### Passe descendante

- Bandeau de synchro : l'avancement par flux d'un compte (découverte, puis rattrapage) vient de
  `provisionHistory(onFeed)`, relayé par `syncAccount(..., onFeed)` depuis `syncDown`. Le total est
  celui de la phase en cours — les flux en retard ne sont connus qu'après la découverte : le
  compteur est croissant et finit sur le vrai total, jamais sur le nombre d'abonnements.
- **La tête ne demande que la fraîcheur** (`headNewerThan(lastSyncMs, cutoffMs)`, pur, testé) :
  « depuis la dernière synchronisation moins un jour de marge », jamais plus vieux que la fenêtre
  d'historique. Elle demandait auparavant un mois entier à chaque passe — 500 articles et leur
  HTML retéléchargés pour rien. Le **rattrapage flux par flux** reste le filet : c'est lui qui
  remonte l'historique manquant, avec sa propre borne (`historyNewerThan`). Le log dit la borne
  retenue (`depuis=46h` ; `toujours` pour une première synchronisation ou une fenêtre sans
  limite) — Inoreader et FreshRSS ignorent `newerThanMs`, le filtre reste alors côté client.
- **Le provisionnement est parallèle borné** (`Semaphore(3)` dans `provisionHistory`) : la passe
  était séquentielle et un flux lent retardait tous les suivants. Les compteurs de quota passent
  dans une `ConcurrentHashMap` (`capByQuota` incrémente par `compute`, sans perdre d'incrément),
  `added` et le compteur du bandeau sont mis à jour sous verrou. Le log donne la durée
  (`provision <compte> : Nms (N abonnements, +A articles)`).
- **La réconciliation accompagne le provisionnement** (`async` dans le `coroutineScope` de
  `syncAccount`) au lieu de le précéder : elle n'écrit que des états lu/non-lu, le provisionnement
  que des articles, et l'énumération des non-lus distants (mesurée : 0,5 à 20 s) ne s'ajoute plus
  devant la partie longue. Son échec est avalé par `reconcileAccount`, l'attendre ne peut pas faire
  échouer la synchro. Mesure : `reconcileReadState <compte> : Nms (N non-lus distants, N lus,
  N rouverts)`.
- **Le geste de rafraîchissement éteint son spinner après `delay(100)`** (`StreamScreen` /
  `SubscriptionsScreen`) : c'est normal, deux autres indicateurs visuels prennent le relais — le
  bandeau en haut et le bandeau en bas (les étapes `syncStep` et le message `syncMsg` de fin de
  passe). Ne pas remplacer ce délai par une attente de la fin de synchro.
- **Un compte en échec est nommé** : `failuresByAccount` (libellé → cause : « délai dépassé »,
  « réseau indisponible », « HTTP 500 ») alimente `finishSync` (« Synchronisation incomplète :
  Inoreader (délai dépassé) »). Sans cela, un compte en échec annonçait « Synchronisation
  terminée » comme une réussite. `LAST_SYNC_AT` n'avance que si `failuresByAccount` est **vide**
  (dans `syncPipeline` comme dans `initialSync`) : sinon le `Result.retry()` du worker relisait
  une date fraîche, jugeait la passe à jour et ne réessayait rien.
- **Session expirée : annoncée au bon moment, et elle reste.** Avec **un seul** compte cloud,
  le bandeau affiche « Session expirée : reconnectez le compte » dès le début de la passe (le
  collecteur de `syncStep` force le message) ou dès le 401 reçu en route (collecteur
  d'`AccountService.expired()`) ; avec **plusieurs** comptes, leurs étapes continuent de défiler et
  l'annonce attend `finishSync`. Dans les deux cas le bandeau ne se referme plus tout seul
  (plus de 12 s) : il tient tant que la session n'est pas rétablie, et revient sur les écrans de
  contenu s'il a été fermé pour ouvrir la page de connexion (`LaunchedEffect(current,
  expiredIds)`). C'est le retour à zéro d'`AccountService.expired()` qui le ferme.
  **La passe s'arrête après les articles quand plus rien n'est joignable** :
  `allSessionsDead` (pur, testé) est vrai si **tous** les comptes cloud sont marqués expirés
  et qu'aucun flux local ne prend le relais ; `syncPipeline` saute alors les images, le
  « Read later » et les favicons (le tableau répondrait 401 de plus, et les images
  faisaient durer une passe qui ne pouvait rien rendre). Le passage par les articles reste
  fait : c'est lui qui lève le drapeau quand le service répond de nouveau, une panne
  passagère se répare donc sans reconnexion.
- **Reconnecter ne lance pas une seconde synchro par-dessus la première** :
  `connectAccount` (et donc `connectFreshRss`) annule la passe en cours — elle tourne avec
  l'ancien jeton — et attend sa fin, puis exécute sa propre passe **sous `withSyncLock`**
  (le chemin « reconnexion récente » appelait `syncPipeline` sans verrou). `sync()` et
  `syncOnLaunch()` comptent aussi la passe de connexion (`backfillJob`, distinct de
  `syncJob`) comme « déjà en cours » : le `ON_RESUME` du retour à l'écran Comptes ne
  déclenche plus une troisième passe.

### Réconciliation et fenêtres de lecture

- **Feedly (31 jours) et Inoreader (30) marquent lu tout seul au-delà de leur fenêtre** : leur
  état lu/non-lu ne dit plus ce que
  l'utilisateur a lu passé ce délai. `autoReadAgeMs` rend `FEEDLY_AUTO_READ_AGE_MS` ou
  `INOREADER_AUTO_READ_AGE_MS` (l'aide d'Inoreader le dit : « un article de plus de 30 jours reste
  lu quoi qu'on fasse »), et
  `autoReadCutoff` borne **deux** chemins : `storeArticles(..., keepReadBeforeMs = …)` préserve
  l'état local des articles plus vieux déjà connus (`mergeIncomingArticle` → `beyondAutoRead`), et
  `reconcileReadState` ne ferme que les non-lus de la fenêtre (`closableUnread`). Sans ces bornes,
  chaque synchronisation refermait les vieux non-lus balayés par le service. Un article **inconnu**
  garde l'état annoncé par le serveur : il n'y a rien de local à préserver.
  La borne se coupe depuis Réglages (« Garder non lu au-delà des 31 jours », activée par défaut) :
  `PressRepository.cutoffFor(providerId)` rend alors `null` pour **tous** les services qui balaient,
  et l'état du service fait foi — les six appels à `autoReadCutoff` passent par lui, un nouveau doit
  le faire aussi. FreshRSS n'a pas de balayage (`autoReadAgeMs` rend `null`), donc aucune borne. La
  clé de préférence garde son nom d'origine (`feedly_keep_unread`) : la renommer casserait les
  sauvegardes existantes. **L'option ne change rien chez le service** : Inoreader (comme Feedly)
  tient ces articles pour lus, et un « non lu » poussé pour eux est accepté sans effet (côté
  Google Reader, l'article est plus ancien que `firstitemmsec`). Elle ne décide que de ce que
  PressIA affiche.
- **La réconciliation de Feedly passe par un delta, pas par l'énumération à chaque passe.**
  `GET /v3/markers/reads?newerThan=<repère>` rend les entrées marquées lues depuis le repère, celles
  gardées non lues, et les flux marqués lus avec leur date — un appel au lieu de 12 à 15 pages
  (`streams/ids` plafonne à 250 par page, même si on demande 1000). Le repère vit dans
  `Prefs.RECONCILE_MARKS` (JSON par compte), recule de 5 min à chaque écriture (les événements sont
  idempotents) et avance avec l'heure locale quand le serveur n'annonce rien de neuf — sinon les
  derniers événements seraient rejoués à chaque passe —, et n'est posé qu'après une passe
  **réellement appliquée** (`applied`) : une énumération ratée le laisserait sauter des
  événements. `FeedProvider.hasReadMarks` dit qui a un delta (Feedly seul) ; les autres gardent
  l'énumération et le test « total inchangé ».
  - **Le delta tourne à chaque passe** dès qu'un repère existe : le test « total inchangé » manquait
    un lu ailleurs compensé par un nouvel article (total identique, état local faux — constaté en
    direct). Il ne sert plus qu'à éviter l'énumération, coûteuse.
  - **Un « garder non lu » sur une entrée n'apparaît pas dans `markers/reads`** (la liste `unread`
    est restée vide en direct ; la doc la réserve aux exceptions d'un marqueur de flux). D'où un
    **contrôle complet toutes les six heures** (`Prefs.RECONCILE_FULL_AT`, `fullReconcileDue`), qui
    énumère les non-lus et corrige les états décalés. Le provisionnement rattrape souvent le cas
    avant (un article réécrit depuis le flux reprend l'état du serveur). L'énumération prend les
    **IDs seuls** (`stream/items/ids` chez Inoreader/FreshRSS, 200 par page ; `streams/ids` borné à
    la fenêtre d'auto-lecture chez Feedly) : au-delà de 5 000, elle est **partielle** et rien n'est
    passé en lu (le journal le signale) — seules les réouvertures restent possibles.
  - **Un marqueur peut être accepté sans effet** (HTTP 200, aucun événement) : un `markAsRead`
    d'entrée a été ignoré une fois puis appliqué au second essai, en direct. Ne pas conclure d'un
    200 que l'état a changé — c'est aussi pourquoi le contrôle complet reste.
  - **Un marqueur de flux** (`feeds`, « tout marquer lu » posé par le site ou une autre application)
    ne donne pas la liste des entrées : il déclenche une passe complète, qui seule sait lesquelles
    sont encore non lues.
  - Les identifiants annoncés **deux fois** (lus et gardés non lus dans la même fenêtre) ne sont pas
    touchés (`readMarksTargets`) : l'ordre des événements n'est pas dans la réponse.
  - `unreadTotal` additionnait **tous** les postes de `markers/counts` (flux + dossiers +
    `global.all`) : le repli comptait plusieurs fois les mêmes non-lus. Il prend `global.all`, à
    défaut la somme des `feed/…` ; noter que le compteur d'un flux est plafonné à 1 000
    (`capped`), donc la somme des flux sous-estime un compte très chargé.

### Planification

- **Un planificateur optionnel, en plus de l'application ouverte** ([`data/sync/BackgroundSync.kt`]) :
  `BackgroundSyncWorker` (WorkManager) passe le même `syncPipeline()` toutes les X heures quand
  « Synchronisation en arrière-plan » est réglée (1..24 h ; 0 par défaut = aucune passe
  application fermée, la clé `background_sync_hours` étant exportée avec les autres réglages).
  Le travail est replanifié au démarrage (`PressIAApp`), à chaque `save()` de l'écran Réglages
  **et après un import de sauvegarde** (sinon un réglage restauré restait inopérant jusqu'au
  prochain lancement), en `ExistingPeriodicWorkPolicy.UPDATE` ; « Wi-Fi uniquement » y devient une contrainte
  (`UNMETERED` au lieu de `CONNECTED`), si bien qu'une passe hors Wi-Fi attend le réseau au lieu
  d'échouer. La fraîcheur est revérifiée dans le worker (`isSyncFresh` avec `hours * 60`) avant
  toute chose : l'application ouverte a souvent déjà fait le travail, et le verrou partagé est
  pris **sans attendre** (`tryWithSyncLock`) pour ne pas doubler une synchro manuelle. Rien ne
  s'affiche : ni bandeau ni message, personne n'étant à l'écran — sauf la **notification des
  nouveaux articles** (`background_sync_notify`, coupée par défaut, réglage « Me notifier les
  nouveaux articles » dans le même encadré que la fréquence, permission demandée à l'activation) :
  `SyncNotifier` (`data/SyncNotifier.kt`, canal `sync`, une seule notification remplacée) est
  appelé par le worker quand `syncPipeline()` rend au moins un article (`n > 0`) ; un appui ouvre
  `PressIA`. WorkManager déclenche une
  première passe à la planification, puis aux échéances suivantes ; Android décide du moment
  exact (veille, économie de batterie). Ne pas remplacer ce worker par un service ou un
  `AlarmManager` : WorkManager survit au redémarrage et joint les contraintes réseau.
- **Le premier plan** : `MainActivity` appelle `vm.syncOnLaunch()` à **chaque `ON_RESUME`**, pas seulement à la création
  de l'activité. Un déclenchement au seul `onCreate` laissait une application rouverte après des
  heures d'arrière-plan (processus vivant) sans aucune synchro, « Dernière synchro » figé à la
  veille malgré un réglage à dix minutes. C'est `syncOnLaunch` qui arbitre : option, sources et
  fenêtre de fraîcheur (`isSyncFresh`, réglage « Fréquence de synchronisation », 0 = manuelle =
  jamais frais), et il s'abstient si un travail est déjà en cours (le relancer l'annulerait).
  La **minuterie de premier plan** (`PressVM.startSyncTicker`/`stopSyncTicker`, câblés sur
  `ON_RESUME`/`ON_PAUSE`) prend le relais tant que l'écran reste visible : elle dort jusqu'à
  l'échéance du même réglage, repasse par `syncOnLaunch`, puis attend la fin de la passe
  (`syncJob?.join()` — la date n'est reculée qu'à la fin, sinon elle repartait aussitôt). Fréquence
  « manuelle » (0) : la boucle veille toujours (une fois par minute), sans quoi repasser à une
  fréquence depuis Réglages ne redémarrerait jamais la minuterie — aucun `ON_RESUME` sur cet écran.
  L'attente est **bornée à une minute** même quand l'échéance est à douze heures : un changement de
  fréquence s'applique donc sans attendre la fin de l'ancien délai. `attemptedAt` (mémoire) évite
  de retenter chaque minute une synchro en échec, `LAST_SYNC_AT` n'avançant qu'en cas de succès.

## Dans un article

### Blocs et texte

- Le contenu affiché vient de `feedHtml(article)` (résumé/contenu du flux, ou copie Readability)
  puis de `articleBlocks(html, baseUrl)` (`ui/ArticleBlocks.kt`), qui le découpe en `ABlock` :
  `T` texte, `I` image, `L` lien isolé, `V` vidéo, `Table` tableau. **Le HTML du flux n'est pas
  rendu tel quel** : les balises sont interprétées bloc par bloc (sélecteur `ARTICLE_SELECTOR` :
  `p, li, h1..h6, pre, blockquote, figcaption`, plus `img, video, iframe, table`).
- **L'imbrication est bornée** (`MAX_NEST`, 100 niveaux). Ce HTML vient d'un flux tiers : quelques
  dizaines de milliers de `<span>` imbriqués (sous le plafond de 300 000 caractères) faisaient
  déborder la pile de `walk`/`inlineText` — `StackOverflowError`, une `Error` que le `catch` de
  `articleBlocks` n'attrape pas, donc l'application se fermait à l'ouverture de l'article. Au-delà
  de la borne, le reste est lu en texte brut (`el.text()`), sans mise en forme. Toute nouvelle
  récursion sur le HTML doit recevoir le même compteur.
- **Chaque bloc de texte a un genre** (`ABlock.Kind`) qui pilote son rendu : `Title1/2/3`
  (`h1`, `h2`, `h3..h6`), `Bullet` (`li`, puce), `Quote` (`blockquote`, italique), `Caption`
  (`figcaption`, petit et centré), `Body` sinon. Un sous-bloc garde le genre du parent (un `p`
  dans un `li` reste une puce) sauf si sa balise en impose un (un `h3` dans une citation est un
  titre). Avant, tout était rendu en paragraphe : un titre avait la taille d'une phrase, et un
  `figcaption` ou un `table` disparaissait entièrement.
- **Gras, italique, surlignage, soulignement et barré sont des plages du texte**
  (`ABlock.Span` : `bold`, `italic`, `highlight` pour `<mark>`, `underline`, `strike`) : `strong`/`b`,
  `em`/`i`/`cite`, `mark`, `u`/`ins`, `s`/`del`/`strike` ne coupent pas la phrase, ils s'ajoutent
  aux annotations de `blockText` (avec les liens) — le surlignage prend `primaryContainer` en fond,
  qui suit le thème et le fond choisi. `isUnderlined` / `isStruck` reconnaissent aussi le style en
  ligne (`text-decoration: underline` / `line-through`, fréquent dans les flux ; Readability retire
  les styles, pas les balises) ; les deux traits se combinent (`TextDecoration.combine`). Le style
  en cours est porté par `Inline` et copié à chaque élément rencontré, si bien que les plages ne se
  chevauchent pas.
- **Un `table` devient `ABlock.Table(head, rows)`** : `th` de la première ligne en en-tête (gras,
  fond plus marqué), lignes suivantes sur fond alterné, filets et colonnes de largeur égale. Les
  fonds sont dérivés de `onSurface` en transparence (et non de `surfaceVariant`, qui vaut le fond
  quand une couleur de fond est choisie). Ses cellules ne sont pas traitées comme des blocs à part
  (`isNestedBlock` écarte tout ce qui est sous un `table`).
- **Une `iframe` n'est pas forcément une vidéo** : seuls YouTube (toutes ses écritures) et les
  hôtes de lecteur connus (`isVideoEmbed` : Vimeo, Dailymotion, Twitch) donnent un
  `ABlock.V(embed = true)`. Toute autre iframe — carte d'un autre article
  (`wp-embedded-content` chez MiniMachines), formulaire, commentaires — devient un `ABlock.L`
  (son attribut `title`, à défaut l'hôte) : elle affichait sinon un bloc lecteur noir pour une
  page qui n'est pas une vidéo.
- **Un flux de chaîne YouTube affiche sa vidéo en tête** : son HTML ne contient que la
  description ; si aucun `ABlock.V` n'en sort et que le lien de l'article est une vidéo YouTube
  (`youtubeVideoId`), elle est ajoutée en tête (`youtubeEmbedUrl`, affiche `youtubePosterUrl`),
  sans doublon quand le flux intègre déjà un lecteur.
- **Espacement des blocs** : chaque `Text` de paragraphe a 12 dp en bas (une ligne vide du flux
  crée un paragraphe à part), un `Title3` a en plus 8 dp en haut ; un `<br>` dans un paragraphe
  ne change pas la hauteur de ligne (`size + 6`). Ne pas augmenter `lineHeight` global — le
  surplus va entre les paragraphes et avant les intertitres.
- **Les liens restent dans le flux du texte.** Un conteneur (`p`, `li`, `h1..h3`, `pre`,
  `blockquote`) est coulé **d'un seul tenant** : ses liens ne sont pas des blocs à part (ils
  passaient à la ligne au milieu d'une phrase) mais des plages d'un `ABlock.T`
  (`ABlock.Link(start, end, url)`) — couleur primaire, soulignées. **Ce ne sont plus des
  `LinkAnnotation` de Compose** : leur `combinedClickable` prend le doigt (l'adresse s'ouvre même
  après un appui long) et la sélection de texte sous le lien ne peut plus démarrer. `blockText` les
  pose donc en `SpanStyle`, et c'est `ArticleTextBlock` qui les ouvre au tap, par `detectLinkTap`
  (position → `getOffsetForPosition` → la plage qui la contient). `detectLinkTap` ne consomme rien
  et ignore les appuis longs : la sélection garde le doigt. Seul un lien **hors** de tout
  conteneur reste un `ABlock.L`. Pièges de la construction : le texte vient de `wholeText` (et non
  de `text`, que jsoup rogne et qui souderait les mots de part et d'autre d'un lien) ; un seul
  blanc au raccord entre morceaux ; les éléments en ligne (`strong`, `em`, `span`…) sont parcourus
  récursivement (leur texte était perdu) mais un **sous-bloc** (`p` dans `li`, deux `p` dans une
  citation) reste un bloc à part ; un conteneur imbriqué dans un autre n'est pas sélectionné deux
  fois (`isNestedBlock`) ; les médias coupent le texte (ce qui précède est publié, le média prend
  sa place, la suite reprend) ; l'URL d'un lien n'entre pas dans `seen`, sinon le second passage
  du même lien amputerait la phrase.
- `articleBlocks` ne retient que `p, li, h1..h6, pre, blockquote, figcaption, img, video, iframe,
  table` : certains flux livrent le corps en texte nu (`…texte…<br><img …>`, cas des Numériques).
  Les nœuds texte de premier niveau sont enveloppés dans un `<p>` avant sélection, sinon
  l'article s'affichait sans son texte.

### Sélection et menu d'actions

- **Texte sélectionnable** : la colonne défilante de l'écran article est enveloppée dans un
  `SelectionContainer` (appui long, poignées, « Copier / Tout sélectionner »). Le balayage
  horizontal d'article continue de fonctionner : c'est le geste immédiat, la sélection demandant
  un appui long.
  **Le double appui est détecté dans le passage `Initial`** (`detectDoubleTapInitial`, posé sur la
  `Box` qui enveloppe la `SelectionContainer`) : depuis Compose 1.12, la sélection prend le double
  appui pour sélectionner le mot et son menu remplaçait l'action réglée (Readability par défaut).
  Seul le **second** appui est consommé, au relâchement (à l'appui, l'action refluait sous le doigt
  et le relevé ouvrait la visionneuse) ; il est ignoré quand un lecteur vidéo est sous le doigt
  (`inPlayer`), qui garde son double appui. `lastDoubleTapAt` empêche l'image tapée par ce second
  appui d'ouvrir la visionneuse (`combinedClickable` ne voit qu'un appui simple).
  Les trois actions de lecture — « Rechercher dans l'application », « Rechercher sur Internet » et
  « Traduire » — sont **ajoutées au menu de sélection** (`selectionMenu`, `ArticleScreen.kt` :
  `Modifier.appendTextContextMenuComponents` + `item`), et c'est **notre** menu qui les affiche.
  Depuis Compose 1.12, `ContextMenuArea` remplace `LocalTextToolbar` (l'ancienne barre maison
  `ArticleTextToolbar` et le drapeau `ComposeFoundationFlags.isNewContextMenuEnabled = false` ont
  disparu). Le seul point d'extension public est l'**interface** `TextContextMenuProvider`
  (`basicTextContextMenuProvider` et `ProvideBasicTextContextMenu` sont *internal in file*) :
  `PressiaSelectionMenu` l'implémente, est posé sur `LocalTextContextMenuToolbarProvider` et
  `…DropdownProvider`, et `showTextContextMenu` reste **suspendu** jusqu'à la fermeture
  (`suspendCancellableCoroutine`). `TextContextMenuDataProvider` donne les entrées toutes faites —
  `Copier`, `Tout sélectionner`, Coller et Couper d'un champ éditable, actions `PROCESS_TEXT` des
  autres applications — que `SelectionMenu` affiche **dans cet ordre** : commandes du système, puis
  actions des applications installées (c'est par là qu'arrive le « Traduire » de Google
  Traduction), puis les nôtres. **Sans `<queries>` dans le manifeste, aucune n'arrive** : la
  visibilité des paquets (API 30+) filtre `queryIntentActivities`, y compris pour Compose, qui
  tourne dans notre processus — le menu PROCESS_TEXT est alors vide (constaté : deux activités sur
  l'émulateur, aucune affichée). Seule exception : **« Lire à voix haute »**, qui est lui aussi un
  `PROCESS_TEXT` (celui de TalkBack) et non une action sur le texte ; la plateforme n'offre aucun
  autre critère pour l'isoler, `readAloudLabels` résout donc les activités `PROCESS_TEXT` et
  retient celles dont le nom contient `selecttospeak`/`readaloud` — aucune correspondance, rien
  n'est caché.
  Pourquoi ce détour : la barre du système renvoyait nos trois entrées dans son **débordement
  `⋮`** (deux appuis au lieu d'un, constaté à l'écran), et un test Compose ne la voit pas.
  `data.position(anchor())` rend le doigt **dans la zone** (mesuré : 986 pour un appui à 1 290
  alors que la zone commence à 284) — rien à retrancher ; `contentBounds`, le rectangle de la
  sélection, est dans la même zone et sert désormais d'ancre : le menu est **centré sur la
  sélection** et posé juste au-dessus d'elle (ou juste en dessous), et non plus sur le doigt —
  qui n'est plus dans la sélection dès qu'on tire une poignée. Sa largeur est celle du libellé le
  plus long (`width(IntrinsicSize.Max)` sur la colonne, dont les lignes prennent
  `fillMaxWidth()` ; `widthIn(max = MENU_MAX_WIDTH)` = 240 dp la plafonne — sans l'intrinsèque,
  `fillMaxWidth` remplissait ce plafond et le menu restait large comme lui), et c'est la taille
  mesurée par `onSizeChanged` qui sert à le centrer et à le contenir dans l'écran. Le menu est
  dessiné dans la fenêtre : `MENU_GAP` **20 dp** au-dessus du rectangle, et **en dessous**
  `MENU_BELOW_INSET` **18 dp** *retirés* du bas de ce rectangle — mesuré, `contentBounds.bottom`
  tombe 38 dp sous les jambages et 17 dp sous la poignée de sélection, si bien que le même écart
  y laissait deux fois plus de vide qu'au-dessus (46 dp visibles constatés). Pas en `Popup` : un
  `Popup` focusable ne recevait ni l'appui à côté ni Retour (constaté).
  **L'appui à côté et Retour ferment
  le menu et retirent la sélection** (`Menu.dismiss` → `SelectionState.clear()`) : `close()` seul
  laissait Compose rouvrir le menu aussitôt (constaté à l'écran) ; une action du menu, elle, garde
  la sélection. Dans un **champ éditable** (recherche de l'À propos, du Journal) la sélection n'est
  pas la nôtre, `clear()` ne la touche donc pas : d'où `DISMISS_GUARD_MS` (300 ms), délai pendant
  lequel une demande d'affichage juste après un refus est ignorée — sans lui le menu ne se fermait
  plus du tout dans ces champs (constaté, et couvert par
  `le_menu_de_selection_se_ferme_dans_un_champ_editable`). `showTextContextMenu` ferme aussi le menu
  précédent s'il en restait un (clic secondaire pendant un menu ouvert) : sinon sa coroutine
  resterait suspendue pour toujours. Le texte de nos entrées vient de `SelectionState.selectedTexts`, tenu à jour par
  `SelectionContainer` : plus de copie par le presse-papiers pour le lire. La recherche **dans
  l'application** (écran article seulement, pas les pages À propos/journal) pose la portée du flux
  de l'article (`onSearch(Scope(feedId = …))`), écrit le texte dans `vm.searchQuery` et lance
  `vm.runSearch()` aussitôt, puis `close()` referme le menu. La sélection a une API publique :
  `SelectionContainer(state = rememberSelectionState())` et `SelectionState.clear()` — c'est ce qui
  remplace le contournement par recréation (voir plus bas).
  **La traduction garde la structure** (`translateSource`, `ArticleBlocks.kt`, testée) : chaque
  bloc sélectionné part sur sa propre ligne, et le titre de l'article, les intertitres, les puces et
  les citations prennent un préfixe Markdown (`#`, `##`, `- `, `>`). La sélection ne transporte que
  du texte, sans son genre : `translateSource` le retrouve en reconnaissant le fragment dans les
  blocs affichés, en avançant dans l'ordre du document (un même fragment deux fois tombe ainsi sur
  son propre bloc ; un fragment non reconnu reste du texte courant). Le titre n'est reconnu que sur
  le **premier** fragment et s'il **ouvre** le titre : un mot du corps repris dans le titre reste du
  texte courant. Le texte part par `ACTION_PROCESS_TEXT` ciblé sur Google Traduction (puis par un
  partage) : cela ouvre son **panneau flottant** avec le texte, là où l'URL se faisait détourner par
  le navigateur vers l'application, qui en perdait le texte. Les actions du classifieur système
  (celles qui donnent ce panneau dans les autres applications) sont `internal` dans Compose :
  impossible de les dessiner ici.
  **Les pages de texte ont le même menu** : `SelectableArea` (À propos, Journal des modifications)
  pose le même `SelectionContainer`, sans l'entrée « Rechercher dans l'application » (pas de
  périmètre à offrir) ; Coller et Couper viennent du système quand la zone porte un champ éditable.

### Images : appui long et visionneuse

- **Lecture d'article (TTS)** : `ArticleSpeech` (écran article, pastille « écouter l'article »)
  garde une **session média** (`MediaSessionCompat`, `androidx.media`) pour que la lecture se
  commande depuis le volet des notifications et l'écran verrouillé : une notification `MediaStyle`
  (canal `speech`, importance basse) porte le titre de l'article, l'état vient de
  `publish()` (`PLAYING` / `PAUSED` / `STOPPED`), et `onPlay`/`onPause`/`onStop` retombent sur
  `play()`/`pause()`/`stop()`. **Ne jamais conditionner cette notification à
  `areNotificationsEnabled()`** : sur Android 13+, elle vaut faux tant que `POST_NOTIFICATIONS`
  n'est pas accordée (PressIA ne la demande que pour les règles), alors qu'une notification média
  en est exemptée par le système — la garde masquait la carte média du volet et de la barre d'état
  (constaté sur téléphone). `notify` est appelé directement ; le système filtre si l'utilisateur a
  coupé les notifications. **Un appui sur la notification ouvre l'article lu** dans
  l'application (`EXTRA_ARTICLE`, `FLAG_UPDATE_CURRENT` — les extras ne comptent pas dans
  l'égalité d'une intention, sans ce drapeau un appui rouvrait l'article de la lecture
  précédente ; `MainActivity` gère l'arrivée à froid et `onNewIntent`, et navigue vers `article`
  sans passer par `openMode` : on retrouve la lecture en cours, on n'ouvre pas une page dehors).
  **« Article précédent / suivant » dans la notification** : `ACTION_SKIP_TO_PREVIOUS` /
  `ACTION_SKIP_TO_NEXT` ne sont annoncées que s'il y a un voisin (`setHasPrev` / `setHasNext`, la
  liste n'étant connue que de l'écran article) ; `onSkipToNext` / `onSkipToPrevious` appellent
  `skipNext` / `skipPrev`, posés par l'écran vers `onShowArticle(prevId / nextId)` (ceux du
  balayage). La notification ajoute aussi trois actions explicites (précédent, lecture/pause,
  suivant) pour les anciennes versions ; **Android 13+ redessine la carte média lui-même**
  (SystemUI ignore ces actions : grand bouton lecture/pause, petits précédent/suivant en dessous),
  et le style ne se règle pas depuis l'application. **Les actions de la notification passent par
  `SpeechActionReceiver`**, pas par `MediaButtonReceiver` d'AndroidX : celui-ci cherche un service
  média (ou un `MediaBrowserService`) que PressIA n'a pas, ses intentions ne faisaient rien
  (constaté : pause sans effet). **Un appui sur la notification ne doit ni empiler une seconde
  activité ni une seconde destination « article »** : `MainActivity` est en `launchMode="singleTop"`
  dans le manifeste (le drapeau seul dans l'intention ne suffit pas : `FLAG_UPDATE_CURRENT`
  n'actualise que les extras d'une intention existante ; sans singleTop une activité neuve, avec sa
  propre session inactive, s'empilait — barre de lecture fermée) et saute la navigation quand
  l'article lu est déjà affiché (sinon
  l'ancien `ArticleScreen` se ferme, son `onDispose` appelle `stopForNavigation` et coupe la
  lecture). Le `stopForNavigation` du changement d'article
  a quitté `DisposableEffect(articleId)` pour un `LaunchedEffect(articleId)` : depuis `onDispose`,
  il pouvait s'exécuter après le démarrage du nouvel article et l'arrêter (course vue au
  « suivant » de la notification) ; quitter l'écran article, lui, coupe toujours le son
  (`DisposableEffect(speech)`).
  **Pas de service de premier plan** : la lecture ne survit pas à la
  mort du processus, et elle **continue quand l'application passe en arrière-plan** (écran
  verrouillé, autre application) : `MainActivity` n'arrête plus la voix sur `ON_STOP` (elle
  l'arrêtait, ce qui rendait la lecture impossible écran éteint — constaté). Quitter l'écran
  article, lui, la coupe toujours (`stopForNavigation`). Les touches média d'un casque n'atteignent
  la session que tant que l'application vit (aucun `MediaButtonReceiver` déclaré) — les boutons du
  volet, eux, passent par le jeton de session et fonctionnent. `pause()` n'est pas une vraie pause du moteur : il
  **arrête** le TTS et la reprise repart au début du morceau courant. Quitter l'écran article
  publie `STOPPED` (pas de notification « en pause » sur un article quitté), alors que la session
  interne reste ouverte pour l'article suivant.

- **Appui long sur une image** (dans l'article comme dans la visionneuse plein écran) :
  `ImageActionsMenu` (même fichier) propose « Copier l'image », « Partager » et « Rechercher sur
  Internet ». **Copier pose l'image elle-même** sur le presse-papiers : le fichier (copie locale de
  `ThumbStore` quand elle existe, sinon les octets téléchargés sous plafond) est écrit dans
  `cacheDir/partage` et exposé par le `FileProvider` du manifeste (`res/xml/file_paths.xml`) —
  depuis Android 10 un `file://` y est refusé, et la description du clip annonce `image`. Partager
  envoie ce même fichier (`EXTRA_STREAM` + autorisation de lecture sur l'URI, type `image`) ;
  seule la recherche part de l'**URL**, Google Lens n'ayant pas d'autre entrée
  (`lens.google.com/uploadbyurl?url=…`). L'appui
  simple ouvre toujours la visionneuse, le double appui garde l'action configurée. Les deux images
  (bannière du flux et blocs du corps) passent par le même composable `ArticleImage` : ne pas leur
  redonner un `AsyncImage` nu, l'appui long y serait perdu.
- **Visionneuse plein écran** (`ImageViewer`) : un seul détecteur (`detectImageGestures`) porte
  l'appui simple (fermer), l'appui long (menu), le double appui (zoom 2,5× animé, puis retour à 1×)
  et le **double appui glissé** (le zoom suit le doigt tant qu'il n'est pas relevé). Ne pas le
  remplacer par un `detectTapGestures` à côté pour le double appui : les deux guettaient le second
  appui chacun de leur côté et celui de la fermeture expirait parfois le premier — le double appui
  glissé fermait la visionneuse au lieu de zoomer (constaté sur l'émulateur). Le pincement et le
  déplacement restent à `transformable`, avec `offset += pan * scale` : la couche grossit son
  contenu, les coordonnées du geste y sont divisées par le zoom (sans le `* scale`, le déplacement
  est lent dès qu'on a zoomé ; mesuré à l'écran, 300 px de doigt = 300 px d'image à 2,5×).

### Vidéos

- **Vidéos** : deux cas distincts, à ne pas confondre :
  - `<video src="…mp4">` = **fichier média** → `ABlock.V(embed = false)` : affiche (attribut
    `poster`) cliquable, puis `VideoView` (`AndroidView`) en 16/9, pause sur
    `ON_STOP`/`ON_DESTROY`, arrêt à la sortie. Jamais d'autoplay (forfait, respect du lecteur).
    **La lecture démarre dans `onPrepared`, jamais juste après `setVideoURI`** : avant la
    préparation, `start()` ne fait rien et la lecture ne revient plus (constaté : bloc noir, ni
    son ni image, aucun journal `MediaPlayer`). Le `VideoView` doit aussi être créé **dans** la
    fenêtre (`factory` d'`AndroidView`), pas par un `remember` détaché.
  - `<iframe src="…/embed/…">` = **page web**, pas un média → `ABlock.V(embed = true)`. Pour
    **YouTube**, la vidéo est lue **dans l'application** (`YoutubePlayer`), sur la page
    d'**intégration** (`youtubeEmbedUrl` → `youtube.com/embed/<id>`), chargée avec un
    **User-Agent de navigateur** (`youtubeBrowserUserAgent`) : YouTube y sert la vraie page
    mobile, dont les commandes sont de **vrais éléments du document** (titre, son, sous-titres,
    roue, ⤢, barre d'avancée, temps) — il n'y a donc rien à poser à la place.
    La page de **lecture** `m.youtube.com/watch` a été essayée puis abandonnée : en WebView `wv`
    elle n'offre aucun contrôle utilisable (boutons peints sur un canevas, hors de portée des
    appuis), et surtout **elle se met en pause toute seule** quelques secondes après le début —
    pile relevée : `onVideoProgress` → `visibility.Xj()` → `pauseVideo` —, y compris avec un
    User-Agent de navigateur et sans feuille de style de l'application. Le lecteur du site, lui,
    joue normalement (aucune pause spontanée constatée).
    **`Referer` = `https://m.youtube.com/`** (`youtubeReferer`) : un `loadUrl` sans en-tête n'en
    envoie aucun (« Erreur 152 »), et `www.youtube.com` comme référent d'une intégration est
    refusé (une page YouTube ne peut pas en intégrer une autre) — vérifié en direct ; l'erreur
    s'affiche **dans** le bloc. La page est **habillée** par `youtubePlayerScript(youtubeSiteCss())` :
    géométrie du bloc 16/9, fond noir, pas de défilement. Ne pas réintroduire de détection
    d'erreur par lecture du texte de la page : elle se déclenchait à tort, basculait sur l'affiche
    et le tap ouvrait l'application YouTube installée. Les autres services d'intégration (Vimeo,
    Dailymotion…) restent ouverts dans le navigateur. L'affiche est l'image YouTube déduite de
    l'identifiant (`img.youtube.com/vi/<id>/hqdefault.jpg`).
    **Un seul pattern pour le fichier média et l'iframe** : `VideoPlayer` porte l'affiche
    (`VideoPoster`) et le **seul** état de lecture (`playing`) ; c'est l'appui sur l'affiche qui
    compose le lecteur — `VideoView` d'un côté, `YoutubePlayer` (donc la WebView et sa page) de
    l'autre. Un lecteur YouTube non lancé n'est **ni composé ni chargé** : ne pas revenir à un
    `YoutubePlayer` composé d'emblée avec son propre état « lancé » (double affiche, double
    logique, et un composable vivant pour rien). La page d'intégration n'a pas d'autoplay : c'est
    `youtubeSiteScript` qui démarre la lecture (geste de l'utilisateur,
    `mediaPlaybackRequiresUserGesture = false` aidant) et rétablit le son (`unMute`), YouTube
    démarrant muet sans geste. Le délai de secours de 20 s ne court qu'à partir du tap.
    Deux mesures : `touch-action:none` (`youtubeSiteCss`) évite que Chromium prenne un glissement
    horizontal pour un défilement et l'annule (`pointercancel` au bout de ~15 px) ; et un doigt
    posé sur le lecteur sort du balayage d'article (`detectArticleSwipe`, repère `playerGesture`)
    — sinon tirer la barre d'avancée changeait d'article.
    **Titre sous le lecteur** : `YoutubeTitleRow` l'affiche et l'ouvre dans YouTube ; il vient
    d'oEmbed (`youtubeTitle`, sans clé d'API, mis en cache dans `youtubeTitles`, lui-même borné à
    200 titres en LRU : une session qui parcourt des dizaines de vidéos n'accumule pas un titre
    par vidéo pour la vie du processus). La requête passe par le client OkHttp **partagé**
    (`Readability.http`, délais globaux dont un plafond total, annulation réelle) : un
    `HttpURLConnection` sans plafond global retenait un fil jusqu'au bout. La WebView est
    mise en pause avec l'écran (`onPause`/`onResume` sur `ON_PAUSE`/`ON_RESUME`) : sans cela le
    son continuait après un changement d'article.
  - **La touche Retour doit être rendue à l'application.** Quand la vidéo joue, l'appui est
    **consommé par la hiérarchie de vues** : ni la WebView, ni la vue plein écran, ni le
    `BackHandler` de l'écran, ni `onBackPressed` ne le reçoivent (constaté : `Activity.dispatchKeyEvent`
    le voit passer, `onBackPressed` n'est jamais appelé ; le même appui, vidéo en pause, suivait le
    chemin normal). Deux garde-fous, parce que le chemin dépend de qui a la touche :
    - `PlayerWebView` (la sous-classe de WebView que le lecteur utilise) intercepte `KEYCODE_BACK`
      **avant Chromium** et le rend au `OnBackPressedDispatcher` : sinon Chromium l'avale et
      **arrête la lecture** (`crMediaCodecBridge: Codec released`) au lieu de quitter l'écran ;
    - `PlayerBack.handler` : tant que le lecteur est affiché, `MainActivity.dispatchKeyEvent`
      confie la touche au gestionnaire de l'écran article — plein écran d'abord, puis
      `OnBackPressedDispatcher.onBackPressed()`, exactement le comportement habituel — et la
      consomme. Hors du lecteur, le gestionnaire vaut `null` et rien n'est intercepté.
    Vérifié dans les quatre cas : vidéo en lecture, en pause, plein écran, et retour **après** un
    aller-retour en plein écran.
  - **Le plein écran est celui de l'application** (`PlayerFullscreen` + `PlayerJsBridge`) : l'API
    Fullscreen de la page est refusée par la WebView. La WebView est **déplacée** dans un
    `FrameLayout` posé sur la racine de la fenêtre — même page, même instant de lecture ; la
    recréer relancerait la vidéo au début. La classe `pressia-full` étire l'image sur toute la
    hauteur, l'activité passe en paysage et les barres système s'effacent ; ✕ en haut à gauche, et
    la vue plein écran est libérée dans l'`onRelease` de l'`AndroidView` (`screen.release()`, qui
    couvre aussi la sortie de composition). Déplacer la vue coupe le média :
    `pressiaResume` est rappelé au retour (150/600/1500/3000 ms).
    **Un aller-retour en plein écran se voit à l'écran**, et se vérifie en trois points : la classe
    `pressia-full` et `window.pressiaFull` (page), l'icône du bouton sous la vidéo (agrandir →
    réduire, `FullscreenToggle`), et le ✕ posé par l'application (uiautomator le liste sous
    « quitter le plein écran »). Attention à la géométrie des appuis : en paysage la fenêtre
    commence ~141 px à droite du bord (encoche), et 1 px CSS vaut 2,625 px d'écran — viser le
    centre du bounds mesuré dans la page, jamais des coordonnées devinées.
    `PlayerFullscreen.enter` rend un **booléen** : si le déplacement échoue (vue détachée),
    l'appelant remet l'état à « réduit », sans quoi le bouton restait dans le mauvais sens.
  - **Écran noir à l'appui** : la WebView était peinte en noir (`setBackgroundColor(BLACK)`)
    avant d'avoir la taille de son bloc, ce qui noircissait **tout** l'écran une seconde. Fond
    transparent, noir dû à la boîte qui l'entoure (`clipToBounds`) et à la page.
- Une image **AOSP** d'émulateur n'a **aucun décodeur vidéo** (« no video decoder », « OMX service
  is not available ») : la lecture y échoue alors que le code est correct. L'AVD `Pixel_10` est une
  image `google_apis_playstore` ; en cas de doute, tester sur un appareil réel. L'image peut y
  manquer alors que le son passe : mesurer par **statistiques de pixels** (`shot.py` : moyenne,
  écart-type, mouvement sur deux captures) plutôt qu'en lisant une capture — un lecteur noir donne
  0 % de mouvement, une vidéo qui joue en donne plusieurs dizaines.

## Images et miniatures

*(Miniatures déclarées, images du corps, cache disque et hors-ligne ; la passe
elle-même vit dans `ImagePass`.)*

- Miniature **déclarée** par le flux (`imageUrl`, bannière de liste et image de tête) :
  `ThumbStore` (`data/local/ThumbStore.kt`), un fichier `SHA-1(url).jpg` dans `filesDir/thumbs` —
  ou `SHA-1(url).png` quand l'image a des **pixels transparents** (logos, illustrations) : un canal
  alpha ne suffit pas à décider (beaucoup de photos sont livrées en PNG RGBA opaque, et le PNG y
  pèserait dix fois plus), d'où `hasTransparency` — mais seulement si le format **source** peut en
  porter (`formatMayHaveAlpha`, pure et testée : un JPEG n'a pas de canal alpha, ses pixels ne sont
  donc jamais scannés ; l'en-tête `Content-Type` fait foi, sinon les premiers octets). `thumbFileNames`
  rend les deux noms, `cachedFile`
  cherche l'un comme l'autre et `gc` supprime les deux : ne pas revenir à une seule extension.
  Gabarit = **carré de la largeur d'écran** : c'est la plus grande taille à laquelle ce fichier est
  affiché (image de tête d'article, pleine largeur ; la bannière magazine de 180 dp en est un
  recadrage). Toute image plus large que haute est donc enregistrée à la largeur exacte de l'écran
  (2400×1600 → 1080×720), jamais l'original full-size, jamais d'agrandissement à l'affichage. Une
  URL partagée ne se télécharge qu'une fois.
- Images **du corps** : le cache disque de Coil, par préchargement — même mécanisme que les
  favicons (`ImageRequest` + `execute`, `memoryCachePolicy(DISABLED)` et `size(1,1)` : c'est le
  cache disque qui compte, pas le décodage). Trop nombreuses pour un fichier dédié au gabarit.
  `Coil.setImageLoader` pose `respectCacheHeaders(false)`, donc elles sont rangées sous leur URL et
  l'affichage les sert sans réseau (`thumbModel()`, URL → cache Coil). Corollaire :
  `refreshFavicons()` ne vide **plus** tout le cache disque (il retire les seules entrées de
  favicons, `purgeImages`) — « Actualiser favicons » jetait sinon les images préchargées,
  définitivement (`imageCached` reste à 1).
- **Miniature déclarée et image du corps ne se téléchargent chacune qu'une fois.** Ce sont presque
  toujours des URL différentes (la miniature vient du champ « visual » du flux, le corps du HTML),
  mais quand une même adresse sert aux deux, `pendingImageWork` ne la demande qu'une fois et la
  range du côté miniature (`ThumbStore`) : l'affichage du corps la trouve alors en fichier local
  (`thumbModel`) sans requête. Une image du corps déjà stockée par `ThumbStore` est sautée de même.
  Sens inverse non couvert : une URL déjà préchargée comme image de corps (cache Coil) puis
  déclarée miniature ailleurs est retéléchargée une fois — un seul fichier, cas rare.
- **Le vrai plafond de parallélisme est le répartiteur d'OkHttp, pas le `Semaphore(6)`** :
  `PressIAApp` (client de Coil) et `ThumbStore` posent donc `Dispatcher(maxRequests = 32,
  maxRequestsPerHost = 8)`. Par défaut OkHttp n'exécute que **cinq** requêtes par hôte et met les
  autres en file : une image lente d'un même CDN retardait toutes les suivantes.
- Suivi : `ArticleEntity.imageCached` = « toutes les images de cet article sont là ». La passe
  (`ImagePass`, `data/ImagePass.kt`, sous son propre verrou `mutex` ; `syncImagesSafely` du dépôt
  n'en est que la délégation) prend les articles **non lus** à `imageCached = 0` (6
  en parallèle, inactif si « Images hors-ligne » coupé ou « Wi-Fi uniquement » hors Wi-Fi), liste
  leurs images (`articleImageUrls` : miniature déclarée puis `<img>` de `content`/`summary`,
  dédoublonnées), met la miniature dans `ThumbStore` et les autres via Coil, puis marque
  l'article — une image manquante le laisse en attente (elle sera reprise ; marquage par article,
  pas par URL). **Un article passé en lu sort de la passe** (`unread = 1` dans les quatre
  requêtes, relevé des miniatures perdues compris) : ses images ne sont plus retéléchargées en
  arrière-plan, elles arrivent à l'ouverture (`thumbModel` → réseau). Il revient dans la file
  s'il est rouvert (non lu), et `imageCached` peut donc rester à 0 pour un article lu sans que
  rien ne bloque. **L'ordre de la file est la priorité** (`pendingImageWork`) : articles les plus
  récents d'abord (ordre de la requête), miniature puis images du corps de chacun, les
  miniatures perdues en dernier — deux tas (toutes les miniatures, puis tous les corps)
  reléguaient les images du dernier article derrière celles de la veille, alors que six
  téléchargements seulement tournent à la fois. Appelé en fin de `syncDown` (`withThumbs = true`)
  et de `backfill` : **toute** sync (bouton, lancement, worker, connexion de compte) récupère les
  images.
  **La bibliothèque est lue par pages** (`IMAGE_PAGE`, 200 articles) suivant un curseur
  `(published, id)` : la passe ne tient jamais toutes les lignes à `imageCached = 0` ni toutes
  leurs URL en mémoire — la première synchro d'un compte chargé (20 000 articles) montait à des
  dizaines de Mo avant le premier téléchargement. Une page traitée ne revient pas, même si une de
  ses images a échoué (reprise à la passe suivante, sans bloquer les plus anciennes) ; une URL
  partagée par deux articles est redemandée, mais la seconde réponse vient du fichier local ou du
  cache disque. Les téléchargements partent par paquets (`IMAGE_BATCH`, 200) : le `Semaphore(6)`
  borne le réseau, pas la mémoire.
  **Le compteur « n/total » compte les articles traités** (`pendingImageCount`), échecs compris :
  en ne comptant que les réussites, il se figeait sur « 42/78 » pendant que le reste épuisait son
  délai — la synchronisation semblait bloquée alors qu'elle avançait (constaté sur téléphone ; sur
  l'émulateur : compteur arrêté à 31/65 au lieu de 65/65, 34 images en échec). À l'intérieur d'une
  page, il avance au rythme des téléchargements, mis à l'échelle des articles.
- **Un échec d'image ne fait pas échouer la synchronisation.** `ImagePass.sync` relève les images
  qu'un article garde manquantes (timeout, 404…) dans `failures`, une entrée par URL
  (`FailedImage` : flux, titre d'article, adresse), exposé par `PressRepository.imageFailures` ;
  le pipeline, l'ajout d'un flux et `initialSync` passent par `syncImagesSafely`, qui rend la même
  chose (erreur inattendue journalisée, `ImagePass.interrupted` / `PressRepository.imagesInterrupted`)
  — une erreur de la passe images ne doit jamais faire échouer la connexion du compte.
  `LAST_SYNC_AT` avance dès que les articles et le reste sont passés, et `imageFailureNote` ajoute
  au message final « Images non récupérées : 3 images » (le **nombre** seulement) ; le bandeau
  propose alors « Voir le détail », qui ouvre `ImageFailuresDialog` (flux, article, cause et URL
  de chaque image — la liste défile avec son indicateur, une adresse touchée est copiée et la
  modale le confirme sur place, étant une fenêtre à part où le toast de l'application ne se
  verrait pas) ; le bandeau reste alors 5 s à l'écran (12 s pour une session expirée, 4 s sinon).
  Un téléchargement interrompu, lui, n'a pas de détail : « Images non récupérées
  (téléchargement interrompu) ». La projection `articlesPendingImages` porte
  `feedId`/`feedTitle`/`title` pour nommer chaque image.

- **Délai réseau des images : connexion et lecture 5 s, durée totale 20 s** dans `ThumbStore`
  comme dans le client OkHttp posé sur Coil (`PressIAApp`) : une image qui ne répond pas est
  coupée vite, une image qui répond mais descend lentement (5 Mo à six de front) a 20 s en tout,
  et aucun des deux ne retient la passe. **Plafond de taille : 10 Mo** (`MAX_SOURCE_BYTES`) sur les deux chemins —
  `CappedInputStream` pour les miniatures, `imageCapInterceptor` pour Coil (le `Content-Length` manque
  souvent, il compte les octets lus) : les CDN servent des originales de 30 Mo, qui allaient
  jusqu'au délai et s'annonçaient « délai dépassé » au lieu de « image trop lourde ».

- **Une miniature n'est jamais lue en entier en mémoire** : `ThumbStore.fetch` lit le corps en flux,
  mesure l'image sur son en-tête (`mark`/`reset` sur un `BufferedInputStream`, fenêtre de 1 Mo), puis
  la décode **sous-échantillonnée** (`BitmapFactory.decodeStream` + `inSampleSize`). L'ancienne
  version chargeait jusqu'à 10 Mo d'octets avant de décoder — six à la fois, plus le bitmap de
  chacun. Si `BitmapFactory` avale l'exception d'E/S (il rend alors `null`), le drapeau du flux
  plafonné rétablit le vrai motif (« image trop lourde »).

- **Les SVG sont pris en charge** (logos de flux, illustrations) : `coil-svg` + `AndroidSVG`
  (dépendances), `SvgDecoder` enregistré dans le `ImageLoader` de `PressIAApp` pour le corps et
  les favicons, et `ThumbStore` rasterise lui-même (`isSvgImage` détecte « <svg » dans les
  premiers octets, `decodeSvg` rend le gabarit via `renderToCanvas`). Sans cela `BitmapFactory`
  rendait `null` et la miniature restait éternellement « image illisible ».
- **Ne jamais** relancer une passe depuis `ReadLaterService.sync()` : le pipeline en lance déjà une
  en parallèle (`supervisorScope`), et deux passes simultanées lisaient la même liste d'articles et
  téléchargeaient deux fois les mêmes images (constaté : 26 images sur 32 demandées deux fois).
- **La vignette ne se perd pas au retour du serveur.** `upsertArticles` remplace la ligne entière :
  l'`imageUrl` de l'article entrant **écrase** celui qui était en base. Or Feedly ne renvoie son
  champ « visual » que sur les entrées **récentes** : une entrée rejouée sans image effaçait celle
  déjà affichée, et la vignette disparaissait de la liste à chaque synchronisation.
  `mergeIncomingArticle` conserve donc l'`imageUrl` connu quand l'article entrant n'en porte pas
  (`ArticleFlags.imageUrl` le relit — `flagsOf` le ramène dans la requête).
  - Corollaire : `imageCached` ne vaut pas preuve que le fichier existe. La passe compare donc
    les fichiers au disque (`cachedThumbUrls`) et **retélécharge** les vignettes disparues (purge,
    cache vidé à la main, synchro interrompue) — sans cela la vignette ne revenait jamais, l'article
    étant « déjà téléchargé ».
  - `gcThumbs()` supprime les fichiers dont plus aucun article ne porte l'URL : une `imageUrl`
    perdue rendait donc la vignette orpheline — c'est pour cela que la perte de l'`imageUrl` était
    si grave. Il tourne **une seule fois par synchro** (`syncDown`, à côté de `pruneArticles`) — un
    fichier orphelin naît d'une URL remplacée, d'une passe interrompue ou d'une suppression hors
    des chemins qui purgent eux-mêmes, et sans cette passe il attendait le prochain dépassement de
    quota — plus aux endroits qui suppriment des articles (désabonnement d'un compte,
    `deleteLocalFeed`, `clearCache`). **`pruneArticles` ne l'appelle plus** : il le faisait quand il
    coupait, et la fin de `syncDown` le refaisait aussitôt — deux listings de dossier de suite. La
    fin de `syncDown` est décomposée dans le log (`syncDown fin: rejeux=Nms taille=Nms
    orphelins=Nms miniatures=Nms`) : c'est `miniatures` qui pesait, et **dans `gcThumbs`, ce n'est
    pas la requête** (`allThumbUrls`, 46 ms) **ni le listing du dossier** (53 ms) mais le calcul
    des noms : `thumbFileName` formatait chaque octet de l'empreinte (`"%02x".format`, 0,9 ms par
    URL sur l'émulateur, 6 368 noms = 2,8 s), et `thumbFileNames` calculait l'empreinte **deux
    fois** par adresse. `ThumbStore.sha1Hex` écrit l'hexadécimal par table de caractères — même nom
    à la lettre près (les vignettes déjà téléchargées sont retrouvées, test « nom de miniature
    stable par url ») — et `MessageDigest` est **réutilisé par fil** (ThreadLocal, `digest()` remet
    l'instance à zéro) au lieu d'être recréé à chaque nom : 2,8 s → 0,3 s → 40 ms mesurés sur
    6 368 noms. Ne pas revenir à `String.format` par octet ni à `getInstance` par appel.
    Coût : un listing de dossier et une requête.
- `clearCache()` / `clearImages()` effacent les fichiers **et** remettent `imageCached` à 0 : la
  prochaine sync, quelle qu'elle soit, récupère tout. Ils purgent aussi les HTML extraits via
  Readability (`content = summary`, `fullFetched = 0`) : les articles sont conservés avec leur
  extrait RSS, la prochaine ouverture complète ré-extrait.
- Listes : les 3 `AsyncImage` d'`ArticleRow` passent par `thumbModel()` (fichier local si présent,
  sinon URL paresseuse au scroll — aucun préchargement de liste). **L'écran article aussi**
  (bannière et images du corps), par le même `thumbModel()`. Une URL déjà téléchargée à la synchro
  ne repart donc pas sur le réseau : fichier `ThumbStore` pour `imageUrl` — et pour la première
  image du corps de tout flux sans `enclosure`/`media:*`, puisque `LocalRssFetcher` prend alors la
  première `<img>` de la description (la miniature **est** la première image de l'article) —, cache
  disque Coil pour les autres. Vérifié en direct : une requête par image à la synchro, **zéro** à
  l'ouverture. La visionneuse (appui) affiche la **copie locale** (hors ligne) ; un bouton
  « voir l'image d'origine », présent seulement en plein écran, charge l'original à la demande et
  revient à la copie en cas d'échec.
- `isSameImage` compare les noms de fichier **après nettoyage des variantes CDN**
  (`…-1024x495.webp`, `…__800_800__overflow.jpg`) : sans ça la vignette du flux (`imageUrl`)
  s'affichait en plus de la même image déjà présente dans le contenu (Les Numériques, Next).
- **Un article supprimé emporte ses images.** Le cache disque de Coil ne s'interroge pas : les
  URLs doivent être relevées **avant** la suppression des lignes (`imagesOf`, qui lit le HTML
  par paquets sous la fenêtre de curseur). C'est le cas pour la rétention
  (`pruneArticles`, qui **rend** la liste et ne purge pas lui-même), les orphelins
  (`orphanArticleIds` + `deleteUnsavedOrphanArticles`), un désabonnement côté serveur, une
  suppression de flux ou de compte. `gcThumbs` rend désormais les URLs encore réclamées : la
  purge Coil s'en sert pour épargner une miniature toujours affichée ailleurs. Le texte et le
  HTML de l'article, eux, sont la ligne elle-même — ils partent avec elle (le fichier SQLite
  garde les pages libérées jusqu'au prochain `VACUUM`, réservé aux suppressions de masse).
  Limite assumée : une image du corps encore affichée par un autre article est purgée puis
  retéléchargée (voir le `shortcut:` de `purgeImages`).

## Données et cache

### Room, migrations et cohérence

- Pas de migration Room à écrire pour une simple requête DAO ou colonne déjà existante ;
  `exportSchema = false`, version DB actuelle : 12 (provenance du « Read later », `MIGRATION_8_9` ;
  index de la file et d'`imageUrl`, `MIGRATION_9_10` ; index FTS de recherche `MIGRATION_10_11` ;
  surbrillance des règles `MIGRATION_11_12`).
- **Un ajout d'`Index` sur une entité exige une migration** (Room compare le schéma et son
  empreinte à l'ouverture : sans `MIGRATION_6_7`, l'app plantait sur une base v6 existante) :
  `CREATE INDEX IF NOT EXISTS` sur les trois index des stats (`articles.readAt`,
  `reading_events.articleId`, `reading_events.openedAt`). « Passés en lu sans ouvrir » cherche un
  évènement par article lu : sans l'index sur `articleId`, la sous-requête balayait toute la table
  d'évènements une fois par article. `MIGRATION_9_10` ajoute de même l'index `sync_queue`
  (`createdAt`, `kind` : toutes les lectures de la file filtrent ou trient dessus) et
  `articles.imageUrl` (le `DISTINCT imageUrl` du nettoyage des miniatures relisait sinon toute la
  table, colonne `content` comprise).
- **Les remplacements d'un compte sont atomiques** : `replaceCategories` (effacement, réinsertion,
  restauration des affectations de dossiers et des rangs) et le couple
  `clearSubscriptionsOf` + `upsertSubscriptions` passent par `db.withTransaction`. Hors
  transaction, un processus tué entre les deux laissait les flux détachés de leurs dossiers
  (ON DELETE SET NULL) ou le compte sans abonnements. En fin de `syncDown`, à côté de
  `pruneArticles()`, `deleteUnsavedOrphanArticles()` retire les articles sans flux — **sans**
  les favoris ni le « Read later » (le tableau d'un compte contient des articles de flux qu'on
  ne suit pas ; `deleteOrphanArticles`, lui, les emporte et ne sert qu'à la déconnexion).
- **Les colonnes lourdes se lisent par paquets dimensionnés par leur taille**, pas par un
  nombre fixe : `chunkByHtmlSize` (PressRepository) découpe selon
  `LENGTH(content)+LENGTH(summary)` pour la passe images (`articlesPendingImages` porte
  `htmlSize`), la suppression d'un flux (`articleHtmlSizesOfFeed`) et la préservation Readability
  (`flagsOf` ne lit plus `content` ; `extractedContentOf` le relit par 3). Un paquet fixe de 200
  ou 500 corps de 300 Ko dépassait la fenêtre de curseur (~2 Mo) et faisait échouer la requête.
  L'écran Doublons demande une projection (`DuplicateRow`) sans `content`/`summary` ; les listes
  d'identifiants envoyées en `IN` sont découpées par 500 (`existingIds`, `setLaterProvider`,
  `markLaterSaved`/`unmarkLaterSaved`, `dequeueAll`, restauration des favoris/lus) — au-delà,
  SQLite refuse la requête sur les anciens Android.
- **Journalisation** : l'intercepteur OkHttp de Feedly n'existe qu'en `BuildConfig.DEBUG` (en
  release il écrivait les URLs complètes, `streamId=user/<uid>/…`), et l'échange PKCE de Feedly
  ne journalise plus le corps d'une réponse sans jeton reconnu (c'était le jeton lui-même sur
  200 caractères).

### Plafonds et fenêtres de curseur

- **Un HTML d'article est plafonné à l'écriture** (`MAX_ARTICLE_HTML`, 300 000 caractères) :
  corps du flux dans `storeArticles`, extraction dans `ensureFull` (`capArticleHtml`). Android lit
  SQLite par fenêtre de curseur (~2 Mo) : une **seule** ligne plus grosse rend la requête
  illisible — constaté en release sur la liste des articles, « Couldn't read row 54, col 0 from
  CursorWindow », l'application se fermait. `MIGRATION_7_8` coupe une fois les corps déjà en base
  (et remet `fullFetched = 0`, l'article sera ré-extrait à l'ouverture).
  - **Le plafond d'une ligne ne borne pas une page** : 200 articles à 300 000 caractères
    remplissent la fenêtre, et la ligne qui ne tient plus était illisible — `Couldn't read row
    54, col 0` sur téléphone, `Row too big to fit into CursorWindow` avec une seule ligne de 3 Mo
    (reproduit en l'écrivant en base). Les requêtes de **liste** (`streamFlow`,
    `streamFlowSticky`, `search`) ne lisent donc plus les deux HTML : elles projettent
    `ARTICLE_LIST_COLUMNS` (`'' AS summary, '' AS content`, `PressDatabase.kt`). Une liste ne les
    affichait jamais — l'écran article relit sa ligne par identifiant (`repo.article(id)`), y
    compris pour `ensureFull`, qui prend un `id`. Ne pas revenir à `SELECT *` sur ces requêtes :
    c'est un plantage à la première page lourde.
- **« Durée d'historique hors favoris » est une borne de rétention**, pas seulement la fenêtre
  remontée à la synchronisation : `pruneArticles()` (fin de `syncDown`, ancien `trimToMax`)
  supprime à chaque passe les articles plus vieux que la fenêtre, selon la règle pure
  `beyondHistory` (favoris, « Read later » et dates inconnues exceptés), que
  `dao.expiredArticleIds` reprend en SQL. Avant, `withinHistory` exemptait les articles déjà
  connus : un article en base survivait indéfiniment à la fenêtre et ne partait qu'au quota par
  flux. Le quota (`MAX_ITEMS`) reste le second garde-fou.
- **L'écran article ne lit plus d'articles pour son balayage** : `PressVM.scanIds`
  (`dao.streamIds` → `SELECT id …`) donne les voisins. `SELECT *` chargeait 2000 articles complets,
  HTML compris, à chaque rafraîchissement, pour n'en garder que les identifiants. **Chaque écran à
  liste propre fournit la sienne** (`PressVM.openArticleWith` ; `MainActivity.openArticle` la range
  dans le `savedStateHandle` de l'entrée « article », donc elle survit à un détour et ne sert pas
  à l'article suivant) : Favoris, Recherche (ses résultats) et Doublons (les groupes affichés, à
  plat) — sans
  elle, un article absent du périmètre du flux n'avait aucun voisin et le geste revenait en arrière
  au lieu de passer au suivant. Côté écran article, la liste est
  `remember` **sans clé** : le balayage change d'article sans changer d'écran, une liste
  re-dérivée par article repartirait du périmètre du flux au premier swipe.
  `scanIds` ne porte que `KEEP_MAX` (400) identifiants : en approchant du bout, l'écran demande la
  suite (`PressVM.moreScanIds`, 400 de plus, toujours des identifiants seuls), aussi loin que le
  périmètre va — sinon le geste annonçait « pas d'article plus ancien » alors que la liste en
  affichait d'autres. Une liste fournie par l'écran appelant n'est jamais prolongée.
  **La liste, elle, est paginée** (`STREAM_PAGE` = 200, `PressVM.loadMoreStream` appelé par
  `ArticleList.onEndReached` sur le flux principal comme sur les Favoris) : plus de plafond à
  2000 articles chargés d'un coup. `loadMoreStream` ne grandit que si les lignes arrivées égalent
  la page demandée — un appel tardif (avant que la page n'arrive) est ignoré, et une page
  incomplète veut dire « fin du périmètre ». `switchScope`, le filtre non-lus et le jeu de
  favoris remettent la pagination à zéro.

### Readability

- Readability : `content` porte **soit** la version du flux, **soit** l'extraction — `fullFetched`
  dit laquelle. La requête est neutre : navigateur mobile en `User-Agent`, `Accept` et
  `Accept-Language`, **pas de `Referer`** (un `https://www.google.com/` traînait depuis le
  premier commit, sans motif — un référent menteur n'aide aucun site et peut en faire refuser
  d'autres). Couper le mode (icône, pastille, double-tap) doit **réécrire** `content` avec la
  version du flux et remettre `fullFetched` à 0 : sans cette écriture la copie Readability restait
  en base et l'article rouvert reprenait la version extraite. Avant d'écraser `content` par une
  extraction, `saveExtractedContent` recopie le HTML du flux dans `summary` quand il est plus riche
  que l'extrait RSS (flux « complets » : Next) — c'est ce que « Revenir à l'extrait RSS » retrouve,
  sinon l'article revenait tronqué au petit extrait. **La resynchronisation préserve
  l'extraction** : `mergeIncomingArticle` reporte `fullFetched` et reprend `content` de la base
  quand l'article était complet (le `summary` du flux suit, lui, ce que dit le serveur). Sans cela
  chaque passe rendait le petit extrait du flux et l'extraction était à refaire à l'ouverture.
- **L'extraction analyse la page une fois** : `fetchFullResult` construit un seul `Document`
  (blocage, corps, texte) au lieu de reparséer trois fois des pages de plusieurs Mo, et le repli
  générique compte les `<p>`/`<a>` en un parcours (accumulés sur leurs ancêtres) au lieu de
  réinterroger le sous-arbre de chaque `div` — O(n²) sur une page longue.
- **Un échec d'extraction ne remplace plus le texte.** `ensureFull` rend un `FullFetch(html,
  outcome)` (`FullOutcome.OK / BLOCKED / FAILED`) : l'écran n'affiche `html` que sur `OK`, sinon
  il revient à `feedHtml(a)` — la version du flux, jamais le petit `summary` seul — et montre une
  carte qui distingue « site protégé » (anti-robot, abonnement, page JavaScript) de « site
  injoignable ou page illisible ». En ouverture automatique (épingle Readability), l'échec
  relâche l'épingle (`readabilityOn = false`). Côté base, `BLOCKED` ne purge une extraction
  vérolée **que si** `a.fullFetched` : purger un contenu de flux (Next) lui faisait perdre son
  corps au profit du petit extrait.
- **Les seuils « trop court » sont bas et regardent la page** : un corps extrait de moins de
  `MIN_ARTICLE_CHARS` (120) sur une page de plus de 2 000 caractères est un blocage ; `isBlockedPage`
  épargne un article court qui a des paragraphes (≥ 4 `<p>` et 500 caractères), sinon un article de
  2 500 caractères parlant de Cloudflare ou d'un captcha était déclaré « site protégé ». Un extrait
  court (≥ 120) reste `isUsableFull` : plus de re-téléchargement à chaque ouverture.
- `Readability.CONTENT_SELECTORS` porte `#next-single-post` : sur Next le corps est là, alors
  que le conteneur `article` embarque les commentaires (37 810 car. extraits contre 4 811 de vrai
  corps).
- **Le repli générique écarte les blocs qui sont des listes de liens** (`linkDensity` > 0,5 : plus
  de la moitié du texte en `<a>`). Une colonne « derniers articles » a beaucoup de `<p>` courts
  (des titres) et gagnait le comptage `p*20 + texte/100` : sur MacGeneration, l'extraction du
  sondage AirPods était la liste des titres voisins, pas l'article. Le calcul garde un **repli**
  (meilleur candidat sans ce filtre) pour un article fait surtout de liens.
- **Un `<article>` qui porte l'essentiel du texte est préféré à son conteneur** : quand `main`
  englobe l'article et sa colonne latérale, il gagne au score et l'extraction se terminait par les
  « derniers articles ». Le choix se fait sur **tout le document** : un `<article>` qui pèse au
  moins la moitié du texte du gagnant (et reste sous 0,5 de densité de liens) est le corps — même
  quand le gagnant est un bloc sans rapport avec lui. C'est ce qui écarte le volet de connexion
  masqué de p-nintendo (10 `<p>` courts, 885 car.) qui battait l'article (2 423 car.).
  Vérifié sur les deux articles MacGeneration : le sondage (1756 car.) et la dépêche Nvidia
  (3706 car.), sans la colonne.
- **Premier message d'un fil de forum** (`FIRST_POST_SELECTORS` : Invision `div.post[id^=post-]`,
  XenForo `article.message`, phpBB `div.postbody`, Discourse `.cooked`) : le sujet **est** le
  premier message, les réponses qui suivent sont des commentaires. Elles sont souvent plus
  longues et gagnaient le score générique — « News fr » (logic-sunrise) affichait une réponse.
- **Le corps peut être en `<div>` nus, sans un seul `<p>`** (BBCode d'Invision, `<div>texte<br>`
  de p-nintendo) : le rendu de l'écran ne garde que les blocs (`p`, `li`, médias…) et perdrait ce
  texte. `paragraphsFromInline` (dans `cleaned`) regroupe les nœuds en ligne en paragraphes, à
  leur place ; les blocs et leurs enfants ne bougent pas.
- Les sous-blocs de bruit **internes** au corps (commentaires, partage, encart) sont retirés
  avant le rendu : le `<article>` de p-nintendo englobe la section des commentaires, qui suivait
  l'article.

### États locaux et fusion

- **`readAt` (date du passage en lu) survit à la resynchronisation** : les services ne le
  transportent pas, donc `mergeIncomingArticle` reprend celui de la base tant que l'article reste
  lu (`incoming.readAt ?: prev.readAt`), et le vide si l'article est rouvert. Sans cela chaque
  synchro effaçait ces dates et « passés en lu sans ouvrir » retombait à zéro.
- Source d'un article : `articles.feedTitle` (migration 5→6) fige le titre du flux **au moment de
  l'enregistrement**. Les listes lisaient la source dans `subscriptions` ; la ligne disparaissant
  au désabonnement, les favoris d'un flux supprimé perdaient leur provenance. `storeArticles` le
  remplit depuis l'abonnement, `Providers` depuis `origin.title` de l'entrée (couvre le tableau
  « Read later » d'un flux non abonné), `mergeIncomingArticle` le conserve si l'entrée n'en porte
  pas, `ArticleRow` et l'écran Doublons retombent dessus (et `FeedAvatar` sur l'initiale).
  `setFeedTitle` (flux local qui annonce son nom) met aussi à jour les articles du flux.
- **Un dossier vide n'affiche rien, et n'a pas de « tout le compte ».** Les requêtes de liste
  prennent `catEmpty = 1` pour « aucun dossier demandé » : `PressRepository.catScope` ne le pose
  que si `catId == null`, et rend une liste impossible (`listOf("\u0000")`, un identifiant qu'aucune
  URL ni aucun compte ne peut porter) pour un dossier sans flux.
  Avant, les deux cas se confondaient : un dossier vide affichait tous les articles de
  l'application, et « tout marquer lu » y marquait tout le compte (`PressVM.markAllRead` sort
  désormais sans rien faire).
- Articles « collants » de la session (`PressVM.keepIds`) : bornés à `KEEP_MAX` (400, les plus
  récents gardés). La requête les lie un par un (`id IN (:keepIds)`), une session en accumulait
  des milliers.

### Suppressions et VACUUM

- `deleteLocalFeed` = articles **puis** abonnement (dans une transaction : une coupure laissait des
  articles sans flux), miniatures orphelines (`gcThumbs`) + images pleine taille du cache
  Coil (`articleHtmlSizesOfFeed` puis `mediaOfIds` par paquets → `htmlImageUrls` →
  `purgeImages`) +
  `vacuum()`, puis réécriture de la copie automatique (un flux supprimé ne doit pas revenir au
  prochain lancement). Les **traces de lecture restent** (voir la note « statistiques » ci-dessous).
  `gcThumbs` ne couvre que `filesDir/thumbs` ; une image encore réclamée par un autre flux reste en
  cache, et le nettoyage du cache Coil se voit dans le log (`images purgées : n/m`).
- Suppression de masse (compte, flux, remise à zéro des stats) ⇒ `vacuum()` : `VACUUM` puis
  `PRAGMA wal_checkpoint(TRUNCATE)`. Sans le second, le `VACUUM` réécrit la base dans le WAL, le
  fichier principal garde sa taille, le WAL gonfle et « Cache utilisé » **monte** après une
  suppression (mesuré : 1,8 Mo → 120 Ko avec le point de contrôle, contre 1,8 Mo → 1,9 Mo sans).
  « articles » dans le détail du cache = les fichiers `pressia.db*` (db + WAL + shm), c'est pourquoi
  la taille ne redescend pas toute seule quand les articles partent.

### Statistiques

- Statistiques = registre conservé : les traces `reading_events`/`extract_events` **ne partent
  plus** avec un flux ni avec un compte (`deleteAccount`, désabonnement en synchro,
  `deleteLocalFeed`) — les effacer remettait les stats à zéro dès qu'on supprimait un compte. Leurs
  lectures s'affichent alors sous le libellé `DELETED_FEED_LABEL` (« Flux supprimé »), faute de
  titre en base. La remise à zéro est **manuelle** (bouton + confirmation sur l'écran Stats →
  `resetStats`) et pose `Prefs.STATS_SINCE`, borne basse appliquée par `statsLowerBound` : elle est
  indispensable au compteur « passés en lu sans ouvrir », déduit de `articles.readAt` (un état
  d'article que la remise à zéro ne touche pas).
- **Le temps de lecture ne compte que l'application au premier plan** (`ArticleScreen.kt` ;
  écrit par `logReading`). Le chronomètre s'arrête sur `ON_STOP` — ouvrir
  Chrome (onglet intégré, partage, lien), éteindre l'écran, passer à une autre application — et
  **reprend** sur `ON_RESUME` ; sans cela le temps d'un article lu avec des allers-retours dans le
  navigateur était compté en entier, y compris les nuits d'écran éteint. Chaque arrêt écrit le
  total de la visite sous la **même ouverture** (`openedAt`, l'heure d'arrivée sur l'article ;
  `dao.updateReading` puis insertion si la ligne n'existe pas) : un aller-retour reste **une**
  lecture, sinon le nombre d'ouvertures des stats doublerait. Le corollaire est voulu : un article
  rouvert plus tard est une nouvelle visite, donc une seconde lecture. Une **rotation** ne crée
  pas une seconde visite : `openedAt` et le temps déjà compté sont `rememberSaveable`, et
  `updateReading` écrit `MAX(durationSec, :secs)` (le total restauré pouvait être plus ancien que
  la ligne déjà écrite et la raccourcir). Vérifié à l'écran (15 s d'arrière-plan exclues, 15 s en
  Chrome exclues, une seule ligne mise à jour).

### Sauvegarde et restauration

- **Sauvegarde Google : les jetons partent, le contenu des articles non.** `allowBackup="true"`
  avec `dataExtractionRules` (`res/xml/backup_rules.xml`, Android 12+ et transfert
  téléphone-à-téléphone) et `fullBackupContent` (`res/xml/backup_content.xml`, Android 11-) :
  `files/datastore` (comptes, jetons, réglages), `files/sauvegarde-auto.json` et le profil WebView
  sont sauvegardés ; `databases/pressia.db*` (la base porte le HTML des articles) et
  `files/thumbs/` sont exclus. Ce n'est pas du zèle : le quota est de **25 Mo par application**, et
  un dépassement fait sauter la sauvegarde **entière**, jetons compris. Les miniatures pèsent
  100 Mo et plus sur une base nourrie, la base plusieurs Mo ; le fichier de métadonnées, quelques
  kilo-octets. Les règles ne savent pas exclure une colonne : exclure le HTML, c'est exclure la base.
- **La copie automatique (`data/AutoBackup.kt`) est ce qui remplace la base dans la sauvegarde.**
  `writeAutoBackup()` exporte `Sections.ACCOUNTS` + `Sections.READ` + `Sections.RULES` — dossiers et flux **locaux
  seulement** (`exportJson(..., localFeedsOnly = true)` ; un flux de compte y perdrait son dossier,
  les dossiers des comptes n'étant pas exportés), étoiles PressIA, lus des flux locaux, jamais le
  contenu — vers `files/sauvegarde-auto.json`, en
  écriture atomique (temporaire + renommage). Elle est **réécrite au passage en arrière-plan et à la
  fin de chaque synchro** : la sauvegarde Google tourne elle aussi écran éteint, elle trouve donc
  toujours une copie à jour. Depuis la 1.27, les lus de `Sections.READ` sont **bornés à la
  « Durée d'historique hors favoris »** (`historyCutoffMs` ; les favoris ne sont jamais bornés :
  voir `readStatesWithinHistory`), le JSON est **compact** (`pretty = false`) et la copie n'est
  **pas réécrite** si rien n'a changé (`autoBackupSignature`, dans
  `no_backup/sauvegarde-auto.json.somme`, jamais sauvegardé). L'empreinte est calculée **avant**
  l'export : nombre et longueur des favoris et des lus locaux, `readAt` maximal, abonnements et
  dossiers locaux hachés en entier (ils sont peu nombreux), règles et miroir de compte. Sérialiser
  d'abord pour comparer ensuite refaisait tout le travail à chaque passage en arrière-plan ; hacher
  le fichier entier ne marchait pas (`generatedAt` change à chaque export). Limite assumée
  (`shortcut:` dans `AutoBackup.kt`) : deux états de même nombre et même longueur d'identifiants,
  au même `readAt` maximal, ne sont pas distingués — la copie est réécrite au changement suivant.
  Sans ces gardes, un parc de flux locaux faisait
  grossir la copie vers le quota Google de 25 Mo, dont le dépassement fait échouer la sauvegarde
  entière. `restoreAutoBackupIfEmpty()` la réimporte **au début de
  `syncOnLaunch`, avant le test de fraîcheur**, et seulement si **la base est vide**
  (`autoBackupWorthRestoring` : aucun abonnement et aucun favori). Le garde précédent — « aucun
  flux local » — laissait passer une bibliothèque d'un seul compte (Feedly) sans favori :
  réimportée à chaque lancement, elle détachait tous les flux de leurs dossiers (le fichier ne
  porte que les dossiers locaux) et remettait `LAST_SYNC_AT` à zéro, donc « Jamais synchronisé »
  jusqu'à la synchro suivante. Trois autres pièges, tous
  constatés en simulation (base supprimée, fichier conservé) :
  - `LAST_SYNC_AT` **est restauré par Google** (il vit dans DataStore) : sans le remettre à zéro,
    la première synchro est jugée « récente » et sautée — écran vide, et les lus/favoris attendent
    une passe qui ne vient pas. `RECONCILE_*`, `READLATER_HASHES` et le journal sont remis à zéro
    pour la même raison (calculés sur la base qui n'est pas revenue, ils feraient sauter la
    réconciliation et l'import du « Read later »), en passant par leurs verrous :
    `clearReconcileCaches()`, `clearReadLaterHashes()` et `clearSyncLog()`, jamais par un
    `prefs.set` brut.
  - **Ne pas réécrire la copie juste après l'import** : les articles ne sont pas revenus, écrire
    l'état de la base effacerait les lus/favoris encore en file. Elle est réécrite à la fin de la
    synchro, quand `RESTORED_STARRED` / `RESTORED_READ` ont été rejoués (limite assumée : un
    article sorti du flux entre-temps perd son état).
  - `markStarred` et `existingIds` sont **découpés par paquets de 500** dans la restauration : un
    gros jeu de favoris dépasse la limite de variables SQLite des anciens Android (~999).
- **La sauvegarde de l'application (écran Sauvegarde/Restauration, `Backup.kt`) reste le chemin
  complet** : elle exporte par sections (règles, préférences, stats, comptes, favoris et lus) vers
  un fichier choisi par l'utilisateur, jetons exclus tant qu'il ne coche pas la case. La copie
  automatique ci-dessus n'en est qu'un sous-ensemble silencieux, pour la sauvegarde Google.
  Les règles forment leur propre section (`Sections.RULES`, tableau d'objets) : l'export des
  options **saute** la clé `rules` (sinon le choix serait décoratif), et l'import les fusionne par
  identifiant avec celles en place.
  Le fichier porte `backupVersion` (`BACKUP_VERSION`), et **l'import le vérifie**
  (`checkBackupFormat`) : un format plus récent est refusé, sinon une version ancienne de
  l'application restaurerait en silence et en moins (sections et réglages inconnus ignorés).
  Le message nomme les deux versions en présence (`appVersionName` du fichier, `VERSION_NAME`
  courante). Un fichier sans champ vaut la version 1. Le numéro ne s'incrémente que pour un
  changement **incompatible** — tant que le format ne fait que s'ajouter, l'ancien import lit le
  reste.
  L'import **lit le fichier choisi sous plafond** (`MAX_BACKUP_BYTES`, 20 Mo) et **hors du fil
  principal** : un mauvais fichier (vidéo renommée, export d'une autre application) ne remplit plus
  la mémoire ni ne ferme l'application.
  **L'import lit et vérifie le fichier avant de proposer un choix** (`BackupScreen`, `PendingImport`) :
  la fenêtre ne liste que les sections **présentes dans le fichier** (`backupSectionsIn`, qui compte
  les règles restées dans « options » d'un ancien fichier), avec sa version et sa date
  (`importSummary`), et dit si les jetons y sont ou non. La case « Inclure les jetons » de l'import a
  disparu : c'est le champ `tokens` du fichier qui décide. `checkBackupFormat` exige aussi
  `app == "PressIA"` (un JSON étranger n'est pas importé « à zéro »). Un import **ne vide pas** le
  journal de synchronisation (`PREFS.SYNC_LOG` est dans `NON_EXPORTED_PREFS`, et c'est
  `restoreAutoBackupIfEmpty` qui vide le journal venu de Google), et ne restaure `PROVIDER` (miroir
  dérivé, également dans `NON_EXPORTED_PREFS`) qu'avec les jetons ; `PressVM` ne purge par ailleurs la
  file montante que si `accountService.all()` est vide. Les stats sans `articleId` sont écartées ; le compte
  rendu ne compte que les états appliqués ou mis en attente ; un import interrompu le dit.
  L'export écrit en `"wt"` (un fichier plus court ne laisse plus la fin de l'ancien) et sous
  `withSyncLock`. `restoreAutoBackupIfEmpty` pose le marqueur `.ecrit` après une restauration
  réussie : une bibliothèque vidée ensuite ne ressuscite pas.
- **OPML (écran Sauvegarde/Restauration, `data/Opml.kt`)** : import et export des **flux locaux**
  seulement, dossiers compris. Les abonnements d'un compte appartiennent au service, qui sait déjà
  les exporter ; les réimporter ici créerait des flux locaux en double. `parseOpml` retient tout
  `outline` porteur d'un `xmlUrl` (`xmlurl` en minuscules dans de vieux exports), un outline sans
  adresse étant un dossier — et seul le **parent immédiat** compte, PressIA n'ayant qu'un niveau.
  L'import nettoie l'adresse (`sanitizeFeedUrl` + `isSupportedFeedUrl`), dédoublonne par
  `feedUrlKey` sur **tous** les abonnements — l'identifiant d'un abonnement de compte porte son URL
  (`feed/https://…`, la clé en sort identique), donc réimporter l'export d'un service connecté ne
  crée aucun doublon — puis crée les dossiers par `localMirror` et range par `moveFeedsToFolder`.
  L'import écrit **groupé** : les abonnements en un `upsertSubscriptions`, les rangements en un
  `moveFeeds` par dossier (un export de 500 flux faisait sinon un upsert puis deux balayages de
  table entière par flux, O(n²)). Le titre du fichier est gardé. `buildOpml` échappe les valeurs
  (`&` d'abord), et la lecture est plafonnée (`MAX_OPML_BYTES`, 2 Mo) ; le décodage passe par
  `LocalRssFetcher.decodeFeed` (BOM, puis prologue `<?xml encoding=…?>`, puis UTF-8) : un export
  ISO-8859-1 importe avec ses vrais noms au lieu de mojibake.
- **Rappel de sauvegarde, au plus une fois par mois** (`backupReminderDue`, `Backup.kt` ; modale
  « Pense à sauvegarder » de `MainActivity`, posée par `PressVM.maybeRemindBackup` au retour au
  premier plan) : il paraît quand des réglages ont changé depuis la **référence** (dernier export
  ou import ; à défaut l'état de la première ouverture), qu'il y a quelque chose à sauvegarder et
  que le dernier rappel date de plus d'un mois. **L'ancienneté d'une sauvegarde ne rappelle plus
  rien par elle-même**, et une application fraîchement installée n'est jamais rappelée : la
  première ouverture pose l'empreinte de référence sans rien afficher, et le rappel attend une
  modification réelle (au démarrage suivant). Trois clés propres à l'appareil, hors `ENTRIES` et
  dans `NON_EXPORTED_PREFS` : `BACKUP_CHECKPOINT` (date du dernier export ou import, 0 = jamais),
  `BACKUP_CHECKPOINT_HASH` (empreinte de référence des réglages) et `BACKUP_NUDGE_AT` (dernier
  rappel affiché, posé **à l'affichage** : fermer la fenêtre ne le fait pas revenir avant un
  mois). `LAST_BACKUP_AT` reste réservé aux exports — c'est la date affichée, qui ne doit pas
  annoncer une restauration. `markBackupPoint` (fin d'export, fin d'import) pose les deux premiers
  **après** l'écriture de `LAST_BACKUP_AT`/`LAST_BACKUP_META` : ils font partie des réglages
  comparés, les poser avant déclencherait un rappel pour un changement qu'on vient de faire.
  L'empreinte (`backupFingerprint`) est le SHA-256 d'une liste `clé=valeur` triée, restreinte aux
  noms de `ENTRIES` moins `SECRET_PREFS` et `EXPIRED_ACCOUNTS` : un jeton qui change ou une
  session expirée ne déclenchent rien.

## Interface

### Composants et gabarits

- **`PressVM` : une propriété assignée depuis `init` doit être déclarée avant lui.** Ce qui est
  appelé dans le bloc s'exécute **pendant** la construction : `viewModelScope` est
  `Dispatchers.Main.immediate`, et un corps qui ne suspend pas (DataStore répond sans suspendre
  quand ses préférences sont déjà chargées dans le processus, `MutableStateFlow` avec valeur)
  s'exécute dans la foulée. `unreadOnly`, déclaré bien plus bas, était ainsi affecté alors
  que son délégué `mutableStateOf` était encore nul : plantage au démarrage
  (`NullPointerException` dans `setUnreadOnly`). Deux garde-fous depuis : la propriété est
  déclarée avant `init`, et l'appel du démarrage passe par `launch(Dispatchers.Main)` — **sans**
  `.immediate`, donc planifié après le constructeur. Un plantage qui revient sur ce chemin vient
  d'un APK antérieur au correctif, pas du code : la trace mentionne alors
  `refreshUnreadOnly` → `setUnreadOnly`, enchaînement qui n'existe plus.

- Modifier une vue article = toucher `ArticleRow` dans `Components.kt`. Le `MetaLine` (source +
  étoile + heure) est partagé par les 4 vues ; lui donner un paramètre `modifier` plutôt que d'en
  dupliquer une variante.
- Marges extérieures : les vues compacte (6 dp), carte (6 dp) et magazine (4 dp) portent leur
  marge sur la ligne elle-même, la page article et les écrans secondaires à 8 dp. **La vue
  liste ne suit pas** : `ListItem` de Material3 1.4 n'expose plus de `contentPadding` (paramètre
  retiré de l'API, cf. `javap androidx.compose.material3.ListItemKt`), sa marge interne de 16 dp
  n'est donc pas réglable sans réécrire la ligne.
- **Barres de titre : 54 dp** (`expandedHeight = 54.dp` sur chaque `TopAppBar` — Material 3 en
  donne 64 par défaut). La barre d'état (54 dp chez ce gabarit) est ajoutée **au-dessus** par
  `windowInsetsPadding`, et le titre est centré dans la hauteur : l'espace entre la barre d'état et
  le haut du titre tombe à **~19 dp** (mesuré : 24 dp à 64, 14 dp à 44 — la relation est linéaire,
  ~0,5 dp d'espace par dp de barre). **Chaque nouvelle `TopAppBar` doit poser
  `expandedHeight = 54.dp`**, sinon elle reprend 64 dp et rouvre l'espace. La page article baisse
  aussi sa marge haute de 8 à 4 dp.

### Barres et vues

- **Actions de la barre du haut** : l'Accueil (`SubscriptionsScreen`) et « Tous les articles »
  (`StreamScaffold` sans périmètre) rangent « Actualiser », « Ajouter un flux » et « Nouveau
  dossier » dans un menu `⋮` (`IconButton` + `DropdownMenu`, `Icons.Filled.MoreVert`) ; la page d'un
  dossier ou d'un flux n'y met qu'« Actualiser ». L'œil lu/non-lu et le marquage groupé
  (`DoneAll`/`Undo`) restent des icônes. `AddFeedDialog` et `FolderNameDialog` sont `internal`
  (`SubscriptionsScreen.kt`) et servent aussi à `StreamScaffold` ; ne pas les dupliquer.
- **La barre de progression de synchro est une surimpression** (`MainActivity`, sous les bandes
  système) : un trait de 3 dp posé sur `statusBarsPadding()`, donc juste sous la barre d'état, elle
  ne déplace rien. Elle vivait avant dans le slot `topBar` de chaque écran, où elle poussait le titre
  vers le bas à chaque passe et se retrouvait **cachée sous la bande noire** de la barre d'état.
- **Les ascenseurs verticaux partagent un seul gabarit** : `ScrollBarWidth` (3 dp) et
  `ScrollBarInset` (1,5 dp du bord, `Components.kt`), utilisés par `ColumnPositionIndicator`,
  `Lazy*PositionIndicator` et les deux barres directes (article, journal). Ne pas remettre une
  largeur ni un retrait en dur : la barre de Stats était à 4 dp et se voyait plus épaisse. Les pages
  de texte qui défilent en reçoivent un (À propos, Sauvegarde et Doublons en 1.37 ; le journal et
  l'article ont leur barre directe).
- Vue compacte : le titre tient sur 2 lignes, **3** si « Titre sur 3 lignes (vue compacte) » est
  activé (`Prefs.COMPACT_THREE_LINES`, Réglages → Listes d'articles). Le réglage ne concerne que
  cette vue : liste et carte titrent déjà sur 3 lignes, magazine aussi. Le favicon y est à **20 dp**
  (repli d'initiale compris) dans une zone cliquable de 28 dp, sans image d'article à sa place.
- La position du rond lu/non-lu (`dotAtStart`) pilote aussi celle de l'étoile de swipe : les deux
  doivent rester du même côté, sinon l'information saute d'un bout à l'autre de la ligne au geste.
  Il ne vaut que pour la vue **magazine** : en liste, carte et compacte le bouton de raccourci
  reste au bord droit, même sur un article sans image (la place de l'image montre alors le
  favicon du flux — le déplacer à gauche retirait le bouton de droite).

### Navigation et retour

- Tiroir (`MainActivity`) : `gesturesEnabled = drawer.isOpen || when { current == "article" ->
  false; hierarchical -> current != "home"; else -> !(current == "stream" && !atHome) }`.
  Le balayage de bord est coupé là où le geste vers la droite a déjà un sens — article précédent
  sur l'écran article, montée d'un niveau sur l'Accueil et sur une liste de dossier ou de flux
  (`StreamScaffold` / `SubscriptionsScreen`, `onSwipeBack`) — mais **rétabli tiroir ouvert** :
  c'est ce qui permet de le refermer, le `onClose` du scrim Material étant conditionné par
  `gesturesEnabled` (sinon le clic hors du panneau ne fait rien).
- Navigation hiérarchique quand « Tous les articles » est la page d'accueil (`homeRoute ==
  "stream"`, `hierarchical` dans `MainActivity`) : racine (« Tous les articles », `stream` sans
  périmètre) → Accueil (`home`) → dossier/flux (`stream` avec périmètre). Le bouton retour et le
  balayage vers la droite remontent **d'un niveau** (`goHome()` : dossier/flux → Accueil, Accueil →
  racine) ; un article revient sur la liste du flux, comme avant. À la racine, le balayage ouvre le
  tiroir (comme sur les autres écrans d'accueil) : c'est `StreamScaffold.onSwipeBack` qui décide,
  selon `hierarchical && atRoot`. En mode « Accueil » classique, `goHome()` ramène tout à la page
  Accueil, qui est alors le dernier niveau.
- Règle générale du retour : **on remonte vers l'accueil configuré, on ne ferme qu'une fois
  dessus** (`atHome` = racine si `hierarchical`, sinon la page `home`). C'est ce qui rend le
  réglage « Page de démarrage » effectif immédiatement : changer l'accueil depuis Réglages ne
  déplace personne, mais le retour suivant depuis Réglages ramène à la dernière page de contenu
  (`backToLastContent`), puis la page courante n'étant plus l'accueil configuré, le retour suivant
  mène à la **nouvelle** page d'accueil, et c'est seulement là qu'un autre retour ferme
  l'application.
- **Retour depuis un écran utilitaire : la cible se lit dans la pile**, pas dans `lastContent`
  seul. `contentReturnTarget` (pur, testé) prend la première destination de **contenu** située
  sous l'écran courant dans `nav.currentBackStack.value` ; `lastContent` ne sert que de secours
  quand la pile n'en contient aucune. Lire `lastContent` seul rouvrait l'article : ouvert depuis
  Favoris puis quitté par le retour, il restait la « dernière page de contenu » et le retour
  suivant tentait d'y dépiler, échouait, puis le **recréait** (`nav.navigate`). Ouvrir Favoris
  depuis un article y ramène toujours : l'article est alors réellement sous l'utilitaire.
- **Chaque entrée de navigation « article » porte son propre article** (`ARTICLE_ID` rangé dans
  `entry.savedStateHandle`, relu par `getStateFlow`). Une valeur globale (`selectedArticleId`,
  supprimée) faisait afficher, en revenant sur un article antérieur après un détour par Favoris,
  celui qu'on venait d'ouvrir depuis Favoris : la destination restaurée était la bonne, mais
  l'identifiant relu ne l'était plus. Le balayage horizontal ne change pas d'entrée : il met à
  jour cet état via `ArticleScreen(onShowArticle = …)`, si bien que le retour rend l'article
  laissé sur place. L'identifiant n'entre **pas** dans la route (URL de flux local, identifiants
  d'entrée) : `nav.navigate("article")` puis
  `nav.currentBackStackEntry?.savedStateHandle?.set(ARTICLE_ID, id)`.
- **Un article ne se dépile qu'une fois par entrée** (drapeau `popped` autour de `onBack`) : deux
  retours dans la même image (molette très rapide sur l'émulateur, balayages en rafale) dépilaient
  l'article **puis** la liste sous lui, et un `NavHost` vide ne dessine rien — écran noir
  persistant dont seul un redémarrage sortait. Filet dans `MainActivity` : si la pile se vide, la
  route de départ est rouverte (après une image, le temps que le `NavHost` pose son graphe).
- Périmètre orphelin (`MainActivity`) : quand le flux ou le dossier courant vient d'être supprimé
  depuis un autre écran (compte déconnecté, flux désabonné), un `LaunchedEffect` remet le périmètre
  sur « Tous les articles » et `lastContent` sur l'accueil — sinon le retour arrière remontait sur
  une liste vide, y compris après un détour par une autre page secondaire. La validation d'un
  dossier doit interroger `vm.folders` **et** `vm.categories` : un dossier fusionné porte un
  identifiant `merged:…` absent des catégories brutes (faux positif sinon).

### Boutons de défilement

- **Bouton « remonter en haut » : pas d'`animateScrollToItem(0)` sur une longue liste.** Il avance
  par étapes — il réestime la hauteur des lignes et relance l'animation à chaque fois — si bien
  que la course durait des dizaines de secondes et finissait article par article.
  `LazyListState.animateToTop` / `LazyGridState.animateToTop` (`Components.kt`) font un défilement
  continu (`scrollBy(-hauteur d'écran)` + `withFrameNanos`), borné à `TOP_REWIND_MS` (600 ms),
  puis `scrollToItem(0)` pour se poser exactement en haut. Mesures : LazyList plafonne `scrollBy`
  à ~1,2 écran par image et l'émulateur ne rend que ~7 images/s pendant le défilement, d'où la
  borne de temps. Les trois listes s'en servent (articles, magazine, abonnements).
- **Bouton « descendre » : le bas de la page n'est pas le bas du flux.** La liste est paginée
  (200 articles) : `LazyListState.scrollToEnd` / `LazyGridState.scrollToEnd` se posent sur le
  dernier élément, laissent `EndReachedEffect` demander la page suivante, et recommencent tant
  que la liste grandit (`SCROLL_END_PAGE_WAIT_MS`, 3 s sans croissance = fin du périmètre —
  le délai couvre la requête Room d'une page). Le premier appui garde l'arrêt sur le dernier
  non-lu (`downTarget`) **sauf quand rien de lu ne suit** : là, l'arrêt serait la fin de la
  page chargée, et le bouton va jusqu'au dernier article du flux. L'arrêt sur le dernier non-lu
  passe par `LazyListState.animateToItem` / `LazyGridState.animateToItem` : même descente
  continue bornée que la remontée (`TOP_REWIND_MS`), `animateScrollToItem` mettant des dizaines
  de secondes sur des centaines d'articles. Vers le haut, rien à faire : les pages s'ajoutent
  **en dessous** (`ORDER BY published DESC, id DESC`), l'élément 0 est donc déjà le plus récent.
  - **L'arrêt doit viser le plus ancien non lu du flux, pas de la page chargée.** La liste
    n'étant lue que par tranches de 200, l'arrêt calculé sur les articles présents tombait au
    dernier non-lu de la tranche — bien avant le vrai. Comme les non-lus sont dispersés (un lu
    ne dit pas qu'il n'y en a plus derrière), la seule réponse exacte vient de la base :
    `dao.hasUnreadOlder` / `PressVM.hasUnreadOlder` demandent « reste-t-il un non-lu plus ancien
    que cet article, dans ce périmètre ? » (même filtre et même ordre que `streamFlow`,
    `published DESC, id DESC`, l'article lui-même **exclu** : `published <=` seul se comptait
    lui-même et rechargeait une page dans le vide, trois secondes d'attente à chaque appui) et
    `loadUntilReadBoundary` charge la page suivante tant que oui,
    en attendant que la liste grandisse (`SCROLL_END_PAGE_WAIT_MS`). La lambda vient de l'écran
    (`hasUnreadOlder` d'`ArticleList` : `StreamScreen` la fournit, l'écran Recherche non — ses
    résultats n'ont pas de périmètre de flux et l'arrêt reste sur ce qui est chargé).
    Les lambdas du bouton relisent l'état de composition (`rememberUpdatedState` :
    `articlesNow`, `unreadStopNow`, `endReachedNow`) — la liste grandit pendant l'action, et la
    lambda `onEndReached` de l'écran porte la taille de la liste qu'elle a capturée : rappelée
    telle quelle, elle ne demandait plus rien (`loadMoreStream(shown)` sort si
    `shown < streamLimit`). Favoris et « Read later » (`stopAtUnread = false`) vont toujours
    directement en bas.
- Listes : les boutons haut/bas flottent en bas au centre, les listes qui en ont laissent 72 dp de
  `contentPadding` sous le dernier élément (articles, Accueil) pour qu'il reste lisible.

### Balayage, page d'accueil, barres système

- Balayage de retour : `rememberBackSwipeState()` + `Modifier.backSwipe(state, onSwipe)` et le
  repère `SwipeBackHint` (`StreamScreen.kt`) sont partagés par `StreamScaffold` et
  `SubscriptionsScreen`. Le détecteur est posé sur la boîte qui **enveloppe** la liste : les lignes
  d'articles, qui ont leur propre geste horizontal, le consomment et gardent leur swipe — pour
  tester le retour, balayer sur un **interligne de date** (« Hier », à ~y=347) ou sur l'espace
  libre, jamais sur une ligne d'article. Seuil 120 px, sinon un frôlement change de page.
- Réglage « Page de démarrage » (`Prefs.HOME_SCREEN`) : `PressVM.homeScreen` démarre à **null**
  (DataStore répond de façon asynchrone) et le contenu de `MainActivity` n'est composé qu'une fois
  la valeur lue (`if (home == null) { Box; return@PressIATheme }`). Sans cette attente, la
  navigation démarrait sur le défaut « Accueil » et le `NavController` **gardait** cette entrée
  quand le réglage arrivait. La route de départ du `NavHost` est ensuite figée (`startRoute`, lue
  une fois) : recréer le graphe / `key(home)` éjectait l'utilisateur de l'écran Réglages au moment
  du choix. La valeur courante, elle, est suivie en direct (`homeRoute`) et pilote `hierarchical`,
  `atHome` et `goHome()`.
- Readability « persistant » coupé : le mode complet épinglé retombe dès qu'on **quitte la vue
  article** (`LaunchedEffect(current)` dans `MainActivity` → `vm.onLeftArticle()`), pas seulement
  au retour à l'accueil ; le balayage d'un article à l'autre ne change pas de destination et le
  conserve. Un article déjà extrait, lui, reste en complet à la réouverture : c'est `fullFetched`
  en base, pas l'épingle de session.
- **Mode automatique et lumière ambiante** (`ui/theme/Theme.kt`, `ambientDark`) : avec un capteur
  de luminosité, le thème bascule quand la lumière franchit le **seuil réglable** (Réglages →
  Affichage, `LIGHT_THRESHOLD`, 1 lux par défaut, curseur 0–200 lux, avec la **luminosité
  actuelle** affichée en dessous pour choisir en connaissance de cause) — à cette valeur ou moins :
  sombre. Le changement attend un **délai de bascule réglable** (Réglages → Affichage,
  `LIGHT_DELAY`, **3 s par défaut**, curseur 1–20 s) de conditions stables dans les deux sens : un
  nuage ou une lampe passagère ne fait pas clignoter. Le seuil et le délai sont relus à chaque
  lecture (`rememberUpdatedState`) — les modifier dans les Réglages s'applique donc sans
  redémarrage, bien que l'écouteur du capteur ne soit enregistré qu'une fois. Sans capteur,
  `isSystemInDarkTheme()` comme avant. Le thème part **sombre** tant que le capteur n'a rien dit,
  et la **première lecture** (démarrage) s'applique immédiatement : l'écran s'ouvre dans le thème
  de la pièce, l'attente ne concerne que les changements en cours d'usage. Vérifié sur l'émulateur
  (`adb emu sensor set light 0|1|2`, bascule mesurée à 3 s puis à 10 s après réglage).
- **Barres système** (`MainActivity`) : `navButtons` dit si le téléphone a des **boutons** de
  navigation en bas — `tappableElement` y vaut > 0, alors qu'en navigation par geste il vaut zéro et
  `navigationBars` ne garde que la hauteur du trait. Relu à chaque retour au premier plan, à la
  prise de focus (`getRootWindowInsets` est vide au premier `onResume` : relire une fois posé) **et
  à chaque changement de `WindowInsets.navigationBars`** (`LaunchedEffect` dans la composition) :
  repasser aux gestes ne rend pas le focus à l'activité, et la barre d'état restait noire.
  Avec des boutons, le contenu est décalé par `navigationBarsPadding()` — l'application ne passe plus
  dessous — et la bande est peinte en noir, avec `window.isNavigationBarContrastEnforced = false`
  (sinon le voile gris du système recouvre le noir). En gestes, l'application passe dessous et c'est
  le **bandeau de synchro** qui remonte (`navigationBarsPadding` sur le `SnackbarHost`) pour ne pas
  être rogné par le trait et les coins arrondis. La barre d'état noire est une `Box` peinte
  **au-dessus** du contenu, sur `windowInsetsTopHeight(WindowInsets.statusBars)` : les écrans lui
  laissent la place (`Scaffold`). Réglage `Prefs.STATUS_BAR` : `auto` (noir avec des boutons, fond de
  l'application en gestes — défaut), `black`, `app`. Pour essayer les deux modes sur l'émulateur :
  `adb shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton`
  (ou `…navbar.gestural`), puis `settings get secure navigation_mode` (0 = boutons, 2 = gestes) — la
  bascule est suivie à chaud par l'application.

### Menus contextuels

- **Menu d'appui long** (accueil, flux, article) : il porte « Recherche » (portée du dossier, du
  flux ou du flux de l'article) et, en tête, le **compte** du flux ou « Local » — seulement si la
  précision distingue (`showFeedAccount` : plusieurs comptes, ou un compte + des flux locaux).
  L'écran article affiche ce compte **collé au nom du flux** (« Mediapart - Feedly »), même police
  et même couleur. Les écrans hôtes reçoivent `onSearch` et posent la portée via
  `PressVM.prepareSearch` avant de naviguer vers `search`. Le menu d'un article porte une icône par
  entrée (loupe pour Recherche, flèches haut/bas pour les marquages groupés).

### Recherche

- Recherche : **base locale uniquement** (`PressRepository.search`). La recherche du compte est
  partielle (Feedly ne renvoie que quelques entrées) : l'interroger masquait les articles déjà en
  base et le nombre de résultats affiché n'était pas celui de la bibliothèque. La requête du DAO
  est **paginée** (`LIMIT/OFFSET`, `SEARCH_PAGE` = 200) : l'écran charge la page suivante au
  défilement (`onEndReached` d'`ArticleList`), et le compteur affiche le **total** (`searchCount`,
  un `COUNT(*)` sur le même prédicat — `rawCount`), pas la taille des pages chargées. Le compteur
  se recalcule à chaque passe (œil « non-lus », marquage) sans toucher à la pagination. L'œil de
  l'écran ne montre que les non-lus (`searchUnreadOnly`,
  filtre dans la requête) et le dit par un toast ; l'annulation d'un marquage groupé y reste
  affichée même avec l'œil fermé (les articles marqués lus sortent de la liste, c'est elle qui les
  ramène). Choisir une portée referme le panneau et relance la recherche en cours. La croix rouge
  du champ vide la requête et les résultats puis rend le clavier. Les résultats suivent la **vue des articles** des Réglages
  (`vm.viewMode`) : c'est une liste d'articles comme les autres.
- Écran Recherche : son état (requête, portée, option « texte », résultats) vit dans `PressVM`, pas
  dans le composable — ouvrir un article ou passer par une autre page puis revenir doit retrouver
  les résultats, et ils ne disparaissent qu'à la fermeture de l'application. Seuls un changement de
  portée ou de l'option les effacent. La recherche porte sur le **titre** par défaut (`withBody = 0`
  dans `dao.search`, l'auteur comptant comme un titre), l'interrupteur « Inclure le texte » ajoute
  résumé et contenu. Nouvelle recherche ⇒ `searchEpoch` change et la `key(...)` autour d'`ArticleList`
  reconstruit la liste : on repart en haut (une relecture après marquage groupé, elle, ne bouge pas
  la position). Page ouverte sans requête ⇒ `FocusRequester` + clavier. « Marquer tous lus »
  s'annule par `offerUndo` / `undoMarkRead`, qui relit aussi la recherche (les lignes portent leur
  propre état lu/non-lu). L'action part de `repo.searchUnreadIds` (requête sans `LIMIT`) et non de
  `searchResults` : la liste n'a que les pages chargées (200 par page), donc « tous » n'en
  marquait que les premières. L'action est une **icône** de la barre des résultats, comme celle des
  listes : `DoneAll` devient `Undo` tant que l'annulation porte sur ces résultats
  (`undoOffer.ids` tous affichés) — un marquage fait ailleurs ne se confond pas avec celui-ci.
- **FTS4 n'honore la portée de colonne que sous `colonne:mot*`** : `title:(…)` ou
  `title:"mot"*` retombent sur **toutes** les colonnes (constaté en direct : « titre seul » pour
  « nvidia » remontait 140 articles, 71 avec la bonne forme — le corps suffisait). `ftsColumn`
  n'émet donc que des tokens nus ; c'est sans risque, `ftsTokens` les réduit aux lettres/chiffres
  en minuscules (un mot-clé FTS comme `OR` s'écrit en majuscules). La recherche titre garde son
  `OR author` (l'auteur compte comme un titre), d'où deux sous-requêtes.

### Règles

- **Règles de recherche** (`data/Rules.kt`, page `ui/RulesScreen.kt`, route `rules`) : une
  recherche enregistrée (mots-clés, portée `feedId`/`categoryId`, option texte) avec des actions
  automatiques (marquer lu, favori, surbrillance, notification) et un état actif/inactif. Elles
  vivent dans `Prefs.RULES` (JSON), suivies par `rulesFlow`, et forment la section **« rules »** de
  la sauvegarde (`Sections.RULES`) — **hors de `Prefs.ENTRIES`**, sinon décocher « Règles »
  restaurerait quand même les règles avec les options. L'import les **fusionne par identifiant**
  (`mergeRules` : les règles locales absentes du fichier restent), et accepte encore un ancien
  fichier qui les portait dans les options.
  `applyRules` tourne **après chaque synchro** (`syncPipeline`, `initialSync`, sous `runCatching`)
  et à l'enregistrement/suppression/bascule d'une règle : chaque règle active marque **tous** ses
  résultats (`searchAllIds`), pas seulement les nouveaux. « Lu » passe par `markArticlesRead` (donc
  la file montante), « favori » par `setStarred` (il suit le « Read later » des comptes), «
  surbrillance » par la colonne `articles.highlighted` (`MIGRATION_11_12`, préservée par
  `mergeIncomingArticle`, affichée par `ArticleRow` via `isHighlighted`). La surbrillance est
  **recalculée entièrement** à chaque application (effacement puis marquage par les règles
  actives) : désactiver ou supprimer une règle retire ses marques, et aucune table de provenance
  n'est nécessaire. La notification compare `published` au `lastRunAt` de la règle
  (`searchCount(..., newerThanMs)`), puis avance ce repère ; une règle neuve part de l'heure de sa
  création pour ne pas annoncer ses résultats existants. Le bandeau vit dans
  `PressRepository.ruleNotice` (`MutableStateFlow`), dessiné par `MainActivity` au-dessus du
  bandeau de synchro (« Voir » ouvre la page Règles, la croix referme) — il n'est pas un snackbar,
  il survit à la navigation. **Deux réglages distincts** sur une règle : `notify` = le bandeau
  dans l'application, `systemNotify` = une notification système (clé JSON `sn`, indépendante de
  `o`) qui prévient application fermée comprise et ouvre la recherche de la règle d'un appui
  (`RuleNotifier`, `data/RuleNotifier.kt`, appelé par `applyRules` pour les seules règles
  `systemNotify`). Un canal (`rules`, créé à la première notification), une notification par
  règle, rien si `areNotificationsEnabled()` est faux. Android 13+ exige `POST_NOTIFICATIONS`,
  déclarée au manifeste et demandée depuis la page Règles, au moment où `systemNotify` est activé
  — pas au lancement. Après « Enregistrer » dans la modale d'une règle modifiée, `editingRule`
  **reste** la règle enregistrée (avant il redevenait `null` : le bouton rouvrait une règle neuve
  aux options par défaut, ou l'ancienne règle dans la course, et on croyait l'enregistrement
  perdu) ; « Annuler » quitte la modification. « Créer » / « Modifier » ouvrent l'écran Recherche paramétré
  (`PressVM.beginNewRule` / `beginRuleEdit`, état `editingRule`) ; le bouton « Règle » y ouvre
  `RuleDialog` et enregistre avec les critères courants.

### Choix de portée

- Choix de portée (Recherche, Favoris) : `scopeEntries` / `ScopeChooser` (`ui/ScopeChooser.kt`)
  donnent **le même ordre que la page Accueil** — dossiers dans l'ordre de `vm.folders`, chacun
  suivi de ses flux triés par `sortOrder` (un dossier fusionné rassemble les flux de tous ses
  identifiants), puis les flux sans dossier — et les **mêmes icônes** : dossier, favicon du flux
  (`FeedAvatar`, décalé de 26 dp sous son dossier). Ne pas réénumérer `vm.categories` ou `vm.subs`
  à la main dans un nouvel écran : l'ordre et les repères divergeraient. Le défilement et la
  hauteur maximale restent à l'appelant (`heightIn(max = …)` **avant** `verticalScroll`, sinon la
  limite porte sur le contenu et le panneau déborde sans défiler).

### Widget d'écran

- **`widget/PressWidgetProvider.kt`** (RemoteViews, `res/layout/widget_*.xml`) affiche les derniers
  articles **non lus** de **tout**, d'une **règle**, d'un **flux / dossier** ou des articles parus
  depuis X heures (`data/WidgetConfig.kt`, JSON par identifiant de widget dans
  `Prefs.WIDGET_CONFIGS`, exporté avec la section « options » de la sauvegarde). La liste est un
  `ListView` (plafond 100 articles, nombre réglable — plafond de sécurité pour la transaction Binder
  qui porte toutes les lignes sur Android 12+, à surveiller si on le monte encore) ; les titres tiennent sur 1, 2 ou 3 lignes
  (`titleLines`, `setInt(..., "setMaxLines", n)` dans `articleRow`, partagé avec
  `ArticleWidgetService` pour Android 11-) et les lignes passent par
  `setPendingIntentTemplate` (`FLAG_MUTABLE`) + `setOnClickFillInIntent` (même avec les collections
  modernes, le clic sur la ligne racine n'est qu'un tag de remplissage).
- **Collections : `RemoteCollectionItems` sur Android 12+ (`SDK >= 31`), `RemoteViewsService` en
  dessous.** Sur API 37 le drapeau `remoteAdapterConversion` convertit l'ancien
  `setRemoteAdapter(Intent)` : `notifyAppWidgetViewDataChanged` échoue (« Possibly notifying updates
  for nonexistent view Id ») et les lignes restent figées après lecture. La branche moderne met
  toutes les lignes dans le même `RemoteViews` que l'habillage (pas de service ni de notify) ; la
  branche `< 31` garde `ArticleWidgetService`. `ScrollView` n'est **pas** autorisé dans un
  `RemoteViews` (essayé : « Class not allowed to be inflated »).
- **Apparence** : opacité (0..100 %), couleur de fond, couleur de police, tailles des titres et
  des sources/dates, arrondi des angles (0..60 dp), titre affiché ou non (les deux widgets ; GONE
  sur le grand : sa hauteur disparaît, la liste remonte ; l'actualisation est alors une icône
  superposée en haut à droite), 1/2/3 lignes pour les titres d'articles, max d'articles, titre libre
  du grand widget (stocké dans `label`), police et taille du petit widget (4 gabarits
  `widget_count*.xml`, `fontFamily` + `countFontSize` de `WidgetConfig`, titre à 45 % via
  `widgetCountTitleSp` partagé avec l'aperçu). Cycle de vie et rafraîchissement des providers sont
  dans `BaseWidgetProvider` (`renderWidget` abstrait) ; le fond, la couleur translucide et le modèle
  sont partagés. Le fond
  est un bitmap arrondi posé dans un `ImageView` (`widgetBackgroundBitmap`) : `RemoteViews` ne sait
  pas créer un arrondi dynamique ; il est réduit sous ~200 Ko (Binder ~1 Mo) en gardant le même
  facteur dans les deux sens pour que l'arrondi reste rond. Sur API 31+,
  `setViewOutlinePreferredRadius` répète l'arrondi au lanceur sur la vue racine (`widget_root` /
  `widget_count_root`) : c'est ce qui donne des angles réellement nets à 0 dp (le lanceur arrondit
  sinon de lui-même). Les prévisualisations du sélecteur du lanceur sont des layouts statiques à
  contenu d'exemple (`widget_preview_articles.xml`, `widget_preview_count.xml`) — la `ListView`
  réelle y apparaissait vide, toute noire.
- **Le bouton d'actualisation lance une vraie synchronisation dans WorkManager**
  (`WidgetRefreshWorker`, `OneTimeWorkRequest` unique `pressia-widget-refresh` avec
  `ExistingWorkPolicy.KEEP`) : le broadcast (`goAsync`, vérifie que l'identifiant appartient bien à
  `PressWidgetProvider` avant d'agir) ne fait que poser le spinner et enfiler le travail. Une
  synchro complète (~18 s mesurées) dépasse le délai d'un broadcast ; le worker remet les widgets à
  jour à la fin (ou éteint le spinner si une passe tenait déjà le verrou). Un article lu disparaît
  aussi via `refreshAllWidgets` (fin de `syncPipeline`, taille changée, toutes les 30 min, `setRead`,
  marquages de masse).
- Un appui sur une ligne ouvre l'article par `ArticleSpeech.EXTRA_ARTICLE`, le chemin déjà géré par
  `MainActivity` (aucune plomberie de navigation en plus) ; le titre ouvre l'application.
- **Petit widget compteur** (`UnreadCountWidgetProvider`, 1×1) : nombre de non lus dans la portée
  choisie sous un titre libre (`label` de `WidgetConfig`, vide = ressource localisée `widget_count_title_default`
  qu'on enregistre désormais vide pour suivre la langue), ouvre l'application d'un appui ; le titre
  suit `showTitle` (masqué, le nombre reste centré). Le filtre de date et la portée viennent des
  fonctions pures `widgetSince` / `widgetScopeTarget` (`WidgetConfig.kt`), partagées avec
  `widgetArticles` et `widgetUnreadCount` (qui applique donc aussi `published >= since`).
- `widget/WidgetConfigActivity.kt` (Compose) sert les deux widgets (le provider du widget est lu
  par `getAppWidgetInfo`) et enveloppe l'écran dans une `Surface` : sans elle, le texte suivait le
  thème Compose mais la fenêtre `Theme.Material.NoActionBar` restait sombre (texte illisible). Elle
  réutilise `scopeEntries` / `ScopeChoiceRow` pour la portée : on y retrouve l'ordre et les favicons
  de l'Accueil. Elle défile avec `ColumnPositionIndicator` (ascenseur commun), montre un aperçu
  live de l'apparence et utilise des curseurs compacts (`CompactSlider`, piste 3 dp). Le bouton dit
  « Ajouter » à la création, « Enregistrer » en reconfiguration ;
  **Annuler en reconfiguration garde le widget** (rendre `RESULT_CANCELED` ne le retire pas, vérifié
  avec le lanceur Pixel).
- Le module `widget` est appelé par le dépôt (`refreshAllWidgets` en fin de synchro, à chaque
  lecture, et après un import de sauvegarde), comme `RuleNotifier` l'est par `applyRules` : ce n'est
  pas une couche séparée.

### Écrans secondaires et journal

- **Journal de synchronisation** (`data/SyncLog.kt`, onglet **« Synchronisation »** de la page
  Journal — `ui/JournalScreen.kt`, `SyncJournalTab`) : les **48
  dernières heures** en DataStore (`Prefs.SYNC_LOG`, jamais exporté), **300 lignes** au plus, plus
  récentes d'abord. Quatre natures (`SyncLogKind`) : `ok` (passe réussie), `err` (compte ou flux
  local en échec, avec la cause de `syncFailureCause`), `img` (image non récupérée, article,
  cause et **adresse** — copiée d'un geste dans l'écran) et `queue` (ligne de la file refusée
  **définitivement**, cause comprise). Écriture sous `syncLogMutex` et **jamais bloquante**
  (`runCatching`) : un journal ne fait pas échouer une passe.
  Hooks : fin de `syncPipeline` et d'`initialSync` (réussite globale ou une ligne par compte),
  fin de la passe images (`ImagePass`, 50 images au plus par passe), `postpone` de `pushPage`
  pour les refus permanents, et `LocalProvider.onError` (même motif que `onFeed`, suspend)
  pour les flux locaux.
  `appendSyncLog`, `encodeSyncLog`/`decodeSyncLog` et `feedSyncState` sont **purs** (testés dans
  `SyncLogTest`) ; l'onglet groupe par jour (« Aujourd'hui », « Hier », puis `dd/MM/yyyy`) et porte
  un **champ de recherche** (nature, compte, message, adresse, terme surligné), un
  `SelectableArea` (même barre de sélection que l'article) et son **ascenseur** au gabarit commun.
  **La page Journal** (`ChangelogScreen(vm)`, route `changelog`, titre « Journal », ouverte par le
  numéro de version) a deux onglets : « Modifications » (l'ancien journal des changements,
  `ChangelogTab`) et « Synchronisation ». Il n'y a **plus** de route `journal` ni d'entrée dans le
  tiroir : ne pas les réintroduire, l'onglet est le seul accès.
  Le menu `⋮` d'un flux porte « État de la synchronisation » : dernière réussite (globale) et
  dernière erreur **qui le vise** — par identifiant de flux, ou par le libellé de son compte
  quand l'échec porte sur la passe — avec son type et sa cause.
- Écran Doublons : la requête couvre **tous** les non lus (`dao.unreadDuplicates`, **sans**
  `LIMIT`) et le regroupement se fait en Kotlin (`groupDuplicates`, testé). Un `LIMIT 200` trié par
  date rendait invisibles les doublons anciens — l'écran annonçait alors « aucun doublon » alors
  qu'il y en avait. L'écran est une `LazyColumn` : sans plafond, tout composer d'un coup peinerait
  sur une grosse base.
- Écran À propos : la recherche retient un sujet dès que son titre **ou** son résumé contient le
  terme, et le terme y est **surligné** (`termRanges`, casse ignorée, testé) — sans cela on ne
  voyait pas pourquoi un sujet était là, le mot n'apparaissant parfois qu'au bout du paragraphe.
  Le surlignage prend `primaryContainer`, qui suit le thème et le fond choisi.

### Réglages et préférences

- Réglage ajouté, modifié ou supprimé = cycle complet obligatoire : clé dans `Prefs`, état +
  `reloadFromPrefs`/`save()` dans l'écran Réglages, entrée dans `Prefs.ENTRIES` (sinon absent de
  l'export/import — test `entrees de preferences` à étendre), valeur par défaut cohérente partout
  où elle est lue.
- Les sections sont posées par `SettingsSection(titre)` (`ExtraScreens.kt`, filet + titre coloré) —
  un nouveau réglage rejoint la section de son usage.
- **Chaque réglage est encadré** (`SettingBox`, fin liseré `outlineVariant`) avec son libellé, son
  option et son explication : la page est une longue suite de lignes, sans bordure un interrupteur
  se lisait avec le paragraphe voisin. Une note qui vaut pour toute la section (volume et
  fréquence) reste **hors** encadré, juste sous le titre de section.
- La page est en deux blocs cohérents : **Listes d'articles** (vue, bouton de raccourci,
  glissements de ligne, favicon lu/non-lu) et **Dans un article** (ouverture, Readability,
  double-tap, balayages, icônes d'action, vidéos). Un réglage qui agit sur l'écran article va dans
  le second.
- Les listes d'action (bouton de raccourci, glissements, double-tap, balayages) proposent
  **Recherche** : l'action ouvre l'écran Recherche sur le flux de l'article. « Icônes d'action »
  l'ajoute par défaut en tête (`ARTICLE_ACTIONS_DEFAULT`), et `migrateArticleActions` la donne aux
  configurations restées à l'ancien défaut.
- **Balayages haut et bas dans un article** (`Prefs.ARTICLE_SWIPE_UP` / `ARTICLE_SWIPE_DOWN`,
  `detectArticleVerticalSwipe`) : le geste n'est pris **qu'au bord** de l'article — vers le haut
  une fois le bas atteint (défaut : article plus ancien), vers le bas une fois le haut atteint
  (défaut : article plus récent) ; ailleurs il fait défiler, et un doigt sur un lecteur lui
  appartient (même exception que l'horizontale). Le détecteur est posé **après** `verticalScroll`
  dans la chaîne de modificateurs : dans le passage montant, il voit l'évènement avant le
  défilement et peut lui prendre la course au bord. Le contenu **suit le doigt** pendant le geste
  (`offsetY` → `graphicsLayer`, comme `offsetX` pour l'horizontale), et seulement quand le
  relâchement fera quelque chose (voisin dans ce sens, ou action configurée) : on voit le geste
  aboutir avant de lâcher. Le seuil est `SWIPE_Y_PX` (300 px, dans les deux sens) contre
  `SWIPE_PX` (120 px) pour l'horizontale.
  **Un geste = un seul axe** : le balayage horizontal est posé lui aussi **après**
  `verticalScroll` (il voit l'évènement avant le défilement et le consomme dès qu'il démarre,
  donc la page ne monte/descend plus pendant un balayage) ; les deux détecteurs se bloquent
  mutuellement (`blocked = { swipingY }` / `{ dragging }`) et le vertical abandonne si la course
  horizontale domine. Un geste diagonal ne déclenche donc jamais les deux. L'**icône** de ce qui va se déclencher s'affiche
  pendant le geste, dans les quatre sens — flèche du sens quand c'est la navigation, icône de
  l'action sinon (`gestureActionIcon`) —, en `onSurface` (noir en thème clair) tant que la course
  n'atteint pas le seuil, en `primary` dès que le relâchement agira (`swipeTint`). Sans voisin
  dans ce sens, le geste s'annonce comme un **retour à la liste** (l'icône de liste du tiroir,
  `AutoMirrored.List`, libellé « retour à la liste ») et le contenu suit le doigt de la même
  façon : au relâchement, un message dit qu'il
  n'y a pas d'article de plus et l'on **revient à la liste**, comme pour le balayage horizontal.
  Comme les balayages
  gauche/droite, chaque sens interdit la navigation inverse de l'autre (« newer » n'est pas
  proposé en haut, « older » pas en bas).

## Étendre

### Ajouter un agrégateur (fournisseur cloud)

Un agrégateur se branche par son **service** (`"feedly"`, `"inoreader"`), jamais par son nom : une
clé de compte vaut `"<service>#<empreinte du jeton>"` et `providerBase` la ramène au service.
Liste complète des points à toucher — aucun n'est facultatif si le compte doit se comporter comme
les autres (chaque point a coûté un bug quand il manquait).

1. **API** (`data/remote/CloudApis.kt`) : les interfaces Retrofit du service et leurs modèles
   `@Serializable` (`ignoreUnknownKeys = true`), plus un `companion.create()` si le service exige
   des en-têtes propres (l'« authentification applicative » d'Inoreader). Une réponse en **texte**
   (`OK`, jeton CSRF) se type `Unit` ou `ResponseBody`, **jamais** `String` : le convertisseur
   JSON lève une `JsonDecodingException` et la ligne de file reste bloquée alors que le serveur a
   agi (vécu sur `edit-tag`).
2. **Fournisseur** (`data/remote/Providers.kt`) : une classe `FeedProvider`. Obligatoire : `id`,
   `categories`, `subscriptions`, `stream`, `markRead`, `markUnread`, `markAllRead`. Tout le reste
   a un défaut qu'il faut lever **délibérément** :
   - `markAllReadGlobal` + `bulkMarkAllRead = true` : sans eux, « tout marquer lu » retombe à
     l'unité ; un marquage de masse **accepté sans effet** (HTTP 200) rouvre tout à la synchro
     suivante (Feedly `type:"feeds"`, Inoreader `mark-all-as-read` qui avance `firstitemmsec`) ;
   - `markSaved` / `markUnsaved` + `readLater` / `readLaterIds` : sinon l'étoile reste locale ;
  - `addSubscription` / `removeSubscription` : sinon « Ajouter un flux » et « Se désabonner »
    restent locaux — le flux revient à la synchro suivante, ou n'existe que sur l'appareil ;
  - `reorderCategories` : Feedly garde l'ordre des dossiers dans une préférence de compte ; sans
    cette méthode, l'ordre reste local et son application web garde le sien ;
   - `unreadIds`, `unreadTotal`, `unreadCountsByFeed` : réconciliation distante, rattrapage des
     flux en retard, détection de changement ;
   - `profile` + `userId` : libellé du compte et **anti-doublon** à la reconnexion (sans
     `userId`, chaque reconnexion crée un second compte) ;
   - `verifyWebSession` si la session se capture dans une WebView (cookie) ;
   - `search` : facultatif et **inutile** — la recherche de l'app est locale, par choix.
   Préférer l'énumération d'identifiants + un tag par lots (`i` répétable chez Inoreader) au
   marqueur de masse du site : c'est ce qui rend « Annuler » réel.
3. **Enregistrement** : `providerFor(service)` (`PressRepository`) pour l'instance et
   `serviceLabel(service)` (`Accounts.kt`) pour le libellé — sans ça, « Compte » partout.
4. **Règles pures du service** (`data/remote/FeedProvider.kt`, testées en JVM) : `autoReadAgeMs`
   si le service marque lu de lui-même (Feedly, 31 j — consulté par `cutoffFor` à la synchro) et
   `providerUsesSaved` si son étoile est son « à lire plus tard » — consulté par `setStarred` et
   `starState`. Tester les deux.
5. **Connexion** : un écran (page officielle intégrée, comme `FeedlySignInScreen` /
   `InoreaderSignInScreen`), sa route dans `MainActivity` (et dans `UTILITY_ROUTES`, sinon le
   retour remonte tout l'empilement), une entrée dans `LoginScreen`, `expiredReconnectRoute`
   (`SessionExpired.kt`) pour le raccourci « Reconnecter », et
   `PressVM.connectAccount(service, token, name, refreshToken)` →
   `AccountService.add` (profil, `userId`, fusion du compte existant).
   - **OAuth** : `OAuth.fooAuthUrl` / `fooToken` / `fooRefresh` (`data/remote/OAuth.kt`), retour
     `pressia://oauth` (`MainActivity` + manifeste), `CloudAccount.refreshToken` pour la durée, et
     le champ `renewToken` du fournisseur câblé par le dépôt (bloc `init` de `PressRepository`,
     `renewInoreaderToken` sert de modèle : il garde l'identité du compte, donc dossiers et
     articles). Le service visé par le retour est validé par `OAuth.oauthService` (pur, testé) :
     seuls `feedly` et `inoreader` sont acceptés, un chemin forgé par une autre application est
     refusé avant tout échange de code.
6. **Clés du service** : `Prefs` (`INOREADER_APP_ID`…), `Prefs.ENTRIES` (export/import) et
   `SECRET_PREFS` (`Backup.kt`) pour tout ce qui est secret ; étendre le test « entrées de
   préférences ». Si l'API les exige à chaque appel, les publier dans un objet lu par
   l'intercepteur Retrofit (`InoreaderAppAuth` + `PressRepository.refreshInoreaderAppAuth`) plutôt
   que de relire DataStore à chaque requête.
7. **Réglages propres au service** : clé dans `Prefs`, état + `save()` dans l'écran Réglages,
   entrée dans `ENTRIES`, valeur par défaut lue au même endroit partout (`cutoffFor` pour
   « Garder non lu au-delà des 31 jours »).
8. **Favoris** : si le service a un tableau « à lire plus tard », sa provenance est écrite sur
   l'article (`ArticleEntity.laterProvider`) à l'étoile (`setStarred`) et à l'import
   (`ReadLaterService.sync()`), avec un jeu `favScopeArg` + un libellé `favSetLabel` + une ligne dans
   `FavorisScreen` conditionnée par `PressVM.hasAccount(service)`. Attention : un tableau
   inchangé ne rejoue **pas** l'import (empreinte `savedHash`) — d'où le suffixe de service dans
   cette empreinte, qui force la réimportation une fois et pose la provenance sur les lignes
   existantes.
9. **Textes** : `ABOUT_TOPICS` (« Comptes », « Favoris et Read later », « Ce qui reste non lu »…)
   et `Changelog.kt`. Les règles annoncées doivent être **vérifiées en direct** : le site et l'API
   ne se racontent pas pareil (`saved` renvoie le flux principal, `starred` est le « Read later »).
10. **Vérification** : connexion réelle, synchro (dossiers, abonnements, articles, miniatures),
    lu/non-lu poussé, réconciliation, marquage de masse **et son annulation**, tableau « à lire
    plus tard » dans les deux sens, déconnexion (aucune trace restante), et session expirée
    (bandeau + « Reconnecter »). Les tests unitaires ne couvrent que le pur, les instrumentés la
    navigation et les gestes : le reste se voit à l'écran.

#### FreshRSS (exemple complet)

FreshRSS est **auto-hébergé** et expose l'**API Google Reader** sous
`<serveur>/api/greader.php/` : mêmes endpoints qu'Inoreader, d'où un fournisseur qui **hérite**
d'`InoreaderProvider` (`FreshRssProvider`, `data/remote/Providers.kt`) et ne remplace que trois
choses :

- **le serveur**, que porte le jeton du compte — `freshrss|<serveur>|<auth>`
  (`data/remote/FreshRss.kt`, pur et testé : `freshRssBaseUrl`, `freshRssToken`, `freshrssAuth`) —
  plutôt qu'une colonne de plus dans le registre des comptes ; un service Retrofit par serveur, en
  cache (`InoreaderService.create(base, appAuth = false)` : pas d'`AppId`/`AppKey` hors Inoreader) ;
- **l'authentification** : identifiant + mot de passe → `accounts/ClientLogin` rend `Auth=…`,
  envoyé en `Authorization: GoogleLogin auth=…`. La connexion n'est retenue qu'après un vrai appel
  `user-info`. C'est le seul agrégateur qui **saisit le mot de passe** : la page de connexion
  intégrée n'existe pas, et le formulaire vit dans `LoginScreen` (adresse, identifiant, mot de
  passe → `PressVM.connectFreshRss`). Le mot de passe n'est pas conservé, seul le jeton. Le schéma
  est ajouté quand il manque (`https://` par défaut) : **un serveur en HTTP simple doit être saisi
  avec `http://`**, sinon la poignée de main TLS échoue et la connexion est refusée ;
- **le chemin du flux** : FreshRSS découpe le chemin sur les barres, l'identifiant d'un flux doit
  donc y arriver **encodé** (`feed%2Fhttp%3A%2F%2F…`), ce que fait `streamPath` (Inoreader, lui,
  accepte la forme brute — vérifié en direct, ne pas changer ce comportement).

L'étoile PressIA est l'étiquette `starred` de FreshRSS, sa liste de **favoris** :
`providerUsesSaved("freshrss")` est vrai, l'import du tableau pose `laterProvider = "freshrss"`, et
l'écran Favoris a son propre jeu (`later_fr`, « Favoris - FreshRSS » — libellé propre, le site ne
parle pas de « Read later »). Rien d'autre n'est propre au service : dossiers, abonnements,
articles, lu/non-lu (marquage de masse réversible par `edit-tag`, jeton CSRF compris), compteurs,
profil, `userId` et réconciliation viennent d'Inoreader. La session expirée renvoie vers Comptes
(`expiredReconnectRoute`, cas par défaut), seul écran qui sait ressaisir le mot de passe.

Vérifié sur un faux serveur Google Reader (`10.0.2.2:8898`, script jetable) : connexion, dossiers
et abonnements, articles, lu poussé, étoile dans les deux sens, marquage de masse, session expirée
(401 → mention sur le compte, levée dès un appel réussi), déconnexion sans trace (abonnements,
articles et favoris du compte compris).

## Limites assumées

Les compromis connus portent un commentaire `shortcut:` dans le code (liste à jour :
`grep -rn "shortcut:" app/src/main`) :

| Où | Limite |
|---|---|
| `AppLanguage.kt` | le repli français des messages de données est une copie non vérifiée des ressources |
| `PressRepository.kt` | une image du corps partagée est purgée puis retéléchargée |
| `AutoBackup.kt` | la copie n'est pas réécrite juste après une restauration |
| `ArticleSpeech.kt` | pas de progression dans la lecture (le TTS ne la donne pas) ; reprise au début du morceau, pas au mot |
| `Components.kt` | la miniature d'une URL est figée après la synchro |
| `XTimeline.kt` | une seule page de publications est lue |
| `Avif.kt` | pas d'AVIF de plus de 4 000 px de large sur l'émulateur |
| `values/strings.xml` | les compteurs multi-quantités restent en « (s) » plutôt qu'en `<plurals>` |
| `SyncLog.kt` | un message du journal est figé dans la langue de la synchronisation |
