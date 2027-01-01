package com.nishtha.incident_management.controller;

import com.nishtha.incident_management.dto.KnowledgeBaseEntryResponse;
import com.nishtha.incident_management.enums.IncidentCategory;
import com.nishtha.incident_management.enums.IncidentDepartment;
import com.nishtha.incident_management.service.KnowledgeBaseService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/knowledge-base")
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;

    public KnowledgeBaseController(
            KnowledgeBaseService knowledgeBaseService) {
        this.knowledgeBaseService = knowledgeBaseService;
    }

    @GetMapping
    public ResponseEntity<List<KnowledgeBaseEntryResponse>> getKnowledgeBase(
            @RequestParam(required = false) IncidentCategory category,
            @RequestParam(required = false) IncidentDepartment department) {

        List<KnowledgeBaseEntryResponse> entries;

        if (category != null && department != null) {
            entries = knowledgeBaseService
                    .getEntriesByCategoryAndDepartment(category, department);

        } else if (category != null) {
            entries = knowledgeBaseService.getEntriesByCategory(category);

        } else if (department != null) {
            entries = knowledgeBaseService.getEntriesByDepartment(department);

        } else {
            entries = knowledgeBaseService.getAllEntries();
        }

        return ResponseEntity.ok(entries);
    }
}