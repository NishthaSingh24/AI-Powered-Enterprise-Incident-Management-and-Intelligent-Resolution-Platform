package com.nishtha.incident_management.dto;

import java.time.LocalDateTime;

public class IncidentSlaResponse {

    private Long id;
    private Long incidentId;
    private String priority;

    private Integer responseTimeMinutes;
    private Integer resolutionTimeMinutes;

    private LocalDateTime responseDeadline;
    private LocalDateTime resolutionDeadline;

    private LocalDateTime firstRespondedAt;
    private LocalDateTime resolvedAt;

    private Boolean responseBreached;
    private Boolean resolutionBreached;

    private String responseSlaStatus;
    private String resolutionSlaStatus;

    public IncidentSlaResponse() {
    }

    // Getters and setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getIncidentId() {
        return incidentId;
    }

    public void setIncidentId(Long incidentId) {
        this.incidentId = incidentId;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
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

    public LocalDateTime getResponseDeadline() {
        return responseDeadline;
    }

    public void setResponseDeadline(LocalDateTime responseDeadline) {
        this.responseDeadline = responseDeadline;
    }

    public LocalDateTime getResolutionDeadline() {
        return resolutionDeadline;
    }

    public void setResolutionDeadline(LocalDateTime resolutionDeadline) {
        this.resolutionDeadline = resolutionDeadline;
    }

    public LocalDateTime getFirstRespondedAt() {
        return firstRespondedAt;
    }

    public void setFirstRespondedAt(LocalDateTime firstRespondedAt) {
        this.firstRespondedAt = firstRespondedAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public Boolean getResponseBreached() {
        return responseBreached;
    }

    public void setResponseBreached(Boolean responseBreached) {
        this.responseBreached = responseBreached;
    }

    public Boolean getResolutionBreached() {
        return resolutionBreached;
    }

    public void setResolutionBreached(Boolean resolutionBreached) {
        this.resolutionBreached = resolutionBreached;
    }

    public String getResponseSlaStatus() {
        return responseSlaStatus;
    }

    public void setResponseSlaStatus(String responseSlaStatus) {
        this.responseSlaStatus = responseSlaStatus;
    }

    public String getResolutionSlaStatus() {
        return resolutionSlaStatus;
    }

    public void setResolutionSlaStatus(String resolutionSlaStatus) {
        this.resolutionSlaStatus = resolutionSlaStatus;
    }
}