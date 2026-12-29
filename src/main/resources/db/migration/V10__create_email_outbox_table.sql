CREATE TABLE email_outbox (
    id BIGSERIAL PRIMARY KEY,

    recipient_email VARCHAR(320) NOT NULL,
    recipient_name VARCHAR(150),

    subject VARCHAR(255) NOT NULL,
    heading VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,

    transaction_reference VARCHAR(100),
    account_ending VARCHAR(4),

    amount NUMERIC(19, 2),
    currency VARCHAR(3),

    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    attempts INTEGER NOT NULL DEFAULT 0,

    next_attempt_at TIMESTAMP WITH TIME ZONE
        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    processing_started_at TIMESTAMP WITH TIME ZONE,

    sent_at TIMESTAMP WITH TIME ZONE,

    last_error VARCHAR(1000),

    created_at TIMESTAMP WITH TIME ZONE
        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMP WITH TIME ZONE
        NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_email_outbox_status
        CHECK (status IN ('PENDING', 'PROCESSING', 'SENT', 'FAILED')),

    CONSTRAINT chk_email_outbox_attempts
        CHECK (attempts >= 0),

    CONSTRAINT chk_email_outbox_amount
        CHECK (amount IS NULL OR amount > 0)
);

CREATE INDEX idx_email_outbox_pending
    ON email_outbox (next_attempt_at, created_at)
    WHERE status = 'PENDING';

CREATE INDEX idx_email_outbox_processing
    ON email_outbox (processing_started_at)
    WHERE status = 'PROCESSING';
