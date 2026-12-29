package com.nishtha.incident_management.dto;

import jakarta.validation.constraints.NotNull;

public record AssignIncidentRequest(
        @NotNull(message = "User ID is required")
        Long userId
) {
}