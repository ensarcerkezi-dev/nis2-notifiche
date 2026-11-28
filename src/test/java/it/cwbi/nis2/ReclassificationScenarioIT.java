package it.cwbi.nis2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import it.cwbi.nis2.domain.AuditEvent;
import it.cwbi.nis2.domain.DocumentStatus;
import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.ImmutableDocumentException;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.dto.MetricsForm;
import it.cwbi.nis2.dto.NotificationPayload;
import it.cwbi.nis2.repository.AuditEventRepository;
import it.cwbi.nis2.service.DocumentService;
import it.cwbi.nis2.service.IncidentService;
import it.cwbi.nis2.support.GeneratedDocs;
import it.cwbi.nis2.support.IntegrationTest;
import it.cwbi.nis2.support.ScenarioSupport;
import it.cwbi.nis2.support.TestInfrastructure;
import it.cwbi.nis2.validation.Valutazione;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.util.function.Supplier;

/**
 * Scenario simulato completo con <b>riclassificazione tardiva</b> (dopo la notifica delle 72 ore).
 * <p>
 * Contesto: il servizio VOP di CSE subisce un degrado attribuito a un DDoS (IS-3). Pre-notifica e
 * notifica vengono trasmesse. Al giorno 9 l'analisi forense rivela che il DDoS era un diversivo per
 * sfruttare una vulnerabilita' n-day ed esfiltrare coppie IBAN-nominativo: l'incidente viene
 * riclassificato (IS-1, IS-3, IS-4). Il test produce la traccia di esecuzione con stati e
 * identificativi di versione prima e dopo, e verifica l'immutabilita' dei documenti trasmessi.
 * Nessun sistema o dato reale e' coinvolto.
 */
@IntegrationTest
@Order(1) // primo test a registrare incidenti: codice INC-2026-0001 e artefatti riproducibili
class ReclassificationScenarioIT {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Autowired ScenarioSupport scenario;
    @Autowired DocumentService documents;
    @Autowired IncidentService incidents;
    @Autowired AuditEventRepository audit;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper objectMapper;
    @Autowired PlatformTransactionManager transactionManager;

    /** Le letture che attraversano associazioni lazy avvengono in una transazione di sola lettura. */
    private <T> T tx(Supplier<T> s) {
        TransactionTemplate t = new TransactionTemplate(transactionManager);
        t.setReadOnly(true);
        return t.execute(status -> s.get());
    }

    private final StringBuilder trace = new StringBuilder();
    private int step = 0;

