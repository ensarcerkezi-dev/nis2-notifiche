package it.cwbi.nis2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.cwbi.nis2.domain.DocumentStatus;
import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.service.DocumentService;
import it.cwbi.nis2.support.IntegrationTest;
import it.cwbi.nis2.support.ScenarioSupport;
import it.cwbi.nis2.support.TestInfrastructure;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Separazione fra interfaccia (sessione + token CSRF) e API REST (senza stato, HTTP Basic).
 * <p>
 * Lo scenario di attacco che i test escludono: il referente CSIRT e' autenticato nell'interfaccia e visita una
 * pagina ostile che invia una richiesta alle API con il suo cookie di sessione, facendogli <b>trasmettere</b> un
 * documento al CSIRT Italia a sua insaputa (operazione irreversibile).
 */
@IntegrationTest
class SecurityHardeningIT {

    @Autowired MockMvc mvc;
    @Autowired ScenarioSupport scenario;
    @Autowired DocumentService documents;

    private MockHttpSession loginAs(String user) throws Exception {
        MvcResult login = mvc.perform(formLogin("/login").user(user).password(user))
                .andExpect(authenticated().withUsername(user)).andReturn();
        return (MockHttpSession) login.getRequest().getSession(false);
    }

    private NotificationDocument completeClassifiedPreNotification(String title) {
        scenario.clock().set(TestInfrastructure.T0);
        Incident i = scenario.register("VOP", title, ScenarioSupport.metrics(40, false, 0, "30"));
        scenario.classify(i.getId(), List.of("IS-3"), List.of("BC:IM:AV", "BC:SE:ME"), "Classificazione per test di sicurezza");
        NotificationDocument pn = scenario.openDraft(i.getId(), DocumentType.PRE_NOTIFICA);
        return scenario.save(pn, scenario.complete(pn));
    }

    @Test
    void theBrowserSessionIsNotAcceptedByTheApi() throws Exception {
        NotificationDocument pn = completeClassifiedPreNotification("Sicurezza: sessione verso API");
        MockHttpSession session = loginAs("referente");

        // la sessione dell'interfaccia funziona sull'interfaccia...
        mvc.perform(get("/").session(session)).andExpect(status().isOk());
        // ...ma non autentica le API: senza credenziali Basic la trasmissione e' rifiutata e il documento resta in bozza
        mvc.perform(post("/api/v1/documents/{id}/transmit", pn.getId()).session(session))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", containsString("Basic")));
        assertThat(documents.get(pn.getId()).getStatus()).isEqualTo(DocumentStatus.BOZZA);

        // con le credenziali esplicite la stessa richiesta e' accettata
        mvc.perform(post("/api/v1/documents/{id}/transmit", pn.getId()).with(httpBasic("referente", "referente")))
                .andExpect(status().isOk());
        assertThat(documents.get(pn.getId()).getStatus()).isEqualTo(DocumentStatus.TRASMESSO);
    }

    @Test
    void theApiIsStatelessAndNeverCreatesASession() throws Exception {
        MvcResult result = mvc.perform(get("/api/v1/incidents").with(httpBasic("operatore", "operatore")))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Set-Cookie")).andReturn();
        assertThat(result.getRequest().getSession(false)).isNull();
    }

    @Test
    void stateChangingRequestsOfTheUiRequireTheCsrfToken() throws Exception {
        NotificationDocument pn = completeClassifiedPreNotification("Sicurezza: CSRF interfaccia");
        MockHttpSession session = loginAs("referente");

        // richiesta "forgiata": sessione valida ma nessun token -> rifiutata, il documento resta in bozza
        mvc.perform(post("/documenti/{id}", pn.getId()).session(session).param("action", "trasmetti"))
                .andExpect(status().isForbidden());
        assertThat(documents.get(pn.getId()).getStatus()).isEqualTo(DocumentStatus.BOZZA);

        // richiesta legittima (il form Thymeleaf include il token)
        mvc.perform(post("/documenti/{id}", pn.getId()).session(session).with(csrf()).param("action", "salva"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void pagesCarryARestrictiveContentSecurityPolicy() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'self'")))
                .andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")))
                .andExpect(header().string("Content-Security-Policy", not(containsString("unsafe-inline"))))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Referrer-Policy", "same-origin"))
                .andExpect(content().string(not(containsString("<script"))));
    }

    /**
     * La policy non ammette deroghe ({@code 'unsafe-inline'}): le pagine devono quindi restare prive di stili e
     * script in linea. L'unico script e' quello di Bootstrap (menu a scomparsa), file esterno della stessa origine.
     */
    @Test
    void authenticatedPagesHaveNoInlineStylesOrScripts() throws Exception {
        MockHttpSession session = loginAs("referente");
        NotificationDocument pn = completeClassifiedPreNotification("Pagine senza stili in linea");
        long incidentId = pn.getIncident().getId();
        for (String url : List.of("/", "/incidenti/nuovo", "/regole", "/tassonomia", "/matrice", "/incidenti/" + incidentId,
                "/incidenti/" + incidentId + "/classificazione", "/documenti/" + pn.getId())) {
            String html = mvc.perform(get(url).session(session)).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            assertThat(html).as(url).doesNotContain(" style=").doesNotContain("<style").doesNotContain("<script>")
                    .doesNotContainPattern("\\son[a-z]+=\"");
            assertThat(html.split("<script", -1)).as(url + ": un solo script, esterno").hasSize(2);
            assertThat(html).as(url).containsPattern("<script src=\"/webjars/bootstrap/[^\"]*js/bootstrap\\.min\\.js\"");
        }
        mvc.perform(get("/webjars/bootstrap/js/bootstrap.min.js")).andExpect(status().isOk());
        // la deroga per gli stili in linea vale solo per Swagger UI, e mai per gli script
        mvc.perform(get("/swagger-ui/index.html").session(session)).andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy", containsString("style-src 'self' 'unsafe-inline'")))
                .andExpect(header().string("Content-Security-Policy", not(containsString("script-src"))));
    }

    @Test
    void anInvalidRequestBodyIsReportedAsProblemDetailsWithTheViolations() throws Exception {
        mvc.perform(post("/api/v1/incidents").with(httpBasic("operatore", "operatore"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("urn:cwbi:nis2:errore:richiesta-non-valida"))
                .andExpect(jsonPath("$.violazioni[*].field", hasItem("title")))
                .andExpect(jsonPath("$.violazioni[*].field", hasItem("serviceCode")));
        mvc.perform(post("/api/v1/incidents").with(httpBasic("operatore", "operatore"))
                        .contentType(MediaType.APPLICATION_JSON).content("non e' json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("urn:cwbi:nis2:errore:richiesta-non-valida"));
    }

    @Test
    void theOpenApiDescriptionDeclaresBasicAuthentication() throws Exception {
        MockHttpSession session = loginAs("operatore");
        mvc.perform(get("/v3/api-docs").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.basicAuth.scheme").value("basic"));
        mvc.perform(get("/v3/api-docs")).andExpect(status().is3xxRedirection()); // anonimo: rinvio al login
    }

    @Test
    void unknownResourcesProduceAnErrorPageWithoutTechnicalDetails() throws Exception {
        MockHttpSession session = loginAs("operatore");
        mvc.perform(get("/incidenti/{id}", 999_999).session(session))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Pagina non trovata")))
                .andExpect(content().string(not(containsString("Exception"))));
    }
}
