package ug.bankflow.account.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import ug.bankflow.account.dto.ReconciliationFindingResponse;
import ug.bankflow.account.dto.ReconciliationRunResponse;
import ug.bankflow.account.service.ReconciliationService;

@RestController
@RequestMapping("/api/v1/admin/reconciliation")
@PreAuthorize("hasRole('ADMIN')")
public class AdminReconciliationController {

    private static final Logger log =
            LoggerFactory.getLogger(AdminReconciliationController.class);

    private final ReconciliationService reconciliationService;

    public AdminReconciliationController(
            ReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    @PostMapping("/run")
    public String runReconciliation() {

        log.info("Administrator requested a manual account reconciliation.");

        reconciliationService.runDailyReconciliation();

        return "Account reconciliation completed successfully.";
    }

    @GetMapping("/runs")
    public List<ReconciliationRunResponse> getReconciliationRuns() {

        log.info("Administrator requested reconciliation run history.");

        return reconciliationService.getReconciliationRuns();
    }

    @GetMapping("/runs/{runId}/findings")
    public List<ReconciliationFindingResponse> getReconciliationFindings(
            @PathVariable Long runId) {

        log.info(
                "Administrator requested reconciliation findings for run ID {}.",
                runId);

        try {
            return reconciliationService.getReconciliationFindings(runId);
        } catch (jakarta.persistence.EntityNotFoundException exception) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    exception.getMessage());
        }
    }
}
