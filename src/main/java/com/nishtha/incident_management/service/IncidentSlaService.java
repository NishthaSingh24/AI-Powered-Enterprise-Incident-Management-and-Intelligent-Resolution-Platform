
package com.nishtha.incident_management.service;

import com.nishtha.incident_management.dto.IncidentSlaResponse;
import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.entity.IncidentSla;
import com.nishtha.incident_management.entity.SlaPolicy;
import com.nishtha.incident_management.enums.IncidentPriority;
import com.nishtha.incident_management.repository.IncidentSlaRepository;
import com.nishtha.incident_management.repository.SlaPolicyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class IncidentSlaService {

    private final IncidentSlaRepository incidentSlaRepository;
    private final SlaPolicyRepository slaPolicyRepository;

    public IncidentSlaService(
            IncidentSlaRepository incidentSlaRepository,
            SlaPolicyRepository slaPolicyRepository) {

        this.incidentSlaRepository = incidentSlaRepository;
        this.slaPolicyRepository = slaPolicyRepository;
    }

    @Transactional
    public IncidentSla createSlaForIncident(Incident incident) {

        IncidentPriority priority = incident.getPriority();

        SlaPolicy policy = slaPolicyRepository.findByPriority(priority)
                .filter(SlaPolicy::getEnabled)
                .orElseThrow(() -> new IllegalStateException(
                        "No enabled SLA policy found for priority: " + priority
                ));

        LocalDateTime startTime = incident.getCreatedAt() != null
                ? incident.getCreatedAt()
                : LocalDateTime.now();

        IncidentSla incidentSla = new IncidentSla();

        incidentSla.setIncident(incident);
        incidentSla.setSlaPolicy(policy);

        incidentSla.setResponseTimeMinutes(policy.getResponseTimeMinutes());
        incidentSla.setResolutionTimeMinutes(policy.getResolutionTimeMinutes());

        incidentSla.setResponseDeadline(
                startTime.plusMinutes(policy.getResponseTimeMinutes())
        );

        incidentSla.setResolutionDeadline(
                startTime.plusMinutes(policy.getResolutionTimeMinutes())
        );

        incidentSla.setResponseBreached(false);
        incidentSla.setResolutionBreached(false);

        return incidentSlaRepository.save(incidentSla);
    }

    @Transactional
    public void recordFirstResponse(Long incidentId) {

        Optional<IncidentSla> optionalSla =
                incidentSlaRepository.findByIncident_Id(incidentId);

        if (optionalSla.isEmpty()) {
            return;
        }

        IncidentSla incidentSla = optionalSla.get();

        if (incidentSla.getFirstRespondedAt() == null) {
            incidentSla.setFirstRespondedAt(LocalDateTime.now());
            incidentSlaRepository.save(incidentSla);
        }
    }

    @Transactional
    public void recordResolution(Long incidentId) {

        Optional<IncidentSla> optionalSla =
                incidentSlaRepository.findByIncident_Id(incidentId);

        if (optionalSla.isEmpty()) {
            return;
        }

        IncidentSla incidentSla = optionalSla.get();

        if (incidentSla.getResolvedAt() == null) {
            incidentSla.setResolvedAt(LocalDateTime.now());
            incidentSlaRepository.save(incidentSla);
        }
    }

    @Transactional
    public void deleteSlaForIncident(Long incidentId) {

        incidentSlaRepository.findByIncident_Id(incidentId)
                .ifPresent(incidentSlaRepository::delete);
    }

    @Transactional(readOnly = true)
    public IncidentSlaResponse getIncidentSla(Long incidentId) {

        IncidentSla incidentSla = incidentSlaRepository
                .findByIncident_Id(incidentId)
                .orElseThrow(() -> new IllegalStateException(
                        "SLA record not found for incident: " + incidentId
                ));

        return mapToResponse(incidentSla);
    }

    @Transactional(readOnly = true)
    public List<IncidentSlaResponse> getBreachedIncidents() {

        return incidentSlaRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .filter(response ->
                        Boolean.TRUE.equals(response.getResponseBreached())
                                || Boolean.TRUE.equals(response.getResolutionBreached())
                )
                .toList();
    }

    private IncidentSlaResponse mapToResponse(IncidentSla incidentSla) {

        LocalDateTime now = LocalDateTime.now();

        IncidentSlaResponse response = new IncidentSlaResponse();

        response.setId(incidentSla.getId());
        response.setIncidentId(incidentSla.getIncident().getId());

        response.setPriority(
                incidentSla.getSlaPolicy().getPriority().name()
        );

        response.setResponseTimeMinutes(
                incidentSla.getResponseTimeMinutes()
        );

        response.setResolutionTimeMinutes(
                incidentSla.getResolutionTimeMinutes()
        );

        response.setResponseDeadline(
                incidentSla.getResponseDeadline()
        );

        response.setResolutionDeadline(
                incidentSla.getResolutionDeadline()
        );

        response.setFirstRespondedAt(
                incidentSla.getFirstRespondedAt()
        );

        response.setResolvedAt(
                incidentSla.getResolvedAt()
        );

        boolean responseBreached =
                incidentSla.getFirstRespondedAt() != null
                        ? incidentSla.getFirstRespondedAt()
                        .isAfter(incidentSla.getResponseDeadline())
                        : now.isAfter(incidentSla.getResponseDeadline());

        boolean resolutionBreached =
                incidentSla.getResolvedAt() != null
                        ? incidentSla.getResolvedAt()
                        .isAfter(incidentSla.getResolutionDeadline())
                        : now.isAfter(incidentSla.getResolutionDeadline());

        response.setResponseBreached(responseBreached);
        response.setResolutionBreached(resolutionBreached);

        response.setResponseSlaStatus(
                getSlaStatus(
                        incidentSla.getFirstRespondedAt(),
                        incidentSla.getResponseDeadline(),
                        now
                )
        );

        response.setResolutionSlaStatus(
                getSlaStatus(
                        incidentSla.getResolvedAt(),
                        incidentSla.getResolutionDeadline(),
                        now
                )
        );

        return response;
    }

    private String getSlaStatus(
            LocalDateTime completedAt,
            LocalDateTime deadline,
            LocalDateTime now) {

        if (completedAt != null) {
            return completedAt.isAfter(deadline)
                    ? "BREACHED"
                    : "MET";
        }

        return now.isAfter(deadline)
                ? "BREACHED"
                : "ON_TRACK";
    }
}
