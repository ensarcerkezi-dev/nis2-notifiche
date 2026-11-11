package it.cwbi.nis2.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "audit_event")
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "incident_id")
    private Incident incident;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(nullable = false, length = 100)
    private String actor;

    @Column(name = "event_type", nullable = false, length = 40)
    private String eventType;

    @Column(nullable = false, columnDefinition = "text")
    private String details;

    protected AuditEvent() { }

    public AuditEvent(Incident incident, Instant occurredAt, String actor, String eventType, String details) {
        this.incident = incident;
        this.occurredAt = occurredAt;
        this.actor = actor;
        this.eventType = eventType;
        this.details = details;
    }

    public Long getId() { return id; }
    public Incident getIncident() { return incident; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getActor() { return actor; }
    public String getEventType() { return eventType; }
    public String getDetails() { return details; }
}
