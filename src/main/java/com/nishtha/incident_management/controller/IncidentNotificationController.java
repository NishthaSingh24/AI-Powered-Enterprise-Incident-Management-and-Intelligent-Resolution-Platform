
package com.nishtha.incident_management.controller;

import com.nishtha.incident_management.dto.IncidentNotificationResponse;
import com.nishtha.incident_management.service.IncidentNotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class IncidentNotificationController {

    private final IncidentNotificationService notificationService;

    public IncidentNotificationController(
            IncidentNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<IncidentNotificationResponse> getMyNotifications() {
        return notificationService.getMyNotifications();
    }

    @GetMapping("/unread")
    public List<IncidentNotificationResponse> getMyUnreadNotifications() {
        return notificationService.getMyUnreadNotifications();
    }

    @GetMapping("/unread/count")
    public long getUnreadCount() {
        return notificationService.getUnreadCount();
    }

    @PatchMapping("/{notificationId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAsRead(@PathVariable Long notificationId) {
        notificationService.markAsRead(notificationId);
    }
}
