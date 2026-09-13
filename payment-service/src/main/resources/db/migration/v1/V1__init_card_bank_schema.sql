CREATE TABLE payment_bank.payments
(
    id VARCHAR PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id VARCHAR NOT NULL,
    source_invoice_id VARCHAR NOT NULL,
    destination_invoice_id VARCHAR,
    amount NUMERIC(18,2) NOT NULL,
    currency VARCHAR NOT NULL,
    payment_type VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc')
);

CREATE TABLE payment_bank.payments_outbox
(
    id VARCHAR PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id VARCHAR NOT NULL,
    payment_id VARCHAR NOT NULL REFERENCES payment_bank.payments(id),
    source_invoice_id VARCHAR NOT NULL,
    destination_invoice_id VARCHAR,
    amount NUMERIC(18,2) NOT NULL,
    currency VARCHAR NOT NULL,
    status VARCHAR(50) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    payload JSONB NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc'),
    processed_at TIMESTAMP WITHOUT TIME ZONE,
    publishing_at TIMESTAMP WITHOUT TIME ZONE,
    retry_count INT DEFAULT 0,
    error_message VARCHAR
);

CREATE INDEX IF NOT EXISTS idx_payments_outbox_unprocessed ON payment_bank.payments_outbox (created_at) WHERE processed_at IS NULL;