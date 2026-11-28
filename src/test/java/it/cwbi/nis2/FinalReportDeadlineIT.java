package it.cwbi.nis2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.dto.MetricsForm;
import it.cwbi.nis2.dto.NotificationPayload;
import it.cwbi.nis2.service.DeadlineService;
import it.cwbi.nis2.service.DocumentIncompleteException;
import it.cwbi.nis2.service.DocumentService;
import it.cwbi.nis2.service.IncidentService;
import it.cwbi.nis2.support.IntegrationTest;
import it.cwbi.nis2.support.ScenarioSupport;
import it.cwbi.nis2.support.TestInfrastructure;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Termine della relazione finale: se l'incidente si conclude oltre "notifica + 1 mese", il termine
 * si estende a "conclusione + 1 mese" (art. 25, c. 5, lett. e, D.Lgs. 138/2024). Il termine viene
 * ricalcolato alla trasmissione, perche' la bozza lo congela al momento della sua creazione.
 */
@IntegrationTest
class FinalReportDeadlineIT {

    private static final List<String> BASE = List.of("BC:IM:AV", "BC:SE:ME", "BC:RO:MA", "TT:AV:DD");

    @Autowired ScenarioSupport scenario;
    @Autowired DocumentService documents;
    @Autowired IncidentService incidents;
    @Autowired DeadlineService deadlines;

    private NotificationDocument transmitPrenotificaENotifica(Incident i) {
        NotificationDocument pn = scenario.openDraft(i.getId(), DocumentType.PRE_NOTIFICA);
        scenario.save(pn, scenario.complete(pn));
        scenario.transmit(pn);
        NotificationDocument nt = scenario.openDraft(i.getId(), DocumentType.NOTIFICA);
        scenario.save(nt, scenario.complete(nt));
        return scenario.transmit(nt);
    }

    @Test
    void aReportSentAfterTheStandardDeadlineButWithinOneMonthFromResolutionIsOnTime() {
        scenario.clock().set(TestInfrastructure.T0);
        Incident i = scenario.register("VOP", "Termine RF: risoluzione oltre notifica + 1 mese", ScenarioSupport.metrics(40, false, 0, "30"));
        scenario.classify(i.getId(), List.of("IS-3"), BASE, "Classificazione iniziale da triage SOC");
        NotificationDocument nt = transmitPrenotificaENotifica(i);

        NotificationDocument rf = scenario.openDraft(i.getId(), DocumentType.RELAZIONE_FINALE);
        Instant standard = nt.getTransmittedAt().atZone(ScenarioSupport.ROME).plusMonths(1).toInstant();
        assertThat(rf.getDeadlineAt()).isEqualTo(standard);

        // l'incidente si conclude 70 giorni dopo la notifica: il termine si estende
        LocalDateTime risoluzione = LocalDateTime.ofInstant(nt.getTransmittedAt().plus(Duration.ofDays(70)), ScenarioSupport.ROME);
        MetricsForm resolved = ScenarioSupport.metrics(40, false, 0, "30");
        resolved.setResolvedAt(risoluzione);
        incidents.updateMetrics(i.getId(), resolved, "operatore");

        NotificationPayload p = scenario.complete(rf);
        p.setDataOraRisoluzione(risoluzione);
        scenario.save(rf, p);
        scenario.clock().set(nt.getTransmittedAt().plus(Duration.ofDays(40))); // oltre "notifica + 1 mese"
        rf = scenario.transmit(rf);

        Instant extended = risoluzione.atZone(ScenarioSupport.ROME).plusMonths(1).toInstant();
        assertThat(rf.getDeadlineAt()).isEqualTo(extended);
        assertThat(deadlines.state(rf.getDeadlineAt(), rf.getTransmittedAt(), DocumentType.RELAZIONE_FINALE))
                .isEqualTo(DeadlineService.DeadlineState.TRASMESSO_IN_TERMINE);
    }

    @Test
    void aReportWhoseResolutionDateConflictsWithTheRecordedOneIsRejected() {
        scenario.clock().set(TestInfrastructure.T0);
        Incident i = scenario.register("VOP", "Termine RF: risoluzione dichiarata diversa da quella registrata", ScenarioSupport.metrics(40, false, 0, "30"));
        scenario.classify(i.getId(), List.of("IS-3"), BASE, "Classificazione iniziale da triage SOC");
        transmitPrenotificaENotifica(i);

        LocalDateTime registered = LocalDateTime.ofInstant(TestInfrastructure.T0.plus(Duration.ofDays(3)), ScenarioSupport.ROME);
        MetricsForm resolved = ScenarioSupport.metrics(40, false, 0, "30");
        resolved.setResolvedAt(registered);
        incidents.updateMetrics(i.getId(), resolved, "operatore");

        NotificationDocument rf = scenario.openDraft(i.getId(), DocumentType.RELAZIONE_FINALE);
        NotificationPayload p = scenario.complete(rf); // dichiara una risoluzione diversa (rilevamento + 2 giorni)
        scenario.save(rf, p);

        assertThatThrownBy(() -> scenario.transmit(rf))
                .isInstanceOfSatisfying(DocumentIncompleteException.class, e ->
                        assertThat(e.getViolations()).anyMatch(v -> v.message().contains("valore diverso da quello registrato")));
    }
}
