package ch.admin.bazg.prezius.billing.application.ports.out.persistence;

import ch.admin.bazg.prezius.billing.domain.Invoice;

import java.util.List;

public interface StoreInvoicePort {

    Invoice store(Invoice invoice);

    Invoice storeCorrection(Invoice invoice);

    List<Invoice> storeAll(List<Invoice> invoices);
}
