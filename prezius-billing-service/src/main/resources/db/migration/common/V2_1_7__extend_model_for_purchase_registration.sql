alter table invoice add column if not exists send_payment_reminder boolean;

update invoice
set send_payment_reminder = case when billable_kind = 'APPLICATION' then true else false end
where send_payment_reminder is null;

alter table invoice alter column send_payment_reminder set default false;
alter table invoice alter column send_payment_reminder set not null;

alter table billing add column if not exists registration_fee_rubric varchar;
alter table billing add column if not exists surveillance_costs numeric(19,2) default 0.00;
alter table billing add column if not exists surveillance_fee_rubric varchar;

update billing
set registration_fee_rubric = case
    when registration_detail_type like '%#RESPONSIBILITY_MARK' then 'REGISTRATION_RENEWAL_MARK'
    when registration_detail_type like '%#INDIVIDUAL_MELTERS_MARK' then 'REGISTRATION_RENEWAL_MELTERS_LICENCE'
    when registration_detail_type like '%#INDIVIDUAL_MELTERS_LICENCE' then 'REGISTRATION_RENEWAL_MELTERS_LICENCE'
    when registration_detail_type like '%#PURCHASE_REGISTRATION' then 'PURCHASE_MELTING_GOODS'
    else registration_fee_rubric
end
where billing_type = 'APPLICATION'
  and registration_fee_rubric is null;
