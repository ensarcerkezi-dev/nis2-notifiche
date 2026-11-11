package it.cwbi.nis2.support;

import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.dto.ClassificationCommand;
import it.cwbi.nis2.dto.IncidentForm;
import it.cwbi.nis2.dto.MetricsForm;
import it.cwbi.nis2.dto.NotificationPayload;
import it.cwbi.nis2.repository.NotificationDocumentRepository;
import it.cwbi.nis2.service.ClassificationService;
import it.cwbi.nis2.service.DocumentService;
import it.cwbi.nis2.service.IncidentService;
import it.cwbi.nis2.validation.StatoIncidente;
import it.cwbi.nis2.validation.Valutazione;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.springframework.boot.test.context.TestComponent;

/** Operazioni di scenario riusate dai test (compilazione realistica dei tre adempimenti). */
@TestComponent
public class ScenarioSupport {

    public static final ZoneId ROME = ZoneId.of("Europe/Rome");

    private final IncidentService incidents;
    private final DocumentService documents;
    private final ClassificationService classifications;
    private final NotificationDocumentRepository documentRepository;
    private final MutableClock clock;

    public ScenarioSupport(IncidentService incidents, DocumentService documents, ClassificationService classifications,
                           NotificationDocumentRepository documentRepository, MutableClock clock) {
        this.incidents = incidents;
        this.documents = documents;
        this.classifications = classifications;
        this.documentRepository = documentRepository;
        this.clock = clock;
    }

    public static MetricsForm metrics(int minutes, boolean totalOutage, int users, String failedPct) {
        MetricsForm m = new MetricsForm();
        m.setDurationMinutes(minutes);
        m.setTotalOutage(totalOutage);
        m.setAffectedUsers(users);
        m.setFailedRequestsPct(new BigDecimal(failedPct));
        return m;
    }

    public Incident register(String serviceCode, String title, MetricsForm metrics) {
        IncidentForm f = new IncidentForm();
        f.setTitle(title);
        f.setDescription("Scenario simulato: " + title);
        f.setServiceCode(serviceCode);
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), ROME);
        f.setDetectedAt(now.minusMinutes(20));
        f.setAwareAt(now);
        f.setMetrics(metrics);
        return incidents.register(f, "operatore");
    }

    public void classify(Long incidentId, List<String> is, List<String> values, String reason) {
        classify(incidentId, is, values, reason, Map.of());
    }

    public void classify(Long incidentId, List<String> is, List<String> values, String reason, Map<String, String> notes) {
        classifications.classify(incidentId, new ClassificationCommand(is, values, notes, reason), "referente");
    }

    public NotificationDocument openDraft(Long incidentId, DocumentType type) {
        return documentRepository.findFirstByIncidentIdAndTypeAndStatusOrderByVersionNoDesc(incidentId, type,
                it.cwbi.nis2.domain.DocumentStatus.BOZZA).orElseGet(() -> documents.createDraft(incidentId, type, "operatore"));
    }

    /** Completa i campi specifici dell'adempimento (quelli comuni arrivano dal riuso dei dati). */
    public NotificationPayload complete(NotificationDocument draft) {
        NotificationPayload p = documents.payloadOf(draft);
        p.setPossibileImpattoTransfrontaliero(Valutazione.NO);
        if (draft.getType() != DocumentType.PRE_NOTIFICA) {
            p.setValutazioneImpatto("Degrado del servizio VOP per tutte le banche consorziate; impatto su verifiche pre-pagamento.");
            p.setStatoIncidente(StatoIncidente.CONTENUTO);
            p.setMisureContenimento("Attivazione scrubbing DDoS del provider, rate limiting per ABI, failover sul sito secondario.");
            p.setIndicatoriCompromissione("IP sorgenti 203.0.113.0/24 (documentazione RFC 5737)");
            if (p.getDatiPersonaliCoinvolti() == null) p.setDatiPersonaliCoinvolti(Valutazione.NO);
        }
        if (draft.getType() == DocumentType.RELAZIONE_FINALE) {
            p.setStatoIncidente(StatoIncidente.RISOLTO);
            p.setDataOraInizioStimata(p.getDataOraRilevamento().minusMinutes(10));
            p.setDataOraRisoluzione(p.getDataOraRilevamento().plusDays(2));
            p.setDescrizioneDettagliata("Il 10/11 un attacco DDoS volumetrico ha degradato il front-end del servizio VOP "
                    + "(38% di richieste in timeout per 47 minuti, 480.000 utenti delle banche consorziate). L'analisi forense "
                    + "ha accertato che l'attacco ha mascherato lo sfruttamento di una vulnerabilita' n-day del componente di "
                    + "matching, con esfiltrazione di coppie IBAN-nominativo. Gravita' finale: alta.");
            p.setCausaOriginaria("Azione malevola: DDoS volumetrico usato come diversivo e sfruttamento di vulnerabilita' n-day.");
            p.setMisureAttenuazioneAdottate("Patch applicata, credenziali ruotate, regole WAF aggiornate.");
            p.setMisureAttenuazioneInCorso("Revisione architetturale della segregazione di rete del componente di matching.");
        }
        return p;
    }

    public NotificationDocument save(NotificationDocument draft, NotificationPayload p) {
        return documents.saveDraft(draft.getId(), p, "operatore");
    }

    public NotificationDocument transmit(NotificationDocument draft) {
        return documents.transmit(draft.getId(), "referente");
    }

    /** Percorre i tre adempimenti (l'incidente deve essere significativo e classificato) e lo porta in stato CHIUSO. */
    public NotificationDocument transmitAllUpToFinalReport(Long incidentId) {
        NotificationDocument last = null;
        for (DocumentType type : DocumentType.values()) {
            NotificationDocument draft = openDraft(incidentId, type);
            save(draft, complete(draft));
            last = transmit(draft);
            clock.advance(java.time.Duration.ofHours(6));
        }
        return last;
    }

    public MutableClock clock() { return clock; }
}
