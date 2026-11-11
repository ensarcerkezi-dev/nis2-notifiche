package it.cwbi.nis2.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "incident")
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 4000)
    private String description;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "service_id")
    private CriticalService service;

    @Column(name = "detected_at", nullable = false)
    private Instant detectedAt;

    @Column(name = "aware_at", nullable = false)
    private Instant awareAt;

    @Column(name = "significant_since")
    private Instant significantSince;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private IncidentStatus status;

    @Column(nullable = false)
    private boolean significant;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(name = "total_outage", nullable = false)
    private boolean totalOutage;

    @Column(name = "affected_users", nullable = false)
    private int affectedUsers;

    @Column(name = "failed_requests_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal failedRequestsPct = BigDecimal.ZERO;

    @Column(name = "confidentiality_loss", nullable = false)
    private boolean confidentialityLoss;

    @Column(name = "integrity_loss", nullable = false)
    private boolean integrityLoss;

    @Column(name = "suspected_malicious", nullable = false)
    private boolean suspectedMalicious;

    @Column(name = "unauthorized_access", nullable = false)
    private boolean unauthorizedAccess;

    @Column(name = "financial_loss_eur", nullable = false, precision = 14, scale = 2)
    private BigDecimal financialLossEur = BigDecimal.ZERO;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "created_by", nullable = false, length = 100)
    private String createdBy;

    @Version
    @Column(name = "lock_version", nullable = false)
    private int lockVersion;

    protected Incident() { }

    public Incident(String code, String title, String description, CriticalService service,
                    Instant detectedAt, Instant awareAt, Instant now, String createdBy) {
        this.code = code;
        this.title = title;
        this.description = description;
        this.service = service;
        this.detectedAt = detectedAt;
        this.awareAt = awareAt;
        this.status = IncidentStatus.NON_SIGNIFICATIVO;
        this.createdAt = now;
        this.updatedAt = now;
        this.createdBy = createdBy;
    }

    /**
     * Proietta lo stato corrente dell'entita' nel record immutabile valutato dal motore di regole.
     * Il fatturato annuo e' un dato del soggetto (non dell'incidente) e viene fornito dal servizio.
     */
    public IncidentMetrics toMetrics(BigDecimal annualTurnoverEur) {
        return new IncidentMetrics(service.getCode(), service.getUserBase(), durationMinutes, totalOutage,
                affectedUsers, failedRequestsPct, confidentialityLoss, integrityLoss, suspectedMalicious,
                unauthorizedAccess, financialLossEur, annualTurnoverEur);
    }

    /** Percentuale di utenti impattati sulla base utenti del servizio (per la presentazione). */
    public BigDecimal affectedUsersPct() {
        return toMetrics(BigDecimal.ZERO).affectedUsersPct();
    }

    public void applyMetrics(int durationMinutes, boolean totalOutage, int affectedUsers, BigDecimal failedRequestsPct,
                             boolean confidentialityLoss, boolean integrityLoss, boolean suspectedMalicious,
                             boolean unauthorizedAccess, BigDecimal financialLossEur, Instant now) {
        this.durationMinutes = durationMinutes;
        this.totalOutage = totalOutage;
        this.affectedUsers = affectedUsers;
        this.failedRequestsPct = failedRequestsPct == null ? BigDecimal.ZERO : failedRequestsPct;
        this.confidentialityLoss = confidentialityLoss;
        this.integrityLoss = integrityLoss;
        this.suspectedMalicious = suspectedMalicious;
        this.unauthorizedAccess = unauthorizedAccess;
        this.financialLossEur = financialLossEur == null ? BigDecimal.ZERO : financialLossEur;
        this.updatedAt = now;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public CriticalService getService() { return service; }
    public Instant getDetectedAt() { return detectedAt; }
    public Instant getAwareAt() { return awareAt; }
    public Instant getSignificantSince() { return significantSince; }
    public void setSignificantSince(Instant significantSince) { this.significantSince = significantSince; }
    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
    public IncidentStatus getStatus() { return status; }
    public void setStatus(IncidentStatus status) { this.status = status; }
    public boolean isSignificant() { return significant; }
    public void setSignificant(boolean significant) { this.significant = significant; }
    public int getDurationMinutes() { return durationMinutes; }
    public boolean isTotalOutage() { return totalOutage; }
    public int getAffectedUsers() { return affectedUsers; }
    public BigDecimal getFailedRequestsPct() { return failedRequestsPct; }
    public boolean isConfidentialityLoss() { return confidentialityLoss; }
    public boolean isIntegrityLoss() { return integrityLoss; }
    public boolean isSuspectedMalicious() { return suspectedMalicious; }
    public boolean isUnauthorizedAccess() { return unauthorizedAccess; }
    public BigDecimal getFinancialLossEur() { return financialLossEur; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void touch(Instant now) { this.updatedAt = now; }
    public String getCreatedBy() { return createdBy; }
}
