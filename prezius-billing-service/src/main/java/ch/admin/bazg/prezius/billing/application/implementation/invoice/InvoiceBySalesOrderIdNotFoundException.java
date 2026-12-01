package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

import java.util.UUID;

class InvoiceBySalesOrderIdNotFoundException extends PreziusNotFoundException {

    private static final String MESSAGE = "Invoice for salesOrderId %s not found.";

    public InvoiceBySalesOrderIdNotFoundException(final UUID salesOrderId) {
        super(MESSAGE.formatted(salesOrderId));
    }
}
