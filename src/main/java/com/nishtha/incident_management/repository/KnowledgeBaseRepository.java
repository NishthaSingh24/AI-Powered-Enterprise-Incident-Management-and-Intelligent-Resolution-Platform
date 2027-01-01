package com.nishtha.incident_management.repository;

import com.nishtha.incident_management.entity.KnowledgeBaseEntry;
import com.nishtha.incident_management.enums.IncidentCategory;
import com.nishtha.incident_management.enums.IncidentDepartment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface KnowledgeBaseRepository
        extends JpaRepository<KnowledgeBaseEntry, Long> {

    Optional<KnowledgeBaseEntry> findByIncident_Id(Long incidentId);

    List<KnowledgeBaseEntry> findTop20ByCategoryOrderByUpdatedAtDesc(
            IncidentCategory category
    );

    List<KnowledgeBaseEntry> findTop20ByDepartmentOrderByUpdatedAtDesc(
            IncidentDepartment department
    );

    List<KnowledgeBaseEntry> findTop20ByOrderByUpdatedAtDesc();

    List<KnowledgeBaseEntry> findTop20ByCategoryAndDepartmentOrderByUpdatedAtDesc(
            IncidentCategory category,
            IncidentDepartment department
    );
}