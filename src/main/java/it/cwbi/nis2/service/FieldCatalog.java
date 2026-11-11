package it.cwbi.nis2.service;

import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.dto.NotificationPayload;
import it.cwbi.nis2.validation.Adempimento;
import it.cwbi.nis2.validation.Campo;
import it.cwbi.nis2.validation.RichiestoSe;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.groups.Default;
import jakarta.validation.metadata.BeanDescriptor;
import jakarta.validation.metadata.ConstraintDescriptor;
import jakarta.validation.metadata.PropertyDescriptor;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Catalogo dei campi del modulo di notifica, ricavato per introspezione da {@link NotificationPayload}:
 * metadati {@link Campo} + vincoli Bean Validation (con i rispettivi gruppi) + vincoli condizionali
 * {@link RichiestoSe} + requisiti di classificazione. Da qui derivano sia il form guidato sia la
 * <b>matrice campo/adempimento</b>: la matrice non e' scritta a mano.
 */
@Component
public class FieldCatalog {

    /** Valori di cella della matrice. */
    public enum Cell {
        O("Obbligatorio"), C("Condizionale"), F("Facoltativo"), N("Non previsto");
        private final String meaning;
        Cell(String meaning) { this.meaning = meaning; }
        public String meaning() { return meaning; }
        public String symbol() { return this == N ? "-" : name(); }
    }

    public enum InputType { TEXT, TEXTAREA, DATETIME, NUMBER, SELECT }

    public record FieldMeta(String name, String label, String section, int order, InputType inputType,
                            List<String> options, boolean lockedAfterSend, String source,
                            Map<DocumentType, Cell> cells, String condition, List<String> formatRules) {
        public boolean presentIn(DocumentType t) { return cells.get(t) != Cell.N; }
        public boolean requiredIn(DocumentType t) { return cells.get(t) == Cell.O; }
        public boolean conditionalIn(DocumentType t) { return cells.get(t) == Cell.C; }
    }

    public record MatrixRow(String section, String key, String label, Map<DocumentType, Cell> cells, String note) { }

    private static final Set<Class<? extends Annotation>> REQUIRED = Set.of(NotNull.class, NotBlank.class, NotEmpty.class);

    private final List<FieldMeta> fields;

    public FieldCatalog(Validator validator) {
        this.fields = build(validator);
    }

    public List<FieldMeta> fields() { return fields; }

    public FieldMeta field(String name) {
        return fields.stream().filter(f -> f.name().equals(name)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException(name));
    }

    public Map<String, List<FieldMeta>> fieldsBySection(DocumentType type) {
        return fields.stream().filter(f -> f.presentIn(type))
                .collect(Collectors.groupingBy(FieldMeta::section, LinkedHashMap::new, Collectors.toList()));
    }

    private static List<FieldMeta> build(Validator validator) {
        BeanDescriptor bean = validator.getConstraintsForClass(NotificationPayload.class);

        // vincoli condizionali di classe: campo -> (tipi, condizione)
        Map<String, Set<DocumentType>> conditionalTypes = new LinkedHashMap<>();
        Map<String, String> conditionText = new LinkedHashMap<>();
        for (ConstraintDescriptor<?> cd : bean.getConstraintDescriptors()) {
            if (cd.getAnnotation() instanceof RichiestoSe rs) {
                Set<DocumentType> types = typesOf(cd.getGroups());
                conditionalTypes.computeIfAbsent(rs.campo(), k -> EnumSet.noneOf(DocumentType.class)).addAll(types);
                conditionText.put(rs.campo(), "se " + rs.se() + " = " + rs.valore());
            }
        }

        List<FieldMeta> result = new ArrayList<>();
        for (Field f : NotificationPayload.class.getDeclaredFields()) {
            Campo campo = f.getAnnotation(Campo.class);
            if (campo == null) {
                continue;
            }
            Set<DocumentType> present = EnumSet.noneOf(DocumentType.class);
            present.addAll(Arrays.asList(campo.previstoIn()));
            Set<DocumentType> required = EnumSet.noneOf(DocumentType.class);
            List<String> formatRules = new ArrayList<>();
            PropertyDescriptor pd = bean.getConstraintsForProperty(f.getName());
            if (pd != null) {
                for (ConstraintDescriptor<?> cd : pd.getConstraintDescriptors()) {
                    Class<? extends Annotation> type = cd.getAnnotation().annotationType();
                    if (REQUIRED.contains(type)) {
                        required.addAll(typesOf(cd.getGroups()));
                    } else {
                        String rule = describe(cd);
                        if (!formatRules.contains(rule)) {
                            formatRules.add(rule);
                        }
                    }
                }
            }
            Map<DocumentType, Cell> cells = new EnumMap<>(DocumentType.class);
            for (DocumentType t : DocumentType.values()) {
                Cell cell;
                if (required.contains(t)) {
                    cell = Cell.O;
                } else if (conditionalTypes.getOrDefault(f.getName(), Set.of()).contains(t)) {
                    cell = Cell.C;
                } else if (present.contains(t)) {
                    cell = Cell.F;
                } else {
                    cell = Cell.N;
                }
                if (cell != Cell.N && !present.contains(t)) {
                    throw new IllegalStateException("Campo " + f.getName() + " vincolato in " + t + " ma non previsto");
                }
                cells.put(t, cell);
            }
            result.add(new FieldMeta(f.getName(), campo.etichetta(), campo.sezione(), campo.ordine(),
                    inputType(f, campo), options(f), campo.bloccatoDopoInvio(), campo.fonte(), cells,
                    conditionText.get(f.getName()), formatRules));
        }
        result.sort(Comparator.comparingInt(FieldMeta::order));
        return List.copyOf(result);
    }

