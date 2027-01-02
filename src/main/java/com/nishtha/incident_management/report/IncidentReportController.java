package com.nishtha.incident_management.report;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class IncidentReportController {

    private final IncidentReportService reportService;
    private final IncidentReportExportService exportService;

    public IncidentReportController(
            IncidentReportService reportService,
            IncidentReportExportService exportService
    ) {
        this.reportService = reportService;
        this.exportService = exportService;
    }

    @GetMapping("/incidents")
    public ResponseEntity<List<IncidentReportResponse>> getIncidentReport(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @RequestParam(required = false)
            com.nishtha.incident_management.enums.IncidentStatus status,

            @RequestParam(required = false)
            com.nishtha.incident_management.enums.IncidentPriority priority,

            @RequestParam(required = false)
            com.nishtha.incident_management.enums.IncidentDepartment department
    ) {

        IncidentReportFilter filter = new IncidentReportFilter(
                startDate,
                endDate,
                status,
                priority,
                department
        );

        return ResponseEntity.ok(
                reportService.generateReport(filter)
        );
    }

    @GetMapping("/incidents/csv")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @RequestParam(required = false)
            com.nishtha.incident_management.enums.IncidentStatus status,

            @RequestParam(required = false)
            com.nishtha.incident_management.enums.IncidentPriority priority,

            @RequestParam(required = false)
            com.nishtha.incident_management.enums.IncidentDepartment department
    ) {

        List<IncidentReportResponse> incidents =
                reportService.generateReport(
                        new IncidentReportFilter(
                                startDate,
                                endDate,
                                status,
                                priority,
                                department
                        )
                );

        byte[] csv = exportService.exportToCsv(incidents);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=incident-report.csv"
                )
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/incidents/pdf")
    public ResponseEntity<byte[]> exportPdf(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @RequestParam(required = false)
            com.nishtha.incident_management.enums.IncidentStatus status,

            @RequestParam(required = false)
            com.nishtha.incident_management.enums.IncidentPriority priority,

            @RequestParam(required = false)
            com.nishtha.incident_management.enums.IncidentDepartment department
    ) throws java.io.IOException {

        List<IncidentReportResponse> incidents =
                reportService.generateReport(
                        new IncidentReportFilter(
                                startDate,
                                endDate,
                                status,
                                priority,
                                department
                        )
                );

        byte[] pdf = exportService.exportToPdf(incidents);

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=incident-report.pdf"
                )
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}