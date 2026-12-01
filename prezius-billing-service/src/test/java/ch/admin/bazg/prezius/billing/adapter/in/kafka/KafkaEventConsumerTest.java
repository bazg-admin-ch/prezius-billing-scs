package ch.admin.bazg.prezius.billing.adapter.in.kafka;

import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarInvoiceCreatedEvent;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarInvoiceDocCreatedEvent;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarInvoicePaidEvent;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarSalesOrderCreatedEvent;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarSalesOrderRejectedEvent;
import ch.admin.bazg.prezius.PreziusComplaintUpdatedEvent;
import ch.admin.bazg.prezius.PreziusFileUploadedEvent;
import ch.admin.bazg.prezius.PreziusOrderCreatedEvent;
import ch.admin.bazg.prezius.PreziusOrderDeletedEvent;
import ch.admin.bazg.prezius.PreziusOrderSealedEvent;
import ch.admin.bazg.prezius.PreziusRegistrationSurveillanceDueEvent;
import ch.admin.bazg.prezius.billing.common.generators.event.DatahubBusinessPartnerCreatedEventGenerator;
import ch.admin.bazg.prezius.billing.common.generators.event.DatahubBusinessPartnerUpdatedEventGenerator;
import ch.admin.bazg.prezius.common.kafka.consumer.PreziusMessageConsumer;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEvent;
import ch.admin.bazg.prezius.event.application.canceled.v1.PreziusApplicationCanceledEvent;
import ch.admin.bit.jeap.messaging.avro.AvroMessage;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerCreatedEvent;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerUpdatedEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.Acknowledgment;

import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@SuppressWarnings("unchecked") @ExtendWith(MockitoExtension.class)
class KafkaEventConsumerTest {

    @InjectMocks
    private KafkaEventConsumer consumerUnderTest;

