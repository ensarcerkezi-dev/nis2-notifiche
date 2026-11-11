-- =====================================================================
-- Contesto organizzativo del caso di studio e regole di significativita'.
-- Soggetto: CSE - Consorzio Servizi Bancari, assunto come soggetto
-- ESSENZIALE NIS2 nel settore "Gestione dei servizi TIC (B2B)" in qualita'
-- di fornitore di servizi gestiti (MSP) per le banche consorziate.
-- I volumi (user_base) sono valori SIMULATI ai soli fini del project work.
-- =====================================================================

INSERT INTO critical_service (code, name, description, user_base) VALUES
('VOP', 'Verification of Payee (verifica del beneficiario)',
 'Servizio di verifica della corrispondenza nome/IBAN del beneficiario (Reg. UE 2024/886, art. 5-quater Reg. 260/2012) erogato alle banche consorziate; applicazione realizzata da CWBI. E'' interrogato prima di ogni bonifico SEPA ordinario e istantaneo.',
 2000000),
('SCT_INST', 'Gateway bonifici istantanei SEPA (SCT Inst)',
 'Instradamento e regolamento dei bonifici istantanei 24/7/365 verso i circuiti di clearing; l''esecuzione deve concludersi entro 10 secondi.',
 2000000),
('HB', 'Internet banking per la clientela delle banche consorziate',
 'Piattaforma multicanale di home e corporate banking (consultazione, disposizioni, firma).',
 1500000);

INSERT INTO rule_set (version_label, description, valid_from, active) VALUES
('CSE-2026.1', 'Criteri di significativita per CSE (soggetto essenziale, MSP). Regole R01-R07: recepimento di Reg. es. (UE) 2024/2690 e Det. ACN 379907/2025; R08-R09: soglie contestuali piu restrittive per i servizi di pagamento in tempo reale.', DATE '2026-01-15', TRUE);

-- Regole (le condizioni di una stessa regola sono in AND, le regole in OR)
INSERT INTO significance_rule (rule_set_id, code, description, legal_basis, is_category, service_code, priority) VALUES
((SELECT id FROM rule_set WHERE version_label = 'CSE-2026.1'), 'R01_INDISP_TOTALE',
 'Servizio gestito completamente indisponibile per piu di 30 minuti',
 'Reg. di esecuzione (UE) 2024/2690, art. 10, lett. a); IS-3 Det. ACN 379907/2025 (livelli di servizio DE.CM-01)', 'IS-3', NULL, 10),
((SELECT id FROM rule_set WHERE version_label = 'CSE-2026.1'), 'R02_DISP_LIMITATA_PCT',
 'Disponibilita limitata per piu del 5% degli utenti del servizio per piu di 60 minuti',
 'Reg. di esecuzione (UE) 2024/2690, art. 10, lett. b); IS-3 Det. ACN 379907/2025', 'IS-3', NULL, 20),
((SELECT id FROM rule_set WHERE version_label = 'CSE-2026.1'), 'R03_DISP_LIMITATA_ABS',
 'Disponibilita limitata per piu di 1.000.000 di utenti per piu di 60 minuti',
 'Reg. di esecuzione (UE) 2024/2690, art. 10, lett. b) (soglia assoluta)', 'IS-3', NULL, 30),
((SELECT id FROM rule_set WHERE version_label = 'CSE-2026.1'), 'R04_RISERVATEZZA',
 'Perdita di riservatezza verso l''esterno di dati digitali di proprieta o sotto controllo',
 'Det. ACN 379907/2025, all. 4, IS-1; Reg. (UE) 2024/2690, art. 10, lett. c)', 'IS-1', NULL, 40),
((SELECT id FROM rule_set WHERE version_label = 'CSE-2026.1'), 'R05_INTEGRITA',
 'Perdita di integrita, con impatto verso l''esterno, di dati digitali di proprieta o sotto controllo',
 'Det. ACN 379907/2025, all. 4, IS-2; Reg. (UE) 2024/2690, art. 10, lett. c)', 'IS-2', NULL, 50),
