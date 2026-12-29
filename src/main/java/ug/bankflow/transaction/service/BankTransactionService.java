package ug.bankflow.transaction.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ug.bankflow.account.entity.AccountStatus;
import ug.bankflow.account.entity.BankAccount;
import ug.bankflow.account.repository.BankAccountRepository;
import ug.bankflow.audit.service.AuditLogService;
import ug.bankflow.audit.service.FailureAuditLogService;
import ug.bankflow.auth.repository.UserRepository;
import ug.bankflow.auth.user.User;
import ug.bankflow.beneficiary.entity.Beneficiary;
import ug.bankflow.beneficiary.repository.BeneficiaryRepository;
import ug.bankflow.limit.entity.SystemTransactionLimit;
import ug.bankflow.limit.service.SystemTransactionLimitService;
import ug.bankflow.notification.entity.NotificationType;
import ug.bankflow.notification.event.BankingEmailEvent;
import ug.bankflow.notification.service.NotificationService;
import ug.bankflow.transaction.dto.DepositRequest;
import ug.bankflow.transaction.dto.TransactionFilterRequest;
import ug.bankflow.transaction.dto.TransactionPageResponse;
import ug.bankflow.transaction.dto.TransactionResponse;
import ug.bankflow.transaction.dto.TransferRequest;
import ug.bankflow.transaction.dto.WithdrawalRequest;
import ug.bankflow.transaction.entity.BankTransaction;
import ug.bankflow.transaction.entity.TransactionType;
import ug.bankflow.transaction.repository.BankTransactionRepository;

@Service
public class BankTransactionService {

    private static final Logger log =
            LoggerFactory.getLogger(BankTransactionService.class);

    private static final String UGX = "UGX";

    private static final ZoneId UGANDA_ZONE =
            ZoneId.of("Africa/Kampala");

    private final FailureAuditLogService failureAuditLogService;
    private final BankTransactionRepository transactionRepository;
    private final BankAccountRepository accountRepository;
    private final UserRepository userRepository;
    private final BeneficiaryRepository beneficiaryRepository;
    private final NotificationService notificationService;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditLogService auditLogService;
    private final SystemTransactionLimitService systemTransactionLimitService;

    public BankTransactionService(
            BankTransactionRepository transactionRepository,
            BankAccountRepository accountRepository,
            UserRepository userRepository,
            BeneficiaryRepository beneficiaryRepository,
            NotificationService notificationService,
            ApplicationEventPublisher eventPublisher,
            AuditLogService auditLogService,
            FailureAuditLogService failureAuditLogService,
            SystemTransactionLimitService systemTransactionLimitService) {

        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
        this.beneficiaryRepository = beneficiaryRepository;
        this.notificationService = notificationService;
        this.eventPublisher = eventPublisher;
        this.auditLogService = auditLogService;
        this.failureAuditLogService = failureAuditLogService;
        this.systemTransactionLimitService = systemTransactionLimitService;
    }

    // ==================== DEPOSITS ====================

