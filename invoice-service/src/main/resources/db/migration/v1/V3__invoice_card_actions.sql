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
