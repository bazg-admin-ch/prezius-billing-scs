package ch.admin.bazg.prezius.billing.application.ports.out.persistence;

import ch.admin.bazg.prezius.billing.domain.InvoiceItem;

public interface StoreInvoiceItemPort {

    InvoiceItem store(InvoiceItem invoiceItem);
}
