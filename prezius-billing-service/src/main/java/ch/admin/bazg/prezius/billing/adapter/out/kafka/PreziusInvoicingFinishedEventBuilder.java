package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.prezius.event.OrderReference;
import ch.admin.bazg.prezius.event.PreziusInvoicingFinishedEvent;
import ch.admin.bazg.prezius.event.PreziusInvoicingFinishedEventReferences;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;

class PreziusInvoicingFinishedEventBuilder extends AvroDomainEventBuilder<PreziusInvoicingFinishedEventBuilder, PreziusInvoicingFinishedEvent> {

    private String orderBusinessId;

    private PreziusInvoicingFinishedEventBuilder() {
        super(PreziusInvoicingFinishedEvent::new);
    }

    public static PreziusInvoicingFinishedEventBuilder create() {
        return new PreziusInvoicingFinishedEventBuilder();
    }

    public PreziusInvoicingFinishedEventBuilder orderBusinessId(final String orderBusinessId) {
        this.orderBusinessId = orderBusinessId;
        return this;
    }

    @Override
    protected String getServiceName() {
        return KafkaProducerContractConfig.SERVICE_NAME;
    }

    @Override
    protected String getSystemName() {
        return KafkaProducerContractConfig.SYSTEM_NAME;
    }

    @Override
    protected PreziusInvoicingFinishedEventBuilder self() {
        return this;
    }

    @Override
    public PreziusInvoicingFinishedEvent build() {
        if(this.orderBusinessId == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusInvoicingFinishedEvent.orderReference.orderBusinessId");
        }

        final OrderReference orderReference = OrderReference.newBuilder()
                                                            .setOrderBusinessId(orderBusinessId)
                                                            .setOrderId(orderBusinessId)
                                                            .build();

        final PreziusInvoicingFinishedEventReferences references = PreziusInvoicingFinishedEventReferences
                .newBuilder()
                .setOrderReference(orderReference)
                .build();

        setReferences(references);

        return super.build();
    }
}
