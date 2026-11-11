package it.cwbi.nis2.domain;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Documento di adempimento versionato. Una volta TRASMESSO e' immutabile: il servizio
 * lo impedisce applicativamente e il trigger PostgreSQL {@code document_immutable} lo impedisce
 * a livello di base dati.
 */
@Entity
@Table(name = "notification_document")
public class NotificationDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "incident_id")
    private Incident incident;

    @Enumerated(EnumType.STRING)
    @Column(name = "doc_type", nullable = false, length = 20)
    private DocumentType type;

    @Column(name = "version_no", nullable = false)
    private int versionNo;

    @Column(name = "document_uid", nullable = false, unique = true, length = 60)
    private String documentUid;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DocumentStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "classification_id")
    private IncidentClassification classification;

    @Column(nullable = false, columnDefinition = "text")
    private String payload;

    @Column(name = "deadline_at", nullable = false)
    private Instant deadlineAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "transmitted_at")
    private Instant transmittedAt;

    @Column(name = "transmitted_by", length = 100)
    private String transmittedBy;

    @Column(name = "json_content", columnDefinition = "text")
    private String jsonContent;

    @Column(name = "json_sha256", length = 64)
    private String jsonSha256;

    @Basic(fetch = FetchType.LAZY)
    @Column(name = "pdf_content")
    private byte[] pdfContent;

    @Column(name = "pdf_sha256", length = 64)
    private String pdfSha256;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "superseded_by_id")
    private NotificationDocument supersededBy;

    @Version
    @Column(name = "lock_version", nullable = false)
    private int lockVersion;

    protected NotificationDocument() { }

    public NotificationDocument(Incident incident, DocumentType type, int versionNo, IncidentClassification classification,
                                String payload, Instant deadlineAt, Instant now) {
        this.incident = incident;
        this.type = type;
        this.versionNo = versionNo;
        this.documentUid = incident.getCode() + "/" + type.abbreviation() + "/v" + versionNo;
        this.status = DocumentStatus.BOZZA;
        this.classification = classification;
        this.payload = payload;
        this.deadlineAt = deadlineAt;
        this.createdAt = now;
        this.updatedAt = now;
    }

    private void requireDraft() {
        if (status != DocumentStatus.BOZZA) {
            throw new ImmutableDocumentException(documentUid, status);
        }
    }

    public void updateDraft(String newPayload, IncidentClassification currentClassification, Instant now) {
        requireDraft();
        this.payload = newPayload;
        this.classification = currentClassification;
        this.updatedAt = now;
    }

    public void markTransmitted(Instant when, String by, String json, String jsonHash, byte[] pdf, String pdfHash) {
        requireDraft();
        this.status = DocumentStatus.TRASMESSO;
        this.transmittedAt = when;
        this.transmittedBy = by;
        this.jsonContent = json;
        this.jsonSha256 = jsonHash;
        this.pdfContent = pdf;
        this.pdfSha256 = pdfHash;
    }

    public void supersede(NotificationDocument replacement, Instant now) {
        requireDraft();
        this.status = DocumentStatus.SOSTITUITO;
        this.supersededBy = replacement;
        this.updatedAt = now;
    }

    public boolean isTransmitted() { return status == DocumentStatus.TRASMESSO; }
    public boolean isDraft() { return status == DocumentStatus.BOZZA; }

    public Long getId() { return id; }
    public Incident getIncident() { return incident; }
    public DocumentType getType() { return type; }
    public int getVersionNo() { return versionNo; }
    public String getDocumentUid() { return documentUid; }
    public DocumentStatus getStatus() { return status; }
    public IncidentClassification getClassification() { return classification; }
    public String getPayload() { return payload; }
    public Instant getDeadlineAt() { return deadlineAt; }
    public void setDeadlineAt(Instant deadlineAt) { requireDraft(); this.deadlineAt = deadlineAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getTransmittedAt() { return transmittedAt; }
    public String getTransmittedBy() { return transmittedBy; }
    public String getJsonContent() { return jsonContent; }
    public String getJsonSha256() { return jsonSha256; }
    public byte[] getPdfContent() { return pdfContent; }
    public String getPdfSha256() { return pdfSha256; }
    public NotificationDocument getSupersededBy() { return supersededBy; }
}
