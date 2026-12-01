package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarInvoiceDocCreatedEvent;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SetExternalInvoiceDocumentIdUseCase;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class PajarInvoiceDocCreatedEventAdapter {

    private final SetExternalInvoiceDocumentIdUseCase setExternalInvoiceDocumentIdUseCase;
    private final PajarFilterService pajarFilterService;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PajarInvoiceDocCreatedEvent event) {
        final String externalInvoiceId = event.getPayload().getInvoiceId();
        final String externalInvoiceDocumentId = event.getPayload().getSourceId();
        if (pajarFilterService.shouldProcess(event.getPayload().getSalesOrdersRequestedBy())) {
            setExternalInvoiceDocumentIdUseCase.process(externalInvoiceId, externalInvoiceDocumentId);
        }
    }

}
