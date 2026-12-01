alter table billing add column if not exists type varchar not null default 'HALLMARKING';
alter table billing add column if not exists analysis_type varchar;
alter table billing add column if not exists analysis_option varchar;
alter table billing add column if not exists client_reference varchar;

alter table invoice add column if not exists sales_document_id varchar;
alter table invoice add column if not exists external_invoice_id varchar;
alter table invoice add column if not exists external_invoice_document_id varchar;

create table if not exists analysis_billing_position
(
    id                  uuid not null,
    position_number     integer not null,
    description         varchar,
    creation_date       timestamp,
    price_per_piece     numeric(19,2) default 0.00,
    price               numeric(19,2) default 0.00,
    billing_id          uuid not null,
    primary key (id),
    foreign key (billing_id) REFERENCES billing(id)
    );

create table if not exists analysis_fee
(
    id                  uuid not null,
    order_id            uuid not null,
    order_business_id   varchar not null,
    packing_fee_hours numeric(19,2) default 0.00,
    creation_date       timestamp,
    primary key (id)
);

create index if not exists index_invoice_item_order_id on invoice_item (order_id);
create index if not exists index_analysis_fee_order_id on analysis_fee (order_id);
create index if not exists index_hallmarking_billing_position_billing_id on billing_position (billing_id);
create index if not exists index_analysis_billing_position_billing_id on analysis_billing_position (billing_id);