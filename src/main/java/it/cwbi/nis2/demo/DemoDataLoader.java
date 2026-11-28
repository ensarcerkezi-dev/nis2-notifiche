package it.cwbi.nis2.demo;

import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.dto.ClassificationCommand;
import it.cwbi.nis2.dto.IncidentForm;
import it.cwbi.nis2.dto.MetricsForm;
import it.cwbi.nis2.dto.NotificationPayload;
import it.cwbi.nis2.repository.IncidentRepository;
import it.cwbi.nis2.service.ClassificationService;
import it.cwbi.nis2.service.DocumentService;
import it.cwbi.nis2.service.IncidentService;
import it.cwbi.nis2.validation.StatoIncidente;
import it.cwbi.nis2.validation.Valutazione;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;

/**
 * Profilo "seed": popola un database vuoto con tre scenari dimostrativi (dati interamente simulati).
 * <ol>
 *   <li>VOP: DDoS diversivo, pre-notifica e notifica trasmesse, riclassificazione tardiva, relazione finale in bozza;</li>
 *   <li>SCT Inst: incidente appena qualificato significativo, pre-notifica da compilare;</li>
 *   <li>Home banking: evento sotto soglia, flusso non attivato.</li>
 * </ol>
 */
@Configuration
@Profile("seed")
public class DemoDataLoader {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);
    private static final ZoneId ROME = ZoneId.of("Europe/Rome");

    @Bean
    @Primary
    public ShiftableClock shiftableClock() {
        return new ShiftableClock();
    }

    @Bean
    @Order(10)
    public ApplicationRunner seed(IncidentRepository repo, IncidentService incidents, ClassificationService classifications,
                                  DocumentService documents, ShiftableClock clock) {
        return (ApplicationArguments args) -> {
            if (repo.count() > 0) {
                return;
            }
            Instant now = Instant.now().truncatedTo(ChronoUnit.MINUTES);
            try {
                // --- Scenario 1: VOP, riclassificazione tardiva
                Instant base = now.minus(Duration.ofDays(10));
                clock.setPointInTime(base);
                MetricsForm m = metrics(47, false, 480_000, "38");
                m.setSuspectedMalicious(true);
                Incident vop = incidents.register(form(clock, "VOP", "Degrado del servizio Verification of Payee",
                        "Picco anomalo di traffico sul front-end VOP; 38% delle richieste di verifica in timeout per 47 minuti.", m), "operatore");
                clock.setPointInTime(base.plus(Duration.ofMinutes(20)));
                classifications.classify(vop.getId(), new ClassificationCommand(List.of("IS-3"),
                        List.of("BC:IM_AV", "BC:SE_ME", "BC:RO_MA", "BC:VG_IT", "TT:AV_DD", "AC:IN_SW-AP_WO", "AC:OU_IM"), Map.of(),
                        "Triage SOC: attacco DDoS volumetrico sul front-end del servizio VOP"), "referente");
                clock.setPointInTime(base.plus(Duration.ofHours(5)).plus(Duration.ofMinutes(20)));
                NotificationDocument pn = documents.ofIncident(vop.getId()).get(0);
                NotificationPayload p = documents.payloadOf(pn);
                p.setSospettoAttoMalevolo(Valutazione.SI);
                p.setPossibileImpattoTransfrontaliero(Valutazione.NO);
                documents.saveDraft(pn.getId(), p, "operatore");
                documents.transmit(pn.getId(), "referente");
                clock.setPointInTime(base.plus(Duration.ofHours(50)).plus(Duration.ofMinutes(20)));
                NotificationDocument nt = draft(documents, vop.getId(), DocumentType.NOTIFICA);
                NotificationPayload n = documents.payloadOf(nt);
                n.setValutazioneImpatto("Degrado della verifica del beneficiario per tutte le banche consorziate: bonifici "
                        + "eseguiti senza esito VOP o ritardati; nessuna evidenza iniziale di compromissione dei dati.");
                n.setStatoIncidente(StatoIncidente.CONTENUTO);
                n.setMisureContenimento("Scrubbing DDoS del provider, rate limiting per codice ABI, failover sul sito secondario.");
                n.setIndicatoriCompromissione("Blocchi IP 203.0.113.0/24 e 198.51.100.0/24 (indirizzi di documentazione RFC 5737)");
                n.setDatiPersonaliCoinvolti(Valutazione.NON_NOTO);
                documents.saveDraft(nt.getId(), n, "operatore");
                documents.transmit(nt.getId(), "referente");
                clock.setPointInTime(base.plus(Duration.ofDays(9)));
                MetricsForm f = metrics(47, false, 480_000, "38");
                f.setSuspectedMalicious(true);
                f.setConfidentialityLoss(true);
                f.setUnauthorizedAccess(true);
                incidents.updateMetrics(vop.getId(), f, "operatore");
                clock.setPointInTime(base.plus(Duration.ofDays(9)).plus(Duration.ofMinutes(30)));
                classifications.classify(vop.getId(), new ClassificationCommand(List.of("IS-1", "IS-3", "IS-4"),
                        List.of("BC:IM_AV", "BC:IM_DX", "BC:IM_AP", "BC:SE_HI", "BC:RO_MA", "BC:VG_IT", "TT:AV_DD", "TT:DE_FI",
                                "TT:DE_PD", "TT:VU_N-", "TA:AM_PR", "TA:AD_CR", "AC:IN_SW-AP_WO", "AC:VE_EV", "AC:OU_ST"), Map.of(),
                        "Analisi forense (giorno 9): il DDoS ha mascherato lo sfruttamento di una vulnerabilita' n-day del "
                                + "componente di matching VOP con esfiltrazione di coppie IBAN-nominativo; riqualificazione in IS-1 e IS-4"),
                        "referente");

                // --- Scenario 2: SCT Inst appena significativo
                clock.setPointInTime(now.minus(Duration.ofHours(3)));
                Incident sct = incidents.register(form(clock, "SCT_INST", "Rifiuti anomali di bonifici istantanei",
                        "Il 9% dei bonifici istantanei in uscita viene rifiutato per timeout verso il CSM.",
                        metrics(14, false, 35_000, "9")), "operatore");
                clock.setPointInTime(now.minus(Duration.ofHours(2)));
                classifications.classify(sct.getId(), new ClassificationCommand(List.of("IS-3"),
                        List.of("BC:IM_AV", "BC:SE_LO", "TT:AV_OU"), Map.of(), "Prima qualificazione: guasto di instradamento"),
                        "referente");

                // --- Scenario 3: home banking sotto soglia
                clock.setPointInTime(now.minus(Duration.ofHours(1)));
                incidents.register(form(clock, "HB", "Indisponibilita' breve dell'home banking",
                        "Riavvio non pianificato di un nodo applicativo; servizio indisponibile per 25 minuti.",
                        metrics(25, true, 60_000, "100")), "operatore");
            } finally {
                clock.reset();
            }
            log.info("Dati dimostrativi caricati (3 scenari simulati)");
        };
    }

    private static NotificationDocument draft(DocumentService documents, Long incidentId, DocumentType type) {
        return documents.ofIncident(incidentId).stream().filter(d -> d.getType() == type && d.isDraft()).findFirst()
                .orElseGet(() -> documents.createDraft(incidentId, type, "operatore"));
    }

    private static MetricsForm metrics(int minutes, boolean total, int users, String failed) {
        MetricsForm m = new MetricsForm();
        m.setDurationMinutes(minutes);
        m.setTotalOutage(total);
        m.setAffectedUsers(users);
        m.setFailedRequestsPct(new BigDecimal(failed));
        return m;
    }

    private static IncidentForm form(ShiftableClock clock, String service, String title, String description, MetricsForm m) {
        IncidentForm f = new IncidentForm();
        f.setServiceCode(service);
        f.setTitle(title);
        f.setDescription(description);
        // l'orologio e' gia' posizionato: conoscenza = "ora" dello scenario, rilevamento 20 minuti prima
        LocalDateTime nowLocal = LocalDateTime.ofInstant(clock.instant(), ROME).withSecond(0).withNano(0);
        f.setAwareAt(nowLocal);
        f.setDetectedAt(nowLocal.minusMinutes(20));
        f.setMetrics(m);
        return f;
    }
}
