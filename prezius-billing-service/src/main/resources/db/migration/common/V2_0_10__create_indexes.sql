CREATE INDEX IF NOT EXISTS index_invoice_business_id ON invoice (business_id);
CREATE INDEX IF NOT EXISTS index_invoice_creation_date ON invoice (creation_date);
CREATE INDEX IF NOT EXISTS index_invoice_office ON invoice (office);
CREATE INDEX IF NOT EXISTS index_invoice_business_partner ON invoice (business_partner);
CREATE INDEX IF NOT EXISTS index_invoice_intermediary_business_partner ON invoice (intermediary_business_partner);
