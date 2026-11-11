package it.cwbi.nis2.service;

import it.cwbi.nis2.domain.AuditEvent;
import it.cwbi.nis2.domain.Incident;
import it.cwbi.nis2.repository.AuditEventRepository;
import java.time.Clock;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final AuditEventRepository repository;
    private final Clock clock;

    public AuditService(AuditEventRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public void log(Incident incident, String actor, String type, String details) {
        repository.save(new AuditEvent(incident, clock.instant(), actor, type, details));
    }
}
