// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

/** Entrées du journal en it, chargées à la première ouverture dans cette langue. */
internal val CHANGELOG_IT: Map<String, ChangelogTranslation> = mapOf(
    "2027-01-01|22:34|Correctifs d'audit : défilement, recherche, sauvegarde et dates" to ChangelogTranslation(
    "Correzioni di audit: scorrimento, ricerca, backup e date",
    "Correzioni di audit: segnare come letto scorrendo non segna più senza scorrimento un articolo appena arrivato o rimesso non letto; il filtro non letti di ricerca e widget regola mostra di nuovo preferiti e Read later; il backup ripristina i followers dei feed condivisi; la copia automatica non viene più riscritta solo per lastRunAt delle regole e le regole senza azioni in blocco non elencano più l'intero database; un registro account temporaneamente illeggibile non viene più sovrascritto; eliminare il proprietario di un feed condiviso conserva la coda dell'account che lo eredita; i link e le immagini relativi di un feed locale vengono risolti; una voce senza data riceve la data della sua prima sincronizzazione; il widget pre-Android 12 non blocca più due volte per configurazione e articoli; quattro stringhe inutilizzate vengono rimosse."
    ),
    "2026-12-19|09:12|Correctifs d'audit : flux partagés, file et lecture" to ChangelogTranslation(
    "Correzioni di audit: feed condivisi, coda e lettura",
    "- Feed condivisi: letture, stelle e «segna tutto come letto» vanno a ogni account che segue il feed (abbonati memorizzati, account di origine per articolo); eliminare un account conserva le azioni in attesa del gemello.\n- Segnature in blocco: ricerca, duplicati e regole non toccano più preferiti né «Read later»; «segna tutto come letto» locale resta una sola query; un account scaduto non viene più chiamato.\n- Sincronizzazione: il backup automatico segue l'aggiunta di un feed, «Read later» non riscarica più un servizio senza modifiche e creare una cartella Feedly vuota annulla lo spostamento se il ritorno fallisce.\n- Interfaccia: il lettore YouTube non espone più il suo ponte ad altri siti, lo scorrimento raggruppa gli aggiornamenti, le immagini condivise hanno un nome unico e la finestra Instapaper chiede una sola sessione.\n- Test: tracciamento dei feed condivisi, migrazione 12→13, operazioni sulle cartelle e passata immagini.\n- Verifiche di audit: rimuovere una stella va a ogni account dello stesso servizio che segue il feed, la riconciliazione legge i feed condivisi seguiti dall'account, un disiscrizione parziale pulisce abbonati e coda dell'account rimosso, svuotare la cache attende la fine di una sincronizzazione e la cartella di condivisione tiene una sola immagine."
    ),
    "2026-12-19|01:35|Marquer lu au défilement des listes" to ChangelogTranslation(
    "Segna letto scorrendo nelle liste",
    "Una nuova impostazione « Segna letto scorrendo » (Elenchi di articoli, disattivata per impostazione predefinita) segna come letto ogni articolo non letto che supera una soglia a circa un articolo dalla cima scorrendo una lista col dito, preferiti e « Read later » compresi; la vista rivista segue la stessa regola e non viene disegnato nulla sullo schermo. Gli spostamenti con i pulsanti su/giù non segnano nulla, e lo stato arriva agli account come una lettura normale."
    ),
    "2026-12-19|00:31|Article : bouton Readability retiré, lien navigateur renforcé" to ChangelogTranslation(
    "Articolo: pulsante Readability rimosso, link al browser rafforzato",
    "Il pulsante Readability in fondo all'articolo è rimosso; il pulsante «Apri nel browser» riceve un bordo più marcato e testo semigrassetto."
    ),
    "2026-12-18|23:25|Accueil : marge à gauche des flux sans dossier" to ChangelogTranslation(
    "Home: margine sinistro per i feed senza cartella",
    "Nella pagina Home, i feed senza cartella ricevono un margine sinistro di 10 dp."
    ),
    "2026-12-18|23:18|Article : menu en haut à gauche et actions dans ⋮" to ChangelogTranslation(
    "Articolo: menu generale in alto a sinistra e azioni in ⋮",
    "In un articolo aperto, la scorciatoia al menu generale passa in alto a sinistra; le icone d'azione configurate restano in alto a destra e le altre azioni finiscono in un menu ⋮."
    ),
    "2026-12-18|23:12|Réglages réorganisés en sommaire et barres compactes" to ChangelogTranslation(
    "Impostazioni riorganizzate in menu e cursori compatti",
    "La pagina Impostazioni diventa un menu di sette voci (Generale, Aspetto, Elenchi di articoli, Nell'articolo, Lettura ad alta voce, Offline e sincronizzazione, Archiviazione e favicon), ognuna con il valore attuale riassunto e la propria sottopagina; tutti i cursori adottano quello compatto dei widget."
    ),
    "2026-12-18|12:11|Corrections d'audit : sessions web, sauvegarde et restauration" to ChangelogTranslation(
    "Correzioni di audit: sessioni web, backup e ripristino",
    "Correzioni dei primi 13 punti di audit (la divisione di PressRepository, punto 14, è ancora in analisi).\n\n" +
        "- Sessioni web: il profilo WebView (cookie e localStorage di Feedly/Inoreader) è escluso dal backup Google; disconnettere un account cancella i cookie del servizio (domini inclusi) e lo storage delle pagine di accesso.\n" +
        "- Account: eliminazione e OAuth non vanno più in crash se il Keystore fallisce; il registro rimanente viene sigillato prima di ogni scrittura e la disconnessione segnala un errore invece di un falso successo.\n" +
        "- Backup: le impostazioni numeriche sono validate all'import (`max_items` a 0 non svuota più la libreria), l'esportazione con token viene rifiutata se un segreto cifrato è illeggibile e i letti locali vengono ripristinati in un'unica transazione.\n" +
        "- Copia automatica: il ripristino è serializzato con la scrittura (`ON_PAUSE`, i worker in background e i widget ripristinano prima di sincronizzare).\n" +
        "- Video: le locandine di `<video>` vengono risolte e limitate a http(s), e decodificate sottocampionate (nessun bitmap a dimensione piena in memoria).\n" +
        "- Widget: il pulsante di aggiornamento passa da un receiver non esportato e gli errori di rendering sono isolati; l'avanzamento del provisioning non torna più indietro.\n" +
        "- Rete e OAuth: il cookie di sessione non viene più inviato in un redirect verso un altro host, il cookie di dominio Inoreader viene davvero cancellato e uno stato OAuth consumato non si può ripetere."
    ),
    "2026-12-18|00:30|Vidéo : lecture écran éteint, notification média complète et déverrouillage" to ChangelogTranslation(
    "Video: riproduzione a schermo spento, notifica multimediale completa e sblocco",
    "Riproduzione video a schermo spento: un servizio in primo piano `mediaPlayback` segue la riproduzione effettiva dei video di YouTube e dei tag `<video>` e mantiene la rete disponibile quando l'attività si ferma (senza di esso Android taglia DNS e download, e il video si fermava alla fine del buffer), mentre un blocco parziale tiene sveglio il processore. La sua notifica è una scheda multimediale `MediaStyle` con `MediaSessionCompat` — visibile anche senza `POST_NOTIFICATIONS` — che mostra titolo del video, canale, locandina e un pulsante pausa funzionante (il titolo e la locandina dell'articolo per una `<video>` locale). Al risveglio e allo sblocco, la WebView resta visibile finché il lettore è composto: YouTube non si mette più in pausa; uscire dall'app a schermo acceso lo mette comunque in pausa, e il logo YouTube apre la pagina di visualizzazione fuori dalla WebView."
    ),
    "2026-12-17|23:33|Bouton descendre : l'arrêt compte les favoris et Read later" to ChangelogTranslation(
    "Freccia giù: l'arresto conta anche preferiti e Read later",
    "La freccia giù delle liste si fermava all'ultimo non letto ignorando gli articoli con stella o salvati in \u201CRead later\u201D: si fermava quindi prima di loro. Restano non letti dopo un segno di massa, ora contano come gli altri e l'arresto arriva all'ultimo non letto reale della lista."
    ),
    "2026-12-17|23:17|Lecture vidéo écran éteint et corrections d'audit" to ChangelogTranslation(
    "Video a schermo spento e correzioni dell'audit",
    "Video a schermo spento: l'audio continua a schermo spento (blocco parziale rilasciato in pausa o alla fine), il lettore va in pausa quando si esce dall'applicazione con lo schermo acceso e il logo YouTube apre la pagina di riproduzione fuori dalla WebView; correzioni degli altri 15 punti dell'audit.\n\n" +
        "- Riconciliazione Feedly: un profilo irraggiungibile rende impossibile l'enumerazione e non salva più un segnaposto né una data di controllo completo.\n" +
        "- Read later: un contenuto vuoto che contraddice identificativi non vuoti non svuota più la lista, ed eliminando un account si dimenticano la sua impronta e le sue cache di riconciliazione.\n" +
        "- Statistiche: una sola riga per apertura (aggiornamento e inserimento in una transazione, salvataggio unico dopo ON_STOP).\n" +
        "- 'Segna tutto come letto': una cartella mista locale + cloud segna i feed locali direttamente e conserva una riga massiva per feed cloud.\n" +
        "- Cartelle unite: una rinomina rifiutata ripristina il vecchio nome sugli account già rinominati.\n" +
        "- Visualizzazione: date, etichette e ordinamento seguono la lingua dell'applicazione; 'Home' e 'preferito' sono tradotti; gli avvisi delle regole si accumulano invece di sostituirsi; un passaggio favicon rifiutato non viene più ricordato per un mese.\n" +
        "- Robustezza: un errore del Keystore rifiuta di scrivere token in chiaro, gli accessi Miniflux e NewsBlur leggono con limite, la configurazione dei widget verifica il fornitore, il lint di release è riattivato (con formati delle stringhe corretti) e 231 importazioni inutilizzate vengono rimosse."
    ),
    "2026-12-17|14:14|Flèche « descendre » : descente rapide et arrivée complète" to ChangelogTranslation(
    "Freccia «giù»: discesa rapida e arrivo completo",
    "In un elenco di diverse centinaia di articoli, la freccia in basso aspettava tre secondi e caricava pagine inutili prima di partire: il controllo di un non letto più vecchio contava l'articolo più vecchio già caricato come «più vecchio». Ora chiede una pagina solo quando ne manca davvero una, e la discesa animata è limitata nel tempo come la risalita invece di usare `animateScrollToItem` su elenchi lunghi."
    ),
    "2026-12-17|09:14|Corrections d'audit : comptes, file montante, sauvegarde et affichage" to ChangelogTranslation(
    "Correzioni di audit: account, coda in uscita, backup e visualizzazione",
    "Correzioni dei 14 punti dell'audit.\n\n" +
        "- Feed e cartelle di un vecchio database (proprietario scritto come «feedly») vengono associati all'account migrato, così la proprietà di un feed condiviso e l'eliminazione di un account li ritrovano.\n" +
        "- Backup: un file esportato senza token non sostituisce più gli account del dispositivo.\n" +
        "- SQLite: gli identificatori vengono divisi in gruppi di 500 nei pacchetti di immagini e negli spostamenti di feed; eliminare un account lo rimuove dal registro solo dopo la pulizia del database.\n" +
        "- Coda in uscita: l'annullamento distingue due azioni nello stesso millisecondo in base all'ordine della coda, «segna tutto come letto» non invia nulla quando non viene segnato alcun articolo e il recupero non rilegge più la coda a ogni pagina.\n" +
        "- Account: i 429 vengono seguiti per account (due account Inoreader non si sovrascrivono più), la finestra degli identificativi Inoreader permette di scegliere l'account e i rapidi cambi di lettura/stella sono serializzati.\n" +
        "- Interfaccia: «Ieri» tiene conto del passaggio all'ora legale, i formati di data sono in cache, i modelli di stile del testo sono precompilati e l'inserimento di un server Miniflux/FreshRSS condivide un'unica normalizzazione dell'indirizzo."
    ),
    "2026-12-17|02:20|Ajout d'un flux depuis une vidéo ou un Short YouTube ou un tweet" to ChangelogTranslation(
    "Aggiungere un feed da un video o Short di YouTube o da un tweet",
    "Incollare l'URL di un video o Short di YouTube nel campo di aggiunta di un feed aggiunge il feed RSS del canale che lo ha pubblicato; incollare l'URL di un tweet aggiunge la timeline del suo account X, normalizzata su `x.com/<account>`. Quando l'URL del tweet non contiene il nome (`x.com/i/status/…`), il relè fxtwitter ne trova l'autore. La risoluzione si applica qualunque sia l'account PressIA scelto (Locale o aggregatore): un aggregatore riceve l'indirizzo del feed risolto, e la scelta dell'account resta proposta quando sono configurati più account."
    ),
    "2026-12-17|01:39|Miniflux et NewsBlur : deux agrégateurs cloud de plus" to ChangelogTranslation(
    "Miniflux e NewsBlur: altri due aggregatori cloud",
    "Due nuovi servizi si connettono in Account, con cartelle, abbonamenti, letto/non letto, preferiti e marcatura multipla annullabile.\n\n" +
        "- Miniflux: server auto-ospitato (API REST nativa), accesso con nome utente e password (viene creata una chiave API con descrizione unica e si conserva solo quella) o con una chiave API; cartelle create, rinominate ed eliminate sull'account (i feed vengono spostati prima in un'altra cartella, perché eliminare una cartella elimina anche i suoi feed; rifiutato se è l'ultima), feed aggiunti o rimossi sull'account; uno spostamento verso «Feed senza cartella» viene rifiutato (Miniflux archivia sempre in una cartella).\n" +
        "- NewsBlur: accesso con nome utente e password (si conserva solo il cookie di sessione), cartelle, feed, marcatura letto/non letto e preferiti («Saved stories») sincronizzati; le cartelle annidate vengono mostrate al primo livello e la loro eliminazione è rifiutata.\n" +
        "- Entrambi i servizi alimentano il proprio insieme di preferiti («Preferiti - Miniflux», «Preferiti - NewsBlur»), condividono l'identità del feed per URL con gli altri account (un feed seguito da più account occupa una sola riga) e passano per le stesse regole e la stessa sincronizzazione."
    ),
    "2026-12-17|00:01|Audit de contrôle : flux partagés, ajout de flux, journal et migration Room" to ChangelogTranslation(
    "Audit di controllo: feed condivisi, aggiunta feed, diario e migrazione Room",
    "Correzioni dei punti rimasti dell'audit.\n\nUn feed condiviso tra due account mantiene ora la cartella del suo primo proprietario anche quando questi non lo ha archiviato da nessuna parte (la cartella non salta più a ogni sincronizzazione). L'aggiunta di un feed applica subito le regole attive e aggiorna i widget. Un rifiuto definitivo in coda viene registrato con l'etichetta completa dell'account, che lo stato del feed ritrova. I widget attendono la fine del proprio aggiornamento prima di restituire il controllo (nessuna perdita se il processo muore subito dopo una lettura). Le statistiche per cartella distinguono le cartelle omonime per servizio, e un test strumentato verifica l'intera catena di migrazioni Room v1 → v12."
    ),
    "2026-12-16|23:28|Corrections d'audit : comptes, règles, widgets et statistiques" to ChangelogTranslation(
    "Correzioni di audit: account, regole, widget e statistiche",
    "Varie correzioni di affidabilità e visualizzazione.\n\nGli ID applicazione Inoreader inseriti per OAuth vengono salvati solo dopo uno scambio riuscito: un inserimento errato non rompe più tutti gli account Inoreader. Il registro degli account non tiene più il proprio blocco durante le chiamate di rete all'aggiunta di un account, e il recupero iniziale di un account conserva il proprietario di un feed condiviso. L'applicazione delle regole è serializzata (evidenziazioni e notifiche non si sovrappongono più) e una notifica di regola apre la ricerca giusta all'avvio a freddo. Gli articoli dei feed locali non affollano più la coda in uscita. I widget si aggiornano dopo la cancellazione di un account o di un feed e dopo la prima sincronizzazione, e i loro aggiornamenti sono raggruppati durante la lettura veloce. Le statistiche per feed non uniscono più due feed omonimi e non dividono più per zero. Le notifiche di regola aggiornano il proprio intent, due etichette di accessibilità sono tradotte e lo schema Room è esportato."
    ),
    "2026-12-16|01:20|Lecture vocale : la notification média réutilise l'activité ouverte" to ChangelogTranslation(
    "Lettura vocale: la notifica multimediale riusa l'attività aperta",
    "Aprire l'articolo dalla notifica multimediale durante la lettura creava una seconda attività con la propria sessione di lettura inattiva: la barra di lettura sembrava chiusa e il suo pulsante non comandava la lettura in corso. `MainActivity` passa a `singleTop` nel manifest e l'intento della notifica usa un codice di richiesta distinto: l'attività già aperta riceve il tocco e ritrova la sessione in corso."
    ),
    "2026-12-16|01:13|Lecture vocale : la notification rouvre l'article sans couper la lecture, boutons réparés" to ChangelogTranslation(
    "Lettura vocale: la notifica riapre l'articolo senza interrompere la lettura, pulsanti riparati",
    "Toccare la notifica multimediale impilava una seconda attività (barra di lettura chiusa, sessione nuova inattiva) e una seconda pagina articolo la cui chiusura tagliava la lettura: l'intento riusa l'attività già aperta e la navigazione non si muove quando l'articolo in lettura è già mostrato. I pulsanti precedente / riproduci-pausa / successivo della notifica passano per un ricevitore proprio di PressIA (il `MediaButtonReceiver` di AndroidX richiede un servizio multimediale assente): riproduci, pausa e cambio articolo rispondono di nuovo."
    ),
    "2026-12-16|01:06|Lecture vocale : la carte média du volet n'est plus bloquée par la permission de notifications" to ChangelogTranslation(
    "Lettura vocale: la scheda multimediale del pannello non è più bloccata dal permesso di notifiche",
    "La lettura audio di un articolo non mostrava i comandi né nel pannello delle notifiche né nella barra di stato quando l'app non aveva il permesso di notifiche (Android 13+): PressIA lo chiede solo per le notifiche delle regole, e un controllo dell'app bloccava la notifica multimediale che il sistema invece esenta. Ora viene pubblicata senza quella condizione; il sistema la mostra solo se l'utente non ha disattivato le notifiche dell'app."
    ),
    "2026-12-16|00:48|Articles YouTube : vidéo en tête et description mise en forme" to ChangelogTranslation(
    "Articoli YouTube: video in cima e descrizione formattata",
    "Un feed di un canale YouTube contiene solo la descrizione: il video non è nell'HTML e l'articolo si apriva senza. Ora viene preso dal link della voce e mostrato in cima all'articolo, senza doppioni quando il feed integra già il suo video. La descrizione, fornita in testo semplice, conserva i paragrafi e gli a capo, le righe di separazione (____), gli indirizzi web e gli hashtag cliccabili (la pagina dell'hashtag su YouTube), e le righe di titolo isolate diventano sottotitoli; il testo degli articoli ha anche un po' più d'aria tra i paragrafi."
    ),
    "2026-12-15|23:56|Widgets d'écran : articles non lus, compteur et actualisation" to ChangelogTranslation(
    "Widget per schermata: articoli non letti, contatore e aggiornamento",
    "Due widget di PressIA per la schermata iniziale e il loro aggiornamento.\n\n" +
        "- Widget grande: gli ultimi articoli non letti di tutto, di una regola, di un feed o di una cartella, oppure delle ultime X ore (1, 3, 6, 12 o 24 h), in un elenco scorrevole; aspetto regolabile (opacità, colore di sfondo, colore del testo, dimensioni di titoli e fonti, arrotondamento da 0 a 60 dp, titoli su 1, 2 o 3 righe, titolo visibile o nascosto, da 1 a 100 articoli); titolo libero.\n" +
        "- Widget piccolo contatore: il numero di non letti di tutto o di un feed / cartella, con titolo libero visibile o nascosto, carattere e dimensione del carattere regolabili e lo stesso aspetto.\n" +
        "- Aggiornamento: il pulsante avvia una vera sincronizzazione in background (WorkManager) e gira fino alla fine; un articolo letto sparisce dal widget e i widget si aggiornano dopo ogni lettura, marcatura o sincronizzazione.\n" +
        "- Configurazione: un'anteprima dal vivo e controlli compatti; le configurazioni dei widget viaggiano nella sezione Opzioni del backup."
    ),
    "2026-12-15|02:28|Audit : sauvegarde chiffrée, pagination du balayage et corrections" to ChangelogTranslation(
    "Audit: backup cifrato, scorrimento a pagine e correzioni",
    "Correzioni dall'audit completo del repository.\n\n" +
        "- Backup: il registro degli account e il token storico vengono decifrati all'esportazione quando i token sono inclusi, poi ricifrati all'importazione; ripristinare un file con token funziona e non cancella più gli account locali.\n" +
        "- Feedly: lo storage web della pagina di accesso viene svuotato all'apertura; un vecchio token non ricollega più l'account precedente.\n" +
        "- Sessione scaduta: l'aggiornamento del registro degli avvisi usa il proprio blocco; un accesso concorrente non perde più l'avviso di un altro account.\n" +
        "- Articoli: solo gli URL http/https si aprono fuori dall'app (link nel corpo e pulsante «Apri nel browser»).\n" +
        "- Riconciliazione: un «segna tutto come letto» in coda non viene più riaperto dal delta di lettura.\n" +
        "- Scorrimento degli articoli: l'elenco dei vicini viene caricato a pagine (limitato a 4 000 ID) invece di ricaricare tutto a ogni bordo.\n" +
        "- Il ripiego Feedly sui contenuti è limitato (pagine e stallo); le risposte FreshRSS, Instapaper e oEmbed vengono lette con un limite; l'impronta del backup automatico segue la soglia delle letture; Preferiti riparte dalla prima pagina al cambio di ambito; la chiave del Keystore resta in memoria; i due notificatori condividono il codice e sono stati rimossi gli import inutili.\n" +
        "- Importazione: un token non testuale nel file viene scartato invece di far fallire il ripristino.\n" +
        "- Feedly: creare una cartella vuota riporta il feed nella sua cartella originale senza lasciarlo anche nella nuova.\n" +
        "- La password di Instapaper e le chiavi segrete dell'applicazione sono cifrate a riposo dal Keystore, decifrate all'esportazione con i token e ricifrate all'importazione.\n" +
        "- Sintesi vocale: un errore del motore chiude la notifica e rilascia la sessione multimediale.\n" +
        "- Diario: lo stato di un feed non mostra più l'errore di un altro account.\n" +
        "- Miniature perse: un nuovo download fallito viene ritentato alla sincronizzazione successiva della sessione.\n" +
        "- Apertura esterna: un link non web non viene più segnato come letto senza aprire nulla; Preferiti azzera la paginazione prima della query e sono stati rimossi gli import inutili della schermata Statistiche."
    ),
    "2026-12-15|01:33|Notification des nouveaux articles reçus en arrière-plan" to ChangelogTranslation(
    "Notifica dei nuovi articoli ricevuti in background",
    "La sincronizzazione in background, finora silenziosa, ora può annunciare cosa ha ricevuto.\n" +
        "\n" +
        "- Nuova impostazione in Impostazioni, accanto a «Sincronizzazione in background»: «Avvisami dei nuovi articoli». Una passata in background che riceve almeno un nuovo articolo pubblica una notifica di sistema («Nuovi articoli», con il numero); toccandola si apre PressIA.\n" +
        "- Disattivata di default; Android 13+ chiede il permesso all'attivazione. La notifica non viene pubblicata se le notifiche dell'app sono disattivate nel sistema.\n" +
        "- L'impostazione segue backup e ripristino (`background_sync_notify`) e non cambia le passate manuali né quelle ad app aperta."
    ),
    "2026-12-15|00:59|Règles par notification, jetons chiffrés, lecture pilotée depuis le volet" to ChangelogTranslation(
    "Notifiche delle regole, token cifrati, lettura dal pannello",
    "Tre aggiunte dalla 1.58.\n" +
        "\n" +
        "- Le regole hanno due impostazioni distinte: l'avviso nell'app e una notifica di sistema (anche ad app chiusa) che, toccata, apre la ricerca della regola. Android 13+ chiede il permesso all'attivazione.\n" +
        "- I token degli account sono cifrati a riposo con il Keystore di Android: un file di preferenze copiato non contiene più alcun token leggibile. Un backup ripristinato su un altro dispositivo non può decifrarli: gli account vanno ricollegati.\n" +
        "- La lettura dell'articolo si comanda dal pannello delle notifiche e dalla schermata di blocco (riproduci / pausa, articolo precedente / successivo), con il titolo dell'articolo; toccando la notifica si riapre l'articolo letto. Continua a schermo bloccato e in background, ma senza servizio in primo piano: si ferma se Android chiude l'app."
    ),
    "2026-12-14|01:39|Images : un article lu ne déclenche plus de téléchargement" to ChangelogTranslation(
    "Immagini: un articolo letto non avvia più download",
    "Le immagini di un articolo già letto non venivano più mostrate da nessuna parte, ma la sincronizzazione continuava a scaricarle in background: la passata ritentava all'infinito indirizzi di cui nessuno aveva bisogno, e gli articoli letti occupavano la coda davanti ai non letti.\n" +
        "\n" +
        "- La passata delle immagini prende solo articoli non letti (`imageCached = 0 AND unread = 1`, pagine successive comprese); il controllo delle miniature sparite dal disco segue la stessa regola.\n" +
        "- Le immagini di un articolo letto arrivano alla sua apertura, come prima (file locale se c'è, rete altrimenti).\n" +
        "- Un articolo rimesso tra i non letti torna in coda; il suo indicatore `imageCached` può restare a 0 finché è letto, senza bloccare nulla.\n" +
        "- Nessuna migrazione: il filtro si aggiunge alle query, l'indice su `imageCached` resta lo stesso."
    ),
    "2026-12-14|01:20|Sélection de texte : les actions passent par le menu du système" to ChangelogTranslation(
    "Selezione del testo: le azioni passano al menu di sistema",
    "Compose 1.12 disegna da sé il menu di selezione: l'app ora disegna il proprio, che riprende le voci del sistema e vi aggiunge le sue.\n" +
        "\n" +
        "- Il menu mantiene i comandi di testo del sistema e le azioni delle altre app (per esempio «Traduci» di Google Traduttore), poi aggiunge le tre azioni di lettura: Cerca nell'app, Cerca su Internet, Traduci.\n" +
        "- Quelle azioni arrivano solo se il manifest le dichiara (`<queries>`): da Android 11 il sistema nasconde le altre app e il menu non ne mostrava nessuna.\n" +
        "- Il testo selezionato viene letto direttamente, senza passare dagli appunti.\n" +
        "- La traduzione conserva la struttura del testo: titolo, sottotitoli, elenchi e citazioni vanno ognuno sulla propria riga, contrassegnati come tali.\n" +
        "- La barra fatta in casa e il flag sperimentale di Compose che la teneva in vita spariscono."
    ),
    "2026-12-12|23:53|Sélection d'article : le menu reste après « Tout sélectionner »" to ChangelogTranslation(
    "Selezione di un articolo: il menu resta dopo «Seleziona tutto»",
    "Il menu di selezione di un articolo (pressione prolungata) si chiudeva appena toccavi «Seleziona tutto»: dovevi premere di nuovo sul testo per copiare, cercare o tradurre. Ora resta aperto, posizionato sulla selezione completa, per scegliere subito un'azione."
    ),
    "2026-12-12|23:25|Interface multilingue : six langues" to ChangelogTranslation(
    "Interfaccia multilingue: sei lingue",
    "Traduzione completa dell'interfaccia, tramite risorse Android.\n" +
        "\n" +
        "- Lingue aggiunte: inglese, spagnolo, tedesco, italiano e portoghese; il francese resta la lingua d'origine. Tutta l'interfaccia passa da risorse, messaggi di sincronizzazione ed errori compresi.\n" +
        "- Impostazioni → « Lingua »: sistema o una delle sei lingue. Android 13+ passa da `LocaleManager` (la scelta compare anche nelle impostazioni di sistema); le versioni precedenti da uno specchio di preferenze, tenuto aggiornato durante la sessione.\n" +
        "- Date, ore, dimensioni, durate e voci di lettura seguono la lingua scelta; il diario delle modifiche e i sei README sono tradotti anch'essi."
    ),
    "2026-12-11|01:41|Audit : comptes et « Read later » extraits, quinze corrections" to ChangelogTranslation(
    "Audit: account e « Read later » estratti, quindici correzioni",
    "Audit completo del repository, poi correzioni.\n" +
        "\n" +
        "Suddivisione:\n" +
        "- `AccountService`: registro degli account, token, rinnovo Inoreader e sessioni scadute; i suoi tre lock ora vivono lì.\n" +
        "- `ReadLaterService`: tabella « Read later » degli account, la sua impronta e il suo lock.\n" +
        "- `PressRepository` non tocca più direttamente account, sessioni scadute né impronte « Read later »; l'import del backup e la copia automatica passano dai servizi.\n" +
        "\n" +
        "Correzioni:\n" +
        "- Passata immagini letta a pagine (cursore `published, id`): la libreria e tutti i suoi URL non vengono più tenuti in memoria.\n" +
        "- « Segna tutto come letto » decide i preferiti sotto il lock degli articoli; l'annullamento passa dal riferimento `readAt`, senza conservare la lista, e gli aggiornamenti non toccano più gli articoli già letti.\n" +
        "- Rinomina di una cartella unita: stop al primo rifiuto dell'account.\n" +
        "- Eliminazione di un account offline: niente più chiamate di rete in serie sotto il lock di sincronizzazione.\n" +
        "- Import OPML raggruppato: niente più scansioni dell'intera tabella per ogni feed.\n" +
        "- Impronta della copia automatica calcolata prima dell'export.\n" +
        "- Fine sincronizzazione comune alla sincronizzazione normale e alla prima connessione.\n" +
        "- Contatore delle novità senza duplicati, formattatori di data riutilizzati per thread, codice morto rimosso.\n" +
        "- Test strumentati: ciclo di vita di un account (feed condiviso, eliminazione, ripiego « Read later ») e annullamento di un marcatore di massa."
    ),
    "2026-12-11|00:11|Journal : encodage de l'entrée 1.50 corrigé" to ChangelogTranslation(
    "Diario: corretta la codifica della voce 1.50",
    "Gli accenti della voce 1.50 del diario (import del backup, immagini, occhio, regole, cursore) erano sostituiti dal carattere di sostituzione U+FFFD fin dal suo inserimento: « fusionn? » invece di « fusionné ». Il testo è riscritto con i suoi accenti e « œil » è ripristinato."
    ),
    "2026-12-11|00:00|Découpage interne : la passe images sort du dépôt" to ChangelogTranslation(
    "Suddivisione interna: la passata immagini esce dal repository",
    "Seguito della suddivisione della 1.51. `PressRepository` passa da circa 4 020 a 3 780 righe; il lock delle immagini cambia proprietario.\n" +
        "\n" +
        "- `ImagePass` possiede la passata immagini e il suo lock: miniature dichiarate, immagini del corpo, precaricamento Coil, rilevamento dei file di miniatura mancanti, errori e resoconto. Il repository mantiene `syncImagesSafely` in delega e le proprietà `imageFailures` / `imagesInterrupted` lette dallo schermo.\n" +
        "- Il marcatore « immagini di questo articolo presenti » tocca la stessa riga di `storeArticles`: resta sotto il lock degli articoli, fornito da un callback (`markCached`). Il componente non riceve mai `articlesMutex`.\n" +
        "- Il diario di sincronizzazione e il permesso di rete (« Immagini offline », « Solo Wi-Fi ») sono iniettati; « Svuota la cache » azzera il rilevamento con `resetAudit()`.\n" +
        "- Verificato: 234 test unitari, 41 test strumentati (compresi i due test di concorrenza), APK debug e release."
    ),
    "2026-12-10|21:39|Recherche : l'œil « non-lus » est mémorisé" to ChangelogTranslation(
    "Ricerca: l'occhio « non letti » viene memorizzato",
    "Il filtro della schermata Ricerca andava perso a ogni chiusura (ripartiva su « tutti i risultati »). Ora vive nella preferenza `search_unread_only`, come l'occhio delle liste: sopravvive al riavvio e segue un backup."
    ),
    "2026-12-10|09:33|Découpage interne : dossiers, recherche, stats, cache et favicons sortis du dépôt" to ChangelogTranslation(
    "Suddivisione interna: cartelle, ricerca, statistiche, cache e favicon usciti dal repository",
    "Refactoring senza cambi di comportamento: `PressRepository` passa da circa 5 600 a 4 190 righe, e i lock restano da lui.\n" +
        "\n" +
        "- Regole pure di sincronizzazione uscite in `PressPlanning.kt` (finestre di storico, coda in salita, cartelle, quote) e `PressText.kt` (formati, statistiche, FTS); `buildDatabase` in `Database.kt`. Nessuno spostamento di lock.\n" +
        "- `FolderService`: cartelle (creazione presso l'account, rinomina, eliminazione, spostamento, ordine) e lettura delle iscrizioni. Riceve il registro degli account e la fabbrica dei fornitori, non i loro lock.\n" +
        "- `SearchService` (indice FTS4 e SQL grezzo), `StatsService` (statistiche e azzeramento), `DbMaintenance` (misura della cache, `VACUUM`) e `FaviconService` (passata mensile, precaricamento): nessuna presa del lock di sincronizzazione.\n" +
        "- I metodi pubblici del repository restano come deleghe di una riga: l'interfaccia e i test strumentati non cambiano. `applyRules`, gli articoli (`articlesMutex`), la sincronizzazione e il registro degli account restano nel repository.\n" +
        "- Verificato: 234 test unitari, 39 test strumentati sull'emulatore dedicato, APK debug e release.\n" +
        "\n" +
        "Non ritenuto: dividere la coda in salita e la passata immagini, che possiedono i lock `pushMutex` e `imagesMutex`; sarà un passo separato, con un test di concorrenza."
    ),
    "2026-12-10|00:36|Import de sauvegarde : comptes fusionnés, flux sans propriétaire écartés" to ChangelogTranslation(
    "Import del backup: account uniti, feed senza proprietario scartati",
    "Correzioni dall'audit del repository.\n" +
        "\n" +
        "- Import di un backup con token: il registro degli account è **unito** con quello del dispositivo invece di essere sostituito. Un account connesso dopo il backup non viene più cancellato (i suoi feed restavano senza proprietario: mai più sincronizzati e impossibili da « disconnettere »). Un feed di account viene importato solo se il suo account esiste sul dispositivo; il suo identificativo di account segue quello del dispositivo quando il token è cambiato (stesso utente). Test aggiunti.\n" +
        "- Passata immagini: il rilevamento delle miniature il cui file è sparito dal disco non avviene più a ogni sincronizzazione (due `exists()` per URL su tutta la libreria) ma una volta per avvio, o dopo uno svuotamento della cache.\n" +
        "- Occhio « solo non letti »: la preferenza è scritta in un'unica scrittura DataStore; due commutazioni ravvicinate su due feed non perdono più la scelta di uno.\n" +
        "- Regole: la cancellazione delle evidenziazioni è sotto il lock degli articoli, come la loro applicazione (salvare una regola durante una sincronizzazione poteva riapplicare un segno cancellato). La passata è coperta da un test su un database reale.\n" +
        "- Cursore: una sola implementazione (articolo, liste, diario); quello del diario, rimasto sul vecchio calcolo in numero di elementi, ora conta i pixel come gli altri.\n" +
        "- Lettura vocale: cinque accessor mai chiamati rimossi. Apertura di un articolo: una sola richiesta per il nome del feed (due prima). « Svuota la cache » non svuota più due volte la cache delle immagini."
    ),
    "2026-12-09|23:48|Read later : plus de marques perdues, « Tout marquer lu » plus annulé, flux locaux allégés" to ChangelogTranslation(
    "Read later: niente più marche perse, « Segna tutto come letto » non più annullato, feed locali alleggeriti",
    "Verifica dei punti dell'audit, poi correzione di quelli che reggevano.\n" +
        "\n" +
        "- « Read later »: l'impronta della tabella è svuotata **prima** della cancellazione delle marche locali. Un'interruzione del processo tra le due lasciava gli articoli smarcati e l'impronta invariata, quindi mai reimportati — la lista restava vuota fino al minimo cambiamento lato server.\n" +
        "- Riconciliazione: un « segna tutto come letto » ancora in coda non apre più la riapertura degli articoli che copre. Il server non l'ha ancora visto e li annuncia non letti: riaprirli annullava il gesto dell'utente quando l'invio falliva (429, interruzione, 5xx). Test esteso.\n" +
        "- Feed locali: il documento XML non viene più analizzato due volte (articoli poi titolo), e le espressioni regolari (immagine della voce, estensione dell'immagine, charset, prima immagine di una voce di account) sono compilate una volta invece di una per articolo.\n" +
        "- Feed locali: due voci diverse che cadono sullo stesso `hashCode` non si sovrascrivono più al salvataggio (la seconda riceve un suffisso); una voce davvero ripetuta mantiene lo stesso identificativo.\n" +
        "- Account X: la punteggiatura che segue un URL (« …/page). ») resta nel testo invece di sparire. Test aggiunto.\n" +
        "- Backup: `expired_accounts` rimossa dalle opzioni — era sempre filtrata sia all'export sia all'import, quindi mai scritta.\n" +
        "\n" +
        "Non ritenuto dopo verifica: la duplicazione dell'encoder URL tra OAuth e Instapaper (uno codifica lo spazio in `%20`, l'altro in `+`, per un corpo di form), e l'assenza di consumo del « unread » in `undoneReadRows` (la coda è svuotata tra due pagine, lo stato finale resta corretto)."
    ),
    "2026-12-09|17:24|Images AVIF : proxy refusé, repli sur l'origine et décodage" to ChangelogTranslation(
    "Immagini AVIF: proxy rifiutato, ripiego sull'origine e decodifica",
    "FrAndroid serve le sue immagini AVIF tramite un proxy di ridimensionamento che le rifiuta (HTTP 400): la miniatura veniva richiesta a ogni sincronizzazione e restava assente.\n" +
        "\n" +
        "- Un'immagine AVIF che il proxy rifiuta (4xx) viene richiesta alla sua origine, senza la richiesta di ridimensionamento (`avifOriginUrl`, `avifOriginInterceptor`, applicato sia alla passata delle miniature sia alla cache delle immagini del corpo).\n" +
        "- Decodifica con `ImageDecoder` (Android 12+) alla dimensione mostrata, sia per la miniatura sia per le immagini del corpo (decoder Coil): `BitmapFactory` restituisce le dimensioni di un grande AVIF ma ne rifiuta la decodifica, sia sottocampionata sia intera.\n" +
        "- Prima di Android 12 il formato non è noto al sistema: il dettaglio delle immagini non recuperate dice « AVIF non supportato ».\n" +
        "- Limite: il decoder AV1 dell'emulatore rifiuta i frame più larghi di 4 000 px (5000×3713 verificato); l'immagine resta non recuperata.\n" +
        "- Test: rilevamento di un AVIF, indirizzo d'origine di un AVIF dietro un proxy (e i casi in cui non c'è nulla da ritentare).\n" +
        "\n" +
        "Verificato sull'emulatore: nessun'altra riga « HTTP 400 » per gli AVIF, una miniatura AVIF da 640 Ko ridecodificata dopo l'eliminazione del file locale, e l'immagine da 5000×3713 ancora rifiutata dal decoder di sistema."
    ),
    "2026-12-09||Recherche : estompage immédiat des articles lus, bandeau des règles vers la recherche" to ChangelogTranslation(
    "Ricerca: sbiadimento immediato degli articoli letti, banner delle regole verso la ricerca",
    "Due lentezze della visualizzazione letto/non letto, nei risultati di ricerca e all'apertura di un articolo.\n" +
        "\n" +
        "- Menu di pressione lunga « segna letti i più recenti / i più vecchi »: l'azione partiva, ma le righe dei risultati di ricerca restavano in grassetto. Questa schermata mostra un'istantanea dei risultati, che non segue il flusso principale; ora viene aggiornata sul posto, prima ancora dell'invio all'account (che l'avrebbe ritardata di vari secondi), e riletta quando l'occhio mostra solo i non letti.\n" +
        "- Aprire un articolo lo segna letto **subito**, prima dell'analisi del suo HTML: la scrittura aspettava la decodifica della pagina (fino a 300 Ko) e due richieste, sicché tornando presto alla lista la riga restava in grassetto un secondo di troppo prima di sbiadire.\n" +
        "- Banner « Regola « X »: n nuovi articoli »: « Vedi » apre ora la **ricerca della regola** (la sua query, il suo perimetro, l'opzione « includi il testo ») invece della pagina Regole. Ogni regola ha **il proprio banner**: « Vedi » e la croce chiudono solo quello, gli altri restano; il banner non viene più cancellato da una sincronizzazione senza novità, che a volte lo toglieva prima che lo si fosse visto (e il testo non dice più « nouvelaux »). Si mostra solo sulle liste di contenuto — Home, cartella, feed, « Tutti gli articoli » —, mai sopra un articolo o una schermata di servizio, e passa **dietro il menu** quando il drawer è aperto (vi appariva sopra, pulsanti compresi).\n" +
        "- Banner delle regole: **tre e mezzo** a schermo, il quarto tagliato a metà per mostrare che ce ne sono altri — il resto scorrendo (sei regole notificanti occupavano un terzo della lista); si dissolvono insieme alla pagina al ritorno su una lista, invece di apparire prima. Chiudere un banner non accende più l'effetto di pressione su un altro (Compose riutilizzava la posizione del banner rimosso per il suo vicino).\n" +
        "- Pagina Regole: una scheda per regola ridotta di un quarto — l'interruttore porta da solo lo stato attivo (la menzione « Attiva » lo ripeteva), criteri e azioni stanno su una riga e i pulsanti sono ad altezza ridotta.\n" +
        "- Barra di scorrimento: su una pagina i cui elementi iniziano tutti a schermo, anche l'ultimo tagliato, non appariva mai (sette schede di regole si credevano tutte visibili). La sua lunghezza tiene ora conto dei pixel, non del numero di elementi — ne giovano la pagina Regole, le iscrizioni e il diario.\n" +
        "- Nuova regola: il campo « Nome » si apre con il testo cercato già scritto, invece di essere vuoto (« nvidia », « RTX »… è quasi sempre ciò che vi si mette)."
    ),
    "2026-12-09||Dépendances à jour et ressources élaguées à l'emballage" to ChangelogTranslation(
    "Dipendenze aggiornate e risorse sfoltite al confezionamento",
    "Nessun cambiamento a schermo: sono i mattoni sotto l'applicazione che seguono la loro versione corrente, e l'APK release non conserva più che le risorse davvero usate (lint: NotShrinkingResources).\n" +
        "\n" +
        "- AndroidX: core 1.19, lifecycle 2.11, activity 1.13, navigation 2.10, browser 1.10, DataStore 1.3, WorkManager 2.12 (test: junit-ext 1.3, runner 1.7).\n" +
        "- Rete: Retrofit 3, OkHttp 5, kotlinx-serialization 1.13, coroutines 1.11. Account, sincronizzazione, immagini e tabelle « da leggere più tardi » verificati in release.\n" +
        "- Jsoup 1.24: l'estrazione Readability raggruppava i paragrafi con `+=` su una lista di nodi, forma che la nuova versione tipizza diversamente; il nodo è aggiunto esplicitamente, comportamento invariato."
    ),
    "2026-12-08||Désabonnement : un compte injoignable n'est plus pris pour un abonné" to ChangelogTranslation(
    "Disiscrizione: un account irraggiungibile non viene più preso per un iscritto",
    "L'eliminazione di un feed restava senza effetto quando un account non rispondeva durante l'operazione (sessione scaduta, quota raggiunta, sincronizzazione in corso): PressIA prendeva quel silenzio per « questo account segue il feed ».\n" +
        "\n" +
        "- Il feed passava allora per « seguito da più account », con un account fantasma nella finestra di scelta. La rimozione partiva verso un account che non lo iscriveva; il suo rifiuto annullava tutto, compresa l'eliminazione sul dispositivo, e il feed restava mostrato.\n" +
        "- Ora sono ritenuti solo gli account che hanno **confermato** di seguire il feed. L'account proprietario della riga locale resta tentato quando una verifica è fallita, per non dimenticare di rimuoverlo da lui: un feed che segue davvero non torna quindi alla sincronizzazione successiva.\n" +
        "- Il messaggio non parla più di un account che non si è potuto interrogare come di un iscritto: un rifiuto è ora nominato per l'account che ha realmente rifiutato."
    ),
    "2026-12-09|00:48|Écouter l'article : lecture vocale, pause et vitesse" to ChangelogTranslation(
    "Ascoltare l'articolo: lettura vocale, pausa e velocità",
    "**Una volta attivata l'opzione**, un pulsante cuffie in basso a destra della schermata articolo apre la lettura tramite la sintesi vocale di sistema (il motore TTS installato sul dispositivo) — nulla viene inviato in rete.\n" +
        "\n" +
        "- Vengono letti il titolo, i paragrafi e il contenuto delle tabelle; immagini e video restano muti. Il testo è spezzato a fine frase, così nessuna parola viene tagliata.\n" +
        "- La barra dei comandi propone lettura/pausa, la **scelta della velocità** in un elenco (passi da 0,5× a 2×, memorizzata) e l'arresto. Alla fine dell'articolo la barra resta aperta e l'icona diventa « rileggi » (la lettura non si chiude più da sola). La pausa ferma il motore e riprende all'inizio del pezzo in corso (qualche frase): è il limite di Android, che non espone una vera pausa.\n" +
        "- **La voce si sceglie** in Impostazioni → In un articolo → « Voce della lettura »: motore mostrato, filtri per lingua, voci installate ordinate per qualità con il loro avvio, la loro modalità (offline o rete), il loro codice di lingua e il loro identificativo, e un **estratto ascoltabile** per ciascuna (alla velocità e all'altezza impostate). « Automatica », in testa e messa in evidenza, **indica la voce che il motore designerà** (qualità, modalità, identificativo) e perché: è la sua scelta predefinita per la lingua del dispositivo, che PressIA non sostituisce.\n" +
        "- Anche l'**altezza della voce** si regola in Impostazioni (0,8–1,2, 1,0 predefinito) e vale per tutti gli articoli.\n" +
        "- **Uscire dall'articolo interrompe subito il suono**, ma la sessione resta aperta: aprire un altro articolo riavvia la lettura su quello.\n" +
        "- L'impostazione « **Passa all'articolo successivo (più vecchio)** », deselezionata per default, annuncia « Articolo successivo » e passa al seguente nella lista alla fine della lettura, fino all'ultimo.\n" +
        "- La lingua è quella del dispositivo; senza motore di sintesi (o senza voce per quella lingua), un messaggio lo dice.\n" +
        "- L'opzione è **disattivata per default** (Impostazioni → In un articolo → « Ascoltare l'articolo (sintesi vocale) »): senza di essa, la schermata articolo non mostra alcun pulsante cuffie."
    ),
    "2026-12-07|17:19|Journal : le gras et le code des messages de commit sont rendus" to ChangelogTranslation(
    "Diario: il grassetto e il codice dei messaggi di commit vengono resi",
    "I dettagli del diario riprendono i messaggi di commit, scritti in Markdown: i marcatori restavano visibili intorno a « 404 » e a « api.fxtwitter.com ». Il grassetto (tra doppi asterischi) si mostra ora in grassetto e il codice (tra accenti gravi) in carattere a spaziatura fissa; un marcatore senza chiusura resta in chiaro. La ricerca evidenzia sempre il termine sul testo una volta ripulito."
    ),
    "2026-12-07|16:39|Informations du flux : adresses, provenance et état de synchronisation" to ChangelogTranslation(
    "Informazioni del feed: indirizzi, provenienza e stato di sincronizzazione",
    "Il menu « ⋮ » di un feed non dice più « Stato della sincronizzazione » ma « Informazioni del feed »: la finestra aggiunge, sopra lo stato (ultimo successo, ultimo errore e la sua causa), il titolo del feed, l'indirizzo del suo sito, l'indirizzo del suo feed e la sua provenienza — « Feed locale » o l'account di aggregazione. I due indirizzi sono link: si aprono nel browser. Il menu di pressione lunga di un articolo porta anch'esso a queste informazioni (da « Tutti gli articoli » come dalle altre liste), e quello di un feed dalla Home."
    ),
    "2026-12-07|16:02|Compte X : deux nouvelles tentatives à l'ajout, puis une seule par passe" to ChangelogTranslation(
    "Account X: due nuovi tentativi all'aggiunta, poi uno solo per passata",
    "Il relais `api.fxtwitter.com` a volte restituisce **404** mentre l'account esiste (il suo stesso recupero presso X a volte fallisce: misurato 4 volte su 10). PressIA prendeva quel 404 per definitivo e annunciava « account X introvabile », senza ritentare nulla — un feed aggiunto restava allora vuoto.\n" +
        "\n" +
        "**All'aggiunta di un feed X**, la lettura ritenta ora due volte, a 1,5 s di distanza. Se il relais risponde ancora 404 dopo i tre tentativi, il messaggio lo dice: « account X @… introvabile dopo 3 tentativi (account inesistente o relais X in errore) » — invece di far credere a un indirizzo sbagliato.\n" +
        "\n" +
        "Le sincronizzazioni successive, invece, provano **una sola volta**: i tentativi supplementari non devono moltiplicare le richieste al relais a ogni passata. Gli altri codici mantengono il loro senso (429: troppe richieste; 5xx: errore del relais)."
    ),
    "2026-12-07|17:00|Sauvegarde : le fichier est lu avant le choix, et un import ne détruit plus rien" to ChangelogTranslation(
    "Backup: il file viene letto prima della scelta, e un import non distrugge più nulla",
    "**Ripristinare** apre il file prima di chiedere cosa ripristinare: la finestra non mostra più una lista standard ma le sezioni realmente presenti nel file (« Opzioni », « Statistiche », « Account e feed », « Preferiti e letti », « Regole »), con la sua versione e la sua data, e indica se i token di connessione vi sono o no — la casella « Includi i token » dell'import, che non faceva nulla, sparisce. Un file più recente, troncato o estraneo a PressIA è rifiutato prima di qualsiasi scrittura.\n" +
        "\n" +
        "Un import non svuota più il diario di sincronizzazione (non è né esportato né ripristinato), e lo specchio dell'account (`provider`) è ripristinato solo con i token: un file proveniente da un dispositivo senza account non può più far credere al modello di essere passato a RSS locale e svuotare la coda in salita. Le letture di un file senza identificativo di articolo sono scartate, il resoconto conta solo gli stati applicati o messi in coda, e un import interrotto lo dice (« alcune sezioni possono essere state applicate »).\n" +
        "\n" +
        "**Export**: scrittura troncante (`wt` — un file più corto non lascia più la fine del vecchio) e sotto il lock di sincronizzazione (il file non mescola più due stati). La copia automatica mette il suo marcatore dopo un ripristino Google riuscito: una libreria svuotata in seguito non risorge più all'avvio successivo."
    ),
    "2026-12-07|01:14|Ajout d'un flux depuis l'URL d'un site, et « Rechercher dans l'application » réparé" to ChangelogTranslation(
    "Aggiunta di un feed dall'URL di un sito, e « Cerca nell'applicazione » riparato",
    "**Aggiunta di un feed.** Incollare l'indirizzo di un sito (e non quello del suo feed) cerca ora i feed che la pagina annuncia, invece di rispondere « non è un feed RSS ».\n" +
        "\n" +
        "- La scoperta legge le dichiarazioni standard del `<head>` (`<link rel=\"alternate\" type=\"application/rss+xml\">`, Atom e JSON Feed); gli indirizzi relativi sono risolti rispetto alla pagina (e al suo indirizzo finale dopo i reindirizzamenti), i duplicati scartati.\n" +
        "- Quando la pagina annuncia **più** feed (articoli, commenti, podcast…), vengono proposti da spuntare, tutti spuntati in partenza: si aggiunge quello che si vuole, o più d'uno in una volta.\n" +
        "- Un feed già valido è aggiunto direttamente (nessuna scelta da fare), e una pagina senza feed lo dice chiaramente invece di annunciare un'aggiunta vuota.\n" +
        "- La scoperta si applica solo ai **feed locali**: Feedly, Inoreader e FreshRSS risolvono da sé l'indirizzo di un sito.\n" +
        "- Nessun percorso convenzionale provato (`/feed`, `/rss.xml`…): ogni tentativo è una richiesta in più su un sito che magari non ha affatto un feed.\n" +
        "\n" +
        "**Cerca nell'applicazione.** La preparazione della schermata Ricerca (`prepareSearch`, apertura da un menu) svuota la query precedente dalla 1.44. L'azione del menu di selezione scriveva però il testo scelto **prima** di chiamare quella preparazione: veniva cancellato, e `runSearch` usciva senza lanciare nulla — schermata Ricerca aperta, campo vuoto, nessun risultato.\n" +
        "\n" +
        "Il testo della selezione si scrive ora dopo la preparazione del perimetro, poi la ricerca parte. Test strumentato: pressione lunga sul corpo, « Cerca nell'applicazione », la riga dei risultati appare e il campo porta bene la selezione."
    ),
    "2026-12-07|00:47|Audit : « tout marquer lu » n'était plus perdu, une synchro annulée ne se croit plus à jour" to ChangelogTranslation(
    "Audit: « segna tutto come letto » non si perde più, una sincronizzazione annullata non si crede più aggiornata",
    "Un audit completo del codice ha trovato una ventina di difetti, corretti qui.\n" +
        "\n" +
        "- « Segna tutto come letto » (vista « Tutti gli articoli ») parte ora su **una riga per account**: un account con sessione scaduta tiene la sua in coda fino alla riconnessione. Prima, la riga unica era rimossa appena un solo account aveva risposto — l'account scaduto non veniva mai a sapere della marcatura, e la riconciliazione riapriva alla sua riconnessione tutti gli articoli che l'utente aveva appena segnato letti.\n" +
        "- Una sincronizzazione **annullata** (disconnessione, cambio di account) non prosegue più la sua pipeline: non si dichiara più « aggiornata », e la passata successiva non viene più saltata.\n" +
        "- I feed locali sono ricevuti **lotto per lotto**: un parco di feed locali non restituisce più decine di migliaia di articoli in una volta (fino all'OutOfMemoryError). Il diario dei feed non è più sovrascritto da una passata che si sovrappone.\n" +
        "- Le enumerazioni dei non letti sono **limitate** (pagine e identificativi): un server ciclico non fa più girare « segna tutto come letto » all'infinito.\n" +
        "- Il « Read later » di un servizio è cancellato su **tutti** i suoi articoli: un feed seguito da due servizi conservava la marca di quello che l'aveva ritirata.\n" +
        "- La miniatura di una lista non è più cercata sul disco a ogni ricomposizione (lo era tre volte per riga, sul thread dell'interfaccia).\n" +
        "- La connessione a un server FreshRSS **in HTTP** chiede conferma: la password e il token vi transitano in chiaro.\n" +
        "- Il diario di sincronizzazione non è più esportato (dichiarava « mai esportato » ma usciva nel file di backup).\n" +
        "- **Accessibilità**: le miniature e le immagini degli articoli, che aprono la visualizzatrice, sono annunciate (« Immagine dell'articolo », « Immagine a schermo intero ») invece di restare mute.\n" +
        "- **Inoreader**: un feed il cui indirizzo porta `?` o `#` (Google News, WordPress `?feed=…`) arrivava troncato al server e non risaliva mai i suoi articoli; i due caratteri sono ora codificati nel percorso.\n" +
        "- **Date dei feed**: Atom (WordPress) scrive `updated` prima di `published`; è la pubblicazione che fa fede, qualunque sia l'ordine. Una data fuori calendario resta sconosciuta invece di essere scivolata (2026-13-01 → 2027).\n" +
        "- **Scorrimento tra articoli**: la lista della schermata d'origine (Preferiti, Ricerca, Duplicati) vive con la voce di navigazione — sopravvive a un passaggio e non serve più al prossimo articolo aperto altrove.\n" +
        "- **Read later**: la cancellazione di un servizio usa l'indice dei preferiti (scandiva tutta la tabella, HTML compreso); la marcatura di massa e le liste inviate in `IN (…)` sono spezzate, e le richieste di una cartella passano da una sottoquery (niente più limite a ~1 000 feed).\n" +
        "- Le **regole** mettono i loro preferiti in un lotto (una scrittura per pacchetto, una spinta) invece di un andata e ritorno per articolo.\n" +
        "- Un **articolo eliminato** mentre si era altrove riporta alla lista invece di lasciare uno schermo bianco; il flag « dito sul lettore » è azzerato quando il corpo dell'articolo è sostituito.\n" +
        "- Le parentesi « Ricerca » aperte da un menu annullano la ricerca in volo; il conteggio delle cartelle importate in OPML non conta più le cartelle riutilizzate.\n" +
        "- Vari: risposte OAuth chiuse e **lette sotto tetto**, stato di sicurezza OAuth proprio di ogni servizio, confine di autorità sul ritorno OAuth, link OAuth non rigiocato dopo la morte del processo, cache di identificativo limitata, escaping HTML completo, chiavi stabili nelle liste del diario e dei duplicati, stato HTTP testato prima della lettura del corpo, ricerca che non conserva più una query scaduta, occhio e ricerca che non si pestano più i piedi, un account eliminato non invia più le sue azioni in coda all'account gemello, niente più indirizzi di feed nei log di sistema."
    ),
    "2026-12-06|01:33|Favicons : une passe par mois, plus de reprise quotidienne" to ChangelogTranslation(
    "Favicon: una passata al mese, niente più ripresa quotidiana",
    "Un'icona assente dalla cache non rilancia più una passata di favicon ogni giorno (un sito che non ne serve mai la rilanciava all'infinito, visibile alla fine di ogni sincronizzazione): la passata avviene solo al primo uso, all'arrivo di un feed, a cache svuotata, una volta al mese, o su « Aggiorna favicon ». Le icone mancanti si ricaricano da sole alla visualizzazione delle liste."
    ),
    "2026-12-06|00:40|Comptes X/Twitter : suivre un compte comme un flux local" to ChangelogTranslation(
    "Account X/Twitter: seguire un account come un feed locale",
    "Un indirizzo x.com/<account> (o twitter.com) si aggiunge come qualsiasi feed locale e le sue pubblicazioni recenti diventano articoli: testo, link cliccabili, foto e miniatura del video, autore, data e link alla pubblicazione. X non offre più feed RSS e la sua API richiede un token a pagamento: la lettura passa dal relais pubblico api.fxtwitter.com, senza account né chiave. Si legge una sola pagina per sincronizzazione (~20 pubblicazioni), e un account sconosciuto o un limite di richieste è annunciato chiaramente."
    ),
    "2026-12-05|23:49|Sauvegarde : les règles de recherche ont leur section" to ChangelogTranslation(
    "Backup: le regole di ricerca hanno la loro sezione",
    "La schermata Backup/Ripristino propone « Regole di ricerca automatica » come scelta a tutti gli effetti, sia all'export sia all'import. Le opzioni non le portano più con sé (deselezionare « Regole » le lascia quindi fuori), un file più vecchio che le collocava con le impostazioni resta leggibile, e l'import unisce per identificativo: le regole create dopo il backup non vanno perse. Anche la copia automatica del telefono (backup Google) le include."
    ),
    "2026-12-05|23:50|Article : le balayage au bout du flux s'annonce comme un retour" to ChangelogTranslation(
    "Articolo: lo scorrimento in fondo al feed si annuncia come un ritorno",
    "All'ultimo articolo di una lista, lo scorrimento verso il più vecchio (o verso il più recente dal primo) segue ora il dito come un vero cambio di articolo e mostra l'icona della lista, invece di restare immobile senza annunciare nulla. Il rilascio riporta alla lista, come prima; il messaggio che spiega che non c'è un articolo in più è conservato. Stessa cosa per gli scorrimenti su e giù al bordo dell'articolo."
    ),
    "2026-12-05|00:55|Licence AGPL-3.0, en-têtes SPDX et écran des composants" to ChangelogTranslation(
    "Licenza AGPL-3.0, intestazioni SPDX e schermata dei componenti",
    "PressIA dichiara la sua licenza: GNU AGPL-3.0 « only » (AGPL-3.0-only), in testa a ogni file sorgente con nome e indirizzo dell'autore, nel README e sotto il numero di versione della schermata Informazioni (« Distribuito sotto GNU AGPL-3.0 »). Un argomento « Licenze e codice sorgente » elenca le librerie assemblate e la loro licenza (Apache-2.0, MIT). CONTRIBUTING.md descrive la firma DCO richiesta ai contributi, necessaria alla doppia licenza AGPL / commerciale."
    ),
    "2026-12-05|00:20|Règles de recherche automatique" to ChangelogTranslation(
    "Regole di ricerca automatica",
    "Nuova pagina « Regole » (menu): una regola riprende una ricerca (parole chiave, perimetro, solo titolo o titolo + testo) sotto un nome. Dalla schermata Ricerca, il pulsante « Regola » la salva; la finestra sceglie le azioni automatiche — segnare letti gli articoli trovati, aggiungerli ai preferiti, evidenziarli — e una notifica dei nuovi articoli in un banner. Le regole attive si applicano dopo ogni sincronizzazione; « Cerca » rilancia la ricerca di una regola e « Modifica » la riapre parametrata. La pagina permette di eliminare una regola e di attivarla o disattivarla. Gli articoli evidenziati portano uno sfondo colorato in tutte le liste. La ricerca « solo titolo » è corretta (l'indice FTS la faceva portare sul testo completo) e la lista dei risultati occupa tutta la larghezza, con la barra al bordo come su « Tutti gli articoli »."
    ),
    "2026-12-04|23:21|Journal : onglet Synchronisation (48 h) et état d'un flux" to ChangelogTranslation(
    "Diario: scheda Sincronizzazione (48 h) e stato di un feed",
    "La pagina del Diario (aperta dal numero di versione) ha due schede: « Modifiche » (il vecchio diario delle modifiche) e « Sincronizzazione » (le ultime 48 ore: passate riuscite, errori di account e di feed locale con la loro causa, immagini non recuperate con causa e indirizzo copiabile con un gesto, rifiuti definitivi della coda con il perché). La scheda ha un campo di ricerca, testo selezionabile e una barra di scorrimento; il menu « ⋮ » di un feed porta « Stato della sincronizzazione »: ultimo successo, ultimo errore, il suo tipo e la sua causa. Il link « Diario » del menu sparisce."
    ),
    "2026-12-04|23:21|Barres du haut : menu « ⋮ »" to ChangelogTranslation(
    "Barre superiori: menu « ⋮ »",
    "Sulla Home e su « Tutti gli articoli », « Aggiorna », « Aggiungi un feed » e « Nuova cartella » passano in un menu « ⋮ »; la pagina di una cartella o di un feed vi mette solo « Aggiorna ». L'occhio letto/non letto e la marcatura di gruppo restano come icone."
    ),
    "2026-12-04|23:21|Favicons : une icône déclarée en SVG ne laisse plus l'avatar vide" to ChangelogTranslation(
    "Favicon: un'icona dichiarata in SVG non lascia più l'avatar vuoto",
    "Dealabs (e altri siti) dichiarano prima la loro icona in SVG. AndroidSVG rende male i colori CSS moderni che impiega (`color(display-p3 …)`), e l'immagine usciva trasparente: l'avatar del feed restava vuoto. La scelta preferisce ora un formato bitmap (PNG, WebP, JPEG, GIF — `apple-touch-icon` compreso) prima dell'SVG, poi l'icona dichiarata e la dimensione maggiore. L'icona fornita da Feedly per Dealabs risponde 404: ora viene ripreso il favicon del sito."
    ),
    "2026-12-04|13:33|Audit 5 : sauvegarde restaurée, synchro, dossiers et recherche" to ChangelogTranslation(
    "Audit 5: backup ripristinato, sincronizzazione, cartelle e ricerca",
    "- Copia automatica: non sovrascrive più il backup Google appena ripristinato prima che il ripristino l'abbia letto (database vuoto e marcatore assente lo impediscono) — i feed locali, i preferiti e i letti locali non possono più sparire al primo passaggio in secondo piano.\n" +
        "\n" +
        "- Articolo completo: l'estrazione Readability e il suo ritorno all'estratto RSS passano sotto il lock degli articoli; una sincronizzazione concorrente non li sovrascrive più.\n" +
        "\n" +
        "- Riconciliazione letto/non letto: le sue scritture prendono lo stesso lock, perché un approvvigionamento parallelo non riapra gli articoli che ha appena chiuso.\n" +
        "\n" +
        "- Eliminazione di una cartella: tutte le chiamate all'account partono prima della minima scrittura locale (niente più cartella a metà quando il secondo rifiutava), e una cartella mista locale + account si elimina finalmente.\n" +
        "\n" +
        "- Articolo: il testo messo in un <div> accanto a un'immagine non va più perso.\n" +
        "\n" +
        "- Favicon: fonte « in diretta » per default (si contattano solo i siti seguiti); l'aggregatore Google diventa una scelta esplicita, con un messaggio sotto l'opzione.\n" +
        "\n" +
        "- Stella: con due account dello stesso servizio, la rimozione di un « Read later » parte all'account proprietario del feed invece del primo del servizio, e l'icona della schermata articolo non resta più accesa dopo una rimozione.\n" +
        "\n" +
        "- Feed locali: il corpo non è più memorizzato due volte (summary e content); la cartella delle miniature è elencata una sola volta per sincronizzazione.\n" +
        "\n" +
        "- Ricerca: un inserimento troppo corto o la croce svuotano i vecchi risultati, e una ricerca in volo è annullata al cambio di perimetro o di filtro.\n" +
        "\n" +
        "- Prestazioni: leggere un articolo non rilegge più che i contatori dei non letti (due richieste invece di otto), e « coda non vuota » si chiede con una richiesta.\n" +
        "\n" +
        "- Diario delle modifiche: l'intestazione di una versione mostra data e ora del suo ultimo cambiamento, come annunciato."
    ),
    "2026-12-04|01:35|Barres de titre à 54 dp" to ChangelogTranslation(
    "Barre del titolo a 54 dp",
    "Lo spazio tra la barra di stato e la parte alta del titolo passa a circa 19 dp (24 dp con la barra Material da 64 dp, 14 dp con i 44 dp della 1.37), e quello tra il titolo e la lista o il contenuto dell'articolo segue."
    ),
    "2026-12-04|01:35|Journal des modifications : recherche" to ChangelogTranslation(
    "Diario delle modifiche: ricerca",
    "Un campo di ricerca filtra le modifiche su titolo e dettaglio, ignorando maiuscole e minuscole, ed evidenzia il termine trovato; il conteggio segue e la lista riparte dall'alto a ogni ricerca."
    ),
    "2026-12-04|01:35|Menu : version sans la date de build" to ChangelogTranslation(
    "Menu: versione senza la data di build",
    "Il piè di pagina del menu non mostra più che « v1.38 » (la data di build resta sulla schermata Informazioni); il numero apre sempre il diario delle modifiche."
    ),
    "2026-12-04|01:35|Recherche : nombre total de résultats" to ChangelogTranslation(
    "Ricerca: numero totale di risultati",
    "La schermata Ricerca mostra il numero totale di risultati (un conteggio sullo stesso predicato) invece di « 200+ … scorri »; la lista continua a caricarsi a pagine di 200 scorrendo, e il contatore segue l'occhio « non letti »."
    ),
    "2026-12-04|01:35|Vue compacte : favicon plus petit" to ChangelogTranslation(
    "Vista compatta: favicon più piccolo",
    "Il favicon passa da 24 a 20 dp nella vista compatta; l'area cliccabile resta a 28 dp."
    ),
    "2026-12-04|01:21|Marges et ascenseurs harmonisés, double appui réparé" to ChangelogTranslation(
    "Margini e barre di scorrimento armonizzati, doppia pressione riparata",
    "- Bordi dello schermo: i margini esterni passano alla metà - righe degli articoli (da 12 a 6 dp, magazine da 8 a 4 dp), pagina articolo (da 16 a 8 dp), Ricerca, Duplicati, Impostazioni, Statistiche, Backup, Informazioni, Account e drawer (da 16 a 8 dp, da 12 a 6 dp, da 24 a 12 dp).\n" +
        "\n" +
        "- Barre di scorrimento: tutte con lo stesso formato (3 dp di larghezza, a 1,5 dp dal bordo dello schermo) - quella delle Statistiche, più spessa (4 dp), è allineata. Le pagine Informazioni, Backup e Duplicati ne ricevono una.\n" +
        "\n" +
        "- La vista elenco mantiene il margine interno del suo componente Material (16 dp), non regolabile in questa versione.\n" +
        "\n" +
        "- Pagina articolo: la doppia pressione ritrova la sua azione (Readability per default). Da Compose 1.12, la selezione del testo prendeva la seconda pressione per selezionare la parola, e il suo menu sostituiva l'azione. Anche la doppia pressione su un'immagine mantiene la sua azione (la pressione semplice apre la visualizzatrice), e un dito su un lettore video resta suo.\n" +
        "\n" +
        "- Selezione del testo: una pressione accanto al menu lo chiude e toglie la selezione, in un solo gesto (ne servivano due), e la pagina non si aggiorna più al passaggio (era ricostruita per cancellare la selezione).\n" +
        "\n" +
        "- Link: una pressione lunga su un link seleziona la parola come ovunque; apriva l'indirizzo. Il menu di selezione non salta più di posto quando appare.\n" +
        "\n" +
        "- Barre di sistema: nuova impostazione (Impostazioni → Visualizzazione → Barra di stato) per dipingerla in nero o col colore di sfondo. In automatico è nera quando il telefono ha pulsanti di navigazione in basso, e prende lo sfondo dell'applicazione con la navigazione a gesti. Con i pulsanti, l'applicazione non vi passa più sotto; a gesti, il banner di sincronizzazione risale per non essere più tagliato dalla barra e dagli angoli arrotondati.\n" +
        "\n" +
        "- Barre del titolo più basse (44 dp invece di 64): lo spazio tra barra di stato e titolo, poi tra titolo e lista o contenuto dell'articolo, è ridotto della metà.\n" +
        "\n" +
        "- Barra di avanzamento della sincronizzazione: due volte più sottile (3 dp), in sovrimpressione subito sotto la barra di stato (era nascosta quando la barra di stato è nera) e non fa più scendere il titolo durante la sincronizzazione."
    ),
    "2026-12-03|22:29|Pile à jour : Android 17 (SDK 37), AGP 9, Compose 1.12" to ChangelogTranslation(
    "Stack aggiornato: Android 17 (SDK 37), AGP 9, Compose 1.12",
    "- Compilazione: Gradle 9.9.1, AGP 9.5.1, Kotlin fornito da AGP, Compose 1.12.1 (BOM 2026.09.00), Material3 1.4 e Room 2.8.5; `compileSdk`/`targetSdk` passano da 34 a 37, `minSdk` resta 26.\n" +
        "\n" +
        "- Selezione del testo: Compose 1.12 mostrava il proprio menu (« Copia », « Leggi ad alta voce ») al posto delle azioni dell'applicazione; il menu di PressIA (ricerca nell'app, ricerca su Internet, traduzione) è ripristinato.\n" +
        "\n" +
        "- Verificato a schermo: liste, articolo, Readability, ricerca, impostazioni, selezione, visualizzatrice, sincronizzazione Feedly/Inoreader e l'APK release (R8).\n" +
        "\n" +
        "- Audit del codice: un HTML di articolo troppo annidato non chiude più l'applicazione (profondità limitata a 100 livelli, il resto letto come testo semplice); un errore di scrittura (disco pieno) è registrato nel log invece di chiudere l'app; la passata immagini scarica a pacchetti di 200 invece di lanciare una coroutine per immagine. La schermata articolo è divisa (blocchi, lettore, schermo) e le schermate secondarie in quattro file."
    ),
    "2026-12-03|01:00|Fiabilité : recherche, synchronisation et marquages" to ChangelogTranslation(
    "Affidabilità: ricerca, sincronizzazione e marcature",
    "- Ricerca: indice FTS4 (titolo, autore, riassunto, corpo) al posto di un `LIKE` che rileggeva l'HTML di tutti gli articoli; i risultati arrivano a pagine di 200, e un nuovo inserimento annulla la ricerca precedente.\n" +
        "\n" +
        "- Sincronizzazione: una risposta di iscrizioni **vuota** mentre il dispositivo ne conosce alcune è rifiutata, invece di eliminare tutti gli articoli, le stelle e i « Read later » dell'account. Gli errori sono nominati per account (due account dello stesso servizio non si confondono più), e la prima connessione è più rapida (recupero di tre feed alla volta).\n" +
        "\n" +
        "- Letto/non letto: le marcature di gruppo non si perdono più se una sincronizzazione le incrocia; disconnettere un account conserva i preferiti locali dei feed ancora seguiti (e il « Read later » di un altro servizio su un feed condiviso).\n" +
        "\n" +
        "- Cartelle e import dei backup passano sotto il lock di sincronizzazione: niente più cartella creata e poi riscritta da una passata in corso.\n" +
        "\n" +
        "- Rete: scaricare un'immagine, un feed locale o una pagina si interrompe netto quando l'operazione è annullata (20-90 s di lock trattenuto prima).\n" +
        "\n" +
        "- Articolo: l'HTML è analizzato fuori dal thread principale (apertura più fluida), il lettore YouTube non ha più accesso ai file del dispositivo, e un titolo annidato in una citazione mantiene il suo formato.\n" +
        "\n" +
        "- Statistiche: le tracce di più di tre anni se ne vanno con le sincronizzazioni.\n" +
        "\n" +
        "- Favicon: il conteggio delle icone mancanti non è più calcolato a ogni sincronizzazione. Rimozioni di passaggio: un flag di sessione Instapaper mai riletto, un contatore di non letti esportato per nulla, campi di marcatori Feedly ignorati dal servizio, e due log di connessione Feedly che parlavano ancora in release."
    ),
    "2026-12-02|20:41|Réglages : « Images hors-ligne » expliqué, et un article supprimé emporte ses images" to ChangelogTranslation(
    "Impostazioni: « Immagini offline » spiegato, e un articolo eliminato porta con sé le sue immagini",
    "- Il precaricamento delle immagini (miniature e corpo degli articoli) è descritto sotto il suo interruttore; spento, le immagini arrivano solo alla visualizzazione e restano in cache, senza nulla di pronto offline per il resto.\n" +
        "\n" +
        "- Un articolo tolto dal database (ritenzione, articolo senza feed, disiscrizione, account eliminato) non lascia più la sua miniatura né le sue immagini sul dispositivo: partono con lui. Il testo e l'HTML erano già la riga eliminata."
    ),
    "2026-12-02|00:55|Audit 3 : flux fantôme, Read later partagé et compteurs" to ChangelogTranslation(
    "Audit 3: feed fantasma, Read later condiviso e contatori",
    "- Disiscrizione lato server: un feed è riassegnato a un altro account solo se è **verificato** che lo segue ancora; una verifica impossibile conserva la riga per la passata successiva invece di eliminare i suoi articoli e le sue stelle. Fine degli andirivieni tra due account dello stesso servizio (e del VACUUM a ogni passata).\n" +
        "\n" +
        "- Stella: un articolo « Read later » di un feed che non si segue più si mostra finalmente stellato nelle liste e nel dettaglio, e la sua rimozione parte verso l'account giusto invece di restare locale.\n" +
        "\n" +
        "- « Read later »: la cancellazione di una ricaduta è propria del servizio — un feed seguito da Feedly e Inoreader non perde più le marche dell'altro, e la rimozione di una stella parte verso il servizio che porta la marcatura. Le azioni ancora in coda sono rilette **dopo** l'import, in ordine (l'ultima vince).\n" +
        "\n" +
        "- Coda: un « segna tutto come letto » non mira più a un account già scaduto (tratteneva la riga e il banner « invio delle modifiche » a ogni passata); due righe dello stesso millisecondo mantengono il loro ordine di inserimento.\n" +
        "\n" +
        "- Lettura e stella: la spinta della coda avviene fuori dal lock degli articoli; la sincronizzazione e le immagini non aspettano più la rete.\n" +
        "\n" +
        "- Visualizzatrice: la copia locale (offline) resta mostrata; un pulsante « vedi l'immagine originale », presente solo a schermo intero, carica l'originale su richiesta e torna alla copia locale se non è disponibile.\n" +
        "\n" +
        "- Contatori: il titolo, il drawer e le pastiglie seguono una lettura subito (istantanea aggiornata) invece di aspettare la sincronizzazione.\n" +
        "\n" +
        "- Identificativi Inoreader: validati prima di essere salvati; un App ID/Key rifiutato è annullato e si conservano i vecchi, invece di rompere tutti gli account con un messaggio che accusava il token.\n" +
        "\n" +
        "- Cartelle Inoreader/FreshRSS: la rinomina gestisce i nomi contenenti « / » (« TV / Films ») senza creare una cartella col nome sbagliato.\n" +
        "\n" +
        "- Statistiche: le finestre di 7 e 30 giorni sono in giorni di calendario, senza scarto di un'ora al cambio d'ora.\n" +
        "\n" +
        "- Preferiti: il messaggio vuoto nomina il tabellone giusto (Inoreader, FreshRSS). Instapaper: la disconnessione chiede conferma.\n" +
        "\n" +
        "- Feed locale riparato: gli articoli, i loro letti e le loro stelle sono conservati (riscrittura degli identificativi) invece di essere riscaricati da zero.\n" +
        "\n" +
        "- Pulizia: diario di diagnostica temporaneo rimosso."
    ),
    "2026-11-28|01:55|Session expirée : la synchro s'arrête, et la reconnexion n'en lance plus deux" to ChangelogTranslation(
    "Sessione scaduta: la sincronizzazione si ferma, e la riconnessione non ne lancia più due",
    "- Account disconnesso: una volta ricevuto il rifiuto, la passata non prosegue più con immagini, « Read later » e favicon — si ferma sugli articoli e il banner annuncia la riconnessione, invece di sembrare che continui per nulla.\n" +
        "\n" +
        "- Riconnessione: la passata in corso (lanciata con il vecchio token) è fermata prima di lanciare la nuova, che aspetta il lock di sincronizzazione; la schermata Account riaperta non lancia più una terza passata sopra."
    ),
    "2026-11-27|00:01|Audit 2 : file sans compteur d'essais, désabonnement multi-comptes" to ChangelogTranslation(
    "Audit 2: coda senza contatore di tentativi, disiscrizione multi-account",
    "- Coda in salita: niente più contatore di tentativi né pulizia al tetto. Un rifiuto esplicito (4xx esclusi 401/403/408) toglie la riga subito; rete, quota, sessione scaduta e guasto del server (5xx) la lasciano in coda per la ripresa.\n" +
        "\n" +
        "- Disiscrizione: il feed è cercato presso **tutti** i servizi; se è seguito da più account, una finestra chiede da quali ritirarlo, e la riga (articoli, stelle, letti) resta all'account sopravvissuto. L'eliminazione di un account riassegna allo stesso modo i feed che un altro servizio segue ancora.\n" +
        "\n" +
        "- Impostazioni: una sola scrittura DataStore per cambiamento (35 prima) e una sola istantanea all'apertura (35 raccolte).\n" +
        "\n" +
        "- Ritorno di sistema su un articolo: stesso guardrail della freccia (un'uscita per voce), drawer chiuso prima.\n" +
        "\n" +
        "- Stella: si rileggono solo i flag, non più l'HTML (fino a 600 Ko per pressione).\n" +
        "\n" +
        "- Duplicati: non mostra più l'annullamento di una marcatura fatta altrove.\n" +
        "\n" +
        "- Cache: una sola misura per il totale e il dettaglio."
    ),
    "2026-11-26|16:44|Accueil : le nombre de non-lus s'affiche jusqu'à 9999" to ChangelogTranslation(
    "Home: il numero di non letti si mostra fino a 9999",
    "- Le pastiglie delle cartelle e dei feed mostrano il conteggio reale fino a 9 999 (e « 9999+ » oltre) invece di fermarsi a « 999+ »."
    ),
    "2026-11-26|00:01|Réconciliation : non-lus Inoreader en IDs seuls, énumération Feedly bornée" to ChangelogTranslation(
    "Riconciliazione: non letti Inoreader in soli ID, enumerazione Feedly limitata",
    "- Inoreader e FreshRSS: il controllo completo dei non letti usa `stream/items/ids` (200 identificativi per pagina) invece di `stream/contents` — la versione precedente scaricava gli articoli interi, HTML compreso, per tenerne solo gli identificativi (913 non letti: ~20 s e vari megabyte).\n" +
        "\n" +
        "- Feedly: l'enumerazione dei non letti è limitata alla finestra di auto-lettura del servizio (31 giorni), il che riduce il numero di pagine senza rischiare di chiudere un non letto di 30-31 giorni. Quando si raggiunge il tetto di 5 000 identificativi, l'enumerazione resta parziale e nessun articolo è segnato letto (il diario lo segnala) — il delta mantiene il suo ruolo."
    ),
    "2026-11-26|01:30|Audit : file de synchro, Readability, recherche et sauvegarde" to ChangelogTranslation(
    "Audit: coda di sincronizzazione, Readability, ricerca e backup",
    "- Coda in salita: solo i rifiuti definitivi consumano il contatore di tentativi; le righe al tetto sono ripulite e i contatori di riconciliazione e di « Read later » le ignorano. Tre interruzioni di rete non gelano più la riconciliazione per sempre.\n" +
        "\n" +
        "- Readability: un banner corto (120–199 caratteri) torna a essere un blocco; la regola di pagina conserva entrambi i limiti (byte e testo), niente più corpo vuoto messo in cache.\n" +
        "\n" +
        "- Ricerca: l'annullamento torna per il menu di pressione lunga e il cambio dell'occhio; la normalizzazione degli apostrofi è applicata solo se l'inserimento ne contiene uno (niente più copia di tutto l'HTML nella ricerca a testo intero).\n" +
        "\n" +
        "- Backup: l'import non è più annullabile e i pulsanti si disattivano; la copia automatica conserva i letti senza data, limita « senza limite » a 12 mesi e riporta i guardrail a zero anche quando l'import fallisce (registrato nel log); le impostazioni sono ripristinate in un'unica scrittura; una voce senza identificativo è ignorata.\n" +
        "\n" +
        "- Account: spostare un feed Feedly conserva le sue altre collezioni; Feedly, Inoreader, FreshRSS e Instapaper hanno un timeout totale; un errore del GET del token CSRF non è più una scrittura senza token.\n" +
        "\n" +
        "- Feed locali: `description` e `content:encoded` non sono più concatenati. Interfaccia: Duplicati si aggiorna alla marcatura letto, Preferiti valida anche la cartella, il toast di spostamento non mente più, il drawer non legge più cinque stati inutilizzati.\n" +
        "\n" +
        "- Test: coda dei tentativi, banner corto, description + contenuto, collezioni Feedly, apostrofi, limite 12 mesi."
    ),
    "2026-11-25|23:43|Recherche : apostrophes et « tout marquer lu » après une nouvelle recherche" to ChangelogTranslation(
    "Ricerca: apostrofi e «segna tutto come letto» dopo una nuova ricerca",
    "- Ricerca: l'apostrofo tipografico (`’`, quello dei feed) e quello dritto (`'`, quello della tastiera) si equivalgono — «l'Asus» trova «l’Asus» invece di zero risultati. Le colonne sono normalizzate in entrambe le query di ricerca.\n" +
        "\n" +
        "- Dopo «segna tutto come letto» su una ricerca, una nuova ricerca ripropone «segna tutti i risultati come letti»: l'annullamento della precedente non lascia più la barra bloccata su «Annulla»."
    ),
    "2026-11-25|23:27|Audit : articles courts, Instapaper, copie automatique et APK allégé" to ChangelogTranslation(
    "Audit: articoli brevi, Instapaper, copia automatica e APK alleggerito",
    "- Readability: un articolo breve (meno di 120 caratteri estratti) o che parla di Cloudflare, di un captcha o di un accesso negato non viene più dichiarato «sito protetto»; l'estratto breve resta utilizzabile e non viene più riscaricato a ogni apertura.\n" +
        "\n" +
        "- Instapaper: un guasto di rete non viene più annunciato come una password sbagliata («Connessione impossibile: controlla la rete»).\n" +
        "\n" +
        "- Copia automatica: i letti salvati si fermano alla «Durata della cronologia fuori dai preferiti» (i preferiti restano senza limite), il JSON è compatto e la copia non viene più riscritta quando nulla è cambiato.\n" +
        "\n" +
        "- Ricerca: l'annullamento non viene più mostrato per un contrassegno fatto altrove. Preferiti: un feed disiscritto riporta l'ambito su «Tutti gli articoli» invece di una lista vuota. Spostamento di un feed: una cartella sparita nel frattempo viene segnalata come rifiutata, non più come un successo.\n" +
        "\n" +
        "- Provider: gli annullamenti non vengono più inghiottiti dai fallback dei non letti e di «Read later».\n" +
        "\n" +
        "- Build: R8 riduce finalmente il codice dell'applicazione (`-keepnames` invece di `-keep`); l'APK release è più piccolo. Pulizia: parametro `categoryId` morto di `syncDown`, due commenti scaduti."
    ),
    "2026-11-25|01:19|Audit complet : extraction, flux locaux, synchro et import corrigés" to ChangelogTranslation(
    "Audit completo: estrazione, feed locali, sincronizzazione e importazione corretti",
    "- Articolo: l'estrazione Readability torna a funzionare quando il server non annuncia un charset (frandroid, numerama, debian…); il corpo dell'articolo precedente non resta più sotto il titolo del nuovo durante uno scorrimento; con «solo non letti», lo scorrimento mantiene i suoi vicini e non rimanda più alla lista.\n" +
        "\n" +
        "- Sincronizzazione: aggiornare durante una passata non la annulla più; un profilo Feedly irraggiungibile viene segnalato come un fallimento (basta «terminato» vuoto); i client cloud e i feed locali hanno un timeout totale; il «Read later» viene reimportato per servizio (due account dello stesso servizio non si cancellano più); la riconciliazione non rilegge più tutti i non letti a ogni pacchetto; un letto o una stella messi durante una reimportazione non vengono più sovrascritti.\n" +
        "\n" +
        "- Feed e account: un URL locale non valido non ferma più la sincronizzazione di tutti i feed; l'identificativo restituito da quickadd di Inoreader viene conservato; una cartella unita non viene più rinominata a metà.\n" +
        "\n" +
        "- Dati: importazione del backup transazionale; le statistiche del dispositivo non vengono più nascoste da `stats_since` importato da solo; Instapaper è davvero disconnesso (cookie host); le immagini panoramiche sono sottocampionate (basta bitmap da 29 MB).\n" +
        "\n" +
        "- Build: rinomina degli APK per variante (una build debug non produce più una falsa release); `local.properties` viene letto per gli identificatori OAuth.\n" +
        "\n" +
        "- Interfaccia: la lista non si ricompone più a ogni frame di scorrimento; l'esportazione e l'importazione OPML avvengono fuori dal thread principale. `ReadingTimer` e due query DAO inutilizzate sono eliminati."
    ),
    "2026-11-25|00:57|Titre sur 3 lignes en vue compacte" to ChangelogTranslation(
    "Titolo su 3 righe nella vista compatta",
    "- Impostazioni → Liste di articoli: un interruttore «Titolo su 3 righe (vista compatta)» lascia che il titolo degli articoli si estenda su tre righe invece di due; le altre viste non cambiano."
    ),
    "2026-11-25|00:57|Écran noir après un retour d'article trop rapide" to ChangelogTranslation(
    "Schermo nero dopo un ritorno dall'articolo troppo rapido",
    "- Un articolo non viene più rimosso dallo stack che una volta sola: due ritorni ravvicinati (rotella molto rapida, scorrimenti a raffica) toglievano l'articolo e poi la lista sotto di esso, e lo schermo restava nero fino al riavvio dell'applicazione. Uno stack di navigazione vuoto riapre ora la pagina di partenza."
    ),
    "2026-11-25|00:57|Readability : Puissance Nintendo et News fr" to ChangelogTranslation(
    "Readability: Puissance Nintendo e News fr",
    "- Puissance Nintendo: l'estrazione restituiva il pannello di accesso (10 <p> brevi, nascosto in CSS) al posto dell'articolo; il corpo, scritto in <div> nudi, viene ora riconosciuto e i commenti di fine articolo sono scartati.\n" +
        "\n" +
        "- News fr (forum logic-sunrise): veniva estratta una risposta del thread, più lunga del soggetto; il primo messaggio del thread fa fede, e il suo testo senza paragrafi viene comunque mostrato."
    ),
    "2026-11-25|00:57|Un geste d'article, un seul axe" to ChangelogTranslation(
    "Un gesto d'articolo, un solo asse",
    "- Inizia uno scorrimento sinistra/destra: il contenuto non sale e scende più durante il gesto, e lo scorrimento alto/basso non si attiva più nello stesso momento (e viceversa). Un gesto diagonale segue l'asse dominante."
    ),
    "2026-11-25|00:57|Journal : une seule date et heure par version" to ChangelogTranslation(
    "Diario: una sola data e ora per versione",
    "- La data e l'ora di una versione vengono mostrate una volta, accanto al suo numero (quelle del suo ultimo cambiamento); le righe dei cambiamenti non le portano più, il che lascia tutta la larghezza al testo."
    ),
    "2026-11-24|00:53|Audit : comptes, imports, synchronisation et recherche de sélection" to ChangelogTranslation(
    "Audit: account, importazioni, sincronizzazione e ricerca dalla selezione",
    "- Articolo: il menu di selezione del testo propone «Cerca nell'applicazione» — la libreria locale, nel feed dell'articolo, avviata subito.\n" +
        "\n" +
        "- Account: eliminare un account non distrugge più un feed condiviso con un altro account dello stesso servizio (articoli e stelle locali conservati) e solo le immagini degli articoli eliminati lasciano la cache — gli altri feed mantengono le loro immagini offline. Un account riconnesso ritrova la sua tabella «Read later», e un token che appartiene già a un altro account del servizio viene rifiutato anche se l'identificativo salvato era vuoto.\n" +
        "\n" +
        "- Backup: l'importazione legge il file scelto sotto un tetto (20 MB, fuori dal thread principale) — un file sbagliato non chiude più l'applicazione; l'OPML rispetta il charset dichiarato dal file; la riparazione di un feed locale avviene in una transazione e il fallimento di scrittura della copia automatica finisce nel log.\n" +
        "\n" +
        "- Sincronizzazione: una continuation ciclica (server auto-ospitato) non fa più andare in loop «segna tutto come letto» né la riconciliazione; una tabella «Read later» troncata dal tetto di pagine non viene più annunciata completa; il totale Inoreader non conta più le cartelle doppie; il push della coda rilegge una pagina invece di tutta la coda e interroga il database una volta per feed.\n" +
        "\n" +
        "- Interfaccia: i Preferiti hanno il proprio contatore di paginazione (scorrere i preferiti non carica più l'intero feed principale), può suonare un solo video alla volta, gli identificativi Inoreader vengono davvero mostrati dopo il salvataggio, il corpo dell'articolo non si ricompone più a ogni frame di scorrimento, e le barre di scorrimento passano tutte per lo stesso disegno (il duplicato è eliminato).\n" +
        "\n" +
        "- Impostazioni: un DataStore corrotto viene sostituito invece di far crashare ogni avvio; la sonda Feedly distanzia e ferma i suoi tentativi; la riprogrammazione della sincronizzazione in background e Instapaper non perdono più un annullamento in silenzio.\n" +
        "\n" +
        "- Test: pacchetti di HTML, ordine delle scelte di ambito, estensione dell'immagine copiata, token Feedly plausibile, importazione di abbonamenti tollerante."
    ),
    "2026-11-23|23:44|Audit : synchronisation, lecture et réseau corrigés" to ChangelogTranslation(
    "Audit: sincronizzazione, lettura e rete corretti",
    "- Sincronizzazione: il rinnovo del token Inoreader è serializzato (i 401 paralleli riutilizzano lo stesso token), la data dell'ultima sincronizzazione non avanza più quando un account ha fallito, e gli abbonamenti di un primo caricamento vengono sostituiti in una transazione.\n" +
        "\n" +
        "- Dati pesanti: l'HTML viene riletto in pacchetti dimensionati (eliminazione di un feed, conservazione Readability, passata immagini), invece di 200-500 corpi da 300 kB che saturavano la finestra del cursore Android.\n" +
        "\n" +
        "- Ricerca: «segna tutti i risultati come letti» copre tutta la ricerca, non solo le pagine caricate a schermo.\n" +
        "\n" +
        "- Impostazioni: una sincronizzazione in background ripristinata viene riprogrammata subito, e un cambio di frequenza si applica senza aspettare la fine del vecchio intervallo.\n" +
        "\n" +
        "- Connessione: sostituire un token toglie «sessione scaduta», gli identificativi Inoreader inseriti si applicano anche al worker in background, e il ritorno OAuth accetta solo Feedly e Inoreader.\n" +
        "\n" +
        "- Lettura: una rotazione non conta più una seconda visita (ora di arrivo e tempo già letto conservati, aggiornamento senza mai accorciare la visita).\n" +
        "\n" +
        "- Rete: il charset dichiarato da un feed viene rispettato, una voce malformata non porta più via tutto il feed, la paginazione «Read later» è limitata, e un'immagine troppo pesante libera la sua connessione.\n" +
        "\n" +
        "- Interfaccia: il diario e le impostazioni condividono una sola barra di scorrimento. La rinomina degli APK non ricopia più un file dopo una compilazione fallita."
    ),
    "2026-11-22|00:12|Session expirée annoncée tôt, et comptes à égalité" to ChangelogTranslation(
    "Sessione scaduta annunciata presto, e account alla pari",
    "- Sessione scaduta: con un solo account connesso, il banner lo segnala fin dall'inizio della sincronizzazione (e dal rifiuto ricevuto, se arriva in corso d'opera) invece di aspettare il messaggio finale; la scorciatoia «Riconnetti» è lì subito. Il banner non si chiude più da solo: resta finché la sessione non è ripristinata, e ricompare sugli schermi di contenuto se è stato chiuso per aprire la pagina di accesso.\n" +
        "\n" +
        "- Più account: l'annuncio aspetta la fine della sincronizzazione degli altri (le loro tappe scorrono nello stesso banner), poi resta mostrato allo stesso modo.\n" +
        "\n" +
        "- Account alla pari: niente più «account attivo» né pulsante radio nell'ecran Comptes — ogni account mostra il suo numero di feed e tutti vengono sincronizzati a ogni passata. La frase «l'account attivo è quello sincronizzato per primo» sparisce (era falsa: gli account partono in parallelo). L'impostazione interna `active_account` e il codice morto che la accompagnava sono rimossi; il fallback storico provider/token resta tenuto dal primo account."
    ),
    "2026-11-21|00:47|Audit : sécurité des connexions, données des comptes et confort de lecture" to ChangelogTranslation(
    "Audit: sicurezza degli accessi, dati degli account e comfort di lettura",
    "- Accesso: niente più cookie di sessione Inoreader nei log e intestazione dell'account mascherata; le pagine di accesso caricano solo il web (nessun file, nessun intent, nessun javascript:), il ritorno OAuth funziona come prima.\n" +
        "\n" +
        "- Ricerca: «%» e «_» vengono cercati come testo; la stella si mostra e si toglie nei risultati.\n" +
        "\n" +
        "- Feed locali: una voce senza data resta senza data, Atom trattiene il link «alternate», una pagina HTML che risponde 200 viene segnalata come feed non valido, e gli articoli vengono scritti a pacchetti (basta tetto globale tra i feed).\n" +
        "\n" +
        "- Cronologia: la paginazione non scarta più la pagina che attraversa la finestra — un feed Inoreader o FreshRSS poteva arrivare vuoto.\n" +
        "\n" +
        "- «Da leggere più tardi»: una tabella svuotata presso l'account toglie i contrassegni locali, anche per i feed che non segui più; eliminare un account non cancella più quelli dell'account gemello dello stesso servizio.\n" +
        "\n" +
        "- Abbonamenti: un feed seguito da due account dello stesso servizio mantiene un proprietario stabile e si disiscrive da tutti quelli che lo seguono; aggiunta e rimozione passano sotto il lock di sincronizzazione.\n" +
        "\n" +
        "- Lettura offline: un push fallito (quota, rete) non fa più riaprire gli articoli letti alla scaricata successiva.\n" +
        "\n" +
        "- Articolo: cronometro accreditato all'articolo giusto, blocchi video propri di ogni articolo, un'estrazione terminata durante uno scorrimento non sovrascrive più lo schermo, suddivisione del testo fuori dal thread principale.\n" +
        "\n" +
        "- Cartelle: rinominare una cartella unita agisce davvero; creare un nome esistente la riutilizza; disconnessione pulita in una transazione, sincronizzazione in corso attesa.\n" +
        "\n" +
        "- Comfort: i Preferiti mantengono il loro set all'avvio, vicini di scorrimento corretti, «Svuota la cache» confermato, cursori delle Impostazioni salvati al rilascio, sonda Inoreader distanziata e limitata.\n" +
        "\n" +
        "- Backup: copia automatica sotto lock e anti-resurrezione, formato non intero rifiutato, preferenze del dispositivo mai ripristinate, decisione di ripristino testata; miniature perse nominate; OPML senza caratteri di controllo.\n" +
        "\n" +
        "- Build: vero wrapper Gradle, due dipendenze inutilizzate e due preferenze morte rimosse."
    ),
    "2026-11-18|16:58|Synchronisation en arrière-plan, sans ouvrir l'application" to ChangelogTranslation(
    "Sincronizzazione in background, senza aprire l'applicazione",
    "- Impostazioni → «Sincronizzazione in background»: un cursore da 0 (disattivata, predefinito) a 24 ore, per una passata automatica ad applicazione chiusa — stessi articoli, immagini e «Read later» del pulsante, senza nulla a schermo. Android decide il momento esatto, e la passata salta se una sincronizzazione si è conclusa bene da meno dell'intervallo scelto.\n" +
        "\n" +
        "- «Solo Wi-Fi» vale anche per queste passate: fuori dal Wi-Fi aspettano la rete.\n" +
        "\n" +
        "- Il tempo di lettura delle statistiche conta solo l'applicazione in primo piano: si ferma appena apri Chrome (o spegni lo schermo, o passi a un'altra applicazione) e riprende al ritorno sull'articolo. Un andata e ritorno resta una sola lettura, ma il suo tempo — prima contato per intero, browser e notte a schermo spento compresi — non è più gonfiato."
    ),
    "2026-11-18|00:26|Liste sans plantage, et balayages haut/bas qui se voient dans un article" to ChangelogTranslation(
    "Lista senza crash, e scorrimenti alto/basso che si vedono in un articolo",
    "- Le liste non leggono più il testo degli articoli: solo le informazioni mostrate (titolo, fonte, data, immagine, letto/non letto, stella). Una pagina di 200 articoli portava le due versioni del testo, e la memoria di lettura di Android (circa 2 MB) straripava: la riga che non ci stava più era illeggibile e l'applicazione si chiudeva. L'ecran articolo, invece, rilegge il testo completo tramite il suo identificativo, come prima.\n" +
        "\n" +
        "- Effetto collaterale gradito: la lista si apre più in fretta e occupa meno memoria, dato che i testi degli articoli non vengono più caricati per niente.\n" +
        "\n" +
        "- In un articolo, gli scorrimenti in alto e in basso portano la pagina con il dito, come gli scorrimenti orizzontali: si vede che il gesto farà qualcosa prima di rilasciarlo. L'icona di ciò che si attiverà appare durante il gesto, nei quattro sensi: scura finché la corsa è troppo corta, nel colore d'accento appena il rilascio agirà. La soglia è di 300 px per l'alto e il basso, 120 px per sinistra e destra.\n" +
        "\n" +
        "- Su testo selezionato, un tocco accanto al menu lo chiude; il tocco successivo toglie la selezione, senza dover toccare le maniglie."
    ),
    "2026-11-17|23:30|Article complet, et flèche « descendre » jusqu'au plus ancien non lu" to ChangelogTranslation(
    "Articolo completo, e freccia «giù» fino al non letto più vecchio",
    "- Un'estrazione non prende più una colonna «ultimi articoli» per il corpo: i blocchi in cui oltre metà del testo è fatta di link vengono scartati. Su MacGeneration, l'articolo del sondaggio AirPods mostrava la lista dei titoli vicini.\n" +
        "\n" +
        "- Quando il contenitore scelto ingloba l'articolo e la sua colonna laterale, è l'articolo che viene tenuto: la lista degli ultimi articoli non segue più il testo alla fine.\n" +
        "\n" +
        "- La freccia «giù» raggiunge il non letto più vecchio dell'intero feed, e non più solo della pagina caricata: le pagine successive vengono richieste finché il database annuncia un non letto più vecchio. Il secondo tocco va fino in fondo, la freccia in alto sempre in cima."
    ),
    "2026-11-17|22:12|Synchronisation : moins d'attente et moins de réseau" to ChangelogTranslation(
    "Sincronizzazione: meno attesa e meno rete",
    "- Gli account e i feed locali si sincronizzano nello stesso momento, il provisioning dei feed avviene tre alla volta e la riconciliazione degli stati letti non si aggiunge più davanti al resto. Un server che non risponde non viene più ritentato (solo un 429 o un 5xx lo sono: loro hanno risposto).\n" +
        "\n" +
        "- La testa non richiede più un mese di articoli e il loro HTML: chiede ciò che può essere cambiato dall'ultima sincronizzazione, meno un giorno di margine. Una cronologia impostata oltre un mese non chiede più a Feedly una data che rifiuta (limite a 31 giorni).\n" +
        "\n" +
        "- Leggere più articoli di fila non attiva più un push di rete per articolo: uno solo per tutto il lotto.\n" +
        "\n" +
        "- La scansione delle miniature orfane passa una sola volta per sincronizzazione, e il suo calcolo dei nomi è sceso da 2,8 s a 40 ms: le miniature già scaricate mantengono lo stesso nome.\n" +
        "\n" +
        "- Le immagini si scaricano in parallelo (la coda di OkHttp lasciava solo cinque richieste per host), una miniatura non viene più letta interamente in memoria (decodifica in streaming), e un JPEG non viene più scansionato per la trasparenza: non può averne.\n" +
        "\n" +
        "- La riconciliazione degli stati letti segue gli eventi di lettura di Feedly: una chiamata invece di 12-15 pagine, con un controllo completo ogni sei ore. Un articolo letto su un altro dispositivo non sfugge più alla passata quando un nuovo articolo arriva nello stesso momento.\n" +
        "\n" +
        "- Il contrassegno di massa parte in pacchetti da 500 identificativi invece di 100: cinque volte meno chiamate per «segna tutto come letto»."
    ),
    "2026-11-15|22:28|Flux et dossiers : ajout, désabonnement, ordre" to ChangelogTranslation(
    "Feed e cartelle: aggiunta, disiscrizione, ordine",
    "- Un'icona «aggiungi un feed» (logo RSS e «+») si unisce alla barra della Home, al menu di una cartella e all'ecran Comptes. La finestra chiede l'URL poi «Aggiungi in»: Locale, o l'account voluto. Feedly, Inoreader e FreshRSS vengono davvero abbonati — il feed parte verso l'account prima di essere scritto sul dispositivo — e «Disiscriviti», nel menu di un feed, lo toglie anche dall'account, altrimenti la sincronizzazione successiva lo riportava. Conferma e risultato nominano l'account; un rifiuto non lascia nulla dietro di sé.\n" +
        "\n" +
        "- La disiscrizione si annuncia nel banner in basso, passo per passo (rimozione dall'account, poi eliminazione degli articoli e delle immagini dal dispositivo).\n" +
        "\n" +
        "- «Su» e «Giù» seguono la lista mostrata, feed come cartelle: una cartella unita (stesso nome su due account) non si muoveva, o faceva saltare parecchie righe, e i feed nascosti dal filtro «senza non letti» vengono ora saltati per bene. L'ordine delle cartelle parte verso Feedly; Inoreader non ne ha."
    ),
    "2026-11-14|16:20|Synchronisation : file débloquée, comptes en échec nommés" to ChangelogTranslation(
    "Sincronizzazione: coda sbloccata, account in errore nominati",
    "- Offline, segnare articoli come letti non tenta più la rete articolo per articolo (un invio raggruppato, poi la coda). Un errore di rete non fa più ricadere l'invio all'unità: solo un rifiuto del servizio lo giustifica.\n" +
        "\n" +
        "- Un account la cui sessione è morta non blocca più gli altri: le sue azioni restano in coda per la riconnessione, la passata continua con gli account successivi, e il banner propone «Riconnetti».\n" +
        "\n" +
        "- Un account in errore (timeout, DNS, HTTP 500) viene nominato nel messaggio finale invece di annunciare «Sincronizzazione terminata».\n" +
        "\n" +
        "- Una sincronizzazione sostituita (tirare più volte verso il basso, disconnessione) non mostra più «Sincronizzazione fallita: controlla la connessione».\n" +
        "\n" +
        "- Il registro degli account viene scritto sotto lock: una riconnessione e un rinnovo di token simultanei non perdono più uno dei due."
    ),
    "2026-11-14|16:20|Données : transactions, index, mémoire" to ChangelogTranslation(
    "Dati: transazioni, indici, memoria",
    "- Cartelle e abbonamenti di un account vengono sostituiti in una sola transazione: un processo ucciso tra la cancellazione e la reinserimento non lascia più un account senza abbonamenti né feed staccati dalle loro cartelle.\n" +
        "\n" +
        "- Disiscrizione di un feed e disconnessione: l'ordine delle eliminazioni non lascia più articoli orfani, e gli articoli senza feed vengono rimossi a fine sincronizzazione.\n" +
        "\n" +
        "- Indici mancanti aggiunti (coda di sincronizzazione, `imageUrl`): migrazione 9 → 10. La coda non viene più scandita interamente a ogni lettura, e la pulizia delle miniature non rilegge più l'HTML degli articoli.\n" +
        "\n" +
        "- Passata immagini, schermata Duplicati e ripristino: le colonne pesanti vengono lette a pacchetti, e le liste di identificativi spezzate (limite SQLite dei vecchi Android).\n" +
        "\n" +
        "- La pagina di un articolo viene analizzata una volta invece di tre, e la scelta del corpo si calcola in un solo percorso: basta O(n²) sulle pagine lunghe.\n" +
        "\n" +
        "- L'articolo completo estratto e la data di passaggio a letto sopravvivono alla risincronizzazione: «passati a letto senza aprire» non torna più a zero e l'estrazione non è più da rifare."
    ),
    "2026-11-14|01:15|Inoreader : les non-lus de plus de 30 jours ne se referment plus" to ChangelogTranslation(
    "Inoreader: i non letti da più di 30 giorni non si richiudono più",
    "Anche Inoreader spazza gli articoli non letti: passati 30 giorni li segna letti da solo, e il suo aiuto precisa che un articolo più vecchio resta letto qualunque cosa si faccia. PressIA applica quindi lo stesso limite di Feedly (31 giorni): oltre, lo stato locale degli articoli già conosciuti viene conservato e la riconciliazione non li richiude più. FreshRSS e i feed locali, che non spazzano nulla, restano senza limite. L'impostazione «Mantieni non letto oltre i 31 giorni» taglia questa protezione per i due servizi; il servizio, comunque, li tiene per letti — è l'applicazione che li mantiene non letti."
    ),
    "2026-11-14|01:15|Supprimer un dossier le supprime aussi chez le compte" to ChangelogTranslation(
    "Eliminare una cartella la elimina anche dall'account",
    "Il cestino della cartella toccava solo le cartelle locali: una cartella di un account restava sul server e tornava alla sincronizzazione successiva. Ora parte verso l'account (Feedly elimina la cartella, Inoreader e FreshRSS ne tolgono l'etichetta da ogni feed, e il servizio cancella quella che resta vuota). I feed restano abbonati e tornano in «Feed senza cartella». Un rifiuto dell'account lascia la cartella al suo posto e lo dice."
    ),
    "2026-11-13|00:38|Dossiers : créés chez le compte, déplacements qui tiennent" to ChangelogTranslation(
    "Cartelle: create sull'account, spostamenti che tengono",
    "- Spostare un feed in una cartella teneva solo fino alla sincronizzazione successiva, che riscriveva la sua cartella con ciò che diceva l'account: lo spostamento parte ora verso il servizio (Feedly riscrive l'abbonamento, Inoreader e FreshRSS cambiano l'etichetta), e un rifiuto dell'account lascia il feed al suo posto con un messaggio. Una cartella che esiste solo nell'applicazione viene creata sull'account del primo feed che vi si mette.\n" +
        "\n" +
        "- Creare una cartella chiede **in quale account** deve vivere appena c'è una scelta, e vi viene creata vuota (Feedly la mantiene; Inoreader non mantiene cartelle vuote, la riceve al primo feed messo dentro); anche la rinomina parte verso l'account. In «Sposta in una cartella», l'account appare in piccolo sotto ogni cartella, in righe più strette."
    ),
    "2026-11-12|23:54|Flèche « descendre » : jusqu'au dernier article du flux" to ChangelogTranslation(
    "Freccia «giù»: fino all'ultimo articolo del feed",
    "- La lista degli articoli è paginata: la freccia in basso si fermava all'ultimo articolo caricato (200), e bisognava premerla di nuovo per ogni pagina successiva. Ora chiede le pagine scendendo e si posa sull'ultimo articolo dell'ambito mostrato (cartella, feed, Preferiti, risultati di ricerca). La sosta sull'ultimo non letto resta il primo tocco, tranne quando non segue più alcun articolo letto. Verso l'alto nulla cambia: le pagine si aggiungono sotto, la cima della lista è già il più recente."
    ),
    "2026-11-12|23:21|Durée d'historique : les articles plus vieux partent vraiment" to ChangelogTranslation(
    "Durata della cronologia: gli articoli più vecchi se ne vanno davvero",
    "- «Durata della cronologia fuori dai preferiti» limitava solo ciò che la sincronizzazione riportava: un articolo già salvato restava lì all'infinito, solo la quota per feed lo faceva partire. L'impostazione è ora un limite di conservazione: a ogni sincronizzazione, gli articoli più vecchi della finestra vengono eliminati dall'applicazione (preferiti e «da leggere più tardi» conservati, come gli articoli senza data). Il testo di aiuto dell'impostazione lo dice."
    ),
    "2026-11-12|00:57|FreshRSS : serveur personnel pris en charge" to ChangelogTranslation(
    "FreshRSS: server personale supportato",
    "- Un terzo aggregatore: FreshRSS, auto-ospitato. Si connette con l'indirizzo del suo server, un identificativo e una password (Comptes → Connetti a un server FreshRSS), scambiati con il token della sua API Google Reader — che deve essere attiva per l'utente; la password non viene conservata. Tutto il resto è comune a Inoreader: cartelle, abbonamenti, articoli, letto/non letto inviato, contrassegno di massa reversibile, miniature e immagini, riconciliazione, sessione scaduta segnalata con ritorno su Comptes. La stella di PressIA scrive nei preferiti del server, e l'ecran Preferiti guadagna l'insieme «Preferiti - FreshRSS». Un server senza certificato si inserisce con «http://» davanti all'indirizzo."
    ),
    "2026-11-12|00:10|Recherche de l'écran À propos : termes surlignés" to ChangelogTranslation(
    "Ricerca nella schermata Informazioni: termini evidenziati",
    "- La ricerca trattiene un argomento appena il suo titolo o il suo riassunto contiene il termine, e il termine vi è ora evidenziato — tutte le sue occorrenze, maiuscole ignorate. Si vede quindi a colpo d'occhio perché un argomento è lì, la parola apparendo a volte solo in fondo al paragrafo. L'evidenziazione segue il tema e lo sfondo scelto."
    ),
    "2026-11-12|00:02|Import et export OPML des flux locaux" to ChangelogTranslation(
    "Importazione ed esportazione OPML dei feed locali",
    "- L'ecran Backup/Ripristino importa ed esporta un file OPML, il formato di scambio degli abbonamenti RSS (Feedly, Inoreader, FreshRSS). Ogni feed del file diventa un feed locale, sistemato nella sua cartella — creata se serve — e la sua prima sincronizzazione segue l'importazione. Un feed già abbonato — su un account come in locale, anche scritto diversamente — viene lasciato com'è e contato, così reimportare l'esportazione di un servizio connesso non crea alcun doppione. L'esportazione scrive i feed locali raggruppati per cartella, con le entità XML protette: gli abbonamenti di un account non vi figurano, dato che il servizio sa già esportarli."
    ),
    "2026-11-11|23:36|Rappel de sauvegarde quand des réglages ont changé" to ChangelogTranslation(
    "Promemoria di backup quando le impostazioni sono cambiate",
    "- Una finestra «Ricordati di fare un backup» appare all'avvio quando le impostazioni sono cambiate dall'ultima esportazione o importazione (in mancanza, dall'installazione), al massimo una volta al mese. Un'installazione nuova non mostra nulla: lo stato del primo avvio serve da riferimento, e il promemoria aspetta una vera modifica. L'impronta delle impostazioni è propria del dispositivo (opzioni salvate, senza i token né lo stato di sessione); esportare o importare riposa il riferimento, quindi fare un backup zittisce il promemoria."
    ),
    "2026-11-11|23:05|Journal des modifications : en-tête allégé" to ChangelogTranslation(
    "Diario delle modifiche: intestazione alleggerita",
    "- La pagina si apre direttamente sul conteggio dei cambiamenti: il titolo, la versione installata con la sua data di build e il promemoria «Tocca il numero di versione…» sono rimossi. La versione resta accessibile dove la si toccava (in fondo al drawer, schermata Informazioni), e il conteggio dei cambiamenti è sempre in cima alla pagina."
    ),
    "2026-11-11|23:05|Sauvegarde : un fichier d'un format plus récent est refusé" to ChangelogTranslation(
    "Backup: un file di un formato più recente viene rifiutato",
    "- Il file di backup porta da sempre la sua versione di formato («backupVersion»), ma nessuno la leggeva: una versione vecchia dell'applicazione ripristinava un file recente in silenzio e in meno, le sezioni e le impostazioni che non conosce essendo semplicemente ignorate. Il formato viene ora verificato all'apertura: oltre ciò che questa versione sa leggere, l'importazione viene rifiutata con un messaggio chiaro invece di essere applicata in parte, e questo messaggio nomina la versione che ha scritto il file come la versione corrente («backup della versione 1.9 (formato 2); questa versione (1.6) non sa leggerlo»). Un file senza questo campo resta accettato (quelli di prima del versionamento valgono la versione 1). La copia automatica, invece, semplicemente non viene reimportata. Nulla cambia per i file al formato corrente."
    ),
    "2026-11-11|23:05|Avertissements de compilation corrigés" to ChangelogTranslation(
    "Avvisi di compilazione corretti",
    "- I trenta avvisi del compilatore sono trattati: icone spostate verso le loro varianti «AutoMirrored» (freccia indietro, Readability, lista, annulla, apri in un browser, sposta in una cartella) — si girano da sole nella lettura da destra a sinistra —, `KeyboardOptions` costruito con `autoCorrectEnabled`, `LocalLifecycleOwner` letto da `lifecycle-runtime-compose` e opt-in dichiarato dove il codice usa di proposito un'API sperimentale (cache su disco di Coil, `flatMapLatest`). Una condizione diventata sempre vera nel pieno schermo video viene rimossa. Nulla cambia a schermo."
    ),
    "2026-11-11|23:05|Miniatures orphelines : nettoyage à chaque synchronisation" to ChangelogTranslation(
    "Miniature orfane: pulizia a ogni sincronizzazione",
    "- I file di `filesDir/thumbs` che nessun articolo richiede (immagine del feed sostituita, passata di download interrotta, articolo rimosso fuori dai percorsi che già pulivano) si accumulavano fino al successivo superamento della quota. `gcThumbs()` ora passa alla fine di ogni sincronizzazione, una volta aggiornata la tabella degli articoli, e il log dice quanti file ha rimosso. Misurato al primo passaggio: 10 file."
    ),
    "2026-11-11|23:05|Suppression d'un compte : ses favoris partent avec lui" to ChangelogTranslation(
    "Eliminazione di un account: i suoi preferiti se ne vanno con lui",
    "- Gli articoli della tabella «Read later» di un account eliminato mantenevano il contrassegno del servizio: quelli di un feed ancora abbonato (altro account, feed locale) restavano in «Tutti i preferiti», e il set del servizio spariva dal selettore per mancanza di account — non erano quindi più raggiungibili da nessuna parte. L'eliminazione dell'account cancella ora il contrassegno del suo servizio (`clearLaterOf`). Verificato su una copia del database: 20 preferiti → 18, i due articoli Inoreader rimossi."
    ),
    "2026-11-11|23:05|Miniatures : les images transparentes gardent leur PNG" to ChangelogTranslation(
    "Miniature: le immagini trasparenti mantengono il loro PNG",
    "- Un'immagine i cui pixel sono davvero trasparenti (loghi, illustrazioni) viene ora salvata in PNG invece di essere appiattita su fondo bianco in JPEG; le altre restano in JPEG — una foto fornita in PNG RGBA opaco peserebbe dieci volte tanto. Le due estensioni convivono nella cache (`<impronta>.jpg` o `.png`): ricerca e pulizia delle orfane le conoscono entrambe. Verificato sull'emulatore con un logo trasparente servito in locale: miniatura «.png» da 264 byte; un PNG opaco dello stesso lotto resta in «.jpg»."
    ),
    "2026-11-11|23:05|Balayage d'un article à l'autre : la suite des voisins se charge au besoin" to ChangelogTranslation(
    "Scorrimento da un articolo all'altro: il seguito dei vicini si carica al bisogno",
    "- I vicini dello scorrimento si fermavano al 400º articolo dell'ambito mentre la lista ne mostra fino a 2000: superato questo limite, il gesto annunciava «nessun articolo più vecchio» e tornava alla lista. Avvicinandosi al fondo, il seguito viene richiesto (400 identificativi in più, la query legge solo gli identificativi) fino al tetto della lista. Nulla cambia nei primi articoli."
    ),
    "2026-11-11|23:05|Liste d'articles paginée : plus de plafond à 2000" to ChangelogTranslation(
    "Lista di articoli paginata: basta tetto a 2000",
    "- La lista carica ora 200 articoli poi la pagina successiva avvicinandosi al fondo (feed principale come Preferiti), invece di caricare tutto d'un colpo fino a 2000. Una grande libreria sta quindi in memoria a tranche, e lo scorrimento da un articolo all'altro continua fin dove arriva l'ambito. Cambiare feed, filtro non letti o set di preferiti riparte dalla prima pagina."
    ),
    "2026-11-11|23:05|Vidéo : le lecteur ne se compose qu'à l'appui" to ChangelogTranslation(
    "Video: il lettore si compone solo al tocco",
    "Il blocco video seguiva due logiche: l'iframe YouTube componeva subito `YoutubePlayer` (con il suo stato «riproduzione avviata» e la sua locandina), mentre un file media aspettava il tocco in `VideoPlayer`. `VideoPlayer` porta ora la locandina e l'unico stato di riproduzione per i due casi, e `YoutubePlayer` viene composto — quindi la WebView e la pagina di integrazione vengono create — solo una volta toccato il blocco. Un video che nessuno guarda non carica più nulla. Il titolo sotto il video resta mostrato prima del tocco (apre YouTube), e la sua richiesta è la stessa di prima."
    ),
    "2026-11-11|01:37|Balayages haut et bas dans un article : action réglable, navigation par défaut" to ChangelogTranslation(
    "Scorrimenti in alto e in basso in un articolo: azione regolabile, navigazione predefinita",
    "- In fondo a un articolo, uno scorrimento verso l'alto apre l'articolo più vecchio; in cima, uno scorrimento verso il basso apre l'articolo più recente. Altrove, il gesto continua a far scorrere l'articolo: conta solo una volta raggiunto il bordo.\n" +
        "- Questi due sensi si regolano come gli scorrimenti sinistra e destra (Impostazioni → In un articolo): articolo più vecchio, articolo più recente, Preferiti, Letto/non letto, Condividi, Instapaper, Ricerca o Nessuno. Senza articolo vicino in quel senso, un messaggio lo dice e il ritorno riporta alla lista, come per gli scorrimenti sinistra e destra."
    ),
    "2026-11-11|01:11|Images : menu d'appui long (copier l'image), zoom au double appui dans la visionneuse" to ChangelogTranslation(
    "Immagini: menu con pressione lunga (copia l'immagine), zoom con doppio tocco nel visore",
    "- In un articolo come nell'immagine aperta a tutto schermo, una pressione lunga su un'immagine apre un menu: «Copia l'immagine», «Condividi» e «Cerca su Internet» (Google Lens, che cerca a partire dall'immagine). «Copia l'immagine» mette l'immagine stessa negli appunti, e «Condividi» invia il file dell'immagine: si incolla o si invia come una foto, senza passare dal suo indirizzo. Il tocco semplice continua ad aprire l'immagine a tutto schermo, e il doppio tocco mantiene la sua azione.\n" +
        "- Visore: il doppio tocco zooma (2,5×), un secondo doppio tocco riduce, e un doppio tocco tenuto poi trascinato regola lo zoom col dito finché non viene rilasciato. Lo spostamento di un'immagine zoomata segue ora il dito: bisognava tirare cinque volte più lontano a 5× (misurato: 300 px di dito = 300 px di immagine)."
    ),
    "2026-11-11|00:14|Inoreader : tout marquer lu réversible, étoile = « Read later », Favoris par compte" to ChangelogTranslation(
    "Inoreader: segna tutto come letto reversibile, stella = «Read later», Preferiti per account",
    "- «Segna tutto come letto» non usa più il «tutto come letto» dell'API Inoreader: quest'ultimo avanza la soglia del feed e il servizio rifiuta poi di riaprire un articolo più vecchio, così l'annullamento teneva solo fino alla sincronizzazione successiva. Gli articoli non letti dell'ambito vengono segnati come letti sul server a lotti: «Annulla» (pastiglia in basso o freccia della barra) li riapre anche lato Inoreader, e le etichette costano una chiamata per pagina di coda invece di una per articolo.\n" +
        "- Un articolo Inoreader messo nei preferiti raggiunge la tabella «Read later» dell'account (l'etichetta «starred», che il sito Inoreader chiama «Read later»); togliendolo lo toglie, e la tabella ridiscende alla sincronizzazione. Una stella messa sul sito appare quindi nei Preferiti, e viceversa. I preferiti dei feed locali restano locali.\n" +
        "- Il filtro dei Preferiti distingue «Da leggere più tardi - Feedly» e «Da leggere più tardi - Inoreader»: ogni tabella mostra solo gli articoli del suo account, compresi quelli di un feed disiscritto. La voce appare solo se l'account è connesso, e disconnetterlo riporta il filtro a «Tutti i preferiti», che resta l'unione delle stelle PressIA e delle tabelle.\n" +
        "- La provenienza della tabella viene sistemata con l'articolo (aggiornamento del database): la sincronizzazione successiva reimporta una volta ogni tabella per metterla."
    ),
    "2026-11-10|14:14|Téléchargement des images : le compteur avance même quand une image échoue" to ChangelogTranslation(
    "Download delle immagini: il contatore avanza anche quando un'immagine fallisce",
    "- Sincronizzazione, tappa «Download delle immagini… n/totale»: il contatore avanzava solo sulle immagini riuscite. Si bloccava quindi sul numero di riuscite («42/78») mentre le immagini restanti esaurivano il loro timeout (30 s ciascuna, sei alla volta) — la sincronizzazione sembrava bloccata mentre avanzava. Ogni immagine terminata conta ora, fallimento compreso, e il contatore raggiunge sempre il totale; le immagini non recuperate restano annunciate a fine sincronizzazione, con il loro dettaglio. Timeout ridotti: 5 s quando l'immagine non risponde, 20 s in totale quando risponde ma scende lentamente. Il totale, invece, è normale: conta le immagini (una o due per articolo), non gli articoli."
    ),
    "2026-11-10|02:12|Délai de bascule réglable, progression des marquages groupés, version 1.x" to ChangelogTranslation(
    "Ritardo di commutazione regolabile, avanzamento dei contrassegni di gruppo, versione 1.x",
    "- Modalità automatica: il ritardo di commutazione diventa un'impostazione (da 1 a 20 s, 3 s predefiniti, invece di 5 s fissi). Come la soglia, si applica appena la si modifica — l'ascoltatore del sensore era registrato una volta sola e manteneva il vecchio valore fino al riavvio.\n" +
        "- Contrassegno di gruppo che parte articolo per articolo (annullamento di un «segna tutto come letto», account senza contrassegno di massa, preferiti esclusi): una barra in basso mostra l'invio al server già da 10 articoli, una tappa per account (Feedly, Inoreader). Non riparte da zero se si annulla durante l'invio, e i contrassegni non ancora partiti vengono annullati — il server non li vede mai.\n" +
        "- Versione: il numero avanza ora per versione minore (1.1, 1.2…) invece del correttivo 1.0.x."
    ),
    "2026-11-10|00:55|Menu de sélection au bon endroit, recherche complète, échecs de synchro détaillés" to ChangelogTranslation(
    "Menu di selezione al posto giusto, ricerca completa, fallimenti di sincronizzazione dettagliati",
    "- Menu di selezione: distanza costante di 40 dp dal dito, sopra quando c'è spazio, altrimenti sotto — non copre più la riga toccata. Compose 1.7 fornisce un rettangolo di selezione spostato di ~65 dp verso l'alto (misurato a schermo), da cui un menu posto parecchie righe troppo in alto.\n" +
        "- Lo stesso menu (copia, seleziona tutto, cerca, traduci) serve anche a Informazioni e al diario delle modifiche, il cui testo diventa selezionabile.\n" +
        "- Ricerca: i risultati arrivano a pagine di 200 scorrendo (il conteggio mostra «200+» finché ne restano); lo stato (query, ambito, opzione) sopravvive all'apertura di un articolo; scegliere un ambito chiude il pannello e rilancia la ricerca in corso; l'occhio annuncia «Solo i non letti» o «Tutti i risultati»; dopo un contrassegno di gruppo, «annulla» resta visibile anche quando i letti sono nascosti e ripristina la lista.\n" +
        "- Fine sincronizzazione: un fallimento per account (sessione scaduta, quota, rete) viene conservato e nominato, e il pulsante «Vedi il dettaglio» apre una finestra che elenca gli account in errore e le immagini non recuperate.\n" +
        "- Intestazione dell'articolo: l'account (Feedly, Inoreader, Locale) è mostrato accanto al nome del feed, in grigio scuro — il nome del feed resta nel colore primario.\n" +
        "- Miniatura dell'articolo: viene trattenuta la prima immagine allegata (vinceva l'ultima, al contrario del feed).\n" +
        "- Scorrimento dell'articolo: la lista dei vicini è limitata a 400 identificativi, come gli articoli collanti della sessione.\n" +
        "- WorkManager viene rimosso: nulla pianifica più la sincronizzazione (gira solo ad applicazione aperta)."
    ),
    "2026-11-09|00:05|Feedly sans plafond, images par priorité, extraction neutre" to ChangelogTranslation(
    "Feedly senza tetto, immagini per priorità, estrazione neutra",
    "- Feedly «segna tutto come letto»: l'enumerazione dei non letti va fino a esaurimento (basta tetto a 5000) — un feed o l'intero account oltre quel limite lasciava i più vecchi non letti lato server, riaperti alla sincronizzazione successiva.\n" +
        "- Immagini: la coda segue la priorità — articolo più recente prima, la sua miniatura poi le immagini del suo corpo — invece di tutte le miniature e poi tutti i corpi.\n" +
        "- Estrazione Readability: niente più intestazione Referer «google.com» (non aveva alcun motivo); il titolo YouTube (oEmbed) passa per il client condiviso, con un timeout totale invece di nessuno.\n" +
        "- Feedly: l'identificativo dell'account viene messo in cache per token, non più in un campo unico che non veniva mai riempito e avrebbe mescolato due account."
    ),
    "2026-11-08|23:36|Images : détail des échecs, SVG, plafond de taille" to ChangelogTranslation(
    "Immagini: dettaglio degli errori, SVG, limite di dimensione",
    "- Fine della sincronizzazione: «Immagini non recuperate: 3 immagini» con un pulsante «Vedi il dettaglio» — feed, articolo, causa e indirizzo di ogni immagine, elenco scorrevole con il suo indicatore; toccare un indirizzo lo copia (e la finestra lo conferma). Il banner resta 5 s quando porta questo pulsante.\n" +
        "- Causa di ogni errore: codice HTTP, timeout, host non trovato, connessione interrotta, immagine troppo pesante, immagine vuota o illeggibile.\n" +
        "- Gli SVG sono supportati: miniature, immagini del corpo e favicon.\n" +
        "- Limite di 10 MB su ogni immagine (il corpo compreso) e timeout totale di 30 s: gli originali da 30 MB serviti da alcuni CDN vengono interrotti e segnalati come «immagine troppo pesante» invece di finire in «timeout»."
    ),
    "2026-11-08|11:15|Inoreader : « tout marquer lu », jeton de renouvellement, À propos" to ChangelogTranslation(
    "Inoreader: «segna tutto come letto», token di rinnovo, Informazioni",
    "- «Segna tutto come letto» passa ora dal pulsante del sito: marcatura di massa lato Inoreader, una chiamata per feed, tutto l'account per la vista «Tutti gli articoli» — il server è aggiornato subito.\n" +
        "- Rinnovo del token OAuth: il token di rinnovo restituito da Inoreader viene sempre ripreso; senza un nuovo token, quello vecchio resta valido (RFC 6749).\n" +
        "- Informazioni: Inoreader compare nella presentazione e nelle funzionalità (marcatura in blocco, stato letto/non letto) con il suo limite — un annullamento della marcatura in blocco resta locale, il sito non riapre un articolo più vecchio."
    ),
    "2026-11-08|10:30|Nommage des APK : PressIA-<version>-<type>-<date>.apk" to ChangelogTranslation(
    "Nome dei file APK: PressIA-<version>-<type>-<date>.apk",
    "Gli APK di debug e release hanno ora un nome esplicito che include il numero di versione, il tipo (debug/release) e la data della build (es.: PressIA-1.0.49-release-20261108.apk). Implementato con l'attività renameApks agganciata ad assemble* in build.gradle.kts."
    ),
    "2026-11-08|01:37|Thème auto sur la lumière, Réglages réorganisés, action Recherche, compte dans les menus" to ChangelogTranslation(
    "Tema auto sulla luce, Impostazioni riorganizzate, azione Cerca, account nei menu",
    "- Modalità automatica: con un sensore di luminosità, il tema segue la luce ambiente rispetto a una soglia regolabile (Impostazioni → Visualizzazione, 1 lux per impostazione predefinita, cursore 0–200 lux con la luminosità attuale mostrata in diretta): a questo valore o meno, scuro; sopra, chiaro. Parte scuro finché il sensore non ha parlato, la prima lettura si applica subito all'avvio, e i cambiamenti successivi aspettano 5 secondi di condizioni stabili in entrambi i sensi — passaggio allo scuro come ritorno al chiaro. Senza sensore, si applica il tema del sistema come prima.\n" +
        "- Impostazioni: due blocchi netti, «Elenchi di articoli» e «In un articolo» — le icone d'azione della schermata articolo passano al secondo.\n" +
        "- Azione «Cerca» ovunque si scelga un'azione (pulsante di scorciatoia, scorrimenti, doppio tocco, swipe); apre la ricerca sul feed dell'articolo, e l'icona Cerca è aggiunta in testa alle icone d'azione predefinite.\n" +
        "- Menu a pressione prolungata di una cartella, di un feed o di un articolo: voce «Cerca» con l'ambito della riga; le voci del menu dell'articolo portano la loro icona (lente, frecce su/giù).\n" +
        "- L'account del feed (o «Locale») compare in testa a questi menu e, nell'articolo, attaccato al nome del feed con « - », stesso font e stesso colore («Mediapart - Feedly») — solo quando convivono più account o feed locali; altrimenti la menzione è nascosta."
    ),
    "2026-11-08|00:24|Images : délai réseau ramené à 10 secondes" to ChangelogTranslation(
    "Immagini: timeout di rete portato a 10 secondi",
    "I download delle immagini aspettavano fino a 30 s (durata totale) prima di rinunciare: una sola immagine morta tratteneva il passaggio e la sincronizzazione. Sia le miniature (`ThumbStore`) sia le immagini del corpo e le favicon (client OkHttp di Coil) sono ora limitate a 10 s in connessione, in lettura e in totale; un'immagine che non risponde è contata come errore e il suo feed è nominato nel messaggio finale."
    ),
    "2026-11-08|00:15|Images en timeout : les flux concernés sont nommés, la synchro reste réussie" to ChangelogTranslation(
    "Immagini in timeout: i feed interessati sono nominati, la sincronizzazione resta riuscita",
    "Un'immagine che non arriva (timeout, 404…) non fa più passare la sincronizzazione per un errore: articoli e resto essendo passati, l'ora dell'ultima sincronizzazione viene aggiornata normalmente, e il messaggio finale nomina i feed a cui manca un'immagine («Immagini non recuperate: FrAndroid, …», quattro nomi poi «e altri N feed»). Il passaggio immagini stesso non è bloccante: un errore imprevisto è segnalato senza interrompere la sincronizzazione."
    ),
    "2026-11-07|23:31|Vue liste : le bouton de raccourci reste à droite sur un article sans image" to ChangelogTranslation(
    "Vista elenco: il pulsante di scorciatoia resta a destra su un articolo senza immagine",
    "Su un articolo senza immagine, la vista elenco spostava il cerchio letto/non letto al posto dell'immagine e toglieva il pulsante di scorciatoia dal bordo destro. Lo spazio vuoto mostra ora la favicon del feed (come le viste scheda e compatta) e il pulsante di scorciatoia mantiene la sua posizione a destra, qualunque sia l'impostazione (letto/non letto, preferiti, condivisione, Instapaper)."
    ),
    "2026-11-07|23:15|Réglages encadrés et note replacée ; la recherche suit la vue des articles" to ChangelogTranslation(
    "Impostazioni incorniciate e nota riposizionata; la ricerca segue la vista degli articoli",
    "- Ogni impostazione è ora in un sottile bordo, con la sua etichetta, la sua opzione e la sua spiegazione: la pagina si legge a colpo d'occhio, senza confondere un interruttore con il paragrafo vicino.\n" +
        "- La nota «Un'unica impostazione di volume…» apriva la metà degli interruttori di sincronizzazione; è risalita sotto il titolo della sua sezione, dove annuncia il volume e la frequenza che si regolano più in basso.\n" +
        "- I risultati della Ricerca seguono la vista scelta nelle Impostazioni (compatta, elenco, scheda, magazine) invece di essere sempre in elenco."
    ),
    "2026-11-07|22:56|Liste d'articles : plus de fermeture sur un article au corps énorme (CursorWindow)" to ChangelogTranslation(
    "Elenco di articoli: niente più chiusura su un articolo dal corpo enorme (CursorWindow)",
    "Android legge i risultati SQLite per finestre di circa 2 MB: un solo articolo il cui HTML superava questa dimensione rendeva illeggibile l'intera query — «Couldn't read row 54, col 0 from CursorWindow» — e l'app si chiudeva mostrando l'elenco. L'HTML è ora limitato a 300 000 caratteri in scrittura (corpo del feed come estrazione Readability), e una migrazione taglia una volta i corpi già salvati, per i telefoni già colpiti."
    ),
    "2026-11-07|22:44|Un flux local déjà abonné est reconnu quelle que soit l'écriture de l'URL" to ChangelogTranslation(
    "Un feed locale già sottoscritto è riconosciuto qualunque sia la scrittura dell'URL",
    "Il confronto avveniva sull'URL esatto: lo stesso indirizzo inserito con «http://» invece di «https://», con o senza «www.», con una barra finale in più o maiuscole diverse, era accettato come nuovo feed — due righe per un solo feed, due download e articoli doppi negli elenchi. La chiave di confronto (feedUrlKey) ignora schema, «www.» iniziale, barre finali e maiuscole: «HTTP://MiniMachines.NET/Feed/» e «https://www.minimachines.net/feed» sono lo stesso feed. Porta, percorso e parametri restano nella chiave (in minuscolo): due feed distinti di uno stesso host restano separati."
    ),
    "2026-11-07|22:27|Ajout d'un flux local dans un dossier fusionné : plus de plantage" to ChangelogTranslation(
    "Aggiunta di un feed locale in una cartella unita: niente più crash",
    "L'aggiunta scriveva la cartella scelta così com'era in subscriptions.categoryId, mentre una cartella unita non ha un identificatore nel database («merged:informatique»): la chiave esterna rifiutava la scrittura e l'app si chiudeva (SQLiteConstraintException). L'aggiunta passa ora dallo spostamento comune (moveFeedsToFolder), che ritrova la cartella reale del feed e la crea in locale se esiste solo presso un account; un identificatore diventato sconosciuto semplicemente non fa più nulla invece di far crashare il database."
    ),
    "2026-11-07|21:34|Accueil : espace sous le dernier flux ; flux local déjà abonné ; synchro locale nommée" to ChangelogTranslation(
    "Home: spazio sotto l'ultimo feed; feed locale già sottoscritto; sincronizzazione locale nominata",
    "- Home: 72 dp di margine in fondo all'elenco, l'ultimo feed non passa più sotto i pulsanti su/giù.\n" +
        "- Aggiunta di un feed locale: un URL già sottoscritto non fa più nulla (né spostamento di cartella, né risincronizzazione) e lo dice (toast in Account, messaggio sotto il campo).\n" +
        "- Sincronizzazione dei feed locali: il banner nomina il feed ricevuto man mano («Ricezione degli articoli… (feed locali 2/3: MiniMachines.net)») e mostra il numero di immagini scaricate, come per gli aggregatori.\n" +
        "- AGENTS.md: percorso del JDK 17 completo (la copia 17.0.20.1 non ha più javac)."
    ),
    "2026-11-07|16:15|Marquer lu : la file montante se vide enfin (réponses texte d'Inoreader)" to ChangelogTranslation(
    "Segna come letto: la coda in salita si svuota finalmente (risposte di testo di Inoreader)",
    "Le due chiamate di Inoreader che rispondono in testo semplice — edit-tag («OK») e il token CSRF — erano dichiarate come String, quindi affidate al convertitore JSON: ogni push di un letto falliva con JsonDecodingException anche se il server aveva applicato la marcatura. La riga restava in coda, riprovata a ogni sincronizzazione senza mai riuscirci, e il letto locale era ripreso dalla sincronizzazione successiva. edit-tag non restituisce più nulla (Unit) e il token CSRF è letto come testo; un errore di push è ora registrato nei log invece di restare muto. Constatato in diretta su una sessione cookie Inoreader."
    ),
    "2026-11-07|00:21|Dossiers et date de synchro perdus à chaque relance (copie automatique)" to ChangelogTranslation(
    "Cartelle e data di sincronizzazione perse a ogni riavvio (copia automatica)",
    "La copia automatica era reimportata a ogni avvio non appena non si avevano né feed locali né preferiti — caso di un account Feedly da solo. Poiché contiene solo le cartelle locali, ogni feed dell'account perdeva la sua cartella (finivano tutti in «Feed senza cartella») e la data dell'ultima sincronizzazione tornava a «Mai sincronizzato»; la sincronizzazione successiva li rimetteva a posto. Non è più reimportata se non quando il database è davvero vuoto (nessuna sottoscrizione, nessun preferito), e il file non contiene più che i feed locali."
    ),
    "2026-11-06|23:46|À propos à jour, journal plus large" to ChangelogTranslation(
    "Informazioni aggiornate, diario più largo",
    "La schermata Informazioni accredita DeepSeek 4.1 Flash e indica Android 8.0 (API 26) come minimo. Il riepilogo «Funzionalità e regole» è stato riletto e completato: sincronizzazione alla frequenza impostata finché l'app è aperta, formattazione e tabelle dell'articolo, video YouTube e iframe non video, swipe che segue l'elenco da cui si viene (Preferiti, Ricerca, Duplicati), regola Feedly dei 31 giorni, backup Google, statistiche, credenziali Inoreader e feed locali in HTTP. Nel diario delle modifiche, il numero di cambiamenti per versione sparisce e la colonna della data si stringe a favore del testo."
    ),
    "2026-11-06|23:31|Compose 1.7.8 et Material3 1.3.2 (plafond du SDK 34)" to ChangelogTranslation(
    "Compose 1.7.8 e Material3 1.3.2 (tetto dell'SDK 34)",
    "Compose passa da 1.7.4 a 1.7.8 (BOM 2025.03.01) e Material3 da 1.3.1 a 1.3.2, le icone Material seguono in 1.7.8 (ultima versione pubblicata). È il massimo compatibile con compileSdk 34: Compose 1.8 richiede l'SDK 35, Compose 1.12 l'SDK 37 e AGP 9.1. Kotlin, AGP, Gradle e targetSdk sono invariati, quindi nessun cambiamento di comportamento atteso."
    ),
    "2026-11-06|22:58|File montante vidée jusqu'au bout, balayage Recherche et Doublons, plafonds" to ChangelogTranslation(
    "Coda in salita svuotata fino in fondo, swipe Ricerca e Duplicati, limiti",
    "La coda delle modifiche in attesa non ha più un limite di pagine: è spinta finché non è vuota (una grande marcatura in blocco non resta più per tre quarti in attesa). Lo swipe di un articolo aperto dalla Ricerca o dai Duplicati segue ora l'elenco della schermata, come i Preferiti. I titoli dei video YouTube sono tenuti in cache limitata (200) invece di accumularsi. Un feed o una pagina la cui dimensione annunciata supera il limite è rifiutato prima ancora di essere scaricato. Il diario delle modifiche non è più costruito che all'apertura della sua pagina."
    ),
    "2026-11-06|22:18|Sauvegarde Google des données locales, balayage des favoris et nettoyages" to ChangelogTranslation(
    "Backup Google dei dati locali, swipe dei preferiti e pulizie",
    "Il backup Google conserva i token degli account ma non più il contenuto degli articoli: il database (HTML) e le miniature sono esclusi, altrimenti i 25 MB di quota facevano saltare l'intero backup. I feed RSS locali, i preferiti PressIA e i letti di questi feed sono ricopiati in un piccolo file (files/sauvegarde-auto.json), riscritto a ogni passaggio in background e dopo ogni sincronizzazione, poi reimportato alla prima apertura dopo un ripristino; le protezioni di sincronizzazione del vecchio database sono azzerate, altrimenti il primo passaggio era giudicato «recente» e saltato. Lo swipe di un articolo aperto dai Preferiti segue ora l'elenco dei preferiti (tornava indietro invece di passare al preferito successivo). Pulizie: due hook JavaScript morti del lettore YouTube, quattro metodi DAO senza chiamanti, tre dipendenze Paging inutilizzate, identificatore impossibile per la cartella vuota (NUL invece di stringa vuota), e readCapped spostato in data/Bytes.kt. Il ripristino di un grosso insieme di preferiti è suddiviso in pacchetti da 500 (limite di variabili SQLite dei vecchi Android)."
    ),
    "2026-11-06|19:37|Texte barré des articles" to ChangelogTranslation(
    "Testo barrato degli articoli",
    "Il testo barrato si mostra come tale: tag <s>, <del> e <strike> dei feed, e stile in linea line-through. I due tratti (sottolineato e barrato) si combinano nella stessa porzione."
    ),
    "2026-11-06|19:25|Soulignement des articles" to ChangelogTranslation(
    "Sottolineatura degli articoli",
    "Il testo sottolineato si mostra come tale: tag <u> e <ins> dei feed, e stile in linea text-decoration: underline. La formattazione non spezza la frase: è una porzione del testo, come il grassetto e il corsivo."
    ),
    "2026-11-06|10:44|Iframe non vidéo, tableaux lisibles et surlignage" to ChangelogTranslation(
    "Iframe non video, tabelle leggibili ed evidenziazione",
    "Un'iframe di un articolo non è più presa per un video: solo YouTube, Vimeo, Dailymotion e Twitch danno un lettore, le altre (mappa di un altro articolo, modulo, commenti) si mostrano come link. Una tabella ha ora una riga di intestazione su sfondo più marcato e righe a sfondo alternato. L'evidenziazione degli articoli (tag <mark>) è resa con il colore del tema."
    ),
    "2026-11-06|08:04|Balises HTML des articles, extraction Next et échec Readability" to ChangelogTranslation(
    "Tag HTML degli articoli, estrazione Next ed errore Readability",
    "L'HTML del feed è reso meglio: titoli (h1 a h6), grassetto, corsivo, elenchi puntati, citazioni e didascalie delle immagini hanno il loro stile. Una tabella andava persa del tutto, ora si mostra in righe e colonne, intestazione compresa. Readability estrae il corpo degli articoli di Next senza mescolarvi i commenti. E quando l'estrazione fallisce, l'articolo resta mostrato nella sua versione del feed RSS con un messaggio che spiega perché (protezione del sito o pagina irraggiungibile) - invece di sostituire il testo con un estratto troncato, e rilasciando il pin Readability."
    ),
    "2026-11-05|09:53|Plafond de taille pour les flux et les pages d'articles" to ChangelogTranslation(
    "Limite di dimensione per i feed e le pagine degli articoli",
    "I corpi dei feed e le pagine degli articoli finivano interi in memoria, senza limite: otto feed interrogati in parallelo, un server che risponde un archivio o un corpo senza fine, e la sincronizzazione moriva in OutOfMemory. Ora si applica lo stesso limite di una miniatura - 5 MB per un feed, 8 MB per una pagina di articolo - e un superamento è un errore di recupero, registrato per il feed locale interessato."
    ),
    "2026-11-05|08:42|Minuterie de synchronisation au premier plan" to ChangelogTranslation(
    "Timer di sincronizzazione in primo piano",
    "Il ritorno in primo piano risincronizzava, ma un'app lasciata aperta sulla stessa schermata non si risincronizzava mai: mancava il timer. Finché lo schermo è visibile, un ciclo dorme fino alla scadenza dell'impostazione «Frequenza di sincronizzazione» poi ripassa dalla stessa porta (opzione, sorgenti e freschezza riverificate), e aspetta la fine del passaggio. Si ferma quando l'app passa in background; frequenza «manuale»: non sincronizza ma resta in ascolto di un cambio di impostazione. Un tentativo fallito non è riprovato ogni minuto."
    ),
    "2026-11-05|08:11|Synchronisation au retour dans l'application" to ChangelogTranslation(
    "Sincronizzazione al ritorno nell'app",
    "La sincronizzazione automatica partiva solo alla creazione dell'attività: un'app lasciata in background e poi riaperta (processo ancora vivo) non si risincronizzava mai, e «Ultima sincronizzazione» poteva datare dalla vigilia nonostante un'impostazione a dieci minuti. Ogni ritorno in primo piano ripassa ora dalla stessa porta — opzione e finestra di freschezza riverificate — e non annulla una sincronizzazione già in corso."
    ),
    "2026-11-05|00:55|Vidéo : un seul lecteur, celui du site ; le retour fonctionne" to ChangelogTranslation(
    "Video: un solo lettore, quello del sito; Indietro funziona",
    "L'impostazione «Video YouTube» sparisce, e con lei il lettore fatto in casa: il video si guarda ora sulla pagina di incorporamento di YouTube, con i suoi comandi (riproduzione, barra di avanzamento, qualità, sottotitoli) — e non si mette più in pausa da solo pochi secondi dopo l'inizio, cosa che faceva la pagina di visione (il suo lettore si crede invisibile). Altro fix: quando il video andava, la pressione su Indietro era consumata prima dell'app — non usciva più dall'articolo, e fermava persino la riproduzione al passaggio. Il tasto è ora restituito all'app, a schermo intero come nell'articolo: prima si chiude lo schermo intero, poi si esce dall'articolo."
    ),
    "2026-11-04|08:58|Statistiques indexées, rafraîchissement allégé" to ChangelogTranslation(
    "Statistiche indicizzate, aggiornamento alleggerito",
    "«Passati a letto senza aprire» cercava, per ogni articolo letto, un evento di lettura: la sottoquery scandiva tutta la tabella degli eventi, una volta per articolo. Le colonne articles.readAt, reading_events.articleId e reading_events.openedAt sono indicizzate (database 6 → 7). E ogni aggiornamento caricava 2000 articoli completi, HTML compreso, per tenerne solo gli identificatori dello swipe: una query di soli identificatori li fornisce."
    ),
    "2026-11-04|08:06|Inoreader, doublons et comptes parallèles : requêtes et verrous" to ChangelogTranslation(
    "Inoreader, duplicati e account paralleli: richieste e lock",
    "«Segna tutto come letto» su Inoreader chiedeva il token CSRF articolo per articolo, cioè due richieste HTTP per articolo: ora è chiesto una volta per il ciclo. «Segna come letti tutti i duplicati» svuotava la coda di sincronizzazione una volta per duplicato; un solo invio in blocco la svuota una volta. Infine, account sincronizzati in parallelo perdevano preferenze (sessioni scadute, totali di riconciliazione): queste tabelle JSON di DataStore si modificano ora sotto lock."
    ),
    "2026-11-04|01:43|Dossier vide : plus aucun article ; articles collants bornés" to ChangelogTranslation(
    "Cartella vuota: nessun articolo; articoli appiccicosi limitati",
    "Una cartella senza feed mostrava tutti gli articoli dell'app: la query prendeva «cartella vuota» per «nessuna cartella». Ora non mostra più nulla, e «segna tutto come letto» non vi segna più tutto l'account (stessa confusione). D'altra parte, gli articoli tenuti visibili dopo la lettura durante la sessione si accumulavano senza limite, ciascuno legato uno per uno nella query: l'elenco è limitato a 400, i più recenti tenuti."
    ),
    "2026-11-04|01:27|Sélection : chercher et traduire ; Feedly garde ses non-lus" to ChangelogTranslation(
    "Selezione: cerca e traduci; Feedly conserva i suoi non letti",
    "Il menu di selezione di un articolo offriva «Copia» e «Seleziona tutto»; aggiunge «Cerca su Internet» e «Traduci», che aprono il browser sul testo selezionato. Compose non consegna la selezione a questo menu: le due azioni la fanno copiare, poi rileggono gli appunti (il testo è quindi copiato al passaggio). Sul fronte impostazioni, un'opzione «Feedly: conserva non letto oltre 31 giorni», attiva per impostazione predefinita, impedisce alle sincronizzazioni di chiudere gli articoli che Feedly segna letti da solo oltre questo termine: il loro stato non letto è conservato."
    ),
    "2026-11-03|00:04|Retour sur un article : c'est bien celui qu'on avait laissé" to ChangelogTranslation(
    "Tornando a un articolo: è davvero quello che avevi lasciato",
    "L'articolo mostrato era un valore unico dell'app, riscritto a ogni apertura: dopo un passaggio dai Preferiti (o dalla Ricerca), tornare sull'articolo aperto prima rendeva quello appena aperto dai Preferiti. Ogni voce di navigazione porta ora il proprio articolo, compreso quello raggiunto con lo swipe orizzontale: il ritorno rende esattamente l'articolo lasciato in quel punto. La correzione precedente vale ancora (ritorno dai Preferiti alla pagina da cui si veniva)."
    ),
    "2026-11-02|23:48|Retour depuis Favoris : l'article ne se rouvre plus" to ChangelogTranslation(
    "Ritorno dai Preferiti: l'articolo non si riapre più",
    "Dai Preferiti, aprire un articolo e tornare all'elenco lasciava l'articolo come «ultima pagina di contenuto»: il ritorno successivo, invece di rendere la pagina da cui si veniva, spingeva verso una destinazione sparita poi la ricreava — l'articolo si riapriva. La destinazione del ritorno è ora letta nello stack di navigazione (la prima pagina di contenuto realmente situata sotto la schermata di servizio), la memoria dell'ultima pagina servendo solo da ripiego. Aprire i Preferiti da un articolo vi riporta sempre, come prima."
    ),
    "2026-11-02|23:14|Liste : le bouton haut remonte d'un trait" to ChangelogTranslation(
    "Elenco: il pulsante su risale d'un fiato",
    "Su un elenco molto lungo, il pulsante «torna in cima» avanzava a tappe: ogni salto rivalutava l'altezza delle righe e rilanciava l'animazione, così la corsa durava decine di secondi e finiva articolo per articolo. La risalita è ora uno scorrimento continuo, alla velocità massima che l'elenco può comporre, limitata nel tempo: bastano poche immagini qualunque sia il numero di articoli, poi l'elenco si posa esattamente in cima. I tre elenchi (articoli, vista magazine, sottoscrizioni) ne beneficiano."
    ),
    "2026-11-02|22:53|Favoris : un article lu depuis la liste ne s'y invite plus" to ChangelogTranslation(
    "Preferiti: un articolo letto dall'elenco non vi si invita più",
    "L'elenco «appiccicoso» tiene visibili gli articoli passati a letti durante la sessione, perché non spariscano sotto il dito. Questa cortesia ignorava l'ambito: l'articolo aperto da «Tutti gli articoli» ricompariva quindi in testa ai Preferiti pur non essendovi stellato. Gli articoli trattenuti non sono più esentati che dal filtro «solo non letti»: il feed mostrato e l'insieme dei preferiti si applicano anche a loro."
    ),
    "2026-11-01|16:31|Liste : l'appui long ne fait plus sauter la vue" to ChangelogTranslation(
    "Elenco: la pressione prolungata non fa più saltare la vista",
    "Il menu a pressione prolungata («segna letti i più recenti / più vecchi») scriveva nel database PRIMA di rendere gli articoli «appiccicosi». Sotto il filtro «solo non letti» (predefinito), l'elenco reattivo li ritirava quindi per il tempo di un'emissione, poi li rimostrava: le righe sparivano e ritornavano, e lo scorrimento saltava di posizione invece di restare sull'articolo guardato. Gli identificatori sono ora aggiunti agli articoli «appiccicosi» prima della scrittura, come per una semplice lettura: restano al loro posto, semplicemente attenuati."
    ),
    "2026-11-01|02:00|Vidéo YouTube : bouton plein écran à deux icônes" to ChangelogTranslation(
    "Video YouTube: pulsante a schermo intero a due icone",
    "Il pulsante a schermo intero della barra del lettore non si distingueva da un angolo dell'immagine: un quadrato vuoto, appena più chiaro a schermo intero, e i comandi del sito (CC, ruota, ⤢, avanzamento) si mostravano sopra i nostri nello stesso angolo una volta che il video era abbastanza grande — da cui tocchi che riducevano il video invece di metterlo in pausa, e altri che lo ristabilivano. Il pulsante porta ora le due icone dell'app (ingrandisci / riduci) e diventa rosso a schermo intero, i comandi di YouTube sono nascosti, e il mini-lettore del sito non si installa più. Di passaggio, riproduzione e stop passano dall'API del lettore YouTube (come i suoi pulsanti): non provocano più un ricaricamento del video, e l'icona riproduci/pausa segue lo stato reale del lettore."
    ),
    "2026-10-31|10:42|Vidéo YouTube : interface au choix, plein écran natif" to ChangelogTranslation(
    "Video YouTube: interfaccia a scelta, schermo intero nativo",
    "Un'impostazione «Video YouTube» sceglie la presentazione del lettore: «Controlli PressIA» (predefinito) tiene la pagina di visione, dove YouTube offre un lettore senza comandi e dove l'immagine è composta in modo affidabile — l'app posa i suoi (riproduci/pausa, ±10 s, barra, audio, velocità, loop); «Interfaccia YouTube» carica la pagina di incorporamento con un User-Agent da browser, e YouTube mostra allora i propri controlli, che sono veri pulsanti. Lo schermo intero è ora quello dell'app: la vista è spostata su tutta la finestra, in orizzontale, senza ricaricare la pagina — quindi senza rilanciare il video —, e ✕ (o Indietro) la rimette a posto. In modalità PressIA, una protezione impedisce a YouTube di annullare la riproduzione al ritorno dallo schermo intero: ignorava ogni ripresa, il video restava bloccato in pausa."
    ),
    "2026-10-31|04:17|Article : liens dans le texte, texte sélectionnable" to ChangelogTranslation(
    "Articolo: link nel testo, testo selezionabile",
    "Un link del corpo dell'articolo andava a capo: formava un blocco a parte in mezzo a una frase. Un contenitore (p, li, titolo, citazione) è ora composto d'un sol pezzo, i suoi link essendo solo porzioni cliccabili — colore dominante, sottolineate — il cui tocco apre il browser. Solo un link fuori da ogni paragrafo resta un blocco a parte. Di passaggio, il testo in linea (grassetto, corsivo, span) non va più perso: non era né testo, né link, né media, e spariva dal paragrafo. Il testo dell'articolo è inoltre selezionabile (pressione prolungata): maniglie e «Copia / Seleziona tutto», senza disturbare lo swipe da un articolo all'altro."
    ),
    "2026-10-27|20:50|Vidéo YouTube : des contrôles qui répondent" to ChangelogTranslation(
    "Video YouTube: controlli che rispondono",
    "I controlli del lettore mobile YouTube sono dipinti su un canvas: pausa, impostazioni e barra di avanzamento restavano senza effetto, qualunque fosse il punto toccato. Il lettore riceve ora i propri controlli, come elementi reali della pagina: un tocco sull'immagine mette in pausa o riprende, un doppio tocco a sinistra/destra arretra o avanza di 10 s, e una barra in basso dà riproduci/pausa, tempo trascorso e durata, avanzamento (tocco e trascinamento), audio e impostazioni. Il menu delle impostazioni propone la velocità di riproduzione (da 0,5× a 2×) e la riproduzione in loop. L'audio resta attivo anche quando il lettore lo taglia da solo, salvo se lo si taglia dalla barra."
    ),
    "2026-10-27|19:56|Vidéo YouTube : la barre d'avancée avance vraiment" to ChangelogTranslation(
    "Video YouTube: la barra di avanzamento avanza davvero",
    "Sul lettore mobile, la barra di avanzamento è dipinta su un canvas: nessun tocco né trascinamento produceva una ricerca (al massimo l'immagine del tempo mirato, poi la riproduzione riprendeva dal tempo precedente), e il documento non contiene alcun elemento di barra da rendere cliccabile. Una barra propria del lettore è quindi iniettata nella pagina: riceve i gesti direttamente (e non il browser, che annullava il gesto con un `pointercancel` già dopo qualche pixel di corsa) e sposta `video.currentTime`. Il blocco video non è più dipinto in nero prima di avere la sua dimensione — niente più fotogramma nero su tutto lo schermo al tocco — e un dito posato su un lettore non è più preso per uno swipe di articolo."
    ),
    "2026-10-27|12:45|Démarrage : le filtre « non-lus seuls » ne peut plus planter" to ChangelogTranslation(
    "Avvio: il filtro «solo non letti» non può più andare in crash",
    "L'impostazione del filtro era letta nel costruttore del ViewModel: quando DataStore risponde senza sospendere (preferenze già in memoria), l'assegnazione cadeva durante la costruzione, prima che lo stato Compose esistesse — NullPointerException all'avvio. La proprietà è dichiarata prima del blocco di inizializzazione, e la lettura d'avvio è ora pianificata su `Dispatchers.Main` senza `.immediate`: si esegue dopo il costruttore, qualunque sia l'ordine delle dichiarazioni. `loaded`, assegnato dal primo riempimento, è risalito allo stesso modo."
    ),
    "2026-10-27|08:39|Vidéo : plus de lecture à l'ouverture de l'article" to ChangelogTranslation(
    "Video: niente più riproduzione all'apertura dell'articolo",
    "Il lettore YouTube integrato partiva da solo: la pagina di visione si avvia da sé una volta caricata, e la WebView era creata già alla visualizzazione dell'articolo — l'audio partiva prima di ogni gesto. Niente è ora caricato senza tocco: il blocco mostra la copertina del video, ed è il tocco ad aprire il lettore. Il timeout di soccorso (20 s) non decorre più che da questo tocco, altrimenti avrebbe dichiarato l'errore mentre la copertina era ancora mostrata. Copertina e pulsante sono ora un solo componente, condiviso dal lettore YouTube, dal video `<video>` e dal ripiego «apri su YouTube»."
    ),
    "2026-10-26|00:55|YouTube : l'image revient ; lecteur natif corrigé" to ChangelogTranslation(
    "YouTube: l'immagine ritorna; lettore nativo corretto",
    "Il lettore YouTube integrato mostrava l'audio senza l'immagine: la pagina di incorporamento (`youtube.com/embed/…`) alimenta bene il decodificatore video, ma nessuna immagine arriva allo schermo — mentre la pagina di visione (`m.youtube.com/watch`), documento di primo livello, rende il video normalmente nella stessa WebView. È anche ciò che fa il tocco sul titolo dell'incorporamento, ed è ciò che funzionava. Il lettore carica quindi la pagina di visione, vestita di un foglio di stile iniettato che nasconde l'intestazione e i contenuti accessori e fissa il lettore in alto: il blocco 16/9 non mostra che il video. La lettura dell'errore nella pagina, che faceva passare alla copertina, sparisce (si attivava a torto e apriva l'app YouTube). Infine, il lettore `<video>` nativo partiva prima della sua preparazione — quindi mai: lancia la riproduzione in `onPrepared`, e non è più creato fuori dalla finestra."
    ),
    "2026-10-26|00:32|Article : barre de défilement ; journal : barre plus fine" to ChangelogTranslation(
    "Articolo: barra di scorrimento; diario: barra più sottile",
    "La schermata articolo disegna finalmente una barra di scorrimento sul bordo destro: un cursore la cui lunghezza è la parte visibile dell'articolo e la posizione l'avanzamento (calcolati nella fase di disegno, uno scorrimento non ricompone nulla). Larghezza 3 dp, nel margine di 16 dp del testo; lunghezza minima 36 dp per restare visibile su un articolo molto lungo; nulla è disegnato quando il testo sta nello schermo, né durante uno swipe (l'icona del gesto occupa quel bordo). Quella del diario passa da 6 dp a 3 dp, per lo stesso riferimento discreto."
    ),
    "2026-10-26|00:16|Démarrage : plus de plantage du filtre « non-lus seuls »" to ChangelogTranslation(
    "Avvio: niente più crash con il filtro «non letti»",
    "Il ViewModel assegnava il filtro letto/non letto prima che il suo stato Compose fosse creato: quando le preferenze erano già in memoria (processo risvegliato dalla sincronizzazione, attività ricreata), l'assegnazione avveniva durante la costruzione e l'applicazione andava in crash (NullPointerException). Ora la proprietà è dichiarata prima del blocco di inizializzazione, con la regola in commento."
    ),
    "2026-10-25|23:52|Feedly : les vieux non-lus ne sont plus refermés par la synchro" to ChangelogTranslation(
    "Feedly: i vecchi non letti non vengono più richiusi dalla sincronizzazione",
    "Feedly segna automaticamente come letto tutti gli articoli non letti più vecchi di 31 giorni. Lo stato letto/non letto del servizio non viene quindi più applicato oltre questo limite: un articolo già conosciuto mantiene il suo stato locale (letto o non letto) e la riconciliazione non chiude più i non letti più vecchi della finestra. Un articolo che arriva per la prima volta mantiene lo stato annunciato dal server."
    ),
    "2026-10-25|22:41|Version : un incrément par évolution, pas par compilation" to ChangelogTranslation(
    "Versione: un incremento per evoluzione, non per compilazione",
    "Il numero di versione non avanza più a ogni compilazione: finché l'evoluzione in corso non è committata, mantiene il numero ricevuto alla prima build. Correggere e ricompilare dieci volte non fa più avanzare di dieci correzioni; il commit successivo apre la versione seguente."
    ),
    "2026-10-25|01:50|Session expirée : raccourci « Reconnecter » dans le bandeau" to ChangelogTranslation(
    "Sessione scaduta: scorciatoia «Riconnetti» nel banner",
    "Il messaggio di sessione scaduta ha un pulsante «Riconnetti» che apre direttamente la pagina di accesso del servizio dell'account interessato (Feedly, Inoreader), senza passare da Account; Instapaper e un identificatore sconosciuto rimandano ad Account. Il banner resta visibile 12 s invece di 4 s per dare il tempo di toccare la scorciatoia."
    ),
    "2026-10-25|01:50|Reconnexion d'un compte récent : synchro normale" to ChangelogTranslation(
    "Riconnessione di un account recente: sincronizzazione normale",
    "Una riconnessione (stesso account, nuovo token) con l'ultima sincronizzazione riuscita da meno di un mese avvia la sincronizzazione normale invece della prima sincronizzazione dello storico: lo storico è già nel database. Un account sconosciuto, o rimasto più di un mese senza sincronizzazioni, riparte con la passata completa."
    ),
    "2026-10-25|01:50|À propos : fonctionnalités et règles à jour" to ChangelogTranslation(
    "Informazioni: funzionalità e regole aggiornate",
    "Account Inoreader, riconnessione senza storico, scorciatoia per la sessione scaduta, ricerca locale (titolo per impostazione predefinita, opzione testo, limite a 200 risultati, marcatura annullabile), duplicati su tutti i non letti, origine dei preferiti conservata e nuova voce «Versione e registro delle modifiche»."
    ),
    "2026-10-25|01:41|Journal des modifications : barre de défilement" to ChangelogTranslation(
    "Registro delle modifiche: barra di scorrimento",
    "Il registro mostra una barra di scorrimento sul bordo destro dell'elenco: la lunghezza del cursore indica la parte visibile delle 200 e più modifiche. Compare solo se l'elenco supera lo schermo."
    ),
    "2026-10-25|01:34|Journal des modifications : heure et minute sous chaque date" to ChangelogTranslation(
    "Registro delle modifiche: ora e minuto sotto ogni data",
    "Ogni modifica del registro mostra ora anche l'ora del commit (`HH:mm`) sotto la sua data, il che distingue due modifiche dello stesso giorno. Lo storico è stato rigenerato con questi orari."
    ),
    "2026-10-25|01:29|Journal des modifications" to ChangelogTranslation(
    "Registro delle modifiche",
    "Pagina accessibile toccando il numero di versione e la data della build (menu laterale, Informazioni). Il numero di versione avanza automaticamente a ogni modifica dell'applicazione: non serve più pensarci."
    ),
    "2026-10-25|00:43|Choix de portee unifie et source des favoris conservee" to ChangelogTranslation(
    "Scelta dell'ambito unificata e origine dei preferiti conservata",
    "- Ricerca: «segna tutti come letti» diventa un'icona (DoneAll, poi Undo per annullare)\n" +
        "- Ricerca e Preferiti: elenchi dell'ambito nell'ordine della Home, con icona di cartella e favicon del feed\n" +
        "- Preferiti: la scelta del feed scorre (altezza limitata prima dello scorrimento)\n" +
        "- articles.feedTitle (migrazione da 5 a 6): l'origine è fissata con l'articolo, i preferiti di un feed eliminato conservano la loro provenienza"
    ),
    "2026-10-25|00:08|Ecran Recherche : etat conserve, titre par defaut, marquage annulable" to ChangelogTranslation(
    "Schermata Ricerca: stato conservato, titolo per impostazione predefinita, marcatura annullabile",
    "- Lo stato della ricerca (richiesta, ambito, opzione testo, risultati) si sposta in\n" +
        "  PressVM: aprire un articolo o passare da un'altra pagina e tornare\n" +
        "  ritrova l'elenco e la sua posizione. Sparisce solo alla chiusura\n" +
        "  dell'applicazione.\n" +
        "- Ricerca sul titolo per impostazione predefinita (autore compreso), interruttore «Includi il\n" +
        "  testo» per aggiungere riassunto e contenuto: il testo integrale sistematico\n" +
        "  riportava molti risultati fuori tema. Cambiare ambito o opzione\n" +
        "  cancella i risultati, che non corrisponderebbero più all'etichetta mostrata.\n" +
        "- Pagina aperta senza richiesta: campo attivo e tastiera aperta (FocusRequester).\n" +
        "  Campo spostato in alto, pulsante e interruttore sulla stessa riga, area dei risultati\n" +
        "  allargata di conseguenza.\n" +
        "- Nuova ricerca: l'elenco viene ricostruito (searchEpoch) e riparte\n" +
        "  dall'alto, senza perdere la posizione durante una semplice rilettura.\n" +
        "- Pulsante «Segna tutti come letti» sui risultati, con annullamento\n" +
        "  («Annulla - N articoli segnati come letti»); marcatura e annullamento rileggono la\n" +
        "  ricerca perché i cerchi letto/non letto seguano, anche per un tap isolato."
    ),
    "2026-10-24|23:42|Recherche limitee a la base locale, doublons sur tous les non lus" to ChangelogTranslation(
    "Ricerca limitata al database locale, duplicati su tutti i non letti",
    "- Ricerca: nessuna chiamata all'account, viene interrogato solo il database locale\n" +
        "  (gli articoli che il lettore può aprire). La ricerca dell'account, essendo\n" +
        "  parziale, nascondeva risultati e la cifra mostrata non era\n" +
        "  quella della libreria. La schermata segnala il limite di visualizzazione (200) invece\n" +
        "  di lasciar credere che l'elenco finisca lì.\n" +
        "- Duplicati: la richiesta copre tutti i non letti, senza LIMIT (un tetto ordinato\n" +
        "  per data rendeva invisibili i duplicati vecchi e la schermata annunciava\n" +
        "  «nessun duplicato»). Il raggruppamento passa da una funzione pura testata\n" +
        "  (groupDuplicates) e la schermata diventa una LazyColumn per reggere il carico.\n" +
        "- Test: gruppi di duplicati ordinati, più recente in testa, hash vuoto ignorato."
    ),
    "2026-10-24|08:51|Recherche, doublons, Instapaper : corrections d'audit (2.5, 2.9, 2.10)" to ChangelogTranslation(
    "Ricerca, duplicati, Instapaper: correzioni di audit (2.5, 2.9, 2.10)",
    "- Ricerca: viene interrogato prima il database locale; la ricerca dell'account,\n" +
        "  parziale (Feedly restituisce solo alcune voci), nascondeva i risultati\n" +
        "  già nel database (3 invece di 200). Il pannello dell'ambito ha altezza limitata\n" +
        "  e scorre, e l'elenco dei risultati occupa lo spazio rimanente: il pulsante\n" +
        "  «Cerca» e i risultati non escono più dallo schermo.\n" +
        "- Duplicati: «Segna tutti come letti tranne il più recente» propone ora un\n" +
        "  annullamento (pastiglia, più un pulsante sulla schermata che resta raggiungibile\n" +
        "  una volta cancellata la pastiglia) e l'annullamento rialimenta l'elenco dei gruppi.\n" +
        "- Instapaper: uno spostamento in cartella o un'applicazione di tag rifiutati dal\n" +
        "  servizio vengono annunciati, invece di un «Inviato a Instapaper» ingannevole."
    ),
    "2026-10-23|23:58|Article : lecteur video integre (balise video) et liens cliquables" to ChangelogTranslation(
    "Articolo: lettore video integrato (tag video) e link cliccabili",
    ""
    ),
    "2026-10-23|23:22|Inoreader session : logs de diagnostic pour le fallback JS" to ChangelogTranslation(
    "Sessione Inoreader: log di diagnostica per il fallback JS",
    "Aggiunge log dettagliati a ogni fase del flusso di verifica della sessione:\n" +
        "- tryConnect: numero di candidati, stato busy/done, presenza di webView/jsInterface\n" +
        "- verifyWebSession: stato di appId/appKey/webView/jsInterface prima del fallback JS\n" +
        "- checkSessionViaJs: inizio della chiamata, risposta del callback, contenuto del risultato\n" +
        "- Pulsante «Sono connesso»: log al clic\n" +
        "\n" +
        "Questo permette di diagnosticare con precisione perché la sessione non viene rilevata."
    ),
    "2026-10-23|23:04|Corrige l'import AndroidView et restaure la WebView Inoreader" to ChangelogTranslation(
    "Corregge l'import di AndroidView e ripristina la WebView di Inoreader",
    "- ArticleScreen.kt: l'import di AndroidView usava il pacchetto sbagliato\n" +
        "  (androidx.compose.ui.platform invece di androidx.compose.ui.viewinterop).\n" +
        "  Questo bloccava tutta la compilazione del modulo.\n" +
        "- InoreaderSignInScreen.kt: la WebView usa ora fillMaxHeight(0.6f)\n" +
        "  invece di weight(1f) per garantirne la visualizzazione nella Column genitore.\n" +
        "  Aggiunto il pulsante «Sono connesso a Inoreader» per avviare la\n" +
        "  verifica dopo l'accesso dell'utente."
    ),
    "2026-10-23|09:09|Inoreader session : vérification via JavaScript dans la WebView" to ChangelogTranslation(
    "Sessione Inoreader: verifica via JavaScript nella WebView",
    "Aggiunge un fallback JavaScript quando i cookie nativi (CookieManager)\n" +
        "non permettono di autenticare l'API Reader da OkHttp:\n" +
        "\n" +
        "- InoreaderJsInterface: interfaccia JavaScript esposta alla WebView per\n" +
        "  ricevere il risultato del fetch\n" +
        "- checkSessionViaJs: inietta uno script che chiama\n" +
        "  simple_api/?AppId=...&AppKey=...&get_user_info con credentials:\n" +
        "  'same-origin' dal contesto della pagina web, riproducendo\n" +
        "  esattamente il comportamento dell'estensione Inoreader (cookie di\n" +
        "  sessione inviati automaticamente dal browser, HttpOnly compresi)\n" +
        "- Timeout di 10 s sulla chiamata JS per non bloccare l'interfaccia\n" +
        "\n" +
        "Il cookie di sessione (ssid) viene usato come token se il JS riesce.\n" +
        "Nota: questo token può non funzionare da OkHttp per le chiamate\n" +
        "API successive — il percorso OAuth resta consigliato."
    ),
    "2026-10-23|08:40|Contenu HTML article : liens cliquables vers le navigateur externe" to ChangelogTranslation(
    "Contenuto HTML dell'articolo: link cliccabili verso il browser esterno",
    ""
    ),
    "2026-10-23|08:33|Vue magazine : icone du balayage dans la bande decouverte ; Doublons : bouton desactive avec spinner" to ChangelogTranslation(
    "Vista magazine: icona dello swipe nella fascia di scoperta; Duplicati: pulsante disattivato con spinner",
    "In magazine la stella dello swipe si posiziona a destra, sulla riga di meta (era disegnata dal lato del cerchio, quindi nascosta sotto la riga spostata: il gesto non mostrava nulla). Il pulsante Duplicati si disattiva e mostra uno spinner durante l'analisi."
    ),
    "2026-10-23|00:34|Inoreader session : un hôte à la fois pour le cookie" to ChangelogTranslation(
    "Sessione Inoreader: un host alla volta per il cookie",
    "Il cookie di sessione viene ora inviato per host (prima www.inoreader.com)\n" +
        "invece di essere concatenato su 8 host, il che corrisponde al\n" +
        "comportamento del browser (credentials: same-origin)."
    ),
    "2026-10-23|00:22|Inoreader session : mécanisme d'authentification corrigé (selon l'extension)" to ChangelogTranslation(
    "Sessione Inoreader: meccanismo di autenticazione corretto (secondo l'estensione)",
    "L'estensione Inoreader (v6.0.12) NON usa l'intestazione\n" +
        "Authorization: GoogleLogin auth= con reader/api/0/user-info. Passa\n" +
        "AppId e AppKey come parametri di query nell'URL (?AppId=...&AppKey=...),\n" +
        "usa l'endpoint simple_api/ (?get_user_info) e si autentica tramite il\n" +
        "cookie di sessione (credentials: same-origin).\n" +
        "\n" +
        "- CloudApis.kt: nuovo metodo userInfoSimple con AppId/AppKey in\n" +
        "  @Query e intestazione Cookie, endpoint simple_api/\n" +
        "- Providers.kt: verifyWebSession usa il cookie completo + simple_api/\n" +
        "  invece dei token singoli + reader/api/0/ + GoogleLogin auth=\n" +
        "- InoreaderSignInScreen.kt: sessionCandidates() restituisce il cookie\n" +
        "  completo come primo elemento (intestazione Cookie), poi i token estratti\n" +
        "\n" +
        "Il percorso «sessione WebView» dovrebbe ora funzionare quando\n" +
        "l'utente è connesso su inoreader.com nella WebView."
    ),
    "2026-10-22|23:53|Inoreader session : diagnostics élargis, capture document.cookie" to ChangelogTranslation(
    "Sessione Inoreader: diagnostica ampliata, cattura di document.cookie",
    "Il cookie di sessione di Inoreader viene ora catturato correttamente (8 host, tra cui\n" +
        "ssid/bsid/al), ma nessuno è un token valido per l'API Reader (tutti 401).\n" +
        "\n" +
        "- INOREADER_SESSION_COOKIES: aggiunge SSID e BSID ai nomi riconosciuti\n" +
        "- Lettura di document.cookie via JavaScript come fonte complementare\n" +
        "  (CookieManager può perdere i cookie HttpOnly, e viceversa)\n" +
        "- Log dettagliati per host per identificare quale cookie è presente\n" +
        "- WebSession «null» registra il numero di candidati e lo stato di AppAuth\n" +
        "\n" +
        "Il blocco resta: il cookie di sessione web di Inoreader (ssid/bsid/al)\n" +
        "non è accettato come token GoogleLogin auth dall'API user-info. Bisogna\n" +
        "trovare il giusto meccanismo di scambio cookie→token, oppure usare\n" +
        "l'inserimento manuale del token (già disponibile nella schermata)."
    ),
    "2026-10-22|23:22|Inoreader session : diagnostiquer et élargir la capture du cookie" to ChangelogTranslation(
    "Sessione Inoreader: diagnosticare e ampliare la cattura del cookie",
    "Il cookie di sessione di Inoreader non veniva sempre catturato:\n" +
        "\n" +
        "- INOREADER_COOKIE_HOSTS copriva solo 2 varianti (https, senza slash);\n" +
        "  mancavano http, www/apex e le forme con o senza slash finale a seconda\n" +
        "  del dominio esatto su cui Inoreader imposta il cookie.\n" +
        "- Nessuna diagnostica veniva emessa quando il cookie era introvabile: l'utente\n" +
        "  vedeva un messaggio generico «Sessione Inoreader non valida» senza sapere se\n" +
        "  il problema fosse il cookie mancante, l'App ID/Key assente o l'API.\n" +
        "- Providers.kt: un token (t) era nominato male nel log di verifyWebSession.\n" +
        "\n" +
        "Dei log (PressIA) aiutano ora a capire dove si inceppa:\n" +
        "  * Inoreader cookie: aucun cookie trouve sur les N hotes\n" +
        "  * Inoreader verifyWebSession SID... : 401/403/reseau...\n" +
        "  * Inoreader verifyWebSession: null - N candidat(s) - AppAuth=OK/MANQUANT"
    ),
    "2026-10-22|22:17|Vignettes : ne plus perdre l'image connue ; flux local : titre de la chaine au lieu de l'URL" to ChangelogTranslation(
    "Miniature: non perdere più l'immagine già nota; feed locale: titolo del canale invece dell'URL",
    ""
    ),
    "2026-10-22|22:01|OAuth : retour traite aussi sur une activite deja vivante (onNewIntent)" to ChangelogTranslation(
    "OAuth: ritorno gestito anche su un'attività già viva (onNewIntent)",
    "Il link pressia://oauth ricevuto da onNewIntent alimenta ora lo stato elevato che lo consuma, come al primo avvio. Informazioni: la giustificazione non esiste più nelle impostazioni."
    ),
    "2026-10-22|00:57|Inoreader : renouvellement automatique du jeton OAuth" to ChangelogTranslation(
    "Inoreader: rinnovo automatico del token OAuth",
    "Il token di accesso OAuth scade in fretta (nell'ordine dell'ora su Inoreader) e\n" +
        "PressIA ne conservava SOLO quello: il `refresh_token` fornito allo scambio del codice veniva\n" +
        "buttato, `Prefs.REFRESH` non veniva mai alimentato e nessuna chiamata\n" +
        "`grant_type=refresh_token` esisteva. L'account moriva quindi alla scadenza —\n" +
        "bisognava rifare tutta la procedura di accesso.\n" +
        "\n" +
        "- `OAuth.inoreaderTokens` recupera ENTRAMBI i token (accesso + rinnovo);\n" +
        "  `OAuth.inoreaderRefresh` ne chiede uno nuovo. Una risposta senza\n" +
        "  `refresh_token` conserva il vecchio (resta valido).\n" +
        "- Il token di rinnovo accompagna l'account nel registro\n" +
        "  (`CloudAccount.refreshToken`, serializzato con l'account — quindi coperto da\n" +
        "  `SECRET_PREFS`, mai esportato senza consenso esplicito).\n" +
        "- `InoreaderProvider.call` avvolge ogni chiamata API: su 401 rinnova\n" +
        "  UNA sola volta e ripete la chiamata. Un `CancellationException` non viene mai\n" +
        "  confuso con un token da rinnovare.\n" +
        "- `PressRepository.renewInoreaderToken` fa il rinnovo — è il\n" +
        "  solo a sapere dove leggere e riscrivere il token di rinnovo — e conserva\n" +
        "  l'identità dell'account: le sue cartelle, le sue sottoscrizioni e i suoi articoli\n" +
        "  seguono.\n" +
        "\n" +
        "Il percorso OAuth diventa così il più duraturo dei due (niente più riconnessione\n" +
        "mensile), e il percorso per sessione (cookie della WebView) resta disponibile\n" +
        "per chi non ha un'applicazione registrata."
    ),
    "2026-10-22|00:47|Comptes : bouton « Identifiants Inoreader » plus discret" to ChangelogTranslation(
    "Account: pulsante «Identificativi Inoreader» più discreto",
    "Il pulsante di accesso alla finestra degli identificativi non è un'azione di\n" +
        "connessione: è una consultazione tecnica. Passa quindi a `TextButton`\n" +
        "invece del `OutlinedButton` delle connessioni agli aggregatori — niente bordo,\n" +
        "icona di 15 dp, etichetta in `bodySmall` e con colore attenuato, allineato a\n" +
        "sinistra. La differenza si vede a colpo d'occhio.\n" +
        "\n" +
        "Il paragrafo di aiuto sotto il pulsante sparisce: la finestra spiega\n" +
        "da sé cosa sono i tre valori."
    ),
    "2026-10-22|00:29|Comptes : bouton « Identifiants Inoreader » (affichage et remplacement)" to ChangelogTranslation(
    "Account: pulsante «Identificativi Inoreader» (visualizzazione e sostituzione)",
    "Nella schermata Account, sezione Inoreader: un pulsante apre una finestra che mostra\n" +
        "gli identificativi usati dall'applicazione e permette di sostituirli.\n" +
        "\n" +
        "- App ID e App Key: l'«autenticazione applicativa» di Inoreader, richiesta su\n" +
        "  ogni chiamata. Un identificativo uguale al valore predefinito viene memorizzato VUOTO: il\n" +
        "  valore predefinito resta così vivo.\n" +
        "- AUTH: l'intestazione `Authorization: GoogleLogin auth=...` dell'account connesso, con\n" +
        "  l'intestazione completa ripetuta sotto il campo (è quella che conta, il campo\n" +
        "  portando solo il token nudo). I valori segreti sono mascherati per impostazione predefinita\n" +
        "  (pulsante occhio): un'occhiata allo schermo di un altro non deve bastare a\n" +
        "  leggere un token.\n" +
        "\n" +
        "`PressRepository.replaceAccountToken` sostituisce il token SUL POSTO: l'account\n" +
        "mantiene il suo `id`, quindi le sue cartelle, le sue sottoscrizioni e i suoi articoli. Il nuovo\n" +
        "token viene verificato presso il servizio prima di essere scritto — rifiutato se non è\n" +
        "accettato, e rifiutato anche se appartiene a un ALTRO utente (un token valido\n" +
        "ma estraneo non deve impadronirsi dei dati dell'account)."
    ),
    "2026-10-22|00:20|Inoreader : identifiants d'application par defaut (ceux de l'extension)" to ChangelogTranslation(
    "Inoreader: identificativi applicativi predefiniti (quelli dell'estensione)",
    "L'API Inoreader richiede una doppia autenticazione: l'«autenticazione\n" +
        "applicativa» (AppId / AppKey) su OGNI chiamata, accanto all'autenticazione\n" +
        "utente. Le intestazioni erano assenti -> 403 su tutte le chiamate\n" +
        "Inoreader.\n" +
        "\n" +
        "Per impostazione predefinita si riprendono quelli dell'estensione ufficiale del browser\n" +
        "(Inoreader Browser Extension, «Innologica»):\n" +
        "  APP_ID  = 1000001524\n" +
        "  APP_KEY = uxILTlPQilTphfcf4xwBEspL_0EDaUZL\n" +
        "Pubblici per costruzione (l'estensione è JavaScript lato client) e\n" +
        "identici in tutti i suoi bundle (background, popup, subscribe, toast).\n" +
        "Servono all'«autenticazione applicativa», non all'OAuth.\n" +
        "\n" +
        "`local.properties` o l'ambiente li sostituiscono: un'applicazione\n" +
        "dichiarata dallo sviluppatore resta prioritaria.\n" +
        "\n" +
        "Conseguenza sulla schermata Account: il blocco OAuth Inoreader parte ora\n" +
        "con campi VUOTI. L'identificativo predefinito non ha il nostro URL di\n" +
        "reindirizzamento (`pressia://oauth/inoreader`) dichiarato — Inoreader rifiuterebbe il\n" +
        "ritorno. Il percorso «per sessione» (cookie della WebView), invece, non ha bisogno\n" +
        "di alcuna applicazione registrata.\n" +
        "\n" +
        "Le intestazioni restano omesse quando gli identificativi mancano: inutile\n" +
        "inviare un'intestazione vuota, il rifiuto sarebbe lo stesso."
    ),
    "2026-10-22|00:14|Inoreader : connexion par session (cookie de la WebView) + en-tetes AppId/AppKey" to ChangelogTranslation(
    "Inoreader: accesso per sessione (cookie della WebView) + intestazioni AppId/AppKey",
    "Meccanismo dell'estensione ufficiale Inoreader per browser, trasposto in\n" +
        "applicazione nativa: la pagina www.inoreader.com si apre in una WebView,\n" +
        "l'utente vi si connette e il cookie di sessione viene recuperato dalla cassetta\n" +
        "nativa (CookieManager). Il cookie porta l'identificativo di sessione (SID,\n" +
        "protocollo ClientLogin), che l'API Reader accetta nell'intestazione\n" +
        "`Authorization: GoogleLogin auth=...` — lo stesso schema del token OAuth,\n" +
        "quindi niente da distinguere lato provider.\n" +
        "\n" +
        "- `InoreaderSession.kt` (puro, testato): estrazione dei valori candidati dal\n" +
        "  cookie, SID/LSID per primi (Inoreader conta le richieste sulla quota).\n" +
        "- `InoreaderSignInScreen.kt`: WebView + cattura del cookie, come\n" +
        "  `FeedlySignInScreen`. La validazione avviene con una VERA chiamata API\n" +
        "  (`user-info`), mai su una semplice somiglianza.\n" +
        "- `FeedProvider.verifyWebSession` + `WebSession`: contratto di verifica\n" +
        "  di una sessione web (predefinito: non supportato).\n" +
        "- `AppId` / `AppKey`: l'API Inoreader li richiede a ogni chiamata (403\n" +
        "  altrimenti). Erano assenti — pubblicati in `InoreaderAppAuth` e iniettati\n" +
        "  come intestazione dall'intercettore del client Retrofit. Intestazioni omesse quando\n" +
        "  mancano gli identificativi (il rifiuto sarebbe lo stesso).\n" +
        "- L'accesso OAuth Inoreader resta disponibile (Account -> «Accesso\n" +
        "  OAuth Inoreader»): i due percorsi coesistono.\n" +
        "\n" +
        "Il «connessione bloccata?» si attiva solo se il modulo di accesso\n" +
        "è sparito senza cookie leggibile — altrimenti si tratterebbe di un semplice utente\n" +
        "che sta inserendo le sue credenziali.\n" +
        "\n" +
        "Contiene anche i lavori in corso del repository (politica di rete, navigazione\n" +
        "gerarchica, CSRF OAuth, preferenze, resa degli elenchi)."
    ),
    "2026-10-20|23:34|Sauvegarde : exclut la date de dernière synchro de l'export et de l'import" to ChangelogTranslation(
    "Backup: esclude la data dell'ultima sincronizzazione da esportazione e importazione",
    "LAST_SYNC_AT è una protezione di freschezza propria del dispositivo: ripristinare un\n" +
        "backup vecchio vi importava la data del dispositivo d'origine, il che faceva\n" +
        "saltare o riavviare una sincronizzazione senza rapporto. La chiave si unisce a\n" +
        "NON_EXPORTED_PREFS (filtrato sia in esportazione sia in importazione) ed esce da ENTRIES, come\n" +
        "gli altri stati locali (preferiti ripristinati, cache dei favicon).\n" +
        "\n" +
        "Test: last_sync_at assente da ENTRIES e presente in NON_EXPORTED_PREFS; esportazione\n" +
        "reale verificata sull'emulatore (il JSON prodotto non contiene più la chiave)."
    ),
    "2026-10-20|08:36|Page d'accueil prise en compte immédiatement ; le retour mène à l'accueil configuré" to ChangelogTranslation(
    "Pagina iniziale applicata subito; il ritorno porta alla home configurata",
    "- homeRoute segue l'impostazione in tempo reale: il ritorno risale verso la home configurata e\n" +
        "  chiude l'applicazione solo una volta arrivato lì (Impostazioni → ultima pagina di contenuto → nuova\n" +
        "  pagina iniziale).\n" +
        "- Avvio deterministico: la navigazione viene composta solo dopo aver letto l'impostazione (altrimenti il\n" +
        "  NavController manteneva la home predefinita); la rotta di partenza resta fissa per non\n" +
        "  buttare fuori l'utente dalle Impostazioni.\n" +
        "- goHome() riporta tutto alla Home in modalità classica; gerarchia invariata in modalità\n" +
        "  «Tutti gli articoli».\n" +
        "- AGENTS.md: regola del ritorno e nota sull'impostazione della pagina iniziale."
    ),
    "2026-10-20|08:14|Navigation hiérarchique quand « Tous les articles » est l'accueil ; réglage de page d'accueil" to ChangelogTranslation(
    "Navigazione gerarchica quando «Tutti gli articoli» è la home; impostazione della pagina iniziale",
    "- Gerarchia radice («Tutti gli articoli») → Home → cartella/feed: il ritorno e lo\n" +
        "  swipe verso destra risalgono di un livello; un articolo torna all'elenco del feed.\n" +
        "- Alla radice lo swipe apre il menu laterale (indicatore «menu»); altrove risale di un\n" +
        "  livello (indicatore «Home»).\n" +
        "- Swipe di ritorno condiviso tra StreamScaffold e SubscriptionsScreen\n" +
        "  (rememberBackSwipeState, Modifier.backSwipe, SwipeBackHint): parte dall'interlinea della\n" +
        "  data, fuori dalle righe degli articoli che mantengono il proprio gesto.\n" +
        "- Pagina iniziale: homeScreen parte da null e la rotta della sessione è fissata alla\n" +
        "  prima lettura; l'impostazione «Tutti gli articoli» si applica di nuovo all'avvio e\n" +
        "  la scelta dalle Impostazioni non ricrea più la navigazione (si resta lì).\n" +
        "- AGENTS.md: navigazione, swipe, impostazione della pagina iniziale."
    ),
    "2026-10-19|23:49|Titres : liste 16 sp, article et barre 19 sp ; icône dossier dans le titre" to ChangelogTranslation(
    "Titoli: elenco 16 sp, articolo e barra 19 sp; icona cartella nel titolo",
    "- Titolo predefinito degli elenchi riportato a 16 sp (annulla i 15 sp del pacchetto precedente).\n" +
        "- Barra superiore a 19 sp ovunque: StreamScreen, ViewTitle (Home), Preferiti,\n" +
        "  Accesso Feedly e OAuth.\n" +
        "- Titolo di una cartella: icona cartella accanto all'etichetta."
    ),
    "2026-10-19|23:40|Barre de titre à 16 sp (StreamScreen et ViewTitle)" to ChangelogTranslation(
    "Barra del titolo a 16 sp (StreamScreen e ViewTitle)",
    ""
    ),
    "2026-10-19|23:35|Titres réduits, swipe de fin d'article et balayage retour des listes" to ChangelogTranslation(
    "Titoli ridotti, swipe a fine articolo e swipe di ritorno nelle liste",
    "- Titoli predefiniti: elenco 15 sp, articolo 19 sp.\n" +
        "- Schermata articolo: uno swipe di navigazione senza vicino torna all'elenco (toast mantenuto).\n" +
        "- Elenco di cartella o feed: lo swipe di ritorno fa seguire il contenuto al dito.\n" +
        "- Documenti di audit aggiunti alla radice (ANALYSIS_NETWORK_SECURITY.md, AUDIT_FFR.md,\n" +
        "  AUDIT_REPORT.md)."
    ),
    "2026-10-19|23:30|Corrige le plantage au démarrage (NPE sur unreadOnly)" to ChangelogTranslation(
    "Corregge il crash all'avvio (NPE su unreadOnly)",
    "Il setter privato del delegato mutableStateOf era stato rimosso da R8; unreadOnly torna\n" +
        "una proprietà pubblica, come le altre impostazioni di sessione."
    ),
    "2026-10-19|23:08|Manifeste : retire android:targetApi (artefact de fusion debug)" to ChangelogTranslation(
    "Manifest: rimuove android:targetApi (artefatto di merge debug)",
    "L'attributo non esiste su <application>; veniva da un file unito in debug."
    ),
    "2026-10-19|23:05|Lot de 10 points : menu, favicons, marquage groupé, sauvegarde" to ChangelogTranslation(
    "Pacchetto di 10 punti: menu, favicon, marcatura di gruppo, backup",
    "- Menu laterale: data dell'ultima sincronizzazione riuscita (o «Mai sincronizzato»).\n" +
        "- Immagine dell'articolo: il doppio tap attiva l'azione configurata (Readability, stella, …).\n" +
        "- Visualizzatore: mostra la copia locale (miniatura o cache Coil) invece di riscaricare.\n" +
        "- Favicon: passata condizionata (prima volta, nuovo feed, cache svuotata, una volta al mese).\n" +
        "- Home: pressione lunga su un feed o una cartella per «segna tutti come letti» sul suo ambito.\n" +
        "- Titoli degli elenchi: contatore dei non letti tra parentesi (feed, cartella, tutti gli articoli).\n" +
        "- Elenco di cartella o feed: swipe verso destra con indicatore «Home».\n" +
        "- Ripristino: la coda dei preferiti si somma invece di essere sovrascritta.\n" +
        "- Esportazione: verifica della scrittura reale del file.\n" +
        "- Informazioni: contenuto completo."
    ),
    "2026-10-19|22:57|Fix: enable cleartext traffic for Android 14+ targetSdk 34" to ChangelogTranslation(
    "Fix: abilita il traffico in chiaro per Android 14+ targetSdk 34",
    ""
    ),
    "2026-10-19|14:06|Synchro : toutes les images des articles, vignettes au gabarit de l'ecran" to ChangelogTranslation(
    "Sincronizzazione: tutte le immagini degli articoli, miniature al formato dello schermo",
    "- Formato delle miniature (ThumbStore): un quadrato della larghezza dello schermo, invece di\n" +
        "  larghezza x 180 dp. L'immagine di testa di un articolo, mostrata a tutta larghezza, non viene più\n" +
        "  ingrandita (misura: sorgente 2400x1600 -> 1080x720, contro 742x495 prima); un'immagine\n" +
        "  più piccola del formato mantiene la sua dimensione originale.\n" +
        "- `syncThumbs` -> `syncImages`: la passata prende la miniatura dichiarata dal feed\n" +
        "  (file ThumbStore) **e** le immagini del corpo (precaricamento della cache disco Coil,\n" +
        "  stesso meccanismo dei favicon: `ImageRequest` + `execute`, cache memoria spenta e\n" +
        "  dimensione minuscola — è il disco che conta). Le immagini del corpo sono troppo\n" +
        "  numerose per un file dedicato al formato.\n" +
        "- Tracciamento per articolo: `imageCached` = «tutte le immagini di questo articolo sono lì».\n" +
        "  Un'immagine mancante lascia l'articolo in attesa, viene ripreso alla sincronizzazione successiva\n" +
        "  (prima, la marcatura seguiva l'URL della miniatura).\n" +
        "- `refreshFavicons()` non svuota più tutta la cache disco (rimuove solo le voci\n" +
        "  dei favicon): «Aggiorna favicon» gettava altrimenti le immagini precaricate, e per\n" +
        "  sempre (`imageCached` restava a 1).\n" +
        "- Dettaglio della cache: «immagini» (cache Coil) invece di «immagini mostrate»; testi\n" +
        "  di aiuto e note AGENTS aggiornati; `articleImageUrls()` fattorizza la rilevazione delle immagini\n" +
        "  di un articolo (sincronizzazione ed eliminazione di un feed).\n" +
        "- Test: 85 (`articleImageUrls`: miniatura dichiarata poi corpo, deduplicato, URL non\n" +
        "  http scartato).\n" +
        "\n" +
        "Verificato in diretta su emulator-5554, server RSS di test locale: alla sincronizzazione, una\n" +
        "richiesta per immagine — compresa la 2a immagine del corpo (0 prima, 1 richiesta all'apertura);\n" +
        "all'apertura degli articoli, zero richieste (file locale per la miniatura, cache Coil\n" +
        "per il corpo); dopo «Aggiorna favicon», sempre zero e la cache delle immagini\n" +
        "intatta (prima, tutta la cache disco ripartiva)."
    ),
    "2026-10-19|12:53|Article : banniere et images du corps reutilisent la miniature deja telechargee" to ChangelogTranslation(
    "Articolo: banner e immagini del corpo riusano la miniatura già scaricata",
    "Senza enclosure, imageUrl è la prima <img> del corpo: aprirlo riscaricava una seconda volta la stessa immagine a piena dimensione. Le immagini della schermata articolo passano da thumbModel() (file locale se presente). Visualizzatore invariato (URL originale)."
    ),
    "2026-10-19|08:48|Local : suppression confirmee, stats conservees, cache rendu, retour accueil" to ChangelogTranslation(
    "Locale: eliminazione confermata, statistiche conservate, cache liberata, ritorno alla home",
    "- Eliminazione di un feed locale: finestra di conferma («Annullare l'iscrizione a questo feed?»),\n" +
        "  come per la disconnessione di un account. Il cestino eliminava al primo tocco.\n" +
        "- Statistiche: le tracce di lettura/estrazione non se ne vanno più con un feed né con\n" +
        "  un account eliminato (era questo che azzerava le statistiche). Le letture di un feed\n" +
        "  scomparso si mostrano sotto «Feed eliminato». Azzeramento ora manuale: pulsante\n" +
        "  + conferma sulla schermata Statistiche, limite `Prefs.STATS_SINCE` (`statsLowerBound`), perché\n" +
        "  «passati a letti senza aprire» si deduce da `articles.readAt`, che l'azzeramento non\n" +
        "  deve toccare. Chiave aggiunta a `Prefs.ENTRIES` + test delle preferenze.\n" +
        "- Cache: `VACUUM` + `PRAGMA wal_checkpoint(TRUNCATE)` dopo un'eliminazione di massa\n" +
        "  (account, feed, azzeramento) — senza il checkpoint il VACUUM riscriveva solo\n" +
        "  il WAL e «Cache utilizzata» saliva (misura: 1,8 MB -> 120 KB). Dettaglio della cache\n" +
        "  rinominato: «articoli / immagini mostrate / miniature», e documentazione aggiornata.\n" +
        "- Impostazioni: riserva in fondo all'elenco perché l'ultima sezione (Favicon) resti\n" +
        "  leggibile quando il banner di sincronizzazione è mostrato sopra.\n" +
        "- Aggiunta di un feed locale: la sua prima sincronizzazione viene annunciata come le altre\n" +
        "  (banner + snackbar) invece di restare muta durante il download.\n" +
        "- Navigazione: un feed o una cartella eliminati da un'altra schermata (Account) riportano l'ambito\n" +
        "  su «Tutti gli articoli» e la destinazione di ritorno sulla home, anche\n" +
        "  dopo un passaggio da un'altra pagina secondaria.\n" +
        "- Test: 84 (limite inferiore delle statistiche aggiunto).\n" +
        "\n" +
        "Verificato in diretta su emulator-5554, con un server RSS di test locale (feed da 3 e da\n" +
        "400 articoli): conferma di eliminazione, statistiche conservate dopo l'eliminazione del feed\n" +
        "poi azzerate, cache 1,8 MB -> 120 KB, margine inferiore delle Impostazioni sotto il banner,\n" +
        "snackbar all'aggiunta, ritorno alla home dopo l'eliminazione (+ passaggio dalle Impostazioni). Immagini:\n" +
        "miniature scaricate alla sincronizzazione (3 richieste /thumb per 3 articoli, una\n" +
        "sola per 400 articoli che condividono l'URL), immagini a piena dimensione solo alla visualizzazione."
    ),
    "2026-10-18|22:49|File montante : verrou de poussee, et « tout marquer lu » pousse a tous les comptes" to ChangelogTranslation(
    "Coda in salita: lock di invio, e «segna tutti come letti» invia a tutti gli account",
    "Due difetti trovati chiarendo le «spinte di diverse centinaia di righe»:\n" +
        "\n" +
        "- pushQueue() partiva da sette punti, di cui cinque fuori dal lock di sincronizzazione. Due\n" +
        "  chiamate che si sovrapponevano rileggevano la stessa pagina di coda (la lettura precede la\n" +
        "  spinta, che dura un andata e ritorno di rete) e spingevano due volte le stesse righe:\n" +
        "  due «file: N righe spinte» identici nel log per una sola marcatura. Un\n" +
        "  lock dedicato (pushMutex), e non syncMutex: la pipeline lo detiene già quando\n" +
        "  chiama la coda, un Mutex non essendo rientrante, sarebbe un deadlock.\n" +
        "\n" +
        "- Una riga senza feed («segna tutti come letti» da «Tutti gli articoli») veniva spinta\n" +
        "  solo al primo account cloud: gli articoli degli altri restavano non letti lato\n" +
        "  server, che la riconciliazione seguente riapriva localmente. pushPage spinge\n" +
        "  ora la marcatura globale a tutti gli account.\n" +
        "\n" +
        "Verificato sul serio sull'emulatore, con un account Feedly riconnesso: lettura di un\n" +
        "articolo poi ritorno a non letto -> un POST /v3/markers e un «file: 1 righe spinte\n" +
        "(1 pagine)» ogni volta, nessun duplicato."
    ),
    "2026-10-18|17:34|Flux RSS locaux : etat lu conserve, ajout verrouille, suppression complete, sans plafond" to ChangelogTranslation(
    "Feed RSS locali: stato letto conservato, aggiunta bloccata, eliminazione completa, senza limite",
    "Cinque punti sui feed inseriti a mano:\n" +
        "\n" +
        "- Stato letto: `storeArticles` riprende `unread`/`readAt` degli articoli già conosciuti per un feed\n" +
        "  locale (`keepRead`), tramite `mergeIncomingArticle` e `ArticleFlags` esteso. Il file RSS non\n" +
        "  porta alcuna informazione di lettura: ogni sincronizzazione li ripassava tutti come non letti.\n" +
        "  Gli account cloud mantengono l'opposto (fa fede lo stato remoto).\n" +
        "- Aggiunta: `PressVM.localFeedAdding` copre il salvataggio + la prima sincronizzazione; il\n" +
        "  pulsante della schermata Account è disattivato e mostra «Aggiunta in corso…», `done` viene chiamato in\n" +
        "  tutti i casi (errore compreso).\n" +
        "- Eliminazione di un feed locale: articoli, tracce di estrazione/lettura, miniature orfane\n" +
        "  (`gcThumbs`) e immagini a piena dimensione della cache Coil (`articleMediaOfFeed` + `htmlImageUrls` →\n" +
        "  `purgeImages`), conservando gli URL ancora richiesti da un altro feed.\n" +
        "- Niente più limite di 30 feed: `LocalProvider.stream` interroga tutti i feed (parallelismo 8\n" +
        "  mantenuto); il `take(30)` lasciava una parte degli abbonamenti senza articoli.\n" +
        "- Miniature: `syncThumbs` passa sotto `thumbsMutex` e `syncReadLater` non rilancia più una passata\n" +
        "  (la pipeline ne lancia già una in parallelo) — due passate simultanee scaricavano due\n" +
        "  volte le stesse immagini.\n" +
        "\n" +
        "Verificato dal vivo sull'emulatore con un server RSS locale (32 feed, immagini): 32 feed serviti\n" +
        "(30 prima), stato letto conservato dopo la sincronizzazione, eliminazione di un feed = 1 immagine eliminata dalla\n" +
        "cache Coil + miniatura rimossa + articoli/tracce a zero, pulsante disattivato durante l'aggiunta,\n" +
        "e una sola richiesta per immagine mentre veniva tentata una passata ridondante (26/32 in doppio senza\n" +
        "il lock). 83 test unitari, +4 (conservazione dei flag, immagini di un HTML)."
    ),
    "2026-10-18|13:28|Écran article, listes et Réglages : tiroir refermable, Readability, sections, balayage retour, compteur de flux" to ChangelogTranslation(
    "Schermata articolo, elenchi e Impostazioni: cassetto richiudibile, Readability, sezioni, swipe di ritorno, contatore dei feed",
    "- Cassetto richiudibile ovunque, schermata articolo compresa: lo swipe dal bordo vi è\n" +
        "  riattivato a cassetto aperto, il che riattiva il clic fuori dal pannello (lo onClose dello\n" +
        "  scrim Material segue gesturesEnabled); resta disattivato dove il gesto verso\n" +
        "  destra ha già un senso (articolo precedente, ritorno su un elenco di feed).\n" +
        "- Readability «persistente» disattivato: la modalità completa fissata decade appena si\n" +
        "  esce dalla vista articolo, e non più solo al ritorno alla home; lo\n" +
        "  swipe da un articolo all'altro la mantiene.\n" +
        "- Impostazioni riorganizzate in sezioni (SettingsSection): Visualizzazione, Home,\n" +
        "  Lettura degli articoli, Elenchi di articoli, Dimensioni del carattere, Offline e\n" +
        "  sincronizzazione, Favicon.\n" +
        "- Elenco di una cartella o di un feed: lo swipe a destra sotto gli articoli fa\n" +
        "  l'azione di ritorno (come il pulsante indietro) invece di aprire il cassetto.\n" +
        "- Banda di sincronizzazione: «Ricezione degli articoli… (Feedly, feed 1/1)» durante\n" +
        "  la passata per feed di un account (scoperta poi recupero), con il totale\n" +
        "  dato dal lavoro della fase in corso."
    ),
    "2026-10-18|11:06|Article : Readability reversible, images doubles, gestes bornes" to ChangelogTranslation(
    "Articolo: Readability reversibile, immagini doppie, gesti limitati",
    "Sette punti segnalati dopo una sessione di lettura:\n" +
        "\n" +
        "- «segna tutto come letto» passa a freccia di annullamento già alla pressione e il toast di\n" +
        "  successo sparisce: l'annullamento è proposto prima della scrittura e dell'invio\n" +
        "  all'account (che possono richiedere secondi), il pulsante non dice più altro.\n" +
        "- Swipe di un articolo senza vicino: un toast dice che non c'è un articolo più\n" +
        "  vecchio (verso sinistra) o più recente (verso destra). Il movimento del dito è\n" +
        "  seguito anche quando il contenuto non si muove (il gesto non aveva alcun riscontro).\n" +
        "- Readability disattivato resta disattivato: l'articolo riaperto mostra la versione del feed.\n" +
        "  Disattivare riscrive `content` e riporta `fullFetched` a 0; prima di sovrascrivere `content`\n" +
        "  con un'estrazione, la versione del feed viene messa da parte in `summary` se è\n" +
        "  più ricca dell'estratto RSS — un articolo di feed «completo» (Next) non\n" +
        "  torna più troncato al piccolo estratto dopo un andata e ritorno Readability.\n" +
        "- Miniatura del feed e immagine inline: `isSameImage` ripulisce le varianti CDN\n" +
        "  (`…-1024x495.webp`, `…__800_800__overflow.jpg`), la stessa foto non compare più\n" +
        "  due volte nell'articolo (Les Numeriques, Next).\n" +
        "- Corpo dell'articolo in testo nudo (`…testo…<br><img …>`, Les Numeriques): i nodi\n" +
        "  testo di primo livello sono racchiusi in un `<p>`, altrimenti l'articolo mostrava\n" +
        "  la sua immagine senza il suo testo.\n" +
        "- Nota AGENTS.md sui due tranelli qui sopra. 3 test in più (79 verdi).\n" +
        "\n" +
        "Verificato dal vivo su emulator-5554 (Next, Les Numeriques, MiniMachines) e in\n" +
        "base: l'andata e ritorno «segna tutto come letto» rende gli 8 non letti di MiniMachines,\n" +
        "l'articolo Next torna a 3986 byte (versione del feed) con fullFetched = 0."
    ),
    "2026-10-18|00:28|« Tout marquer lu » Feedly : par identifiants, pas par marqueur de masse" to ChangelogTranslation(
    "«Segna tutto come letto» Feedly: per identificatori, non per marcatore di massa",
    "Feedly accetta e poi ignora i suoi marcatori di massa (tipo «feeds» come\n" +
        "«categories», con o senza `asOf`): HTTP 200, corpo vuoto, `markers/counts`\n" +
        "invariato (constatato dal vivo su un feed con 3 non letti). Viene applicato solo `type\":\"entries\"`:\n" +
        "quindi `FeedlyProvider.markAllRead` / `markAllReadGlobal` enumerano\n" +
        "i non letti del feed lato server (`streams/ids`) e li marcano in\n" +
        "pacchetti di 100 identificatori.\n" +
        "\n" +
        "Effetto collaterale voluto: gli articoli che il server crede ancora non letti mentre\n" +
        "l'app li ha marcati letti (marcatura di massa delle versioni precedenti, caduta\n" +
        "nel vuoto) vengono recuperati al passaggio; altrimenti la riconciliazione successiva\n" +
        "li riaprirebbe, dato che il server fa fede.\n" +
        "\n" +
        "Verificato dal vivo: feed «Le comptoir du hardware» (3 non letti lato server,\n" +
        "0 in locale) → «segna tutto come letto» → GET streams/ids (3) poi POST markers\n" +
        "entries (200) → 0 non letti lato server, elenco locale vuoto e stabile dopo una\n" +
        "sincronizzazione manuale. Test +2 (payload `entries`, feed globale)."
    ),
    "2026-10-17|23:38|« Tout marquer lu » atteint vraiment le serveur (et la file se vide)" to ChangelogTranslation(
    "«Segna tutto come letto» arriva davvero al server (e la coda si svuota)",
    "- La marcatura in gruppo non raggiungeva Feedly nella vista «Tutti gli articoli»: la riga\n" +
        "  di coda senza feed veniva scartata senza rete, quindi la sincronizzazione successiva riapriva gli articoli.\n" +
        "  Ora vale come «tutto l'account» (Feedly non ha un tipo globale: la sua categoria\n" +
        "  `global.all`), e `bulkMarkAllRead` forza un ripiego articolo per articolo su un account che\n" +
        "  non sa marcare in blocco.\n" +
        "- La coda in uscita non si svuota più a ogni avvio: lo stato iniziale di `provider` è\n" +
        "  «local» finché la preferenza non è letta, e il collector svuotava la coda a *ogni*\n" +
        "  creazione del ViewModel (le azioni in attesa non partivano mai) — filtrato con `drop(1)`.\n" +
        "- `pendingSync` restituisce solo 100 righe: `pushQueue` le concatena (20 pagine max) invece di\n" +
        "  fermarsi alla prima, e la riconciliazione protegge **tutta** la coda (`pendingReadIds`)\n" +
        "  invece della sua prima pagina — è questo che riapriva gli articoli marcati localmente ma\n" +
        "  non ancora inviati. Stessa correzione per il Read later.\n" +
        "- L'icona «segna tutto come letto» diventa «annulla» nella barra in alto finché non si è\n" +
        "  lasciata la pagina; la pastiglia in basso, invece, svanisce dopo 6 s."
    ),
    "2026-10-17|19:52|File montante poussee dans l'ordre + badges de geste article + voisins rattrapes" to ChangelogTranslation(
    "Coda in uscita inviata in ordine + badge dei gesti articolo + vicini recuperati",
    "pushQueue: svuotamento per segmenti consecutivi dello stesso tipo (syncActionRuns) invece del raggruppamento per tipo. Un annullamento ('unread') aggiunto dopo un markAllRead ancora in coda parte ora DOPO di esso: il server non ripassa più tutto il feed come letto e la riconciliazione non ri-schiaccia più l'annullamento. Corregge anche l'inversione read/unread offline.\n" +
        "\n" +
        "ArticleScreen: durante lo swipe, l'icona segue l'azione impostata in quel senso (stella, letto/non letto, condividi, Instapaper, Readability); la freccia di navigazione appare solo se il senso naviga davvero verso un vicino esistente.\n" +
        "\n" +
        "ArticleScreen: i vicini congelati vengono recuperati finché la lista catturata è vuota (ripresa dopo la morte del processo): niente più swipe di navigazione morto."
    ),
    "2026-10-17|17:55|Corrige le crash a l'ouverture d'un flux (liste imbriquee) + tirage capte sous le dernier article" to ChangelogTranslation(
    "Corretto il crash all'apertura di un feed (lista annidata) + trascinamento captato sotto l'ultimo articolo",
    ""
    ),
    "2026-10-17|17:34|Pull-to-refresh: LazyColumn toujours présent pour détecter le geste même en zone vide" to ChangelogTranslation(
    "Pull-to-refresh: LazyColumn sempre presente per rilevare il gesto anche in zona vuota",
    ""
    ),
    "2026-10-17|17:02|Gestes article configurables + undo + Readability icone + historique 31j + newerThan serveur" to ChangelogTranslation(
    "Gesti articolo configurabili + undo + icona Readability + storico 31g + newerThan server",
    ""
    ),
    "2026-10-17|17:01|Pull-to-refresh: zone vide détectée (LazyColumn toujours présent)" to ChangelogTranslation(
    "Pull-to-refresh: zona vuota rilevata (LazyColumn sempre presente)",
    ""
    ),
    "2026-10-16|23:42|Article: double-tap et pastille unifies sur toggleReadability, meme icone, espace bandeau" to ChangelogTranslation(
    "Articolo: doppio tocco e pastiglia unificati su toggleReadability, stessa icona, spazio della banda",
    ""
    ),
    "2026-10-16|23:17|Readability: icone pleine si epingle ou complet, coupure toujours possible" to ChangelogTranslation(
    "Readability: icona piena se fissato o completo, distacco sempre possibile",
    ""
    ),
    "2026-10-16|22:51|Feedly newerThan serveur a 1 mois (31j) + message lenteur au-dela" to ChangelogTranslation(
    "Feedly newerThan server a 1 mese (31g) + messaggio di lentezza oltre",
    ""
    ),
    "2026-10-16|22:30|Historique: 1 mois = 31 jours fixes (Feedly), 2+ calendaires" to ChangelogTranslation(
    "Storico: 1 mese = 31 giorni fissi (Feedly), 2+ di calendario",
    ""
    ),
    "2026-10-16|22:24|Historique par defaut: 3 mois -> 1 mois (fenetre Feedly)" to ChangelogTranslation(
    "Storico predefinito: 3 mesi -> 1 mese (finestra Feedly)",
    ""
    ),
    "2026-10-16|22:05|Reglages: detail du cache (articles, images, miniatures)" to ChangelogTranslation(
    "Impostazioni: dettaglio della cache (articoli, immagini, miniature)",
    ""
    ),
    "2026-10-16|20:03|Sync: tete parallele, compteurs mutualises, repli dossier conditionne" to ChangelogTranslation(
    "Sync: testa in parallelo, contatori condivisi, ripiego cartella condizionato",
    ""
    ),
    "2026-10-16|19:11|Sauvegarde: readlater_hashes et favicon_resolved exclus (caches, jamais restaures)" to ChangelogTranslation(
    "Backup: readlater_hashes e favicon_resolved esclusi (cache, mai ripristinati)",
    ""
    ),
    "2026-10-16|19:03|Readability: icone epinglable + persistance reglable (defaut: coupe a l accueil)" to ChangelogTranslation(
    "Readability: icona fissabile + persistenza regolabile (predefinito: staccato alla home)",
    ""
    ),
    "2026-10-16|18:43|A propos: retrait des mentions Inoreader" to ChangelogTranslation(
    "Informazioni: rimosse le menzioni Inoreader",
    ""
    ),
    "2026-10-16|18:39|A propos: resume cherchable des fonctionnalites et regles" to ChangelogTranslation(
    "Informazioni: riepilogo ricercabile di funzioni e regole",
    ""
    ),
    "2026-10-16|18:17|Sauvegarde: dossiers locaux seuls, en-tete et compteurs dedupliques" to ChangelogTranslation(
    "Backup: solo cartelle locali, intestazione e contatori deduplicati",
    ""
    ),
    "2026-10-16|18:06|Menu appui long: largeur au contenu (IntrinsicSize.Max)" to ChangelogTranslation(
    "Menu pressione lunga: larghezza sul contenuto (IntrinsicSize.Max)",
    ""
    ),
    "2026-10-16|18:02|Menu appui long: fond neutre, largeur au contenu" to ChangelogTranslation(
    "Menu pressione lunga: sfondo neutro, larghezza sul contenuto",
    ""
    ),
    "2026-10-16|17:57|Menu appui long: libelles complets visibles, menu decale a gauche si besoin" to ChangelogTranslation(
    "Menu pressione lunga: etichette complete visibili, menu spostato a sinistra se serve",
    ""
    ),
    "2026-10-16|17:46|Menu appui long: une seule ligne par option, compteur en suffixe" to ChangelogTranslation(
    "Menu pressione lunga: una sola riga per opzione, contatore in suffisso",
    ""
    ),
    "2026-10-16|17:15|Menu appui long: libelles complets (2 lignes), ombre portee" to ChangelogTranslation(
    "Menu pressione lunga: etichette complete (2 righe), ombra",
    ""
    ),
    "2026-10-16|17:04|Menu appui long: ancre au point d appui (surface explicite), bascule en bas de liste" to ChangelogTranslation(
    "Menu pressione lunga: ancorato al punto di tocco (surface esplicita), capovolto in fondo alla lista",
    ""
    ),
    "2026-10-16|01:28|Instapaper : tri alphabétique des tags, recherche pour filtrer les tags, boutons fixes en bas de la modale" to ChangelogTranslation(
    "Instapaper: ordinamento alfabetico dei tag, ricerca per filtrare i tag, pulsanti fissi in fondo alla finestra",
    ""
    ),
    "2026-10-16|00:53|Sauvegarde : ajout des infos version/build au fichier de sauvegarde et à l'écran ; harmonisation de la source de date de build ; remplacement d'export/import par sauvegarde/restauration" to ChangelogTranslation(
    "Backup: aggiunte le info versione/build al file di backup e alla schermata; armonizzazione della fonte della data di build; sostituzione di export/import con backup/ripristino",
    ""
    ),
    "2026-10-15|20:10|Correction : position du menu contextuel d'appui long près de l'article tapé" to ChangelogTranslation(
    "Correzione: posizione del menu contestuale di pressione lunga vicino all'articolo toccato",
    ""
    ),
    "2026-10-15|17:58|Correction : ancrage du menu d'appui long à la position du tap plutôt qu'au centre" to ChangelogTranslation(
    "Correzione: menu di pressione lunga ancorato alla posizione del tocco invece che al centro",
    ""
    ),
    "2026-10-15|16:36|Menu appui long: marquer lus les plus récents/anciens articles" to ChangelogTranslation(
    "Menu pressione lunga: segna come letti gli articoli più recenti/vecchi",
    "- Pressione lunga sul corpo di una riga → menu centrato con due azioni:\n" +
        "  segna come letti gli articoli più recenti o più vecchi dell'ancora\n" +
        "- L'ancora e i preferiti/Read-later sono esclusi dalla marcatura\n" +
        "- splitAround() testata unitariamente (ancora in testa, in coda, sconosciuta)\n" +
        "- markFeedRead() rimbalza su markArticlesRead() quando ci sono esclusi\n" +
        "  (preferiti/read-later), invece della marcatura per feed silenziosa\n" +
        "- DAO: allUnreadExcludedIds, feedsUnreadExcludedIds, allMarkableIds,\n" +
        "  feedsMarkableIds, feedOfIds, enqueueAll + ArticleFeed\n" +
        "\n" +
        "Co-authored-by: Auto Commit"
    ),
    "2026-10-15|15:53|Favicons directs: icone declaree du site (link rel=icon) + repli initiale" to ChangelogTranslation(
    "Favicon diretti: icona dichiarata dal sito (link rel=icon) + ripiego sull'iniziale",
    ""
    ),
    "2026-10-15|15:08|Bouton bas: arret centre sur dernier non-lu simple (hors etoile/read later)" to ChangelogTranslation(
    "Pulsante giù: sosta centrata sull'ultimo non letto semplice (esclusi stella/read later)",
    ""
    ),
    "2026-10-15|14:52|Bouton bas: 1er appui fin des non-lus, 2e tout en bas (hors favoris/read later)" to ChangelogTranslation(
    "Pulsante giù: 1° tocco fine dei non letti, 2° in fondo (esclusi preferiti/read later)",
    ""
    ),
    "2026-10-15|14:19|Navigation: fondu 700ms -> 150ms, reset perimetre resserre" to ChangelogTranslation(
    "Navigazione: dissolvenza 700ms -> 150ms, reset del perimetro ristretto",
    ""
    ),
    "2026-10-15|14:12|Retour accueil: reset perimetre apres le fondu (delay 1s)" to ChangelogTranslation(
    "Ritorno alla home: reset del perimetro dopo la dissolvenza (delay 1s)",
    ""
    ),
    "2026-10-15|13:57|Retour accueil: reset perimetre a l arrivee, ecran quitte intact" to ChangelogTranslation(
    "Ritorno alla home: reset del perimetro all'arrivo, schermata lasciata intatta",
    ""
    ),
    "2026-10-15|12:07|Changement de flux: plus de flash des anciens articles (initial null)" to ChangelogTranslation(
    "Cambio di feed: niente più flash dei vecchi articoli (initial null)",
    ""
    ),
    "2026-10-15|12:00|Teinte fin de ligne sombre: outlineVariant natif (#49454F)" to ChangelogTranslation(
    "Tinta di fine riga scura: outlineVariant nativo (#49454F)",
    ""
    ),
    "2026-10-15|11:53|Teinte fin de ligne sombre: contour pur (0.0)" to ChangelogTranslation(
    "Tinta di fine riga scura: contorno puro (0.0)",
    ""
    ),
    "2026-10-15|11:50|Teinte fin de ligne: sombre 0.15, clair eclairci (0.07 vers noir)" to ChangelogTranslation(
    "Tinta di fine riga: scuro 0.15, chiaro schiarito (0.07 verso nero)",
    ""
    ),
    "2026-10-15|11:44|Bouton de fin de ligne: teinte unique assombrie (sombre + clair, toutes actions)" to ChangelogTranslation(
    "Pulsante di fine riga: tinta unica scurita (scuro + chiaro, tutte le azioni)",
    ""
    ),
    "2026-10-15|11:38|Nuit: snackbar et rond lu/non-lu legerement assombris" to ChangelogTranslation(
    "Notturno: snackbar e pallino letto/non letto leggermente più scuri",
    ""
    ),
    "2026-10-15|11:22|Desabonnement local: purge aussi les miniatures orphelines" to ChangelogTranslation(
    "Disiscrizione locale: elimina anche le miniature orfane",
    ""
    ),
    "2026-10-15|11:02|Comptes: reconnexion remplace le jeton sur place (plus de doublon)" to ChangelogTranslation(
    "Account: la riconnessione sostituisce il token sul posto (niente più doppioni)",
    ""
    ),
    "2026-10-15|10:48|Premier chargement: repli dossier immediat via healFeed (sans attendre les compteurs)" to ChangelogTranslation(
    "Primo caricamento: ripiego immediato sulla cartella via healFeed (senza aspettare i contatori)",
    ""
    ),
    "2026-10-15|10:29|Snackbar fantome et compteur local: syncStep remis a null, account recharge" to ChangelogTranslation(
    "Snackbar fantasma e contatore locale: syncStep riportato a null, account ricaricato",
    ""
    ),
    "2026-10-15|10:07|Synchro: file par lot, favicons paralleles, drapeaux en 1 requete, timings" to ChangelogTranslation(
    "Sincronizzazione: coda a lotti, favicon in parallelo, flag in 1 richiesta, tempi",
    ""
    ),
    "2026-10-15|09:23|Rattrapage: nouvel essai compteurs + avertissement si injoignables" to ChangelogTranslation(
    "Recupero: nuovo tentativo sui contatori + avviso se irraggiungibili",
    ""
    ),
    "2026-10-15|08:56|Premier chargement: verification des flux integree (decouverte + rattrapage)" to ChangelogTranslation(
    "Primo caricamento: verifica dei feed integrata (scoperta + recupero)",
    ""
    ),
    "2026-10-15|00:13|Découpe FavorisScreen en son propre fichier" to ChangelogTranslation(
    "Sposta FavorisScreen in un file dedicato",
    "Sposta FavorisScreen e i suoi helper privati (FavScopeChip, FavScopeChooser,\n" +
        "FavChoiceRow) da StreamScreen.kt a un nuovo file FavorisScreen.kt,\n" +
        "coerente con la struttura 1 schermata = 1 file (ArticleScreen.kt,\n" +
        "SubscriptionsScreen.kt, ecc.). Rimuove import morti e variabili\n" +
        "inutilizzate (snackbar, scope)."
    ),
    "2026-10-14|23:23|Rattrapage: repli par dossier quand le flux propre est muet" to ChangelogTranslation(
    "Recupero: ripiego sulla cartella quando il feed dedicato è muto",
    ""
    ),
    "2026-10-14|23:15|Rattrapage des flux sous-approvisionnes + pages vides suivies (borne 3)" to ChangelogTranslation(
    "Recupero dei feed sotto-alimentati + pagine vuote seguite (limite 3)",
    ""
    ),
    "2026-10-14|22:29|Connexion: premiere synchro en un seul passage (plus de synchro + backfill)" to ChangelogTranslation(
    "Connessione: prima sincronizzazione in un solo passaggio (niente più sincronizzazione + backfill)",
    ""
    ),
    "2026-10-14|22:20|Filtre lu/non-lu memorise par flux (defaut global conserve)" to ChangelogTranslation(
    "Filtro letto/non letto memorizzato per feed (predefinito globale conservato)",
    ""
    ),
    "2026-10-14|22:01|Sauvegarde/Restauration: vue dediee sous Comptes + date de derniere sauvegarde" to ChangelogTranslation(
    "Backup/Ripristino: vista dedicata sotto Account + data dell'ultimo backup",
    ""
    ),
    "2026-10-14|15:54|Cache et desabonnement: purger aussi le contenu Readability (content, traces)" to ChangelogTranslation(
    "Cache e disiscrizione: svuota anche il contenuto Readability (content, tracce)",
    ""
    ),
    "2026-10-14|15:36|Backfill par flux avec arret au quota; read-later pagine jusqu epuisement" to ChangelogTranslation(
    "Backfill per feed con arresto alla quota; read-later paginato fino a esaurimento",
    ""
    ),
    "2026-10-14|14:58|Backfill: rafraichit listes et compteurs apres la taille (sinon perimes)" to ChangelogTranslation(
    "Backfill: aggiorna liste e contatori dopo il taglio (altrimenti obsoleti)",
    ""
    ),
    "2026-10-14|14:18|Desabonnement serveur: articles et miniatures des flux retires supprimes" to ChangelogTranslation(
    "Disiscrizione dal server: articoli e miniature dei feed rimossi eliminati",
    ""
    ),
    "2026-10-14|13:42|Nouveau flux: approvisionnement dedie a la decouverte (memes bornes)" to ChangelogTranslation(
    "Nuovo feed: caricamento dedicato alla scoperta (stessi limiti)",
    ""
    ),
    "2026-10-14|13:20|Reglages: historique renomme (3 mois defaut, hors favoris), echelle accueil rebesee, source favicons + regle export" to ChangelogTranslation(
    "Impostazioni: storico rinominato (3 mesi predefiniti, esclusi i preferiti), scala schermata iniziale ridimensionata, origine favicon + regola di esportazione",
    ""
    ),
    "2026-10-14|12:47|Backfill: etapes taille et miniatures annoncees (plus de bandeau fige)" to ChangelogTranslation(
    "Backfill: tappe taglio e miniature annunciate (niente più banner bloccato)",
    ""
    ),
    "2026-10-14|12:38|Backfill: compteur historique borne au plafond (lus/plafond, jamais inverse)" to ChangelogTranslation(
    "Backfill: contatore storico limitato al tetto (letti/tetto, mai invertito)",
    ""
    ),
    "2026-10-14|11:26|Deconnexion: annulation non avalee, menage ordonne, balayage orphelins" to ChangelogTranslation(
    "Disconnessione: annullamento non inghiottito, pulizia ordinata, scansione orfani",
    ""
    ),
    "2026-10-14|10:34|Backfill borne au quota et a la fenetre historique (reglage mois exporte, compteur X/Y)" to ChangelogTranslation(
    "Backfill limitato alla quota e alla finestra storica (impostazione mesi esportata, contatore X/Y)",
    ""
    ),
    "2026-10-14|08:56|1ere connexion: accueil vivant de suite, synchro puis historique sequences, deconnexion annule tout" to ChangelogTranslation(
    "Prima connessione: schermata iniziale subito viva, sincronizzazione poi storico in sequenza, la disconnessione annulla tutto",
    ""
    ),
    "2026-10-14|08:18|Connexion Feedly: retour Accueil des le jeton, premiere synchro ensuite" to ChangelogTranslation(
    "Connessione Feedly: ritorno alla schermata iniziale appena arriva il token, prima sincronizzazione subito dopo",
    ""
    ),
    "2026-10-14|01:12|Backfill: taille au quota avant les miniatures (ni images perdues ni repousse)" to ChangelogTranslation(
    "Backfill: taglio alla quota prima delle miniature (né immagini perse né rimandate)",
    ""
    ),
    "2026-10-14|01:03|Synchro manuelle sans source: message au lieu du pipeline a vide (dont favicons)" to ChangelogTranslation(
    "Sincronizzazione manuale senza fonti: messaggio invece della pipeline a vuoto (favicon compresi)",
    ""
    ),
    "2026-10-14|00:53|Doc: Feedly sans client ID (page integree + jeton de session), OAuth generique pour Inoreader" to ChangelogTranslation(
    "Doc: Feedly senza client ID (pagina integrata + token di sessione), OAuth generico per Inoreader",
    ""
    ),
    "2026-10-14|00:30|OAuth: retour Accueil (pas Comptes) avant la premiere synchro" to ChangelogTranslation(
    "OAuth: ritorno alla schermata iniziale (non Account) prima della prima sincronizzazione",
    ""
    ),
    "2026-10-14|00:23|Lancement: pas de synchro sans source; pas de favicons au lancement (manuel inchange)" to ChangelogTranslation(
    "Avvio: nessuna sincronizzazione senza fonti; nessun favicon all'avvio (manuale invariato)",
    ""
    ),
    "2026-10-14|00:16|OAuth webview: retour comptes des le jeton, premiere synchro dans le scope du modele" to ChangelogTranslation(
    "OAuth webview: ritorno agli account appena arriva il token, prima sincronizzazione nello scope del modello",
    ""
    ),
    "2026-10-14|00:11|Deconnexion: le dialogue annonce la suppression des articles et miniatures" to ChangelogTranslation(
    "Disconnessione: il dialogo annuncia l'eliminazione di articoli e miniature",
    ""
    ),
    "2026-10-14|00:05|OAuth webview: retour automatique a la page des comptes apres connexion reussie" to ChangelogTranslation(
    "OAuth webview: ritorno automatico alla pagina degli account dopo connessione riuscita",
    ""
    ),
    "2026-10-13|23:59|429: delai via X-RateLimit-Reset de Feedly (affiche le header), libelle heures" to ChangelogTranslation(
    "429: attesa via X-RateLimit-Reset di Feedly (mostra l'header), etichetta in ore",
    ""
    ),
    "2026-10-13|23:51|Bandeau: boutons haut-bas a 8dp; accueil vide explique; 429 Feedly avec delai; reconciliation/read-later insensibles aux erreurs" to ChangelogTranslation(
    "Banner: pulsanti su-giù a 8dp; schermata iniziale vuota spiegata; 429 di Feedly con attesa; riconciliazione/read-later insensibili agli errori",
    ""
    ),
    "2026-10-13|23:26|Boutons haut-bas souleves au-dessus du bandeau quand il est visible" to ChangelogTranslation(
    "Pulsanti su-giù sollevati sopra il banner quando è visibile",
    ""
    ),
    "2026-10-13|23:21|Read later: saute l import quand le tableau est inchange (hash des IDs)" to ChangelogTranslation(
    "Read later: salta l'import quando la lista è invariata (hash degli ID)",
    ""
    ),
    "2026-10-13|22:55|Synchro: Read later en parallele des miniatures (supervisorScope, Read later silencieux)" to ChangelogTranslation(
    "Sincronizzazione: Read later in parallelo alle miniature (supervisorScope, Read later silenzioso)",
    ""
    ),
    "2026-10-13|22:51|Synchro sans perimetre, y compris sur les favoris Read later (supprime reloadReadLater)" to ChangelogTranslation(
    "Sincronizzazione senza ambito, anche sui preferiti Read later (rimuove reloadReadLater)",
    ""
    ),
    "2026-10-13|22:37|Retention: ne balaie que les flux en depassement (GROUP BY au lieu de tous les flux)" to ChangelogTranslation(
    "Ritenzione: scansiona solo i feed oltre il limite (GROUP BY invece di tutti i feed)",
    ""
    ),
    "2026-10-12|23:55|Reconciliation: fusionne les deux lectures en une requete (id, unread) par paquet" to ChangelogTranslation(
    "Riconciliazione: unisce le due letture in una richiesta (id, unread) per lotto",
    ""
    ),
    "2026-10-12|23:49|Uniformise les paquets SQLite a 500 (miniatures, etats lus, suppressions)" to ChangelogTranslation(
    "Uniforma i lotti SQLite a 500 (miniature, stati letti, eliminazioni)",
    ""
    ),
    "2026-10-12|23:43|Miniatures: palier de progression temporel (200 ms max) au lieu du palier par nombre" to ChangelogTranslation(
    "Miniature: aggiornamento della progressione a tempo (200 ms max) invece che a numero",
    ""
    ),
    "2026-10-12|23:38|Miniatures: palier de progression adaptatif (5 pour cent du total, min 1)" to ChangelogTranslation(
    "Miniature: soglia di avanzamento adattiva (5 per cento del totale, min 1)",
    ""
    ),
    "2026-10-12|23:30|Miniatures: compteur 0/total immediat; index couvrant pour pendingThumbUrls (DB v5)" to ChangelogTranslation(
    "Miniature: contatore 0/totale immediato; indice coprente per pendingThumbUrls (DB v5)",
    ""
    ),
    "2026-10-12|23:17|Supprime la synchro planifiee Worker (synchro uniquement app ouverte)" to ChangelogTranslation(
    "Rimuove la sincronizzazione pianificata Worker (sincro solo ad app aperta)",
    ""
    ),
    "2026-10-12|23:05|Sync: etape Reception precise la source (Feedly/flux locaux); message Pas de reseau sans reseau" to ChangelogTranslation(
    "Sync: la fase Ricezione indica la fonte (Feedly/flussi locali); messaggio Nessuna rete senza rete",
    ""
    ),
    "2026-10-12|22:53|Refresh sans indicateur; Worker sur pipeline partage avec indicateurs (barre+bandeau)" to ChangelogTranslation(
    "Refresh senza indicatore; Worker sullo stesso pipeline con indicatori (barra+banner)",
    ""
    ),
    "2026-10-12|17:39|Retention au seul quota par flux, purge 30 jours supprimee" to ChangelogTranslation(
    "Conservazione al solo limite per flusso, rimossa la pulizia a 30 giorni",
    ""
    ),
    "2026-10-12|17:20|Toast applicatif remonte au-dessus du bandeau (setGravity sans effet depuis API 30)" to ChangelogTranslation(
    "Toast dell'app spostato sopra il banner (setGravity senza effetto da API 30)",
    ""
    ),
    "2026-10-12|17:16|Actualiser favicons : progression dans la snackbar (syncMsg), plus de toasts" to ChangelogTranslation(
    "Aggiorna favicon: avanzamento nella snackbar (syncMsg), niente più toast",
    ""
    ),
    "2026-10-12|16:57|Actualiser favicons : favicons uniquement, ne touche plus aux miniatures" to ChangelogTranslation(
    "Aggiorna favicon: solo favicon, non tocca più le miniature",
    ""
    ),
    "2026-10-12|16:52|Vider le cache ne supprime plus les articles (images uniquement)" to ChangelogTranslation(
    "Svuota cache non elimina più gli articoli (solo immagini)",
    ""
    ),
    "2026-10-12|16:41|Synchro: pas de bandeau sans message (refresh allume syncing sans syncMsg) + effet unique" to ChangelogTranslation(
    "Sincro: niente banner senza messaggio (refresh accende syncing senza syncMsg) + effetto unico",
    ""
    ),
    "2026-10-12|16:30|Synchro: bandeau flottant d'origine (padding 12dp du slot par defaut) + bandeau persistant jusqu'au message final" to ChangelogTranslation(
    "Sincro: banner flottante originale (padding 12dp dello slot predefinito) + banner persistente fino al messaggio finale",
    ""
    ),
    "2026-10-12|16:21|Synchro: bandeau via SnackbarHost d'origine + slot live (meme geometrie, compteur sans flicker)" to ChangelogTranslation(
    "Sincro: banner tramite SnackbarHost originale + slot live (stessa geometria, contatore senza flicker)",
    ""
    ),
    "2026-10-12|16:12|Synchro: compteur de miniatures dans le bandeau (Téléchargement des miniatures… X/Y)" to ChangelogTranslation(
    "Sincro: contatore delle miniature nel banner (Download delle miniature… X/Y)",
    ""
    ),
    "2026-10-12|14:21|Ajout de la date de génération de l'APK sous la version" to ChangelogTranslation(
    "Aggiunta della data di generazione dell'APK sotto la versione",
    ""
    ),
    "2026-10-12|02:26|Synchro: barre au-dessus du titre sur toutes les vues (Column explicite pour ne pas etre couverte par TopAppBar)" to ChangelogTranslation(
    "Sincro: barra sopra il titolo in tutte le viste (Column esplicita per non essere coperta dalla TopAppBar)",
    ""
    ),
    "2026-10-11|23:20|UI: barre de progression de synchronisation (SyncProgress) visible depuis toutes les vues" to ChangelogTranslation(
    "UI: barra di avanzamento della sincronizzazione (SyncProgress) visibile da tutte le viste",
    ""
    ),
    "2026-10-11|22:56|UI: snackbar de synchronisation persistante au niveau racine avec durée indéfinie par étape et mise à jour lors des changements de vue" to ChangelogTranslation(
    "UI: snackbar di sincronizzazione persistente a livello di radice, con durata indefinita per fase e aggiornamento al cambio di vista",
    ""
    ),
    "2026-10-11|16:45|Reglages: bouton favicons resserre (padding + retour ligne)" to ChangelogTranslation(
    "Impostazioni: pulsante favicon più compatto (padding + a capo)",
    ""
    ),
    "2026-10-11|16:36|Reglages: bouton favicons/miniatures tonal avec icone + progression" to ChangelogTranslation(
    "Impostazioni: pulsante favicon/miniature tonal con icona + avanzamento",
    ""
    ),
    "2026-10-11|16:30|Reglages: actualisation images dans le modele (survit a la navigation) + toasts etapes, bouton renomme" to ChangelogTranslation(
    "Impostazioni: aggiornamento immagini nel modello (sopravvive alla navigazione) + toast delle fasi, pulsante rinominato",
    ""
    ),
    "2026-10-11|16:13|Synchro: etapes miniatures + favicons (syncFavicons a chaque synchro)" to ChangelogTranslation(
    "Sincro: fasi miniature + favicon (syncFavicons a ogni sincro)",
    ""
    ),
    "2026-10-11|16:07|Synchro: grandes etapes dans le bandeau (envoi, articles, Read later)" to ChangelogTranslation(
    "Sincro: fasi principali nel banner (invio, articoli, Read later)",
    ""
    ),
    "2026-10-11|16:00|Accueil: pull-to-refresh (rond geste uniquement); delai rond 300->100ms" to ChangelogTranslation(
    "Home: pull-to-refresh (cerchio solo per il gesto); ritardo del cerchio 300->100 ms",
    ""
    ),
    "2026-10-11|15:54|Pull-to-refresh: le rond s'efface au relachement, la synchro garde barre+bouton" to ChangelogTranslation(
    "Pull-to-refresh: il cerchio sparisce al rilascio, la sincro mantiene barra+pulsante",
    ""
    ),
    "2026-10-11|15:43|Pull-to-refresh: le rond ne suit que le geste, plus les synchros de fond" to ChangelogTranslation(
    "Pull-to-refresh: il cerchio segue solo il gesto, non più le sincro in background",
    ""
    ),
    "2026-10-11|15:35|Favicons: Actualiser vide et re-telecharge aussitot (abonnements + miniatures)" to ChangelogTranslation(
    "Favicon: Aggiorna svuota e riscarica subito (abbonamenti + miniature)",
    ""
    ),
    "2026-10-11|15:10|Synchro manuelle: annulee (pas de queue) si une synchro est en cours" to ChangelogTranslation(
    "Sincro manuale: annullata (nessuna coda) se una sincro è in corso",
    ""
    ),
    "2026-10-11|15:04|Synchro: verrou partage (un seul telechargement a la fois), fraicheur reverify sous verrou" to ChangelogTranslation(
    "Sincro: lock condiviso (un solo download alla volta), freschezza riverificata sotto lock",
    ""
    ),
    "2026-10-11|14:37|Synchro: lancement, bouton et planifiee identiques (file + articles + Read later); lancement coupe = rien recupere" to ChangelogTranslation(
    "Sincro: avvio, pulsante e pianificata identici (coda + articoli + Read later); avvio interrotto = niente recuperato",
    ""
    ),
    "2026-10-11|00:19|Favoris: filtre par défaut défini sur « Tous les favoris » (all)" to ChangelogTranslation(
    "Preferiti: filtro predefinito impostato su « Tutti i preferiti » (all)",
    ""
    ),
    "2026-10-11|00:04|Build: sign release build with debug key for testing/installation" to ChangelogTranslation(
    "Build: firma la build release con la chiave debug per test/installazione",
    ""
    ),
    "2026-10-10|23:55|Build & features: ajout sauvegarde des lus locaux, correction de recherche, APK release" to ChangelogTranslation(
    "Build e funzioni: aggiunto il backup dei letti locali, correzione della ricerca, APK release",
    ""
    ),
    "2026-10-10|23:17|Etoile Feedly = Read Later du compte (markAsSaved/markAsUnsaved)" to ChangelogTranslation(
    "Stella Feedly = Read Later dell'account (markAsSaved/markAsUnsaved)",
    ""
    ),
    "2026-10-10|22:17|Vues liste/compacte: espace sous le dernier article (boutons haut/bas)" to ChangelogTranslation(
    "Viste elenco/compatte: spazio sotto l'ultimo articolo (pulsanti su/giù)",
    ""
    ),
    "2026-10-10|22:12|Comptes Instapaper: retire la ligne d'etat dossiers+tags" to ChangelogTranslation(
    "Account Instapaper: rimossa la riga di stato cartelle+tag",
    ""
    ),
    "2026-10-10|21:58|Sessions expirees: detection 401/403 + reinvite dans Comptes" to ChangelogTranslation(
    "Sessioni scadute: rilevamento 401/403 + nuovo invito in Account",
    ""
    ),
    "2026-10-10|21:49|Instapaper: session web auto a la connexion, plus de second bouton" to ChangelogTranslation(
    "Instapaper: sessione web automatica alla connessione, niente più secondo pulsante",
    ""
    ),
    "2026-10-10|21:43|Comptes Instapaper: options d'envoi seulement si connecte" to ChangelogTranslation(
    "Account Instapaper: opzioni di invio solo se connesso",
    ""
    ),
    "2026-10-10|18:06|Instapaper: dossiers + tags via session web, sans cle ni OAuth" to ChangelogTranslation(
    "Instapaper: cartelle + tag via sessione web, senza chiave né OAuth",
    ""
    ),
    "2026-10-10|00:17|Instapaper: dossier + tags au choix via API v2 (mode direct inchange)" to ChangelogTranslation(
    "Instapaper: cartella + tag a scelta via API v2 (modalità diretta invariata)",
    ""
    ),
    "2026-10-09|23:45|Swipes liste: seuil double (144 px, course 320 px)" to ChangelogTranslation(
    "Swipe nell'elenco: soglia doppia (144 px, corsa 320 px)",
    ""
    ),
    "2026-10-09|23:40|Synchro lancement: meme message que synchro manuelle" to ChangelogTranslation(
    "Sincro all'avvio: stesso messaggio della sincro manuale",
    ""
    ),
    "2026-10-09|23:35|Worker: meme fenetre anti-doublon qu'au lancement" to ChangelogTranslation(
    "Worker: stessa finestra anti-duplicato dell'avvio",
    ""
    ),
    "2026-10-09|23:09|Lancement sans synchro: ni animation ni chargement bruyant" to ChangelogTranslation(
    "Avvio senza sincronizzazione: né animazione né caricamento rumoroso",
    ""
    ),
    "2026-10-09|22:57|Synchro sautee au lancement: totalement silencieuse" to ChangelogTranslation(
    "Sincronizzazione saltata all'avvio: completamente silenziosa",
    ""
    ),
    "2026-10-09|22:36|Synchro lancement: fenetre = frequence (defaut 10 min)" to ChangelogTranslation(
    "Sincronizzazione all'avvio: finestra = frequenza (predefinito 10 min)",
    ""
    ),
    "2026-10-09|19:51|Reglages: icones d'article dans une modale" to ChangelogTranslation(
    "Impostazioni: icone dell'articolo in una finestra modale",
    ""
    ),
    "2026-10-09|19:15|Article: icones d'action configurables (choix + ordre)" to ChangelogTranslation(
    "Articolo: icone di azione configurabili (scelta + ordine)",
    ""
    ),
    "2026-10-09|19:02|Article: le voisin ouvert par swipe repart du haut" to ChangelogTranslation(
    "Articolo: il vicino aperto con lo swipe riparte dall'alto",
    ""
    ),
    "2026-10-09|11:27|Listes de flux: tirer vers le bas synchronise" to ChangelogTranslation(
    "Elenchi dei feed: trascinare verso il basso sincronizza",
    ""
    ),
    "2026-10-08|23:21|Article: ajout du bouton Instapaper à gauche du bouton favoris" to ChangelogTranslation(
    "Articolo: aggiunto il pulsante Instapaper a sinistra del pulsante dei preferiti",
    ""
    ),
    "2026-10-08|18:14|A propos: mention OpenCode, Muse Spark et auteur" to ChangelogTranslation(
    "Informazioni: menzione di OpenCode, Muse Spark e autore",
    ""
    ),
    "2026-10-08|18:03|Sauvegarde: secrets proteges, stats sans doublons, favoris affiches" to ChangelogTranslation(
    "Backup: segreti protetti, statistiche senza duplicati, preferiti visualizzati",
    ""
    ),
    "2026-10-08|17:32|Swipe vers la droite configurable (memes options que vers la gauche)" to ChangelogTranslation(
    "Swipe verso destra configurabile (stesse opzioni di quello verso sinistra)",
    ""
    ),
    "2026-10-08|15:09|Reconcile: IDs seuls + skip si total inchange (1 appel au lieu de N pages)" to ChangelogTranslation(
    "Riconciliazione: solo ID + skip se il totale non cambia (1 chiamata invece di N pagine)",
    ""
    ),
    "2026-10-08|14:51|Images: plus de borne, tout le stock en une passe (recents d'abord)" to ChangelogTranslation(
    "Immagini: nessun limite, tutto lo stock in una passata (prima i recenti)",
    ""
    ),
    "2026-10-08|14:36|Images: 120 recentes par passe, plafond 10 Mo, marquage groupe" to ChangelogTranslation(
    "Immagini: 120 recenti per passata, tetto 10 MB, marcatura raggruppata",
    ""
    ),
    "2026-10-08|12:28|Sync: flux RSS locaux et comptes en parallele, miniatures x6, log duree" to ChangelogTranslation(
    "Sincronizzazione: feed RSS locali e account in parallelo, miniature x6, log della durata",
    ""
    ),
    "2026-10-08|12:20|Titres de vues: icone du drawer a gauche (favicon seul en flux precis)" to ChangelogTranslation(
    "Titoli delle viste: icona del drawer a sinistra (solo favicon nel feed specifico)",
    ""
    ),
    "2026-10-08|12:14|Curseur position Stats/Reglages/Comptes + Favoris en tete du raccourci" to ChangelogTranslation(
    "Cursore di posizione Statistiche/Impostazioni/Account + Preferiti in cima alla scorciatoia",
    ""
    ),
    "2026-10-08|12:06|Reglages: raccourci et glissement en listes deroulantes" to ChangelogTranslation(
    "Impostazioni: scorciatoia e scorrimento in elenchi a discesa",
    ""
    ),
    "2026-10-08|12:01|Reglages: lignes de pastilles defilantes (Aucun accessible)" to ChangelogTranslation(
    "Impostazioni: righe di pastiglie scorrevoli («Nessuno» accessibile)",
    ""
    ),
    "2026-10-08|11:57|Swipe article configurable: favoris (defaut), lu/non-lu, partager, Instapaper, aucun" to ChangelogTranslation(
    "Swipe dell'articolo configurabile: preferiti (predefinito), letto/non letto, condividi, Instapaper, nessuno",
    ""
    ),
    "2026-10-08|11:50|Comptes: 3 sections (agregateur + Vos comptes, RSS locaux, services tiers)" to ChangelogTranslation(
    "Account: 3 sezioni (aggregatore + I tuoi account, RSS locali, servizi di terze parti)",
    ""
    ),
    "2026-10-08|11:40|Comptes: Feedly/RSS d'abord, comptes tiers (Inoreader, Instapaper) ensuite" to ChangelogTranslation(
    "Account: prima Feedly/RSS, poi gli account di terze parti (Inoreader, Instapaper)",
    ""
    ),
    "2026-10-08|09:27|Instapaper: compte dans Comptes + envoi via raccourci (Simple API)" to ChangelogTranslation(
    "Instapaper: account in Account + invio tramite scorciatoia (Simple API)",
    ""
    ),
    "2026-10-08|00:42|Listes: indicateur visuel de position verticale" to ChangelogTranslation(
    "Elenchi: indicatore visivo della posizione verticale",
    ""
    ),
    "2026-10-08|00:23|Accueil: logo + boutons haut/bas; article: swipe precedent/suivant" to ChangelogTranslation(
    "Home: logo + pulsanti su/giù; articolo: swipe precedente/successivo",
    ""
    ),
    "2026-10-08|00:00|Tailles texte: 100% = ancien 125% (menu) et 110% (accueil)" to ChangelogTranslation(
    "Dimensioni testo: 100% = vecchio 125% (menu) e 110% (home)",
    ""
    ),
    "2026-10-07|23:43|Sync: indicateur compteur + Worker + repli sans animations; lu/non-lu sans flash; taille texte Accueil; message fin Synchronisation terminée" to ChangelogTranslation(
    "Sincronizzazione: indicatore contatore + Worker + fallback senza animazioni; letto/non letto senza flash; dimensione testo Home; messaggio finale «Sincronizzazione completata»",
    ""
    ),
    "2026-10-07|22:45|Theme: fond jour defaut #D0D0CE" to ChangelogTranslation(
    "Tema: sfondo chiaro predefinito #D0D0CE",
    ""
    ),
    "2026-10-07|22:42|Sessions auto: readability, filtre non-lus, entites HTML, divers UI" to ChangelogTranslation(
    "Sessioni automatiche: readability, filtro non letti, entità HTML, varie UI",
    ""
    ),
    "2026-10-07|22:37|Theme: fond jour defaut #FAFAFA, parseHexColor corrige (plantage picker)" to ChangelogTranslation(
    "Tema: sfondo chiaro predefinito #FAFAFA, parseHexColor corretto (crash del picker)",
    ""
    ),
    "2026-10-07|00:17|Readability Frandroid: conteneurs explicites + anti-bruit tolerant; masque source en flux mono-site; version en bas du drawer" to ChangelogTranslation(
    "Readability Frandroid: contenitori espliciti + anti-rumore tollerante; fonte nascosta nei feed mono-sito; versione in fondo al drawer",
    ""
    ),
    "2026-10-07|00:03|Filtre non-lus: l'oeil masque les lus collants; titre article -> navigateur externe; decode entites HTML des titres" to ChangelogTranslation(
    "Filtro non letti: l'occhio nasconde i letti fissi; titolo dell'articolo -> browser esterno; decodifica delle entità HTML nei titoli",
    ""
    ),
    "2026-10-06|23:31|Feedly: connexion via OAuth PKCE, echange du code intercepte" to ChangelogTranslation(
    "Feedly: accesso via OAuth PKCE, scambio del codice intercettato",
    ""
    ),
    "2026-10-06|21:58|Nettoyage: supprime le code mort (requetes, providers, VM, worker)" to ChangelogTranslation(
    "Pulizia: rimosso il codice morto (query, provider, VM, worker)",
    ""
    ),
    "2026-10-06|02:27|Offline: miniatures d'articles en local (ThumbStore)" to ChangelogTranslation(
    "Offline: miniature degli articoli in locale (ThumbStore)",
    "ThumbStore: un file per URL (SHA-1), decodifica sottocampionata al formato magazine (larghezza schermo x 180dp), JPEG q85, trasparenza appiattita sul bianco, gc orfani/.tmp ; imageCached sopravvive a upsertArticles (REPLACE) tramite thumbFlagsOf, syncThumbs dopo syncDown/readLater/backfill/eliminazione account, semaforo 4, rispetto di Immagini offline e solo Wi-Fi ; SyncWorker prefetch Coil sostituito da repo.syncThumbs ; cacheSize include le miniature, clearCache/clearImages azzerano il monitoraggio ; UI: miniature magazine/card/lista servite dal file locale (thumbModel), tap su favicon/miniatura = letto/non letto nelle 4 viste (leadTap, altrimenti apre l'articolo), opzione spostata in cima alle impostazioni con spiegazione ; DAO: pendingThumbUrls/allThumbUrls/markThumbCached/resetThumbsCached, prune restituisce Int ; 3 test ThumbStore"
    ),
    "2026-10-06|01:35|Backup: sortOrder dossiers/flux, file restauree non exportee, setByName sur" to ChangelogTranslation(
    "Backup: sortOrder di cartelle/feed, coda ripristinata non esportata, setByName sicuro",
    "export/import di categories+subscriptions con sortOrder (fallback 0), RESTORED_STARRED in NON_EXPORTED_PREFS, l'import filtra i tipi sconosciuti e conta solo le scritture riuscite, coda ripristinata intatta se il backup è senza preferiti, PrefEntry.LongPref per last_sync_at, setByName restituisce Boolean (cast sicuro, Int/Long interoperabili), 2 test unitari"
    ),
    "2026-10-06|01:24|UI compact: meta calee sur le titre, etoile de swipe superposee au bouton" to ChangelogTranslation(
    "UI compatta: meta allineata al titolo, stella dello swipe sovrapposta al pulsante",
    "favicon 24dp in un riquadro cliccabile da 28dp, rientro meta 36dp + fine sul pulsante, SwipeToStar(starEnd, metaH), MetaLine alpha 0.7 e interlinea ridotta, spazio 8dp prima di ogni intestazione di giorno, AGENTS.md: pilotaggio ADB/UIAutomator"
    ),
    "2026-10-06|00:44|UI: tap favicon/avatar pour marquer lu/non-lu (pref tap_favicon_read)" to ChangelogTranslation(
    "UI: tap su favicon/avatar per segnare letto/non letto (pref tap_favicon_read)",
    "compatta: favicon cliccabile allineato al titolo, meta indentata, titolo non in grassetto ; lista: immagine cliccabile, maxLines 3 ; Preferiti: scope bar in due chip ; aggiunto AGENTS.md (note per gli agenti)"
    ),
    "2026-10-05|23:24|Ajout pref tap_favicon_read (tap favicon = marquer lu), exposee dans PressVM" to ChangelogTranslation(
    "Aggiunta pref tap_favicon_read (tap sul favicon = segna letto), esposta in PressVM",
    ""
    ),
    "2026-10-05|01:09|Fix: favScopeArg retourne une portee vide pour le flux ordinaire (ne filtre plus sur starred)" to ChangelogTranslation(
    "Fix: favScopeArg restituisce un ambito vuoto per il feed normale (non filtra più su starred)",
    ""
    ),
    "2026-10-05|00:56|Initial commit" to ChangelogTranslation(
    "Commit iniziale",
    ""
    ),
)
