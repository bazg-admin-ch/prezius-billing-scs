alter table invoice add column correction_sales_order_request_id uuid;
alter table invoice add column correction_business_id varchar(21);
alter table invoice add column correction_sap_sales_order_id varchar;
alter table invoice add column correction_sales_order_created_at timestamp;
alter table invoice add column correction_status varchar;
alter table invoice add column correction_referenced_sap_sales_order_id varchar;
alter table invoice add column position_correction_snapshot json;

alter table invoice add constraint uk_invoice_correction_business_id unique (correction_business_id);

update invoice set correction_sales_order_request_id = correction_sales_order_id where correction_sales_order_id is not null;
