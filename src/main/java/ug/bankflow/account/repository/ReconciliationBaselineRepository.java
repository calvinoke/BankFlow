package ug.bankflow.account.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ug.bankflow.account.entity.ReconciliationAccountBaseline;

public interface ReconciliationBaselineRepository
        extends JpaRepository<ReconciliationAccountBaseline, Long> {

    Optional<ReconciliationAccountBaseline> findByAccountId(Long accountId);

    List<ReconciliationAccountBaseline> findAllByOrderByAccountIdAsc();
}
