# PressIA - lettore RSS Android moderno, successore di Press

Lettore RSS/Atom offline: Feedly, Inoreader,
FreshRSS, Miniflux, NewsBlur o feed locali, con cartelle, letto/non letto, preferiti, articolo
completo e immagini conservati sul dispositivo.

[Français](README.md) · [English](README.en.md) · [Español](README.es.md) · [Deutsch](README.de.md) · **Italiano** · [Português](README.pt.md)

## Cosa fa l'applicazione

- **Account**: Feedly, Inoreader, FreshRSS, Miniflux, NewsBlur e feed RSS/Atom locali; più account insieme.
- **Cartelle e feed**: creare, rinominare, spostare o eliminare cartelle e iscrizioni; un URL di video YouTube o di tweet segue il suo canale o account.
- **Lettura**: quattro viste, dimensioni del testo regolabili, temi chiaro, scuro, AMOLED o automatico; letto/non letto, preferiti e « Read later » seguono gli account; testi e immagini conservati offline.
- **Articolo completo**: pagina completa estratta su richiesta, conservata e mantenuta nelle sincronizzazioni.
- **Selezione e ricerca**: selezionare testo per cercare nell'app, sul web o tradurlo; ricerca locale, duplicati e statistiche di lettura.
- **Video**: lettore YouTube integrato con schermo intero, video in cima agli articoli dei canali YouTube e file video dei feed.
- **Ascolto**: lettura ad alta voce, comandi dal pannello delle notifiche e dalla schermata di blocco.
- **Regole**: segnano automaticamente letto, preferito o evidenziato da una ricerca salvata e avvisano dei nuovi articoli.
- **Comodità delle liste**: segna letto scorrendo, pulsante «giù» fino all'ultimo non letto, scorrimenti e azioni rapide configurabili.
- **Sincronizzazione in background**: facoltativa, all'intervallo scelto, con notifica dei nuovi articoli.
- **Backup**: esportazione/importazione per sezioni, OPML per i feed locali e copia automatica nel backup di Google.
- **Widget**: ultimi articoli non letti e contatore dei non letti, con aspetto e titolo regolabili.

### In dettaglio

All'uso: le cartelle possono essere unite tra account o separate, e il loro ordine va a Feedly; aggiungere o togliere un feed vale anche per l'account scelto, e l'URL di un video YouTube o di un tweet aggiunge il feed del suo canale o account.

Un articolo aperto conserva estratto e immagini offline; selezionando il testo si può «Cercare nell'app», «Cercare sul web» o «Tradurre», e il doppio tocco estrae l'articolo completo, conservato e mantenuto nelle risincronizzazioni.

I video YouTube si riproducono nell'articolo con schermo intero e titolo; la lettura ad alta voce si controlla dal pannello delle notifiche e dalla schermata di blocco (nessun servizio in primo piano).

Le regole segnano letto, preferito o evidenziato e annunciano i nuovi articoli con avviso o notifica.

La ricerca copre titolo, autore o testo, con duplicati e statistiche di lettura (tempo contato solo in primo piano).

Offline, la coda di letti e preferiti parte al ritorno della rete; la sincronizzazione in background opzionale (1-24 h, solo Wi-Fi) può avvisare dei nuovi articoli.

Il backup esporta/importa per sezioni in JSON (max 20 MB, token opzionali), OPML per i feed locali, con copia automatica per il backup Google; i token degli account sono cifrati dal Keystore Android e vanno ricollegati su un altro dispositivo.

I widget mostrano gli ultimi non letti (tutti, una regola, un feed o cartella, o dalle ultime 1/3/6/12/24 h) o un contatore di non letti, con aspetto e titolo regolabili e aggiornamento tramite una vera sincronizzazione in background.

## Struttura

- `data/local`: Room (`categories`, `subscriptions`, `articles`, `sync_queue`,
  `reading_events`, `extract_events`) + DataStore `Prefs`.
- `data/remote`: contratto `FeedProvider` e le sue implementazioni
  (`FeedlyProvider`, `InoreaderProvider` — FreshRSS eredita da essa —,
  `MinifluxProvider`, `NewsBlurProvider`, `LocalProvider`), servizi Retrofit
  (`CloudApis.kt`), parser RSS/Atom (`LocalRssFetcher.kt`).
