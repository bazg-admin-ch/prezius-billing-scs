package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusComplaintUpdatedEvent;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.UpdateComplaintFeeHoursUseCase;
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
class PreziusComplaintUpdatedEventAdapter {

    private final UpdateComplaintFeeHoursUseCase updateComplaintFeeHoursUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusComplaintUpdatedEvent event) {
        updateComplaintFeeHoursUseCase.process(UUID.fromString(event.getReferences().getOrderRef().getOrderId()));
    }
}
