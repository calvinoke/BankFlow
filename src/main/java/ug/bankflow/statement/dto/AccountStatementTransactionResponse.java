package ug.bankflow.statement.dto;

import java.math.BigDecimal;
import java.time.Instant;

import ug.bankflow.transaction.entity.TransactionType;

public record AccountStatementTransactionResponse(

        String reference,

        TransactionType transactionType,

        Instant transactionDate,

        String description,

        BigDecimal debit,

        BigDecimal credit,

        BigDecimal balanceAfter

) {
}
