package com.nishtha.incident_management.service;

import com.nishtha.incident_management.dto.IncidentAuditResponse;
import com.nishtha.incident_management.entity.IncidentAudit;
import com.nishtha.incident_management.entity.User;
import com.nishtha.incident_management.enums.IncidentAuditAction;
import com.nishtha.incident_management.repository.IncidentAuditRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IncidentAuditService {

    private final IncidentAuditRepository auditRepository;

    public IncidentAuditService(IncidentAuditRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    @Transactional
    public void recordAudit(
            Long incidentId,
            IncidentAuditAction action,
            String oldValue,
            String newValue) {

        User currentUser = getAuthenticatedUser();

        IncidentAudit audit = new IncidentAudit();

        audit.setIncidentId(incidentId);
        audit.setAction(action);
        audit.setOldValue(oldValue);
        audit.setNewValue(newValue);

        audit.setChangedByUserId(currentUser.getId());
        audit.setChangedByName(currentUser.getName());
        audit.setChangedByEmail(currentUser.getEmail());

        auditRepository.save(audit);
    }

    @Transactional(readOnly = true)
    public List<IncidentAuditResponse> getIncidentHistory(Long incidentId) {

        return auditRepository
                .findByIncidentIdOrderByChangedAtDesc(incidentId)
                .stream()
                .map(IncidentAuditResponse::from)
                .toList();
    }

    private User getAuthenticatedUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !(authentication.getPrincipal() instanceof User user)) {

            throw new IllegalStateException(
                    "Authenticated user not found. Cannot record audit history."
            );
        }

        return user;
    }
}