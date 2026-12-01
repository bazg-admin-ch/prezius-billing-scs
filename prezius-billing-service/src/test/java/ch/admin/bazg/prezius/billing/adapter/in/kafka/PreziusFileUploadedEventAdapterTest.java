package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.DocumentReference;
import ch.admin.bazg.prezius.FileUploadedReference;
import ch.admin.bazg.prezius.PreziusFileUploadedEvent;
import ch.admin.bazg.prezius.PreziusFileUploadedEventPayload;
import ch.admin.bazg.prezius.PreziusFileUploadedEventReferences;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.FinishInvoicingUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PreziusFileUploadedEventAdapterTest {

    @InjectMocks
    private PreziusFileUploadedEventAdapter adapterUnderTest;

    @Mock
    private FinishInvoicingUseCase finishInvoicingUseCase;

    @Test
    void whenCorrelationIdExistAndIsInvoiceIsTrue_thenFinishInvoicingUseCase() {
        final var invoiceId = UUID.randomUUID();
        final var fileId = "fileId";
        final PreziusFileUploadedEvent event = mock();
        final PreziusFileUploadedEventPayload payload = mock();
        final PreziusFileUploadedEventReferences references = mock();
        final FileUploadedReference fileUploadedReference = mock();
        when(references.getFileUploadedReference()).thenReturn(fileUploadedReference);
        when(fileUploadedReference.getFileId()).thenReturn(fileId);
        when(event.getPayload()).thenReturn(payload);
        when(event.getReferences()).thenReturn(references);
        when(payload.getIsInvoice()).thenReturn(true);
        when(payload.getCorrelationId()).thenReturn(invoiceId.toString());

        adapterUnderTest.process(event);

        verify(finishInvoicingUseCase).processInvoiceUploaded(invoiceId, fileId);
    }

    @Test
    void whenCorrelationIdExistAndIsInvoiceIsFalse_thenDoNothing() {
        final PreziusFileUploadedEvent event = mock();
        final PreziusFileUploadedEventPayload payload = mock();
        final PreziusFileUploadedEventReferences references = mock();
        final DocumentReference documentReference = mock();
        when(event.getPayload()).thenReturn(payload);
        when(payload.getIsInvoice()).thenReturn(false);
        when(event.getReferences()).thenReturn(references);
        when(references.getDocumentReference()).thenReturn(documentReference);
        when(documentReference.getDocumentId()).thenReturn("documentId");

        adapterUnderTest.process(event);

        verify(finishInvoicingUseCase, never()).processInvoiceUploaded(any(), any());
    }

}