    @Test
    void lateReclassificationKeepsTransmittedDocumentsImmutableAndIsReportedInTheFinalReport() throws Exception {
        trace.append("# Traccia di esecuzione - scenario di riclassificazione tardiva\n\n")
             .append("Generata automaticamente da `ReclassificationScenarioIT` (PostgreSQL reale, orologio simulato). ")
             .append("Orari nel fuso Europe/Rome. Hash = primi 16 caratteri dello SHA-256 del JSON congelato.\n\n")
             .append("| Passo | Istante | Azione | Stato incidente | Documenti (id versione: stato, rev. classificazione, hash) |\n")
             .append("|---|---|---|---|---|\n");

        // 1. registrazione
        scenario.clock().set(TestInfrastructure.T0);
        MetricsForm m = ScenarioSupport.metrics(47, false, 480_000, "38");
        m.setSuspectedMalicious(true);
        Incident inc = scenario.register("VOP", "Degrado del servizio Verification of Payee", m);
        Long id = inc.getId();
        log(id, "Registrazione evento VOP (47 min, 38% richieste fallite): regola R08 soddisfatta, flusso attivato");

        // 2. classificazione iniziale
        scenario.clock().advance(Duration.ofMinutes(20));
        scenario.classify(id, List.of("IS-3"),
                List.of("BC:IM_AV", "BC:SE_ME", "BC:RO_MA", "BC:VG_IT", "TT:AV_DD", "AC:IN_SW-AP_WO", "AC:OU_IM"),
                "Triage SOC: attacco DDoS volumetrico sul front-end del servizio VOP");
        log(id, "Classificazione iniziale rev. 1: IS-3 (DDoS, disponibilita')");

        // 3. pre-notifica (entro 24h)
        scenario.clock().advance(Duration.ofHours(5));
        NotificationDocument pn = scenario.openDraft(id, DocumentType.PRE_NOTIFICA);
        NotificationPayload pnp = scenario.complete(pn);
        pnp.setSospettoAttoMalevolo(Valutazione.SI);
        scenario.save(pn, pnp);
        pn = scenario.transmit(pn);
        log(id, "Trasmissione pre-notifica (T+5h20m, termine 24h)");

        // 4. notifica (entro 72h)
        scenario.clock().advance(Duration.ofHours(45));
        NotificationDocument nt = scenario.openDraft(id, DocumentType.NOTIFICA);
        scenario.save(nt, scenario.complete(nt));
        nt = scenario.transmit(nt);
        log(id, "Trasmissione notifica (T+50h20m, termine 72h); aperta bozza relazione finale");

        Map<String, String> hashesBefore = transmittedHashes(id);
        String before = snapshot(id);
        NotificationDocument rfV1 = scenario.openDraft(id, DocumentType.RELAZIONE_FINALE);
        assertThat(rfV1.getVersionNo()).isEqualTo(1);
        assertThat(rfV1.getDeadlineAt()).isEqualTo(nt.getTransmittedAt().atZone(ScenarioSupport.ROME).plusMonths(1).toInstant());

        // 5. evidenze forensi: aggiornamento grandezze
        scenario.clock().set(TestInfrastructure.T0.plus(Duration.ofDays(9)));
        MetricsForm forensic = ScenarioSupport.metrics(47, false, 480_000, "38");
        forensic.setSuspectedMalicious(true);
        forensic.setConfidentialityLoss(true);
        forensic.setUnauthorizedAccess(true);
        incidents.updateMetrics(id, forensic, "operatore");
        log(id, "Analisi forense: perdita di riservatezza e accesso non autorizzato (R04, R06 soddisfatte)");

        // 6. riclassificazione tardiva
        scenario.clock().advance(Duration.ofMinutes(30));
        scenario.classify(id, List.of("IS-1", "IS-3", "IS-4"),
                List.of("BC:IM_AV", "BC:IM_DX", "BC:IM_AP", "BC:SE_HI", "BC:RO_MA", "BC:VG_IT", "TT:AV_DD",
                        "TT:DE_FI", "TT:DE_PD", "TT:VU_N-", "TA:AM_PR", "TA:AD_CR", "AC:IN_SW-AP_WO", "AC:VE_EV", "AC:OU_ST"),
                "Analisi forense (giorno 9): il DDoS ha mascherato lo sfruttamento di una vulnerabilita' n-day del "
                        + "componente di matching VOP con esfiltrazione di coppie IBAN-nominativo; riqualificazione in IS-1 e IS-4");
        log(id, "RICLASSIFICAZIONE TARDIVA rev. 1 -> rev. 2 (IS-1, IS-3, IS-4): bozza RF v1 sostituita da RF v2");
        String after = snapshot(id);

        // --- verifiche di immutabilita'
        assertThat(transmittedHashes(id)).isEqualTo(hashesBefore);
        assertThat(documents.verifyIntegrity(pn.getId()).intact()).isTrue();
        assertThat(documents.verifyIntegrity(nt.getId()).intact()).isTrue();
        Long pnId = pn.getId();
        Long ntIdCheck = nt.getId();
        assertThat(tx(() -> documents.get(pnId).getClassification().getRevision())).isEqualTo(1);
        assertThat(tx(() -> documents.get(ntIdCheck).getClassification().getRevision())).isEqualTo(1);
        assertThat(documents.get(rfV1.getId()).getStatus()).isEqualTo(DocumentStatus.SOSTITUITO);
        NotificationDocument rfV2 = scenario.openDraft(id, DocumentType.RELAZIONE_FINALE);
        assertThat(rfV2.getVersionNo()).isEqualTo(2);
        Long rfV2Id = rfV2.getId();
        assertThat(tx(() -> documents.get(rfV2Id).getClassification().getRevision())).isEqualTo(2);

        Long ntId = nt.getId();
        assertThatThrownBy(() -> documents.saveDraft(ntId, new NotificationPayload(), "operatore"))
                .isInstanceOf(ImmutableDocumentException.class);
        assertThatThrownBy(() -> jdbc.update("UPDATE notification_document SET payload = '{}' WHERE id = ?", ntId))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("NIS2-IMMUTABLE");
        assertThatThrownBy(() -> jdbc.update("DELETE FROM classification_value WHERE classification_id = "
                + "(SELECT id FROM incident_classification WHERE incident_id = ? AND revision = 1)", id))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("NIS2-IMMUTABLE");
        log(id, "Tentativi di modifica di NT v1 (servizio e SQL diretto) e della rev. 1: RIFIUTATI");

        // 7. relazione finale (entro un mese dalla notifica)
        scenario.clock().set(TestInfrastructure.T0.plus(Duration.ofDays(20)));
        NotificationPayload rfp = scenario.complete(rfV2);
        rfp.setDatiPersonaliCoinvolti(Valutazione.SI);
        rfp.setRiferimentoNotificaGarante("Notifica art. 33 GDPR simulata, prot. SIM-2026-0042 del 19/11/2026");
        scenario.save(rfV2, rfp);
        rfV2 = scenario.transmit(rfV2);
        log(id, "Trasmissione relazione finale v2 con sezione di riclassificazione; incidente CHIUSO");

        JsonNode rfJson = objectMapper.readTree(rfV2.getJsonContent());
        JsonNode r = rfJson.path("riclassificazioni").get(0);
        assertThat(r.path("classificazionePrecedente").asString()).startsWith("IS-3 |");
        assertThat(r.path("classificazioneNuova").asString()).startsWith("IS-1,IS-3,IS-4 |");
        assertThat(r.path("motivazione").asString()).contains("Analisi forense");
        assertThat(r.path("successivaAllaNotifica72h").asBoolean()).isTrue();
        assertThat(r.path("documentiGiaTrasmessiImmutati").toString()).contains(pn.getDocumentUid(), nt.getDocumentUid());
        assertThat(transmittedHashes(id)).containsAllEntriesOf(hashesBefore);

        // --- artefatti
        trace.append("\n## Stato dei documenti PRIMA della riclassificazione\n\n").append(before)
             .append("\n## Stato dei documenti DOPO la riclassificazione\n\n").append(after)
             .append("\n## Stato finale\n\n").append(snapshot(id))
             .append("\n## Sezione di riclassificazione della relazione finale (JSON)\n\n```json\n")
             .append(objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(rfJson.path("riclassificazioni")))
             .append("\n```\n\n## Registro di audit\n\n| Istante | Attore | Evento | Dettagli |\n|---|---|---|---|\n");
        for (AuditEvent a : audit.findByIncidentIdOrderByOccurredAtAscIdAsc(id)) {
            trace.append("| ").append(a.getOccurredAt().atZone(ScenarioSupport.ROME).format(FMT)).append(" | ")
                 .append(a.getActor()).append(" | ").append(a.getEventType()).append(" | ")
                 .append(a.getDetails().replace("|", "/")).append(" |\n");
        }
        GeneratedDocs.write("traccia-riclassificazione.md", trace.toString());
        for (NotificationDocument d : documents.ofIncident(id)) {
            if (d.isTransmitted()) {
                String base = "scenario-" + d.getDocumentUid().replace('/', '_');
                GeneratedDocs.write(base + ".json", d.getJsonContent());
                GeneratedDocs.write(base + ".pdf", d.getPdfContent());
            }
        }
    }

