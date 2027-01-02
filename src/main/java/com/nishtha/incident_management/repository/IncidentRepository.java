
package com.nishtha.incident_management.repository;

import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.enums.IncidentCategory;
import com.nishtha.incident_management.enums.IncidentDepartment;
import com.nishtha.incident_management.enums.IncidentPriority;
import com.nishtha.incident_management.enums.IncidentSeverity;
import com.nishtha.incident_management.enums.IncidentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDateTime;

import java.util.List;

public interface IncidentRepository extends
        JpaRepository<Incident, Long>,
        JpaSpecificationExecutor<Incident> {

    List<Incident> findTop50ByOrderByCreatedAtDesc();

    long countByStatus(IncidentStatus status);

    @Query("SELECT i.status, COUNT(i) FROM Incident i GROUP BY i.status")
    List<Object[]> countIncidentsByStatus();

    @Query("SELECT i.priority, COUNT(i) FROM Incident i GROUP BY i.priority")
    List<Object[]> countIncidentsByPriority();

    @Query("SELECT i.severity, COUNT(i) FROM Incident i GROUP BY i.severity")
    List<Object[]> countIncidentsBySeverity();

    @Query("SELECT i.category, COUNT(i) FROM Incident i GROUP BY i.category")
    List<Object[]> countIncidentsByCategory();

    @Query("SELECT i.department, COUNT(i) FROM Incident i GROUP BY i.department")
    List<Object[]> countIncidentsByDepartment();

    @Query("""
            SELECT i FROM Incident i
            WHERE i.resolvedAt IS NOT NULL
            """)
    List<Incident> findAllResolvedIncidents();

    List<Incident> findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(
            LocalDateTime startDate
    );
}
