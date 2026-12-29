package ug.bankflow.account.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import ug.bankflow.account.entity.BankAccount;

public interface BankAccountRepository
        extends JpaRepository<BankAccount, Long> {

    boolean existsByAccountNumber(String accountNumber);

    Optional<BankAccount> findByAccountNumber(String accountNumber);

    List<BankAccount> findAllByUser_IdOrderByCreatedAtDesc(Long userId);

    Optional<BankAccount> findByIdAndUser_Id(Long accountId, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT a
        FROM BankAccount a
        WHERE a.id = :accountId
        AND a.user.id = :userId
        """)
    Optional<BankAccount> findByIdAndUserIdForUpdate(
            @Param("accountId") Long accountId,
            @Param("userId") Long userId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT a
        FROM BankAccount a
        WHERE a.id IN :accountIds
        ORDER BY a.id
        """)
    List<BankAccount> findAllByIdInOrderByIdForUpdate(
            @Param("accountIds") List<Long> accountIds
    );
}