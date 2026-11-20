CREATE SEQUENCE person_bank.recipient_event_version_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE person_bank.recipient_events_outbox
(
    id VARCHAR PRIMARY KEY,
    aggregate_key VARCHAR NOT NULL,
    event_version BIGINT NOT NULL,
    topic VARCHAR NOT NULL,
    payload JSONB NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc'),
    processed_at TIMESTAMP WITHOUT TIME ZONE,
    publishing_at TIMESTAMP WITHOUT TIME ZONE,
    retry_count INT NOT NULL DEFAULT 0,
    error_message VARCHAR
);

CREATE INDEX idx_recipient_events_outbox_unprocessed ON person_bank.recipient_events_outbox(event_version) WHERE processed_at IS NULL;
