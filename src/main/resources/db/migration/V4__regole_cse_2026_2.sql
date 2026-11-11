-- =====================================================================
-- Insieme di regole CSE-2026.2: correzione del criterio economico.
-- Il Reg. di esecuzione (UE) 2024/2690, art. 3, par. 1, lett. a) considera
-- significativa una perdita finanziaria diretta superiore a 500.000 euro
-- O al 5% del fatturato annuo dell'esercizio precedente, "whichever is lower".
-- "Superiore al minore dei due valori" equivale a "superiore a 500.000 OPPURE
-- superiore al 5% del fatturato": il criterio e' espresso con due regole in OR
-- (R07 e R07B), senza modificare il motore.
-- Il nuovo insieme sostituisce CSE-2026.1, che resta in base dati: le valutazioni
-- gia' effettuate continuano a riferirsi alla versione con cui sono state calcolate.
-- =====================================================================

UPDATE rule_set SET active = FALSE WHERE version_label = 'CSE-2026.1';

INSERT INTO rule_set (version_label, description, valid_from, active) VALUES
('CSE-2026.2', 'Criteri di significativita per CSE (soggetto essenziale, MSP). Come CSE-2026.1 con criterio economico completo (R07 + R07B: perdita > minore fra 500.000 euro e 5% del fatturato annuo).', DATE '2026-10-28', TRUE);

-- copia delle regole invariate
INSERT INTO significance_rule (rule_set_id, code, description, legal_basis, is_category, service_code, priority)
SELECT (SELECT id FROM rule_set WHERE version_label = 'CSE-2026.2'), r.code, r.description,
       CASE WHEN r.code = 'R07_PERDITA_ECONOMICA'
            THEN 'Reg. di esecuzione (UE) 2024/2690, art. 3, par. 1, lett. a), soglia assoluta (in OR con R07B); art. 25, c. 4, lett. a) D.Lgs. 138/2024'
            ELSE r.legal_basis END,
       r.is_category, r.service_code, r.priority
FROM significance_rule r
WHERE r.rule_set_id = (SELECT id FROM rule_set WHERE version_label = 'CSE-2026.1');

INSERT INTO rule_condition (rule_id, metric, operator, threshold)
SELECT nr.id, c.metric, c.operator, c.threshold
FROM rule_condition c
JOIN significance_rule orr ON orr.id = c.rule_id
JOIN significance_rule nr  ON nr.code = orr.code
WHERE orr.rule_set_id = (SELECT id FROM rule_set WHERE version_label = 'CSE-2026.1')
  AND nr.rule_set_id  = (SELECT id FROM rule_set WHERE version_label = 'CSE-2026.2');

-- nuova regola: componente relativa al fatturato
INSERT INTO significance_rule (rule_set_id, code, description, legal_basis, is_category, service_code, priority) VALUES
((SELECT id FROM rule_set WHERE version_label = 'CSE-2026.2'), 'R07B_PERDITA_FATTURATO',
 'Perdita economica diretta superiore al 5% del fatturato annuo dell''esercizio precedente',
 'Reg. di esecuzione (UE) 2024/2690, art. 3, par. 1, lett. a), soglia relativa (in OR con R07: vale il minore dei due valori)', NULL, NULL, 75);

INSERT INTO rule_condition (rule_id, metric, operator, threshold)
SELECT id, 'PERDITA_ECONOMICA_PERC_FATTURATO', 'GT', 5
FROM significance_rule
WHERE code = 'R07B_PERDITA_FATTURATO'
  AND rule_set_id = (SELECT id FROM rule_set WHERE version_label = 'CSE-2026.2');
