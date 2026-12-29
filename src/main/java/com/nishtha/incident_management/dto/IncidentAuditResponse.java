package com.nishtha.incident_management.dto;

import com.nishtha.incident_management.entity.IncidentAudit;
import com.nishtha.incident_management.enums.IncidentAuditAction;

import java.time.LocalDateTime;

public record IncidentAuditResponse(
        Long id,
        Long incidentId,
        IncidentAuditAction action,
        String oldValue,
        String newValue,
        Long changedByUserId,
        String changedByName,
        String changedByEmail,
        LocalDateTime changedAt
) {

    public static IncidentAuditResponse from(IncidentAudit audit) {
        return new IncidentAuditResponse(
                audit.getId(),
                audit.getIncidentId(),
                audit.getAction(),
                audit.getOldValue(),
                audit.getNewValue(),
                audit.getChangedByUserId(),
                audit.getChangedByName(),
                audit.getChangedByEmail(),
                audit.getChangedAt()
        );
    }
}