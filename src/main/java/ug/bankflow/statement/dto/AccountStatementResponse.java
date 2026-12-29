package ug.bankflow.statement.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AccountStatementResponse(

        String accountNumber,

        String accountType,

        String accountStatus,

        String currency,

        String accountHolder,

        LocalDate statementStartDate,

        LocalDate statementEndDate,

        BigDecimal openingBalance,

        BigDecimal totalCredits,

        BigDecimal totalDebits,

        BigDecimal closingBalance,

        List<AccountStatementTransactionResponse> transactions

) {
}
