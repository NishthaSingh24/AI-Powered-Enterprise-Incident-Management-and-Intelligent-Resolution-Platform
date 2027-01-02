package com.nishtha.incident_management.report;

import java.time.LocalDateTime;

public record IncidentReportResponse(
        Long incidentId,
        String title,
        String status,
        String priority,
        String severity,
        String category,
        String department,
        String assignedTeam,
        LocalDateTime createdAt,
        LocalDateTime resolvedAt,
        String resolutionNotes
) {}