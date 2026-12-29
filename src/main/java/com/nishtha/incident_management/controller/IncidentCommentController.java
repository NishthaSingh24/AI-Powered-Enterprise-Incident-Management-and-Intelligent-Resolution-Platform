
package com.nishtha.incident_management.controller;

import com.nishtha.incident_management.dto.IncidentCommentRequest;
import com.nishtha.incident_management.dto.IncidentCommentResponse;
import com.nishtha.incident_management.service.IncidentCommentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/incidents/{incidentId}/comments")
public class IncidentCommentController {

    private final IncidentCommentService commentService;

    public IncidentCommentController(
            IncidentCommentService commentService) {
        this.commentService = commentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IncidentCommentResponse addComment(
            @PathVariable Long incidentId,
            @Valid @RequestBody IncidentCommentRequest request) {

        return commentService.addComment(incidentId, request);
    }

    @GetMapping
    public List<IncidentCommentResponse> getComments(
            @PathVariable Long incidentId) {

        return commentService.getComments(incidentId);
    }

    @PutMapping("/{commentId}")
    public IncidentCommentResponse updateComment(
            @PathVariable Long incidentId,
            @PathVariable Long commentId,
            @Valid @RequestBody IncidentCommentRequest request) {

        return commentService.updateComment(commentId, request);
    }

    @DeleteMapping("/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(
            @PathVariable Long incidentId,
            @PathVariable Long commentId) {

        commentService.deleteComment(commentId);
    }
}
