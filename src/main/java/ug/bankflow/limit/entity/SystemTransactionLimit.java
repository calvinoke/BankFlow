package ug.bankflow.limit.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "system_transaction_limits")
public class SystemTransactionLimit {

    @Id
    @Column(name = "limit_id")
    private Short limitId;

    @Column(name = "max_deposit_per_transaction",
            precision = 19, scale = 2, nullable = false)
    private BigDecimal maxDepositPerTransaction;

    @Column(name = "max_withdrawal_per_transaction",
            precision = 19, scale = 2, nullable = false)
    private BigDecimal maxWithdrawalPerTransaction;

    @Column(name = "max_transfer_per_transaction",
            precision = 19, scale = 2, nullable = false)
    private BigDecimal maxTransferPerTransaction;

    @Column(name = "daily_withdrawal_limit",
            precision = 19, scale = 2, nullable = false)
    private BigDecimal dailyWithdrawalLimit;

    @Column(name = "daily_transfer_limit",
            precision = 19, scale = 2, nullable = false)
    private BigDecimal dailyTransferLimit;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SystemTransactionLimit() {
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public Short getLimitId() {
        return limitId;
    }

    public void setLimitId(Short limitId) {
        this.limitId = limitId;
    }

    public BigDecimal getMaxDepositPerTransaction() {
        return maxDepositPerTransaction;
    }

    public void setMaxDepositPerTransaction(BigDecimal value) {
        this.maxDepositPerTransaction = value;
    }

    public BigDecimal getMaxWithdrawalPerTransaction() {
        return maxWithdrawalPerTransaction;
    }

    public void setMaxWithdrawalPerTransaction(BigDecimal value) {
        this.maxWithdrawalPerTransaction = value;
    }

    public BigDecimal getMaxTransferPerTransaction() {
        return maxTransferPerTransaction;
    }

    public void setMaxTransferPerTransaction(BigDecimal value) {
        this.maxTransferPerTransaction = value;
    }

    public BigDecimal getDailyWithdrawalLimit() {
        return dailyWithdrawalLimit;
    }

    public void setDailyWithdrawalLimit(BigDecimal value) {
        this.dailyWithdrawalLimit = value;
    }

    public BigDecimal getDailyTransferLimit() {
        return dailyTransferLimit;
    }

    public void setDailyTransferLimit(BigDecimal value) {
        this.dailyTransferLimit = value;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
