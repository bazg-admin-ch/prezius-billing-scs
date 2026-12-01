package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

import java.util.UUID;

class InvoiceByInvoiceIdNotFoundException extends PreziusNotFoundException {

    private static final String MESSAGE = "Invoice with id %s not found.";

    public InvoiceByInvoiceIdNotFoundException(final UUID id) {
        super(MESSAGE.formatted(id));
    }
}