((SELECT id FROM rule_set WHERE version_label = 'CSE-2026.1'), 'R06_ACCESSO_NON_AUTORIZZATO',
 'Evidenza di accesso non autorizzato o con abuso dei privilegi concessi a dati digitali',
 'Det. ACN 379907/2025, all. 4, IS-4 (solo soggetti essenziali); Reg. (UE) 2024/2690, art. 3, par. 1, lett. e)', 'IS-4', NULL, 60),
((SELECT id FROM rule_set WHERE version_label = 'CSE-2026.1'), 'R07_PERDITA_ECONOMICA',
 'Perdita economica diretta superiore a 500.000 euro',
 'Reg. di esecuzione (UE) 2024/2690, art. 3, par. 1, lett. a) (min tra 500.000 euro e 5% del fatturato); art. 25, c. 4, lett. a) D.Lgs. 138/2024', NULL, NULL, 70),
((SELECT id FROM rule_set WHERE version_label = 'CSE-2026.1'), 'R08_VOP_DEGRADO',
 'VOP: piu del 10% di richieste di verifica fallite per piu di 15 minuti',
 'Soglia contestuale: la VOP precede ogni bonifico (Reg. UE 2024/886); un degrado prolungato blocca o rende non verificati i pagamenti di tutte le banche consorziate. Soglia dimezzata rispetto all''art. 10 lett. a) Reg. 2024/2690', 'IS-3', 'VOP', 80),
((SELECT id FROM rule_set WHERE version_label = 'CSE-2026.1'), 'R09_SCTINST_DEGRADO',
 'SCT Inst: piu del 5% di bonifici istantanei falliti per piu di 10 minuti',
 'Soglia contestuale: servizio 24/7 con esecuzione entro 10 secondi (Reg. UE 2024/886); il fallimento sistematico produce rifiuti verso la clientela e impatti reputazionali immediati', 'IS-3', 'SCT_INST', 90);

INSERT INTO rule_condition (rule_id, metric, operator, threshold)
SELECT r.id, c.metric, c.operator, c.threshold
FROM significance_rule r
JOIN (VALUES
    ('R01_INDISP_TOTALE',           'INDISPONIBILITA_TOTALE',  'EQ', 1),
    ('R01_INDISP_TOTALE',           'DURATA_MINUTI',           'GT', 30),
    ('R02_DISP_LIMITATA_PCT',       'PERC_UTENTI_IMPATTATI',   'GT', 5),
    ('R02_DISP_LIMITATA_PCT',       'DURATA_MINUTI',           'GT', 60),
    ('R03_DISP_LIMITATA_ABS',       'UTENTI_IMPATTATI',        'GT', 1000000),
    ('R03_DISP_LIMITATA_ABS',       'DURATA_MINUTI',           'GT', 60),
    ('R04_RISERVATEZZA',            'PERDITA_RISERVATEZZA',    'EQ', 1),
    ('R05_INTEGRITA',               'PERDITA_INTEGRITA',       'EQ', 1),
    ('R06_ACCESSO_NON_AUTORIZZATO', 'ACCESSO_NON_AUTORIZZATO', 'EQ', 1),
    ('R07_PERDITA_ECONOMICA',       'PERDITA_ECONOMICA_EUR',   'GT', 500000),
    ('R08_VOP_DEGRADO',             'PERC_RICHIESTE_FALLITE',  'GT', 10),
    ('R08_VOP_DEGRADO',             'DURATA_MINUTI',           'GT', 15),
    ('R09_SCTINST_DEGRADO',         'PERC_RICHIESTE_FALLITE',  'GT', 5),
    ('R09_SCTINST_DEGRADO',         'DURATA_MINUTI',           'GT', 10)
) AS c(rule_code, metric, operator, threshold) ON c.rule_code = r.code
WHERE r.rule_set_id = (SELECT id FROM rule_set WHERE version_label = 'CSE-2026.1');
