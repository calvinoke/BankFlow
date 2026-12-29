package ug.bankflow.account.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.persistence.EntityNotFoundException;
import ug.bankflow.account.dto.ReconciliationFindingResponse;
import ug.bankflow.account.dto.ReconciliationRunResponse;
import ug.bankflow.account.entity.ReconciliationFinding;
import ug.bankflow.account.entity.ReconciliationRun;
import ug.bankflow.account.repository.ReconciliationFindingRepository;
import ug.bankflow.account.repository.ReconciliationRunRepository;

@Service
public class ReconciliationService {

    private static final Logger log =
            LoggerFactory.getLogger(ReconciliationService.class);

    private final ReconciliationRunRepository runRepository;
    private final ReconciliationFindingRepository findingRepository;
    private final ReconciliationRunStatusService runStatusService;
    private final ReconciliationExecutionService executionService;

    public ReconciliationService(
            ReconciliationRunRepository runRepository,
            ReconciliationFindingRepository findingRepository,
            ReconciliationRunStatusService runStatusService,
            ReconciliationExecutionService executionService) {

        this.runRepository = runRepository;
        this.findingRepository = findingRepository;
        this.runStatusService = runStatusService;
        this.executionService = executionService;
    }

    @Scheduled(cron = "0 0 3 * * *", zone = "Africa/Kampala")
    public void runDailyReconciliation() {
        runReconciliation();
    }

    public void runReconciliation() {

        ReconciliationRun run = runStatusService.createRun();

        Long runId = run.getId();

        try {
            executionService.executeReconciliation(runId);

        } catch (RuntimeException exception) {

            log.error(
                    "Reconciliation run {} failed. Error type: {}.",
                    runId,
                    exception.getClass().getSimpleName(),
                    exception);

            try {
                runStatusService.markFailed(runId, exception);

            } catch (RuntimeException statusException) {

                log.error(
                        "Could not update reconciliation run {} to FAILED.",
                        runId,
                        statusException);
            }

            throw exception;
        }
    }

    public List<ReconciliationRunResponse> getReconciliationRuns() {

        return runRepository.findAllByOrderByStartedAtDesc()
                .stream()
                .map(this::toRunResponse)
                .toList();
    }

    public List<ReconciliationFindingResponse> getReconciliationFindings(
            Long runId) {

        if (!runRepository.existsById(runId)) {
            throw new EntityNotFoundException(
                    "Reconciliation run not found: " + runId);
        }

        return findingRepository
                .findAllByReconciliationRun_IdOrderByDetectedAtDesc(runId)
                .stream()
                .map(this::toFindingResponse)
                .toList();
    }

    private ReconciliationRunResponse toRunResponse(ReconciliationRun run) {

        return new ReconciliationRunResponse(
                run.getId(),
                run.getStartedAt(),
                run.getCompletedAt(),
                run.getStatus(),
                run.getAccountsChecked(),
                run.getDiscrepanciesFound(),
                run.getErrorMessage());
    }

    private ReconciliationFindingResponse toFindingResponse(
            ReconciliationFinding finding) {

        return new ReconciliationFindingResponse(
                finding.getId(),
                finding.getAccount().getId(),
                finding.getExpectedBalance(),
                finding.getActualBalance(),
                finding.getDifference(),
                finding.getCurrency(),
                finding.getDetectedAt());
    }
}
