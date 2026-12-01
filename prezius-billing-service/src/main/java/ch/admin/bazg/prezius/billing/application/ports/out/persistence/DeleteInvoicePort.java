package ch.admin.bazg.prezius.billing.application.ports.out.persistence;

import ch.admin.bazg.prezius.billing.domain.Invoice;

public interface DeleteInvoicePort {

    void deleteIfNoItems(Invoice invoice);
}
