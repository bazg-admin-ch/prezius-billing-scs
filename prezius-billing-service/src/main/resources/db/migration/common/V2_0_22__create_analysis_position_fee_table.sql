create table if not exists analysis_position_fee
(
    id                  uuid not null,
    analysis_fee_id     uuid not null,
    position_id         uuid not null,
    override_price numeric(19,2) default null,
    primary key (id),
    foreign key (analysis_fee_id) REFERENCES analysis_fee(id)
    );

create index if not exists index_analysis_position_fee_position_id on analysis_position_fee (position_id);
create index if not exists index_analysis_position_fee_fee_id on analysis_position_fee (analysis_fee_id);