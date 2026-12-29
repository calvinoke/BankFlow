package ug.bankflow.transaction.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import ug.bankflow.transaction.entity.BankTransaction;
import ug.bankflow.transaction.entity.TransactionType;

public interface BankTransactionRepository
        extends JpaRepository<BankTransaction, Long> {

    // ==================== TRANSACTION REFERENCE ====================

    boolean existsByReference(String reference);

    Optional<BankTransaction> findByReference(String reference);

    // ==================== ACCOUNT TRANSACTION HISTORY ====================

    List<BankTransaction>
    findAllBySourceAccount_IdOrDestinationAccount_IdOrderByCreatedAtDesc(
            Long sourceAccountId,
            Long destinationAccountId
    );

    // ==================== ACCOUNT STATEMENT TRANSACTIONS ====================

    @Query("""
        SELECT t
        FROM BankTransaction t
        WHERE (
            t.sourceAccount.id = :accountId
            OR t.destinationAccount.id = :accountId
        )
        AND t.createdAt >= :fromDate
        ORDER BY t.createdAt ASC, t.id ASC
        """)
    List<BankTransaction> findAllForAccountStatement(
            @Param("accountId") Long accountId,
            @Param("fromDate") Instant fromDate
    );

    // ==================== USER TRANSACTION SEARCH ====================

    @Query("""
        SELECT DISTINCT t
        FROM BankTransaction t
        LEFT JOIN t.sourceAccount source
        LEFT JOIN t.destinationAccount destination
        WHERE (source.user.id = :userId OR destination.user.id = :userId)
        AND (:transactionType IS NULL OR t.transactionType = :transactionType)
        AND (:fromDate IS NULL OR t.createdAt >= :fromDate)
        AND (:toDate IS NULL OR t.createdAt < :toDate)
        AND (
            :accountId IS NULL
            OR source.id = :accountId
            OR destination.id = :accountId
        )
        """)
    Page<BankTransaction> findAllForUser(
            @Param("userId") Long userId,
            @Param("transactionType") TransactionType transactionType,
            @Param("fromDate") Instant fromDate,
            @Param("toDate") Instant toDate,
            @Param("accountId") Long accountId,
            Pageable pageable
    );

    // ==================== DAILY SYSTEM-WIDE LIMIT TOTALS ====================

    @Query("""
        SELECT COALESCE(SUM(t.amount), 0)
        FROM BankTransaction t
        WHERE t.transactionType = :transactionType
        AND t.currency = :currency
        AND t.createdAt >= :startOfDay
        AND t.createdAt < :startOfNextDay
        """)
    BigDecimal getDailyTotalByTransactionType(
            @Param("transactionType") TransactionType transactionType,
            @Param("currency") String currency,
            @Param("startOfDay") Instant startOfDay,
            @Param("startOfNextDay") Instant startOfNextDay
    );

    // ==================== RECONCILIATION ====================

    @Query("""
        SELECT
            COALESCE(
                SUM(
                    CASE
                        WHEN t.destinationAccount.id = :accountId
                        THEN t.amount
                        ELSE 0
                    END
                ), 0
            )
            -
            COALESCE(
                SUM(
                    CASE
                        WHEN t.sourceAccount.id = :accountId
                        THEN t.amount
                        ELSE 0
                    END
                ), 0
            )
        FROM BankTransaction t
        WHERE t.currency = :currency
          AND t.createdAt > :baselineAt
          AND (
              t.destinationAccount.id = :accountId
              OR t.sourceAccount.id = :accountId
          )
        """)
    BigDecimal calculateNetAccountMovement(
            @Param("accountId") Long accountId,
            @Param("currency") String currency,
            @Param("baselineAt") Instant baselineAt
    );

    // ==================== INDIVIDUAL TRANSACTION DETAILS ====================

    @Query("""
        SELECT t
        FROM BankTransaction t
        LEFT JOIN t.sourceAccount source
        LEFT JOIN t.destinationAccount destination
        WHERE t.id = :transactionId
        AND (source.user.id = :userId OR destination.user.id = :userId)
        """)
    Optional<BankTransaction> findByIdAndUserId(
            @Param("transactionId") Long transactionId,
            @Param("userId") Long userId
    );
}
