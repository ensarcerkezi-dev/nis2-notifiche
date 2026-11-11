package it.cwbi.nis2.service;

import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.IncidentClassification;
import it.cwbi.nis2.dto.NotificationPayload;
import it.cwbi.nis2.validation.Adempimento;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import jakarta.validation.groups.Default;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.stereotype.Component;

/**
 * Validazione lato server differenziata per adempimento:
 * <ol>
 *   <li>vincoli Bean Validation del gruppo dell'adempimento (+ Default);</li>
 *   <li>requisiti di classificazione dell'adempimento;</li>
 *   <li>coerenza con il documento trasmesso in precedenza (campi bloccati dopo l'invio);</li>
 *   <li>coerenza temporale fra le date dichiarate.</li>
 * </ol>
 */
@Component
public class DocumentValidator {

    private final Validator validator;
    private final FieldCatalog catalog;

    public DocumentValidator(Validator validator, FieldCatalog catalog) {
        this.validator = validator;
        this.catalog = catalog;
    }

    public List<Violation> validate(DocumentType type, NotificationPayload payload, IncidentClassification classification,
                                    NotificationPayload previousTransmitted) {
        List<Violation> result = new ArrayList<>();
        for (ConstraintViolation<NotificationPayload> v : validator.validate(payload, Adempimento.groupOf(type), Default.class)) {
            String field = v.getPropertyPath().toString();
            result.add(new Violation(field, labelOf(field), v.getMessage()));
        }
        result.addAll(ClassificationRequirements.check(type, classification));
        if (previousTransmitted != null) {
            BeanWrapperImpl current = new BeanWrapperImpl(payload);
            BeanWrapperImpl previous = new BeanWrapperImpl(previousTransmitted);
            for (FieldCatalog.FieldMeta f : catalog.fields()) {
                if (f.lockedAfterSend() && !Objects.equals(current.getPropertyValue(f.name()), previous.getPropertyValue(f.name()))) {
                    result.add(new Violation(f.name(), f.label(),
                            "valore diverso da quello gia' trasmesso: il dato e' bloccato per coerenza fra gli invii"));
                }
            }
        }
        if (payload.getDataOraInizioStimata() != null && payload.getDataOraRilevamento() != null
                && payload.getDataOraInizioStimata().isAfter(payload.getDataOraRilevamento())) {
            result.add(new Violation("dataOraInizioStimata", labelOf("dataOraInizioStimata"),
                    "l'inizio stimato non puo' essere successivo al rilevamento"));
        }
        if (payload.getDataOraRilevamento() != null && payload.getDataOraConoscenza() != null
                && payload.getDataOraRilevamento().isAfter(payload.getDataOraConoscenza())) {
            result.add(new Violation("dataOraRilevamento", labelOf("dataOraRilevamento"),
                    "il rilevamento non puo' essere successivo alla conoscenza dell'incidente"));
        }
        if (payload.getDataOraRisoluzione() != null && payload.getDataOraRilevamento() != null
                && payload.getDataOraRisoluzione().isBefore(payload.getDataOraRilevamento())) {
            result.add(new Violation("dataOraRisoluzione", labelOf("dataOraRisoluzione"),
                    "la risoluzione non puo' precedere il rilevamento"));
        }
        // una sola voce per campo: i messaggi di piu' vincoli violati sullo stesso campo vengono accorpati
        java.util.Map<String, Violation> merged = new java.util.TreeMap<>();
        for (Violation v : result) {
            merged.merge(v.field(), v, (a, b) -> a.message().equals(b.message()) ? a
                    : new Violation(a.field(), a.label(), a.message() + "; " + b.message()));
        }
        return new ArrayList<>(merged.values());
    }

    private String labelOf(String field) {
        return catalog.fields().stream().filter(f -> f.name().equals(field)).map(FieldCatalog.FieldMeta::label)
                .findFirst().orElse(field);
    }
}
