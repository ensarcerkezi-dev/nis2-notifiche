package it.cwbi.nis2.repository;

import it.cwbi.nis2.domain.TaxonomyDiscrepancy;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaxonomyDiscrepancyRepository extends JpaRepository<TaxonomyDiscrepancy, Long> {
    List<TaxonomyDiscrepancy> findByVersionIdOrderById(Long versionId);
}
