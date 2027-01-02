package com.nishtha.incident_management.report;

import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.repository.IncidentRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class IncidentReportService {

    private final IncidentRepository incidentRepository;

    public IncidentReportService(IncidentRepository incidentRepository) {
        this.incidentRepository = incidentRepository;
    }

    public List<IncidentReportResponse> generateReport(
            IncidentReportFilter filter
    ) {

        if (filter.startDate() != null
                && filter.endDate() != null
                && filter.startDate().isAfter(filter.endDate())) {

            throw new IllegalArgumentException(
                    "Start date cannot be after end date"
            );
        }

        Specification<Incident> specification =
                (root, query, criteriaBuilder) ->
                        criteriaBuilder.conjunction();

        if (filter.startDate() != null) {
            specification = specification.and(
                    (root, query, criteriaBuilder) ->
                            criteriaBuilder.greaterThanOrEqualTo(
                                    root.get("createdAt"),
                                    filter.startDate().atStartOfDay()
                            )
            );
        }

        if (filter.endDate() != null) {
            specification = specification.and(
                    (root, query, criteriaBuilder) ->
                            criteriaBuilder.lessThan(
                                    root.get("createdAt"),
                                    filter.endDate().plusDays(1).atStartOfDay()
                            )
            );
        }

        if (filter.status() != null) {
            specification = specification.and(
                    (root, query, criteriaBuilder) ->
                            criteriaBuilder.equal(
                                    root.get("status"),
                                    filter.status()
                            )
            );
        }

        if (filter.priority() != null) {
            specification = specification.and(
                    (root, query, criteriaBuilder) ->
                            criteriaBuilder.equal(
                                    root.get("priority"),
                                    filter.priority()
                            )
            );
        }

        if (filter.department() != null) {
            specification = specification.and(
                    (root, query, criteriaBuilder) ->
                            criteriaBuilder.equal(
                                    root.get("department"),
                                    filter.department()
                            )
            );
        }

        List<Incident> incidents =
                incidentRepository.findAll(specification);

        return incidents.stream()
                .map(this::mapToResponse)
                .toList();
    }

    private IncidentReportResponse mapToResponse(Incident incident) {

        return new IncidentReportResponse(
                incident.getId(),
                incident.getTitle(),
                incident.getStatus() != null
                        ? incident.getStatus().name() : null,
                incident.getPriority() != null
                        ? incident.getPriority().name() : null,
                incident.getSeverity() != null
                        ? incident.getSeverity().name() : null,
                incident.getCategory() != null
                        ? incident.getCategory().name() : null,
                incident.getDepartment() != null
                        ? incident.getDepartment().name() : null,
                incident.getAssignedTeam(),
                incident.getCreatedAt(),
                incident.getResolvedAt(),
                incident.getResolutionNotes()
        );
    }
}