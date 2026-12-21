# PressIA - modern Android RSS reader, successor to Press

Offline RSS/Atom reader: Feedly, Inoreader,
FreshRSS, Miniflux, NewsBlur or local feeds, with folders, read/unread, favorites, full articles and
images kept on the device.

[Français](README.md) · **English** · [Español](README.es.md) · [Deutsch](README.de.md) · [Italiano](README.it.md) · [Português](README.pt.md)

## What the app does

- **Accounts**: Feedly, Inoreader, FreshRSS, Miniflux, NewsBlur and local RSS/Atom feeds; several accounts at once.
- **Folders and feeds**: create, rename, move or delete folders and subscriptions; a YouTube video or tweet URL follows its channel or account.
- **Reading**: four views, adjustable text sizes, light, dark, AMOLED or automatic themes; read/unread, favorites and “Read later” follow the accounts; text and images kept offline.
- **Full article**: full page extracted on demand, kept and preserved across syncs.
- **Selection and search**: select text to search in the app, on the web or translate it; local search, duplicates and reading statistics.
- **Videos**: built-in YouTube player with full screen, video at the top of YouTube channel articles and video files from feeds.
- **Listening**: read aloud, controls from the notification shade and lock screen.
- **Rules**: automatically mark read, favorite or highlight from a saved search and report new articles.
- **List comfort**: mark read on scroll, “go to bottom” button down to the last unread, configurable swipes and quick actions.
- **Background sync**: optional, at the chosen interval, with new-article notifications.
- **Backup**: export/import by section, OPML for local feeds and automatic copy to Google backup.
- **Widgets**: latest unread articles and unread counter, with adjustable appearance and title.

### In more detail

Day to day: folders can be merged across accounts or kept separate, and their order goes to Feedly; adding or removing a feed also applies to the chosen account, and a YouTube video or tweet URL adds its channel's or account's feed.

An opened article keeps its excerpt and images offline; selecting text offers “Search in the app”, “Search the web” or “Translate”, and double-tap extracts the full article, kept and preserved across resyncs.

YouTube videos play inside the article with full screen and title; read-aloud is controlled from the notification shade and lock screen (no foreground service).

Rules apply mark read, favorite or highlight and report new articles by banner or notification.

Search covers title, author or text, with duplicates and reading statistics (time counted only in the foreground).

Offline, the read/star queue is pushed when the network returns; optional background sync (1 to 24 h, Wi-Fi only) can notify new articles.

Backup exports/imports by section as JSON (20 MB max, optional tokens), OPML for local feeds, with automatic copy to Google backup; account tokens are encrypted by the Android Keystore and must be reconnected on another device.

Widgets show the latest unread articles (all, a rule, a feed or folder, or from the last 1/3/6/12/24 h) or an unread counter, with adjustable appearance and title and refresh through a real background sync.

## Structure

- `data/local`: Room (`categories`, `subscriptions`, `articles`, `sync_queue`,
  `reading_events`, `extract_events`) + DataStore `Prefs`.
- `data/remote`: `FeedProvider` contract and its implementations
  (`FeedlyProvider`, `InoreaderProvider` - FreshRSS inherits from it -,
  `MinifluxProvider`, `NewsBlurProvider`, `LocalProvider`), Retrofit services
  (`CloudApis.kt`), RSS/Atom parser (`LocalRssFetcher.kt`).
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
