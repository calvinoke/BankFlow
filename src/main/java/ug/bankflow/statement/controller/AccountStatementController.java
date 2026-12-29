package ug.bankflow.statement.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.constraints.NotNull;
import ug.bankflow.statement.dto.AccountStatementResponse;
import ug.bankflow.statement.service.AccountStatementExportService;
import ug.bankflow.statement.service.AccountStatementService;

@RestController
@RequestMapping("/api/v1/accounts")
@Validated
public class AccountStatementController {

    private final AccountStatementService statementService;
    private final AccountStatementExportService exportService;

    public AccountStatementController(
            AccountStatementService statementService,
            AccountStatementExportService exportService) {

        this.statementService = statementService;
        this.exportService = exportService;
    }

    // ==================== JSON ACCOUNT STATEMENT ====================

    @GetMapping("/{accountId}/statement")
    public AccountStatementResponse generateStatement(
            @PathVariable Long accountId,

            @RequestParam
            @NotNull(message = "Statement start date is required")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @NotNull(message = "Statement end date is required")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            Authentication authentication) {

        return statementService.generateStatement(
                authentication.getName(),
                accountId,
                startDate,
                endDate
        );
    }

    // ==================== PDF ACCOUNT STATEMENT ====================

    @GetMapping(
            value = "/{accountId}/statement/pdf",
            produces = MediaType.APPLICATION_PDF_VALUE
    )
    public ResponseEntity<byte[]> downloadPdfStatement(
            @PathVariable Long accountId,

            @RequestParam
            @NotNull(message = "Statement start date is required")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @NotNull(message = "Statement end date is required")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            Authentication authentication) {

        AccountStatementResponse statement =
                statementService.generateStatement(
                        authentication.getName(),
                        accountId,
                        startDate,
                        endDate
                );

        byte[] pdf = exportService.generatePdf(statement);

        String filename = "bankflow-statement-"
                + accountId + "-"
                + startDate + "-to-"
                + endDate + ".pdf";

        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(MediaType.APPLICATION_PDF);

        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(filename)
                        .build()
        );

        headers.setContentLength(pdf.length);

        headers.setCacheControl("no-store");

        return new ResponseEntity<>(
                pdf,
                headers,
                HttpStatus.OK
        );
    }

    // ==================== CSV ACCOUNT STATEMENT ====================

    @GetMapping(
            value = "/{accountId}/statement/csv",
            produces = "text/csv"
    )
    public ResponseEntity<byte[]> downloadCsvStatement(
            @PathVariable Long accountId,

            @RequestParam
            @NotNull(message = "Statement start date is required")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @RequestParam
            @NotNull(message = "Statement end date is required")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            Authentication authentication) {

        AccountStatementResponse statement =
                statementService.generateStatement(
                        authentication.getName(),
                        accountId,
                        startDate,
                        endDate
                );

        byte[] csv = exportService.generateCsv(statement);

        String filename = "bankflow-statement-"
                + accountId + "-"
                + startDate + "-to-"
                + endDate + ".csv";

        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(
                MediaType.parseMediaType("text/csv;charset=UTF-8")
        );

        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(filename)
                        .build()
        );

        headers.setContentLength(csv.length);

        headers.setCacheControl("no-store");

        return new ResponseEntity<>(
                csv,
                headers,
                HttpStatus.OK
        );
    }
}
