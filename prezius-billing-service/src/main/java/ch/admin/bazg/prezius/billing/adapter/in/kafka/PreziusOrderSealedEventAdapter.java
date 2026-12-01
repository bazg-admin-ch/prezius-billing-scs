package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusOrderSealedEvent;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateInvoiceItemForOrderUseCase;
import ch.admin.bazg.prezius.common.domain.order.OrderType;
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
class PreziusOrderSealedEventAdapter {

    private final CreateInvoiceItemForOrderUseCase createInvoiceItemForOrderUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusOrderSealedEvent event) {
        final String orderTypeString = event.getReferences().getOrderRef().getType();
        createInvoiceItemForOrderUseCase.process(
                OrderType.valueOf(orderTypeString),
                UUID.fromString(event.getReferences().getOrderRef().getOrderId()));
    }
}
