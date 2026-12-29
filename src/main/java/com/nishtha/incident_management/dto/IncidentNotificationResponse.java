package com.nishtha.incident_management.dto;

import java.time.LocalDateTime;

public record IncidentNotificationResponse(
        Long id,
        Long incidentId,
        String type,
        String message,
        boolean isRead,
        LocalDateTime createdAt
) {
}