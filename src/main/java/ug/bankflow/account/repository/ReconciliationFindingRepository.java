package ug.bankflow.account.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import ug.bankflow.account.entity.ReconciliationFinding;

public interface ReconciliationFindingRepository
        extends JpaRepository<ReconciliationFinding, Long> {

    List<ReconciliationFinding>
            findAllByReconciliationRun_IdOrderByDetectedAtDesc(Long runId);

    long countByReconciliationRun_Id(Long runId);
}