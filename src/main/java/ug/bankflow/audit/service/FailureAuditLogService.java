package ug.bankflow.audit.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ug.bankflow.auth.repository.UserRepository;

@Service
public class FailureAuditLogService {

    private static final Logger log =
            LoggerFactory.getLogger(FailureAuditLogService.class);

    private final AuditLogService auditLogService;
    private final UserRepository userRepository;

    public FailureAuditLogService(
            AuditLogService auditLogService,
            UserRepository userRepository) {

        this.auditLogService = auditLogService;
        this.userRepository = userRepository;
    }

    /**
     * Records failed banking operations independently
     * of the original banking transaction.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(
            Long actorUserId,
            String action,
            String description) {

        auditLogService.record(
                actorUserId,
                action,
                "BANKING_OPERATION",
                null,
                description,
                "FAILURE",
                null);

        log.warn(
                "Failed banking operation recorded. Action: {}, User ID: {}",
                action,
                actorUserId);
    }

    /**
     * Records failed API requests independently.
     * The authenticated user's ID is captured when available.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordApiFailure(
            String action,
            String description) {

        Long actorUserId = getAuthenticatedUserId();

        auditLogService.record(
                actorUserId,
                action,
                "API_REQUEST",
                null,
                description,
                "FAILURE",
                null);

        log.warn(
                "Failed API request recorded. Action: {}, User ID: {}",
                action,
                actorUserId);
    }

    /**
     * Resolves the current authenticated user's database ID.
     */
    private Long getAuthenticatedUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || "anonymousUser".equals(authentication.getName())) {

            return null;
        }

        return userRepository
                .findByEmailIgnoreCaseAndDeletedAtIsNull(
                        authentication.getName())
                .map(user -> user.getId())
                .orElse(null);
    }
}
