package it.cwbi.nis2.repository;

import it.cwbi.nis2.domain.TaxonomyVersion;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaxonomyVersionRepository extends JpaRepository<TaxonomyVersion, Long> {
    Optional<TaxonomyVersion> findBySchemeAndActiveTrue(String scheme);
    Optional<TaxonomyVersion> findBySchemeAndVersionLabel(String scheme, String versionLabel);
    List<TaxonomyVersion> findAllByOrderBySchemeAscImportedAtDesc();
    List<TaxonomyVersion> findBySchemeAndActiveTrueAndIdNot(String scheme, Long id);
}
