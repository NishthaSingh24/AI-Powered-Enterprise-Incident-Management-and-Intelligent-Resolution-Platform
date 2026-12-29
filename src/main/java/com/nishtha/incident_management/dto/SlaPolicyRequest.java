package com.nishtha.incident_management.dto;

import com.nishtha.incident_management.enums.IncidentPriority;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class SlaPolicyRequest {

    @NotNull(message = "Priority is required")
    private IncidentPriority priority;

    @NotNull(message = "Response time is required")
    @Positive(message = "Response time must be greater than zero")
    private Integer responseTimeMinutes;

    @NotNull(message = "Resolution time is required")
    @Positive(message = "Resolution time must be greater than zero")
    private Integer resolutionTimeMinutes;

    @NotNull(message = "Enabled status is required")
    private Boolean enabled;

    public IncidentPriority getPriority() {
        return priority;
    }

    public void setPriority(IncidentPriority priority) {
        this.priority = priority;
    }

    public Integer getResponseTimeMinutes() {
        return responseTimeMinutes;
    }

    public void setResponseTimeMinutes(Integer responseTimeMinutes) {
        this.responseTimeMinutes = responseTimeMinutes;
    }

    public Integer getResolutionTimeMinutes() {
        return resolutionTimeMinutes;
    }

    public void setResolutionTimeMinutes(Integer resolutionTimeMinutes) {
        this.resolutionTimeMinutes = resolutionTimeMinutes;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}