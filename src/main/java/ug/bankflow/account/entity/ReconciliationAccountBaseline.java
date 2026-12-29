package ug.bankflow.account.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "reconciliation_account_baselines")
public class ReconciliationAccountBaseline {

    @Id
    @Column(name = "account_id")
    private Long accountId;

    @Column(name = "baseline_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal baselineBalance;

    @Column(name = "baseline_at", nullable = false)
    private Instant baselineAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public ReconciliationAccountBaseline() {
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getAccountId() {
        return accountId;
    }

    public void setAccountId(Long accountId) {
        this.accountId = accountId;
    }

    public BigDecimal getBaselineBalance() {
        return baselineBalance;
    }

    public void setBaselineBalance(BigDecimal baselineBalance) {
        this.baselineBalance = baselineBalance;
    }

    public Instant getBaselineAt() {
        return baselineAt;
    }

    public void setBaselineAt(Instant baselineAt) {
        this.baselineAt = baselineAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
