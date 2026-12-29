package ug.bankflow.transaction.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record TransferRequest(

    @NotNull(message = "Source account ID is required")
    @Positive(message = "Source account ID must be positive")
    Long sourceAccountId,

    @Size(
        max = 20,
        message = "Destination account number cannot exceed 20 characters"
    )
    String destinationAccountNumber,

    @Positive(message = "Beneficiary ID must be positive")
    Long beneficiaryId,

    @NotNull(message = "Amount is required")
    @DecimalMin(
        value = "0.01",
        message = "Amount must be greater than zero"
    )
    @Digits(
        integer = 17,
        fraction = 2,
        message = "Amount must have at most 2 decimal places"
    )
    BigDecimal amount,

    @Size(
        max = 255,
        message = "Description cannot exceed 255 characters"
    )
    String description

) {
}
