CREATE TABLE invoice_bank.operation
(
    id VARCHAR PRIMARY KEY DEFAULT uuid_generate_v4(),
    operation_type VARCHAR(50) NOT NULL,
    amount NUMERIC(18,2) NOT NULL,
    full_amount NUMERIC(18,2) NOT NULL,
    commission_percent NUMERIC(5,2) NOT NULL,
    commission_amount NUMERIC(18,2) DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc'),
    updated_at TIMESTAMP WITHOUT TIME ZONE DEFAULT (now() AT TIME ZONE 'utc')
);

CREATE TABLE invoice_bank.card_invoices
(
    id VARCHAR PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id VARCHAR NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc'),
    updated_at TIMESTAMP WITHOUT TIME ZONE DEFAULT (now() AT TIME ZONE 'utc'),
    deleted_at TIMESTAMP WITHOUT TIME ZONE,
    deleted_by VARCHAR(128),
    card_id VARCHAR(120) UNIQUE NOT NULL,
    card_type VARCHAR(50) NOT NULL,
    status VARCHAR(30) NOT NULL,
    invoice_number VARCHAR(50) UNIQUE NOT NULL,
    currency VARCHAR NOT NULL,
    balance NUMERIC(18,2) NOT NULL DEFAULT 0,
    spending_limit NUMERIC(18,2) NOT NULL,
    free_limit NUMERIC(18,2) NOT NULL,
    operation_id VARCHAR REFERENCES invoice_bank.operation(id)
);

CREATE TABLE invoice_bank.credit_invoices
(
    id VARCHAR PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id VARCHAR NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc'),
    updated_at TIMESTAMP WITHOUT TIME ZONE DEFAULT (now() AT TIME ZONE 'utc'),
    deleted_at TIMESTAMP WITHOUT TIME ZONE,
    deleted_by VARCHAR(128),
    card_id VARCHAR(120),
    credit_id VARCHAR(120) UNIQUE NOT NULL,
    credit_invoice_type VARCHAR(50) NOT NULL,
    status VARCHAR(30) NOT NULL,
    invoice_number VARCHAR(50) UNIQUE NOT NULL,
    currency VARCHAR NOT NULL,
    balance NUMERIC(18,2) NOT NULL DEFAULT 0,
    credit_limit NUMERIC(18,2) NOT NULL,
    available_credit NUMERIC(18,2) NOT NULL,
    used_amount NUMERIC(18,2) NOT NULL,
    operation_id VARCHAR REFERENCES invoice_bank.operation(id)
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
