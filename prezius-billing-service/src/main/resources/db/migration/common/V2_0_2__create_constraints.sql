alter table invoice_item add constraint fk_invoice foreign key(invoice_id) references invoice(id);
