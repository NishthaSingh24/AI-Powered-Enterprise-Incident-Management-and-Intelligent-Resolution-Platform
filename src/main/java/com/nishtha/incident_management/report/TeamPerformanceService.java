package com.nishtha.incident_management.report;

import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.enums.IncidentStatus;
import com.nishtha.incident_management.repository.IncidentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Service
public class TeamPerformanceService {

    private final IncidentRepository incidentRepository;

    public TeamPerformanceService(IncidentRepository incidentRepository) {
        this.incidentRepository = incidentRepository;
    }

    @Transactional(readOnly = true)
    public TeamPerformanceResponse generateReport() {

        List<Incident> incidents = incidentRepository.findAll()
                .stream()
                .filter(incident ->
                        incident.getAssignedTeam() != null
                                && !incident.getAssignedTeam().isBlank())
                .toList();

        Map<String, List<Incident>> teams = incidents.stream()
                .collect(Collectors.groupingBy(
                        Incident::getAssignedTeam
                ));

        List<TeamPerformanceResponse.TeamPerformanceEntry> entries =
                teams.entrySet().stream()
                        .map(entry -> mapTeamPerformance(
                                entry.getKey(),
                                entry.getValue()
                        ))
                        .toList();

        return new TeamPerformanceResponse(
                incidents.size(),
                entries
        );
    }

    private TeamPerformanceResponse.TeamPerformanceEntry mapTeamPerformance(
            String teamName,
            List<Incident> incidents) {

        long total = incidents.size();

        long open = countByStatus(incidents, IncidentStatus.OPEN);
        long inProgress = countByStatus(
                incidents, IncidentStatus.IN_PROGRESS);
        long resolved = countByStatus(
                incidents, IncidentStatus.RESOLVED);
        long closed = countByStatus(
                incidents, IncidentStatus.CLOSED);

        long completed = resolved + closed;

        double resolutionRate = total == 0
                ? 0.0
                : Math.round(completed * 10000.0 / total) / 100.0;

        List<Double> resolutionTimes = incidents.stream()
                .filter(incident -> incident.getResolvedAt() != null)
                .filter(incident -> incident.getCreatedAt() != null)
                .map(incident -> Duration.between(
                        incident.getCreatedAt(),
                        incident.getResolvedAt()
                ).toMinutes() / 60.0)
                .filter(hours -> hours >= 0)
                .toList();

        double averageResolutionTime = resolutionTimes.isEmpty()
                ? 0.0
                : Math.round(
                resolutionTimes.stream()
                        .mapToDouble(Double::doubleValue)
                        .average()
                        .orElse(0.0) * 100.0
        ) / 100.0;

        return new TeamPerformanceResponse.TeamPerformanceEntry(
                teamName,
                total,
                open,
                inProgress,
                resolved,
                closed,
                resolutionRate,
                averageResolutionTime
        );
    }

    private long countByStatus(
            List<Incident> incidents,
            IncidentStatus status) {

        return incidents.stream()
                .filter(incident -> incident.getStatus() == status)
                .count();
    }
}