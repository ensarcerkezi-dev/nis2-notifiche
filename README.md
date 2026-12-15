# NIS2 Notifiche

Web application full stack in Java per la redazione e la gestione delle notifiche di **incidente
significativo** da trasmettere al **CSIRT Italia** (art. 25 D.Lgs. 138/2024), con classificazione
vincolata alla **Tassonomia Cyber ACN** e alle fattispecie di incidente significativo di base
(Determinazione ACN n. 379907/2025).

Project work - Universita' Telematica Pegaso, CdS L-31, PW 29.
Caso di studio: CSE - Consorzio Servizi Bancari (soggetto essenziale NIS2, MSP), servizio VOP
realizzato da CWBI. **Tutti i dati sono simulati.**

## Funzionalita'
- Registrazione eventi e **valutazione di significativita'** con regole a dati versionate (insieme CSE-2026.2, 10 regole; soglie da Reg. es. (UE) 2024/2690 e Det. ACN 379907/2025 + soglie contestuali per VOP e SCT Inst): solo gli incidenti sopra soglia attivano il flusso.
- Compilazione guidata dei tre adempimenti (pre-notifica 24h, notifica 72h, relazione finale 1 mese), con **salvataggio in bozza**, **riuso dei dati** fra adempimenti e campi bloccati dopo l'invio.
- **Validazione lato server differenziata** per adempimento (Bean Validation per gruppi) e **matrice campi generata dal codice**.
- Documenti in formato **stampabile (PDF)** e **strutturato (JSON**, schema in `docs/schema-notifica.json`, verificato da un test), congelati alla trasmissione con impronta SHA-256.
- **Riclassificazione tardiva**: nuove revisioni append-only, documenti trasmessi immutabili (anche via trigger PostgreSQL), relazione finale con classificazione precedente/nuova, momento e motivazione.
- Calcolo dei termini e dashboard delle scadenze; registro di audit append-only; ruoli OPERATORE / REFERENTE CSIRT.
- Tassonomia **versionata e aggiornabile senza modifiche al codice**, con tabella delle discrepanze (17 voci) verificata automaticamente sui dati.
- **Sicurezza**: interfaccia con sessione, token CSRF e Content-Security-Policy; API REST senza stato con HTTP Basic; nessuna credenziale predefinita fuori dai profili dimostrativi (vedi `docs/sicurezza.md`).

## Requisiti
- JDK 21. Maven non va installato: il repository contiene il **Maven Wrapper** (`mvnw`, `mvnw.cmd`), che scarica la versione corretta al primo uso.
- In alternativa: Docker.

Su Windows usare `mvnw.cmd` al posto di `./mvnw` (in PowerShell: `.\mvnw.cmd`).

