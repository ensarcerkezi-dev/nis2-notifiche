-- =====================================================================
-- NIS2 Notifiche - schema relazionale (PostgreSQL >= 14)
-- Ogni tabella e colonna e' commentata: il data dictionary allegato alla
-- relazione e' generato interrogando questi commenti (information_schema),
-- cosi' ER diagram, dizionario e DDL non possono divergere.
-- =====================================================================

-- ---------------------------------------------------------------------
-- Tassonomie (versionate, caricate a dati)
-- ---------------------------------------------------------------------
CREATE TABLE taxonomy_version (
    id               BIGSERIAL PRIMARY KEY,
    scheme           VARCHAR(30)  NOT NULL,
    version_label    VARCHAR(50)  NOT NULL,
    title            VARCHAR(200) NOT NULL,
    source_url       VARCHAR(500),
    source_reference VARCHAR(300),
    acquired_on      DATE         NOT NULL,
    imported_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    content_sha256   VARCHAR(64)     NOT NULL,
    active           BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_taxonomy_version UNIQUE (scheme, version_label)
);
COMMENT ON TABLE  taxonomy_version IS 'Versione di una tassonomia ufficiale caricata a dati (TC-ACN, incidenti significativi di base ACN)';
COMMENT ON COLUMN taxonomy_version.id IS 'Chiave surrogata';
COMMENT ON COLUMN taxonomy_version.scheme IS 'Schema tassonomico: TC-ACN (Tassonomia Cyber ACN) o IS-ACN (incidenti significativi di base)';
COMMENT ON COLUMN taxonomy_version.version_label IS 'Etichetta di versione assegnata al momento dell''acquisizione';
COMMENT ON COLUMN taxonomy_version.title IS 'Titolo del documento ufficiale di riferimento';
COMMENT ON COLUMN taxonomy_version.source_url IS 'URL del documento ufficiale';
COMMENT ON COLUMN taxonomy_version.source_reference IS 'Estremi dell''atto (es. determinazione ACN)';
COMMENT ON COLUMN taxonomy_version.acquired_on IS 'Data di acquisizione della copia del documento ufficiale';
COMMENT ON COLUMN taxonomy_version.imported_at IS 'Istante di importazione nel database';
COMMENT ON COLUMN taxonomy_version.content_sha256 IS 'Impronta SHA-256 dei file sorgente importati';
COMMENT ON COLUMN taxonomy_version.active IS 'Versione vigente per lo schema (una sola attiva per schema)';
CREATE UNIQUE INDEX uq_taxonomy_active_per_scheme ON taxonomy_version (scheme) WHERE active;

CREATE TABLE taxonomy_node (
    id            BIGSERIAL PRIMARY KEY,
    version_id    BIGINT       NOT NULL REFERENCES taxonomy_version (id),
    level         VARCHAR(12)  NOT NULL CHECK (level IN ('MACRO', 'PREDICATE', 'VALUE')),
    code          VARCHAR(20)  NOT NULL,
    parent_id     BIGINT       REFERENCES taxonomy_node (id),
    label_en      VARCHAR(150) NOT NULL,
    label_it      VARCHAR(150) NOT NULL,
    selectable    BOOLEAN      NOT NULL DEFAULT TRUE,
    multi_value   BOOLEAN      NOT NULL DEFAULT TRUE,
    requires_note BOOLEAN      NOT NULL DEFAULT FALSE,
    sort_order    INTEGER      NOT NULL,
    CONSTRAINT uq_taxonomy_node UNIQUE (version_id, code)
);
COMMENT ON TABLE  taxonomy_node IS 'Nodo della tassonomia: macrocategoria, predicato (categoria) o valore (sottocategoria)';
COMMENT ON COLUMN taxonomy_node.id IS 'Chiave surrogata';
COMMENT ON COLUMN taxonomy_node.version_id IS 'Versione di tassonomia di appartenenza';
COMMENT ON COLUMN taxonomy_node.level IS 'Livello gerarchico: MACRO, PREDICATE, VALUE';
COMMENT ON COLUMN taxonomy_node.code IS 'Codice ufficiale (es. BC, BC:IM, BC:IM:AV)';
COMMENT ON COLUMN taxonomy_node.parent_id IS 'Nodo padre (NULL per le macrocategorie)';
COMMENT ON COLUMN taxonomy_node.label_en IS 'Denominazione ufficiale (inglese, come nel documento ACN)';
COMMENT ON COLUMN taxonomy_node.label_it IS 'Denominazione italiana (traduzione di lavoro, non ufficiale)';
COMMENT ON COLUMN taxonomy_node.selectable IS 'Valore selezionabile nella classificazione di un incidente significativo';
COMMENT ON COLUMN taxonomy_node.multi_value IS 'Per i predicati: ammessa la selezione di piu valori';
COMMENT ON COLUMN taxonomy_node.requires_note IS 'Per i valori residuali (other): nota esplicativa obbligatoria';
COMMENT ON COLUMN taxonomy_node.sort_order IS 'Ordine di presentazione come nel documento ufficiale';

