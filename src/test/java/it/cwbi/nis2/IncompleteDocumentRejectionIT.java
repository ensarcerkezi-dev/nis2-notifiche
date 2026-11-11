package it.cwbi.nis2;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.dto.NotificationPayload;
import it.cwbi.nis2.support.IntegrationTest;
import it.cwbi.nis2.support.ScenarioSupport;
import it.cwbi.nis2.support.TestInfrastructure;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Per ciascuno dei tre adempimenti, un documento privo di un campo obbligatorio SPECIFICO di
 * quell'adempimento viene rifiutato dall'API REST con HTTP 422 e l'elenco delle violazioni.
 */
@IntegrationTest
class IncompleteDocumentRejectionIT {

    @Autowired ScenarioSupport scenario;
    @Autowired MockMvc mvc;

    private Incident significantClassified(String title) {
        scenario.clock().set(TestInfrastructure.T0);
        Incident i = scenario.register("VOP", title, ScenarioSupport.metrics(40, false, 0, "30"));
        scenario.classify(i.getId(), List.of("IS-3"),
                List.of("BC:IM:AV", "BC:SE:ME", "BC:RO:MA", "TT:AV:DD"), "Classificazione iniziale da triage SOC");
        return i;
    }

    private void expectRejected(NotificationDocument doc, String missingField) throws Exception {
        mvc.perform(post("/api/v1/documents/{id}/transmit", doc.getId()).with(httpBasic("referente", "referente")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.type").value("urn:cwbi:nis2:errore:documento-incompleto"))
                .andExpect(jsonPath("$.documento").value(doc.getDocumentUid()))
                .andExpect(jsonPath("$.violazioni[*].field", hasItem(missingField)));
    }

    @Test
    void incompletePreNotificationIsRejected() throws Exception {
        Incident i = significantClassified("Rifiuto PN incompleta");
        NotificationDocument pn = scenario.openDraft(i.getId(), DocumentType.PRE_NOTIFICA);
        NotificationPayload p = scenario.complete(pn);
        p.setPossibileImpattoTransfrontaliero(null); // obbligatorio gia' nella pre-notifica (art. 25 c. 5 a)
        scenario.save(pn, p);
        expectRejected(pn, "possibileImpattoTransfrontaliero");
    }

    @Test
    void incompleteNotificationIsRejected() throws Exception {
        Incident i = significantClassified("Rifiuto NT incompleta");
        NotificationDocument pn = scenario.openDraft(i.getId(), DocumentType.PRE_NOTIFICA);
        scenario.save(pn, scenario.complete(pn));
        scenario.transmit(pn);
        NotificationDocument nt = scenario.openDraft(i.getId(), DocumentType.NOTIFICA);
        NotificationPayload p = scenario.complete(nt);
        p.setValutazioneImpatto(" "); // obbligatorio solo dalla notifica (art. 25 c. 5 b)
        scenario.save(nt, p);
        expectRejected(nt, "valutazioneImpatto");
    }

    @Test
    void incompleteFinalReportIsRejected() throws Exception {
        Incident i = significantClassified("Rifiuto RF incompleta");
        NotificationDocument pn = scenario.openDraft(i.getId(), DocumentType.PRE_NOTIFICA);
        scenario.save(pn, scenario.complete(pn));
        scenario.transmit(pn);
        NotificationDocument nt = scenario.openDraft(i.getId(), DocumentType.NOTIFICA);
        scenario.save(nt, scenario.complete(nt));
        scenario.clock().advance(Duration.ofHours(30));
        scenario.transmit(nt);
        NotificationDocument rf = scenario.openDraft(i.getId(), DocumentType.RELAZIONE_FINALE);
        NotificationPayload p = scenario.complete(rf);
        p.setCausaOriginaria(null); // obbligatorio solo nella relazione finale (art. 25 c. 5 d n. 2)
        scenario.save(rf, p);
        expectRejected(rf, "causaOriginaria");
    }

    @Test
    void conditionalFieldIsRequiredOnlyWhenTriggered() throws Exception {
        Incident i = significantClassified("Rifiuto RF condizionale");
        NotificationDocument pn = scenario.openDraft(i.getId(), DocumentType.PRE_NOTIFICA);
        scenario.save(pn, scenario.complete(pn));
        scenario.transmit(pn);
        NotificationDocument nt = scenario.openDraft(i.getId(), DocumentType.NOTIFICA);
        scenario.save(nt, scenario.complete(nt));
        scenario.transmit(nt);
        NotificationDocument rf = scenario.openDraft(i.getId(), DocumentType.RELAZIONE_FINALE);
        NotificationPayload p = scenario.complete(rf);
        p.setDatiPersonaliCoinvolti(it.cwbi.nis2.validation.Valutazione.SI); // => estremi notifica Garante obbligatori
        scenario.save(rf, p);
        expectRejected(rf, "riferimentoNotificaGarante");
    }
}
