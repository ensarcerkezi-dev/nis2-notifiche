package it.cwbi.nis2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.cwbi.nis2.domain.AuditEvent;
import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.IncidentStatus;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.dto.NotificationPayload;
import it.cwbi.nis2.repository.AuditEventRepository;
import it.cwbi.nis2.service.BusinessRuleException;
import it.cwbi.nis2.service.DocumentIncompleteException;
import it.cwbi.nis2.service.ClassificationService;
import it.cwbi.nis2.service.DocumentService;
import it.cwbi.nis2.service.IncidentService;
import it.cwbi.nis2.support.IntegrationTest;
import it.cwbi.nis2.support.ScenarioSupport;
import it.cwbi.nis2.support.TestInfrastructure;
import it.cwbi.nis2.validation.Valutazione;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Regole di processo emerse dall'analisi del progetto:
 * <ul>
 *   <li>dopo la relazione finale l'incidente e' chiuso: nessuna riclassificazione "orfana", cioe' mai comunicata;</li>
 *   <li>il possibile impatto transfrontaliero e' proposto a partire dal predicato BC:VG della tassonomia
 *       (adattamento DERIVAZIONE della tabella delle discrepanze), senza mai sovrascrivere l'operatore.</li>
 * </ul>
 */
@IntegrationTest
class LifecycleRulesIT {

    private static final List<String> BASE = List.of("BC:IM_AV", "BC:SE_ME", "BC:RO_MA", "TT:AV_DD");

    @Autowired ScenarioSupport scenario;
    @Autowired DocumentService documents;
    @Autowired IncidentService incidents;
    @Autowired ClassificationService classifications;
    @Autowired AuditEventRepository audit;
    @Autowired MockMvc mvc;

    private Incident significant(String title) {
        scenario.clock().set(TestInfrastructure.T0);
        return scenario.register("VOP", title, ScenarioSupport.metrics(40, false, 0, "30"));
    }

    private static List<String> with(String... extra) {
        List<String> values = new java.util.ArrayList<>(BASE);
        values.addAll(List.of(extra));
        return values;
    }

    // ------------------------------------------------------------------ incidente chiuso

