package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.event.invoice.BillableKind;
import ch.admin.bazg.prezius.event.invoice.BillableReference;
import ch.admin.bazg.prezius.event.invoice.InvoicePaidPayload;
import ch.admin.bazg.prezius.event.invoice.InvoicePaidReferences;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoicePaidEvent;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;
import lombok.Getter;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

@Getter
class PreziusInvoicePaidEventBuilder extends AvroDomainEventBuilder<PreziusInvoicePaidEventBuilder, PreziusInvoicePaidEvent> {

    private Invoice invoice;

    private PreziusInvoicePaidEventBuilder() {
        super(PreziusInvoicePaidEvent::new);
    }

    public static PreziusInvoicePaidEventBuilder create() {
        return new PreziusInvoicePaidEventBuilder();
    }

    public PreziusInvoicePaidEventBuilder invoice(final Invoice invoice) {
        this.invoice = invoice;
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
    protected PreziusInvoicePaidEventBuilder self() {
        return this;
    }

    @Override
    public PreziusInvoicePaidEvent build() {
        if (this.invoice.getInvoiceItems() == null) {
            throw AvroMessageBuilderException.propertyNull("invoiceItems");
        }
        if (this.invoice.getBillableKind() == null) {
            throw AvroMessageBuilderException.propertyNull("billableKind");
        }
        if (this.invoice.getPaidAt() == null) {
            throw AvroMessageBuilderException.propertyNull("paidAt");
        }


        final Instant paidAtInstant = this.invoice.getPaidAt().atZone(ZoneId.systemDefault()).toInstant();

        final InvoicePaidPayload payload = InvoicePaidPayload.newBuilder()
                                                              .setPaidAt(paidAtInstant)
                                                              .build();
        final BillableKind billableKind = InvoiceEventBillableKindMapper.map(invoice.getBillableKind());

        final List<BillableReference> billableReferences = invoice.getInvoiceItems().stream()
                .map(item -> BillableReference.newBuilder()
                        .setType("INVOICE_ITEM")
                        .setBillableId(item.getBillableId().toString())
                        .setBillableKind(billableKind)
                        .build())
                .toList();

        final InvoicePaidReferences references = InvoicePaidReferences.newBuilder()
                                                                      .setBillableReferences(billableReferences)
                                                                      .build();

        setPayload(payload);
        setReferences(references);

        return super.build();
    }

}
