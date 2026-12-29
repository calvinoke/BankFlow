package ug.bankflow.config;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import ug.bankflow.audit.service.FailureAuditLogService;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(ApiExceptionHandler.class);

    private final FailureAuditLogService failureAuditLogService;

    public ApiExceptionHandler(
            FailureAuditLogService failureAuditLogService) {

        this.failureAuditLogService = failureAuditLogService;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(
            MethodArgumentNotValidException exception) {

        String details = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::formatFieldError)
                .distinct()
                .collect(Collectors.joining("; "));

        recordApiFailureSafely(
                "API_VALIDATION_FAILED",
                "Request validation failed.");

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Validation failed",
                details);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleUnreadable(
            HttpMessageNotReadableException exception) {

        recordApiFailureSafely(
                "API_BAD_REQUEST",
                "Request body was missing, malformed or contained an invalid value.");

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Bad request",
                "Request body is missing, malformed or contains an invalid value");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleStatus(
            ResponseStatusException exception) {

        HttpStatus status = HttpStatus.valueOf(
                exception.getStatusCode().value());

        String reason = exception.getReason() == null
                ? status.getReasonPhrase()
                : exception.getReason();

        if (status.is4xxClientError()) {
            recordApiFailureSafely(
                    "API_REQUEST_FAILED",
                    "API request failed with HTTP status "
                            + status.value() + ".");
        }

        return buildResponse(
                status,
                status.getReasonPhrase(),
                reason);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleUnexpected(
            Exception exception) {

        log.error(
                "Unexpected API exception. Exception type: {}",
                exception.getClass().getSimpleName());

        recordApiFailureSafely(
                "API_INTERNAL_ERROR",
                "An unexpected API error occurred.");

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal server error",
                "An unexpected error occurred. Please try again later.");
    }

    private void recordApiFailureSafely(
            String action,
            String description) {

        try {
            failureAuditLogService.recordApiFailure(
                    action,
                    description);

        } catch (Exception auditException) {

            log.error(
                    "Could not record API failure audit. Action: {}, Exception type: {}",
                    action,
                    auditException.getClass().getSimpleName());
        }
    }

    private ResponseEntity<Map<String, Object>> buildResponse(
            HttpStatus status,
            String error,
            String message) {

        return ResponseEntity.status(status).body(Map.of(
                "timestamp", Instant.now().toString(),
                "status", status.value(),
                "error", error,
                "message", message
        ));
    }

    private String formatFieldError(FieldError error) {

        return error.getField() + ": " + error.getDefaultMessage();
    }
}
