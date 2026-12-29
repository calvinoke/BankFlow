package ug.bankflow.limit.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.servlet.http.HttpServletRequest;
import ug.bankflow.audit.service.AuditLogService;
import ug.bankflow.limit.dto.SystemTransactionLimitResponse;
import ug.bankflow.limit.dto.SystemTransactionLimitUpdateRequest;
import ug.bankflow.limit.entity.SystemTransactionLimit;
import ug.bankflow.limit.repository.SystemTransactionLimitRepository;

@Service
public class AdminSystemTransactionLimitService {

    private static final Logger log =
            LoggerFactory.getLogger(AdminSystemTransactionLimitService.class);

    private final SystemTransactionLimitRepository limitRepository;
    private final AuditLogService auditLogService;

    public AdminSystemTransactionLimitService(
            SystemTransactionLimitRepository limitRepository,
            AuditLogService auditLogService
    ) {
        this.limitRepository = limitRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public SystemTransactionLimitResponse getLimits() {

        SystemTransactionLimit limits = limitRepository.findById((short) 1)
                .orElseThrow(() -> new IllegalStateException(
                        "System transaction limits are not configured."
                ));

        return toResponse(limits);
    }

    @Transactional
    public SystemTransactionLimitResponse updateLimits(
            SystemTransactionLimitUpdateRequest request,
            Long actorUserId,
            HttpServletRequest httpRequest
    ) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Transaction limit update request is required."
            );
        }

        validateLimitRelationships(request);

        SystemTransactionLimit limits =
                limitRepository.findByLimitIdForUpdate((short) 1)
                        .orElseThrow(() -> new IllegalStateException(
                                "System transaction limits are not configured."
                        ));

        limits.setMaxDepositPerTransaction(
                request.maxDepositPerTransaction()
        );

        limits.setMaxWithdrawalPerTransaction(
                request.maxWithdrawalPerTransaction()
        );

        limits.setMaxTransferPerTransaction(
                request.maxTransferPerTransaction()
        );

        limits.setDailyWithdrawalLimit(
                request.dailyWithdrawalLimit()
        );

        limits.setDailyTransferLimit(
                request.dailyTransferLimit()
        );

        SystemTransactionLimit savedLimits =
                limitRepository.save(limits);

        auditLogService.record(
                actorUserId,
                "UPDATE_TRANSACTION_LIMITS",
                "SYSTEM_TRANSACTION_LIMIT",
                String.valueOf(savedLimits.getLimitId()),
                "Administrator updated system transaction limits.",
                "SUCCESS",
                httpRequest
        );

        log.info(
                "System transaction limits updated successfully by administrator. Limit configuration ID: {}",
                savedLimits.getLimitId()
        );

        return toResponse(savedLimits);
    }

    private void validateLimitRelationships(
            SystemTransactionLimitUpdateRequest request
    ) {

        if (request.dailyWithdrawalLimit().compareTo(
                request.maxWithdrawalPerTransaction()) < 0) {

            throw new IllegalArgumentException(
                    "Daily withdrawal limit cannot be lower than the maximum withdrawal per transaction."
            );
        }

        if (request.dailyTransferLimit().compareTo(
                request.maxTransferPerTransaction()) < 0) {

            throw new IllegalArgumentException(
                    "Daily transfer limit cannot be lower than the maximum transfer per transaction."
            );
        }
    }

    private SystemTransactionLimitResponse toResponse(
            SystemTransactionLimit limits
    ) {

        return new SystemTransactionLimitResponse(
                limits.getLimitId(),
                limits.getMaxDepositPerTransaction(),
                limits.getMaxWithdrawalPerTransaction(),
                limits.getMaxTransferPerTransaction(),
                limits.getDailyWithdrawalLimit(),
                limits.getDailyTransferLimit(),
                limits.getCreatedAt(),
                limits.getUpdatedAt()
        );
    }
}
