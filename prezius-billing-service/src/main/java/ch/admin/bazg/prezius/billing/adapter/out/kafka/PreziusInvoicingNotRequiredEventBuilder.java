package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.prezius.billing.domain.valueobjects.order.Order;
import ch.admin.bazg.prezius.event.OrderReference;
import ch.admin.bazg.prezius.event.PreziusInvoicingNotRequiredEvent;
import ch.admin.bazg.prezius.event.PreziusInvoicingNotRequiredEventReferences;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import lombok.Getter;

@Getter
class PreziusInvoicingNotRequiredEventBuilder extends AvroDomainEventBuilder<PreziusInvoicingNotRequiredEventBuilder, PreziusInvoicingNotRequiredEvent> {

    private Order order;

    public PreziusInvoicingNotRequiredEventBuilder setOrder(final Order order) {
        this.order = order;
        return this;
    }

    private PreziusInvoicingNotRequiredEventBuilder() {
        super(PreziusInvoicingNotRequiredEvent::new);
    }

    public static PreziusInvoicingNotRequiredEventBuilder create() {
        return new PreziusInvoicingNotRequiredEventBuilder();
    }

    @Override
    protected PreziusInvoicingNotRequiredEventBuilder self() {
        return this;
    }

    @Override
    public PreziusInvoicingNotRequiredEvent build() {
        final PreziusInvoicingNotRequiredEventReferences references = PreziusInvoicingNotRequiredEventReferences
                .newBuilder()
                .setOrderReference(OrderReference.newBuilder()
                                                 .setOrderId(this.order.orderId().toString())
                                                 .setOrderBusinessId(this.order.orderBusinessId())
                                                 .setType(this.order.orderType().name())
                                                 .build())
                .build();

        setReferences(references);

        return super.build();
    }

    @Override
    protected String getServiceName() {
        return KafkaProducerContractConfig.SERVICE_NAME;
    }

    @Override
    protected String getSystemName() {
        return KafkaProducerContractConfig.SYSTEM_NAME;
    }

}
