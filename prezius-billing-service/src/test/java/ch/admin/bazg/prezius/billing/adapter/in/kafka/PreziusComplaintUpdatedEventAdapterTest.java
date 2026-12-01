package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.ComplaintUpdatedOrderReference;
import ch.admin.bazg.prezius.PreziusComplaintUpdatedEvent;
import ch.admin.bazg.prezius.PreziusComplaintUpdatedEventReferences;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.UpdateComplaintFeeHoursUseCase;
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
class PreziusComplaintUpdatedEventAdapterTest {

    @InjectMocks
    private PreziusComplaintUpdatedEventAdapter adapterUnderTest;

    @Mock
    private UpdateComplaintFeeHoursUseCase updateComplaintFeeHoursUseCase;

    @Test
    void whenOrderIdDoesExist_thenCallUseCase() {
        final var orderId = UUID.randomUUID();
        final PreziusComplaintUpdatedEvent event = mock();
        final PreziusComplaintUpdatedEventReferences references = mock();
        final ComplaintUpdatedOrderReference orderReference = mock();
        when(event.getReferences()).thenReturn(references);
        when(references.getOrderRef()).thenReturn(orderReference);
        when(orderReference.getOrderId()).thenReturn(orderId.toString());

        adapterUnderTest.process(event);

        verify(updateComplaintFeeHoursUseCase).process(orderId);
    }

}