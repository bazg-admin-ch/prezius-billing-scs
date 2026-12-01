package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SynchronizeBusinessPartnersUseCase;
import ch.admin.bazg.prezius.billing.common.generators.event.DatahubBusinessPartnerUpdatedEventGenerator;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DatahubBusinesspartnerUpdatedEventAdapterTest {

    private final DatahubBusinessPartnerUpdatedEventGenerator generator = new DatahubBusinessPartnerUpdatedEventGenerator();
    private final String BUSINESS_PARTNER_ID = UUID.randomUUID().toString();

    @Mock
    private SynchronizeBusinessPartnersUseCase synchronizeBusinessPartnersUseCase;

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void whenReceiveEvent_thenCallUseCase() {
        final DatahubBusinesspartnerUpdatedEventAdapter adapterUnderTest = new DatahubBusinesspartnerUpdatedEventAdapter(synchronizeBusinessPartnersUseCase);
        adapterUnderTest.process(this.generator.generate(BUSINESS_PARTNER_ID));

        verify(synchronizeBusinessPartnersUseCase).synchronizeOne(BUSINESS_PARTNER_ID);
    }
}