    @Transactional
    public TransactionResponse deposit(
            String email,
            DepositRequest request) {

        User user = null;

        try {
            user = getActiveUser(email);

            log.info(
                    "Processing deposit for user ID: {}",
                    user.getId());

            BankAccount account = accountRepository
                    .findByIdAndUserIdForUpdate(
                            request.accountId(),
                            user.getId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Account not found"));

            validateActiveAccount(account);

            // Apply the configured deposit limit to UGX accounts.
            if (UGX.equals(account.getCurrency())) {

                SystemTransactionLimit limits =
                        systemTransactionLimitService.getSystemLimits();

                validateMaximumAmount(
                        request.amount(),
                        limits.getMaxDepositPerTransaction(),
                        "The maximum UGX deposit per transaction is ");
            }

            account.setBalance(
                    account.getBalance().add(request.amount()));

            BankTransaction transaction = new BankTransaction();
            transaction.setReference(generateReference());
            transaction.setTransactionType(TransactionType.DEPOSIT);
            transaction.setDestinationAccount(account);
            transaction.setAmount(request.amount());
            transaction.setCurrency(account.getCurrency());
            transaction.setDescription(request.description());

            BankTransaction savedTransaction =
                    transactionRepository.save(transaction);

            auditLogService.record(
                    user.getId(),
                    "DEPOSIT",
                    "TRANSACTION",
                    String.valueOf(savedTransaction.getId()),
                    "Deposit of " + account.getCurrency() + " "
                            + request.amount().toPlainString()
                            + " into account ending "
                            + getAccountEnding(account) + ".",
                    "SUCCESS",
                    null);

            notificationService.createNotification(
                    account.getUser().getId(),
                    "Deposit successful",
                    "A deposit of " + account.getCurrency() + " "
                            + request.amount().toPlainString()
                            + " was credited to your account ending "
                            + getAccountEnding(account) + ".",
                    NotificationType.DEPOSIT);

            eventPublisher.publishEvent(
                    new BankingEmailEvent(
                            account.getUser().getEmail(),
                            account.getUser().getFullName(),
                            "Deposit confirmation - BankFlow",
                            "Deposit successful",
                            "A deposit has been credited to your BankFlow account.",
                            savedTransaction.getReference(),
                            getAccountEnding(account),
                            request.amount(),
                            account.getCurrency()));

            log.info(
                    "Deposit completed successfully. Transaction ID: {}, User ID: {}",
                    savedTransaction.getId(),
                    user.getId());

            return toResponse(savedTransaction);

        } catch (RuntimeException exception) {

            recordFailureSafely(
                    user == null ? null : user.getId(),
                    "DEPOSIT",
                    exception);

            throw exception;
        }
    }

    // ==================== WITHDRAWALS ====================

    @Transactional
    public TransactionResponse withdraw(
            String email,
            WithdrawalRequest request) {

        User user = null;

        try {
            user = getActiveUser(email);

            log.info(
                    "Processing withdrawal for user ID: {}",
                    user.getId());

            BankAccount account = accountRepository
                    .findByIdAndUserIdForUpdate(
                            request.accountId(),
                            user.getId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Account not found"));

            validateActiveAccount(account);

            // Apply transaction and daily limits to UGX accounts.
            if (UGX.equals(account.getCurrency())) {

                // Lock the shared system-limits row to prevent
                // concurrent withdrawals exceeding the daily limit.
                SystemTransactionLimit limits =
                        systemTransactionLimitService.getSystemLimitsForUpdate();

                validateMaximumAmount(
                        request.amount(),
                        limits.getMaxWithdrawalPerTransaction(),
                        "The maximum UGX withdrawal per transaction is ");

                validateDailyLimit(
                        TransactionType.WITHDRAWAL,
                        request.amount(),
                        limits.getDailyWithdrawalLimit());
            }

            validateSufficientBalance(account, request.amount());

            account.setBalance(
                    account.getBalance().subtract(request.amount()));

            BankTransaction transaction = new BankTransaction();
            transaction.setReference(generateReference());
            transaction.setTransactionType(TransactionType.WITHDRAWAL);
            transaction.setSourceAccount(account);
            transaction.setAmount(request.amount());
            transaction.setCurrency(account.getCurrency());
            transaction.setDescription(request.description());

            BankTransaction savedTransaction =
                    transactionRepository.save(transaction);

            auditLogService.record(
                    user.getId(),
                    "WITHDRAWAL",
                    "TRANSACTION",
                    String.valueOf(savedTransaction.getId()),
                    "Withdrawal of " + account.getCurrency() + " "
                            + request.amount().toPlainString()
                            + " from account ending "
                            + getAccountEnding(account) + ".",
                    "SUCCESS",
                    null);

            notificationService.createNotification(
                    account.getUser().getId(),
                    "Withdrawal successful",
                    "A withdrawal of " + account.getCurrency() + " "
                            + request.amount().toPlainString()
                            + " was made from your account ending "
                            + getAccountEnding(account) + ".",
                    NotificationType.WITHDRAWAL);

            eventPublisher.publishEvent(
                    new BankingEmailEvent(
                            account.getUser().getEmail(),
                            account.getUser().getFullName(),
                            "Withdrawal confirmation - BankFlow",
                            "Withdrawal successful",
                            "A withdrawal has been made from your BankFlow account.",
                            savedTransaction.getReference(),
                            getAccountEnding(account),
                            request.amount(),
                            account.getCurrency()));

            log.info(
                    "Withdrawal completed successfully. Transaction ID: {}, User ID: {}",
                    savedTransaction.getId(),
                    user.getId());

            return toResponse(savedTransaction);

        } catch (RuntimeException exception) {

            recordFailureSafely(
                    user == null ? null : user.getId(),
                    "WITHDRAWAL",
                    exception);

            throw exception;
        }
    }

    // ==================== TRANSFERS ====================

    @Transactional
    public TransactionResponse transfer(
            String email,
            TransferRequest request) {

        User user = null;

        try {
            user = getActiveUser(email);

            log.info(
                    "Processing transfer for user ID: {}",
                    user.getId());

            boolean hasAccountNumber =
                    request.destinationAccountNumber() != null
                    && !request.destinationAccountNumber().isBlank();

            boolean hasBeneficiaryId =
                    request.beneficiaryId() != null;

            if (hasAccountNumber == hasBeneficiaryId) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Provide either a destination account number or a beneficiary ID, not both");
            }

            BankAccount sourceAccount = accountRepository
                    .findByIdAndUser_Id(
                            request.sourceAccountId(),
                            user.getId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Source account not found"));

            BankAccount destinationAccount;

            if (hasBeneficiaryId) {

                Beneficiary beneficiary = beneficiaryRepository
                        .findByIdAndUser_Id(
                                request.beneficiaryId(),
                                user.getId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Beneficiary not found"));

                destinationAccount =
                        beneficiary.getBeneficiaryAccount();

            } else {

                String destinationNumber =
                        request.destinationAccountNumber().trim();

                destinationAccount = accountRepository
                        .findByAccountNumber(destinationNumber)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Destination account not found"));
            }

            if (sourceAccount.getId().equals(destinationAccount.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "You cannot transfer money to the same account");
            }

            // Lock both accounts in a consistent order.
            List<Long> accountIds = List.of(
                    sourceAccount.getId(),
                    destinationAccount.getId())
                    .stream()
                    .sorted()
                    .toList();

            List<BankAccount> lockedAccounts =
                    accountRepository.findAllByIdInOrderByIdForUpdate(
                            accountIds);

            Map<Long, BankAccount> accountsById =
                    lockedAccounts.stream()
                            .collect(Collectors.toMap(
                                    BankAccount::getId,
                                    Function.identity()));

            sourceAccount = accountsById.get(sourceAccount.getId());
            destinationAccount =
                    accountsById.get(destinationAccount.getId());

            if (sourceAccount == null || destinationAccount == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "One or both accounts could not be found");
            }

            validateActiveAccount(sourceAccount);
            validateActiveAccount(destinationAccount);

            if (!sourceAccount.getCurrency().equals(
                    destinationAccount.getCurrency())) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Transfers between different currencies are not supported");
            }

            // Apply transaction and daily limits to UGX transfers.
            if (UGX.equals(sourceAccount.getCurrency())) {

                // Lock the shared limits row so concurrent transfers
                // cannot exceed the system-wide daily limit.
                SystemTransactionLimit limits =
                        systemTransactionLimitService.getSystemLimitsForUpdate();

                validateMaximumAmount(
                        request.amount(),
                        limits.getMaxTransferPerTransaction(),
                        "The maximum UGX transfer per transaction is ");

                validateDailyLimit(
                        TransactionType.TRANSFER,
                        request.amount(),
                        limits.getDailyTransferLimit());
            }

            validateSufficientBalance(
                    sourceAccount,
                    request.amount());

            sourceAccount.setBalance(
                    sourceAccount.getBalance().subtract(request.amount()));

            destinationAccount.setBalance(
                    destinationAccount.getBalance().add(request.amount()));

            BankTransaction transaction = new BankTransaction();
            transaction.setReference(generateReference());
            transaction.setTransactionType(TransactionType.TRANSFER);
            transaction.setSourceAccount(sourceAccount);
            transaction.setDestinationAccount(destinationAccount);
            transaction.setAmount(request.amount());
            transaction.setCurrency(sourceAccount.getCurrency());
            transaction.setDescription(request.description());

            BankTransaction savedTransaction =
                    transactionRepository.save(transaction);

            auditLogService.record(
                    user.getId(),
                    "TRANSFER",
                    "TRANSACTION",
                    String.valueOf(savedTransaction.getId()),
                    "Transfer of " + sourceAccount.getCurrency() + " "
                            + request.amount().toPlainString()
                            + " from account ending "
                            + getAccountEnding(sourceAccount)
                            + " to account ending "
                            + getAccountEnding(destinationAccount) + ".",
                    "SUCCESS",
                    null);

            String transferAmount =
                    sourceAccount.getCurrency() + " "
                            + request.amount().toPlainString();

            notificationService.createNotification(
                    sourceAccount.getUser().getId(),
                    "Transfer successful",
                    "You successfully sent " + transferAmount
                            + " from your account ending "
                            + getAccountEnding(sourceAccount) + ".",
                    NotificationType.TRANSFER_SENT);

            notificationService.createNotification(
                    destinationAccount.getUser().getId(),
                    "Money received",
                    "You received " + transferAmount
                            + " into your account ending "
                            + getAccountEnding(destinationAccount) + ".",
                    NotificationType.TRANSFER_RECEIVED);

            eventPublisher.publishEvent(
                    new BankingEmailEvent(
                            sourceAccount.getUser().getEmail(),
                            sourceAccount.getUser().getFullName(),
                            "Transfer sent - BankFlow",
                            "Transfer successful",
                            "You successfully transferred money from your BankFlow account.",
                            savedTransaction.getReference(),
                            getAccountEnding(sourceAccount),
                            request.amount(),
                            sourceAccount.getCurrency()));

            eventPublisher.publishEvent(
                    new BankingEmailEvent(
                            destinationAccount.getUser().getEmail(),
                            destinationAccount.getUser().getFullName(),
                            "Money received - BankFlow",
                            "Transfer received",
                            "Money has been credited to your BankFlow account.",
                            savedTransaction.getReference(),
                            getAccountEnding(destinationAccount),
                            request.amount(),
                            destinationAccount.getCurrency()));

            log.info(
                    "Transfer completed successfully. Transaction ID: {}, Sender ID: {}, Recipient ID: {}",
                    savedTransaction.getId(),
                    sourceAccount.getUser().getId(),
                    destinationAccount.getUser().getId());

            return toResponse(savedTransaction);

        } catch (RuntimeException exception) {

            recordFailureSafely(
                    user == null ? null : user.getId(),
                    "TRANSFER",
                    exception);

            throw exception;
        }
    }

    // ==================== TRANSACTION LIMIT VALIDATION ====================

    private void validateMaximumAmount(
            BigDecimal amount,
            BigDecimal maximum,
            String errorMessage) {

        if (amount.compareTo(maximum) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    errorMessage + maximum.toPlainString());
        }
    }

