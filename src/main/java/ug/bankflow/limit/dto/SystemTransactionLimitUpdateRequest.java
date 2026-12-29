package ug.bankflow.limit.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public record SystemTransactionLimitUpdateRequest(

        @NotNull(message = "Maximum deposit per transaction is required.")
        @DecimalMin(value = "0.01", message = "Maximum deposit must be greater than zero.")
        @Digits(integer = 17, fraction = 2, message = "Maximum deposit must have no more than 17 integer digits and 2 decimal places.")
        BigDecimal maxDepositPerTransaction,

        @NotNull(message = "Maximum withdrawal per transaction is required.")
        @DecimalMin(value = "0.01", message = "Maximum withdrawal must be greater than zero.")
        @Digits(integer = 17, fraction = 2, message = "Maximum withdrawal must have no more than 17 integer digits and 2 decimal places.")
        BigDecimal maxWithdrawalPerTransaction,

        @NotNull(message = "Maximum transfer per transaction is required.")
        @DecimalMin(value = "0.01", message = "Maximum transfer must be greater than zero.")
        @Digits(integer = 17, fraction = 2, message = "Maximum transfer must have no more than 17 integer digits and 2 decimal places.")
        BigDecimal maxTransferPerTransaction,

        @NotNull(message = "Daily withdrawal limit is required.")
        @DecimalMin(value = "0.01", message = "Daily withdrawal limit must be greater than zero.")
        @Digits(integer = 17, fraction = 2, message = "Daily withdrawal limit must have no more than 17 integer digits and 2 decimal places.")
        BigDecimal dailyWithdrawalLimit,

        @NotNull(message = "Daily transfer limit is required.")
        @DecimalMin(value = "0.01", message = "Daily transfer limit must be greater than zero.")
        @Digits(integer = 17, fraction = 2, message = "Daily transfer limit must have no more than 17 integer digits and 2 decimal places.")
        BigDecimal dailyTransferLimit

) {
}
