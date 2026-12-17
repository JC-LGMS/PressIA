# PressIA - modern Android RSS reader, successor to Press

100% Jetpack Compose, offline-first RSS/Atom reader: Feedly, Inoreader,
FreshRSS, Miniflux, NewsBlur or local feeds, with folders, read/unread, favorites, full articles and
images kept on the device.

[Français](README.md) · **English** · [Español](README.es.md) · [Deutsch](README.de.md) · [Italiano](README.it.md) · [Português](README.pt.md)

## What the app does

- **Accounts**: Feedly and Inoreader through their official embedded page (session
  token or cookie picked up automatically), FreshRSS through the server address
  with username and password, Miniflux through the server address with username
  and password (or an API key), NewsBlur with username and password, and RSS/Atom
  feeds entered by hand, without an account. Several accounts coexist without
  being confused.
- **Folders**: merged (same name across all accounts) or separate (one folder per
  account). Creating, renaming or deleting a folder goes to the account that owns
  it; the app creates it there with the first feed filed inside, and shows the
  account under each folder when moving. "Move up" and "Move down" reorder the
  screen, merged folder included, and the order goes to Feedly (Inoreader has no
  folder order).
- **Feeds**: a "+" icon (Home, folder menu, Accounts) adds a feed - local, or on
  the chosen account: the subscription goes to the account before being written
  on the device, and a refusal leaves nothing. "Unsubscribe" also removes it from
  the account, deletes its articles and images, and reports in the bottom banner,
  step by step. A YouTube video or Short URL adds its channel's feed, and a tweet
  URL adds its X account's feed.
- **Reading**: four views (list, card, magazine, compact - the compact title can
  span three lines), four font sizes, light/dark/AMOLED theme and automatic
  appearance based on ambient light. The status bar takes the background color or
  stays black (black by default when the phone has navigation buttons). An opened
  article is kept offline (feed excerpt, images).
