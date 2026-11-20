CREATE TABLE transaction_bank.transactions_inbox
(
    consumer_name VARCHAR NOT NULL,
    event_id VARCHAR NOT NULL,
    payment_id VARCHAR NOT NULL,
    processed_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc'),
    PRIMARY KEY (consumer_name, event_id)
);

CREATE INDEX idx_transactions_inbox_processed_at
    ON transaction_bank.transactions_inbox(processed_at);
