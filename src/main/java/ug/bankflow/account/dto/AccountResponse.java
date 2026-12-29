package ug.bankflow.account.dto;

import java.math.BigDecimal;
import java.time.Instant;

import ug.bankflow.account.entity.AccountStatus;
import ug.bankflow.account.entity.AccountType;

public record AccountResponse(
    Long id,
    String accountNumber,
    AccountType accountType,
    String currency,
    BigDecimal balance,
    AccountStatus status,
    Instant createdAt
) {}