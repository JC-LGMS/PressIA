// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

/** Entrées du journal en de, chargées à la première ouverture dans cette langue. */
internal val CHANGELOG_DE: Map<String, ChangelogTranslation> = mapOf(
    "2027-01-01|22:34|Correctifs d'audit : défilement, recherche, sauvegarde et dates" to ChangelogTranslation(
    "Audit-Korrekturen: Scrollen, Suche, Sicherung und Daten",
    "Audit-Korrekturen: Als gelesen markieren beim Scrollen markiert keine neu angekommene oder wieder ungelesen gesetzte Meldung ohne Scrollen mehr; der Ungelesen-Filter in Suche und Regel-Widgets zeigt Favoriten und Später lesen wieder; die Sicherung stellt die followers geteilter Feeds wieder her; die automatische Kopie wird nicht mehr allein wegen lastRunAt der Regeln neu geschrieben und Regeln ohne Massenaktionen listen nicht mehr die ganze Datenbank auf; ein vorübergehend unlesbares Kontoregister wird nicht mehr überschrieben; das Löschen des Besitzers eines geteilten Feeds behält die Warteschlange des übernehmenden Kontos; relative Links und Bilder eines lokalen Feeds werden aufgelöst; ein Eintrag ohne Datum erhält das Datum seiner ersten Synchronisierung; das Widget vor Android 12 blockiert nicht mehr zweimal für Konfiguration und Artikel; vier ungenutzte Zeichenketten werden entfernt."
    ),
    "2026-12-19|09:12|Correctifs d'audit : flux partagés, file et lecture" to ChangelogTranslation(
    "Audit-Korrekturen: geteilte Feeds, Warteschlange und Lesen",
    "- Geteilte Feeds: Lesen, Sterne und „Alle als gelesen markieren“ gehen an jedes Konto, das den Feed folgt (gespeicherte Abonnenten, Quellkonto pro Artikel); beim Löschen eines Kontos bleiben ausstehende Aktionen des Zwillings erhalten.\n- Massenmarkierung: Suche, Duplikate und Regeln berühren keine Favoriten oder „Später lesen“ mehr; lokales „Alle als gelesen markieren“ bleibt eine einzige Abfrage; ein abgelaufenes Konto wird nicht mehr angerufen.\n- Synchronisierung: Die automatische Sicherung folgt neuen Feeds, „Später lesen“ lädt einen unveränderten Dienst nicht neu herunter, und beim Anlegen eines leeren Feedly-Ordners wird die Verschiebung abgebrochen, wenn der Rückweg scheitert.\n- Oberfläche: Der YouTube-Player gibt seine Brücke nicht mehr an andere Seiten weiter, Scrollen bündelt seine Aktualisierungen, geteilte Bilder erhalten einen eindeutigen Namen und der Instapaper-Dialog fragt nur eine Sitzung ab.\n- Tests: Verfolgung geteilter Feeds, Migration 12→13, Ordneroperationen und Bilddurchlauf.\n- Audit-Nachkontrollen: Das Entfernen eines Sterns geht an jedes Konto desselben Dienstes, das den Feed folgt, die Abgleichung liest geteilte Feeds, denen das Konto folgt, ein teilweises Abbestellen bereinigt Abonnenten und Warteschlange des entfernten Kontos, das Leeren des Caches wartet auf eine laufende Synchronisierung und der Teilen-Ordner behält nur ein Bild."
    ),
    "2026-12-19|01:35|Marquer lu au défilement des listes" to ChangelogTranslation(
    "Beim Scrollen in Listen als gelesen markieren",
    "Eine neue Einstellung „Beim Scrollen als gelesen markieren“ (Artikellisten, standardmäßig aus) markiert jeden ungelesenen Artikel als gelesen, der beim Scrollen einer Liste mit dem Finger eine Schwelle etwa einen Artikel unter dem oberen Rand überschreitet, Favoriten und „Später lesen“ eingeschlossen; die Magazin-Ansicht folgt derselben Regel und auf dem Bildschirm wird nichts gezeichnet. Sprünge über die Schaltflächen oben/unten markieren nichts, und der Zustand erreicht die Konten wie ein normales Lesen."
    ),
    "2026-12-19|00:31|Article : bouton Readability retiré, lien navigateur renforcé" to ChangelogTranslation(
    "Artikel: Readability-Schaltfläche entfernt, Browser-Link hervorgehoben",
    "Die Readability-Schaltfläche am Artikelende entfällt; die Schaltfläche „Im Browser öffnen“ erhält einen stärkeren Rahmen und halbfetten Text."
    ),
    "2026-12-18|23:25|Accueil : marge à gauche des flux sans dossier" to ChangelogTranslation(
    "Startseite: linker Rand für Feeds ohne Ordner",
    "Auf der Startseite erhalten Feeds ohne Ordner einen linken Rand von 10 dp."
    ),
    "2026-12-18|23:18|Article : menu en haut à gauche et actions dans ⋮" to ChangelogTranslation(
    "Artikel: allgemeines Menü oben links und Aktionen im ⋮-Menü",
    "In einem geöffneten Artikel wandert die Verknüpfung zum allgemeinen Menü oben nach links; die konfigurierten Aktionssymbole bleiben oben rechts, die übrigen Aktionen kommen in ein ⋮-Menü."
    ),
    "2026-12-18|23:12|Réglages réorganisés en sommaire et barres compactes" to ChangelogTranslation(
    "Einstellungen als Menü mit kompakten Schiebereglern neu geordnet",
    "Die Einstellungsseite wird zu einem Menü mit sieben Einträgen (Allgemein, Darstellung, Artikellisten, Im Artikel, Vorlesen, Offline & Synchronisierung, Speicher & Favicons), die jeweils ihren aktuellen Wert zusammenfassen und ihre eigene Unterseite öffnen; alle Schieberegler übernehmen den kompakten Regler der Widget-Einstellungen."
    ),
    "2026-12-18|12:11|Corrections d'audit : sessions web, sauvegarde et restauration" to ChangelogTranslation(
    "Audit-Korrekturen: Websitzungen, Sicherung und Wiederherstellung",
    "Korrekturen der ersten 13 Audit-Punkte (die Aufteilung von PressRepository, Punkt 14, wird noch geprüft).\n\n" +
        "- Websitzungen: Das WebView-Profil (Feedly-/Inoreader-Cookies und localStorage) ist von der Google-Sicherung ausgenommen; beim Trennen eines Kontos werden die Cookies des Dienstes (inklusive übergeordneter Domains) und der Speicher der Anmeldeseiten gelöscht.\n" +
        "- Konten: Löschen und OAuth stürzen nicht mehr ab, wenn der Keystore fehlschlägt; das verbleibende Register wird vor jedem Schreiben versiegelt und das Trennen meldet einen Fehler statt eines falschen Erfolgs.\n" +
        "- Sicherung: numerische Einstellungen werden beim Import geprüft (`max_items` auf 0 räumt die Bibliothek nicht mehr aus), der Export mit Token wird verweigert, wenn ein verschlüsseltes Geheimnis unlesbar ist, und lokale Gelesen-Stände werden in einer Transaktion wiederhergestellt.\n" +
        "- Automatische Kopie: Die Wiederherstellung ist mit dem Schreiben serialisiert (`ON_PAUSE`, Hintergrund-Worker und Widgets stellen vor dem Synchronisieren wieder her).\n" +
        "- Video: `<video>`-Poster werden aufgelöst und auf http(s) beschränkt und heruntersubgesampelt dekodiert (kein Bitmap in voller Größe im Speicher).\n" +
        "- Widgets: Die Aktualisierungsschaltfläche läuft über einen nicht exportierten Receiver und Renderfehler werden isoliert; der Fortschritt der Bereitstellung läuft nicht mehr zurück.\n" +
        "- Netzwerk und OAuth: Das Sitzungs-Cookie wird bei einer Weiterleitung an einen anderen Host nicht mehr gesendet, das Inoreader-Domain-Cookie wird tatsächlich gelöscht und ein verbrauchter OAuth-Zustand lässt sich nicht wiederholen."
    ),
    "2026-12-18|00:30|Vidéo : lecture écran éteint, notification média complète et déverrouillage" to ChangelogTranslation(
    "Video: Wiedergabe bei ausgeschaltetem Bildschirm, vollständige Medienbenachrichtigung und Entsperren",
    "Videowiedergabe bei ausgeschaltetem Bildschirm: Ein `mediaPlayback`-Vordergrunddienst folgt der tatsächlichen Wiedergabe von YouTube-Videos und `<video>`-Elementen und hält den Netzwerkzugriff verfügbar, sobald die Activity beendet ist (ohne ihn kappt Android DNS und Download, sodass das Video am Pufferende stehen blieb), während ein partieller Wake-Lock den Prozessor wach hält. Seine Benachrichtigung ist eine `MediaStyle`-Medienkarte mit `MediaSessionCompat` — auch ohne `POST_NOTIFICATIONS` sichtbar — und zeigt Videotitel, Kanal, Poster und eine funktionierende Pause-Schaltfläche (bei einem lokalen `<video>` Artikeltitel und Poster). Beim Aufwachen und Entsperren bleibt die WebView sichtbar, solange der Player zusammengesetzt ist: YouTube pausiert nicht mehr; beim Verlassen der App bei eingeschaltetem Bildschirm pausiert es weiterhin, und das YouTube-Logo öffnet die Wiedergabeseite außerhalb der WebView."
    ),
    "2026-12-17|23:33|Bouton descendre : l'arrêt compte les favoris et Read later" to ChangelogTranslation(
    "Pfeil nach unten: der Halt zählt Favoriten und Read later mit",
    "Der Pfeil nach unten in den Listen hielt beim letzten ungelesenen Artikel an und übersprang dabei markierte Artikel oder solche in \u201CRead later\u201D: Er blieb also vor ihnen stehen. Sie bleiben nach einem Massenmarkieren ungelesen, zählen jetzt wie die anderen, und der Halt geht bis zum wirklich letzten ungelesenen Artikel der Liste."
    ),
    "2026-12-17|23:17|Lecture vidéo écran éteint et corrections d'audit" to ChangelogTranslation(
    "Videowiedergabe bei ausgeschaltetem Bildschirm und Auditkorrekturen",
    "Video bei ausgeschaltetem Bildschirm: Der Ton läuft bei ausgeschaltetem Bildschirm weiter (Teil-Wake-Lock wird bei Pause oder Ende freigegeben), der Player pausiert beim Verlassen der App mit eingeschaltetem Bildschirm, und das YouTube-Logo öffnet die Wiedergabeseite außerhalb der WebView; Korrekturen der 15 weiteren Auditpunkte.\n\n" +
        "- Feedly-Abgleich: Ein nicht erreichbares Profil macht die Aufzählung unmöglich und speichert weder einen Zeitmarker noch ein Datum der Vollprüfung.\n" +
        "- Read later: Leere Inhalte, die nicht leeren IDs widersprechen, leeren die Liste nicht mehr, und beim Löschen eines Kontos werden sein Fingerabdruck und seine Abgleich-Caches vergessen.\n" +
        "- Statistiken: Eine einzige Zeile pro Öffnung (Aktualisierung und Einfügen in einer Transaktion, einziges Speichern nach ON_STOP).\n" +
        "- 'Alles als gelesen markieren': Ein gemischter Ordner aus lokalen und Cloud-Feeds markiert lokale Feeds direkt und behält eine Massenzeile pro Cloud-Feed.\n" +
        "- Zusammengeführte Ordner: Eine abgelehnte Umbenennung stellt den alten Namen bei bereits umbenannten Konten wieder her.\n" +
        "- Anzeige: Datumsangaben, Beschriftungen und Sortierung folgen der App-Sprache; 'Start' und 'Favorit' sind übersetzt; Regelhinweise sammeln sich an, statt sich zu ersetzen; ein abgelehnter Favicon-Durchlauf wird nicht mehr einen Monat lang gemerkt.\n" +
        "- Robustheit: Ein Keystore-Fehler verweigert das Schreiben von Tokens im Klartext, Miniflux- und NewsBlur-Anmeldungen lesen begrenzt, die Widget-Konfiguration prüft ihren Anbieter, Release-Lint ist wieder aktiv (mit korrigierten Zeichenkettenformaten) und 231 ungenutzte Importe werden entfernt."
    ),
    "2026-12-17|14:14|Flèche « descendre » : descente rapide et arrivée complète" to ChangelogTranslation(
    "„Nach unten“-Pfeil: schneller Abstieg und vollständiges Erreichen",
    "In einer Liste mit mehreren hundert Artikeln wartete der Pfeil nach unten drei Sekunden und lud unnötig Seiten, bevor er losfuhr: Die Prüfung auf einen älteren ungelesenen Artikel zählte den ältesten bereits geladenen Artikel selbst als „älter“. Jetzt fordert er nur noch eine Seite an, wenn wirklich eine fehlt, und der animierte Abstieg ist wie der Aufstieg zeitlich begrenzt, statt auf langen Listen `animateScrollToItem` zu verwenden."
    ),
    "2026-12-17|09:14|Corrections d'audit : comptes, file montante, sauvegarde et affichage" to ChangelogTranslation(
    "Auditkorrekturen: Konten, Ausgangswarteschlange, Sicherung und Anzeige",
    "Korrekturen der 14 Auditpunkte.\n\n" +
        "- Feeds und Ordner aus einer alten Datenbank (Eigentümer als „feedly“ gespeichert) werden dem migrierten Konto zugeordnet, damit die Eigentümerschaft eines geteilten Feeds und die Kontolöschung sie wiederfinden.\n" +
        "- Sicherung: Eine ohne Tokens exportierte Datei ersetzt nicht mehr die Konten des Geräts.\n" +
        "- SQLite: Kennungen werden in Bilderstapeln und Feed-Verschiebungen in Blöcken von 500 verarbeitet; beim Löschen eines Kontos wird es erst aus dem Register entfernt, wenn die Datenbank bereinigt ist.\n" +
        "- Ausgangswarteschlange: Der Rückgängig-Schritt trennt zwei Aktionen derselben Millisekunde nach der Warteschlangenreihenfolge, „Alle als gelesen markieren“ sendet nichts, wenn kein Artikel markiert wird, und der Nachabruf liest die Warteschlange nicht mehr auf jeder Seite neu.\n" +
        "- Konten: 429-Antworten werden pro Konto verfolgt (zwei Inoreader-Konten überschreiben sich nicht mehr), im Dialog für Inoreader-IDs lässt sich das Konto wählen, und schnelle Gelesen/Stern-Umschaltungen werden serialisiert.\n" +
        "- Anzeige: „Gestern“ berücksichtigt die Zeitumstellung, Datumsformate werden zwischengespeichert, Textstilmuster vorkompiliert, und die Servereingabe für Miniflux/FreshRSS teilt sich eine einzige URL-Normalisierung."
    ),
    "2026-12-17|02:20|Ajout d'un flux depuis une vidéo ou un Short YouTube ou un tweet" to ChangelogTranslation(
    "Einen Feed aus einem YouTube-Video oder -Short oder einem Tweet hinzufügen",
    "Wer die URL eines YouTube-Videos oder -Shorts in das Feld zum Hinzufügen eines Feeds einfügt, fügt den RSS-Feed des Kanals hinzu, der es veröffentlicht hat; wer die URL eines Tweets einfügt, fügt die Zeitleiste seines X-Kontos hinzu, normalisiert auf `x.com/<Konto>`. Wenn die Tweet-URL keinen Namen enthält (`x.com/i/status/…`), findet das fxtwitter-Relais seinen Autor. Die Auflösung gilt unabhängig vom gewählten PressIA-Konto (Lokal oder Aggregator): Ein Aggregator erhält die aufgelöste Feed-Adresse, und die Kontowahl wird weiterhin angeboten, wenn mehrere Konten eingerichtet sind."
    ),
    "2026-12-17|01:39|Miniflux et NewsBlur : deux agrégateurs cloud de plus" to ChangelogTranslation(
    "Miniflux und NewsBlur: zwei weitere Cloud-Aggregatoren",
    "Zwei neue Dienste lassen sich in Konten verbinden, mit Ordnern, Abonnements, Gelesen/Ungelesen, Favoriten und widerrufbarer Massenmarkierung.\n\n" +
        "- Miniflux: selbst gehosteter Server (native REST-API), Anmeldung mit Benutzername und Passwort (es wird ein API-Schlüssel mit eindeutiger Beschreibung angelegt und nur dieser aufbewahrt) oder mit einem API-Schlüssel; Ordner werden im Konto erstellt, umbenannt und gelöscht (Feeds werden vorher in einen anderen Ordner verschoben, da das Löschen eines Ordners auch seine Feeds löscht; abgelehnt, wenn es der letzte Ordner ist), Feeds im Konto hinzugefügt oder entfernt; ein Verschieben zu „Feeds ohne Ordner“ wird abgelehnt (Miniflux ordnet immer einem Ordner zu).\n" +
        "- NewsBlur: Anmeldung mit Benutzername und Passwort (nur das Sitzungs-Cookie wird aufbewahrt), Ordner, Feeds, Gelesen/Ungelesen-Markierung und Favoriten („Saved stories“) synchronisiert; verschachtelte Ordner werden auf der ersten Ebene angezeigt und ihr Löschen wird abgelehnt.\n" +
        "- Beide Dienste speisen ihre eigene Favoritenliste („Favoriten - Miniflux“, „Favoriten - NewsBlur“), teilen die Feed-URL-Identität mit den anderen Konten (ein von mehreren Konten abonnierter Feed bleibt eine einzige Zeile) und durchlaufen dieselben Regeln und dieselbe Synchronisierung."
    ),
    "2026-12-17|00:01|Audit de contrôle : flux partagés, ajout de flux, journal et migration Room" to ChangelogTranslation(
    "Kontroll-Audit: geteilte Feeds, Feed hinzufügen, Journal und Room-Migration",
    "Korrekturen der verbliebenen Audit-Punkte.\n\nEin zwischen zwei Konten geteilter Feed behält jetzt den Ordner seines ersten Besitzers, auch wenn dieser ihn nirgends einsortiert hat (der Ordner springt nicht mehr bei jeder Synchronisierung). Das Hinzufügen eines Feeds wendet sofort die aktiven Regeln an und aktualisiert die Widgets. Eine endgültige Ablehnung in der Warteschlange wird mit dem vollständigen Kontolabel protokolliert, das der Feed-Status findet. Widgets warten auf das Ende ihrer Aktualisierung, bevor sie zurückkehren (kein Verlust, wenn der Prozess direkt nach dem Lesen stirbt). Die Statistik pro Ordner unterscheidet gleichnamige Ordner nach Dienst, und ein instrumentierter Test prüft die gesamte Room-Migrationskette v1 → v12."
    ),
    "2026-12-16|23:28|Corrections d'audit : comptes, règles, widgets et statistiques" to ChangelogTranslation(
    "Audit-Korrekturen: Konten, Regeln, Widgets und Statistiken",
    "Verschiedene Zuverlässigkeits- und Anzeigekorrekturen.\n\nDie für OAuth eingegebenen Inoreader-App-IDs werden erst nach einem erfolgreichen Austausch gespeichert: Eine falsche Eingabe macht nicht mehr alle Inoreader-Konten unbrauchbar. Die Kontenliste hält beim Hinzufügen eines Kontos ihre Sperre nicht mehr während Netzaufrufen, und die erste Datenübernahme eines Kontos bewahrt den Besitzer eines geteilten Feeds. Die Regelanwendung ist serialisiert (Hervorhebungen und Benachrichtigungen überschneiden sich nicht mehr), und eine Regelbenachrichtigung öffnet beim Kaltstart die richtige Suche. Artikel lokaler Feeds füllen nicht mehr die Ausgangswarteschlange. Widgets aktualisieren sich nach dem Löschen eines Kontos oder Feeds und nach der ersten Synchronisierung, und ihre Aktualisierungen werden beim schnellen Lesen gebündelt. Die Statistik pro Feed führt gleichnamige Feeds nicht mehr zusammen und teilt nicht mehr durch null. Regelbenachrichtigungen aktualisieren ihr Intent, zwei Bedienungshilfen-Beschriftungen sind übersetzt und das Room-Schema wird exportiert."
    ),
    "2026-12-16|01:20|Lecture vocale : la notification média réutilise l'activité ouverte" to ChangelogTranslation(
    "Sprachwiedergabe: Die Medienbenachrichtigung nutzt die offene Aktivität wieder",
    "Das Öffnen des Artikels über die Medienbenachrichtigung während der Wiedergabe erzeugte eine zweite Aktivität mit eigener inaktiver Wiedergabesitzung: Die Wiedergabeleiste wirkte geschlossen und ihre Schaltfläche steuerte die laufende Wiedergabe nicht. `MainActivity` ist jetzt `singleTop` im Manifest und das Intent der Benachrichtigung nutzt einen eigenen Request-Code: Die bereits offene Aktivität empfängt den Tipp und findet die laufende Sitzung."
    ),
    "2026-12-16|01:13|Lecture vocale : la notification rouvre l'article sans couper la lecture, boutons réparés" to ChangelogTranslation(
    "Sprachwiedergabe: Die Benachrichtigung öffnet den Artikel wieder, ohne die Wiedergabe zu stoppen, Schaltflächen repariert",
    "Ein Tippen auf die Medienbenachrichtigung stapelte eine zweite Aktivität (Wiedergabeleiste geschlossen, frische inaktive Sitzung) und eine zweite Artikelseite, deren Schließen die Wiedergabe abschnitt: Das Intent nutzt die bereits offene Aktivität wieder und die Navigation bewegt sich nicht, wenn der gelesene Artikel schon angezeigt wird. Die Schaltflächen Zurück / Wiedergabe-Pause / Weiter der Benachrichtigung laufen über einen eigenen Empfänger von PressIA (AndroidX' `MediaButtonReceiver` verlangt einen Mediendienst, den PressIA nicht hat): Abspielen, Pause und Artikelwechsel reagieren wieder."
    ),
    "2026-12-16|01:06|Lecture vocale : la carte média du volet n'est plus bloquée par la permission de notifications" to ChangelogTranslation(
    "Sprachwiedergabe: Die Medienkarte im Benachrichtigungsfeld wird nicht mehr durch die Benachrichtigungsberechtigung blockiert",
    "Die Audiowiedergabe eines Artikels zeigte ihre Bedienelemente weder im Benachrichtigungsfeld noch in der Statusleiste, wenn die App die Benachrichtigungsberechtigung nicht hatte (Android 13+): PressIA fragt sie nur für Regelbenachrichtigungen ab, und eine Sperre in der App blockierte die Medienbenachrichtigung, obwohl das System sie davon ausnimmt. Sie wird jetzt ohne diese Bedingung veröffentlicht; das System zeigt sie nur, wenn du die Benachrichtigungen der App nicht abgeschaltet hast."
    ),
    "2026-12-16|00:48|Articles YouTube : vidéo en tête et description mise en forme" to ChangelogTranslation(
    "YouTube-Artikel: Video oben und Beschreibung formatiert",
    "Ein YouTube-Kanal-Feed liefert nur die Beschreibung: Das Video fehlt im HTML und der Artikel öffnete sich ohne es. Es wird jetzt aus dem Link des Eintrags genommen und oben im Artikel angezeigt, ohne Doppelung, wenn der Feed sein Video schon einbettet. Die Beschreibung kommt als reiner Text an und behält jetzt ihre Absätze und Zeilenumbrüche, ihre Trennlinien (____), ihre anklickbaren Web-Adressen und Hashtags (die Hashtag-Seite auf YouTube), und alleinstehende Überschriftzeilen werden zu Zwischentiteln; der Artikeltext bekommt außerdem etwas mehr Luft zwischen zwei Absätzen."
    ),
    "2026-12-15|23:56|Widgets d'écran : articles non lus, compteur et actualisation" to ChangelogTranslation(
    "Startbildschirm-Widgets: ungelesene Artikel, Zähler und Aktualisierung",
    "Zwei PressIA-Widgets für den Startbildschirm und ihre Aktualisierung.\n\n" +
        "- Großes Widget: die neuesten ungelesenen Artikel aus allem, einer Regel, einem Feed oder einem Ordner, oder seit X Stunden (1, 3, 6, 12 oder 24 Std.) in einer scrollbaren Liste; anpassbare Darstellung (Deckkraft, Hintergrundfarbe, Textfarbe, Größe von Titeln und Quellen, Eckenrundung 0 bis 60 dp, Titel auf 1, 2 oder 3 Zeilen, Titel ein- oder ausgeblendet, 1 bis 100 Artikel); freier Titel.\n" +
        "- Kleines Zähler-Widget: die Zahl der ungelesenen Artikel aus allem oder einem Feed / Ordner, mit freiem Titel ein- oder ausgeblendet, einstellbarer Schriftart und Schriftgröße und derselben Darstellung.\n" +
        "- Aktualisierung: die Schaltfläche startet eine echte Hintergrundsynchronisation (WorkManager) und dreht sich bis zu deren Ende; ein gelesener Artikel verschwindet aus dem Widget, und die Widgets aktualisieren sich nach jedem Lesen, Markieren oder Synchronisieren.\n" +
        "- Einrichtung: eine Live-Vorschau und kompakte Regler; die Widget-Konfigurationen wandern im Abschnitt „Optionen“ der Sicherung mit."
    ),
    "2026-12-15|02:28|Audit : sauvegarde chiffrée, pagination du balayage et corrections" to ChangelogTranslation(
    "Audit: verschlüsselte Sicherung, seitenweises Wischen und Korrekturen",
    "Korrekturen aus der vollständigen Prüfung des Repositorys.\n\n" +
        "- Sicherung: Kontenregister und historisches Token werden beim Export entschlüsselt, wenn Tokens enthalten sind, und beim Import wieder verschlüsselt; das Wiederherstellen einer Datei mit Tokens funktioniert und löscht keine lokalen Konten mehr.\n" +
        "- Feedly: Der Webseitenspeicher der Anmeldeseite wird beim Öffnen geleert; ein altes Token verbindet nicht mehr das vorherige Konto.\n" +
        "- Abgelaufene Sitzung: Das Aktualisieren der Warnliste nutzt seine eigene Sperre; eine gleichzeitige Anmeldung verliert nicht mehr die Warnung eines anderen Kontos.\n" +
        "- Artikel: Nur http/https-URLs werden außerhalb der App geöffnet (Links im Text und Schaltfläche „Im Browser öffnen“).\n" +
        "- Abgleich: Ein wartendes „Alles als gelesen markieren“ wird nicht mehr durch das Lese-Delta wieder geöffnet.\n" +
        "- Wischen durch Artikel: Die Nachbarliste wird seitenweise geladen (auf 4 000 IDs begrenzt), statt an jeder Kante alles neu zu laden.\n" +
        "- Der Feedly-Inhaltsrückfall ist begrenzt (Seiten und Stillstand); FreshRSS-, Instapaper- und oEmbed-Antworten werden mit Obergrenze gelesen; der Fingerabdruck der automatischen Sicherung folgt der Lesegrenze; Favoriten beginnen bei einem Bereichswechsel wieder auf der ersten Seite; der Keystore-Schlüssel bleibt im Speicher; die beiden Benachrichtiger teilen Code und tote Importe wurden entfernt.\n" +
        "- Import: Ein nicht-textuelles Token in der Datei wird übersprungen, statt die Wiederherstellung scheitern zu lassen.\n" +
        "- Feedly: Beim Anlegen eines leeren Ordners kommt der Feed in seinen ursprünglichen Ordner zurück, ohne zusätzlich im neuen zu bleiben.\n" +
        "- Instapaper-Passwort und geheime Anwendungsschlüssel werden im Ruhezustand mit dem Keystore verschlüsselt, beim Export mit Tokens entschlüsselt und beim Import wieder verschlüsselt.\n" +
        "- Sprachausgabe: Ein Motorfehler schließt die Benachrichtigung und gibt die Mediensitzung frei.\n" +
        "- Journal: Der Zustand eines Feeds zeigt nicht mehr den Fehler eines anderen Kontos.\n" +
        "- Verlorene Vorschaubilder: Ein fehlgeschlagener erneuter Download wird bei der nächsten Synchronisierung der Sitzung wiederholt.\n" +
        "- Externes Öffnen: Ein Nicht-Web-Link wird nicht mehr als gelesen markiert, ohne etwas zu öffnen; Favoriten setzen ihre Seitennummerierung vor der Abfrage zurück, und tote Importe im Statistikbildschirm wurden entfernt."
    ),
    "2026-12-15|01:33|Notification des nouveaux articles reçus en arrière-plan" to ChangelogTranslation(
    "Benachrichtigung über neue Artikel aus der Hintergrundsynchronisierung",
    "Die stille Hintergrundsynchronisierung kann nun melden, was sie empfangen hat.\n" +
        "\n" +
        "- Neue Einstellung in den Einstellungen neben „Hintergrundsynchronisierung“: „Bei neuen Artikeln benachrichtigen“. Ein Hintergrunddurchlauf mit mindestens einem neuen Artikel postet eine Systembenachrichtigung („Neue Artikel“, mit ihrer Anzahl); ein Tipp öffnet PressIA.\n" +
        "- Standardmäßig aus; Android 13+ fragt beim Aktivieren nach der Berechtigung. Die Benachrichtigung wird nicht gepostet, wenn die Benachrichtigungen der App im System ausgeschaltet sind.\n" +
        "- Die Einstellung folgt Sicherung und Wiederherstellung (`background_sync_notify`) und ändert weder manuelle Durchläufe noch solche bei geöffneter App."
    ),
    "2026-12-15|00:59|Règles par notification, jetons chiffrés, lecture pilotée depuis le volet" to ChangelogTranslation(
    "Regel-Benachrichtigungen, verschlüsselte Tokens, Vorlesen aus dem Benachrichtigungsfeld",
    "Drei Ergänzungen seit 1.58.\n" +
        "\n" +
        "- Regeln haben zwei getrennte Einstellungen: den Hinweis in der App und eine Systembenachrichtigung (auch bei geschlossener App), die per Tipp die Suche der Regel öffnet. Android 13+ fragt beim Aktivieren nach der Berechtigung.\n" +
        "- Die Tokens der Konten werden im Ruhezustand mit dem Android-Keystore verschlüsselt: Eine kopierte Einstellungsdatei enthält kein lesbares Token mehr. Eine Sicherung, die auf einem anderen Gerät wiederhergestellt wird, kann sie nicht entschlüsseln — die Konten müssen neu verbunden werden.\n" +
        "- Das Vorlesen eines Artikels lässt sich aus dem Benachrichtigungsfeld und vom Sperrbildschirm steuern (Wiedergabe / Pause, vorheriger / nächster Artikel), mit dem Titel des Artikels; ein Tipp auf die Benachrichtigung öffnet den gelesenen Artikel wieder. Es läuft auf dem Sperrbildschirm und im Hintergrund weiter, aber ohne Dienst im Vordergrund: Es endet, wenn Android die App schließt."
    ),
    "2026-12-14|01:39|Images : un article lu ne déclenche plus de téléchargement" to ChangelogTranslation(
    "Bilder: Ein gelesener Artikel löst keine Downloads mehr aus",
    "Die Bilder eines bereits gelesenen Artikels wurden nirgends mehr angezeigt, doch die Synchronisierung lud sie weiter im Hintergrund: der Durchlauf probierte endlos Adressen, die niemand brauchte, und gelesene Artikel belegten die Warteschlange vor ungelesenen.\n" +
        "\n" +
        "- Der Bilddurchlauf nimmt nur noch ungelesene Artikel (`imageCached = 0 AND unread = 1`, Folgeseiten inklusive); die Prüfung auf vom Datenträger verschwundene Vorschaubilder folgt derselben Regel.\n" +
        "- Die Bilder eines gelesenen Artikels kommen beim Öffnen, wie zuvor (lokale Datei, falls vorhanden, sonst Netz).\n" +
        "- Wird ein Artikel wieder ungelesen, kehrt er in die Warteschlange zurück; sein Kennzeichen `imageCached` darf bei 0 bleiben, solange er gelesen ist, ohne etwas zu blockieren.\n" +
        "- Keine Migration: der Filter kommt in die Abfragen, der Index auf `imageCached` bleibt gleich."
    ),
    "2026-12-14|01:20|Sélection de texte : les actions passent par le menu du système" to ChangelogTranslation(
    "Textauswahl: die Aktionen wandern ins Systemmenü",
    "Compose 1.12 zeichnet das Auswahlmenü selbst: die App zeichnet jetzt ihr eigenes, das die Einträge des Systems übernimmt und eigene hinzufügt.\n" +
        "\n" +
        "- Das Menü behält die Textbefehle des Systems und die Aktionen anderer Apps (zum Beispiel \"Übersetzen\" von Google Übersetzer) und fügt dann die drei Leseaktionen hinzu: In der App suchen, Im Internet suchen, Übersetzen.\n" +
        "- Diese Aktionen kommen nur an, wenn das Manifest sie deklariert (`<queries>`): Seit Android 11 blendet das System andere Apps aus, und das Menü zeigte keine.\n" +
        "- Der ausgewählte Text wird direkt gelesen, ohne Umweg über die Zwischenablage.\n" +
        "- Die Übersetzung behält die Textstruktur: Titel, Zwischentitel, Aufzählungspunkte und Zitate stehen je auf ihrer eigenen Zeile und sind als solche gekennzeichnet.\n" +
        "- Die eigene Leiste und das experimentelle Compose-Flag, das sie am Leben hielt, entfallen."
    ),
    "2026-12-12|23:53|Sélection d'article : le menu reste après « Tout sélectionner »" to ChangelogTranslation(
    "Artikelauswahl: das Menü bleibt nach „Alles auswählen“ offen",
    "Das Auswahlmenü eines Artikels (langes Drücken) schloss sich, sobald du „Alles auswählen“ angetippt hast: du musstest den Text erneut antippen, um zu kopieren, zu suchen oder zu übersetzen. Es bleibt jetzt offen, über der ganzen Auswahl platziert, damit du direkt eine Aktion anschließen kannst."
    ),
    "2026-12-12|23:25|Interface multilingue : six langues" to ChangelogTranslation(
    "Mehrsprachige Oberfläche: sechs Sprachen",
    "Vollständige Übersetzung der Oberfläche über Android-Ressourcen.\n" +
        "\n" +
        "- Hinzugefügte Sprachen: Englisch, Spanisch, Deutsch, Italienisch und Portugiesisch; Französisch bleibt die Ausgangssprache. Die gesamte Oberfläche läuft über Ressourcen, Synchronisierungsmeldungen und Fehler eingeschlossen.\n" +
        "- Einstellungen → „Sprache“: System oder eine der sechs Sprachen. Ab Android 13 über `LocaleManager` (die Auswahl erscheint auch in den Systemeinstellungen); ältere Versionen über einen Einstellungs-Spiegel, der während der Sitzung aktuell bleibt.\n" +
        "- Datumsangaben, Uhrzeiten, Größen, Dauerangaben und Vorlesestimmen folgen der gewählten Sprache; Journal und die sechs READMEs sind ebenfalls übersetzt."
    ),
    "2026-12-11|01:41|Audit : comptes et « Read later » extraits, quinze corrections" to ChangelogTranslation(
    "Audit: Konten und „Read later“ ausgelagert, fünfzehn Korrekturen",
    "Vollständiges Audit des Repositories, dann Korrekturen.\n" +
        "\n" +
        "Aufteilung:\n" +
        "- `AccountService`: Kontoregister, Tokens, Inoreader-Erneuerung und abgelaufene Sitzungen; seine drei Sperren liegen jetzt dort.\n" +
        "- `ReadLaterService`: „Read later“-Tabelle der Konten, ihr Fingerabdruck und ihre Sperre.\n" +
        "- `PressRepository` greift nicht mehr direkt auf Konten, abgelaufene Sitzungen oder „Read later“-Fingerabdrücke zu; Sicherungsimport und automatische Kopie laufen über die Dienste.\n" +
        "\n" +
        "Korrekturen:\n" +
        "- Bilddurchlauf seitenweise gelesen (`published, id`-Cursor): Die Bibliothek und alle ihre URLs werden nicht mehr im Speicher gehalten.\n" +
        "- „Alles als gelesen markieren“ entscheidet über Favoriten unter der Artikelsperre; das Rückgängigmachen nutzt die `readAt`-Marke, ohne die Liste zu behalten, und Aktualisierungen berühren keine bereits gelesenen Artikel mehr.\n" +
        "- Umbenennen eines zusammengeführten Ordners: Halt beim ersten Ablehnen des Kontos.\n" +
        "- Löschen eines Kontos offline: keine seriellen Netzwerkaufrufe mehr unter der Synchronisierungssperre.\n" +
        "- Gebündelter OPML-Import: keine vollständigen Tabellendurchläufe pro Feed mehr.\n" +
        "- Fingerabdruck der automatischen Kopie vor dem Export berechnet.\n" +
        "- Synchronisationsende gemeinsam für normale Synchronisierung und erste Verbindung.\n" +
        "- Neuheitenzähler ohne Duplikate, Datumsformatierer pro Thread wiederverwendet, toter Code entfernt.\n" +
        "- Instrumentierte Tests: Lebenszyklus eines Kontos (geteilter Feed, Löschung, „Read later“-Rückfall) und Rückgängigmachen einer Massenmarkierung."
    ),
    "2026-12-11|00:11|Journal : encodage de l'entrée 1.50 corrigé" to ChangelogTranslation(
    "Journal: Kodierung des 1.50-Eintrags korrigiert",
    "Die Akzente im Journal-Eintrag 1.50 (Sicherungsimport, Bilder, Auge, Regeln, Bildlaufleiste) waren seit dem Hinzufügen durch das Ersatzzeichen U+FFFD ersetzt: „fusionn?“ statt „fusionné“. Der Text ist mit seinen Akzenten neu geschrieben, und „œil“ ist wiederhergestellt."
    ),
    "2026-12-11|00:00|Découpage interne : la passe images sort du dépôt" to ChangelogTranslation(
    "Interne Aufteilung: Der Bilddurchlauf verlässt das Repository",
    "Fortsetzung der Aufteilung aus 1.51. `PressRepository` geht von etwa 4.020 auf 3.780 Zeilen; die Bildsperre wechselt den Besitzer.\n" +
        "\n" +
        "- `ImagePass` besitzt den Bilddurchlauf und seine Sperre: angegebene Miniaturbilder, Bilder im Text, Coil-Vorladen, Erfassung fehlender Miniaturdateien, Fehler und Bericht. Das Repository behält `syncImagesSafely` als Delegation und die vom Bildschirm gelesenen Eigenschaften `imageFailures` / `imagesInterrupted`.\n" +
        "- Das Markieren „Bilder dieses Artikels vorhanden“ berührt dieselbe Zeile wie `storeArticles`: Es bleibt unter der Artikelsperre, die über eine Callback (`markCached`) bereitgestellt wird. Die Komponente erhält nie `articlesMutex`.\n" +
        "- Das Synchronisierungsjournal und die Netzwerkberechtigung („Bilder offline“, „Nur WLAN“) werden injiziert; „Cache leeren“ setzt die Erfassung über `resetAudit()` auf null.\n" +
        "- Geprüft: 234 Unit-Tests, 41 instrumentierte Tests (darunter die beiden Nebenläufigkeitstests), Debug- und Release-APK."
    ),
    "2026-12-10|21:39|Recherche : l'œil « non-lus » est mémorisé" to ChangelogTranslation(
    "Suche: Das „Ungelesen“-Auge wird gemerkt",
    "Der Filter der Suchansicht ging bei jedem Schließen verloren (er sprang auf „alle Ergebnisse“ zurück). Er lebt jetzt in der Einstellung `search_unread_only`, wie das Auge der Listen: Er übersteht einen Neustart und folgt einer Sicherung."
    ),
    "2026-12-10|09:33|Découpage interne : dossiers, recherche, stats, cache et favicons sortis du dépôt" to ChangelogTranslation(
    "Interne Aufteilung: Ordner, Suche, Statistiken, Cache und Favicons verlassen das Repository",
    "Refactoring ohne Verhaltensänderung: `PressRepository` geht von etwa 5.600 auf 4.190 Zeilen, und die Sperren bleiben bei ihm.\n" +
        "\n" +
        "- Reine Synchronisierungsregeln ausgelagert nach `PressPlanning.kt` (Verlaufsfenster, Sende-Warteschlange, Ordner, Kontingente) und `PressText.kt` (Formate, Statistiken, FTS); `buildDatabase` in `Database.kt`. Keine Sperre verschoben.\n" +
        "- `FolderService`: Ordner (Anlegen beim Konto, Umbenennen, Löschen, Verschieben, Reihenfolge) und Lesen der Abonnements. Erhält das Kontoregister und die Provider-Fabrik, nicht deren Sperren.\n" +
        "- `SearchService` (FTS4-Index und rohes SQL), `StatsService` (Statistiken und Zurücksetzen), `DbMaintenance` (Cache-Messung, `VACUUM`) und `FaviconService` (monatlicher Durchlauf, Vorladen): keine Synchronisierungssperre genommen.\n" +
        "- Die öffentlichen Methoden des Repositories bleiben als einzeilige Delegationen: Oberfläche und instrumentierte Tests ändern sich nicht. `applyRules`, die Artikel (`articlesMutex`), die Synchronisierung und das Kontoregister bleiben im Repository.\n" +
        "- Geprüft: 234 Unit-Tests, 39 instrumentierte Tests auf dem dedizierten Emulator, Debug- und Release-APK.\n" +
        "\n" +
        "Nicht übernommen: Sende-Warteschlange und Bilddurchlauf aufzuteilen, die die Sperren `pushMutex` und `imagesMutex` besitzen; das wird ein eigener Schritt, mit einem Nebenläufigkeitstest."
    ),
    "2026-12-10|00:36|Import de sauvegarde : comptes fusionnés, flux sans propriétaire écartés" to ChangelogTranslation(
    "Sicherungsimport: Konten zusammengeführt, herrenlose Feeds verworfen",
    "Korrekturen aus dem Repository-Audit.\n" +
        "\n" +
        "- Import einer Sicherung mit Tokens: Das Kontoregister wird mit dem des Geräts **zusammengeführt**, statt ersetzt. Ein aus der Sicherung verbundenes Konto wird nicht mehr gelöscht (seine Feeds blieben herrenlos: nie wieder synchronisiert und nicht „trennbar“). Ein Konto-Feed wird nur importiert, wenn sein Konto auf dem Gerät existiert; seine Konto-ID folgt der des Geräts, wenn sich das Token geändert hat (gleicher Benutzer). Tests hinzugefügt.\n" +
        "- Bilddurchlauf: Die Erfassung von Miniaturbildern, deren Datei von der Platte verschwunden ist, erfolgt nicht mehr bei jeder Synchronisierung (zwei `exists()` pro URL über die ganze Bibliothek), sondern einmal pro Start oder nach dem Leeren des Caches.\n" +
        "- Auge „nur ungelesen“: Die Einstellung wird in einer einzigen DataStore-Aktualisierung geschrieben; zwei schnelle Umschaltungen auf zwei Feeds verlieren nicht mehr die Wahl des einen.\n" +
        "- Regeln: Das Löschen von Hervorhebungen steht unter der Artikelsperre, wie ihr Setzen (eine Regel während einer Synchronisierung zu speichern, konnte eine gelöschte Marke wieder setzen). Der Durchlauf ist durch einen Test auf einer echten Datenbank abgedeckt.\n" +
        "- Bildlaufleiste: eine einzige Implementierung (Artikel, Listen, Journal); die des Journals, die noch die alte Berechnung nach Elementanzahl nutzte, zählt jetzt Pixel wie die anderen.\n" +
        "- Vorlesen: fünf nie aufgerufene Zugriffsmethoden entfernt. Öffnen eines Artikels: eine einzige Abfrage für den Feed-Namen (vorher zwei). „Cache leeren“ leert den Bildcache nicht mehr zweimal."
    ),
    "2026-12-09|23:48|Read later : plus de marques perdues, « Tout marquer lu » plus annulé, flux locaux allégés" to ChangelogTranslation(
    "Read later: keine verlorenen Markierungen mehr, „Alles als gelesen“ nicht mehr rückgängig, schlankere lokale Feeds",
    "Prüfung der Audit-Punkte, dann Korrektur der Punkte, die zutrafen.\n" +
        "\n" +
        "- „Read later“: Der Fingerabdruck der Tabelle wird **vor** dem Löschen der lokalen Markierungen geleert. Ein Prozessabbruch dazwischen ließ Artikel unmarkiert und den Fingerabdruck unverändert, sodass sie nie neu importiert wurden — die Liste blieb bis zur kleinsten serverseitigen Änderung leer.\n" +
        "- Abgleich: Ein noch in der Warteschlange stehendes „Alles als gelesen“ öffnet nicht mehr das Wiederöffnen der davon erfassten Artikel. Der Server hat es noch nicht gesehen und meldet sie als ungelesen: Ihr Wiederöffnen machte die Nutzeraktion rückgängig, wenn das Senden fehlschlug (429, Abbruch, 5xx). Test erweitert.\n" +
        "- Lokale Feeds: Das XML-Dokument wird nicht mehr zweimal geparst (Artikel, dann Titel), und die regulären Ausdrücke (Beitragsbild, Bildendung, Charset, erstes Bild eines Konto-Beitrags) werden einmal statt pro Artikel kompiliert.\n" +
        "- Lokale Feeds: Zwei verschiedene Beiträge mit demselben `hashCode` überschreiben sich beim Speichern nicht mehr (der zweite erhält ein Suffix); ein tatsächlich wiederholter Beitrag behält dieselbe ID.\n" +
        "- X-Konten: Satzzeichen nach einer URL („./page). “) bleibt im Text, statt zu verschwinden. Test hinzugefügt.\n" +
        "- Sicherung: `expired_accounts` aus den Optionen entfernt — es wurde beim Export wie beim Import immer herausgefiltert, also nie geschrieben.\n" +
        "\n" +
        "Nach der Prüfung nicht übernommen: die doppelte URL-Kodierung zwischen OAuth und Instapaper (eines kodiert das Leerzeichen als `%20`, das andere als `+`, für einen Formularkörper) und das nicht verbrauchte „unread“ in `undoneReadRows` (die Warteschlange wird zwischen zwei Seiten geleert, der Endzustand bleibt korrekt)."
    ),
    "2026-12-09|17:24|Images AVIF : proxy refusé, repli sur l'origine et décodage" to ChangelogTranslation(
    "AVIF-Bilder: Proxy abgelehnt, Rückgriff auf den Ursprung und Dekodierung",
    "FrAndroid liefert seine AVIF-Bilder über einen Größenänderungs-Proxy, der sie ablehnt (HTTP 400): Das Miniaturbild wurde bei jeder Synchronisierung erneut angefordert und blieb aus.\n" +
        "\n" +
        "- Ein vom Proxy abgelehntes AVIF (4xx) wird erneut von seinem Ursprung angefordert, ohne die Größenänderungsanfrage (`avifOriginUrl`, `avifOriginInterceptor`, angewendet auf den Miniaturdurchlauf wie auf den Cache der Textbilder).\n" +
        "- Dekodierung mit `ImageDecoder` (Android 12+) in der angezeigten Größe, für das Miniaturbild wie für die Textbilder (Coil-Decoder): `BitmapFactory` liefert die Abmessungen eines großen AVIF, verweigert aber die Dekodierung, subsampled wie ganz.\n" +
        "- Vor Android 12 kennt das System das Format nicht: Die Detailansicht der nicht geladenen Bilder sagt „AVIF nicht unterstützt“.\n" +
        "- Grenze: Der AV1-Decoder des Emulators lehnt Frames mit mehr als 4.000 px Breite ab (5000×3713 geprüft); das Bild bleibt ungeladen.\n" +
        "- Tests: Erkennung eines AVIF, Ursprungsadresse eines AVIF hinter einem Proxy (und die Fälle, in denen nichts erneut zu versuchen ist).\n" +
        "\n" +
        "Auf dem Emulator geprüft: keine „HTTP 400“-Zeilen mehr für AVIFs, ein 640 KB großes AVIF-Miniaturbild nach Löschen der lokalen Datei neu dekodiert, und das 5000×3713-Bild weiterhin vom Systemdecoder abgelehnt."
    ),
    "2026-12-09||Recherche : estompage immédiat des articles lus, bandeau des règles vers la recherche" to ChangelogTranslation(
    "Suche: gelesene Artikel sofort abgeblendet, Regelbanner führt zur Suche",
    "Zwei Verzögerungen der Gelesen/Ungelesen-Anzeige, in den Suchergebnissen und beim Öffnen eines Artikels.\n" +
        "\n" +
        "- Langdruck-Menü „die neuesten / ältesten als gelesen markieren“: Die Aktion ging hinaus, aber die Zeilen der Suchergebnisse blieben fett. Dieser Bildschirm zeigt eine Momentaufnahme der Ergebnisse, die dem Hauptstrom nicht folgt; er wird jetzt an Ort und Stelle aktualisiert, noch vor dem Senden an das Konto (das es um mehrere Sekunden verzögert hätte), und neu gelesen, wenn das Auge nur Ungelesenes zeigt.\n" +
        "- Das Öffnen eines Artikels markiert ihn **sofort** als gelesen, vor der Analyse seines HTML: Das Schreiben wartete auf die Dekodierung der Seite (bis zu 300 KB) und zwei Abfragen, sodass die Zeile beim schnellen Zurückkehren zur Liste noch eine Sekunde fett blieb, bevor sie abblendete.\n" +
        "- Banner „Regel „X“: n neue Artikel“: „Ansehen“ öffnet jetzt die **Suche der Regel** (ihre Abfrage, ihren Bereich, die Option „Text einschließen“) statt der Regelseite. Jede Regel hat **ihr eigenes Banner**: „Ansehen“ und das Kreuz schließen nur dieses, die anderen bleiben; das Banner wird nicht mehr von einer Synchronisierung ohne Neuheit gelöscht, die es manchmal entfernte, bevor man es gesehen hatte (und der Text sagt nicht mehr „Neulinge“). Es erscheint nur auf Inhaltslisten — Startseite, Ordner, Feed, „Alle Artikel“ —, nie über einem Artikel oder einem Hilfsbildschirm, und es geht **hinter das Menü**, wenn die Schublade offen ist (es zeigte sich darüber, Schaltflächen eingeschlossen).\n" +
        "- Regelbanner: **dreieinhalb** auf dem Bildschirm, das vierte halb abgeschnitten, was weitere anzeigt — der Rest beim Scrollen (sechs benachrichtigende Regeln nahmen ein Drittel der Liste ein); sie blenden mit der Seite ein, wenn man zu einer Liste zurückkehrt, statt vor ihr zu erscheinen. Das Schließen eines Banners lässt den Druckeffekt eines anderen nicht mehr aufleuchten (Compose verwendete den Platz des entfernten Banners für seinen Nachbarn wieder).\n" +
        "- Regelseite: eine Karte pro Regel um ein Viertel gekürzt — der Schalter trägt allein den aktiven Zustand (der Hinweis „Aktiv“ wiederholte ihn), Kriterien und Aktionen passen auf eine Zeile und die Schaltflächen sind niedriger.\n" +
        "- Bildlaufleiste: Auf einer Seite, deren Elemente alle auf dem Bildschirm beginnen, selbst das letzte abgeschnitten, zeigte sie sich nie (sieben Regelkarten hielten sich alle für sichtbar). Ihre Länge zählt jetzt Pixel, nicht Elementanzahl — die Regelseite, die Abonnements und das Journal profitieren.\n" +
        "- Neue Regel: Das Feld „Name“ öffnet sich mit dem bereits geschriebenen Suchtext statt leer („nvidia“, „RTX“… das ist fast immer, was man dort einträgt)."
    ),
    "2026-12-09||Dépendances à jour et ressources élaguées à l'emballage" to ChangelogTranslation(
    "Abhängigkeiten aktuell und Ressourcen beim Verpacken gekürzt",
    "Keine Änderung auf dem Bildschirm: Die Bausteine unter der App folgen ihrer aktuellen Version, und die Release-APK behält nur noch die tatsächlich verwendeten Ressourcen (Lint: NotShrinkingResources).\n" +
        "\n" +
        "- AndroidX: core 1.19, lifecycle 2.11, activity 1.13, navigation 2.10, browser 1.10, DataStore 1.3, WorkManager 2.12 (Tests: junit-ext 1.3, runner 1.7).\n" +
        "- Netzwerk: Retrofit 3, OkHttp 5, kotlinx-serialization 1.13, coroutines 1.11. Konten, Synchronisierung, Bilder und „Read later“-Tabellen in Release geprüft.\n" +
        "- Jsoup 1.24: Die Readability-Extraktion gruppierte Absätze mit `+=` auf einer Knotenliste, eine Form, die die neue Version anders typisiert; der Knoten wird ausdrücklich hinzugefügt, Verhalten unverändert."
    ),
    "2026-12-08||Désabonnement : un compte injoignable n'est plus pris pour un abonné" to ChangelogTranslation(
    "Abmelden: Ein nicht erreichbares Konto gilt nicht mehr als Abonnent",
    "Das Löschen eines Feeds blieb wirkungslos, wenn ein Konto während des Vorgangs nicht antwortete (abgelaufene Sitzung, erreichtes Kontingent, laufende Synchronisierung): PressIA nahm dieses Schweigen für „dieses Konto folgt dem Feed“.\n" +
        "\n" +
        "- Der Feed galt dann als „von mehreren Konten gefolgt“, mit einem Phantomkonto im Auswahlfenster. Das Entfernen ging an ein Konto, das ihn nicht abonniert hatte; seine Ablehnung hob alles auf, einschließlich der Löschung auf dem Gerät, und der Feed blieb sichtbar.\n" +
        "- Jetzt werden nur die Konten behalten, die **bestätigt** haben, den Feed zu folgen. Das Konto, dem die lokale Zeile gehört, wird weiter versucht, wenn eine Prüfung fehlschlug, um nicht zu vergessen, ihn dort zu entfernen: Ein Feed, dem es wirklich folgt, kommt also bei der nächsten Synchronisierung nicht zurück.\n" +
        "- Die Meldung spricht nicht mehr von einem nicht abfragbaren Konto als Abonnent: Eine Ablehnung wird jetzt für das Konto benannt, das tatsächlich abgelehnt hat."
    ),
    "2026-12-09|00:48|Écouter l'article : lecture vocale, pause et vitesse" to ChangelogTranslation(
    "Artikel anhören: Vorlesen, Pause und Geschwindigkeit",
    "**Sobald die Option aktiviert ist**, startet eine Kopfhörer-Schaltfläche unten rechts in der Artikelansicht das Vorlesen mit der Sprachsynthese des Systems (die auf dem Gerät installierte TTS-Engine) — nichts wird über das Netz gesendet.\n" +
        "\n" +
        "- Titel, Absätze und Tabelleninhalte werden gelesen; Bilder und Videos bleiben stumm. Der Text wird an Satzenden geteilt, sodass kein Wort zerschnitten wird.\n" +
        "- Die Steuerleiste bietet Wiedergabe/Pause, die **Wahl der Geschwindigkeit** in einer Liste (Stufen von 0,5× bis 2×, gemerkt) und Stopp. Am Ende des Artikels bleibt die Leiste offen und das Symbol wird „erneut lesen“ (das Vorlesen schließt sich nicht mehr selbst). Pause stoppt die Engine und setzt am Anfang des aktuellen Abschnitts (einige Sätze) fort: Das ist Androids Grenze, die keine echte Pause anbietet.\n" +
        "- **Die Stimme wird gewählt** in Einstellungen → In einem Artikel → „Vorlesestimme“: angezeigte Engine, Filter nach Sprache, installierte Stimmen nach Qualität sortiert mit ihrem Start, ihrem Modus (offline oder Netz), ihrem Sprachcode und ihrer Kennung sowie eine **anhörbare Probe** für jede (mit eingestellter Geschwindigkeit und Tonhöhe). „Automatisch“, an erster Stelle und hervorgehoben, **zeigt die Stimme, die die Engine bestimmen wird** (Qualität, Modus, Kennung) und warum: Es ist ihre Standardwahl für die Gerätesprache, die PressIA nicht ersetzt.\n" +
        "- Die **Tonhöhe der Stimme** wird ebenfalls in den Einstellungen geregelt (0,8 bis 1,2, standardmäßig 1,0) und gilt für alle Artikel.\n" +
        "- **Das Verlassen des Artikels schneidet den Ton sofort ab**, die Sitzung bleibt aber offen: Ein anderer Artikel startet das Vorlesen dort neu.\n" +
        "- Die Einstellung „**Nächsten Artikel (älter) anschließen**“, standardmäßig aus, kündigt „Nächster Artikel“ an und wechselt am Ende des Vorlesens zum nächsten der Liste, bis zum letzten.\n" +
        "- Die Sprache ist die des Geräts; ohne Synthese-Engine (oder ohne Stimme für diese Sprache) sagt eine Meldung das.\n" +
        "- Die Option ist **standardmäßig aus** (Einstellungen → In einem Artikel → „Artikel anhören (Sprachsynthese)“): ohne sie zeigt die Artikelansicht keine Kopfhörer-Schaltfläche."
    ),
    "2026-12-07|17:19|Journal : le gras et le code des messages de commit sont rendus" to ChangelogTranslation(
    "Journal: Fett und Code aus Commit-Nachrichten werden dargestellt",
    "Die Journal-Details übernehmen die Commit-Nachrichten, die in Markdown geschrieben sind: Die Marker blieben rund um „404“ und „api.fxtwitter.com“ sichtbar. Fett (zwischen doppelten Sternchen) erscheint jetzt fett und Code (zwischen Backticks) in einer Festbreitenschrift; ein nicht geschlossener Marker bleibt im Klartext. Die Suche hebt den Begriff weiterhin im bereinigten Text hervor."
    ),
    "2026-12-07|16:39|Informations du flux : adresses, provenance et état de synchronisation" to ChangelogTranslation(
    "Feed-Informationen: Adressen, Herkunft und Synchronisierungsstatus",
    "Das Menü „⋮“ eines Feeds heißt nicht mehr „Synchronisierungsstatus“, sondern „Feed-Informationen“: Das Fenster zeigt über dem Status (letzter Erfolg, letzter Fehler und seine Ursache) den Feed-Titel, die Adresse seiner Website, die Adresse seines Feeds und seine Herkunft — „Lokaler Feed“ oder das Aggregator-Konto. Beide Adressen sind Links: Sie öffnen im Browser. Das Langdruck-Menü eines Artikels führt ebenfalls zu diesen Informationen (aus „Alle Artikel“ wie aus den anderen Listen), und das eines Feeds von der Startseite."
    ),
    "2026-12-07|16:02|Compte X : deux nouvelles tentatives à l'ajout, puis une seule par passe" to ChangelogTranslation(
    "X-Konto: zwei neue Versuche beim Hinzufügen, danach nur einer pro Durchlauf",
    "Der Relay `api.fxtwitter.com` liefert manchmal **404**, obwohl das Konto existiert (sein eigener Abruf bei X scheitert zeitweise: 4 von 10 Malen gemessen). PressIA nahm diese 404 als endgültig und meldete „X-Konto nicht gefunden“, ohne etwas erneut zu versuchen — ein so hinzugefügter Feed blieb leer.\n" +
        "\n" +
        "**Beim Hinzufügen eines X-Feeds** versucht das Lesen jetzt zweimal erneut, im Abstand von 1,5 s. Antwortet der Relay nach den drei Versuchen weiterhin mit 404, sagt die Meldung es: „X-Konto @… nach 3 Versuchen nicht gefunden (Konto existiert nicht oder X-Relay gestört)“ — statt glauben zu lassen, die Adresse sei falsch.\n" +
        "\n" +
        "Die folgenden Synchronisierungen versuchen es dagegen nur **einmal**: Zusätzliche Versuche dürfen die Relay-Anfragen nicht bei jedem Durchlauf vervielfachen. Die anderen Codes behalten ihre Bedeutung (429: zu viele Anfragen; 5xx: Relay-Fehler)."
    ),
    "2026-12-07|17:00|Sauvegarde : le fichier est lu avant le choix, et un import ne détruit plus rien" to ChangelogTranslation(
    "Sicherung: Die Datei wird vor der Auswahl gelesen, und ein Import zerstört nichts mehr",
    "**Wiederherstellen** öffnet die Datei, bevor gefragt wird, was wiederhergestellt werden soll: Das Fenster zeigt keine Standardliste mehr, sondern die tatsächlich in der Datei vorhandenen Bereiche („Optionen“, „Statistiken“, „Konten und Feeds“, „Favoriten und Gelesenes“, „Regeln“), mit Version und Datum, und sagt, ob die Anmeldetokens enthalten sind oder nicht — das Kontrollkästchen „Tokens einschließen“ des Imports, das nichts tat, verschwindet. Eine neuere, abgeschnittene oder nicht von PressIA stammende Datei wird vor jedem Schreiben abgelehnt.\n" +
        "\n" +
        "Ein Import leert das Synchronisierungsjournal nicht mehr (es wird weder exportiert noch wiederhergestellt), und der Kontospiegel (`provider`) wird nur mit den Tokens wiederhergestellt: Eine Datei von einem Gerät ohne Konto kann das Modell nicht mehr glauben lassen, es sei auf lokales RSS umgestiegen, und die Sende-Warteschlange leeren. Lesestände aus einer Datei ohne Artikel-ID werden verworfen, der Bericht zählt nur angewendete oder eingereihte Zustände, und ein unterbrochener Import sagt es („einige Bereiche wurden möglicherweise angewendet“).\n" +
        "\n" +
        "**Export**: abschneidendes Schreiben (`wt` — eine kürzere Datei lässt das Ende der alten nicht mehr stehen) und unter der Synchronisierungssperre (die Datei mischt nicht mehr zwei Zustände). Die automatische Kopie setzt ihre Marke nach einer erfolgreichen Google-Wiederherstellung: Eine danach geleerte Bibliothek ersteht beim nächsten Start nicht wieder."
    ),
    "2026-12-07|01:14|Ajout d'un flux depuis l'URL d'un site, et « Rechercher dans l'application » réparé" to ChangelogTranslation(
    "Feed aus einer Website-URL hinzufügen, und „In der App suchen“ repariert",
    "**Feed hinzufügen.** Das Einfügen der Adresse einer Website (statt ihres Feeds) sucht jetzt die von der Seite angekündigten Feeds, statt „kein RSS-Feed“ zu antworten.\n" +
        "\n" +
        "- Die Erkennung liest die Standardangaben im `<head>` (`<link rel=\"alternate\" type=\"application/rss+xml\">`, Atom und JSON Feed); relative Adressen werden gegen die Seite (und ihre endgültige Adresse nach Weiterleitungen) aufgelöst, Duplikate verworfen.\n" +
        "- Kündigt die Seite **mehrere** Feeds an (Artikel, Kommentare, Podcast…), werden sie zum Ankreuzen angeboten, alle von Anfang an angekreuzt: Man fügt den gewünschten hinzu oder mehrere auf einmal.\n" +
        "- Ein bereits gültiger Feed wird direkt hinzugefügt (keine Wahl zu treffen), und eine Seite ohne Feed sagt es klar, statt ein leeres Hinzufügen zu melden.\n" +
        "- Die Erkennung gilt nur für **lokale Feeds**: Feedly, Inoreader und FreshRSS lösen die Adresse einer Website selbst auf.\n" +
        "- Keine üblichen Pfade probiert (`/feed`, `/rss.xml`…): Jeder Versuch ist eine weitere Anfrage an eine Website, die vielleicht gar keinen Feed hat.\n" +
        "\n" +
        "**In der App suchen.** Die Vorbereitung der Suchansicht (`prepareSearch`, Öffnen aus einem Menü) leert seit 1.44 die vorherige Abfrage. Die Aktion des Auswahlmenüs schrieb den gewählten Text jedoch **vor** diesem Aufruf: Er wurde gelöscht, und `runSearch` brach ab, ohne etwas zu starten — Suchansicht offen, Feld leer, keine Ergebnisse.\n" +
        "\n" +
        "Der Auswahltext wird jetzt nach der Vorbereitung des Bereichs geschrieben, dann startet die Suche. Instrumentierter Test: Langdruck auf den Text, „In der App suchen“, die Ergebniszeile erscheint und das Feld enthält tatsächlich die Auswahl."
    ),
    "2026-12-07|00:47|Audit : « tout marquer lu » n'était plus perdu, une synchro annulée ne se croit plus à jour" to ChangelogTranslation(
    "Audit: „Alles als gelesen“ geht nicht mehr verloren, eine abgebrochene Synchronisierung hält sich nicht mehr für aktuell",
    "Ein vollständiges Code-Audit fand etwa zwanzig Mängel, die hier behoben sind.\n" +
        "\n" +
        "- „Alles als gelesen markieren“ (Ansicht „Alle Artikel“) geht jetzt als **eine Zeile pro Konto** hinaus: Ein Konto mit abgelaufener Sitzung behält seine Zeile in der Warteschlange bis zur erneuten Anmeldung. Vorher wurde die einzige Zeile entfernt, sobald ein Konto geantwortet hatte — das abgelaufene Konto erfuhr nie von der Markierung, und der Abgleich öffnete bei der erneuten Anmeldung alle Artikel wieder, die der Nutzer gerade als gelesen markiert hatte.\n" +
        "- Eine **abgebrochene** Synchronisierung (Abmeldung, Kontowechsel) setzt ihre Pipeline nicht mehr fort: Sie erklärt sich nicht mehr für „aktuell“, und der nächste Durchlauf wird nicht mehr übersprungen.\n" +
        "- Lokale Feeds werden **Charge für Charge** empfangen: Ein Park lokaler Feeds lieferte nicht mehr Zehntausende Artikel auf einmal (bis hin zu OutOfMemoryError). Das Feed-Protokoll wird nicht mehr von einem überlappenden Durchlauf überschrieben.\n" +
        "- Ungelesen-Aufzählungen sind **begrenzt** (Seiten und IDs): Ein zyklischer Server lässt „Alles als gelesen“ nicht mehr endlos schleifen.\n" +
        "- Das „Read later“ eines Dienstes wird auf **allen** seinen Artikeln gelöscht: Ein von zwei Diensten gefolgter Feed behielt die Marke des Dienstes, der sie entfernt hatte.\n" +
        "- Das Miniaturbild einer Liste wird nicht mehr bei jeder Neuzusammensetzung von der Platte gesucht (es geschah dreimal pro Zeile, im UI-Thread).\n" +
        "- Die Verbindung zu einem FreshRSS-Server **über HTTP** verlangt eine Bestätigung: Passwort und Token laufen dort im Klartext.\n" +
        "- Das Synchronisierungsjournal wird nicht mehr exportiert (es behauptete „nie exportiert“, ging aber in die Sicherungsdatei).\n" +
        "- **Barrierefreiheit**: Miniaturbilder und Artikelbilder, die die Vollbildansicht öffnen, werden angesagt („Artikelbild“, „Bild im Vollbild“), statt stumm zu bleiben.\n" +
        "- **Inoreader**: Ein Feed, dessen Adresse `?` oder `#` trägt (Google News, WordPress `?feed=…`), kam abgeschnitten beim Server an und brachte nie seine Artikel; beide Zeichen werden jetzt im Pfad maskiert.\n" +
        "- **Feed-Daten**: Atom (WordPress) schreibt `updated` vor `published`; maßgeblich ist die Veröffentlichung, unabhängig von der Reihenfolge. Ein Datum außerhalb des Kalenders bleibt unbekannt, statt zu verrutschen (2026-13-01 → 2027).\n" +
        "- **Artikel-Wischen**: Die Liste des Ausgangsbildschirms (Favoriten, Suche, Duplikate) lebt mit dem Navigationseintrag — sie übersteht einen Umweg und dient nicht mehr dem nächsten anderswo geöffneten Artikel.\n" +
        "- **Read later**: Das Löschen eines Dienstes nutzt den Favoritenindex (es durchsuchte die ganze Tabelle, HTML eingeschlossen); Massenmarkierung und als `IN (…)` gesendete Listen werden gestückelt, und die Abfragen eines Ordners laufen über eine Unterabfrage (keine Grenze bei etwa 1.000 Feeds mehr).\n" +
        "- **Regeln** setzen ihre Favoriten in einem Stapel (ein Schreiben pro Paket, ein Senden) statt eines Hin und Her pro Artikel.\n" +
        "- Ein **gelöschter Artikel**, während man anderswo war, führt zurück zur Liste, statt einen leeren Bildschirm zu lassen; das Kennzeichen „Finger auf dem Player“ wird zurückgesetzt, wenn der Artikeltext ersetzt wird.\n" +
        "- Die aus einem Menü geöffneten „Suche“-Klammern brechen die laufende Suche ab; die Zahl der per OPML importierten Ordner zählt wiederverwendete Ordner nicht mehr.\n" +
        "- Verschiedenes: OAuth-Antworten geschlossen und **mit Obergrenze gelesen**, OAuth-Sicherheitszustand je Dienst, Autoritätsgrenze bei der OAuth-Rückkehr, OAuth-Link nach einem Prozessende nicht erneut abgespielt, begrenzter ID-Cache, vollständige HTML-Maskierung, stabile Schlüssel in den Journal- und Duplikatlisten, HTTP-Status vor dem Lesen des Körpers geprüft, Suche behält keine veraltete Abfrage mehr, Auge und Suche kommen sich nicht mehr in die Quere, ein gelöschtes Konto sendet seine ausstehenden Aktionen nicht mehr an das Zwillingskonto, keine Feed-Adressen in Systemprotokollen."
    ),
    "2026-12-06|01:33|Favicons : une passe par mois, plus de reprise quotidienne" to ChangelogTranslation(
    "Favicons: ein Durchlauf pro Monat, kein täglicher Neustart mehr",
    "Ein im Cache fehlendes Symbol startet nicht mehr jeden Tag einen Favicon-Durchlauf (eine Website, die nie eines liefert, startete ihn endlos neu, sichtbar am Ende jeder Synchronisierung): Der Durchlauf findet nur beim ersten Gebrauch, beim Eintreffen eines Feeds, nach dem Leeren des Caches, einmal im Monat oder über „Favicons aktualisieren“ statt. Fehlende Symbole laden sich beim Anzeigen der Listen selbst nach."
    ),
    "2026-12-06|00:40|Comptes X/Twitter : suivre un compte comme un flux local" to ChangelogTranslation(
    "X/Twitter-Konten: einem Konto wie einem lokalen Feed folgen",
    "Eine Adresse x.com/<Konto> (oder twitter.com) wird wie jeder lokale Feed hinzugefügt und ihre neuesten Beiträge werden zu Artikeln: Text, klickbare Links, Fotos und Videovorschaubild, Autor, Datum und Link zum Beitrag. X bietet keinen RSS-Feed mehr an und seine API verlangt ein bezahltes Token: Das Lesen läuft über den öffentlichen Relay api.fxtwitter.com, ohne Konto oder Schlüssel. Pro Synchronisierung wird eine einzige Seite gelesen (~20 Beiträge), und ein unbekanntes Konto oder ein Anfragenlimit wird klar gemeldet."
    ),
    "2026-12-05|23:49|Sauvegarde : les règles de recherche ont leur section" to ChangelogTranslation(
    "Sicherung: Suchregeln haben ihren eigenen Bereich",
    "Der Bildschirm Sicherung/Wiederherstellung bietet „Automatische Suchregeln“ als eigenen Bereich, beim Export wie beim Import. Die Optionen tragen sie nicht mehr (das Abwählen von „Regeln“ lässt sie also beiseite), eine ältere Datei, die sie bei den Einstellungen ablegte, bleibt lesbar, und der Import führt nach Kennung zusammen: Seit der Sicherung erstellte Regeln gehen nicht verloren. Die automatische Kopie des Telefons (Google-Sicherung) enthält sie ebenfalls."
    ),
    "2026-12-05|23:50|Article : le balayage au bout du flux s'annonce comme un retour" to ChangelogTranslation(
    "Artikel: Wischen über das Ende des Feeds wird als Rückkehr gemeldet",
    "Beim letzten Artikel einer Liste folgt das Wischen zum ältesten (oder vom ersten zum neuesten) jetzt dem Finger wie ein echter Artikelwechsel und zeigt das Listensymbol, statt regungslos zu bleiben und nichts anzukündigen. Das Loslassen führt wie bisher zurück zur Liste; die Meldung, dass es keinen weiteren Artikel gibt, bleibt erhalten. Dasselbe für das Auf- und Abwischen am Rand des Artikels."
    ),
    "2026-12-05|00:55|Licence AGPL-3.0, en-têtes SPDX et écran des composants" to ChangelogTranslation(
    "AGPL-3.0-Lizenz, SPDX-Köpfe und Komponentenbildschirm",
    "PressIA erklärt seine Lizenz: GNU AGPL-3.0 „only“ (AGPL-3.0-only), am Kopf jeder Quelldatei mit Name und Adresse des Autors, im README und unter der Versionsnummer im Bildschirm „Über“ („Verteilt unter GNU AGPL-3.0“). Ein Thema „Lizenzen und Quellcode“ listet die eingebundenen Bibliotheken und ihre Lizenz (Apache-2.0, MIT). CONTRIBUTING.md beschreibt die von Beiträgen verlangte DCO-Unterzeichnung, die für die Doppellizenz AGPL / kommerziell nötig ist."
    ),
    "2026-12-05|00:20|Règles de recherche automatique" to ChangelogTranslation(
    "Automatische Suchregeln",
    "Neue Seite „Regeln“ (Menü): Eine Regel übernimmt eine Suche (Schlagwörter, Bereich, nur Titel oder Titel + Text) unter einem Namen. Aus der Suchansicht speichert sie die Schaltfläche „Regel“; der Dialog wählt die automatischen Aktionen — gefundene Artikel als gelesen markieren, zu Favoriten hinzufügen, hervorheben — und eine Benachrichtigung neuer Artikel in einem Banner. Aktive Regeln werden nach jeder Synchronisierung angewendet; „Suchen“ startet die Suche einer Regel erneut und „Bearbeiten“ öffnet sie vorkonfiguriert. Die Seite erlaubt das Löschen einer Regel und ihr Ein- oder Ausschalten. Hervorgehobene Artikel tragen in allen Listen einen farbigen Hintergrund. Die Suche „nur Titel“ ist korrigiert (der FTS-Index ließ sie den Volltext abdecken), und die Ergebnisliste nimmt die volle Breite ein, mit der Bildlaufleiste am Rand wie bei „Alle Artikel“."
    ),
    "2026-12-04|23:21|Journal : onglet Synchronisation (48 h) et état d'un flux" to ChangelogTranslation(
    "Journal: Registerkarte Synchronisierung (48 h) und Status eines Feeds",
    "Die Journal-Seite (über die Versionsnummer geöffnet) hat zwei Registerkarten: „Änderungen“ (das frühere Änderungsjournal) und „Synchronisierung“ (die letzten 48 Stunden: erfolgreiche Durchläufe, Konto- und lokale Feed-Fehler mit ihrer Ursache, nicht geladene Bilder mit ihrer Ursache und ihrer mit einer Geste kopierbaren Adresse, endgültige Ablehnungen der Warteschlange mit dem Warum). Die Registerkarte hat ein Suchfeld, auswählbaren Text und eine Bildlaufleiste; das Menü „⋮“ eines Feeds trägt „Synchronisierungsstatus“: letzter Erfolg, letzter Fehler, seine Art und seine Ursache. Der Link „Journal“ im Menü verschwindet."
    ),
    "2026-12-04|23:21|Barres du haut : menu « ⋮ »" to ChangelogTranslation(
    "Obere Leisten: Menü „⋮“",
    "Auf der Startseite und bei „Alle Artikel“ wandern „Aktualisieren“, „Feed hinzufügen“ und „Neuer Ordner“ in ein Menü „⋮“; die Seite eines Ordners oder Feeds hat nur „Aktualisieren“. Das Gelesen/Ungelesen-Auge und die Massenmarkierung bleiben Symbole."
    ),
    "2026-12-04|23:21|Favicons : une icône déclarée en SVG ne laisse plus l'avatar vide" to ChangelogTranslation(
    "Favicons: Ein als SVG angegebenes Symbol lässt den Avatar nicht mehr leer",
    "Dealabs (und andere Websites) geben ihr Symbol zuerst als SVG an. AndroidSVG stellt die modernen CSS-Farben, die es verwendet (`color(display-p3 …)`), schlecht dar, und das Bild kam transparent heraus: Der Feed-Avatar blieb leer. Die Auswahl bevorzugt jetzt ein Bitmap-Format (PNG, WebP, JPEG, GIF — `apple-touch-icon` eingeschlossen) vor SVG, dann das angegebene Symbol und die größte Größe. Das von Feedly für Dealabs gelieferte Symbol antwortet mit 404: Jetzt wird das Favicon der Website verwendet."
    ),
    "2026-12-04|13:33|Audit 5 : sauvegarde restaurée, synchro, dossiers et recherche" to ChangelogTranslation(
    "Audit 5: Sicherung wiederhergestellt, Synchronisierung, Ordner und Suche",
    "- Automatische Kopie: Sie überschreibt die eben wiederhergestellte Google-Sicherung nicht mehr, bevor die Wiederherstellung sie gelesen hat (leere Datenbank und fehlende Marke verhindern es) — lokale Feeds, Favoriten und lokale Gelesen-Stände können beim ersten Wechsel in den Hintergrund nicht mehr verschwinden.\n" +
        "\n" +
        "- Vollständiger Artikel: Die Readability-Extraktion und ihre Rückkehr zum RSS-Auszug laufen unter der Artikelsperre; eine gleichzeitige Synchronisierung überschreibt sie nicht mehr.\n" +
        "\n" +
        "- Gelesen/Ungelesen-Abgleich: Seine Schreibvorgänge nehmen dieselbe Sperre, damit ein paralleles Bereitstellen die eben geschlossenen Artikel nicht wieder öffnet.\n" +
        "\n" +
        "- Löschen eines Ordners: Alle Kontoaufrufe gehen vor jedem lokalen Schreiben hinaus (kein halb gelöschter Ordner mehr, wenn der zweite ablehnte), und ein zusammengeführter Ordner aus lokal + Konto lässt sich endlich löschen.\n" +
        "\n" +
        "- Artikel: In einem <div> neben einem Bild platzierter Text geht nicht mehr verloren.\n" +
        "\n" +
        "- Favicons: Quelle „direkt“ standardmäßig (nur gefolgte Websites werden kontaktiert); der Google-Aggregator wird eine ausdrückliche Wahl, mit einer Meldung unter der Option.\n" +
        "\n" +
        "- Stern: Bei zwei Konten desselben Dienstes geht das Entfernen eines „Read later“ an das Konto, dem der Feed gehört, statt an das erste des Dienstes, und das Symbol der Artikelansicht bleibt nach dem Entfernen nicht mehr an.\n" +
        "\n" +
        "- Lokale Feeds: Der Text wird nicht mehr doppelt gespeichert (summary und content); das Miniaturverzeichnis wird einmal pro Synchronisierung aufgelistet.\n" +
        "\n" +
        "- Suche: Eine zu kurze Eingabe oder das Kreuz leeren die alten Ergebnisse, und eine laufende Suche wird beim Wechsel von Bereich oder Filter abgebrochen.\n" +
        "\n" +
        "- Leistung: Das Öffnen eines Artikels liest nur noch die Ungelesen-Zähler neu (zwei Abfragen statt acht), und „Warteschlange nicht leer“ wird in einer Abfrage gefragt.\n" +
        "\n" +
        "- Änderungsjournal: Der Kopf einer Version zeigt Datum und Uhrzeit ihrer letzten Änderung, wie angekündigt."
    ),
    "2026-12-04|01:35|Barres de titre à 54 dp" to ChangelogTranslation(
    "Titelleisten bei 54 dp",
    "Der Abstand zwischen Statusleiste und Oberkante des Titels sinkt auf etwa 19 dp (24 dp mit der 64-dp-Material-Leiste, 14 dp mit den 44 dp aus 1.37), und der Abstand zwischen Titel und Liste bzw. Artikeltext folgt."
    ),
    "2026-12-04|01:35|Journal des modifications : recherche" to ChangelogTranslation(
    "Änderungsjournal: Suche",
    "Ein Suchfeld filtert die Änderungen nach Titel und Detail (Groß-/Kleinschreibung ignoriert) und hebt den gefundenen Begriff hervor; die Zählung folgt, und die Liste springt bei jeder Suche nach oben."
    ),
    "2026-12-04|01:35|Menu : version sans la date de build" to ChangelogTranslation(
    "Menü: Version ohne Build-Datum",
    "Die Fußzeile des Menüs zeigt nur noch „v1.38“ (das Build-Datum bleibt auf dem Bildschirm „Über“); die Nummer öffnet weiterhin das Änderungsprotokoll."
    ),
    "2026-12-04|01:35|Recherche : nombre total de résultats" to ChangelogTranslation(
    "Suche: Gesamtzahl der Ergebnisse",
    "Der Suchbildschirm zeigt die Gesamtzahl der Ergebnisse (eine Zählung über dasselbe Prädikat) statt „200+ … scrollen“; die Liste lädt weiterhin seitenweise zu 200 beim Scrollen, und der Zähler folgt dem „Ungelesen“-Auge."
    ),
    "2026-12-04|01:35|Vue compacte : favicon plus petit" to ChangelogTranslation(
    "Kompaktansicht: kleineres Favicon",
    "Das Favicon geht in der Kompaktansicht von 24 auf 20 dp; die antippbare Fläche bleibt bei 28 dp."
    ),
    "2026-12-04|01:21|Marges et ascenseurs harmonisés, double appui réparé" to ChangelogTranslation(
    "Ränder und Scrollleisten vereinheitlicht, Doppeltipp repariert",
    "- Bildschirmränder: die Außenabstände werden halbiert - Artikelzeilen (12 auf 6 dp, Magazin 8 auf 4 dp), Artikelansicht (16 auf 8 dp), Suche, Duplikate, Einstellungen, Statistik, Sicherung, Über, Konto und Schublade (16 auf 8 dp, 12 auf 6 dp, 24 auf 12 dp).\n" +
        "\n" +
        "- Scrollleisten: alle nach demselben Muster (3 dp breit, 1,5 dp vom Bildschirmrand) - die der Statistik, dicker (4 dp), ist angeglichen. Die Seiten Über, Sicherung und Duplikate bekommen eine.\n" +
        "\n" +
        "- Die Listenansicht behält den Innenabstand ihrer Material-Komponente (16 dp), in dieser Version nicht einstellbar.\n" +
        "\n" +
        "- Artikelansicht: der Doppeltipp erhält seine Aktion zurück (standardmäßig Readability). Seit Compose 1.12 nahm die Textauswahl den zweiten Tipp zum Auswählen des Wortes, und ihr Menü ersetzte die Aktion. Der Doppeltipp auf ein Bild behält ebenfalls seine Aktion (der einfache Tipp öffnet die Vollbildansicht), und ein Finger auf einem Videoplayer gehört weiterhin diesem.\n" +
        "\n" +
        "- Textauswahl: ein Tipp neben dem Menü schließt es und hebt die Auswahl in einer Geste auf (vorher waren zwei nötig), und die Seite wird dabei nicht mehr neu aufgebaut (sie wurde neu erstellt, um die Auswahl zu löschen).\n" +
        "\n" +
        "- Links: ein langer Tipp auf einen Link wählt das Wort aus wie überall sonst; er öffnete die Adresse. Das Auswahlmenü springt beim Erscheinen nicht mehr.\n" +
        "\n" +
        "- Systemleisten: neue Einstellung (Einstellungen → Anzeige → Statusleiste), um sie schwarz oder in der Hintergrundfarbe zu färben. Auf Automatisch ist sie schwarz, wenn das Telefon unten Navigationsknöpfe hat, und übernimmt bei Gestennavigation den App-Hintergrund. Mit Knöpfen reicht die App nicht mehr darunter; bei Gesten rückt das Synchronisationsband nach oben, damit die Leiste und die abgerundeten Ecken es nicht abschneiden.\n" +
        "\n" +
        "- Niedrigere Titelleisten (44 dp statt 64): der Abstand zwischen Statusleiste und Titel und dann zwischen Titel und Liste oder Artikelinhalt wird halbiert.\n" +
        "\n" +
        "- Fortschrittsbalken der Synchronisation: halb so dünn (3 dp), als Überlagerung direkt unter der Statusleiste (er war verdeckt, wenn die Statusleiste schwarz ist) und er schiebt den Titel während der Synchronisation nicht mehr nach unten."
    ),
    "2026-12-03|22:29|Pile à jour : Android 17 (SDK 37), AGP 9, Compose 1.12" to ChangelogTranslation(
    "Toolchain aktuell: Android 17 (SDK 37), AGP 9, Compose 1.12",
    "- Build: Gradle 9.9.1, AGP 9.5.1, Kotlin von AGP bereitgestellt, Compose 1.12.1 (BOM 2026.09.00), Material3 1.4 und Room 2.8.5; `compileSdk`/`targetSdk` gehen von 34 auf 37, `minSdk` bleibt 26.\n" +
        "\n" +
        "- Textauswahl: Compose 1.12 zeigte ein eigenes Menü („Kopieren“, „Vorlesen“) statt der Aktionen der App; das Menü von PressIA (Suche in der App, Suche im Internet, Übersetzen) ist wieder da.\n" +
        "\n" +
        "- Am Bildschirm geprüft: Listen, Artikel, Readability, Suche, Einstellungen, Auswahl, Vollbildansicht, Feedly/Inoreader-Synchronisation und die Release-APK (R8).\n" +
        "\n" +
        "- Code-Audit: ein zu stark verschachteltes Artikel-HTML schließt die App nicht mehr (Tiefe auf 100 Ebenen begrenzt, der Rest als Klartext gelesen); ein Schreibfehler (volle Festplatte) wird protokolliert, statt die App zu schließen; der Bilddurchlauf lädt in Bündeln zu 200 herunter, statt eine Coroutine pro Bild zu starten. Der Artikelbildschirm ist aufgeteilt (Blöcke, Player, Bildschirm) und die Nebenschirme in vier Dateien."
    ),
    "2026-12-03|01:00|Fiabilité : recherche, synchronisation et marquages" to ChangelogTranslation(
    "Zuverlässigkeit: Suche, Synchronisation und Markierungen",
    "- Suche: FTS4-Index (Titel, Autor, Zusammenfassung, Text) statt eines `LIKE`, das das HTML aller Artikel neu las; Ergebnisse kommen seitenweise zu 200, und eine neue Eingabe bricht die vorherige Suche ab.\n" +
        "\n" +
        "- Synchronisation: eine **leere** Abonnement-Antwort, obwohl das Gerät welche kennt, wird abgelehnt, statt alle Artikel, Sterne und „Read later“ des Kontos zu löschen. Fehler werden pro Konto benannt (zwei Konten desselben Dienstes werden nicht mehr verwechselt), und die erste Verbindung ist schneller (drei Feeds gleichzeitig nachgeladen).\n" +
        "\n" +
        "- Gelesen/Ungelesen: Sammelmarkierungen gehen nicht mehr verloren, wenn eine Synchronisation dazwischenläuft; das Trennen eines Kontos behält die lokalen Favoriten noch abonnierter Feeds (und das „Read later“ eines anderen Dienstes auf einem geteilten Feed).\n" +
        "\n" +
        "- Ordner und Sicherungsimporte laufen unter der Synchronisationssperre: kein Ordner mehr, der angelegt und dann von einem laufenden Durchgang überschrieben wird.\n" +
        "\n" +
        "- Netzwerk: das Herunterladen eines Bildes, eines lokalen Feeds oder einer Seite endet sofort, wenn der Vorgang abgebrochen wird (vorher 20 bis 90 s gehaltene Sperre).\n" +
        "\n" +
        "- Artikel: das HTML wird außerhalb des Hauptthreads ausgewertet (flüssigeres Öffnen), der YouTube-Player hat keinen Zugriff mehr auf die Dateien des Geräts, und eine in ein Zitat eingebettete Überschrift behält ihre Formatierung.\n" +
        "\n" +
        "- Statistiken: Spuren, die älter als drei Jahre sind, verschwinden mit den Synchronisationen.\n" +
        "\n" +
        "- Favicons: die Zählung fehlender Symbole wird nicht mehr bei jeder Synchronisation berechnet. Nebenbei entfernt: ein nie wieder gelesenes Instapaper-Sitzungsflag, ein unnötig exportierter Ungelesen-Zähler, vom Dienst ignorierte Feedly-Markerfelder und zwei Feedly-Verbindungsprotokolle, die noch in Release sprachen."
    ),
    "2026-12-02|20:41|Réglages : « Images hors-ligne » expliqué, et un article supprimé emporte ses images" to ChangelogTranslation(
    "Einstellungen: „Offline-Bilder“ erklärt, und ein gelöschter Artikel nimmt seine Bilder mit",
    "- Das Vorladen der Bilder (Miniaturbilder und Artikeltexte) wird unter seinem Schalter beschrieben; ausgeschaltet kommen die Bilder erst beim Anzeigen und bleiben im Cache, ohne dass für den Rest etwas offline bereitliegt.\n" +
        "\n" +
        "- Ein aus der Datenbank entfernter Artikel (Aufbewahrung, Artikel ohne Feed, Abmelden, gelöschtes Konto) hinterlässt weder sein Miniaturbild noch seine Bilder auf dem Gerät: sie gehen mit ihm. Text und HTML waren bereits die gelöschte Zeile."
    ),
    "2026-12-02|00:55|Audit 3 : flux fantôme, Read later partagé et compteurs" to ChangelogTranslation(
    "Audit 3: Phantom-Feed, geteiltes Read later und Zähler",
    "- Abmeldung serverseitig: ein Feed wird nur dann einem anderen Konto zugeordnet, wenn **geprüft** ist, dass dieses ihn noch abonniert; eine unmögliche Prüfung behält die Zeile für den nächsten Durchgang, statt ihre Artikel und Sterne zu löschen. Schluss mit dem Hin und Her zwischen zwei Konten desselben Dienstes (und mit dem VACUUM bei jedem Durchgang).\n" +
        "\n" +
        "- Stern: ein „Read later“-Artikel aus einem nicht mehr abonnierten Feed erscheint endlich mit Stern in den Listen und in der Detailansicht, und sein Entfernen geht an das richtige Konto, statt lokal zu bleiben.\n" +
        "\n" +
        "- „Read later“: das Löschen beim erneuten Einlesen ist dienstspezifisch — ein von Feedly und Inoreader abonnierter Feed verliert nicht mehr die Markierungen des anderen, und das Entfernen eines Sterns geht an den Dienst, der die Markierung trägt. Noch wartende Aktionen werden **nach** dem Import in Reihenfolge neu gelesen (die letzte gewinnt).\n" +
        "\n" +
        "- Warteschlange: „Alles als gelesen markieren“ zielt nicht mehr auf ein bereits abgelaufenes Konto (es hielt die Zeile und das Band „Änderungen werden gesendet“ bei jedem Durchgang); zwei Zeilen derselben Millisekunde behalten ihre Einfügereihenfolge.\n" +
        "\n" +
        "- Lesen und Stern: das Senden der Warteschlange erfolgt außerhalb der Artikelsperre; Synchronisation und Bilder warten nicht mehr auf das Netzwerk.\n" +
        "\n" +
        "- Vollbildansicht: die lokale (Offline-)Kopie bleibt sichtbar; eine Schaltfläche „Originalbild ansehen“, nur im Vollbild vorhanden, lädt das Original auf Anfrage und fällt auf die lokale Kopie zurück, wenn es nicht verfügbar ist.\n" +
        "\n" +
        "- Zähler: Titel, Schublade und Badges folgen einem Gelesen-Werden sofort (aktualisierter Schnappschuss), statt auf die Synchronisation zu warten.\n" +
        "\n" +
        "- Inoreader-Zugangsdaten: werden vor dem Speichern geprüft; eine abgelehnte App-ID/Key wird zurückgenommen und die alten bleiben erhalten, statt alle Konten mit einer Meldung zu zerstören, die das Token beschuldigte.\n" +
        "\n" +
        "- Inoreader/FreshRSS-Ordner: das Umbenennen kommt mit Namen zurecht, die „/“ enthalten („TV / Films“), ohne einen Ordner mit falschem Namen anzulegen.\n" +
        "\n" +
        "- Statistik: Die 7- und 30-Tage-Fenster sind Kalendertage, ohne Stundenverschiebung bei der Zeitumstellung.\n" +
        "\n" +
        "- Favoriten: Die Leermeldung nennt die richtige Liste (Inoreader, FreshRSS). Instapaper: Das Trennen verlangt eine Bestätigung.\n" +
        "\n" +
        "- Reparierter lokaler Feed: Artikel, ihre Gelesen-Stände und Sterne bleiben erhalten (IDs werden umgeschrieben), statt neu heruntergeladen zu werden.\n" +
        "\n" +
        "- Aufräumen: temporäres Diagnoseprotokoll entfernt."
    ),
    "2026-11-28|01:55|Session expirée : la synchro s'arrête, et la reconnexion n'en lance plus deux" to ChangelogTranslation(
    "Abgelaufene Sitzung: die Synchronisation stoppt, und das erneute Verbinden startet nicht mehr zwei",
    "- Getrenntes Konto: Sobald die Ablehnung eintrifft, setzt der Durchgang nicht mehr mit Bildern, „Read later“ und Favicons fort — er endet bei den Artikeln und das Band kündigt das erneute Verbinden an, statt scheinbar grundlos weiterzulaufen.\n" +
        "\n" +
        "- Erneutes Verbinden: der laufende Durchgang (mit dem alten Token gestartet) wird gestoppt, bevor der neue startet, der auf die Synchronisationssperre wartet; ein erneut geöffneter Kontobildschirm löst keinen dritten Durchgang obendrauf mehr aus."
    ),
    "2026-11-27|00:01|Audit 2 : file sans compteur d'essais, désabonnement multi-comptes" to ChangelogTranslation(
    "Audit 2: Warteschlange ohne Versuchszähler, Mehrkonto-Abmeldung",
    "- Upload-Warteschlange: kein Versuchszähler und kein Löschen an der Obergrenze mehr. Eine ausdrückliche Ablehnung (4xx außer 401/403/408) entfernt die Zeile sofort; Netzwerk, Kontingent, abgelaufene Sitzung und Serverausfall (5xx) lassen sie für den erneuten Versuch in der Warteschlange.\n" +
        "\n" +
        "- Abmelden: der Feed wird bei **allen** Diensten gesucht; folgen ihn mehrere Konten, fragt ein Dialog, von welchen er entfernt werden soll, und die Zeile (Artikel, Sterne, Gelesen-Stände) bleibt beim überlebenden Konto. Das Löschen eines Kontos ordnet ebenso die Feeds neu zu, die ein anderer Dienst noch abonniert.\n" +
        "\n" +
        "- Einstellungen: ein einziger DataStore-Schreibvorgang pro Änderung (vorher 35) und ein einziger Schnappschuss beim Öffnen (35 Abfragen).\n" +
        "\n" +
        "- System-Zurück auf einem Artikel: dieselbe Absicherung wie beim Pfeil (ein Verlassen pro Eintrag), Schublade zuerst geschlossen.\n" +
        "\n" +
        "- Stern: nur die Flags werden neu gelesen, nicht mehr das HTML (bis zu 600 KB pro Tipp).\n" +
        "\n" +
        "- Duplikate: zeigt nicht mehr das Rückgängigmachen einer anderswo gesetzten Markierung.\n" +
        "\n" +
        "- Cache: eine einzige Messung für Gesamt und Detail."
    ),
    "2026-11-26|16:44|Accueil : le nombre de non-lus s'affiche jusqu'à 9999" to ChangelogTranslation(
    "Startseite: Ungelesen-Zahlen werden bis 9999 angezeigt",
    "- Die Badges von Ordnern und Feeds zeigen die echte Zahl bis 9.999 (und „9999+“ darüber) statt bei „999+“ anzuhalten."
    ),
    "2026-11-26|00:01|Réconciliation : non-lus Inoreader en IDs seuls, énumération Feedly bornée" to ChangelogTranslation(
    "Abgleich: Inoreader-Ungelesene nur als IDs, begrenzte Feedly-Aufzählung",
    "- Inoreader und FreshRSS: die vollständige Prüfung der Ungelesenen nutzt `stream/items/ids` (200 IDs pro Seite) statt `stream/contents` — die vorherige Version lud ganze Artikel samt HTML herunter, um nur ihre IDs zu behalten (913 Ungelesene: ~20 s und mehrere Megabyte).\n" +
        "\n" +
        "- Feedly: die Aufzählung der Ungelesenen ist auf das Auto-Lese-Fenster des Dienstes (31 Tage) begrenzt, was die Seitenzahl verringert, ohne einen 30 bis 31 Tage alten Ungelesenen zu schließen. Wird die Obergrenze von 5.000 IDs erreicht, bleibt die Aufzählung unvollständig und kein Artikel wird als gelesen markiert (das Protokoll sagt es) — das Delta behält seine Aufgabe."
    ),
    "2026-11-26|01:30|Audit : file de synchro, Readability, recherche et sauvegarde" to ChangelogTranslation(
    "Audit: Sync-Warteschlange, Readability, Suche und Sicherung",
    "- Upload-Warteschlange: nur endgültige Ablehnungen verbrauchen den Versuchszähler; Zeilen an der Obergrenze werden gelöscht, und die Zähler für Abgleich und „Read later“ ignorieren sie. Drei Netzausfälle frieren den Abgleich nicht mehr für immer ein.\n" +
        "\n" +
        "- Readability: ein kurzer Banner (120–199 Zeichen) gilt wieder als Blockade; die Seitenregel behält beide Grenzen (Bytes und Text), kein leerer Text mehr im Cache.\n" +
        "\n" +
        "- Suche: das Rückgängigmachen ist für das Langdruck-Menü und den Augen-Schalter zurück; die Apostroph-Normalisierung wird nur angewandt, wenn die Eingabe einen enthält (kein Kopieren des ganzen HTML mehr bei der Volltextsuche).\n" +
        "\n" +
        "- Sicherung: Der Import lässt sich nicht mehr abbrechen und die Schaltflächen werden deaktiviert; die automatische Kopie behält Gelesen-Stände ohne Datum, begrenzt „unbegrenzt“ auf 12 Monate und setzt die Schutzmaßnahmen auch bei fehlgeschlagenem Import zurück (protokolliert); Einstellungen werden in einem einzigen Schreibvorgang wiederhergestellt; ein Eintrag ohne ID wird ignoriert.\n" +
        "\n" +
        "- Konten: Das Verschieben eines Feedly-Feeds behält seine anderen Sammlungen; Feedly, Inoreader, FreshRSS und Instapaper haben ein Gesamt-Zeitlimit; ein fehlgeschlagenes GET des CSRF-Tokens ist kein Schreiben ohne Token mehr.\n" +
        "\n" +
        "- Lokale Feeds: `description` und `content:encoded` werden nicht mehr aneinandergehängt. Oberfläche: Duplikate aktualisiert sich beim Als-gelesen-Markieren, Favoriten prüft auch den Ordner, der Hinweis beim Verschieben lügt nicht mehr, die Schublade liest nicht mehr fünf ungenutzte Zustände.\n" +
        "\n" +
        "- Tests: Versuchswarteschlange, kurzer Banner, Beschreibung + Inhalt, Feedly-Sammlungen, Apostrophe, 12-Monats-Grenze."
    ),
    "2026-11-25|23:43|Recherche : apostrophes et « tout marquer lu » après une nouvelle recherche" to ChangelogTranslation(
    "Suche: Apostrophe und „Alles als gelesen markieren“ nach einer neuen Suche",
    "- Suche: der typografische Apostroph (`’`, der aus den Feeds) und der gerade (`'`, der auf der Tastatur) gelten gleich — „l'Asus“ findet „l’Asus“ statt null Treffer. Die Spalten werden in beiden Suchabfragen normalisiert.\n" +
        "\n" +
        "- Nach „Alles als gelesen markieren“ in einer Suche bietet eine neue Suche wieder „Alle Ergebnisse als gelesen markieren“ an: das Rückgängigmachen der vorherigen lässt die Leiste nicht mehr auf „Rückgängig“ hängen."
    ),
    "2026-11-25|23:27|Audit : articles courts, Instapaper, copie automatique et APK allégé" to ChangelogTranslation(
    "Audit: kurze Artikel, Instapaper, automatische Kopie und schlankere APK",
    "- Readability: ein kurzer Artikel (weniger als 120 extrahierte Zeichen) oder einer, der Cloudflare, ein Captcha oder verweigerten Zugriff erwähnt, wird nicht mehr als „geschützte Seite“ eingestuft; der kurze Auszug bleibt nutzbar und wird nicht mehr bei jedem Öffnen neu geladen.\n" +
        "\n" +
        "- Instapaper: ein Netzwerkausfall wird nicht mehr als falsches Passwort gemeldet („Verbindung nicht möglich: prüfe das Netzwerk“).\n" +
        "\n" +
        "- Automatische Kopie: gespeicherte Gelesen-Stände enden an der „Verlaufsdauer ohne Favoriten“ (Favoriten bleiben unbegrenzt), das JSON ist kompakt, und die Kopie wird nicht mehr neu geschrieben, wenn sich nichts geändert hat.\n" +
        "\n" +
        "- Suche: Das Rückgängigmachen erscheint nicht mehr für eine anderswo gesetzte Markierung. Favoriten: ein abgemeldeter Feed setzt den Bereich auf „Alle Artikel“ zurück statt auf eine leere Liste. Feed verschieben: ein inzwischen verschwundener Ordner wird als abgelehnt gemeldet, nicht als Erfolg.\n" +
        "\n" +
        "- Providers: Abbrüche werden nicht mehr von den Ungelesen- und „Read later“-Ausweichpfaden verschluckt.\n" +
        "\n" +
        "- Build: R8 verkleinert endlich den App-Code (`-keepnames` statt `-keep`); die Release-APK ist kleiner. Aufräumen: toter `categoryId`-Parameter in `syncDown`, zwei veraltete Kommentare."
    ),
    "2026-11-25|01:19|Audit complet : extraction, flux locaux, synchro et import corrigés" to ChangelogTranslation(
    "Vollständiges Audit: Extraktion, lokale Feeds, Sync und Import korrigiert",
    "- Artikel: Die Readability-Extraktion funktioniert wieder, wenn der Server keinen Charset angibt (frandroid, numerama, debian…); der Text des vorherigen Artikels bleibt beim Wischen nicht mehr unter dem neuen Titel stehen; unter „nur Ungelesene“ behält das Wischen seine Nachbarn und schickt nicht mehr zurück zur Liste.\n" +
        "\n" +
        "- Synchronisation: Aktualisieren während eines Durchgangs bricht ihn nicht mehr ab; ein nicht erreichbares Feedly-Profil wird als Fehler gemeldet (kein leeres „abgeschlossen“ mehr); Cloud-Clients und lokale Feeds haben ein Gesamt-Zeitlimit; „Read later“ wird pro Dienst neu eingelesen (zwei Konten desselben Dienstes löschen sich nicht mehr gegenseitig); der Abgleich liest nicht mehr bei jedem Paket alle Ungelesenen neu; ein während eines erneuten Imports gesetzter Gelesen-Stand oder Stern wird nicht mehr überschrieben.\n" +
        "\n" +
        "- Feeds und Konten: eine ungültige lokale URL stoppt nicht mehr die Synchronisation aller Feeds; die von Inoreader-quickadd zurückgegebene ID wird behalten; ein zusammengeführter Ordner wird nicht mehr halb umbenannt.\n" +
        "\n" +
        "- Daten: transaktionaler Sicherungsimport; die Statistiken des Geräts werden nicht mehr durch ein allein importiertes `stats_since` verdeckt; Instapaper wird wirklich getrennt (Host-Cookie); Panoramabilder werden herunterskaliert (kein 29-MB-Bitmap mehr).\n" +
        "\n" +
        "- Build: APK-Umbenennung pro Variante (ein Debug-Build erzeugt keine falsche Release mehr); `local.properties` wird für OAuth-Zugangsdaten gelesen.\n" +
        "\n" +
        "- Oberfläche: Die Liste wird nicht mehr bei jedem Scroll-Frame neu zusammengesetzt; OPML-Export und -Import laufen außerhalb des Hauptthreads. `ReadingTimer` und zwei ungenutzte DAO-Abfragen werden entfernt."
    ),
    "2026-11-25|00:57|Titre sur 3 lignes en vue compacte" to ChangelogTranslation(
    "Titel über 3 Zeilen in der Kompaktansicht",
    "- Einstellungen → Artikellisten: ein Schalter „Titel über 3 Zeilen (Kompaktansicht)“ lässt Artikeltitel über drei Zeilen laufen statt über zwei; die anderen Ansichten ändern sich nicht."
    ),
    "2026-11-25|00:57|Écran noir après un retour d'article trop rapide" to ChangelogTranslation(
    "Schwarzer Bildschirm nach zu schnellem Zurück aus einem Artikel",
    "- Ein Artikel wird nur noch einmal aus dem Stapel genommen: zwei schnelle Zurücksprünge (sehr schnelles Mausrad, Schwallwischen) nahmen den Artikel und dann die Liste darunter vom Stapel, und der Bildschirm blieb schwarz bis zum Neustart der App. Ein leerer Navigationsstapel öffnet jetzt die Startseite wieder."
    ),
    "2026-11-25|00:57|Readability : Puissance Nintendo et News fr" to ChangelogTranslation(
    "Readability: Puissance Nintendo und News fr",
    "- Puissance Nintendo: Die Extraktion lieferte das Anmeldefenster (10 kurze <p>, per CSS verborgen) statt des Artikels; der in nackten <div> geschriebene Text wird nun erkannt und Kommentare am Artikelende fallen weg.\n" +
        "\n" +
        "- News fr (logic-sunrise-Foren): extrahiert wurde eine Antwort des Threads, länger als das Thema; der erste Beitrag des Threads gilt, und sein Text ohne Absätze wird trotzdem angezeigt."
    ),
    "2026-11-25|00:57|Un geste d'article, un seul axe" to ChangelogTranslation(
    "Eine Artikelgeste, eine Achse",
    "- Beginnt ein Wisch nach links/rechts: Der Inhalt bewegt sich während der Geste nicht mehr hoch und runter, und das Wischen nach oben/unten löst nicht mehr gleichzeitig aus (und umgekehrt). Eine diagonale Geste folgt der dominierenden Achse."
    ),
    "2026-11-25|00:57|Journal : une seule date et heure par version" to ChangelogTranslation(
    "Änderungsprotokoll: ein Datum und eine Uhrzeit pro Version",
    "- Datum und Uhrzeit einer Version werden einmal neben ihrer Nummer angezeigt (die ihrer letzten Änderung); die Änderungszeilen tragen keine mehr, was dem Text die volle Breite lässt."
    ),
    "2026-11-24|00:53|Audit : comptes, imports, synchronisation et recherche de sélection" to ChangelogTranslation(
    "Audit: Konten, Importe, Synchronisation und Suche aus der Auswahl",
    "- Artikel: Das Textauswahlmenü bietet „In der App suchen“ — die lokale Bibliothek, im Feed des Artikels, sofort gestartet.\n" +
        "\n" +
        "- Konten: Das Löschen eines Kontos zerstört nicht mehr einen mit einem anderen Konto desselben Dienstes geteilten Feed (Artikel und lokale Sterne bleiben erhalten), und nur die Bilder gelöschter Artikel verlassen den Cache — die anderen Feeds behalten ihre Offline-Bilder. Ein neu verbundenes Konto bekommt seine „Read later“-Liste zurück, und ein Token, das bereits zu einem anderen Konto des Dienstes gehört, wird abgelehnt, auch wenn die gespeicherte ID leer war.\n" +
        "\n" +
        "- Sicherung: Der Import liest die gewählte Datei mit Obergrenze (20 MB, außerhalb des Hauptthreads) — eine schlechte Datei schließt die App nicht mehr; OPML respektiert den in der Datei angegebenen Charset; die Reparatur eines lokalen Feeds erfolgt in einer Transaktion, und ein Schreibfehler der automatischen Kopie wird protokolliert.\n" +
        "\n" +
        "- Synchronisation: eine zyklische Continuation (selbst gehosteter Server) lässt „Alles als gelesen markieren“ und den Abgleich nicht mehr in Schleifen laufen; eine durch die Seitenobergrenze abgeschnittene „Read later“-Liste wird nicht mehr als vollständig gemeldet; die Inoreader-Summe zählt Ordner nicht mehr doppelt; das Senden der Warteschlange liest eine Seite statt der ganzen Warteschlange neu und fragt die Datenbank einmal pro Feed ab.\n" +
        "\n" +
        "- Oberfläche: Favoriten hat einen eigenen Paginierungszähler (Scrollen in den Favoriten lädt nicht mehr den ganzen Hauptfeed), es kann nur ein Video gleichzeitig laufen, Inoreader-Zugangsdaten werden nach dem Speichern wirklich angezeigt, der Artikeltext wird nicht mehr bei jedem Wisch-Frame neu zusammengesetzt, und alle Scrollleisten nutzen dieselbe Zeichnung (die Dopplung ist entfernt).\n" +
        "\n" +
        "- Einstellungen: Ein beschädigter DataStore wird ersetzt, statt bei jedem Start abzustürzen; die Feedly-Sonde staffelt und beendet ihre Versuche; das Neuplanen der Hintergrundsynchronisation und Instapaper verschlucken einen Abbruch nicht mehr stillschweigend.\n" +
        "\n" +
        "- Tests: HTML-Pakete, Reihenfolge der Bereichsauswahl, kopierte Bildendung, plausibles Feedly-Token, toleranter Abonnement-Import."
    ),
    "2026-11-23|23:44|Audit : synchronisation, lecture et réseau corrigés" to ChangelogTranslation(
    "Audit: Synchronisation, Lesen und Netzwerk korrigiert",
    "- Synchronisation: Die Inoreader-Token-Erneuerung ist serialisiert (parallele 401er nutzen dasselbe Token), das Datum der letzten Synchronisation rückt nicht mehr vor, wenn ein Konto fehlgeschlagen ist, und Abonnements eines ersten Ladens werden in einer Transaktion ersetzt.\n" +
        "\n" +
        "- Schwere Daten: HTML wird in größenbasierten Paketen neu gelesen (Feed-Löschung, Readability-Erhalt, Bilddurchlauf), statt 200 bis 500 Texte zu 300 KB, die das Cursor-Fenster von Android überluden.\n" +
        "\n" +
        "- Suche: „Alle Ergebnisse als gelesen markieren“ umfasst die ganze Suche, nicht nur die am Bildschirm geladenen Seiten.\n" +
        "\n" +
        "- Einstellungen: Eine wiederhergestellte Hintergrundsynchronisation wird sofort neu geplant, und eine Frequenzänderung greift, ohne das Ende des alten Intervalls abzuwarten.\n" +
        "\n" +
        "- Verbindung: Das Ersetzen eines Tokens hebt „abgelaufene Sitzung“ auf, die eingegebenen Inoreader-Zugangsdaten gelten auch für den Hintergrund-Worker, und der OAuth-Rückruf akzeptiert nur Feedly und Inoreader.\n" +
        "\n" +
        "- Lesen: Eine Drehung zählt keine zweite Visite mehr (Ankunftszeit und bereits gelesene Zeit bleiben erhalten, Aktualisierung ohne die Visite je zu verkürzen).\n" +
        "\n" +
        "- Netzwerk: Der vom Feed angegebene Charset wird respektiert, ein fehlerhafter Eintrag reißt nicht mehr den ganzen Feed mit, die „Read later“-Paginierung ist begrenzt, und ein zu großes Bild gibt seine Verbindung frei.\n" +
        "\n" +
        "- Oberfläche: Änderungsprotokoll und Einstellungen teilen eine einzige Scrollleiste. Die APK-Umbenennung kopiert nach einem fehlerhaften Build keine Datei mehr."
    ),
    "2026-11-22|00:12|Session expirée annoncée tôt, et comptes à égalité" to ChangelogTranslation(
    "Abgelaufene Sitzung früh gemeldet, und gleichberechtigte Konten",
    "- Abgelaufene Sitzung: Bei einem einzigen verbundenen Konto meldet das Band es gleich zu Beginn der Synchronisation (und sobald die Ablehnung eintrifft, falls sie unterwegs kommt), statt auf die Schlussmeldung zu warten; die Verknüpfung „Erneut verbinden“ ist sofort da. Das Band schließt sich nicht mehr von selbst: Es bleibt, bis die Sitzung wiederhergestellt ist, und kommt auf den Inhaltsbildschirmen zurück, wenn es zum Öffnen der Anmeldeseite geschlossen wurde.\n" +
        "\n" +
        "- Mehrere Konten: Die Meldung wartet auf das Ende der Synchronisation der anderen (ihre Schritte laufen im selben Band durch) und bleibt dann auf dieselbe Weise stehen.\n" +
        "\n" +
        "- Gleichberechtigte Konten: kein „aktives Konto“ und kein Auswahlknopf mehr im Kontobildschirm — jedes Konto zeigt seine Feed-Anzahl und alle werden bei jedem Durchgang synchronisiert. Der Satz „das aktive Konto ist das zuerst synchronisierte“ verschwindet (er war falsch: die Konten laufen parallel). Die interne Einstellung `active_account` und der dazugehörige tote Code werden entfernt; der historische provider/token-Fallback bleibt beim ersten Konto."
    ),
    "2026-11-21|00:47|Audit : sécurité des connexions, données des comptes et confort de lecture" to ChangelogTranslation(
    "Audit: Sicherheit der Verbindungen, Kontodaten und Lesekomfort",
    "- Verbindung: kein Inoreader-Sitzungscookie mehr in den Protokollen, und die Kontokopfzeile ist maskiert; Anmeldeseiten laden nur Web (keine Datei, kein Intent, kein javascript:), der OAuth-Rückruf funktioniert wie zuvor.\n" +
        "\n" +
        "- Suche: „%“ und „_“ werden als Text gesucht; der Stern wird in den Ergebnissen angezeigt und entfernt.\n" +
        "\n" +
        "- Lokale Feeds: Ein Eintrag ohne Datum bleibt ohne Datum, Atom behält den „alternate“-Link, eine mit 200 antwortende HTML-Seite wird als ungültiger Feed gemeldet, und Artikel werden in Paketen geschrieben (keine globale Obergrenze über Feeds hinweg mehr).\n" +
        "\n" +
        "- Verlauf: Die Paginierung verwirft nicht mehr die Seite, die das Fenster kreuzt — ein Inoreader- oder FreshRSS-Feed konnte leer ankommen.\n" +
        "\n" +
        "- „Später lesen“: Eine beim Konto geleerte Liste entfernt die lokalen Markierungen, auch für nicht mehr abonnierte Feeds; das Löschen eines Kontos löscht nicht mehr die des Zwillingskontos desselben Dienstes.\n" +
        "\n" +
        "- Abonnements: Ein von zwei Konten desselben Dienstes abonnierter Feed behält einen stabilen Eigentümer und wird bei allen abgemeldet, die ihn abonnieren; Hinzufügen und Entfernen laufen unter der Synchronisationssperre.\n" +
        "\n" +
        "- Offline-Lesen: Ein fehlgeschlagenes Senden (Kontingent, Netzwerk) öffnet gelesene Artikel beim nächsten Herunterladen nicht mehr wieder.\n" +
        "\n" +
        "- Artikel: Stoppuhr dem richtigen Artikel gutgeschrieben, Videoblöcke je Artikel eigen, eine während eines Wischens fertig gewordene Extraktion überschreibt den Bildschirm nicht mehr, Textaufbereitung außerhalb des Hauptthreads.\n" +
        "\n" +
        "- Ordner: Das Umbenennen eines zusammengeführten Ordners wirkt wirklich; ein bereits vorhandener Name wird wiederverwendet; Trennen wird in einer Transaktion aufgeräumt, laufende Synchronisation abgewartet.\n" +
        "\n" +
        "- Komfort: Favoriten behält beim Start ihre Auswahl, korrekte Wisch-Nachbarn, „Cache leeren“ bestätigt, Einstellungsregler beim Loslassen gespeichert, Inoreader-Sonde gestaffelt und begrenzt.\n" +
        "\n" +
        "- Sicherungen: automatische Kopie unter Sperre und mit Anti-Wiederauferstehung, nicht ganzzahliges Format abgelehnt, Geräteeinstellungen nie wiederhergestellt, Wiederherstellungsentscheidung getestet; verlorene Miniaturbilder benannt; OPML ohne Steuerzeichen.\n" +
        "\n" +
        "- Build: echter Gradle-Wrapper, zwei ungenutzte Abhängigkeiten und zwei tote Einstellungen entfernt."
    ),
    "2026-11-18|16:58|Synchronisation en arrière-plan, sans ouvrir l'application" to ChangelogTranslation(
    "Synchronisation im Hintergrund, ohne die App zu öffnen",
    "- Einstellungen → „Synchronisation im Hintergrund“: ein Regler von 0 (deaktiviert, Standard) bis 24 Stunden für einen automatischen Durchgang bei geschlossener App — dieselben Artikel, Bilder und „Read later“ wie per Knopf, ohne etwas am Bildschirm. Android entscheidet über den genauen Zeitpunkt, und der Durchgang entfällt, wenn eine Synchronisation vor weniger als dem gewählten Intervall erfolgreich beendet wurde.\n" +
        "\n" +
        "- „Nur Wi-Fi“ gilt auch für diese Durchgänge: außerhalb von Wi-Fi warten sie auf das Netzwerk.\n" +
        "\n" +
        "- Die Lesezeit der Statistik zählt nur noch die App im Vordergrund: Sie stoppt, sobald Chrome geöffnet wird (oder der Bildschirm ausgeschaltet wird oder man zu einer anderen App wechselt) und läuft beim Zurückkehren zum Artikel weiter. Ein Hin und Zurück bleibt eine einzige Lektüre, aber ihre Zeit — früher vollständig gezählt, Browser und Nacht bei ausgeschaltetem Bildschirm inklusive — wird nicht mehr aufgebläht."
    ),
    "2026-11-18|00:26|Liste sans plantage, et balayages haut/bas qui se voient dans un article" to ChangelogTranslation(
    "Liste ohne Absturz, und sichtbare Wischbewegungen nach oben/unten im Artikel",
    "- Listen lesen den Artikeltext nicht mehr: nur die angezeigten Informationen (Titel, Quelle, Datum, Bild, gelesen/ungelesen, Stern). Eine Seite mit 200 Artikeln trug beide Fassungen des Textes, und der Lesespeicher von Android (etwa 2 MB) lief über: Die Zeile, die nicht mehr passte, war unlesbar und die App schloss sich. Der Artikelbildschirm liest dagegen den vollen Text über seine ID neu, wie zuvor.\n" +
        "\n" +
        "- Willkommener Nebeneffekt: Die Liste öffnet schneller und braucht weniger Speicher, da die Artikeltexte nicht mehr unnötig geladen werden.\n" +
        "\n" +
        "- In einem Artikel nehmen Wischen nach oben und unten die Seite mit dem Finger, wie waagerechtes Wischen: Man sieht vor dem Loslassen, dass die Geste etwas bewirken wird. Das Symbol dessen, was ausgelöst wird, erscheint während der Geste in allen vier Richtungen: dunkel, solange der Weg zu kurz ist, in Akzentfarbe, sobald das Loslassen wirkt. Die Schwelle liegt bei 300 px für oben und unten, 120 px für links und rechts.\n" +
        "\n" +
        "- Bei ausgewähltem Text schließt ein Tipp neben dem Menü es; der nächste Tipp hebt die Auswahl auf, ohne die Griffe berühren zu müssen."
    ),
    "2026-11-17|23:30|Article complet, et flèche « descendre » jusqu'au plus ancien non lu" to ChangelogTranslation(
    "Vollständiger Artikel, und der Pfeil „nach unten“ bis zum ältesten Ungelesenen",
    "- Die Extraktion hält eine Spalte „Neueste Artikel“ nicht mehr für den Text: Blöcke, deren Text zu mehr als der Hälfte aus Links besteht, fallen weg. Bei MacGeneration zeigte der Artikel zur AirPods-Umfrage die Liste der Nachbartitel.\n" +
        "\n" +
        "- Umschließt der gewählte Container den Artikel und seine Seitenspalte, bleibt der Artikel: Die Liste der neuesten Artikel folgt dem Text am Ende nicht mehr.\n" +
        "\n" +
        "- Der Pfeil „nach unten“ erreicht den ältesten Ungelesenen des ganzen Feeds, nicht nur der geladenen Seite: Die nächsten Seiten werden angefordert, solange die Datenbank einen älteren Ungelesenen meldet. Der zweite Tipp geht bis ganz nach unten, der Pfeil nach oben immer bis ganz nach oben."
    ),
    "2026-11-17|22:12|Synchronisation : moins d'attente et moins de réseau" to ChangelogTranslation(
    "Synchronisation: weniger Warten und weniger Netzwerk",
    "- Konten und lokale Feeds synchronisieren gleichzeitig, Feeds werden zu dritt bereitgestellt und der Abgleich der Gelesen-Stände drängt sich nicht mehr vor den Rest. Ein Server, der nicht antwortet, wird nicht mehr erneut versucht (nur ein 429 oder 5xx: die haben geantwortet).\n" +
        "\n" +
        "- Der Kopf fordert keinen Monat Artikel und deren HTML mehr an: Er fragt, was sich seit der letzten Synchronisation geändert haben kann, minus einen Tag Marge. Ein über einen Monat hinaus eingestellter Verlauf verlangt von Feedly kein Datum mehr, das es ablehnt (begrenzt auf 31 Tage).\n" +
        "\n" +
        "- Mehrere Artikel hintereinander zu lesen löst nicht mehr ein Netzwerk-Senden pro Artikel aus: eines für das ganze Paket.\n" +
        "\n" +
        "- Der Durchlauf für verwaiste Miniaturbilder läuft nur noch einmal pro Synchronisation, und seine Namensberechnung sank von 2,8 s auf 40 ms: bereits heruntergeladene Miniaturbilder behalten denselben Namen.\n" +
        "\n" +
        "- Bilder werden parallel heruntergeladen (die OkHttp-Warteschlange ließ nur fünf Anfragen pro Host zu), ein Miniaturbild wird nicht mehr vollständig in den Speicher gelesen (Stream-Dekodierung), und ein JPEG wird nicht mehr auf Transparenz geprüft: es kann keine haben.\n" +
        "\n" +
        "- Der Abgleich der Gelesen-Stände folgt den Leseereignissen von Feedly: ein Aufruf statt 12 bis 15 Seiten, mit einer vollständigen Prüfung alle sechs Stunden. Ein auf einem anderen Gerät gelesener Artikel entgeht dem Durchlauf nicht mehr, wenn gleichzeitig ein neuer Artikel eintrifft.\n" +
        "\n" +
        "- Das Massenmarkieren geht in Paketen zu 500 IDs statt 100: fünfmal weniger Aufrufe für „Alles als gelesen markieren“."
    ),
    "2026-11-15|22:28|Flux et dossiers : ajout, désabonnement, ordre" to ChangelogTranslation(
    "Feeds und Ordner: Hinzufügen, Abmelden, Reihenfolge",
    "- Ein Symbol „Feed hinzufügen“ (RSS-Logo und „+“) kommt in die Leiste der Startseite, das Menü eines Ordners und den Kontobildschirm. Der Dialog fragt nach der URL und dann nach „Hinzufügen bei“: Lokal oder dem gewünschten Konto. Feedly, Inoreader und FreshRSS werden wirklich abonniert — der Feed geht zum Konto, bevor er auf dem Gerät geschrieben wird —, und „Abmelden“ im Menü eines Feeds entfernt ihn auch beim Konto, sonst brächte ihn die nächste Synchronisation zurück. Bestätigung und Ergebnis nennen das Konto; eine Ablehnung hinterlässt nichts.\n" +
        "\n" +
        "- Das Abmelden wird im unteren Band Schritt für Schritt angekündigt (Entfernen beim Konto, dann Löschen der Artikel und Bilder auf dem Gerät).\n" +
        "\n" +
        "- „Nach oben“ und „Nach unten“ folgen der angezeigten Liste, Feeds wie Ordner: Ein zusammengeführter Ordner (gleicher Name bei zwei Konten) bewegte sich nicht oder ließ mehrere Zeilen springen, und durch den Filter „ohne Ungelesene“ verdeckte Feeds werden nun sauber übersprungen. Die Ordnerreihenfolge geht an Feedly; Inoreader hat keine."
    ),
    "2026-11-14|16:20|Synchronisation : file débloquée, comptes en échec nommés" to ChangelogTranslation(
    "Synchronisation: Warteschlange entblockt, fehlschlagende Konten benannt",
    "- Offline versucht das Als-gelesen-Markieren nicht mehr Artikel für Artikel das Netzwerk (ein gesammeltes Senden, dann die Warteschlange.) Ein Netzwerkfehler lässt das Senden nicht mehr auf einzeln zurückfallen: Nur eine Ablehnung des Dienstes rechtfertigt das.\n" +
        "\n" +
        "- Ein Konto mit toter Sitzung blockiert die anderen nicht mehr: seine Aktionen bleiben für das erneute Verbinden in der Warteschlange, der Durchgang läuft mit den nächsten Konten weiter, und das Band bietet „Erneut verbinden“ an.\n" +
        "\n" +
        "- Ein fehlschlagendes Konto (Zeitüberschreitung, DNS, HTTP 500) wird in der Schlussmeldung genannt, statt „Synchronisation abgeschlossen“ zu melden.\n" +
        "\n" +
        "- Eine ersetzte Synchronisation (wiederholtes Herunterziehen, Trennen) zeigt nicht mehr „Synchronisation fehlgeschlagen: prüfe die Verbindung“.\n" +
        "\n" +
        "- Das Kontoregister wird unter Sperre geschrieben: Ein gleichzeitiges erneutes Verbinden und eine Token-Erneuerung verlieren nicht mehr eines von beiden."
    ),
    "2026-11-14|16:20|Données : transactions, index, mémoire" to ChangelogTranslation(
    "Daten: Transaktionen, Indizes, Speicher",
    "- Ordner und Abonnements eines Kontos werden in einer einzigen Transaktion ersetzt: Ein zwischen Löschen und Wiedereinfügen getöteter Prozess hinterlässt kein Konto ohne Abonnements und keine von ihren Ordnern losgelösten Feeds mehr.\n" +
        "\n" +
        "- Abmelden eines Feeds und Trennen: Die Reihenfolge der Löschungen hinterlässt keine verwaisten Artikel mehr, und Artikel ohne Feed werden am Ende der Synchronisation entfernt.\n" +
        "\n" +
        "- Fehlende Indizes hinzugefügt (Synchronisationswarteschlange, `imageUrl`): Migration 9 → 10. Die Warteschlange wird nicht mehr bei jedem Lesen ganz durchsucht, und die Miniaturbild-Bereinigung liest nicht mehr das HTML der Artikel neu.\n" +
        "\n" +
        "- Bilddurchlauf, Duplikate-Bildschirm und Wiederherstellung: schwere Spalten werden in Paketen gelesen, und ID-Listen werden aufgeteilt (SQLite-Grenze bei älteren Android-Versionen).\n" +
        "\n" +
        "- Die Seite eines Artikels wird einmal statt dreimal ausgewertet, und die Wahl des Textes wird in einem Durchlauf berechnet: kein O(n²) mehr bei langen Seiten.\n" +
        "\n" +
        "- Der extrahierte Volltext und der Zeitpunkt des Gelesen-Werdens überstehen die Neusynchronisation: „Als gelesen markiert ohne Öffnen“ fällt nicht mehr auf null zurück und die Extraktion muss nicht wiederholt werden."
    ),
    "2026-11-14|01:15|Inoreader : les non-lus de plus de 30 jours ne se referment plus" to ChangelogTranslation(
    "Inoreader: Ungelesene, die älter als 30 Tage sind, schließen sich nicht mehr",
    "Inoreader räumt ungelesene Artikel ebenfalls weg: Nach 30 Tagen markiert es sie von selbst als gelesen, und seine Hilfe stellt klar, dass ein älterer Artikel gelesen bleibt, egal was man tut. PressIA wendet daher dieselbe Grenze wie für Feedly an (31 Tage): Darüber hinaus bleibt der lokale Zustand bereits bekannter Artikel erhalten und der Abgleich schließt sie nicht mehr. FreshRSS und lokale Feeds, die nichts wegräumen, bleiben ohne Grenze. Die Einstellung „Über 31 Tage hinaus ungelesen halten“ schaltet diese Absicherung für beide Dienste ab; der Dienst hält sie ohnehin für gelesen — die App ist es, die sie ungelesen hält."
    ),
    "2026-11-14|01:15|Supprimer un dossier le supprime aussi chez le compte" to ChangelogTranslation(
    "Das Löschen eines Ordners löscht ihn auch beim Konto",
    "Der Papierkorb des Ordners betraf nur lokale Ordner: Ein Ordner eines Kontos blieb auf dem Server und kam bei der nächsten Synchronisation zurück. Er geht jetzt zum Konto (Feedly löscht den Ordner, Inoreader und FreshRSS entfernen sein Label von jedem Feed, und der Dienst löscht das leer gebliebene). Feeds bleiben abonniert und wandern in „Feeds ohne Ordner“ zurück. Eine Ablehnung des Kontos lässt den Ordner stehen und sagt es."
    ),
    "2026-11-13|00:38|Dossiers : créés chez le compte, déplacements qui tiennent" to ChangelogTranslation(
    "Ordner: beim Konto angelegt, Verschiebungen, die halten",
    "- Das Verschieben eines Feeds in einen Ordner hielt nur bis zur nächsten Synchronisation, die seinen Ordner mit dem überschrieb, was das Konto meldete: Das Verschieben geht jetzt an den Dienst (Feedly schreibt das Abonnement neu, Inoreader und FreshRSS ändern das Label), und eine Ablehnung des Kontos lässt den Feed mit einer Meldung stehen. Ein Ordner, der nur in der App existiert, wird beim Konto des ersten hineingelegten Feeds angelegt.\n" +
        "\n" +
        "- Das Anlegen eines Ordners fragt **bei welchem Konto** er leben soll, sobald es eine Wahl gibt, und dort wird er leer angelegt (Feedly behält ihn; Inoreader behält keine leeren Ordner, er kommt mit dem ersten hineingelegten Feed); das Umbenennen geht ebenfalls zum Konto. In „In einen Ordner verschieben“ wird das Konto klein unter jedem Ordner angezeigt, in engeren Zeilen."
    ),
    "2026-11-12|23:54|Flèche « descendre » : jusqu'au dernier article du flux" to ChangelogTranslation(
    "Pfeil „nach unten“: bis zum letzten Artikel des Feeds",
    "- Die Artikelliste ist paginiert: Der Pfeil nach unten blieb beim letzten geladenen Artikel stehen (200), und er musste für jede weitere Seite erneut gedrückt werden. Er fordert jetzt beim Hinuntergehen die Seiten an und landet beim letzten Artikel des angezeigten Bereichs (Ordner, Feed, Favoriten, Suchergebnisse). Der Halt am letzten Ungelesenen bleibt der erste Tipp, außer wenn kein gelesener Artikel mehr folgt. Nach oben ändert sich nichts: Seiten kommen unten hinzu, der Listenanfang ist bereits das Neueste."
    ),
    "2026-11-12|23:21|Durée d'historique : les articles plus vieux partent vraiment" to ChangelogTranslation(
    "Verlaufsdauer: ältere Artikel gehen wirklich",
    "- „Verlaufsdauer ohne Favoriten“ begrenzte nur, was die Synchronisation hochholte: Ein bereits gespeicherter Artikel blieb unbegrenzt dort, nur das Kontingent pro Feed ließ ihn gehen. Die Einstellung ist nun eine Aufbewahrungsgrenze: Bei jeder Synchronisation werden Artikel, die älter als das Fenster sind, aus der App gelöscht (Favoriten und „Später lesen“ bleiben erhalten, wie Artikel ohne Datum). Der Hilfetext der Einstellung sagt es."
    ),
    "2026-11-12|00:57|FreshRSS : serveur personnel pris en charge" to ChangelogTranslation(
    "FreshRSS: eigener Server unterstützt",
    "- Ein dritter Aggregator: FreshRSS, selbst gehostet. Er verbindet sich über die Adresse seines Servers, einen Benutzernamen und ein Passwort (Konten → Mit einem FreshRSS-Server verbinden), die gegen das Token seiner Google-Reader-API getauscht werden — das für den Benutzer aktiv sein muss; das Passwort wird nicht aufbewahrt. Alles andere ist mit Inoreader gemeinsam: Ordner, Abonnements, Artikel, gesendetes Gelesen/Ungelesen, umkehrbares Massenmarkieren, Miniaturbilder und Bilder, Abgleich, gemeldete abgelaufene Sitzung mit Rückkehr zu Konten. Der Stern von PressIA schreibt in die Favoriten des Servers, und der Favoriten-Bildschirm gewinnt das Set „Favoriten - FreshRSS“. Ein Server ohne Zertifikat wird mit „http://“ vor der Adresse eingegeben."
    ),
    "2026-11-12|00:10|Recherche de l'écran À propos : termes surlignés" to ChangelogTranslation(
    "Suche auf dem Über-Bildschirm: hervorgehobene Begriffe",
    "- Die Suche behält ein Thema, sobald sein Titel oder seine Zusammenfassung den Begriff enthält, und der Begriff ist dort nun hervorgehoben — alle Vorkommen, Groß-/Kleinschreibung ignoriert. Man sieht also auf einen Blick, warum ein Thema da ist, da das Wort manchmal erst am Ende des Absatzes erscheint. Die Hervorhebung folgt dem Theme und dem gewählten Hintergrund."
    ),
    "2026-11-12|00:02|Import et export OPML des flux locaux" to ChangelogTranslation(
    "OPML-Import und -Export der lokalen Feeds",
    "- Der Sicherungs-/Wiederherstellungsbildschirm importiert und exportiert eine OPML-Datei, das Austauschformat für RSS-Abonnements (Feedly, Inoreader, FreshRSS). Jeder Feed der Datei wird ein lokaler Feed, einsortiert in seinen Ordner — bei Bedarf angelegt — und seine erste Synchronisation folgt dem Import. Ein bereits abonnierter Feed — bei einem Konto wie lokal, auch anders geschrieben — bleibt unverändert und wird mitgezählt, sodass das erneute Importieren des Exports eines verbundenen Dienstes keine Doppelten erzeugt. Der Export schreibt die lokalen Feeds nach Ordner gruppiert, mit maskierten XML-Entities: Die Abonnements eines Kontos stehen nicht darin, da der Dienst sie bereits exportieren kann."
    ),
    "2026-11-11|23:36|Rappel de sauvegarde quand des réglages ont changé" to ChangelogTranslation(
    "Backup-Erinnerung, wenn sich Einstellungen geändert haben",
    "- Beim Start erscheint ein Dialog „Denk ans Sichern“, wenn sich die Einstellungen seit dem letzten Export oder Import geändert haben (andernfalls seit der Installation), höchstens einmal im Monat. Eine Neuinstallation zeigt nichts an: Der Zustand beim ersten Start dient als Referenz, und die Erinnerung wartet auf eine echte Änderung. Der Fingerabdruck der Einstellungen gehört zum Gerät (gesicherte Optionen, ohne Tokens und Sitzungszustand); Exportieren oder Importieren setzt die Referenz zurück, ein Backup bringt die Erinnerung also zum Schweigen."
    ),
    "2026-11-11|23:05|Journal des modifications : en-tête allégé" to ChangelogTranslation(
    "Änderungsprotokoll: schlankerer Kopf",
    "- Die Seite öffnet direkt mit der Anzahl der Änderungen: Titel, installierte Version mit Build-Datum und der Hinweis „Tippe auf die Versionsnummer…“ entfallen. Die Version bleibt dort erreichbar, wo man sie angetippt hat (unten im Drawer, Bildschirm „Info“), und die Anzahl der Änderungen steht weiterhin oben auf der Seite."
    ),
    "2026-11-11|23:05|Sauvegarde : un fichier d'un format plus récent est refusé" to ChangelogTranslation(
    "Sicherung: Eine Datei in neuerem Format wird abgelehnt",
    "- Die Sicherungsdatei trägt seit jeher ihre Formatversion („backupVersion“), aber niemand las sie: Eine ältere Version der App stellte eine neuere Datei still und unvollständig wieder her, weil unbekannte Abschnitte und Einstellungen einfach ignoriert wurden. Das Format wird nun beim Öffnen geprüft: Über das hinaus, was diese Version lesen kann, wird der Import mit einer klaren Meldung abgelehnt statt teilweise angewendet, und diese Meldung nennt sowohl die Version, die die Datei geschrieben hat, als auch die aktuelle Version („Sicherung von Version 1.9 (Format 2); diese Version (1.6) kann sie nicht lesen“). Eine Datei ohne dieses Feld wird weiterhin akzeptiert (Dateien von vor der Versionierung gelten als Version 1). Die automatische Kopie wird schlicht nicht neu importiert. Für Dateien im aktuellen Format ändert sich nichts."
    ),
    "2026-11-11|23:05|Avertissements de compilation corrigés" to ChangelogTranslation(
    "Compiler-Warnungen behoben",
    "- Alle dreißig Compiler-Warnungen sind behandelt: Symbole auf ihre „AutoMirrored“-Varianten umgestellt (Zurück-Pfeil, Readability, Liste, Rückgängig, in einem Browser öffnen, in einen Ordner verschieben) — sie spiegeln sich von selbst bei Rechts-nach-links-Leserichtung —, `KeyboardOptions` mit `autoCorrectEnabled` aufgebaut, `LocalLifecycleOwner` aus `lifecycle-runtime-compose` gelesen und Opt-in dort erklärt, wo der Code bewusst eine experimentelle API nutzt (Coil-Disk-Cache, `flatMapLatest`). Eine Bedingung, die im Video-Vollbild immer wahr geworden war, entfällt. Auf dem Bildschirm ändert sich nichts."
    ),
    "2026-11-11|23:05|Miniatures orphelines : nettoyage à chaque synchronisation" to ChangelogTranslation(
    "Verwaiste Miniaturbilder: Aufräumen bei jeder Synchronisierung",
    "- Dateien in `filesDir/thumbs`, die kein Artikel mehr beansprucht (Feed-Bild ersetzt, Download-Durchlauf unterbrochen, Artikel außerhalb der ohnehin bereinigenden Pfade entfernt), sammelten sich bis zum nächsten Quota-Überlauf. `gcThumbs()` läuft nun am Ende jeder Synchronisierung, sobald die Artikeltabelle aktuell ist, und das Protokoll nennt die Anzahl entfernter Dateien. Beim ersten Durchlauf gemessen: 10 Dateien."
    ),
    "2026-11-11|23:05|Suppression d'un compte : ses favoris partent avec lui" to ChangelogTranslation(
    "Konto löschen: Seine Favoriten gehen mit",
    "- Artikel in der „Read later“-Tabelle eines gelöschten Kontos behielten die Dienst-Markierung: Die eines noch abonnierten Feeds (anderes Konto, lokaler Feed) blieben in „Alle Favoriten“, und das Set des Dienstes verschwand mangels Konto aus der Auswahl — sie waren also nirgends mehr erreichbar. Das Löschen des Kontos entfernt nun die Markierung seines Dienstes (`clearLaterOf`). Auf einer Kopie der Datenbank geprüft: 20 Favoriten → 18, die beiden Inoreader-Artikel entfernt."
    ),
    "2026-11-11|23:05|Miniatures : les images transparentes gardent leur PNG" to ChangelogTranslation(
    "Miniaturbilder: Transparente Bilder behalten ihr PNG",
    "- Ein Bild, dessen Pixel wirklich transparent sind (Logos, Illustrationen), wird nun als PNG gespeichert, statt auf Weiß in JPEG abgeflacht zu werden; die übrigen bleiben JPEG — ein Foto, das als opakes RGBA-PNG geliefert wird, wäre zehnmal schwerer. Beide Endungen bestehen im Cache nebeneinander (`<Fingerabdruck>.jpg` oder `.png`): Suche und Aufräumen verwaister Dateien kennen beide. Auf dem Emulator mit einem lokal ausgelieferten transparenten Logo geprüft: Miniatur „.png“ mit 264 Byte; ein opakes PNG aus demselben Satz bleibt „.jpg“."
    ),
    "2026-11-11|23:05|Balayage d'un article à l'autre : la suite des voisins se charge au besoin" to ChangelogTranslation(
    "Von Artikel zu Artikel wischen: Weitere Nachbarn werden bei Bedarf geladen",
    "- Die Wisch-Nachbarn endeten beim 400. Artikel des Bereichs, während die Liste bis zu 2000 zeigt: Jenseits dieser Grenze meldete die Geste „kein älterer Artikel“ und kehrte zur Liste zurück. Bei Annäherung ans Ende wird der nächste Satz angefordert (400 weitere Kennungen, die Abfrage liest nur Kennungen) bis zum Limit der Liste. Bei den ersten Artikeln ändert sich nichts."
    ),
    "2026-11-11|23:05|Liste d'articles paginée : plus de plafond à 2000" to ChangelogTranslation(
    "Seitenweise Artikelliste: kein Limit mehr bei 2000",
    "- Die Liste lädt nun 200 Artikel und dann die nächste Seite bei Annäherung ans Ende (Hauptfeed wie Favoriten), statt alles auf einmal bis 2000 zu laden. Eine große Bibliothek bleibt so in Abschnitten im Speicher, und das Wischen von Artikel zu Artikel geht so weit, wie der Bereich reicht. Ein Wechsel des Feeds, des Ungelesen-Filters oder der Favoriten-Menge beginnt wieder auf der ersten Seite."
    ),
    "2026-11-11|23:05|Vidéo : le lecteur ne se compose qu'à l'appui" to ChangelogTranslation(
    "Video: Der Player wird erst beim Antippen komponiert",
    "Der Videoblock folgte zwei Logiken: Das YouTube-iframe komponierte von Anfang an `YoutubePlayer` (mit eigenem Zustand „Wiedergabe gestartet“ und eigenem Poster), während eine Mediendatei auf den Tipp in `VideoPlayer` wartete. `VideoPlayer` trägt nun das Poster und den einzigen Wiedergabezustand für beide Fälle, und `YoutubePlayer` wird — und damit WebView und Einbettungsseite — erst komponiert, wenn der Block angetippt wird. Ein Video, das niemand ansieht, lädt nichts mehr. Der Titel unter dem Video wird weiterhin vor dem Tipp angezeigt (er öffnet YouTube), und seine Anfrage ist dieselbe wie zuvor."
    ),
    "2026-11-11|01:37|Balayages haut et bas dans un article : action réglable, navigation par défaut" to ChangelogTranslation(
    "Wischen nach oben und unten im Artikel: einstellbare Aktion, Navigation als Standard",
    "- Am Ende eines Artikels öffnet ein Wischen nach oben den älteren Artikel; am Anfang öffnet ein Wischen nach unten den neueren. Anderswo scrollt die Geste weiter durch den Artikel: Sie zählt erst, wenn der Rand erreicht ist.\n" +
        "- Diese beiden Richtungen sind wie das Wischen nach links und rechts einstellbar (Einstellungen → In einem Artikel): älterer Artikel, neuerer Artikel, Favoriten, Gelesen/Ungelesen, Teilen, Instapaper, Suche oder Keine. Gibt es in dieser Richtung keinen Nachbarartikel, sagt eine Meldung das, und Zurückgehen führt zur Liste, wie beim Wischen nach links und rechts."
    ),
    "2026-11-11|01:11|Images : menu d'appui long (copier l'image), zoom au double appui dans la visionneuse" to ChangelogTranslation(
    "Bilder: Langdruckmenü (Bild kopieren), Zoom per Doppeltipp in der Ansicht",
    "- Sowohl im Artikel als auch im bildschirmfüllend geöffneten Bild öffnet ein langer Druck auf ein Bild ein Menü: „Bild kopieren“, „Teilen“ und „Im Internet suchen“ (Google Lens, das vom Bild aus sucht). „Bild kopieren“ legt das Bild selbst in die Zwischenablage, und „Teilen“ sendet die Bilddatei: Sie wird wie ein Foto eingefügt oder versendet, ohne über ihre Adresse zu gehen. Ein einfacher Tipp öffnet das Bild weiterhin bildschirmfüllend, und der Doppeltipp behält seine Aktion.\n" +
        "- Ansicht: Ein Doppeltipp zoomt (2,5×), ein zweiter Doppeltipp zoomt zurück, und ein gehaltener und dann gezogener Doppeltipp stellt den Zoom mit dem Finger ein, bis er losgelassen wird. Das Verschieben eines gezoomten Bildes folgt nun dem Finger: Bei 5× musste man fünfmal weiter ziehen (gemessen: 300 px Finger = 300 px Bild)."
    ),
    "2026-11-11|00:14|Inoreader : tout marquer lu réversible, étoile = « Read later », Favoris par compte" to ChangelogTranslation(
    "Inoreader: alles als gelesen markieren umkehrbar, Stern = „Read later“, Favoriten pro Konto",
    "- „Alles als gelesen markieren“ nutzt nicht mehr das „alles als gelesen“ der Inoreader-API: Letzteres verschiebt die Grenze des Feeds, und der Dienst weigert sich danach, einen älteren Artikel wieder zu öffnen, sodass das Rückgängigmachen nur bis zur nächsten Synchronisierung hielt. Die ungelesenen Artikel im Bereich werden serverseitig in Stapeln als gelesen markiert: „Rückgängig“ (Plakette unten oder Pfeil in der Leiste) öffnet sie auch bei Inoreader wieder, und Etiketten kosten einen Aufruf pro Warteschlangenseite statt einen pro Artikel.\n" +
        "- Ein als Favorit markierter Inoreader-Artikel wandert in die „Read later“-Tabelle des Kontos (das Etikett „starred“, das die Inoreader-Website „Read later“ nennt); ihn zu entfernen entfernt ihn auch dort, und die Tabelle kommt bei der Synchronisierung herunter. Ein auf der Website gesetzter Stern erscheint also in den Favoriten und umgekehrt. Favoriten lokaler Feeds bleiben lokal.\n" +
        "- Der Favoriten-Filter unterscheidet „Später lesen - Feedly“ und „Später lesen - Inoreader“: Jede Tabelle zeigt nur die Artikel ihres Kontos, auch die eines abbestellten Feeds. Der Eintrag erscheint nur, wenn das Konto verbunden ist, und das Trennen bringt den Filter auf „Alle Favoriten“ zurück, die weiterhin die Vereinigung der PressIA-Sterne und der Tabellen bleibt.\n" +
        "- Die Herkunft der Tabelle wird mit dem Artikel gespeichert (Datenbank-Update): Die nächste Synchronisierung importiert jede Tabelle einmal neu, um sie zu setzen."
    ),
    "2026-11-10|14:14|Téléchargement des images : le compteur avance même quand une image échoue" to ChangelogTranslation(
    "Bilddownload: Der Zähler läuft auch weiter, wenn ein Bild fehlschlägt",
    "- Synchronisierung, Schritt „Bilder werden geladen… n/gesamt“: Der Zähler lief nur bei erfolgreichen Bildern weiter. Er blieb also bei der Anzahl der Erfolge („42/78“) stehen, während die übrigen Bilder ihre Zeitlimits ausschöpften (30 s pro Bild, sechs gleichzeitig) — die Synchronisierung wirkte blockiert, obwohl sie vorankam. Jedes abgeschlossene Bild zählt nun, auch Fehlschläge, und der Zähler erreicht immer das Gesamtergebnis; nicht abgerufene Bilder werden weiterhin am Ende der Synchronisierung mit Details gemeldet. Straffere Zeitlimits: 5 s, wenn das Bild nicht antwortet, 20 s insgesamt, wenn es antwortet, aber langsam lädt. Die Gesamtzahl selbst ist normal: Sie zählt Bilder (ein bis zwei pro Artikel), nicht Artikel."
    ),
    "2026-11-10|02:12|Délai de bascule réglable, progression des marquages groupés, version 1.x" to ChangelogTranslation(
    "Einstellbare Umschaltverzögerung, Fortschritt der Sammelmarkierungen, Version 1.x",
    "- Automatikmodus: Die Umschaltverzögerung wird eine Einstellung (1 bis 20 s, standardmäßig 3 s, statt fester 5 s). Wie der Schwellenwert gilt sie, sobald sie geändert wird — der Sensor-Listener wurde nur einmal registriert und behielt den alten Wert bis zum Neustart.\n" +
        "- Sammelmarkierung, die Artikel für Artikel läuft (Rückgängigmachen eines „alles als gelesen markieren“, Konto ohne Sammelmarkierung, Favoriten ausgenommen): Eine Leiste unten zeigt den Upload zum Server ab 10 Artikeln, ein Schritt pro Konto (Feedly, Inoreader). Sie beginnt nicht wieder bei null, wenn man während des Uploads abbricht, und noch nicht gesendete Markierungen werden storniert — der Server sieht sie nie.\n" +
        "- Version: Die Nummer steigt nun in Nebenversionen (1.1, 1.2…) statt im Patch 1.0.x."
    ),
    "2026-11-10|00:55|Menu de sélection au bon endroit, recherche complète, échecs de synchro détaillés" to ChangelogTranslation(
    "Auswahlmenü an der richtigen Stelle, vollständige Suche, detaillierte Sync-Fehler",
    "- Auswahlmenü: konstanter Abstand von 40 dp zum Finger, darüber, wenn Platz ist, sonst darunter — es verdeckt die angetippte Zeile nicht mehr. Compose 1.7 liefert ein um ~65 dp nach oben verschobenes Auswahlrechteck (auf dem Bildschirm gemessen), daher ein mehrere Zeilen zu hoch gesetztes Menü.\n" +
        "- Dasselbe Menü (kopieren, alles auswählen, suchen, übersetzen) dient auch „Info“ und dem Änderungsprotokoll, deren Text auswählbar wird.\n" +
        "- Suche: Ergebnisse kommen beim Scrollen seitenweise zu 200 (der Zähler zeigt „200+“, solange weitere übrig sind); der Zustand (Abfrage, Bereich, Option) übersteht das Öffnen eines Artikels; die Wahl eines Bereichs schließt das Panel und startet die laufende Suche neu; das Auge meldet „Nur ungelesene“ oder „Alle Ergebnisse“; nach einer Sammelmarkierung bleibt „Rückgängig“ sichtbar, auch wenn gelesene Artikel ausgeblendet sind, und stellt die Liste wieder her.\n" +
        "- Ende der Synchronisierung: Ein Fehler pro Konto (abgelaufene Sitzung, Quota, Netzwerk) wird behalten und benannt, und die Schaltfläche „Details ansehen“ öffnet einen Dialog, der die fehlgeschlagenen Konten und die nicht abgerufenen Bilder auflistet.\n" +
        "- Artikelkopf: Das Konto (Feedly, Inoreader, Lokal) steht neben dem Feed-Namen, in Dunkelgrau — der Feed-Name bleibt in der Primärfarbe.\n" +
        "- Artikelminiatur: Das erste angehängte Bild wird behalten (bisher gewann das letzte, entgegen der Feed-Reihenfolge).\n" +
        "- Artikelwischen: Die Nachbarliste ist auf 400 Kennungen begrenzt, wie die angehefteten Artikel der Sitzung.\n" +
        "- WorkManager wird entfernt: Nichts plant mehr eine Synchronisierung (sie läuft nur bei geöffneter App)."
    ),
    "2026-11-09|00:05|Feedly sans plafond, images par priorité, extraction neutre" to ChangelogTranslation(
    "Feedly ohne Obergrenze, Bilder nach Priorität, neutrale Extraktion",
    "- Feedly „alles als gelesen markieren“: Die Aufzählung der ungelesenen läuft bis zur Erschöpfung (keine 5000er-Grenze mehr) — ein Feed oder das ganze Konto darüber hinaus ließ die ältesten serverseitig ungelesen, die bei der nächsten Synchronisierung wieder geöffnet wurden.\n" +
        "- Bilder: Die Warteschlange folgt der Priorität — neuester Artikel zuerst, seine Miniatur, dann die Bilder seines Textes — statt aller Miniaturen und dann aller Texte.\n" +
        "- Readability-Extraktion: kein „google.com“-Referer-Header mehr (er hatte keinen Zweck); der YouTube-Titel (oEmbed) läuft über den gemeinsamen Client, mit einem Gesamt-Timeout statt keinem.\n" +
        "- Feedly: Die Konto-Kennung wird pro Token zwischengespeichert, nicht mehr in einem einzigen Feld, das nie gefüllt wurde und zwei Konten vermischt hätte."
    ),
    "2026-11-08|23:36|Images : détail des échecs, SVG, plafond de taille" to ChangelogTranslation(
    "Bilder: Fehlerdetails, SVG, Größenlimit",
    "- Ende der Synchronisierung: „Bilder nicht abgerufen: 3 Bilder“ mit einer Schaltfläche „Details ansehen“ — Feed, Artikel, Ursache und Adresse jedes Bildes, scrollende Liste mit Anzeiger; das Antippen einer Adresse kopiert sie (und der Dialog bestätigt es). Der Hinweis bleibt 5 s, wenn er diese Schaltfläche trägt.\n" +
        "- Ursache jedes Fehlschlags: HTTP-Code, Zeitüberschreitung, Host nicht gefunden, Verbindung getrennt, Bild zu schwer, leeres oder unlesbares Bild.\n" +
        "- SVGs werden unterstützt: Miniaturen, Textbilder und Favicons.\n" +
        "- Limit von 10 MB für jedes Bild (Text eingeschlossen) und 30 s Gesamt-Timeout: Die 30-MB-Originale mancher CDNs werden abgeschnitten und als „Bild zu schwer“ gemeldet, statt als „Zeitüberschreitung“ zu enden."
    ),
    "2026-11-08|11:15|Inoreader : « tout marquer lu », jeton de renouvellement, À propos" to ChangelogTranslation(
    "Inoreader: „alles als gelesen markieren“, Refresh-Token, Info",
    "- „Alles als gelesen markieren“ läuft nun über die Schaltfläche der Website: Sammelmarkierung bei Inoreader, ein Aufruf pro Feed, das ganze Konto für die Ansicht „Alle Artikel“ — der Server ist sofort aktuell.\n" +
        "- OAuth-Token-Erneuerung: Das von Inoreader zurückgegebene Refresh-Token wird immer übernommen; ohne neues Token bleibt das alte gültig (RFC 6749).\n" +
        "- Info: Inoreader erscheint in der Vorstellung und in den Funktionen (Sammelmarkierung, Gelesen-/Ungelesen-Status) mit seiner Grenze — ein Rückgängigmachen einer Sammelmarkierung bleibt lokal, die Website öffnet keinen älteren Artikel wieder."
    ),
    "2026-11-08|10:30|Nommage des APK : PressIA-<version>-<type>-<date>.apk" to ChangelogTranslation(
    "APK-Benennung: PressIA-<version>-<typ>-<datum>.apk",
    "Debug- und Release-APKs tragen nun einen aussagekräftigen Namen mit Versionsnummer, Typ (debug/release) und Build-Datum (z. B. PressIA-1.0.49-release-20261108.apk). Umgesetzt über die Task renameApks, die in build.gradle.kts an assemble* angebunden ist."
    ),
    "2026-11-08|01:37|Thème auto sur la lumière, Réglages réorganisés, action Recherche, compte dans les menus" to ChangelogTranslation(
    "Automatisches Thema nach Licht, neu geordnete Einstellungen, Aktion Suche, Konto in den Menüs",
    "- Automatikmodus: Mit einem Helligkeitssensor folgt das Thema dem Umgebungslicht im Verhältnis zu einem einstellbaren Schwellenwert (Einstellungen → Anzeige, standardmäßig 1 Lux, Regler 0–200 Lux mit live angezeigter aktueller Helligkeit): bei diesem Wert oder darunter dunkel; darüber hell. Es startet dunkel, bis der Sensor gesprochen hat, die erste Messung gilt sofort beim Start, und spätere Änderungen warten 5 Sekunden mit stabilen Bedingungen in beide Richtungen — Wechsel zu dunkel wie zurück zu hell. Ohne Sensor gilt das Systemthema wie bisher.\n" +
        "- Einstellungen: zwei klare Blöcke, „Artikellisten“ und „In einem Artikel“ — die Aktionssymbole des Artikelbildschirms wandern in den zweiten.\n" +
        "- Aktion „Suche“ überall dort, wo eine Aktion gewählt wird (Kurzbefehl-Taste, Wischen, Doppeltipp, vertikales Wischen); sie öffnet die Suche im Feed des Artikels, und das Suchsymbol wird oben in die Standard-Aktionssymbole aufgenommen.\n" +
        "- Langdruckmenü eines Ordners, eines Feeds oder eines Artikels: Eintrag „Suche“ mit dem Bereich der Zeile; die Einträge des Artikelmenüs tragen ihr Symbol (Lupe, Pfeile nach oben/unten).\n" +
        "- Das Konto des Feeds (oder „Lokal“) erscheint oben in diesen Menüs und im Artikel am Feed-Namen mit „-“ angehängt, gleiche Schrift und Farbe („Mediapart - Feedly“) — nur wenn mehrere Konten oder lokale Feeds nebeneinander bestehen; sonst entfällt der Hinweis."
    ),
    "2026-11-08|00:24|Images : délai réseau ramené à 10 secondes" to ChangelogTranslation(
    "Bilder: Netzwerk-Timeout auf 10 Sekunden gesenkt",
    "Bilddownloads warteten bis zu 30 s (Gesamtzeit), bevor sie aufgaben: Ein einziges totes Bild hielt den Durchlauf und die Synchronisierung auf. Miniaturen (`ThumbStore`) wie Textbilder und Favicons (OkHttp-Client von Coil) sind nun auf 10 s bei Verbindung, Lesen und insgesamt begrenzt; ein Bild, das nicht antwortet, zählt als Fehlschlag, und sein Feed wird in der Abschlussmeldung genannt."
    ),
    "2026-11-08|00:15|Images en timeout : les flux concernés sont nommés, la synchro reste réussie" to ChangelogTranslation(
    "Bilder mit Timeout: Die betroffenen Feeds werden genannt, die Synchronisierung bleibt erfolgreich",
    "Ein Bild, das nicht ankommt (Timeout, 404…), lässt die Synchronisierung nicht mehr als Fehlschlag gelten: Da die Artikel und der Rest durchgelaufen sind, wird der Zeitpunkt der letzten Synchronisierung normal aktualisiert, und die Abschlussmeldung nennt die Feeds, denen ein Bild fehlt („Bilder nicht abgerufen: FrAndroid, …“, vier Namen, dann „und N weitere Feeds“). Der Bilddurchlauf selbst blockiert nicht: Ein unerwarteter Fehler wird gemeldet, ohne die Synchronisierung zu unterbrechen."
    ),
    "2026-11-07|23:31|Vue liste : le bouton de raccourci reste à droite sur un article sans image" to ChangelogTranslation(
    "Listenansicht: Die Kurzbefehl-Taste bleibt bei einem Artikel ohne Bild rechts",
    "Bei einem Artikel ohne Bild verschob die Listenansicht den Gelesen-/Ungelesen-Punkt an die Stelle des Bildes und entfernte die Kurzbefehl-Taste vom rechten Rand. Der leere Platz zeigt nun das Favicon des Feeds (wie Karten- und Kompaktansicht), und die Kurzbefehl-Taste behält ihre Position rechts, unabhängig von der Einstellung (gelesen/ungelesen, Favoriten, Teilen, Instapaper)."
    ),
    "2026-11-07|23:15|Réglages encadrés et note replacée ; la recherche suit la vue des articles" to ChangelogTranslation(
    "Umrahmte Einstellungen und verschobener Hinweis; die Suche folgt der Artikelansicht",
    "- Jede Einstellung steht nun in einem dünnen Rahmen, mit Beschriftung, Option und Erklärung: Die Seite ist auf einen Blick lesbar, ohne einen Schalter mit dem Nachbarabsatz zu verwechseln.\n" +
        "- Der Hinweis „Eine einzige Lautstärkeeinstellung…“ eröffnete mitten unter den Sync-Schaltern; er ist unter den Titel seines Abschnitts gerückt, wo er die weiter unten eingestellte Lautstärke und Häufigkeit ankündigt.\n" +
        "- Die Suchergebnisse folgen der in den Einstellungen gewählten Ansicht (kompakt, Liste, Karte, Magazin), statt immer als Liste zu erscheinen."
    ),
    "2026-11-07|22:56|Liste d'articles : plus de fermeture sur un article au corps énorme (CursorWindow)" to ChangelogTranslation(
    "Artikelliste: kein Absturz mehr bei einem Artikel mit riesigem Text (CursorWindow)",
    "Android liest SQLite-Ergebnisse in einem Fenster von etwa 2 MB: Ein einziger Artikel, dessen HTML diese Größe überschritt, machte die ganze Abfrage unlesbar — „Couldn't read row 54, col 0 from CursorWindow“ —, und die App schloss sich beim Anzeigen der Liste. HTML ist nun beim Schreiben auf 300.000 Zeichen begrenzt (Feed-Text wie Readability-Extraktion), und eine Migration kürzt einmal die bereits gespeicherten Texte, für bereits betroffene Telefone."
    ),
    "2026-11-07|22:44|Un flux local déjà abonné est reconnu quelle que soit l'écriture de l'URL" to ChangelogTranslation(
    "Ein bereits abonnierter lokaler Feed wird unabhängig von der Schreibweise der URL erkannt",
    "Der Vergleich lief über die exakte URL: Dieselbe Adresse mit „http://“ statt „https://“, mit oder ohne „www.“, mit einem zusätzlichen Schrägstrich am Ende oder anderer Groß-/Kleinschreibung wurde als neuer Feed angenommen — zwei Zeilen für einen einzigen Feed, zwei Downloads und doppelte Artikel in den Listen. Der Vergleichsschlüssel (feedUrlKey) ignoriert Schema, führendes „www.“, abschließende Schrägstriche und Groß-/Kleinschreibung: „HTTP://MiniMachines.NET/Feed/“ und „https://www.minimachines.net/feed“ sind derselbe Feed. Port, Pfad und Parameter bleiben im Schlüssel (klein geschrieben): Zwei verschiedene Feeds desselben Hosts bleiben getrennt."
    ),
    "2026-11-07|22:27|Ajout d'un flux local dans un dossier fusionné : plus de plantage" to ChangelogTranslation(
    "Lokalen Feed in einen zusammengeführten Ordner hinzufügen: kein Absturz mehr",
    "Das Hinzufügen schrieb den gewählten Ordner unverändert in subscriptions.categoryId, während ein zusammengeführter Ordner keine Kennung in der Datenbank hat („merged:informatique“): Der Fremdschlüssel verweigerte das Schreiben, und die App schloss sich (SQLiteConstraintException). Das Hinzufügen läuft nun über das gemeinsame Verschieben (moveFeedsToFolder), das den echten Ordner des Feeds findet und ihn lokal anlegt, wenn er nur bei einem Konto existiert; eine unbekannt gewordene Kennung bewirkt einfach nichts mehr, statt die Datenbank abstürzen zu lassen."
    ),
    "2026-11-07|21:34|Accueil : espace sous le dernier flux ; flux local déjà abonné ; synchro locale nommée" to ChangelogTranslation(
    "Startseite: Abstand unter dem letzten Feed; bereits abonnierter lokaler Feed; benannte lokale Synchronisierung",
    "- Startseite: 72 dp Abstand am Ende der Liste, der letzte Feed läuft nicht mehr unter die Auf/Ab-Tasten.\n" +
        "- Lokalen Feed hinzufügen: Eine bereits abonnierte URL bewirkt nichts mehr (kein Ordnerverschieben, keine Neusynchronisierung) und sagt es (Toast unter Konten, Meldung unter dem Feld).\n" +
        "- Synchronisierung lokaler Feeds: Der Hinweis nennt den empfangenen Feed laufend („Artikel werden empfangen… (lokale Feeds 2/3: MiniMachines.net)“) und zeigt die Anzahl heruntergeladener Bilder, wie bei den Aggregatoren.\n" +
        "- AGENTS.md: vollständiger Pfad des JDK 17 (die Kopie 17.0.20.1 hat kein javac mehr)."
    ),
    "2026-11-07|16:15|Marquer lu : la file montante se vide enfin (réponses texte d'Inoreader)" to ChangelogTranslation(
    "Als gelesen markieren: Die Upload-Warteschlange leert sich endlich (Textantworten von Inoreader)",
    "Die beiden Inoreader-Aufrufe, die im Klartext antworten — edit-tag („OK“) und das CSRF-Token —, waren als String deklariert und damit dem JSON-Konverter übergeben: Jeder Push eines Gelesen scheiterte mit JsonDecodingException, obwohl der Server die Markierung angewendet hatte. Die Zeile blieb in der Warteschlange, bei jeder Synchronisierung erneut versucht, ohne je abzuschließen, und das lokale Gelesen wurde von der nächsten Synchronisierung zurückgenommen. edit-tag gibt nun nichts mehr zurück (Unit), und das CSRF-Token wird als Text gelesen; ein fehlgeschlagener Push wird nun protokolliert, statt stumm zu bleiben. Live auf einer Inoreader-Cookie-Sitzung beobachtet."
    ),
    "2026-11-07|00:21|Dossiers et date de synchro perdus à chaque relance (copie automatique)" to ChangelogTranslation(
    "Ordner und Sync-Datum bei jedem Neustart verloren (automatische Kopie)",
    "Die automatische Kopie wurde bei jedem Start neu importiert, sobald weder lokaler Feed noch Favorit vorhanden war — der Fall eines einzelnen Feedly-Kontos. Da sie nur die lokalen Ordner enthält, verlor jeder Feed des Kontos seinen Ordner (alle fielen in „Feeds ohne Ordner“), und das Datum der letzten Synchronisierung sprang zurück auf „Nie synchronisiert“; die nächste Synchronisierung setzte sie wieder ein. Sie wird nun nur neu importiert, wenn die Datenbank wirklich leer ist (kein Abonnement, kein Favorit), und die Datei enthält nun nur noch lokale Feeds."
    ),
    "2026-11-06|23:46|À propos à jour, journal plus large" to ChangelogTranslation(
    "Info aktualisiert, breiteres Protokoll",
    "Der Bildschirm „Info“ nennt DeepSeek 4.1 Flash und gibt Android 8.0 (API 26) als Minimum an. Die Übersicht „Funktionen und Regeln“ wurde überarbeitet und ergänzt: Synchronisierung in der eingestellten Häufigkeit, solange die App geöffnet ist, Formatierung und Tabellen des Artikels, YouTube-Videos und iframes, die kein Video sind, Wischen, das der Liste folgt, aus der man kommt (Favoriten, Suche, Duplikate), Feedly-Regel der 31 Tage, Google-Sicherung, Statistiken, Inoreader-Zugangsdaten und lokale Feeds über HTTP. Im Änderungsprotokoll entfällt die Anzahl der Änderungen pro Version, und die Datumsspalte wird zugunsten des Textes schmaler."
    ),
    "2026-11-06|23:31|Compose 1.7.8 et Material3 1.3.2 (plafond du SDK 34)" to ChangelogTranslation(
    "Compose 1.7.8 und Material3 1.3.2 (Obergrenze SDK 34)",
    "Compose geht von 1.7.4 auf 1.7.8 (BOM 2025.03.01) und Material3 von 1.3.1 auf 1.3.2, die Material-Symbole folgen mit 1.7.8 (letzte veröffentlichte Version). Das ist das Maximum, das mit compileSdk 34 kompatibel ist: Compose 1.8 verlangt SDK 35, Compose 1.12 SDK 37 und AGP 9.1. Kotlin, AGP, Gradle und targetSdk bleiben unverändert, daher ist keine Verhaltensänderung zu erwarten."
    ),
    "2026-11-06|22:58|File montante vidée jusqu'au bout, balayage Recherche et Doublons, plafonds" to ChangelogTranslation(
    "Upload-Warteschlange bis zum Ende geleert, Wischen in Suche und Duplikaten, Obergrenzen",
    "Die Warteschlange ausstehender Änderungen hat keine Seitengrenze mehr: Sie wird gepusht, bis sie leer ist (eine große Sammelmarkierung bleibt nicht mehr zu drei Vierteln ausstehend). Das Wischen von einem aus Suche oder Duplikaten geöffneten Artikel folgt nun der Liste dieses Bildschirms, wie bei den Favoriten. YouTube-Videotitel werden in einem begrenzten Cache (200) gehalten, statt sich anzusammeln. Ein Feed oder eine Seite, deren angekündigte Größe die Obergrenze überschreitet, wird abgelehnt, bevor sie überhaupt heruntergeladen wird. Das Änderungsprotokoll wird nun erst beim Öffnen seiner Seite aufgebaut."
    ),
    "2026-11-06|22:18|Sauvegarde Google des données locales, balayage des favoris et nettoyages" to ChangelogTranslation(
    "Google-Sicherung der lokalen Daten, Wischen in den Favoriten und Aufräumarbeiten",
    "Die Google-Sicherung behält die Konto-Tokens, aber nicht mehr den Artikelinhalt: Datenbank (HTML) und Miniaturbilder sind ausgeschlossen, sonst ließen die 25 MB Quota die ganze Sicherung scheitern. Lokale RSS-Feeds, PressIA-Favoriten und die Gelesen-Stände dieser Feeds werden in eine kleine Datei (files/sauvegarde-auto.json) kopiert, bei jedem Wechsel in den Hintergrund und nach jeder Synchronisierung neu geschrieben und dann beim ersten Start nach einer Wiederherstellung neu importiert; die Sync-Schutzmarken der alten Datenbank werden zurückgesetzt, sonst galt der erste Durchlauf als „aktuell“ und wurde übersprungen. Das Wischen von einem aus den Favoriten geöffneten Artikel folgt nun der Favoritenliste (es ging zurück, statt zum nächsten Favoriten zu wechseln). Aufräumarbeiten: zwei tote JavaScript-Hooks des YouTube-Players, vier DAO-Methoden ohne Aufrufer, drei ungenutzte Paging-Abhängigkeiten, unmögliche Kennung für den leeren Ordner (NUL statt leerem String) und readCapped nach data/Bytes.kt verschoben. Die Wiederherstellung einer großen Favoritenmenge wird in Pakete zu 500 aufgeteilt (SQLite-Variablenlimit älterer Android-Versionen)."
    ),
    "2026-11-06|19:37|Texte barré des articles" to ChangelogTranslation(
    "Durchgestrichener Artikeltext",
    "Durchgestrichener Text wird als solcher angezeigt: Tags <s>, <del> und <strike> der Feeds sowie der Inline-Stil line-through. Beide Linien (Unterstrichen und Durchgestrichen) kombinieren sich im selben Bereich."
    ),
    "2026-11-06|19:25|Soulignement des articles" to ChangelogTranslation(
    "Unterstreichung in Artikeln",
    "Unterstrichener Text wird als solcher angezeigt: Tags <u> und <ins> der Feeds sowie der Inline-Stil text-decoration: underline. Die Formatierung zerteilt den Satz nicht: Sie ist ein Bereich des Textes, wie fett und kursiv."
    ),
    "2026-11-06|10:44|Iframe non vidéo, tableaux lisibles et surlignage" to ChangelogTranslation(
    "Iframe ohne Video, lesbare Tabellen und Hervorhebung",
    "Ein Artikel-iframe wird nicht mehr für ein Video gehalten: Nur YouTube, Vimeo, Dailymotion und Twitch ergeben einen Player, die anderen (Karte eines anderen Artikels, Formular, Kommentare) erscheinen als Link. Eine Tabelle hat nun eine Kopfzeile auf kräftigerem Hintergrund und abwechselnd schattierte Zeilen. Die Hervorhebung der Artikel (<mark>-Tag) wird in der Themenfarbe dargestellt."
    ),
    "2026-11-06|08:04|Balises HTML des articles, extraction Next et échec Readability" to ChangelogTranslation(
    "HTML-Tags der Artikel, Next-Extraktion und Readability-Fehlschlag",
    "Das Feed-HTML wird besser dargestellt: Überschriften (h1 bis h6), fett, kursiv, Aufzählungen, Zitate und Bildunterschriften haben ihren Stil. Eine Tabelle ging bisher vollständig verloren; sie erscheint nun in Zeilen und Spalten, Kopfzeile eingeschlossen. Readability extrahiert den Text von Next-Artikeln, ohne die Kommentare beizumischen. Und wenn die Extraktion scheitert, bleibt der Artikel in seiner RSS-Feed-Version angezeigt, mit einer Meldung, die den Grund erklärt (Schutz der Website oder nicht erreichbare Seite) - statt den Text durch einen gekürzten Auszug zu ersetzen, und indem die Readability-Anheftung gelöst wird."
    ),
    "2026-11-05|09:53|Plafond de taille pour les flux et les pages d'articles" to ChangelogTranslation(
    "Größenlimit für Feeds und Artikelseiten",
    "Feed-Texte und Artikelseiten wurden vollständig in den Speicher geladen, ohne Obergrenze: acht Feeds parallel abgefragt, ein Server, der ein Archiv oder einen endlosen Text liefert, und die Synchronisierung starb mit OutOfMemory. Nun gilt dieselbe Grenze wie bei einer Miniatur - 5 MB für einen Feed, 8 MB für eine Artikelseite - und eine Überschreitung ist ein Abruffehler, der für den betroffenen lokalen Feed protokolliert wird."
    ),
    "2026-11-05|08:42|Minuterie de synchronisation au premier plan" to ChangelogTranslation(
    "Synchronisations-Timer im Vordergrund",
    "Die Rückkehr in den Vordergrund synchronisierte, aber eine im selben Bildschirm offen gelassene App synchronisierte ebenfalls nie: der Timer fehlte. Solange der Bildschirm sichtbar ist, schläft eine Schleife bis zum Fälligkeitstermin der Einstellung „Synchronisierungshäufigkeit“, geht dann durch dieselbe Tür (Option, Quellen und Aktualität erneut geprüft) und wartet auf das Ende des Durchlaufs. Sie stoppt, wenn die App in den Hintergrund geht; bei Häufigkeit „manuell“ synchronisiert sie nicht, bleibt aber auf einen Einstellungswechsel achten. Ein fehlgeschlagener Versuch wird nicht jede Minute wiederholt."
    ),
    "2026-11-05|08:11|Synchronisation au retour dans l'application" to ChangelogTranslation(
    "Synchronisierung bei Rückkehr in die App",
    "Die automatische Synchronisierung startete nur beim Erstellen der Activity: eine im Hintergrund gelassene und dann wieder geöffnete App (Prozess noch am Leben) synchronisierte nie, und „Letzte Synchronisierung“ konnte trotz einer Einstellung von zehn Minuten vom Vortag stammen. Jede Rückkehr in den Vordergrund geht jetzt durch dieselbe Tür — Option und Aktualitätsfenster erneut geprüft — und bricht eine bereits laufende Synchronisierung nicht ab."
    ),
    "2026-11-05|00:55|Vidéo : un seul lecteur, celui du site ; le retour fonctionne" to ChangelogTranslation(
    "Video: nur ein Player, der der Website; Zurück funktioniert",
    "Die Einstellung „YouTube-Videos“ verschwindet, und mit ihr der eigene Player: Das Video läuft jetzt auf der Einbettungsseite von YouTube, mit ihren eigenen Steuerelementen (Wiedergabe, Fortschrittsbalken, Qualität, Untertitel) — und es pausiert nicht mehr von selbst einige Sekunden nach dem Start, was die Wiedergabeseite tat (ihr Player hält sich für unsichtbar). Weitere Korrektur: Während das Video lief, wurde der Zurück-Tastendruck vor der App verbraucht — er verließ den Artikel nicht mehr und stoppte unterwegs sogar die Wiedergabe. Die Taste wird jetzt an die App zurückgegeben, sowohl im Vollbild als auch im Artikel: Zuerst schließt sich das Vollbild, danach wird der Artikel verlassen."
    ),
    "2026-11-04|08:58|Statistiques indexées, rafraîchissement allégé" to ChangelogTranslation(
    "Indizierte Statistiken, leichtere Aktualisierung",
    "„Als gelesen markiert, ohne geöffnet zu haben“ suchte für jeden gelesenen Artikel ein Leseereignis: Die Unterabfrage durchlief die gesamte Ereignistabelle, einmal pro Artikel. Die Spalten articles.readAt, reading_events.articleId und reading_events.openedAt sind indiziert (Datenbank 6 → 7). Und jede Aktualisierung lud 2000 vollständige Artikel samt HTML, um nur die IDs für das Wischen zu behalten: Eine reine ID-Abfrage liefert sie."
    ),
    "2026-11-04|08:06|Inoreader, doublons et comptes parallèles : requêtes et verrous" to ChangelogTranslation(
    "Inoreader, Duplikate und parallele Konten: Anfragen und Sperren",
    "„Alles als gelesen markieren“ bei Inoreader forderte das CSRF-Token Artikel für Artikel an, also zwei HTTP-Anfragen pro Artikel: Es wird jetzt einmal für die Schleife angefordert. „Alle Duplikate als gelesen markieren“ leerte die Synchronisierungswarteschlange einmal pro Duplikat; ein einziger gruppierter Versand leert sie einmal. Schließlich verloren parallel synchronisierte Konten Einstellungen (abgelaufene Sitzungen, Abgleichssummen): Diese JSON-Tabellen von DataStore werden jetzt unter Sperre geändert."
    ),
    "2026-11-04|01:43|Dossier vide : plus aucun article ; articles collants bornés" to ChangelogTranslation(
    "Leerer Ordner: keine Artikel mehr; haftende Artikel begrenzt",
    "Ein Ordner ohne Feeds zeigte alle Artikel der App: Die Abfrage hielt „leerer Ordner“ für „kein Ordner“. Er zeigt jetzt nichts mehr, und „alles als gelesen markieren“ markiert dort nicht mehr das ganze Konto (dieselbe Verwechslung). Andererseits sammelten sich die während der Sitzung nach dem Lesen sichtbar gehaltenen Artikel unbegrenzt an, jeder einzeln in der Abfrage verknüpft: Die Liste ist auf 400 begrenzt, die neuesten bleiben."
    ),
    "2026-11-04|01:27|Sélection : chercher et traduire ; Feedly garde ses non-lus" to ChangelogTranslation(
    "Auswahl: suchen und übersetzen; Feedly behält seine ungelesenen",
    "Das Auswahlmenü eines Artikels bot „Kopieren“ und „Alles auswählen“; es ergänzt „Im Internet suchen“ und „Übersetzen“, die den Browser mit dem ausgewählten Text öffnen. Compose übergibt die Auswahl nicht an dieses Menü: Beide Aktionen lassen sie kopieren und lesen dann die Zwischenablage zurück (der Text wird dabei also kopiert). In den Einstellungen verhindert eine standardmäßig aktivierte Option „Feedly: über 31 Tage hinaus ungelesen behalten“, dass Synchronisierungen die Artikel schließen, die Feedly nach dieser Frist selbst als gelesen markiert: Ihr Ungelesen-Status bleibt erhalten."
    ),
    "2026-11-03|00:04|Retour sur un article : c'est bien celui qu'on avait laissé" to ChangelogTranslation(
    "Rückkehr zu einem Artikel: es ist wirklich der zuvor verlassene",
    "Der angezeigte Artikel war ein einziger appweiter Wert, bei jedem Öffnen überschrieben: Nach einem Abstecher über Favoriten (oder die Suche) lieferte die Rückkehr zum zuvor geöffneten Artikel den, der gerade aus den Favoriten geöffnet worden war. Jeder Navigationseintrag trägt jetzt seinen eigenen Artikel, auch den per horizontalem Wischen erreichten: Die Rückkehr liefert genau den an dieser Stelle verlassenen Artikel. Die vorherige Korrektur gilt weiterhin (Rückkehr von den Favoriten zur Seite, von der man kam)."
    ),
    "2026-11-02|23:48|Retour depuis Favoris : l'article ne se rouvre plus" to ChangelogTranslation(
    "Rückkehr aus den Favoriten: der Artikel öffnet sich nicht mehr neu",
    "Wenn man aus den Favoriten einen Artikel öffnete und dann zur Liste zurückkehrte, blieb der Artikel als „letzte Inhaltsseite“: Das nächste Zurück entfernte statt der Seite, von der man kam, ein verschwundenes Ziel und erstellte es dann neu — der Artikel öffnete sich erneut. Das Rückkehrziel wird jetzt aus dem Navigationsstapel gelesen (die erste Inhaltsseite, die tatsächlich unter dem Hilfsbildschirm liegt), wobei die Erinnerung an die letzte Seite nur als Rückfall dient. Favoriten aus einem Artikel zu öffnen führt weiterhin dorthin zurück, wie zuvor."
    ),
    "2026-11-02|23:14|Liste : le bouton haut remonte d'un trait" to ChangelogTranslation(
    "Liste: die Oben-Taste scrollt in einem Zug hoch",
    "In einer sehr langen Liste rückte die Schaltfläche „nach oben“ schrittweise vor: Jeder Sprung schätzte die Zeilenhöhe neu und startete die Animation neu, sodass der Lauf Dutzende Sekunden dauerte und Artikel für Artikel endete. Das Hochscrollen ist jetzt ein kontinuierliches Scrollen mit der maximalen Geschwindigkeit, die die Liste zusammensetzen kann, zeitlich begrenzt: Wenige Bilder genügen unabhängig von der Artikelzahl, dann setzt sich die Liste genau ganz oben ab. Alle drei Listen (Artikel, Magazinansicht, Abonnements) profitieren davon."
    ),
    "2026-11-02|22:53|Favoris : un article lu depuis la liste ne s'y invite plus" to ChangelogTranslation(
    "Favoriten: ein aus der Liste gelesener Artikel erscheint dort nicht mehr",
    "Die „haftende“ Liste hält während der Sitzung gelesen gewordene Artikel sichtbar, damit sie nicht unter dem Finger verschwinden. Diese Rücksicht ignorierte den Bereich: Ein aus „Alle Artikel“ geöffneter Artikel erschien daher oben in den Favoriten, obwohl er dort nicht markiert ist. Behaltene Artikel sind nur noch vom Filter „nur ungelesene“ ausgenommen: Der angezeigte Stream und die Favoritenmenge gelten auch für sie."
    ),
    "2026-11-01|16:31|Liste : l'appui long ne fait plus sauter la vue" to ChangelogTranslation(
    "Liste: langes Drücken lässt die Ansicht nicht mehr springen",
    "Das Menü beim langen Drücken („die neuesten / ältesten als gelesen markieren“) schrieb in die Datenbank, BEVOR die Artikel „haftend“ gemacht wurden. Unter dem Filter „nur ungelesene“ (Standard) entfernte die reaktive Liste sie daher für eine Ausgabe und zeigte sie dann wieder: Die Zeilen verschwanden und kamen zurück, und das Scrollen sprang in der Position, statt beim betrachteten Artikel zu bleiben. Die IDs werden jetzt vor dem Schreiben zu den „haftenden“ Artikeln hinzugefügt, wie bei einem einfachen Lesen: Sie bleiben an Ort und Stelle, nur abgeblendet."
    ),
    "2026-11-01|02:00|Vidéo YouTube : bouton plein écran à deux icônes" to ChangelogTranslation(
    "YouTube-Video: Vollbildtaste mit zwei Symbolen",
    "Die Vollbildtaste in der Leiste des Players ließ sich nicht von einer Ecke des Bildes unterscheiden: ein leeres Quadrat, im Vollbild kaum heller, und die Steuerelemente der Website (CC, Rad, ⤢, Fortschritt) erschienen über unseren in derselben Ecke, sobald das Video groß genug war — daher Berührungen, die das Video verkleinerten statt es zu pausieren, und andere, die es wiederherstellten. Die Taste trägt jetzt die beiden Symbole der App (vergrößern / verkleinern) und wird im Vollbild rot, die Steuerelemente von YouTube sind ausgeblendet, und der Mini-Player der Website richtet sich nicht mehr ein. Unterwegs laufen Wiedergabe und Stopp über die API des YouTube-Players (wie seine Tasten): Sie lösen kein Neuladen des Videos mehr aus, und das Wiedergabe-/Pause-Symbol folgt dem tatsächlichen Zustand des Players."
    ),
    "2026-10-31|10:42|Vidéo YouTube : interface au choix, plein écran natif" to ChangelogTranslation(
    "YouTube-Video: wählbare Oberfläche, natives Vollbild",
    "Eine Einstellung „YouTube-Videos“ wählt die Darstellung des Players: „PressIA-Steuerung“ (Standard) behält die Wiedergabeseite, auf der YouTube einen Player ohne Befehle liefert und das Bild zuverlässig zusammengesetzt wird — die App legt ihre eigenen auf (Wiedergabe/Pause, ±10 s, Leiste, Ton, Geschwindigkeiten, Schleife); „YouTube-Oberfläche“ lädt die Einbettungsseite mit einem Browser-User-Agent, und YouTube zeigt dann seine eigenen Steuerelemente, die echte Schaltflächen sind. Das Vollbild ist jetzt das der App: Die Ansicht wird über das ganze Fenster verschoben, im Querformat, ohne die Seite neu zu laden — also ohne das Video neu zu starten —, und ✕ (oder Zurück) setzt sie zurück. Im PressIA-Modus verhindert eine Absicherung, dass YouTube die Wiedergabe bei der Rückkehr aus dem Vollbild abbricht: Es ignorierte jede Fortsetzung, und das Video blieb in der Pause hängen."
    ),
    "2026-10-31|04:17|Article : liens dans le texte, texte sélectionnable" to ChangelogTranslation(
    "Artikel: Links im Text, auswählbarer Text",
    "Ein Link im Artikeltext brach in die nächste Zeile um: Er bildete mitten in einem Satz einen eigenen Block. Ein Container (p, li, Überschrift, Zitat) wird jetzt als Ganzes gesetzt, seine Links sind nur anklickbare Bereiche — dominante Farbe, unterstrichen —, deren Tippen den Browser öffnet. Nur ein Link außerhalb jedes Absatzes bleibt ein eigener Block. Unterwegs geht Inline-Text (fett, kursiv, span) nicht mehr verloren: Er war weder Text noch Link noch Medium und verschwand aus dem Absatz. Der Artikeltext ist außerdem auswählbar (langes Drücken): Griffe und „Kopieren / Alles auswählen“, ohne das Wischen von einem Artikel zum anderen zu behindern."
    ),
    "2026-10-27|20:50|Vidéo YouTube : des contrôles qui répondent" to ChangelogTranslation(
    "YouTube-Video: Steuerelemente, die reagieren",
    "Die Steuerelemente des mobilen YouTube-Players sind auf ein Canvas gemalt: Pause, Einstellungen und Fortschrittsbalken blieben wirkungslos, egal wo man tippte. Der Player erhält jetzt seine eigenen Steuerelemente als echte Elemente der Seite: Ein Tippen auf das Bild pausiert oder setzt fort, ein Doppeltippen links/rechts spult 10 s zurück oder vor, und eine Leiste unten bietet Wiedergabe/Pause, verstrichene Zeit und Dauer, Fortschritt (Tippen und Ziehen), Ton und Einstellungen. Das Einstellungsmenü bietet die Wiedergabegeschwindigkeit (0,5× bis 2×) und die Schleifenwiedergabe. Der Ton bleibt aktiv, auch wenn der Player ihn selbst abschaltet, es sei denn, man schaltet ihn über die Leiste ab."
    ),
    "2026-10-27|19:56|Vidéo YouTube : la barre d'avancée avance vraiment" to ChangelogTranslation(
    "YouTube-Video: der Fortschrittsbalken spult wirklich",
    "Im mobilen Player ist der Fortschrittsbalken auf ein Canvas gemalt: Weder Tippen noch Ziehen führte zu einem Spulen (bestenfalls das Vorschaubild der Zielzeit, dann setzte die Wiedergabe zur vorherigen Zeit fort), und das Dokument enthält kein Balkenelement, das anklickbar gemacht werden könnte. Daher wird ein eigener Balken des Players in die Seite injiziert: Er erhält die Gesten direkt (und nicht der Browser, der die Geste nach wenigen Pixeln Strecke mit einem `pointercancel` abbrach) und verschiebt `video.currentTime`. Der Videoblock wird nicht mehr schwarz gemalt, bevor er seine Größe hat — kein schwarzes Bild mehr über den ganzen Bildschirm beim Tippen —, und ein Finger auf einem Player wird nicht mehr für ein Artikel-Wischen gehalten."
    ),
    "2026-10-27|12:45|Démarrage : le filtre « non-lus seuls » ne peut plus planter" to ChangelogTranslation(
    "Start: Der Filter „nur ungelesene“ kann nicht mehr abstürzen",
    "Die Filtereinstellung wurde im Konstruktor des ViewModels gelesen: Wenn DataStore ohne Suspendierung antwortet (Einstellungen bereits im Speicher), erfolgte die Zuweisung während der Konstruktion, bevor der Compose-Zustand existierte — NullPointerException beim Start. Die Eigenschaft ist vor dem Initialisierungsblock deklariert, und das Lesen beim Start wird jetzt auf `Dispatchers.Main` ohne `.immediate` eingeplant: Es läuft nach dem Konstruktor, unabhängig von der Reihenfolge der Deklarationen. `loaded`, das durch das erste Füllen zugewiesen wird, wird ebenso nach oben verschoben."
    ),
    "2026-10-27|08:39|Vidéo : plus de lecture à l'ouverture de l'article" to ChangelogTranslation(
    "Video: keine Wiedergabe mehr beim Öffnen des Artikels",
    "Der eingebettete YouTube-Player startete von selbst: Die Wiedergabeseite startet sich nach dem Laden selbst, und die WebView wurde schon beim Anzeigen des Artikels erstellt — der Ton ging vor jeder Geste los. Jetzt wird nichts ohne Tippen geladen: Der Block zeigt das Vorschaubild des Videos, und das Tippen öffnet den Player. Der Ausweich-Timeout (20 s) läuft jetzt nur ab diesem Tippen, sonst hätte er einen Fehler gemeldet, während das Vorschaubild noch angezeigt wurde. Vorschaubild und Schaltfläche sind jetzt eine einzige Komponente, gemeinsam genutzt vom YouTube-Player, dem `<video>`-Video und dem Rückfall „auf YouTube öffnen“."
    ),
    "2026-10-26|00:55|YouTube : l'image revient ; lecteur natif corrigé" to ChangelogTranslation(
    "YouTube: Das Bild ist zurück; nativer Player korrigiert",
    "Der eingebettete YouTube-Player gab Ton ohne Bild wieder: Die Einbettungsseite (`youtube.com/embed/…`) speist zwar den Videodecoder, aber kein Bild erreicht den Bildschirm — während die Wiedergabeseite (`m.youtube.com/watch`), ein Dokument oberster Ebene, das Video in derselben WebView normal darstellt. Das ist auch, was das Tippen auf den Titel der Einbettung tut, und was funktionierte. Der Player lädt daher die Wiedergabeseite, ausgestattet mit einem injizierten Stylesheet, das Kopfzeile und Nebeninhalte ausblendet und den Player oben fixiert: Der 16/9-Block zeigt nur das Video. Das Auslesen von Fehlern in der Seite, das auf das Vorschaubild umschaltete, entfällt (es löste fälschlich aus und öffnete die YouTube-App). Schließlich startete der native `<video>`-Player vor seiner Vorbereitung — also nie: Er startet die Wiedergabe in `onPrepared` und wird nicht mehr außerhalb des Fensters erstellt."
    ),
    "2026-10-26|00:32|Article : barre de défilement ; journal : barre plus fine" to ChangelogTranslation(
    "Artikel: Bildlaufleiste; Journal: dünnere Leiste",
    "Der Artikelbildschirm zeichnet endlich eine Bildlaufleiste am rechten Rand: ein Griff, dessen Länge der sichtbare Anteil des Artikels ist und dessen Position der Fortschritt (in der Zeichenphase berechnet, ein Scrollen setzt nichts neu zusammen). Breite 3 dp, innerhalb des 16-dp-Randes des Textes; Mindestlänge 36 dp, um bei einem sehr langen Artikel sichtbar zu bleiben; nichts wird gezeichnet, wenn der Text auf den Bildschirm passt, auch nicht während eines Wischens (das Symbol der Geste belegt diesen Rand). Die des Journals geht von 6 dp auf 3 dp, für denselben dezenten Hinweis."
    ),
    "2026-10-26|00:16|Démarrage : plus de plantage du filtre « non-lus seuls »" to ChangelogTranslation(
    "Start: kein Absturz des Filters „nur ungelesene“ mehr",
    "Das ViewModel wies den Gelesen/Ungelesen-Filter zu, bevor sein Compose-Zustand erstellt war: Wenn die Einstellungen bereits im Speicher waren (Prozess durch die Synchronisierung geweckt, Activity neu erstellt), erfolgte die Zuweisung während der Konstruktion, und die App stürzte ab (NullPointerException). Die Eigenschaft ist jetzt vor dem Initialisierungsblock deklariert, mit der Regel als Kommentar."
    ),
    "2026-10-25|23:52|Feedly : les vieux non-lus ne sont plus refermés par la synchro" to ChangelogTranslation(
    "Feedly: alte ungelesene werden von der Synchronisierung nicht mehr geschlossen",
    "Feedly markiert automatisch alle ungelesenen Artikel, die älter als 31 Tage sind, als gelesen. Der Gelesen/Ungelesen-Status des Dienstes wird daher jenseits dieser Frist nicht mehr angewendet: Ein bereits bekannter Artikel behält seinen lokalen Status (gelesen oder ungelesen), und der Abgleich schließt keine ungelesenen mehr, die älter als das Fenster sind. Ein erstmals eintreffender Artikel behält den vom Server gemeldeten Status."
    ),
    "2026-10-25|22:41|Version : un incrément par évolution, pas par compilation" to ChangelogTranslation(
    "Version: eine Erhöhung pro Änderung, nicht pro Kompilierung",
    "Die Versionsnummer rückt nicht mehr bei jeder Kompilierung vor: Solange die laufende Änderung nicht committet ist, behält sie die Nummer, die sie beim ersten Build erhalten hat. Zehnmal korrigieren und neu kompilieren rückt daher nicht mehr um zehn Korrekturen vor; der nächste Commit öffnet die folgende Version."
    ),
    "2026-10-25|01:50|Session expirée : raccourci « Reconnecter » dans le bandeau" to ChangelogTranslation(
    "Abgelaufene Sitzung: Verknüpfung „Neu verbinden“ im Banner",
    "Die Meldung der abgelaufenen Sitzung trägt eine Schaltfläche „Neu verbinden“, die direkt die Anmeldeseite des Dienstes des betroffenen Kontos öffnet (Feedly, Inoreader), ohne über Konten zu gehen; Instapaper und eine unbekannte Kennung führen zurück zu Konten. Das Banner bleibt 12 s statt 4 s angezeigt, um Zeit zu lassen, die Verknüpfung zu berühren."
    ),
    "2026-10-25|01:50|Reconnexion d'un compte récent : synchro normale" to ChangelogTranslation(
    "Erneutes Verbinden eines aktuellen Kontos: normale Synchronisierung",
    "Eine erneute Verbindung (dasselbe Konto, neues Token), deren letzte erfolgreiche Synchronisierung weniger als einen Monat zurückliegt, startet die normale Synchronisierung statt der ersten Verlaufssynchronisierung: Der Verlauf ist bereits in der Datenbank. Ein unbekanntes Konto oder eines, das mehr als einen Monat ohne Synchronisierung blieb, nimmt den vollständigen Durchlauf wieder auf."
    ),
    "2026-10-25|01:50|À propos : fonctionnalités et règles à jour" to ChangelogTranslation(
    "Über: Funktionen und Regeln aktuell",
    "Inoreader-Konten, erneutes Verbinden ohne Verlauf, Verknüpfung bei abgelaufener Sitzung, lokale Suche (standardmäßig Titel, Textoption, Begrenzung auf 200 Ergebnisse, widerrufbares Markieren), Duplikate über alle ungelesenen, beibehaltene Herkunft der Favoriten und neuer Eintrag „Version und Änderungsjournal“."
    ),
    "2026-10-25|01:41|Journal des modifications : barre de défilement" to ChangelogTranslation(
    "Änderungsjournal: Bildlaufleiste",
    "Das Journal zeigt eine Bildlaufleiste am rechten Rand der Liste: Die Länge des Griffs gibt den sichtbaren Anteil der gut 200 Änderungen an. Sie erscheint nur, wenn die Liste über den Bildschirm hinausgeht."
    ),
    "2026-10-25|01:34|Journal des modifications : heure et minute sous chaque date" to ChangelogTranslation(
    "Änderungsjournal: Stunde und Minute unter jedem Datum",
    "Jede Journaländerung zeigt jetzt die Commit-Zeit (`HH:mm`) unter ihrem Datum, was zwei Änderungen desselben Tages unterscheidet. Der Verlauf wurde mit diesen Zeiten neu erzeugt."
    ),
    "2026-10-25|01:29|Journal des modifications" to ChangelogTranslation(
    "Änderungsjournal",
    "Seite, die durch Berühren der Versionsnummer und des Build-Datums erreichbar ist (Schublade, Über). Die Versionsnummer rückt bei jeder Änderung der App automatisch vor: kein Nachdenken mehr nötig."
    ),
    "2026-10-25|00:43|Choix de portee unifie et source des favoris conservee" to ChangelogTranslation(
    "Einheitliche Bereichsauswahl und beibehaltene Favoritenherkunft",
    "- Suche: Alles als gelesen markieren wird zu einem Symbol (DoneAll, dann Undo zum Abbrechen)\n" +
        "- Suche und Favoriten: Bereichslisten in der Reihenfolge der Startseite, mit Ordnersymbol und Favicon des Feeds\n" +
        "- Favoriten: Die Feed-Auswahl scrollt (Höhe vor dem Scrollen begrenzt)\n" +
        "- articles.feedTitle (Migration 5 auf 6): Die Herkunft wird mit dem Artikel fixiert, Favoriten eines gelöschten Feeds behalten ihre Herkunft"
    ),
    "2026-10-25|00:08|Ecran Recherche : etat conserve, titre par defaut, marquage annulable" to ChangelogTranslation(
    "Suchbildschirm: Zustand erhalten, Titel standardmäßig, widerrufbares Markieren",
    "- Suchzustand (Anfrage, Bereich, Textoption, Ergebnisse) in\n" +
        "  PressVM verschoben: Einen Artikel öffnen oder über eine andere Seite gehen und zurückkommen\n" +
        "  findet die Liste und ihre Position wieder. Er verschwindet nur beim Schließen der\n" +
        "  App.\n" +
        "- Suche standardmäßig im Titel (Autor inbegriffen), Schalter „Text einbeziehen“\n" +
        "  fügt Zusammenfassung und Inhalt hinzu: Der systematische Volltext\n" +
        "  brachte viele unpassende Ergebnisse zurück. Bereich oder Option wechseln\n" +
        "  löscht die Ergebnisse, die nicht mehr zur angezeigten Beschriftung passen würden.\n" +
        "- Seite ohne Anfrage geöffnet: Feld aktiv und Tastatur offen (FocusRequester).\n" +
        "  Feld nach oben verschoben, Schaltfläche und Schalter auf einer Zeile, Ergebnisbereich\n" +
        "  entsprechend vergrößert.\n" +
        "- Neue Suche: Die Liste wird neu aufgebaut (searchEpoch) und startet wieder\n" +
        "  oben, ohne die Position bei einem einfachen erneuten Lesen zu verlieren.\n" +
        "- Schaltfläche „Alles als gelesen markieren“ auf den Ergebnissen, mit Widerruf\n" +
        "  („Rückgängig – N Artikel als gelesen markiert“); Markieren und Widerruf lesen die\n" +
        "  Suche neu, damit die Gelesen/Ungelesen-Punkte folgen, auch bei einem einzelnen Tippen."
    ),
    "2026-10-24|23:42|Recherche limitee a la base locale, doublons sur tous les non lus" to ChangelogTranslation(
    "Suche auf die lokale Datenbank beschränkt, Duplikate über alle ungelesenen",
    "- Suche: keine Anfrage mehr an das Konto, nur die lokale Datenbank wird abgefragt\n" +
        "  (die Artikel, die der Leser öffnen kann). Da die Suche des Kontos\n" +
        "  unvollständig ist, verdeckte sie Ergebnisse, und die angezeigte Zahl war nicht\n" +
        "  die der Bibliothek. Der Bildschirm meldet die Anzeigegrenze (200), anstatt\n" +
        "  glauben zu lassen, die Liste ende dort.\n" +
        "- Duplikate: Die Abfrage deckt alle ungelesenen ab, ohne LIMIT (eine nach\n" +
        "  Datum sortierte Obergrenze machte alte Duplikate unsichtbar, und der Bildschirm meldete\n" +
        "  „keine Duplikate“). Die Gruppierung läuft über eine getestete reine Funktion\n" +
        "  (groupDuplicates), und der Bildschirm wird zu einer LazyColumn, um die Last zu tragen.\n" +
        "- Test: Duplikatgruppen sortiert, neueste zuerst, leerer Hash ignoriert."
    ),
    "2026-10-24|08:51|Recherche, doublons, Instapaper : corrections d'audit (2.5, 2.9, 2.10)" to ChangelogTranslation(
    "Suche, Duplikate, Instapaper: Audit-Korrekturen (2.5, 2.9, 2.10)",
    "- Suche: Zuerst wird die lokale Datenbank abgefragt; die Suche des Kontos,\n" +
        "  unvollständig (Feedly liefert nur wenige Einträge), verdeckte die bereits\n" +
        "  in der Datenbank vorhandenen Ergebnisse (3 statt 200). Das Bereichsfenster ist in der Höhe begrenzt\n" +
        "  und scrollbar, und die Ergebnisliste nimmt den verbleibenden Platz ein: Die Schaltfläche\n" +
        "  „Suchen“ und die Ergebnisse laufen nicht mehr aus dem Bildschirm.\n" +
        "- Duplikate: „Alles als gelesen markieren außer dem neuesten“ bietet nun einen\n" +
        "  Widerruf (Chip, plus eine Schaltfläche auf dem Bildschirm, die auch nach dem\n" +
        "  Löschen des Chips erreichbar bleibt), und der Widerruf füllt die Gruppenliste neu.\n" +
        "- Instapaper: Eine vom Dienst abgelehnte Ablage in einem Ordner oder ein abgelehntes Setzen von Tags\n" +
        "  werden gemeldet, statt eines irreführenden „An Instapaper gesendet“."
    ),
    "2026-10-23|23:58|Article : lecteur video integre (balise video) et liens cliquables" to ChangelogTranslation(
    "Artikel: eingebetteter Videoplayer (video-Tag) und anklickbare Links",
    ""
    ),
    "2026-10-23|23:22|Inoreader session : logs de diagnostic pour le fallback JS" to ChangelogTranslation(
    "Inoreader-Sitzung: Diagnoseprotokolle für den JS-Fallback",
    "Fügt detaillierte Protokolle bei jedem Schritt des Sitzungsprüfungsablaufs hinzu:\n" +
        "- tryConnect: Anzahl der Kandidaten, Status busy/done, Vorhandensein von webView/jsInterface\n" +
        "- verifyWebSession: Status von appId/appKey/webView/jsInterface vor dem JS-Fallback\n" +
        "- checkSessionViaJs: Beginn des Aufrufs, Antwort des Callbacks, Inhalt des Ergebnisses\n" +
        "- Schaltfläche „Ich bin angemeldet“: Protokoll beim Klick\n" +
        "\n" +
        "Dies ermöglicht, genau zu diagnostizieren, warum die Sitzung nicht erkannt wird."
    ),
    "2026-10-23|23:04|Corrige l'import AndroidView et restaure la WebView Inoreader" to ChangelogTranslation(
    "Korrigiert den AndroidView-Import und stellt die Inoreader-WebView wieder her",
    "- ArticleScreen.kt: Der AndroidView-Import verwendete das falsche Paket\n" +
        "  (androidx.compose.ui.platform statt androidx.compose.ui.viewinterop).\n" +
        "  Das blockierte die gesamte Kompilierung des Moduls.\n" +
        "- InoreaderSignInScreen.kt: Die WebView verwendet jetzt fillMaxHeight(0.6f)\n" +
        "  statt weight(1f), um ihre Anzeige in der übergeordneten Column zu gewährleisten.\n" +
        "  Schaltfläche „Ich bin bei Inoreader angemeldet“ hinzugefügt, um die\n" +
        "  Prüfung nach der Benutzeranmeldung auszulösen."
    ),
    "2026-10-23|09:09|Inoreader session : vérification via JavaScript dans la WebView" to ChangelogTranslation(
    "Inoreader-Sitzung: Prüfung über JavaScript in der WebView",
    "Fügt einen JavaScript-Fallback hinzu, wenn die nativen Cookies (CookieManager)\n" +
        "es nicht erlauben, die Reader-API von OkHttp aus zu authentifizieren:\n" +
        "\n" +
        "- InoreaderJsInterface: JavaScript-Schnittstelle, die der WebView ausgesetzt wird, um\n" +
        "  das Ergebnis des Fetch zu empfangen\n" +
        "- checkSessionViaJs: injiziert ein Skript, das\n" +
        "  simple_api/?AppId=...&AppKey=...&get_user_info mit credentials:\n" +
        "  'same-origin' aus dem Kontext der Webseite aufruft und damit\n" +
        "  genau das Verhalten der Inoreader-Erweiterung nachbildet (Sitzungscookies,\n" +
        "  die der Browser automatisch sendet, einschließlich HttpOnly)\n" +
        "- 10 s Timeout für den JS-Aufruf, um die Oberfläche nicht zu blockieren\n" +
        "\n" +
        "Das Sitzungscookie (ssid) wird als Token verwendet, wenn das JS erfolgreich ist.\n" +
        "Hinweis: Dieses Token funktioniert möglicherweise von OkHttp aus nicht für spätere API-\n" +
        "Aufrufe — der OAuth-Weg bleibt empfohlen."
    ),
    "2026-10-23|08:40|Contenu HTML article : liens cliquables vers le navigateur externe" to ChangelogTranslation(
    "HTML-Inhalt des Artikels: anklickbare Links zum externen Browser",
    ""
    ),
    "2026-10-23|08:33|Vue magazine : icone du balayage dans la bande decouverte ; Doublons : bouton desactive avec spinner" to ChangelogTranslation(
    "Magazinansicht: Wischsymbol im Entdeckungsstreifen; Duplikate: Schaltfläche deaktiviert mit Spinner",
    "Im Magazin sitzt der Stern des Wischens rechts, auf der Meta-Zeile (er wurde auf der Punktseite gezeichnet, also unter der versetzten Zeile verborgen: Die Geste zeigte nichts). Die Schaltfläche Duplikate wird während der Analyse deaktiviert und zeigt einen Spinner."
    ),
    "2026-10-23|00:34|Inoreader session : un hôte à la fois pour le cookie" to ChangelogTranslation(
    "Inoreader-Sitzung: ein Host auf einmal für das Cookie",
    "Das Sitzungs-Cookie wird jetzt pro Host gesendet (www.inoreader.com\n" +
        "zuerst), statt über 8 Hosts zusammengehängt zu werden, was dem\n" +
        "Verhalten des Browsers entspricht (credentials: same-origin)."
    ),
    "2026-10-23|00:22|Inoreader session : mécanisme d'authentification corrigé (selon l'extension)" to ChangelogTranslation(
    "Inoreader-Sitzung: Authentifizierungsmechanismus korrigiert (laut der Erweiterung)",
    "Die Inoreader-Erweiterung (v6.0.12) verwendet NICHT den Header\n" +
        "Authorization: GoogleLogin auth= mit reader/api/0/user-info. Sie übergibt\n" +
        "AppId und AppKey als URL-Abfrageparameter (?AppId=...&AppKey=...),\n" +
        "nutzt den Endpunkt simple_api/ (?get_user_info) und authentifiziert sich über das\n" +
        "Sitzungs-Cookie (credentials: same-origin).\n" +
        "\n" +
        "- CloudApis.kt: neue Methode userInfoSimple mit AppId/AppKey als\n" +
        "  @Query und Cookie-Header, Endpunkt simple_api/\n" +
        "- Providers.kt: verifyWebSession nutzt das vollständige Cookie + simple_api/\n" +
        "  statt der einzelnen Tokens + reader/api/0/ + GoogleLogin auth=\n" +
        "- InoreaderSignInScreen.kt: sessionCandidates() gibt das vollständige Cookie\n" +
        "  als erstes Element zurück (Cookie-Header), dann die extrahierten Tokens\n" +
        "\n" +
        "Der Pfad „WebView-Sitzung“ sollte jetzt funktionieren, wenn der\n" +
        "Benutzer in der WebView auf inoreader.com angemeldet ist."
    ),
    "2026-10-22|23:53|Inoreader session : diagnostics élargis, capture document.cookie" to ChangelogTranslation(
    "Inoreader-Sitzung: erweiterte Diagnose, Erfassung von document.cookie",
    "Das Inoreader-Sitzungs-Cookie wird jetzt korrekt erfasst (8 Hosts, darunter\n" +
        "ssid/bsid/al), aber keines davon ist ein gültiges Reader-API-Token (alle 401).\n" +
        "\n" +
        "- INOREADER_SESSION_COOKIES: ergänzt SSID und BSID in den erkannten Namen\n" +
        "- Lesen von document.cookie per JavaScript als ergänzende Quelle\n" +
        "  (CookieManager kann HttpOnly-Cookies verpassen und umgekehrt)\n" +
        "- Detaillierte Logs pro Host, um zu erkennen, welches Cookie vorhanden ist\n" +
        "- WebSession „null“ protokolliert die Anzahl der Kandidaten und den AppAuth-Status\n" +
        "\n" +
        "Die Blockade bleibt: Inoreaders Web-Sitzungs-Cookie (ssid/bsid/al)\n" +
        "wird von der user-info-API nicht als GoogleLogin auth-Token akzeptiert. Es\n" +
        "gilt, entweder den richtigen Cookie→Token-Austauschmechanismus zu finden oder\n" +
        "die manuelle Token-Eingabe zu nutzen (im Bildschirm bereits verfügbar)."
    ),
    "2026-10-22|23:22|Inoreader session : diagnostiquer et élargir la capture du cookie" to ChangelogTranslation(
    "Inoreader-Sitzung: Cookie-Erfassung diagnostizieren und erweitern",
    "Das Inoreader-Sitzungs-Cookie wurde nicht immer erfasst:\n" +
        "\n" +
        "- INOREADER_COOKIE_HOSTS deckte nur 2 Varianten ab (https, ohne Schrägstrich);\n" +
        "  es fehlten http, www/apex und die Formen mit oder ohne abschließenden\n" +
        "  Schrägstrich, je nach exakter Domain, auf der Inoreader das Cookie setzt.\n" +
        "- Es wurde keine Diagnose ausgegeben, wenn das Cookie nicht gefunden wurde: der\n" +
        "  Benutzer sah eine allgemeine Meldung „Inoreader-Sitzung ungültig“, ohne zu wissen, ob\n" +
        "  das Problem das fehlende Cookie, die fehlende App ID/Key oder die API war.\n" +
        "- Providers.kt: ein Token (t) war im verifyWebSession-Log falsch benannt.\n" +
        "\n" +
        "Logs (PressIA) helfen jetzt, zu erkennen, wo es hakt:\n" +
        "  * Inoreader cookie: kein Cookie auf den N Hosts gefunden\n" +
        "  * Inoreader verifyWebSession SID...: 401/403/Netzwerk...\n" +
        "  * Inoreader verifyWebSession: null - N Kandidat(en) - AppAuth=OK/FEHLT"
    ),
    "2026-10-22|22:17|Vignettes : ne plus perdre l'image connue ; flux local : titre de la chaine au lieu de l'URL" to ChangelogTranslation(
    "Vorschaubilder: das bekannte Bild nicht mehr verlieren; lokaler Feed: Kanalname statt URL",
    ""
    ),
    "2026-10-22|22:01|OAuth : retour traite aussi sur une activite deja vivante (onNewIntent)" to ChangelogTranslation(
    "OAuth: Rückkehr wird auch in einer bereits laufenden Activity behandelt (onNewIntent)",
    "Der von onNewIntent empfangene Link pressia://oauth speist jetzt den hochgezogenen State, der ihn verbraucht, wie beim ersten Start. Übrigens: die Begründung existiert in den Einstellungen nicht mehr."
    ),
    "2026-10-22|00:57|Inoreader : renouvellement automatique du jeton OAuth" to ChangelogTranslation(
    "Inoreader: automatische Erneuerung des OAuth-Tokens",
    "Das OAuth-Zugriffstoken läuft schnell ab (bei Inoreader in der Größenordnung einer Stunde) und\n" +
        "PressIA behielt NUR dieses: das beim Code-Austausch gelieferte `refresh_token` wurde\n" +
        "verworfen, `Prefs.REFRESH` wurde nie gefüllt, und es gab keinen\n" +
        "`grant_type=refresh_token`-Aufruf. Das Konto starb also beim Ablauf —\n" +
        "das gesamte Anmeldeverfahren musste wiederholt werden.\n" +
        "\n" +
        "- `OAuth.inoreaderTokens` holt BEIDE Tokens (Zugriff + Erneuerung);\n" +
        "  `OAuth.inoreaderRefresh` fordert ein neues an. Eine Antwort ohne\n" +
        "  `refresh_token` behält das alte (es bleibt gültig).\n" +
        "- Das Erneuerungstoken begleitet das Konto im Register\n" +
        "  (`CloudAccount.refreshToken`, mit dem Konto serialisiert — also von\n" +
        "  `SECRET_PREFS` abgedeckt, niemals ohne ausdrückliche Zustimmung exportiert).\n" +
        "- `InoreaderProvider.call` umschließt jeden API-Aufruf: bei 401 erneuert es\n" +
        "  EIN einziges Mal und wiederholt den Aufruf. Eine `CancellationException` wird nie\n" +
        "  mit einem zu erneuernden Token verwechselt.\n" +
        "- `PressRepository.renewInoreaderToken` führt die Erneuerung aus — es ist das\n" +
        "  Einzige, das weiß, wo das Erneuerungstoken gelesen und neu geschrieben wird — und behält\n" +
        "  die Identität des Kontos: seine Ordner, seine Abonnements und seine Artikel\n" +
        "  folgen mit.\n" +
        "\n" +
        "Der OAuth-Pfad wird damit der dauerhafteste der beiden (keine monatliche\n" +
        "Neuverbindung mehr), und der Sitzungspfad (WebView-Cookie) bleibt verfügbar\n" +
        "für alle ohne registrierte Anwendung."
    ),
    "2026-10-22|00:47|Comptes : bouton « Identifiants Inoreader » plus discret" to ChangelogTranslation(
    "Konten: unauffälligerer Button „Inoreader-Zugangsdaten“",
    "Der Button, der den Zugangsdaten-Dialog öffnet, ist keine Verbindungs-\n" +
        "aktion: er ist eine technische Einsicht. Er wird daher zum `TextButton`\n" +
        "statt des `OutlinedButton` der Aggregator-Verbindungen — kein Rahmen,\n" +
        "15-dp-Symbol, Beschriftung in `bodySmall` und gedämpfter Farbe, linksbündig.\n" +
        "Der Unterschied ist auf einen Blick sichtbar.\n" +
        "\n" +
        "Der Hilfsabsatz unter dem Button verschwindet: der Dialog erklärt\n" +
        "selbst, was die drei Werte sind."
    ),
    "2026-10-22|00:29|Comptes : bouton « Identifiants Inoreader » (affichage et remplacement)" to ChangelogTranslation(
    "Konten: Button „Inoreader-Zugangsdaten“ (Anzeige und Ersetzen)",
    "Im Bildschirm Konten, Abschnitt Inoreader: ein Button öffnet einen Dialog, der\n" +
        "die von der Anwendung verwendeten Zugangsdaten zeigt und das Ersetzen erlaubt.\n" +
        "\n" +
        "- App ID und App Key: Inoreaders „Anwendungsauthentifizierung“, bei\n" +
        "  jedem Aufruf erforderlich. Eine Zugangsdatei gleich dem Standardwert wird LEER gespeichert: der\n" +
        "  Standardwert bleibt so lebendig.\n" +
        "- AUTH: der `Authorization: GoogleLogin auth=...`-Header des verbundenen Kontos, mit\n" +
        "  dem vollständigen Header unter dem Feld wiederholt (der zählt; das Feld\n" +
        "  trägt nur das nackte Token). Geheime Werte sind standardmäßig maskiert\n" +
        "  (Augen-Button): ein Blick auf den Bildschirm eines anderen darf nicht genügen, um\n" +
        "  ein Token zu lesen.\n" +
        "\n" +
        "`PressRepository.replaceAccountToken` ersetzt das Token AN ORT UND STELLE: das Konto\n" +
        "behält seine `id`, also seine Ordner, seine Abonnements und seine Artikel. Das neue\n" +
        "Token wird vor dem Schreiben beim Dienst geprüft — abgelehnt, wenn es nicht\n" +
        "akzeptiert wird, und auch abgelehnt, wenn es einem ANDEREN Benutzer gehört (ein gültiges\n" +
        "aber fremdes Token darf sich nicht der Daten des Kontos bemächtigen)."
    ),
    "2026-10-22|00:20|Inoreader : identifiants d'application par defaut (ceux de l'extension)" to ChangelogTranslation(
    "Inoreader: Standard-Anwendungszugangsdaten (die der Erweiterung)",
    "Die Inoreader-API verlangt eine doppelte Authentifizierung: die „Anwendungs-\n" +
        "authentifizierung“ (AppId / AppKey) bei JEDEM Aufruf, neben der\n" +
        "Benutzerauthentifizierung. Die Header fehlten -> 403 bei allen Inoreader-\n" +
        "Aufrufen.\n" +
        "\n" +
        "Standardmäßig werden die der offiziellen Browser-Erweiterung übernommen\n" +
        "(Inoreader Browser Extension, „Innologica“):\n" +
        "  APP_ID  = 1000001524\n" +
        "  APP_KEY = uxILTlPQilTphfcf4xwBEspL_0EDaUZL\n" +
        "Von Natur aus öffentlich (die Erweiterung ist clientseitiges JavaScript) und\n" +
        "in allen ihren Bundles identisch (background, popup, subscribe, toast).\n" +
        "Sie dienen der „Anwendungsauthentifizierung“, nicht dem OAuth.\n" +
        "\n" +
        "`local.properties` oder die Umgebung ersetzen sie: eine vom Entwickler\n" +
        "deklarierte Anwendung bleibt vorrangig.\n" +
        "\n" +
        "Folge im Bildschirm Konten: der OAuth-Block von Inoreader startet nun\n" +
        "mit LEEREN Feldern. Die Standard-Zugangsdatei hat unsere Umleitungs-URL\n" +
        "(`pressia://oauth/inoreader`) nicht deklariert — Inoreader würde die\n" +
        "Rückkehr verweigern. Der Pfad „per Sitzung“ (WebView-Cookie) hingegen braucht\n" +
        "keine registrierte Anwendung.\n" +
        "\n" +
        "Die Header bleiben weggelassen, wenn die Zugangsdaten fehlen: es ist sinnlos,\n" +
        "einen leeren Header zu senden, die Ablehnung wäre dieselbe."
    ),
    "2026-10-22|00:14|Inoreader : connexion par session (cookie de la WebView) + en-tetes AppId/AppKey" to ChangelogTranslation(
    "Inoreader: Anmeldung per Sitzung (WebView-Cookie) + AppId/AppKey-Header",
    "Mechanismus der offiziellen Inoreader-Browser-Erweiterung, auf eine\n" +
        "native Anwendung übertragen: die Seite www.inoreader.com öffnet sich in einer WebView,\n" +
        "der Benutzer meldet sich dort an, und das Sitzungs-Cookie wird aus dem nativen\n" +
        "Cookie-Speicher (CookieManager) geholt. Das Cookie trägt die Sitzungskennung (SID,\n" +
        "ClientLogin-Protokoll), die die Reader-API im Header\n" +
        "`Authorization: GoogleLogin auth=...` akzeptiert — dasselbe Schema wie das OAuth-Token,\n" +
        "also auf der Provider-Seite nichts zu unterscheiden.\n" +
        "\n" +
        "- `InoreaderSession.kt` (pur, getestet): Extraktion der Kandidatenwerte aus dem\n" +
        "  Cookie, SID/LSID zuerst (Inoreader zählt Anfragen gegen das Kontingent).\n" +
        "- `InoreaderSignInScreen.kt`: WebView + Cookie-Erfassung, wie\n" +
        "  `FeedlySignInScreen`. Die Prüfung erfolgt durch einen ECHTEN API-Aufruf\n" +
        "  (`user-info`), nie über eine bloße Ähnlichkeit.\n" +
        "- `FeedProvider.verifyWebSession` + `WebSession`: Vertrag zur Prüfung\n" +
        "  einer Web-Sitzung (Standard: nicht unterstützt).\n" +
        "- `AppId` / `AppKey`: die Inoreader-API verlangt sie bei jedem Aufruf (sonst 403).\n" +
        "  Sie fehlten — in `InoreaderAppAuth` veröffentlicht und vom Interceptor des\n" +
        "  Retrofit-Clients als Header injiziert. Header weggelassen, wenn die\n" +
        "  Zugangsdaten fehlen (die Ablehnung wäre dieselbe).\n" +
        "- Die Inoreader-OAuth-Anmeldung bleibt verfügbar (Konten -> „OAuth-Anmeldung\n" +
        "  Inoreader“): beide Pfade bestehen nebeneinander.\n" +
        "\n" +
        "Der Hinweis „Anmeldung blockiert?“ wird nur ausgelöst, wenn das Anmeldeformular\n" +
        "verschwunden ist, ohne lesbares Cookie — sonst wäre es ein einfacher Benutzer\n" +
        "beim Eingeben seiner Zugangsdaten.\n" +
        "\n" +
        "Enthält außerdem die laufenden Arbeiten des Repositories (Netzwerkrichtlinie, hierarchische\n" +
        "Navigation, OAuth-CSRF, Einstellungen, Listendarstellung)."
    ),
    "2026-10-20|23:34|Sauvegarde : exclut la date de dernière synchro de l'export et de l'import" to ChangelogTranslation(
    "Sicherung: Datum der letzten Synchronisierung wird aus Export und Import ausgeschlossen",
    "LAST_SYNC_AT ist eine gerätespezifische Frische-Sicherung: das Wiederherstellen einer\n" +
        "alten Sicherung importierte das Datum des Ursprungsgeräts, was eine\n" +
        "Synchronisierung ohne Zusammenhang überspringen ließ oder neu startete. Der Schlüssel wandert in\n" +
        "NON_EXPORTED_PREFS (beim Export wie beim Import gefiltert) und verlässt ENTRIES, wie\n" +
        "die anderen lokalen Zustände (wiederhergestellte Favoriten, Favicon-Caches).\n" +
        "\n" +
        "Test: last_sync_at fehlt in ENTRIES und ist in NON_EXPORTED_PREFS vorhanden; realer Export\n" +
        "auf dem Emulator geprüft (das erzeugte JSON enthält den Schlüssel nicht mehr)."
    ),
    "2026-10-20|08:36|Page d'accueil prise en compte immédiatement ; le retour mène à l'accueil configuré" to ChangelogTranslation(
    "Startseite sofort berücksichtigt; Zurück führt zur eingestellten Startseite",
    "- homeRoute folgt der Einstellung live: Zurück steigt zur eingestellten Startseite auf und\n" +
        "  schließt die Anwendung erst dort (Einstellungen → letzte Inhaltsseite → neue\n" +
        "  Startseite).\n" +
        "- Deterministischer Start: die Navigation wird erst zusammengesetzt, wenn die Einstellung\n" +
        "  gelesen ist (sonst behielt der NavController die Standard-Startseite); die Startroute bleibt\n" +
        "  fixiert, um den Benutzer nicht aus den Einstellungen zu werfen.\n" +
        "- goHome() bringt im klassischen Modus alles zur Startseite zurück; Hierarchie unverändert im\n" +
        "  Modus „Alle Artikel“.\n" +
        "- AGENTS.md: Rückkehr-Regel und Hinweis zur Einstellung der Startseite."
    ),
    "2026-10-20|08:14|Navigation hiérarchique quand « Tous les articles » est l'accueil ; réglage de page d'accueil" to ChangelogTranslation(
    "Hierarchische Navigation, wenn „Alle Artikel“ die Startseite ist; Einstellung der Startseite",
    "- Hierarchie Wurzel („Alle Artikel“) → Startseite → Ordner/Feed: Zurück und das\n" +
        "  Wischen nach rechts steigen eine Ebene auf; ein Artikel kehrt zur Feed-Liste zurück.\n" +
        "- An der Wurzel öffnet das Wischen die Schublade (Hinweis „Menü“); anderswo steigt es eine\n" +
        "  Ebene auf (Hinweis „Startseite“).\n" +
        "- Rückwärts-Wischen gemeinsam genutzt von StreamScaffold und SubscriptionsScreen\n" +
        "  (rememberBackSwipeState, Modifier.backSwipe, SwipeBackHint): es beginnt an der\n" +
        "  Datumstrennlinie, außerhalb der Artikelzeilen, die ihre eigene Geste behalten.\n" +
        "- Startseite: homeScreen startet bei null und die Route der Sitzung wird beim\n" +
        "  ersten Lesen fixiert; die Einstellung „Alle Artikel“ greift beim nächsten Start wieder und\n" +
        "  die Auswahl in den Einstellungen erzeugt die Navigation nicht mehr neu (man bleibt dort).\n" +
        "- AGENTS.md: Navigation, Wischen, Einstellung der Startseite."
    ),
    "2026-10-19|23:49|Titres : liste 16 sp, article et barre 19 sp ; icône dossier dans le titre" to ChangelogTranslation(
    "Titel: Liste 16 sp, Artikel und Leiste 19 sp; Ordnersymbol im Titel",
    "- Standardtitel der Listen wieder auf 16 sp gesetzt (hebt die 15 sp des vorigen Pakets auf).\n" +
        "- Obere Leiste überall auf 19 sp: StreamScreen, ViewTitle (Startseite), Favoriten,\n" +
        "  Feedly- und OAuth-Anmeldung.\n" +
        "- Titel eines Ordners: Ordnersymbol neben der Beschriftung."
    ),
    "2026-10-19|23:40|Barre de titre à 16 sp (StreamScreen et ViewTitle)" to ChangelogTranslation(
    "Titelleiste auf 16 sp (StreamScreen und ViewTitle)",
    ""
    ),
    "2026-10-19|23:35|Titres réduits, swipe de fin d'article et balayage retour des listes" to ChangelogTranslation(
    "Kleinere Titel, Wischen am Artikelende und Rückwärts-Wischen in Listen",
    "- Standardtitel: Liste 15 sp, Artikel 19 sp.\n" +
        "- Artikelbildschirm: ein Navigationswischen ohne Nachbar kehrt zur Liste zurück (Toast bleibt).\n" +
        "- Ordner- oder Feed-Liste: beim Rückwärts-Wischen folgt der Inhalt dem Finger.\n" +
        "- Audit-Dokumente an der Wurzel hinzugefügt (ANALYSIS_NETWORK_SECURITY.md, AUDIT_FFR.md,\n" +
        "  AUDIT_REPORT.md)."
    ),
    "2026-10-19|23:30|Corrige le plantage au démarrage (NPE sur unreadOnly)" to ChangelogTranslation(
    "Behebt den Absturz beim Start (NPE bei unreadOnly)",
    "Der private Setter des mutableStateOf-Delegaten wurde von R8 entfernt; unreadOnly ist\n" +
        "wieder eine öffentliche Eigenschaft, wie die anderen Sitzungseinstellungen."
    ),
    "2026-10-19|23:08|Manifeste : retire android:targetApi (artefact de fusion debug)" to ChangelogTranslation(
    "Manifest: entfernt android:targetApi (Debug-Merge-Artefakt)",
    "Das Attribut existiert nicht auf <application>; es kam aus einer im Debug-Modus zusammengeführten Datei."
    ),
    "2026-10-19|23:05|Lot de 10 points : menu, favicons, marquage groupé, sauvegarde" to ChangelogTranslation(
    "Paket mit 10 Punkten: Menü, Favicons, Sammelmarkierung, Sicherung",
    "- Seitenmenü: Datum der letzten erfolgreichen Synchronisierung (oder „Nie synchronisiert“).\n" +
        "- Artikelbild: Doppeltippen löst die eingestellte Aktion aus (Readability, Stern, …).\n" +
        "- Viewer: zeigt die lokale Kopie (Vorschaubild oder Coil-Cache) statt erneut herunterzuladen.\n" +
        "- Favicons: bedingter Durchlauf (erstes Mal, neuer Feed, geleerter Cache, einmal im Monat).\n" +
        "- Startseite: langes Drücken auf einen Feed oder Ordner für „alles als gelesen markieren“ in dessen Bereich.\n" +
        "- Listentitel: Zähler der ungelesenen Artikel in Klammern (Feed, Ordner, alle Artikel).\n" +
        "- Ordner- oder Feed-Liste: Wischen nach rechts mit Hinweis „Startseite“.\n" +
        "- Wiederherstellung: die Favoriten-Warteschlange wird addiert statt überschrieben.\n" +
        "- Export: Prüfung, dass die Datei wirklich geschrieben wurde.\n" +
        "- Über: vollständiger Inhalt."
    ),
    "2026-10-19|22:57|Fix: enable cleartext traffic for Android 14+ targetSdk 34" to ChangelogTranslation(
    "Fix: enable cleartext traffic for Android 14+ targetSdk 34",
    ""
    ),
    "2026-10-19|14:06|Synchro : toutes les images des articles, vignettes au gabarit de l'ecran" to ChangelogTranslation(
    "Synchronisierung: alle Artikelbilder, Vorschaubilder in Bildschirmgröße",
    "- Vorlagenmaß der Vorschaubilder (ThumbStore): ein Quadrat der Bildschirmbreite statt\n" +
        "  Breite x 180 dp. Das Titelbild eines Artikels, in voller Breite angezeigt, wird nicht mehr\n" +
        "  vergrößert (Messung: Quelle 2400x1600 -> 1080x720, gegenüber 742x495 zuvor); ein Bild\n" +
        "  kleiner als das Maß behält seine Originalgröße.\n" +
        "- `syncThumbs` -> `syncImages`: der Durchlauf nimmt das vom Feed deklarierte Vorschaubild\n" +
        "  (ThumbStore-Datei) **und** die Bilder im Text (Vorladen des Coil-Festplattencaches,\n" +
        "  gleicher Mechanismus wie bei Favicons: `ImageRequest` + `execute`, Speichercache aus und\n" +
        "  winzige Größe — die Festplatte zählt). Die Bilder im Text sind zu zahlreich\n" +
        "  für eine dem Maß gewidmete Datei.\n" +
        "- Verfolgung pro Artikel: `imageCached` = „alle Bilder dieses Artikels sind da“.\n" +
        "  Ein fehlendes Bild lässt den Artikel ausstehend, er wird bei der nächsten Synchronisierung\n" +
        "  erneut aufgegriffen (früher folgte die Markierung der Vorschaubild-URL).\n" +
        "- `refreshFavicons()` leert nicht mehr den gesamten Festplattencache (es entfernt nur\n" +
        "  Favicon-Einträge): „Favicons aktualisieren“ verwarf sonst die vorgeladenen Bilder, und zwar\n" +
        "  endgültig (`imageCached` blieb bei 1).\n" +
        "- Cache-Detail: „images“ (Coil-Cache) statt „images affichees“; Hilfetexte\n" +
        "  und AGENTS-Notizen auf dem Stand; `articleImageUrls()` bündelt das Erfassen der Bilder\n" +
        "  eines Artikels (Synchronisierung und Löschen eines Feeds).\n" +
        "- Tests: 85 (`articleImageUrls`: deklariertes Vorschaubild dann Text, dedupliziert, Nicht-http-\n" +
        "  URL verworfen).\n" +
        "\n" +
        "Live auf emulator-5554 verifiziert, lokaler RSS-Testserver: bei der Synchronisierung eine\n" +
        "Anfrage pro Bild — einschließlich des 2. Bildes im Text (0 zuvor, 1 Anfrage beim Öffnen);\n" +
        "beim Öffnen der Artikel null Anfragen (lokale Datei für das Vorschaubild, Coil-Cache\n" +
        "für den Text); nach „Favicons aktualisieren“ weiterhin null und der Bildcache\n" +
        "intakt (zuvor ging der gesamte Festplattencache verloren)."
    ),
    "2026-10-19|12:53|Article : banniere et images du corps reutilisent la miniature deja telechargee" to ChangelogTranslation(
    "Artikel: Banner und Bilder im Text nutzen das bereits geladene Vorschaubild",
    "Ohne enclosure ist imageUrl das erste <img> im Text: beim Öffnen wurde dasselbe Bild ein zweites Mal in voller Größe geladen. Die Bilder des Artikelbildschirms laufen über thumbModel() (lokale Datei, falls vorhanden). Viewer unverändert (Original-URL)."
    ),
    "2026-10-19|08:48|Local : suppression confirmee, stats conservees, cache rendu, retour accueil" to ChangelogTranslation(
    "Lokal: Löschen bestätigt, Statistiken erhalten, Cache freigegeben, Rückkehr zur Startseite",
    "- Löschen eines lokalen Feeds: Bestätigungsdialog („Diesen Feed abbestellen?“),\n" +
        "  wie beim Trennen eines Kontos. Der Papierkorb löschte beim ersten Tippen.\n" +
        "- Statistiken: die Lese-/Extraktionsspuren verschwinden nicht mehr mit einem Feed oder\n" +
        "  einem gelöschten Konto (das setzte die Statistiken auf null zurück). Die Lesungen eines\n" +
        "  verschwundenen Feeds erscheinen unter „Gelöschter Feed“. Manuelles Zurücksetzen nun: Button\n" +
        "  + Bestätigung auf dem Statistik-Bildschirm, Grenze `Prefs.STATS_SINCE` (`statsLowerBound`), denn\n" +
        "  „als gelesen markiert ohne zu öffnen“ wird aus `articles.readAt` abgeleitet, das das Zurücksetzen nicht\n" +
        "  berühren darf. Schlüssel zu `Prefs.ENTRIES` hinzugefügt + Einstellungstest.\n" +
        "- Cache: `VACUUM` + `PRAGMA wal_checkpoint(TRUNCATE)` nach einem Massenlöschen\n" +
        "  (Konto, Feed, Zurücksetzen) — ohne den Checkpoint schrieb das VACUUM nur\n" +
        "  das WAL neu und „Belegter Cache“ stieg an (Messung: 1,8 MB -> 120 KB). Cache-Detail\n" +
        "  umbenannt: „articles / images affichees / miniatures“, Dokumentation auf dem Stand.\n" +
        "- Einstellungen: Reserve am Ende der Liste, damit der letzte Abschnitt (Favicons) lesbar\n" +
        "  bleibt, wenn das Synchronisierungsband darüber angezeigt wird.\n" +
        "- Hinzufügen eines lokalen Feeds: seine erste Synchronisierung wird wie die anderen angekündigt\n" +
        "  (Band + Snackbar), statt während des Downloads stumm zu bleiben.\n" +
        "- Navigation: ein von einem anderen Bildschirm (Konten) gelöschter Feed oder Ordner setzt den\n" +
        "  Bereich auf „Alle Artikel“ und das Rückkehrziel auf die Startseite zurück, auch\n" +
        "  nach einem Umweg über eine andere sekundäre Seite.\n" +
        "- Tests: 84 (Untergrenze der Statistiken hinzugefügt).\n" +
        "\n" +
        "Live auf emulator-5554 verifiziert, mit einem lokalen RSS-Testserver (Feeds mit 3 und\n" +
        "400 Artikeln): Löschbestätigung, Statistiken nach dem Feed-Löschen erhalten\n" +
        "und dann zurückgesetzt, Cache 1,8 MB -> 120 KB, unterer Rand der Einstellungen unter dem Band,\n" +
        "Snackbar beim Hinzufügen, Rückkehr zur Startseite nach dem Löschen (+ Umweg über Einstellungen). Bilder:\n" +
        "Vorschaubilder bei der Synchronisierung geladen (3 /thumb-Anfragen für 3 Artikel, eine\n" +
        "einzige für 400 Artikel mit derselben URL), Bilder in voller Größe nur bei der Anzeige."
    ),
    "2026-10-18|22:49|File montante : verrou de poussee, et « tout marquer lu » pousse a tous les comptes" to ChangelogTranslation(
    "Upload-Warteschlange: Push-Sperre, und „alles als gelesen markieren“ pusht an alle Konten",
    "Zwei Defekte, gefunden beim Aufklären der „Pushes von mehreren hundert Zeilen“:\n" +
        "\n" +
        "- pushQueue() startete von sieben Stellen, fünf davon außerhalb der Synchronisierungssperre. Zwei\n" +
        "  sich überschneidende Aufrufe lasen dieselbe Warteschlangenseite erneut (das Lesen geht dem\n" +
        "  Push voraus, der einen Netzwerk-Roundtrip dauert) und pushten dieselben Zeilen doppelt:\n" +
        "  zwei identische „queue: N lines pushed“ im Log für eine einzige Markierung. Eine\n" +
        "  eigene Sperre (pushMutex) und nicht syncMutex: die Pipeline hält sie bereits, wenn sie\n" +
        "  die Warteschlange aufruft, und da ein Mutex nicht reentrant ist, wäre das ein Deadlock.\n" +
        "\n" +
        "- Eine Zeile ohne Feed („alles als gelesen markieren“ aus „Alle Artikel“) wurde nur\n" +
        "  an das erste Cloud-Konto gepusht: die Artikel der anderen blieben serverseitig\n" +
        "  ungelesen, die die nächste Abgleichung lokal wieder öffnete. pushPage pusht\n" +
        "  nun die globale Markierung an alle Konten.\n" +
        "\n" +
        "Echt auf dem Emulator verifiziert, mit einem neu verbundenen Feedly-Konto: Lesen eines\n" +
        "Artikels und Zurück auf ungelesen -> ein POST /v3/markers und ein „queue: 1 lines pushed\n" +
        "(1 pages)“ jedes Mal, kein Duplikat mehr."
    ),
    "2026-10-18|17:34|Flux RSS locaux : etat lu conserve, ajout verrouille, suppression complete, sans plafond" to ChangelogTranslation(
    "Lokale RSS-Feeds: Lesestatus bleibt, Hinzufügen gesperrt, vollständiges Löschen, ohne Obergrenze",
    "Fünf Punkte zu manuell eingegebenen Feeds:\n" +
        "\n" +
        "- Lesestatus: `storeArticles` übernimmt `unread`/`readAt` bereits bekannter Artikel für einen lokalen\n" +
        "  Feed (`keepRead`), über `mergeIncomingArticle` und ein erweitertes `ArticleFlags`. Die RSS-Datei\n" +
        "  trägt keine Leseinformationen: jede Synchronisierung setzte alle wieder auf ungelesen.\n" +
        "  Cloud-Konten behalten das Gegenteil (der entfernte Status gilt).\n" +
        "- Hinzufügen: `PressVM.localFeedAdding` deckt das Speichern + die erste Synchronisierung ab; der\n" +
        "  Button im Bildschirm Konten ist deaktiviert und zeigt „Wird hinzugefügt…“, `done` wird in\n" +
        "  allen Fällen aufgerufen (Fehler eingeschlossen).\n" +
        "- Löschen eines lokalen Feeds: Artikel, Extraktions-/Lesespuren, verwaiste Vorschaubilder\n" +
        "  (`gcThumbs`) und Bilder in voller Größe aus dem Coil-Cache (`articleMediaOfFeed` + `htmlImageUrls` →\n" +
        "  `purgeImages`), wobei die noch von einem anderen Feed beanspruchten URLs erhalten bleiben.\n" +
        "- Keine Obergrenze von 30 Feeds mehr: `LocalProvider.stream` fragt alle Feeds ab (Parallelität 8\n" +
        "  bleibt); das `take(30)` ließ einen Teil der Abonnements ohne Artikel.\n" +
        "- Vorschaubilder: `syncThumbs` läuft unter `thumbsMutex` und `syncReadLater` startet keinen Durchlauf mehr\n" +
        "  (die Pipeline startet bereits einen parallel) — zwei gleichzeitige Durchläufe luden dieselben\n" +
        "  Bilder doppelt.\n" +
        "\n" +
        "Live auf dem Emulator mit einem lokalen RSS-Server verifiziert (32 Feeds, Bilder): 32 Feeds bedient\n" +
        "(30 zuvor), Lesestatus nach der Synchronisierung erhalten, Löschen eines Feeds = 1 Bild aus dem\n" +
        "Coil-Cache gelöscht + Vorschaubild entfernt + Artikel/Spuren auf null, Button während des Hinzufügens deaktiviert,\n" +
        "und eine einzige Anfrage pro Bild, obwohl ein redundanter Durchlauf versucht wurde (26/32 doppelt ohne\n" +
        "die Sperre). 83 Unit-Tests, +4 (Erhaltung der Flags, Bilder eines HTML)."
    ),
    "2026-10-18|13:28|Écran article, listes et Réglages : tiroir refermable, Readability, sections, balayage retour, compteur de flux" to ChangelogTranslation(
    "Artikelbildschirm, Listen und Einstellungen: schließbare Schublade, Readability, Abschnitte, Rückwärts-Wischen, Feed-Zähler",
    "- Schublade überall schließbar, Artikelbildschirm eingeschlossen: das Rand-Wischen wird dort\n" +
        "  bei geöffneter Schublade wieder aktiviert, was den Klick außerhalb des Panels reaktiviert (das\n" +
        "  onClose des Material-Scrims folgt gesturesEnabled); es bleibt deaktiviert, wo die Geste nach\n" +
        "  rechts bereits einen Sinn hat (vorheriger Artikel, Zurück auf einer Feed-Liste).\n" +
        "- „Persistentes“ Readability ausgeschaltet: der angeheftete Vollmodus fällt zurück, sobald man\n" +
        "  die Artikelansicht verlässt, und nicht mehr nur bei der Rückkehr zur Startseite; das\n" +
        "  Wischen von einem Artikel zum anderen behält ihn.\n" +
        "- Einstellungen in Abschnitte gegliedert (SettingsSection): Anzeige, Startseite,\n" +
        "  Artikel lesen, Artikellisten, Schriftgrößen, Offline &\n" +
        "  Synchronisierung, Favicons.\n" +
        "- Ordner- oder Feed-Liste: das Wischen nach rechts unter den Artikeln führt\n" +
        "  die Zurück-Aktion aus (wie der Zurück-Button), statt die Schublade zu öffnen.\n" +
        "- Synchronisierungsband: „Artikel werden empfangen… (Feedly, Feed 1/1)“ während\n" +
        "  des Feed-Durchlaufs eines Kontos (Entdeckung, dann Nachholen), wobei die Gesamtzahl\n" +
        "  die der Arbeit der aktuellen Phase ist."
    ),
    "2026-10-18|11:06|Article : Readability reversible, images doubles, gestes bornes" to ChangelogTranslation(
    "Artikel: umkehrbares Readability, doppelte Bilder, begrenzte Gesten",
    "Sieben Punkte, gemeldet nach einer Lesesitzung:\n" +
        "\n" +
        "- „alles als gelesen markieren“ wechselt beim Drücken in einen Rückgängig-Pfeil und der Erfolgs-Toast\n" +
        "  verschwindet: das Rückgängigmachen wird vor dem Schreiben und dem Push an das\n" +
        "  Konto angeboten (die Sekunden dauern können), der Button sagt nichts anderes mehr.\n" +
        "- Artikel-Wischen ohne Nachbar: ein Toast sagt, dass es keinen älteren Artikel\n" +
        "  (nach links) oder neueren (nach rechts) gibt. Der Weg des Fingers wird\n" +
        "  verfolgt, auch wenn sich der Inhalt nicht bewegt (die Geste hatte keine Rückmeldung).\n" +
        "- Ausgeschaltetes Readability bleibt aus: der wieder geöffnete Artikel zeigt die Feed-Version.\n" +
        "  Ausschalten schreibt `content` neu und setzt `fullFetched` auf 0 zurück; bevor `content`\n" +
        "  durch eine Extraktion überschrieben wird, wird die Feed-Version in `summary` beiseitegelegt, wenn sie\n" +
        "  reicher als der RSS-Auszug ist — ein „vollständiger“ Feed-Artikel (Next) kommt nach einem\n" +
        "  Readability-Hin und Her nicht mehr auf den kleinen Auszug gekürzt zurück.\n" +
        "- Feed-Vorschaubild und Inline-Bild: `isSameImage` bereinigt die CDN-Varianten\n" +
        "  (`…-1024x495.webp`, `…__800_800__overflow.jpg`), dasselbe Foto erscheint nicht mehr\n" +
        "  zweimal im Artikel (Les Numeriques, Next).\n" +
        "- Artikeltext als reiner Text (`…Text…<br><img …>`, Les Numeriques): die Textknoten\n" +
        "  der obersten Ebene werden in ein `<p>` gehüllt, sonst zeigte der Artikel\n" +
        "  sein Bild ohne seinen Text.\n" +
        "- AGENTS.md-Hinweis zu den beiden oben genannten Fallstricken. 3 Tests mehr (79 grün).\n" +
        "\n" +
        "Live auf emulator-5554 verifiziert (Next, Les Numeriques, MiniMachines) und in der\n" +
        "Datenbank: das Hin und Her von „alles als gelesen markieren“ gibt die 8 ungelesenen von MiniMachines zurück,\n" +
        "der Next-Artikel kommt mit 3986 Bytes (Feed-Version) und fullFetched = 0 zurück."
    ),
    "2026-10-18|00:28|« Tout marquer lu » Feedly : par identifiants, pas par marqueur de masse" to ChangelogTranslation(
    "Feedly „alles als gelesen markieren“: per Kennungen, nicht per Massenmarker",
    "Feedly akzeptiert und ignoriert dann seine Massenmarker (Typ „feeds“ wie\n" +
        "„categories“, mit oder ohne `asOf`): HTTP 200, leerer Body, `markers/counts`\n" +
        "unverändert (live beobachtet an einem Feed mit 3 ungelesenen). Nur `type\":\"entries\"`\n" +
        "wird angewendet: `FeedlyProvider.markAllRead` / `markAllReadGlobal` zählen daher\n" +
        "die ungelesenen des Feeds serverseitig auf (`streams/ids`) und markieren sie in\n" +
        "Paketen von 100 Kennungen.\n" +
        "\n" +
        "Gewollter Nebeneffekt: die Artikel, die der Server noch als ungelesen sieht, während\n" +
        "die App sie als gelesen markiert hat (Massenmarkierung früherer Versionen, die\n" +
        "ins Leere lief), werden unterwegs nachgeholt; sonst würde die nächste Abgleichung\n" +
        "sie wieder öffnen, da der Server maßgeblich ist.\n" +
        "\n" +
        "Live verifiziert: Feed „Le comptoir du hardware“ (3 serverseitig ungelesen,\n" +
        "0 lokal) → „alles als gelesen markieren“ → GET streams/ids (3), dann POST markers\n" +
        "entries (200) → 0 serverseitig ungelesen, lokale Liste leer und stabil nach einer\n" +
        "manuellen Synchronisierung. Tests +2 (`entries`-Payload, globaler Feed)."
    ),
    "2026-10-17|23:38|« Tout marquer lu » atteint vraiment le serveur (et la file se vide)" to ChangelogTranslation(
    "„Alles als gelesen markieren“ erreicht wirklich den Server (und die Warteschlange leert sich)",
    "- Die Sammelmarkierung erreichte Feedly in der Ansicht „Alle Artikel“ nicht: die\n" +
        "  Warteschlangenzeile ohne Feed wurde ohne Netzwerk verworfen, sodass die nächste Synchronisierung die Artikel wieder öffnete.\n" +
        "  Sie bedeutet nun „das ganze Konto“ (Feedly hat keinen globalen Typ: seine Kategorie\n" +
        "  `global.all`), und `bulkMarkAllRead` erzwingt einen Rückfall Artikel für Artikel bei einem Konto, das\n" +
        "  nicht in Blöcken markieren kann.\n" +
        "- Die Upload-Warteschlange leert sich nicht mehr bei jedem Start: der Anfangszustand von `provider` ist\n" +
        "  „local“, solange die Einstellung nicht gelesen ist, und der Collector leerte die Warteschlange bei *jeder*\n" +
        "  ViewModel-Erzeugung (ausstehende Aktionen gingen nie raus) — durch `drop(1)` gefiltert.\n" +
        "- `pendingSync` liefert nur 100 Zeilen: `pushQueue` verkettet sie (max. 20 Seiten), statt\n" +
        "  bei der ersten zu stoppen, und die Abgleichung schützt **die ganze** Warteschlange (`pendingReadIds`)\n" +
        "  statt ihrer ersten Seite — das öffnete Artikel wieder, die lokal markiert, aber\n" +
        "  noch nicht gepusht waren. Gleiche Korrektur für Read later.\n" +
        "- Das Symbol „alles als gelesen markieren“ wird in der oberen Leiste zu „rückgängig“, solange man die\n" +
        "  Seite nicht verlassen hat; das untere Plättchen erlischt nach 6 s."
    ),
    "2026-10-17|19:52|File montante poussee dans l'ordre + badges de geste article + voisins rattrapes" to ChangelogTranslation(
    "Upload-Warteschlange in Reihenfolge gepusht + Gesten-Badges im Artikel + Nachbarn nachgeholt",
    "pushQueue: Leeren in aufeinanderfolgenden Abschnitten derselben Art (syncActionRuns) statt Gruppierung nach Art. Ein Rückgängig ('unread'), das nach einem noch in der Warteschlange stehenden markAllRead hinzugefügt wird, geht jetzt NACH ihm raus: der Server markiert den ganzen Feed nicht erneut als gelesen und die Abgleichung überschreibt das Rückgängig nicht mehr. Behebt auch die Umkehrung read/unread offline.\n" +
        "\n" +
        "ArticleScreen: während des Wischens folgt das Symbol der für diese Richtung eingestellten Aktion (Stern, gelesen/ungelesen, teilen, Instapaper, Readability); der Navigationspfeil erscheint nur, wenn die Richtung wirklich zu einem vorhandenen Nachbarn navigiert.\n" +
        "\n" +
        "ArticleScreen: die eingefrorenen Nachbarn werden nachgeholt, solange die erfasste Liste leer ist (Wiederaufnahme nach Prozesstod): kein totes Navigationswischen mehr."
    ),
    "2026-10-17|17:55|Corrige le crash a l'ouverture d'un flux (liste imbriquee) + tirage capte sous le dernier article" to ChangelogTranslation(
    "Behebt den Absturz beim Öffnen eines Feeds (verschachtelte Liste) + Ziehen unter dem letzten Artikel erfasst",
    ""
    ),
    "2026-10-17|17:34|Pull-to-refresh: LazyColumn toujours présent pour détecter le geste même en zone vide" to ChangelogTranslation(
    "Pull-to-refresh: LazyColumn immer vorhanden, um die Geste auch in leerem Bereich zu erkennen",
    ""
    ),
    "2026-10-17|17:02|Gestes article configurables + undo + Readability icone + historique 31j + newerThan serveur" to ChangelogTranslation(
    "Konfigurierbare Artikelgesten + Rückgängig + Readability-Symbol + Verlauf 31 T + server-seitiges newerThan",
    ""
    ),
    "2026-10-17|17:01|Pull-to-refresh: zone vide détectée (LazyColumn toujours présent)" to ChangelogTranslation(
    "Pull-to-refresh: leerer Bereich erkannt (LazyColumn immer vorhanden)",
    ""
    ),
    "2026-10-16|23:42|Article: double-tap et pastille unifies sur toggleReadability, meme icone, espace bandeau" to ChangelogTranslation(
    "Artikel: Doppeltippen und Plättchen auf toggleReadability vereinheitlicht, gleiches Symbol, Bandplatz",
    ""
    ),
    "2026-10-16|23:17|Readability: icone pleine si epingle ou complet, coupure toujours possible" to ChangelogTranslation(
    "Readability: gefülltes Symbol bei angeheftet oder vollständig, Ausschalten immer möglich",
    ""
    ),
    "2026-10-16|22:51|Feedly newerThan serveur a 1 mois (31j) + message lenteur au-dela" to ChangelogTranslation(
    "Feedly newerThan serverseitig auf 1 Monat (31 T) + Langsamkeitsmeldung darüber hinaus",
    ""
    ),
    "2026-10-16|22:30|Historique: 1 mois = 31 jours fixes (Feedly), 2+ calendaires" to ChangelogTranslation(
    "Verlauf: 1 Monat = 31 feste Tage (Feedly), 2+ kalendarisch",
    ""
    ),
    "2026-10-16|22:24|Historique par defaut: 3 mois -> 1 mois (fenetre Feedly)" to ChangelogTranslation(
    "Standard-Verlauf: 3 Monate -> 1 Monat (Feedly-Fenster)",
    ""
    ),
    "2026-10-16|22:05|Reglages: detail du cache (articles, images, miniatures)" to ChangelogTranslation(
    "Einstellungen: Cache-Aufschlüsselung (Artikel, Bilder, Miniaturansichten)",
    ""
    ),
    "2026-10-16|20:03|Sync: tete parallele, compteurs mutualises, repli dossier conditionne" to ChangelogTranslation(
    "Sync: paralleler Kopf, gemeinsame Zähler, bedingter Ordner-Fallback",
    ""
    ),
    "2026-10-16|19:11|Sauvegarde: readlater_hashes et favicon_resolved exclus (caches, jamais restaures)" to ChangelogTranslation(
    "Sicherung: readlater_hashes und favicon_resolved ausgeschlossen (Caches, nie wiederhergestellt)",
    ""
    ),
    "2026-10-16|19:03|Readability: icone epinglable + persistance reglable (defaut: coupe a l accueil)" to ChangelogTranslation(
    "Readability: anheftbares Symbol + einstellbare Persistenz (Standard: endet am Startbildschirm)",
    ""
    ),
    "2026-10-16|18:43|A propos: retrait des mentions Inoreader" to ChangelogTranslation(
    "Über: Inoreader-Erwähnungen entfernt",
    ""
    ),
    "2026-10-16|18:39|A propos: resume cherchable des fonctionnalites et regles" to ChangelogTranslation(
    "Über: durchsuchbare Übersicht der Funktionen und Regeln",
    ""
    ),
    "2026-10-16|18:17|Sauvegarde: dossiers locaux seuls, en-tete et compteurs dedupliques" to ChangelogTranslation(
    "Sicherung: nur lokale Ordner, Kopfzeile und Zähler dedupliziert",
    ""
    ),
    "2026-10-16|18:06|Menu appui long: largeur au contenu (IntrinsicSize.Max)" to ChangelogTranslation(
    "Langdruckmenü: Breite am Inhalt (IntrinsicSize.Max)",
    ""
    ),
    "2026-10-16|18:02|Menu appui long: fond neutre, largeur au contenu" to ChangelogTranslation(
    "Langdruckmenü: neutraler Hintergrund, Breite am Inhalt",
    ""
    ),
    "2026-10-16|17:57|Menu appui long: libelles complets visibles, menu decale a gauche si besoin" to ChangelogTranslation(
    "Langdruckmenü: vollständige Beschriftungen sichtbar, Menü bei Bedarf nach links verschoben",
    ""
    ),
    "2026-10-16|17:46|Menu appui long: une seule ligne par option, compteur en suffixe" to ChangelogTranslation(
    "Langdruckmenü: eine Zeile pro Option, Zähler als Suffix",
    ""
    ),
    "2026-10-16|17:15|Menu appui long: libelles complets (2 lignes), ombre portee" to ChangelogTranslation(
    "Langdruckmenü: vollständige Beschriftungen (2 Zeilen), Schlagschatten",
    ""
    ),
    "2026-10-16|17:04|Menu appui long: ancre au point d appui (surface explicite), bascule en bas de liste" to ChangelogTranslation(
    "Langdruckmenü: am Berührungspunkt verankert (explizite Oberfläche), Umschalter am Listenende",
    ""
    ),
    "2026-10-16|01:28|Instapaper : tri alphabétique des tags, recherche pour filtrer les tags, boutons fixes en bas de la modale" to ChangelogTranslation(
    "Instapaper: alphabetische Tag-Sortierung, Suche zum Filtern der Tags, feste Schaltflächen am unteren Rand des Dialogs",
    ""
    ),
    "2026-10-16|00:53|Sauvegarde : ajout des infos version/build au fichier de sauvegarde et à l'écran ; harmonisation de la source de date de build ; remplacement d'export/import par sauvegarde/restauration" to ChangelogTranslation(
    "Sicherung: Versions-/Build-Infos in Datei und Bildschirm ergänzt; einheitliche Quelle für das Build-Datum; Export/Import durch Sicherung/Wiederherstellung ersetzt",
    ""
    ),
    "2026-10-15|20:10|Correction : position du menu contextuel d'appui long près de l'article tapé" to ChangelogTranslation(
    "Korrektur: Position des Langdruck-Kontextmenüs neben dem angetippten Artikel",
    ""
    ),
    "2026-10-15|17:58|Correction : ancrage du menu d'appui long à la position du tap plutôt qu'au centre" to ChangelogTranslation(
    "Korrektur: Langdruckmenü am Tipppunkt statt in der Mitte verankert",
    ""
    ),
    "2026-10-15|16:36|Menu appui long: marquer lus les plus récents/anciens articles" to ChangelogTranslation(
    "Langdruckmenü: neuere/ältere Artikel als gelesen markieren",
    "- Langdruck auf den Rumpf einer Zeile → zentriertes Menü mit zwei Aktionen:\n" +
        "  Artikel, die neuer oder älter als der Anker sind, als gelesen markieren\n" +
        "- Der Anker sowie Favoriten/Read later sind von der Markierung ausgenommen\n" +
        "- splitAround() per Unit-Test geprüft (Anker am Anfang, am Ende, unbekannt)\n" +
        "- markFeedRead() weicht auf markArticlesRead() aus, wenn Ausnahmen\n" +
        "  vorliegen (Favoriten/Read later), statt stiller Markierung pro Feed\n" +
        "- DAO: allUnreadExcludedIds, feedsUnreadExcludedIds, allMarkableIds,\n" +
        "  feedsMarkableIds, feedOfIds, enqueueAll + ArticleFeed\n" +
        "\n" +
        "Co-authored-by: Auto Commit"
    ),
    "2026-10-15|15:53|Favicons directs: icone declaree du site (link rel=icon) + repli initiale" to ChangelogTranslation(
    "Direkte Favicons: vom Site angegebenes Icon (link rel=icon) + Initiale als Rückfall",
    ""
    ),
    "2026-10-15|15:08|Bouton bas: arret centre sur dernier non-lu simple (hors etoile/read later)" to ChangelogTranslation(
    "Abwärts-Schaltfläche: hält am letzten einfachen ungelesenen Artikel (ohne Stern/Read later)",
    ""
    ),
    "2026-10-15|14:52|Bouton bas: 1er appui fin des non-lus, 2e tout en bas (hors favoris/read later)" to ChangelogTranslation(
    "Abwärts-Schaltfläche: 1. Tipp Ende der Ungelesenen, 2. ganz nach unten (ohne Favoriten/Read later)",
    ""
    ),
    "2026-10-15|14:19|Navigation: fondu 700ms -> 150ms, reset perimetre resserre" to ChangelogTranslation(
    "Navigation: Überblendung 700ms -> 150ms, engerer Bereichs-Reset",
    ""
    ),
    "2026-10-15|14:12|Retour accueil: reset perimetre apres le fondu (delay 1s)" to ChangelogTranslation(
    "Zurück zum Start: Bereichs-Reset nach der Überblendung (Verzögerung 1s)",
    ""
    ),
    "2026-10-15|13:57|Retour accueil: reset perimetre a l arrivee, ecran quitte intact" to ChangelogTranslation(
    "Zurück zum Start: Bereichs-Reset bei Ankunft, verlassener Bildschirm unverändert",
    ""
    ),
    "2026-10-15|12:07|Changement de flux: plus de flash des anciens articles (initial null)" to ChangelogTranslation(
    "Feed-Wechsel: kein Aufblitzen der alten Artikel mehr (initial null)",
    ""
    ),
    "2026-10-15|12:00|Teinte fin de ligne sombre: outlineVariant natif (#49454F)" to ChangelogTranslation(
    "Dunkle Zeilenende-Tönung: natives outlineVariant (#49454F)",
    ""
    ),
    "2026-10-15|11:53|Teinte fin de ligne sombre: contour pur (0.0)" to ChangelogTranslation(
    "Dunkle Zeilenende-Tönung: reine Kontur (0.0)",
    ""
    ),
    "2026-10-15|11:50|Teinte fin de ligne: sombre 0.15, clair eclairci (0.07 vers noir)" to ChangelogTranslation(
    "Zeilenende-Tönung: dunkel 0.15, hell aufgehellt (0.07 Richtung Schwarz)",
    ""
    ),
    "2026-10-15|11:44|Bouton de fin de ligne: teinte unique assombrie (sombre + clair, toutes actions)" to ChangelogTranslation(
    "Zeilenende-Schaltfläche: eine einzige abgedunkelte Tönung (dunkel + hell, alle Aktionen)",
    ""
    ),
    "2026-10-15|11:38|Nuit: snackbar et rond lu/non-lu legerement assombris" to ChangelogTranslation(
    "Nacht: Snackbar und Gelesen/Ungelesen-Punkt leicht abgedunkelt",
    ""
    ),
    "2026-10-15|11:22|Desabonnement local: purge aussi les miniatures orphelines" to ChangelogTranslation(
    "Lokales Abbestellen: löscht auch verwaiste Miniaturansichten",
    ""
    ),
    "2026-10-15|11:02|Comptes: reconnexion remplace le jeton sur place (plus de doublon)" to ChangelogTranslation(
    "Konten: Wiederverbindung ersetzt das Token an Ort und Stelle (kein Duplikat mehr)",
    ""
    ),
    "2026-10-15|10:48|Premier chargement: repli dossier immediat via healFeed (sans attendre les compteurs)" to ChangelogTranslation(
    "Erstes Laden: sofortiger Ordner-Fallback über healFeed (ohne auf die Zähler zu warten)",
    ""
    ),
    "2026-10-15|10:29|Snackbar fantome et compteur local: syncStep remis a null, account recharge" to ChangelogTranslation(
    "Geister-Snackbar und lokaler Zähler: syncStep auf null zurückgesetzt, account neu geladen",
    ""
    ),
    "2026-10-15|10:07|Synchro: file par lot, favicons paralleles, drapeaux en 1 requete, timings" to ChangelogTranslation(
    "Sync: Warteschlange in Stapeln, Favicons parallel, Flags in 1 Abfrage, Timings",
    ""
    ),
    "2026-10-15|09:23|Rattrapage: nouvel essai compteurs + avertissement si injoignables" to ChangelogTranslation(
    "Nachholen: neuer Zählerversuch + Warnung bei Nichterreichbarkeit",
    ""
    ),
    "2026-10-15|08:56|Premier chargement: verification des flux integree (decouverte + rattrapage)" to ChangelogTranslation(
    "Erstes Laden: integrierte Feed-Prüfung (Erkennung + Nachholen)",
    ""
    ),
    "2026-10-15|00:13|Découpe FavorisScreen en son propre fichier" to ChangelogTranslation(
    "FavorisScreen in eine eigene Datei aufgeteilt",
    "Verschiebt FavorisScreen und seine privaten Helfer (FavScopeChip, FavScopeChooser,\n" +
        "FavChoiceRow) aus StreamScreen.kt in eine neue Datei FavorisScreen.kt,\n" +
        "konsistent mit der Struktur 1 Bildschirm = 1 Datei (ArticleScreen.kt,\n" +
        "SubscriptionsScreen.kt usw.). Entfernt tote Imports und ungenutzte\n" +
        "Variablen (snackbar, scope)."
    ),
    "2026-10-14|23:23|Rattrapage: repli par dossier quand le flux propre est muet" to ChangelogTranslation(
    "Nachholen: Fallback über den Ordner, wenn der Feed selbst schweigt",
    ""
    ),
    "2026-10-14|23:15|Rattrapage des flux sous-approvisionnes + pages vides suivies (borne 3)" to ChangelogTranslation(
    "Nachholen unterversorgter Feeds + leere Seiten werden verfolgt (Grenze 3)",
    ""
    ),
    "2026-10-14|22:29|Connexion: premiere synchro en un seul passage (plus de synchro + backfill)" to ChangelogTranslation(
    "Anmeldung: erste Synchronisierung in einem Durchgang (kein Sync + Backfill mehr)",
    ""
    ),
    "2026-10-14|22:20|Filtre lu/non-lu memorise par flux (defaut global conserve)" to ChangelogTranslation(
    "Gelesen/Ungelesen-Filter pro Feed gemerkt (globaler Standard bleibt)",
    ""
    ),
    "2026-10-14|22:01|Sauvegarde/Restauration: vue dediee sous Comptes + date de derniere sauvegarde" to ChangelogTranslation(
    "Sicherung/Wiederherstellung: eigene Ansicht unter Konten + Datum der letzten Sicherung",
    ""
    ),
    "2026-10-14|15:54|Cache et desabonnement: purger aussi le contenu Readability (content, traces)" to ChangelogTranslation(
    "Cache und Abbestellen: auch Readability-Inhalt wird gelöscht (content, Spuren)",
    ""
    ),
    "2026-10-14|15:36|Backfill par flux avec arret au quota; read-later pagine jusqu epuisement" to ChangelogTranslation(
    "Backfill pro Feed mit Stopp beim Kontingent; Read-later seitenweise bis zum Ende",
    ""
    ),
    "2026-10-14|14:58|Backfill: rafraichit listes et compteurs apres la taille (sinon perimes)" to ChangelogTranslation(
    "Backfill: aktualisiert Listen und Zähler nach dem Kürzen (sonst veraltet)",
    ""
    ),
    "2026-10-14|14:18|Desabonnement serveur: articles et miniatures des flux retires supprimes" to ChangelogTranslation(
    "Abbestellen am Server: Artikel und Miniaturbilder entfernter Feeds gelöscht",
    ""
    ),
    "2026-10-14|13:42|Nouveau flux: approvisionnement dedie a la decouverte (memes bornes)" to ChangelogTranslation(
    "Neuer Feed: Bereitstellung eigens für die Entdeckung (gleiche Grenzen)",
    ""
    ),
    "2026-10-14|13:20|Reglages: historique renomme (3 mois defaut, hors favoris), echelle accueil rebesee, source favicons + regle export" to ChangelogTranslation(
    "Einstellungen: Verlauf umbenannt (3 Monate Standard, ohne Favoriten), Startskalierung verringert, Favicon-Quelle + Exportregel",
    ""
    ),
    "2026-10-14|12:47|Backfill: etapes taille et miniatures annoncees (plus de bandeau fige)" to ChangelogTranslation(
    "Backfill: Schritte Kürzen und Miniaturbilder werden angezeigt (kein eingefrorenes Banner mehr)",
    ""
    ),
    "2026-10-14|12:38|Backfill: compteur historique borne au plafond (lus/plafond, jamais inverse)" to ChangelogTranslation(
    "Backfill: Verlaufszähler auf die Obergrenze begrenzt (gelesen/Obergrenze, nie umgekehrt)",
    ""
    ),
    "2026-10-14|11:26|Deconnexion: annulation non avalee, menage ordonne, balayage orphelins" to ChangelogTranslation(
    "Abmeldung: Abbruch nicht verschluckt, geordnete Aufräumarbeit, Waisen-Durchlauf",
    ""
    ),
    "2026-10-14|10:34|Backfill borne au quota et a la fenetre historique (reglage mois exporte, compteur X/Y)" to ChangelogTranslation(
    "Backfill begrenzt durch Kontingent und Verlaufsfenster (Monatseinstellung exportiert, Zähler X/Y)",
    ""
    ),
    "2026-10-14|08:56|1ere connexion: accueil vivant de suite, synchro puis historique sequences, deconnexion annule tout" to ChangelogTranslation(
    "Erste Anmeldung: Startseite sofort lebendig, Sync und dann Verlauf nacheinander, Abmeldung bricht alles ab",
    ""
    ),
    "2026-10-14|08:18|Connexion Feedly: retour Accueil des le jeton, premiere synchro ensuite" to ChangelogTranslation(
    "Feedly-Anmeldung: zurück zur Startseite sobald das Token da ist, erste Synchronisierung danach",
    ""
    ),
    "2026-10-14|01:12|Backfill: taille au quota avant les miniatures (ni images perdues ni repousse)" to ChangelogTranslation(
    "Backfill: Kürzen auf das Kontingent vor den Miniaturbildern (keine verlorenen oder zurückgeschobenen Bilder)",
    ""
    ),
    "2026-10-14|01:03|Synchro manuelle sans source: message au lieu du pipeline a vide (dont favicons)" to ChangelogTranslation(
    "Manuelle Synchronisierung ohne Quelle: Meldung statt leerem Pipeline-Durchlauf (Favicons inbegriffen)",
    ""
    ),
    "2026-10-14|00:53|Doc: Feedly sans client ID (page integree + jeton de session), OAuth generique pour Inoreader" to ChangelogTranslation(
    "Doku: Feedly ohne Client-ID (integrierte Seite + Sitzungstoken), generisches OAuth für Inoreader",
    ""
    ),
    "2026-10-14|00:30|OAuth: retour Accueil (pas Comptes) avant la premiere synchro" to ChangelogTranslation(
    "OAuth: zurück zur Startseite (nicht zu Konten) vor der ersten Synchronisierung",
    ""
    ),
    "2026-10-14|00:23|Lancement: pas de synchro sans source; pas de favicons au lancement (manuel inchange)" to ChangelogTranslation(
    "Start: keine Synchronisierung ohne Quelle; keine Favicons beim Start (manuell unverändert)",
    ""
    ),
    "2026-10-14|00:16|OAuth webview: retour comptes des le jeton, premiere synchro dans le scope du modele" to ChangelogTranslation(
    "OAuth-WebView: zurück zu den Konten sobald das Token da ist, erste Synchronisierung im Modell-Scope",
    ""
    ),
    "2026-10-14|00:11|Deconnexion: le dialogue annonce la suppression des articles et miniatures" to ChangelogTranslation(
    "Abmeldung: der Dialog kündigt das Löschen von Artikeln und Miniaturbildern an",
    ""
    ),
    "2026-10-14|00:05|OAuth webview: retour automatique a la page des comptes apres connexion reussie" to ChangelogTranslation(
    "OAuth-WebView: automatische Rückkehr zur Kontenseite nach erfolgreicher Anmeldung",
    ""
    ),
    "2026-10-13|23:59|429: delai via X-RateLimit-Reset de Feedly (affiche le header), libelle heures" to ChangelogTranslation(
    "429: Wartezeit über Feedlys X-RateLimit-Reset (Header wird angezeigt), Beschriftung in Stunden",
    ""
    ),
    "2026-10-13|23:51|Bandeau: boutons haut-bas a 8dp; accueil vide explique; 429 Feedly avec delai; reconciliation/read-later insensibles aux erreurs" to ChangelogTranslation(
    "Banner: Hoch-/Runter-Tasten auf 8dp; leerer Start erklärt; Feedly-429 mit Wartezeit; Abgleich/Read-later unempfindlich gegen Fehler",
    ""
    ),
    "2026-10-13|23:26|Boutons haut-bas souleves au-dessus du bandeau quand il est visible" to ChangelogTranslation(
    "Hoch-/Runter-Tasten über das Banner gehoben, wenn es sichtbar ist",
    ""
    ),
    "2026-10-13|23:21|Read later: saute l import quand le tableau est inchange (hash des IDs)" to ChangelogTranslation(
    "Read later: überspringt den Import, wenn die Liste unverändert ist (Hash der IDs)",
    ""
    ),
    "2026-10-13|22:55|Synchro: Read later en parallele des miniatures (supervisorScope, Read later silencieux)" to ChangelogTranslation(
    "Synchronisierung: Read later parallel zu den Miniaturbildern (supervisorScope, Read later still)",
    ""
    ),
    "2026-10-13|22:51|Synchro sans perimetre, y compris sur les favoris Read later (supprime reloadReadLater)" to ChangelogTranslation(
    "Synchronisierung ohne Bereich, auch bei Read-later-Favoriten (entfernt reloadReadLater)",
    ""
    ),
    "2026-10-13|22:37|Retention: ne balaie que les flux en depassement (GROUP BY au lieu de tous les flux)" to ChangelogTranslation(
    "Aufbewahrung: durchsucht nur Feeds über dem Limit (GROUP BY statt alle Feeds)",
    ""
    ),
    "2026-10-12|23:55|Reconciliation: fusionne les deux lectures en une requete (id, unread) par paquet" to ChangelogTranslation(
    "Abgleich: fasst die beiden Lesevorgänge in einer Abfrage (id, unread) pro Stapel zusammen",
    ""
    ),
    "2026-10-12|23:49|Uniformise les paquets SQLite a 500 (miniatures, etats lus, suppressions)" to ChangelogTranslation(
    "Vereinheitlicht SQLite-Stapel auf 500 (Miniaturbilder, Gelesen-Status, Löschungen)",
    ""
    ),
    "2026-10-12|23:43|Miniatures: palier de progression temporel (200 ms max) au lieu du palier par nombre" to ChangelogTranslation(
    "Miniaturbilder: zeitlicher Fortschrittsschritt (max. 200 ms) statt Schritt nach Anzahl",
    ""
    ),
    "2026-10-12|23:38|Miniatures: palier de progression adaptatif (5 pour cent du total, min 1)" to ChangelogTranslation(
    "Miniaturbilder: angepasster Fortschrittsschritt (5 Prozent der Gesamtzahl, min. 1)",
    ""
    ),
    "2026-10-12|23:30|Miniatures: compteur 0/total immediat; index couvrant pour pendingThumbUrls (DB v5)" to ChangelogTranslation(
    "Miniaturbilder: Zähler 0/Gesamt sofort; abdeckender Index für pendingThumbUrls (DB v5)",
    ""
    ),
    "2026-10-12|23:17|Supprime la synchro planifiee Worker (synchro uniquement app ouverte)" to ChangelogTranslation(
    "Entfernt die geplante Worker-Synchronisierung (Synchronisierung nur bei geöffneter App)",
    ""
    ),
    "2026-10-12|23:05|Sync: etape Reception precise la source (Feedly/flux locaux); message Pas de reseau sans reseau" to ChangelogTranslation(
    "Sync: Schritt Empfang nennt die Quelle (Feedly/lokale Feeds); Meldung Kein Netz ohne Netz",
    ""
    ),
    "2026-10-12|22:53|Refresh sans indicateur; Worker sur pipeline partage avec indicateurs (barre+bandeau)" to ChangelogTranslation(
    "Aktualisieren ohne Anzeige; Worker auf der geteilten Pipeline mit Anzeigen (Leiste + Banner)",
    ""
    ),
    "2026-10-12|17:39|Retention au seul quota par flux, purge 30 jours supprimee" to ChangelogTranslation(
    "Aufbewahrung nur über das Kontingent pro Feed, 30-Tage-Bereinigung entfernt",
    ""
    ),
    "2026-10-12|17:20|Toast applicatif remonte au-dessus du bandeau (setGravity sans effet depuis API 30)" to ChangelogTranslation(
    "App-Toast über das Banner gehoben (setGravity seit API 30 wirkungslos)",
    ""
    ),
    "2026-10-12|17:16|Actualiser favicons : progression dans la snackbar (syncMsg), plus de toasts" to ChangelogTranslation(
    "Favicons aktualisieren: Fortschritt in der Snackbar (syncMsg), keine Toasts mehr",
    ""
    ),
    "2026-10-12|16:57|Actualiser favicons : favicons uniquement, ne touche plus aux miniatures" to ChangelogTranslation(
    "Favicons aktualisieren: nur Favicons, Miniaturbilder bleiben unberührt",
    ""
    ),
    "2026-10-12|16:52|Vider le cache ne supprime plus les articles (images uniquement)" to ChangelogTranslation(
    "Cache leeren löscht keine Artikel mehr (nur Bilder)",
    ""
    ),
    "2026-10-12|16:41|Synchro: pas de bandeau sans message (refresh allume syncing sans syncMsg) + effet unique" to ChangelogTranslation(
    "Sync: kein Banner ohne Meldung (refresh aktiviert syncing ohne syncMsg) + einmaliger Effekt",
    ""
    ),
    "2026-10-12|16:30|Synchro: bandeau flottant d'origine (padding 12dp du slot par defaut) + bandeau persistant jusqu'au message final" to ChangelogTranslation(
    "Sync: ursprüngliches schwebendes Banner (12dp Padding des Standard-Slots) + Banner bleibt bis zur Abschlussmeldung",
    ""
    ),
    "2026-10-12|16:21|Synchro: bandeau via SnackbarHost d'origine + slot live (meme geometrie, compteur sans flicker)" to ChangelogTranslation(
    "Sync: Banner über den ursprünglichen SnackbarHost + Live-Slot (gleiche Geometrie, Zähler ohne Flackern)",
    ""
    ),
    "2026-10-12|16:12|Synchro: compteur de miniatures dans le bandeau (Téléchargement des miniatures… X/Y)" to ChangelogTranslation(
    "Sync: Miniaturbild-Zähler im Banner (Miniaturbilder werden geladen… X/Y)",
    ""
    ),
    "2026-10-12|14:21|Ajout de la date de génération de l'APK sous la version" to ChangelogTranslation(
    "Erstellungsdatum der APK unter der Version hinzugefügt",
    ""
    ),
    "2026-10-12|02:26|Synchro: barre au-dessus du titre sur toutes les vues (Column explicite pour ne pas etre couverte par TopAppBar)" to ChangelogTranslation(
    "Sync: Leiste über dem Titel in allen Ansichten (explizite Column, damit die TopAppBar sie nicht überdeckt)",
    ""
    ),
    "2026-10-11|23:20|UI: barre de progression de synchronisation (SyncProgress) visible depuis toutes les vues" to ChangelogTranslation(
    "UI: Fortschrittsbalken der Synchronisierung (SyncProgress) aus allen Ansichten sichtbar",
    ""
    ),
    "2026-10-11|22:56|UI: snackbar de synchronisation persistante au niveau racine avec durée indéfinie par étape et mise à jour lors des changements de vue" to ChangelogTranslation(
    "UI: dauerhafte Sync-Snackbar auf Root-Ebene mit unbestimmter Dauer pro Schritt und Aktualisierung bei Ansichtswechsel",
    ""
    ),
    "2026-10-11|16:45|Reglages: bouton favicons resserre (padding + retour ligne)" to ChangelogTranslation(
    "Einstellungen: Favicons-Button kompakter (Padding + Zeilenumbruch)",
    ""
    ),
    "2026-10-11|16:36|Reglages: bouton favicons/miniatures tonal avec icone + progression" to ChangelogTranslation(
    "Einstellungen: tonaler Favicons-/Miniaturbild-Button mit Icon + Fortschritt",
    ""
    ),
    "2026-10-11|16:30|Reglages: actualisation images dans le modele (survit a la navigation) + toasts etapes, bouton renomme" to ChangelogTranslation(
    "Einstellungen: Bildaktualisierung im Modell (überlebt die Navigation) + Schritt-Toasts, Button umbenannt",
    ""
    ),
    "2026-10-11|16:13|Synchro: etapes miniatures + favicons (syncFavicons a chaque synchro)" to ChangelogTranslation(
    "Sync: Schritte für Miniaturbilder + Favicons (syncFavicons bei jeder Synchronisierung)",
    ""
    ),
    "2026-10-11|16:07|Synchro: grandes etapes dans le bandeau (envoi, articles, Read later)" to ChangelogTranslation(
    "Sync: Hauptschritte im Banner (Senden, Artikel, Read later)",
    ""
    ),
    "2026-10-11|16:00|Accueil: pull-to-refresh (rond geste uniquement); delai rond 300->100ms" to ChangelogTranslation(
    "Start: Pull-to-Refresh (Kreis nur bei Geste); Verzögerung 300->100ms",
    ""
    ),
    "2026-10-11|15:54|Pull-to-refresh: le rond s'efface au relachement, la synchro garde barre+bouton" to ChangelogTranslation(
    "Pull-to-Refresh: der Kreis verschwindet beim Loslassen, die Sync behält Leiste+Button",
    ""
    ),
    "2026-10-11|15:43|Pull-to-refresh: le rond ne suit que le geste, plus les synchros de fond" to ChangelogTranslation(
    "Pull-to-Refresh: der Kreis folgt nur der Geste, nicht Hintergrund-Syncs",
    ""
    ),
    "2026-10-11|15:35|Favicons: Actualiser vide et re-telecharge aussitot (abonnements + miniatures)" to ChangelogTranslation(
    "Favicons: Aktualisieren leert und lädt sofort neu (Abos + Miniaturbilder)",
    ""
    ),
    "2026-10-11|15:10|Synchro manuelle: annulee (pas de queue) si une synchro est en cours" to ChangelogTranslation(
    "Manueller Sync: abgebrochen (keine Warteschlange), wenn bereits eine Sync läuft",
    ""
    ),
    "2026-10-11|15:04|Synchro: verrou partage (un seul telechargement a la fois), fraicheur reverify sous verrou" to ChangelogTranslation(
    "Sync: gemeinsames Lock (nur ein Download gleichzeitig), Frische unter dem Lock erneut geprüft",
    ""
    ),
    "2026-10-11|14:37|Synchro: lancement, bouton et planifiee identiques (file + articles + Read later); lancement coupe = rien recupere" to ChangelogTranslation(
    "Sync: Start, Button und geplante Ausführung identisch (Warteschlange + Artikel + Read later); abgebrochener Start = nichts abgerufen",
    ""
    ),
    "2026-10-11|00:19|Favoris: filtre par défaut défini sur « Tous les favoris » (all)" to ChangelogTranslation(
    "Favoriten: Standardfilter auf „Alle Favoriten“ (all) gesetzt",
    ""
    ),
    "2026-10-11|00:04|Build: sign release build with debug key for testing/installation" to ChangelogTranslation(
    "Build: Release-Build mit Debug-Schlüssel für Tests/Installation signiert",
    ""
    ),
    "2026-10-10|23:55|Build & features: ajout sauvegarde des lus locaux, correction de recherche, APK release" to ChangelogTranslation(
    "Build & Features: Sicherung der lokalen Gelesen-Markierungen, Suchkorrektur, Release-APK",
    ""
    ),
    "2026-10-10|23:17|Etoile Feedly = Read Later du compte (markAsSaved/markAsUnsaved)" to ChangelogTranslation(
    "Feedly-Stern = Read Later des Kontos (markAsSaved/markAsUnsaved)",
    ""
    ),
    "2026-10-10|22:17|Vues liste/compacte: espace sous le dernier article (boutons haut/bas)" to ChangelogTranslation(
    "Listen-/Kompaktansicht: Platz unter dem letzten Artikel (Hoch-/Runter-Buttons)",
    ""
    ),
    "2026-10-10|22:12|Comptes Instapaper: retire la ligne d'etat dossiers+tags" to ChangelogTranslation(
    "Instapaper-Konten: Statuszeile für Ordner+Tags entfernt",
    ""
    ),
    "2026-10-10|21:58|Sessions expirees: detection 401/403 + reinvite dans Comptes" to ChangelogTranslation(
    "Abgelaufene Sitzungen: 401/403-Erkennung + erneute Aufforderung unter Konten",
    ""
    ),
    "2026-10-10|21:49|Instapaper: session web auto a la connexion, plus de second bouton" to ChangelogTranslation(
    "Instapaper: Web-Sitzung automatisch bei der Anmeldung, kein zweiter Button mehr",
    ""
    ),
    "2026-10-10|21:43|Comptes Instapaper: options d'envoi seulement si connecte" to ChangelogTranslation(
    "Instapaper-Konten: Sendeoptionen nur bei Verbindung",
    ""
    ),
    "2026-10-10|18:06|Instapaper: dossiers + tags via session web, sans cle ni OAuth" to ChangelogTranslation(
    "Instapaper: Ordner + Tags über die Web-Sitzung, ohne Key oder OAuth",
    ""
    ),
    "2026-10-10|00:17|Instapaper: dossier + tags au choix via API v2 (mode direct inchange)" to ChangelogTranslation(
    "Instapaper: Ordner + Tags nach Wahl über API v2 (Direktmodus unverändert)",
    ""
    ),
    "2026-10-09|23:45|Swipes liste: seuil double (144 px, course 320 px)" to ChangelogTranslation(
    "Listen-Swipes: doppelter Schwellenwert (144 px, Weg 320 px)",
    ""
    ),
    "2026-10-09|23:40|Synchro lancement: meme message que synchro manuelle" to ChangelogTranslation(
    "Start-Sync: gleiche Meldung wie manueller Sync",
    ""
    ),
    "2026-10-09|23:35|Worker: meme fenetre anti-doublon qu'au lancement" to ChangelogTranslation(
    "Worker: gleiches Anti-Duplikat-Fenster wie beim Start",
    ""
    ),
    "2026-10-09|23:09|Lancement sans synchro: ni animation ni chargement bruyant" to ChangelogTranslation(
    "Start ohne Sync: keine Animation, kein lautes Laden",
    ""
    ),
    "2026-10-09|22:57|Synchro sautee au lancement: totalement silencieuse" to ChangelogTranslation(
    "Sync beim Start übersprungen: völlig lautlos",
    ""
    ),
    "2026-10-09|22:36|Synchro lancement: fenetre = frequence (defaut 10 min)" to ChangelogTranslation(
    "Start-Sync: Fenster = Häufigkeit (Standard 10 min)",
    ""
    ),
    "2026-10-09|19:51|Reglages: icones d'article dans une modale" to ChangelogTranslation(
    "Einstellungen: Artikel-Symbole in einem Dialog",
    ""
    ),
    "2026-10-09|19:15|Article: icones d'action configurables (choix + ordre)" to ChangelogTranslation(
    "Artikel: konfigurierbare Aktionssymbole (Auswahl + Reihenfolge)",
    ""
    ),
    "2026-10-09|19:02|Article: le voisin ouvert par swipe repart du haut" to ChangelogTranslation(
    "Artikel: der per Wischen geöffnete Nachbar beginnt oben",
    ""
    ),
    "2026-10-09|11:27|Listes de flux: tirer vers le bas synchronise" to ChangelogTranslation(
    "Feed-Listen: Herunterziehen synchronisiert",
    ""
    ),
    "2026-10-08|23:21|Article: ajout du bouton Instapaper à gauche du bouton favoris" to ChangelogTranslation(
    "Artikel: Instapaper-Schaltfläche links neben der Favoriten-Schaltfläche hinzugefügt",
    ""
    ),
    "2026-10-08|18:14|A propos: mention OpenCode, Muse Spark et auteur" to ChangelogTranslation(
    "Über: Nennung von OpenCode, Muse Spark und Autor",
    ""
    ),
    "2026-10-08|18:03|Sauvegarde: secrets proteges, stats sans doublons, favoris affiches" to ChangelogTranslation(
    "Sicherung: Geheimnisse geschützt, Statistiken ohne Duplikate, Favoriten angezeigt",
    ""
    ),
    "2026-10-08|17:32|Swipe vers la droite configurable (memes options que vers la gauche)" to ChangelogTranslation(
    "Wischen nach rechts konfigurierbar (gleiche Optionen wie nach links)",
    ""
    ),
    "2026-10-08|15:09|Reconcile: IDs seuls + skip si total inchange (1 appel au lieu de N pages)" to ChangelogTranslation(
    "Abgleich: nur IDs + Überspringen bei unveränderter Summe (1 Aufruf statt N Seiten)",
    ""
    ),
    "2026-10-08|14:51|Images: plus de borne, tout le stock en une passe (recents d'abord)" to ChangelogTranslation(
    "Bilder: keine Obergrenze mehr, der gesamte Bestand in einem Durchlauf (neueste zuerst)",
    ""
    ),
    "2026-10-08|14:36|Images: 120 recentes par passe, plafond 10 Mo, marquage groupe" to ChangelogTranslation(
    "Bilder: 120 neueste pro Durchlauf, 10-MB-Grenze, gebündelte Markierung",
    ""
    ),
    "2026-10-08|12:28|Sync: flux RSS locaux et comptes en parallele, miniatures x6, log duree" to ChangelogTranslation(
    "Sync: lokale RSS-Feeds und Konten parallel, Vorschaubilder x6, Dauer-Log",
    ""
    ),
    "2026-10-08|12:20|Titres de vues: icone du drawer a gauche (favicon seul en flux precis)" to ChangelogTranslation(
    "Ansichtstitel: Drawer-Symbol links (nur Favicon bei einem bestimmten Feed)",
    ""
    ),
    "2026-10-08|12:14|Curseur position Stats/Reglages/Comptes + Favoris en tete du raccourci" to ChangelogTranslation(
    "Positionsanzeige bei Statistik/Einstellungen/Konten + Favoriten oben in der Kurzauswahl",
    ""
    ),
    "2026-10-08|12:06|Reglages: raccourci et glissement en listes deroulantes" to ChangelogTranslation(
    "Einstellungen: Kurzauswahl und Wischen als Auswahllisten",
    ""
    ),
    "2026-10-08|12:01|Reglages: lignes de pastilles defilantes (Aucun accessible)" to ChangelogTranslation(
    "Einstellungen: scrollbare Chip-Zeilen („Keine“ erreichbar)",
    ""
    ),
    "2026-10-08|11:57|Swipe article configurable: favoris (defaut), lu/non-lu, partager, Instapaper, aucun" to ChangelogTranslation(
    "Konfigurierbares Artikel-Wischen: Favorit (Standard), gelesen/ungelesen, teilen, Instapaper, keins",
    ""
    ),
    "2026-10-08|11:50|Comptes: 3 sections (agregateur + Vos comptes, RSS locaux, services tiers)" to ChangelogTranslation(
    "Konten: 3 Abschnitte (Aggregator + Ihre Konten, lokale RSS, Dienste Dritter)",
    ""
    ),
    "2026-10-08|11:40|Comptes: Feedly/RSS d'abord, comptes tiers (Inoreader, Instapaper) ensuite" to ChangelogTranslation(
    "Konten: zuerst Feedly/RSS, danach Drittanbieter-Konten (Inoreader, Instapaper)",
    ""
    ),
    "2026-10-08|09:27|Instapaper: compte dans Comptes + envoi via raccourci (Simple API)" to ChangelogTranslation(
    "Instapaper: Konto unter Konten + Versand über Kurzauswahl (Simple API)",
    ""
    ),
    "2026-10-08|00:42|Listes: indicateur visuel de position verticale" to ChangelogTranslation(
    "Listen: visuelle Anzeige der vertikalen Position",
    ""
    ),
    "2026-10-08|00:23|Accueil: logo + boutons haut/bas; article: swipe precedent/suivant" to ChangelogTranslation(
    "Start: Logo + Schaltflächen oben/unten; Artikel: Wischen vorheriger/nächster",
    ""
    ),
    "2026-10-08|00:00|Tailles texte: 100% = ancien 125% (menu) et 110% (accueil)" to ChangelogTranslation(
    "Textgrößen: 100 % = bisherige 125 % (Menü) und 110 % (Start)",
    ""
    ),
    "2026-10-07|23:43|Sync: indicateur compteur + Worker + repli sans animations; lu/non-lu sans flash; taille texte Accueil; message fin Synchronisation terminée" to ChangelogTranslation(
    "Sync: Zähler-Anzeige + Worker + Rückfall ohne Animationen; gelesen/ungelesen ohne Aufblitzen; Textgröße Start; Endmeldung „Synchronisierung abgeschlossen“",
    ""
    ),
    "2026-10-07|22:45|Theme: fond jour defaut #D0D0CE" to ChangelogTranslation(
    "Design: Standard-Hintergrund hell #D0D0CE",
    ""
    ),
    "2026-10-07|22:42|Sessions auto: readability, filtre non-lus, entites HTML, divers UI" to ChangelogTranslation(
    "Automatische Sitzungen: Readability, Ungelesen-Filter, HTML-Entities, diverses UI",
    ""
    ),
    "2026-10-07|22:37|Theme: fond jour defaut #FAFAFA, parseHexColor corrige (plantage picker)" to ChangelogTranslation(
    "Design: Standard-Hintergrund hell #FAFAFA, parseHexColor korrigiert (Absturz des Farbwählers)",
    ""
    ),
    "2026-10-07|00:17|Readability Frandroid: conteneurs explicites + anti-bruit tolerant; masque source en flux mono-site; version en bas du drawer" to ChangelogTranslation(
    "Readability Frandroid: explizite Container + tolerante Rausch-Entfernung; Quelle bei Ein-Seiten-Feeds ausgeblendet; Version unten im Drawer",
    ""
    ),
    "2026-10-07|00:03|Filtre non-lus: l'oeil masque les lus collants; titre article -> navigateur externe; decode entites HTML des titres" to ChangelogTranslation(
    "Ungelesen-Filter: das Auge blendet haftende gelesene Einträge aus; Artikeltitel -> externer Browser; HTML-Entities in Titeln dekodiert",
    ""
    ),
    "2026-10-06|23:31|Feedly: connexion via OAuth PKCE, echange du code intercepte" to ChangelogTranslation(
    "Feedly: Anmeldung über OAuth PKCE, Code-Austausch abgefangen",
    ""
    ),
    "2026-10-06|21:58|Nettoyage: supprime le code mort (requetes, providers, VM, worker)" to ChangelogTranslation(
    "Aufräumen: toten Code entfernt (Queries, Provider, VM, Worker)",
    ""
    ),
    "2026-10-06|02:27|Offline: miniatures d'articles en local (ThumbStore)" to ChangelogTranslation(
    "Offline: Artikel-Vorschaubilder lokal (ThumbStore)",
    "ThumbStore: eine Datei pro URL (SHA-1), herunterskaliertes Dekodieren im Magazin-Format (Bildschirmbreite x 180dp), JPEG q85, Transparenz auf Weiß aufgefüllt, gc von verwaisten Dateien/.tmp; imageCached übersteht upsertArticles (REPLACE) über thumbFlagsOf, syncThumbs nach syncDown/readLater/backfill/Kontolöschung, Semaphore 4, beachtet Offline-Bilder und nur WLAN; SyncWorker-Coil-Prefetch durch repo.syncThumbs ersetzt; cacheSize enthält die Vorschaubilder, clearCache/clearImages setzen die Verfolgung zurück; UI: Magazin-/Karten-/Listen-Vorschaubilder aus der lokalen Datei (thumbModel), Tippen auf Favicon/Vorschaubild = gelesen/ungelesen in allen 4 Ansichten (leadTap, sonst öffnet den Artikel), Option mit Erklärung nach oben in den Einstellungen verschoben; DAO: pendingThumbUrls/allThumbUrls/markThumbCached/resetThumbsCached, prune gibt Int zurück; 3 ThumbStore-Tests"
    ),
    "2026-10-06|01:35|Backup: sortOrder dossiers/flux, file restauree non exportee, setByName sur" to ChangelogTranslation(
    "Sicherung: sortOrder für Ordner/Feeds, wiederhergestellte Warteschlange nicht exportiert, setByName an",
    "Export/Import von categories+subscriptions mit sortOrder (Rückfall 0), RESTORED_STARRED in NON_EXPORTED_PREFS, Import filtert unbekannte Typen und zählt nur erfolgreiche Schreibvorgänge, wiederhergestellte Warteschlange bleibt intakt, wenn die Sicherung keine Favoriten enthält, PrefEntry.LongPref für last_sync_at, setByName gibt Boolean zurück (sichere Umwandlung, Int/Long interoperabel), 2 Unit-Tests"
    ),
    "2026-10-06|01:24|UI compact: meta calee sur le titre, etoile de swipe superposee au bouton" to ChangelogTranslation(
    "Kompakte UI: Meta am Titel ausgerichtet, Wisch-Stern über der Schaltfläche",
    "Favicon 24dp in einer 28dp großen antippbaren Box, Meta-Einzug 36dp + Ende auf der Schaltfläche, SwipeToStar(starEnd, metaH), MetaLine Alpha 0,7 und engerer Zeilenabstand, 8dp Abstand vor jeder Tagesüberschrift, AGENTS.md: Steuerung per ADB/UIAutomator"
    ),
    "2026-10-06|00:44|UI: tap favicon/avatar pour marquer lu/non-lu (pref tap_favicon_read)" to ChangelogTranslation(
    "UI: Favicon/Avatar antippen, um gelesen/ungelesen zu markieren (Pref tap_favicon_read)",
    "Kompakt: antippbares Favicon am Titel ausgerichtet, eingerückte Meta, Überschrift nicht fett; Liste: antippbares Bild, maxLines 3; Favoriten: Bereichsleiste in zwei Chips; AGENTS.md ergänzt (Agenten-Notizen)"
    ),
    "2026-10-05|23:24|Ajout pref tap_favicon_read (tap favicon = marquer lu), exposee dans PressVM" to ChangelogTranslation(
    "Pref tap_favicon_read hinzugefügt (Favicon antippen = als gelesen markieren), in PressVM bereitgestellt",
    ""
    ),
    "2026-10-05|01:09|Fix: favScopeArg retourne une portee vide pour le flux ordinaire (ne filtre plus sur starred)" to ChangelogTranslation(
    "Fix: favScopeArg gibt für den normalen Stream einen leeren Bereich zurück (filtert nicht mehr nach starred)",
    ""
    ),
    "2026-10-05|00:56|Initial commit" to ChangelogTranslation(
    "Initial commit",
    ""
    ),
)
