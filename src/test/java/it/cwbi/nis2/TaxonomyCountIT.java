package it.cwbi.nis2;

import static org.assertj.core.api.Assertions.assertThat;

import it.cwbi.nis2.repository.TaxonomyNodeRepository;
import it.cwbi.nis2.support.GeneratedDocs;
import it.cwbi.nis2.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Il numero di categorie (predicati) e sottocategorie (valori) caricate deve coincidere con l'output
 * della query di conteggio e con il documento ufficiale (4 macrocategorie, 22 predicati, 144 valori).
 * L'output della query viene salvato per essere riportato in relazione.
 */
@IntegrationTest
class TaxonomyCountIT {

    @Autowired JdbcTemplate jdbc;

    @Test
    void loadedTaxonomyMatchesTheOfficialDocument() throws Exception {
        List<Map<String, Object>> rows = jdbc.queryForList(TaxonomyNodeRepository.COUNT_QUERY);
        StringBuilder out = new StringBuilder("Query di conteggio (eseguita su PostgreSQL):\n\n")
                .append(TaxonomyNodeRepository.COUNT_QUERY).append("\nRisultato:\n\n")
                .append(String.format("%-8s | %-18s | %-9s | %s%n", "scheme", "version_label", "level", "total"))
                .append("-".repeat(52)).append('\n');
        for (Map<String, Object> r : rows) {
            out.append(String.format("%-8s | %-18s | %-9s | %s%n", r.get("scheme"), r.get("version_label"), r.get("level"), r.get("total")));
        }
        GeneratedDocs.write("conteggio-tassonomia.txt", out.toString());

        assertThat(count(rows, "TC-ACN", "MACRO")).isEqualTo(4);
        assertThat(count(rows, "TC-ACN", "PREDICATE")).isEqualTo(22);
        assertThat(count(rows, "TC-ACN", "VALUE")).isEqualTo(144);
        assertThat(count(rows, "IS-ACN", "VALUE")).isEqualTo(4);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM taxonomy_discrepancy d JOIN taxonomy_version v ON v.id = d.version_id "
                + "WHERE v.scheme = 'TC-ACN' AND v.active", Integer.class)).isEqualTo(12);
    }

    /**
     * Verifica strutturale (oltre al conteggio): formato dei codici, coerenza padre-figlio e livello del padre,
     * nota obbligatoria esattamente sui valori "other", valori non selezionabili e predicati a valore singolo
     * coincidenti con la tabella delle discrepanze, etichette non vuote.
     */
    @Test
    void loadedTaxonomyIsStructurallyConsistent() throws Exception {
        List<Map<String, Object>> nodes = jdbc.queryForList("""
                SELECT n.level, n.code, p.code AS parent, p.level AS parent_level, n.label_en, n.label_it,
                       n.selectable, n.multi_value, n.requires_note
                FROM taxonomy_node n JOIN taxonomy_version v ON v.id = n.version_id
                LEFT JOIN taxonomy_node p ON p.id = n.parent_id
                WHERE v.scheme = 'TC-ACN' AND v.active ORDER BY n.sort_order""");
        java.util.Set<String> notSelectable = new java.util.TreeSet<>();
        java.util.Set<String> singleValue = new java.util.TreeSet<>();
        int checks = 0;
        for (Map<String, Object> n : nodes) {
            String level = (String) n.get("level");
            String code = (String) n.get("code");
            String parent = (String) n.get("parent");
            assertThat((String) n.get("label_en")).as("etichetta EN di " + code).isNotBlank();
            assertThat((String) n.get("label_it")).as("etichetta IT di " + code).isNotBlank();
            switch (level) {
                case "MACRO" -> {
                    assertThat(code).matches("[A-Z]{2}");
                    assertThat(parent).isNull();
                }
                case "PREDICATE" -> {
                    assertThat(code).matches("[A-Z]{2}:[A-Z]{2}");
                    assertThat(n.get("parent_level")).isEqualTo("MACRO");
                    assertThat(code).startsWith(parent + ":");
                    if (!(Boolean) n.get("multi_value")) singleValue.add(code);
                }
                default -> {
                    assertThat(code).matches("[A-Z]{2}:[A-Z]{2}:[A-Z0-9-]{2}");
                    assertThat(n.get("parent_level")).isEqualTo("PREDICATE");
                    assertThat(code).startsWith(parent + ":");
                    assertThat((Boolean) n.get("requires_note")).as("nota su " + code).isEqualTo(code.endsWith(":OT"));
                    if (!(Boolean) n.get("selectable")) notSelectable.add(code);
                }
            }
            checks++;
        }
        assertThat(notSelectable).containsExactly("BC:IM:NO", "BC:SE:NO");
        assertThat(singleValue).containsExactly("AC:OU", "BC:SE");
        GeneratedDocs.write("verifica-tassonomia.txt", "Verifica strutturale della TC-ACN attiva (TaxonomyCountIT)\n"
                + "Nodi controllati: " + checks + "\n"
                + "Formato codici, livello e coerenza del padre, etichette EN/IT non vuote: OK\n"
                + "Valori con nota obbligatoria = valori *:OT: OK\n"
                + "Valori non selezionabili: " + notSelectable + " (come da tabella delle discrepanze)\n"
                + "Predicati a valore singolo: " + singleValue + " (come da tabella delle discrepanze)\n");
    }

    private static long count(List<Map<String, Object>> rows, String scheme, String level) {
        return rows.stream().filter(r -> scheme.equals(r.get("scheme")) && level.equals(r.get("level")))
                .mapToLong(r -> ((Number) r.get("total")).longValue()).sum();
    }
}
