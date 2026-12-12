package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

public class InvoiceVersionConflictException extends PreziusBusinessLogicException {

    private static final String TEMPLATE_MESSAGE = "Invoice version %d does not match current version %d.";

    public InvoiceVersionConflictException(final long expectedVersion, final long actualVersion) {
        super(TEMPLATE_MESSAGE.formatted(expectedVersion, actualVersion));
    }
}
