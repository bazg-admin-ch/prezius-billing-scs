package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusOrderCreatedEvent;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateFeeUseCase;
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
class PreziusOrderCreatedEventAdapter {

    private final CreateFeeUseCase createFeeUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusOrderCreatedEvent event) {
        final String orderTypeString = event.getReferences().getOrderRef().getType();
        createFeeUseCase.process(
                OrderType.valueOf(orderTypeString),
                UUID.fromString(event.getReferences().getOrderRef().getOrderId()));
    }
}
