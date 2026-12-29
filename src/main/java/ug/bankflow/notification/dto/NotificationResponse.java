package ug.bankflow.notification.dto;

import java.time.Instant;
import ug.bankflow.notification.entity.NotificationType;
public record NotificationResponse(

    Long id,

    String title,

    String message,

    NotificationType notificationType,

    boolean isRead,

    Instant createdAt,

    Instant readAt

) {
}
