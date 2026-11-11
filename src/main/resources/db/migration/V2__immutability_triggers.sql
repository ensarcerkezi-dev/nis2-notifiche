-- =====================================================================
-- Difesa in profondita': l'immutabilita' dei documenti trasmessi e delle
-- revisioni di classificazione e' garantita anche dal DBMS, non solo dal
-- livello di servizio. Un UPDATE/DELETE illegittimo fallisce comunque.
-- =====================================================================

-- 1) Un documento TRASMESSO non puo' essere modificato ne' cancellato.
CREATE OR REPLACE FUNCTION trg_document_immutable() RETURNS trigger AS $$
BEGIN
    IF OLD.status = 'TRASMESSO' THEN
        RAISE EXCEPTION 'NIS2-IMMUTABLE: il documento % e'' stato trasmesso e non puo'' essere modificato', OLD.document_uid
            USING ERRCODE = 'integrity_constraint_violation';
    END IF;
    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    -- una bozza SOSTITUITA e' anch'essa congelata (resta come evidenza)
    IF OLD.status = 'SOSTITUITO' THEN
        RAISE EXCEPTION 'NIS2-IMMUTABLE: la bozza % e'' stata sostituita e non puo'' essere modificata', OLD.document_uid
            USING ERRCODE = 'integrity_constraint_violation';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER document_immutable
    BEFORE UPDATE OR DELETE ON notification_document
    FOR EACH ROW EXECUTE FUNCTION trg_document_immutable();

-- 2) Una revisione di classificazione e' immutabile: l'unica modifica
--    ammessa e' la chiusura (valid_to da NULL a valorizzato).
CREATE OR REPLACE FUNCTION trg_classification_append_only() RETURNS trigger AS $$
BEGIN
    IF TG_OP = 'DELETE' THEN
        RAISE EXCEPTION 'NIS2-IMMUTABLE: le revisioni di classificazione non si cancellano'
            USING ERRCODE = 'integrity_constraint_violation';
    END IF;
    IF OLD.valid_to IS NOT NULL
       OR NEW.incident_id <> OLD.incident_id
       OR NEW.revision <> OLD.revision
       OR NEW.taxonomy_version_id <> OLD.taxonomy_version_id
       OR NEW.is_category <> OLD.is_category
       OR NEW.valid_from <> OLD.valid_from
       OR NEW.reason <> OLD.reason
       OR NEW.changed_by <> OLD.changed_by THEN
        RAISE EXCEPTION 'NIS2-IMMUTABLE: la revisione % dell''incidente % e'' immutabile (ammessa solo la chiusura)', OLD.revision, OLD.incident_id
            USING ERRCODE = 'integrity_constraint_violation';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER classification_append_only
    BEFORE UPDATE OR DELETE ON incident_classification
    FOR EACH ROW EXECUTE FUNCTION trg_classification_append_only();

CREATE OR REPLACE FUNCTION trg_classification_value_frozen() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'NIS2-IMMUTABLE: i valori di una revisione di classificazione non si modificano'
        USING ERRCODE = 'integrity_constraint_violation';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER classification_value_frozen
    BEFORE UPDATE OR DELETE ON classification_value
    FOR EACH ROW EXECUTE FUNCTION trg_classification_value_frozen();

-- 3) Audit trail append-only.
CREATE OR REPLACE FUNCTION trg_audit_append_only() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'NIS2-IMMUTABLE: il registro di audit e'' append-only'
        USING ERRCODE = 'integrity_constraint_violation';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER audit_append_only
    BEFORE UPDATE OR DELETE ON audit_event
    FOR EACH ROW EXECUTE FUNCTION trg_audit_append_only();
