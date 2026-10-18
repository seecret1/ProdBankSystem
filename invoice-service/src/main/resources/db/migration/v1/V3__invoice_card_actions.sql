CREATE TABLE invoice_bank.invoice_card_actions (
    id VARCHAR(64) PRIMARY KEY,
    invoice_id VARCHAR NOT NULL,
    card_id VARCHAR NOT NULL,
    user_id VARCHAR NOT NULL,
    action VARCHAR(32) NOT NULL,
    date_expiry DATE,
    status VARCHAR(32) NOT NULL,
    message VARCHAR(255)
);

CREATE TABLE invoice_bank.invoice_actions (
    id VARCHAR PRIMARY KEY,
    invoice_id VARCHAR NOT NULL,
    user_id VARCHAR NOT NULL,
    action VARCHAR(32) NOT NULL,
    previous_status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX invoice_actions_owner_history
    ON invoice_bank.invoice_actions(invoice_id, user_id, created_at DESC);
