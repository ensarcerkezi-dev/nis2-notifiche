package it.cwbi.nis2.service;

import it.cwbi.nis2.domain.DocumentStatus;
import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.domain.IncidentClassification;
import it.cwbi.nis2.domain.IncidentStatus;
import it.cwbi.nis2.domain.NotificationDocument;
import it.cwbi.nis2.domain.TaxonomyLevel;
import it.cwbi.nis2.domain.TaxonomyNode;
import it.cwbi.nis2.domain.TaxonomyVersion;
import it.cwbi.nis2.dto.ClassificationCommand;
import it.cwbi.nis2.repository.IncidentClassificationRepository;
import it.cwbi.nis2.repository.IncidentRepository;
import it.cwbi.nis2.repository.NotificationDocumentRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Classificazione e <b>riclassificazione</b> degli incidenti.
 * <p>
 * Ogni (ri)classificazione crea una nuova revisione e chiude la precedente: nulla viene
 * sovrascritto. Se almeno un documento e' gia' stato trasmesso:
 * <ul>
 *   <li>i documenti trasmessi restano immutati (vincolo applicativo + trigger DB);</li>
 *   <li>la motivazione e' obbligatoria (almeno 20 caratteri);</li>
 *   <li>le bozze aperte vengono congelate (SOSTITUITO) e sostituite da nuove versioni;</li>
 *   <li>la relazione finale espone classificazione precedente, nuova, momento e motivazione.</li>
 * </ul>
 */
@Service
@Transactional
public class ClassificationService {

    public static final int MIN_REASON_AFTER_TRANSMISSION = 20;

    private final IncidentRepository incidents;
    private final IncidentClassificationRepository classifications;
    private final NotificationDocumentRepository documentRepository;
    private final TaxonomyService taxonomy;
    private final DocumentService documents;
    private final AuditService audit;
    private final Clock clock;

