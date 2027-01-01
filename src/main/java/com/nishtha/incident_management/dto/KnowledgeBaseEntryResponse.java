package com.nishtha.incident_management.dto;

import com.nishtha.incident_management.entity.KnowledgeBaseEntry;

import java.time.LocalDateTime;

public record KnowledgeBaseEntryResponse(
        Long id,
        Long incidentId,
        String title,
        String description,
        String category,
        String department,
        String resolution,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static KnowledgeBaseEntryResponse from(KnowledgeBaseEntry entry) {

        return new KnowledgeBaseEntryResponse(
                entry.getId(),
                entry.getIncident().getId(),
                entry.getTitle(),
                entry.getDescription(),
                entry.getCategory() == null
                        ? null : entry.getCategory().name(),
                entry.getDepartment() == null
                        ? null : entry.getDepartment().name(),
                entry.getResolution(),
                entry.getCreatedAt(),
                entry.getUpdatedAt()
        );
    }
}