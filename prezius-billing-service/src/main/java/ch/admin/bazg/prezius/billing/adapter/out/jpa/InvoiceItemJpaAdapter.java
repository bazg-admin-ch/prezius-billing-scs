package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.application.ports.out.persistence.DeleteInvoiceItemPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoiceItemPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoiceItemPort;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Transactional
class InvoiceItemJpaAdapter implements DeleteInvoiceItemPort, GetInvoiceItemPort, StoreInvoiceItemPort {

    private final InvoiceItemRepository invoiceItemRepository;
    private final InvoiceRepository invoiceRepository;

    @Override
    @TransactionalReadReplica
    public List<InvoiceItem> getAllByInvoiceIsNullAndCreatedAtIsLessThanEqual(final LocalDateTime cutoffDate) {
        return invoiceItemRepository.getAllByInvoiceIsNullAndCreatedAtIsLessThanEqual(cutoffDate);
    }

    @Override
    public void delete(final InvoiceItem invoiceItem) {
        Optional.ofNullable(invoiceItem.getInvoice()).ifPresent(invoice -> {
            invoice.getInvoiceItems().removeIf(item -> item.getId().equals(invoiceItem.getId()));
            invoiceRepository.save(invoice);
        });
        invoiceItemRepository.delete(invoiceItem);
    }

    @Override
    @TransactionalReadReplica
    public Optional<InvoiceItem> getByBillableIdAndKind(final UUID billableId, final BillableKind billableKind) {
        return invoiceItemRepository.findByBillableIdAndBilling_billingTypeIn(billableId, Billing.BillingType.findAllByBillableKind(billableKind));
    }

    @Override
    public InvoiceItem store(final InvoiceItem invoiceItem) {
        if (invoiceItem.getBilling() != null) {
            this.prepareBilling(invoiceItem);
        }
        return invoiceItemRepository.save(invoiceItem);
    }

    private void prepareBilling(final InvoiceItem invoiceItem) {
        final Billing billing = invoiceItem.getBilling();
        billing.updateInvoiceItem(invoiceItem);
        billing.getBillingPositions().forEach(billingPosition -> billingPosition.updateBilling(billing));
    }
}
