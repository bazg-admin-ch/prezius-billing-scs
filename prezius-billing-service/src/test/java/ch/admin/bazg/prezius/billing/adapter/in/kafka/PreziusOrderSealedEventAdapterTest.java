package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateInvoiceItemForOrderUseCase;
import ch.admin.bazg.prezius.billing.common.generators.event.PreziusOrderSealedEventGenerator;
import ch.admin.bazg.prezius.common.domain.order.OrderType;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PreziusOrderSealedEventAdapterTest {

    @InjectMocks
    private PreziusOrderSealedEventAdapter adapterUnderTest;

    @Mock
    private CreateInvoiceItemForOrderUseCase createInvoiceItemForOrderUseCase;

    private final PreziusOrderSealedEventGenerator generator = new PreziusOrderSealedEventGenerator();

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void whenOrderIdExistsAndTypeHallmarking_thenUseCaseWithTypeHallmarking() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "orderBusinessId";
        final var event = generator.generate(orderId, orderBusinessId, OrderType.HALLMARKING);

        adapterUnderTest.process(event);

        verify(createInvoiceItemForOrderUseCase).process(OrderType.HALLMARKING, orderId);
    }

    @Test
    void whenOrderIdExistsAndTypeAnalysis_thenUseCaseWithTypeAnalysis() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "orderBusinessId";
        final var event = generator.generate(orderId, orderBusinessId, OrderType.ANALYSIS);

        adapterUnderTest.process(event);

        verify(createInvoiceItemForOrderUseCase).process(OrderType.ANALYSIS, orderId);
    }

}
