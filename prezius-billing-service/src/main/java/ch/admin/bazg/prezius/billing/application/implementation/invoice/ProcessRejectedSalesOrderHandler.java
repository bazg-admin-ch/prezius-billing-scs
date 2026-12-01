package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.ProcessRejectedSalesOrderUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoicePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoicePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
@Transactional
class ProcessRejectedSalesOrderHandler implements ProcessRejectedSalesOrderUseCase {

    private final GetInvoicePort getInvoicePort;
    private final StoreInvoicePort storeInvoicePort;

    @Override
    public void process(final Input input) {
        final UUID salesOrderRequestId = input.salesOrderRequestId();
        getInvoicePort.findById(salesOrderRequestId).ifPresentOrElse(
                invoice -> {
                    invoice.recordSalesOrderRejected();
                    storeInvoicePort.store(invoice);
                    log.error("InvoicingSalesOrderRejectedEvent: creation of an invoice with id {} was rejected.", salesOrderRequestId);
                    logItems(input, salesOrderRequestId);
                }, () -> {
                    final var correctionInvoice = getInvoicePort.findByCorrectionSalesOrderId(input.salesOrderRequestId())
                            .orElseThrow(() -> new InvoiceBySalesOrderIdNotFoundException(input.salesOrderRequestId()));
                    correctionInvoice.recordCorrectionSalesOrderRejected();
                    storeInvoicePort.store(correctionInvoice);
                    log.error("InvoicingSalesOrderRejectedEvent: creation of a correction invoice with id {} was rejected.", correctionInvoice.getId());
                    logItems(input, salesOrderRequestId);
                });
    }

    private static void logItems(final Input input, final UUID salesOrderRequestId) {
        input.items().forEach(
                item -> log.warn("Creation of an invoice with id {} was rejected. Item with id {} and message {}",
                        salesOrderRequestId,
                        item.id(), item.message()));
    }
}
