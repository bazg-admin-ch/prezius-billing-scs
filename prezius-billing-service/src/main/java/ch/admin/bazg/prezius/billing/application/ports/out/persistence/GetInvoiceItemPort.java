package ch.admin.bazg.prezius.billing.application.ports.out.persistence;

import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GetInvoiceItemPort {

    Optional<InvoiceItem> getByBillableIdAndKind(UUID billableId, BillableKind billableKind);
    List<InvoiceItem> getAllByInvoiceIsNullAndCreatedAtIsLessThanEqual(LocalDateTime end);
}
