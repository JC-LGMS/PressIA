// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

/** Entrées du journal en en, chargées à la première ouverture dans cette langue. */
internal val CHANGELOG_EN: Map<String, ChangelogTranslation> = mapOf(
    "2027-01-01|22:34|Correctifs d'audit : défilement, recherche, sauvegarde et dates" to ChangelogTranslation(
    "Audit fixes: scrolling, search, backup and dates",
    "Audit fixes: read-on-scroll no longer marks an article that arrived or was marked unread without scrolling; the unread filter in search and rule widgets shows favourites and Read later again; backup restores shared-feed followers; the automatic backup is no longer rewritten just because of rules lastRunAt and rules without bulk actions no longer list the whole database; an account registry temporarily unreadable is no longer overwritten; deleting the owner of a shared feed keeps the queue of the account taking it over; relative links and images in a local feed are resolved; an undated entry receives the date of its first sync; the pre-Android 12 widget no longer blocks twice for its config and articles; four unused strings are removed."
    ),
    "2026-12-19|09:12|Correctifs d'audit : flux partagés, file et lecture" to ChangelogTranslation(
    "Audit fixes: shared feeds, queue and reading",
    "- Shared feeds: reads, stars and “mark all read” go to every account following the feed (tracked followers, source account per article); deleting an account keeps its twin's pending actions.\n- Bulk marking: search, duplicates and rules no longer touch favourites or “Read later”; local “mark all read” stays a single query; an expired account is no longer called.\n- Sync: the automatic backup follows feed additions, “Read later” no longer re-downloads a service with no change, and creating an empty Feedly folder cancels its move if the move back fails.\n- UI: the YouTube player no longer exposes its bridge to other sites, scrolling batches its refreshes, shared images get a unique name and the Instapaper dialog asks for one session only.\n- Tests: shared-feed tracking, 12→13 migration, folder operations and image pass.\n- Audit follow-ups: removing a star goes to every account of the same service following the feed, reconciliation reads shared feeds followed by the account, a partial unsubscribe cleans the removed account's followers and queue, clearing the cache waits for a running sync and the share folder keeps only one image."
    ),
    "2026-12-19|01:35|Marquer lu au défilement des listes" to ChangelogTranslation(
    "Mark read on scroll in lists",
    "A new “Mark read on scroll” setting (Article lists, off by default) marks as read every unread article that passes a threshold about one article below the top when scrolling a list with a finger, favorites and “Read later” included; the magazine view follows the same rule and nothing is drawn on screen. Moves made with the top/bottom buttons mark nothing, and the state reaches the accounts like an ordinary read."
    ),
    "2026-12-19|00:31|Article : bouton Readability retiré, lien navigateur renforcé" to ChangelogTranslation(
    "Article: Readability button removed, browser link strengthened",
    "The Readability button at the bottom of an article is removed; the “Open in browser” button gets a stronger border and semi-bold text."
    ),
    "2026-12-18|23:25|Accueil : marge à gauche des flux sans dossier" to ChangelogTranslation(
    "Home: left margin for feeds without folder",
    "On the Home page, feeds without a folder get a 10 dp left margin."
    ),
    "2026-12-18|23:18|Article : menu en haut à gauche et actions dans ⋮" to ChangelogTranslation(
    "Article: general menu top left and actions in ⋮",
    "In an open article, the general menu shortcut moves to the top left, configured action icons stay at the top right and the other actions move into a ⋮ menu."
    ),
    "2026-12-18|23:12|Réglages réorganisés en sommaire et barres compactes" to ChangelogTranslation(
    "Settings reorganized into a home menu and compact sliders",
    "The Settings page becomes a home menu of seven entries (General, Appearance, Article lists, In an article, Read aloud, Offline & sync, Storage & favicons), each summarizing its current value and opening its own sub-page, and all its sliders now use the widget settings' compact slider."
    ),
    "2026-12-18|12:11|Corrections d'audit : sessions web, sauvegarde et restauration" to ChangelogTranslation(
    "Audit fixes: web sessions, backup and restore",
    "Fixes for the first 13 audit findings (the PressRepository split, finding 14, is still under analysis).\n\n" +
        "- Web sessions: the WebView profile (Feedly/Inoreader cookies and localStorage) is excluded from Google backup; disconnecting an account clears the service's cookies (parent domains included) and the sign-in page storage.\n" +
        "- Accounts: deletion and OAuth no longer crash when the Keystore fails; the remaining registry is sealed before any write and disconnection reports a failure instead of a false success.\n" +
        "- Backup: numeric settings are range-checked on import (`max_items` set to 0 no longer purges the library), export with tokens is refused when an encrypted secret cannot be read, local read states are restored in a single transaction.\n" +
        "- Auto backup: restore is serialized with writes (`ON_PAUSE`, background workers and widgets restore before syncing).\n" +
        "- Video: `<video>` posters are resolved and restricted to http(s), and decoded downsampled (no full-size bitmap in memory).\n" +
        "- Widgets: the refresh button goes through a non-exported receiver and render errors are isolated; provisioning progress no longer moves backwards.\n" +
        "- Network and OAuth: the session cookie is no longer sent on a redirect to another host, the Inoreader domain cookie is actually cleared, and a consumed OAuth state cannot be replayed."
    ),
    "2026-12-18|00:30|Vidéo : lecture écran éteint, notification média complète et déverrouillage" to ChangelogTranslation(
    "Video: screen-off playback, full media notification and unlock fix",
    "Screen-off video playback: a `mediaPlayback` foreground service follows actual playback of YouTube videos and `<video>` tags and keeps network access available once the activity stops (without it Android cuts DNS and downloading, so the video stopped at the end of its buffer), while a partial wake lock keeps the CPU awake. Its notification is a `MediaStyle` media card backed by a `MediaSessionCompat` — visible even without `POST_NOTIFICATIONS` — showing the video title, channel, poster and a working pause button (the article title and poster for a local `<video>`). On wake and unlock, the WebView stays visible while the player is composed: YouTube no longer pauses; leaving the app with the screen on still pauses it, and the YouTube logo opens the watch page outside the WebView."
    ),
    "2026-12-17|23:33|Bouton descendre : l'arrêt compte les favoris et Read later" to ChangelogTranslation(
    "Go-to-bottom arrow: the stop includes favorites and Read later",
    "The lists' go-to-bottom arrow stopped at the last unread while skipping starred articles or ones in \u201CRead later\u201D: it therefore stopped above them. They stay unread after a bulk marking, so they now count like the others and the stop goes down to the list's actual last unread."
    ),
    "2026-12-17|23:17|Lecture vidéo écran éteint et corrections d'audit" to ChangelogTranslation(
    "Screen-off video playback and audit fixes",
    "Screen-off video: sound continues with the screen off (partial wake lock released on pause or end), the player pauses when leaving the app with the screen on, and the YouTube logo opens the watch page outside the WebView; fixes for the 15 other audit points.\n\n" +
        "- Feedly reconciliation: an unreachable profile makes enumeration impossible and no longer stores a watermark or a full-check date.\n" +
        "- Read later: empty contents contradicting non-empty IDs no longer wipe the list, and deleting an account forgets its hash and reconciliation caches.\n" +
        "- Statistics: one row per opening (update and insert in one transaction, single save after ON_STOP).\n" +
        "- 'Mark all as read': a mixed local + cloud folder marks local feeds directly and keeps one bulk row per cloud feed.\n" +
        "- Merged folders: a refused rename restores the old name on accounts already renamed.\n" +
        "- Display: dates, labels and sorting follow the app language; 'Home' and 'favorite' are translated; rule banners accumulate instead of replacing each other; a refused favicon pass is no longer remembered for a month.\n" +
        "- Robustness: a Keystore failure refuses plaintext tokens, Miniflux and NewsBlur logins read under a cap, widget configuration checks its provider, release lint is enabled again (with string format fixes) and 231 unused imports are removed."
    ),
    "2026-12-17|14:14|Flèche « descendre » : descente rapide et arrivée complète" to ChangelogTranslation(
    "“Go to bottom” arrow: fast descent and full arrival",
    "On a list of several hundred articles, the bottom arrow waited three seconds and loaded pages for nothing before starting: the check for an older unread article counted the oldest already-loaded article itself as “older”. It now requests a page only when one is really missing, and the animated descent is time-bounded like the scroll to top instead of using `animateScrollToItem` over long lists."
    ),
    "2026-12-17|09:14|Corrections d'audit : comptes, file montante, sauvegarde et affichage" to ChangelogTranslation(
    "Audit fixes: accounts, outgoing queue, backup and display",
    "Fixes for the 14 audit findings.\n\n" +
        "- Feeds and folders from an old database (owner written as “feedly”) are attached to the migrated account, so shared-feed ownership and account deletion find them again.\n" +
        "- Backup: a file exported without tokens no longer replaces the device's accounts.\n" +
        "- SQLite: identifiers are split in chunks of 500 in image batches and feed moves; deleting an account only removes it from the registry once the database is cleaned.\n" +
        "- Outgoing queue: undo separates two actions in the same millisecond by queue order, “mark all read” sends nothing when no article is marked, and backfill no longer reads the queue on every page.\n" +
        "- Accounts: 429s are tracked per account (two Inoreader accounts no longer overwrite each other), the Inoreader IDs dialog lets you pick the account, and rapid read/star toggles are serialized.\n" +
        "- Display: “Yesterday” handles daylight saving time, date formats are cached, text-style patterns are precompiled, and Miniflux/FreshRSS server entry shares a single URL normalisation."
    ),
    "2026-12-17|02:20|Ajout d'un flux depuis une vidéo ou un Short YouTube ou un tweet" to ChangelogTranslation(
    "Adding a feed from a YouTube video or Short, or a tweet",
    "Pasting a YouTube video or Short URL into the add-feed field adds the RSS feed of the channel that published it; pasting a tweet URL adds its X account's timeline, normalised to `x.com/<account>`. When the tweet URL has no handle (`x.com/i/status/…`), the fxtwitter relay finds its author. The resolution applies whichever PressIA account is chosen (Local or aggregator): an aggregator receives the resolved feed address, and the account choice is still offered when several accounts are configured."
    ),
    "2026-12-17|01:39|Miniflux et NewsBlur : deux agrégateurs cloud de plus" to ChangelogTranslation(
    "Miniflux and NewsBlur: two more cloud aggregators",
    "Two new services connect in Accounts, with folders, subscriptions, read/unread, favorites and undoable bulk marking.\n\n" +
        "- Miniflux: self-hosted server (native REST API), sign-in with username and password (an API key with a unique description is created and only that is kept) or with an API key; folders created, renamed and deleted on the account (feeds are moved to another folder first, since deleting a folder also deletes its feeds; refused if it is the last folder), feeds added or removed on the account; a move to “Feeds without folder” is refused (Miniflux always files feeds in a folder).\n" +
        "- NewsBlur: sign-in with username and password (only the session cookie is kept), folders, feeds, read/unread marking and favorites (“Saved stories”) synced; nested folders are shown at the first level and their deletion is refused.\n" +
        "- Both services feed their own favorites set (“Favorites - Miniflux”, “Favorites - NewsBlur”), share the feed URL identity with the other accounts (a feed followed by several accounts stays on a single row) and go through the same rules and sync."
    ),
    "2026-12-17|00:01|Audit de contrôle : flux partagés, ajout de flux, journal et migration Room" to ChangelogTranslation(
    "Follow-up audit: shared feeds, feed adding, journal and Room migration",
    "Fixes for the remaining audit points.\n\nA feed shared between two accounts now keeps its first owner's folder even when that owner has not filed it anywhere (the folder no longer jumps on every sync). Adding a feed immediately applies active rules and refreshes widgets. A permanent queue refusal is logged with the account's full label, so the feed's status can find it. Widgets wait for their refresh to finish before returning (no loss if the process dies right after a read). Per-folder statistics distinguish same-named folders by service, and an instrumented test checks the full Room migration chain v1 → v12."
    ),
    "2026-12-16|23:28|Corrections d'audit : comptes, règles, widgets et statistiques" to ChangelogTranslation(
    "Audit fixes: accounts, rules, widgets and statistics",
    "Various reliability and display fixes.\n\nInoreader application IDs entered for OAuth are only saved after a successful exchange: a wrong entry no longer breaks every Inoreader account. The account registry no longer holds its lock during network calls when adding an account, and a new account's backfill preserves the owner of a shared feed. Applying rules is serialized (highlights and notifications no longer overlap) and a rule notification opens the right search on a cold start. Local feed articles no longer clutter the outgoing queue. Widgets update after deleting an account or feed and after the first sync, and their refreshes are coalesced during fast reading. Per-feed statistics no longer merge two same-named feeds and no longer divide by zero. Rule notifications update their intent, two accessibility labels are translated and the Room schema is exported."
    ),
    "2026-12-16|01:20|Lecture vocale : la notification média réutilise l'activité ouverte" to ChangelogTranslation(
    "Speech playback: the media notification reuses the open activity",
    "Opening the article from the media notification during playback created a second activity with its own inactive playback session: the playback bar looked closed and its button did not control the ongoing playback. `MainActivity` is now `singleTop` in the manifest and the notification intent uses a distinct request code: the already open activity receives the tap and finds the ongoing session."
    ),
    "2026-12-16|01:13|Lecture vocale : la notification rouvre l'article sans couper la lecture, boutons réparés" to ChangelogTranslation(
    "Speech playback: the notification reopens the article without stopping playback, buttons fixed",
    "Tapping the media notification stacked a second activity (playback bar closed, fresh inactive session) and a second article page whose closing cut the playback: the intent reuses the already open activity and navigation does not move when the article being read is already shown. The notification's previous / play-pause / next buttons now go through a receiver of PressIA's own (AndroidX's `MediaButtonReceiver` requires a media service PressIA does not have): play, pause and article switching respond again."
    ),
    "2026-12-16|01:06|Lecture vocale : la carte média du volet n'est plus bloquée par la permission de notifications" to ChangelogTranslation(
    "Speech playback: the shade media card is no longer blocked by the notification permission",
    "Article audio playback showed its controls neither in the notification shade nor in the status bar when the app lacked the notification permission (Android 13+): PressIA only asks for it for rule notifications, and a guard in the app blocked the media notification even though the system exempts it. It is now posted without that condition; the system only shows it if the user has not turned off the app's notifications."
    ),
    "2026-12-16|00:48|Articles YouTube : vidéo en tête et description mise en forme" to ChangelogTranslation(
    "YouTube articles: video at the top and description formatted",
    "A YouTube channel feed only carries the description: the video is absent from the HTML and the article opened without it. It is now taken from the entry link and shown at the top of the article, without a duplicate when the feed already embeds its video. The description, delivered as plain text, keeps its paragraphs and line breaks, its separator lines (____), its clickable web addresses and hashtags (the hashtag page on YouTube), and isolated heading lines become subheadings; article text also gets a bit more breathing room between paragraphs."
    ),
    "2026-12-15|23:56|Widgets d'écran : articles non lus, compteur et actualisation" to ChangelogTranslation(
    "On-screen widgets: unread articles, counter and refresh",
    "Two PressIA home screen widgets and their refresh.\n\n" +
        "- Large widget: the latest unread articles from everything, a rule, a feed or a folder, or from the last X hours (1, 3, 6, 12 or 24 h), in a scrolling list; adjustable appearance (opacity, background colour, text colour, title and source sizes, corner radius 0 to 60 dp, titles on 1, 2 or 3 lines, title shown or hidden, 1 to 100 articles); free title.\n" +
        "- Small counter widget: the unread count for everything or a feed / folder, with a free title shown or hidden, adjustable font and font size, and the same appearance.\n" +
        "- Refresh: the button starts a real background sync (WorkManager) and spins until it finishes; a read article leaves the widget, and widgets refresh after any read, marking or sync.\n" +
        "- Configuration: a live preview and compact controls; widget configurations travel in the Options section of the backup."
    ),
    "2026-12-15|02:28|Audit : sauvegarde chiffrée, pagination du balayage et corrections" to ChangelogTranslation(
    "Audit: encrypted backup, paginated swiping and fixes",
    "Fixes from the full repository audit.\n\n" +
        "- Backup: the account registry and legacy token are decrypted on export when tokens are included, then sealed again on import; restoring a file with tokens works and no longer wipes local accounts.\n" +
        "- Feedly: the sign-in page web storage is cleared when it opens; an old token no longer reconnects the previous account.\n" +
        "- Expired session: updating the alert registry takes its dedicated lock; a concurrent sign-in no longer loses another account's alert.\n" +
        "- Articles: only http/https URLs open outside the app (body links and the “Open in browser” button).\n" +
        "- Reconciliation: a queued “mark all read” is no longer reopened by the read delta.\n" +
        "- Article swiping: the neighbour list is loaded by pages (capped at 4,000 IDs) instead of reloading everything at each edge.\n" +
        "- The Feedly content fallback is bounded (pages and stagnation); FreshRSS, Instapaper and oEmbed responses are read under a cap; the auto-backup fingerprint follows the read cutoff; Favorites restart from the first page when the scope changes; the Keystore key is kept in memory; the two notifiers share their code and dead imports were removed.\n" +
        "- Import: a non-text token in the file is skipped instead of making the restore fail.\n" +
        "- Feedly: creating an empty folder puts the feed back in its original folder without also leaving it in the new one.\n" +
        "- The Instapaper password and application secret keys are encrypted at rest by the Keystore, decrypted on export with tokens and sealed again on import.\n" +
        "- Speech: an engine error closes the notification and releases the media session.\n" +
        "- Journal: a feed's state no longer shows another account's error.\n" +
        "- Lost thumbnails: a failed re-download is retried on the next sync of the session.\n" +
        "- External opening: a non-web link is no longer marked read without opening anything; Favorites reset their pagination before the query and dead imports in the Stats screen were removed."
    ),
    "2026-12-15|01:33|Notification des nouveaux articles reçus en arrière-plan" to ChangelogTranslation(
    "New-article notification for background sync",
    "The silent background sync can now report what it received.\n" +
        "\n" +
        "- New setting in Settings, next to “Background sync”: “Notify me of new articles”. A background pass that receives at least one new article posts a system notification (“New articles”, with their count); tapping it opens PressIA.\n" +
        "- Off by default; Android 13+ asks for the permission when it is turned on. The notification is not posted if the app's notifications are turned off in the system.\n" +
        "- The setting follows backup and restore (`background_sync_notify`), and does not change manual syncs or those with the app open."
    ),
    "2026-12-15|00:59|Règles par notification, jetons chiffrés, lecture pilotée depuis le volet" to ChangelogTranslation(
    "Rule notifications, encrypted tokens, playback from the shade",
    "Three additions since 1.58.\n" +
        "\n" +
        "- Rules have two separate settings: the in-app banner, and a system notification (even with the app closed) that opens the rule's search when tapped. Android 13+ asks for the permission when it is turned on.\n" +
        "- Account tokens are encrypted at rest by the Android Keystore: a copied preferences file no longer holds a readable token. A backup restored on another device cannot decrypt them — accounts must be reconnected.\n" +
        "- Article playback is controlled from the notification shade and the lock screen (play / pause, previous / next article), with the article title; tapping the notification reopens the article being read. It keeps going on the lock screen and in the background, but without a foreground service: it stops if Android closes the app."
    ),
    "2026-12-14|01:39|Images : un article lu ne déclenche plus de téléchargement" to ChangelogTranslation(
    "Images: a read article no longer triggers downloads",
    "The images of an already read article were no longer shown anywhere, yet sync kept downloading them in the background: the pass retried endlessly addresses nobody needed, and read articles took the queue ahead of unread ones.\n" +
        "\n" +
        "- The image pass now only takes unread articles (`imageCached = 0 AND unread = 1`, next pages included); the sweep for thumbnails missing from disk follows the same rule.\n" +
        "- A read article's images now arrive when it is opened, as before (local file if present, network otherwise).\n" +
        "- An article switched back to unread returns to the queue; its `imageCached` flag may stay at 0 while it is read, without blocking anything.\n" +
        "- No migration: the filter is added to the queries, the index on `imageCached` stays the same."
    ),
    "2026-12-14|01:20|Sélection de texte : les actions passent par le menu du système" to ChangelogTranslation(
    "Text selection: the actions move to the system menu",
    "Compose 1.12 draws the selection menu itself: the app now draws its own, keeping the system entries and adding its own.\n" +
        "\n" +
        "- The menu keeps the system text commands and other apps' actions (Google Translate's \"Translate\", for example), then adds the three reading actions: Search the app, Search the web, Translate.\n" +
        "- Those actions only arrive if the manifest declares them (`<queries>`): since Android 11 the system hides other apps, and the menu showed none.\n" +
        "- The selected text is read directly, without going through the clipboard.\n" +
        "- Translation keeps the text structure: title, subheadings, bullets and quotes each go on their own line, marked as such.\n" +
        "- The home-made bar and the experimental Compose flag that kept it alive are gone."
    ),
    "2026-12-12|23:53|Sélection d'article : le menu reste après « Tout sélectionner »" to ChangelogTranslation(
    "Article selection: the menu stays after “Select all”",
    "The article selection menu (long press) closed as soon as “Select all” was tapped: you had to press the text again to copy, search or translate. It now stays open, placed on the full selection, so you can go straight on to an action."
    ),
    "2026-12-12|23:25|Interface multilingue : six langues" to ChangelogTranslation(
    "Multilingual interface: six languages",
    "Full translation of the interface, using Android resources.\n" +
        "\n" +
        "- Languages added: English, Spanish, German, Italian and Portuguese; French remains the original language. The whole interface goes through resources, sync messages and errors included.\n" +
        "- Settings → “Language”: system or one of the six languages. Android 13+ goes through `LocaleManager` (the choice also appears in the system settings); earlier versions use a preferences mirror, kept up to date during the session.\n" +
        "- Dates, times, sizes, durations and reading voices follow the chosen language; the changelog and the six READMEs are translated too."
    ),
    "2026-12-11|01:41|Audit : comptes et « Read later » extraits, quinze corrections" to ChangelogTranslation(
    "Audit: accounts and “Read later” extracted, fifteen fixes",
    "Full repository audit, then fixes.\n" +
        "\n" +
        "Split:\n" +
        "- `AccountService`: account registry, tokens, Inoreader renewal and expired sessions; its three locks now live there.\n" +
        "- `ReadLaterService`: accounts' “Read later” table, its fingerprint and its lock.\n" +
        "- `PressRepository` no longer touches accounts, expired sessions or “Read later” fingerprints directly; backup import and auto-backup go through the services.\n" +
        "\n" +
        "Fixes:\n" +
        "- Image pass read page by page (`published, id` cursor): the library and all its URLs are no longer held in memory.\n" +
        "- “Mark all read” decides about favorites under the articles lock; undo goes through the `readAt` mark, without keeping the list, and updates no longer touch articles already read.\n" +
        "- Renaming a merged folder: stops at the account's first refusal.\n" +
        "- Deleting an account offline: no more serial network calls under the sync lock.\n" +
        "- Batched OPML import: no more full-table scans per feed.\n" +
        "- Auto-backup fingerprint computed before the export.\n" +
        "- End of sync shared by the normal sync and the first connection.\n" +
        "- Novelty counter without duplicates, date formatters reused per thread, dead code removed.\n" +
        "- Instrumented tests: account lifecycle (shared feed, deletion, “Read later” fallback) and bulk-mark undo."
    ),
    "2026-12-11|00:11|Journal : encodage de l'entrée 1.50 corrigé" to ChangelogTranslation(
    "Journal: encoding of the 1.50 entry fixed",
    "The accents in the 1.50 journal entry (backup import, images, eye, rules, scrollbar) had been replaced by the U+FFFD replacement character since it was added: “fusionn?” instead of “fusionné”. The text is rewritten with its accents, and “œil” is restored."
    ),
    "2026-12-11|00:00|Découpage interne : la passe images sort du dépôt" to ChangelogTranslation(
    "Internal split: the image pass leaves the repository",
    "Continuation of the 1.51 split. `PressRepository` goes from about 4,020 to 3,780 lines; the image lock changes owner.\n" +
        "\n" +
        "- `ImagePass` owns the image pass and its lock: declared thumbnails, body images, Coil preloading, listing of missing thumbnail files, failures and report. The repository keeps `syncImagesSafely` as a delegation and the `imageFailures` / `imagesInterrupted` properties read by the screen.\n" +
        "- Marking “this article's images present” touches the same row as `storeArticles`: it stays under the articles lock, provided by a callback (`markCached`). The component never receives `articlesMutex`.\n" +
        "- The sync log and the network permission (“Offline images”, “Wi-Fi only”) are injected; “Clear cache” resets the audit via `resetAudit()`.\n" +
        "- Verified: 234 unit tests, 41 instrumented tests (including the two concurrency tests), debug and release APK."
    ),
    "2026-12-10|21:39|Recherche : l'œil « non-lus » est mémorisé" to ChangelogTranslation(
    "Search: the “unread” eye is remembered",
    "The Search screen filter was lost on every close (it went back to “all results”). It now lives in the `search_unread_only` preference, like the lists' eye: it survives a restart and follows a backup."
    ),
    "2026-12-10|09:33|Découpage interne : dossiers, recherche, stats, cache et favicons sortis du dépôt" to ChangelogTranslation(
    "Internal split: folders, search, stats, cache and favicons leave the repository",
    "Refactoring without behaviour change: `PressRepository` goes from about 5,600 to 4,190 lines, and the locks stay with it.\n" +
        "\n" +
        "- Pure sync rules moved to `PressPlanning.kt` (history windows, push queue, folders, quotas) and `PressText.kt` (formats, stats, FTS); `buildDatabase` in `Database.kt`. No lock moved.\n" +
        "- `FolderService`: folders (creation on the account, rename, delete, move, order) and subscriptions reading. It receives the account registry and the provider factory, not their locks.\n" +
        "- `SearchService` (FTS4 index and raw SQL), `StatsService` (statistics and reset), `DbMaintenance` (cache measurement, `VACUUM`) and `FaviconService` (monthly pass, preloading): no sync lock taken.\n" +
        "- The repository's public methods are kept as one-line delegations: the interface and the instrumented tests do not change. `applyRules`, the articles (`articlesMutex`), the sync and the account registry stay in the repository.\n" +
        "- Verified: 234 unit tests, 39 instrumented tests on the dedicated emulator, debug and release APK.\n" +
        "\n" +
        "Not kept: splitting the push queue and the image pass, which own the `pushMutex` and `imagesMutex` locks; that will be a separate step, with a concurrency test."
    ),
    "2026-12-10|00:36|Import de sauvegarde : comptes fusionnés, flux sans propriétaire écartés" to ChangelogTranslation(
    "Backup import: accounts merged, ownerless feeds discarded",
    "Fixes from the repository audit.\n" +
        "\n" +
        "- Importing a backup with tokens: the account registry is **merged** with the device's instead of being replaced. An account connected from the backup is no longer erased (its feeds stayed ownerless: never synced again, and impossible to “disconnect”). A cloud feed is imported only if its account exists on the device; its account id follows the device's when the token changed (same user). Tests added.\n" +
        "- Image pass: listing thumbnails whose file disappeared from disk no longer happens on every sync (two `exists()` per URL across the library) but once per launch, or after clearing the cache.\n" +
        "- “Unread only” eye: the preference is written in a single DataStore update; two quick toggles on two feeds no longer lose one of the choices.\n" +
        "- Rules: clearing highlights is under the articles lock, like setting them (saving a rule during a sync could re-apply an erased mark). The pass is covered by a test on a real database.\n" +
        "- Scrollbar: a single implementation (article, lists, journal); the journal's, which still used the old item-count computation, now counts pixels like the others.\n" +
        "- Speech: five never-called accessors removed. Opening an article: one query for the feed name (two before). “Clear cache” no longer clears the image cache twice."
    ),
    "2026-12-09|23:48|Read later : plus de marques perdues, « Tout marquer lu » plus annulé, flux locaux allégés" to ChangelogTranslation(
    "Read later: no more lost marks, “Mark all read” no longer undone, lighter local feeds",
    "Verification of the audit points, then fixes for those that held.\n" +
        "\n" +
        "- “Read later”: the table's fingerprint is cleared **before** the local marks are erased. A process kill between the two left articles unmarked and the fingerprint unchanged, so they were never re-imported — the list stayed empty until the slightest server-side change.\n" +
        "- Reconciliation: a “mark all read” still in the queue no longer opens the re-opening of the articles it covers. The server has not seen it yet and reports them unread: re-opening them cancelled the user's action when the push failed (429, disconnection, 5xx). Test extended.\n" +
        "- Local feeds: the XML document is no longer parsed twice (articles then title), and the regular expressions (entry image, image extension, charset, first image of an account entry) are compiled once instead of once per article.\n" +
        "- Local feeds: two different entries that land on the same `hashCode` no longer overwrite each other on save (the second is suffixed); a genuinely repeated entry keeps the same id.\n" +
        "- X accounts: punctuation following a URL (“./page). ”) stays in the text instead of disappearing. Test added.\n" +
        "- Backup: `expired_accounts` removed from the options — it was always filtered out on export as on import, so never written.\n" +
        "\n" +
        "Not kept after verification: the duplicated URL encoder between OAuth and Instapaper (one encodes the space as `%20`, the other as `+`, for a form body), and the unconsumed “unread” in `undoneReadRows` (the queue is emptied between two pages, the final state stays correct)."
    ),
    "2026-12-09|17:24|Images AVIF : proxy refusé, repli sur l'origine et décodage" to ChangelogTranslation(
    "AVIF images: proxy refused, fallback to origin and decoding",
    "FrAndroid serves its AVIF images through a resize proxy that refuses them (HTTP 400): the thumbnail was requested again on every sync and stayed missing.\n" +
        "\n" +
        "- An AVIF refused by the proxy (4xx) is requested again from its origin, without the resize request (`avifOriginUrl`, `avifOriginInterceptor`, applied to the thumbnail pass as to the body image cache).\n" +
        "- Decoding with `ImageDecoder` (Android 12+) at the displayed size, for the thumbnail as for body images (Coil decoder): `BitmapFactory` returns the dimensions of a large AVIF but refuses to decode it, subsampled or whole.\n" +
        "- Before Android 12 the format is unknown to the system: the image failure detail says “AVIF not supported”.\n" +
        "- Limit: the emulator's AV1 decoder refuses frames wider than 4,000 px (5000×3713 checked); the image stays unfetched.\n" +
        "- Tests: AVIF detection, origin address of an AVIF behind a proxy (and the cases where there is nothing to retry).\n" +
        "\n" +
        "Verified on the emulator: no more “HTTP 400” lines for AVIFs, a 640 KB AVIF thumbnail re-decoded after deleting the local file, and the 5000×3713 image still refused by the system decoder."
    ),
    "2026-12-09||Recherche : estompage immédiat des articles lus, bandeau des règles vers la recherche" to ChangelogTranslation(
    "Search: read articles dimmed immediately, rules banner goes to search",
    "Two read/unread display slowdowns, in search results and when opening an article.\n" +
        "\n" +
        "- “Mark most recent / oldest as read” long-press menu: the action went out, but the lines in the search results stayed in bold. That screen shows a snapshot of the results, which does not follow the main stream; it is now updated in place, even before the push to the account (which would have delayed it by several seconds), and reread when the eye shows only unread items.\n" +
        "- Opening an article marks it read **immediately**, before parsing its HTML: the write waited for the page decoding (up to 300 KB) and two queries, so that returning quickly to the list left the line bold one more second before dimming.\n" +
        "- “Rule “X”: n new articles” banner: “See” now opens the **rule's search** (its query, its scope, the “include body” option) instead of the Rules page. Each rule has **its own banner**: “See” and the cross only close that one, the others stay; the banner is no longer cleared by a sync with no novelty, which sometimes removed it before one had seen it (and the text no longer says “newcomers”). It only appears on content lists — Home, folder, feed, “All articles” — never over an article or a utility screen, and it goes **behind the menu** when the drawer is open (it used to show on top of it, buttons included).\n" +
        "- Rule banners: **three and a half** on screen, the fourth half cut showing there are others — the rest on scroll (six notifying rules took a third of the list); they fade in with the page when returning to a list, instead of appearing before it. Closing a banner no longer lights the press effect on another (Compose reused the slot of the removed banner for its neighbour).\n" +
        "- Rules page: one card per rule shortened by a quarter — the switch alone carries the active state (the “Active” mention repeated it), criteria and actions fit on one line and the buttons are at reduced height.\n" +
        "- Scrollbar: on a page whose items all start on screen, even the last one cut, it never showed (seven rule cards all thought themselves visible). Its length now counts pixels, not item count — the Rules page, subscriptions and journal benefit.\n" +
        "- New rule: the “Name” field opens with the searched text already written, instead of empty (“nvidia”, “RTX”… that is almost always what one puts there)."
    ),
    "2026-12-09||Dépendances à jour et ressources élaguées à l'emballage" to ChangelogTranslation(
    "Dependencies up to date and resources trimmed at packaging",
    "No screen change: these are the bricks under the app following their current version, and the release APK now keeps only the resources actually used (lint: NotShrinkingResources).\n" +
        "\n" +
        "- AndroidX: core 1.19, lifecycle 2.11, activity 1.13, navigation 2.10, browser 1.10, DataStore 1.3, WorkManager 2.12 (tests: junit-ext 1.3, runner 1.7).\n" +
        "- Network: Retrofit 3, OkHttp 5, kotlinx-serialization 1.13, coroutines 1.11. Accounts, sync, images and “read later” tables checked in release.\n" +
        "- Jsoup 1.24: the Readability extraction grouped paragraphs with `+=` on a node list, a form the new version types differently; the node is added explicitly, behaviour unchanged."
    ),
    "2026-12-08||Désabonnement : un compte injoignable n'est plus pris pour un abonné" to ChangelogTranslation(
    "Unsubscribe: an unreachable account is no longer taken for a subscriber",
    "Deleting a feed had no effect when an account did not answer during the operation (expired session, quota reached, sync in progress): PressIA took this silence for “this account follows the feed”.\n" +
        "\n" +
        "- The feed then looked “followed by several accounts”, with a phantom account in the choice window. The removal went to an account that did not subscribe to it; its refusal cancelled everything, including the deletion on the device, and the feed stayed displayed.\n" +
        "- Only the accounts that **confirmed** following the feed are now kept. The account owning the local row is still tried when a check failed, so as not to forget to remove it there: a feed it really follows therefore does not come back at the next sync.\n" +
        "- The message no longer talks about an account that could not be queried as a subscriber: a refusal is now named for the account that actually refused."
    ),
    "2026-12-09|00:48|Écouter l'article : lecture vocale, pause et vitesse" to ChangelogTranslation(
    "Listen to the article: speech, pause and speed",
    "**Once the option is enabled**, a headphone button at the bottom right of the article screen starts reading with the system's speech synthesis (the TTS engine installed on the device) — nothing is sent over the network.\n" +
        "\n" +
        "- The title, paragraphs and table contents are read; images and videos stay silent. The text is split at sentence ends, so no word is cut.\n" +
        "- The control bar offers play/pause, the **speed choice** in a list (steps from 0.5× to 2×, remembered) and stop. At the end of the article the bar stays open and the icon becomes “read again” (reading no longer closes by itself). Pause stops the engine and resumes at the start of the current chunk (a few sentences): that is Android's limit, which exposes no real pause.\n" +
        "- **The voice is chosen** in Settings → In an article → “Reading voice”: engine shown, filters by language, installed voices sorted by quality with their start-up, their mode (offline or network), their language code and their identifier, and a **listenable sample** for each (at the set speed and pitch). “Automatic”, first and highlighted, **shows the voice the engine will designate** (quality, mode, identifier) and why: it is its default choice for the device language, which PressIA does not replace.\n" +
        "- The **voice pitch** is also set in Settings (0.8 to 1.2, 1.0 by default) and applies to all articles.\n" +
        "- **Leaving the article cuts the sound immediately**, but the session stays open: opening another article restarts reading on it.\n" +
        "- The “**Chain the next article (older)**” setting, off by default, announces “Next article” and moves to the next in the list at the end of reading, until the last one.\n" +
        "- The language is the device's; without a synthesis engine (or without a voice for that language), a message says so.\n" +
        "- The option is **off by default** (Settings → In an article → “Listen to the article (speech synthesis)”): without it, the article screen shows no headphone button."
    ),
    "2026-12-07|17:19|Journal : le gras et le code des messages de commit sont rendus" to ChangelogTranslation(
    "Journal: bold and code from commit messages are rendered",
    "The journal details reuse the commit messages, written in Markdown: the markers stayed visible around “404” and “api.fxtwitter.com”. Bold (between double asterisks) now shows in bold and code (between backticks) in a monospaced font; an unclosed marker stays plain. Search still highlights the term on the text once cleaned."
    ),
    "2026-12-07|16:39|Informations du flux : adresses, provenance et état de synchronisation" to ChangelogTranslation(
    "Feed information: addresses, origin and sync status",
    "The “⋮” menu of a feed no longer says “Sync status” but “Feed information”: the window adds, above the status (last success, last error and its cause), the feed title, its site address, its feed address and its origin — “Local feed” or the aggregator account. Both addresses are links: they open in the browser. An article's long-press menu also leads to this information (from “All articles” as from other lists), and a feed's from Home."
    ),
    "2026-12-07|16:02|Compte X : deux nouvelles tentatives à l'ajout, puis une seule par passe" to ChangelogTranslation(
    "X account: two new retries when adding, then only one per pass",
    "The `api.fxtwitter.com` relay sometimes returns **404** while the account exists (its own fetch from X fails at times: measured 4 times out of 10). PressIA took this 404 as final and announced “X account not found”, without retrying — a feed added this way stayed empty.\n" +
        "\n" +
        "**When adding an X feed**, reading now retries twice, 1.5 s apart. If the relay still answers 404 after the three attempts, the message says so: “X account @… not found after 3 attempts (account does not exist or X relay failing)” — instead of making one believe the address is wrong.\n" +
        "\n" +
        "Subsequent syncs, however, try **once**: extra attempts must not multiply relay requests on every pass. Other codes keep their meaning (429: too many requests; 5xx: relay failure)."
    ),
    "2026-12-07|17:00|Sauvegarde : le fichier est lu avant le choix, et un import ne détruit plus rien" to ChangelogTranslation(
    "Backup: the file is read before the choice, and an import no longer destroys anything",
    "**Restore** opens the file before asking what to restore: the window no longer shows a standard list but the sections actually present in the file (“Options”, “Statistics”, “Accounts and feeds”, “Favorites and read”, “Rules”), with its version and date, and says whether the sign-in tokens are there or not — the import's “Include tokens” checkbox, which did nothing, disappears. A newer file, truncated or not from PressIA, is refused before any write.\n" +
        "\n" +
        "An import no longer empties the sync journal (it is neither exported nor restored), and the account mirror (`provider`) is restored only with the tokens: a file coming from a device with no account can no longer make the model believe it has switched to local RSS and empty the push queue. Reads from a file without an article id are discarded, the report only counts states applied or queued, and an interrupted import says so (“some sections may have been applied”).\n" +
        "\n" +
        "**Export**: truncating write (`wt` — a shorter file no longer leaves the end of the old one) and under the sync lock (the file no longer mixes two states). Auto-backup sets its marker after a successful Google restore: a library emptied afterwards no longer comes back on the next launch."
    ),
    "2026-12-07|01:14|Ajout d'un flux depuis l'URL d'un site, et « Rechercher dans l'application » réparé" to ChangelogTranslation(
    "Adding a feed from a site URL, and “Search in the app” fixed",
    "**Adding a feed.** Pasting a site's address (rather than its feed's) now looks for the feeds the page announces, instead of answering “not an RSS feed”.\n" +
        "\n" +
        "- Discovery reads the standard `<head>` declarations (`<link rel=\"alternate\" type=\"application/rss+xml\">`, Atom and JSON Feed); relative addresses are resolved against the page (and its final address after redirects), duplicates discarded.\n" +
        "- When the page announces **several** feeds (articles, comments, podcast…), they are offered for ticking, all ticked from the start: you add the one you want, or several at once.\n" +
        "- An already valid feed is added directly (no choice to make), and a page without a feed says so clearly instead of announcing an empty addition.\n" +
        "- Discovery only applies to **local feeds**: Feedly, Inoreader and FreshRSS resolve a site's address themselves.\n" +
        "- No conventional paths tried (`/feed`, `/rss.xml`…): each attempt is one more request on a site that may have no feed at all.\n" +
        "\n" +
        "**Search in the app.** Preparing the Search screen (`prepareSearch`, opening from a menu) clears the previous query since 1.44. The selection menu action, however, wrote the chosen text **before** calling that preparation: it was erased, and `runSearch` exited without launching anything — Search screen open, empty field, no results.\n" +
        "\n" +
        "The selection text is now written after the scope preparation, then the search starts. Instrumented test: long press on the body, “Search in the app”, the results line appears and the field indeed carries the selection."
    ),
    "2026-12-07|00:47|Audit : « tout marquer lu » n'était plus perdu, une synchro annulée ne se croit plus à jour" to ChangelogTranslation(
    "Audit: “mark all read” is no longer lost, a cancelled sync no longer thinks it is up to date",
    "A full code audit found about twenty defects, fixed here.\n" +
        "\n" +
        "- “Mark all read” (“All articles” view) now goes out as **one line per account**: an account with an expired session keeps its line queued until it reconnects. Before, the single line was removed as soon as one account had answered — the expired account never learned about the marking, and reconciliation reopened on reconnection every article the user had just marked read.\n" +
        "- A **cancelled** sync (sign-out, account change) no longer continues its pipeline: it no longer declares itself “up to date”, and the next pass is no longer skipped.\n" +
        "- Local feeds are received **batch by batch**: a park of local feeds no longer returned tens of thousands of articles at once (up to OutOfMemoryError). The feed log is no longer overwritten by an overlapping pass.\n" +
        "- Unread enumerations are **bounded** (pages and ids): a cyclic server no longer makes “mark all read” loop forever.\n" +
        "- A service's “Read later” is erased on **all** its articles: a feed followed by two services kept the mark of the one that had removed it.\n" +
        "- A list thumbnail is no longer looked up on disk on every recomposition (it was, three times per row, on the UI thread).\n" +
        "- Connecting to a FreshRSS server **over HTTP** asks for confirmation: the password and token travel in clear there.\n" +
        "- The sync journal is no longer exported (it claimed “never exported” but went out in the backup file).\n" +
        "- **Accessibility**: thumbnails and article images, which open the viewer, are announced (“Article image”, “Image full screen”) instead of staying silent.\n" +
        "- **Inoreader**: a feed whose address carries `?` or `#` (Google News, WordPress `?feed=…`) arrived truncated at the server and never brought back its articles; both characters are now escaped in the path.\n" +
        "- **Feed dates**: Atom (WordPress) writes `updated` before `published`; publication wins, whatever the order. A date outside the calendar is left unknown instead of slipping (2026-13-01 → 2027).\n" +
        "- **Article swipe**: the source screen's list (Favorites, Search, Duplicates) lives with the navigation entry — it survives a detour and is no longer used for the next article opened elsewhere.\n" +
        "- **Read later**: clearing a service uses the favorites index (it scanned the whole table, HTML included); bulk marking and lists sent as `IN (…)` are chunked, and a folder's queries go through a subquery (no more limit around 1,000 feeds).\n" +
        "- **Rules** set their favorites in one batch (one write per chunk, one push) instead of a round trip per article.\n" +
        "- An **article deleted** while you were elsewhere returns to the list instead of leaving a blank screen; the “finger on the player” flag is reset when the article body is replaced.\n" +
        "- The “Search” brackets opened from a menu cancel the in-flight search; the count of OPML-imported folders no longer counts reused folders.\n" +
        "- Misc: OAuth responses closed and **read under a cap**, OAuth security state per service, authority boundary on the OAuth return, OAuth link not replayed after a process death, bounded id cache, full HTML escaping, stable keys in the journal and duplicates lists, HTTP status tested before reading the body, search no longer keeping a stale query, eye and search no longer clashing, a deleted account no longer sends its pending actions to the twin account, no feed address in system logs."
    ),
    "2026-12-06|01:33|Favicons : une passe par mois, plus de reprise quotidienne" to ChangelogTranslation(
    "Favicons: one pass per month, no more daily restart",
    "An icon missing from the cache no longer restarts a favicon pass every day (a site that never serves one restarted it endlessly, visible at the end of every sync): the pass only happens on first use, when a feed arrives, when the cache is cleared, once a month, or on “Refresh favicons”. Missing icons reload by themselves when lists are displayed."
    ),
    "2026-12-06|00:40|Comptes X/Twitter : suivre un compte comme un flux local" to ChangelogTranslation(
    "X/Twitter accounts: follow an account like a local feed",
    "An address x.com/<account> (or twitter.com) is added like any local feed and its recent posts become articles: text, clickable links, photos and video thumbnail, author, date and link to the post. X no longer offers an RSS feed and its API requires a paid token: reading goes through the public relay api.fxtwitter.com, without an account or key. A single page is read per sync (~20 posts), and an unknown account or a request limit is clearly announced."
    ),
    "2026-12-05|23:49|Sauvegarde : les règles de recherche ont leur section" to ChangelogTranslation(
    "Backup: search rules have their own section",
    "The Backup/Restore screen offers “Automatic search rules” as a section in its own right, on export as on import. Options no longer carry them (unticking “Rules” therefore leaves them aside), an older file that stored them with the settings remains readable, and the import merges by identifier: rules created since the backup are not lost. The phone's auto-backup (Google backup) includes them too."
    ),
    "2026-12-05|23:50|Article : le balayage au bout du flux s'annonce comme un retour" to ChangelogTranslation(
    "Article: swiping past the end of the feed is announced as a return",
    "At the last article of a list, swiping toward the oldest (or toward the newest from the first) now follows the finger like a real article change and shows the list icon, instead of staying still without announcing anything. Releasing brings back to the list, as before; the message explaining there is no further article is kept. Same for the up and down swipes at the edge of the article."
    ),
    "2026-12-05|00:55|Licence AGPL-3.0, en-têtes SPDX et écran des composants" to ChangelogTranslation(
    "AGPL-3.0 licence, SPDX headers and components screen",
    "PressIA declares its licence: GNU AGPL-3.0 “only” (AGPL-3.0-only), at the top of every source file with the author's name and address, in the README and under the version number on the About screen (“Distributed under GNU AGPL-3.0”). A topic “Licences and source code” lists the assembled libraries and their licence (Apache-2.0, MIT). CONTRIBUTING.md describes the DCO sign-off required from contributions, needed for the AGPL / commercial dual licence."
    ),
    "2026-12-05|00:20|Règles de recherche automatique" to ChangelogTranslation(
    "Automatic search rules",
    "New “Rules” page (menu): a rule reuses a search (keywords, scope, title only or title + body) under a name. From the Search screen, the “Rule” button saves it; the dialog chooses the automatic actions — mark found articles read, add them to favorites, highlight them — and a notification of new articles in a banner. Active rules apply after each sync; “Search” reruns a rule's search and “Edit” reopens it configured. The page lets you delete a rule and enable or disable it. Highlighted articles carry a colored background in all lists. “Title only” search is fixed (the FTS index made it cover the full text) and the results list takes the full width, with the scrollbar at the edge as on “All articles”."
    ),
    "2026-12-04|23:21|Journal : onglet Synchronisation (48 h) et état d'un flux" to ChangelogTranslation(
    "Journal: Sync tab (48 h) and a feed's status",
    "The Journal page (opened by the version number) has two tabs: “Changes” (the old changelog) and “Sync” (the last 48 hours: successful passes, account and local feed failures with their cause, images not fetched with their cause and address copyable in one gesture, permanent queue refusals with the why). The tab has a search field, selectable text and a scrollbar; a feed's “⋮” menu carries “Sync status”: last success, last error, its type and its cause. The “Journal” link in the menu disappears."
    ),
    "2026-12-04|23:21|Barres du haut : menu « ⋮ »" to ChangelogTranslation(
    "Top bars: “⋮” menu",
    "On Home and “All articles”, “Refresh”, “Add a feed” and “New folder” move into a “⋮” menu; a folder's or feed's page only has “Refresh”. The read/unread eye and bulk marking stay as icons."
    ),
    "2026-12-04|23:21|Favicons : une icône déclarée en SVG ne laisse plus l'avatar vide" to ChangelogTranslation(
    "Favicons: an icon declared as SVG no longer leaves the avatar empty",
    "Dealabs (and other sites) declare their icon as SVG first. AndroidSVG renders the modern CSS colors it uses poorly (`color(display-p3 …)`), and the image came out transparent: the feed avatar stayed empty. The choice now prefers a bitmap format (PNG, WebP, JPEG, GIF — `apple-touch-icon` included) before SVG, then the declared icon and the largest size. The icon provided by Feedly for Dealabs answers 404: the site's favicon is now used instead."
    ),
    "2026-12-04|13:33|Audit 5 : sauvegarde restaurée, synchro, dossiers et recherche" to ChangelogTranslation(
    "Audit 5: backup restored, sync, folders and search",
    "- Auto-backup: it no longer overwrites the Google backup that has just been restored before the restoration has read it (empty database and missing marker prevent it) — local feeds, favorites and local read states can no longer disappear on the first background transition.\n" +
        "\n" +
        "- Full article: the Readability extraction and its return to the RSS excerpt go under the articles lock; a concurrent sync no longer overwrites them.\n" +
        "\n" +
        "- Read/unread reconciliation: its writes take the same lock, so a parallel provisioning does not reopen the articles it has just closed.\n" +
        "\n" +
        "- Folder deletion: all account calls go out before any local write (no more half-deleted folder when the second refused), and a merged local + account folder can finally be deleted.\n" +
        "\n" +
        "- Article: text placed in a <div> next to an image is no longer lost.\n" +
        "\n" +
        "- Favicons: “direct” source by default (only followed sites are contacted); the Google aggregator becomes an explicit choice, with a message under the option.\n" +
        "\n" +
        "- Star: with two accounts of the same service, removing a “Read later” goes to the account owning the feed instead of the first of the service, and the article screen icon no longer stays lit after a removal.\n" +
        "\n" +
        "- Local feeds: the body is no longer stored twice (summary and content); the thumbnails directory is listed once per sync.\n" +
        "\n" +
        "- Search: too short an input or the cross clears the old results, and an in-flight search is cancelled when the scope or filter changes.\n" +
        "\n" +
        "- Performance: opening an article now rereads only the unread counters (two queries instead of eight), and “queue not empty” is asked in one query.\n" +
        "\n" +
        "- Changelog: a version's header shows the date and time of its last change, as announced."
    ),
    "2026-12-04|01:35|Barres de titre à 54 dp" to ChangelogTranslation(
    "Title bars at 54 dp",
    "The space between the status bar and the top of the title drops to about 19 dp (24 dp with the 64 dp Material bar, 14 dp with the 44 dp of 1.37), and the one between the title and the list or the article content follows."
    ),
    "2026-12-04|01:35|Journal des modifications : recherche" to ChangelogTranslation(
    "Changelog: search",
    "A search field filters the changes on their title and detail, case ignored, and highlights the found term; the count follows and the list goes back to the top on each search."
    ),
    "2026-12-04|01:35|Menu : version sans la date de build" to ChangelogTranslation(
    "Menu: version without the build date",
    "The drawer footer now shows only “v1.38” (the build date stays on the About screen); the number still opens the changelog."
    ),
    "2026-12-04|01:35|Recherche : nombre total de résultats" to ChangelogTranslation(
    "Search: total number of results",
    "The Search screen shows the total number of results (a count on the same predicate) instead of “200+ … scroll”; the list still loads in pages of 200 as you scroll, and the counter follows the “unread” eye."
    ),
    "2026-12-04|01:35|Vue compacte : favicon plus petit" to ChangelogTranslation(
    "Compact view: smaller favicon",
    "The favicon goes from 24 to 20 dp in the compact view; the tappable area stays at 28 dp."
    ),
    "2026-12-04|01:21|Marges et ascenseurs harmonisés, double appui réparé" to ChangelogTranslation(
    "Margins and scrollbars harmonized, double tap fixed",
    "- Screen edges: outer margins are halved - article rows (12 to 6 dp, magazine 8 to 4 dp), article page (16 to 8 dp), Search, Duplicates, Settings, Stats, Backup, About, Account and drawer (16 to 8 dp, 12 to 6 dp, 24 to 12 dp).\n" +
        "\n" +
        "- Scrollbars: all share the same template (3 dp wide, 1.5 dp from the screen edge) - the one in Statistics, thicker (4 dp), is aligned. The About, Backup and Duplicates pages get one.\n" +
        "\n" +
        "- The list view keeps the internal margin of its Material component (16 dp), not adjustable in this version.\n" +
        "\n" +
        "- Article page: double tap gets its action back (Readability by default). Since Compose 1.12, text selection took the second tap to select the word, and its menu replaced the action. Double tap on an image also keeps its action (a single tap opens the viewer), and a finger on a video player still belongs to it.\n" +
        "\n" +
        "- Text selection: a tap next to the menu closes it and clears the selection in a single gesture (it took two), and the page no longer refreshes in the process (it was rebuilt to clear the selection).\n" +
        "\n" +
        "- Links: a long press on a link selects the word as everywhere else; it used to open the address. The selection menu no longer jumps when it appears.\n" +
        "\n" +
        "- System bars: new setting (Settings → Display → Status bar) to paint it black or with the background colour. On automatic, it is black when the phone has navigation buttons at the bottom, and takes the app background with gesture navigation. With buttons, the app no longer draws under it; with gestures, the sync banner moves up so it is no longer clipped by the bar and the rounded corners.\n" +
        "\n" +
        "- Lower title bars (44 dp instead of 64): the space between the status bar and the title, then between the title and the list or the article content, is halved.\n" +
        "\n" +
        "- Sync progress bar: twice as thin (3 dp), overlaid just under the status bar (it was hidden when the status bar is black) and it no longer pushes the title down during synchronization."
    ),
    "2026-12-03|22:29|Pile à jour : Android 17 (SDK 37), AGP 9, Compose 1.12" to ChangelogTranslation(
    "Toolchain up to date: Android 17 (SDK 37), AGP 9, Compose 1.12",
    "- Build: Gradle 9.9.1, AGP 9.5.1, Kotlin provided by AGP, Compose 1.12.1 (BOM 2026.09.00), Material3 1.4 and Room 2.8.5; `compileSdk`/`targetSdk` go from 34 to 37, `minSdk` stays 26.\n" +
        "\n" +
        "- Text selection: Compose 1.12 showed its own menu (“Copy”, “Read aloud”) instead of the app's actions; PressIA's menu (search in the app, search the web, translate) is restored.\n" +
        "\n" +
        "- Verified on screen: lists, article, Readability, search, settings, selection, viewer, Feedly/Inoreader sync, and the release APK (R8).\n" +
        "\n" +
        "- Code audit: an overly nested article HTML no longer closes the app (depth capped at 100 levels, the rest read as plain text); a write failure (full disk) is logged instead of closing the app; the image pass downloads in batches of 200 instead of starting one coroutine per image. The article screen is split up (blocks, player, screen) and the secondary screens into four files."
    ),
    "2026-12-03|01:00|Fiabilité : recherche, synchronisation et marquages" to ChangelogTranslation(
    "Reliability: search, synchronization and markers",
    "- Search: FTS4 index (title, author, summary, body) instead of a `LIKE` that re-read the HTML of every article; results arrive in pages of 200, and new input cancels the previous search.\n" +
        "\n" +
        "- Synchronization: an **empty** subscriptions response while the device knows some is refused, instead of deleting all the account's articles, stars and “Read later”. Failures are named per account (two accounts of the same service are no longer confused), and the first connection is faster (three feeds backfilled at a time).\n" +
        "\n" +
        "- Read/unread: bulk markings are no longer lost when a synchronization crosses them; disconnecting an account keeps the local stars of feeds still followed (and another service's “Read later” on a shared feed).\n" +
        "\n" +
        "- Folders and backup imports take the synchronization lock: no more folder created then overwritten by a pass in progress.\n" +
        "\n" +
        "- Network: downloading an image, a local feed or a page stops at once when the operation is cancelled (20 to 90 s of lock held before).\n" +
        "\n" +
        "- Article: the HTML is parsed off the main thread (smoother opening), the YouTube player no longer has access to the device's files, and a heading nested in a quote keeps its format.\n" +
        "\n" +
        "- Statistics: traces older than three years are removed as synchronizations go.\n" +
        "\n" +
        "- Favicons: the missing-icon count is no longer computed on every synchronization. Removed along the way: an Instapaper session flag never read back, an unread counter exported for nothing, Feedly marker fields ignored by the service, and two Feedly connection logs that still spoke in release."
    ),
    "2026-12-02|20:41|Réglages : « Images hors-ligne » expliqué, et un article supprimé emporte ses images" to ChangelogTranslation(
    "Settings: “Offline images” explained, and a deleted article takes its images with it",
    "- Image preloading (thumbnails and article bodies) is described under its switch; turned off, images only come at display time and stay in the cache, with nothing ready offline for the rest.\n" +
        "\n" +
        "- An article removed from the database (retention, article without feed, unsubscription, deleted account) no longer leaves its thumbnail or its images on the device: they go with it. Text and HTML were already the deleted row."
    ),
    "2026-12-02|00:55|Audit 3 : flux fantôme, Read later partagé et compteurs" to ChangelogTranslation(
    "Audit 3: ghost feed, shared Read later and counters",
    "- Server-side unsubscription: a feed is only reassigned to another account if it is **verified** that this account still follows it; an impossible check keeps the row for the next pass instead of deleting its articles and stars. End of the back-and-forth between two accounts of the same service (and of the VACUUM on every pass).\n" +
        "\n" +
        "- Star: a “Read later” article from a feed no longer followed finally shows as starred in lists and in the detail view, and removing it goes to the right account instead of staying local.\n" +
        "\n" +
        "- “Read later”: clearing on re-import is specific to the service — a feed followed by both Feedly and Inoreader no longer loses the other's marks, and removing a star goes to the service carrying the marking. Actions still queued are re-read **after** the import, in order (the last one wins).\n" +
        "\n" +
        "- Queue: “mark all read” no longer targets an already expired account (it held the row and the “sending changes” banner on every pass); two rows of the same millisecond keep their insertion order.\n" +
        "\n" +
        "- Reading and star: pushing the queue happens outside the article lock; synchronization and images no longer wait for the network.\n" +
        "\n" +
        "- Viewer: the local (offline) copy stays displayed; a “view original image” button, only present in full screen, loads the original on demand and falls back to the local copy if it is unavailable.\n" +
        "\n" +
        "- Counters: the title, drawer and badges follow a read immediately (refreshed snapshot) instead of waiting for synchronization.\n" +
        "\n" +
        "- Inoreader credentials: validated before being saved; a rejected App ID/Key is rolled back and the old ones kept, instead of breaking all accounts with a message that blamed the token.\n" +
        "\n" +
        "- Inoreader/FreshRSS folders: renaming handles names containing “/” (“TV / Films”) without creating a folder under the wrong name.\n" +
        "\n" +
        "- Stats: the 7- and 30-day windows are in calendar days, with no one-hour shift at daylight saving changes.\n" +
        "\n" +
        "- Favorites: the empty message names the right list (Inoreader, FreshRSS). Instapaper: disconnecting asks for confirmation.\n" +
        "\n" +
        "- Repaired local feed: articles, their read states and stars are kept (IDs rewritten) instead of being re-downloaded from scratch.\n" +
        "\n" +
        "- Cleanup: temporary diagnostic log removed."
    ),
    "2026-11-28|01:55|Session expirée : la synchro s'arrête, et la reconnexion n'en lance plus deux" to ChangelogTranslation(
    "Expired session: sync stops, and reconnecting no longer starts two",
    "- Disconnected account: once the refusal is received, the pass no longer goes on to images, “Read later” and favicons — it stops at the articles and the banner announces the reconnection, instead of appearing to carry on for nothing.\n" +
        "\n" +
        "- Reconnection: the pass in progress (started with the old token) is stopped before the new one starts, which waits for the synchronization lock; reopening the Accounts screen no longer triggers a third pass on top."
    ),
    "2026-11-27|00:01|Audit 2 : file sans compteur d'essais, désabonnement multi-comptes" to ChangelogTranslation(
    "Audit 2: queue without attempt counter, multi-account unsubscription",
    "- Upload queue: no more attempt counter or purging at the cap. An explicit refusal (4xx except 401/403/408) drops the row at once; network, quota, expired session and server failure (5xx) leave it queued for retry.\n" +
        "\n" +
        "- Unsubscription: the feed is looked up across **all** services; followed by several accounts, a dialog asks which ones to remove it from, and the row (articles, stars, read states) stays with the surviving account. Deleting an account likewise reassigns the feeds another service still follows.\n" +
        "\n" +
        "- Settings: a single DataStore write per change (35 before) and a single snapshot on opening (35 collections).\n" +
        "\n" +
        "- System back on an article: same safeguard as the arrow (one exit per entry), drawer closed first.\n" +
        "\n" +
        "- Star: only the flags are re-read, no longer the HTML (up to 600 KB per tap).\n" +
        "\n" +
        "- Duplicates: no longer shows the undo of a marking made elsewhere.\n" +
        "\n" +
        "- Cache: a single measurement for the total and the detail."
    ),
    "2026-11-26|16:44|Accueil : le nombre de non-lus s'affiche jusqu'à 9999" to ChangelogTranslation(
    "Home: unread counts shown up to 9999",
    "- Folder and feed badges show the real count up to 9,999 (and “9999+” beyond) instead of stopping at “999+”."
    ),
    "2026-11-26|00:01|Réconciliation : non-lus Inoreader en IDs seuls, énumération Feedly bornée" to ChangelogTranslation(
    "Reconciliation: Inoreader unreads as IDs only, bounded Feedly enumeration",
    "- Inoreader and FreshRSS: the full unread check uses `stream/items/ids` (200 IDs per page) instead of `stream/contents` — the previous version downloaded whole articles, HTML included, only to keep their IDs (913 unreads: ~20 s and several megabytes).\n" +
        "\n" +
        "- Feedly: the unread enumeration is bounded to the service's auto-read window (31 days), which reduces the number of pages without risking closing an unread that is 30 to 31 days old. When the 5,000-ID cap is reached, the enumeration stays partial and no article is marked read (the log says so) — the delta keeps its role."
    ),
    "2026-11-26|01:30|Audit : file de synchro, Readability, recherche et sauvegarde" to ChangelogTranslation(
    "Audit: sync queue, Readability, search and backup",
    "- Upload queue: only definitive refusals use up the attempt counter; rows at the cap are purged and the reconciliation and “Read later” counters ignore them. Three network drops no longer freeze reconciliation forever.\n" +
        "\n" +
        "- Readability: a short banner (120–199 characters) counts as blocking again; the page rule keeps both bounds (bytes and text), no more empty body cached.\n" +
        "\n" +
        "- Search: undo is back for the long-press menu and the eye toggle; apostrophe normalisation is only applied when the input contains one (no more copying all the HTML in full-text search).\n" +
        "\n" +
        "- Backup: the import can no longer be cancelled and the buttons are disabled; the automatic copy keeps read states without a date, caps “unlimited” at 12 months and resets the safeguards even when the import fails (logged); settings are restored in a single write; an entry without an ID is ignored.\n" +
        "\n" +
        "- Accounts: moving a Feedly feed keeps its other collections; Feedly, Inoreader, FreshRSS and Instapaper have an overall timeout; a failed CSRF token GET is no longer a write without a token.\n" +
        "\n" +
        "- Local feeds: `description` and `content:encoded` are no longer concatenated. UI: Duplicates updates on marking read, Favorites also validates the folder, the move toast no longer lies, the drawer no longer reads five unused states.\n" +
        "\n" +
        "- Tests: attempts queue, short banner, description + content, Feedly collections, apostrophes, 12-month bound."
    ),
    "2026-11-25|23:43|Recherche : apostrophes et « tout marquer lu » après une nouvelle recherche" to ChangelogTranslation(
    "Search: apostrophes and “mark all read” after a new search",
    "- Search: the typographic apostrophe (`’`, the one in feeds) and the straight one (`'`, the one on the keyboard) are equivalent — “l'Asus” finds “l’Asus” instead of zero results. Columns are normalised in both search queries.\n" +
        "\n" +
        "- After “mark all read” on a search, a new search offers “mark all results read” again: the previous undo no longer leaves the bar stuck on “Undo”."
    ),
    "2026-11-25|23:27|Audit : articles courts, Instapaper, copie automatique et APK allégé" to ChangelogTranslation(
    "Audit: short articles, Instapaper, automatic copy and slimmer APK",
    "- Readability: a short article (fewer than 120 extracted characters) or one mentioning Cloudflare, a captcha or denied access is no longer declared “protected site”; the short extract stays usable and is no longer re-downloaded on every opening.\n" +
        "\n" +
        "- Instapaper: a network failure is no longer reported as a wrong password (“Connection failed: check the network”).\n" +
        "\n" +
        "- Automatic copy: saved read states stop at the “History duration excluding favorites” (favorites stay unbounded), the JSON is compact, and the copy is no longer rewritten when nothing changed.\n" +
        "\n" +
        "- Search: undo no longer shows for a marking made elsewhere. Favorites: an unsubscribed feed resets the scope to “All articles” instead of an empty list. Moving a feed: a folder that disappeared meanwhile is reported as refused, not as a success.\n" +
        "\n" +
        "- Providers: cancellations are no longer swallowed by the unread and “Read later” fallbacks.\n" +
        "\n" +
        "- Build: R8 finally shrinks the app code (`-keepnames` instead of `-keep`); the release APK is smaller. Cleanup: a dead `categoryId` parameter in `syncDown`, two outdated comments."
    ),
    "2026-11-25|01:19|Audit complet : extraction, flux locaux, synchro et import corrigés" to ChangelogTranslation(
    "Full audit: extraction, local feeds, sync and import fixed",
    "- Article: Readability extraction works again when the server announces no charset (frandroid, numerama, debian…); the previous article's body no longer stays under the new title during a swipe; under “unread only”, swiping keeps its neighbours and no longer sends you back to the list.\n" +
        "\n" +
        "- Sync: refreshing during a pass no longer cancels it; an unreachable Feedly profile is reported as a failure (no more empty “done”); cloud clients and local feeds have an overall timeout; “Read later” is re-imported per service (two accounts of the same service no longer wipe each other); reconciliation no longer re-reads all unreads on every batch; a read state or star set during a re-import is no longer overwritten.\n" +
        "\n" +
        "- Feeds and accounts: an invalid local URL no longer stops the sync of all feeds; the ID returned by Inoreader quickadd is kept; a merged folder is no longer half renamed.\n" +
        "\n" +
        "- Data: transactional backup import; the device's statistics are no longer hidden by a `stats_since` imported on its own; Instapaper really is disconnected (host cookie); panoramic images are downsampled (no more 29 MB bitmap).\n" +
        "\n" +
        "- Build: APK renaming per variant (a debug build no longer produces a fake release); `local.properties` is read for OAuth credentials.\n" +
        "\n" +
        "- UI: the list no longer recomposes on every scroll frame; OPML export and import run off the main thread. `ReadingTimer` and two unused DAO queries are removed."
    ),
    "2026-11-25|00:57|Titre sur 3 lignes en vue compacte" to ChangelogTranslation(
    "Three-line titles in compact view",
    "- Settings → Article lists: a “Three-line title (compact view)” switch lets article titles spread over three lines instead of two; other views are unchanged."
    ),
    "2026-11-25|00:57|Écran noir après un retour d'article trop rapide" to ChangelogTranslation(
    "Black screen after going back from an article too fast",
    "- An article is only popped once: two quick backs (very fast wheel, rapid swipes) popped the article and then the list under it, and the screen stayed black until the app restarted. An empty navigation stack now reopens the starting page."
    ),
    "2026-11-25|00:57|Readability : Puissance Nintendo et News fr" to ChangelogTranslation(
    "Readability: Puissance Nintendo and News fr",
    "- Puissance Nintendo: extraction returned the login panel (10 short <p>, hidden in CSS) instead of the article; the body, written in bare <div>, is now recognised and trailing article comments are left out.\n" +
        "\n" +
        "- News fr (logic-sunrise forums): it was a thread reply that got extracted, longer than the topic; the first message of the thread takes precedence, and its text without paragraphs is still displayed."
    ),
    "2026-11-25|00:57|Un geste d'article, un seul axe" to ChangelogTranslation(
    "One article gesture, one axis",
    "- When a left/right swipe starts: the content no longer moves up and down during the gesture, and the up/down swipe no longer triggers at the same time (and vice versa). A diagonal gesture follows the dominant axis."
    ),
    "2026-11-25|00:57|Journal : une seule date et heure par version" to ChangelogTranslation(
    "Changelog: one date and time per version",
    "- A version's date and time are shown once, next to its number (that of its last change); the change lines no longer carry one, leaving the full width to the text."
    ),
    "2026-11-24|00:53|Audit : comptes, imports, synchronisation et recherche de sélection" to ChangelogTranslation(
    "Audit: accounts, imports, synchronization and selection search",
    "- Article: the text selection menu offers “Search in the app” — the local library, within the article's feed, launched at once.\n" +
        "\n" +
        "- Accounts: deleting an account no longer destroys a feed shared with another account of the same service (articles and local stars kept) and only the images of deleted articles leave the cache — the other feeds keep their offline images. A reconnected account gets its “Read later” list back, and a token already belonging to another account of the service is refused even if the stored ID was empty.\n" +
        "\n" +
        "- Backup: the import reads the chosen file under a cap (20 MB, off the main thread) — a bad file no longer closes the app; OPML respects the charset declared by the file; repairing a local feed happens in a transaction and a write failure of the automatic copy is logged.\n" +
        "\n" +
        "- Synchronization: a cyclic continuation (self-hosted server) no longer loops “mark all read” or reconciliation; a “Read later” list truncated by the page cap is no longer announced as complete; the Inoreader total no longer counts folders twice; pushing the queue re-reads one page instead of the whole queue and queries the database once per feed.\n" +
        "\n" +
        "- UI: Favorites has its own pagination counter (scrolling favorites no longer loads the whole main feed), only one video can play at a time, Inoreader credentials really show after saving, the article body no longer recomposes on every swipe frame, and all scrollbars go through the same drawing (the duplicate is removed).\n" +
        "\n" +
        "- Settings: a corrupted DataStore is replaced instead of crashing on every launch; the Feedly probe spaces out and stops its attempts; rescheduling background sync and Instapaper no longer swallow a cancellation silently.\n" +
        "\n" +
        "- Tests: HTML batches, scope chooser order, copied image extension, plausible Feedly token, tolerant subscription import."
    ),
    "2026-11-23|23:44|Audit : synchronisation, lecture et réseau corrigés" to ChangelogTranslation(
    "Audit: synchronization, reading and network fixed",
    "- Sync: Inoreader token renewal is serialised (parallel 401s reuse the same token), the last-sync date no longer advances when an account failed, and first-load subscriptions are replaced in a transaction.\n" +
        "\n" +
        "- Heavy data: HTML is re-read in size-based batches (feed deletion, Readability preservation, image pass), instead of 200 to 500 bodies of 300 KB that saturated Android's cursor window.\n" +
        "\n" +
        "- Search: “mark all results read” covers the whole search, not only the pages loaded on screen.\n" +
        "\n" +
        "- Settings: a restored background sync is rescheduled at once, and a frequency change applies without waiting for the old interval to end.\n" +
        "\n" +
        "- Connection: replacing a token clears “expired session”, the Inoreader credentials entered also apply to the background worker, and the OAuth callback only accepts Feedly and Inoreader.\n" +
        "\n" +
        "- Reading: a rotation no longer counts a second visit (arrival time and time already read kept, update never shortening the visit).\n" +
        "\n" +
        "- Network: the charset declared by a feed is respected, a malformed entry no longer takes down the whole feed, “Read later” pagination is capped, and an oversized image releases its connection.\n" +
        "\n" +
        "- UI: the changelog and settings share a single scrollbar. APK renaming no longer copies a file after a broken build."
    ),
    "2026-11-22|00:12|Session expirée annoncée tôt, et comptes à égalité" to ChangelogTranslation(
    "Expired session announced early, and equal accounts",
    "- Expired session: with a single connected account, the banner reports it right at the start of synchronization (and as soon as the refusal arrives, if it happens along the way) instead of waiting for the final message; the “Reconnect” shortcut is there at once. The banner no longer closes by itself: it stays until the session is restored, and comes back on content screens if it was closed to open the login page.\n" +
        "\n" +
        "- Several accounts: the announcement waits for the others' synchronization to end (their steps scroll in the same banner), then stays displayed the same way.\n" +
        "\n" +
        "- Equal accounts: no more “active account” or radio button in the Accounts screen — each account shows its feed count and all are synchronized on every pass. The sentence “the active account is the one synchronized first” disappears (it was wrong: accounts run in parallel). The internal `active_account` setting and the dead code that came with it are removed; the legacy provider/token fallback stays held by the first account."
    ),
    "2026-11-21|00:47|Audit : sécurité des connexions, données des comptes et confort de lecture" to ChangelogTranslation(
    "Audit: connection security, account data and reading comfort",
    "- Connection: no more Inoreader session cookie in the logs, and the account header is masked; login pages only load web content (no file, no intent, no javascript:), the OAuth callback works as before.\n" +
        "\n" +
        "- Search: “%” and “_” are searched as text; the star shows and is removed in the results.\n" +
        "\n" +
        "- Local feeds: an entry without a date stays without a date, Atom keeps the “alternate” link, an HTML page answering 200 is reported as an invalid feed, and articles are written in batches (no more global cap across feeds).\n" +
        "\n" +
        "- History: pagination no longer drops the page that crosses the window — an Inoreader or FreshRSS feed could arrive empty.\n" +
        "\n" +
        "- “Read later”: a list emptied at the account removes the local marks, including for feeds no longer followed; deleting an account no longer erases those of the twin account of the same service.\n" +
        "\n" +
        "- Subscriptions: a feed followed by two accounts of the same service keeps a stable owner and unsubscribes from all that follow it; adding and removing take the synchronization lock.\n" +
        "\n" +
        "- Offline reading: a failed push (quota, network) no longer reopens read articles on the next download.\n" +
        "\n" +
        "- Article: timer credited to the right article, video blocks specific to each article, an extraction finished during a swipe no longer overwrites the screen, text parsing off the main thread.\n" +
        "\n" +
        "- Folders: renaming a merged folder really works; creating an existing name reuses it; disconnection cleaned up in a transaction, ongoing sync awaited.\n" +
        "\n" +
        "- Comfort: Favorites keeps its set at startup, correct swipe neighbours, “Clear cache” confirmed, Settings sliders saved on release, Inoreader probe spaced and bounded.\n" +
        "\n" +
        "- Backups: automatic copy under lock and anti-resurrection, non-integer format refused, device preferences never restored, restoration decision tested; lost thumbnails named; OPML without control characters.\n" +
        "\n" +
        "- Build: real Gradle wrapper, two unused dependencies and two dead preferences removed."
    ),
    "2026-11-18|16:58|Synchronisation en arrière-plan, sans ouvrir l'application" to ChangelogTranslation(
    "Background synchronization, without opening the app",
    "- Settings → “Background synchronization”: a slider from 0 (disabled, default) to 24 hours, for an automatic pass with the app closed — same articles, images and “Read later” as the button, with nothing on screen. Android decides the exact moment, and the pass is skipped if a synchronization finished successfully less than the chosen interval ago.\n" +
        "\n" +
        "- “Wi-Fi only” also applies to these passes: outside Wi-Fi, they wait for the network.\n" +
        "\n" +
        "- Statistics reading time now only counts the app in the foreground: it stops as soon as Chrome is opened (or the screen is turned off, or you switch to another app) and resumes on returning to the article. A round trip is still a single read, but its time — previously counted in full, browser and night with the screen off included — is no longer inflated."
    ),
    "2026-11-18|00:26|Liste sans plantage, et balayages haut/bas qui se voient dans un article" to ChangelogTranslation(
    "List without crashes, and up/down swipes visible in an article",
    "- Lists no longer read article text: only the displayed information (title, source, date, image, read/unread, star). A page of 200 articles carried both versions of the text, and Android's read memory (about 2 MB) overflowed: the row that no longer fit was unreadable and the app closed. The article screen, for its part, re-reads the full text by its ID, as before.\n" +
        "\n" +
        "- Welcome side effect: the list opens faster and uses less memory, since article texts are no longer loaded for nothing.\n" +
        "\n" +
        "- In an article, up and down swipes take the page with the finger, like horizontal swipes: you see that the gesture will do something before releasing. The icon of what will trigger shows during the gesture, in all four directions: dark while the stroke is too short, in the accent colour as soon as releasing will act. The threshold is 300 px for up and down, 120 px for left and right.\n" +
        "\n" +
        "- On selected text, a tap next to the menu closes it; the next tap clears the selection, without having to touch the handles."
    ),
    "2026-11-17|23:30|Article complet, et flèche « descendre » jusqu'au plus ancien non lu" to ChangelogTranslation(
    "Full article, and “down” arrow to the oldest unread",
    "- Extraction no longer mistakes a “latest articles” column for the body: blocks whose text is more than half links are left out. On MacGeneration, the AirPods survey article showed the list of neighbouring titles.\n" +
        "\n" +
        "- When the chosen container wraps the article and its sidebar, the article is kept: the latest-articles list no longer follows the text at the end.\n" +
        "\n" +
        "- The “down” arrow reaches the oldest unread of the whole feed, not just of the loaded page: the next pages are requested as long as the database reports an older unread. The second tap goes all the way down, the up arrow always all the way up."
    ),
    "2026-11-17|22:12|Synchronisation : moins d'attente et moins de réseau" to ChangelogTranslation(
    "Synchronization: less waiting and less network",
    "- Accounts and local feeds synchronize at the same time, feeds are provisioned three at a time and read-state reconciliation no longer adds itself ahead of the rest. A server that does not answer is no longer retried (only a 429 or 5xx is: they answered).\n" +
        "\n" +
        "- The head no longer re-requests a month of articles and their HTML: it asks for what may have changed since the last synchronization, minus a day of margin. A history set beyond a month no longer asks Feedly for a date it refuses (capped at 31 days).\n" +
        "\n" +
        "- Reading several articles in a row no longer triggers one network push per article: a single one for the whole batch.\n" +
        "\n" +
        "- The orphan thumbnail sweep only runs once per synchronization, and its name computation dropped from 2.8 s to 40 ms: already downloaded thumbnails keep the same name.\n" +
        "\n" +
        "- Images download in parallel (the OkHttp queue only allowed five requests per host), a thumbnail is no longer read entirely into memory (stream decoding), and a JPEG is no longer scanned for transparency: it cannot have any.\n" +
        "\n" +
        "- Read-state reconciliation follows Feedly's read events: one call instead of 12 to 15 pages, with a full check every six hours. An article read on another device no longer slips through when a new article arrives at the same time.\n" +
        "\n" +
        "- Bulk marking goes in batches of 500 IDs instead of 100: five times fewer calls for “mark all read”."
    ),
    "2026-11-15|22:28|Flux et dossiers : ajout, désabonnement, ordre" to ChangelogTranslation(
    "Feeds and folders: adding, unsubscribing, order",
    "- An “add feed” icon (RSS logo and “+”) joins the Home bar, a folder's menu and the Accounts screen. The dialog asks for the URL then “Add to”: Local, or the chosen account. Feedly, Inoreader and FreshRSS are really subscribed — the feed goes to the account before being written on the device — and “Unsubscribe”, in a feed's menu, also removes it from the account, without which the next synchronization would bring it back. Confirmation and result name the account; a refusal leaves nothing behind.\n" +
        "\n" +
        "- Unsubscribing is announced in the bottom banner, step by step (removal at the account, then deletion of the device's articles and images).\n" +
        "\n" +
        "- “Move up” and “Move down” follow the displayed list, feeds as well as folders: a merged folder (same name on two accounts) would not move, or made several rows jump, and feeds hidden by the “without unread” filter are now skipped cleanly. Folder order goes to Feedly; Inoreader has none."
    ),
    "2026-11-14|16:20|Synchronisation : file débloquée, comptes en échec nommés" to ChangelogTranslation(
    "Synchronization: queue unblocked, failing accounts named",
    "- Offline, marking articles read no longer tries the network article by article (one grouped send, then the queue.) A network error no longer makes the send fall back to one by one: only a refusal from the service justifies it.\n" +
        "\n" +
        "- An account with a dead session no longer blocks the others: its actions stay queued for reconnection, the pass continues with the next accounts, and the banner offers “Reconnect”.\n" +
        "\n" +
        "- A failing account (timeout, DNS, HTTP 500) is named in the final message instead of announcing “Synchronization complete”.\n" +
        "\n" +
        "- A replaced sync (repeated pull to refresh, disconnection) no longer shows “Synchronization failed: check the connection”.\n" +
        "\n" +
        "- The account registry is written under lock: a simultaneous reconnection and token renewal no longer lose one of the two."
    ),
    "2026-11-14|16:20|Données : transactions, index, mémoire" to ChangelogTranslation(
    "Data: transactions, indexes, memory",
    "- An account's folders and subscriptions are replaced in a single transaction: a process killed between the erase and the reinsert no longer leaves an account without subscriptions or feeds detached from their folders.\n" +
        "\n" +
        "- Unsubscribing a feed and disconnecting: the order of deletions no longer leaves orphan articles, and articles without a feed are removed at the end of synchronization.\n" +
        "\n" +
        "- Missing indexes added (sync queue, `imageUrl`): migration 9 → 10. The queue is no longer scanned entirely on every read, and thumbnail cleanup no longer re-reads article HTML.\n" +
        "\n" +
        "- Image pass, Duplicates screen and restoration: heavy columns are read in batches, and ID lists are split (SQLite limit on older Android).\n" +
        "\n" +
        "- An article's page is parsed once instead of three times, and the body choice is computed in a single traversal: no more O(n²) on long pages.\n" +
        "\n" +
        "- The extracted full article and the read timestamp survive resynchronization: “marked read without opening” no longer drops to zero and extraction no longer has to be redone."
    ),
    "2026-11-14|01:15|Inoreader : les non-lus de plus de 30 jours ne se referment plus" to ChangelogTranslation(
    "Inoreader: unreads older than 30 days no longer close again",
    "Inoreader wipes unread articles too: past 30 days, it marks them read on its own, and its help states that an older article stays read whatever you do. PressIA therefore applies the same bound as for Feedly (31 days): beyond that, the local state of already-known articles is kept and reconciliation no longer closes them. FreshRSS and local feeds, which wipe nothing, stay unbounded. The “Keep unread beyond 31 days” setting removes this safeguard for both services; the service, for its part, considers them read anyway — it is the app that keeps them unread."
    ),
    "2026-11-14|01:15|Supprimer un dossier le supprime aussi chez le compte" to ChangelogTranslation(
    "Deleting a folder also deletes it at the account",
    "The folder's recycle bin only touched local folders: an account's folder stayed on the server and came back on the next synchronization. It now goes to the account (Feedly deletes the folder, Inoreader and FreshRSS remove its label from each feed, and the service erases the one left empty). Feeds stay subscribed and return to “Feeds without folder”. A refusal from the account leaves the folder in place and says so."
    ),
    "2026-11-13|00:38|Dossiers : créés chez le compte, déplacements qui tiennent" to ChangelogTranslation(
    "Folders: created at the account, moves that hold",
    "- Moving a feed into a folder only held until the next synchronization, which rewrote its folder with what the account said: the move now goes to the service (Feedly rewrites the subscription, Inoreader and FreshRSS change the label), and a refusal from the account leaves the feed in place with a message. A folder that only exists in the app is created at the account of the first feed placed in it.\n" +
        "\n" +
        "- Creating a folder asks **which account** it should live in as soon as there is a choice, and it is created empty there (Feedly keeps it; Inoreader does not keep empty folders, it gets it with the first feed placed inside); renaming it also goes to the account. In “Move to a folder”, the account is shown small under each folder, in tighter rows."
    ),
    "2026-11-12|23:54|Flèche « descendre » : jusqu'au dernier article du flux" to ChangelogTranslation(
    "“Down” arrow: all the way to the feed's last article",
    "- The article list is paginated: the down arrow stopped at the last loaded article (200), and it had to be pressed again for each next page. It now requests pages while going down and lands on the last article of the displayed scope (folder, feed, Favorites, search results). Stopping at the last unread remains the first tap, except when no more read articles follow. Upwards, nothing changes: pages are added below, the top of the list is already the most recent."
    ),
    "2026-11-12|23:21|Durée d'historique : les articles plus vieux partent vraiment" to ChangelogTranslation(
    "History duration: older articles really go",
    "- “History duration excluding favorites” only bounded what the synchronization pulled up: an already stored article stayed there indefinitely, only the per-feed quota made it go. The setting is now a retention bound: on every synchronization, articles older than the window are deleted from the app (favorites and “read later” kept, like articles without a date). The setting's help text says so."
    ),
    "2026-11-12|00:57|FreshRSS : serveur personnel pris en charge" to ChangelogTranslation(
    "FreshRSS: self-hosted server supported",
    "- A third aggregator: FreshRSS, self-hosted. It connects with its server address, a username and a password (Accounts → Connect to a FreshRSS server), exchanged for its Google Reader API token — which must be active for the user; the password is not kept. Everything else is common with Inoreader: folders, subscriptions, articles, pushed read/unread, reversible bulk marking, thumbnails and images, reconciliation, expired session reported with a return to Accounts. The PressIA star writes to the server's favorites, and the Favorites screen gains the “Favorites - FreshRSS” set. A server without a certificate is entered with “http://” in front of the address."
    ),
    "2026-11-12|00:10|Recherche de l'écran À propos : termes surlignés" to ChangelogTranslation(
    "About screen search: highlighted terms",
    "- The search keeps a topic as soon as its title or summary contains the term, and the term is now highlighted there — every occurrence, case ignored. You see at a glance why a topic is there, the word sometimes appearing only at the end of the paragraph. The highlighting follows the theme and the chosen background."
    ),
    "2026-11-12|00:02|Import et export OPML des flux locaux" to ChangelogTranslation(
    "OPML import and export of local feeds",
    "- The Backup/Restore screen imports and exports an OPML file, the exchange format for RSS subscriptions (Feedly, Inoreader, FreshRSS). Each feed in the file becomes a local feed, filed in its folder — created if needed — and its first synchronization follows the import. A feed already subscribed — at an account as well as locally, even written differently — is left as is and counted, so re-importing the export of a connected service creates no duplicates. The export writes local feeds grouped by folder, with XML entities escaped: an account's subscriptions are not included, since the service already knows how to export them."
    ),
    "2026-11-11|23:36|Rappel de sauvegarde quand des réglages ont changé" to ChangelogTranslation(
    "Backup reminder when settings have changed",
    "- A “Remember to back up” dialog appears at launch when settings have changed since the last export or import (or, failing that, since installation), at most once a month. A fresh install shows nothing: the state at first launch serves as the reference, and the reminder waits for a real change. The settings fingerprint is device-specific (saved options, without tokens or session state); exporting or importing resets the reference, so backing up silences the reminder."
    ),
    "2026-11-11|23:05|Journal des modifications : en-tête allégé" to ChangelogTranslation(
    "Changelog: lighter header",
    "- The page now opens directly on the change count: the title, the installed version with its build date and the “Tap the version number…” hint are gone. The version is still reachable where it was tapped (bottom of the drawer, About screen), and the change count always sits at the top of the page."
    ),
    "2026-11-11|23:05|Sauvegarde : un fichier d'un format plus récent est refusé" to ChangelogTranslation(
    "Backup: a file in a newer format is refused",
    "- The backup file has always carried its format version (“backupVersion”), but nobody read it: an older version of the app restored a recent file silently and incompletely, simply ignoring sections and settings it did not know. The format is now checked when opening: beyond what this version can read, the import is refused with a clear message rather than partially applied, and that message names both the version that wrote the file and the current version (“backup from version 1.9 (format 2); this version (1.6) cannot read it”). A file without that field is still accepted (those from before versioning count as version 1). The automatic copy is simply not re-imported. Nothing changes for files in the current format."
    ),
    "2026-11-11|23:05|Avertissements de compilation corrigés" to ChangelogTranslation(
    "Compiler warnings fixed",
    "- All thirty compiler warnings are addressed: icons moved to their “AutoMirrored” variants (back arrow, Readability, list, undo, open in a browser, move to a folder) — they flip by themselves in right-to-left reading —, `KeyboardOptions` built with `autoCorrectEnabled`, `LocalLifecycleOwner` read from `lifecycle-runtime-compose` and opt-in declared wherever the code deliberately uses an experimental API (Coil's disk cache, `flatMapLatest`). A condition that had become always true in video full screen is removed. Nothing changes on screen."
    ),
    "2026-11-11|23:05|Miniatures orphelines : nettoyage à chaque synchronisation" to ChangelogTranslation(
    "Orphan thumbnails: cleanup on every sync",
    "- Files in `filesDir/thumbs` that no article claims (feed image replaced, download pass interrupted, article removed outside the paths that already purged) piled up until the next quota overrun. `gcThumbs()` now runs at the end of every sync, once the article table is up to date, and the log says how many files it removed. Measured on the first pass: 10 files."
    ),
    "2026-11-11|23:05|Suppression d'un compte : ses favoris partent avec lui" to ChangelogTranslation(
    "Deleting an account: its favourites go with it",
    "- Articles in the “Read later” table of a deleted account kept the service marking: those of a still-subscribed feed (another account, local feed) stayed in “All favourites”, and the service's set disappeared from the selector for lack of account — so they were no longer reachable anywhere. Deleting the account now clears its service marking (`clearLaterOf`). Verified on a copy of the database: 20 favourites → 18, the two Inoreader articles removed."
    ),
    "2026-11-11|23:05|Miniatures : les images transparentes gardent leur PNG" to ChangelogTranslation(
    "Thumbnails: transparent images keep their PNG",
    "- An image whose pixels are genuinely transparent (logos, illustrations) is now stored as PNG instead of being flattened onto white in JPEG; the others stay JPEG — a photo delivered as opaque RGBA PNG would weigh ten times more. Both extensions coexist in the cache (`<fingerprint>.jpg` or `.png`): lookup and orphan cleanup know both. Verified on the emulator with a transparent logo served locally: “.png” thumbnail of 264 bytes; an opaque PNG from the same batch stays “.jpg”."
    ),
    "2026-11-11|23:05|Balayage d'un article à l'autre : la suite des voisins se charge au besoin" to ChangelogTranslation(
    "Swiping from article to article: more neighbours load as needed",
    "- Swipe neighbours stopped at the 400th article of the scope while the list shows up to 2000: past that bound, the gesture announced “no older article” and returned to the list. When approaching the end, the next batch is requested (400 more identifiers, the query only reads identifiers) up to the list's limit. Nothing changes for the first articles."
    ),
    "2026-11-11|23:05|Liste d'articles paginée : plus de plafond à 2000" to ChangelogTranslation(
    "Paginated article list: no more 2000 cap",
    "- The list now loads 200 articles then the next page as you approach the bottom (main feed as well as Favourites), instead of loading everything at once up to 2000. A large library therefore stays in memory in slices, and swiping from article to article continues as far as the scope goes. Changing feed, unread filter or favourites set starts again from the first page."
    ),
    "2026-11-11|23:05|Vidéo : le lecteur ne se compose qu'à l'appui" to ChangelogTranslation(
    "Video: the player is only composed on tap",
    "The video block followed two logics: the YouTube iframe composed `YoutubePlayer` up front (with its own “playback started” state and its own poster), whereas a media file waited for the tap in `VideoPlayer`. `VideoPlayer` now carries the poster and the only playback state for both cases, and `YoutubePlayer` is composed — so the WebView and the embed page are only created — once the block is tapped. A video nobody watches no longer loads anything. The title under the video is still shown before the tap (it opens YouTube), and its request is the same as before."
    ),
    "2026-11-11|01:37|Balayages haut et bas dans un article : action réglable, navigation par défaut" to ChangelogTranslation(
    "Up and down swipes in an article: configurable action, navigation by default",
    "- At the bottom of an article, a swipe upwards opens the older article; at the top, a swipe downwards opens the newer one. Elsewhere, the gesture keeps scrolling the article: it only counts once the edge is reached.\n" +
        "- These two directions are configurable like the left and right swipes (Settings → Inside an article): older article, newer article, Favourites, Read/unread, Share, Instapaper, Search or None. With no neighbouring article in that direction, a message says so and going back returns to the list, as with left and right swipes."
    ),
    "2026-11-11|01:11|Images : menu d'appui long (copier l'image), zoom au double appui dans la visionneuse" to ChangelogTranslation(
    "Images: long-press menu (copy image), double-tap zoom in the viewer",
    "- In an article as well as in the image opened full screen, a long press on an image opens a menu: “Copy image”, “Share” and “Search on the Internet” (Google Lens, which searches from the image). “Copy image” puts the image itself on the clipboard, and “Share” sends the image file: it is pasted or sent like a photo, without going through its address. A simple tap still opens the image full screen, and the double tap keeps its action.\n" +
        "- Viewer: a double tap zooms (2.5×), a second double tap zooms out, and a double tap held then dragged sets the zoom with the finger until released. Panning a zoomed image now follows the finger: you had to drag five times further at 5× (measured: 300 px of finger = 300 px of image)."
    ),
    "2026-11-11|00:14|Inoreader : tout marquer lu réversible, étoile = « Read later », Favoris par compte" to ChangelogTranslation(
    "Inoreader: reversible mark-all-read, star = “Read later”, per-account favourites",
    "- “Mark all read” no longer uses Inoreader's API “mark all as read”: the latter moves the feed's boundary and the service then refuses to reopen an older article, so undo only held until the next sync. The unread articles in scope are marked read on the server in batches: “Undo” (pill at the bottom or arrow in the bar) reopens them on Inoreader too, and tags cost one call per queue page instead of one per article.\n" +
        "- An Inoreader article set as favourite joins the account's “Read later” table (the “starred” tag, which the Inoreader site calls “Read later”); removing it removes it there too, and the table comes down at sync. A star set on the site therefore appears in Favourites, and vice versa. Favourites of local feeds stay local.\n" +
        "- The Favourites filter distinguishes “Read later - Feedly” and “Read later - Inoreader”: each table only shows its account's articles, including those of an unsubscribed feed. The entry only appears if the account is connected, and disconnecting it brings the filter back to “All favourites”, which remains the union of PressIA stars and the tables.\n" +
        "- The table's origin is stored with the article (database update): the next sync re-imports each table once to set it."
    ),
    "2026-11-10|14:14|Téléchargement des images : le compteur avance même quand une image échoue" to ChangelogTranslation(
    "Image download: the counter advances even when an image fails",
    "- Sync, “Downloading images… n/total” step: the counter only advanced on successful images. It therefore froze at the number of successes (“42/78”) while the remaining images exhausted their timeouts (30 s each, six at a time) — the sync looked stuck while it was progressing. Every finished image now counts, failures included, and the counter always reaches the total; images not retrieved are still announced at the end of the sync, with details. Tighter timeouts: 5 s when the image does not respond, 20 s total when it responds but downloads slowly. The total itself is normal: it counts images (one or two per article), not articles."
    ),
    "2026-11-10|02:12|Délai de bascule réglable, progression des marquages groupés, version 1.x" to ChangelogTranslation(
    "Adjustable switch delay, bulk marking progress, version 1.x",
    "- Automatic mode: the switch delay becomes a setting (1 to 20 s, 3 s by default, instead of a fixed 5 s). Like the threshold, it applies as soon as it is changed — the sensor listener was registered only once and kept the old value until restart.\n" +
        "- Bulk marking that goes article by article (undoing a “mark all read”, account without bulk marking, favourites excluded): a bar at the bottom shows the upload to the server from 10 articles onwards, one step per account (Feedly, Inoreader). It does not restart from zero if you undo during the upload, and markings not yet sent are cancelled — the server never sees them.\n" +
        "- Version: the number now advances by minor version (1.1, 1.2…) instead of the 1.0.x patch."
    ),
    "2026-11-10|00:55|Menu de sélection au bon endroit, recherche complète, échecs de synchro détaillés" to ChangelogTranslation(
    "Selection menu in the right place, complete search, detailed sync failures",
    "- Selection menu: a constant 40 dp gap from the finger, above when there is room, otherwise below — it no longer covers the tapped line. Compose 1.7 provides a selection rectangle shifted ~65 dp upwards (measured on screen), hence a menu placed several lines too high.\n" +
        "- The same menu (copy, select all, search, translate) also serves About and the changelog, whose text becomes selectable.\n" +
        "- Search: results arrive in pages of 200 as you scroll (the count shows “200+” while more remain); the state (query, scope, option) survives opening an article; choosing a scope closes the panel and reruns the current search; the eye announces “Only unread” or “All results”; after a bulk mark, “undo” stays visible even when read articles are hidden and restores the list.\n" +
        "- End of sync: a failure per account (expired session, quota, network) is kept and named, and the “View details” button opens a dialog listing the failing accounts and the images not retrieved.\n" +
        "- Article header: the account (Feedly, Inoreader, Local) is shown next to the feed name, in dark grey — the feed name stays in the primary colour.\n" +
        "- Article thumbnail: the first attached image is kept (the last one used to win, against the feed order).\n" +
        "- Article swipe: the list of neighbours is capped at 400 identifiers, like the session's sticky articles.\n" +
        "- WorkManager is removed: nothing schedules a sync any more (it only runs with the app open)."
    ),
    "2026-11-09|00:05|Feedly sans plafond, images par priorité, extraction neutre" to ChangelogTranslation(
    "Feedly without cap, images by priority, neutral extraction",
    "- Feedly “mark all read”: the enumeration of unread items runs to exhaustion (no more 5000 cap) — a feed or the whole account beyond that left the oldest unread on the server, reopened at the next sync.\n" +
        "- Images: the queue follows priority — most recent article first, its thumbnail then the images of its body — instead of all thumbnails then all bodies.\n" +
        "- Readability extraction: no more “google.com” Referer header (it had no purpose); the YouTube title (oEmbed) goes through the shared client, with a total timeout instead of none.\n" +
        "- Feedly: the account identifier is cached per token, no longer in a single field that was never filled and would have mixed up two accounts."
    ),
    "2026-11-08|23:36|Images : détail des échecs, SVG, plafond de taille" to ChangelogTranslation(
    "Images: failure details, SVG, size cap",
    "- End of sync: “Images not retrieved: 3 images” with a “View details” button — feed, article, cause and address of each image, in a scrolling list with its indicator; tapping an address copies it (and the dialog confirms). The banner stays 5 s when it carries this button.\n" +
        "- Cause of each failure: HTTP code, timeout, host not found, connection dropped, image too heavy, empty or unreadable image.\n" +
        "- SVG images are supported: thumbnails, body images and favicons.\n" +
        "- A 10 MB cap on every image (body included) and a 30 s total timeout: the 30 MB originals served by some CDNs are cut off and reported as “image too heavy” instead of ending as “timeout”."
    ),
    "2026-11-08|11:15|Inoreader : « tout marquer lu », jeton de renouvellement, À propos" to ChangelogTranslation(
    "Inoreader: “mark all read”, refresh token, About",
    "- “Mark all as read” now goes through the site's button: bulk marking on Inoreader's side, one call per feed, the whole account for the “All articles” view — the server is up to date straight away.\n" +
        "- OAuth token refresh: the refresh token returned by Inoreader is always taken over; without a new token, the old one remains valid (RFC 6749).\n" +
        "- About: Inoreader appears in the presentation and in the features (bulk marking, read/unread state) with its limit — undoing a bulk mark stays local, the site does not reopen an older article."
    ),
    "2026-11-08|10:30|Nommage des APK : PressIA-<version>-<type>-<date>.apk" to ChangelogTranslation(
    "APK naming: PressIA-<version>-<type>-<date>.apk",
    "Debug and release APKs now carry an explicit name including the version number, the type (debug/release) and the build date (e.g. PressIA-1.0.49-release-20261108.apk). Implemented via the renameApks task wired to assemble* in build.gradle.kts."
    ),
    "2026-11-08|01:37|Thème auto sur la lumière, Réglages réorganisés, action Recherche, compte dans les menus" to ChangelogTranslation(
    "Auto theme on ambient light, reorganised Settings, Search action, account in menus",
    "- Automatic mode: with a light sensor, the theme follows ambient light against an adjustable threshold (Settings → Display, 1 lux by default, slider 0–200 lux with the current brightness shown live): at or below that value, dark; above, light. It starts dark until the sensor has spoken, the first reading applies immediately at launch, and later changes wait 5 seconds of stable conditions in both directions — going dark as well as back to light. Without a sensor, the system theme applies as before.\n" +
        "- Settings: two clear blocks, “Article lists” and “Inside an article” — the action icons of the article screen join the second.\n" +
        "- A “Search” action wherever an action can be chosen (shortcut button, swipes, double-tap, vertical swipes); it opens search on the article's feed, and the Search icon is added at the top of the default action icons.\n" +
        "- Long-press menu of a folder, a feed or an article: a “Search” entry with that row's scope; the article menu entries carry their icon (magnifier, up/down arrows).\n" +
        "- The feed's account (or “Local”) appears at the top of these menus and, in the article, attached to the feed name with “-”, same font and colour (“Mediapart - Feedly”) — only when several accounts or local feeds coexist; otherwise the mention is hidden."
    ),
    "2026-11-08|00:24|Images : délai réseau ramené à 10 secondes" to ChangelogTranslation(
    "Images: network timeout cut to 10 seconds",
    "Image downloads waited up to 30 s (total time) before giving up: a single dead image held up the pass and the sync. Thumbnails (`ThumbStore`) as well as body images and favicons (Coil's OkHttp client) are now limited to 10 s for connection, read and total; an image that does not respond counts as a failure and its feed is named in the end-of-sync message."
    ),
    "2026-11-08|00:15|Images en timeout : les flux concernés sont nommés, la synchro reste réussie" to ChangelogTranslation(
    "Timed-out images: the affected feeds are named, the sync still succeeds",
    "An image that does not arrive (timeout, 404…) no longer makes the synchronisation count as a failure: since the articles and the rest went through, the last-sync time is updated normally, and the end message names the feeds missing an image (“Images not retrieved: FrAndroid, …”, four names then “and N other feeds”). The image pass itself is non-blocking: an unexpected error is reported without interrupting the sync."
    ),
    "2026-11-07|23:31|Vue liste : le bouton de raccourci reste à droite sur un article sans image" to ChangelogTranslation(
    "List view: the shortcut button stays on the right on an article without image",
    "On an article without image, the list view moved the read/unread dot into the image's place and removed the shortcut button from the right edge. The empty space now shows the feed's favicon (like the card and compact views) and the shortcut button keeps its position on the right, whatever the setting (read/unread, favourites, share, Instapaper)."
    ),
    "2026-11-07|23:15|Réglages encadrés et note replacée ; la recherche suit la vue des articles" to ChangelogTranslation(
    "Boxed settings and relocated note; search follows the article view",
    "- Each setting now sits in a thin border, with its label, its option and its explanation: the page can be read at a glance, without confusing a switch with the neighbouring paragraph.\n" +
        "- The note “A single volume setting…” opened in the middle of the sync switches; it has moved up under its section title, where it announces the volume and frequency set further down.\n" +
        "- Search results follow the view chosen in Settings (compact, list, card, magazine) instead of always being a list."
    ),
    "2026-11-07|22:56|Liste d'articles : plus de fermeture sur un article au corps énorme (CursorWindow)" to ChangelogTranslation(
    "Article list: no more crash on an article with a huge body (CursorWindow)",
    "Android reads SQLite results in a window of about 2 MB: a single article whose HTML exceeded that size made the whole query unreadable — “Couldn't read row 54, col 0 from CursorWindow” — and the app closed while showing the list. HTML is now capped at 300,000 characters on write (feed body as well as Readability extraction), and a migration truncates once the bodies already stored, for phones already affected."
    ),
    "2026-11-07|22:44|Un flux local déjà abonné est reconnu quelle que soit l'écriture de l'URL" to ChangelogTranslation(
    "An already-subscribed local feed is recognised however the URL is written",
    "The comparison used the exact URL: the same address entered with “http://” instead of “https://”, with or without “www.”, with an extra trailing slash or different case, was accepted as a new feed — two rows for a single feed, two downloads, and duplicate articles in the lists. The comparison key (feedUrlKey) ignores the scheme, the leading “www.”, trailing slashes and case: “HTTP://MiniMachines.NET/Feed/” and “https://www.minimachines.net/feed” are the same feed. Port, path and parameters remain in the key (lowercased): two distinct feeds from the same host stay separate."
    ),
    "2026-11-07|22:27|Ajout d'un flux local dans un dossier fusionné : plus de plantage" to ChangelogTranslation(
    "Adding a local feed to a merged folder: no more crash",
    "The addition wrote the chosen folder as-is into subscriptions.categoryId, whereas a merged folder has no identifier in the database (“merged:informatique”): the foreign key refused the write and the app closed (SQLiteConstraintException). The addition now goes through the common move (moveFeedsToFolder), which finds the feed's real folder and creates it locally if it only exists on an account; an identifier that has become unknown now simply does nothing instead of crashing the database."
    ),
    "2026-11-07|21:34|Accueil : espace sous le dernier flux ; flux local déjà abonné ; synchro locale nommée" to ChangelogTranslation(
    "Home: space under the last feed; already-subscribed local feed; named local sync",
    "- Home: 72 dp of margin at the bottom of the list, the last feed no longer passes under the up/down buttons.\n" +
        "- Adding a local feed: an already-subscribed URL now does nothing (no folder move, no resync) and says so (toast in Accounts, message under the field).\n" +
        "- Local feed sync: the banner names each feed as it arrives (“Receiving articles… (local feeds 2/3: MiniMachines.net)”) and shows the number of images downloaded, as for the aggregators.\n" +
        "- AGENTS.md: full JDK 17 path (the 17.0.20.1 copy no longer has javac)."
    ),
    "2026-11-07|16:15|Marquer lu : la file montante se vide enfin (réponses texte d'Inoreader)" to ChangelogTranslation(
    "Mark as read: the upload queue finally drains (Inoreader text responses)",
    "The two Inoreader calls that answer in plain text — edit-tag (“OK”) and the CSRF token — were declared as String, and thus handed to the JSON converter: every push of a read failed with JsonDecodingException even though the server had applied the marking. The row stayed in the queue, retried on every sync without ever succeeding, and the local read was taken back by the next sync. edit-tag now returns nothing (Unit) and the CSRF token is read as text; a failed push is now logged instead of staying silent. Observed live on an Inoreader cookie session."
    ),
    "2026-11-07|00:21|Dossiers et date de synchro perdus à chaque relance (copie automatique)" to ChangelogTranslation(
    "Folders and sync date lost on every relaunch (automatic copy)",
    "The automatic copy was re-imported at every launch as soon as there was neither local feed nor favourite — the case of a Feedly account alone. Since it only contains local folders, every feed of the account lost its folder (they all fell into “Feeds without folder”) and the last-sync date went back to “Never synchronised”; the next sync put them back in place. It is now only re-imported if the database is truly empty (no subscription, no favourite), and the file now contains only local feeds."
    ),
    "2026-11-06|23:46|À propos à jour, journal plus large" to ChangelogTranslation(
    "About up to date, wider changelog",
    "The About screen credits DeepSeek 4.1 Flash and states Android 8.0 (API 26) as the minimum. The “Features and rules” summary has been reread and completed: sync at the chosen frequency as long as the app is open, article formatting and tables, YouTube videos and non-video iframes, swiping that follows the list you came from (Favourites, Search, Duplicates), Feedly's 31-day rule, Google backup, statistics, Inoreader credentials and local HTTP feeds. In the changelog, the number of changes per version disappears and the date column narrows in favour of the text."
    ),
    "2026-11-06|23:31|Compose 1.7.8 et Material3 1.3.2 (plafond du SDK 34)" to ChangelogTranslation(
    "Compose 1.7.8 and Material3 1.3.2 (capped at SDK 34)",
    "Compose goes from 1.7.4 to 1.7.8 (BOM 2025.03.01) and Material3 from 1.3.1 to 1.3.2, with Material icons following at 1.7.8 (the last published version). This is the maximum compatible with compileSdk 34: Compose 1.8 requires SDK 35, Compose 1.12 requires SDK 37 and AGP 9.1. Kotlin, AGP, Gradle and targetSdk are unchanged, hence no expected behaviour change."
    ),
    "2026-11-06|22:58|File montante vidée jusqu'au bout, balayage Recherche et Doublons, plafonds" to ChangelogTranslation(
    "Upload queue drained to the end, Search and Duplicates swiping, caps",
    "The queue of pending changes no longer has a page cap: it is pushed until empty (a large bulk marking no longer stays three-quarters pending). Swiping from an article opened from Search or Duplicates now follows that screen's list, like Favourites. YouTube video titles are kept in a bounded cache (200) instead of piling up. A feed or a page whose announced size exceeds the cap is refused before even being downloaded. The changelog is now only built when its page is opened."
    ),
    "2026-11-06|22:18|Sauvegarde Google des données locales, balayage des favoris et nettoyages" to ChangelogTranslation(
    "Google backup of local data, favourites swiping and cleanups",
    "Google backup keeps account tokens but no longer the article content: the database (HTML) and thumbnails are excluded, otherwise the 25 MB quota made the whole backup fail. Local RSS feeds, PressIA favourites and the read states of those feeds are copied into a small file (files/sauvegarde-auto.json), rewritten on every move to the background and after every sync, then re-imported on the first launch after a restore; the sync guards of the old database are reset, otherwise the first pass was deemed “recent” and skipped. Swiping from an article opened from Favourites now follows the favourites list (it went back instead of moving to the next favourite). Cleanups: two dead JavaScript hooks in the YouTube player, four DAO methods with no caller, three unused Paging dependencies, impossible identifier for the empty folder (NUL rather than empty string), and readCapped moved to data/Bytes.kt. Restoring a large set of favourites is split into batches of 500 (SQLite variable limit on old Android versions)."
    ),
    "2026-11-06|19:37|Texte barré des articles" to ChangelogTranslation(
    "Struck-through article text",
    "Struck-through text is displayed as such: <s>, <del> and <strike> tags in feeds, and the inline line-through style. Both lines (underline and strikethrough) combine within the same range."
    ),
    "2026-11-06|19:25|Soulignement des articles" to ChangelogTranslation(
    "Underlined articles",
    "Underlined text is displayed as such: <u> and <ins> tags in feeds, and the inline text-decoration: underline style. The formatting does not split the sentence: it is a range of the text, like bold and italic."
    ),
    "2026-11-06|10:44|Iframe non vidéo, tableaux lisibles et surlignage" to ChangelogTranslation(
    "Non-video iframe, readable tables and highlighting",
    "An article iframe is no longer mistaken for a video: only YouTube, Vimeo, Dailymotion and Twitch produce a player, the others (another article's card, a form, comments) are displayed as a link. A table now has a header row on a stronger background and alternately shaded rows. Article highlighting (<mark> tag) is rendered with the theme colour."
    ),
    "2026-11-06|08:04|Balises HTML des articles, extraction Next et échec Readability" to ChangelogTranslation(
    "Article HTML tags, Next extraction and Readability failure",
    "Feed HTML is rendered better: headings (h1 to h6), bold, italic, bullet lists, quotes and image captions have their style. A table used to be lost entirely; it now displays in rows and columns, header included. Readability extracts the body of Next articles without mixing in the comments. And when extraction fails, the article stays displayed in its RSS feed version with a message explaining why (site protection or unreachable page) - instead of replacing the text with a truncated excerpt, and by releasing the Readability pin."
    ),
    "2026-11-05|09:53|Plafond de taille pour les flux et les pages d'articles" to ChangelogTranslation(
    "Size cap for feeds and article pages",
    "Feed bodies and article pages were loaded entirely into memory, with no cap: eight feeds queried in parallel, a server returning an archive or a never-ending body, and the sync died with OutOfMemory. The same cap as a thumbnail now applies - 5 MB for a feed, 8 MB for an article page - and an overflow is a retrieval failure, logged for the local feed concerned."
    ),
    "2026-11-05|08:42|Minuterie de synchronisation au premier plan" to ChangelogTranslation(
    "Foreground sync timer",
    "Returning to the foreground resynced, but an app left open on the same screen also never resynced: the timer was missing. While the screen is visible, a loop sleeps until the \"Sync frequency\" setting is due, then goes through the same gate (option, sources and freshness checked again), and waits for the pass to finish. It stops when the app goes to the background; with a \"manual\" frequency it does not sync but keeps listening for a setting change. A failed attempt is not retried every minute."
    ),
    "2026-11-05|08:11|Synchronisation au retour dans l'application" to ChangelogTranslation(
    "Sync when returning to the app",
    "Automatic sync only started when the activity was created: an app left in the background and then reopened (process still alive) never resynced, and \"Last sync\" could date from the day before despite a ten-minute setting. Every return to the foreground now goes through the same gate — option and freshness window checked again — and does not cancel a sync already in progress."
    ),
    "2026-11-05|00:55|Vidéo : un seul lecteur, celui du site ; le retour fonctionne" to ChangelogTranslation(
    "Video: a single player, the site's; Back works",
    "The \"YouTube videos\" setting disappears, and with it the in-house player: videos now play on YouTube's embed page, with its own controls (play, seek bar, quality, subtitles) — and it no longer pauses by itself a few seconds after the start, which the watch page did (its player believes it is invisible). Another fix: while the video was playing, pressing Back was consumed before the app — it no longer left the article, and it even stopped playback along the way. The key is now handed back to the app, both in fullscreen and in the article: fullscreen closes first, the article is left afterwards."
    ),
    "2026-11-04|08:58|Statistiques indexées, rafraîchissement allégé" to ChangelogTranslation(
    "Indexed statistics, lighter refresh",
    "\"Marked read without opening\" looked for a reading event for each read article: the subquery scanned the whole events table, once per article. The columns articles.readAt, reading_events.articleId and reading_events.openedAt are indexed (database 6 → 7). And every refresh loaded 2000 full articles, HTML included, to keep only the IDs for swiping: an IDs-only query provides them."
    ),
    "2026-11-04|08:06|Inoreader, doublons et comptes parallèles : requêtes et verrous" to ChangelogTranslation(
    "Inoreader, duplicates and parallel accounts: requests and locks",
    "\"Mark all read\" on Inoreader requested the CSRF token article by article, i.e. two HTTP requests per article: it is now requested once for the loop. \"Mark all duplicates read\" emptied the sync queue once per duplicate; a single grouped send empties it once. Finally, accounts synced in parallel lost preferences (expired sessions, reconciliation totals): these DataStore JSON tables are now modified under lock."
    ),
    "2026-11-04|01:43|Dossier vide : plus aucun article ; articles collants bornés" to ChangelogTranslation(
    "Empty folder: no more articles; sticky articles capped",
    "A folder with no feeds displayed every article in the app: the query took \"empty folder\" for \"no folder\". It now displays nothing, and \"mark all read\" no longer marks the whole account there (same confusion). On the other hand, articles kept visible after being read during the session accumulated without limit, each bound one by one in the query: the list is capped at 400, the most recent kept."
    ),
    "2026-11-04|01:27|Sélection : chercher et traduire ; Feedly garde ses non-lus" to ChangelogTranslation(
    "Selection: search and translate; Feedly keeps its unread",
    "An article's selection menu offered \"Copy\" and \"Select all\"; it adds \"Search the web\" and \"Translate\", which open the browser on the selected text. Compose does not hand the selection to this menu: both actions have it copied, then read the clipboard back (the text is therefore copied along the way). In settings, an option \"Feedly: keep unread beyond 31 days\", enabled by default, prevents syncs from closing articles that Feedly itself marks read past that delay: their unread state is preserved."
    ),
    "2026-11-03|00:04|Retour sur un article : c'est bien celui qu'on avait laissé" to ChangelogTranslation(
    "Back on an article: it is indeed the one that was left",
    "The displayed article was a single app-wide value, overwritten on every open: after a detour through Favorites (or Search), going back to the previously opened article returned the one just opened from Favorites. Each navigation entry now carries its own article, including the one reached by horizontal swipe: going back returns exactly the article left at that spot. The previous fix still applies (going back from Favorites to the page you came from)."
    ),
    "2026-11-02|23:48|Retour depuis Favoris : l'article ne se rouvre plus" to ChangelogTranslation(
    "Back from Favorites: the article no longer reopens",
    "From Favorites, opening an article and then returning to the list left the article as the \"last content page\": the next Back, instead of returning the page you came from, popped towards a vanished destination and then recreated it — the article reopened. The back target is now read from the navigation stack (the first content page actually located below the utility screen), the last-page memory only serving as a fallback. Opening Favorites from an article still brings you back there, as before."
    ),
    "2026-11-02|23:14|Liste : le bouton haut remonte d'un trait" to ChangelogTranslation(
    "List: the top button scrolls up in one go",
    "On a very long list, the \"back to top\" button advanced in stages: each jump re-estimated the row height and restarted the animation, so the run lasted tens of seconds and finished article by article. The scroll up is now continuous, at the maximum speed the list can compose, bounded in time: a few frames suffice whatever the number of articles, then the list settles exactly at the top. All three lists (articles, magazine view, subscriptions) benefit."
    ),
    "2026-11-02|22:53|Favoris : un article lu depuis la liste ne s'y invite plus" to ChangelogTranslation(
    "Favorites: an article read from the list no longer turns up there",
    "The \"sticky\" list keeps articles that became read during the session visible, so they do not vanish under your finger. That courtesy ignored the scope: an article opened from \"All articles\" thus reappeared at the top of Favorites although it is not starred there. Kept articles are only exempt from the \"unread only\" filter: the displayed stream and the favorites set also apply to them."
    ),
    "2026-11-01|16:31|Liste : l'appui long ne fait plus sauter la vue" to ChangelogTranslation(
    "List: long press no longer makes the view jump",
    "The long-press menu (\"mark newest / oldest as read\") wrote to the database BEFORE making the articles \"sticky\". Under the \"unread only\" filter (the default), the reactive list therefore removed them for one emission, then showed them again: rows disappeared and came back, and the scroll jumped position instead of staying on the article being viewed. The IDs are now added to the \"sticky\" articles before the write, as for a simple read: they stay in place, merely dimmed."
    ),
    "2026-11-01|02:00|Vidéo YouTube : bouton plein écran à deux icônes" to ChangelogTranslation(
    "YouTube video: fullscreen button with two icons",
    "The fullscreen button in the player bar was indistinguishable from a corner of the image: an empty square, barely lighter in fullscreen, and the site's controls (CC, wheel, ⤢, progress) appeared on top of ours in the same corner once the video was large enough — hence taps that shrank the video instead of pausing it, and others that restored it. The button now carries the app's two icons (expand / collapse) and turns red in fullscreen, YouTube's controls are hidden, and the site's mini-player no longer installs itself. Along the way, play and stop go through the YouTube player API (like its buttons): they no longer trigger a reload of the video, and the play/pause icon follows the player's real state."
    ),
    "2026-10-31|10:42|Vidéo YouTube : interface au choix, plein écran natif" to ChangelogTranslation(
    "YouTube video: selectable interface, native fullscreen",
    "A \"YouTube videos\" setting chooses the player presentation: \"PressIA controls\" (default) keeps the watch page, where YouTube delivers a player without commands and where the picture is composed reliably — the app lays out its own (play/pause, ±10 s, bar, sound, speeds, loop); \"YouTube interface\" loads the embed page with a browser User-Agent, and YouTube then shows its own controls, which are real buttons. Fullscreen is now the app's own: the view is moved over the whole window, in landscape, without reloading the page — hence without restarting the video —, and ✕ (or Back) puts it back. In PressIA mode, a safeguard prevents YouTube from cancelling playback when returning from fullscreen: it ignored every resume, and the video stayed stuck in pause."
    ),
    "2026-10-31|04:17|Article : liens dans le texte, texte sélectionnable" to ChangelogTranslation(
    "Article: links within the text, selectable text",
    "A link in the article body wrapped to the next line: it formed a separate block in the middle of a sentence. A container (p, li, heading, quote) is now flowed as a whole, its links being only clickable ranges — dominant color, underlined — whose tap opens the browser. Only a link outside any paragraph remains a separate block. Along the way, inline text (bold, italic, span) is no longer lost: it was neither text, nor link, nor media, and disappeared from the paragraph. The article text is also selectable (long press): handles and \"Copy / Select all\", without hindering swiping from one article to another."
    ),
    "2026-10-27|20:50|Vidéo YouTube : des contrôles qui répondent" to ChangelogTranslation(
    "YouTube video: controls that respond",
    "The controls of the YouTube mobile player are painted on a canvas: pause, settings and the seek bar had no effect, wherever you tapped. The player now receives its own controls, as real elements of the page: a tap on the picture pauses or resumes, a double tap on the left/right rewinds or forwards 10 s, and a bottom bar gives play/pause, elapsed time and duration, progress (tap and drag), sound and settings. The settings menu offers playback speed (0.5× to 2×) and loop playback. The sound stays active even when the player itself mutes it, unless you mute it from the bar."
    ),
    "2026-10-27|19:56|Vidéo YouTube : la barre d'avancée avance vraiment" to ChangelogTranslation(
    "YouTube video: the seek bar really seeks",
    "On the mobile player, the seek bar is painted on a canvas: no tap or drag produced a seek (at best the preview frame of the target time, then playback resumed at the previous time), and the document contains no bar element that could be made clickable. A bar specific to the player is therefore injected into the page: it receives gestures directly (and not the browser, which cancelled the gesture with a `pointercancel` after a few pixels of travel) and moves `video.currentTime`. The video block is no longer painted black before it has its size — no more black frame over the whole screen on tap — and a finger placed on a player is no longer taken for an article swipe."
    ),
    "2026-10-27|12:45|Démarrage : le filtre « non-lus seuls » ne peut plus planter" to ChangelogTranslation(
    "Startup: the \"unread only\" filter can no longer crash",
    "The filter setting was read in the ViewModel constructor: when DataStore answers without suspending (preferences already in memory), the assignment happened during construction, before the Compose state existed — NullPointerException at startup. The property is declared before the initialization block, and the startup read is now scheduled on `Dispatchers.Main` without `.immediate`: it runs after the constructor, whatever the order of declarations. `loaded`, assigned by the first fill, is moved up the same way."
    ),
    "2026-10-27|08:39|Vidéo : plus de lecture à l'ouverture de l'article" to ChangelogTranslation(
    "Video: no more playback when opening the article",
    "The embedded YouTube player started by itself: the watch page launches itself once loaded, and the WebView was created as soon as the article was displayed — sound started before any gesture. Nothing is now loaded without a tap: the block shows the video poster, and the tap opens the player. The 20 s fallback timer now only runs from that tap, otherwise it would have declared failure while the poster was still displayed. The poster and the button are now a single component, shared by the YouTube player, the `<video>` video and the \"open on YouTube\" fallback."
    ),
    "2026-10-26|00:55|YouTube : l'image revient ; lecteur natif corrigé" to ChangelogTranslation(
    "YouTube: the picture is back; native player fixed",
    "The embedded YouTube player played sound without picture: the embed page (`youtube.com/embed/…`) does feed the video decoder, but no picture reaches the screen — whereas the watch page (`m.youtube.com/watch`), a top-level document, renders the video normally in the same WebView. That is also what tapping the embed's title does, and what worked. The player therefore loads the watch page, dressed with an injected stylesheet that hides the header and side contents and pins the player to the top: the 16/9 block shows only the video. The error reading in the page, which switched to the poster, disappears (it triggered wrongly and opened the YouTube app). Finally, the native `<video>` player started before its preparation — hence never: it launches playback in `onPrepared`, and is no longer created outside the window."
    ),
    "2026-10-26|00:32|Article : barre de défilement ; journal : barre plus fine" to ChangelogTranslation(
    "Article: scrollbar; changelog: thinner bar",
    "The article screen finally draws a scrollbar on the right edge: a thumb whose length is the visible share of the article and whose position is the progress (computed in the draw phase, scrolling recomposes nothing). Width 3 dp, within the text's 16 dp margin; minimum length 36 dp to stay visible on a very long article; nothing is drawn when the text fits the screen, nor during a swipe (the gesture icon occupies that edge). The changelog's goes from 6 dp to 3 dp, for the same discreet marker."
    ),
    "2026-10-26|00:16|Démarrage : plus de plantage du filtre « non-lus seuls »" to ChangelogTranslation(
    "Startup: no more crash of the \"unread only\" filter",
    "The ViewModel assigned the read/unread filter before its Compose state was created: when preferences were already in memory (process woken by sync, activity recreated), the assignment happened during construction and the app crashed (NullPointerException). The property is now declared before the initialization block, with the rule as a comment."
    ),
    "2026-10-25|23:52|Feedly : les vieux non-lus ne sont plus refermés par la synchro" to ChangelogTranslation(
    "Feedly: old unread items are no longer closed by sync",
    "Feedly automatically marks as read all unread articles older than 31 days. The service's read/unread state is therefore no longer applied beyond that delay: an already known article keeps its local state (read or unread), and reconciliation no longer closes unread items older than the window. An article arriving for the first time keeps the state announced by the server."
    ),
    "2026-10-25|22:41|Version : un incrément par évolution, pas par compilation" to ChangelogTranslation(
    "Version: one increment per change, not per build",
    "The version number no longer moves at every build: as long as the current change is not committed, it keeps the number it received on the first build. Fixing and rebuilding ten times therefore no longer advances ten patch levels; the next commit opens the following version."
    ),
    "2026-10-25|01:50|Session expirée : raccourci « Reconnecter » dans le bandeau" to ChangelogTranslation(
    "Expired session: \"Reconnect\" shortcut in the banner",
    "The expired-session message carries a \"Reconnect\" button that opens the sign-in page of the relevant account's service directly (Feedly, Inoreader), without going through Accounts; Instapaper and an unknown provider lead back to Accounts. The banner stays displayed 12 s instead of 4 s to leave time to touch the shortcut."
    ),
    "2026-10-25|01:50|Reconnexion d'un compte récent : synchro normale" to ChangelogTranslation(
    "Reconnecting a recent account: normal sync",
    "A reconnection (same account, new token) whose last successful sync is less than a month old launches the normal sync instead of the first history sync: the history is already in the database. An unknown account, or one left more than a month without sync, resumes the full pass."
    ),
    "2026-10-25|01:50|À propos : fonctionnalités et règles à jour" to ChangelogTranslation(
    "About: features and rules up to date",
    "Inoreader accounts, reconnection without history, expired-session shortcut, local search (title by default, text option, cap at 200 results, undoable marking), duplicates across all unread, preserved favorites source, and a new \"Version and changelog\" entry."
    ),
    "2026-10-25|01:41|Journal des modifications : barre de défilement" to ChangelogTranslation(
    "Changelog: scrollbar",
    "The changelog shows a scrollbar on the right edge of the list: the thumb's length indicates the visible share of the 200-odd changes. It only appears when the list exceeds the screen."
    ),
    "2026-10-25|01:34|Journal des modifications : heure et minute sous chaque date" to ChangelogTranslation(
    "Changelog: hour and minute under each date",
    "Each changelog item now displays the commit time (`HH:mm`) under its date, which separates two changes on the same day. The history was regenerated with these times."
    ),
    "2026-10-25|01:29|Journal des modifications" to ChangelogTranslation(
    "Changelog",
    "Page reachable by touching the version number and the build date (drawer, About). The version number advances automatically with each change to the app: no need to think about it."
    ),
    "2026-10-25|00:43|Choix de portee unifie et source des favoris conservee" to ChangelogTranslation(
    "Unified scope chooser and preserved favorites source",
    "- Search: mark all read becomes an icon (DoneAll, then Undo to cancel)\n" +
        "- Search and Favorites: scope lists in the Home order, with folder icon and feed favicon\n" +
        "- Favorites: the feed chooser scrolls (height bounded before scrolling)\n" +
        "- articles.feedTitle (migration 5 to 6): the source is frozen with the article, favorites of a deleted feed keep their provenance"
    ),
    "2026-10-25|00:08|Ecran Recherche : etat conserve, titre par defaut, marquage annulable" to ChangelogTranslation(
    "Search screen: state preserved, title by default, undoable marking",
    "- Search state (query, scope, text option, results) moved into\n" +
        "  PressVM: opening an article or going through another page then coming back\n" +
        "  finds the list and its position again. It only disappears when the app\n" +
        "  closes.\n" +
        "- Title search by default (author included), \"Include text\" switch to add\n" +
        "  summary and content: systematic full text brought back many irrelevant\n" +
        "  results. Changing scope or option clears the results, which would no longer\n" +
        "  match the displayed label.\n" +
        "- Page opened without a query: field focused and keyboard open (FocusRequester).\n" +
        "  Field moved up, button and switch on one line, results area enlarged\n" +
        "  accordingly.\n" +
        "- New search: the list is rebuilt (searchEpoch) and starts again at the\n" +
        "  top, without losing the position on a simple re-read.\n" +
        "- \"Mark all read\" button on the results, with undo\n" +
        "  (\"Undo - N articles marked read\"); marking and undo re-read the\n" +
        "  search so that the read/unread dots follow, including for a single tap."
    ),
    "2026-10-24|23:42|Recherche limitee a la base locale, doublons sur tous les non lus" to ChangelogTranslation(
    "Search limited to the local database, duplicates across all unread",
    "- Search: no more calls to the account, only the local database is queried\n" +
        "  (the articles the reader can open). The account search being\n" +
        "  partial, it hid results and the displayed count was not\n" +
        "  the library's. The screen reports the display cap (200) instead\n" +
        "  of letting one believe the list stops there.\n" +
        "- Duplicates: the query covers all unread, without LIMIT (a cap sorted\n" +
        "  by date made old duplicates invisible and the screen announced\n" +
        "  \"no duplicates\"). Grouping goes through a tested pure function\n" +
        "  (groupDuplicates) and the screen becomes a LazyColumn to hold the load.\n" +
        "- Test: duplicate groups sorted, most recent first, empty hash ignored."
    ),
    "2026-10-24|08:51|Recherche, doublons, Instapaper : corrections d'audit (2.5, 2.9, 2.10)" to ChangelogTranslation(
    "Search, duplicates, Instapaper: audit fixes (2.5, 2.9, 2.10)",
    "- Search: the local database is queried first; the account search,\n" +
        "  partial (Feedly returns only a few entries), hid the results\n" +
        "  already in the database (3 instead of 200). The scope panel is height-bounded\n" +
        "  and scrollable, and the results list takes the remaining space: the button\n" +
        "  \"Search\" and the results no longer go off screen.\n" +
        "- Duplicates: \"Mark all read except the most recent\" now offers an\n" +
        "  undo (chip, plus a button on the screen that stays reachable once\n" +
        "  the chip is cleared) and the undo refills the group list.\n" +
        "- Instapaper: a folder filing or a tag application refused by the\n" +
        "  service are reported, instead of a misleading \"Sent to Instapaper\"."
    ),
    "2026-10-23|23:58|Article : lecteur video integre (balise video) et liens cliquables" to ChangelogTranslation(
    "Article: embedded video player (video tag) and clickable links",
    ""
    ),
    "2026-10-23|23:22|Inoreader session : logs de diagnostic pour le fallback JS" to ChangelogTranslation(
    "Inoreader session: diagnostic logs for the JS fallback",
    "Adds detailed logs at each step of the session verification flow:\n" +
        "- tryConnect: number of candidates, busy/done state, webView/jsInterface presence\n" +
        "- verifyWebSession: appId/appKey/webView/jsInterface status before the JS fallback\n" +
        "- checkSessionViaJs: start of the call, callback response, result content\n" +
        "- \"I'm signed in\" button: log on click\n" +
        "\n" +
        "This allows diagnosing precisely why the session is not detected."
    ),
    "2026-10-23|23:04|Corrige l'import AndroidView et restaure la WebView Inoreader" to ChangelogTranslation(
    "Fixes the AndroidView import and restores the Inoreader WebView",
    "- ArticleScreen.kt: the AndroidView import used the wrong package\n" +
        "  (androidx.compose.ui.platform instead of androidx.compose.ui.viewinterop).\n" +
        "  This blocked the whole module compilation.\n" +
        "- InoreaderSignInScreen.kt: the WebView now uses fillMaxHeight(0.6f)\n" +
        "  instead of weight(1f) to guarantee its display in the parent Column.\n" +
        "  \"I'm signed in to Inoreader\" button added to trigger the\n" +
        "  verification after user sign-in."
    ),
    "2026-10-23|09:09|Inoreader session : vérification via JavaScript dans la WebView" to ChangelogTranslation(
    "Inoreader session: verification via JavaScript in the WebView",
    "Adds a JavaScript fallback when the native cookies (CookieManager)\n" +
        "do not allow authenticating the Reader API from OkHttp:\n" +
        "\n" +
        "- InoreaderJsInterface: JavaScript interface exposed to the WebView to\n" +
        "  receive the fetch result\n" +
        "- checkSessionViaJs: injects a script that calls\n" +
        "  simple_api/?AppId=...&AppKey=...&get_user_info with credentials:\n" +
        "  'same-origin' from the web page context, reproducing\n" +
        "  exactly the behaviour of the Inoreader extension (session cookies\n" +
        "  sent automatically by the browser, including HttpOnly)\n" +
        "- 10 s timeout on the JS call so as not to block the interface\n" +
        "\n" +
        "The session cookie (ssid) is used as token if the JS succeeds.\n" +
        "Note: this token may not work from OkHttp for subsequent API\n" +
        "calls — the OAuth path remains recommended."
    ),
    "2026-10-23|08:40|Contenu HTML article : liens cliquables vers le navigateur externe" to ChangelogTranslation(
    "Article HTML content: clickable links to the external browser",
    ""
    ),
    "2026-10-23|08:33|Vue magazine : icone du balayage dans la bande decouverte ; Doublons : bouton desactive avec spinner" to ChangelogTranslation(
    "Magazine view: swipe icon in the discovery strip; Duplicates: button disabled with spinner",
    "In magazine the swipe star sits on the right, on the meta line (it was drawn on the dot side, hence hidden under the offset line: the gesture showed nothing). The Duplicates button is disabled and shows a spinner during the analysis."
    ),
    "2026-10-23|00:34|Inoreader session : un hôte à la fois pour le cookie" to ChangelogTranslation(
    "Inoreader session: one host at a time for the cookie",
    "The session cookie is now sent per host (www.inoreader.com\n" +
        "first) instead of being concatenated across 8 hosts, which matches the\n" +
        "browser behaviour (credentials: same-origin)."
    ),
    "2026-10-23|00:22|Inoreader session : mécanisme d'authentification corrigé (selon l'extension)" to ChangelogTranslation(
    "Inoreader session: authentication mechanism fixed (according to the extension)",
    "The Inoreader extension (v6.0.12) does NOT use the\n" +
        "Authorization: GoogleLogin auth= header with reader/api/0/user-info. It passes\n" +
        "AppId and AppKey as URL query parameters (?AppId=...&AppKey=...),\n" +
        "uses the simple_api/ endpoint (?get_user_info), and authenticates via the\n" +
        "session cookie (credentials: same-origin).\n" +
        "\n" +
        "- CloudApis.kt: new userInfoSimple method with AppId/AppKey as\n" +
        "  @Query and Cookie header, simple_api/ endpoint\n" +
        "- Providers.kt: verifyWebSession uses the full cookie + simple_api/\n" +
        "  instead of the individual tokens + reader/api/0/ + GoogleLogin auth=\n" +
        "- InoreaderSignInScreen.kt: sessionCandidates() returns the full cookie\n" +
        "  as first item (Cookie header), then the extracted tokens\n" +
        "\n" +
        "The “WebView session” path should now work when the user is\n" +
        "logged in to inoreader.com in the WebView."
    ),
    "2026-10-22|23:53|Inoreader session : diagnostics élargis, capture document.cookie" to ChangelogTranslation(
    "Inoreader session: broader diagnostics, document.cookie capture",
    "The Inoreader session cookie is now properly captured (8 hosts, including\n" +
        "ssid/bsid/al), but none of them is a valid Reader API token (all 401).\n" +
        "\n" +
        "- INOREADER_SESSION_COOKIES: adds SSID and BSID to the recognised names\n" +
        "- Reading document.cookie through JavaScript as a complementary source\n" +
        "  (CookieManager may miss HttpOnly cookies, and vice versa)\n" +
        "- Detailed per-host logs to identify which cookie is present\n" +
        "- WebSession “null” logs the number of candidates and the AppAuth state\n" +
        "\n" +
        "The blocker remains: Inoreader's web session cookie (ssid/bsid/al)\n" +
        "is not accepted as a GoogleLogin auth token by the user-info API. We\n" +
        "either have to find the right cookie→token exchange mechanism, or use\n" +
        "manual token entry (already available on the screen)."
    ),
    "2026-10-22|23:22|Inoreader session : diagnostiquer et élargir la capture du cookie" to ChangelogTranslation(
    "Inoreader session: diagnose and broaden cookie capture",
    "The Inoreader session cookie was not always captured:\n" +
        "\n" +
        "- INOREADER_COOKIE_HOSTS covered only 2 variants (https, no trailing slash);\n" +
        "  http, www/apex, and the forms with or without a trailing slash depending on\n" +
        "  the exact domain on which Inoreader sets the cookie were missing.\n" +
        "- No diagnostic was emitted when the cookie could not be found: the user\n" +
        "  saw a generic “Invalid Inoreader session” message without knowing whether\n" +
        "  the problem was a missing cookie, a missing App ID/Key, or the API.\n" +
        "- Providers.kt: a token (t) was misnamed in the verifyWebSession log.\n" +
        "\n" +
        "Logs (PressIA) now help identify where it gets stuck:\n" +
        "  * Inoreader cookie: no cookie found on the N hosts\n" +
        "  * Inoreader verifyWebSession SID...: 401/403/network...\n" +
        "  * Inoreader verifyWebSession: null - N candidate(s) - AppAuth=OK/MISSING"
    ),
    "2026-10-22|22:17|Vignettes : ne plus perdre l'image connue ; flux local : titre de la chaine au lieu de l'URL" to ChangelogTranslation(
    "Thumbnails: stop losing the known image; local feed: channel title instead of the URL",
    ""
    ),
    "2026-10-22|22:01|OAuth : retour traite aussi sur une activite deja vivante (onNewIntent)" to ChangelogTranslation(
    "OAuth: return also handled on an already living activity (onNewIntent)",
    "The pressia://oauth link received by onNewIntent now feeds the hoisted state that consumes it, as on first launch. By the way: the justification no longer exists in the settings."
    ),
    "2026-10-22|00:57|Inoreader : renouvellement automatique du jeton OAuth" to ChangelogTranslation(
    "Inoreader: automatic OAuth token renewal",
    "The OAuth access token expires quickly (on the order of an hour at Inoreader) and\n" +
        "PressIA kept ONLY it: the `refresh_token` delivered by the code exchange was\n" +
        "thrown away, `Prefs.REFRESH` was never filled, and no\n" +
        "`grant_type=refresh_token` call existed. The account therefore died at expiry —\n" +
        "the entire login procedure had to be redone.\n" +
        "\n" +
        "- `OAuth.inoreaderTokens` retrieves BOTH tokens (access + refresh);\n" +
        "  `OAuth.inoreaderRefresh` requests a new one. A response without a\n" +
        "  `refresh_token` keeps the old one (it is still valid).\n" +
        "- The refresh token travels with the account in the registry\n" +
        "  (`CloudAccount.refreshToken`, serialised with the account — and therefore covered by\n" +
        "  `SECRET_PREFS`, never exported without explicit consent).\n" +
        "- `InoreaderProvider.call` wraps each API call: on 401 it renews\n" +
        "  ONCE and replays the call. A `CancellationException` is never\n" +
        "  confused with a token to be renewed.\n" +
        "- `PressRepository.renewInoreaderToken` performs the renewal — it is the\n" +
        "  only one that knows where to read and rewrite the refresh token — and keeps\n" +
        "  the account identity: its folders, subscriptions and articles\n" +
        "  follow.\n" +
        "\n" +
        "The OAuth path thus becomes the most durable of the two (no more monthly\n" +
        "reconnection), and the session path (WebView cookie) remains available\n" +
        "for those without a registered application."
    ),
    "2026-10-22|00:47|Comptes : bouton « Identifiants Inoreader » plus discret" to ChangelogTranslation(
    "Accounts: more discreet “Inoreader credentials” button",
    "The button that opens the credentials dialog is not a connection\n" +
        "action: it is a technical lookup. It therefore becomes a `TextButton`\n" +
        "instead of the `OutlinedButton` used for aggregator connections — no border,\n" +
        "15 dp icon, `bodySmall` label in a muted colour, aligned to the\n" +
        "left. The distinction is visible at a glance.\n" +
        "\n" +
        "The help paragraph under the button disappears: the dialog itself explains\n" +
        "what the three values are."
    ),
    "2026-10-22|00:29|Comptes : bouton « Identifiants Inoreader » (affichage et remplacement)" to ChangelogTranslation(
    "Accounts: “Inoreader credentials” button (display and replacement)",
    "In the Accounts screen, Inoreader section: a button opens a dialog showing\n" +
        "the credentials used by the application and lets you replace them.\n" +
        "\n" +
        "- App ID and App Key: Inoreader's “application authentication”, required on\n" +
        "every call. A credential equal to the default value is stored EMPTY: the\n" +
        "default value thus stays alive.\n" +
        "- AUTH: the `Authorization: GoogleLogin auth=...` header of the connected account, with\n" +
        "the full header repeated under the field (that is what counts; the field\n" +
        "only carries the bare token). Secret values are masked by default\n" +
        "(eye button): a glance at someone else's screen must not be enough to\n" +
        "read a token.\n" +
        "\n" +
        "`PressRepository.replaceAccountToken` replaces the token IN PLACE: the account\n" +
        "keeps its `id`, and therefore its folders, subscriptions and articles. The new\n" +
        "token is verified with the service before being written — refused if it is not\n" +
        "accepted, and also refused if it belongs to ANOTHER user (a valid but\n" +
        "foreign token must not take over the account's data)."
    ),
    "2026-10-22|00:20|Inoreader : identifiants d'application par defaut (ceux de l'extension)" to ChangelogTranslation(
    "Inoreader: default application credentials (those of the extension)",
    "The Inoreader API requires double authentication: the “application\n" +
        "authentication” (AppId / AppKey) on EVERY call, alongside the user\n" +
        "authentication. The headers were missing -> 403 on all Inoreader\n" +
        "calls.\n" +
        "\n" +
        "By default, we reuse those of the official browser extension\n" +
        "(Inoreader Browser Extension, “Innologica”):\n" +
        "  APP_ID  = 1000001524\n" +
        "  APP_KEY = uxILTlPQilTphfcf4xwBEspL_0EDaUZL\n" +
        "Public by construction (the extension is client-side JavaScript) and\n" +
        "identical in all its bundles (background, popup, subscribe, toast).\n" +
        "They serve for the “application authentication”, not for OAuth.\n" +
        "\n" +
        "`local.properties` or the environment override them: an application\n" +
        "declared by the developer remains a priority.\n" +
        "\n" +
        "Consequence on the Accounts screen: the Inoreader OAuth block now starts\n" +
        "with EMPTY fields. The default credential does not have our redirect URL\n" +
        "(`pressia://oauth/inoreader`) declared — Inoreader would refuse the\n" +
        "return. The “session” path (WebView cookie), for its part, needs\n" +
        "no registered application.\n" +
        "\n" +
        "The headers remain omitted when the credentials are missing: there is no point\n" +
        "in sending an empty header, the refusal would be the same."
    ),
    "2026-10-22|00:14|Inoreader : connexion par session (cookie de la WebView) + en-tetes AppId/AppKey" to ChangelogTranslation(
    "Inoreader: session sign-in (WebView cookie) + AppId/AppKey headers",
    "Mechanism of the official Inoreader browser extension, transposed to a\n" +
        "native application: the www.inoreader.com page opens in a WebView,\n" +
        "the user signs in there, and the session cookie is retrieved from the native\n" +
        "cookie jar (CookieManager). The cookie carries the session identifier (SID,\n" +
        "ClientLogin protocol), which the Reader API accepts in the\n" +
        "`Authorization: GoogleLogin auth=...` header — the same scheme as the OAuth token,\n" +
        "so there is nothing to distinguish on the provider side.\n" +
        "\n" +
        "- `InoreaderSession.kt` (pure, tested): extraction of the candidate values from the\n" +
        "  cookie, SID/LSID first (Inoreader counts requests against quota).\n" +
        "- `InoreaderSignInScreen.kt`: WebView + cookie capture, like\n" +
        "  `FeedlySignInScreen`. Validation is done by a REAL API call\n" +
        "  (`user-info`), never on a mere resemblance.\n" +
        "- `FeedProvider.verifyWebSession` + `WebSession`: contract for verifying\n" +
        "  a web session (default: not supported).\n" +
        "- `AppId` / `AppKey`: the Inoreader API requires them on every call (403\n" +
        "  otherwise). They were missing — published in `InoreaderAppAuth` and injected\n" +
        "  as headers by the Retrofit client's interceptor. Headers omitted when the\n" +
        "  credentials are missing (the refusal would be the same).\n" +
        "- The Inoreader OAuth sign-in remains available (Accounts -> “Inoreader OAuth\n" +
        "  sign-in”): the two paths coexist.\n" +
        "\n" +
        "The “connection blocked?” notice only triggers if the sign-in form has\n" +
        "disappeared without a readable cookie — otherwise it would be a simple user\n" +
        "in the middle of entering their credentials.\n" +
        "\n" +
        "Also contains the repository's work in progress (network policy, hierarchical\n" +
        "navigation, OAuth CSRF, preferences, list rendering)."
    ),
    "2026-10-20|23:34|Sauvegarde : exclut la date de dernière synchro de l'export et de l'import" to ChangelogTranslation(
    "Backup: excludes the last sync date from export and import",
    "LAST_SYNC_AT is a device-specific freshness guard: restoring an\n" +
        "old backup imported the date of the original device, which caused a\n" +
        "synchronisation to be skipped or restarted for no reason. The key joins\n" +
        "NON_EXPORTED_PREFS (filtered on export as on import) and leaves ENTRIES, like\n" +
        "the other local states (restored favourites, favicon caches).\n" +
        "\n" +
        "Test: last_sync_at absent from ENTRIES and present in NON_EXPORTED_PREFS; real export\n" +
        "verified on the emulator (the produced JSON no longer contains the key)."
    ),
    "2026-10-20|08:36|Page d'accueil prise en compte immédiatement ; le retour mène à l'accueil configuré" to ChangelogTranslation(
    "Home page taken into account immediately; Back leads to the configured home",
    "- homeRoute follows the setting live: Back climbs towards the configured home and only\n" +
        "  closes the application once on it (Settings → last content page → new\n" +
        "  home page).\n" +
        "- Deterministic startup: navigation is composed only once the setting has been read (otherwise the\n" +
        "  NavController kept the default home); the start route stays frozen so as not to\n" +
        "  eject the user from Settings.\n" +
        "- goHome() brings everything back to Home in classic mode; hierarchy unchanged in\n" +
        "  “All articles” mode.\n" +
        "- AGENTS.md: return rule and note on the start page setting."
    ),
    "2026-10-20|08:14|Navigation hiérarchique quand « Tous les articles » est l'accueil ; réglage de page d'accueil" to ChangelogTranslation(
    "Hierarchical navigation when “All articles” is the home; home page setting",
    "- Root hierarchy (“All articles”) → Home → folder/feed: Back and the right\n" +
        "  swipe climb one level; an article returns to the feed list.\n" +
        "- At the root, the swipe opens the drawer (“menu” hint); elsewhere it climbs one\n" +
        "  level (“Home” hint).\n" +
        "- Back swipe shared between StreamScaffold and SubscriptionsScreen\n" +
        "  (rememberBackSwipeState, Modifier.backSwipe, SwipeBackHint): it starts from the date\n" +
        "  separator line, away from article rows, which keep their own gesture.\n" +
        "- Start page: homeScreen starts at null and the session route is frozen at the\n" +
        "  first read; the “All articles” setting applies again on launch and\n" +
        "  the choice from Settings no longer recreates navigation (you stay there).\n" +
        "- AGENTS.md: navigation, swipe, start page setting."
    ),
    "2026-10-19|23:49|Titres : liste 16 sp, article et barre 19 sp ; icône dossier dans le titre" to ChangelogTranslation(
    "Titles: list 16 sp, article and bar 19 sp; folder icon in the title",
    "- Default title of lists brought back to 16 sp (cancels the 15 sp of the previous batch).\n" +
        "- Top bar at 19 sp everywhere: StreamScreen, ViewTitle (Home), Favourites,\n" +
        "  Feedly and OAuth sign-in.\n" +
        "- Folder title: folder icon next to the label."
    ),
    "2026-10-19|23:40|Barre de titre à 16 sp (StreamScreen et ViewTitle)" to ChangelogTranslation(
    "Title bar at 16 sp (StreamScreen and ViewTitle)",
    ""
    ),
    "2026-10-19|23:35|Titres réduits, swipe de fin d'article et balayage retour des listes" to ChangelogTranslation(
    "Smaller titles, end-of-article swipe and back swipe on lists",
    "- Default titles: list 15 sp, article 19 sp.\n" +
        "- Article screen: a navigation swipe with no neighbour returns to the list (toast kept).\n" +
        "- Folder or feed list: the back swipe makes the content follow the finger.\n" +
        "- Audit documents added at the root (ANALYSIS_NETWORK_SECURITY.md, AUDIT_FFR.md,\n" +
        "  AUDIT_REPORT.md)."
    ),
    "2026-10-19|23:30|Corrige le plantage au démarrage (NPE sur unreadOnly)" to ChangelogTranslation(
    "Fixes the crash on startup (NPE on unreadOnly)",
    "The private setter of the mutableStateOf delegate was stripped by R8; unreadOnly is\n" +
        "a public property again, like the other session settings."
    ),
    "2026-10-19|23:08|Manifeste : retire android:targetApi (artefact de fusion debug)" to ChangelogTranslation(
    "Manifest: removes android:targetApi (debug merge artefact)",
    "The attribute does not exist on <application>; it came from a file merged in debug."
    ),
    "2026-10-19|23:05|Lot de 10 points : menu, favicons, marquage groupé, sauvegarde" to ChangelogTranslation(
    "Batch of 10 items: menu, favicons, bulk marking, backup",
    "- Side menu: date of the last successful synchronisation (or “Never synchronised”).\n" +
        "- Article image: double-tap triggers the configured action (Readability, star, …).\n" +
        "- Viewer: displays the local copy (thumbnail or Coil cache) instead of re-downloading.\n" +
        "- Favicons: conditional pass (first time, new feed, cache cleared, once a month).\n" +
        "- Home: long-press a feed or folder to “mark all read” on its scope.\n" +
        "- List titles: unread counter in parentheses (feed, folder, all articles).\n" +
        "- Folder or feed list: swipe right with a “Home” hint.\n" +
        "- Restore: the favourites queue adds up instead of being overwritten.\n" +
        "- Export: verification that the file was really written.\n" +
        "- About: full content."
    ),
    "2026-10-19|22:57|Fix: enable cleartext traffic for Android 14+ targetSdk 34" to ChangelogTranslation(
    "Fix: enable cleartext traffic for Android 14+ targetSdk 34",
    ""
    ),
    "2026-10-19|14:06|Synchro : toutes les images des articles, vignettes au gabarit de l'ecran" to ChangelogTranslation(
    "Sync: all article images, thumbnails at screen template size",
    "- Thumbnail template (ThumbStore): a square of the screen width, instead of\n" +
        "  width x 180 dp. An article's hero image, displayed full width, is no longer\n" +
        "  upscaled (measured: source 2400x1600 -> 1080x720, versus 742x495 before); an image\n" +
        "  smaller than the template keeps its original size.\n" +
        "- `syncThumbs` -> `syncImages`: the pass takes the thumbnail declared by the feed\n" +
        "  (ThumbStore file) **and** the body images (Coil disk cache preloading,\n" +
        "  same mechanism as favicons: `ImageRequest` + `execute`, memory cache disabled and\n" +
        "  tiny size — the disk is what counts). Body images are too\n" +
        "  numerous for a file dedicated to the template.\n" +
        "- Tracking per article: `imageCached` = “all images of this article are there”.\n" +
        "  A missing image leaves the article pending; it is picked up on the next sync\n" +
        "  (before, tracking followed the thumbnail URL).\n" +
        "- `refreshFavicons()` no longer clears the whole disk cache (it removes only favicon\n" +
        "  entries): “Refresh favicons” otherwise threw away the preloaded images, and for\n" +
        "  good (`imageCached` staying at 1).\n" +
        "- Cache detail: “images” (Coil cache) instead of “displayed images”; help texts\n" +
        "  and AGENTS notes up to date; `articleImageUrls()` factors out the listing of an\n" +
        "  article's images (sync and feed deletion).\n" +
        "- Tests: 85 (`articleImageUrls`: declared thumbnail then body, deduplicated, non-http\n" +
        "  URL excluded).\n" +
        "\n" +
        "Verified live on emulator-5554, local test RSS server: at sync, one\n" +
        "request per image — including the 2nd body image (0 before, 1 request on opening);\n" +
        "when opening articles, zero requests (local file for the thumbnail, Coil cache\n" +
        "for the body); after “Refresh favicons”, still zero and the image cache\n" +
        "intact (before, the whole disk cache went away)."
    ),
    "2026-10-19|12:53|Article : banniere et images du corps reutilisent la miniature deja telechargee" to ChangelogTranslation(
    "Article: banner and body images reuse the already downloaded thumbnail",
    "With no enclosure, imageUrl is the first <img> of the body: opening it downloaded the same image a second time at full size. The article screen's images go through thumbModel() (local file if present). Viewer unchanged (original URL)."
    ),
    "2026-10-19|08:48|Local : suppression confirmee, stats conservees, cache rendu, retour accueil" to ChangelogTranslation(
    "Local: deletion confirmed, stats kept, cache released, return to home",
    "- Deleting a local feed: confirmation dialog (“Unsubscribe this feed?”),\n" +
        "  as for disconnecting an account. The bin deleted on the first tap.\n" +
        "- Statistics: the reading/extraction traces no longer leave with a feed or with\n" +
        "  a deleted account (that is what reset the stats to zero). The readings of a vanished\n" +
        "  feed are shown under “Deleted feed”. Manual reset from now on: button\n" +
        "  + confirmation on the Stats screen, bound `Prefs.STATS_SINCE` (`statsLowerBound`), because\n" +
        "  “marked read without opening” is deduced from `articles.readAt`, which the reset must\n" +
        "  not touch. Key added to `Prefs.ENTRIES` + preferences test.\n" +
        "- Cache: `VACUUM` + `PRAGMA wal_checkpoint(TRUNCATE)` after a mass deletion\n" +
        "  (account, feed, reset) — without the checkpoint the VACUUM only rewrote\n" +
        "  the WAL and “Cache used” went up (measured: 1.8 MB -> 120 KB). Cache detail\n" +
        "  renamed: “articles / displayed images / thumbnails”, and documentation up to date.\n" +
        "- Settings: reserve at the bottom of the list so that the last section (Favicons) stays\n" +
        "  readable when the sync banner is displayed over it.\n" +
        "- Adding a local feed: its first synchronisation is announced like the others\n" +
        "  (banner + snackbar) instead of staying silent during the download.\n" +
        "- Navigation: a feed or folder deleted from another screen (Accounts) resets the\n" +
        "  scope to “All articles” and the return destination to home, including\n" +
        "  after a detour through another secondary page.\n" +
        "- Tests: 84 (stats lower bound added).\n" +
        "\n" +
        "Verified live on emulator-5554, with a local test RSS server (feeds of 3 and\n" +
        "400 articles): deletion confirmation, stats kept after deleting the feed\n" +
        "and then reset, cache 1.8 MB -> 120 KB, bottom margin of Settings under the banner,\n" +
        "snackbar on adding, return to home after deletion (+ detour through Settings). Images:\n" +
        "thumbnails downloaded at synchronisation (3 /thumb requests for 3 articles, a single\n" +
        "one for 400 articles sharing the URL), full-size images only on display."
    ),
    "2026-10-18|22:49|File montante : verrou de poussee, et « tout marquer lu » pousse a tous les comptes" to ChangelogTranslation(
    "Upload queue: push lock, and “mark all read” pushes to all accounts",
    "Two defects found while clarifying the “pushes of several hundred lines”:\n" +
        "\n" +
        "- pushQueue() started from seven places, five of them outside the sync lock. Two\n" +
        "  overlapping calls re-read the same queue page (the read precedes the\n" +
        "  push, which lasts a network round trip) and pushed the same lines twice:\n" +
        "  two identical “queue: N lines pushed” in the log for a single marking. A\n" +
        "  dedicated lock (pushMutex), and not syncMutex: the pipeline already holds it when it\n" +
        "  calls the queue, and since a Mutex is not reentrant, that would be a deadlock.\n" +
        "\n" +
        "- A line without a feed (“mark all read” from “All articles”) was pushed\n" +
        "  to the first cloud account only: the other accounts' articles stayed unread on the\n" +
        "  server, which the next reconciliation reopened locally. pushPage now pushes\n" +
        "  the global marking to all accounts.\n" +
        "\n" +
        "Verified for real on the emulator, with a reconnected Feedly account: reading an\n" +
        "article then returning it to unread -> one POST /v3/markers and one “queue: 1 lines pushed\n" +
        "(1 pages)” each time, no duplicate anymore."
    ),
    "2026-10-18|17:34|Flux RSS locaux : etat lu conserve, ajout verrouille, suppression complete, sans plafond" to ChangelogTranslation(
    "Local RSS feeds: read state kept, locked adding, complete deletion, no cap",
    "Five points on manually entered feeds:\n" +
        "\n" +
        "- Read state: `storeArticles` takes back `unread`/`readAt` from already known articles for a local\n" +
        "  feed (`keepRead`), via `mergeIncomingArticle` and an extended `ArticleFlags`. The RSS file does\n" +
        "  not carry any reading information: each synchronisation put them all back to unread.\n" +
        "  Cloud accounts keep the opposite (the remote state is authoritative).\n" +
        "- Adding: `PressVM.localFeedAdding` covers saving + the first synchronisation; the\n" +
        "  Accounts screen button is disabled and shows “Adding…”, `done` is called in\n" +
        "  all cases (failure included).\n" +
        "- Deleting a local feed: articles, extraction/reading traces, orphan thumbnails\n" +
        "  (`gcThumbs`) and full-size images from the Coil cache (`articleMediaOfFeed` + `htmlImageUrls` →\n" +
        "  `purgeImages`), keeping the URLs still claimed by another feed.\n" +
        "- No more 30-feed cap: `LocalProvider.stream` queries all feeds (8-way parallelism\n" +
        "  kept); the `take(30)` left part of the subscriptions without articles.\n" +
        "- Thumbnails: `syncThumbs` goes under `thumbsMutex` and `syncReadLater` no longer starts a pass\n" +
        "  (the pipeline already starts one in parallel) — two simultaneous passes downloaded the same\n" +
        "  images twice.\n" +
        "\n" +
        "Verified live on the emulator with a local RSS server (32 feeds, images): 32 feeds served\n" +
        "(30 before), read state kept after synchronisation, deleting a feed = 1 image purged from\n" +
        "the Coil cache + thumbnail deleted + articles/traces at zero, button disabled during adding,\n" +
        "and a single request per image even though a redundant pass was attempted (26/32 in duplicate without\n" +
        "the lock). 83 unit tests, +4 (flag preservation, images of an HTML)."
    ),
    "2026-10-18|13:28|Écran article, listes et Réglages : tiroir refermable, Readability, sections, balayage retour, compteur de flux" to ChangelogTranslation(
    "Article screen, lists and Settings: closable drawer, Readability, sections, back swipe, feed counter",
    "- Drawer closable everywhere, article screen included: the edge swipe is\n" +
        "  restored there with the drawer open, which re-enables the tap outside the panel (the\n" +
        "  onClose of the Material scrim follows gesturesEnabled); it stays disabled where the gesture to the\n" +
        "  right already has a meaning (previous article, back on a feed list).\n" +
        "- “Persistent” Readability turned off: the pinned full mode falls back as soon as you\n" +
        "  leave the article view, and no longer only on returning home; the\n" +
        "  swipe from one article to another keeps it.\n" +
        "- Settings reorganised into sections (SettingsSection): Display, Home,\n" +
        "  Article reading, Article lists, Font sizes, Offline &\n" +
        "  synchronisation, Favicons.\n" +
        "- Folder or feed list: the right swipe below the articles does\n" +
        "  the back action (like the back button) instead of opening the drawer.\n" +
        "- Sync banner: “Receiving articles… (Feedly, feed 1/1)” during the\n" +
        "  per-feed pass of an account (discovery then catch-up), the total being\n" +
        "  that of the work of the current phase."
    ),
    "2026-10-18|11:06|Article : Readability reversible, images doubles, gestes bornes" to ChangelogTranslation(
    "Article: reversible Readability, duplicate images, bounded gestures",
    "Seven points reported after a reading session:\n" +
        "\n" +
        "- “mark all read” switches to an undo arrow as soon as it is pressed and the success toast\n" +
        "  disappears: undo is offered before the write and the push to the\n" +
        "  account (which can take seconds), the button no longer says anything else.\n" +
        "- Article swipe with no neighbour: a toast says there is no older article\n" +
        "  (to the left) or newer one (to the right). The finger's travel is\n" +
        "  tracked even when the content does not move (the gesture had no feedback).\n" +
        "- Readability switched off stays off: the reopened article shows the feed version.\n" +
        "  Switching off rewrites `content` and sets `fullFetched` back to 0; before overwriting `content`\n" +
        "  with an extraction, the feed version is set aside in `summary` if it\n" +
        "  is richer than the RSS excerpt — a “full” feed article (Next) no longer\n" +
        "  comes back truncated to the small excerpt after a Readability round trip.\n" +
        "- Feed thumbnail and inline image: `isSameImage` cleans the CDN variants\n" +
        "  (`…-1024x495.webp`, `…__800_800__overflow.jpg`), the same photo no longer appears\n" +
        "  twice in the article (Les Numeriques, Next).\n" +
        "- Article body as plain text (`…text…<br><img …>`, Les Numeriques): the top-level\n" +
        "  text nodes are wrapped in a `<p>`, otherwise the article displayed\n" +
        "  its image without its text.\n" +
        "- AGENTS.md note on the two pitfalls above. 3 more tests (79 green).\n" +
        "\n" +
        "Verified live on emulator-5554 (Next, Les Numeriques, MiniMachines) and in the\n" +
        "DB: the “mark all read” round trip returns MiniMachines' 8 unread items,\n" +
        "the Next article comes back at 3986 bytes (feed version) with fullFetched = 0."
    ),
    "2026-10-18|00:28|« Tout marquer lu » Feedly : par identifiants, pas par marqueur de masse" to ChangelogTranslation(
    "Feedly “mark all read”: by identifiers, not by bulk marker",
    "Feedly accepts then ignores its bulk markers (type “feeds” as\n" +
        "“categories”, with or without `asOf`): HTTP 200, empty body, `markers/counts`\n" +
        "unchanged (observed live on a feed with 3 unread items). Only `type\":\"entries\"`\n" +
        "is applied: `FeedlyProvider.markAllRead` / `markAllReadGlobal` therefore enumerate\n" +
        "the feed's unread items server-side (`streams/ids`) and mark them in\n" +
        "batches of 100 identifiers.\n" +
        "\n" +
        "Intended side effect: the articles the server still believes unread while\n" +
        "the app marked them read (bulk marking of previous versions, which fell\n" +
        "on deaf ears) are caught up along the way; otherwise the next reconciliation\n" +
        "would reopen them, the server being authoritative.\n" +
        "\n" +
        "Verified live: feed “Le comptoir du hardware” (3 unread server-side,\n" +
        "0 locally) → “mark all read” → GET streams/ids (3) then POST markers\n" +
        "entries (200) → 0 unread server-side, local list empty and stable after a\n" +
        "manual sync. Tests +2 (`entries` payload, global feed)."
    ),
    "2026-10-17|23:38|« Tout marquer lu » atteint vraiment le serveur (et la file se vide)" to ChangelogTranslation(
    "“Mark all read” really reaches the server (and the queue empties)",
    "- Bulk marking did not reach Feedly in the “All articles” view: the queue\n" +
        "  line without a feed was thrown away without network, so the next sync reopened the articles.\n" +
        "  It now means “the whole account” (Feedly has no global type: its category\n" +
        "  `global.all`), and `bulkMarkAllRead` forces a per-article fallback on an account that\n" +
        "  cannot mark in bulk.\n" +
        "- The upload queue no longer empties on every startup: the initial `provider` state is\n" +
        "  “local” as long as the preference is not read, and the collector emptied the queue on *every*\n" +
        "  ViewModel creation (pending actions never left) — filtered by `drop(1)`.\n" +
        "- `pendingSync` returns only 100 lines: `pushQueue` chains them (20 pages max) instead of\n" +
        "  stopping at the first, and reconciliation protects **the whole** queue (`pendingReadIds`)\n" +
        "  instead of its first page — that is what reopened articles marked locally but\n" +
        "  not yet pushed. Same fix for Read later.\n" +
        "- The “mark all read” icon becomes “undo” in the top bar until you have\n" +
        "  left the page; the bottom badge itself fades after 6 s."
    ),
    "2026-10-17|19:52|File montante poussee dans l'ordre + badges de geste article + voisins rattrapes" to ChangelogTranslation(
    "Upload queue pushed in order + article gesture badges + neighbours caught up",
    "pushQueue: flush by consecutive segments of the same kind (syncActionRuns) instead of grouping by kind. An undo ('unread') added after a markAllRead still in the queue now leaves AFTER it: the server no longer marks the whole feed read again and reconciliation no longer overwrites the undo. Also fixes the read/unread inversion offline.\n" +
        "\n" +
        "ArticleScreen: during the swipe, the icon follows the action set for that direction (star, read/unread, share, Instapaper, Readability); the navigation arrow only appears if the direction really navigates to an existing neighbour.\n" +
        "\n" +
        "ArticleScreen: the frozen neighbours are caught up as long as the captured list is empty (recovery after process death): no more dead navigation swipe."
    ),
    "2026-10-17|17:55|Corrige le crash a l'ouverture d'un flux (liste imbriquee) + tirage capte sous le dernier article" to ChangelogTranslation(
    "Fixes the crash when opening a feed (nested list) + pull captured below the last article",
    ""
    ),
    "2026-10-17|17:34|Pull-to-refresh: LazyColumn toujours présent pour détecter le geste même en zone vide" to ChangelogTranslation(
    "Pull-to-refresh: LazyColumn always present to detect the gesture even in an empty area",
    ""
    ),
    "2026-10-17|17:02|Gestes article configurables + undo + Readability icone + historique 31j + newerThan serveur" to ChangelogTranslation(
    "Configurable article gestures + undo + Readability icon + 31d history + server newerThan",
    ""
    ),
    "2026-10-17|17:01|Pull-to-refresh: zone vide détectée (LazyColumn toujours présent)" to ChangelogTranslation(
    "Pull-to-refresh: empty area detected (LazyColumn always present)",
    ""
    ),
    "2026-10-16|23:42|Article: double-tap et pastille unifies sur toggleReadability, meme icone, espace bandeau" to ChangelogTranslation(
    "Article: double-tap and badge unified on toggleReadability, same icon, banner space",
    ""
    ),
    "2026-10-16|23:17|Readability: icone pleine si epingle ou complet, coupure toujours possible" to ChangelogTranslation(
    "Readability: filled icon if pinned or complete, switching off always possible",
    ""
    ),
    "2026-10-16|22:51|Feedly newerThan serveur a 1 mois (31j) + message lenteur au-dela" to ChangelogTranslation(
    "Feedly server newerThan at 1 month (31d) + slowness message beyond",
    ""
    ),
    "2026-10-16|22:30|Historique: 1 mois = 31 jours fixes (Feedly), 2+ calendaires" to ChangelogTranslation(
    "History: 1 month = 31 fixed days (Feedly), 2+ calendar",
    ""
    ),
    "2026-10-16|22:24|Historique par defaut: 3 mois -> 1 mois (fenetre Feedly)" to ChangelogTranslation(
    "Default history: 3 months -> 1 month (Feedly window)",
    ""
    ),
    "2026-10-16|22:05|Reglages: detail du cache (articles, images, miniatures)" to ChangelogTranslation(
    "Settings: cache breakdown (articles, images, thumbnails)",
    ""
    ),
    "2026-10-16|20:03|Sync: tete parallele, compteurs mutualises, repli dossier conditionne" to ChangelogTranslation(
    "Sync: parallel head, shared counters, conditional folder fallback",
    ""
    ),
    "2026-10-16|19:11|Sauvegarde: readlater_hashes et favicon_resolved exclus (caches, jamais restaures)" to ChangelogTranslation(
    "Backup: readlater_hashes and favicon_resolved excluded (caches, never restored)",
    ""
    ),
    "2026-10-16|19:03|Readability: icone epinglable + persistance reglable (defaut: coupe a l accueil)" to ChangelogTranslation(
    "Readability: pinnable icon + adjustable persistence (default: ends at home)",
    ""
    ),
    "2026-10-16|18:43|A propos: retrait des mentions Inoreader" to ChangelogTranslation(
    "About: Inoreader mentions removed",
    ""
    ),
    "2026-10-16|18:39|A propos: resume cherchable des fonctionnalites et regles" to ChangelogTranslation(
    "About: searchable summary of features and rules",
    ""
    ),
    "2026-10-16|18:17|Sauvegarde: dossiers locaux seuls, en-tete et compteurs dedupliques" to ChangelogTranslation(
    "Backup: local folders only, header and counters deduplicated",
    ""
    ),
    "2026-10-16|18:06|Menu appui long: largeur au contenu (IntrinsicSize.Max)" to ChangelogTranslation(
    "Long-press menu: width fits content (IntrinsicSize.Max)",
    ""
    ),
    "2026-10-16|18:02|Menu appui long: fond neutre, largeur au contenu" to ChangelogTranslation(
    "Long-press menu: neutral background, width fits content",
    ""
    ),
    "2026-10-16|17:57|Menu appui long: libelles complets visibles, menu decale a gauche si besoin" to ChangelogTranslation(
    "Long-press menu: full labels visible, menu shifted left if needed",
    ""
    ),
    "2026-10-16|17:46|Menu appui long: une seule ligne par option, compteur en suffixe" to ChangelogTranslation(
    "Long-press menu: one line per option, counter as suffix",
    ""
    ),
    "2026-10-16|17:15|Menu appui long: libelles complets (2 lignes), ombre portee" to ChangelogTranslation(
    "Long-press menu: full labels (2 lines), drop shadow",
    ""
    ),
    "2026-10-16|17:04|Menu appui long: ancre au point d appui (surface explicite), bascule en bas de liste" to ChangelogTranslation(
    "Long-press menu: anchored at the touch point (explicit surface), toggle at list bottom",
    ""
    ),
    "2026-10-16|01:28|Instapaper : tri alphabétique des tags, recherche pour filtrer les tags, boutons fixes en bas de la modale" to ChangelogTranslation(
    "Instapaper: alphabetical tag sorting, search to filter tags, buttons pinned at the bottom of the modal",
    ""
    ),
    "2026-10-16|00:53|Sauvegarde : ajout des infos version/build au fichier de sauvegarde et à l'écran ; harmonisation de la source de date de build ; remplacement d'export/import par sauvegarde/restauration" to ChangelogTranslation(
    "Backup: version/build info added to the backup file and the screen; unified build date source; export/import replaced by backup/restore",
    ""
    ),
    "2026-10-15|20:10|Correction : position du menu contextuel d'appui long près de l'article tapé" to ChangelogTranslation(
    "Fix: long-press context menu position near the tapped article",
    ""
    ),
    "2026-10-15|17:58|Correction : ancrage du menu d'appui long à la position du tap plutôt qu'au centre" to ChangelogTranslation(
    "Fix: long-press menu anchored to the tap position instead of the center",
    ""
    ),
    "2026-10-15|16:36|Menu appui long: marquer lus les plus récents/anciens articles" to ChangelogTranslation(
    "Long-press menu: mark newer/older articles as read",
    "- Long press on the body of a row → centered menu with two actions:\n" +
        "  mark as read the articles newer or older than the anchor\n" +
        "- The anchor and the favourites/Read later are excluded from the marking\n" +
        "- splitAround() unit-tested (anchor at head, at tail, unknown)\n" +
        "- markFeedRead() falls back to markArticlesRead() when excluded items are\n" +
        "  present (favourites/read later), instead of silent per-feed marking\n" +
        "- DAO: allUnreadExcludedIds, feedsUnreadExcludedIds, allMarkableIds,\n" +
        "  feedsMarkableIds, feedOfIds, enqueueAll + ArticleFeed\n" +
        "\n" +
        "Co-authored-by: Auto Commit"
    ),
    "2026-10-15|15:53|Favicons directs: icone declaree du site (link rel=icon) + repli initiale" to ChangelogTranslation(
    "Direct favicons: site-declared icon (link rel=icon) + initial fallback",
    ""
    ),
    "2026-10-15|15:08|Bouton bas: arret centre sur dernier non-lu simple (hors etoile/read later)" to ChangelogTranslation(
    "Down button: stops on the last plain unread (excluding starred/Read later)",
    ""
    ),
    "2026-10-15|14:52|Bouton bas: 1er appui fin des non-lus, 2e tout en bas (hors favoris/read later)" to ChangelogTranslation(
    "Down button: 1st tap end of unread, 2nd all the way down (excluding favourites/Read later)",
    ""
    ),
    "2026-10-15|14:19|Navigation: fondu 700ms -> 150ms, reset perimetre resserre" to ChangelogTranslation(
    "Navigation: fade 700ms -> 150ms, tighter scope reset",
    ""
    ),
    "2026-10-15|14:12|Retour accueil: reset perimetre apres le fondu (delay 1s)" to ChangelogTranslation(
    "Back to home: scope reset after the fade (1s delay)",
    ""
    ),
    "2026-10-15|13:57|Retour accueil: reset perimetre a l arrivee, ecran quitte intact" to ChangelogTranslation(
    "Back to home: scope reset on arrival, left screen intact",
    ""
    ),
    "2026-10-15|12:07|Changement de flux: plus de flash des anciens articles (initial null)" to ChangelogTranslation(
    "Feed switch: no more flash of old articles (initial null)",
    ""
    ),
    "2026-10-15|12:00|Teinte fin de ligne sombre: outlineVariant natif (#49454F)" to ChangelogTranslation(
    "Dark row-end tint: native outlineVariant (#49454F)",
    ""
    ),
    "2026-10-15|11:53|Teinte fin de ligne sombre: contour pur (0.0)" to ChangelogTranslation(
    "Dark row-end tint: pure outline (0.0)",
    ""
    ),
    "2026-10-15|11:50|Teinte fin de ligne: sombre 0.15, clair eclairci (0.07 vers noir)" to ChangelogTranslation(
    "Row-end tint: dark 0.15, light lightened (0.07 toward black)",
    ""
    ),
    "2026-10-15|11:44|Bouton de fin de ligne: teinte unique assombrie (sombre + clair, toutes actions)" to ChangelogTranslation(
    "Row-end button: single darkened tint (dark + light, all actions)",
    ""
    ),
    "2026-10-15|11:38|Nuit: snackbar et rond lu/non-lu legerement assombris" to ChangelogTranslation(
    "Night: snackbar and read/unread dot slightly darkened",
    ""
    ),
    "2026-10-15|11:22|Desabonnement local: purge aussi les miniatures orphelines" to ChangelogTranslation(
    "Local unsubscribe: also purges orphan thumbnails",
    ""
    ),
    "2026-10-15|11:02|Comptes: reconnexion remplace le jeton sur place (plus de doublon)" to ChangelogTranslation(
    "Accounts: reconnecting replaces the token in place (no more duplicate)",
    ""
    ),
    "2026-10-15|10:48|Premier chargement: repli dossier immediat via healFeed (sans attendre les compteurs)" to ChangelogTranslation(
    "First load: immediate folder fallback via healFeed (without waiting for counters)",
    ""
    ),
    "2026-10-15|10:29|Snackbar fantome et compteur local: syncStep remis a null, account recharge" to ChangelogTranslation(
    "Ghost snackbar and local counter: syncStep reset to null, account reloaded",
    ""
    ),
    "2026-10-15|10:07|Synchro: file par lot, favicons paralleles, drapeaux en 1 requete, timings" to ChangelogTranslation(
    "Sync: batched queue, parallel favicons, flags in 1 query, timings",
    ""
    ),
    "2026-10-15|09:23|Rattrapage: nouvel essai compteurs + avertissement si injoignables" to ChangelogTranslation(
    "Backfill: counters retried + warning if unreachable",
    ""
    ),
    "2026-10-15|08:56|Premier chargement: verification des flux integree (decouverte + rattrapage)" to ChangelogTranslation(
    "First load: built-in feed check (discovery + backfill)",
    ""
    ),
    "2026-10-15|00:13|Découpe FavorisScreen en son propre fichier" to ChangelogTranslation(
    "Split FavorisScreen into its own file",
    "Moves FavorisScreen and its private helpers (FavScopeChip, FavScopeChooser,\n" +
        "FavChoiceRow) from StreamScreen.kt to a new FavorisScreen.kt file,\n" +
        "consistent with the 1 screen = 1 file structure (ArticleScreen.kt,\n" +
        "SubscriptionsScreen.kt, etc.). Cleans up dead imports and unused\n" +
        "variables (snackbar, scope)."
    ),
    "2026-10-14|23:23|Rattrapage: repli par dossier quand le flux propre est muet" to ChangelogTranslation(
    "Backfill: per-folder fallback when the feed itself is silent",
    ""
    ),
    "2026-10-14|23:15|Rattrapage des flux sous-approvisionnes + pages vides suivies (borne 3)" to ChangelogTranslation(
    "Backfill of under-provisioned feeds + empty pages followed (limit 3)",
    ""
    ),
    "2026-10-14|22:29|Connexion: premiere synchro en un seul passage (plus de synchro + backfill)" to ChangelogTranslation(
    "Login: first sync in a single pass (no more sync + backfill)",
    ""
    ),
    "2026-10-14|22:20|Filtre lu/non-lu memorise par flux (defaut global conserve)" to ChangelogTranslation(
    "Read/unread filter remembered per feed (global default kept)",
    ""
    ),
    "2026-10-14|22:01|Sauvegarde/Restauration: vue dediee sous Comptes + date de derniere sauvegarde" to ChangelogTranslation(
    "Backup/Restore: dedicated view under Accounts + last backup date",
    ""
    ),
    "2026-10-14|15:54|Cache et desabonnement: purger aussi le contenu Readability (content, traces)" to ChangelogTranslation(
    "Cache and unsubscribe: also purge Readability content (content, traces)",
    ""
    ),
    "2026-10-14|15:36|Backfill par flux avec arret au quota; read-later pagine jusqu epuisement" to ChangelogTranslation(
    "Per-feed backfill stopping at the quota; read-later paged until exhausted",
    ""
    ),
    "2026-10-14|14:58|Backfill: rafraichit listes et compteurs apres la taille (sinon perimes)" to ChangelogTranslation(
    "Backfill: refreshes lists and counters after trimming (otherwise stale)",
    ""
    ),
    "2026-10-14|14:18|Desabonnement serveur: articles et miniatures des flux retires supprimes" to ChangelogTranslation(
    "Server unsubscribe: articles and thumbnails of removed feeds deleted",
    ""
    ),
    "2026-10-14|13:42|Nouveau flux: approvisionnement dedie a la decouverte (memes bornes)" to ChangelogTranslation(
    "New feed: provisioning dedicated to discovery (same limits)",
    ""
    ),
    "2026-10-14|13:20|Reglages: historique renomme (3 mois defaut, hors favoris), echelle accueil rebesee, source favicons + regle export" to ChangelogTranslation(
    "Settings: history renamed (3 months default, excluding favourites), home scale lowered, favicon source + export rule",
    ""
    ),
    "2026-10-14|12:47|Backfill: etapes taille et miniatures annoncees (plus de bandeau fige)" to ChangelogTranslation(
    "Backfill: trimming and thumbnail steps announced (no more frozen banner)",
    ""
    ),
    "2026-10-14|12:38|Backfill: compteur historique borne au plafond (lus/plafond, jamais inverse)" to ChangelogTranslation(
    "Backfill: history counter capped at the limit (read/limit, never inverted)",
    ""
    ),
    "2026-10-14|11:26|Deconnexion: annulation non avalee, menage ordonne, balayage orphelins" to ChangelogTranslation(
    "Logout: cancellation not swallowed, orderly cleanup, orphan sweep",
    ""
    ),
    "2026-10-14|10:34|Backfill borne au quota et a la fenetre historique (reglage mois exporte, compteur X/Y)" to ChangelogTranslation(
    "Backfill limited by quota and history window (month setting exported, X/Y counter)",
    ""
    ),
    "2026-10-14|08:56|1ere connexion: accueil vivant de suite, synchro puis historique sequences, deconnexion annule tout" to ChangelogTranslation(
    "First login: home live right away, sync then history sequenced, logout cancels everything",
    ""
    ),
    "2026-10-14|08:18|Connexion Feedly: retour Accueil des le jeton, premiere synchro ensuite" to ChangelogTranslation(
    "Feedly login: back to Home as soon as the token arrives, first sync afterwards",
    ""
    ),
    "2026-10-14|01:12|Backfill: taille au quota avant les miniatures (ni images perdues ni repousse)" to ChangelogTranslation(
    "Backfill: trimming to quota before thumbnails (no images lost or pushed back)",
    ""
    ),
    "2026-10-14|01:03|Synchro manuelle sans source: message au lieu du pipeline a vide (dont favicons)" to ChangelogTranslation(
    "Manual sync without sources: message instead of an empty pipeline (favicons included)",
    ""
    ),
    "2026-10-14|00:53|Doc: Feedly sans client ID (page integree + jeton de session), OAuth generique pour Inoreader" to ChangelogTranslation(
    "Docs: Feedly without client ID (embedded page + session token), generic OAuth for Inoreader",
    ""
    ),
    "2026-10-14|00:30|OAuth: retour Accueil (pas Comptes) avant la premiere synchro" to ChangelogTranslation(
    "OAuth: back to Home (not Accounts) before the first sync",
    ""
    ),
    "2026-10-14|00:23|Lancement: pas de synchro sans source; pas de favicons au lancement (manuel inchange)" to ChangelogTranslation(
    "Launch: no sync without sources; no favicons at launch (manual unchanged)",
    ""
    ),
    "2026-10-14|00:16|OAuth webview: retour comptes des le jeton, premiere synchro dans le scope du modele" to ChangelogTranslation(
    "OAuth WebView: back to accounts as soon as the token arrives, first sync in the model scope",
    ""
    ),
    "2026-10-14|00:11|Deconnexion: le dialogue annonce la suppression des articles et miniatures" to ChangelogTranslation(
    "Logout: the dialog states that articles and thumbnails will be deleted",
    ""
    ),
    "2026-10-14|00:05|OAuth webview: retour automatique a la page des comptes apres connexion reussie" to ChangelogTranslation(
    "OAuth WebView: automatic return to the accounts page after a successful login",
    ""
    ),
    "2026-10-13|23:59|429: delai via X-RateLimit-Reset de Feedly (affiche le header), libelle heures" to ChangelogTranslation(
    "429: delay via Feedly's X-RateLimit-Reset (header shown), label in hours",
    ""
    ),
    "2026-10-13|23:51|Bandeau: boutons haut-bas a 8dp; accueil vide explique; 429 Feedly avec delai; reconciliation/read-later insensibles aux erreurs" to ChangelogTranslation(
    "Banner: up/down buttons at 8dp; empty home explained; Feedly 429 with delay; reconciliation/read-later unaffected by errors",
    ""
    ),
    "2026-10-13|23:26|Boutons haut-bas souleves au-dessus du bandeau quand il est visible" to ChangelogTranslation(
    "Up/down buttons raised above the banner when it is visible",
    ""
    ),
    "2026-10-13|23:21|Read later: saute l import quand le tableau est inchange (hash des IDs)" to ChangelogTranslation(
    "Read later: skips the import when the list is unchanged (hash of the IDs)",
    ""
    ),
    "2026-10-13|22:55|Synchro: Read later en parallele des miniatures (supervisorScope, Read later silencieux)" to ChangelogTranslation(
    "Sync: Read later in parallel with thumbnails (supervisorScope, silent Read later)",
    ""
    ),
    "2026-10-13|22:51|Synchro sans perimetre, y compris sur les favoris Read later (supprime reloadReadLater)" to ChangelogTranslation(
    "Scopeless sync, including on Read later favourites (removes reloadReadLater)",
    ""
    ),
    "2026-10-13|22:37|Retention: ne balaie que les flux en depassement (GROUP BY au lieu de tous les flux)" to ChangelogTranslation(
    "Retention: only sweeps feeds over the limit (GROUP BY instead of all feeds)",
    ""
    ),
    "2026-10-12|23:55|Reconciliation: fusionne les deux lectures en une requete (id, unread) par paquet" to ChangelogTranslation(
    "Reconciliation: merges the two reads into one query (id, unread) per batch",
    ""
    ),
    "2026-10-12|23:49|Uniformise les paquets SQLite a 500 (miniatures, etats lus, suppressions)" to ChangelogTranslation(
    "Standardises SQLite batches at 500 (thumbnails, read states, deletions)",
    ""
    ),
    "2026-10-12|23:43|Miniatures: palier de progression temporel (200 ms max) au lieu du palier par nombre" to ChangelogTranslation(
    "Thumbnails: time-based progress step (200 ms max) instead of a count-based step",
    ""
    ),
    "2026-10-12|23:38|Miniatures: palier de progression adaptatif (5 pour cent du total, min 1)" to ChangelogTranslation(
    "Thumbnails: adaptive progress step (5 percent of the total, min 1)",
    ""
    ),
    "2026-10-12|23:30|Miniatures: compteur 0/total immediat; index couvrant pour pendingThumbUrls (DB v5)" to ChangelogTranslation(
    "Thumbnails: 0/total counter shown immediately; covering index for pendingThumbUrls (DB v5)",
    ""
    ),
    "2026-10-12|23:17|Supprime la synchro planifiee Worker (synchro uniquement app ouverte)" to ChangelogTranslation(
    "Removes the scheduled Worker sync (sync only while the app is open)",
    ""
    ),
    "2026-10-12|23:05|Sync: etape Reception precise la source (Feedly/flux locaux); message Pas de reseau sans reseau" to ChangelogTranslation(
    "Sync: Reception step names the source (Feedly/local feeds); No network message when offline",
    ""
    ),
    "2026-10-12|22:53|Refresh sans indicateur; Worker sur pipeline partage avec indicateurs (barre+bandeau)" to ChangelogTranslation(
    "Refresh without indicator; Worker on the shared pipeline with indicators (bar + banner)",
    ""
    ),
    "2026-10-12|17:39|Retention au seul quota par flux, purge 30 jours supprimee" to ChangelogTranslation(
    "Retention on the per-feed quota only, 30-day purge removed",
    ""
    ),
    "2026-10-12|17:20|Toast applicatif remonte au-dessus du bandeau (setGravity sans effet depuis API 30)" to ChangelogTranslation(
    "App toast raised above the banner (setGravity has no effect since API 30)",
    ""
    ),
    "2026-10-12|17:16|Actualiser favicons : progression dans la snackbar (syncMsg), plus de toasts" to ChangelogTranslation(
    "Refresh favicons: progress in the snackbar (syncMsg), no more toasts",
    ""
    ),
    "2026-10-12|16:57|Actualiser favicons : favicons uniquement, ne touche plus aux miniatures" to ChangelogTranslation(
    "Refresh favicons: favicons only, no longer touches thumbnails",
    ""
    ),
    "2026-10-12|16:52|Vider le cache ne supprime plus les articles (images uniquement)" to ChangelogTranslation(
    "Clearing the cache no longer deletes articles (images only)",
    ""
    ),
    "2026-10-12|16:41|Synchro: pas de bandeau sans message (refresh allume syncing sans syncMsg) + effet unique" to ChangelogTranslation(
    "Sync: no banner without a message (refresh turns syncing on without syncMsg) + single effect",
    ""
    ),
    "2026-10-12|16:30|Synchro: bandeau flottant d'origine (padding 12dp du slot par defaut) + bandeau persistant jusqu'au message final" to ChangelogTranslation(
    "Sync: original floating banner (default slot padding of 12dp) + banner persists until the final message",
    ""
    ),
    "2026-10-12|16:21|Synchro: bandeau via SnackbarHost d'origine + slot live (meme geometrie, compteur sans flicker)" to ChangelogTranslation(
    "Sync: banner via the original SnackbarHost + live slot (same geometry, counter without flicker)",
    ""
    ),
    "2026-10-12|16:12|Synchro: compteur de miniatures dans le bandeau (Téléchargement des miniatures… X/Y)" to ChangelogTranslation(
    "Sync: thumbnail counter in the banner (Downloading thumbnails… X/Y)",
    ""
    ),
    "2026-10-12|14:21|Ajout de la date de génération de l'APK sous la version" to ChangelogTranslation(
    "Added the APK build date under the version",
    ""
    ),
    "2026-10-12|02:26|Synchro: barre au-dessus du titre sur toutes les vues (Column explicite pour ne pas etre couverte par TopAppBar)" to ChangelogTranslation(
    "Sync: bar above the title on all views (explicit Column so it isn't covered by TopAppBar)",
    ""
    ),
    "2026-10-11|23:20|UI: barre de progression de synchronisation (SyncProgress) visible depuis toutes les vues" to ChangelogTranslation(
    "UI: sync progress bar (SyncProgress) visible from all views",
    ""
    ),
    "2026-10-11|22:56|UI: snackbar de synchronisation persistante au niveau racine avec durée indéfinie par étape et mise à jour lors des changements de vue" to ChangelogTranslation(
    "UI: persistent sync snackbar at the root level with indefinite duration per step, refreshed on view changes",
    ""
    ),
    "2026-10-11|16:45|Reglages: bouton favicons resserre (padding + retour ligne)" to ChangelogTranslation(
    "Settings: tighter favicons button (padding + line break)",
    ""
    ),
    "2026-10-11|16:36|Reglages: bouton favicons/miniatures tonal avec icone + progression" to ChangelogTranslation(
    "Settings: tonal favicons/thumbnails button with icon + progress",
    ""
    ),
    "2026-10-11|16:30|Reglages: actualisation images dans le modele (survit a la navigation) + toasts etapes, bouton renomme" to ChangelogTranslation(
    "Settings: image refresh in the model (survives navigation) + step toasts, button renamed",
    ""
    ),
    "2026-10-11|16:13|Synchro: etapes miniatures + favicons (syncFavicons a chaque synchro)" to ChangelogTranslation(
    "Sync: thumbnail + favicon steps (syncFavicons on every sync)",
    ""
    ),
    "2026-10-11|16:07|Synchro: grandes etapes dans le bandeau (envoi, articles, Read later)" to ChangelogTranslation(
    "Sync: main steps in the banner (push, articles, Read later)",
    ""
    ),
    "2026-10-11|16:00|Accueil: pull-to-refresh (rond geste uniquement); delai rond 300->100ms" to ChangelogTranslation(
    "Home: pull-to-refresh (spinner follows the gesture only); spinner delay 300->100ms",
    ""
    ),
    "2026-10-11|15:54|Pull-to-refresh: le rond s'efface au relachement, la synchro garde barre+bouton" to ChangelogTranslation(
    "Pull-to-refresh: the spinner fades on release, the sync keeps bar+button",
    ""
    ),
    "2026-10-11|15:43|Pull-to-refresh: le rond ne suit que le geste, plus les synchros de fond" to ChangelogTranslation(
    "Pull-to-refresh: the spinner follows the gesture only, not background syncs",
    ""
    ),
    "2026-10-11|15:35|Favicons: Actualiser vide et re-telecharge aussitot (abonnements + miniatures)" to ChangelogTranslation(
    "Favicons: Refresh clears and immediately re-downloads (subscriptions + thumbnails)",
    ""
    ),
    "2026-10-11|15:10|Synchro manuelle: annulee (pas de queue) si une synchro est en cours" to ChangelogTranslation(
    "Manual sync: cancelled (no queueing) if a sync is already running",
    ""
    ),
    "2026-10-11|15:04|Synchro: verrou partage (un seul telechargement a la fois), fraicheur reverify sous verrou" to ChangelogTranslation(
    "Sync: shared lock (one download at a time), freshness re-checked under the lock",
    ""
    ),
    "2026-10-11|14:37|Synchro: lancement, bouton et planifiee identiques (file + articles + Read later); lancement coupe = rien recupere" to ChangelogTranslation(
    "Sync: launch, button and scheduled run are identical (queue + articles + Read later); interrupted launch = nothing fetched",
    ""
    ),
    "2026-10-11|00:19|Favoris: filtre par défaut défini sur « Tous les favoris » (all)" to ChangelogTranslation(
    "Favorites: default filter set to \"All favorites\" (all)",
    ""
    ),
    "2026-10-11|00:04|Build: sign release build with debug key for testing/installation" to ChangelogTranslation(
    "Build: sign release build with debug key for testing/installation",
    ""
    ),
    "2026-10-10|23:55|Build & features: ajout sauvegarde des lus locaux, correction de recherche, APK release" to ChangelogTranslation(
    "Build & features: added backup of local read states, search fix, release APK",
    ""
    ),
    "2026-10-10|23:17|Etoile Feedly = Read Later du compte (markAsSaved/markAsUnsaved)" to ChangelogTranslation(
    "Feedly star = the account's Read Later (markAsSaved/markAsUnsaved)",
    ""
    ),
    "2026-10-10|22:17|Vues liste/compacte: espace sous le dernier article (boutons haut/bas)" to ChangelogTranslation(
    "List/compact views: space below the last article (up/down buttons)",
    ""
    ),
    "2026-10-10|22:12|Comptes Instapaper: retire la ligne d'etat dossiers+tags" to ChangelogTranslation(
    "Instapaper accounts: removed the folder+tag status line",
    ""
    ),
    "2026-10-10|21:58|Sessions expirees: detection 401/403 + reinvite dans Comptes" to ChangelogTranslation(
    "Expired sessions: 401/403 detection + prompt again in Accounts",
    ""
    ),
    "2026-10-10|21:49|Instapaper: session web auto a la connexion, plus de second bouton" to ChangelogTranslation(
    "Instapaper: web session automatic on sign-in, no more second button",
    ""
    ),
    "2026-10-10|21:43|Comptes Instapaper: options d'envoi seulement si connecte" to ChangelogTranslation(
    "Instapaper accounts: send options only when connected",
    ""
    ),
    "2026-10-10|18:06|Instapaper: dossiers + tags via session web, sans cle ni OAuth" to ChangelogTranslation(
    "Instapaper: folders + tags via web session, without key or OAuth",
    ""
    ),
    "2026-10-10|00:17|Instapaper: dossier + tags au choix via API v2 (mode direct inchange)" to ChangelogTranslation(
    "Instapaper: folder + tags of your choice via API v2 (direct mode unchanged)",
    ""
    ),
    "2026-10-09|23:45|Swipes liste: seuil double (144 px, course 320 px)" to ChangelogTranslation(
    "List swipes: doubled threshold (144 px, travel 320 px)",
    ""
    ),
    "2026-10-09|23:40|Synchro lancement: meme message que synchro manuelle" to ChangelogTranslation(
    "Launch sync: same message as manual sync",
    ""
    ),
    "2026-10-09|23:35|Worker: meme fenetre anti-doublon qu'au lancement" to ChangelogTranslation(
    "Worker: same anti-duplicate window as on launch",
    ""
    ),
    "2026-10-09|23:09|Lancement sans synchro: ni animation ni chargement bruyant" to ChangelogTranslation(
    "Launch without sync: no animation, no noisy loading",
    ""
    ),
    "2026-10-09|22:57|Synchro sautee au lancement: totalement silencieuse" to ChangelogTranslation(
    "Sync skipped on launch: completely silent",
    ""
    ),
    "2026-10-09|22:36|Synchro lancement: fenetre = frequence (defaut 10 min)" to ChangelogTranslation(
    "Launch sync: window = frequency (default 10 min)",
    ""
    ),
    "2026-10-09|19:51|Reglages: icones d'article dans une modale" to ChangelogTranslation(
    "Settings: article icons in a dialog",
    ""
    ),
    "2026-10-09|19:15|Article: icones d'action configurables (choix + ordre)" to ChangelogTranslation(
    "Article: configurable action icons (selection + order)",
    ""
    ),
    "2026-10-09|19:02|Article: le voisin ouvert par swipe repart du haut" to ChangelogTranslation(
    "Article: the neighbour opened by swipe starts at the top",
    ""
    ),
    "2026-10-09|11:27|Listes de flux: tirer vers le bas synchronise" to ChangelogTranslation(
    "Feed lists: pull down to sync",
    ""
    ),
    "2026-10-08|23:21|Article: ajout du bouton Instapaper à gauche du bouton favoris" to ChangelogTranslation(
    "Article: Instapaper button added to the left of the favourites button",
    ""
    ),
    "2026-10-08|18:14|A propos: mention OpenCode, Muse Spark et auteur" to ChangelogTranslation(
    "About: mention of OpenCode, Muse Spark and author",
    ""
    ),
    "2026-10-08|18:03|Sauvegarde: secrets proteges, stats sans doublons, favoris affiches" to ChangelogTranslation(
    "Backup: secrets protected, stats without duplicates, favourites shown",
    ""
    ),
    "2026-10-08|17:32|Swipe vers la droite configurable (memes options que vers la gauche)" to ChangelogTranslation(
    "Swipe to the right made configurable (same options as to the left)",
    ""
    ),
    "2026-10-08|15:09|Reconcile: IDs seuls + skip si total inchange (1 appel au lieu de N pages)" to ChangelogTranslation(
    "Reconcile: IDs only + skip when the total is unchanged (1 call instead of N pages)",
    ""
    ),
    "2026-10-08|14:51|Images: plus de borne, tout le stock en une passe (recents d'abord)" to ChangelogTranslation(
    "Images: no more cap, the whole backlog in one pass (most recent first)",
    ""
    ),
    "2026-10-08|14:36|Images: 120 recentes par passe, plafond 10 Mo, marquage groupe" to ChangelogTranslation(
    "Images: 120 most recent per pass, 10 MB cap, batched marking",
    ""
    ),
    "2026-10-08|12:28|Sync: flux RSS locaux et comptes en parallele, miniatures x6, log duree" to ChangelogTranslation(
    "Sync: local RSS feeds and accounts in parallel, thumbnails x6, duration log",
    ""
    ),
    "2026-10-08|12:20|Titres de vues: icone du drawer a gauche (favicon seul en flux precis)" to ChangelogTranslation(
    "View titles: drawer icon on the left (favicon only for a specific feed)",
    ""
    ),
    "2026-10-08|12:14|Curseur position Stats/Reglages/Comptes + Favoris en tete du raccourci" to ChangelogTranslation(
    "Position scrollbar on Stats/Settings/Accounts + Favourites at the top of the shortcut list",
    ""
    ),
    "2026-10-08|12:06|Reglages: raccourci et glissement en listes deroulantes" to ChangelogTranslation(
    "Settings: shortcut and swipe as drop-down lists",
    ""
    ),
    "2026-10-08|12:01|Reglages: lignes de pastilles defilantes (Aucun accessible)" to ChangelogTranslation(
    "Settings: scrollable chip rows (\"None\" reachable)",
    ""
    ),
    "2026-10-08|11:57|Swipe article configurable: favoris (defaut), lu/non-lu, partager, Instapaper, aucun" to ChangelogTranslation(
    "Configurable article swipe: favourite (default), read/unread, share, Instapaper, none",
    ""
    ),
    "2026-10-08|11:50|Comptes: 3 sections (agregateur + Vos comptes, RSS locaux, services tiers)" to ChangelogTranslation(
    "Accounts: 3 sections (aggregator + Your accounts, local RSS, third-party services)",
    ""
    ),
    "2026-10-08|11:40|Comptes: Feedly/RSS d'abord, comptes tiers (Inoreader, Instapaper) ensuite" to ChangelogTranslation(
    "Accounts: Feedly/RSS first, third-party accounts (Inoreader, Instapaper) after",
    ""
    ),
    "2026-10-08|09:27|Instapaper: compte dans Comptes + envoi via raccourci (Simple API)" to ChangelogTranslation(
    "Instapaper: account under Accounts + sending via shortcut (Simple API)",
    ""
    ),
    "2026-10-08|00:42|Listes: indicateur visuel de position verticale" to ChangelogTranslation(
    "Lists: visual vertical position indicator",
    ""
    ),
    "2026-10-08|00:23|Accueil: logo + boutons haut/bas; article: swipe precedent/suivant" to ChangelogTranslation(
    "Home: logo + top/bottom buttons; article: swipe previous/next",
    ""
    ),
    "2026-10-08|00:00|Tailles texte: 100% = ancien 125% (menu) et 110% (accueil)" to ChangelogTranslation(
    "Text sizes: 100% = former 125% (menu) and 110% (home)",
    ""
    ),
    "2026-10-07|23:43|Sync: indicateur compteur + Worker + repli sans animations; lu/non-lu sans flash; taille texte Accueil; message fin Synchronisation terminée" to ChangelogTranslation(
    "Sync: counter indicator + Worker + fallback without animations; read/unread without flash; home text size; end message \"Sync complete\"",
    ""
    ),
    "2026-10-07|22:45|Theme: fond jour defaut #D0D0CE" to ChangelogTranslation(
    "Theme: default light background #D0D0CE",
    ""
    ),
    "2026-10-07|22:42|Sessions auto: readability, filtre non-lus, entites HTML, divers UI" to ChangelogTranslation(
    "Automatic sessions: readability, unread filter, HTML entities, various UI",
    ""
    ),
    "2026-10-07|22:37|Theme: fond jour defaut #FAFAFA, parseHexColor corrige (plantage picker)" to ChangelogTranslation(
    "Theme: default light background #FAFAFA, parseHexColor fixed (picker crash)",
    ""
    ),
    "2026-10-07|00:17|Readability Frandroid: conteneurs explicites + anti-bruit tolerant; masque source en flux mono-site; version en bas du drawer" to ChangelogTranslation(
    "Readability Frandroid: explicit containers + tolerant noise removal; hides source for single-site feeds; version at the bottom of the drawer",
    ""
    ),
    "2026-10-07|00:03|Filtre non-lus: l'oeil masque les lus collants; titre article -> navigateur externe; decode entites HTML des titres" to ChangelogTranslation(
    "Unread filter: the eye hides sticky read items; article title -> external browser; decodes HTML entities in titles",
    ""
    ),
    "2026-10-06|23:31|Feedly: connexion via OAuth PKCE, echange du code intercepte" to ChangelogTranslation(
    "Feedly: sign-in via OAuth PKCE, code exchange intercepted",
    ""
    ),
    "2026-10-06|21:58|Nettoyage: supprime le code mort (requetes, providers, VM, worker)" to ChangelogTranslation(
    "Cleanup: removes dead code (queries, providers, VM, worker)",
    ""
    ),
    "2026-10-06|02:27|Offline: miniatures d'articles en local (ThumbStore)" to ChangelogTranslation(
    "Offline: article thumbnails stored locally (ThumbStore)",
    "ThumbStore: one file per URL (SHA-1), downsampled decode at magazine size (screen width x 180dp), JPEG q85, transparency flattened onto white, gc of orphans/.tmp; imageCached survives upsertArticles (REPLACE) via thumbFlagsOf, syncThumbs after syncDown/readLater/backfill/account deletion, semaphore 4, honours Offline images and Wi-Fi-only; SyncWorker Coil prefetch replaced by repo.syncThumbs; cacheSize includes thumbnails, clearCache/clearImages reset tracking; UI: magazine/card/list thumbnails served from the local file (thumbModel), tap favicon/thumbnail = read/unread in the 4 views (leadTap, otherwise opens the article), option moved to the top of settings with an explanation; DAO: pendingThumbUrls/allThumbUrls/markThumbCached/resetThumbsCached, prune returns Int; 3 ThumbStore tests"
    ),
    "2026-10-06|01:35|Backup: sortOrder dossiers/flux, file restauree non exportee, setByName sur" to ChangelogTranslation(
    "Backup: sortOrder for folders/feeds, restored queue not exported, setByName on",
    "export/import of categories+subscriptions with sortOrder (fallback 0), RESTORED_STARRED in NON_EXPORTED_PREFS, import filters unknown types and only counts successful writes, restored queue left intact when the backup has no favourites, PrefEntry.LongPref for last_sync_at, setByName returns Boolean (safe cast, Int/Long interchangeable), 2 unit tests"
    ),
    "2026-10-06|01:24|UI compact: meta calee sur le titre, etoile de swipe superposee au bouton" to ChangelogTranslation(
    "Compact UI: meta aligned with the title, swipe star overlaid on the button",
    "favicon 24dp in a 28dp tappable box, meta indent 36dp + end on the button, SwipeToStar(starEnd, metaH), MetaLine alpha 0.7 and tighter line spacing, 8dp gap before each day header, AGENTS.md: ADB/UIAutomator control"
    ),
    "2026-10-06|00:44|UI: tap favicon/avatar pour marquer lu/non-lu (pref tap_favicon_read)" to ChangelogTranslation(
    "UI: tap favicon/avatar to mark read/unread (pref tap_favicon_read)",
    "compact: tappable favicon aligned with the title, indented meta, title not bold; list: tappable image, maxLines 3; Favourites: scope bar in two chips; added AGENTS.md (agent notes)"
    ),
    "2026-10-05|23:24|Ajout pref tap_favicon_read (tap favicon = marquer lu), exposee dans PressVM" to ChangelogTranslation(
    "Added pref tap_favicon_read (tap favicon = mark read), exposed in PressVM",
    ""
    ),
    "2026-10-05|01:09|Fix: favScopeArg retourne une portee vide pour le flux ordinaire (ne filtre plus sur starred)" to ChangelogTranslation(
    "Fix: favScopeArg returns an empty scope for the ordinary stream (no longer filters on starred)",
    ""
    ),
    "2026-10-05|00:56|Initial commit" to ChangelogTranslation(
    "Initial commit",
    ""
    ),
)
