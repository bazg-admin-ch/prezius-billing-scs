create table fee
(
    id uuid not null,
    order_id varchar unique not null,
    on_site_control_hallmarking_fee_hours numeric(19,2) default 0.00,
    on_site_transfer_fee_hours numeric(19,2) default 0.00,
    transfer_fee_package_activated boolean default false,
    packing_fee_hours numeric(19,2) default 0.00,
    additional_contract_fee numeric(19,2) default 0.00,
    complaint_fee_hours numeric(19,2) default 0.00,
    primary key (id)
);

CREATE SEQUENCE IF NOT EXISTS invoice_number_sequence START WITH 1 INCREMENT 1;

create table invoice
(
    id uuid not null,
    business_id varchar(21) not null unique,
    creation_date timestamp not null,
    sequence_number bigint NOT NULL DEFAULT nextval('invoice_number_sequence'),
    business_partner varchar,
    intermediary_business_partner varchar,
    office varchar,
    primary key (id)
);

create table invoice_item
(
    id uuid not null,
    order_business_id varchar not null,
    invoice_id uuid,
    primary key (id)
);
