# Registro delle modifiche

## 1.2.0 - 15 dicembre 2026

Versione presentata per la prevalutazione: 63 test automatici, migrazioni V1-V6, TC-ACN v2.0 (4/21/219) con 17 discrepanze.

### Aggiornamento della tassonomia alla v2.0 (28/11/2026)
- **TC-ACN v2.0 caricata**: la verifica sul portale ACN (fase F10 anticipata) ha rilevato che il documento vigente e' la versione 2.0 (novembre 2025): 4 macrocategorie, 21 predicati, 219 valori (la v1.0, novembre 2024, dichiarava 4/22/144). La nuova versione e' caricata come cartella `src/main/resources/taxonomy/tc-acn-acq-20261128` (manifest, nodes.csv con 244 nodi, discrepancies.csv con 17 voci), senza modifiche al codice; la v1.0 resta per le classificazioni gia' registrate.
- **Codici ufficiali v2.0**: i codici dei valori usano il separatore underscore (es. `BC:IM_AV`) e i sotto-predicati di Involved Asset sono codificati nel codice (es. `AC:IN_SW-OS_FW`): aggiornati schema JSON, requisiti di classificazione, suggerimento transfrontaliero, scenario e test.
- **Tabella delle discrepanze**: da 14 a 17 voci (nuove voci RISTRUTTURAZIONE, sotto-predicati AC:IN, VERSIONE); la voce MISP in ADR-07 e' stata corretta: il namespace MISP riflette la v2.0 del documento ufficiale.
- **PDF ufficiale archiviato**: `docs/tassonomia-acn/ACN_Tassonomia_Cyber_CLEAR_2026-11-28.pdf` con modulo di verifica compilato (`docs/tassonomia-acn/verifica.md`).

### Correzioni dopo la 1.1.0 (28/11/2026)
- **Immutabilita' delle bozze sostituite**: il trigger di V2 lasciava cancellare con SQL diretto una bozza SOSTITUITA (il ramo DELETE precedeva il controllo); correzione con la migrazione V6 e nuovo test (`ImmutabilityDeleteIT`).
- **Termine della relazione finale ricalcolato alla trasmissione**: se l'incidente si conclude oltre "notifica + 1 mese", la bozza conservava il termine originario e una trasmissione legalmente in termine risultava "oltre il termine" (art. 25 c. 5 lett. e); ora il termine viene ricalcolato alla trasmissione e la risoluzione dichiarata nella relazione finale deve coincidere con quella registrata sull'incidente (nuovi test `FinalReportDeadlineIT`).
- **Dedup della classificazione indipendente dall'ordine**: ri-inviare le stesse fattispecie IS in ordine diverso creava una revisione spuria; le fattispecie sono ora ordinate in modo canonico (nuovo test in `LifecycleRulesIT`).
- **Data dictionary**: rimosso lo stato inesistente REGISTRATO dal commento di `incident.status` (migrazione V6).
- Test automatici: quattro nuovi test (il totale aggiornato e' nel rapporto di build).

### Interfaccia
- **Bootstrap 5.3** come base grafica di tutte le pagine (barra di navigazione con menu a scomparsa, card, tabelle responsive, form, avvisi, badge di stato, percorso di navigazione). CSS e script sono serviti dall'applicazione stessa come WebJar (`/webjars/bootstrap/**`), senza CDN.
- `app.css` ridotto alle sole personalizzazioni (colori istituzionali, stati di dominio, matrice, albero della tassonomia).
- **Etichette leggibili per gli stati** ("Trasmesso in termine" al posto di `TRASMESSO_IN_TERMINE`): solo nell'interfaccia, i dati (DB, JSON, API) non cambiano.
- **Messaggio di errore accanto al campo** nella compilazione dei documenti, oltre al riepilogo in alto; campi non modificabili con sfondo grigio.
- Schermate in `docs/screenshots/` rigenerate.

### Sicurezza
- **Content-Security-Policy senza deroghe**: eliminati tutti gli attributi `style` dai template e tolto `'unsafe-inline'` da `style-src`. La deroga resta solo per Swagger UI (`/swagger-ui/**`), componente di terze parti che applica stili in linea; un nuovo test verifica che le pagine non contengano stili ne' script in linea.
- Le pagine autenticate caricano un solo script, quello di Bootstrap per il menu a scomparsa (file esterno della stessa origine); la pagina di accesso resta senza script.

### Configurazione
- Porta del PostgreSQL incorporato configurabile con `NIS2_EMBEDDED_PG_PORT` (profilo `demo`): si possono avviare piu' istanze dimostrative sulla stessa macchina.

## 1.1.0 - revisione dell'11 novembre 2026

Revisione completa del progetto rispetto alla traccia PW 29 e ai criteri di valutazione.

### Difetti corretti
- **Tabella delle discrepanze**: in quattro righe (BC:SE, *:OT, TA:AD, livelli) un separatore errato fondeva adattamento e motivazione; il testo corrotto compariva nell'interfaccia e nell'elaborato.
- **Discrepanze dichiarate ma non implementate**: il suggerimento del possibile impatto transfrontaliero a partire da BC:VG e il rimando al predicato omonimo per i valori duplicati erano descritti nella tabella ma assenti nel codice. Ora sono implementati e verificati.
- **CSRF sulle API**: la sessione del browser autenticava anche `/api/**`, dove il token CSRF era disattivato (vedi ADR-11).
- **401 delle API sostituito da un rinvio al login** su server reale (difetto invisibile ai test con MockMvc).
- **Codice incidente duplicato** con registrazioni contemporanee (vedi ADR-13).
- **Riclassificazione dopo la relazione finale**: veniva accettata e restava non comunicata; ora e' rifiutata.
- **Rapporto di build**: riportava una riga di configurazione dell'ambiente al posto della versione di Java.

### Miglioramenti
- Migrazione a **Spring Boot 4.1.2** (la linea 3.5 e' fuori supporto open source dal 30/06/2026), Jackson 3, Hibernate 7, springdoc 3.
- Tabella delle discrepanze da 12 a **14 voci**: terza duplicazione TT:IG:SO / TT:SO e omonimie BC:IM:AV, BC:IM:DE, individuate da un controllo automatico sui dati.
- Nessuna credenziale predefinita fuori dai profili dimostrativi; Content-Security-Policy; cookie `SameSite=Strict`; pagina di errore dedicata.
- Validazione dei JSON esportati rispetto allo schema pubblicato; formato del JSON indipendente dalla piattaforma.
- Jar eseguibile da 153 MB a 73 MB (PostgreSQL incorporato opzionale); PDFBox 2.0.37.
- **Maven Wrapper**, `.gitattributes`, integrazione continua con **GitHub Actions**, copertura dei test con **JaCoCo**, rapporto di build senza dipendenze esterne (`java scripts/RapportoBuild.java`).
- Terminologia allineata alle determinazioni ACN: chi notifica e' il *referente CSIRT*, designato dal punto di contatto (migrazione V5).
- Test automatici da 38 a **58** (59 con il controllo della CSP aggiunto dalla nuova interfaccia, vedi sopra).

## 1.0.0 - 28 ottobre 2026
Prima versione completa: flusso dei tre adempimenti, regole di significativita' a dati, tassonomia versionata,
riclassificazione tardiva, matrice dei campi generata dal codice, export PDF e JSON.
