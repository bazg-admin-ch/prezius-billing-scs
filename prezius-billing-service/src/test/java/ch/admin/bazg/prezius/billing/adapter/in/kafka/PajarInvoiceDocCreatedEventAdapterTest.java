package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarInvoiceDocCreatedEvent;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SetExternalInvoiceDocumentIdUseCase;
import ch.admin.bazg.prezius.billing.common.generators.event.PajarInvoiceDocCreatedEventGenerator;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PajarInvoiceDocCreatedEventAdapterTest {

    private static final String EXTERNAL_INVOICE_ID = "externalInvoiceId";
    private static final String EXTERNAL_INVOICE_DOCUMENT_ID = "externalInvoiceDocumentId";

    @InjectMocks
    private PajarInvoiceDocCreatedEventAdapter adapterUnderTest;

    @Mock
    private SetExternalInvoiceDocumentIdUseCase setExternalInvoiceDocumentIdUseCase;

    @Mock
    private PajarFilterService pajarFilterService;

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void whenExternalInvoiceDocumentIdAndExternalInvoiceIdPresent_thenCallSetExternalInvoiceDocumentIdUseCase() {
        when(pajarFilterService.shouldProcess(any(List.class))).thenReturn(true);
        final PajarInvoiceDocCreatedEvent event = PajarInvoiceDocCreatedEventGenerator.generate(EXTERNAL_INVOICE_ID, EXTERNAL_INVOICE_DOCUMENT_ID, "PREZIUS");

        adapterUnderTest.process(event);

        verify(setExternalInvoiceDocumentIdUseCase).process(EXTERNAL_INVOICE_ID, EXTERNAL_INVOICE_DOCUMENT_ID);
    }

    @Test
    void whenRequestedBySystemIsNotPREZIUS_thenDoNotCallSetExternalInvoiceDocumentIdUseCase() {
        final PajarInvoiceDocCreatedEvent event = PajarInvoiceDocCreatedEventGenerator.generate(EXTERNAL_INVOICE_ID, EXTERNAL_INVOICE_DOCUMENT_ID, "OTHER");

        adapterUnderTest.process(event);

        verify(setExternalInvoiceDocumentIdUseCase, never()).process(any(), any());
    }
}
