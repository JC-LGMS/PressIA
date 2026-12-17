# PressIA - moderner RSS-Reader für Android, Nachfolger von Press

RSS/Atom-Reader zu 100 % mit Jetpack Compose, offline zuerst: Feedly, Inoreader,
FreshRSS, Miniflux, NewsBlur oder lokale Feeds, mit Ordnern, gelesen/ungelesen, Favoriten,
vollständigen Artikeln und Bildern auf dem Gerät.

[Français](README.md) · [English](README.en.md) · [Español](README.es.md) · **Deutsch** · [Italiano](README.it.md) · [Português](README.pt.md)

## Was die App macht

- **Konten**: Feedly und Inoreader über ihre offizielle eingebettete Seite
  (Sitzungstoken oder Cookie werden automatisch übernommen), FreshRSS über die
  Serveradresse mit Benutzername und Passwort, Miniflux über die Serveradresse mit
  Benutzername und Passwort (oder einen API-Schlüssel), NewsBlur mit Benutzername
  und Passwort, und manuell eingegebene RSS/Atom-Feeds ohne Konto. Mehrere Konten
  bestehen nebeneinander, ohne sich zu vermischen.
- **Ordner**: zusammengeführt (gleicher Name in allen Konten) oder getrennt (ein
  Ordner pro Konto). Erstellen, Umbenennen oder Löschen eines Ordners geht an das
  Konto, dem er gehört; die App legt ihn dort mit dem ersten darin abgelegten Feed
  an und zeigt beim Verschieben das Konto unter jedem Ordner. „Nach oben“ und
  „Nach unten“ ordnen den Bildschirm neu, auch zusammengeführte Ordner, und die
  Reihenfolge geht an Feedly (Inoreader hat keine Ordnerreihenfolge).
- **Feeds**: Ein „+“-Symbol (Startseite, Ordnermenü, Konten) fügt einen Feed hinzu
  — lokal oder im gewählten Konto: Das Abonnement geht an das Konto, bevor es auf
  dem Gerät gespeichert wird, und eine Ablehnung hinterlässt nichts. „Abbestellen“
  entfernt ihn auch aus dem Konto, löscht seine Artikel und Bilder und meldet es
  Schritt für Schritt im unteren Banner. Die URL eines YouTube-Videos oder -Shorts
  fügt den Feed seines Kanals hinzu, die eines Tweets den seines X-Kontos.
- **Lesen**: vier Ansichten (Liste, Karte, Magazin, kompakt — der kompakte Titel
  kann drei Zeilen umfassen), vier Schriftgrößen, helles/dunkles/AMOLED-Thema und
  automatische Darstellung nach Umgebungslicht. Die Statusleiste nimmt die
  Hintergrundfarbe an oder bleibt schwarz (standardmäßig schwarz, wenn das
  Telefon Navigationstasten hat). Ein geöffneter Artikel bleibt offline erhalten
  (Feed-Auszug, Bilder).
- **Auswahl**: Artikeltext lässt sich auswählen (langes Drücken) und das Menü
  bietet „In der App suchen“ (lokale Bibliothek, im Feed des Artikels), „Im
  Internet suchen“ oder „Übersetzen“.
- **Vollständiger Artikel**: eigene Readability-Extraktion (Jsoup) per Doppeltipp,
  in der Datenbank gespeichert und bei Resynchronisierungen bewahrt.
- **Videos**: YouTube wird im Artikel abgespielt (eingebetteter Player, Vollbild
  der App, Titel unter dem Player); ein YouTube-Kanal-Feed zeigt sein Video oben im
  Artikel und seine Beschreibung in Absätzen (anklickbare Links und Hashtags); eine
  Videodatei aus einem Feed wird auf der Seite abgespielt.
- **Artikel vorlesen**: Die Kopfhörer-Schaltfläche liest Titel und Text laut vor;
  Wiedergabe und Pause, vorheriger und nächster Artikel lassen sich aus dem
  Benachrichtigungsfeld und vom Sperrbildschirm steuern (System-Medienkarte), ein
  Tipp auf die Benachrichtigung öffnet den gelesenen Artikel wieder. Kein Dienst im
  Vordergrund: Das Vorlesen endet, wenn Android die App schließt.
- **Regeln**: Eine gespeicherte Suche führt ihre Aktionen automatisch aus (als
  gelesen markieren, Favorit, Hervorhebung) — nach jeder Synchronisierung; neue
  Artikel meldet sie per Banner in der App oder Systembenachrichtigung, die per
  Tipp ihre Suche öffnet (Android 13+ fragt nach der Berechtigung).
- **Lokale Suche** (Titel, Autor oder Text), **Duplikate** (normalisierter Titel,
  gruppiert, „alle außer dem neuesten“), **Lesestatistiken** (Aufrufe, Zeit pro
  Feed, Aktivität pro Tag, als gelesen markiert ohne Öffnen — nur Zeit bei
  geöffneter App zählt).
