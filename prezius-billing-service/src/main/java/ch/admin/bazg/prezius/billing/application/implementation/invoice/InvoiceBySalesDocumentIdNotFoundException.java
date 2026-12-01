package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

class InvoiceBySalesDocumentIdNotFoundException extends PreziusNotFoundException {

    private static final String MESSAGE = "Invoice with salesDocumentId %s not found.";

    public InvoiceBySalesDocumentIdNotFoundException(final String orderBusinessId) {
        super(MESSAGE.formatted(orderBusinessId));
    }

}