    @Mock
    private PreziusOrderCreatedEventAdapter preziusOrderCreatedEventAdapter;
    @Mock
    private PreziusOrderSealedEventAdapter preziusOrderSealedEventAdapter;
    @Mock
    private PreziusComplaintUpdatedEventAdapter preziusComplaintUpdatedEventAdapter;
    @Mock
    private PreziusFileUploadedEventAdapter preziusFileUploadedEventAdapter;
    @Mock
    private PreziusApplicationAcceptedEventAdapter preziusApplicationAcceptedEventAdapter;
    @Mock
    private PreziusApplicationCanceledEventAdapter preziusApplicationCanceledEventAdapter;
    @Mock
    private PreziusRegistrationSurveillanceDueEventAdapter preziusRegistrationSurveillanceDueEventAdapter;
    @Mock
    private PajarInvoiceCreatedEventAdapter pajarInvoiceCreatedEventAdapter;
    @Mock
    private PajarInvoiceDocCreatedEventAdapter pajarInvoiceDocCreatedEventAdapter;
    @Mock
    private PajarInvoicePaidEventAdapter pajarInvoicePaidEventAdapter;
    @Mock
    private PajarSalesOrderCreatedEventAdapter pajarSalesOrderCreatedEventAdapter;
    @Mock
    private PajarSalesOrderRejectedEventAdapter pajarSalesOrderRejectedEventAdapter;
    @Mock
    private PreziusOrderDeletedEventAdapter preziusOrderDeletedEventAdapter;
    @Mock
    private DatahubBusinesspartnerCreatedEventAdapter datahubBusinesspartnerCreatedEventAdapter;
    @Mock
    private DatahubBusinesspartnerUpdatedEventAdapter datahubBusinesspartnerUpdatedEventAdapter;
    @Mock
    private Acknowledgment acknowledgment;
    @Mock
    private PreziusMessageConsumer preziusMessageConsumer;

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void whenPreziusOrderCreatedEventIsConsumed_thenCallPreziusOrderCreatedEventProcessor() {
        final PreziusOrderCreatedEvent event = mock();

        this.consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusOrderCreatedEventAdapter).process(event);
    }

    @Test
    void whenPreziusOrderSealedEventIsConsumed_thenCallPreziusOrderSealedEventAdapter() {
        final PreziusOrderSealedEvent event = mock();

        this.consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusOrderSealedEventAdapter).process(event);
    }

    @Test
    void whenPreziusOrderDeletedEventIsConsumed_thenCallPreziusOrderDeletedEventAdapter() {
        final PreziusOrderDeletedEvent event = mock();

        this.consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusOrderDeletedEventAdapter).process(event);
    }

    @Test
    void whenPreziusComplaintUpdatedEventIsConsumed_thenCallPreziusComplaintUpdatedEventProcessor() {
        final PreziusComplaintUpdatedEvent event = mock();

        this.consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusComplaintUpdatedEventAdapter).process(event);
    }

    @Test
    void whenPreziusFileUploadedEventIsConsumed_thenCallPreziusFileUploadedEventProcessor() {
        final PreziusFileUploadedEvent event = mock();

        this.consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusFileUploadedEventAdapter).process(event);
    }

    @Test
    void whenPreziusApplicationAcceptedEventIsConsumed_thenCallPreziusApplicationAcceptedEventProcessor() {
        final PreziusApplicationAcceptedEvent event = mock();

        this.consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusApplicationAcceptedEventAdapter).process(event);
    }

    @Test
    void whenPreziusApplicationCanceledEventIsConsumed_thenCallPreziusApplicationCanceledEventProcessor() {
        final PreziusApplicationCanceledEvent event = mock();

        this.consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusApplicationCanceledEventAdapter).process(event);
    }

    @Test
    void whenPreziusRegistrationSurveillanceDueEventIsConsumed_thenCallPreziusRegistrationSurveillanceDueEventAdapter() {
        final PreziusRegistrationSurveillanceDueEvent event = mock();

        this.consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusRegistrationSurveillanceDueEventAdapter).process(event);
    }

    @Test
    void whenPajarSalesOrderCreatedEventIsConsumed_thenCallPajarSalesOrderCreatedEventAdapter() {
        final PajarSalesOrderCreatedEvent event = mock();

        this.consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(pajarSalesOrderCreatedEventAdapter).process(event);
    }

    @Test
    void whenPajarSalesOrderRejectedEventIsConsumed_thenCallPajarSalesOrderRejectedEventAdapter() {
        final PajarSalesOrderRejectedEvent event = mock();

        this.consumerUnderTest.consume(event, acknowledgment);
        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(pajarSalesOrderRejectedEventAdapter).process(event);
    }

    @Test
    void whenPajarInvoiceCreatedEventIsConsumed_thenCallPajarInvoiceCreatedEventAdapter() {
        final PajarInvoiceCreatedEvent event = mock();

        this.consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(pajarInvoiceCreatedEventAdapter).process(event);
    }

    @Test
    void whenPajarInvoiceDocCreatedEventIsConsumed_thenCallPajarInvoiceDocCreatedEventAdapter() {
        final PajarInvoiceDocCreatedEvent event = mock();

        this.consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(pajarInvoiceDocCreatedEventAdapter).process(event);
    }

    @Test
    void whenPajarInvoicePaidEventIsConsumed_thenCallPajarInvoicePaidEventAdapter() {
        final PajarInvoicePaidEvent event = mock();

        this.consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(pajarInvoicePaidEventAdapter).process(event);
    }

    @Test
    void whenConsumeDatahubBusinesspartnerCreatedEvent_thenCallAdapter() {
        final DatahubBusinessPartnerCreatedEventGenerator generator = new DatahubBusinessPartnerCreatedEventGenerator();
        final DatahubBusinesspartnerCreatedEvent event = generator.generate("12345");

        consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(datahubBusinesspartnerCreatedEventAdapter).process(event);
    }

    @Test
    void whenConsumeDatahubBusinesspartnerUpdatedEvent_thenCallAdapter() {
        final DatahubBusinessPartnerUpdatedEventGenerator generator = new DatahubBusinessPartnerUpdatedEventGenerator();
        final DatahubBusinesspartnerUpdatedEvent event = generator.generate("12345");

        consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(preziusMessageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(datahubBusinesspartnerUpdatedEventAdapter).process(event);
    }


}
