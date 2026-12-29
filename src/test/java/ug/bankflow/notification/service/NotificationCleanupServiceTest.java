package ug.bankflow.notification.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import ug.bankflow.auth.repository.UserRepository;
import ug.bankflow.auth.user.User;
import ug.bankflow.notification.entity.Notification;
import ug.bankflow.notification.entity.NotificationType;
import ug.bankflow.notification.repository.NotificationRepository;
//import ug.bankflow.notification.service.NotificationCleanupService;

@SpringBootTest
@Transactional
class NotificationCleanupServiceTest {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationCleanupService cleanupService;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldDeleteOldReadNotificationsAndPreserveOthers() {

        // Create an isolated test user.
        User user = new User();
        user.setFullName("Notification Cleanup Test User");
        user.setEmail(
                "notification-cleanup-" + UUID.randomUUID() + "@example.com"
        );
        user.setPasswordHash("test-password-hash");

        user = userRepository.saveAndFlush(user);

        Instant now = Instant.now();

        // Old read notification: must be deleted.
        Notification oldRead = createNotification(
                user,
                now.minusSeconds(100L * 24 * 60 * 60),
                true
        );

        // Old unread notification: must be preserved.
        Notification oldUnread = createNotification(
                user,
                now.minusSeconds(100L * 24 * 60 * 60),
                false
        );

        // Recent read notification: must be preserved.
        Notification recentRead = createNotification(
                user,
                now.minusSeconds(30L * 24 * 60 * 60),
                true
        );

        notificationRepository.saveAndFlush(oldRead);
        notificationRepository.saveAndFlush(oldUnread);
        notificationRepository.saveAndFlush(recentRead);

        Long oldReadId = oldRead.getId();
        Long oldUnreadId = oldUnread.getId();
        Long recentReadId = recentRead.getId();

        // Execute cleanup.
        cleanupService.cleanupOldNotifications();

        // Clear persistence context before checking database state.
        entityManager.flush();
        entityManager.clear();

        assertFalse(notificationRepository.existsById(oldReadId));

        assertTrue(notificationRepository.existsById(oldUnreadId));

        assertTrue(notificationRepository.existsById(recentReadId));
    }

    private Notification createNotification(
            User user,
            Instant createdAt,
            boolean read) {

        Notification notification = new Notification();

        notification.setUser(user);
        notification.setTitle("Cleanup Test Notification");
        notification.setMessage("Notification cleanup integration test.");
        notification.setNotificationType(NotificationType.SYSTEM);

        // Set the creation date for the test scenario.
        notification.setCreatedAt(createdAt);

        if (read) {
            notification.markAsRead();
        }

        return notification;
    }
}