## Avvio rapido (nessun DB da installare)
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo,seed
```
Il profilo `demo` avvia un PostgreSQL incorporato (porta 54329, modificabile con `NIS2_EMBEDDED_PG_PORT`), `seed` carica tre scenari dimostrativi.
Per una seconda istanza sulla stessa macchina: `PORT=8081 NIS2_EMBEDDED_PG_PORT=54330 ./mvnw spring-boot:run -Dspring-boot.run.profiles=demo,seed`.
Aprire http://localhost:8080 - utenti dimostrativi: `operatore`/`operatore`, `referente`/`referente`.
API: http://localhost:8080/swagger-ui.html (pulsante *Authorize*, HTTP Basic).

> Il PostgreSQL incorporato non puo' essere eseguito come utente root (vincolo di `initdb`) ed e' disponibile
> solo con `spring-boot:run` e nei test: non fa parte del jar eseguibile.

## Tour guidato (5 minuti)
Dopo l'avvio con il profilo `demo,seed` ci sono gia' tre scenari dimostrativi. Percorso tipo:
1. Accedi come `operatore`/`operatore` e apri **Registra evento**: compila le grandezze di impatto e salva; se l'evento supera una soglia, il flusso di notifica si attiva da solo (dashboard).
2. Esci e accedi come `referente`/`referente`: apri l'incidente e **classifica** l'evento con la tassonomia ACN (fattispecie IS + valori TC-ACN).
3. Torna come operatore: compila e salva la **pre-notifica** (bozza), poi il referente la trasmette; lo stesso per **notifica** e **relazione finale**, con i campi gia' precompilati dal documento precedente.
4. Prova la **riclassificazione** dopo un invio: i documenti trasmessi restano immutati (verifica l'impronta SHA-256 nella pagina del documento), le bozze vengono sostituite da nuove versioni e la relazione finale espone precedente/nuova/momento/motivazione.
5. Scarica **PDF e JSON** dei documenti e consulta **Matrice campi**, **Regole** e **Tassonomia** nel menu di amministrazione.
Le schermate di riferimento sono in `docs/screenshots/` (numerazione 01-10).

## Avvio con Docker
```bash
docker compose up --build
```
PostgreSQL 16 + applicazione con i dati dimostrativi. Per ripartire da un database vuoto: `docker compose down -v`.

## Avvio con un PostgreSQL esistente
```bash
export NIS2_DB_URL=jdbc:postgresql://localhost:5432/nis2 NIS2_DB_USER=nis2 NIS2_DB_PASSWORD=nis2
export NIS2_OPERATORE_PASSWORD='...' NIS2_REFERENTE_PASSWORD='...'
./mvnw -DskipTests package && java -jar target/nis2-notifiche.jar
```
Flyway crea lo schema all'avvio; la tassonomia viene importata dai file in `src/main/resources/taxonomy`.
**Senza le due password l'applicazione non parte**: fuori dai profili `demo` e `seed` non esistono credenziali
predefinite. Le password sono cifrate con BCrypt all'avvio.

| Variabile | Significato | Predefinito |
|---|---|---|
| `NIS2_DB_URL`, `NIS2_DB_USER`, `NIS2_DB_PASSWORD` | connessione PostgreSQL | `localhost:5432/nis2`, `nis2`, `nis2` |
| `NIS2_OPERATORE_PASSWORD`, `NIS2_REFERENTE_PASSWORD` | password dei due utenti | nessuno (obbligatorie) |
| `NIS2_COOKIE_SECURE` | cookie di sessione solo su HTTPS | `false` (impostare `true` in esercizio) |
| `NIS2_TAXONOMY_DIR` | cartella esterna con nuove versioni della tassonomia | vuoto |
| `PORT` | porta HTTP | `8080` |
| `NIS2_EMBEDDED_PG_PORT` | porta del PostgreSQL incorporato (solo profilo `demo`) | `54329` |

## Build e test
```bash
./mvnw clean verify                  # 63 test su PostgreSQL reale (incorporato) + rapporto di copertura
java scripts/RapportoBuild.java      # rapporto della build in docs/rapporto-build.md
NIS2_TEST_JDBC_URL=jdbc:postgresql://localhost:5432/nis2test ./mvnw clean verify   # PostgreSQL esterno
```
La stessa build viene eseguita a ogni push da GitHub Actions (`.github/workflows/build.yml`), che conserva
come artefatti le evidenze generate. Il rapporto di copertura e' in `target/site/jacoco/index.html`.

I test generano in `docs/generated/` gli artefatti allegati alla relazione:

| File | Contenuto |
|---|---|
| `matrice-campi.md` | matrice campo/adempimento generata dal codice (deve coincidere con `docs/matrice-campi.md`) |
| `conteggio-tassonomia.txt` | output della query di conteggio (4 / 21 / 219) |
| `verifica-tassonomia.txt` | controlli strutturali della tassonomia caricata |
| `verifica-discrepanze.txt` | voci DUPLICAZIONE e OMONIMIA della tabella confrontate con le sovrapposizioni rilevate sui dati |
| `traccia-riclassificazione.md` | traccia dello scenario con stati e identificativi di versione prima/dopo |
| `scenario-*.pdf`, `scenario-*.json` | documenti trasmessi nello scenario |
| `verifica-schema-json.txt` | validazione dei JSON esportati rispetto allo schema pubblicato |
| `soglia-sopra.txt`, `soglia-sotto.txt` | spiegazione delle due valutazioni di soglia |
| `verifica-regole.md` | ogni regola attiva verificata appena sopra e appena sotto soglia |
| `er-diagram.mmd`, `dizionario-dati.md`, `ddl-tabelle.txt` | ER diagram e data dictionary estratti dal catalogo PostgreSQL |

## Struttura
```
src/main/java/it/cwbi/nis2
  domain/       entita' JPA ed enum (Incident, NotificationDocument, IncidentClassification, ...)
  repository/   Spring Data JPA
  service/      logica: significativita', documenti, classificazione, termini, export
  validation/   gruppi di validazione per adempimento, vincoli condizionali
  config/       sicurezza (due catene di filtri), proprieta', orologio, OpenAPI
  web/api       controller REST (/api/v1)        web/ui  controller Thymeleaf
  demo/         dati dimostrativi (profilo seed)
src/main/resources
  db/migration  Flyway: V1 schema, V2 trigger di immutabilita', V3 contesto CSE e regole,
                V4 criterio economico (CSE-2026.2), V5 terminologia referente CSIRT,
                V6 immutabilita' delle bozze sostituite
  taxonomy/     tassonomie versionate (manifest + CSV)
docs/           ADR, sicurezza, schema JSON, architettura, matrice, artefatti generati, screenshot
.github/        integrazione continua (GitHub Actions)
```

## Documentazione
- `docs/decisioni-architetturali.md` - registro delle decisioni (14 ADR con le alternative scartate)
- `docs/sicurezza.md` - modello di sicurezza, minacce considerate e rischi residui
- `docs/tassonomia-acn/` - copia della tassonomia, stato delle verifiche e modulo di verifica alla consegna
- `CHANGELOG.md` - registro delle modifiche (versioni 1.1.0 e 1.2.0)

## Aggiornare la tassonomia
Vedi `taxonomy-updates/README.md`.
