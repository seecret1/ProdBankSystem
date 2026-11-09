CREATE TABLE transaction_bank.transactions
(
    id VARCHAR PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id VARCHAR NOT NULL,
    payment_id VARCHAR NOT NULL UNIQUE,
    source_invoice_id VARCHAR NOT NULL,
    destination_invoice_id VARCHAR NOT NULL,
    amount NUMERIC(18,2) NOT NULL,
    currency VARCHAR NOT NULL,
    payment_type VARCHAR(50) NOT NULL,
    payment_status VARCHAR(50) NOT NULL,
    transaction_type VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc')
);

CREATE TABLE transaction_bank.transactions_outbox
(
    id VARCHAR PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id VARCHAR NOT NULL,
    payment_id VARCHAR NOT NULL,
    message_type VARCHAR NOT NULL,
    payment_type VARCHAR(50) NOT NULL,
    payment_status VARCHAR(50) NOT NULL,
    transaction_id VARCHAR NOT NULL REFERENCES transaction_bank.transactions(id),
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

CREATE TABLE transaction_bank.transactions_inbox
(
    consumer_name VARCHAR NOT NULL,
    event_id VARCHAR NOT NULL,
    payment_id VARCHAR NOT NULL,
    processed_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc'),
    PRIMARY KEY (consumer_name, event_id)
);

CREATE INDEX idx_transactions_inbox_processed_at ON transaction_bank.transactions_inbox(processed_at);