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
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEvent;
import ch.admin.bazg.prezius.event.application.canceled.v1.PreziusApplicationCanceledEvent;
import ch.admin.bit.jeap.messaging.annotations.JeapMessageConsumerContracts;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerCreatedEvent;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerUpdatedEvent;
import org.springframework.context.annotation.Configuration;

@JeapMessageConsumerContracts({
        PreziusApplicationAcceptedEvent.TypeRef.class,
        PreziusApplicationCanceledEvent.TypeRef.class,
        PreziusOrderCreatedEvent.TypeRef.class,
        PreziusOrderSealedEvent.TypeRef.class,
        PreziusOrderDeletedEvent.TypeRef.class,
        PreziusComplaintUpdatedEvent.TypeRef.class,
        PajarInvoiceCreatedEvent.TypeRef.class,
        PajarInvoiceDocCreatedEvent.TypeRef.class,
        PajarInvoicePaidEvent.TypeRef.class,
        PajarSalesOrderCreatedEvent.TypeRef.class,
        PajarSalesOrderRejectedEvent.TypeRef.class,
        PreziusFileUploadedEvent.TypeRef.class,
        DatahubBusinesspartnerCreatedEvent.TypeRef.class,
        DatahubBusinesspartnerUpdatedEvent.TypeRef.class,
        PreziusRegistrationSurveillanceDueEvent.TypeRef.class,
})
@Configuration
class KafkaConsumerContractConfig {
}
