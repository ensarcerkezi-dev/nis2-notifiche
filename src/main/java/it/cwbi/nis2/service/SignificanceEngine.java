package it.cwbi.nis2.service;

import it.cwbi.nis2.domain.IncidentMetrics;
import it.cwbi.nis2.domain.Metric;
import it.cwbi.nis2.domain.Operator;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Motore di regole di significativita', privo di dipendenze da Spring/JPA (testabile in isolamento).
 * <p>
 * Semantica: una regola e' soddisfatta se TUTTE le sue condizioni lo sono (AND) e se il suo ambito
 * di servizio coincide con quello dell'incidente (o e' globale); l'incidente e' significativo se
 * ALMENO UNA regola e' soddisfatta (OR).
 */
public final class SignificanceEngine {

    public record ConditionDef(Metric metric, Operator operator, BigDecimal threshold) { }

    public record RuleDef(String code, String description, String isCategory, String serviceCode,
                          List<ConditionDef> conditions) { }

    public record ConditionOutcome(ConditionDef condition, BigDecimal actual, boolean satisfied) {
        public String describe() {
            return condition.metric().name() + " = " + actual.stripTrailingZeros().toPlainString() + " "
                    + condition.operator().symbol() + " " + condition.threshold().stripTrailingZeros().toPlainString()
                    + (satisfied ? " -> VERO" : " -> falso");
        }
    }

    public record RuleOutcome(RuleDef rule, boolean applicable, boolean satisfied, List<ConditionOutcome> conditions) { }

    public record Evaluation(boolean significant, List<RuleOutcome> outcomes) {

        public List<String> matchedRuleCodes() {
            return outcomes.stream().filter(RuleOutcome::satisfied).map(o -> o.rule().code()).toList();
        }

        public Set<String> suggestedIsCategories() {
            Set<String> result = new LinkedHashSet<>();
            outcomes.stream().filter(RuleOutcome::satisfied)
                    .map(o -> o.rule().isCategory())
                    .filter(c -> c != null && !c.isBlank())
                    .forEach(result::add);
            return result;
        }

        /** Spiegazione testuale, condizione per condizione, archiviata con la valutazione. */
        public String explain() {
            StringBuilder sb = new StringBuilder();
            for (RuleOutcome o : outcomes) {
                sb.append(o.rule().code()).append(": ");
                if (!o.applicable()) {
                    sb.append("non applicabile (ambito servizio ").append(o.rule().serviceCode()).append(")\n");
                    continue;
                }
                sb.append(o.satisfied() ? "SODDISFATTA" : "non soddisfatta").append(" [");
                sb.append(String.join("; ", o.conditions().stream().map(ConditionOutcome::describe).toList()));
                sb.append("]\n");
            }
            sb.append("ESITO: ").append(significant ? "INCIDENTE SIGNIFICATIVO - flusso di notifica attivato"
                    : "evento NON significativo - flusso di notifica non attivato");
            return sb.toString();
        }
    }

    private SignificanceEngine() { }

    public static Evaluation evaluate(List<RuleDef> rules, IncidentMetrics metrics) {
        List<RuleOutcome> outcomes = new ArrayList<>();
        boolean significant = false;
        for (RuleDef rule : rules) {
            boolean applicable = rule.serviceCode() == null || rule.serviceCode().equals(metrics.serviceCode());
            List<ConditionOutcome> conditionOutcomes = new ArrayList<>();
            boolean all = applicable && !rule.conditions().isEmpty();
            if (applicable) {
                for (ConditionDef c : rule.conditions()) {
                    BigDecimal actual = c.metric().valueOf(metrics);
                    boolean ok = c.operator().test(actual, c.threshold());
                    conditionOutcomes.add(new ConditionOutcome(c, actual, ok));
                    all &= ok;
                }
            }
            outcomes.add(new RuleOutcome(rule, applicable, all, conditionOutcomes));
            significant |= all;
        }
        return new Evaluation(significant, outcomes);
    }
}
