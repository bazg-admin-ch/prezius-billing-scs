package ch.admin.bazg.prezius.billing.common.generators.event;


import ch.admin.bazg.pajar.infrastructure.kafka.event.Item;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarSalesOrderCreatedEvent;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarSalesOrderCreatedPayload;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventIdentity;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventPublisher;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventType;

import java.time.Instant;
import java.util.List;

public class PajarSalesOrderCreatedEventGenerator {

    public static PajarSalesOrderCreatedEvent generate(final String salesOrderRequestId, final String salesOrderRequestedBySystem) {
        return PajarSalesOrderCreatedEvent
                .newBuilder()
                .setIdentity(AvroDomainEventIdentity
                                     .newBuilder()
                                     .setEventId("12345678")
                                     .setIdempotenceId("abcdefgh")
                                     .setCreated(Instant.now())
                                     .build())
                .setType(AvroDomainEventType
                                 .newBuilder()
                                 .setName("PajarSalesOrderRejectedEvent")
                                 .setVersion("1.1.0")
                                 .build())
                .setPublisher(AvroDomainEventPublisher
                                      .newBuilder()
                                      .setSystem("Dazit")
                                      .setService("Prezius")
                                      .build())
                .setPayload(PajarSalesOrderCreatedPayload.newBuilder()
                                                         .setSalesOrderRequestId(salesOrderRequestId)
                                                         .setSalesdocument("salesDocument")
                                                         .setSalesOrderRequestedBy(AvroDomainEventPublisher
                                                                                           .newBuilder()
                                                                                           .setSystem(salesOrderRequestedBySystem)
                                                                                           .setService("prezius-scs")
                                                                                           .build())
                                                         .setItems(List.of(Item.newBuilder().setId("id").setMessage("message").setType("type").build()))
                                                         .build())
                .setDomainEventVersion("1.0.1")
                .build();
    }
}
