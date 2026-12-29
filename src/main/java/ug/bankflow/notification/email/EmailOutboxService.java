package ug.bankflow.notification.email;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ug.bankflow.notification.event.BankingEmailEvent;

@Service
public class EmailOutboxService {

    private static final Logger log =
            LoggerFactory.getLogger(EmailOutboxService.class);

    private static final int MAX_ATTEMPTS = 5;
    private static final int BATCH_SIZE = 20;
    private static final int STALE_PROCESSING_MINUTES = 10;

    private static final long[] RETRY_DELAYS_MINUTES = {
            1, 5, 15, 30, 60
    };

    private final EmailOutboxRepository emailOutboxRepository;

    public EmailOutboxService(EmailOutboxRepository emailOutboxRepository) {
        this.emailOutboxRepository = emailOutboxRepository;
    }

    @Transactional
    public void enqueue(BankingEmailEvent event) {

        EmailOutbox email = new EmailOutbox();

        email.setRecipientEmail(event.recipientEmail());
        email.setRecipientName(event.recipientName());
        email.setSubject(event.subject());
        email.setHeading(event.heading());
        email.setMessage(event.message());
        email.setTransactionReference(event.transactionReference());
        email.setAccountEnding(event.accountEnding());
        email.setAmount(event.amount());
        email.setCurrency(event.currency());

        email.setStatus(EmailOutboxStatus.PENDING);
        email.setAttempts(0);
        email.setNextAttemptAt(Instant.now());

        emailOutboxRepository.save(email);

        log.info("Banking email added to outbox.");
    }

    @Transactional
    public List<EmailOutbox> claimDueEmails() {

        Instant now = Instant.now();

        Instant staleCutoff = now.minus(
                STALE_PROCESSING_MINUTES,
                ChronoUnit.MINUTES);

        List<EmailOutbox> emails =
                emailOutboxRepository.findEmailsReadyForProcessing(
                        now,
                        staleCutoff,
                        PageRequest.of(0, BATCH_SIZE));

        for (EmailOutbox email : emails) {

            email.setStatus(EmailOutboxStatus.PROCESSING);
            email.setProcessingStartedAt(now);
            email.setAttempts(email.getAttempts() + 1);
        }

        if (!emails.isEmpty()) {
            emailOutboxRepository.saveAll(emails);
            log.info("Claimed {} banking emails for processing.", emails.size());
        }

        return emails;
    }

    @Transactional
    public void markAsSent(Long emailId) {

        EmailOutbox email = emailOutboxRepository.findById(emailId)
                .orElseThrow(() -> new IllegalStateException(
                        "Email outbox record not found."));

        email.setStatus(EmailOutboxStatus.SENT);
        email.setSentAt(Instant.now());
        email.setProcessingStartedAt(null);
        email.setLastError(null);

        emailOutboxRepository.save(email);

        log.info("Banking email outbox record {} marked as sent.", emailId);
    }

    @Transactional
    public void markAsFailed(Long emailId, String errorType) {

        EmailOutbox email = emailOutboxRepository.findById(emailId)
                .orElseThrow(() -> new IllegalStateException(
                        "Email outbox record not found."));

        email.setProcessingStartedAt(null);

        // Store only the exception type, not potentially sensitive SMTP details.
        email.setLastError(errorType);

        if (email.getAttempts() >= MAX_ATTEMPTS) {

            email.setStatus(EmailOutboxStatus.FAILED);

            log.error(
                    "Banking email outbox record {} permanently failed after {} attempts.",
                    emailId,
                    email.getAttempts());

        } else {

            email.setStatus(EmailOutboxStatus.PENDING);

            int delayIndex = Math.min(
                    email.getAttempts() - 1,
                    RETRY_DELAYS_MINUTES.length - 1);

            long retryDelay = RETRY_DELAYS_MINUTES[delayIndex];

            email.setNextAttemptAt(
                    Instant.now().plus(retryDelay, ChronoUnit.MINUTES));

            log.warn(
                    "Banking email outbox record {} scheduled for retry. Attempt {} of {}.",
                    emailId,
                    email.getAttempts(),
                    MAX_ATTEMPTS);
        }

        emailOutboxRepository.save(email);
    }
}