    public ClassificationService(IncidentRepository incidents, IncidentClassificationRepository classifications,
                                 NotificationDocumentRepository documentRepository, TaxonomyService taxonomy,
                                 DocumentService documents, AuditService audit, Clock clock) {
        this.incidents = incidents;
        this.classifications = classifications;
        this.documentRepository = documentRepository;
        this.taxonomy = taxonomy;
        this.documents = documents;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public IncidentClassification current(Long incidentId) {
        return classifications.findByIncidentIdAndValidToIsNull(incidentId).orElse(null);
    }

    @Transactional(readOnly = true)
    public List<IncidentClassification> history(Long incidentId) {
        return classifications.findByIncidentIdOrderByRevisionAsc(incidentId);
    }

    public IncidentClassification classify(Long incidentId, ClassificationCommand cmd, String actor) {
        Incident incident = incidents.findById(incidentId)
                .orElseThrow(() -> new NotFoundException("Incidente " + incidentId + " inesistente"));
        if (incident.getStatus() == IncidentStatus.CHIUSO) {
            // dopo la relazione finale non esiste piu' un documento che possa esporre il cambiamento:
            // accettarlo creerebbe una revisione mai comunicata al CSIRT Italia
            throw new BusinessRuleException("L'incidente " + incident.getCode() + " e' chiuso: la relazione finale e' gia' "
                    + "stata trasmessa e la classificazione non puo' piu' cambiare (una rettifica richiede una "
                    + "relazione integrativa, non gestita dall'applicazione)");
        }
        List<Violation> violations = new ArrayList<>();

        // fattispecie IS-ACN
        // TreeSet: ordine canonico delle fattispecie, cosi' il confronto con la revisione
        // corrente (e la stringa is_category salvata) non dipende dall'ordine di invio del client
        Set<String> isCodes = new TreeSet<>(cmd.getIsCategories());
        Set<String> knownIs = taxonomy.activeNodes(TaxonomyService.IS_ACN).stream()
                .filter(n -> n.getLevel() == TaxonomyLevel.VALUE).map(TaxonomyNode::getCode).collect(Collectors.toSet());
        if (isCodes.isEmpty()) {
            violations.add(new Violation("isCategories", "Fattispecie IS", "selezionare almeno una fattispecie"));
        }
        isCodes.stream().filter(c -> !knownIs.contains(c)).forEach(c ->
                violations.add(new Violation("isCategories", "Fattispecie IS", c + " non presente nella versione vigente")));

        // valori TC-ACN
        TaxonomyVersion tcVersion = taxonomy.activeVersion(TaxonomyService.TC_ACN);
        Set<String> requested = new LinkedHashSet<>(cmd.getValueCodes());
        Map<String, TaxonomyNode> nodes = taxonomy.findActiveByCodes(TaxonomyService.TC_ACN, requested).stream()
                .collect(Collectors.toMap(TaxonomyNode::getCode, Function.identity()));
        for (String code : requested) {
            TaxonomyNode n = nodes.get(code);
            if (n == null || n.getLevel() != TaxonomyLevel.VALUE) {
                violations.add(new Violation("valueCodes", code, "valore non presente nella tassonomia vigente " + tcVersion.displayName()));
            } else if (!n.isSelectable()) {
                violations.add(new Violation("valueCodes", code, "valore non ammesso per un incidente significativo (vedi tabella delle discrepanze)"));
            } else if (n.isRequiresNote() && isBlank(cmd.getNotes().get(code))) {
                violations.add(new Violation("notes[" + code + "]", code, "per i valori 'other' la nota esplicativa e' obbligatoria"));
            } else if (cmd.getNotes().get(code) != null && cmd.getNotes().get(code).length() > 300) {
                violations.add(new Violation("notes[" + code + "]", code, "nota troppo lunga (max 300)"));
            }
        }
        // cardinalita' dei predicati a valore singolo
        Map<String, Long> perPredicate = nodes.values().stream()
                .collect(Collectors.groupingBy(TaxonomyNode::predicateCode, Collectors.counting()));
        nodes.values().stream().map(TaxonomyNode::getParent).filter(Objects::nonNull).distinct()
                .filter(p -> !p.isMultiValue() && perPredicate.getOrDefault(p.getCode(), 0L) > 1)
                .forEach(p -> violations.add(new Violation("valueCodes", p.getCode(),
                        "il predicato " + p.getCode() + " ammette un solo valore")));

        List<NotificationDocument> docs = documentRepository.findByIncidentIdOrderByIdAsc(incidentId);
        boolean anyTransmitted = docs.stream().anyMatch(NotificationDocument::isTransmitted);
        boolean afterNotification = docs.stream().anyMatch(d -> d.isTransmitted() && d.getType() == DocumentType.NOTIFICA);
        if (isBlank(cmd.getReason())) {
            violations.add(new Violation("reason", "Motivazione", "la motivazione e' obbligatoria"));
        } else if (anyTransmitted && cmd.getReason().trim().length() < MIN_REASON_AFTER_TRANSMISSION) {
            violations.add(new Violation("reason", "Motivazione", "dopo un invio la motivazione deve avere almeno "
                    + MIN_REASON_AFTER_TRANSMISSION + " caratteri"));
        }

        IncidentClassification previous = classifications.findByIncidentIdAndValidToIsNull(incidentId).orElse(null);
        String newIs = String.join(",", isCodes);
        if (previous != null && previous.getIsCategory().equals(newIs)
                && Set.copyOf(previous.valueCodes()).equals(requested)
                && notesOf(previous).equals(normalizedNotes(cmd, requested))) {
            violations.add(new Violation("valueCodes", "Classificazione", "nessuna differenza rispetto alla revisione corrente"));
        }
        if (!violations.isEmpty()) {
            throw new DocumentIncompleteException(incident.getCode() + "/classificazione", violations);
        }

        Instant now = clock.instant();
        if (previous != null) {
            previous.close(now);
            classifications.saveAndFlush(previous);
        }
        IncidentClassification next = new IncidentClassification(incident, previous == null ? 1 : previous.getRevision() + 1,
                tcVersion, newIs, now, cmd.getReason().trim(), actor);
        for (String code : requested) {
            next.addValue(nodes.get(code), blankToNull(cmd.getNotes().get(code)));
        }
        classifications.saveAndFlush(next);

        if (anyTransmitted) {
            documents.supersedeOpenDrafts(incident, next, actor);
        } else {
            documents.repointOpenDrafts(incident, next);
        }
        String type = previous == null ? "CLASSIFICAZIONE" : afterNotification ? "RICLASSIFICAZIONE_TARDIVA"
                : anyTransmitted ? "RICLASSIFICAZIONE" : "AFFINAMENTO_CLASSIFICAZIONE";
        audit.log(incident, actor, type, (previous == null ? "" : "rev. " + previous.getRevision() + " [" + previous.summary() + "] -> ")
                + "rev. " + next.getRevision() + " [" + next.summary() + "]; motivazione: " + next.getReason());
        incident.touch(now);
        return next;
    }

    private static Map<String, String> notesOf(IncidentClassification c) {
        return c.getValues().stream().filter(v -> v.getNote() != null)
                .collect(Collectors.toMap(v -> v.getNode().getCode(), v -> v.getNote()));
    }

    private static Map<String, String> normalizedNotes(ClassificationCommand cmd, Set<String> requested) {
        return cmd.getNotes().entrySet().stream()
                .filter(e -> requested.contains(e.getKey()) && !isBlank(e.getValue()))
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().trim()));
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }

    private static String blankToNull(String s) { return isBlank(s) ? null : s.trim(); }

    /** Bozze aperte per l'incidente (per la UI). */
    @Transactional(readOnly = true)
    public boolean hasTransmittedDocuments(Long incidentId) {
        return documentRepository.existsByIncidentIdAndStatus(incidentId, DocumentStatus.TRASMESSO);
    }
}
