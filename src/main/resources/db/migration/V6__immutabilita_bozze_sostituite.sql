-- =====================================================================
-- V6 - Correzione del trigger di immutabilita' dei documenti (V2).
-- In V2 il ramo "DELETE -> RETURN OLD" precedeva il controllo sulle bozze
-- SOSTITUITE: una bozza congelata come evidenza poteva essere cancellata
-- con SQL diretto. La funzione viene sostituita con l'ordine corretto:
-- TRASMESSO e SOSTITUITO sono immutabili sia per UPDATE sia per DELETE.
-- In piu': il commento della colonna incident.status citava lo stato
-- inesistente REGISTRATO, che si propagava nel data dictionary generato.
-- =====================================================================

CREATE OR REPLACE FUNCTION trg_document_immutable() RETURNS trigger AS $$
BEGIN
    IF OLD.status = 'TRASMESSO' THEN
        RAISE EXCEPTION 'NIS2-IMMUTABLE: il documento % e'' stato trasmesso e non puo'' essere modificato', OLD.document_uid
            USING ERRCODE = 'integrity_constraint_violation';
    END IF;
    -- una bozza SOSTITUITA e' congelata come evidenza: ne' UPDATE ne' DELETE
    IF OLD.status = 'SOSTITUITO' THEN
        RAISE EXCEPTION 'NIS2-IMMUTABLE: la bozza % e'' stata sostituita e non puo'' essere modificata', OLD.document_uid
            USING ERRCODE = 'integrity_constraint_violation';
    END IF;
    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

COMMENT ON COLUMN incident.status IS 'Stato del flusso (NON_SIGNIFICATIVO, FLUSSO_ATTIVO, PRENOTIFICATO, NOTIFICATO, CHIUSO)';
