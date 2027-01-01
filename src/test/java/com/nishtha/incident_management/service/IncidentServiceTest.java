
package com.nishtha.incident_management.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nishtha.incident_management.ai.IncidentClassificationResult;
import com.nishtha.incident_management.ai.IncidentClassificationService;
import com.nishtha.incident_management.ai.IncidentResolutionService;
import com.nishtha.incident_management.dto.AssignIncidentRequest;
import com.nishtha.incident_management.dto.CreateIncidentRequest;
import com.nishtha.incident_management.dto.IncidentResponse;
import com.nishtha.incident_management.dto.UpdateIncidentStatusRequest;
import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.entity.User;
import com.nishtha.incident_management.enums.IncidentAuditAction;
import com.nishtha.incident_management.enums.IncidentCategory;
import com.nishtha.incident_management.enums.IncidentDepartment;
import com.nishtha.incident_management.enums.IncidentPriority;
import com.nishtha.incident_management.enums.IncidentSeverity;
import com.nishtha.incident_management.enums.IncidentStatus;
import com.nishtha.incident_management.exception.InvalidStatusTransitionException;
import com.nishtha.incident_management.exception.ResourceNotFoundException;
import com.nishtha.incident_management.repository.IncidentRepository;
import com.nishtha.incident_management.repository.UserRepository;
import com.nishtha.incident_management.routing.IncidentRoutingService;
import com.nishtha.incident_management.service.KnowledgeBaseService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class IncidentServiceTest {

    @Mock
    private IncidentRepository incidentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private IncidentClassificationService classificationService;

    @Mock
    private IncidentRoutingService routingService;

    @Mock
    private IncidentResolutionService resolutionService;

    @Mock
    private IncidentAuditService auditService;

    @Mock
    private IncidentSlaService incidentSlaService;

    @Mock
    private IncidentNotificationService notificationService;

    @Mock
    private IncidentAttachmentService attachmentService;

    @Mock
    private KnowledgeBaseService knowledgeBaseService;

    @InjectMocks
    private IncidentService incidentService;

    @Test
    void createIncidentClassifiesAndSaves() {

        IncidentClassificationResult classification = new IncidentClassificationResult();
        classification.setCategory(IncidentCategory.NETWORK);
        classification.setDepartment(IncidentDepartment.NETWORK);
        classification.setPriority(IncidentPriority.HIGH);
        classification.setSeverity(IncidentSeverity.HIGH);

        when(classificationService.classify(any(Incident.class)))
                .thenReturn(classification);

        when(routingService.assignTeam(IncidentCategory.NETWORK))
                .thenReturn("Network Support Team");

        when(incidentRepository.save(any(Incident.class))).thenAnswer(invocation -> {
            Incident saved = invocation.getArgument(0);
            saved.setId(1L);
            saved.setCreatedAt(LocalDateTime.now());
            return saved;
        });

        IncidentResponse response = incidentService.createIncident(
                new CreateIncidentRequest(
                        "  VPN down  ",
                        "  Cannot connect to office VPN  "
                )
        );

        assertEquals("VPN down", response.title());
        assertEquals(IncidentStatus.OPEN, response.status());
        assertEquals(IncidentCategory.NETWORK, response.category());
        assertEquals(IncidentDepartment.NETWORK, response.department());
        assertEquals(IncidentPriority.HIGH, response.priority());

        verify(routingService).assignTeam(IncidentCategory.NETWORK);
        verify(auditService).recordAudit(
                1L,
                IncidentAuditAction.CREATED,
                null,
                "Title: VPN down, Status: OPEN"
        );
    }

    @Test
    void getIncidentsWithFiltersDelegatesToSpecification() {

        Incident incident = new Incident();
        incident.setId(5L);
        incident.setTitle("DB slow");
        incident.setDescription("Queries timing out");
        incident.setStatus(IncidentStatus.OPEN);
        incident.setDepartment(IncidentDepartment.DATABASE);

        when(incidentRepository.findAll(
                org.mockito.ArgumentMatchers.<Specification<Incident>>any(),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(incident)));

        Page<IncidentResponse> results = incidentService.getIncidents(
                IncidentStatus.OPEN,
                IncidentDepartment.DATABASE,
                null,
                null,
                0,
                10
        );

        assertEquals(1, results.getContent().size());
        assertEquals(5L, results.getContent().get(0).id());
        assertEquals(0, results.getNumber());
        assertEquals(1, results.getSize());
    }

    @Test
    void getIncidentByIdThrowsWhenMissing() {

        when(incidentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> incidentService.getIncidentById(99L)
        );
    }

    @Test
    void updateStatusToResolvedSetsResolvedAtAndReopenClearsIt() {

        Incident incident = new Incident();
        incident.setId(10L);
        incident.setTitle("App crash");
        incident.setDescription("Null pointer in billing");
        incident.setStatus(IncidentStatus.IN_PROGRESS);

        when(incidentRepository.findById(10L)).thenReturn(Optional.of(incident));
        when(incidentRepository.save(any(Incident.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        IncidentResponse resolved = incidentService.updateIncidentStatus(
                10L,
                new UpdateIncidentStatusRequest(IncidentStatus.RESOLVED, "Patched NPE")
        );

        assertEquals(IncidentStatus.RESOLVED, resolved.status());
        assertEquals("Patched NPE", resolved.resolutionNotes());
        assertNotNull(resolved.resolvedAt());

        verify(auditService).recordAudit(
                10L,
                IncidentAuditAction.STATUS_CHANGED,
                "IN_PROGRESS",
                "RESOLVED"
        );

        IncidentResponse reopened = incidentService.updateIncidentStatus(
                10L,
                new UpdateIncidentStatusRequest(IncidentStatus.OPEN, null)
        );

        assertEquals(IncidentStatus.OPEN, reopened.status());
        assertNull(reopened.resolvedAt());

        verify(auditService).recordAudit(
                10L,
                IncidentAuditAction.STATUS_CHANGED,
                "RESOLVED",
                "OPEN"
        );
    }

    @Test
    void updateStatusFromClosedToInProgressThrows() {

        Incident incident = new Incident();
        incident.setId(11L);
        incident.setStatus(IncidentStatus.CLOSED);

        when(incidentRepository.findById(11L)).thenReturn(Optional.of(incident));

        assertThrows(
                InvalidStatusTransitionException.class,
                () -> incidentService.updateIncidentStatus(
                        11L,
                        new UpdateIncidentStatusRequest(IncidentStatus.IN_PROGRESS, null)
                )
        );
    }

    @Test
    void updateStatusFromClosedToOpenThrows() {

        Incident incident = new Incident();
        incident.setId(12L);
        incident.setStatus(IncidentStatus.CLOSED);

        when(incidentRepository.findById(12L))
                .thenReturn(Optional.of(incident));

        assertThrows(
                InvalidStatusTransitionException.class,
                () -> incidentService.updateIncidentStatus(
                        12L,
                        new UpdateIncidentStatusRequest(IncidentStatus.OPEN, null)
                )
        );
    }

    @Test
    void updateStatusFromClosedToResolvedThrows() {

        Incident incident = new Incident();
        incident.setId(13L);
        incident.setStatus(IncidentStatus.CLOSED);

        when(incidentRepository.findById(13L))
                .thenReturn(Optional.of(incident));

        assertThrows(
                InvalidStatusTransitionException.class,
                () -> incidentService.updateIncidentStatus(
                        13L,
                        new UpdateIncidentStatusRequest(IncidentStatus.RESOLVED, null)
                )
        );
    }

    @Test
    void deleteIncidentDeletesExistingRecord() {

        Incident incident = new Incident();
        incident.setId(3L);
        incident.setTitle("Test incident");
        incident.setStatus(IncidentStatus.OPEN);

        when(incidentRepository.findById(3L))
                .thenReturn(Optional.of(incident));

        incidentService.deleteIncident(3L);

        verify(auditService).recordAudit(
                3L,
                IncidentAuditAction.DELETED,
                "Title: Test incident, Status: OPEN",
                null
        );

        verify(incidentRepository).delete(incident);
    }

    @Test
    void assignIncidentAssignsExistingUserSuccessfully() {

        Incident incident = new Incident();
        incident.setId(20L);
        incident.setTitle("Database unreachable");
        incident.setDescription("Database connection failed");
        incident.setStatus(IncidentStatus.OPEN);

        User user = new User();
        user.setId(2L);
        user.setName("Test Admin");
        user.setEmail("admin@test.com");

        when(incidentRepository.findById(20L))
                .thenReturn(Optional.of(incident));

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(user));

        when(incidentRepository.save(any(Incident.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        IncidentResponse response = incidentService.assignIncident(
                20L,
                new AssignIncidentRequest(2L)
        );

        assertEquals(2L, response.assignedUserId());
        assertEquals("Test Admin", response.assignedUserName());
        assertEquals("admin@test.com", response.assignedUserEmail());

        verify(incidentRepository).save(incident);

        verify(auditService).recordAudit(
                20L,
                IncidentAuditAction.ASSIGNED,
                "Unassigned",
                "Test Admin (admin@test.com)"
        );
    }

    @Test
    void assignIncidentThrowsWhenUserDoesNotExist() {

        Incident incident = new Incident();
        incident.setId(20L);

        when(incidentRepository.findById(20L))
                .thenReturn(Optional.of(incident));

        when(userRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> incidentService.assignIncident(
                        20L,
                        new AssignIncidentRequest(99L)
                )
        );
    }

    @Test
    void assignIncidentThrowsWhenIncidentDoesNotExist() {

        when(incidentRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> incidentService.assignIncident(
                        99L,
                        new AssignIncidentRequest(2L)
                )
        );
    }
}
