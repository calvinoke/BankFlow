
CREATE TABLE system_transaction_limits (
    limit_id SMALLINT PRIMARY KEY
        CHECK (limit_id = 1),

    max_deposit_per_transaction NUMERIC(19, 2) NOT NULL,
    max_withdrawal_per_transaction NUMERIC(19, 2) NOT NULL,
    max_transfer_per_transaction NUMERIC(19, 2) NOT NULL,

    daily_withdrawal_limit NUMERIC(19, 2) NOT NULL,
    daily_transfer_limit NUMERIC(19, 2) NOT NULL,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_transaction_limits_positive CHECK (
        max_deposit_per_transaction > 0
        AND max_withdrawal_per_transaction > 0
        AND max_transfer_per_transaction > 0
        AND daily_withdrawal_limit > 0
        AND daily_transfer_limit > 0
    )
);

INSERT INTO system_transaction_limits (
    limit_id,
    max_deposit_per_transaction,
    max_withdrawal_per_transaction,
    max_transfer_per_transaction,
    daily_withdrawal_limit,
    daily_transfer_limit
)
VALUES (
    1,
    20000000.00,
    5000000.00,
    10000000.00,
    10000000.00,
    20000000.00
);
