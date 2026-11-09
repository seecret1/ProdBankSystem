CREATE TABLE invoice_bank.operation
(
    id VARCHAR PRIMARY KEY DEFAULT uuid_generate_v4(),
    transaction_id VARCHAR,
    invoice_id VARCHAR,
    operation_type VARCHAR(50) NOT NULL,
    direction VARCHAR(20) NOT NULL DEFAULT 'EXPENSE',
    amount NUMERIC(18,2) NOT NULL,
    full_amount NUMERIC(18,2) NOT NULL,
    commission_percent NUMERIC(5,2) NOT NULL DEFAULT 0,
    commission_amount NUMERIC(18,2) NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc'),
    updated_at TIMESTAMP WITHOUT TIME ZONE DEFAULT (now() AT TIME ZONE 'utc'),
    CONSTRAINT uk_operation_transaction_invoice_direction UNIQUE (transaction_id, invoice_id, direction)
);

CREATE TABLE invoice_bank.invoices
(
    id VARCHAR PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id VARCHAR NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc'),
    updated_at TIMESTAMP WITHOUT TIME ZONE DEFAULT (now() AT TIME ZONE 'utc'),
    deleted_at TIMESTAMP WITHOUT TIME ZONE,
    deleted_by VARCHAR(128),
    status VARCHAR(30) NOT NULL,
    invoice_number VARCHAR(50) UNIQUE NOT NULL,
    currency VARCHAR NOT NULL,
    balance NUMERIC(18,2) NOT NULL DEFAULT 0,
    invoice_type VARCHAR(20) NOT NULL,
    operation_id VARCHAR REFERENCES invoice_bank.operation(id)
);

ALTER TABLE invoice_bank.operation
    ADD CONSTRAINT fk_operation_invoice
        FOREIGN KEY (invoice_id) REFERENCES invoice_bank.invoices(id);

CREATE TABLE invoice_bank.card_invoices
(
    invoice_id VARCHAR PRIMARY KEY REFERENCES invoice_bank.invoices(id) ON DELETE CASCADE,
    card_id VARCHAR(120) UNIQUE NOT NULL,
    spending_limit NUMERIC(18,2) NOT NULL,
    free_limit NUMERIC(18,2) NOT NULL
);

CREATE TABLE invoice_bank.credit_invoices
(
    invoice_id VARCHAR PRIMARY KEY REFERENCES invoice_bank.invoices(id) ON DELETE CASCADE,
    credit_id VARCHAR(120) UNIQUE NOT NULL,
    credit_type VARCHAR(50) NOT NULL,
    credit_limit NUMERIC(18,2) NOT NULL,
    available_credit NUMERIC(18,2) NOT NULL,
    used_amount NUMERIC(18,2) NOT NULL
);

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

CREATE INDEX IF NOT EXISTS idx_invoices_outbox_unprocessed ON invoice_bank.invoices_outbox (created_at) WHERE processed_at IS NULL;

CREATE TABLE invoice_bank.transactions_inbox
(
    consumer_name VARCHAR NOT NULL,
    event_id VARCHAR NOT NULL,
    transaction_id VARCHAR NOT NULL,
    payment_id VARCHAR NOT NULL,
    processed_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc'),
    CONSTRAINT pk_invoice_transactions_inbox PRIMARY KEY (consumer_name, event_id),
    CONSTRAINT uk_invoice_transactions_inbox_transaction UNIQUE (consumer_name, transaction_id)
);

CREATE INDEX idx_invoice_transactions_inbox_processed_at
    ON invoice_bank.transactions_inbox(processed_at);
