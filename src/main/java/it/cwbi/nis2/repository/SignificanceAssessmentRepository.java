package it.cwbi.nis2.repository;

import it.cwbi.nis2.domain.SignificanceAssessment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SignificanceAssessmentRepository extends JpaRepository<SignificanceAssessment, Long> {
    List<SignificanceAssessment> findByIncidentIdOrderByEvaluatedAtDescIdDesc(Long incidentId);
}
