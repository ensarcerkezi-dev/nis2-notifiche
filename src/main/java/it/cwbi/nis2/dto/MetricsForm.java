package it.cwbi.nis2.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;

/** Grandezze di impatto inserite dall'operatore (registrazione o aggiornamento). */
public class MetricsForm {

    @NotNull @PositiveOrZero
    private Integer durationMinutes = 0;
    private boolean totalOutage;
    @NotNull @PositiveOrZero
    private Integer affectedUsers = 0;
    @NotNull @DecimalMin("0") @DecimalMax("100")
    private BigDecimal failedRequestsPct = BigDecimal.ZERO;
    private boolean confidentialityLoss;
    private boolean integrityLoss;
    private boolean suspectedMalicious;
    private boolean unauthorizedAccess;
    @NotNull @DecimalMin("0")
    private BigDecimal financialLossEur = BigDecimal.ZERO;
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime resolvedAt;

    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer v) { this.durationMinutes = v; }
    public boolean isTotalOutage() { return totalOutage; }
    public void setTotalOutage(boolean v) { this.totalOutage = v; }
    public Integer getAffectedUsers() { return affectedUsers; }
    public void setAffectedUsers(Integer v) { this.affectedUsers = v; }
    public BigDecimal getFailedRequestsPct() { return failedRequestsPct; }
    public void setFailedRequestsPct(BigDecimal v) { this.failedRequestsPct = v; }
    public boolean isConfidentialityLoss() { return confidentialityLoss; }
    public void setConfidentialityLoss(boolean v) { this.confidentialityLoss = v; }
    public boolean isIntegrityLoss() { return integrityLoss; }
    public void setIntegrityLoss(boolean v) { this.integrityLoss = v; }
    public boolean isSuspectedMalicious() { return suspectedMalicious; }
    public void setSuspectedMalicious(boolean v) { this.suspectedMalicious = v; }
    public boolean isUnauthorizedAccess() { return unauthorizedAccess; }
    public void setUnauthorizedAccess(boolean v) { this.unauthorizedAccess = v; }
    public BigDecimal getFinancialLossEur() { return financialLossEur; }
    public void setFinancialLossEur(BigDecimal v) { this.financialLossEur = v; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime v) { this.resolvedAt = v; }
}
