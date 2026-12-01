package ch.admin.bazg.prezius.billing.common.generators.event;

import ch.admin.bazg.pajar.infrastructure.kafka.event.Item;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarSalesOrderRejectedEvent;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarSalesOrderRejectedPayload;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventIdentity;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventPublisher;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventType;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class PajarSalesOrderRejectedEventGenerator {

    public static PajarSalesOrderRejectedEvent generate(final String salesOrderRequestId, final String salesOrderRequestedBySystem) {
        return PajarSalesOrderRejectedEvent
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
                .setPayload(PajarSalesOrderRejectedPayload.newBuilder()
                                                          .setSalesOrderRequestId(salesOrderRequestId)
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
