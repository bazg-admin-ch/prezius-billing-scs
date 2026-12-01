UPDATE invoice_item SET created_at = now() WHERE created_at IS NULL;

ALTER TABLE invoice_item ALTER COLUMN created_at SET NOT NULL;
