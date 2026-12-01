package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

import java.util.UUID;

public class InvoiceItemByBillableIdNotFoundException extends PreziusNotFoundException {

    private static final String MESSAGE = "InvoiceItem not found by billableId %s and billableKind %s";

    public InvoiceItemByBillableIdNotFoundException(final UUID billableId, final BillableKind billableKind) {
        super(MESSAGE.formatted(billableId, billableKind));
    }
}
