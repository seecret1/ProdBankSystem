CREATE TABLE notification_bank.delivery_outbox
(
    id VARCHAR(64) PRIMARY KEY,
    delivery_id VARCHAR(64) NOT NULL UNIQUE REFERENCES notification_bank.email_deliveries(id),
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_delivery_outbox_status_created ON notification_bank.delivery_outbox (status, created_at);
