package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

class InvoiceByExternalInvoiceIdNotFoundException extends PreziusNotFoundException {

    private static final String MESSAGE = "Invoice with externalInvoiceId %s not found.";

    public InvoiceByExternalInvoiceIdNotFoundException(final String orderBusinessId) {
        super(MESSAGE.formatted(orderBusinessId));
    }
}
