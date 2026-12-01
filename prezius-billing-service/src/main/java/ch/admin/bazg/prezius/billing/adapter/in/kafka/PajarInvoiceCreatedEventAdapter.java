package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarInvoiceCreatedEvent;
import ch.admin.bazg.pajar.infrastructure.kafka.event.SalesDocument;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SetExternalInvoiceIdUseCase;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
class PajarInvoiceCreatedEventAdapter {

    private final SetExternalInvoiceIdUseCase setExternalInvoiceIdUseCase;
    private final PajarFilterService pajarFilterService;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PajarInvoiceCreatedEvent event) {
        final List<SetExternalInvoiceIdUseCase.InvoiceReference> invoiceReferences = event.getPayload().getSalesDocumentItems().stream()
                .map(this::toInvoiceReference)
                .toList();
        final String externalInvoiceId = event.getPayload().getInvoiceId();
        if (pajarFilterService.shouldProcess(event.getPayload().getSalesOrdersRequestedBy())) {
            setExternalInvoiceIdUseCase.process(invoiceReferences, externalInvoiceId);
        }
    }

    private SetExternalInvoiceIdUseCase.InvoiceReference toInvoiceReference(final SalesDocument salesDocument) {
        final String businessId = salesDocument.getPurchNoC() == null ? null : salesDocument.getPurchNoC().toString();
        return new SetExternalInvoiceIdUseCase.InvoiceReference(salesDocument.getSalesDocument(), businessId);
    }

}