    private void log(Long incidentId, String action) {
        step++;
        Incident i = incidents.get(incidentId);
        String docs = tx(() -> {
            StringBuilder sb = new StringBuilder();
            for (NotificationDocument d : documents.ofIncident(incidentId)) {
                sb.append(sb.isEmpty() ? "" : "<br>").append(describe(d));
            }
            return sb.toString();
        });
        trace.append("| ").append(step).append(" | ")
             .append(scenario.clock().instant().atZone(ScenarioSupport.ROME).format(FMT)).append(" | ")
             .append(action).append(" | ").append(i.getStatus()).append(" | ")
             .append(docs.isEmpty() ? "-" : docs).append(" |\n");
    }

    private String describe(NotificationDocument d) {
        return "`" + d.getDocumentUid() + "`: " + d.getStatus()
                + ", rev. " + (d.getClassification() == null ? "-" : d.getClassification().getRevision())
                + (d.getJsonSha256() == null ? "" : ", " + d.getJsonSha256().substring(0, 16));
    }

    private String snapshot(Long incidentId) {
        return tx(() -> snapshotInTx(incidentId));
    }

    private String snapshotInTx(Long incidentId) {
        StringBuilder sb = new StringBuilder("| Identificativo di versione | Adempimento | Stato | Rev. classificazione | Trasmesso | SHA-256 JSON | Sostituito da |\n|---|---|---|---|---|---|---|\n");
        for (NotificationDocument d : documents.ofIncident(incidentId)) {
            sb.append("| `").append(d.getDocumentUid()).append("` | ").append(d.getType().label()).append(" | ")
              .append(d.getStatus()).append(" | ")
              .append(d.getClassification() == null ? "-" : d.getClassification().getRevision()).append(" | ")
              .append(d.getTransmittedAt() == null ? "-" : d.getTransmittedAt().atZone(ScenarioSupport.ROME).format(FMT)).append(" | ")
              .append(d.getJsonSha256() == null ? "-" : "`" + d.getJsonSha256() + "`").append(" | ")
              .append(d.getSupersededBy() == null ? "-" : "`" + d.getSupersededBy().getDocumentUid() + "`").append(" |\n");
        }
        return sb.toString();
    }

    private Map<String, String> transmittedHashes(Long incidentId) {
        Map<String, String> m = new LinkedHashMap<>();
        documents.ofIncident(incidentId).stream().filter(NotificationDocument::isTransmitted)
                .forEach(d -> m.put(d.getDocumentUid(), d.getJsonSha256() + "/" + d.getPdfSha256()));
        return m;
    }
}
