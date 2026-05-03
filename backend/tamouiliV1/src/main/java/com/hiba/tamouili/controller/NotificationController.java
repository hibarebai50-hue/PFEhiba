package com.hiba.tamouili.controller;

import com.hiba.tamouili.entity.Notification;
import com.hiba.tamouili.security.UserPrincipal;
import com.hiba.tamouili.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller pour la gestion des notifications
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * GET /api/notifications/my-notifications
     * Récupérer toutes les notifications du client connecté
     */
    @GetMapping("/notifications/my-notifications")
    public ResponseEntity<List<Notification>> getMyNotifications(Authentication authentication) {
        try {
            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            
            List<Notification> notifications = notificationService.getNotificationsByClientId(userPrincipal.getId());
            
            return ResponseEntity.ok(notifications != null ? notifications : Collections.emptyList());
        } catch (Exception e) {
            System.err.println("Error fetching client notifications: " + e.getMessage());
            return ResponseEntity.ok(Collections.emptyList());
        }
    }

    /**
     * GET /api/notifications/unread
     * Récupérer les notifications non lues (client)
     */
    @GetMapping("/notifications/unread")
    public ResponseEntity<List<Notification>> getUnreadNotifications(Authentication authentication) {
        try {
            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            
            List<Notification> notifications = notificationService.getUnreadNotifications(userPrincipal.getId());
            
            return ResponseEntity.ok(notifications != null ? notifications : Collections.emptyList());
        } catch (Exception e) {
            System.err.println("Error fetching unread notifications: " + e.getMessage());
            return ResponseEntity.ok(Collections.emptyList());
        }
    }

    /**
     * PUT /api/notifications/{id}/mark-as-read
     * Marquer une notification comme lue
     */
    @PutMapping("/notifications/{id}/mark-as-read")
    public ResponseEntity<?> markAsRead(@PathVariable Long id) {
        try {
            notificationService.markAsRead(id);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Notification marquée comme lue"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * PUT /api/notifications/mark-all-as-read
     * Marquer toutes les notifications comme lues
     */
    @PutMapping("/notifications/mark-all-as-read")
    public ResponseEntity<?> markAllAsRead(Authentication authentication) {
        try {
            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            notificationService.markAllAsRead(userPrincipal.getId());
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Toutes les notifications ont été marquées comme lues"
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    /**
     * GET /api/notifications/count-unread
     * Compter le nombre de notifications non lues (client)
     */
    @GetMapping("/notifications/count-unread")
    public ResponseEntity<Map<String, Long>> countUnreadNotifications(Authentication authentication) {
        try {
            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            
            Long count = notificationService.countUnreadNotifications(userPrincipal.getId());
            
            Map<String, Long> response = new HashMap<>();
            response.put("count", count != null ? count : 0L);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            System.err.println("Error counting unread notifications: " + e.getMessage());
            
            Map<String, Long> response = new HashMap<>();
            response.put("count", 0L);
            return ResponseEntity.ok(response);
        }
    }
}
