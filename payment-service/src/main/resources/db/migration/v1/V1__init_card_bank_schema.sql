CREATE TABLE payment_bank.payments
(
    id VARCHAR PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id VARCHAR NOT NULL,
    source_invoice_id VARCHAR NOT NULL,
    destination_invoice_id VARCHAR,
    amount NUMERIC(18,2) NOT NULL,
    currency VARCHAR NOT NULL,
    payment_type VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc')
);

CREATE TABLE payment_bank.recipient_users
(
    user_id VARCHAR PRIMARY KEY,
    phone_lookup_key VARCHAR(64) UNIQUE,
    active BOOLEAN NOT NULL DEFAULT FALSE,
    event_version BIGINT NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc')
);

CREATE TABLE payment_bank.recipient_invoices
(
    id VARCHAR PRIMARY KEY,
    user_id VARCHAR NOT NULL,
    currency VARCHAR(3) NOT NULL,
    primary_invoice_id VARCHAR,
    active BOOLEAN NOT NULL DEFAULT FALSE,
    event_version BIGINT NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc'),
    CONSTRAINT uk_recipient_invoices_user_currency UNIQUE (user_id, currency)
);

CREATE TABLE payment_bank.recipient_cards
(
    card_id VARCHAR PRIMARY KEY,
    card_lookup_key VARCHAR(64) UNIQUE NOT NULL,
    invoice_id VARCHAR,
    active BOOLEAN NOT NULL DEFAULT FALSE,
    date_expiry DATE,
    event_version BIGINT NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT (now() AT TIME ZONE 'utc')
);

CREATE INDEX idx_recipient_users_phone_active ON payment_bank.recipient_users(phone_lookup_key) WHERE active = TRUE;

CREATE INDEX idx_recipient_invoices_user_currency_active ON payment_bank.recipient_invoices(user_id, currency) WHERE active = TRUE;

CREATE INDEX idx_recipient_cards_lookup_active
    ON payment_bank.recipient_cards(card_lookup_key, date_expiry) WHERE active = TRUE;