    private void validateDailyLimit(
            TransactionType transactionType,
            BigDecimal requestedAmount,
            BigDecimal dailyLimit) {

        LocalDate today = LocalDate.now(UGANDA_ZONE);

        Instant startOfDay =
                today.atStartOfDay(UGANDA_ZONE).toInstant();

        Instant startOfNextDay =
                today.plusDays(1)
                        .atStartOfDay(UGANDA_ZONE)
                        .toInstant();

        BigDecimal currentDailyTotal =
                transactionRepository.getDailyTotalByTransactionType(
                        transactionType,
                        UGX,
                        startOfDay,
                        startOfNextDay);

        BigDecimal newDailyTotal =
                currentDailyTotal.add(requestedAmount);

        if (newDailyTotal.compareTo(dailyLimit) > 0) {

            String operation =
                    transactionType == TransactionType.WITHDRAWAL
                            ? "withdrawal"
                            : "transfer";

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The daily UGX " + operation
                            + " limit of " + dailyLimit.toPlainString()
                            + " would be exceeded.");
        }
    }

    // ==================== FAILURE AUDITING ====================

    private void recordFailureSafely(
            Long actorUserId,
            String action,
            RuntimeException exception) {

        if (actorUserId == null) {
            log.warn(
                    "Could not record failed {} operation because the user could not be identified.",
                    action);
            return;
        }

        String description =
                action.substring(0, 1)
                        + action.substring(1).toLowerCase()
                        + " operation failed. Failure type: "
                        + exception.getClass().getSimpleName()
                        + ".";

        try {
            failureAuditLogService.recordFailure(
                    actorUserId,
                    action,
                    description);

        } catch (RuntimeException auditException) {

            log.error(
                    "Could not save failure audit record. Action: {}, User ID: {}, Audit error type: {}",
                    action,
                    actorUserId,
                    auditException.getClass().getSimpleName());
        }
    }

    // ==================== USER TRANSACTION HISTORY ====================

    @Transactional(readOnly = true)
    public List<TransactionResponse> getMyTransactions(String email) {

        User user = getActiveUser(email);

        List<BankAccount> accounts =
                accountRepository.findAllByUser_IdOrderByCreatedAtDesc(
                        user.getId());

        List<TransactionResponse> transactions = new ArrayList<>();

        for (BankAccount account : accounts) {

            transactionRepository
                    .findAllBySourceAccount_IdOrDestinationAccount_IdOrderByCreatedAtDesc(
                            account.getId(),
                            account.getId())
                    .stream()
                    .map(this::toResponse)
                    .forEach(transactions::add);
        }

        return transactions.stream()
                .collect(Collectors.toMap(
                        TransactionResponse::id,
                        Function.identity(),
                        (first, second) -> first))
                .values()
                .stream()
                .sorted((first, second) ->
                        second.createdAt().compareTo(first.createdAt()))
                .toList();
    }

    // ==================== ACCOUNT TRANSACTION HISTORY ====================

    @Transactional(readOnly = true)
    public List<TransactionResponse> getAccountTransactions(
            String email,
            Long accountId) {

        User user = getActiveUser(email);

        BankAccount account = accountRepository
                .findByIdAndUser_Id(accountId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found"));

        return transactionRepository
                .findAllBySourceAccount_IdOrDestinationAccount_IdOrderByCreatedAtDesc(
                        account.getId(),
                        account.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ==================== SEARCH, FILTER AND PAGINATION ====================

    @Transactional(readOnly = true)
    public TransactionPageResponse searchTransactions(
            String email,
            TransactionFilterRequest filters) {

        User user = getActiveUser(email);

        if (filters.fromDate() != null
                && filters.toDate() != null
                && !filters.fromDate().isBefore(filters.toDate())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start date must be earlier than end date");
        }

        if (filters.accountId() != null) {

            accountRepository.findByIdAndUser_Id(
                    filters.accountId(),
                    user.getId()
            ).orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Account not found"));
        }

        int page = filters.page() == null ? 0 : filters.page();
        int size = filters.size() == null ? 20 : filters.size();

        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination settings");
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")));

        Page<BankTransaction> transactionPage =
                transactionRepository.findAllForUser(
                        user.getId(),
                        filters.transactionType(),
                        filters.fromDate(),
                        filters.toDate(),
                        filters.accountId(),
                        pageable);

        return new TransactionPageResponse(
                transactionPage.map(this::toResponse).getContent(),
                transactionPage.getNumber(),
                transactionPage.getSize(),
                transactionPage.getTotalElements(),
                transactionPage.getTotalPages(),
                transactionPage.isLast());
    }

    // ==================== INDIVIDUAL TRANSACTION DETAILS ====================

    @Transactional(readOnly = true)
    public TransactionResponse getTransactionById(
            String email,
            Long transactionId) {

        User user = getActiveUser(email);

        BankTransaction transaction = transactionRepository
                .findByIdAndUserId(transactionId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Transaction not found"));

        return toResponse(transaction);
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

    // ==================== ACCOUNT VALIDATION ====================

    private void validateActiveAccount(BankAccount account) {

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This bank account is not active");
        }
    }

    private void validateSufficientBalance(
            BankAccount account,
            BigDecimal amount) {

        if (account.getBalance().compareTo(amount) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Insufficient account balance");
        }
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

    // ==================== TRANSACTION REFERENCE GENERATION ====================

    private String generateReference() {

        for (int attempt = 0; attempt < 10; attempt++) {

            String reference = "TXN-"
                    + UUID.randomUUID()
                            .toString()
                            .replace("-", "")
                            .toUpperCase();

            if (!transactionRepository.existsByReference(reference)) {
                return reference;
            }
        }

        throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Unable to generate a unique transaction reference");
    }

    // ==================== ENTITY TO RESPONSE CONVERSION ====================

    private TransactionResponse toResponse(BankTransaction transaction) {

        return new TransactionResponse(
                transaction.getId(),
                transaction.getReference(),
                transaction.getTransactionType(),
                transaction.getSourceAccount() == null
                        ? null
                        : transaction.getSourceAccount().getAccountNumber(),
                transaction.getDestinationAccount() == null
                        ? null
                        : transaction.getDestinationAccount().getAccountNumber(),
                transaction.getAmount(),
                transaction.getCurrency(),
                transaction.getDescription(),
                transaction.getCreatedAt());
    }
}
