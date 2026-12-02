package com.civicpulse.notification;

import com.civicpulse.common.ApiException;
import com.civicpulse.security.CivicUserPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public void notify(Long userId, String title, String message, String category, String refType, Long refId) {
        if (userId == null) return;
        Notification n = new Notification();
        n.setUserId(userId);
        n.setTitle(title != null && title.length() > 175 ? title.substring(0, 175) : title);
        n.setMessage(message != null && message.length() > 580 ? message.substring(0, 580) : message);
        n.setCategory(category);
        n.setReferenceType(refType);
        n.setReferenceId(refId);
        notificationRepository.save(n);
    }

    public Map<String, Object> listForUser(CivicUserPrincipal user) {
        List<Notification> notifications = notificationRepository.findTop40ByUserIdOrderByCreatedAtDesc(user.getId());
        long unreadCount = notificationRepository.countByUserIdAndReadFalse(user.getId());
        return Map.of("notifications", notifications, "unreadCount", unreadCount);
    }

    @Transactional
    public void markRead(Long id, CivicUserPrincipal user) {
        Notification n = notificationRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found."));
        n.setRead(true);
        notificationRepository.save(n);
    }

    @Transactional
    public void markAllRead(CivicUserPrincipal user) {
        notificationRepository.markAllRead(user.getId());
    }
}
