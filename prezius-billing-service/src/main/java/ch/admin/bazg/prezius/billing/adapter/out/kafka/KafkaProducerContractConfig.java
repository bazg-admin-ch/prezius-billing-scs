package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommand;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarCreateSalesOrderCommand;
import ch.admin.bazg.prezius.PreziusBillingCreatedEvent;
import ch.admin.bazg.prezius.PreziusInvoiceCreatedEvent;
import ch.admin.bazg.prezius.event.PreziusInvoicingFinishedEvent;
import ch.admin.bazg.prezius.event.PreziusInvoicingNotRequiredEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoicePaidEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceDocumentUploadedEvent;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceExpiredEvent;
import ch.admin.bit.jeap.messaging.annotations.JeapMessageProducerContracts;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.context.annotation.Configuration;

@JeapMessageProducerContracts({
        PreziusInvoiceCreatedEvent.TypeRef.class,
        PreziusInvoicingFinishedEvent.TypeRef.class,
        PajarCreateSalesOrderCommand.TypeRef.class,
        PreziusInvoicingNotRequiredEvent.TypeRef.class,
        PreziusBillingCreatedEvent.TypeRef.class,
        NotificationCreateNotificationCommand.TypeRef.class,
        PreziusInvoicePaidEvent.TypeRef.class,
        PreziusInvoiceDocumentUploadedEvent.TypeRef.class,
        PreziusInvoiceExpiredEvent.TypeRef.class
})
@Configuration
@NoArgsConstructor(access = AccessLevel.PACKAGE)
class KafkaProducerContractConfig {

    static final String SYSTEM_NAME = "PREZIUS";
    static final String SERVICE_NAME = "prezius-billing-scs";
}