- **Selection**: article text can be selected (long press) and the menu offers
  "Search in the app" (local library, in the article's feed), "Search the web" or
  "Translate".
- **Full article**: in-house Readability extraction (Jsoup) on double-tap, kept in
  the database and preserved across resyncs.
- **Videos**: YouTube played inside the article (embedded player, app full screen,
  title below the player); a YouTube channel feed shows its video at the top of
  the article and its description in paragraphs (clickable links and hashtags); a
  video file from a feed plays in the page.
- **Listen to an article**: the headphones button reads the title and text aloud;
  play and pause, previous and next article are controlled from the notification
  shade and the lock screen (system media card), tapping the notification reopens
  the article being read. No foreground service: playback stops if Android closes
  the app.
- **Rules**: a saved search applies its actions automatically (mark read,
  favorite, highlight) after each sync; it reports new articles with an in-app
  banner or a system notification that opens its search when tapped (Android 13+
  asks for the permission).
- **Local search** (title, author, or text), **duplicates** (normalized title,
  grouped, "all except the most recent"), **reading statistics** (opens, time per
  feed, activity per day, marked read without opening - only foreground app time
  counts).
- **Offline**: outgoing queue of read/starred items pushed when the network
  returns, images and thumbnails downloaded under a cap, "Wi-Fi only" settings,
  per-feed quota and history duration.
- **Background sync** (option, off by default): one pass every X hours (1 to 24),
  app closed - same articles, images and "Read later" as the button, showing
  nothing unless "Notify me of new articles" is on: a system notification then
  reports the new articles received (Android 13+ asks for the permission). Android
  decides the exact moment; "Wi-Fi only" becomes a constraint and the pass then
  waits for the network.
- **Backup**: JSON export/import by section (settings, stats, accounts, favorites
  and read items, tokens only if requested), import capped at 20 MB, OPML for
  local feeds (file charset respected), and silent automatic copy for the phone's
  Google backup. Account tokens are encrypted on the device by the Android
  Keystore: a backup restored on another device cannot decrypt them and accounts
  must be reconnected.
- **Home screen widgets**: a large scrolling widget of the latest unread articles
  (all, a rule, a feed or folder, or from the last 1/3/6/12/24 h) and a small
  unread counter; adjustable appearance (opacity, colours, sizes, 0 to 60 dp
  corner radius, titles on 1 to 3 lines), free title, refresh through a real
  background sync; their configurations travel in the Options section of the
  backup.

## Structure

- `data/local`: Room (`categories`, `subscriptions`, `articles`, `sync_queue`,
  `reading_events`, `extract_events`) + DataStore `Prefs`.
- `data/remote`: `FeedProvider` contract and its implementations
  (`FeedlyProvider`, `InoreaderProvider` - FreshRSS inherits from it -,
  `MinifluxProvider`, `NewsBlurProvider`, `LocalProvider`), Retrofit services
  (`CloudApis.kt`), RSS/Atom parser (`LocalRssFetcher.kt`), OAuth (`OAuth.kt`).
- `data`: `PressRepository` (downward and upward sync, push queue, retention,
  rule application), accounts (`AccountService.kt`, `Accounts.kt`), "Read later"
  (`ReadLaterService.kt`), folders (`FolderService.kt`), search (`SearchService.kt`),
  statistics (`StatsService.kt`), cache and `VACUUM` (`DbMaintenance.kt`), favicons
  (`FaviconService.kt`), image pass (`ImagePass.kt`), pure sync rules
  (`PressPlanning.kt`, `PressText.kt`) and database rules (`Database.kt`),
  backup (`Backup.kt`, `AutoBackup.kt`, `Opml.kt`), capped reads (`Bytes.kt`).
- `data/sync`: periodic background pass (`BackgroundSync.kt`, WorkManager).
- `data/readability`: article body extraction (Jsoup).
- `di/Locator.kt`: shared repository instantiation.
- `widget`: the two home screen widgets (`RemoteViews`, Compose configuration,
  WorkManager refresh), and `data/WidgetConfig.kt` for their configuration.
- `ui`: Compose Material3 around `PressVM` (list, article, subscriptions, search,
  duplicates, favorites, stats, settings, accounts, journal).
- `AppLanguage.kt`: manual language choice (system, French, English, Spanish,
  German; Android 13+ uses `LocaleManager`, older versions a preferences mirror
  applied by `attachBaseContext`).

No XML views for articles: the four article presentations are branches of the
same composable (`ArticleRow`); only home screen widgets use XML layouts
(`res/layout/widget_*.xml`).

## Accounts

**Feedly**: "Sign in with Feedly" opens the official page in a WebView; the
session token is picked up and checked, with no app credentials to create.

**Inoreader**: same principle (site page, `al` cookie), or OAuth sign-in if you
declare your own app (`pressia://oauth/inoreader`). The API also requires
"application authentication" (`AppId`/`AppKey`), provided by default with those of
the official extension and replaceable in Accounts.

**FreshRSS**: server address (Google Reader API enabled), username and password. A
plain HTTP server is entered with `http://`.

**Miniflux**: server address (native API enabled), username and password — an API
key is created in the account and only that is kept —, or an API key pasted into the
password field with the username left empty. A plain HTTP server is entered with
`http://`.

**NewsBlur**: username and password; only the session cookie returned by the service
is kept.

**Limits of these two services**: at Miniflux, a feed always stays in a folder
(“Feeds without folder” is refused; deleting a folder first moves its feeds to
another folder, and is refused if it is the last one); at NewsBlur, subfolders are
shown at the first level and deleting a folder that contains some is refused. A feed
followed by several accounts stays on a single row.

## Language

Settings → Language offers System, Français, English, Español, Deutsch, Italiano
and Português. On Android 13+ the choice is also available in the system app
settings; on older versions it is stored by the app. Interface strings live in
`values/` (French reference), `values-en`, `values-es`, `values-de`, `values-it`
and `values-pt`; a missing key is refused by `TranslationsTest`.

## Build

```powershell
./gradlew :app:assembleDebug          # debug APK
./gradlew :app:testDebugUnitTest      # unit tests (JVM)
./gradlew :app:connectedDebugAndroidTest   # instrumented tests (dedicated emulator)
```

Instrumented tests **wipe the app's database and preferences**: run them on a
dedicated emulator, never on the one holding your accounts (see `AGENTS.md`).

Min SDK 26, target/compile 37 (Android 17), AGP 9.5 / Gradle 9.9. Kotlin 2.2.10
provided by AGP, raised to 2.4.20 by the Compose and serialization plugins.
Compose 1.12.1 (BOM 2026.09.00), Material3 1.4, Room 2.8.5, DataStore 1.3, Coil
2.7 (SVG included), WorkManager 2.12, Retrofit 3.0 / OkHttp 5.5 /
kotlinx-serialization 1.13, Jsoup 1.24.

## Version and journal

The version number advances with every delivered change. Touching the version
number (bottom of the drawer or About screen) opens the changes journal, which
lists each change with its date, time and details.

## License

Copyright © 2026 Jean-Cyril Poiraud.

PressIA is distributed under the **GNU Affero General Public License v3.0, and
nothing else** - `AGPL-3.0-only`, not "or any later version" (see `LICENSE`):
free use, modification and redistribution, provided you keep the copyright
notices and make the corresponding source code available - including when the
software is offered as a network service.

**Commercial use without the AGPL obligations** (integration into a closed
product, online service without publishing the sources) requires a **commercial
license**, granted on request: see `LICENSING.md`.
