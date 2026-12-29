package ug.bankflow.auth.service;

import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.NonNull;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import ug.bankflow.notification.event.BankingEmailEvent;

@Service
public class AuthEmailService {

    private static final Logger log =
            LoggerFactory.getLogger(AuthEmailService.class);

    private final JavaMailSender mailSender;
    private final boolean consoleEnabled;
    private final String baseUrl;

    @NonNull
    private final String fromAddress;

    public AuthEmailService(
            JavaMailSender mailSender,
            @Value("${bankflow.mail.console-enabled:true}")
            boolean consoleEnabled,
            @Value("${bankflow.mail.base-url:http://localhost:8080}")
            String baseUrl,
            @Value("${bankflow.mail.from:no-reply@bankflow.local}")
            String fromAddress) {

        this.mailSender = Objects.requireNonNull(mailSender);
        this.consoleEnabled = consoleEnabled;

        this.baseUrl = Objects.requireNonNull(baseUrl)
                .replaceAll("/+$", "");

        this.fromAddress = Objects.requireNonNull(fromAddress);
    }

    // ==================== EMAIL VERIFICATION ====================

    public void sendVerificationEmail(
            @NonNull String email,
            @NonNull String token) {

        String swaggerUrl = baseUrl + "/swagger-ui/index.html";

        String subject = "Verify your BankFlow email address";

        String body = """
                Welcome to BankFlow!

                Thank you for registering.

                Your email verification token is:

                %s

                To verify your email:

                1. Open the BankFlow API documentation:
                   %s

                2. Find POST /api/v1/auth/verify-email.

                3. Click Try it out.

                4. Enter your verification token in the request body:
                   {
                      "token": "%s"
                   }

                5. Click Execute.

                This verification token expires according to
                the BankFlow verification-token configuration.

                If you did not create this account, please ignore
                this email.

                BankFlow Support
                """.formatted(
                        Objects.requireNonNull(token),
                        swaggerUrl,
                        Objects.requireNonNull(token)
                );

        send(email, subject, body, "EMAIL VERIFICATION");
    }

    // ==================== PASSWORD RESET ====================

    public void sendPasswordResetEmail(
            @NonNull String email,
            @NonNull String token) {

        String swaggerUrl = baseUrl + "/swagger-ui/index.html";

        String subject = "Reset your BankFlow password";

        String body = """
                Hello,

                A password reset was requested for your BankFlow account.

                Your password reset token is:

                %s

                To reset your password:

                1. Open the BankFlow API documentation:
                   %s

                2. Find POST /api/v1/auth/reset-password.

                3. Click Try it out.

                4. Enter your token and new password in the request body.

                5. Click Execute.

                If you did not request a password reset,
                please ignore this email.

                BankFlow Support
                """.formatted(
                        Objects.requireNonNull(token),
                        swaggerUrl
                );

        send(email, subject, body, "PASSWORD RESET");
    }

    // ==================== BANKING NOTIFICATION EMAILS ====================

