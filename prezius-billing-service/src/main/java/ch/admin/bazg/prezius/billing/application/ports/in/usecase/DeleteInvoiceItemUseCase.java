package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import ch.admin.bazg.prezius.billing.domain.BillableKind;

import java.util.UUID;

public interface DeleteInvoiceItemUseCase {

    void process(UUID billableId, BillableKind billableKind);

}
