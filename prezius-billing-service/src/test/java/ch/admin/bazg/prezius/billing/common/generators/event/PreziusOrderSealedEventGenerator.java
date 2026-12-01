package ch.admin.bazg.prezius.billing.common.generators.event;

import ch.admin.bazg.prezius.OrderReference;
import ch.admin.bazg.prezius.OrderSealedReference;
import ch.admin.bazg.prezius.PreziusOrderSealedEvent;
import ch.admin.bazg.prezius.PreziusOrderSealedEventReferences;
import ch.admin.bazg.prezius.common.domain.order.OrderType;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventIdentity;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventPublisher;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventType;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class PreziusOrderSealedEventGenerator {

    public PreziusOrderSealedEvent generate(final UUID orderId, final String orderBusinessId, OrderType orderType) {
        return PreziusOrderSealedEvent
                .newBuilder()
                .setIdentity(AvroDomainEventIdentity
                                     .newBuilder()
                                     .setEventId("12345678")
                                     .setIdempotenceId("abcdefgh")
                                     .setCreated(Instant.now())
                                     .build())
                .setType(AvroDomainEventType
                                 .newBuilder()
                                 .setName("PreziusOrderSealedEventGenerator")
                                 .setVersion("1.0.1")
                                 .build())
                .setPublisher(AvroDomainEventPublisher
                                      .newBuilder()
                                      .setSystem("Dazit")
                                      .setService("Prezius")
                                      .build())
                .setReferences(PreziusOrderSealedEventReferences.newBuilder()
                                                                .setOrderRef(OrderSealedReference.newBuilder()
                                                                                                 .setOrderId(orderId.toString())
                                                                                                 .setOrderBusinessId(orderBusinessId)
                                                                                                 .setType(orderType.name())
                                                                                                 .build())
                                                                .setOrderReference(OrderReference
                                                                                           .newBuilder()
                                                                                           .setOrderId(orderBusinessId)
                                                                                           .build())
                                                                .build())
                .setDomainEventVersion("1.0.1")
                .build();
    }
}
