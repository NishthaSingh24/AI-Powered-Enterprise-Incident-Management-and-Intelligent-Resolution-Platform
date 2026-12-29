
package com.nishtha.incident_management.service;

import com.nishtha.incident_management.dto.IncidentAttachmentResponse;
import com.nishtha.incident_management.entity.Incident;
import com.nishtha.incident_management.entity.IncidentAttachment;
import com.nishtha.incident_management.entity.User;
import com.nishtha.incident_management.exception.ResourceNotFoundException;
import com.nishtha.incident_management.repository.IncidentAttachmentRepository;
import com.nishtha.incident_management.repository.IncidentRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Service
public class IncidentAttachmentService {

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg",
            "text/plain"
    );

    private final IncidentAttachmentRepository attachmentRepository;
    private final IncidentRepository incidentRepository;
    private final AttachmentStorageService storageService;

    public IncidentAttachmentService(
            IncidentAttachmentRepository attachmentRepository,
            IncidentRepository incidentRepository,
            AttachmentStorageService storageService) {

        this.attachmentRepository = attachmentRepository;
        this.incidentRepository = incidentRepository;
        this.storageService = storageService;
    }

    @Transactional
    public IncidentAttachmentResponse uploadAttachment(
            Long incidentId,
            MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Please select a file."
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "File size must not exceed 10 MB."
            );
        }

        String contentType = file.getContentType();

        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only PDF, PNG, JPEG and TXT files are allowed."
            );
        }

        String originalFileName = file.getOriginalFilename();

        if (originalFileName == null || originalFileName.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid file name."
            );
        }

        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Incident not found with id: " + incidentId
                        ));

        User currentUser = getCurrentUser();

        String storedFileName;

        try {
            storedFileName = storageService.storeFile(
                    file.getBytes(),
                    originalFileName
            );
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not store the uploaded file."
            );
        }

        IncidentAttachment attachment = new IncidentAttachment();
        attachment.setIncident(incident);
        attachment.setUploadedBy(currentUser);
        attachment.setFileName(originalFileName);
        attachment.setStoredFileName(storedFileName);
        attachment.setFileType(contentType);
        attachment.setFileSize(file.getSize());

        try {
            return IncidentAttachmentResponse.from(
                    attachmentRepository.save(attachment)
            );
        } catch (RuntimeException exception) {
            try {
                storageService.deleteFile(storedFileName);
            } catch (IOException ignored) {
                // Database failure cleanup is best-effort.
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<IncidentAttachmentResponse> getAttachments(Long incidentId) {

        if (!incidentRepository.existsById(incidentId)) {
            throw new ResourceNotFoundException(
                    "Incident not found with id: " + incidentId
            );
        }

        return attachmentRepository
                .findByIncident_IdOrderByUploadedAtDesc(incidentId)
                .stream()
                .map(IncidentAttachmentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public byte[] downloadAttachment(
            Long incidentId,
            Long attachmentId) {

        IncidentAttachment attachment = findAttachment(
                incidentId, attachmentId
        );

        try {
            return storageService.loadFile(
                    attachment.getStoredFileName()
            );
        } catch (IOException exception) {
            throw new ResourceNotFoundException(
                    "Attachment file could not be found."
            );
        }
    }

    @Transactional
    public void deleteAttachment(
            Long incidentId,
            Long attachmentId) {

        IncidentAttachment attachment = findAttachment(
                incidentId, attachmentId
        );

        User currentUser = getCurrentUser();

        if (!attachment.getUploadedBy().getId().equals(currentUser.getId())
                && !currentUser.getRole().name().equals("ADMIN")) {
            throw new AccessDeniedException(
                    "You can only delete your own attachments."
            );
        }

        try {
            storageService.deleteFile(
                    attachment.getStoredFileName()
            );
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Could not delete the attachment file."
            );
        }

        attachmentRepository.delete(attachment);
    }

    @Transactional
    public void deleteAllAttachmentsForIncident(Long incidentId) {

        List<IncidentAttachment> attachments =
                attachmentRepository
                        .findByIncident_IdOrderByUploadedAtDesc(incidentId);

        for (IncidentAttachment attachment : attachments) {
            try {
                storageService.deleteFile(attachment.getStoredFileName());
            } catch (IOException exception) {
                throw new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Could not clean up incident attachments."
                );
            }
        }

        attachmentRepository.deleteAll(attachments);
    }

    private IncidentAttachment findAttachment(
            Long incidentId,
            Long attachmentId) {

        return attachmentRepository
                .findByIdAndIncident_Id(attachmentId, incidentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Attachment not found with id: " + attachmentId
                        ));
    }

    private User getCurrentUser() {

        return (User) SecurityContextHolder.getContext()
                .getAuthentication()
                .getPrincipal();
    }
}