- **Offline**: Warteschlange für gelesene/gesternte Artikel, die bei
  Netzwiederkehr gesendet wird, Bilder und Vorschaubilder unter einem Limit
  geladen, Einstellungen „Nur WLAN“, Kontingent pro Feed und Verlaufsdauer.
- **Hintergrundsynchronisierung** (Option, standardmäßig aus): ein Durchlauf alle
  X Stunden (1 bis 24) bei geschlossener App — dieselben Artikel, Bilder und
  „Später lesen“ wie über die Schaltfläche, ohne etwas anzuzeigen, außer „Bei neuen
  Artikeln benachrichtigen“ ist an: Eine Systembenachrichtigung meldet dann die neu
  empfangenen Artikel (Android 13+ fragt nach der Berechtigung). Android
  entscheidet den genauen Zeitpunkt; „Nur WLAN“ wird zur Bedingung, und der
  Durchlauf wartet dann auf das Netz.
- **Sicherung**: JSON-Export/-Import nach Abschnitten (Einstellungen, Statistiken,
  Konten, Favoriten und gelesene Artikel, Tokens nur auf Wunsch), Import auf 20 MB
  begrenzt, OPML für lokale Feeds (Zeichensatz der Datei respektiert) und stille
  automatische Kopie für die Google-Sicherung des Telefons. Die Tokens der Konten
  werden auf dem Gerät mit dem Android-Keystore verschlüsselt: eine auf einem
  anderen Gerät wiederhergestellte Sicherung kann sie nicht entschlüsseln und die
  Konten müssen neu verbunden werden.
- **Startbildschirm-Widgets**: ein großes scrollbares Widget mit den neuesten
  ungelesenen Artikeln (alle, eine Regel, ein Feed oder Ordner, oder seit
  1/3/6/12/24 Std.) und ein kleiner Zähler für ungelesene Artikel; anpassbare
  Darstellung (Deckkraft, Farben, Größen, Eckenrundung 0 bis 60 dp, Titel auf 1
  bis 3 Zeilen), freier Titel, Aktualisierung über eine echte
  Hintergrundsynchronisation; ihre Konfigurationen wandern im Abschnitt
  „Optionen“ der Sicherung mit.

## Struktur

- `data/local`: Room (`categories`, `subscriptions`, `articles`, `sync_queue`,
  `reading_events`, `extract_events`) + DataStore `Prefs`.
- `data/remote`: Vertrag `FeedProvider` und seine Implementierungen
  (`FeedlyProvider`, `InoreaderProvider` — FreshRSS erbt davon —,
  `MinifluxProvider`, `NewsBlurProvider`, `LocalProvider`), Retrofit-Dienste
  (`CloudApis.kt`), RSS/Atom-Parser (`LocalRssFetcher.kt`), OAuth (`OAuth.kt`).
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

## Konten

**Feedly**: „Mit Feedly anmelden“ öffnet die offizielle Seite in einer WebView;
das Sitzungstoken wird übernommen und geprüft, ohne Anwendungsdaten anlegen zu
müssen.

**Inoreader**: dasselbe Prinzip (Seite der Website, `al`-Cookie) oder
OAuth-Anmeldung, wenn du deine eigene App deklarierst
(`pressia://oauth/inoreader`). Die API verlangt außerdem die
„Anwendungsauthentifizierung“ (`AppId`/`AppKey`), standardmäßig von der offiziellen
Erweiterung übernommen und in Konten ersetzbar.

**FreshRSS**: Serveradresse (Google-Reader-API aktiv), Benutzername und Passwort.
Ein reiner HTTP-Server wird mit `http://` eingegeben.

**Miniflux**: Serveradresse (native API aktiv), Benutzername und Passwort — im Konto
wird ein API-Schlüssel angelegt und nur dieser aufbewahrt —, oder ein API-Schlüssel
im Passwortfeld bei leerem Benutzernamen. Ein reiner HTTP-Server wird mit `http://`
eingegeben.

**NewsBlur**: Benutzername und Passwort; nur das vom Dienst gelieferte
Sitzungs-Cookie wird aufbewahrt.

**Grenzen dieser beiden Dienste**: Bei Miniflux bleibt ein Feed immer in einem
Ordner („Feeds ohne Ordner“ wird abgelehnt; das Löschen eines Ordners verschiebt
seine Feeds zuerst in einen anderen Ordner und wird abgelehnt, wenn es der letzte
ist); bei NewsBlur werden Unterordner auf der ersten Ebene angezeigt und das Löschen
eines Ordners mit Unterordnern wird abgelehnt. Ein Feed, der von mehreren Konten
abonniert wird, bleibt eine einzige Zeile.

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
