package it.cwbi.nis2.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "taxonomy_version")
public class TaxonomyVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String scheme;

    @Column(name = "version_label", nullable = false, length = 50)
    private String versionLabel;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "source_url", length = 500)
    private String sourceUrl;

    @Column(name = "source_reference", length = 300)
    private String sourceReference;

    @Column(name = "acquired_on", nullable = false)
    private LocalDate acquiredOn;

    @Column(name = "imported_at", nullable = false)
    private Instant importedAt;

    @Column(name = "content_sha256", nullable = false, length = 64)
    private String contentSha256;

    @Column(nullable = false)
    private boolean active;

    protected TaxonomyVersion() { }

    public TaxonomyVersion(String scheme, String versionLabel, String title, String sourceUrl, String sourceReference,
                           LocalDate acquiredOn, Instant importedAt, String contentSha256) {
        this.scheme = scheme;
        this.versionLabel = versionLabel;
        this.title = title;
        this.sourceUrl = sourceUrl;
        this.sourceReference = sourceReference;
        this.acquiredOn = acquiredOn;
        this.importedAt = importedAt;
        this.contentSha256 = contentSha256;
    }

    public Long getId() { return id; }
    public String getScheme() { return scheme; }
    public String getVersionLabel() { return versionLabel; }
    public String getTitle() { return title; }
    public String getSourceUrl() { return sourceUrl; }
    public String getSourceReference() { return sourceReference; }
    public LocalDate getAcquiredOn() { return acquiredOn; }
    public Instant getImportedAt() { return importedAt; }
    public String getContentSha256() { return contentSha256; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    /** Etichetta compatta usata nei documenti, es. "TC-ACN acq-2026-10-28". */
    public String displayName() { return scheme + " " + versionLabel; }
}
