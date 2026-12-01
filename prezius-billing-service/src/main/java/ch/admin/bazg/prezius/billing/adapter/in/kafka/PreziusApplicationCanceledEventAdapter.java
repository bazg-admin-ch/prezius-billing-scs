package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.billing.application.exception.CorrectionBusinessIdCollisionException;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CancelSingleInvoiceUseCase;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.event.application.canceled.v1.PreziusApplicationCanceledEvent;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class PreziusApplicationCanceledEventAdapter {

    private final CancelSingleInvoiceUseCase cancelSingleInvoiceUseCase;

    @Retryable(retryFor = CorrectionBusinessIdCollisionException.class, maxAttempts = 3)
    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusApplicationCanceledEvent event) {
        final UUID applicationId = UUID.fromString(event.getReferences().getApplicationReference().getApplicationId());
        final boolean accepted = event.getReferences().getApplicationReference().getAccepted();

        if (accepted) {
            cancelSingleInvoiceUseCase.processByBillableId(applicationId, BillableKind.APPLICATION, event.getClass().getSimpleName());
        }

    }

}
