package ug.bankflow.account.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record ReconciliationFindingResponse(
        Long id,
        Long accountId,
        BigDecimal expectedBalance,
        BigDecimal actualBalance,
        BigDecimal difference,
        String currency,
        Instant detectedAt
) {
}
