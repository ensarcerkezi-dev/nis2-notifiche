# Registro delle decisioni architetturali (ADR)

Formato: contesto, decisione, alternative valutate e **scartate** con motivazione, conseguenze.

## ADR-01 - Interfaccia web server-side (Thymeleaf) invece di una SPA
- **Contesto**: compilazione guidata di tre moduli da parte di pochi operatori, sotto pressione temporale; la logica di obbligatorieta' deve stare sul server.
- **Decisione**: Spring MVC + Thymeleaf; il form e' generato dal catalogo dei campi (`FieldCatalog`), quindi UI, validazione e matrice condividono la stessa fonte.
- **Scartate**: *SPA Angular/React* - seconda build (npm), duplicazione delle regole di obbligatorieta' nel client, superficie d'attacco maggiore (token, CORS) a fronte di nessun requisito di interattivita' avanzata. *JSF/PrimeFaces* - stato di sessione pesante e minore diffusione.
- **Conseguenze**: avvio con un solo comando; le API REST restano disponibili per integrazioni future (SIEM, ticketing).

## ADR-02 - Spring MVC invece di Apache Struts 2
- **Contesto**: lo stack storico di CWBI include Struts 2.
- **Decisione**: Spring Boot / Spring MVC.
- **Scartata**: *Struts 2* - storia di vulnerabilita' critiche di tipo RCE nel binding dei parametri (es. CVE-2017-5638, CVE-2023-50164) poco compatibile con un sistema di sicurezza; integrazione meno naturale con Spring Security, Bean Validation per gruppi e Spring Data; la traccia indica esplicitamente Spring Boot.
- **Conseguenze**: competenze Struts riusabili solo concettualmente (MVC, interceptor ~ filtri di sicurezza).

## ADR-03 - Schema governato da Flyway, Hibernate in modalita' `validate`
- **Decisione**: DDL scritto a mano in migrazioni versionate (V1 schema, V2 trigger, V3 contesto e regole, V4 criterio economico, V5 terminologia); Hibernate verifica all'avvio che le entita' coincidano con il DDL.
- **Scartate**: *`ddl-auto=update`* - schema non riproducibile, nessun controllo su trigger, indici parziali, commenti; *MyBatis/JDBC puro* - piu' codice ripetitivo, senza vantaggi per un modello di dimensioni ridotte.
- **Conseguenze**: ER diagram e data dictionary sono generati dal catalogo PostgreSQL e coincidono per costruzione con il DDL (test `SchemaDocumentationIT`).

## ADR-04 - Contenuto del documento come JSON in colonna `text`, con impronta SHA-256
- **Decisione**: il contenuto compilato e' una colonna `payload` (JSON) per documento; alla trasmissione si congelano JSON e PDF con le rispettive impronte.
- **Scartate**: *una colonna per campo* - ogni modifica normativa del modulo richiederebbe una migrazione e romperebbe il riuso dei dati fra adempimenti; *`jsonb`* - PostgreSQL normalizza chiavi e spazi, quindi i byte restituiti non coincidono con quelli firmati: l'impronta non sarebbe verificabile.
- **Conseguenze**: interrogazioni sui singoli campi meno efficienti (accettabile: volumi minimi).

## ADR-05 - Immutabilita' per versioni append-only + trigger DB
- **Decisione**: documenti e revisioni di classificazione non si aggiornano mai dopo l'invio; una riclassificazione crea una nuova revisione e nuove versioni delle bozze. L'immutabilita' e' imposta dal servizio **e** da trigger PostgreSQL (`NIS2-IMMUTABLE`).
- **Scartate**: *event sourcing completo* (Axon o simili) - complessita' sproporzionata, curva di apprendimento, ricostruzione delle proiezioni; *aggiornamento in place con tabella di audit* - l'evidenza di cosa e' stato trasmesso dipenderebbe dalla correttezza del codice di audit.
- **Conseguenze**: difesa in profondita' (anche un accesso SQL diretto non altera un documento trasmesso); crescita lineare dei dati, irrilevante.

