package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarInvoiceCreatedEvent;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SetExternalInvoiceIdUseCase;
import ch.admin.bazg.prezius.billing.common.generators.event.PajarInvoiceCreatedEventGenerator;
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
class PajarInvoiceCreatedEventAdapterTest {

    private static final String SALES_DOCUMENT_ID = "salesDocumentId";
    private static final String EXTERNAL_INVOICE_ID = "externalInvoiceId";

    @InjectMocks
    private PajarInvoiceCreatedEventAdapter adapterUnderTest;

    @Mock
    private SetExternalInvoiceIdUseCase setExternalInvoiceIdUseCase;

    @Mock
    private PajarFilterService pajarFilterService;

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void whenSalesDocumentIdsAndInvoiceIdArePresent_thenCallSetExternalInvoiceIdUseCase() {
        when(pajarFilterService.shouldProcess(any(List.class))).thenReturn(true);
        final PajarInvoiceCreatedEvent event = PajarInvoiceCreatedEventGenerator.generate(EXTERNAL_INVOICE_ID, "PREZIUS");

        adapterUnderTest.process(event);

        verify(setExternalInvoiceIdUseCase).process(
                List.of(new SetExternalInvoiceIdUseCase.InvoiceReference(SALES_DOCUMENT_ID, "purchNoC")),
                EXTERNAL_INVOICE_ID);
    }

    @Test
    void whenRequestedBySystemIsNotPREZIUS_thenDoNotCallSetExternalInvoiceIdUseCase() {
        final PajarInvoiceCreatedEvent event = PajarInvoiceCreatedEventGenerator.generate(EXTERNAL_INVOICE_ID, "OTHER");

        adapterUnderTest.process(event);

        verify(setExternalInvoiceIdUseCase, never()).process(any(List.class), any());
    }

}
