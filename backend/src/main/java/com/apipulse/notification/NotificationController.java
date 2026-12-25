package com.apipulse.notification;

import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private final UserNotificationRepository notifications;

    public NotificationController(UserNotificationRepository notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    Map<String, Object> list(Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        var items = notifications.findTop100ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::view)
                .toList();
        return Map.of(
                "items", items,
                "unreadCount", notifications.countByUserIdAndReadAtIsNull(userId));
    }

    @PatchMapping("/{id}/read")
    Map<String, Object> markRead(@PathVariable UUID id, Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        UserNotification notification = notifications.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        notification.markRead();
        return view(notifications.save(notification));
    }

    @PostMapping("/read-all")
    @Transactional
    Map<String, Object> markAllRead(Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        var items = notifications.findTop100ByUserIdOrderByCreatedAtDesc(userId);
        items.forEach(UserNotification::markRead);
        notifications.saveAll(items);
        return Map.of("updated", items.size());
    }

    private Map<String, Object> view(UserNotification item) {
        return Map.of(
                "id", item.getId(),
                "type", item.getType(),
                "title", item.getTitle(),
                "message", item.getMessage(),
                "read", item.getReadAt() != null,
                "readAt", item.getReadAt() == null ? "" : item.getReadAt(),
                "createdAt", item.getCreatedAt());
    }
}
