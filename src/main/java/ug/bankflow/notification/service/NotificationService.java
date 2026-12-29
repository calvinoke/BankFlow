package ug.bankflow.notification.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ug.bankflow.auth.repository.UserRepository;
import ug.bankflow.auth.user.User;
import ug.bankflow.notification.dto.NotificationResponse;
import ug.bankflow.notification.dto.UnreadNotificationCountResponse;
import ug.bankflow.notification.entity.Notification;
import ug.bankflow.notification.entity.NotificationType;
import ug.bankflow.notification.repository.NotificationRepository;

@Service
@Transactional
public class NotificationService {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository) {

        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    // Create a notification for a user.
    public NotificationResponse createNotification(
            Long userId,
            String title,
            String message,
            NotificationType notificationType) {

        log.info("Creating {} notification for user ID: {}",
                notificationType, userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> {
                    log.warn("Notification creation failed. User ID {} not found",
                            userId);

                    return new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "User not found");
                });

        if (!user.isEnabled() || user.getDeletedAt() != null) {
            log.warn("Notification creation rejected for unavailable user ID: {}",
                    userId);

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot create notification for an unavailable user");
        }

        Notification notification = new Notification();

        notification.setUser(user);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setNotificationType(notificationType);

        Notification savedNotification =
                notificationRepository.save(notification);

        log.info("Notification created successfully. Notification ID: {}, User ID: {}",
                savedNotification.getId(), userId);

        return mapToResponse(savedNotification);
    }

    // Retrieve all notifications belonging to the authenticated user.
    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(String email) {

        User user = getActiveUser(email);

        log.debug("Retrieving notifications for user ID: {}", user.getId());

        List<NotificationResponse> notifications =
                notificationRepository
                        .findAllByUser_IdOrderByCreatedAtDesc(user.getId())
                        .stream()
                        .map(this::mapToResponse)
                        .toList();

        log.info("Retrieved {} notifications for user ID: {}",
                notifications.size(), user.getId());

        return notifications;
    }

    // Retrieve unread notifications belonging to the authenticated user.
    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyUnreadNotifications(String email) {

        User user = getActiveUser(email);

        log.debug("Retrieving unread notifications for user ID: {}",
                user.getId());

        List<NotificationResponse> notifications =
                notificationRepository
                        .findAllByUser_IdAndIsReadFalseOrderByCreatedAtDesc(
                                user.getId())
                        .stream()
                        .map(this::mapToResponse)
                        .toList();

        log.info("Retrieved {} unread notifications for user ID: {}",
                notifications.size(), user.getId());

        return notifications;
    }

    // Get the unread notification count.
    @Transactional(readOnly = true)
    public UnreadNotificationCountResponse getUnreadNotificationCount(
            String email) {

        User user = getActiveUser(email);

        long unreadCount =
                notificationRepository.countByUser_IdAndIsReadFalse(
                        user.getId());

        log.debug("Unread notification count for user ID {}: {}",
                user.getId(), unreadCount);

        return new UnreadNotificationCountResponse(unreadCount);
    }

    // Mark one notification as read.
    public NotificationResponse markAsRead(
            String email,
            Long notificationId) {

        User user = getActiveUser(email);

        log.info("Marking notification ID {} as read for user ID: {}",
                notificationId, user.getId());

        Notification notification =
                notificationRepository.findByIdAndUser_Id(
                        notificationId,
                        user.getId())
                        .orElseThrow(() -> {
                            log.warn("Notification ID {} not found for user ID {}",
                                    notificationId, user.getId());

                            return new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Notification not found");
                        });

        notification.markAsRead();

        Notification updatedNotification =
                notificationRepository.save(notification);

        log.info("Notification ID {} marked as read successfully",
                notificationId);

        return mapToResponse(updatedNotification);
    }

    // Mark all unread notifications as read.
    public void markAllAsRead(String email) {

        User user = getActiveUser(email);

        log.info("Marking all notifications as read for user ID: {}",
                user.getId());

        List<Notification> notifications =
                notificationRepository
                        .findAllByUser_IdAndIsReadFalseOrderByCreatedAtDesc(
                                user.getId());

        notifications.forEach(Notification::markAsRead);

        notificationRepository.saveAll(notifications);

        log.info("Marked {} notifications as read for user ID: {}",
                notifications.size(), user.getId());
    }

    // Delete one notification belonging to the authenticated user.
    public void deleteNotification(
            String email,
            Long notificationId) {

        User user = getActiveUser(email);

        log.info("Deleting notification ID {} for user ID: {}",
                notificationId, user.getId());

        Notification notification =
                notificationRepository.findByIdAndUser_Id(
                        notificationId,
                        user.getId())
                        .orElseThrow(() -> {
                            log.warn("Notification ID {} not found for deletion by user ID {}",
                                    notificationId, user.getId());

                            return new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Notification not found");
                        });

        notificationRepository.delete(notification);

        log.info("Notification ID {} deleted successfully",
                notificationId);
    }

    // Delete all notifications belonging to the authenticated user.
    public void deleteAllNotifications(String email) {

        User user = getActiveUser(email);

        log.info("Deleting all notifications for user ID: {}",
                user.getId());

        notificationRepository.deleteAllByUser_Id(user.getId());

        log.info("All notifications deleted for user ID: {}",
                user.getId());
    }

    // Resolve the currently authenticated active user.
    private User getActiveUser(String email) {

        User user = userRepository
                .findByEmailIgnoreCaseAndDeletedAtIsNull(email)
                .orElseThrow(() -> {
                    log.warn("Notification operation rejected: active user not found");

                    return new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "User not found");
                });

        if (!user.isEnabled()) {
            log.warn("Notification operation rejected for disabled user ID: {}",
                    user.getId());

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "User account is disabled");
        }

        return user;
    }

    // Convert the entity into a response DTO.
    private NotificationResponse mapToResponse(Notification notification) {

        return new NotificationResponse(
                notification.getId(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getNotificationType(),
                notification.isRead(),
                notification.getCreatedAt(),
                notification.getReadAt());
    }
}
