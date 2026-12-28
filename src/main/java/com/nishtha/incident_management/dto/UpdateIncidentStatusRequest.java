package com.nishtha.incident_management.dto;

import com.nishtha.incident_management.enums.IncidentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload for updating an incident's workflow status and optional resolution notes.
 */
public record UpdateIncidentStatusRequest(
        @NotNull(message = "Status is required")
        IncidentStatus status,

        @Size(max = 2000, message = "Resolution notes must not exceed 2000 characters")
        String resolutionNotes
) {
}
