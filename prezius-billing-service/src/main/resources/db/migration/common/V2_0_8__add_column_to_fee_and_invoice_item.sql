ALTER TABLE fee ADD COLUMN IF NOT EXISTS order_business_id varchar(255) unique ;
ALTER TABLE invoice_item ADD COLUMN IF NOT EXISTS order_id uuid;