- `data`: `PressRepository` (sincronizzazione in discesa e in salita, coda di
  invio, conservazione, applicazione delle regole), account (`AccountService.kt`,
  `Accounts.kt`), «Leggi più tardi» (`ReadLaterService.kt`), cartelle
  (`FolderService.kt`), ricerca (`SearchService.kt`), statistiche
  (`StatsService.kt`), cache e `VACUUM` (`DbMaintenance.kt`), favicon
  (`FaviconService.kt`), passata immagini (`ImagePass.kt`), regole pure di
  sincronizzazione (`PressPlanning.kt`, `PressText.kt`) e regole del database
  (`Database.kt`), backup (`Backup.kt`, `AutoBackup.kt`, `Opml.kt`), letture con
  limite (`Bytes.kt`).
- `data/sync`: passata periodica in background (`BackgroundSync.kt`, WorkManager).
- `data/readability`: estrazione del corpo dell'articolo (Jsoup).
- `di/Locator.kt`: istanziazione condivisa del repository.
- `widget`: i due widget per schermata (`RemoteViews`, configurazione Compose,
  aggiornamento WorkManager) e `data/WidgetConfig.kt` per la loro configurazione.
- `ui`: Compose Material3 intorno a `PressVM` (elenco, articolo, iscrizioni,
  ricerca, duplicati, preferiti, statistiche, impostazioni, account, diario).
- `AppLanguage.kt`: scelta manuale della lingua (sistema, francese, inglese,
  spagnolo, tedesco; Android 13+ usa `LocaleManager`, le versioni precedenti uno
  specchio delle preferenze applicato da `attachBaseContext`).

Nessuna vista XML per gli articoli: le quattro presentazioni sono rami dello
stesso composable (`ArticleRow`); solo i widget per schermata usano layout XML
(`res/layout/widget_*.xml`).

## Lingua

Impostazioni → Lingua offre Sistema, Français, English, Español, Deutsch,
Italiano e Português. Su Android 13+ la scelta è disponibile anche nelle
impostazioni di sistema dell'app; sulle versioni precedenti è memorizzata
dall'app. Le stringhe dell'interfaccia stanno in `values/` (riferimento
francese), `values-en`, `values-es`, `values-de`, `values-it` e `values-pt`; una
chiave mancante è rifiutata da `TranslationsTest`.

## Compilazione

```powershell
./gradlew :app:assembleDebug          # debug APK
./gradlew :app:testDebugUnitTest      # unit tests (JVM)
./gradlew :app:connectedDebugAndroidTest   # instrumented tests (dedicated emulator)
```

I test strumentati **cancellano il database e le preferenze dell'app**: eseguili su
un emulatore dedicato, mai su quello che contiene i tuoi account (vedi `AGENTS.md`).

Min SDK 26, target/compile 37 (Android 17), AGP 9.5 / Gradle 9.9. Kotlin 2.2.10
fornito da AGP, portato a 2.4.20 dai plugin Compose e serialization. Compose 1.12.1
(BOM 2026.09.00), Material3 1.4, Room 2.8.5, DataStore 1.3, Coil 2.7 (SVG incluso),
WorkManager 2.12, Retrofit 3.0 / OkHttp 5.5 / kotlinx-serialization 1.13, Jsoup 1.24.

## Versione e diario

Il numero di versione avanza a ogni modifica consegnata. Toccando il numero di
versione (in fondo al cassetto o nella schermata Informazioni) si apre il diario
delle modifiche, che elenca ogni cambiamento con data, ora e dettagli.

## Licenza

Copyright © 2026 Jean-Cyril Poiraud.

PressIA è distribuito sotto la **GNU Affero General Public License v3.0, e
nient'altro** — `AGPL-3.0-only`, non «o qualsiasi versione successiva» (vedi
`LICENSE`): uso, modifica e ridistribuzione liberi, purché tu conservi gli avvisi
di copyright e renda disponibile il codice sorgente corrispondente — anche quando
il software viene offerto come servizio di rete.

**Uso commerciale senza gli obblighi AGPL** (integrazione in un prodotto chiuso,
servizio online senza pubblicare i sorgenti) richiede una **licenza commerciale**,
concessa su richiesta: vedi `LICENSING.md`.
