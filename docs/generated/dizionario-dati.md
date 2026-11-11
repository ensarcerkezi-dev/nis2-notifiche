# Data dictionary (generato dal catalogo PostgreSQL)

## audit_event

Registro append-only degli eventi rilevanti (tracciabilita)

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|---|---|---|
| id | bigint | no | PK | Chiave surrogata |
| incident_id | bigint | si | FK -> incident | Incidente di riferimento (NULL per eventi di sistema) |
| occurred_at | timestamptz | no |  | Istante dell'evento |
| actor | varchar(100) | no |  | Utente o componente che ha generato l'evento |
| event_type | varchar(40) | no |  | Tipo di evento (REGISTRAZIONE, VALUTAZIONE, TRASMISSIONE, RICLASSIFICAZIONE, ...) |
| details | text | no |  | Dettagli dell'evento |

## classification_value

Valore TC-ACN attribuito in una revisione di classificazione

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|---|---|---|
| id | bigint | no | PK | Chiave surrogata |
| classification_id | bigint | no | FK -> incident_classification | Revisione di classificazione |
| node_id | bigint | no | FK -> taxonomy_node | Valore della tassonomia (livello VALUE) |
| note | varchar(300) | si |  | Nota obbligatoria per i valori residuali (other) |

## critical_service

Servizio critico erogato dal soggetto NIS (contesto organizzativo)

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|---|---|---|
| id | bigint | no | PK | Chiave surrogata |
| code | varchar(20) | no |  | Codice del servizio (es. VOP, SCT_INST, HB) |
| name | varchar(150) | no |  | Denominazione del servizio |
| description | varchar(1000) | no |  | Descrizione e rilevanza del servizio |
| user_base | integer | no |  | Numero di utenti del servizio (base per le percentuali di impatto) |

## incident

Evento/incidente registrato e relative grandezze di impatto

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|---|---|---|
| id | bigint | no | PK | Chiave surrogata |
| code | varchar(20) | no |  | Codice leggibile (INC-AAAA-NNNN) |
| title | varchar(200) | no |  | Titolo sintetico |
| description | varchar(4000) | no |  | Descrizione dell'evento |
| service_id | bigint | no | FK -> critical_service | Servizio critico impattato |
| detected_at | timestamptz | no |  | Istante di rilevamento tecnico |
| aware_at | timestamptz | no |  | Istante in cui il soggetto e' venuto a conoscenza dell'evento |
| significant_since | timestamptz | si |  | Istante di conoscenza della significativita (decorrenza dei termini 24h/72h) |
| resolved_at | timestamptz | si |  | Istante di conclusione della gestione |
| status | varchar(30) | no |  | Stato del flusso (REGISTRATO, NON_SIGNIFICATIVO, FLUSSO_ATTIVO, PRENOTIFICATO, NOTIFICATO, CHIUSO) |
| significant | boolean | no |  | Esito corrente della valutazione di significativita |
| duration_minutes | integer | no |  | Durata dell'interruzione o del degrado (minuti) |
| total_outage | boolean | no |  | Indisponibilita completa del servizio |
| affected_users | integer | no |  | Utenti del servizio impattati |
| failed_requests_pct | numeric(5,2) | no |  | Percentuale di richieste fallite nella finestra di degrado |
| confidentiality_loss | boolean | no |  | Perdita di riservatezza verso l'esterno (IS-1) |
| integrity_loss | boolean | no |  | Perdita di integrita con impatto verso l'esterno (IS-2) |
| suspected_malicious | boolean | no |  | Sospetto di atto illegittimo o malevolo |
| unauthorized_access | boolean | no |  | Evidenza di accesso non autorizzato o abuso di privilegi (IS-4) |
| financial_loss_eur | numeric(14,2) | no |  | Perdita economica diretta stimata (euro) |
| created_at | timestamptz | no |  | Istante di registrazione |
| updated_at | timestamptz | no |  | Istante di ultimo aggiornamento |
| created_by | varchar(100) | no |  | Utente che ha registrato l'evento |
| lock_version | integer | no |  | Versione per il controllo di concorrenza ottimistico |

## incident_classification

