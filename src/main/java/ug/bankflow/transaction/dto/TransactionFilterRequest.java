package ug.bankflow.transaction.dto;

import java.time.Instant;
import org.springframework.format.annotation.DateTimeFormat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import ug.bankflow.transaction.entity.TransactionType;

public record TransactionFilterRequest(

    TransactionType transactionType,

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    Instant fromDate,

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    Instant toDate,

    Long accountId,

    @Min(value = 0, message = "Page cannot be negative")
    Integer page,

    @Min(value = 1, message = "Page size must be at least 1")
    @Max(value = 100, message = "Page size cannot exceed 100")
    Integer size

) {}