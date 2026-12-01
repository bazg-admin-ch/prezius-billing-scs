ALTER TABLE invoice_item ALTER COLUMN billable_id SET NOT NULL;
ALTER TABLE invoice_item ALTER COLUMN billable_business_id SET NOT NULL;
ALTER TABLE billing ALTER COLUMN billing_type SET NOT NULL;

ALTER TABLE invoice_item ALTER COLUMN order_id DROP NOT NULL;
ALTER TABLE invoice_item ALTER COLUMN order_business_id DROP NOT NULL;
ALTER TABLE billing ALTER COLUMN type DROP NOT NULL;