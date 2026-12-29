
package com.nishtha.incident_management.service;

import com.nishtha.incident_management.dto.IncidentCommentRequest;
import com.nishtha.incident_management.dto.IncidentCommentResponse;
import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.entity.IncidentComment;
import com.nishtha.incident_management.entity.User;
import com.nishtha.incident_management.exception.ResourceNotFoundException;
import com.nishtha.incident_management.repository.IncidentCommentRepository;
import com.nishtha.incident_management.repository.IncidentRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IncidentCommentService {

    private final IncidentCommentRepository commentRepository;
    private final IncidentRepository incidentRepository;

    public IncidentCommentService(
            IncidentCommentRepository commentRepository,
            IncidentRepository incidentRepository) {

        this.commentRepository = commentRepository;
        this.incidentRepository = incidentRepository;
    }

    @Transactional
    public IncidentCommentResponse addComment(
            Long incidentId,
            IncidentCommentRequest request) {

        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Incident not found with id: " + incidentId
                ));

        User currentUser = getCurrentUser();

        IncidentComment comment = new IncidentComment();
        comment.setIncident(incident);
        comment.setUser(currentUser);
        comment.setContent(request.content().trim());

        return mapToResponse(commentRepository.save(comment));
    }

    @Transactional(readOnly = true)
    public List<IncidentCommentResponse> getComments(Long incidentId) {

        if (!incidentRepository.existsById(incidentId)) {
            throw new ResourceNotFoundException(
                    "Incident not found with id: " + incidentId
            );
        }

        return commentRepository
                .findByIncident_IdOrderByCreatedAtAsc(incidentId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public IncidentCommentResponse updateComment(
            Long commentId,
            IncidentCommentRequest request) {

        IncidentComment comment = findComment(commentId);

        validateOwnership(comment);

        comment.setContent(request.content().trim());

        return mapToResponse(commentRepository.save(comment));
    }

    @Transactional
    public void deleteComment(Long commentId) {

        IncidentComment comment = findComment(commentId);

        validateOwnership(comment);

        commentRepository.delete(comment);
    }

    private IncidentComment findComment(Long commentId) {

        return commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Comment not found with id: " + commentId
                ));
    }

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        return (User) authentication.getPrincipal();
    }

    private void validateOwnership(IncidentComment comment) {

        User currentUser = getCurrentUser();

        boolean isOwner = comment.getUser().getId()
                .equals(currentUser.getId());

        boolean isAdmin = currentUser.getRole().name().equals("ADMIN");

        if (!isOwner && !isAdmin) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You are not allowed to modify this comment"
            );
        }
    }

    private IncidentCommentResponse mapToResponse(
            IncidentComment comment) {

        return new IncidentCommentResponse(
                comment.getId(),
                comment.getIncident().getId(),
                comment.getUser().getId(),
                comment.getUser().getName(),
                comment.getContent(),
                comment.getCreatedAt(),
                comment.getUpdatedAt()
        );
    }
}
