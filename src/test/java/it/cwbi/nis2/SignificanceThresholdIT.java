package it.cwbi.nis2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import it.cwbi.nis2.domain.DocumentStatus;
import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.IncidentStatus;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.service.BusinessRuleException;
import it.cwbi.nis2.service.DocumentService;
import it.cwbi.nis2.service.SignificanceService;
import it.cwbi.nis2.support.GeneratedDocs;
import it.cwbi.nis2.support.IntegrationTest;
import it.cwbi.nis2.support.ScenarioSupport;
import it.cwbi.nis2.support.TestInfrastructure;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Due scenari che dimostrano il funzionamento della soglia (regola contestuale R08_VOP_DEGRADO:
 * richieste VOP fallite &gt; 10% per &gt; 15 minuti):
 * un incidente immediatamente al di sopra attiva il flusso di notifica, uno immediatamente al di
 * sotto non lo attiva.
 */
@IntegrationTest
class SignificanceThresholdIT {

    @Autowired ScenarioSupport scenario;
    @Autowired DocumentService documents;
    @Autowired SignificanceService significance;

    @Test
    void justAboveTheThresholdActivatesTheNotificationFlow() throws Exception {
        scenario.clock().set(TestInfrastructure.T0);
        Incident above = scenario.register("VOP", "Soglia: VOP 16 minuti, 11% fallite",
                ScenarioSupport.metrics(16, false, 0, "11"));

        assertThat(above.isSignificant()).isTrue();
        assertThat(above.getStatus()).isEqualTo(IncidentStatus.FLUSSO_ATTIVO);
        assertThat(above.getSignificantSince()).isEqualTo(above.getAwareAt());
        List<NotificationDocument> docs = documents.ofIncident(above.getId());
        assertThat(docs).singleElement().satisfies(d -> {
            assertThat(d.getType()).isEqualTo(DocumentType.PRE_NOTIFICA);
            assertThat(d.getStatus()).isEqualTo(DocumentStatus.BOZZA);
            assertThat(d.getDeadlineAt()).isEqualTo(above.getAwareAt().plus(Duration.ofHours(24)));
        });
        String explanation = significance.history(above.getId()).get(0).getExplanation();
        assertThat(explanation).contains("R08_VOP_DEGRADO: SODDISFATTA");
        GeneratedDocs.write("soglia-sopra.txt", above.getCode() + "\n" + explanation + "\n");
    }

    @Test
    void justBelowTheThresholdDoesNotActivateTheFlow() throws Exception {
        scenario.clock().set(TestInfrastructure.T0);
        Incident below = scenario.register("VOP", "Soglia: VOP 15 minuti, 11% fallite",
                ScenarioSupport.metrics(15, false, 0, "11"));

        assertThat(below.isSignificant()).isFalse();
        assertThat(below.getStatus()).isEqualTo(IncidentStatus.NON_SIGNIFICATIVO);
        assertThat(below.getSignificantSince()).isNull();
        assertThat(documents.ofIncident(below.getId())).isEmpty();
        assertThatThrownBy(() -> documents.createDraft(below.getId(), DocumentType.PRE_NOTIFICA, "operatore"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Flusso di notifica non attivo");
        String explanation = significance.history(below.getId()).get(0).getExplanation();
        assertThat(explanation).contains("R08_VOP_DEGRADO: non soddisfatta").contains("DURATA_MINUTI = 15 > 15 -> falso");
        GeneratedDocs.write("soglia-sotto.txt", below.getCode() + "\n" + explanation + "\n");
    }

    @Test
    void anEventThatBecomesSignificantLaterStartsTheClockAtThatMoment() {
        scenario.clock().set(TestInfrastructure.T0);
        Incident i = scenario.register("HB", "Degrado home banking in evoluzione", ScenarioSupport.metrics(20, true, 0, "0"));
        assertThat(i.isSignificant()).isFalse();
        scenario.clock().advance(Duration.ofMinutes(25));
        var updated = scenario.clock().instant();
        i = scenarioUpdate(i.getId(), 45);
        assertThat(i.isSignificant()).isTrue();
        assertThat(i.getSignificantSince()).isEqualTo(updated);
    }

    @Autowired it.cwbi.nis2.service.IncidentService incidents;

    private Incident scenarioUpdate(Long id, int minutes) {
        return incidents.updateMetrics(id, ScenarioSupport.metrics(minutes, true, 0, "0"), "operatore");
    }
}
