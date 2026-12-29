package com.nishtha.incident_management.repository;

import com.nishtha.incident_management.entity.IncidentComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentCommentRepository
        extends JpaRepository<IncidentComment, Long> {

    List<IncidentComment> findByIncident_IdOrderByCreatedAtAsc(Long incidentId);
}