ALTER TABLE delivery_bank.card_deliveries ADD COLUMN trace_id varchar(255);
CREATE UNIQUE INDEX card_deliveries_trace_id_idx ON delivery_bank.card_deliveries (trace_id);
