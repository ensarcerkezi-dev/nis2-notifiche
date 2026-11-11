package it.cwbi.nis2.repository;

import it.cwbi.nis2.domain.TaxonomyNode;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TaxonomyNodeRepository extends JpaRepository<TaxonomyNode, Long> {

    List<TaxonomyNode> findByVersionIdOrderBySortOrder(Long versionId);

    List<TaxonomyNode> findByVersionIdAndCodeIn(Long versionId, Collection<String> codes);

    /**
     * Query di conteggio riportata nella relazione: numero di macrocategorie, categorie (predicati)
     * e sottocategorie (valori) caricate per ciascuna tassonomia vigente.
     */
    String COUNT_QUERY = """
            SELECT v.scheme, v.version_label, n.level, COUNT(*) AS total
            FROM taxonomy_node n
            JOIN taxonomy_version v ON v.id = n.version_id
            WHERE v.active
            GROUP BY v.scheme, v.version_label, n.level
            ORDER BY v.scheme, CASE n.level WHEN 'MACRO' THEN 1 WHEN 'PREDICATE' THEN 2 ELSE 3 END
            """;

    @Query(value = COUNT_QUERY, nativeQuery = true)
    List<Object[]> countActiveByLevel();
}
