package ug.bankflow.transaction.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ug.bankflow.transaction.dto.DepositRequest;
import ug.bankflow.transaction.dto.TransactionFilterRequest;
import ug.bankflow.transaction.dto.TransactionPageResponse;
import ug.bankflow.transaction.dto.TransactionResponse;
import ug.bankflow.transaction.dto.TransferRequest;
import ug.bankflow.transaction.dto.WithdrawalRequest;
import ug.bankflow.transaction.service.BankTransactionService;

@RestController
@RequestMapping("/api/v1/transactions")
public class BankTransactionController {

    private final BankTransactionService transactionService;

    public BankTransactionController(
            BankTransactionService transactionService) {

        this.transactionService = transactionService;
    }

    // ==================== DEPOSITS ====================

    @PostMapping("/deposit")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse deposit(
            @Valid @RequestBody DepositRequest request,
            Authentication authentication) {

        return transactionService.deposit(
                authentication.getName(),
                request
        );
    }

    // ==================== WITHDRAWALS ====================

    @PostMapping("/withdraw")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse withdraw(
            @Valid @RequestBody WithdrawalRequest request,
            Authentication authentication) {

        return transactionService.withdraw(
                authentication.getName(),
                request
        );
    }

    // ==================== TRANSFERS ====================

    @PostMapping("/transfer")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse transfer(
            @Valid @RequestBody TransferRequest request,
            Authentication authentication) {

        return transactionService.transfer(
                authentication.getName(),
                request
        );
    }

    // ==================== TRANSACTION HISTORY ====================

    @GetMapping
    public List<TransactionResponse> getMyTransactions(
            Authentication authentication) {

        return transactionService.getMyTransactions(
                authentication.getName()
        );
    }

    // ==================== ACCOUNT TRANSACTION HISTORY ====================

    @GetMapping("/{accountId}")
    public List<TransactionResponse> getAccountTransactions(
            @PathVariable Long accountId,
            Authentication authentication) {

        return transactionService.getAccountTransactions(
                authentication.getName(),
                accountId
        );
    }

    // ==================== SEARCH AND FILTER ====================

    @GetMapping("/search")
    public TransactionPageResponse searchTransactions(
            @Valid @ModelAttribute TransactionFilterRequest filters,
            Authentication authentication) {

        return transactionService.searchTransactions(
                authentication.getName(),
                filters
        );
    }

    // ==================== TRANSACTION DETAILS ====================

    @GetMapping("/details/{transactionId}")
    public TransactionResponse getTransactionById(
            @PathVariable Long transactionId,
            Authentication authentication) {

        return transactionService.getTransactionById(
                authentication.getName(),
                transactionId
        );
    }
}
