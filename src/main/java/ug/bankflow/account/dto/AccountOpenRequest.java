package ug.bankflow.account.dto;

import jakarta.validation.constraints.NotNull;
import ug.bankflow.account.entity.AccountType;

public record AccountOpenRequest(

    @NotNull(message = "Account type is required")
    AccountType accountType

) {}