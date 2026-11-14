package it.cwbi.nis2.service;

import it.cwbi.nis2.config.OrganizationProperties;
import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.NotificationDocument;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Calcolo dei termini dell'art. 25, c. 5, D.Lgs. 138/2024.
 * <ul>
 *   <li>pre-notifica: 24 ore dalla conoscenza dell'incidente significativo;</li>
 *   <li>notifica: 72 ore dalla stessa conoscenza;</li>
 *   <li>relazione finale: un mese (di calendario, fuso Europe/Rome) dalla trasmissione della notifica;
 *       se l'incidente e' ancora in corso, un mese dalla conclusione della gestione (lett. e).</li>
 * </ul>
 * La decorrenza e' {@code significantSince}: se un evento diventa significativo dopo la registrazione
 * (es. per aggiornamento delle grandezze), i termini decorrono da quel momento.
 */
@Service
public class DeadlineService {

    public enum DeadlineState {
        IN_TERMINE("In termine"), IN_SCADENZA("In scadenza"), SCADUTO("Scaduto"),
        TRASMESSO_IN_TERMINE("Trasmesso in termine"), TRASMESSO_TARDIVO("Trasmesso in ritardo");

        private final String label;

        DeadlineState(String label) {
            this.label = label;
        }

        /** Etichetta per l'interfaccia; nelle API resta il nome della costante. */
        public String label() {
            return label;
        }
    }

    public record DeadlineView(DocumentType type, Instant deadline, DeadlineState state, Duration remaining) { }

    private static final Duration WARNING_SHORT = Duration.ofHours(6);
    private static final Duration WARNING_LONG = Duration.ofDays(3);

    private final Clock clock;
    private final ZoneId zone;

    public DeadlineService(Clock clock, OrganizationProperties organization) {
        this.clock = clock;
        this.zone = organization.zone();
    }

    public Instant deadline(Incident incident, DocumentType type, List<NotificationDocument> documents) {
        Instant base = incident.getSignificantSince() != null ? incident.getSignificantSince() : incident.getAwareAt();
        if (type.termFromAwareness() != null) {
            return base.plus(type.termFromAwareness());
        }
        Instant notificationSent = lastTransmitted(documents, DocumentType.NOTIFICA)
                .map(NotificationDocument::getTransmittedAt)
                .orElse(base.plus(DocumentType.NOTIFICA.termFromAwareness()));
        Instant standard = notificationSent.atZone(zone).plusMonths(1).toInstant();
        if (incident.getResolvedAt() != null && incident.getResolvedAt().isAfter(standard)) {
            return incident.getResolvedAt().atZone(zone).plusMonths(1).toInstant();
        }
        return standard;
    }

    public DeadlineState state(Instant deadline, Instant transmittedAt, DocumentType type) {
        if (transmittedAt != null) {
            return transmittedAt.isAfter(deadline) ? DeadlineState.TRASMESSO_TARDIVO : DeadlineState.TRASMESSO_IN_TERMINE;
        }
        Instant now = clock.instant();
        if (now.isAfter(deadline)) {
            return DeadlineState.SCADUTO;
        }
        Duration warning = type == DocumentType.RELAZIONE_FINALE ? WARNING_LONG : WARNING_SHORT;
        return Duration.between(now, deadline).compareTo(warning) <= 0 ? DeadlineState.IN_SCADENZA : DeadlineState.IN_TERMINE;
    }

    /** Vista sintetica dei tre termini per la dashboard e il dettaglio incidente. */
    public List<DeadlineView> overview(Incident incident, List<NotificationDocument> documents) {
        if (!incident.isSignificant() && incident.getSignificantSince() == null) {
            return List.of();
        }
        return java.util.Arrays.stream(DocumentType.values()).map(t -> {
            Instant d = deadline(incident, t, documents);
            Instant sent = lastTransmitted(documents, t).map(NotificationDocument::getTransmittedAt).orElse(null);
            Duration remaining = sent == null ? Duration.between(clock.instant(), d) : Duration.ZERO;
            return new DeadlineView(t, d, state(d, sent, t), remaining);
        }).toList();
    }

    /** Vero se l'incidente e' ancora in corso oltre il termine della relazione finale: e' dovuta la relazione mensile sui progressi. */
    public boolean progressReportDue(Incident incident, List<NotificationDocument> documents) {
        if (incident.getResolvedAt() != null || lastTransmitted(documents, DocumentType.NOTIFICA).isEmpty()) {
            return false;
        }
        Instant standard = lastTransmitted(documents, DocumentType.NOTIFICA).get().getTransmittedAt()
                .atZone(zone).plusMonths(1).toInstant();
        return clock.instant().isAfter(standard) && lastTransmitted(documents, DocumentType.RELAZIONE_FINALE).isEmpty();
    }

    static Optional<NotificationDocument> lastTransmitted(List<NotificationDocument> docs, DocumentType type) {
        return docs.stream().filter(d -> d.getType() == type && d.isTransmitted())
                .max(Comparator.comparingInt(NotificationDocument::getVersionNo));
    }
}
