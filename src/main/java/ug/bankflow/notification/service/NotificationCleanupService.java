package ug.bankflow.notification.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ug.bankflow.notification.repository.NotificationRepository;

@Service
public class NotificationCleanupService {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationCleanupService.class);

    private static final int RETENTION_DAYS = 90;

    private final NotificationRepository notificationRepository;

    public NotificationCleanupService(
            NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    // Run every day at 02:30 AM East Africa Time.
    @Scheduled(cron = "0 30 2 * * *", zone = "Africa/Kampala")
    @Transactional
    public void cleanupOldNotifications() {

        Instant cutoffDate = Instant.now()
                .minus(RETENTION_DAYS, ChronoUnit.DAYS);

        int deletedCount =
                notificationRepository.deleteOldReadNotifications(cutoffDate);

        if (deletedCount > 0) {
            log.info(
                    "Notification cleanup completed. Deleted {} read notifications older than {} days.",
                    deletedCount,
                    RETENTION_DAYS
            );
        } else {
            log.info(
                    "Notification cleanup completed. No read notifications older than {} days found.",
                    RETENTION_DAYS
            );
        }
    }
}
