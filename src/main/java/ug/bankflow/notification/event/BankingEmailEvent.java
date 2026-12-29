package ug.bankflow.notification.event;

import java.math.BigDecimal;

public record BankingEmailEvent(
        String recipientEmail,
        String recipientName,
        String subject,
        String heading,
        String message,
        String transactionReference,
        String accountEnding,
        BigDecimal amount,
        String currency
) {
}
