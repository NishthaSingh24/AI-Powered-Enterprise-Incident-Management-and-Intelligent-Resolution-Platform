
package com.nishtha.incident_management.service;

import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.entity.IncidentEscalation;
import com.nishtha.incident_management.entity.IncidentSla;
import com.nishtha.incident_management.entity.User;
import com.nishtha.incident_management.enums.IncidentAuditAction;
import com.nishtha.incident_management.enums.IncidentPriority;
import com.nishtha.incident_management.enums.IncidentStatus;
import com.nishtha.incident_management.repository.IncidentEscalationRepository;
import com.nishtha.incident_management.repository.IncidentRepository;
import com.nishtha.incident_management.repository.IncidentSlaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class IncidentEscalationService {

    private final IncidentRepository incidentRepository;
    private final IncidentSlaRepository incidentSlaRepository;
    private final IncidentEscalationRepository escalationRepository;
    private final IncidentAuditService auditService;
    private final IncidentNotificationService notificationService;

    public IncidentEscalationService(
            IncidentRepository incidentRepository,
            IncidentSlaRepository incidentSlaRepository,
            IncidentEscalationRepository escalationRepository,
            IncidentAuditService auditService,
            IncidentNotificationService notificationService) {

        this.incidentRepository = incidentRepository;
        this.incidentSlaRepository = incidentSlaRepository;
        this.escalationRepository = escalationRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional
    public void checkAndEscalateIncidents() {

        List<IncidentSla> slaRecords = incidentSlaRepository.findAll();
        LocalDateTime now = LocalDateTime.now();

        for (IncidentSla sla : slaRecords) {

            Incident incident = sla.getIncident();

            if (incident.getStatus() == IncidentStatus.RESOLVED
                    || incident.getStatus() == IncidentStatus.CLOSED) {
                continue;
            }

            boolean responseBreached =
                    sla.getFirstRespondedAt() == null
                            ? now.isAfter(sla.getResponseDeadline())
                            : sla.getFirstRespondedAt()
                            .isAfter(sla.getResponseDeadline());

            boolean resolutionBreached =
                    now.isAfter(sla.getResolutionDeadline());

            if (!responseBreached && !resolutionBreached) {
                continue;
            }

            IncidentPriority oldPriority = incident.getPriority();
            IncidentPriority newPriority = getNextPriority(oldPriority);

            if (newPriority == oldPriority) {
                continue;
            }

            if (!escalationRepository.findByIncident_Id(incident.getId()).isEmpty()) {
                continue;
            }

            int nextLevel = 1;

            incident.setPriority(newPriority);
            incidentRepository.save(incident);

            IncidentEscalation escalation = new IncidentEscalation();
            escalation.setIncident(incident);
            escalation.setEscalationLevel(nextLevel);
            escalation.setReason(
                    responseBreached
                            ? "Response SLA breached"
                            : "Resolution SLA breached"
            );
            escalation.setEscalatedAt(now);

            escalationRepository.save(escalation);

            auditService.recordAudit(
                    incident.getId(),
                    IncidentAuditAction.ESCALATED,
                    oldPriority.name(),
                    newPriority.name()
            );

            User assignedUser = incident.getAssignedUser();

            if (assignedUser != null) {
                notificationService.createNotification(
                        assignedUser,
                        incident,
                        "ESCALATED",
                        "Incident #" + incident.getId()
                                + " has been escalated from "
                                + oldPriority + " to " + newPriority
                                + " due to an SLA breach."
                );
            }
        }
    }

    private IncidentPriority getNextPriority(IncidentPriority priority) {

        return switch (priority) {
            case LOW -> IncidentPriority.MEDIUM;
            case MEDIUM -> IncidentPriority.HIGH;
            case HIGH -> IncidentPriority.CRITICAL;
            case CRITICAL -> IncidentPriority.CRITICAL;
        };
    }
}