Revisione (immutabile) della classificazione dell'incidente

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|---|---|---|
| id | bigint | no | PK | Chiave surrogata |
| incident_id | bigint | no | FK -> incident | Incidente classificato |
| revision | integer | no |  | Numero progressivo di revisione |
| taxonomy_version_id | bigint | no | FK -> taxonomy_version | Versione di tassonomia TC-ACN usata |
| is_category | varchar(20) | no |  | Fattispecie di incidente significativo di base (es. IS-3 o IS-1,IS-4) |
| valid_from | timestamptz | no |  | Inizio validita della revisione |
| valid_to | timestamptz | si |  | Fine validita (NULL = revisione corrente) |
| reason | varchar(2000) | no |  | Motivazione della (ri)classificazione |
| changed_by | varchar(100) | no |  | Utente che ha classificato |

## notification_document

Documento di adempimento (pre-notifica, notifica, relazione finale) versionato

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|---|---|---|
| id | bigint | no | PK | Chiave surrogata |
| incident_id | bigint | no | FK -> incident | Incidente di riferimento |
| doc_type | varchar(20) | no |  | Adempimento: PRE_NOTIFICA (24h), NOTIFICA (72h), RELAZIONE_FINALE (1 mese) |
| version_no | integer | no |  | Versione del documento per tipo |
| document_uid | varchar(60) | no |  | Identificativo di versione (INC-AAAA-NNNN/TIPO/vN) |
| status | varchar(20) | no |  | BOZZA (modificabile), TRASMESSO (immutabile), SOSTITUITO (bozza superata) |
| classification_id | bigint | si | FK -> incident_classification | Revisione di classificazione cui il documento si riferisce |
| payload | text | no |  | Contenuto compilato (JSON) del documento |
| deadline_at | timestamptz | no |  | Termine di legge per la trasmissione |
| created_at | timestamptz | no |  | Istante di creazione |
| updated_at | timestamptz | no |  | Istante di ultima modifica della bozza |
| transmitted_at | timestamptz | si |  | Istante di trasmissione al CSIRT Italia |
| transmitted_by | varchar(100) | si |  | Utente con ruolo di referente CSIRT che ha trasmesso il documento |
| json_content | text | si |  | Formato strutturato congelato alla trasmissione |
| json_sha256 | varchar(64) | si |  | Impronta SHA-256 del JSON trasmesso |
| pdf_content | bytea | si |  | Formato stampabile (PDF) congelato alla trasmissione |
| pdf_sha256 | varchar(64) | si |  | Impronta SHA-256 del PDF trasmesso |
| superseded_by_id | bigint | si | FK -> notification_document | Bozza che sostituisce questa (dopo riclassificazione) |
| lock_version | integer | no |  | Versione per il controllo di concorrenza ottimistico |

## rule_condition

