package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

public class CannotCorrectNonManualInvoiceException extends PreziusBusinessLogicException {

    public CannotCorrectNonManualInvoiceException(final String businessId, final BillableKind billableKind) {
        super("Invoice %s of kind %s cannot be canceled by a user, only manual invoices can".formatted(businessId, billableKind));
    }
}
