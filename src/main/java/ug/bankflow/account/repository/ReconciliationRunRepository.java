package ug.bankflow.account.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import ug.bankflow.account.entity.ReconciliationRun;

public interface ReconciliationRunRepository
        extends JpaRepository<ReconciliationRun, Long> {

    List<ReconciliationRun> findAllByOrderByStartedAtDesc();
}