    public void sendBankingNotificationEmail(
            @NonNull BankingEmailEvent event) {

        Objects.requireNonNull(event, "Banking email event cannot be null");

        if (consoleEnabled) {
            log.info(
                    "[LOCAL DEVELOPMENT] Banking email delivery skipped. Category: {}",
                    Objects.toString(event.heading(), "BANKING NOTIFICATION")
            );
            return;
        }

        String rawRecipientName = Objects.toString(
                event.recipientName(),
                "BankFlow Customer"
        );

        String recipientName = escapeHtml(rawRecipientName);

        String heading = escapeHtml(
                Objects.toString(event.heading(), "BankFlow Notification")
        );

        String message = escapeHtml(
                Objects.toString(event.message(), "")
        );

        String accountEnding = escapeHtml(
                Objects.toString(event.accountEnding(), "****")
        );

        String amountHtml = "";
        String amountText = "";

        if (event.amount() != null) {

            String currency = Objects.toString(event.currency(), "");

            String amount = escapeHtml(
                    currency + " " + event.amount().toPlainString()
            );

            amountHtml = "<p><strong>Amount:</strong> "
                    + amount + "</p>";

            amountText = "Amount: "
                    + currency + " "
                    + event.amount().toPlainString()
                    + "\n";
        }

        String referenceHtml = "";
        String referenceText = "";

        String transactionReference = event.transactionReference();

        if (transactionReference != null
                && !transactionReference.isBlank()) {

            String reference = escapeHtml(transactionReference);

            referenceHtml = "<p><strong>Transaction reference:</strong> "
                    + reference + "</p>";

            referenceText = "Transaction reference: "
                    + transactionReference
                    + "\n";
        }

        String html = """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1">
                </head>
                <body style="margin:0;padding:25px;background-color:#f4f6f9;
                             font-family:Arial,sans-serif;color:#263238;">

                    <div style="max-width:600px;margin:auto;background:#ffffff;
                                border-radius:10px;overflow:hidden;">

                        <div style="background:#123b65;padding:25px;text-align:center;">
                            <h1 style="color:#ffffff;margin:0;">BankFlow</h1>
                            <p style="color:#dce8f5;margin:8px 0 0;">
                                Digital Banking
                            </p>
                        </div>

                        <div style="padding:30px;">

                            <h2 style="color:#123b65;">%s</h2>

                            <p>Hello %s,</p>

                            <p>%s</p>

                            <div style="background:#f4f6f9;padding:18px;
                                        border-radius:8px;margin:20px 0;">

                                <p><strong>Account ending:</strong> ****%s</p>

                                %s
                                %s

                            </div>

                            <p>
                                If you do not recognize this activity,
                                please contact BankFlow support immediately.
                            </p>

                            <p>Thank you for banking with BankFlow.</p>

                        </div>

                        <div style="background:#f4f6f9;padding:18px;
                                    text-align:center;color:#718096;font-size:12px;">
                            This is an automated notification.
                            Please do not reply to this email.
                        </div>

                    </div>

                </body>
                </html>
                """.formatted(
                        heading,
                        recipientName,
                        message,
                        accountEnding,
                        amountHtml,
                        referenceHtml
                );

        String plainText = """
                BankFlow

                Hello %s,

                %s

                Account ending: ****%s
                %s%s

                Thank you for banking with BankFlow.
                """.formatted(
                        rawRecipientName,
                        Objects.toString(event.message(), ""),
                        Objects.toString(event.accountEnding(), "****"),
                        amountText,
                        referenceText
                );

        sendHtml(
                Objects.requireNonNull(event.recipientEmail()),
                Objects.requireNonNull(event.subject()),
                Objects.requireNonNull(plainText),
                Objects.requireNonNull(html)
        );
    }

    // ==================== HTML ESCAPING ====================

    @NonNull
    private String escapeHtml(@NonNull String value) {

        return Objects.requireNonNull(
                HtmlUtils.htmlEscape(
                        Objects.requireNonNull(value)
                )
        );
    }

    // ==================== COMMON PLAIN-TEXT EMAIL SENDER ====================

    private void send(
            @NonNull String email,
            @NonNull String subject,
            @NonNull String body,
            @NonNull String logCategory) {

        if (consoleEnabled) {
            log.info(
                    "[LOCAL DEVELOPMENT] {} email delivery skipped.",
                    logCategory
            );
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(Objects.requireNonNull(fromAddress));
        message.setTo(Objects.requireNonNull(email));
        message.setSubject(Objects.requireNonNull(subject));
        message.setText(Objects.requireNonNull(body));

        mailSender.send(message);

        log.info("{} email sent successfully.", logCategory);
    }

    // ==================== COMMON HTML EMAIL SENDER ====================

    private void sendHtml(
            @NonNull String email,
            @NonNull String subject,
            @NonNull String plainText,
            @NonNull String html) {

        try {
            MimeMessage mimeMessage =
                    mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            mimeMessage,
                            true,
                            "UTF-8"
                    );

            helper.setFrom(Objects.requireNonNull(fromAddress));
            helper.setTo(Objects.requireNonNull(email));
            helper.setSubject(Objects.requireNonNull(subject));

            helper.setText(
                    Objects.requireNonNull(plainText),
                    Objects.requireNonNull(html)
            );

            mailSender.send(mimeMessage);

            log.info("Banking notification email sent successfully.");

        } catch (MessagingException exception) {

            log.error(
                    "Unable to prepare banking notification email.",
                    exception
            );

            throw new IllegalStateException(
                    "Unable to prepare banking notification email",
                    exception
            );
        }
    }
}