CREATE TABLE taxonomy_discrepancy (
    id             BIGSERIAL PRIMARY KEY,
    version_id     BIGINT        NOT NULL REFERENCES taxonomy_version (id),
    official_code  VARCHAR(60)   NOT NULL,
    official_label VARCHAR(200)  NOT NULL,
    kind           VARCHAR(30)   NOT NULL,
    adaptation     VARCHAR(500)  NOT NULL,
    motivation     VARCHAR(1000) NOT NULL
);
COMMENT ON TABLE  taxonomy_discrepancy IS 'Tabella delle discrepanze fra categorie ufficiali e modello adottato';
COMMENT ON COLUMN taxonomy_discrepancy.id IS 'Chiave surrogata';
COMMENT ON COLUMN taxonomy_discrepancy.version_id IS 'Versione di tassonomia a cui la discrepanza si riferisce';
COMMENT ON COLUMN taxonomy_discrepancy.official_code IS 'Codice della voce ufficiale di origine';
COMMENT ON COLUMN taxonomy_discrepancy.official_label IS 'Denominazione della voce ufficiale di origine';
COMMENT ON COLUMN taxonomy_discrepancy.kind IS 'Tipo di adattamento (VINCOLO, DUPLICAZIONE, CARDINALITA, ESTENSIONE, ...)';
COMMENT ON COLUMN taxonomy_discrepancy.adaptation IS 'Adattamento scelto nel modello';
COMMENT ON COLUMN taxonomy_discrepancy.motivation IS 'Motivazione dell''adattamento';

-- ---------------------------------------------------------------------
-- Contesto organizzativo e regole di significativita' (a dati)
-- ---------------------------------------------------------------------
CREATE TABLE critical_service (
    id          BIGSERIAL PRIMARY KEY,
    code        VARCHAR(20)  NOT NULL UNIQUE,
    name        VARCHAR(150) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    user_base   INTEGER      NOT NULL CHECK (user_base > 0)
);
COMMENT ON TABLE  critical_service IS 'Servizio critico erogato dal soggetto NIS (contesto organizzativo)';
COMMENT ON COLUMN critical_service.id IS 'Chiave surrogata';
COMMENT ON COLUMN critical_service.code IS 'Codice del servizio (es. VOP, SCT_INST, HB)';
COMMENT ON COLUMN critical_service.name IS 'Denominazione del servizio';
COMMENT ON COLUMN critical_service.description IS 'Descrizione e rilevanza del servizio';
COMMENT ON COLUMN critical_service.user_base IS 'Numero di utenti del servizio (base per le percentuali di impatto)';

CREATE TABLE rule_set (
    id            BIGSERIAL PRIMARY KEY,
    version_label VARCHAR(30)  NOT NULL UNIQUE,
    description   VARCHAR(500) NOT NULL,
    valid_from    DATE         NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT FALSE
);
COMMENT ON TABLE  rule_set IS 'Insieme versionato di regole di significativita';
COMMENT ON COLUMN rule_set.id IS 'Chiave surrogata';
COMMENT ON COLUMN rule_set.version_label IS 'Versione dell''insieme di regole';
COMMENT ON COLUMN rule_set.description IS 'Descrizione e ambito';
COMMENT ON COLUMN rule_set.valid_from IS 'Data di decorrenza';
COMMENT ON COLUMN rule_set.active IS 'Insieme di regole in vigore (uno solo attivo)';
CREATE UNIQUE INDEX uq_rule_set_active ON rule_set (active) WHERE active;

