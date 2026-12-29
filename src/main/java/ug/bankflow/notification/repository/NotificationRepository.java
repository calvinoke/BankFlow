package ug.bankflow.notification.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import ug.bankflow.notification.entity.Notification;

@Repository
public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    // Retrieve all notifications belonging to a user.
    List<Notification> findAllByUser_IdOrderByCreatedAtDesc(Long userId);

    // Retrieve unread notifications belonging to a user.
    List<Notification> findAllByUser_IdAndIsReadFalseOrderByCreatedAtDesc(
            Long userId
    );

    // Find a notification only if it belongs to the specified user.
    Optional<Notification> findByIdAndUser_Id(Long id, Long userId);

    // Count unread notifications for a user.
    long countByUser_IdAndIsReadFalse(Long userId);

    // Delete a specific notification belonging to a user.
    void deleteByIdAndUser_Id(Long id, Long userId);

    // Delete all notifications belonging to a user.
    void deleteAllByUser_Id(Long userId);

    // Delete old read notifications while preserving unread notifications.
    @Modifying
    @Query("""
            DELETE FROM Notification notification
            WHERE notification.isRead = true
              AND notification.createdAt < :cutoffDate
            """)
    int deleteOldReadNotifications(
            @Param("cutoffDate") Instant cutoffDate
    );
}
