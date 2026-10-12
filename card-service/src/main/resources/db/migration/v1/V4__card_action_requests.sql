CREATE TABLE card_bank.card_action_requests (
    id VARCHAR(64) PRIMARY KEY,
    card_id VARCHAR NOT NULL,
    invoice_id VARCHAR NOT NULL,
    user_id VARCHAR NOT NULL,
    card_type VARCHAR(32) NOT NULL,
    action VARCHAR(32) NOT NULL CHECK (action IN ('BLOCKED', 'FREEZING', 'EXTENDING')),
    date_expiry DATE,
    status VARCHAR(32) NOT NULL CHECK (status IN ('PENDING', 'SUCCESS', 'ERROR', 'REJECTED')),
    message VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE UNIQUE INDEX card_action_request_pending_idx ON card_bank.card_action_requests(card_id) WHERE status = 'PENDING';
