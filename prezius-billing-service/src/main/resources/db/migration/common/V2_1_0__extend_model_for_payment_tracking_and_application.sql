ALTER TABLE invoice ADD COLUMN IF NOT EXISTS status VARCHAR(200) default 'SALES_ORDER_CREATED';
ALTER TABLE invoice ADD COLUMN IF NOT EXISTS billable_kind VARCHAR(200) default 'ORDER';
ALTER TABLE invoice ADD COLUMN IF NOT EXISTS payment_tracking VARCHAR(200) default 'UNKNOWN';
ALTER TABLE invoice ADD COLUMN IF NOT EXISTS sales_order_created_at TIMESTAMP;
ALTER TABLE invoice ADD COLUMN IF NOT EXISTS paid_at TIMESTAMP;
ALTER TABLE invoice ADD COLUMN IF NOT EXISTS canceled_at TIMESTAMP;
ALTER TABLE invoice ADD COLUMN IF NOT EXISTS cancel_reason VARCHAR(500);
ALTER TABLE invoice ADD COLUMN IF NOT EXISTS payment_reminder_sent_at TIMESTAMP;
ALTER TABLE invoice ADD COLUMN IF NOT EXISTS payment_due_on DATE;
ALTER TABLE invoice ADD COLUMN IF NOT EXISTS version BIGINT default 1;

ALTER TABLE invoice_item ADD COLUMN IF NOT EXISTS billable_id UUID;
ALTER TABLE invoice_item ADD COLUMN IF NOT EXISTS billable_business_id VARCHAR;

ALTER TABLE billing ADD COLUMN IF NOT EXISTS billing_type VARCHAR;

CREATE INDEX IF NOT EXISTS index_invoice_item_billable_id ON invoice_item(billable_id);
CREATE INDEX IF NOT EXISTS index_invoice_item_billable_business_id ON invoice_item(billable_business_id);