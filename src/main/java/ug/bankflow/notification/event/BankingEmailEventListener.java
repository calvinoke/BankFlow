package ug.bankflow.notification.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import ug.bankflow.notification.email.EmailOutboxService;

@Component
public class BankingEmailEventListener {

    private static final Logger log =
            LoggerFactory.getLogger(BankingEmailEventListener.class);

    private final EmailOutboxService emailOutboxService;

    public BankingEmailEventListener(
            EmailOutboxService emailOutboxService) {
        this.emailOutboxService = emailOutboxService;
    }

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT)
    public void handleBankingEmail(BankingEmailEvent event) {

        emailOutboxService.enqueue(event);

        log.info(
                "Banking email successfully queued before transaction commit. Event type: {}",
                event.heading());
    }
}
