package com.civicpulse.notification;

import com.civicpulse.security.CivicUserPrincipal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> list(@AuthenticationPrincipal CivicUserPrincipal user) {
        return ResponseEntity.ok(notificationService.listForUser(user));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<Map<String, String>> markRead(
            @PathVariable Long id,
            @AuthenticationPrincipal CivicUserPrincipal user
    ) {
        notificationService.markRead(id, user);
        return ResponseEntity.ok(Map.of("message", "Notification marked read."));
    }

    @PostMapping("/read-all")
    public ResponseEntity<Map<String, String>> markAllRead(@AuthenticationPrincipal CivicUserPrincipal user) {
        notificationService.markAllRead(user);
        return ResponseEntity.ok(Map.of("message", "All notifications marked read."));
    }
}
