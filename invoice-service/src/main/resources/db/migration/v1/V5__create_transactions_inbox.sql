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
