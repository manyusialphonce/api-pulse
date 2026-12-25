package com.apipulse.incident;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface IncidentRepository extends JpaRepository<Incident, UUID> {
    Optional<Incident> findFirstByMonitorIdAndResolvedAtIsNullOrderByStartedAtDesc(UUID monitorId);
    List<Incident> findTop100ByMonitorIdOrderByStartedAtDesc(UUID monitorId);
    long countByResolvedAtIsNull();
}
