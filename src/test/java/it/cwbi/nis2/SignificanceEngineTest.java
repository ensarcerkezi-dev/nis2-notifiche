package it.cwbi.nis2;

import static org.assertj.core.api.Assertions.assertThat;

import it.cwbi.nis2.domain.IncidentMetrics;
import it.cwbi.nis2.domain.Metric;
import it.cwbi.nis2.domain.Operator;
import it.cwbi.nis2.service.SignificanceEngine;
import it.cwbi.nis2.service.SignificanceEngine.ConditionDef;
import it.cwbi.nis2.service.SignificanceEngine.RuleDef;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Test unitari del motore di regole, indipendenti da Spring e dal database. */
class SignificanceEngineTest {

    private static ConditionDef c(Metric m, Operator o, long t) {
        return new ConditionDef(m, o, BigDecimal.valueOf(t));
    }

    /** Copia delle regole R01, R02, R08 (le stesse soglie della migrazione V3). */
    private static final List<RuleDef> RULES = List.of(
            new RuleDef("R01_INDISP_TOTALE", "", "IS-3", null, List.of(
                    c(Metric.INDISPONIBILITA_TOTALE, Operator.EQ, 1), c(Metric.DURATA_MINUTI, Operator.GT, 30))),
            new RuleDef("R02_DISP_LIMITATA_PCT", "", "IS-3", null, List.of(
                    c(Metric.PERC_UTENTI_IMPATTATI, Operator.GT, 5), c(Metric.DURATA_MINUTI, Operator.GT, 60))),
            new RuleDef("R08_VOP_DEGRADO", "", "IS-3", "VOP", List.of(
                    c(Metric.PERC_RICHIESTE_FALLITE, Operator.GT, 10), c(Metric.DURATA_MINUTI, Operator.GT, 15))));

    private static IncidentMetrics m(String service, int minutes, boolean total, int users, String failed) {
        return new IncidentMetrics(service, 2_000_000, minutes, total, users, new BigDecimal(failed),
                false, false, false, false, BigDecimal.ZERO, BigDecimal.valueOf(150_000_000));
    }

    @ParameterizedTest(name = "{0}: durata={2} totale={3} utenti={4} fallite={5}% -> {6}")
    @CsvSource({
            // R08 (contestuale VOP): soglia 15 min / 10%
            "R08 sopra,   VOP, 16, false, 0,       10.01, true",
            "R08 sotto,   VOP, 15, false, 0,       50,    false",
            "R08 sotto %, VOP, 60, false, 0,       10,    false",
            // R01 (Reg. 2024/2690 art. 10 a): soglia 30 min indisponibilita' totale
            "R01 sopra,   HB,  31, true,  0,       0,     true",
            "R01 sotto,   HB,  30, true,  0,       0,     false",
            // R02 (art. 10 b): >5% utenti per >60 min; 100.000 su 2.000.000 = 5,00% -> non > 5
            "R02 sopra,   HB,  61, false, 100200,  0,     true",
            "R02 sotto t, HB,  60, false, 1000000, 0,     false",
            "R02 sotto u, HB,  61, false, 100000,  0,     false",
            // ambito: la regola VOP non si applica ad altri servizi
            "R08 fuori ambito, SCT_INST, 120, false, 0, 90, false"
    })
    void thresholds(String name, String service, int minutes, boolean total, int users, String failed, boolean expected) {
        var evaluation = SignificanceEngine.evaluate(RULES, m(service, minutes, total, users, failed));
        assertThat(evaluation.significant()).as(evaluation.explain()).isEqualTo(expected);
    }

    /** R07 + R07B: perdita superiore al MINORE fra 500.000 euro e il 5% del fatturato (Reg. 2024/2690 art. 3). */
    private static final List<RuleDef> ECONOMIC = List.of(
            new RuleDef("R07_PERDITA_ECONOMICA", "", null, null, List.of(c(Metric.PERDITA_ECONOMICA_EUR, Operator.GT, 500_000))),
            new RuleDef("R07B_PERDITA_FATTURATO", "", null, null, List.of(c(Metric.PERDITA_ECONOMICA_PERC_FATTURATO, Operator.GT, 5))));

    @ParameterizedTest(name = "fatturato {0}, perdita {1} -> {2}")
    @CsvSource({
            // fatturato alto (150 M): 5% = 7,5 M > 500k, vale la soglia di 500.000
            "150000000, 500001, true",
            "150000000, 500000, false",
            // fatturato basso (4 M): 5% = 200.000 < 500k, vale la soglia del 5%
            "4000000,   200001, true",
            "4000000,   200000, false",
            // fatturato non configurato: resta la sola soglia assoluta
            "0,         500000, false",
            "0,         500001, true"
    })
    void economicThresholdIsTheLowerOfTheTwo(long turnover, long loss, boolean expected) {
        IncidentMetrics metrics = new IncidentMetrics("HB", 1_500_000, 0, false, 0, BigDecimal.ZERO,
                false, false, false, false, BigDecimal.valueOf(loss), BigDecimal.valueOf(turnover));
        var evaluation = SignificanceEngine.evaluate(ECONOMIC, metrics);
        assertThat(evaluation.significant()).as(evaluation.explain()).isEqualTo(expected);
    }

    @Test
    @DisplayName("La spiegazione riporta, per ogni regola, il valore osservato e la soglia")
    void explanation() {
        var evaluation = SignificanceEngine.evaluate(RULES, m("VOP", 16, false, 0, "12"));
        assertThat(evaluation.matchedRuleCodes()).containsExactly("R08_VOP_DEGRADO");
        assertThat(evaluation.suggestedIsCategories()).containsExactly("IS-3");
        assertThat(evaluation.explain())
                .contains("PERC_RICHIESTE_FALLITE = 12 > 10 -> VERO")
                .contains("DURATA_MINUTI = 16 > 15 -> VERO")
                .contains("ESITO: INCIDENTE SIGNIFICATIVO");
    }
}
