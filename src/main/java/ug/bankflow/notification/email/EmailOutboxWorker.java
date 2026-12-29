package ug.bankflow.notification.email;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import ug.bankflow.auth.service.AuthEmailService;
import ug.bankflow.notification.event.BankingEmailEvent;

@Component
public class EmailOutboxWorker {

    private static final Logger log =
            LoggerFactory.getLogger(EmailOutboxWorker.class);

    private final EmailOutboxService emailOutboxService;
    private final AuthEmailService authEmailService;

    public EmailOutboxWorker(
            EmailOutboxService emailOutboxService,
            AuthEmailService authEmailService) {
        this.emailOutboxService = emailOutboxService;
        this.authEmailService = authEmailService;
    }

    @Scheduled(
            fixedDelayString = "${bankflow.mail.outbox.poll-interval-ms:30000}",
            initialDelayString = "${bankflow.mail.outbox.initial-delay-ms:10000}")
    public void processPendingEmails() {

        List<EmailOutbox> emails =
                emailOutboxService.claimDueEmails();

        if (emails.isEmpty()) {
            return;
        }

        log.info("Processing {} queued banking emails.", emails.size());

        for (EmailOutbox email : emails) {
            processEmail(email);
        }
    }

    private void processEmail(EmailOutbox email) {

        BankingEmailEvent event = new BankingEmailEvent(
                email.getRecipientEmail(),
                email.getRecipientName(),
                email.getSubject(),
                email.getHeading(),
                email.getMessage(),
                email.getTransactionReference(),
                email.getAccountEnding(),
                email.getAmount(),
                email.getCurrency());

        try {

            authEmailService.sendBankingNotificationEmail(event);

        } catch (Exception exception) {

            String errorType = exception.getClass().getSimpleName();

            log.error(
                    "Banking email delivery failed. Outbox ID: {}. Error type: {}",
                    email.getId(),
                    errorType);

            try {
                emailOutboxService.markAsFailed(
                        email.getId(),
                        errorType);
            } catch (Exception updateException) {
                log.error(
                        "Could not update failed email outbox record {}.",
                        email.getId(),
                        updateException);
            }

            return;
        }

        try {

            emailOutboxService.markAsSent(email.getId());

        } catch (Exception exception) {

            log.error(
                    "Email delivery completed, but the outbox record could not be marked as sent. Outbox ID: {}.",
                    email.getId(),
                    exception);
        }
    }
}
