package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarSalesOrderCreatedEvent;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.FinishInvoicingUseCase;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class PajarSalesOrderCreatedEventAdapter {

    private final FinishInvoicingUseCase finishInvoicingUseCase;
    private final PajarFilterService pajarFilterService;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PajarSalesOrderCreatedEvent event) {
        final String salesOrderRequestId = event.getPayload().getSalesOrderRequestId();
        if (pajarFilterService.shouldProcess(event.getPayload().getSalesOrderRequestedBy())) {
            finishInvoicingUseCase.processSalesOrderCreated(UUID.fromString(salesOrderRequestId), event.getPayload().getSalesdocument());
        }
    }

}
