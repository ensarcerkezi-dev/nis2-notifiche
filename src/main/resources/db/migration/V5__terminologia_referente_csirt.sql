-- =====================================================================
-- Allineamento terminologico alle determinazioni ACN sul Portale e sui
-- servizi NIS (n. 379887/2025, sostituita dalla n. 127437/2026): chi notifica
-- al CSIRT Italia e' il REFERENTE CSIRT, designato dal punto di contatto;
-- il punto di contatto puo' notificare solo in via eccezionale, se il
-- referente e i suoi sostituti non sono disponibili.
-- Le migrazioni gia' applicate non si modificano: la correzione del
-- commento (da cui e' generato il data dictionary) e' una nuova migrazione.
-- =====================================================================
COMMENT ON COLUMN notification_document.transmitted_by IS 'Utente con ruolo di referente CSIRT che ha trasmesso il documento';
