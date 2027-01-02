package com.nishtha.incident_management.service;

import com.nishtha.incident_management.dto.IncidentAnalyticsResponse;
import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.repository.IncidentRepository;
import com.nishtha.incident_management.repository.IncidentSlaRepository;
import com.nishtha.incident_management.enums.IncidentStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class IncidentAnalyticsService {

    private final IncidentRepository incidentRepository;
    private final IncidentSlaRepository incidentSlaRepository;

    public IncidentAnalyticsService(
            IncidentRepository incidentRepository,
            IncidentSlaRepository incidentSlaRepository
    ) {
        this.incidentRepository = incidentRepository;
        this.incidentSlaRepository = incidentSlaRepository;
    }

    public IncidentAnalyticsResponse getAnalytics() {

        long totalIncidents = incidentRepository.count();

        long openIncidents =
                incidentRepository.countByStatus(IncidentStatus.OPEN);

        long inProgressIncidents =
                incidentRepository.countByStatus(IncidentStatus.IN_PROGRESS);

        long resolvedIncidents =
                incidentRepository.countByStatus(IncidentStatus.RESOLVED);

        long closedIncidents =
                incidentRepository.countByStatus(IncidentStatus.CLOSED);

        Map<String, Long> incidentsByPriority =
                convertToMap(incidentRepository.countIncidentsByPriority());

        Map<String, Long> incidentsBySeverity =
                convertToMap(incidentRepository.countIncidentsBySeverity());

        Map<String, Long> incidentsByCategory =
                convertToMap(incidentRepository.countIncidentsByCategory());

        Map<String, Long> incidentsByDepartment =
                convertToMap(incidentRepository.countIncidentsByDepartment());

        double averageResolutionTimeHours = calculateAverageResolutionTime();

        long totalSlaRecords = incidentSlaRepository.count();

        long breachedSlaRecords =
                incidentSlaRepository.countByResponseBreachedTrueOrResolutionBreachedTrue();

        long compliantSlaRecords =
                incidentSlaRepository.countByResponseBreachedFalseAndResolutionBreachedFalse();

        double slaCompliancePercentage = totalSlaRecords == 0
                ? 0.0
                : roundToTwoDecimals(
                (double) compliantSlaRecords / totalSlaRecords * 100
        );

        Map<String, Long> incidentsCreatedPerDay =
                calculateDailyIncidentTrend();

        return new IncidentAnalyticsResponse(
                totalIncidents,
                openIncidents,
                inProgressIncidents,
                resolvedIncidents,
                closedIncidents,
                incidentsByPriority,
                incidentsBySeverity,
                incidentsByCategory,
                incidentsByDepartment,
                averageResolutionTimeHours,
                totalSlaRecords,
                breachedSlaRecords,
                compliantSlaRecords,
                slaCompliancePercentage,
                incidentsCreatedPerDay
        );
    }

    private Map<String, Long> convertToMap(List<Object[]> results) {

        Map<String, Long> map = new LinkedHashMap<>();

        for (Object[] result : results) {

            String key = result[0] == null
                    ? "UNSPECIFIED"
                    : result[0].toString();

            Long count = (Long) result[1];

            map.put(key, count);
        }

        return map;
    }

    private double calculateAverageResolutionTime() {

        List<Incident> resolvedIncidents =
                incidentRepository.findAllResolvedIncidents();

        if (resolvedIncidents.isEmpty()) {
            return 0.0;
        }

        double totalHours = 0;
        long validIncidentCount = 0;

        for (Incident incident : resolvedIncidents) {

            if (incident.getCreatedAt() != null
                    && incident.getResolvedAt() != null) {

                long minutes = Duration.between(
                        incident.getCreatedAt(),
                        incident.getResolvedAt()
                ).toMinutes();

                totalHours += minutes / 60.0;
                validIncidentCount++;
            }
        }

        if (validIncidentCount == 0) {
            return 0.0;
        }

        return roundToTwoDecimals(totalHours / validIncidentCount);
    }

    private Map<String, Long> calculateDailyIncidentTrend() {

        Map<String, Long> dailyTrend = new LinkedHashMap<>();

        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(29);

        DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE;

        // Initialize all 30 days with zero incidents.
        for (int i = 0; i < 30; i++) {

            LocalDate date = startDate.plusDays(i);

            dailyTrend.put(
                    date.format(formatter),
                    0L
            );
        }

        LocalDateTime startDateTime = startDate.atStartOfDay();

        List<Incident> recentIncidents =
                incidentRepository
                        .findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(
                                startDateTime
                        );

        // Count incidents created on each day.
        for (Incident incident : recentIncidents) {

            LocalDate createdDate =
                    incident.getCreatedAt().toLocalDate();

            String dateKey = createdDate.format(formatter);

            if (dailyTrend.containsKey(dateKey)) {

                dailyTrend.put(
                        dateKey,
                        dailyTrend.get(dateKey) + 1
                );
            }
        }

        return dailyTrend;
    }

    private double roundToTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}