# PressIA - moderner RSS-Reader für Android, Nachfolger von Press

RSS/Atom-Reader offline: Feedly, Inoreader,
FreshRSS, Miniflux, NewsBlur oder lokale Feeds, mit Ordnern, gelesen/ungelesen, Favoriten,
vollständigen Artikeln und Bildern auf dem Gerät.

[Français](README.md) · [English](README.en.md) · [Español](README.es.md) · **Deutsch** · [Italiano](README.it.md) · [Português](README.pt.md)

## Was die App macht

- **Konten**: Feedly, Inoreader, FreshRSS, Miniflux, NewsBlur und lokale RSS/Atom-Feeds; mehrere Konten gleichzeitig.
- **Ordner und Feeds**: Ordner und Abonnements erstellen, umbenennen, verschieben oder löschen; eine YouTube-Video- oder Tweet-URL folgt ihrem Kanal oder Konto.
- **Lesen**: vier Ansichten, einstellbare Textgrößen, helles, dunkles, AMOLED- oder automatisches Thema; gelesen/ungelesen, Favoriten und „Später lesen“ folgen den Konten; Texte und Bilder offline aufbewahrt.
- **Vollständiger Artikel**: ganze Seite auf Anfrage extrahiert, aufbewahrt und bei Synchronisierungen erhalten.
- **Auswahl und Suche**: Text auswählen, um in der App, im Web zu suchen oder zu übersetzen; lokale Suche, Duplikate und Lesestatistiken.
- **Videos**: integrierter YouTube-Player mit Vollbild, Video oben in Artikeln von YouTube-Kanälen und Videodateien aus Feeds.
- **Hören**: Vorlesen, Steuerung über Benachrichtigungsleiste und Sperrbildschirm.
- **Regeln**: markieren gespeicherte Suchen automatisch als gelesen, Favorit oder hervorgehoben und melden neue Artikel.
- **Listenkomfort**: beim Scrollen als gelesen markieren, „nach unten“-Schaltfläche bis zum letzten ungelesenen Artikel, einstellbare Wischgesten und Schnellaktionen.
- **Hintergrundsynchronisierung**: optional, im gewählten Intervall, mit Benachrichtigung neuer Artikel.
- **Sicherung**: Export/Import nach Bereichen, OPML für lokale Feeds und automatische Kopie in die Google-Sicherung.
- **Widgets**: neueste ungelesene Artikel und Zähler ungelesener Artikel, mit einstellbarem Aussehen und Titel.

### Im Detail

Im Alltag: Ordner können kontenübergreifend zusammengeführt oder getrennt werden, und ihre Reihenfolge geht an Feedly; Hinzufügen oder Entfernen eines Feeds gilt auch für das gewählte Konto, und eine YouTube-Video- oder Tweet-URL fügt den Feed des Kanals oder Kontos hinzu.

Ein geöffneter Artikel behält Auszug und Bilder offline; bei markiertem Text stehen „In der App suchen“, „Im Web suchen“ oder „Übersetzen“ zur Wahl, und Doppeltippen extrahiert den vollständigen Artikel, der bei Synchronisierungen erhalten bleibt.

YouTube-Videos laufen im Artikel mit Vollbild und Titel; Vorlesen wird über Benachrichtigungsleiste und Sperrbildschirm gesteuert (kein Vordergrunddienst).

Regeln markieren als gelesen, Favorit oder hervorgehoben und melden neue Artikel per Hinweis oder Benachrichtigung.

Die Suche umfasst Titel, Autor oder Text, dazu Duplikate und Lesestatistiken (Zeit nur im Vordergrund gezählt).

Offline geht die Warteschlange für Gelesenes und Favoriten bei Netzrückkehr raus; optionale Hintergrundsynchronisierung (1 bis 24 h, nur WLAN) kann neue Artikel melden.

Die Sicherung exportiert/importiert abschnittsweise als JSON (max. 20 MB, Tokens optional), OPML für lokale Feeds, mit automatischer Kopie für die Google-Sicherung; Kontotokens werden vom Android-Keystore verschlüsselt und müssen auf einem anderen Gerät neu verbunden werden.

Widgets zeigen die neuesten ungelesenen Artikel (alle, eine Regel, ein Feed oder Ordner oder seit 1/3/6/12/24 h) oder einen Ungelesen-Zähler, mit einstellbarem Aussehen und Titel und Aktualisierung durch eine echte Hintergrundsynchronisierung.

## Struktur

- `data/local`: Room (`categories`, `subscriptions`, `articles`, `sync_queue`,
  `reading_events`, `extract_events`) + DataStore `Prefs`.
- `data/remote`: Vertrag `FeedProvider` und seine Implementierungen
  (`FeedlyProvider`, `InoreaderProvider` — FreshRSS erbt davon —,
  `MinifluxProvider`, `NewsBlurProvider`, `LocalProvider`), Retrofit-Dienste
  (`CloudApis.kt`), RSS/Atom-Parser (`LocalRssFetcher.kt`).
