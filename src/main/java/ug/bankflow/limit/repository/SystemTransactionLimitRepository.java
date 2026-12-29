package ug.bankflow.limit.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import ug.bankflow.limit.entity.SystemTransactionLimit;

@Repository
public interface SystemTransactionLimitRepository
        extends JpaRepository<SystemTransactionLimit, Short> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT limits
        FROM SystemTransactionLimit limits
        WHERE limits.limitId = :limitId
        """)
    Optional<SystemTransactionLimit> findByLimitIdForUpdate(
            @Param("limitId") Short limitId
    );
}
