package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusFileUploadedEvent;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.FinishInvoicingUseCase;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Driven adapter for handling the Avro Event
 * - mapping of Event to Handler Input Parameters
 * - idempotence handling
 */
@Component
@RequiredArgsConstructor
@Slf4j
class PreziusFileUploadedEventAdapter {

    private final FinishInvoicingUseCase finishInvoicingUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusFileUploadedEvent event) {
        if (event.getPayload().getIsInvoice()) {
            finishInvoicingUseCase.processInvoiceUploaded(UUID.fromString(event.getPayload().getCorrelationId()), event.getReferences().getFileUploadedReference().getFileId());
        } else {
            log.info("PreziusFileUploadedEvent with documentId {} does not references and invoice and will be ignored",
                     event.getReferences().getDocumentReference().getDocumentId());
        }

    }
}