    private static Set<DocumentType> typesOf(Set<Class<?>> groups) {
        Set<DocumentType> types = EnumSet.noneOf(DocumentType.class);
        for (Class<?> g : groups) {
            if (g == Default.class) {
                types.addAll(EnumSet.allOf(DocumentType.class));
            } else {
                DocumentType t = Adempimento.typeOf(g);
                if (t != null) {
                    types.add(t);
                }
            }
        }
        return types;
    }

    private static String describe(ConstraintDescriptor<?> cd) {
        Map<String, Object> attrs = cd.getAttributes();
        return switch (cd.getAnnotation().annotationType().getSimpleName()) {
            case "Size" -> {
                int min = (Integer) attrs.get("min");
                int max = (Integer) attrs.get("max");
                yield min > 0 ? "lunghezza " + min + "-" + max : "max " + max + " caratteri";
            }
            case "Pattern" -> "formato " + attrs.get("regexp");
            case "Email" -> "indirizzo e-mail";
            case "PositiveOrZero" -> ">= 0";
            default -> cd.getAnnotation().annotationType().getSimpleName();
        };
    }

    private static InputType inputType(Field f, Campo campo) {
        Class<?> t = f.getType();
        if (t.isEnum()) return InputType.SELECT;
        if (t == LocalDateTime.class) return InputType.DATETIME;
        if (t == Integer.class || t == int.class || t == Long.class) return InputType.NUMBER;
        return campo.multilinea() ? InputType.TEXTAREA : InputType.TEXT;
    }

    private static List<String> options(Field f) {
        if (!f.getType().isEnum()) {
            return List.of();
        }
        return Arrays.stream(f.getType().getEnumConstants()).map(Object::toString).toList();
    }

    // ------------------------------------------------------------------ matrice

    /** Matrice completa: campi del modulo + requisiti di classificazione. */
    public List<MatrixRow> matrix() {
        List<MatrixRow> rows = new ArrayList<>();
        for (FieldMeta f : fields) {
            String note = f.condition() != null ? "C: " + f.condition() : "";
            if (f.lockedAfterSend()) {
                note = (note.isEmpty() ? "" : note + "; ") + "bloccato dopo il primo invio";
            }
            rows.add(new MatrixRow(f.section(), f.name(), f.label(), f.cells(), note));
        }
        for (ClassificationRequirements.Requirement r : ClassificationRequirements.ALL) {
            Map<DocumentType, Cell> cells = new EnumMap<>(DocumentType.class);
            for (DocumentType t : DocumentType.values()) {
                cells.put(t, r.requiredIn().contains(t) ? Cell.O : Cell.F);
            }
            rows.add(new MatrixRow("E. Classificazione", r.key(), r.label(), cells, ""));
        }
        Map<DocumentType, Cell> otCells = new EnumMap<>(DocumentType.class);
        for (DocumentType t : DocumentType.values()) {
            otCells.put(t, Cell.C);
        }
        rows.add(new MatrixRow("E. Classificazione", "classificazione.nota-OT", "Nota esplicativa per valori 'other' (OT)",
                otCells, "C: se selezionato un valore *:OT"));
        return rows;
    }

    /** Rappresentazione Markdown deterministica della matrice (allegata alla relazione). */
    public String matrixMarkdown() {
        StringBuilder sb = new StringBuilder();
        sb.append("| Sezione | Campo | Etichetta | PN (24h) | NT (72h) | RF (1 mese) | Note |\n");
        sb.append("|---|---|---|:-:|:-:|:-:|---|\n");
        for (MatrixRow r : matrix()) {
            sb.append("| ").append(r.section())
                    .append(" | `").append(r.key()).append("`")
                    .append(" | ").append(r.label())
                    .append(" | ").append(r.cells().get(DocumentType.PRE_NOTIFICA).symbol())
                    .append(" | ").append(r.cells().get(DocumentType.NOTIFICA).symbol())
                    .append(" | ").append(r.cells().get(DocumentType.RELAZIONE_FINALE).symbol())
                    .append(" | ").append(r.note())
                    .append(" |\n");
        }
        sb.append("\nLegenda: O = obbligatorio; C = condizionale; F = facoltativo; - = non previsto.\n");
        return sb.toString();
    }

    /** Conteggio dei campi obbligatori per adempimento (riepilogo). */
    public Map<DocumentType, Long> requiredCount() {
        Map<DocumentType, Long> counts = new EnumMap<>(DocumentType.class);
        for (DocumentType t : DocumentType.values()) {
            counts.put(t, matrix().stream().filter(r -> r.cells().get(t) == Cell.O).count());
        }
        return counts;
    }
}
