package it.cwbi.nis2.domain;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "rule_set")
public class RuleSet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "version_label", nullable = false, unique = true, length = 30)
    private String versionLabel;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(nullable = false)
    private boolean active;

    @OneToMany(mappedBy = "ruleSet", fetch = FetchType.LAZY)
    @OrderBy("priority ASC")
    private List<SignificanceRule> rules = new ArrayList<>();

    protected RuleSet() { }

    public Long getId() { return id; }
    public String getVersionLabel() { return versionLabel; }
    public String getDescription() { return description; }
    public LocalDate getValidFrom() { return validFrom; }
    public boolean isActive() { return active; }
    public List<SignificanceRule> getRules() { return rules; }
}
