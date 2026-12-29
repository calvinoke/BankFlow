package ug.bankflow.limit.service;

import java.math.BigDecimal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ug.bankflow.limit.entity.SystemTransactionLimit;
import ug.bankflow.limit.repository.SystemTransactionLimitRepository;

@Service
public class SystemTransactionLimitService {

    private static final Logger log =
            LoggerFactory.getLogger(SystemTransactionLimitService.class);

    private static final Short SYSTEM_LIMIT_ID = 1;

    private final SystemTransactionLimitRepository limitRepository;

    public SystemTransactionLimitService(
            SystemTransactionLimitRepository limitRepository) {
        this.limitRepository = limitRepository;
    }

    @Transactional(readOnly = true)
    public SystemTransactionLimit getSystemLimits() {

        SystemTransactionLimit limits = limitRepository
                .findById(SYSTEM_LIMIT_ID)
                .orElse(null);

        if (limits == null) {
            log.error("System transaction limits configuration is missing.");

            throw new IllegalStateException(
                    "System transaction limits are not configured.");
        }

        return limits;
    }

    /**
     * Retrieves and locks the single system-limits row.
     * Must be called inside a banking transaction.
     */
    @Transactional
    public SystemTransactionLimit getSystemLimitsForUpdate() {

        SystemTransactionLimit limits = limitRepository
                .findByLimitIdForUpdate(SYSTEM_LIMIT_ID)
                .orElse(null);

        if (limits == null) {
            log.error("System transaction limits configuration is missing.");

            throw new IllegalStateException(
                    "System transaction limits are not configured.");
        }

        return limits;
    }

    @Transactional(readOnly = true)
    public BigDecimal getMaxDepositPerTransaction() {
        return getSystemLimits().getMaxDepositPerTransaction();
    }

    @Transactional(readOnly = true)
    public BigDecimal getMaxWithdrawalPerTransaction() {
        return getSystemLimits().getMaxWithdrawalPerTransaction();
    }

    @Transactional(readOnly = true)
    public BigDecimal getMaxTransferPerTransaction() {
        return getSystemLimits().getMaxTransferPerTransaction();
    }

    @Transactional(readOnly = true)
    public BigDecimal getDailyWithdrawalLimit() {
        return getSystemLimits().getDailyWithdrawalLimit();
    }

    @Transactional(readOnly = true)
    public BigDecimal getDailyTransferLimit() {
        return getSystemLimits().getDailyTransferLimit();
    }
}
