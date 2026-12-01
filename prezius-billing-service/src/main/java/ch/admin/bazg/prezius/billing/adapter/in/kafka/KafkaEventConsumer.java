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
import ch.admin.bazg.prezius.common.kafka.consumer.PreziusMessageConsumer;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEvent;
import ch.admin.bazg.prezius.event.application.canceled.v1.PreziusApplicationCanceledEvent;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerCreatedEvent;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerUpdatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class KafkaEventConsumer {
    private final PreziusOrderCreatedEventAdapter preziusOrderCreatedEventAdapter;
    private final PreziusOrderSealedEventAdapter preziusOrderSealedEventAdapter;
    private final PreziusOrderDeletedEventAdapter preziusOrderDeletedEventAdapter;
    private final PreziusComplaintUpdatedEventAdapter preziusComplaintUpdatedEventAdapter;
    private final PreziusApplicationAcceptedEventAdapter preziusApplicationAcceptedEventAdapter;
    private final PreziusFileUploadedEventAdapter preziusFileUploadedEventAdapter;
    private final PajarInvoiceCreatedEventAdapter pajarInvoiceCreatedEventAdapter;
    private final PajarInvoiceDocCreatedEventAdapter pajarInvoiceDocCreatedEventAdapter;
    private final PajarInvoicePaidEventAdapter pajarInvoicePaidEventAdapter;
    private final PajarSalesOrderCreatedEventAdapter pajarSalesOrderCreatedEventAdapter;
    private final PajarSalesOrderRejectedEventAdapter pajarSalesOrderRejectedEventAdapter;
    private final DatahubBusinesspartnerCreatedEventAdapter datahubBusinesspartnerCreatedEventAdapter;
    private final DatahubBusinesspartnerUpdatedEventAdapter datahubBusinesspartnerUpdatedEventAdapter;
    private final PreziusApplicationCanceledEventAdapter preziusApplicationCanceledEventAdapter;
    private final PreziusRegistrationSurveillanceDueEventAdapter preziusRegistrationSurveillanceDueEventAdapter;

    private final PreziusMessageConsumer messageConsumer;

    @KafkaListener(topics = PreziusOrderCreatedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusOrderCreatedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> preziusOrderCreatedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = PreziusOrderSealedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusOrderSealedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> preziusOrderSealedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = PreziusOrderDeletedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusOrderDeletedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> preziusOrderDeletedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = PreziusComplaintUpdatedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusComplaintUpdatedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> preziusComplaintUpdatedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = PreziusApplicationAcceptedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusApplicationAcceptedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> preziusApplicationAcceptedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = PreziusApplicationCanceledEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusApplicationCanceledEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> preziusApplicationCanceledEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = PreziusRegistrationSurveillanceDueEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusRegistrationSurveillanceDueEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> preziusRegistrationSurveillanceDueEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = PajarSalesOrderCreatedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PajarSalesOrderCreatedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> pajarSalesOrderCreatedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = {PajarSalesOrderRejectedEvent.TypeRef.DEFAULT_TOPIC})
    public void consume(final PajarSalesOrderRejectedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> pajarSalesOrderRejectedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = {PreziusFileUploadedEvent.TypeRef.DEFAULT_TOPIC})
    public void consume(final PreziusFileUploadedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> preziusFileUploadedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = {DatahubBusinesspartnerCreatedEvent.TypeRef.DEFAULT_TOPIC})
    public void consume(final DatahubBusinesspartnerCreatedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> datahubBusinesspartnerCreatedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = {DatahubBusinesspartnerUpdatedEvent.TypeRef.DEFAULT_TOPIC})
    public void consume(final DatahubBusinesspartnerUpdatedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> datahubBusinesspartnerUpdatedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = {PajarInvoiceCreatedEvent.TypeRef.DEFAULT_TOPIC})
    public void consume(final PajarInvoiceCreatedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> pajarInvoiceCreatedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = {PajarInvoiceDocCreatedEvent.TypeRef.DEFAULT_TOPIC})
    public void consume(final PajarInvoiceDocCreatedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> pajarInvoiceDocCreatedEventAdapter.process(event), event, ack);
    }

    @KafkaListener(topics = {PajarInvoicePaidEvent.TypeRef.DEFAULT_TOPIC})
    public void consume(final PajarInvoicePaidEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(e -> pajarInvoicePaidEventAdapter.process(event), event, ack);
    }
}
