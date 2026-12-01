package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusOrderDeletedEvent;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.DeleteInvoiceItemUseCase;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Driven adapter for handling the Avro Command
 * - mapping of Event to Handler Input Parameters
 * - creating of idempotenceId
 */
@Component
@RequiredArgsConstructor
class PreziusOrderDeletedEventAdapter {

    private final DeleteInvoiceItemUseCase deleteInvoiceItemUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusOrderDeletedEvent event) {
        final var orderId = UUID.fromString(event.getReferences().getOrderReference().getOrderId());
        deleteInvoiceItemUseCase.process(orderId, BillableKind.ORDER);
    }
}
