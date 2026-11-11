package it.cwbi.nis2.repository;

import it.cwbi.nis2.domain.DocumentStatus;
import it.cwbi.nis2.domain.DocumentType;
import it.cwbi.nis2.domain.NotificationDocument;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface NotificationDocumentRepository extends JpaRepository<NotificationDocument, Long> {

    List<NotificationDocument> findByIncidentIdOrderByIdAsc(Long incidentId);

    List<NotificationDocument> findByIncidentIdAndStatus(Long incidentId, DocumentStatus status);

    Optional<NotificationDocument> findFirstByIncidentIdAndTypeAndStatusOrderByVersionNoDesc(
            Long incidentId, DocumentType type, DocumentStatus status);

    @Query("select coalesce(max(d.versionNo), 0) from NotificationDocument d where d.incident.id = :incidentId and d.type = :type")
    int maxVersion(Long incidentId, DocumentType type);

    boolean existsByIncidentIdAndStatus(Long incidentId, DocumentStatus status);
}
