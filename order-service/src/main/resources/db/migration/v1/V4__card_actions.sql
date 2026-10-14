CREATE TABLE order_bank.orders_card_action (
    id VARCHAR(64) PRIMARY KEY,
    order_id VARCHAR NOT NULL REFERENCES order_bank.orders_card(id),
    card_id VARCHAR NOT NULL,
    invoice_id VARCHAR NOT NULL,
    user_id VARCHAR NOT NULL,
    card_type VARCHAR(32) NOT NULL,
    action VARCHAR(32) NOT NULL CHECK (action IN ('BLOCKED', 'FREEZING', 'EXTENDING')),
    date_expiry DATE,
    stage VARCHAR(32) NOT NULL CHECK (stage IN ('CHECKING', 'INVOICE_PENDING', 'CARD_PENDING', 'DONE')),
    status VARCHAR(32) NOT NULL CHECK (status IN ('PENDING', 'SUCCESS', 'ERROR', 'REJECTED')),
    message VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX orders_card_action_pending_idx ON order_bank.orders_card_action(created_at) WHERE stage <> 'DONE';
CREATE INDEX orders_card_action_card_idx ON order_bank.orders_card_action(card_id);
