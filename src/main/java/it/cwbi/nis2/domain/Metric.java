package it.cwbi.nis2.domain;

import java.math.BigDecimal;
import java.util.function.Function;

/**
 * Grandezze su cui si esprimono i criteri di significativita'.
 * I valori booleani sono rappresentati come 0/1 per uniformita' di confronto.
 */
public enum Metric {
    DURATA_MINUTI("Durata interruzione/degrado", "minuti", m -> BigDecimal.valueOf(m.durationMinutes())),
    INDISPONIBILITA_TOTALE("Indisponibilita' completa del servizio", "0/1", m -> flag(m.totalOutage())),
    UTENTI_IMPATTATI("Utenti impattati", "numero", m -> BigDecimal.valueOf(m.affectedUsers())),
    PERC_UTENTI_IMPATTATI("Utenti impattati sul totale del servizio", "%", IncidentMetrics::affectedUsersPct),
    PERC_RICHIESTE_FALLITE("Richieste fallite nella finestra di degrado", "%", IncidentMetrics::failedRequestsPct),
    PERDITA_RISERVATEZZA("Perdita di riservatezza verso l'esterno", "0/1", m -> flag(m.confidentialityLoss())),
    PERDITA_INTEGRITA("Perdita di integrita' con impatto esterno", "0/1", m -> flag(m.integrityLoss())),
    SOSPETTA_DOLOSA("Sospetta azione malevola", "0/1", m -> flag(m.suspectedMalicious())),
    ACCESSO_NON_AUTORIZZATO("Evidenza di accesso non autorizzato/abuso di privilegi", "0/1", m -> flag(m.unauthorizedAccess())),
    PERDITA_ECONOMICA_EUR("Perdita economica diretta", "euro", IncidentMetrics::financialLossEur),
    PERDITA_ECONOMICA_PERC_FATTURATO("Perdita economica in % del fatturato annuo", "%", IncidentMetrics::financialLossPctOfTurnover);

    private final String label;
    private final String unit;
    private final Function<IncidentMetrics, BigDecimal> extractor;

    Metric(String label, String unit, Function<IncidentMetrics, BigDecimal> extractor) {
        this.label = label;
        this.unit = unit;
        this.extractor = extractor;
    }

    public String label() { return label; }
    public String unit() { return unit; }

    public BigDecimal valueOf(IncidentMetrics metrics) { return extractor.apply(metrics); }

    private static BigDecimal flag(boolean b) { return b ? BigDecimal.ONE : BigDecimal.ZERO; }
}
