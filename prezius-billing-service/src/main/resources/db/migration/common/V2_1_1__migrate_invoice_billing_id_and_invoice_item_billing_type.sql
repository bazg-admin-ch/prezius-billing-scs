UPDATE invoice_item
SET billable_id = order_id,
    billable_business_id = order_business_id
WHERE billable_id IS NULL
   OR billable_business_id IS NULL;

UPDATE billing
SET billing_type = 'HALLMARKING_ORDER'
WHERE type = 'HALLMARKING'
  AND billing_type IS NULL;

UPDATE billing
SET billing_type = 'ANALYSIS_ORDER'
WHERE type = 'ANALYSIS'
  AND billing_type IS NULL;

ALTER TABLE billing ADD COLUMN IF NOT EXISTS registration_detail_type varchar;
ALTER TABLE billing ADD COLUMN IF NOT EXISTS registration_costs numeric(19,2) default 0.00;
