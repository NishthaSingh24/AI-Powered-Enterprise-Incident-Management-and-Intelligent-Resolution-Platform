
package com.nishtha.incident_management.controller;

import com.nishtha.incident_management.dto.IncidentAnalyticsResponse;
import com.nishtha.incident_management.service.IncidentAnalyticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
public class IncidentAnalyticsController {

    private final IncidentAnalyticsService incidentAnalyticsService;

    public IncidentAnalyticsController(
            IncidentAnalyticsService incidentAnalyticsService
    ) {
        this.incidentAnalyticsService = incidentAnalyticsService;
    }

    @GetMapping("/incidents")
    public IncidentAnalyticsResponse getIncidentAnalytics() {
        return incidentAnalyticsService.getAnalytics();
    }
}
