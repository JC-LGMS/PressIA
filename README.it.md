# PressIA - lettore RSS Android moderno, successore di Press

Lettore RSS/Atom al 100 % Jetpack Compose, offline-first: Feedly, Inoreader,
FreshRSS, Miniflux, NewsBlur o feed locali, con cartelle, letto/non letto, preferiti, articolo
completo e immagini conservati sul dispositivo.

[Français](README.md) · [English](README.en.md) · [Español](README.es.md) · [Deutsch](README.de.md) · **Italiano** · [Português](README.pt.md)

## Cosa fa l'applicazione

- **Account**: Feedly e Inoreader attraverso la loro pagina ufficiale incorporata
  (token di sessione o cookie recuperati automaticamente), FreshRSS attraverso
  l'indirizzo del server con nome utente e password, Miniflux attraverso
  l'indirizzo del server con nome utente e password (o una chiave API), NewsBlur
  con nome utente e password, e feed RSS/Atom inseriti a mano, senza account. Più
  account convivono senza confondersi.
- **Cartelle**: unite (stesso nome su tutti gli account) o separate (una cartella
  per account). Creare, rinominare o eliminare una cartella va all'account che la
  possiede; l'app la crea lì con il primo feed inserito dentro, e mostra l'account
  sotto ogni cartella durante lo spostamento. «Sposta su» e «Sposta giù» riordinano
  lo schermo, cartella unita compresa, e l'ordine va a Feedly (Inoreader non ha un
  ordine delle cartelle).
- **Feed**: un'icona «+» (Home, menu di una cartella, Account) aggiunge un feed —
  locale, o sull'account scelto: l'iscrizione va all'account prima di essere
  scritta sul dispositivo, e un rifiuto non lascia nulla. «Annulla l'iscrizione» lo
  rimuove anche dall'account, elimina i suoi articoli e le sue immagini, e lo
  riferisce nel banner in basso, passo dopo passo. L'URL di un video o Short di
  YouTube aggiunge il feed del suo canale, quella di un tweet quello del suo account X.
- **Lettura**: quattro viste (elenco, scheda, rivista, compatta — il titolo
  compatto può occupare tre righe), quattro dimensioni del testo, tema
  chiaro/scuro/AMOLED e aspetto automatico in base alla luce ambientale. La barra
  di stato prende il colore dello sfondo o resta nera (nera per impostazione
  predefinita quando il telefono ha i pulsanti di navigazione). Un articolo aperto
  resta offline (estratto del feed, immagini).
- **Selezione**: il testo dell'articolo si può selezionare (pressione prolungata)
  e il menu offre «Cerca nell'app» (libreria locale, nel feed dell'articolo),
  «Cerca sul web» o «Traduci».
- **Articolo completo**: estrazione Readability interna (Jsoup) con doppio tocco,
  conservata nel database e preservata tra le risincronizzazioni.
- **Video**: YouTube riprodotto dentro l'articolo (lettore incorporato, schermo
  intero dell'app, titolo sotto il lettore); un feed di canale YouTube mostra il
  suo video in cima all'articolo e la descrizione in paragrafi (link e hashtag
  cliccabili); un file video di un feed si riproduce nella pagina.
- **Ascoltare un articolo**: il pulsante delle cuffie legge ad alta voce titolo e
  testo; riproduci e pausa, articolo precedente e successivo si comandano dal
  pannello delle notifiche e dalla schermata di blocco (scheda multimediale del
  sistema), toccando la notifica si riapre l'articolo letto. Nessun servizio in
  primo piano: la lettura si ferma se Android chiude l'app.
- **Regole**: una ricerca salvata applica automaticamente le sue azioni (segna
  letto, preferito, evidenzia) dopo ogni sincronizzazione; segnala i nuovi articoli
  con un banner nell'app o una notifica di sistema che, toccata, apre la sua ricerca
  (Android 13+ chiede il permesso).
