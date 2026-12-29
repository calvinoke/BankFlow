package ug.bankflow.limit.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record SystemTransactionLimitResponse(
        Short limitId,
        BigDecimal maxDepositPerTransaction,
        BigDecimal maxWithdrawalPerTransaction,
        BigDecimal maxTransferPerTransaction,
        BigDecimal dailyWithdrawalLimit,
        BigDecimal dailyTransferLimit,
        Instant createdAt,
        Instant updatedAt
) {
}
