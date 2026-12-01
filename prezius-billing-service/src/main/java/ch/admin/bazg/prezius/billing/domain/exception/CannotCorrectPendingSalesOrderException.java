package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

public class CannotCorrectPendingSalesOrderException extends PreziusBusinessLogicException {
    public CannotCorrectPendingSalesOrderException(final String message) {
        super(message);
    }

    public CannotCorrectPendingSalesOrderException(final String businessId, final String reason) {
        super("Invoice %s cannot be corrected: %s".formatted(businessId, reason));
    }
}
