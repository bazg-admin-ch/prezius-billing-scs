alter table manual_billing_position add column if not exists cost_with_vat numeric (19,2) default 0.00;
alter table manual_billing_position add column if not exists vat_subject_amount numeric(19, 2) default 0.00;
alter table manual_billing_position add column if not exists vat_percent numeric (19,2) default 0.00;
alter table manual_billing_position add column if not exists vat_amount numeric(19, 2) default 0.00;