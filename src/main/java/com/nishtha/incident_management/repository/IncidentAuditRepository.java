package com.nishtha.incident_management.repository;

import com.nishtha.incident_management.entity.IncidentAudit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentAuditRepository
        extends JpaRepository<IncidentAudit, Long> {

    List<IncidentAudit> findByIncidentIdOrderByChangedAtDesc(Long incidentId);
}