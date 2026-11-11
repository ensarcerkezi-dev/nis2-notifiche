package it.cwbi.nis2;

import static org.assertj.core.api.Assertions.assertThat;

import it.cwbi.nis2.config.OrganizationProperties;
import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.service.DeadlineService;
import it.cwbi.nis2.service.DeadlineService.DeadlineState;
import it.cwbi.nis2.support.MutableClock;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Casi limite del calcolo dei termini (art. 25, c. 5, D.Lgs. 138/2024), senza Spring ne' database. */
class DeadlineServiceTest {

    private static final ZoneId ROME = ZoneId.of("Europe/Rome");
    private final MutableClock clock = new MutableClock(Instant.parse("2027-01-01T00:00:00Z"));
    private final DeadlineService deadlines = new DeadlineService(clock, new OrganizationProperties(
            "Soggetto di prova", "01234567890", null, "settore", "ref", "ref@example.org", "000", "Europe/Rome",
            BigDecimal.ZERO));

    private static Instant rome(String localDateTime) {
        return LocalDateTime.parse(localDateTime).atZone(ROME).toInstant();
    }

    private static Incident incident(String aware, String significantSince) {
        Incident i = new Incident("INC-2027-0001", "t", "d", null, rome(aware), rome(aware), rome(aware), "test");
        i.setSignificantSince(rome(significantSince));
        return i;
    }

    private static NotificationDocument sent(Incident i, DocumentType type, String when) {
        NotificationDocument d = new NotificationDocument(i, type, 1, null, "{}", rome(when), rome(when));
        d.markTransmitted(rome(when), "referente", "{}", "h", new byte[0], "h");
        return d;
    }

    @Test
    @DisplayName("24 e 72 ore sono durate esatte anche a cavallo del passaggio all'ora legale (28/03/2027)")
    void hoursAreExactAcrossDaylightSavingTime() {
        Incident i = incident("2027-03-27T10:00", "2027-03-27T10:00");
        Instant pn = deadlines.deadline(i, DocumentType.PRE_NOTIFICA, List.of());
        Instant nt = deadlines.deadline(i, DocumentType.NOTIFICA, List.of());
        assertThat(Duration.between(i.getSignificantSince(), pn)).isEqualTo(Duration.ofHours(24));
        assertThat(Duration.between(i.getSignificantSince(), nt)).isEqualTo(Duration.ofHours(72));
        // sull'orologio di Roma la pre-notifica scade alle 11:00 (un'ora "salta" la notte del 28/03)
        assertThat(LocalDateTime.ofInstant(pn, ROME)).isEqualTo(LocalDateTime.parse("2027-03-28T11:00"));
    }

    @Test
    @DisplayName("I termini decorrono dalla conoscenza della significativita', non dalla registrazione")
    void termsStartFromAwarenessOfSignificance() {
        Incident i = incident("2027-02-01T08:00", "2027-02-02T15:30");
        assertThat(deadlines.deadline(i, DocumentType.PRE_NOTIFICA, List.of())).isEqualTo(rome("2027-02-03T15:30"));
        assertThat(deadlines.deadline(i, DocumentType.NOTIFICA, List.of())).isEqualTo(rome("2027-02-05T15:30"));
    }

    @Test
    @DisplayName("Relazione finale: un mese dalla trasmissione della notifica; dal 31/01 si arriva al 28/02")
    void finalReportOneCalendarMonthFromNotificationEndOfMonth() {
        Incident i = incident("2027-01-28T09:00", "2027-01-28T09:00");
        NotificationDocument nt = sent(i, DocumentType.NOTIFICA, "2027-01-31T10:00");
        assertThat(deadlines.deadline(i, DocumentType.RELAZIONE_FINALE, List.of(nt))).isEqualTo(rome("2027-02-28T10:00"));
    }

    @Test
    @DisplayName("Relazione finale a cavallo del cambio d'ora: si conserva l'ora locale")
    void finalReportKeepsLocalTimeAcrossDst() {
        Incident i = incident("2027-03-12T09:00", "2027-03-12T09:00");
        NotificationDocument nt = sent(i, DocumentType.NOTIFICA, "2027-03-15T10:00");
        assertThat(LocalDateTime.ofInstant(deadlines.deadline(i, DocumentType.RELAZIONE_FINALE, List.of(nt)), ROME))
                .isEqualTo(LocalDateTime.parse("2027-04-15T10:00"));
    }

    @Test
    @DisplayName("Incidente in corso: relazione mensile dovuta, poi relazione finale un mese dopo la conclusione")
    void ongoingIncidentMovesTheFinalReportDeadline() {
        Incident i = incident("2027-01-04T09:00", "2027-01-04T09:00");
        NotificationDocument nt = sent(i, DocumentType.NOTIFICA, "2027-01-06T09:00");
        clock.set(rome("2027-02-10T09:00"));
        assertThat(deadlines.progressReportDue(i, List.of(nt))).isTrue();
        i.setResolvedAt(rome("2027-02-20T18:00"));
        assertThat(deadlines.progressReportDue(i, List.of(nt))).isFalse();
        assertThat(deadlines.deadline(i, DocumentType.RELAZIONE_FINALE, List.of(nt))).isEqualTo(rome("2027-03-20T18:00"));
    }

    @Test
    @DisplayName("Stato dei termini: in termine, in scadenza, scaduto, trasmesso in termine e tardivo")
    void deadlineStates() {
        Instant deadline = rome("2027-01-10T12:00");
        clock.set(rome("2027-01-10T00:00"));
        assertThat(deadlines.state(deadline, null, DocumentType.NOTIFICA)).isEqualTo(DeadlineState.IN_TERMINE);
        clock.set(rome("2027-01-10T07:00"));
        assertThat(deadlines.state(deadline, null, DocumentType.NOTIFICA)).isEqualTo(DeadlineState.IN_SCADENZA);
        clock.set(rome("2027-01-10T12:01"));
        assertThat(deadlines.state(deadline, null, DocumentType.NOTIFICA)).isEqualTo(DeadlineState.SCADUTO);
        assertThat(deadlines.state(deadline, rome("2027-01-10T11:59"), DocumentType.NOTIFICA)).isEqualTo(DeadlineState.TRASMESSO_IN_TERMINE);
        assertThat(deadlines.state(deadline, rome("2027-01-10T12:01"), DocumentType.NOTIFICA)).isEqualTo(DeadlineState.TRASMESSO_TARDIVO);
    }
}
