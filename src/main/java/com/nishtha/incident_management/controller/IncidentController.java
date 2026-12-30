
package com.nishtha.incident_management.controller;

import com.nishtha.incident_management.ai.DuplicateIncidentDetectionResult;
import com.nishtha.incident_management.ai.DuplicateIncidentDetectionService;
import com.nishtha.incident_management.ai.IncidentResolutionSuggestion;
import com.nishtha.incident_management.ai.IncidentRootCauseAnalysis;
import com.nishtha.incident_management.ai.IncidentRootCauseAnalysisService;
import com.nishtha.incident_management.dto.AssignIncidentRequest;
import com.nishtha.incident_management.dto.CreateIncidentRequest;
import com.nishtha.incident_management.dto.IncidentAuditResponse;
import com.nishtha.incident_management.dto.IncidentResponse;
import com.nishtha.incident_management.dto.UpdateIncidentStatusRequest;
import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.enums.IncidentCategory;
import com.nishtha.incident_management.enums.IncidentDepartment;
import com.nishtha.incident_management.enums.IncidentPriority;
import com.nishtha.incident_management.enums.IncidentStatus;
import com.nishtha.incident_management.service.IncidentService;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentService incidentService;
    private final DuplicateIncidentDetectionService duplicateDetectionService;
    private final IncidentRootCauseAnalysisService rootCauseAnalysisService;

    public IncidentController(
            IncidentService incidentService,
            DuplicateIncidentDetectionService duplicateDetectionService,
            IncidentRootCauseAnalysisService rootCauseAnalysisService) {

        this.incidentService = incidentService;
        this.duplicateDetectionService = duplicateDetectionService;
        this.rootCauseAnalysisService = rootCauseAnalysisService;
    }

    @PostMapping
    public ResponseEntity<IncidentResponse> createIncident(
            @Valid @RequestBody CreateIncidentRequest request) {

        IncidentResponse created = incidentService.createIncident(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/duplicates/check")
    public ResponseEntity<DuplicateIncidentDetectionResult> checkDuplicates(
            @Valid @RequestBody CreateIncidentRequest request) {

        Incident incident = new Incident();
        incident.setTitle(request.title());
        incident.setDescription(request.description());

        return ResponseEntity.ok(
                duplicateDetectionService.detectDuplicates(incident)
        );
    }

    @GetMapping
    public ResponseEntity<Page<IncidentResponse>> getIncidents(
            @RequestParam(required = false) IncidentStatus status,
            @RequestParam(required = false) IncidentDepartment department,
            @RequestParam(required = false) IncidentPriority priority,
            @RequestParam(required = false) IncidentCategory category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return ResponseEntity.ok(
                incidentService.getIncidents(
                        status, department, priority, category, page, size
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<IncidentResponse> getIncidentById(
            @PathVariable Long id) {

        return ResponseEntity.ok(incidentService.getIncidentById(id));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<List<IncidentAuditResponse>> getIncidentHistory(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                incidentService.getIncidentHistory(id)
        );
    }

    @GetMapping("/{id}/resolution-suggestion")
    public ResponseEntity<IncidentResolutionSuggestion> getResolutionSuggestion(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                incidentService.getResolutionSuggestion(id)
        );
    }

    @GetMapping("/{id}/root-cause-analysis")
    public ResponseEntity<IncidentRootCauseAnalysis> analyzeRootCause(
            @PathVariable Long id) {

        Incident incident = incidentService.getIncidentEntityById(id);

        return ResponseEntity.ok(
                rootCauseAnalysisService.analyzeIncident(incident)
        );
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<IncidentResponse> updateIncidentStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateIncidentStatusRequest request) {

        return ResponseEntity.ok(
                incidentService.updateIncidentStatus(id, request)
        );
    }

    @PatchMapping("/{id}/assign")
    public ResponseEntity<IncidentResponse> assignIncident(
            @PathVariable Long id,
            @Valid @RequestBody AssignIncidentRequest request) {

        return ResponseEntity.ok(
                incidentService.assignIncident(id, request)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteIncident(@PathVariable Long id) {
        incidentService.deleteIncident(id);
        return ResponseEntity.noContent().build();
    }
}
