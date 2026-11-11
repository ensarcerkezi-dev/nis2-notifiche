package it.cwbi.nis2.service;

import it.cwbi.nis2.config.OrganizationProperties;
import it.cwbi.nis2.domain.CriticalService;
import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.IncidentStatus;
import it.cwbi.nis2.dto.IncidentForm;
import it.cwbi.nis2.dto.MetricsForm;
import it.cwbi.nis2.repository.CriticalServiceRepository;
import it.cwbi.nis2.repository.IncidentRepository;
import it.cwbi.nis2.service.SignificanceEngine.Evaluation;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registrazione degli eventi e attivazione del flusso di notifica.
 * <p>
 * I criteri di significativita' sono la <b>condizione</b> che attiva il flusso: se l'esito e' positivo
 * l'incidente passa in FLUSSO_ATTIVO, decorrono i termini e viene aperta la bozza di pre-notifica;
 * se negativo l'evento resta NON_SIGNIFICATIVO e nessun documento puo' essere creato.
 */
@Service
@Transactional
public class IncidentService {

    private final IncidentRepository incidents;
    private final CriticalServiceRepository services;
    private final SignificanceService significance;
    private final DocumentService documents;
    private final AuditService audit;
    private final Clock clock;
    private final ZoneId zone;

    public IncidentService(IncidentRepository incidents, CriticalServiceRepository services,
                           SignificanceService significance, DocumentService documents, AuditService audit,
                           Clock clock, OrganizationProperties organization) {
        this.incidents = incidents;
        this.services = services;
        this.significance = significance;
        this.documents = documents;
        this.audit = audit;
        this.clock = clock;
        this.zone = organization.zone();
    }

    @Transactional(readOnly = true)
    public Incident get(Long id) {
        return incidents.findById(id).orElseThrow(() -> new NotFoundException("Incidente " + id + " inesistente"));
    }

    @Transactional(readOnly = true)
    public List<Incident> list() {
        return incidents.findAllByOrderByAwareAtDesc();
    }

    @Transactional(readOnly = true)
    public List<CriticalService> services() {
        return services.findAll();
    }

    public Incident register(IncidentForm form, String actor) {
        CriticalService service = services.findByCode(form.getServiceCode())
                .orElseThrow(() -> new NotFoundException("Servizio " + form.getServiceCode() + " inesistente"));
        Instant now = clock.instant();
        Instant aware = toInstant(form.getAwareAt());
        Instant detected = toInstant(form.getDetectedAt());
        if (detected.isAfter(aware)) {
            throw new BusinessRuleException("Il rilevamento non puo' essere successivo alla conoscenza dell'evento");
        }
        String prefix = "INC-" + LocalDateTime.ofInstant(aware, zone).getYear() + "-";
        // due registrazioni contemporanee leggerebbero lo stesso conteggio e genererebbero lo stesso codice:
        // il lock consultivo di PostgreSQL (rilasciato al commit) serializza l'assegnazione per anno
        incidents.lockCodeSequence(prefix);
        String code = prefix + String.format("%04d", incidents.countByCodePrefix(prefix) + 1);
        Incident incident = new Incident(code, form.getTitle(), form.getDescription(), service, detected, aware, now, actor);
        apply(incident, form.getMetrics(), now);
        incidents.save(incident);
        audit.log(incident, actor, "REGISTRAZIONE", "Evento registrato sul servizio " + service.getCode());
        evaluate(incident, actor, true);
        return incident;
    }

    public Incident updateMetrics(Long id, MetricsForm form, String actor) {
        Incident incident = get(id);
        if (incident.getStatus() == IncidentStatus.CHIUSO) {
            throw new BusinessRuleException("L'incidente " + incident.getCode()
                    + " e' chiuso: le grandezze di impatto non sono piu' modificabili");
        }
        apply(incident, form, clock.instant());
        audit.log(incident, actor, "AGGIORNAMENTO_GRANDEZZE", "Grandezze di impatto aggiornate");
        evaluate(incident, actor, false);
        return incident;
    }

    private void apply(Incident incident, MetricsForm m, Instant now) {
        incident.applyMetrics(m.getDurationMinutes(), m.isTotalOutage(), m.getAffectedUsers(), m.getFailedRequestsPct(),
                m.isConfidentialityLoss(), m.isIntegrityLoss(), m.isSuspectedMalicious(), m.isUnauthorizedAccess(),
                m.getFinancialLossEur(), now);
        if (m.getResolvedAt() != null) {
            incident.setResolvedAt(toInstant(m.getResolvedAt()));
        }
    }

    private void evaluate(Incident incident, String actor, boolean atRegistration) {
        Evaluation evaluation = significance.assess(incident);
        boolean flowWasActive = incident.getSignificantSince() != null;
        incident.setSignificant(evaluation.significant());
        if (evaluation.significant() && !flowWasActive) {
            // decorrenza: conoscenza dichiarata se significativo gia' alla registrazione, altrimenti ora
            incident.setSignificantSince(atRegistration ? incident.getAwareAt() : clock.instant());
            incident.setStatus(IncidentStatus.FLUSSO_ATTIVO);
            audit.log(incident, actor, "FLUSSO_ATTIVATO", "Regole soddisfatte: "
                    + String.join(", ", evaluation.matchedRuleCodes()) + "; fattispecie suggerite: "
                    + String.join(", ", evaluation.suggestedIsCategories()));
            documents.createDraft(incident.getId(), DocumentType.PRE_NOTIFICA, "sistema");
        } else if (!evaluation.significant() && !flowWasActive) {
            incident.setStatus(IncidentStatus.NON_SIGNIFICATIVO);
            audit.log(incident, actor, "VALUTAZIONE", "Sotto soglia: flusso di notifica non attivato");
        } else if (!evaluation.significant()) {
            audit.log(incident, actor, "VALUTAZIONE",
                    "Le grandezze aggiornate sono sotto soglia, ma il flusso gia' avviato non si interrompe: "
                            + "la relazione finale dovra' darne conto");
        } else {
            audit.log(incident, actor, "VALUTAZIONE", "Confermata la significativita': "
                    + String.join(", ", evaluation.matchedRuleCodes()));
        }
    }

    private Instant toInstant(LocalDateTime ldt) {
        return ldt.atZone(zone).toInstant();
    }
}
