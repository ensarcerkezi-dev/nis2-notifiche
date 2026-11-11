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

    private static long count(List<Map<String, Object>> rows, String scheme, String level) {
        return rows.stream().filter(r -> scheme.equals(r.get("scheme")) && level.equals(r.get("level")))
                .mapToLong(r -> ((Number) r.get("total")).longValue()).sum();
    }
}
