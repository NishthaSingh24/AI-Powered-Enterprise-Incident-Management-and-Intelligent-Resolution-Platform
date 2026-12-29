
package com.nishtha.incident_management.repository;

import com.nishtha.incident_management.entity.IncidentAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IncidentAttachmentRepository
        extends JpaRepository<IncidentAttachment, Long> {

    List<IncidentAttachment> findByIncident_IdOrderByUploadedAtDesc(
            Long incidentId
    );

    Optional<IncidentAttachment> findByIdAndIncident_Id(
            Long id,
            Long incidentId
    );

    void deleteByIncident_Id(Long incidentId);
}
