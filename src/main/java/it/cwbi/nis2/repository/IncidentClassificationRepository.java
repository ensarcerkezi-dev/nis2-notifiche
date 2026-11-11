package it.cwbi.nis2.repository;

import it.cwbi.nis2.domain.IncidentClassification;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IncidentClassificationRepository extends JpaRepository<IncidentClassification, Long> {
    Optional<IncidentClassification> findByIncidentIdAndValidToIsNull(Long incidentId);
    List<IncidentClassification> findByIncidentIdOrderByRevisionAsc(Long incidentId);
}
