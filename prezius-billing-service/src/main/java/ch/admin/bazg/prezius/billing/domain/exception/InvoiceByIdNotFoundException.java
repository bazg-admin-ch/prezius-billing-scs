package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

import java.util.UUID;

public class InvoiceByIdNotFoundException extends PreziusNotFoundException {

    private static final String MESSAGE = "Invoice not found by id %s";

    public InvoiceByIdNotFoundException(final UUID invoiceId) {
        super(MESSAGE.formatted(invoiceId));
    }
}
