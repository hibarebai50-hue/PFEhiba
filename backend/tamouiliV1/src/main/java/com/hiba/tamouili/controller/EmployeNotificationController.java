package com.hiba.tamouili.controller;

import com.hiba.tamouili.entity.Notification;
import com.hiba.tamouili.security.UserPrincipal;
import com.hiba.tamouili.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/employe/notifications")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class EmployeNotificationController {

    private final NotificationService notificationService;

    /**
     * GET /api/employe/notifications
     * Get notifications for the authenticated employee (extracted from JWT)
     */
    @GetMapping
    public ResponseEntity<List<Notification>> getMyNotifications(Authentication authentication) {
        Long employeId = ((UserPrincipal) authentication.getPrincipal()).getId();
        List<Notification> notifications = notificationService.getNotificationsByEmployeId(employeId);
        return ResponseEntity.ok(notifications);
    }

    /**
     * GET /api/employe/notifications/unread-count
     */
    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(Authentication authentication) {
        Long employeId = ((UserPrincipal) authentication.getPrincipal()).getId();
        Long count = notificationService.countUnreadNotificationsForEmploye(employeId);
        return ResponseEntity.ok(Map.of("count", count));
    }

    /**
     * PUT /api/employe/notifications/{id}/read
     */
    @PutMapping("/{id}/read")
    public ResponseEntity<Map<String, Object>> markAsRead(@PathVariable Long id) {
        try {
            notificationService.marquerCommeLue(id);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Notification marquee comme lue");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    /**
     * PUT /api/employe/notifications/read-all
     */
    @PutMapping("/read-all")
    public ResponseEntity<Map<String, Object>> markAllAsRead(Authentication authentication) {
        try {
            Long employeId = ((UserPrincipal) authentication.getPrincipal()).getId();
            notificationService.markAllAsReadForEmploye(employeId);
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Toutes les notifications marquees comme lues");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("success", false, "message", e.getMessage()));
        }
    }
}
