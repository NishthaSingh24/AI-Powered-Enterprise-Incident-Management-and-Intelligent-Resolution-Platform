package com.nishtha.incident_management.controller;

import com.nishtha.incident_management.dto.IncidentSlaResponse;
import com.nishtha.incident_management.service.IncidentSlaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/incidents")
public class IncidentSlaController {

    private final IncidentSlaService incidentSlaService;

    public IncidentSlaController(IncidentSlaService incidentSlaService) {
        this.incidentSlaService = incidentSlaService;
    }

    @GetMapping("/{id}/sla")
    public ResponseEntity<IncidentSlaResponse> getIncidentSla(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                incidentSlaService.getIncidentSla(id)
        );
    }

    @GetMapping("/sla/breached")
    public ResponseEntity<List<IncidentSlaResponse>> getBreachedIncidents() {

        return ResponseEntity.ok(
                incidentSlaService.getBreachedIncidents()
        );
    }
}