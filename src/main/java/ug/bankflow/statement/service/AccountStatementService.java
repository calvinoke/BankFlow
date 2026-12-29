package ug.bankflow.statement.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ug.bankflow.account.entity.BankAccount;
import ug.bankflow.account.repository.BankAccountRepository;
import ug.bankflow.auth.repository.UserRepository;
import ug.bankflow.auth.user.User;
import ug.bankflow.statement.dto.AccountStatementResponse;
import ug.bankflow.statement.dto.AccountStatementTransactionResponse;
import ug.bankflow.transaction.entity.BankTransaction;
import ug.bankflow.transaction.repository.BankTransactionRepository;

@Service
public class AccountStatementService {

    private static final ZoneId STATEMENT_ZONE =
            ZoneId.of("Africa/Kampala");

    private static final BigDecimal ZERO =
            new BigDecimal("0.00");

    private final BankAccountRepository accountRepository;
    private final BankTransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public AccountStatementService(
            BankAccountRepository accountRepository,
            BankTransactionRepository transactionRepository,
            UserRepository userRepository) {

        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    // ==================== GENERATE ACCOUNT STATEMENT ====================

    @Transactional(readOnly = true)
    public AccountStatementResponse generateStatement(
            String email,
            Long accountId,
            LocalDate startDate,
            LocalDate endDate) {

        // Verify the authenticated user.
        User user = getActiveUser(email);

        // Validate the requested statement dates.
        validateDateRange(startDate, endDate);

        // Verify that the account belongs to the authenticated user.
        BankAccount account = accountRepository
                .findByIdAndUser_Id(accountId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found"));

        // Convert the selected dates into Kampala timezone boundaries.
        Instant startInstant = startDate
                .atStartOfDay(STATEMENT_ZONE)
                .toInstant();

        Instant endExclusive = endDate
                .plusDays(1)
                .atStartOfDay(STATEMENT_ZONE)
                .toInstant();

        // Retrieve transactions from the statement start date onward.
        List<BankTransaction> transactions =
                transactionRepository.findAllForAccountStatement(
                        account.getId(),
                        startInstant
                );

        // Calculate all net movements since the statement start date.
        // This allows us to reconstruct the opening balance from the
        // account's current balance.
        BigDecimal totalMovementSinceStart = ZERO;

        for (BankTransaction transaction : transactions) {

            totalMovementSinceStart = totalMovementSinceStart.add(
                    getNetMovement(transaction, account.getId())
            );
        }

        BigDecimal openingBalance = account.getBalance()
                .subtract(totalMovementSinceStart);

        BigDecimal runningBalance = openingBalance;

        BigDecimal totalCredits = ZERO;
        BigDecimal totalDebits = ZERO;

        List<AccountStatementTransactionResponse> statementTransactions =
                new ArrayList<>();

        // Process transactions within the requested statement period.
        for (BankTransaction transaction : transactions) {

            // The upper date boundary is exclusive.
            if (!transaction.getCreatedAt().isBefore(endExclusive)) {
                continue;
            }

            BigDecimal debit = ZERO;
            BigDecimal credit = ZERO;

            boolean isSourceAccount =
                    transaction.getSourceAccount() != null
                    && transaction.getSourceAccount()
                            .getId().equals(account.getId());

            boolean isDestinationAccount =
                    transaction.getDestinationAccount() != null
                    && transaction.getDestinationAccount()
                            .getId().equals(account.getId());

            // Money leaving this account.
            if (isSourceAccount) {

                debit = transaction.getAmount();
                totalDebits = totalDebits.add(debit);

            }

            // Money entering this account.
            else if (isDestinationAccount) {

                credit = transaction.getAmount();
                totalCredits = totalCredits.add(credit);
            }

            // Update the running balance.
            runningBalance = runningBalance
                    .add(credit)
                    .subtract(debit);

            statementTransactions.add(
                    new AccountStatementTransactionResponse(
                            transaction.getReference(),
                            transaction.getTransactionType(),
                            transaction.getCreatedAt(),
                            transaction.getDescription(),
                            debit,
                            credit,
                            runningBalance
                    )
            );
        }

        BigDecimal closingBalance = runningBalance;

        // Return the completed statement.
        return new AccountStatementResponse(
                account.getAccountNumber(),
                account.getAccountType().name(),
                account.getStatus().name(),
                account.getCurrency(),
                user.getFullName(),
                startDate,
                endDate,
                openingBalance,
                totalCredits,
                totalDebits,
                closingBalance,
                statementTransactions
        );
    }

    // ==================== USER VALIDATION ====================

    private User getActiveUser(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));

        if (!user.isEnabled() || user.isDeleted()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your account is not active");
        }

        return user;
    }

    // ==================== DATE VALIDATION ====================

    private void validateDateRange(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate == null || endDate == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Statement start date and end date are required");
        }

        if (startDate.isAfter(endDate)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Statement start date cannot be after end date");
        }

        if (endDate.isAfter(LocalDate.now(STATEMENT_ZONE))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Statement end date cannot be in the future");
        }
    }

    // ==================== CALCULATE NET ACCOUNT MOVEMENT ====================

    private BigDecimal getNetMovement(
            BankTransaction transaction,
            Long accountId) {

        BigDecimal amount = transaction.getAmount();

        // A withdrawal or outgoing transfer decreases the balance.
        if (transaction.getSourceAccount() != null
                && transaction.getSourceAccount()
                        .getId().equals(accountId)) {

            return amount.negate();
        }

        // A deposit or incoming transfer increases the balance.
        if (transaction.getDestinationAccount() != null
                && transaction.getDestinationAccount()
                        .getId().equals(accountId)) {

            return amount;
        }

        return ZERO;
    }
}
