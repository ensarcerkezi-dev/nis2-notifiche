package it.cwbi.nis2;

import static org.assertj.core.api.Assertions.assertThat;

import it.cwbi.nis2.domain.IncidentMetrics;
import it.cwbi.nis2.domain.Metric;
import it.cwbi.nis2.domain.Operator;
import it.cwbi.nis2.service.SignificanceEngine;
import it.cwbi.nis2.service.SignificanceEngine.ConditionDef;
import it.cwbi.nis2.service.SignificanceEngine.RuleDef;
import it.cwbi.nis2.service.SignificanceService;
import it.cwbi.nis2.support.GeneratedDocs;
import it.cwbi.nis2.support.IntegrationTest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Verifica di OGNI regola dell'insieme attivo, letta dal database (non da una copia nel test):
 * per ciascuna si costruisce un caso immediatamente al di sopra della soglia (la regola deve essere
 * soddisfatta) e uno immediatamente al di sotto (non deve esserlo). Il risultato e' salvato in
 * docs/generated/verifica-regole.md come tabella di tracciabilita' regola/fonte/esito.
 */
@IntegrationTest
class RuleBoundaryIT {

    private static final int USER_BASE = 2_000_000;
    /** Fatturato usato per la regola relativa: 4 M, cosi' il 5% (200.000) e' inferiore a 500.000. */
    private static final BigDecimal LOW_TURNOVER = BigDecimal.valueOf(4_000_000);

    @Autowired SignificanceService significance;

    @Test
    void everyActiveRuleFiresJustAboveAndNotJustBelowItsThreshold() throws Exception {
        var ruleSet = significance.activeRules();
        List<RuleDef> rules = ruleSet.rules();
        StringBuilder md = new StringBuilder("# Verifica delle regole di significativita' - insieme ")
                .append(ruleSet.versionLabel())
                .append("\n\nGenerata da `RuleBoundaryIT` sulle regole lette dal database. Per ogni regola: caso ")
                .append("immediatamente al di sopra della soglia (atteso: soddisfatta) e immediatamente al di sotto (atteso: non soddisfatta).\n\n")
                .append("| Regola | Ambito | Condizioni | Caso sopra | Esito | Caso sotto | Esito |\n|---|---|---|---|---|---|---|\n");
        for (RuleDef rule : rules) {
            Map<Metric, BigDecimal> above = new EnumMap<>(Metric.class);
            for (ConditionDef c : rule.conditions()) {
                above.put(c.metric(), justAbove(c));
            }
            Map<Metric, BigDecimal> below = new EnumMap<>(above);
            ConditionDef boundary = rule.conditions().stream()
                    .filter(c -> c.operator() != Operator.EQ).findFirst().orElse(rule.conditions().get(0));
            below.put(boundary.metric(), justBelow(boundary));

            assertThat(rules).hasSize(10);
            boolean firesAbove = satisfied(rule, metrics(rule.serviceCode(), above));
            boolean firesBelow = satisfied(rule, metrics(rule.serviceCode(), below));
            assertThat(firesAbove).as(rule.code() + " sopra soglia").isTrue();
            assertThat(firesBelow).as(rule.code() + " sotto soglia").isFalse();

            md.append("| ").append(rule.code()).append(" | ").append(rule.serviceCode() == null ? "tutti" : rule.serviceCode())
              .append(" | ").append(conditions(rule)).append(" | ").append(describe(above)).append(" | SODDISFATTA | ")
              .append(describe(below)).append(" | non soddisfatta |\n");
        }
        GeneratedDocs.write("verifica-regole.md", md.toString());
    }

    private static boolean satisfied(RuleDef rule, IncidentMetrics m) {
        return SignificanceEngine.evaluate(List.of(rule), m).matchedRuleCodes().contains(rule.code());
    }

    private static BigDecimal justAbove(ConditionDef c) {
        if (c.operator() == Operator.EQ) return c.threshold();
        return switch (c.metric()) {
            case PERC_RICHIESTE_FALLITE -> c.threshold().add(new BigDecimal("0.01"));
            case PERC_UTENTI_IMPATTATI, PERDITA_ECONOMICA_PERC_FATTURATO -> c.threshold().add(new BigDecimal("0.01"));
            default -> c.threshold().add(BigDecimal.ONE);
        };
    }

    private static BigDecimal justBelow(ConditionDef c) {
        if (c.operator() == Operator.EQ) return BigDecimal.ONE.subtract(c.threshold()); // 1 -> 0
        return c.threshold(); // operatore GT: il valore pari alla soglia non la supera
    }

    /** Costruisce le grandezze a partire dai valori desiderati delle metriche. */
    private static IncidentMetrics metrics(String service, Map<Metric, BigDecimal> v) {
        BigDecimal pctUsers = v.getOrDefault(Metric.PERC_UTENTI_IMPATTATI, BigDecimal.ZERO);
        int users = v.containsKey(Metric.UTENTI_IMPATTATI) ? v.get(Metric.UTENTI_IMPATTATI).intValue()
                : pctUsers.multiply(BigDecimal.valueOf(USER_BASE)).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP).intValue();
        BigDecimal pctTurnover = v.get(Metric.PERDITA_ECONOMICA_PERC_FATTURATO);
        BigDecimal loss = pctTurnover != null
                ? LOW_TURNOVER.multiply(pctTurnover).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : v.getOrDefault(Metric.PERDITA_ECONOMICA_EUR, BigDecimal.ZERO);
        return new IncidentMetrics(service == null ? "HB" : service, USER_BASE,
                v.getOrDefault(Metric.DURATA_MINUTI, BigDecimal.ZERO).intValue(),
                flag(v, Metric.INDISPONIBILITA_TOTALE), users,
                v.getOrDefault(Metric.PERC_RICHIESTE_FALLITE, BigDecimal.ZERO),
                flag(v, Metric.PERDITA_RISERVATEZZA), flag(v, Metric.PERDITA_INTEGRITA), flag(v, Metric.SOSPETTA_DOLOSA),
                flag(v, Metric.ACCESSO_NON_AUTORIZZATO), loss, pctTurnover != null ? LOW_TURNOVER : BigDecimal.valueOf(150_000_000));
    }

    private static boolean flag(Map<Metric, BigDecimal> v, Metric m) {
        return v.getOrDefault(m, BigDecimal.ZERO).compareTo(BigDecimal.ONE) == 0;
    }

    private static String conditions(RuleDef r) {
        return String.join(" AND ", r.conditions().stream().map(c -> c.metric() + " " + c.operator().symbol() + " "
                + c.threshold().stripTrailingZeros().toPlainString()).toList());
    }

    private static String describe(Map<Metric, BigDecimal> v) {
        StringBuilder sb = new StringBuilder();
        v.forEach((m, x) -> {
            sb.append(sb.isEmpty() ? "" : ", ").append(m).append(" = ").append(x.stripTrailingZeros().toPlainString());
            if (m == Metric.PERDITA_ECONOMICA_PERC_FATTURATO) {
                sb.append(" (fatturato 4.000.000)");
            }
        });
        return sb.toString();
    }
}
