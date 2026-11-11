package it.cwbi.nis2.repository;

import it.cwbi.nis2.domain.AuditEvent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {
    List<AuditEvent> findByIncidentIdOrderByOccurredAtAscIdAsc(Long incidentId);
}
