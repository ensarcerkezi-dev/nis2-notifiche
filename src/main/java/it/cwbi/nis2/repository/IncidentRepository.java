package it.cwbi.nis2.repository;

import it.cwbi.nis2.domain.Incident;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface IncidentRepository extends JpaRepository<Incident, Long> {
    List<Incident> findAllByOrderByAwareAtDesc();
    Optional<Incident> findByCode(String code);

    @Query("select count(i) from Incident i where i.code like concat(:prefix, '%')")
    long countByCodePrefix(String prefix);

    /**
     * Lock consultivo a livello di transazione sulla sequenza dei codici dell'anno (prefisso INC-AAAA-):
     * la transazione concorrente attende il commit di quella in corso prima di contare gli incidenti.
     */
    @Query(value = "select 1 from (select pg_advisory_xact_lock(hashtext(:prefix))) as codice_incidente", nativeQuery = true)
    Integer lockCodeSequence(String prefix);
}
