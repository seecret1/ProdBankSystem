CREATE TABLE card_bank.card_security
(
    id VARCHAR PRIMARY KEY DEFAULT uuid_generate_v4(),
    card_id VARCHAR NOT NULL UNIQUE REFERENCES card_bank.cards(id),
    pin_hash VARCHAR(100),
    require_pin_for_payment BOOLEAN NOT NULL DEFAULT FALSE,
    failed_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMP WITHOUT TIME ZONE,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc')
);

CREATE TABLE card_bank_history.card_security_history
(
    id VARCHAR NOT NULL,
    rev BIGINT NOT NULL,
    revtype SMALLINT NOT NULL,
    card_id VARCHAR,
    require_pin_for_payment BOOLEAN,
    failed_attempts INT,
    locked_until TIMESTAMP WITHOUT TIME ZONE,
    updated_at TIMESTAMP WITHOUT TIME ZONE,

    PRIMARY KEY (id, rev),
    CONSTRAINT fk_card_security_history_rev
        FOREIGN KEY (rev) REFERENCES card_bank_history.revinfo (rev)
);

CREATE TABLE card_bank.card_operation_authorizations
(
    id VARCHAR PRIMARY KEY DEFAULT uuid_generate_v4(),
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    card_id VARCHAR NOT NULL REFERENCES card_bank.cards(id),
    user_id VARCHAR NOT NULL,
    operation_type VARCHAR(32) NOT NULL,
    amount NUMERIC(18,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    expires_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    used_at TIMESTAMP WITHOUT TIME ZONE,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc')
);

CREATE INDEX idx_card_authorizations_expiry ON card_bank.card_operation_authorizations(expires_at);
