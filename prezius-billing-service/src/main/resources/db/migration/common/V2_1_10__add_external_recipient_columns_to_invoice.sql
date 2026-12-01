alter table invoice add column external_recipient_name varchar(40);
alter table invoice add column external_recipient_address_street varchar(40);
alter table invoice add column external_recipient_address_street_number varchar(10);
alter table invoice add column external_recipient_city varchar(40);
alter table invoice add column external_recipient_zip_code varchar(10);
alter table invoice add column external_recipient_country varchar(2);
alter table invoice add column external_recipient_correspondence_language varchar(2);
