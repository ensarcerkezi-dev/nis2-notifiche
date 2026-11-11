package it.cwbi.nis2.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "classification_value")
public class ClassificationValue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "classification_id")
    private IncidentClassification classification;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "node_id")
    private TaxonomyNode node;

    @Column(length = 300)
    private String note;

    protected ClassificationValue() { }

    ClassificationValue(IncidentClassification classification, TaxonomyNode node, String note) {
        this.classification = classification;
        this.node = node;
        this.note = note;
    }

    public Long getId() { return id; }
    public IncidentClassification getClassification() { return classification; }
    public TaxonomyNode getNode() { return node; }
    public String getNote() { return note; }
}
