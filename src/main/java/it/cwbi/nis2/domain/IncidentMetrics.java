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
        BigDecimal financialLossEur) {

    public BigDecimal affectedUsersPct() {
        if (serviceUserBase <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(affectedUsers)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(serviceUserBase), 2, RoundingMode.HALF_UP);
    }
}
