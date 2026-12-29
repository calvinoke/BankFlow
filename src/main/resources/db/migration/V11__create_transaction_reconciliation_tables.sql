CREATE TABLE reconciliation_account_baselines (
    account_id BIGINT PRIMARY KEY,
    baseline_balance NUMERIC(19, 2) NOT NULL,
    baseline_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_reconciliation_baseline_account
        FOREIGN KEY (account_id)
        REFERENCES bank_accounts(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_reconciliation_baseline_balance
        CHECK (baseline_balance >= 0)
);

CREATE TABLE reconciliation_runs (
    id BIGSERIAL PRIMARY KEY,
    started_at TIMESTAMP WITH TIME ZONE NOT NULL,
    completed_at TIMESTAMP WITH TIME ZONE,
    status VARCHAR(20) NOT NULL,
    accounts_checked INTEGER NOT NULL DEFAULT 0,
    discrepancies_found INTEGER NOT NULL DEFAULT 0,
    error_message VARCHAR(1000),

    CONSTRAINT chk_reconciliation_run_status
        CHECK (status IN ('RUNNING', 'COMPLETED', 'FAILED'))
);

CREATE TABLE reconciliation_findings (
    id BIGSERIAL PRIMARY KEY,
    reconciliation_run_id BIGINT NOT NULL,
    account_id BIGINT NOT NULL,
    expected_balance NUMERIC(19, 2) NOT NULL,
    actual_balance NUMERIC(19, 2) NOT NULL,
    difference NUMERIC(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    detected_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_reconciliation_finding_run
        FOREIGN KEY (reconciliation_run_id)
        REFERENCES reconciliation_runs(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_reconciliation_finding_account
        FOREIGN KEY (account_id)
        REFERENCES bank_accounts(id)
        ON DELETE RESTRICT
);

CREATE INDEX idx_reconciliation_runs_started_at
    ON reconciliation_runs(started_at DESC);

CREATE INDEX idx_reconciliation_findings_run
    ON reconciliation_findings(reconciliation_run_id);

CREATE INDEX idx_reconciliation_findings_account
    ON reconciliation_findings(account_id);

-- Capture the current balance of every existing account.
-- This establishes a clean starting point for future reconciliation.
INSERT INTO reconciliation_account_baselines (
    account_id,
    baseline_balance,
    baseline_at
)
SELECT
    id,
    balance,
    CURRENT_TIMESTAMP
FROM bank_accounts;
