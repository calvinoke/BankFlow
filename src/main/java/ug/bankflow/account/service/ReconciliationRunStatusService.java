package ug.bankflow.account.service;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import ug.bankflow.account.entity.ReconciliationRun;
import ug.bankflow.account.entity.ReconciliationStatus;
import ug.bankflow.account.repository.ReconciliationRunRepository;

@Service
public class ReconciliationRunStatusService {

    private static final Logger log =
            LoggerFactory.getLogger(ReconciliationRunStatusService.class);

    private final ReconciliationRunRepository runRepository;

    public ReconciliationRunStatusService(
            ReconciliationRunRepository runRepository) {
        this.runRepository = runRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ReconciliationRun createRun() {

        ReconciliationRun run = new ReconciliationRun();
        run.setStartedAt(Instant.now());
        run.setStatus(ReconciliationStatus.RUNNING);

        ReconciliationRun savedRun = runRepository.saveAndFlush(run);

        log.info(
                "Created reconciliation run. Run ID: {}.",
                savedRun.getId());

        return savedRun;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(Long runId, RuntimeException exception) {

        ReconciliationRun run = runRepository.findById(runId)
                .orElseThrow(() -> new IllegalStateException(
                        "Reconciliation run not found: " + runId));

        run.setStatus(ReconciliationStatus.FAILED);
        run.setCompletedAt(Instant.now());
        run.setErrorMessage(
                "Reconciliation failed. Check application logs. Error type: "
                        + exception.getClass().getSimpleName());

        runRepository.save(run);

        log.error(
                "Reconciliation run {} marked as FAILED. Error type: {}.",
                runId,
                exception.getClass().getSimpleName(),
                exception);
    }
}
