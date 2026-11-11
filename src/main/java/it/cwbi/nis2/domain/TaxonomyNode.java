package it.cwbi.nis2.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "taxonomy_node")
public class TaxonomyNode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "version_id")
    private TaxonomyVersion version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private TaxonomyLevel level;

    @Column(nullable = false, length = 20)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private TaxonomyNode parent;

    @Column(name = "label_en", nullable = false, length = 150)
    private String labelEn;

    @Column(name = "label_it", nullable = false, length = 150)
    private String labelIt;

    @Column(nullable = false)
    private boolean selectable;

    @Column(name = "multi_value", nullable = false)
    private boolean multiValue;

    @Column(name = "requires_note", nullable = false)
    private boolean requiresNote;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected TaxonomyNode() { }

    public TaxonomyNode(TaxonomyVersion version, TaxonomyLevel level, String code, TaxonomyNode parent,
                        String labelEn, String labelIt, boolean selectable, boolean multiValue,
                        boolean requiresNote, int sortOrder) {
        this.version = version;
        this.level = level;
        this.code = code;
        this.parent = parent;
        this.labelEn = labelEn;
        this.labelIt = labelIt;
        this.selectable = selectable;
        this.multiValue = multiValue;
        this.requiresNote = requiresNote;
        this.sortOrder = sortOrder;
    }

    public Long getId() { return id; }
    public TaxonomyVersion getVersion() { return version; }
    public TaxonomyLevel getLevel() { return level; }
    public String getCode() { return code; }
    public TaxonomyNode getParent() { return parent; }
    public String getLabelEn() { return labelEn; }
    public String getLabelIt() { return labelIt; }
    public boolean isSelectable() { return selectable; }
    public boolean isMultiValue() { return multiValue; }
    public boolean isRequiresNote() { return requiresNote; }
    public int getSortOrder() { return sortOrder; }

    /** Codice del predicato di appartenenza (es. "BC:IM" per "BC:IM:AV"). */
    public String predicateCode() {
        int idx = code.lastIndexOf(':');
        return idx > 0 ? code.substring(0, idx) : code;
    }
}