CREATE TABLE significance_rule (
    id           BIGSERIAL PRIMARY KEY,
    rule_set_id  BIGINT       NOT NULL REFERENCES rule_set (id),
    code         VARCHAR(30)  NOT NULL,
    description  VARCHAR(500) NOT NULL,
    legal_basis  VARCHAR(300) NOT NULL,
    is_category  VARCHAR(10),
    service_code VARCHAR(20),
    priority     INTEGER      NOT NULL,
    CONSTRAINT uq_rule UNIQUE (rule_set_id, code)
);
COMMENT ON TABLE  significance_rule IS 'Regola di significativita: congiunzione (AND) di condizioni; le regole sono in disgiunzione (OR)';
COMMENT ON COLUMN significance_rule.id IS 'Chiave surrogata';
COMMENT ON COLUMN significance_rule.rule_set_id IS 'Insieme di regole di appartenenza';
COMMENT ON COLUMN significance_rule.code IS 'Codice della regola (es. R08_VOP_DEGRADO)';
COMMENT ON COLUMN significance_rule.description IS 'Descrizione leggibile della regola';
COMMENT ON COLUMN significance_rule.legal_basis IS 'Fonte normativa o motivazione contestuale della soglia';
COMMENT ON COLUMN significance_rule.is_category IS 'Fattispecie di incidente significativo di base ACN suggerita (IS-1..IS-4) o NULL';
COMMENT ON COLUMN significance_rule.service_code IS 'Servizio a cui la regola si applica (NULL = tutti)';
COMMENT ON COLUMN significance_rule.priority IS 'Ordine di valutazione e di presentazione';

CREATE TABLE rule_condition (
    id        BIGSERIAL PRIMARY KEY,
    rule_id   BIGINT        NOT NULL REFERENCES significance_rule (id),
    metric    VARCHAR(40)   NOT NULL,
    operator  VARCHAR(4)    NOT NULL CHECK (operator IN ('GT', 'GTE', 'LT', 'LTE', 'EQ')),
    threshold NUMERIC(18,4) NOT NULL
);
COMMENT ON TABLE  rule_condition IS 'Condizione elementare metrica-operatore-soglia di una regola';
COMMENT ON COLUMN rule_condition.id IS 'Chiave surrogata';
COMMENT ON COLUMN rule_condition.rule_id IS 'Regola di appartenenza';
COMMENT ON COLUMN rule_condition.metric IS 'Grandezza misurata (enum Metric dell''applicazione)';
COMMENT ON COLUMN rule_condition.operator IS 'Operatore di confronto';
COMMENT ON COLUMN rule_condition.threshold IS 'Soglia (i booleani sono espressi come 0/1)';

