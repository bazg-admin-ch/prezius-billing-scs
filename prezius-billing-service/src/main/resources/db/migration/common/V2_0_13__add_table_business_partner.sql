CREATE TABLE IF NOT EXISTS business_partner
(
    id                              varchar      NOT NULL,
    name                            varchar      NOT NULL,
    control_office_group            varchar      NOT NULL,
    address_street                  varchar,
    address_number                  varchar,
    address_zip_code                varchar,
    address_city                    varchar,
    address_country                 varchar,
    phone_number                    varchar,
    email                           varchar,
    correspondence_language         varchar,
    primary key (id)
);
