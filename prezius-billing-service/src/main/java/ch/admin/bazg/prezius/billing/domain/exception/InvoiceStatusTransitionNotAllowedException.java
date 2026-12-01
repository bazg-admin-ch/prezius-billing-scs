package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.UUID;

public class InvoiceStatusTransitionNotAllowedException extends PreziusBusinessLogicException {

    private static final String MESSAGE = "Invoice %s with status %s cannot transition to %s";

    public InvoiceStatusTransitionNotAllowedException(
            final UUID invoiceId,
            final InvoiceStatus originalStatus,
            final InvoiceStatus targetStatus) {
        super(MESSAGE.formatted(invoiceId, originalStatus, targetStatus));
    }
}
