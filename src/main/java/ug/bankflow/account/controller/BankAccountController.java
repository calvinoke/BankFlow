package ug.bankflow.account.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import ug.bankflow.account.dto.AccountOpenRequest;
import ug.bankflow.account.dto.AccountResponse;
import ug.bankflow.account.service.BankAccountService;

@RestController
@RequestMapping("/api/v1/accounts")
public class BankAccountController {

    private final BankAccountService accountService;

    public BankAccountController(BankAccountService accountService) {
        this.accountService = accountService;
    }

    // Open a new bank account.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse openAccount(
            @Valid @RequestBody AccountOpenRequest request,
            Authentication authentication) {

        return accountService.openAccount(
                authentication.getName(),
                request
        );
    }

    // Get all accounts belonging to the logged-in user.
    @GetMapping
    public List<AccountResponse> getMyAccounts(
            Authentication authentication) {

        return accountService.getMyAccounts(
                authentication.getName()
        );
    }

    // Get one account belonging to the logged-in user.
    @GetMapping("/{accountId}")
    public AccountResponse getMyAccount(
            @PathVariable Long accountId,
            Authentication authentication) {

        return accountService.getMyAccount(
                authentication.getName(),
                accountId
        );
    }
}