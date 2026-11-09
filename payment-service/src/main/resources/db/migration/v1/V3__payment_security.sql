ALTER TABLE payment_bank.payments
    ADD COLUMN confirmation_token_hash VARCHAR(64),
    ADD COLUMN confirmation_expires_at TIMESTAMP WITHOUT TIME ZONE;

CREATE TABLE payment_bank.payment_security_settings
(
    id VARCHAR PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id VARCHAR NOT NULL UNIQUE,
    transfer_confirmation_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    confirmation_threshold NUMERIC(18,2),
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc')
);

CREATE TABLE payment_bank_history.payment_security_settings_history
(
    id VARCHAR NOT NULL,
    rev BIGINT NOT NULL,
    revtype SMALLINT NOT NULL,
    user_id VARCHAR,
    transfer_confirmation_enabled BOOLEAN,
    confirmation_threshold NUMERIC(18,2),
    updated_at TIMESTAMP WITHOUT TIME ZONE,

    PRIMARY KEY (id, rev),
    CONSTRAINT fk_payment_security_settings_history_rev FOREIGN KEY (rev) REFERENCES payment_bank_history.revinfo (rev)
);
