package it.cwbi.nis2.repository;

import it.cwbi.nis2.domain.RuleSet;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RuleSetRepository extends JpaRepository<RuleSet, Long> {
    @EntityGraph(attributePaths = "rules")
    Optional<RuleSet> findByActiveTrue();
}