Condizione elementare metrica-operatore-soglia di una regola

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|---|---|---|
| id | bigint | no | PK | Chiave surrogata |
| rule_id | bigint | no | FK -> significance_rule | Regola di appartenenza |
| metric | varchar(40) | no |  | Grandezza misurata (enum Metric dell'applicazione) |
| operator | varchar(4) | no |  | Operatore di confronto |
| threshold | numeric(18,4) | no |  | Soglia (i booleani sono espressi come 0/1) |

## rule_set

Insieme versionato di regole di significativita

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|---|---|---|
| id | bigint | no | PK | Chiave surrogata |
| version_label | varchar(30) | no |  | Versione dell'insieme di regole |
| description | varchar(500) | no |  | Descrizione e ambito |
| valid_from | date | no |  | Data di decorrenza |
| active | boolean | no |  | Insieme di regole in vigore (uno solo attivo) |

## significance_assessment

Esito storicizzato di ogni valutazione di significativita

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|---|---|---|
| id | bigint | no | PK | Chiave surrogata |
| incident_id | bigint | no | FK -> incident | Incidente valutato |
| rule_set_id | bigint | no | FK -> rule_set | Insieme di regole applicato |
| evaluated_at | timestamptz | no |  | Istante della valutazione |
| significant | boolean | no |  | Esito: incidente significativo |
| matched_rules | varchar(500) | no |  | Codici delle regole soddisfatte |
| is_categories | varchar(50) | no |  | Fattispecie IS suggerite dalle regole soddisfatte |
| explanation | text | no |  | Spiegazione condizione per condizione |
| metrics_snapshot | text | no |  | Fotografia JSON delle grandezze valutate |

## significance_rule

Regola di significativita: congiunzione (AND) di condizioni; le regole sono in disgiunzione (OR)

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|---|---|---|
| id | bigint | no | PK | Chiave surrogata |
| rule_set_id | bigint | no | FK -> rule_set | Insieme di regole di appartenenza |
| code | varchar(30) | no |  | Codice della regola (es. R08_VOP_DEGRADO) |
| description | varchar(500) | no |  | Descrizione leggibile della regola |
| legal_basis | varchar(300) | no |  | Fonte normativa o motivazione contestuale della soglia |
| is_category | varchar(10) | si |  | Fattispecie di incidente significativo di base ACN suggerita (IS-1..IS-4) o NULL |
| service_code | varchar(20) | si |  | Servizio a cui la regola si applica (NULL = tutti) |
| priority | integer | no |  | Ordine di valutazione e di presentazione |

## taxonomy_discrepancy

Tabella delle discrepanze fra categorie ufficiali e modello adottato

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|---|---|---|
| id | bigint | no | PK | Chiave surrogata |
| version_id | bigint | no | FK -> taxonomy_version | Versione di tassonomia a cui la discrepanza si riferisce |
| official_code | varchar(60) | no |  | Codice della voce ufficiale di origine |
| official_label | varchar(200) | no |  | Denominazione della voce ufficiale di origine |
| kind | varchar(30) | no |  | Tipo di adattamento (VINCOLO, DUPLICAZIONE, CARDINALITA, ESTENSIONE, ...) |
| adaptation | varchar(500) | no |  | Adattamento scelto nel modello |
| motivation | varchar(1000) | no |  | Motivazione dell'adattamento |

## taxonomy_node

Nodo della tassonomia: macrocategoria, predicato (categoria) o valore (sottocategoria)

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|---|---|---|
| id | bigint | no | PK | Chiave surrogata |
| version_id | bigint | no | FK -> taxonomy_version | Versione di tassonomia di appartenenza |
| level | varchar(12) | no |  | Livello gerarchico: MACRO, PREDICATE, VALUE |
| code | varchar(20) | no |  | Codice ufficiale (es. BC, BC:IM, BC:IM:AV) |
| parent_id | bigint | si | FK -> taxonomy_node | Nodo padre (NULL per le macrocategorie) |
| label_en | varchar(150) | no |  | Denominazione ufficiale (inglese, come nel documento ACN) |
| label_it | varchar(150) | no |  | Denominazione italiana (traduzione di lavoro, non ufficiale) |
| selectable | boolean | no |  | Valore selezionabile nella classificazione di un incidente significativo |
| multi_value | boolean | no |  | Per i predicati: ammessa la selezione di piu valori |
| requires_note | boolean | no |  | Per i valori residuali (other): nota esplicativa obbligatoria |
| sort_order | integer | no |  | Ordine di presentazione come nel documento ufficiale |

## taxonomy_version

Versione di una tassonomia ufficiale caricata a dati (TC-ACN, incidenti significativi di base ACN)

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|---|---|---|
| id | bigint | no | PK | Chiave surrogata |
| scheme | varchar(30) | no |  | Schema tassonomico: TC-ACN (Tassonomia Cyber ACN) o IS-ACN (incidenti significativi di base) |
| version_label | varchar(50) | no |  | Etichetta di versione assegnata al momento dell'acquisizione |
| title | varchar(200) | no |  | Titolo del documento ufficiale di riferimento |
| source_url | varchar(500) | si |  | URL del documento ufficiale |
| source_reference | varchar(300) | si |  | Estremi dell'atto (es. determinazione ACN) |
| acquired_on | date | no |  | Data di acquisizione della copia del documento ufficiale |
| imported_at | timestamptz | no |  | Istante di importazione nel database |
| content_sha256 | varchar(64) | no |  | Impronta SHA-256 dei file sorgente importati |
| active | boolean | no |  | Versione vigente per lo schema (una sola attiva per schema) |

