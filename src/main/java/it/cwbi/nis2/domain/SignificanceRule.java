package it.cwbi.nis2.domain;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "significance_rule")
public class SignificanceRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_set_id")
    private RuleSet ruleSet;

    @Column(nullable = false, length = 30)
    private String code;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "legal_basis", nullable = false, length = 300)
    private String legalBasis;

    @Column(name = "is_category", length = 10)
    private String isCategory;

    @Column(name = "service_code", length = 20)
    private String serviceCode;

    @Column(nullable = false)
    private int priority;

    @OneToMany(mappedBy = "rule", fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private List<RuleCondition> conditions = new ArrayList<>();

    protected SignificanceRule() { }

    public Long getId() { return id; }
    public RuleSet getRuleSet() { return ruleSet; }
    public String getCode() { return code; }
    public String getDescription() { return description; }
    public String getLegalBasis() { return legalBasis; }
    public String getIsCategory() { return isCategory; }
    public String getServiceCode() { return serviceCode; }
    public int getPriority() { return priority; }
    public List<RuleCondition> getConditions() { return conditions; }
}