- `data`: `PressRepository` (Abwärts- und Aufwärtssynchronisierung,
  Warteschlange, Aufbewahrung, Regelanwendung), Konten (`AccountService.kt`,
  `Accounts.kt`), „Später lesen“ (`ReadLaterService.kt`), Ordner
  (`FolderService.kt`), Suche (`SearchService.kt`), Statistiken
  (`StatsService.kt`), Cache und `VACUUM` (`DbMaintenance.kt`), Favicons
  (`FaviconService.kt`), Bilddurchlauf (`ImagePass.kt`), reine Sync-Regeln
  (`PressPlanning.kt`, `PressText.kt`) und Datenbankregeln (`Database.kt`),
  Sicherung (`Backup.kt`, `AutoBackup.kt`, `Opml.kt`), begrenzte Lesezugriffe
  (`Bytes.kt`).
- `data/sync`: periodischer Hintergrunddurchlauf (`BackgroundSync.kt`,
  WorkManager).
- `data/readability`: Extraktion des Artikelkörpers (Jsoup).
- `di/Locator.kt`: gemeinsame Instanziierung des Repositorys.
- `widget`: die beiden Startbildschirm-Widgets (`RemoteViews`, Compose-Einrichtung,
  WorkManager-Aktualisierung) und `data/WidgetConfig.kt` für ihre Konfiguration.
- `ui`: Compose Material3 um `PressVM` (Liste, Artikel, Abonnements, Suche,
  Duplikate, Favoriten, Statistiken, Einstellungen, Konten, Journal).
- `AppLanguage.kt`: manuelle Sprachwahl (System, Französisch, Englisch,
  Spanisch, Deutsch; Android 13+ nutzt `LocaleManager`, ältere Versionen einen
  Einstellungsspiegel, den `attachBaseContext` anwendet).

Keine XML-Views für Artikel: Die vier Artikeldarstellungen sind Zweige desselben
Composables (`ArticleRow`); nur die Startbildschirm-Widgets nutzen XML-Layouts
(`res/layout/widget_*.xml`).

## Sprache

Einstellungen → Sprache bietet System, Français, English, Español, Deutsch,
Italiano und Português. Ab Android 13 ist die Wahl auch in den Systemeinstellungen
der App verfügbar; auf älteren Versionen speichert sie die App. Die
Oberflächentexte liegen in `values/` (französische Referenz), `values-en`,
`values-es`, `values-de`, `values-it` und `values-pt`; ein fehlender Schlüssel
wird von `TranslationsTest` abgelehnt.

## Build

```powershell
./gradlew :app:assembleDebug          # Debug-APK
./gradlew :app:testDebugUnitTest      # Unit-Tests (JVM)
./gradlew :app:connectedDebugAndroidTest   # instrumentierte Tests (eigener Emulator)
```

Instrumentierte Tests **löschen Datenbank und Einstellungen der App**: auf einem
eigenen Emulator ausführen, nie auf dem, der deine Konten enthält (siehe
`AGENTS.md`).

Min SDK 26, target/compile 37 (Android 17), AGP 9.5 / Gradle 9.9. Kotlin 2.2.10
von AGP bereitgestellt, durch die Compose- und Serialisierungs-Plugins auf 2.4.20
angehoben. Compose 1.12.1 (BOM 2026.09.00), Material3 1.4, Room 2.8.5, DataStore
1.3, Coil 2.7 (inkl. SVG), WorkManager 2.12, Retrofit 3.0 / OkHttp 5.5 /
kotlinx-serialization 1.13, Jsoup 1.24.

## Version und Journal

Die Versionsnummer erhöht sich mit jeder gelieferten Änderung. Das Berühren der
Versionsnummer (unten im Menü oder auf dem Über-Bildschirm) öffnet das
Änderungsjournal, das jede Änderung mit Datum, Uhrzeit und Details auflistet.

## Lizenz

Copyright © 2026 Jean-Cyril Poiraud.

PressIA wird unter der **GNU Affero General Public License v3.0 und nichts
anderem** vertrieben — `AGPL-3.0-only`, nicht „oder jede spätere Version“ (siehe
`LICENSE`): freie Nutzung, Änderung und Weitergabe, sofern die
Urheberrechtshinweise erhalten bleiben und der entsprechende Quellcode verfügbar
gemacht wird — auch wenn die Software als Netzwerkdienst angeboten wird.

Eine **kommerzielle Nutzung ohne die AGPL-Pflichten** (Integration in ein
geschlossenes Produkt, Onlinedienst ohne Veröffentlichung der Quellen) erfordert
eine **kommerzielle Lizenz**, die auf Anfrage erteilt wird: siehe
`LICENSING.md`.
