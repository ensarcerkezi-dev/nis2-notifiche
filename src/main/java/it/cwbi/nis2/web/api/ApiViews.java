package it.cwbi.nis2.web.api;

import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.IncidentClassification;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.domain.SignificanceAssessment;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Rappresentazioni REST (le entita' JPA non sono esposte direttamente). */
public final class ApiViews {

    private ApiViews() { }

    public record IncidentView(Long id, String code, String title, String service, String status, boolean significant,
                               Instant awareAt, Instant significantSince, Instant resolvedAt, int durationMinutes,
                               boolean totalOutage, int affectedUsers, BigDecimal affectedUsersPct,
                               BigDecimal failedRequestsPct, boolean confidentialityLoss, boolean integrityLoss,
                               boolean suspectedMalicious, boolean unauthorizedAccess, BigDecimal financialLossEur) {
        public static IncidentView of(Incident i) {
            return new IncidentView(i.getId(), i.getCode(), i.getTitle(), i.getService().getCode(), i.getStatus().name(),
                    i.isSignificant(), i.getAwareAt(), i.getSignificantSince(), i.getResolvedAt(), i.getDurationMinutes(),
                    i.isTotalOutage(), i.getAffectedUsers(), i.toMetrics().affectedUsersPct(), i.getFailedRequestsPct(),
                    i.isConfidentialityLoss(), i.isIntegrityLoss(), i.isSuspectedMalicious(), i.isUnauthorizedAccess(),
                    i.getFinancialLossEur());
        }
    }

    public record DocumentView(Long id, String uid, String type, int version, String status, Integer classificationRevision,
                               Instant deadline, Instant transmittedAt, String transmittedBy, String jsonSha256,
                               String pdfSha256, String supersededBy) {
        public static DocumentView of(NotificationDocument d) {
            return new DocumentView(d.getId(), d.getDocumentUid(), d.getType().name(), d.getVersionNo(), d.getStatus().name(),
                    d.getClassification() == null ? null : d.getClassification().getRevision(), d.getDeadlineAt(),
                    d.getTransmittedAt(), d.getTransmittedBy(), d.getJsonSha256(), d.getPdfSha256(),
                    d.getSupersededBy() == null ? null : d.getSupersededBy().getDocumentUid());
        }
    }

    public record ClassificationView(int revision, String isCategory, List<String> values, Instant validFrom,
                                     Instant validTo, String reason, String changedBy, String taxonomy) {
        public static ClassificationView of(IncidentClassification c) {
            return new ClassificationView(c.getRevision(), c.getIsCategory(), c.valueCodes(), c.getValidFrom(),
                    c.getValidTo(), c.getReason(), c.getChangedBy(), c.getTaxonomyVersion().displayName());
        }
    }

    public record AssessmentView(Instant evaluatedAt, String ruleSet, boolean significant, String matchedRules,
                                 String isCategories, String explanation) {
        public static AssessmentView of(SignificanceAssessment a) {
            return new AssessmentView(a.getEvaluatedAt(), a.getRuleSet().getVersionLabel(), a.isSignificant(),
                    a.getMatchedRules(), a.getIsCategories(), a.getExplanation());
        }
    }
}
