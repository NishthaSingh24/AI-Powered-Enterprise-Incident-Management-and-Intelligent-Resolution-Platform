package com.nishtha.incident_management.report;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports/teams")
public class TeamPerformanceController {

    private final TeamPerformanceService teamPerformanceService;

    public TeamPerformanceController(
            TeamPerformanceService teamPerformanceService) {
        this.teamPerformanceService = teamPerformanceService;
    }

    @GetMapping
    public TeamPerformanceResponse getTeamPerformanceReport() {
        return teamPerformanceService.generateReport();
    }
}