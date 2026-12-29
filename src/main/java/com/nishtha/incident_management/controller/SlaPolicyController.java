package com.nishtha.incident_management.controller;

import com.nishtha.incident_management.dto.SlaPolicyRequest;
import com.nishtha.incident_management.dto.SlaPolicyResponse;
import com.nishtha.incident_management.service.SlaPolicyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sla-policies")
public class SlaPolicyController {

    private final SlaPolicyService slaPolicyService;

    public SlaPolicyController(SlaPolicyService slaPolicyService) {
        this.slaPolicyService = slaPolicyService;
    }

    @PostMapping
    public ResponseEntity<SlaPolicyResponse> createPolicy(
            @Valid @RequestBody SlaPolicyRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(slaPolicyService.createPolicy(request));
    }

    @GetMapping
    public ResponseEntity<List<SlaPolicyResponse>> getAllPolicies() {

        return ResponseEntity.ok(slaPolicyService.getAllPolicies());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SlaPolicyResponse> getPolicyById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                slaPolicyService.getPolicyById(id)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<SlaPolicyResponse> updatePolicy(
            @PathVariable Long id,
            @Valid @RequestBody SlaPolicyRequest request) {

        return ResponseEntity.ok(
                slaPolicyService.updatePolicy(id, request)
        );
    }
}