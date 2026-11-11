package it.cwbi.nis2.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "rule_condition")
public class RuleCondition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_id")
    private SignificanceRule rule;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private Metric metric;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 4)
    private Operator operator;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal threshold;

    protected RuleCondition() { }

    public Long getId() { return id; }
    public SignificanceRule getRule() { return rule; }
    public Metric getMetric() { return metric; }
    public Operator getOperator() { return operator; }
    public BigDecimal getThreshold() { return threshold; }
}
