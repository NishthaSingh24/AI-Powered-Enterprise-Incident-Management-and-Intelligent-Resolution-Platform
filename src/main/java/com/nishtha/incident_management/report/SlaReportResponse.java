package com.nishtha.incident_management.report;

import java.time.LocalDateTime;
import java.util.List;

public record SlaReportResponse(
        long totalSlaRecords,
        long responseBreaches,
        long resolutionBreaches,
        long totalBreachedIncidents,
        long compliantRecords,
        double complianceRate,
        List<SlaReportEntry> incidents
) {

    public record SlaReportEntry(
            Long incidentId,
            String title,
            String status,
            String priority,
            String assignedTeam,
            Integer responseTimeMinutes,
            Integer resolutionTimeMinutes,
            LocalDateTime responseDeadline,
            LocalDateTime resolutionDeadline,
            LocalDateTime firstRespondedAt,
            LocalDateTime resolvedAt,
            boolean responseBreached,
            boolean resolutionBreached
    ) {}
}