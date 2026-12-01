package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

public class CannotCorrectCanceledInvoiceException extends PreziusBusinessLogicException {
    public CannotCorrectCanceledInvoiceException(final String businessId, final String reason) {
        super("Invoice %s cannot be corrected: %s".formatted(businessId, reason));
    }
}
