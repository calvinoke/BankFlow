package ug.bankflow.statement.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.Locale;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import ug.bankflow.statement.dto.AccountStatementResponse;
import ug.bankflow.statement.dto.AccountStatementTransactionResponse;

@Service
public class AccountStatementExportService {

    private static final ZoneId STATEMENT_ZONE =
            ZoneId.of("Africa/Kampala");

    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();

    private static final float LEFT_MARGIN = 40;
    private static final float RIGHT_MARGIN = 40;
    private static final float BOTTOM_MARGIN = 50;

    private static final float LINE_HEIGHT = 18;

    private final PDType1Font regularFont =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA);

    private final PDType1Font boldFont =
            new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    // ==================== GENERATE PDF STATEMENT ====================

    public byte[] generatePdf(AccountStatementResponse statement) {

        try (
                PDDocument document = new PDDocument();
                ByteArrayOutputStream outputStream = new ByteArrayOutputStream()
        ) {

            int[] pageNumber = {1};

            PDPage page = createPage(document);

            float y = drawStatementHeader(
                    document,
                    page,
                    statement,
                    pageNumber[0]
            );

            y = drawTransactionTableHeader(document, page, y);

            for (AccountStatementTransactionResponse transaction
                    : statement.transactions()) {

                if (y < BOTTOM_MARGIN) {

                    page = createPage(document);
                    pageNumber[0]++;

                    y = drawPageHeading(
                            document,
                            page,
                            pageNumber[0]
                    );

                    y = drawTransactionTableHeader(
                            document,
                            page,
                            y
                    );
                }

                drawTransactionRow(
                        document,
                        page,
                        transaction,
                        y
                );

                y -= LINE_HEIGHT;
            }

            if (y < BOTTOM_MARGIN + 100) {

                page = createPage(document);
                pageNumber[0]++;

                y = drawPageHeading(
                        document,
                        page,
                        pageNumber[0]
                );
            }

            drawStatementTotals(
                    document,
                    page,
                    statement,
                    y - 15
            );

            document.save(outputStream);

            return outputStream.toByteArray();

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "Unable to generate PDF account statement",
                    exception
            );
        }
    }

    // ==================== CREATE PDF PAGE ====================

    private PDPage createPage(PDDocument document) {

        PDPage page = new PDPage(PDRectangle.A4);

        document.addPage(page);

        return page;
    }

    // ==================== STATEMENT HEADER ====================

    private float drawStatementHeader(
            PDDocument document,
            PDPage page,
            AccountStatementResponse statement,
            int pageNumber) throws IOException {

        float y = 45;

        try (PDPageContentStream content =
                     new PDPageContentStream(document, page)) {

            writeText(
                    content,
                    boldFont,
                    19,
                    LEFT_MARGIN,
                    y,
                    "BANKFLOW ACCOUNT STATEMENT"
            );

            y += 35;

            writeText(content, boldFont, 10, LEFT_MARGIN, y,
                    "Account holder:");

            writeText(content, regularFont, 10, 145, y,
                    statement.accountHolder());

            y += 20;

            writeText(content, boldFont, 10, LEFT_MARGIN, y,
                    "Account number:");

            writeText(content, regularFont, 10, 145, y,
                    statement.accountNumber());

            y += 20;

            writeText(content, boldFont, 10, LEFT_MARGIN, y,
                    "Account type:");

            writeText(content, regularFont, 10, 145, y,
                    statement.accountType());

            y += 20;

            writeText(content, boldFont, 10, LEFT_MARGIN, y,
                    "Account status:");

            writeText(content, regularFont, 10, 145, y,
                    statement.accountStatus());

            y += 20;

            writeText(content, boldFont, 10, LEFT_MARGIN, y,
                    "Currency:");

            writeText(content, regularFont, 10, 145, y,
                    statement.currency());

            y += 20;

            writeText(content, boldFont, 10, LEFT_MARGIN, y,
                    "Statement period:");

            writeText(
                    content,
                    regularFont,
                    10,
                    145,
                    y,
                    statement.statementStartDate()
                            + " to "
                            + statement.statementEndDate()
            );

            y += 30;

            drawHorizontalLine(content, y);

        }

        return y + 25;
    }

    // ==================== CONTINUED PAGE HEADING ====================

    private float drawPageHeading(
            PDDocument document,
            PDPage page,
            int pageNumber) throws IOException {

        try (PDPageContentStream content =
                     new PDPageContentStream(document, page)) {

            writeText(
                    content,
                    boldFont,
                    14,
                    LEFT_MARGIN,
                    45,
                    "BANKFLOW ACCOUNT STATEMENT - CONTINUED"
            );

            writeText(
                    content,
                    regularFont,
                    9,
                    LEFT_MARGIN,
                    65,
                    "Page " + pageNumber
            );

            drawHorizontalLine(content, 85);
        }

        return 105;
    }

    // ==================== TRANSACTION TABLE HEADER ====================

    private float drawTransactionTableHeader(
            PDDocument document,
            PDPage page,
            float y) throws IOException {

        try (PDPageContentStream content =
                     new PDPageContentStream(
                             document,
                             page,
                             PDPageContentStream.AppendMode.APPEND,
                             true
                     )) {

            writeText(content, boldFont, 8, 40, y,
                    "DATE");

            writeText(content, boldFont, 8, 112, y,
                    "TYPE");

            writeText(content, boldFont, 8, 185, y,
                    "REFERENCE");

            writeText(content, boldFont, 8, 345, y,
                    "DEBIT");

            writeText(content, boldFont, 8, 410, y,
                    "CREDIT");

            writeText(content, boldFont, 8, 480, y,
                    "BALANCE");

            drawHorizontalLine(content, y + 8);
        }

        return y + 22;
    }

    // ==================== TRANSACTION ROW ====================

    private void drawTransactionRow(
            PDDocument document,
            PDPage page,
            AccountStatementTransactionResponse transaction,
            float y) throws IOException {

        try (PDPageContentStream content =
                     new PDPageContentStream(
                             document,
                             page,
                             PDPageContentStream.AppendMode.APPEND,
                             true
                     )) {

            String date = transaction.transactionDate()
                    .atZone(STATEMENT_ZONE)
                    .toLocalDate()
                    .toString();

            writeText(content, regularFont, 7, 40, y,
                    date);

            writeText(content, regularFont, 7, 112, y,
                    transaction.transactionType().name());

            writeText(content, regularFont, 7, 185, y,
                    transaction.reference());

            writeText(content, regularFont, 7, 345, y,
                    formatAmount(transaction.debit()));

            writeText(content, regularFont, 7, 410, y,
                    formatAmount(transaction.credit()));

            writeText(content, regularFont, 7, 480, y,
                    formatAmount(transaction.balanceAfter()));

            if (transaction.description() != null
                    && !transaction.description().isBlank()) {

                writeText(
                        content,
                        regularFont,
                        7,
                        112,
                        y - 9,
                        "Description: " + transaction.description()
                );
            }
        }
    }

    // ==================== STATEMENT TOTALS ====================

    private void drawStatementTotals(
            PDDocument document,
            PDPage page,
            AccountStatementResponse statement,
            float y) throws IOException {

        try (PDPageContentStream content =
                     new PDPageContentStream(
                             document,
                             page,
                             PDPageContentStream.AppendMode.APPEND,
                             true
                     )) {

            drawHorizontalLine(content, y);

            y += 25;

            writeText(content, boldFont, 10, LEFT_MARGIN, y,
                    "OPENING BALANCE:");

            writeText(content, regularFont, 10, 190, y,
                    statement.currency() + " "
                            + formatAmount(statement.openingBalance()));

            y += 20;

            writeText(content, boldFont, 10, LEFT_MARGIN, y,
                    "TOTAL CREDITS:");

            writeText(content, regularFont, 10, 190, y,
                    statement.currency() + " "
                            + formatAmount(statement.totalCredits()));

            y += 20;

            writeText(content, boldFont, 10, LEFT_MARGIN, y,
                    "TOTAL DEBITS:");

            writeText(content, regularFont, 10, 190, y,
                    statement.currency() + " "
                            + formatAmount(statement.totalDebits()));

            y += 25;

            writeText(content, boldFont, 12, LEFT_MARGIN, y,
                    "CLOSING BALANCE:");

            writeText(content, boldFont, 12, 190, y,
                    statement.currency() + " "
                            + formatAmount(statement.closingBalance()));

            y += 35;

            writeText(content, regularFont, 8, LEFT_MARGIN, y,
                    "Generated by BankFlow.");

        }
    }

    // ==================== PDF TEXT HELPERS ====================

    private void writeText(
            PDPageContentStream content,
            PDType1Font font,
            float fontSize,
            float x,
            float yFromTop,
            String text) throws IOException {

        content.beginText();

        content.setFont(font, fontSize);

        content.newLineAtOffset(
                x,
                PAGE_HEIGHT - yFromTop - fontSize
        );

        content.showText(sanitizePdfText(text));

        content.endText();
    }

    private void drawHorizontalLine(
            PDPageContentStream content,
            float yFromTop) throws IOException {

        content.moveTo(
                LEFT_MARGIN,
                PAGE_HEIGHT - yFromTop
        );

        content.lineTo(
                PAGE_WIDTH - RIGHT_MARGIN,
                PAGE_HEIGHT - yFromTop
        );

        content.stroke();
    }

    private String sanitizePdfText(String value) {

        if (value == null) {
            return "";
        }

        StringBuilder result = new StringBuilder();

        for (char character : value.toCharArray()) {

            if (character >= 32 && character <= 255) {
                result.append(character);
            } else {
                result.append('?');
            }
        }

        return result.toString();
    }

    // ==================== GENERATE CSV STATEMENT ====================

    public byte[] generateCsv(AccountStatementResponse statement) {

        StringBuilder csv = new StringBuilder();

        // UTF-8 BOM helps Microsoft Excel recognize UTF-8 text.
        csv.append('\uFEFF');

        csv.append("BANKFLOW ACCOUNT STATEMENT\r\n");
        csv.append("Account Holder,")
                .append(csvEscape(statement.accountHolder()))
                .append("\r\n");

        csv.append("Account Number,")
                .append(csvEscape(statement.accountNumber()))
                .append("\r\n");

        csv.append("Account Type,")
                .append(csvEscape(statement.accountType()))
                .append("\r\n");

        csv.append("Account Status,")
                .append(csvEscape(statement.accountStatus()))
                .append("\r\n");

        csv.append("Currency,")
                .append(csvEscape(statement.currency()))
                .append("\r\n");

        csv.append("Statement Start Date,")
                .append(statement.statementStartDate())
                .append("\r\n");

        csv.append("Statement End Date,")
                .append(statement.statementEndDate())
                .append("\r\n");

        csv.append("Opening Balance,")
                .append(formatAmount(statement.openingBalance()))
                .append("\r\n");

        csv.append("Total Credits,")
                .append(formatAmount(statement.totalCredits()))
                .append("\r\n");

        csv.append("Total Debits,")
                .append(formatAmount(statement.totalDebits()))
                .append("\r\n");

        csv.append("Closing Balance,")
                .append(formatAmount(statement.closingBalance()))
                .append("\r\n\r\n");

        csv.append("Transaction Date,")
                .append("Reference,")
                .append("Transaction Type,")
                .append("Description,")
                .append("Debit,")
                .append("Credit,")
                .append("Balance After")
                .append("\r\n");

        for (AccountStatementTransactionResponse transaction
                : statement.transactions()) {

            csv.append(transaction.transactionDate()
                            .atZone(STATEMENT_ZONE)
                            .toLocalDate())
                    .append(",");

            csv.append(csvEscape(transaction.reference()))
                    .append(",");

            csv.append(transaction.transactionType().name())
                    .append(",");

            csv.append(csvEscape(transaction.description()))
                    .append(",");

            csv.append(formatAmount(transaction.debit()))
                    .append(",");

            csv.append(formatAmount(transaction.credit()))
                    .append(",");

            csv.append(formatAmount(transaction.balanceAfter()))
                    .append("\r\n");
        }

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    // ==================== EXPORT HELPERS ====================

    private String formatAmount(BigDecimal amount) {

        if (amount == null) {
            return "0.00";
        }

        return String.format(
                Locale.US,
                "%,.2f",
                amount
        );
    }

    private String csvEscape(String value) {

        if (value == null) {
            return "";
        }

        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
