package com.nishtha.incident_management.repository;

import com.nishtha.incident_management.entity.IncidentEscalation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentEscalationRepository
        extends JpaRepository<IncidentEscalation, Long> {

    List<IncidentEscalation> findByIncident_Id(Long incidentId);

    boolean existsByIncident_IdAndEscalationLevel(
            Long incidentId,
            Integer escalationLevel
    );
}