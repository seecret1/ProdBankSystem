CREATE TABLE invoice_bank.invoices_outbox
(
    id VARCHAR PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id VARCHAR NOT NULL,
    payment_id VARCHAR NOT NULL,
    invoice_id VARCHAR,
    source_invoice_id VARCHAR NOT NULL,
    destination_invoice_id VARCHAR,
    amount NUMERIC(18,2) NOT NULL,
    currency VARCHAR NOT NULL,
    status VARCHAR(50) NOT NULL,
    payload JSONB NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc'),
    processed_at TIMESTAMP WITHOUT TIME ZONE,
    publishing_at TIMESTAMP WITHOUT TIME ZONE,
    retry_count INT DEFAULT 0,
    error_message VARCHAR
);

CREATE INDEX IF NOT EXISTS idx_invoices_outbox_unprocessed
    ON invoice_bank.invoices_outbox (created_at) WHERE processed_at IS NULL;

CREATE SEQUENCE invoice_bank.recipient_event_version_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE invoice_bank.recipient_events_outbox
(
    id VARCHAR PRIMARY KEY,
    aggregate_key VARCHAR NOT NULL,
    event_version BIGINT NOT NULL,
    topic VARCHAR NOT NULL,
    payload JSONB NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc'),
    processed_at TIMESTAMP WITHOUT TIME ZONE,
    publishing_at TIMESTAMP WITHOUT TIME ZONE,
    retry_count INT NOT NULL DEFAULT 0,
    error_message VARCHAR
);

CREATE INDEX idx_recipient_events_outbox_unprocessed
    ON invoice_bank.recipient_events_outbox(event_version) WHERE processed_at IS NULL;
