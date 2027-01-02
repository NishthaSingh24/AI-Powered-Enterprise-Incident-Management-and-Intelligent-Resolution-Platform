package com.nishtha.incident_management.report;

import java.util.List;

public record TeamPerformanceResponse(
        long totalAssignedIncidents,
        List<TeamPerformanceEntry> teams
) {

    public record TeamPerformanceEntry(
            String teamName,
            long totalIncidents,
            long openIncidents,
            long inProgressIncidents,
            long resolvedIncidents,
            long closedIncidents,
            double resolutionRate,
            double averageResolutionTimeHours
    ) {}
}