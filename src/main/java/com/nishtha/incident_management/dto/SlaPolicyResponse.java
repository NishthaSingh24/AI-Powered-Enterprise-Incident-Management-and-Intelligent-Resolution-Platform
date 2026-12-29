package com.nishtha.incident_management.dto;

import com.nishtha.incident_management.enums.IncidentPriority;

import java.time.LocalDateTime;

public class SlaPolicyResponse {

    private Long id;
    private IncidentPriority priority;
    private Integer responseTimeMinutes;
    private Integer resolutionTimeMinutes;
    private Boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public SlaPolicyResponse() {
    }

    public SlaPolicyResponse(
            Long id,
            IncidentPriority priority,
            Integer responseTimeMinutes,
            Integer resolutionTimeMinutes,
            Boolean enabled,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.id = id;
        this.priority = priority;
        this.responseTimeMinutes = responseTimeMinutes;
        this.resolutionTimeMinutes = resolutionTimeMinutes;
        this.enabled = enabled;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public IncidentPriority getPriority() {
        return priority;
    }

    public Integer getResponseTimeMinutes() {
        return responseTimeMinutes;
    }

    public Integer getResolutionTimeMinutes() {
        return resolutionTimeMinutes;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}