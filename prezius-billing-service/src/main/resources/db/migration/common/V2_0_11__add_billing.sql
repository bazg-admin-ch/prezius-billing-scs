CREATE TABLE billing
(
    ID uuid not null,
    ACCEPTANCE_FEE numeric(19,2) default 0.00,
    SHIPPING_FEE numeric(19,2) default 0.00,
    ON_SITE_CONTROL_HALLMARKING_FEE numeric(19,2) default 0.00,
    ON_SITE_TRANSFER_FEE numeric(19,2) default 0.00,
    TRANSFER_FEE numeric(19,2) default 0.00,
    PACKING_FEE numeric(19,2) default 0.00,
    COMPLAINT_CONTROL_FEE numeric(19,2) default 0.00,
    ADDITIONAL_CONTRACT_FEE numeric(19,2) default 0.00,
    TOTAL_COST_NO_VAT numeric(19,2) default 0.00,
    TOTAL_COST_WITH_VAT numeric(19,2) default 0.00,
    VAT_SUBJECT_AMOUNT numeric(19,2) default 0.00,
    VAT_PERCENT numeric(19,2) default 0.00,
    VAT_AMOUNT numeric(19,2) default 0.00,
    INVOICE_ITEM_ID uuid unique not null,
    PRIMARY KEY (ID),
    FOREIGN KEY (INVOICE_ITEM_ID) REFERENCES invoice_item(ID)
);

CREATE TABLE billing_position
(
    ID uuid not null,
    POSITION_NUMBER integer not null,
    GOODS_TYPE text,
    CATEGORY text,
    SILVER boolean not null,
    GOLD boolean not null,
    PLATINUM boolean not null,
    PALLADIUM boolean not null,
    FINENESS text,
    BATCH_COUNT integer not null,
    PIECE_COUNT integer not null,
    CLIENT_REFERENCE text,
    HALLMARKING_METHOD text,
    PRICE_PER_PIECE numeric(19,2) default 0.00,
    PRICE numeric(19,2) default 0.00,
    BILLING_ID uuid not null,
    PRIMARY KEY (ID),
    FOREIGN KEY (BILLING_ID) REFERENCES billing(ID)
);

CREATE INDEX IF NOT EXISTS index_invoice_item_order_business_id ON invoice_item(ORDER_BUSINESS_ID);

ALTER TABLE invoice_item ADD COLUMN IF NOT EXISTS office VARCHAR;
ALTER TABLE invoice_item ADD COLUMN IF NOT EXISTS business_partner VARCHAR;
ALTER TABLE invoice_item ADD COLUMN IF NOT EXISTS intermediary_business_partner VARCHAR;

