ALTER TABLE invoice_item ADD CONSTRAINT invoice_item__order_business_id__unique UNIQUE (order_business_id);