-- ---------------------------------------------------------------------
-- Incidenti
-- ---------------------------------------------------------------------
CREATE TABLE incident (
    id                     BIGSERIAL PRIMARY KEY,
    code                   VARCHAR(20)   NOT NULL UNIQUE,
    title                  VARCHAR(200)  NOT NULL,
    description            VARCHAR(4000) NOT NULL,
    service_id             BIGINT        NOT NULL REFERENCES critical_service (id),
    detected_at            TIMESTAMPTZ   NOT NULL,
    aware_at               TIMESTAMPTZ   NOT NULL,
    significant_since      TIMESTAMPTZ,
    resolved_at            TIMESTAMPTZ,
    status                 VARCHAR(30)   NOT NULL,
    significant            BOOLEAN       NOT NULL DEFAULT FALSE,
    duration_minutes       INTEGER       NOT NULL DEFAULT 0 CHECK (duration_minutes >= 0),
    total_outage           BOOLEAN       NOT NULL DEFAULT FALSE,
    affected_users         INTEGER       NOT NULL DEFAULT 0 CHECK (affected_users >= 0),
    failed_requests_pct    NUMERIC(5,2)  NOT NULL DEFAULT 0 CHECK (failed_requests_pct BETWEEN 0 AND 100),
    confidentiality_loss   BOOLEAN       NOT NULL DEFAULT FALSE,
    integrity_loss         BOOLEAN       NOT NULL DEFAULT FALSE,
    suspected_malicious    BOOLEAN       NOT NULL DEFAULT FALSE,
    unauthorized_access    BOOLEAN       NOT NULL DEFAULT FALSE,
    financial_loss_eur     NUMERIC(14,2) NOT NULL DEFAULT 0 CHECK (financial_loss_eur >= 0),
    created_at             TIMESTAMPTZ   NOT NULL,
    updated_at             TIMESTAMPTZ   NOT NULL,
    created_by             VARCHAR(100)  NOT NULL,
    lock_version           INTEGER       NOT NULL DEFAULT 0
);
COMMENT ON TABLE  incident IS 'Evento/incidente registrato e relative grandezze di impatto';
COMMENT ON COLUMN incident.id IS 'Chiave surrogata';
COMMENT ON COLUMN incident.code IS 'Codice leggibile (INC-AAAA-NNNN)';
COMMENT ON COLUMN incident.title IS 'Titolo sintetico';
COMMENT ON COLUMN incident.description IS 'Descrizione dell''evento';
COMMENT ON COLUMN incident.service_id IS 'Servizio critico impattato';
COMMENT ON COLUMN incident.detected_at IS 'Istante di rilevamento tecnico';
COMMENT ON COLUMN incident.aware_at IS 'Istante in cui il soggetto e'' venuto a conoscenza dell''evento';
COMMENT ON COLUMN incident.significant_since IS 'Istante di conoscenza della significativita (decorrenza dei termini 24h/72h)';
COMMENT ON COLUMN incident.resolved_at IS 'Istante di conclusione della gestione';
COMMENT ON COLUMN incident.status IS 'Stato del flusso (REGISTRATO, NON_SIGNIFICATIVO, FLUSSO_ATTIVO, PRENOTIFICATO, NOTIFICATO, CHIUSO)';
COMMENT ON COLUMN incident.significant IS 'Esito corrente della valutazione di significativita';
COMMENT ON COLUMN incident.duration_minutes IS 'Durata dell''interruzione o del degrado (minuti)';
COMMENT ON COLUMN incident.total_outage IS 'Indisponibilita completa del servizio';
COMMENT ON COLUMN incident.affected_users IS 'Utenti del servizio impattati';
COMMENT ON COLUMN incident.failed_requests_pct IS 'Percentuale di richieste fallite nella finestra di degrado';
COMMENT ON COLUMN incident.confidentiality_loss IS 'Perdita di riservatezza verso l''esterno (IS-1)';
COMMENT ON COLUMN incident.integrity_loss IS 'Perdita di integrita con impatto verso l''esterno (IS-2)';
COMMENT ON COLUMN incident.suspected_malicious IS 'Sospetto di atto illegittimo o malevolo';
COMMENT ON COLUMN incident.unauthorized_access IS 'Evidenza di accesso non autorizzato o abuso di privilegi (IS-4)';
COMMENT ON COLUMN incident.financial_loss_eur IS 'Perdita economica diretta stimata (euro)';
COMMENT ON COLUMN incident.created_at IS 'Istante di registrazione';
COMMENT ON COLUMN incident.updated_at IS 'Istante di ultimo aggiornamento';
COMMENT ON COLUMN incident.created_by IS 'Utente che ha registrato l''evento';
COMMENT ON COLUMN incident.lock_version IS 'Versione per il controllo di concorrenza ottimistico';

CREATE TABLE significance_assessment (
    id               BIGSERIAL PRIMARY KEY,
    incident_id      BIGINT       NOT NULL REFERENCES incident (id),
    rule_set_id      BIGINT       NOT NULL REFERENCES rule_set (id),
    evaluated_at     TIMESTAMPTZ  NOT NULL,
    significant      BOOLEAN      NOT NULL,
    matched_rules    VARCHAR(500) NOT NULL,
    is_categories    VARCHAR(50)  NOT NULL,
    explanation      TEXT         NOT NULL,
    metrics_snapshot TEXT         NOT NULL
);
COMMENT ON TABLE  significance_assessment IS 'Esito storicizzato di ogni valutazione di significativita';
COMMENT ON COLUMN significance_assessment.id IS 'Chiave surrogata';
COMMENT ON COLUMN significance_assessment.incident_id IS 'Incidente valutato';
COMMENT ON COLUMN significance_assessment.rule_set_id IS 'Insieme di regole applicato';
COMMENT ON COLUMN significance_assessment.evaluated_at IS 'Istante della valutazione';
COMMENT ON COLUMN significance_assessment.significant IS 'Esito: incidente significativo';
COMMENT ON COLUMN significance_assessment.matched_rules IS 'Codici delle regole soddisfatte';
COMMENT ON COLUMN significance_assessment.is_categories IS 'Fattispecie IS suggerite dalle regole soddisfatte';
COMMENT ON COLUMN significance_assessment.explanation IS 'Spiegazione condizione per condizione';
COMMENT ON COLUMN significance_assessment.metrics_snapshot IS 'Fotografia JSON delle grandezze valutate';

