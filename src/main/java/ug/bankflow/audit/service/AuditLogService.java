package ug.bankflow.audit.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import ug.bankflow.audit.dto.AuditLogResponse;
import ug.bankflow.audit.entity.AuditLog;
import ug.bankflow.audit.repository.AuditLogRepository;

@Service
public class AuditLogService {

    private static final Logger log =
            LoggerFactory.getLogger(AuditLogService.class);

    private static final int MAX_USER_AGENT_LENGTH = 500;

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(
            AuditLogRepository auditLogRepository
    ) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public AuditLogResponse record(
            Long actorUserId,
            String action,
            String entityType,
            String entityId,
            String description,
            String outcome,
            HttpServletRequest request
    ) {

        validateRequired(action, "Action");
        validateRequired(entityType, "Entity type");
        validateRequired(description, "Description");

        if (!"SUCCESS".equals(outcome)
                && !"FAILURE".equals(outcome)) {

            throw new IllegalArgumentException(
                    "Outcome must be SUCCESS or FAILURE."
            );
        }

        // Use the supplied request or retrieve the current HTTP request.
        HttpServletRequest currentRequest = request != null
                ? request
                : getCurrentRequest();

        AuditLog auditLog = new AuditLog();

        auditLog.setActorUserId(actorUserId);
        auditLog.setAction(action);
        auditLog.setEntityType(entityType);
        auditLog.setEntityId(entityId);
        auditLog.setDescription(description);
        auditLog.setOutcome(outcome);

        // Capture client request information when available.
        if (currentRequest != null) {

            String ipAddress = currentRequest.getRemoteAddr();

            String userAgent =
                    currentRequest.getHeader("User-Agent");

            auditLog.setIpAddress(
                    truncate(ipAddress, 45)
            );

            auditLog.setUserAgent(
                    truncate(userAgent, MAX_USER_AGENT_LENGTH)
            );
        }

        AuditLog savedLog =
                auditLogRepository.save(auditLog);

        log.info(
                "Audit record created. Action: {}, Entity type: {}, Outcome: {}, IP captured: {}, User agent captured: {}",
                savedLog.getAction(),
                savedLog.getEntityType(),
                savedLog.getOutcome(),
                savedLog.getIpAddress() != null,
                savedLog.getUserAgent() != null
        );

        return toResponse(savedLog);
    }

    /**
     * Retrieves the current HTTP request when available.
     */
    private HttpServletRequest getCurrentRequest() {

        RequestAttributes attributes =
                RequestContextHolder.getRequestAttributes();

        if (attributes instanceof ServletRequestAttributes servletAttributes) {
            return servletAttributes.getRequest();
        }

        return null;
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getAuditLogs(
            int page,
            int size
    ) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative."
            );
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100."
            );
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return auditLogRepository.findAll(pageable)
                .map(this::toResponse);
    }

    private AuditLogResponse toResponse(AuditLog auditLog) {

        return new AuditLogResponse(
                auditLog.getId(),
                auditLog.getActorUserId(),
                auditLog.getAction(),
                auditLog.getEntityType(),
                auditLog.getEntityId(),
                auditLog.getDescription(),
                auditLog.getOutcome(),
                auditLog.getIpAddress(),
                auditLog.getUserAgent(),
                auditLog.getCreatedAt()
        );
    }

    private void validateRequired(
            String value,
            String fieldName
    ) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required."
            );
        }
    }

    private String truncate(
            String value,
            int maxLength
    ) {

        if (value == null || value.length() <= maxLength) {
            return value;
        }

        return value.substring(0, maxLength);
    }
}
