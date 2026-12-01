package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarInvoicePaidEvent;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.MarkInvoiceAsPaidUseCase;
import ch.admin.bazg.prezius.billing.common.generators.event.PajarInvoicePaidEventGenerator;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PajarInvoicePaidEventAdapterTest {

    private static final String EXTERNAL_INVOICE_ID = "externalInvoiceId";

    @InjectMocks
    private PajarInvoicePaidEventAdapter adapterUnderTest;

    @Mock
    private MarkInvoiceAsPaidUseCase markInvoiceAsPaidUseCase;

    @Mock
    private PajarFilterService pajarFilterService;

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void whenInvoicePaidEventIsConsumed_thenCallMarkInvoiceAsPaidUseCase() {
        when(pajarFilterService.shouldProcess(any(List.class))).thenReturn(true);
        final LocalDateTime paidAt = LocalDateTime.of(2026, 2, 20, 14, 30);
        final PajarInvoicePaidEvent event = PajarInvoicePaidEventGenerator.generate(EXTERNAL_INVOICE_ID, paidAt.atZone(ZoneId.of("Europe/Zurich")).toInstant());

        adapterUnderTest.process(event);

        verify(markInvoiceAsPaidUseCase).process(EXTERNAL_INVOICE_ID, paidAt);
    }

}

