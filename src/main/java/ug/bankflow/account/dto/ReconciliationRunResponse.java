package ug.bankflow.account.dto;

import java.time.Instant;

import ug.bankflow.account.entity.ReconciliationStatus;

public record ReconciliationRunResponse(
        Long id,
        Instant startedAt,
        Instant completedAt,
        ReconciliationStatus status,
        int accountsChecked,
        int discrepanciesFound,
        String errorMessage
) {
}
