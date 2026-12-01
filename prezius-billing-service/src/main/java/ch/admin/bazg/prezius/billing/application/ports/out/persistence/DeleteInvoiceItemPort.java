package ch.admin.bazg.prezius.billing.application.ports.out.persistence;

import ch.admin.bazg.prezius.billing.domain.InvoiceItem;

public interface DeleteInvoiceItemPort {

    void delete(InvoiceItem invoiceItem);
}
