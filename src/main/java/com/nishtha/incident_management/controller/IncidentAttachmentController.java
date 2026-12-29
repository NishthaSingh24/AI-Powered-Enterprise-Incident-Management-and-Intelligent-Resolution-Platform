
package com.nishtha.incident_management.controller;

import com.nishtha.incident_management.dto.IncidentAttachmentResponse;
import com.nishtha.incident_management.service.IncidentAttachmentService;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/incidents/{incidentId}/attachments")
public class IncidentAttachmentController {

    private final IncidentAttachmentService attachmentService;

    public IncidentAttachmentController(
            IncidentAttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<IncidentAttachmentResponse> uploadAttachment(
            @PathVariable Long incidentId,
            @RequestParam("file") MultipartFile file) {

        return ResponseEntity.ok(
                attachmentService.uploadAttachment(incidentId, file)
        );
    }

    @GetMapping
    public ResponseEntity<List<IncidentAttachmentResponse>> getAttachments(
            @PathVariable Long incidentId) {

        return ResponseEntity.ok(
                attachmentService.getAttachments(incidentId)
        );
    }

    @GetMapping("/{attachmentId}/download")
    public ResponseEntity<byte[]> downloadAttachment(
            @PathVariable Long incidentId,
            @PathVariable Long attachmentId) {

        byte[] file = attachmentService.downloadAttachment(
                incidentId, attachmentId
        );

        ContentDisposition contentDisposition =
                ContentDisposition.attachment()
                        .filename("attachment-" + attachmentId)
                        .build();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        contentDisposition.toString()
                )
                .body(file);
    }

    @DeleteMapping("/{attachmentId}")
    public ResponseEntity<Void> deleteAttachment(
            @PathVariable Long incidentId,
            @PathVariable Long attachmentId) {

        attachmentService.deleteAttachment(incidentId, attachmentId);

        return ResponseEntity.noContent().build();
    }
}
