package com.nishtha.incident_management.dto;

import java.util.Map;

public record IncidentAnalyticsResponse(
        long totalIncidents,
        long openIncidents,
        long inProgressIncidents,
        long resolvedIncidents,
        long closedIncidents,
        Map<String, Long> incidentsByPriority,
        Map<String, Long> incidentsBySeverity,
        Map<String, Long> incidentsByCategory,
        Map<String, Long> incidentsByDepartment,
        double averageResolutionTimeHours,
        long totalSlaRecords,
        long breachedSlaRecords,
        long compliantSlaRecords,
        double slaCompliancePercentage,
        Map<String, Long> incidentsCreatedPerDay
) {}