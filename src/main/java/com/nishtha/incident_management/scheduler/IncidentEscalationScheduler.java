package com.nishtha.incident_management.scheduler;

import com.nishtha.incident_management.service.IncidentEscalationService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class IncidentEscalationScheduler {

    private final IncidentEscalationService escalationService;

    public IncidentEscalationScheduler(
            IncidentEscalationService escalationService) {
        this.escalationService = escalationService;
    }

    @Scheduled(fixedDelay = 60000)
    public void checkIncidentsForEscalation() {
        escalationService.checkAndEscalateIncidents();
    }
}