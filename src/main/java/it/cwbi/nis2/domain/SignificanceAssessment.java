package it.cwbi.nis2.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "significance_assessment")
public class SignificanceAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "incident_id")
    private Incident incident;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_set_id")
    private RuleSet ruleSet;

    @Column(name = "evaluated_at", nullable = false)
    private Instant evaluatedAt;

    @Column(nullable = false)
    private boolean significant;

    @Column(name = "matched_rules", nullable = false, length = 500)
    private String matchedRules;

    @Column(name = "is_categories", nullable = false, length = 50)
    private String isCategories;

    @Column(nullable = false, columnDefinition = "text")
    private String explanation;

    @Column(name = "metrics_snapshot", nullable = false, columnDefinition = "text")
    private String metricsSnapshot;

    protected SignificanceAssessment() { }

    public SignificanceAssessment(Incident incident, RuleSet ruleSet, Instant evaluatedAt, boolean significant,
                                  String matchedRules, String isCategories, String explanation, String metricsSnapshot) {
        this.incident = incident;
        this.ruleSet = ruleSet;
        this.evaluatedAt = evaluatedAt;
        this.significant = significant;
        this.matchedRules = matchedRules;
        this.isCategories = isCategories;
        this.explanation = explanation;
        this.metricsSnapshot = metricsSnapshot;
    }

    public Long getId() { return id; }
    public Incident getIncident() { return incident; }
    public RuleSet getRuleSet() { return ruleSet; }
    public Instant getEvaluatedAt() { return evaluatedAt; }
    public boolean isSignificant() { return significant; }
    public String getMatchedRules() { return matchedRules; }
    public String getIsCategories() { return isCategories; }
    public String getExplanation() { return explanation; }
    public String getMetricsSnapshot() { return metricsSnapshot; }
}
