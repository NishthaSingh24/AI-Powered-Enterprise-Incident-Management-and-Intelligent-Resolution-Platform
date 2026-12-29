package com.nishtha.incident_management.dto;

import java.time.LocalDateTime;

public record IncidentCommentResponse(
        Long id,
        Long incidentId,
        Long userId,
        String userName,
        String content,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
