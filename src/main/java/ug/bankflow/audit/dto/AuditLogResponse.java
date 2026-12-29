package ug.bankflow.audit.dto;

import java.time.Instant;

public record AuditLogResponse(
        Long id,
        Long actorUserId,
        String action,
        String entityType,
        String entityId,
        String description,
        String outcome,
        String ipAddress,
        String userAgent,
        Instant createdAt
) {
}
