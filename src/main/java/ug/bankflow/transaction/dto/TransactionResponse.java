package ug.bankflow.transaction.dto;

import java.math.BigDecimal;
import java.time.Instant;

import ug.bankflow.transaction.entity.TransactionType;

public record TransactionResponse(

    Long id,
    String reference,
    TransactionType transactionType,
    String sourceAccountNumber,
    String destinationAccountNumber,
    BigDecimal amount,
    String currency,
    String description,
    Instant createdAt

) {}