# Registro delle modifiche

## Non rilasciato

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
- Jar eseguibile da 153 MB a 71 MB (PostgreSQL incorporato opzionale); PDFBox 2.0.37.
- **Maven Wrapper**, `.gitattributes`, integrazione continua con **GitHub Actions**, copertura dei test con **JaCoCo**, rapporto di build senza dipendenze esterne (`java scripts/RapportoBuild.java`).
- Terminologia allineata alle determinazioni ACN: chi notifica e' il *referente CSIRT*, designato dal punto di contatto (migrazione V5).
- Test automatici da 38 a **58**.

## 1.0.0 - 28 ottobre 2026
Prima versione completa: flusso dei tre adempimenti, regole di significativita' a dati, tassonomia versionata,
riclassificazione tardiva, matrice dei campi generata dal codice, export PDF e JSON.
