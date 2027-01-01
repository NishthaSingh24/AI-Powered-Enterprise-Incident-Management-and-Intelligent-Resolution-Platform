
package com.nishtha.incident_management.service;

import com.nishtha.incident_management.ai.IncidentClassificationResult;
import com.nishtha.incident_management.ai.IncidentClassificationService;
import com.nishtha.incident_management.ai.IncidentResolutionService;
import com.nishtha.incident_management.ai.IncidentResolutionSuggestion;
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
import com.nishtha.incident_management.enums.IncidentStatus;
import com.nishtha.incident_management.exception.InvalidStatusTransitionException;
import com.nishtha.incident_management.exception.ResourceNotFoundException;
import com.nishtha.incident_management.repository.IncidentRepository;
import com.nishtha.incident_management.repository.UserRepository;
import com.nishtha.incident_management.routing.IncidentRoutingService;

import jakarta.persistence.criteria.Predicate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IncidentService {

    private static final Map<IncidentStatus, Set<IncidentStatus>> ALLOWED_TRANSITIONS =
            createTransitionMap();

    private final IncidentRepository incidentRepository;
    private final UserRepository userRepository;
    private final IncidentClassificationService classificationService;
    private final IncidentRoutingService routingService;
    private final IncidentResolutionService resolutionService;
    private final IncidentAuditService auditService;
    private final IncidentSlaService incidentSlaService;
    private final IncidentNotificationService notificationService;
    private final IncidentAttachmentService attachmentService;
    private final KnowledgeBaseService knowledgeBaseService;

    public IncidentService(
            IncidentRepository incidentRepository,
            UserRepository userRepository,
            IncidentClassificationService classificationService,
            IncidentRoutingService routingService,
            IncidentResolutionService resolutionService,
            IncidentAuditService auditService,
            IncidentSlaService incidentSlaService,
            IncidentNotificationService notificationService,
            IncidentAttachmentService attachmentService,
            KnowledgeBaseService knowledgeBaseService){

        this.incidentRepository = incidentRepository;
        this.userRepository = userRepository;
        this.classificationService = classificationService;
        this.routingService = routingService;
        this.resolutionService = resolutionService;
        this.auditService = auditService;
        this.incidentSlaService = incidentSlaService;
        this.notificationService = notificationService;
        this.attachmentService = attachmentService;
        this.knowledgeBaseService = knowledgeBaseService;
    }

    @Transactional
    public IncidentResponse createIncident(CreateIncidentRequest request) {

        Incident incident = new Incident();
        incident.setTitle(request.title().trim());
        incident.setDescription(request.description().trim());
        incident.setStatus(IncidentStatus.OPEN);

        IncidentClassificationResult result = classificationService.classify(incident);

        incident.setCategory(result.getCategory());
        incident.setDepartment(result.getDepartment());
        incident.setPriority(result.getPriority());
        incident.setSeverity(result.getSeverity());

        String assignedTeam = routingService.assignTeam(result.getCategory());
        incident.setAssignedTeam(assignedTeam);

        Incident saved = incidentRepository.save(incident);

        incidentSlaService.createSlaForIncident(saved);

        auditService.recordAudit(
                saved.getId(),
                IncidentAuditAction.CREATED,
                null,
                "Title: " + saved.getTitle() + ", Status: " + saved.getStatus()
        );

        return IncidentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public IncidentResolutionSuggestion getResolutionSuggestion(Long id) {

        Incident incident = findIncidentOrThrow(id);

        return resolutionService.generateSuggestion(incident);
    }

    @Transactional(readOnly = true)
    public Page<IncidentResponse> getIncidents(
            IncidentStatus status,
            IncidentDepartment department,
            IncidentPriority priority,
            IncidentCategory category,
            int page,
            int size) {

        Specification<Incident> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (department != null) {
                predicates.add(cb.equal(root.get("department"), department));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return incidentRepository.findAll(spec, pageable)
                .map(IncidentResponse::from);
    }

    @Transactional(readOnly = true)
    public IncidentResponse getIncidentById(Long id) {
        Incident incident = findIncidentOrThrow(id);
        return IncidentResponse.from(incident);
    }

    @Transactional(readOnly = true)
    public Incident getIncidentEntityById(Long id) {
        return findIncidentOrThrow(id);
    }

    @Transactional
    public IncidentResponse updateIncidentStatus(
            Long id, UpdateIncidentStatusRequest request) {

        Incident incident = findIncidentOrThrow(id);
        IncidentStatus currentStatus = incident.getStatus();
        IncidentStatus targetStatus = request.status();

        if (currentStatus != targetStatus
                && !isTransitionAllowed(currentStatus, targetStatus)) {

            throw new InvalidStatusTransitionException(
                    "Cannot transition incident status from "
                            + currentStatus + " to " + targetStatus
            );
        }

        incident.setStatus(targetStatus);

        if (request.resolutionNotes() != null
                && !request.resolutionNotes().isBlank()) {
            incident.setResolutionNotes(request.resolutionNotes().trim());
        }

        if (targetStatus == IncidentStatus.RESOLVED
                || targetStatus == IncidentStatus.CLOSED) {

            if (incident.getResolvedAt() == null) {
                incident.setResolvedAt(LocalDateTime.now());
            }

            incidentSlaService.recordResolution(id);

        } else {
            incident.setResolvedAt(null);
        }

        if (targetStatus == IncidentStatus.IN_PROGRESS) {
            incidentSlaService.recordFirstResponse(id);
        }

        Incident updated = incidentRepository.save(incident);

        if (targetStatus == IncidentStatus.RESOLVED
                || targetStatus == IncidentStatus.CLOSED) {

            knowledgeBaseService.saveResolvedIncident(updated);

        } else if (currentStatus == IncidentStatus.RESOLVED
                || currentStatus == IncidentStatus.CLOSED) {

            knowledgeBaseService.removeIncidentKnowledge(updated.getId());
        }

        if (currentStatus != targetStatus) {
            auditService.recordAudit(
                    updated.getId(),
                    IncidentAuditAction.STATUS_CHANGED,
                    currentStatus.name(),
                    targetStatus.name()
            );

            User assignedUser = updated.getAssignedUser();

            if (assignedUser != null) {
                notificationService.createNotification(
                        assignedUser,
                        updated,
                        "STATUS_CHANGED",
                        "Incident #" + updated.getId()
                                + " status changed from " + currentStatus
                                + " to " + targetStatus + "."
                );
            }
        }

        return IncidentResponse.from(updated);
    }

    @Transactional
    public IncidentResponse assignIncident(
            Long incidentId,
            AssignIncidentRequest request) {

        Incident incident = findIncidentOrThrow(incidentId);

        User previousUser = incident.getAssignedUser();

        User user = userRepository.findById(request.userId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with id: " + request.userId()
                        ));

        incident.setAssignedUser(user);

        Incident updated = incidentRepository.save(incident);

        String oldValue = previousUser == null
                ? "Unassigned"
                : previousUser.getName() + " (" + previousUser.getEmail() + ")";

        String newValue = user.getName() + " (" + user.getEmail() + ")";

        if (previousUser == null) {
            auditService.recordAudit(
                    updated.getId(),
                    IncidentAuditAction.ASSIGNED,
                    oldValue,
                    newValue
            );
        } else if (!previousUser.getId().equals(user.getId())) {
            auditService.recordAudit(
                    updated.getId(),
                    IncidentAuditAction.REASSIGNED,
                    oldValue,
                    newValue
            );
        }

        if (previousUser == null || !previousUser.getId().equals(user.getId())) {
            notificationService.createNotification(
                    user,
                    updated,
                    "ASSIGNED",
                    "Incident #" + updated.getId()
                            + " has been assigned to you: " + updated.getTitle()
            );
        }

        return IncidentResponse.from(updated);
    }

    @Transactional
    public void deleteIncident(Long id) {

        Incident incident = findIncidentOrThrow(id);

        auditService.recordAudit(
                incident.getId(),
                IncidentAuditAction.DELETED,
                "Title: " + incident.getTitle()
                        + ", Status: " + incident.getStatus(),
                null
        );

        attachmentService.deleteAllAttachmentsForIncident(id);

        incidentSlaService.deleteSlaForIncident(id);

        knowledgeBaseService.removeIncidentKnowledge(id);

        incidentRepository.delete(incident);
    }

    @Transactional(readOnly = true)
    public List<com.nishtha.incident_management.dto.IncidentAuditResponse>
    getIncidentHistory(Long id) {

        return auditService.getIncidentHistory(id);
    }

    private Incident findIncidentOrThrow(Long id) {
        return incidentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Incident not found with id: " + id
                        ));
    }

    private boolean isTransitionAllowed(
            IncidentStatus from, IncidentStatus to) {
        return ALLOWED_TRANSITIONS.getOrDefault(from, Set.of()).contains(to);
    }

    private static Map<IncidentStatus, Set<IncidentStatus>> createTransitionMap() {

        Map<IncidentStatus, Set<IncidentStatus>> transitions =
                new EnumMap<>(IncidentStatus.class);

        transitions.put(IncidentStatus.OPEN, EnumSet.of(
                IncidentStatus.IN_PROGRESS,
                IncidentStatus.RESOLVED,
                IncidentStatus.CLOSED
        ));

        transitions.put(IncidentStatus.IN_PROGRESS, EnumSet.of(
                IncidentStatus.OPEN,
                IncidentStatus.RESOLVED,
                IncidentStatus.CLOSED
        ));

        transitions.put(IncidentStatus.RESOLVED, EnumSet.of(
                IncidentStatus.OPEN,
                IncidentStatus.IN_PROGRESS,
                IncidentStatus.CLOSED
        ));

        transitions.put(IncidentStatus.CLOSED, EnumSet.noneOf(IncidentStatus.class));

        return transitions;
    }
}
