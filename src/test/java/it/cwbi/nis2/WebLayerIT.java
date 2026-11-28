package it.cwbi.nis2;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.support.IntegrationTest;
import it.cwbi.nis2.support.ScenarioSupport;
import it.cwbi.nis2.support.TestInfrastructure;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

/** Sicurezza (segregazione dei compiti) e rendering di tutte le pagine dell'interfaccia. */
@IntegrationTest
class WebLayerIT {

    @Autowired MockMvc mvc;
    @Autowired ScenarioSupport scenario;

    @Test
    void operatorCannotTransmitOnlyTheCsirtContactCan() throws Exception {
        scenario.clock().set(TestInfrastructure.T0);
        Incident i = scenario.register("SCT_INST", "Sicurezza: SCT Inst", ScenarioSupport.metrics(12, false, 0, "8"));
        NotificationDocument pn = scenario.openDraft(i.getId(), DocumentType.PRE_NOTIFICA);
        mvc.perform(post("/api/v1/documents/{id}/transmit", pn.getId()).with(httpBasic("operatore", "operatore")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/documents/{id}/transmit", pn.getId()).with(httpBasic("referente", "referente")))
                .andExpect(status().isUnprocessableEntity()); // autorizzato, ma non ancora classificato
        mvc.perform(get("/api/v1/incidents")).andExpect(status().isUnauthorized());
    }

    @Test
    void allPagesRender() throws Exception {
        scenario.clock().set(TestInfrastructure.T0);
        Incident i = scenario.register("VOP", "Rendering pagine", ScenarioSupport.metrics(40, false, 1000, "25"));
        scenario.classify(i.getId(), List.of("IS-3"), List.of("BC:IM_AV", "BC:SE_LO"), "Classificazione per test UI");
        NotificationDocument pn = scenario.openDraft(i.getId(), DocumentType.PRE_NOTIFICA);
        var referente = user("referente").roles("OPERATORE", "REFERENTE");
        for (String url : List.of("/", "/incidenti/nuovo", "/incidenti/" + i.getId(), "/incidenti/" + i.getId() + "/classificazione",
                "/documenti/" + pn.getId(), "/tassonomia", "/regole", "/matrice")) {
            mvc.perform(get(url).with(referente)).andExpect(status().isOk())
                    .andExpect(content().string(Matchers.containsString("NIS2 Notifiche")));
        }
        mvc.perform(get("/documenti/{id}/pdf", pn.getId()).with(referente))
                .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"));
        mvc.perform(get("/documenti/{id}/json", pn.getId()).with(referente))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith("application/json"));
        mvc.perform(get("/api/v1/documents/{id}/pdf", pn.getId()).with(httpBasic("operatore", "operatore")))
                .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"));
        mvc.perform(get("/api/v1/field-matrix.md").with(httpBasic("operatore", "operatore"))).andExpect(status().isOk());
        mvc.perform(get("/login")).andExpect(status().isOk());
    }
}
