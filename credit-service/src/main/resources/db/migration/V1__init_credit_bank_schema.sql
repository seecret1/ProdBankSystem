CREATE TABLE credit_bank.credits (
    id VARCHAR(255) PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL,
    trace_id VARCHAR(255) NOT NULL UNIQUE,
    invoice_id VARCHAR(255) UNIQUE,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE,
    updated_at TIMESTAMP WITH TIME ZONE,
    deleted_at TIMESTAMP WITH TIME ZONE,
    deleted_by VARCHAR(255),
    status VARCHAR(255) NOT NULL,
    credit_invoice_type VARCHAR(255) NOT NULL,
    currency VARCHAR(255) NOT NULL,
    credit_limit NUMERIC(38,2) NOT NULL,
    available_credit NUMERIC(38,2) NOT NULL,
    used_amount NUMERIC(38,2) NOT NULL
);