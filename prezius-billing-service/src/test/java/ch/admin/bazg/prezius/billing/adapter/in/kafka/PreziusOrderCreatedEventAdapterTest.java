package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.OrderCreatedReference;
import ch.admin.bazg.prezius.PreziusOrderCreatedEvent;
import ch.admin.bazg.prezius.PreziusOrderCreatedEventReferences;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateFeeUseCase;
import ch.admin.bazg.prezius.common.domain.order.OrderType;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PreziusOrderCreatedEventAdapterTest {

    @InjectMocks
    private PreziusOrderCreatedEventAdapter adapterUnderTest;

    @Mock
    private CreateFeeUseCase createFeeUseCase;

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void whenTypeHallmarking_thenCallCreateFeeUseCaseWithHallmarkingType() {
        final var orderId = UUID.randomUUID();
        final PreziusOrderCreatedEvent event = mock();
        final PreziusOrderCreatedEventReferences references = mock();
        final OrderCreatedReference orderCreatedReference = OrderCreatedReference.newBuilder()
                                                                                 .setType(OrderType.HALLMARKING.name())
                                                                                 .setOrderId(orderId.toString())
                                                                                 .setOrderBusinessId("T495").build();
        when(event.getReferences()).thenReturn(references);
        when(references.getOrderRef()).thenReturn(orderCreatedReference);

        adapterUnderTest.process(event);

        verify(createFeeUseCase).process(OrderType.HALLMARKING, orderId);
    }

    @Test
    void whenTypeAnalysis_thenCallCreateFeeUseCaseWithAnalysisType() {
        final var orderId = UUID.randomUUID();
        final PreziusOrderCreatedEvent event = mock();
        final PreziusOrderCreatedEventReferences references = mock();
        final OrderCreatedReference orderCreatedReference = OrderCreatedReference.newBuilder()
                                                                                 .setType(OrderType.ANALYSIS.name())
                                                                                 .setOrderId(orderId.toString())
                                                                                 .setOrderBusinessId("T495").build();
        when(event.getReferences()).thenReturn(references);
        when(references.getOrderRef()).thenReturn(orderCreatedReference);

        adapterUnderTest.process(event);

        verify(createFeeUseCase).process(OrderType.ANALYSIS, orderId);
    }

}