## ADR-06 - Regole di significativita' come dati, motore minimale in Java
- **Decisione**: tabelle `rule_set` / `significance_rule` / `rule_condition` (AND fra condizioni, OR fra regole) valutate da `SignificanceEngine`, classe pura testabile senza Spring; ogni valutazione e' storicizzata con spiegazione.
- **Scartate**: *Drools/KIE* - DSL da apprendere e manutenere, overhead rilevante per una decina di regole a soglia; *regole cablate nel codice (if/else)* - ogni ritaratura delle soglie richiederebbe un rilascio; *espressioni SpEL in tabella* - potenti ma rischiose (iniezione di espressioni) e poco leggibili per un revisore non tecnico.
- **Conseguenze**: soglie modificabili con una migrazione; espressivita' limitata (niente OR dentro una regola: si esprime con due regole).

## ADR-07 - Tassonomia caricata da file versionati (manifest + CSV)
- **Decisione**: ogni versione e' una cartella con `manifest.json`, `nodes.csv`, `discrepancies.csv`; l'import verifica i conteggi dichiarati dal documento ufficiale e non altera mai versioni gia' importate.
- **Scartate**: *INSERT in migrazione Flyway* - un aggiornamento della tassonomia diventerebbe un rilascio applicativo; *import del machine-tag MISP `acn` come fonte* - utile solo come riscontro indipendente: riflette la v2.0 del documento ACN (21 predicati, 219 valori), mentre la prima trascrizione del progetto era basata sulla v1.0 (novembre 2024, 4/22/144); l'allineamento alla v2.0 del 28/11/2026 ha confermato la corrispondenza fra MISP e documento ufficiale vigente.
- **Conseguenze**: aggiornabile senza modifiche al codice (cartella esterna `NIS2_TAXONOMY_DIR` + endpoint di reload).

## ADR-08 - Test su PostgreSQL reale invece di H2
- **Decisione**: test d'integrazione su PostgreSQL incorporato (zonky) o esterno (`NIS2_TEST_JDBC_URL`).
- **Scartate**: *H2 in modalita' PostgreSQL* - non esegue i trigger PL/pgSQL ne' gli indici parziali, proprio i meccanismi da dimostrare; *Testcontainers* - richiede Docker sulla macchina di valutazione.

