package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.FinishInvoicingUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoicePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoicePort;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
@Transactional
class FinishInvoicingHandler implements FinishInvoicingUseCase {

    private final GetInvoicePort getInvoicePort;
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;
    private final StoreInvoicePort storeInvoicePort;

    @Override
    public void processInvoiceUploaded(final UUID invoiceId, final String preziusInputFileId) {
        final var uploadedInvoice = getInvoicePort.findById(invoiceId).orElseThrow(() -> new InvoiceByInvoiceIdNotFoundException(invoiceId));
        uploadedInvoice.recordInvoiceUploaded(preziusInputFileId);
        publishInvoicingFinishedEvents(uploadedInvoice);
        storeInvoicePort.store(uploadedInvoice);
        this.logFinished(uploadedInvoice);
    }

    @Override
    public void processSalesOrderCreated(final UUID salesOrderId, final String salesDocumentId) {
        getInvoicePort.findById(salesOrderId).ifPresentOrElse(
                createdInvoice -> {
                    createdInvoice.recordSalesOrderCreated(salesDocumentId);
                    publishInvoicingFinishedEvents(createdInvoice);
                    storeInvoicePort.store(createdInvoice);
                    this.logFinished(createdInvoice);
                },
                () -> {
                    final var correctionInvoice = getInvoicePort.findByCorrectionSalesOrderId(salesOrderId)
                                                                .orElseThrow(() -> new InvoiceBySalesOrderIdNotFoundException(salesOrderId));
                    correctionInvoice.recordCorrectionSalesOrderCreated(salesDocumentId);
                    storeInvoicePort.store(correctionInvoice);
                    log.info("Correction for invoice id {} with salesOrderId {} created successfully", correctionInvoice.getId(), salesOrderId);
                });
    }

    private void publishInvoicingFinishedEvents(final Invoice createdInvoice) {
        createdInvoice.getInvoiceItems().forEach(
                invoiceItem -> publishTransactionalEventsPort.publishInvoicingFinishedEvent(invoiceItem.getBillableBusinessId()));
    }

    private void logFinished(final Invoice finishedInvoice) {
        final List<String> orderBusinessIds = Optional.ofNullable(finishedInvoice.getInvoiceItems()).orElse(List.of())
                                                      .stream()
                                                      .map(InvoiceItem::getBillableBusinessId)
                                                      .toList();
        log.info("Invoice was finished with id {} and businessId {}, contains orders {}", finishedInvoice.getId(), finishedInvoice.getBusinessId(), orderBusinessIds);
    }
}
