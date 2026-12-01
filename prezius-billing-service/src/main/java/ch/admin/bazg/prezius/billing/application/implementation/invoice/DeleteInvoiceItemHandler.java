package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.DeleteInvoiceItemUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.DeleteInvoiceItemPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.DeleteInvoicePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoiceItemPort;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
@Transactional
class DeleteInvoiceItemHandler implements DeleteInvoiceItemUseCase {

    private final GetInvoiceItemPort getInvoiceItemPort;
    private final DeleteInvoiceItemPort deleteInvoiceItemPort;
    private final DeleteInvoicePort deleteInvoicePort;

    @Override
    public void process(final UUID billableId, final BillableKind billableKind) {
        final Optional<InvoiceItem> foundOptionalInvoiceItem = getInvoiceItemPort.getByBillableIdAndKind(billableId, billableKind);
        if(foundOptionalInvoiceItem.isEmpty()){
            log.info("InvoiceItem not found by billableBusinessId %s".formatted(billableId));
            return;
        }

        final InvoiceItem foundInvoiceItem = foundOptionalInvoiceItem.get();
        final Invoice correspondingInvoice = foundInvoiceItem.getInvoice();

        deleteInvoiceItemPort.delete(foundInvoiceItem);

        if (this.invoiceItemsAreEmpty(correspondingInvoice) && !correspondingInvoice.isCorrectionOrCanceled()) {
            deleteInvoicePort.deleteIfNoItems(correspondingInvoice);
            log.info("InvoiceItem %s with Invoice %s of billable %s got deleted".formatted(foundInvoiceItem.getId(), correspondingInvoice.getId(), billableId));
        } else {
            log.info("InvoiceItem %s of billableId %s got deleted".formatted(foundInvoiceItem.getId(), billableId));
        }
    }

    private boolean invoiceItemsAreEmpty(final Invoice invoice) {
        return invoice != null && invoice.getInvoiceItems().isEmpty();
    }
}
