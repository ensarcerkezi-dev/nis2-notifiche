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
- Documenti in formato **stampabile (PDF)** e **strutturato (JSON**, schema in `docs/schema-notifica.json`), congelati alla trasmissione con impronta SHA-256.
- **Riclassificazione tardiva**: nuove revisioni append-only, documenti trasmessi immutabili (anche via trigger PostgreSQL), relazione finale con classificazione precedente/nuova, momento e motivazione.
- Calcolo dei termini e dashboard delle scadenze; registro di audit append-only; ruoli OPERATORE / REFERENTE CSIRT.
- Tassonomia **versionata e aggiornabile senza modifiche al codice**.

## Requisiti
- JDK 21, Maven 3.9+ (oppure Docker).

## Avvio rapido (nessun DB da installare)
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=demo,seed
```
Il profilo `demo` avvia un PostgreSQL incorporato (porta 54329), `seed` carica tre scenari dimostrativi.
Aprire http://localhost:8080 - utenti: `operatore`/`operatore`, `referente`/`referente`.
API: http://localhost:8080/swagger-ui.html

> Nota: PostgreSQL incorporato non puo' essere eseguito come utente root (vincolo di `initdb`).

## Avvio con Docker
```bash
docker compose up --build
```

## Avvio con un PostgreSQL esistente
```bash
export NIS2_DB_URL=jdbc:postgresql://localhost:5432/nis2 NIS2_DB_USER=nis2 NIS2_DB_PASSWORD=nis2
mvn -DskipTests package && java -jar target/nis2-notifiche-1.0.0.jar
```
Flyway crea lo schema all'avvio; la tassonomia viene importata dai file in `src/main/resources/taxonomy`.

## Build e test
```bash
mvn clean verify                     # 38 test su PostgreSQL incorporato
python3 scripts/rapporto_build.py    # rapporto della build in docs/rapporto-build.md
NIS2_TEST_JDBC_URL=jdbc:postgresql://localhost:5432/nis2test mvn clean verify   # PostgreSQL esterno
```
I test generano in `docs/generated/` gli artefatti allegati alla relazione:

| File | Contenuto |
|---|---|
| `matrice-campi.md` | matrice campo/adempimento generata dal codice (deve coincidere con `docs/matrice-campi.md`) |
| `conteggio-tassonomia.txt` | output della query di conteggio (4 / 22 / 144) |
| `traccia-riclassificazione.md` | traccia dello scenario con stati e identificativi di versione prima/dopo |
| `scenario-*.pdf`, `scenario-*.json` | documenti trasmessi nello scenario |
| `soglia-sopra.txt`, `soglia-sotto.txt` | spiegazione delle due valutazioni di soglia |
| `verifica-regole.md` | ogni regola attiva verificata appena sopra e appena sotto soglia |
| `verifica-tassonomia.txt` | controlli strutturali della tassonomia caricata |
| `er-diagram.mmd`, `dizionario-dati.md` | ER diagram e data dictionary estratti dal catalogo PostgreSQL |

## Struttura
```
src/main/java/it/cwbi/nis2
  domain/       entita' JPA ed enum (Incident, NotificationDocument, IncidentClassification, ...)
  repository/   Spring Data JPA
  service/      logica: significativita', documenti, classificazione, termini, export
  validation/   gruppi di validazione per adempimento, vincoli condizionali
  web/api       controller REST (/api/v1)        web/ui  controller Thymeleaf
  demo/         dati dimostrativi (profilo seed)
src/main/resources
  db/migration  Flyway V1 schema, V2 trigger di immutabilita', V3 contesto CSE e regole
  taxonomy/     tassonomie versionate (manifest + CSV)
docs/           ADR, schema JSON, architettura, matrice, artefatti generati, screenshot
```

## Aggiornare la tassonomia
Vedi `taxonomy-updates/README.md`.
