CREATE TABLE notification_bank.notifications
(
    id VARCHAR(64) PRIMARY KEY,
    event_id VARCHAR(64) NOT NULL UNIQUE,
    user_id VARCHAR(64) NOT NULL,
    type VARCHAR(64) NOT NULL,
    title VARCHAR(255) NOT NULL,
    body TEXT NOT NULL,
    payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    read_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_notifications_user_created ON notification_bank.notifications (user_id, created_at DESC);

CREATE INDEX idx_notifications_user_unread ON notification_bank.notifications (user_id, created_at DESC) WHERE read_at IS NULL;
