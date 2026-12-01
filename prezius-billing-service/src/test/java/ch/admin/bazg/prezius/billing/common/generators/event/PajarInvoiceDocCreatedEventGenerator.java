package ch.admin.bazg.prezius.billing.common.generators.event;


import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarInvoiceDocCreatedEvent;
import ch.admin.bazg.pajar.infrastructure.kafka.event.PajarInvoiceDocCreatedPayload;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventIdentity;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventPublisher;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventType;

import java.time.Instant;
import java.util.List;

public class PajarInvoiceDocCreatedEventGenerator {

    public static PajarInvoiceDocCreatedEvent generate(final String externalInvoiceId, final String externalInvoiceDocumentId, final String salesOrderRequestedBySystem) {
        return PajarInvoiceDocCreatedEvent
                .newBuilder()
                .setIdentity(AvroDomainEventIdentity
                                     .newBuilder()
                                     .setEventId("12345678")
                                     .setIdempotenceId("abcdefgh")
                                     .setCreated(Instant.now())
                                     .build())
                .setType(AvroDomainEventType
                                 .newBuilder()
                                 .setName("PajarInvoiceDocCreatedEvent")
                                 .setVersion("1.2.1")
                                 .build())
                .setPublisher(AvroDomainEventPublisher
                                      .newBuilder()
                                      .setSystem("Dazit")
                                      .setService("Prezius")
                                      .build())
                .setPayload(PajarInvoiceDocCreatedPayload.newBuilder()
                                                         .setInvoiceId(externalInvoiceId)
                                                         .setSourceId(externalInvoiceDocumentId)
                                                         .setDocTypeId("docTypeId")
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
                .setDomainEventVersion("1.2.1")
                .build();
    }
}
