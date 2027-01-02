
package com.nishtha.incident_management.repository;

import com.nishtha.incident_management.entity.IncidentSla;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IncidentSlaRepository
        extends JpaRepository<IncidentSla, Long> {

    Optional<IncidentSla> findByIncident_Id(Long incidentId);

    List<IncidentSla> findByResponseBreachedTrueOrResolutionBreachedTrue();

    long countByResponseBreachedTrueOrResolutionBreachedTrue();

    long countByResponseBreachedFalseAndResolutionBreachedFalse();
}
