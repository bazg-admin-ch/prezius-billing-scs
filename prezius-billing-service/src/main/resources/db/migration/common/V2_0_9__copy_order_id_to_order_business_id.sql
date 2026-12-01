UPDATE fee SET order_business_id = order_id;
ALTER TABLE fee ALTER COLUMN order_business_id SET NOT NULL;
ALTER TABLE fee ALTER COLUMN order_id DROP NOT NULL;