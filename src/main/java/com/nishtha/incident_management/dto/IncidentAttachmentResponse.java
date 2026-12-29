
package com.nishtha.incident_management.dto;

import com.nishtha.incident_management.entity.IncidentAttachment;

import java.time.LocalDateTime;

public record IncidentAttachmentResponse(
        Long id,
        Long incidentId,
        Long uploadedBy,
        String fileName,
        String fileType,
        Long fileSize,
        LocalDateTime uploadedAt
) {

    public static IncidentAttachmentResponse from(
            IncidentAttachment attachment) {

        return new IncidentAttachmentResponse(
                attachment.getId(),
                attachment.getIncident().getId(),
                attachment.getUploadedBy().getId(),
                attachment.getFileName(),
                attachment.getFileType(),
                attachment.getFileSize(),
                attachment.getUploadedAt()
        );
    }
}
