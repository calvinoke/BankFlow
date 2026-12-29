package ug.bankflow.account.service;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ug.bankflow.account.entity.ReconciliationRun;
import ug.bankflow.account.repository.ReconciliationFindingRepository;
import ug.bankflow.account.repository.ReconciliationRunRepository;

@ExtendWith(MockitoExtension.class)
class ReconciliationServiceTest {

    @Mock
    private ReconciliationRunRepository runRepository;

    @Mock
    private ReconciliationFindingRepository findingRepository;

    @Mock
    private ReconciliationRunStatusService runStatusService;

    @Mock
    private ReconciliationExecutionService executionService;

    @InjectMocks
    private ReconciliationService reconciliationService;

    @Test
    void shouldMarkReconciliationRunAsFailedWhenExecutionFails() {

        Long runId = 42L;

        ReconciliationRun run = org.mockito.Mockito.mock(
                ReconciliationRun.class);

        RuntimeException exception =
                new RuntimeException("Test reconciliation failure");

        when(run.getId()).thenReturn(runId);
        when(runStatusService.createRun()).thenReturn(run);

        org.mockito.Mockito.doThrow(exception)
                .when(executionService)
                .executeReconciliation(runId);

        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> reconciliationService.runDailyReconciliation());

        assertSame(exception, thrown);

        verify(runStatusService).createRun();

        verify(executionService).executeReconciliation(runId);

        verify(runStatusService).markFailed(runId, exception);
    }
}
