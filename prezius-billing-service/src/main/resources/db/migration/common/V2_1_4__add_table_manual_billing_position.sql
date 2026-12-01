create table if not exists manual_billing_position
(
    id                  uuid not null,
    fee_rubric          varchar not null,
    position_number     integer not null,
    cost_no_vat         numeric(19,2) default 0.00,
    billing_id          uuid not null,
    primary key (id),
    foreign key (billing_id) REFERENCES billing(id)
);