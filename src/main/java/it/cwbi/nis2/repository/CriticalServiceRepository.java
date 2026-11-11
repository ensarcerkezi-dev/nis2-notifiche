package it.cwbi.nis2.repository;

import it.cwbi.nis2.domain.CriticalService;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CriticalServiceRepository extends JpaRepository<CriticalService, Long> {
    Optional<CriticalService> findByCode(String code);
}
