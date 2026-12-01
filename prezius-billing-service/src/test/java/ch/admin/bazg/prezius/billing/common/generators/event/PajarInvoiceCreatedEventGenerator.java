package ch.admin.bazg.prezius.billing.common.generators.event;


import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarInvoiceCreatedEvent;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarInvoiceCreatedPayload;
import ch.admin.bazg.pajar.infrastructure.kafka.event.SalesDocument;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventIdentity;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventPublisher;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventType;

import java.time.Instant;
import java.util.List;

public class PajarInvoiceCreatedEventGenerator {

    public static PajarInvoiceCreatedEvent generate(final String invoiceId, final String salesOrderRequestedBySystem) {
        return PajarInvoiceCreatedEvent
                .newBuilder()
                .setIdentity(AvroDomainEventIdentity
                                     .newBuilder()
                                     .setEventId("12345678")
                                     .setIdempotenceId("abcdefgh")
                                     .setCreated(Instant.now())
                                     .build())
                .setType(AvroDomainEventType
                                 .newBuilder()
                                 .setName("PajarInvoiceCreatedEvent")
                                 .setVersion("1.0.3")
                                 .build())
                .setPublisher(AvroDomainEventPublisher
                                      .newBuilder()
                                      .setSystem("Dazit")
                                      .setService("Prezius")
                                      .build())
                .setPayload(PajarInvoiceCreatedPayload.newBuilder()
                                                      .setInvoiceId(invoiceId)
                                                      .setSalesDocumentItems(List.of(SalesDocument.newBuilder()
                                                                                                  .setItemId("itemId")
                                                                                                  .setSalesDocument("salesDocumentId")
                                                                                                  .setPurchNoC("purchNoC")
                                                                                                  .setSalesOrderItemId("salesOrderItemId")
                                                                                                  .build()))
                                                      .setSalesOrdersRequestedBy(List.of(AvroDomainEventPublisher
                                                                                                 .newBuilder()
                                                                                                 .setSystem(salesOrderRequestedBySystem)
                                                                                                 .setService("prezius-scs")
                                                                                                 .build(),
                                                                                         AvroDomainEventPublisher
                                                                                                 .newBuilder()
                                                                                                 .setSystem(salesOrderRequestedBySystem)
                                                                                                 .setService("prezius-scs")
                                                                                                 .build()))
                                                      .build())
                .setDomainEventVersion("1.0.3")
                .build();
    }
}
