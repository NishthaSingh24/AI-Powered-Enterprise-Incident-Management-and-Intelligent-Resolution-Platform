
package com.nishtha.incident_management.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nishtha.incident_management.dto.AssignIncidentRequest;
import com.nishtha.incident_management.dto.CreateIncidentRequest;
import com.nishtha.incident_management.dto.IncidentAuditResponse;
import com.nishtha.incident_management.dto.IncidentResponse;
import com.nishtha.incident_management.dto.UpdateIncidentStatusRequest;
import com.nishtha.incident_management.enums.IncidentAuditAction;
import com.nishtha.incident_management.enums.IncidentCategory;
import com.nishtha.incident_management.enums.IncidentDepartment;
import com.nishtha.incident_management.enums.IncidentPriority;
import com.nishtha.incident_management.enums.IncidentSeverity;
import com.nishtha.incident_management.enums.IncidentStatus;
import com.nishtha.incident_management.exception.InvalidStatusTransitionException;
import com.nishtha.incident_management.exception.ResourceNotFoundException;
import com.nishtha.incident_management.service.IncidentService;
import com.nishtha.incident_management.security.JwtService;
import com.nishtha.incident_management.repository.UserRepository;
import com.nishtha.incident_management.ai.DuplicateIncidentDetectionService;
import com.nishtha.incident_management.ai.IncidentRootCauseAnalysisService;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;


@WebMvcTest(IncidentController.class)
class IncidentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IncidentService incidentService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private DuplicateIncidentDetectionService duplicateDetectionService;

    @MockitoBean
    private IncidentRootCauseAnalysisService rootCauseAnalysisService;

    @Test
    void createIncidentReturnsCreatedWithLocation() throws Exception {

        IncidentResponse response = sampleResponse(1L, IncidentStatus.OPEN);

        when(incidentService.createIncident(any(CreateIncidentRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Database unreachable",
                                  "description": "Primary PostgreSQL instance timed out"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/incidents/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.category").value("DATABASE"))
                .andExpect(jsonPath("$.assignedTeam").value("Database Support Team"));
    }

    @Test
    void createIncidentWithBlankFieldsReturnsStructuredValidationError() throws Exception {

        mockMvc.perform(post("/api/incidents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "",
                                  "description": "  "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.description").exists());
    }

    @Test
    void getIncidentsSupportsQueryFilters() throws Exception {

        IncidentResponse response = sampleResponse(2L, IncidentStatus.OPEN);

        when(incidentService.getIncidents(
                IncidentStatus.OPEN,
                IncidentDepartment.DATABASE,
                null,
                null,
                0,
                10))
                .thenReturn(new PageImpl<>(List.of(response)));

        mockMvc.perform(get("/api/incidents")
                        .param("status", "OPEN")
                        .param("department", "DATABASE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(2))
                .andExpect(jsonPath("$.content[0].department").value("DATABASE"))
                .andExpect(jsonPath("$.content[0].assignedTeam").value("Database Support Team"));
    }

    @Test
    void getIncidentByIdReturnsNotFoundWhenMissing() throws Exception {

        when(incidentService.getIncidentById(404L))
                .thenThrow(new ResourceNotFoundException("Incident not found with id: 404"));

        mockMvc.perform(get("/api/incidents/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Incident not found with id: 404"));
    }

    @Test
    void getIncidentHistoryReturnsAuditRecords() throws Exception {

        LocalDateTime now = LocalDateTime.now();

        IncidentAuditResponse auditResponse = new IncidentAuditResponse(
                1L,
                1L,
                IncidentAuditAction.CREATED,
                null,
                "Title: Database unreachable, Status: OPEN",
                1L,
                "Test Admin",
                "admin@test.com",
                now
        );

        when(incidentService.getIncidentHistory(1L))
                .thenReturn(List.of(auditResponse));

        mockMvc.perform(get("/api/incidents/1/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].incidentId").value(1))
                .andExpect(jsonPath("$[0].action").value("CREATED"))
                .andExpect(jsonPath("$[0].changedByName").value("Test Admin"))
                .andExpect(jsonPath("$[0].changedByEmail").value("admin@test.com"));

        verify(incidentService).getIncidentHistory(1L);
    }

    @Test
    void updateStatusReturnsBadRequestOnInvalidTransition() throws Exception {

        when(incidentService.updateIncidentStatus(
                eq(1L),
                any(UpdateIncidentStatusRequest.class)))
                .thenThrow(new InvalidStatusTransitionException(
                        "Cannot transition incident status from CLOSED to IN_PROGRESS"));

        mockMvc.perform(patch("/api/incidents/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "IN_PROGRESS"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void assignIncidentReturnsUpdatedIncident() throws Exception {

        LocalDateTime now = LocalDateTime.now();

        IncidentResponse response = new IncidentResponse(
                1L,
                "Database unreachable",
                "Primary PostgreSQL instance timed out",
                IncidentStatus.OPEN,
                IncidentPriority.CRITICAL,
                IncidentSeverity.CRITICAL,
                IncidentCategory.DATABASE,
                IncidentDepartment.DATABASE,
                "Database Support Team",
                2L,
                "Test Admin",
                "admin@test.com",
                null,
                now,
                now,
                null
        );

        when(incidentService.assignIncident(
                eq(1L),
                any(AssignIncidentRequest.class)))
                .thenReturn(response);

        mockMvc.perform(patch("/api/incidents/1/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": 2
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.assignedUserId").value(2))
                .andExpect(jsonPath("$.assignedUserName").value("Test Admin"))
                .andExpect(jsonPath("$.assignedUserEmail").value("admin@test.com"));

        verify(incidentService).assignIncident(
                eq(1L),
                any(AssignIncidentRequest.class)
        );
    }

    @Test
    void assignIncidentWithoutUserIdReturnsBadRequest() throws Exception {

        mockMvc.perform(patch("/api/incidents/1/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteIncidentReturnsNoContent() throws Exception {

        doNothing().when(incidentService).deleteIncident(1L);

        mockMvc.perform(delete("/api/incidents/1"))
                .andExpect(status().isNoContent());
    }

    private IncidentResponse sampleResponse(Long id, IncidentStatus status) {

        LocalDateTime now = LocalDateTime.now();

        return new IncidentResponse(
                id,
                "Database unreachable",
                "Primary PostgreSQL instance timed out",
                status,
                IncidentPriority.CRITICAL,
                IncidentSeverity.CRITICAL,
                IncidentCategory.DATABASE,
                IncidentDepartment.DATABASE,
                "Database Support Team",
                null,
                null,
                null,
                null,
                now,
                now,
                null
        );
    }
}
