package com.nishtha.incident_management.repository;

import com.nishtha.incident_management.entity.IncidentNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentNotificationRepository
        extends JpaRepository<IncidentNotification, Long> {

    List<IncidentNotification> findByUser_IdOrderByCreatedAtDesc(Long userId);

    List<IncidentNotification> findByUser_IdAndIsReadFalseOrderByCreatedAtDesc(
            Long userId
    );

    long countByUser_IdAndIsReadFalse(Long userId);
}