    @Test
    void aClosedIncidentCanNoLongerBeReclassifiedOrUpdated() throws Exception {
        Incident i = significant("Chiusura: nessuna riclassificazione dopo la relazione finale");
        scenario.classify(i.getId(), List.of("IS-3"), BASE, "Classificazione iniziale da triage SOC");
        scenario.transmitAllUpToFinalReport(i.getId());
        assertThat(incidents.get(i.getId()).getStatus()).isEqualTo(IncidentStatus.CHIUSO);
        int revisionsBefore = classifications.history(i.getId()).size();

        assertThatThrownBy(() -> scenario.classify(i.getId(), List.of("IS-1", "IS-3"), with("BC:IM_DX"),
                "Tentativo di riqualificazione successivo alla relazione finale"))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("chiuso");
        assertThatThrownBy(() -> incidents.updateMetrics(i.getId(), ScenarioSupport.metrics(90, true, 10, "50"), "operatore"))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("chiuso");
        assertThat(classifications.history(i.getId())).hasSize(revisionsBefore);

        // dalle API: 409 Conflict in formato Problem Details
        mvc.perform(post("/api/v1/incidents/{id}/classifications", i.getId()).with(httpBasic("referente", "referente"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isCategories\":[\"IS-1\"],\"valueCodes\":[\"BC:IM_DX\",\"BC:SE_HI\"],\"reason\":\"Riqualificazione dopo la chiusura\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:cwbi:nis2:errore:regola-di-processo"));
    }

    // ------------------------------------------------------------------ impatto transfrontaliero

    @Test
    void aVictimGeographyOutsideItalySuggestsACrossBorderImpact() {
        Incident i = significant("Transfrontaliero: vittime anche in Europa");
        NotificationDocument pn = scenario.openDraft(i.getId(), DocumentType.PRE_NOTIFICA);
        assertThat(documents.payloadOf(pn).getPossibileImpattoTransfrontaliero()).as("nessun suggerimento prima della classificazione").isNull();

        scenario.classify(i.getId(), List.of("IS-3"), with("BC:VG_IT", "BC:VG_EU"), "Clienti delle banche consorziate anche in altri Stati UE");

        NotificationPayload payload = documents.payloadOf(documents.get(pn.getId()));
        assertThat(payload.getPossibileImpattoTransfrontaliero()).isEqualTo(Valutazione.SI);
        assertThat(audit.findByIncidentIdOrderByOccurredAtAscIdAsc(i.getId())).extracting(AuditEvent::getEventType).contains("SUGGERIMENTO");
    }

    @Test
    void theSuggestionNeverOverridesTheOperatorsAnswer() {
        Incident i = significant("Transfrontaliero: la scelta dell'operatore prevale");
        NotificationDocument pn = scenario.openDraft(i.getId(), DocumentType.PRE_NOTIFICA);
        NotificationPayload chosen = documents.payloadOf(pn);
        chosen.setPossibileImpattoTransfrontaliero(Valutazione.NO);
        scenario.save(pn, chosen);

        scenario.classify(i.getId(), List.of("IS-3"), with("BC:VG_GL"), "Classificazione con area geografica globale");

        assertThat(documents.payloadOf(documents.get(pn.getId())).getPossibileImpattoTransfrontaliero()).isEqualTo(Valutazione.NO);
        assertThat(audit.findByIncidentIdOrderByOccurredAtAscIdAsc(i.getId())).extracting(AuditEvent::getEventType).doesNotContain("SUGGERIMENTO");
    }

    @Test
    void aVictimGeographyLimitedToItalySuggestsNothing() {
        Incident i = significant("Transfrontaliero: solo Italia");
        NotificationDocument pn = scenario.openDraft(i.getId(), DocumentType.PRE_NOTIFICA);
        scenario.classify(i.getId(), List.of("IS-3"), with("BC:VG_IT"), "Classificazione con vittime solo in Italia");
        assertThat(documents.payloadOf(documents.get(pn.getId())).getPossibileImpattoTransfrontaliero()).isNull();
    }

    @Test
    void afterATransmissionTheSuggestionIsAppliedToTheNewDraftVersion() {
        Incident i = significant("Transfrontaliero: suggerimento sulla nuova versione della bozza");
        scenario.classify(i.getId(), List.of("IS-3"), BASE, "Classificazione iniziale senza area geografica");
        NotificationDocument pn = scenario.openDraft(i.getId(), DocumentType.PRE_NOTIFICA);
        scenario.save(pn, scenario.complete(pn));
        scenario.transmit(pn);
        // la bozza di notifica eredita "NO" dalla pre-notifica trasmessa: il suggerimento non la tocca
        NotificationDocument nt = scenario.openDraft(i.getId(), DocumentType.NOTIFICA);
        NotificationPayload inherited = documents.payloadOf(nt);
        assertThat(inherited.getPossibileImpattoTransfrontaliero()).isEqualTo(Valutazione.NO);
        // l'operatore la azzera per rivalutarla; la riclassificazione crea NT v2 con il suggerimento
        inherited.setPossibileImpattoTransfrontaliero(null);
        scenario.save(nt, inherited);
        scenario.classify(i.getId(), List.of("IS-3"), with("BC:VG_EU"), "Riclassificazione: coinvolti prestatori di altri Stati membri");

        NotificationDocument ntV2 = scenario.openDraft(i.getId(), DocumentType.NOTIFICA);
        assertThat(ntV2.getVersionNo()).isEqualTo(2);
        assertThat(documents.payloadOf(ntV2).getPossibileImpattoTransfrontaliero()).isEqualTo(Valutazione.SI);
    }

    // ------------------------------------------------------------------ dedup della classificazione

    @Test
    void resubmittingTheSameClassificationWithFactorsInADifferentOrderIsRejected() {
        Incident i = significant("Dedup: stesse fattispecie in ordine diverso");
        scenario.classify(i.getId(), List.of("IS-3", "IS-1"), BASE, "Classificazione iniziale con due fattispecie");
        assertThatThrownBy(() -> scenario.classify(i.getId(), List.of("IS-1", "IS-3"), BASE,
                "Riclassificazione con le fattispecie invertite"))
                .isInstanceOfSatisfying(DocumentIncompleteException.class, e ->
                        assertThat(e.getViolations()).anyMatch(v -> v.message().contains("nessuna differenza")));
    }
}
