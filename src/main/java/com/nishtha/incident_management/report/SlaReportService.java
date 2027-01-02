package com.nishtha.incident_management.report;

import com.nishtha.incident_management.entity.IncidentSla;
import com.nishtha.incident_management.repository.IncidentSlaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SlaReportService {

    private final IncidentSlaRepository incidentSlaRepository;

    public SlaReportService(IncidentSlaRepository incidentSlaRepository) {
        this.incidentSlaRepository = incidentSlaRepository;
    }

    @Transactional(readOnly = true)
    public SlaReportResponse generateReport() {

        List<IncidentSla> slaRecords = incidentSlaRepository.findAll();

        long totalRecords = slaRecords.size();

        long responseBreaches = slaRecords.stream()
                .filter(sla -> Boolean.TRUE.equals(sla.getResponseBreached()))
                .count();

        long resolutionBreaches = slaRecords.stream()
                .filter(sla -> Boolean.TRUE.equals(sla.getResolutionBreached()))
                .count();

        long breachedIncidents = slaRecords.stream()
                .filter(sla ->
                        Boolean.TRUE.equals(sla.getResponseBreached())
                                || Boolean.TRUE.equals(sla.getResolutionBreached()))
                .count();

        long compliantRecords = totalRecords - breachedIncidents;

        double complianceRate = totalRecords == 0
                ? 0.0
                : Math.round((compliantRecords * 10000.0) / totalRecords) / 100.0;

        List<SlaReportResponse.SlaReportEntry> entries =
                slaRecords.stream()
                        .map(this::mapToEntry)
                        .toList();

        return new SlaReportResponse(
                totalRecords,
                responseBreaches,
                resolutionBreaches,
                breachedIncidents,
                compliantRecords,
                complianceRate,
                entries
        );
    }

    private SlaReportResponse.SlaReportEntry mapToEntry(
            IncidentSla sla) {

        var incident = sla.getIncident();

        return new SlaReportResponse.SlaReportEntry(
                incident.getId(),
                incident.getTitle(),
                incident.getStatus() != null
                        ? incident.getStatus().name() : null,
                incident.getPriority() != null
                        ? incident.getPriority().name() : null,
                incident.getAssignedTeam(),
                sla.getResponseTimeMinutes(),
                sla.getResolutionTimeMinutes(),
                sla.getResponseDeadline(),
                sla.getResolutionDeadline(),
                sla.getFirstRespondedAt(),
                sla.getResolvedAt(),
                Boolean.TRUE.equals(sla.getResponseBreached()),
                Boolean.TRUE.equals(sla.getResolutionBreached())
        );
    }
}