## ADR-09 - PDF con OpenHTMLtoPDF da template XHTML
- **Contesto**: i tre adempimenti vanno prodotti in formato stampabile (PDF) e strutturato (JSON) dallo stesso contenuto; alla trasmissione il PDF viene congelato con la relativa impronta SHA-256, quindi la resa deve essere stabile e riproducibile su ogni piattaforma.
- **Decisione**: generazione del PDF con OpenHTMLtoPDF a partire da un template XHTML processato con Thymeleaf (lo stesso motore dell'interfaccia), font incorporati (DejaVu) e fogli di stile dedicati alla stampa.
- **Scartate**: *JasperReports* - designer dedicato e template binari poco leggibili in revisione; *iText 7* - licenza AGPL incompatibile con un prodotto consegnato a un cliente.
- **Conseguenze**: un unico linguaggio di template per interfaccia e PDF, template revisionabile come testo; OpenHTMLtoPDF non supporta alcune funzioni CSS avanzate, non necessarie per i moduli richiesti.

## ADR-10 - Spring Boot 4.1 (Java 21): migrazione dalla linea 3.5
- **Contesto**: la prima versione usava Spring Boot 3.5.16, scelta come "linea matura". La revisione del progetto ha rilevato che il supporto open source della linea 3.5 e' terminato il 30 giugno 2026 (3.5.16 e' l'ultimo rilascio gratuito): da quella data le vulnerabilita' non vengono piu' corrette. Per un'applicazione che gestisce incidenti di sicurezza e che viene consegnata nel febbraio 2027 non e' una base accettabile.
- **Decisione**: migrazione a Spring Boot 4.1.2 (Spring Framework 7, Spring Security 7, Hibernate 7, Jackson 3), linea con supporto open source fino a meta' 2027. Interventi: starter modulari (`webmvc`, `flyway`, starter di test per tecnologia), Jackson 3 (`tools.jackson`, `JsonMapper` immutabile), springdoc 3. I 38 test preesistenti sono passati senza modifiche di comportamento.
- **Scartate**: *restare su 3.5.16* - nessuna correzione di sicurezza futura; *Spring Boot 4.0* - supporto open source in scadenza a dicembre 2026, prima della consegna; *modulo di compatibilita' Jackson 2* - soluzione dichiarata transitoria, avrebbe solo rinviato l'intervento.
- **Conseguenze**: il formato del JSON esportato e' stato fissato esplicitamente (indentazione, fine riga LF, separatori) perche' non dipenda dai valori predefiniti di Jackson ne' dal sistema operativo: le impronte SHA-256 restano confrontabili fra piattaforme.

## ADR-11 - Due catene di filtri di sicurezza: interfaccia con sessione e CSRF, API senza stato
- **Contesto**: nella prima versione un'unica catena accettava il cookie di sessione anche sulle API, dove la protezione CSRF era disattivata. Una pagina ostile visitata dal referente CSIRT autenticato avrebbe potuto inviare `POST /api/v1/documents/{id}/transmit` e far trasmettere un documento, operazione irreversibile.
- **Decisione**: `/api/**` e' senza stato (HTTP Basic a ogni richiesta, nessuna sessione letta o creata); l'interfaccia usa sessione, token CSRF, cookie `SameSite=Strict` e Content-Security-Policy senza script ne' stili in linea (nessuna deroga `'unsafe-inline'`; Bootstrap 5 e' servito dall'applicazione come WebJar, senza CDN). Le pagine scaricano PDF e JSON da endpoint propri dell'interfaccia.
- **Scartate**: *CSRF attivo anche sulle API* - costringerebbe i client machine-to-machine (SIEM, ticketing) a gestire token pensati per i browser; *JWT/OAuth2 resource server* - corretto in esercizio, ma richiede un identity provider che il contesto dimostrativo non ha (resta lo sviluppo naturale insieme all'integrazione con l'IdP aziendale); *sola intestazione SameSite* - difesa utile ma dipendente dal browser, non sufficiente da sola.
- **Conseguenze**: test dedicati (`SecurityHardeningIT`, `HttpContractIT` su server HTTP reale). Il test su server reale ha rivelato un secondo difetto, invisibile a MockMvc: il 401 delle API veniva sostituito da un rinvio alla pagina di login.

## ADR-12 - Nessuna credenziale predefinita fuori dai profili dimostrativi
- **Contesto**: le password dimostrative erano il valore predefinito della configurazione: un'installazione che dimenticasse di sovrascriverle sarebbe partita con `referente/referente`.
- **Decisione**: senza `NIS2_OPERATORE_PASSWORD` e `NIS2_REFERENTE_PASSWORD` l'applicazione non parte (errore esplicito); le password dimostrative esistono solo nei profili `demo`, `seed` e `test`, con avviso nel log, e la pagina di login le mostra solo in quel caso. Le password configurate sono cifrate con BCrypt all'avvio.
- **Scartate**: *password casuale generata all'avvio e scritta nel log* (come fa Spring Boot per l'utente predefinito) - scomoda per due utenti con ruoli diversi e fragile con piu' istanze; *mantenere i valori predefiniti con un avviso* - un avviso nel log non impedisce l'errore.

## ADR-13 - Codice incidente serializzato con lock consultivo di PostgreSQL
- **Contesto**: il codice `INC-AAAA-NNNN` deriva dal numero di incidenti dell'anno; due registrazioni contemporanee leggevano lo stesso conteggio e una falliva sul vincolo di unicita' (difetto riprodotto da `ConcurrentRegistrationIT`: 7 registrazioni su 8 fallite).
- **Decisione**: `pg_advisory_xact_lock` sulla chiave dell'anno all'inizio della registrazione; il lock si rilascia al commit.
- **Scartate**: *sequence di database* - non riparte a ogni anno e lascia buchi dopo un rollback, mentre un registro di incidenti con numeri mancanti genera domande in audit; *ritentare dopo la violazione di unicita'* - con Hibernate la transazione e' ormai marcata per il rollback e l'intero caso d'uso andrebbe ripetuto; *`SELECT ... FOR UPDATE` su una tabella contatore* - equivalente, ma richiede una tabella e una migrazione in piu'.

## ADR-14 - PostgreSQL incorporato come dipendenza opzionale
- **Contesto**: il jar eseguibile pesava 153 MB, di cui circa 75 MB di binari PostgreSQL per quattro piattaforme, usati solo dal profilo dimostrativo e dai test.
- **Decisione**: dipendenza `optional`: resta disponibile per `./mvnw spring-boot:run` (profilo `demo`) e per i test, ma non entra nel jar e nell'immagine Docker (ora 71 MB), che in esercizio usano un PostgreSQL esterno.
- **Scartate**: *scope `test`* - toglierebbe l'avvio dimostrativo con un solo comando, utile a chi valuta il progetto; *profilo Maven dedicato* - piu' configurazione per lo stesso risultato.
