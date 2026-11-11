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
- **Decisione**: DDL scritto a mano in migrazioni versionate (V1 schema, V2 trigger, V3 contesto e regole); Hibernate verifica all'avvio che le entita' coincidano con il DDL.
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
- **Scartate**: *INSERT in migrazione Flyway* - un aggiornamento della tassonomia diventerebbe un rilascio applicativo; *import del machine-tag MISP `acn`* - la versione pubblicata nel repository MISP non coincide con il documento ACN (21 predicati invece di 22, 219 valori invece di 144).
- **Conseguenze**: aggiornabile senza modifiche al codice (cartella esterna `NIS2_TAXONOMY_DIR` + endpoint di reload).

## ADR-08 - Test su PostgreSQL reale invece di H2
- **Decisione**: test d'integrazione su PostgreSQL incorporato (zonky) o esterno (`NIS2_TEST_JDBC_URL`).
- **Scartate**: *H2 in modalita' PostgreSQL* - non esegue i trigger PL/pgSQL ne' gli indici parziali, proprio i meccanismi da dimostrare; *Testcontainers* - richiede Docker sulla macchina di valutazione.

## ADR-09 - PDF con OpenHTMLtoPDF da template XHTML
- **Scartate**: *JasperReports* - designer dedicato e template binari poco leggibili in revisione; *iText 7* - licenza AGPL incompatibile con un prodotto consegnato a un cliente.

## ADR-10 - Spring Boot 3.5.x (Java 21) invece di Spring Boot 4.x
- **Contesto**: alla data di sviluppo sono disponibili Spring Boot 3.5.16 e 4.1.x.
- **Decisione**: 3.5.x, linea matura con Jackson 2, Hibernate 6.6 e Spring Security 6.
- **Scartata (per ora)**: *4.x* - richiede la migrazione a Jackson 3 e a Hibernate 7 e la modularizzazione degli starter; pianificata come evoluzione (vedi valutazione dei risultati).
