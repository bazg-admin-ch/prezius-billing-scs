package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusOrderDeletedEvent;
import ch.admin.bazg.prezius.PreziusOrderDeletedReferences;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.DeleteInvoiceItemUseCase;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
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
class PreziusOrderDeletedEventAdapterTest {

    @InjectMocks
    private PreziusOrderDeletedEventAdapter adapterUnderTest;

    @Mock
    private DeleteInvoiceItemUseCase deleteInvoiceItemUseCase;

    @Test
    void whenOrderBusinessIdDoesExist_thenCallDeleteInvoiceItemUseCase() {
        final var orderId = UUID.randomUUID();
        final PreziusOrderDeletedEvent event = mock();
        final PreziusOrderDeletedReferences references = mock();
        final ch.admin.bazg.prezius.v2.OrderReference orderReference = mock();
        when(event.getReferences()).thenReturn(references);
        when(references.getOrderReference()).thenReturn(orderReference);
        when(orderReference.getOrderId()).thenReturn(orderId.toString());

        adapterUnderTest.process(event);

        verify(deleteInvoiceItemUseCase).process(orderId, BillableKind.ORDER);
    }

}