CREATE TABLE incident_classification (
    id                  BIGSERIAL PRIMARY KEY,
    incident_id         BIGINT        NOT NULL REFERENCES incident (id),
    revision            INTEGER       NOT NULL CHECK (revision >= 1),
    taxonomy_version_id BIGINT        NOT NULL REFERENCES taxonomy_version (id),
    is_category         VARCHAR(20)   NOT NULL,
    valid_from          TIMESTAMPTZ   NOT NULL,
    valid_to            TIMESTAMPTZ,
    reason              VARCHAR(2000) NOT NULL,
    changed_by          VARCHAR(100)  NOT NULL,
    CONSTRAINT uq_classification_rev UNIQUE (incident_id, revision)
);
COMMENT ON TABLE  incident_classification IS 'Revisione (immutabile) della classificazione dell''incidente';
COMMENT ON COLUMN incident_classification.id IS 'Chiave surrogata';
COMMENT ON COLUMN incident_classification.incident_id IS 'Incidente classificato';
COMMENT ON COLUMN incident_classification.revision IS 'Numero progressivo di revisione';
COMMENT ON COLUMN incident_classification.taxonomy_version_id IS 'Versione di tassonomia TC-ACN usata';
COMMENT ON COLUMN incident_classification.is_category IS 'Fattispecie di incidente significativo di base (es. IS-3 o IS-1,IS-4)';
COMMENT ON COLUMN incident_classification.valid_from IS 'Inizio validita della revisione';
COMMENT ON COLUMN incident_classification.valid_to IS 'Fine validita (NULL = revisione corrente)';
COMMENT ON COLUMN incident_classification.reason IS 'Motivazione della (ri)classificazione';
COMMENT ON COLUMN incident_classification.changed_by IS 'Utente che ha classificato';
CREATE UNIQUE INDEX uq_classification_current ON incident_classification (incident_id) WHERE valid_to IS NULL;

CREATE TABLE classification_value (
    id                BIGSERIAL PRIMARY KEY,
    classification_id BIGINT       NOT NULL REFERENCES incident_classification (id),
    node_id           BIGINT       NOT NULL REFERENCES taxonomy_node (id),
    note              VARCHAR(300),
    CONSTRAINT uq_classification_value UNIQUE (classification_id, node_id)
);
COMMENT ON TABLE  classification_value IS 'Valore TC-ACN attribuito in una revisione di classificazione';
COMMENT ON COLUMN classification_value.id IS 'Chiave surrogata';
COMMENT ON COLUMN classification_value.classification_id IS 'Revisione di classificazione';
COMMENT ON COLUMN classification_value.node_id IS 'Valore della tassonomia (livello VALUE)';
COMMENT ON COLUMN classification_value.note IS 'Nota obbligatoria per i valori residuali (other)';

