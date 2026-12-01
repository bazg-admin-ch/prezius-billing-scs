package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceItemRepository extends JpaRepository<InvoiceItem, UUID> {
    List<InvoiceItem> getAllByInvoiceIsNullAndCreatedAtIsLessThanEqual(LocalDateTime end);

    Optional<InvoiceItem> findByBillableIdAndBilling_billingTypeIn(UUID billableId, List<Billing.BillingType> billingTypes);
}
