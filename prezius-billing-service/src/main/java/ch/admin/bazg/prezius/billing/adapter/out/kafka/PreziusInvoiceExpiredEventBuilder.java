package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.prezius.event.invoice.BillableKind;
import ch.admin.bazg.prezius.event.invoice.BillableReference;
import ch.admin.bazg.prezius.event.invoice.InvoiceExpiredReferences;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceExpiredEvent;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import lombok.Getter;

import java.util.List;

@Getter
class PreziusInvoiceExpiredEventBuilder extends AvroDomainEventBuilder<PreziusInvoiceExpiredEventBuilder, PreziusInvoiceExpiredEvent> {
    private List<BillableReference> billableReferences;

    private PreziusInvoiceExpiredEventBuilder() {
        super(PreziusInvoiceExpiredEvent::new);
    }

    public static PreziusInvoiceExpiredEventBuilder create() {
        return new PreziusInvoiceExpiredEventBuilder();
    }

    public PreziusInvoiceExpiredEventBuilder setBillableReferences(final List<BillableReference> billableReferences) {
        this.billableReferences = billableReferences;
        return this;
    }

    @Override
    protected PreziusInvoiceExpiredEventBuilder self() {
        return this;
    }

    @Override
    public PreziusInvoiceExpiredEvent build() {
        final InvoiceExpiredReferences references = InvoiceExpiredReferences.newBuilder()
                .setBillableReferences(billableReferences)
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
