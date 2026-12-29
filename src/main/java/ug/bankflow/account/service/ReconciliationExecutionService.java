package ug.bankflow.account.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ug.bankflow.account.entity.BankAccount;
import ug.bankflow.account.entity.ReconciliationAccountBaseline;
import ug.bankflow.account.entity.ReconciliationFinding;
import ug.bankflow.account.entity.ReconciliationRun;
import ug.bankflow.account.entity.ReconciliationStatus;
import ug.bankflow.account.repository.BankAccountRepository;
import ug.bankflow.account.repository.ReconciliationBaselineRepository;
import ug.bankflow.account.repository.ReconciliationFindingRepository;
import ug.bankflow.account.repository.ReconciliationRunRepository;
import ug.bankflow.transaction.repository.BankTransactionRepository;

@Service
public class ReconciliationExecutionService {

    private static final Logger log =
            LoggerFactory.getLogger(ReconciliationExecutionService.class);

    private final BankAccountRepository accountRepository;
    private final ReconciliationBaselineRepository baselineRepository;
    private final BankTransactionRepository transactionRepository;
    private final ReconciliationRunRepository runRepository;
    private final ReconciliationFindingRepository findingRepository;

    public ReconciliationExecutionService(
            BankAccountRepository accountRepository,
            ReconciliationBaselineRepository baselineRepository,
            BankTransactionRepository transactionRepository,
            ReconciliationRunRepository runRepository,
            ReconciliationFindingRepository findingRepository) {

        this.accountRepository = accountRepository;
        this.baselineRepository = baselineRepository;
        this.transactionRepository = transactionRepository;
        this.runRepository = runRepository;
        this.findingRepository = findingRepository;
    }

    @Transactional
    public void executeReconciliation(Long runId) {

        ReconciliationRun run = runRepository.findById(runId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Reconciliation run not found: " + runId));

        List<Long> accountIds = accountRepository.findAll()
                .stream()
                .map(BankAccount::getId)
                .toList();

        if (accountIds.isEmpty()) {
            completeRun(run, 0, 0);
            log.info("Reconciliation run {} completed. No accounts found.", runId);
            return;
        }

        // Lock accounts in ascending ID order to reduce deadlock risk.
        List<BankAccount> accounts =
                accountRepository.findAllByIdInOrderByIdForUpdate(accountIds);

        Instant detectedAt = Instant.now();
        int discrepanciesFound = 0;

        List<ReconciliationFinding> findings = new ArrayList<>();

        for (BankAccount account : accounts) {

            Long accountId = account.getId();

            ReconciliationAccountBaseline baseline =
                    baselineRepository.findByAccountId(accountId).orElse(null);

            // Establish a baseline for accounts created after the initial migration.
            if (baseline == null) {
                baseline = new ReconciliationAccountBaseline();
                baseline.setAccountId(accountId);
                baseline.setBaselineBalance(account.getBalance());
                baseline.setBaselineAt(detectedAt);

                baselineRepository.save(baseline);
            }

            BigDecimal netMovement =
                    transactionRepository.calculateNetAccountMovement(
                            accountId,
                            account.getCurrency(),
                            baseline.getBaselineAt());

            if (netMovement == null) {
                netMovement = BigDecimal.ZERO;
            }

            BigDecimal expectedBalance =
                    baseline.getBaselineBalance().add(netMovement);

            BigDecimal actualBalance = account.getBalance();

            if (expectedBalance.compareTo(actualBalance) != 0) {

                BigDecimal difference =
                        actualBalance.subtract(expectedBalance);

                ReconciliationFinding finding = new ReconciliationFinding();
                finding.setReconciliationRun(run);
                finding.setAccount(account);
                finding.setExpectedBalance(expectedBalance);
                finding.setActualBalance(actualBalance);
                finding.setDifference(difference);
                finding.setCurrency(account.getCurrency());
                finding.setDetectedAt(detectedAt);

                findings.add(finding);
                discrepanciesFound++;

                log.warn(
                        "Reconciliation discrepancy detected. Run ID: {}, Account ID: {}.",
                        runId,
                        accountId);
            }
        }

        if (!findings.isEmpty()) {
            findingRepository.saveAll(findings);
        }

        completeRun(run, accounts.size(), discrepanciesFound);

        log.info(
                "Reconciliation run {} completed. Accounts checked: {}, discrepancies: {}.",
                runId,
                accounts.size(),
                discrepanciesFound);
    }

    private void completeRun(
            ReconciliationRun run,
            int accountsChecked,
            int discrepanciesFound) {

        run.setAccountsChecked(accountsChecked);
        run.setDiscrepanciesFound(discrepanciesFound);
        run.setStatus(ReconciliationStatus.COMPLETED);
        run.setCompletedAt(Instant.now());
        run.setErrorMessage(null);

        runRepository.save(run);
    }
}