-- ---------------------------------------------------------------------
-- Documenti di notifica
-- ---------------------------------------------------------------------
CREATE TABLE notification_document (
    id                BIGSERIAL PRIMARY KEY,
    incident_id       BIGINT       NOT NULL REFERENCES incident (id),
    doc_type          VARCHAR(20)  NOT NULL CHECK (doc_type IN ('PRE_NOTIFICA', 'NOTIFICA', 'RELAZIONE_FINALE')),
    version_no        INTEGER      NOT NULL CHECK (version_no >= 1),
    document_uid      VARCHAR(60)  NOT NULL UNIQUE,
    status            VARCHAR(20)  NOT NULL CHECK (status IN ('BOZZA', 'TRASMESSO', 'SOSTITUITO')),
    classification_id BIGINT       REFERENCES incident_classification (id),
    payload           TEXT         NOT NULL,
    deadline_at       TIMESTAMPTZ  NOT NULL,
    created_at        TIMESTAMPTZ  NOT NULL,
    updated_at        TIMESTAMPTZ  NOT NULL,
    transmitted_at    TIMESTAMPTZ,
    transmitted_by    VARCHAR(100),
    json_content      TEXT,
    json_sha256       VARCHAR(64),
    pdf_content       BYTEA,
    pdf_sha256        VARCHAR(64),
    superseded_by_id  BIGINT       REFERENCES notification_document (id),
    lock_version      INTEGER      NOT NULL DEFAULT 0,
    CONSTRAINT uq_document_version UNIQUE (incident_id, doc_type, version_no),
    CONSTRAINT ck_transmitted_complete CHECK (
        status <> 'TRASMESSO' OR (transmitted_at IS NOT NULL AND json_sha256 IS NOT NULL AND pdf_sha256 IS NOT NULL))
);
COMMENT ON TABLE  notification_document IS 'Documento di adempimento (pre-notifica, notifica, relazione finale) versionato';
COMMENT ON COLUMN notification_document.id IS 'Chiave surrogata';
COMMENT ON COLUMN notification_document.incident_id IS 'Incidente di riferimento';
COMMENT ON COLUMN notification_document.doc_type IS 'Adempimento: PRE_NOTIFICA (24h), NOTIFICA (72h), RELAZIONE_FINALE (1 mese)';
COMMENT ON COLUMN notification_document.version_no IS 'Versione del documento per tipo';
COMMENT ON COLUMN notification_document.document_uid IS 'Identificativo di versione (INC-AAAA-NNNN/TIPO/vN)';
COMMENT ON COLUMN notification_document.status IS 'BOZZA (modificabile), TRASMESSO (immutabile), SOSTITUITO (bozza superata)';
COMMENT ON COLUMN notification_document.classification_id IS 'Revisione di classificazione cui il documento si riferisce';
COMMENT ON COLUMN notification_document.payload IS 'Contenuto compilato (JSON) del documento';
COMMENT ON COLUMN notification_document.deadline_at IS 'Termine di legge per la trasmissione';
COMMENT ON COLUMN notification_document.created_at IS 'Istante di creazione';
COMMENT ON COLUMN notification_document.updated_at IS 'Istante di ultima modifica della bozza';
COMMENT ON COLUMN notification_document.transmitted_at IS 'Istante di trasmissione al CSIRT Italia';
COMMENT ON COLUMN notification_document.transmitted_by IS 'Punto di contatto che ha trasmesso';
COMMENT ON COLUMN notification_document.json_content IS 'Formato strutturato congelato alla trasmissione';
COMMENT ON COLUMN notification_document.json_sha256 IS 'Impronta SHA-256 del JSON trasmesso';
COMMENT ON COLUMN notification_document.pdf_content IS 'Formato stampabile (PDF) congelato alla trasmissione';
COMMENT ON COLUMN notification_document.pdf_sha256 IS 'Impronta SHA-256 del PDF trasmesso';
COMMENT ON COLUMN notification_document.superseded_by_id IS 'Bozza che sostituisce questa (dopo riclassificazione)';
COMMENT ON COLUMN notification_document.lock_version IS 'Versione per il controllo di concorrenza ottimistico';

-- ---------------------------------------------------------------------
-- Audit trail
-- ---------------------------------------------------------------------
CREATE TABLE audit_event (
    id          BIGSERIAL PRIMARY KEY,
    incident_id BIGINT       REFERENCES incident (id),
    occurred_at TIMESTAMPTZ  NOT NULL,
    actor       VARCHAR(100) NOT NULL,
    event_type  VARCHAR(40)  NOT NULL,
    details     TEXT         NOT NULL
);
COMMENT ON TABLE  audit_event IS 'Registro append-only degli eventi rilevanti (tracciabilita)';
COMMENT ON COLUMN audit_event.id IS 'Chiave surrogata';
COMMENT ON COLUMN audit_event.incident_id IS 'Incidente di riferimento (NULL per eventi di sistema)';
COMMENT ON COLUMN audit_event.occurred_at IS 'Istante dell''evento';
COMMENT ON COLUMN audit_event.actor IS 'Utente o componente che ha generato l''evento';
COMMENT ON COLUMN audit_event.event_type IS 'Tipo di evento (REGISTRAZIONE, VALUTAZIONE, TRASMISSIONE, RICLASSIFICAZIONE, ...)';
COMMENT ON COLUMN audit_event.details IS 'Dettagli dell''evento';

CREATE INDEX ix_document_incident ON notification_document (incident_id);
CREATE INDEX ix_assessment_incident ON significance_assessment (incident_id);
CREATE INDEX ix_classification_incident ON incident_classification (incident_id);
CREATE INDEX ix_audit_incident ON audit_event (incident_id);
CREATE INDEX ix_taxonomy_node_parent ON taxonomy_node (parent_id);
