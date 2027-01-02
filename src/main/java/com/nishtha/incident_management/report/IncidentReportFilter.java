package com.nishtha.incident_management.report;

import com.nishtha.incident_management.enums.IncidentDepartment;
import com.nishtha.incident_management.enums.IncidentPriority;
import com.nishtha.incident_management.enums.IncidentStatus;

import java.time.LocalDate;

public record IncidentReportFilter(
        LocalDate startDate,
        LocalDate endDate,
        IncidentStatus status,
        IncidentPriority priority,
        IncidentDepartment department
) {}