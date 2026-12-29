package ug.bankflow.account.service;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ug.bankflow.account.dto.AccountOpenRequest;
import ug.bankflow.account.dto.AccountResponse;
import ug.bankflow.account.entity.AccountStatus;
import ug.bankflow.account.entity.BankAccount;
import ug.bankflow.account.repository.BankAccountRepository;
import ug.bankflow.audit.service.AuditLogService;
import ug.bankflow.auth.repository.UserRepository;
import ug.bankflow.auth.user.User;
import ug.bankflow.notification.event.BankingEmailEvent;

@Service
public class BankAccountService {

    private static final Logger log =
            LoggerFactory.getLogger(BankAccountService.class);

    private final BankAccountRepository accountRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditLogService auditLogService;

    private final SecureRandom secureRandom = new SecureRandom();

    public BankAccountService(
            BankAccountRepository accountRepository,
            UserRepository userRepository,
            ApplicationEventPublisher eventPublisher,
            AuditLogService auditLogService) {

        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
        this.auditLogService = auditLogService;
    }

    // ==================== OPEN BANK ACCOUNT ====================

    @Transactional
    public AccountResponse openAccount(
            String email,
            AccountOpenRequest request) {

        User user = getActiveUser(email);

        log.info("Opening a bank account for user ID: {}", user.getId());

        BankAccount account = new BankAccount();

        account.setAccountNumber(generateAccountNumber());
        account.setUser(user);
        account.setAccountType(request.accountType());
        account.setCurrency("UGX");
        account.setBalance(BigDecimal.ZERO);
        account.setStatus(AccountStatus.ACTIVE);

        BankAccount savedAccount = accountRepository.save(account);

        // Record the account-opening activity.
        auditLogService.record(
                user.getId(),
                "ACCOUNT_OPENED",
                "BANK_ACCOUNT",
                String.valueOf(savedAccount.getId()),
                "A new " + savedAccount.getAccountType()
                        + " bank account was opened.",
                "SUCCESS",
                null
        );

        // Publish an account-opening email event.
        // The email listener processes it after the transaction commits.
        eventPublisher.publishEvent(
                new BankingEmailEvent(
                        user.getEmail(),
                        user.getFullName(),
                        "Your BankFlow account is ready",
                        "Account opened successfully",
                        "Your new BankFlow bank account has been opened successfully.",
                        null,
                        getAccountEnding(savedAccount),
                        null,
                        savedAccount.getCurrency()
                )
        );

        log.info(
                "Bank account opened successfully. Account ID: {}, User ID: {}",
                savedAccount.getId(),
                user.getId()
        );

        return toResponse(savedAccount);
    }

    // ==================== GET MY ACCOUNTS ====================

    @Transactional(readOnly = true)
    public List<AccountResponse> getMyAccounts(String email) {

        User user = getActiveUser(email);

        return accountRepository
                .findAllByUser_IdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ==================== GET ONE ACCOUNT ====================

    @Transactional(readOnly = true)
    public AccountResponse getMyAccount(
            String email,
            Long accountId) {

        User user = getActiveUser(email);

        BankAccount account = accountRepository
                .findByIdAndUser_Id(accountId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found"));

        return toResponse(account);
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

    // ==================== ACCOUNT NUMBER GENERATION ====================

    private String generateAccountNumber() {

        for (int attempt = 0; attempt < 10; attempt++) {

            long number = 100_000_000_000L
                    + secureRandom.nextLong(900_000_000_000L);

            String accountNumber = String.valueOf(number);

            if (!accountRepository.existsByAccountNumber(accountNumber)) {
                return accountNumber;
            }
        }

        throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Unable to generate a unique account number");
    }

    // ==================== ACCOUNT NUMBER MASKING ====================

    private String getAccountEnding(BankAccount account) {

        String accountNumber = account.getAccountNumber();

        if (accountNumber == null || accountNumber.isBlank()) {
            return "****";
        }

        int length = accountNumber.length();

        return length <= 4
                ? accountNumber
                : accountNumber.substring(length - 4);
    }

    // ==================== ENTITY TO RESPONSE ====================

    private AccountResponse toResponse(BankAccount account) {

        return new AccountResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getAccountType(),
                account.getCurrency(),
                account.getBalance(),
                account.getStatus(),
                account.getCreatedAt()
        );
    }
}
