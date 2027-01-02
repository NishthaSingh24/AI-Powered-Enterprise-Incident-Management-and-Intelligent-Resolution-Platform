package com.nishtha.incident_management.report;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports/sla")
public class SlaReportController {

    private final SlaReportService slaReportService;

    public SlaReportController(SlaReportService slaReportService) {
        this.slaReportService = slaReportService;
    }

    @GetMapping
    public SlaReportResponse getSlaReport() {
        return slaReportService.generateReport();
    }
}