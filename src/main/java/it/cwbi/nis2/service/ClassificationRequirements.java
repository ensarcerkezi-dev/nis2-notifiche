package it.cwbi.nis2.service;

import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.IncidentClassification;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Requisiti di classificazione per adempimento. Sono parte della matrice dei campi obbligatori:
 * la stessa costante e' usata sia per validare sia per generare la matrice.
 */
public final class ClassificationRequirements {

    public enum Kind { IS_CATEGORY, PREDICATE, MACRO }

    public record Requirement(String key, String label, Kind kind, String code, Set<DocumentType> requiredIn) {
        public boolean satisfiedBy(IncidentClassification c) {
            if (c == null) {
                return false;
            }
            return switch (kind) {
                case IS_CATEGORY -> c.getIsCategory() != null && !c.getIsCategory().isBlank();
                case PREDICATE -> c.valueCodes().stream().anyMatch(v -> v.startsWith(code + "_"));
                case MACRO -> c.valueCodes().stream().anyMatch(v -> v.startsWith(code + ":"));
            };
        }
    }

    public static final List<Requirement> ALL = List.of(
            new Requirement("classificazione.fattispecie", "Fattispecie di incidente significativo di base (IS-ACN)",
                    Kind.IS_CATEGORY, "IS", EnumSet.allOf(DocumentType.class)),
            new Requirement("classificazione.BC:IM", "TC-ACN BC:IM - Impatto (almeno un valore)",
                    Kind.PREDICATE, "BC:IM", EnumSet.of(DocumentType.NOTIFICA, DocumentType.RELAZIONE_FINALE)),
            new Requirement("classificazione.BC:SE", "TC-ACN BC:SE - Gravita' (valore singolo)",
                    Kind.PREDICATE, "BC:SE", EnumSet.of(DocumentType.NOTIFICA, DocumentType.RELAZIONE_FINALE)),
            new Requirement("classificazione.BC:RO", "TC-ACN BC:RO - Causa originaria",
                    Kind.PREDICATE, "BC:RO", EnumSet.of(DocumentType.RELAZIONE_FINALE)),
            new Requirement("classificazione.TT", "TC-ACN TT - Tipo di minaccia (almeno un valore)",
                    Kind.MACRO, "TT", EnumSet.of(DocumentType.RELAZIONE_FINALE)));

    private ClassificationRequirements() { }

    public static List<Violation> check(DocumentType type, IncidentClassification classification) {
        List<Violation> result = new ArrayList<>();
        if (classification == null) {
            result.add(new Violation("classificazione", "Classificazione dell'incidente",
                    "l'incidente non e' ancora stato classificato"));
            return result;
        }
        for (Requirement r : ALL) {
            if (r.requiredIn().contains(type) && !r.satisfiedBy(classification)) {
                result.add(new Violation(r.key(), r.label(), "elemento di classificazione obbligatorio per " + type.label()));
            }
        }
        return result;
    }
}
