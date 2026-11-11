package it.cwbi.nis2.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Revisione della classificazione di un incidente. Le revisioni sono append-only:
 * una riclassificazione chiude la revisione corrente (validTo) e ne crea una nuova.
 */
@Entity
@Table(name = "incident_classification")
public class IncidentClassification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "incident_id")
    private Incident incident;

    @Column(nullable = false)
    private int revision;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "taxonomy_version_id")
    private TaxonomyVersion taxonomyVersion;

    @Column(name = "is_category", nullable = false, length = 20)
    private String isCategory;

    @Column(name = "valid_from", nullable = false)
    private Instant validFrom;

    @Column(name = "valid_to")
    private Instant validTo;

    @Column(nullable = false, length = 2000)
    private String reason;

    @Column(name = "changed_by", nullable = false, length = 100)
    private String changedBy;

    @OneToMany(mappedBy = "classification", cascade = CascadeType.PERSIST, fetch = FetchType.EAGER)
    private List<ClassificationValue> values = new ArrayList<>();

    protected IncidentClassification() { }

    public IncidentClassification(Incident incident, int revision, TaxonomyVersion taxonomyVersion, String isCategory,
                                  Instant validFrom, String reason, String changedBy) {
        this.incident = incident;
        this.revision = revision;
        this.taxonomyVersion = taxonomyVersion;
        this.isCategory = isCategory;
        this.validFrom = validFrom;
        this.reason = reason;
        this.changedBy = changedBy;
    }

    public void addValue(TaxonomyNode node, String note) {
        values.add(new ClassificationValue(this, node, note));
    }

    public void close(Instant when) {
        this.validTo = when;
    }

    public boolean isCurrent() { return validTo == null; }

    /** Codici dei valori ordinati come nella tassonomia ufficiale. */
    public List<String> valueCodes() {
        return values.stream()
                .sorted(Comparator.comparingInt(v -> v.getNode().getSortOrder()))
                .map(v -> v.getNode().getCode())
                .collect(Collectors.toList());
    }

    public List<ClassificationValue> sortedValues() {
        return values.stream()
                .sorted(Comparator.comparingInt(v -> v.getNode().getSortOrder()))
                .collect(Collectors.toList());
    }

    /** Sintesi leggibile, es. "IS-3 | BC:IM:AV, BC:SE:ME". */
    public String summary() {
        return isCategory + " | " + String.join(", ", valueCodes());
    }

    public Long getId() { return id; }
    public Incident getIncident() { return incident; }
    public int getRevision() { return revision; }
    public TaxonomyVersion getTaxonomyVersion() { return taxonomyVersion; }
    public String getIsCategory() { return isCategory; }
    public Instant getValidFrom() { return validFrom; }
    public Instant getValidTo() { return validTo; }
    public String getReason() { return reason; }
    public String getChangedBy() { return changedBy; }
    public List<ClassificationValue> getValues() { return values; }
}