- **Ricerca locale** (titolo, autore o testo), **duplicati** (titolo normalizzato,
  raggruppati, «tutti tranne il più recente»), **statistiche di lettura**
  (aperture, tempo per feed, attività per giorno, segnati come letti senza
  aprire — conta solo il tempo dell'app in primo piano).
- **Offline**: coda in uscita di letture e stelline inviate quando torna la rete,
  immagini e miniature scaricate sotto un limite, impostazioni «solo Wi-Fi», quota
  per feed e durata della cronologia.
- **Sincronizzazione in background** (opzione, disattivata per impostazione
  predefinita): una passata ogni X ore (da 1 a 24), ad app chiusa — stessi
  articoli, immagini e «Leggi più tardi» del pulsante, senza mostrare nulla tranne
  se «Avvisami dei nuovi articoli» è attivo: una notifica di sistema annuncia allora
  i nuovi articoli ricevuti (Android 13+ chiede il permesso). Android decide il
  momento esatto; «solo Wi-Fi» diventa un vincolo e la passata aspetta la rete.
- **Backup**: esportazione e importazione JSON per sezione (impostazioni,
  statistiche, account, preferiti e letti, token solo se richiesto), importazione
  limitata a 20 MB, OPML per i feed locali (charset del file rispettato) e copia
  automatica silenziosa per il backup Google del telefono. I token degli account
  sono cifrati sul dispositivo dal Keystore di Android: un backup ripristinato su
  un altro dispositivo non può decifrarli e gli account vanno ricollegati.
- **Widget per schermata**: widget grande scorrevole con gli ultimi articoli non
  letti (tutto, una regola, un feed o cartella, o delle ultime 1/3/6/12/24 h) e
  piccolo contatore di non letti; aspetto regolabile (opacità, colori,
  dimensioni, arrotondamento da 0 a 60 dp, titoli su 1 a 3 righe), titolo libero,
  aggiornamento tramite una vera sincronizzazione in background; le loro
  configurazioni viaggiano nella sezione Opzioni del backup.

## Struttura

- `data/local`: Room (`categories`, `subscriptions`, `articles`, `sync_queue`,
  `reading_events`, `extract_events`) + DataStore `Prefs`.
- `data/remote`: contratto `FeedProvider` e le sue implementazioni
  (`FeedlyProvider`, `InoreaderProvider` — FreshRSS eredita da essa —,
  `MinifluxProvider`, `NewsBlurProvider`, `LocalProvider`), servizi Retrofit
  (`CloudApis.kt`), parser RSS/Atom (`LocalRssFetcher.kt`), OAuth (`OAuth.kt`).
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

## Account

**Feedly**: «Accedi con Feedly» apre la pagina ufficiale in una WebView; il token
di sessione viene recuperato e verificato, senza credenziali dell'app da creare.

**Inoreader**: stesso principio (pagina del sito, cookie `al`), oppure accesso
OAuth se dichiari un'app tua (`pressia://oauth/inoreader`). L'API richiede anche
l'«autenticazione applicativa» (`AppId`/`AppKey`), fornita per impostazione
predefinita con quelle dell'estensione ufficiale e sostituibile in Account.

**FreshRSS**: indirizzo del server (API Google Reader abilitata), nome utente e
password. Un server in HTTP semplice si inserisce con `http://`.

**Miniflux**: indirizzo del server (API nativa attiva), nome utente e password —
nell'account viene creata una chiave API e si conserva solo quella —, oppure una
chiave API incollata nel campo password con il nome utente vuoto. Un server in HTTP
semplice si inserisce con `http://`.

**NewsBlur**: nome utente e password; si conserva solo il cookie di sessione
restituito dal servizio.

**Limiti di questi due servizi**: su Miniflux un feed resta sempre in una cartella
(«Feed senza cartella» viene rifiutato; eliminare una cartella sposta prima i suoi
feed in un'altra cartella, ed è rifiutato se è l'ultima); su NewsBlur le sottocartelle
sono mostrate al primo livello e l'eliminazione di una cartella che ne contiene viene
rifiutata. Un feed seguito da più account occupa una sola riga.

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
