
package com.nishtha.incident_management.service;

import com.nishtha.incident_management.dto.IncidentNotificationResponse;
import com.nishtha.incident_management.entity.IncidentNotification;
import com.nishtha.incident_management.entity.User;
import com.nishtha.incident_management.exception.ResourceNotFoundException;
import com.nishtha.incident_management.repository.IncidentNotificationRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IncidentNotificationService {

    private final IncidentNotificationRepository notificationRepository;

    public IncidentNotificationService(
            IncidentNotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void createNotification(
            User user,
            com.nishtha.incident_management.entity.Incident incident,
            String type,
            String message) {

        if (user == null || incident == null) {
            return;
        }

        IncidentNotification notification = new IncidentNotification();
        notification.setUser(user);
        notification.setIncident(incident);
        notification.setType(type);
        notification.setMessage(message);

        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public List<IncidentNotificationResponse> getMyNotifications() {

        User currentUser = getCurrentUser();

        return notificationRepository
                .findByUser_IdOrderByCreatedAtDesc(currentUser.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<IncidentNotificationResponse> getMyUnreadNotifications() {

        User currentUser = getCurrentUser();

        return notificationRepository
                .findByUser_IdAndIsReadFalseOrderByCreatedAtDesc(
                        currentUser.getId()
                )
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount() {

        User currentUser = getCurrentUser();

        return notificationRepository.countByUser_IdAndIsReadFalse(
                currentUser.getId()
        );
    }

    @Transactional
    public void markAsRead(Long notificationId) {

        User currentUser = getCurrentUser();

        IncidentNotification notification = notificationRepository
                .findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Notification not found with id: " + notificationId
                ));

        if (!notification.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException(
                    "You are not allowed to access this notification"
            );
        }

        notification.setRead(true);
        notificationRepository.save(notification);
    }

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        return (User) authentication.getPrincipal();
    }

    private IncidentNotificationResponse mapToResponse(
            IncidentNotification notification) {

        return new IncidentNotificationResponse(
                notification.getId(),
                notification.getIncident().getId(),
                notification.getType(),
                notification.getMessage(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}
