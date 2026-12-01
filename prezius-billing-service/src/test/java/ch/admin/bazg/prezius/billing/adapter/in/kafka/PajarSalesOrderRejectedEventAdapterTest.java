package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarSalesOrderRejectedEvent;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.ProcessRejectedSalesOrderUseCase;
import ch.admin.bazg.prezius.billing.common.generators.event.PajarSalesOrderRejectedEventGenerator;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PajarSalesOrderRejectedEventAdapterTest {

    @Spy
    private PajarSalesOrderRejectedInputMapper mapper = Mappers.getMapper(PajarSalesOrderRejectedInputMapper.class);

    @InjectMocks
    private PajarSalesOrderRejectedEventAdapter adapterUnderTest;

    @Mock
    private ProcessRejectedSalesOrderUseCase processRejectedSalesOrderUseCase;

    @Spy
    private PajarFilterService pajarFilterService;

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void whenPayloadIsMapped_thenCallUseCaseWithInput() {
        final PajarSalesOrderRejectedEvent event = PajarSalesOrderRejectedEventGenerator.generate(UUID.randomUUID().toString(), "PREZIUS");

        adapterUnderTest.process(event);

        final var captor = ArgumentCaptor.forClass(ProcessRejectedSalesOrderUseCase.Input.class);
        verify(processRejectedSalesOrderUseCase).process(captor.capture());
        final var capturedInput = captor.getValue();
        assertThat(capturedInput.salesOrderRequestId()).hasToString(event.getPayload().getSalesOrderRequestId());
        assertThat(capturedInput.items()).hasSize(1);
        assertThat(capturedInput.items().getFirst().id()).isEqualTo(event.getPayload().getItems().getFirst().getId().toString());
        assertThat(capturedInput.items().getFirst().message()).isEqualTo(event.getPayload().getItems().getFirst().getMessage());
    }

    @Test
    void whenRequestedBySystemIsNotPREZIUS_thenDoNotCallProcessRejectedSalesOrderUseCase() {
        final PajarSalesOrderRejectedEvent event = PajarSalesOrderRejectedEventGenerator.generate(UUID.randomUUID().toString(), "OTHER_SYSTEM");

        adapterUnderTest.process(event);

        verify(processRejectedSalesOrderUseCase, never()).process(any());
    }
}
