package ch.admin.bazg.prezius.billing.common.generators.event;

import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarInvoicePaidEvent;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarInvoicePaidPayload;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventIdentity;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventPublisher;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventType;

import java.time.Instant;
import java.util.List;

public class PajarInvoicePaidEventGenerator {

    public static PajarInvoicePaidEvent generate(final String invoiceId, final Instant created) {
        return PajarInvoicePaidEvent
                .newBuilder()
                .setIdentity(AvroDomainEventIdentity
                                     .newBuilder()
                                     .setEventId("12345678")
                                     .setIdempotenceId("abcdefgh")
                                     .setCreated(created)
                                     .build())
                .setType(AvroDomainEventType
                                 .newBuilder()
                                 .setName("PajarInvoicePaidEvent")
                                 .setVersion("1.0.1")
                                 .build())
                .setPublisher(AvroDomainEventPublisher
                                      .newBuilder()
                                      .setSystem("Dazit")
                                      .setService("Pajar")
                                      .build())
                .setPayload(PajarInvoicePaidPayload.newBuilder()
                                                   .setInvoiceId(invoiceId)
                                                   .setSalesOrdersRequestedBy(List.of(AvroDomainEventPublisher
                                                                                              .newBuilder()
                                                                                              .setSystem("PREZIUS")
                                                                                              .setService("prezius-scs")
                                                                                              .build()))
                                                   .build())
                .setDomainEventVersion("1.0.1")
                .build();
    }

}

