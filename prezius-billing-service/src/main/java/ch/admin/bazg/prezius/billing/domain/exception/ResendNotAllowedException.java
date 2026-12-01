package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

public class ResendNotAllowedException extends PreziusBusinessLogicException {
    public ResendNotAllowedException(final String businessId, final String reason) {
        super("Invoice %s cannot be resent: %s".formatted(businessId, reason));
    }
}
