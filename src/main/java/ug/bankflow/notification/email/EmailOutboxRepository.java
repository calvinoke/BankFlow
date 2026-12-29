package ug.bankflow.notification.email;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface EmailOutboxRepository extends JpaRepository<EmailOutbox, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT email
            FROM EmailOutbox email
            WHERE (
                email.status = ug.bankflow.notification.email.EmailOutboxStatus.PENDING
                AND email.nextAttemptAt <= :now
            )
            OR (
                email.status = ug.bankflow.notification.email.EmailOutboxStatus.PROCESSING
                AND email.processingStartedAt <= :staleCutoff
            )
            ORDER BY email.createdAt ASC
            """)
    List<EmailOutbox> findEmailsReadyForProcessing(
            @Param("now") Instant now,
            @Param("staleCutoff") Instant staleCutoff,
            Pageable pageable);
}