package it.cwbi.nis2;

import static org.assertj.core.api.Assertions.assertThat;

import it.cwbi.nis2.domain.DocumentStatus;
import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.service.DocumentService;
import it.cwbi.nis2.support.ScenarioSupport;
import it.cwbi.nis2.support.TestInfrastructure;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Verifica su un <b>server HTTP reale</b> (Tomcat su porta casuale, client {@link HttpClient}), non simulato:
 * e' il test che ha rivelato un difetto invisibile a MockMvc, cioe' la risposta 401 delle API sostituita da un
 * rinvio alla pagina di login quando il contenitore inoltrava la richiesta alla pagina di errore.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import({TestInfrastructure.class, ScenarioSupport.class})
class HttpContractIT {

    @Value("${local.server.port}") int port;
    @Autowired ScenarioSupport scenario;
    @Autowired DocumentService documents;

    private String url(String path) { return "http://localhost:" + port + path; }

    private static String basic(String user) {
        return "Basic " + Base64.getEncoder().encodeToString((user + ":" + user).getBytes(StandardCharsets.UTF_8));
    }

    private static HttpResponse<String> send(HttpClient client, HttpRequest.Builder request) throws Exception {
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    @Test
    void theApiAnswers401WithoutCredentialsAndNeverSetsACookie() throws Exception {
        HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build();

        HttpResponse<String> anonymous = send(client, HttpRequest.newBuilder(URI.create(url("/api/v1/incidents"))));
        assertThat(anonymous.statusCode()).isEqualTo(401);
        assertThat(anonymous.headers().firstValue("WWW-Authenticate")).hasValueSatisfying(v -> assertThat(v).startsWith("Basic"));
        assertThat(anonymous.headers().firstValue("Set-Cookie")).isEmpty();
        assertThat(anonymous.headers().firstValue("Location")).isEmpty();

        HttpResponse<String> authenticated = send(client, HttpRequest.newBuilder(URI.create(url("/api/v1/incidents")))
                .header("Authorization", basic("operatore")));
        assertThat(authenticated.statusCode()).isEqualTo(200);
        assertThat(authenticated.headers().firstValue("Set-Cookie")).isEmpty();

        // l'interfaccia, invece, rinvia l'utente anonimo alla pagina di login
        HttpResponse<String> home = send(client, HttpRequest.newBuilder(URI.create(url("/"))));
        assertThat(home.statusCode()).isEqualTo(302);
        assertThat(home.headers().firstValue("Location")).hasValueSatisfying(v -> assertThat(v).contains("/login"));
        assertThat(send(client, HttpRequest.newBuilder(URI.create(url("/actuator/health")))).statusCode()).isEqualTo(200);
    }

    @Test
    void aRealBrowserSessionCannotTransmitThroughTheApi() throws Exception {
        scenario.clock().set(TestInfrastructure.T0);
        Incident i = scenario.register("VOP", "HTTP reale: sessione verso API", ScenarioSupport.metrics(40, false, 0, "30"));
        scenario.classify(i.getId(), List.of("IS-3"), List.of("BC:IM:AV", "BC:SE:ME"), "Classificazione per test HTTP");
        NotificationDocument pn = scenario.openDraft(i.getId(), DocumentType.PRE_NOTIFICA);
        scenario.save(pn, scenario.complete(pn));

        // login come farebbe il browser: pagina di login, token CSRF, invio del form, cookie di sessione
        HttpClient browser = HttpClient.newBuilder().cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NORMAL).build();
        String loginPage = send(browser, HttpRequest.newBuilder(URI.create(url("/login")))).body();
        Matcher token = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(loginPage);
        assertThat(token.find()).as("token CSRF nel form di login").isTrue();
        HttpResponse<String> afterLogin = send(browser, HttpRequest.newBuilder(URI.create(url("/login")))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("username=referente&password=referente&_csrf=" + token.group(1))));
        assertThat(afterLogin.statusCode()).isEqualTo(200);
        assertThat(afterLogin.body()).contains("Eventi e incidenti").contains("referente CSIRT");

        // la richiesta "forgiata" verso le API viaggia con il cookie di sessione ma senza credenziali Basic: rifiutata
        HttpResponse<String> forged = send(browser, HttpRequest.newBuilder(URI.create(url("/api/v1/documents/" + pn.getId() + "/transmit")))
                .POST(HttpRequest.BodyPublishers.noBody()));
        assertThat(forged.statusCode()).isEqualTo(401);
        assertThat(documents.get(pn.getId()).getStatus()).isEqualTo(DocumentStatus.BOZZA);
    }
}
