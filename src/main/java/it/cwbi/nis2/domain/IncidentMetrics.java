package it.cwbi.nis2.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Fotografia immutabile delle grandezze di impatto di un incidente, indipendente da JPA:
 * e' l'input del motore di regole.
 */
public record IncidentMetrics(
        String serviceCode,
        int serviceUserBase,
        int durationMinutes,
        boolean totalOutage,
        int affectedUsers,
        BigDecimal failedRequestsPct,
        boolean confidentialityLoss,
        boolean integrityLoss,
        boolean suspectedMalicious,
        boolean unauthorizedAccess,
        BigDecimal financialLossEur,
        BigDecimal annualTurnoverEur) {

    /**
     * Perdita economica in percentuale del fatturato annuo dell'esercizio precedente
     * (Reg. es. (UE) 2024/2690, art. 3, par. 1, lett. a). Zero se il fatturato non e' configurato.
     */
    public BigDecimal financialLossPctOfTurnover() {
        if (annualTurnoverEur == null || annualTurnoverEur.signum() <= 0 || financialLossEur == null) {
            return BigDecimal.ZERO;
        }
        return financialLossEur.multiply(BigDecimal.valueOf(100)).divide(annualTurnoverEur, 6, RoundingMode.HALF_UP);
    }

    public BigDecimal affectedUsersPct() {
        if (serviceUserBase <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(affectedUsers)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(serviceUserBase), 2, RoundingMode.HALF_UP);
    }
}
