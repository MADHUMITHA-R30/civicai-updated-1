package com.civicai.controller;

import com.civicai.config.UserDetailsImpl;
import com.civicai.entity.Notification;
import com.civicai.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    @Autowired private NotificationRepository notificationRepository;

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> list(@AuthenticationPrincipal UserDetailsImpl principal) {
        Long userId = principal.getUser().getId();
        List<Map<String, Object>> result = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(this::toMap).toList();
        return ResponseEntity.ok(result);
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<Map<String, String>> markRead(@AuthenticationPrincipal UserDetailsImpl principal, @PathVariable Long id) {
        Notification notification = notificationRepository.findByIdAndUserId(id, principal.getUser().getId())
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND));
        notification.setReadStatus(true);
        notificationRepository.save(notification);
        return ResponseEntity.ok(Map.of("message", "Notification marked as read."));
    }

    @PutMapping("/read-all")
    public ResponseEntity<Map<String, String>> markAllRead(@AuthenticationPrincipal UserDetailsImpl principal) {
        List<Notification> notifications = notificationRepository.findByUserIdAndReadStatusFalseOrderByCreatedAtDesc(principal.getUser().getId());
        notifications.forEach(item -> item.setReadStatus(true));
        notificationRepository.saveAll(notifications);
        return ResponseEntity.ok(Map.of("message", "All notifications marked as read."));
    }

    private Map<String, Object> toMap(Notification notification) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", notification.getId());
        row.put("title", notification.getTitle());
        row.put("message", notification.getMessage());
        row.put("readStatus", notification.getReadStatus());
        row.put("createdAt", notification.getCreatedAt());
        row.put("complaintId", notification.getComplaint() == null ? null : notification.getComplaint().getId());
        row.put("complaintNumber", notification.getComplaint() == null ? null : notification.getComplaint().getComplaintNumber());
        return row;
    }
}
