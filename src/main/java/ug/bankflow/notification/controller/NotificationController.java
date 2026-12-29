package ug.bankflow.notification.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ug.bankflow.notification.dto.NotificationResponse;
import ug.bankflow.notification.dto.UnreadNotificationCountResponse;
import ug.bankflow.notification.service.NotificationService;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationController.class);

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // Retrieve all notifications for the authenticated user.
    @GetMapping
    public ResponseEntity<List<NotificationResponse>> getMyNotifications(
            Authentication authentication) {

        log.debug("Request received to retrieve user notifications");

        List<NotificationResponse> notifications =
                notificationService.getMyNotifications(authentication.getName());

        return ResponseEntity.ok(notifications);
    }

    // Retrieve unread notifications for the authenticated user.
    @GetMapping("/unread")
    public ResponseEntity<List<NotificationResponse>> getMyUnreadNotifications(
            Authentication authentication) {

        log.debug("Request received to retrieve unread notifications");

        List<NotificationResponse> notifications =
                notificationService.getMyUnreadNotifications(
                        authentication.getName());

        return ResponseEntity.ok(notifications);
    }

    // Retrieve the number of unread notifications.
    @GetMapping("/unread/count")
    public ResponseEntity<UnreadNotificationCountResponse> getUnreadNotificationCount(
            Authentication authentication) {

        log.debug("Request received to retrieve unread notification count");

        UnreadNotificationCountResponse response =
                notificationService.getUnreadNotificationCount(
                        authentication.getName());

        return ResponseEntity.ok(response);
    }

    // Mark one notification as read.
    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<NotificationResponse> markAsRead(
            @PathVariable Long notificationId,
            Authentication authentication) {

        log.info("Request received to mark notification ID {} as read",
                notificationId);

        NotificationResponse response =
                notificationService.markAsRead(
                        authentication.getName(),
                        notificationId);

        return ResponseEntity.ok(response);
    }

    // Mark all notifications as read.
    @PatchMapping("/read-all")
    public ResponseEntity<Void> markAllAsRead(
            Authentication authentication) {

        log.info("Request received to mark all notifications as read");

        notificationService.markAllAsRead(authentication.getName());

        return ResponseEntity.noContent().build();
    }

    // Delete one notification.
    @DeleteMapping("/{notificationId}")
    public ResponseEntity<Void> deleteNotification(
            @PathVariable Long notificationId,
            Authentication authentication) {

        log.info("Request received to delete notification ID {}",
                notificationId);

        notificationService.deleteNotification(
                authentication.getName(),
                notificationId);

        return ResponseEntity.noContent().build();
    }

    // Delete all notifications.
    @DeleteMapping
    public ResponseEntity<Void> deleteAllNotifications(
            Authentication authentication) {

        log.info("Request received to delete all notifications");

        notificationService.deleteAllNotifications(
                authentication.getName());

        return ResponseEntity.noContent().build();
    }
}
