
package com.nishtha.incident_management.dto;

import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.enums.IncidentCategory;
import com.nishtha.incident_management.enums.IncidentDepartment;
import com.nishtha.incident_management.enums.IncidentPriority;
import com.nishtha.incident_management.enums.IncidentSeverity;
import com.nishtha.incident_management.enums.IncidentStatus;

import java.time.LocalDateTime;

/**
 * API representation of an incident returned to clients.
 */
public record IncidentResponse(
        Long id,
        String title,
        String description,
        IncidentStatus status,
        IncidentPriority priority,
        IncidentSeverity severity,
        IncidentCategory category,
        IncidentDepartment department,
        String assignedTeam,
        Long assignedUserId,
        String assignedUserName,
        String assignedUserEmail,
        String resolutionNotes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime resolvedAt
) {

    public static IncidentResponse from(Incident incident) {
        return new IncidentResponse(
                incident.getId(),
                incident.getTitle(),
                incident.getDescription(),
                incident.getStatus(),
                incident.getPriority(),
                incident.getSeverity(),
                incident.getCategory(),
                incident.getDepartment(),
                incident.getAssignedTeam(),
                incident.getAssignedUser() != null
                        ? incident.getAssignedUser().getId() : null,
                incident.getAssignedUser() != null
                        ? incident.getAssignedUser().getName() : null,
                incident.getAssignedUser() != null
                        ? incident.getAssignedUser().getEmail() : null,
                incident.getResolutionNotes(),
                incident.getCreatedAt(),
                incident.getUpdatedAt(),
                incident.getResolvedAt()
        );
    }
}
