ALTER TABLE delivery_bank.card_deliveries
    DROP CONSTRAINT IF EXISTS uk_card_deliveries_recipient;

CREATE UNIQUE INDEX IF NOT EXISTS uk_card_deliveries_active_recipient
    ON delivery_bank.card_deliveries (recipient_id)
    WHERE deleted = FALSE
      AND status NOT IN ('DELIVERED', 'FAILED', 'CANCELLED', 'NOT_COURIER');

ALTER TABLE delivery_bank_history.card_deliveries_history
    DROP CONSTRAINT IF EXISTS uk_card_deliveries_history_recipient_rev;
