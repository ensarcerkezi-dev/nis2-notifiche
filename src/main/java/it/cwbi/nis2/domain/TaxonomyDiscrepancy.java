package it.cwbi.nis2.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "taxonomy_discrepancy")
public class TaxonomyDiscrepancy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "version_id")
    private TaxonomyVersion version;

    @Column(name = "official_code", nullable = false, length = 60)
    private String officialCode;

    @Column(name = "official_label", nullable = false, length = 200)
    private String officialLabel;

    @Column(nullable = false, length = 30)
    private String kind;

    @Column(nullable = false, length = 500)
    private String adaptation;

    @Column(nullable = false, length = 1000)
    private String motivation;

    protected TaxonomyDiscrepancy() { }

    public TaxonomyDiscrepancy(TaxonomyVersion version, String officialCode, String officialLabel, String kind,
                               String adaptation, String motivation) {
        this.version = version;
        this.officialCode = officialCode;
        this.officialLabel = officialLabel;
        this.kind = kind;
        this.adaptation = adaptation;
        this.motivation = motivation;
    }

    public Long getId() { return id; }
    public TaxonomyVersion getVersion() { return version; }
    public String getOfficialCode() { return officialCode; }
    public String getOfficialLabel() { return officialLabel; }
    public String getKind() { return kind; }
    public String getAdaptation() { return adaptation; }
    public String getMotivation() { return motivation; }
}
