package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CancelSingleInvoiceUseCase;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.event.application.canceled.v1.ApplicationCanceledReferences;
import ch.admin.bazg.prezius.event.application.canceled.v1.ApplicationReference;
import ch.admin.bazg.prezius.event.application.canceled.v1.PreziusApplicationCanceledEvent;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PreziusApplicationCanceledEventAdapterTest {

    @InjectMocks
    private PreziusApplicationCanceledEventAdapter adapterUnderTest;

    @Mock
    private CancelSingleInvoiceUseCase cancelSingleInvoiceUseCase;

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void whenAcceptedIsTrue_thenCallUseCaseWithCorrectParameters() {
        final var applicationId = UUID.randomUUID();
        final var event = mockEvent(applicationId, true);

        adapterUnderTest.process(event);

        verify(cancelSingleInvoiceUseCase).processByBillableId(applicationId, BillableKind.APPLICATION, "PreziusApplicationCanceledEvent");
    }

    @Test
    void whenAcceptedIsFalse_thenDoNotCallUseCase() {
        final var applicationId = UUID.randomUUID();
        final var event = mockEvent(applicationId, false);

        adapterUnderTest.process(event);

        verify(cancelSingleInvoiceUseCase, never()).processByBillableId(any(), any(), any());
    }

    private PreziusApplicationCanceledEvent mockEvent(final UUID applicationId, final boolean accepted) {
        final PreziusApplicationCanceledEvent event = mock();
        final ApplicationCanceledReferences references = mock();
        final ApplicationReference applicationReference = ApplicationReference
                .newBuilder()
                .setApplicationId(applicationId.toString())
                .setApplicationBusinessId("applicationBusinessId")
                .setAccepted(accepted)
                .build();
        when(event.getReferences()).thenReturn(references);
        when(references.getApplicationReference()).thenReturn(applicationReference);
        return event;
    }

}