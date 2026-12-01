package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarSalesOrderCreatedEvent;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.FinishInvoicingUseCase;
import ch.admin.bazg.prezius.billing.common.generators.event.PajarSalesOrderCreatedEventGenerator;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PajarSalesOrderCreatedEventAdapterTest {

    @InjectMocks
    private PajarSalesOrderCreatedEventAdapter adapterUnderTest;

    @Mock
    private FinishInvoicingUseCase finishInvoicingUseCase;

    @Spy
    private PajarFilterService pajarFilterService;

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void whenRequestedBySystemIsPREZIUS_thenCallFinishInvoicingUseCase() {
        final UUID salesOrderRequestId = UUID.randomUUID();
        final PajarSalesOrderCreatedEvent event = PajarSalesOrderCreatedEventGenerator.generate(salesOrderRequestId.toString(), "PREZIUS");

        adapterUnderTest.process(event);

        verify(finishInvoicingUseCase).processSalesOrderCreated(salesOrderRequestId, event.getPayload().getSalesdocument());
    }


    @Test
    void whenRequestedBySystemIsNotPREZIUS_thenDoNotCallFinishInvoicingUseCase() {
        final PajarSalesOrderCreatedEvent event = PajarSalesOrderCreatedEventGenerator.generate(UUID.randomUUID().toString(), "OTHER");

        adapterUnderTest.process(event);

        verify(finishInvoicingUseCase, never()).processSalesOrderCreated(any(), any());
    }

}
