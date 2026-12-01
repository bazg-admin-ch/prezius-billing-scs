package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.prezius.event.invoice.BillableKind;

final class InvoiceEventBillableKindMapper {

    private InvoiceEventBillableKindMapper() {
    }

    static BillableKind map(final ch.admin.bazg.prezius.billing.domain.BillableKind billableKind) {
        return switch (billableKind) {
            case ORDER -> BillableKind.ORDER;
            case APPLICATION -> BillableKind.APPLICATION;
            case REGISTRATION -> BillableKind.REGISTRATION;
            case MANUAL -> BillableKind.MANUAL;
        };
    }
}
