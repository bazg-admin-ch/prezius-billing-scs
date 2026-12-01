package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.event.invoice.BillableKind;
import ch.admin.bazg.prezius.event.invoice.BillableReference;
import ch.admin.bazg.prezius.event.invoice.DocumentReference;
import ch.admin.bazg.prezius.event.invoice.InvoiceDocumentUploadedReferences;
import ch.admin.bazg.prezius.event.invoice.PreziusInvoiceDocumentUploadedEvent;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;
import lombok.Getter;

import java.util.List;

@Getter
class PreziusInvoiceDocumentUploadedEventBuilder extends AvroDomainEventBuilder<PreziusInvoiceDocumentUploadedEventBuilder, PreziusInvoiceDocumentUploadedEvent> {

    private Invoice invoice;
    private String documentLink;

    private PreziusInvoiceDocumentUploadedEventBuilder() {
        super(PreziusInvoiceDocumentUploadedEvent::new);
    }

    public static PreziusInvoiceDocumentUploadedEventBuilder create() {
        return new PreziusInvoiceDocumentUploadedEventBuilder();
    }


    public PreziusInvoiceDocumentUploadedEventBuilder invoice(final Invoice invoice) {
        this.invoice = invoice;
        return this;
    }

    public PreziusInvoiceDocumentUploadedEventBuilder documentLink(final String documentLink) {
        this.documentLink = documentLink;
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
    protected PreziusInvoiceDocumentUploadedEventBuilder self() {
        return this;
    }

    @Override
    public PreziusInvoiceDocumentUploadedEvent build() {
        if (this.invoice.getInvoiceItems() == null) {
            throw AvroMessageBuilderException.propertyNull("invoiceItems");
        }
        if (this.invoice.getBillableKind() == null) {
            throw AvroMessageBuilderException.propertyNull("billableKind");
        }
        if (this.documentLink == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusInvoiceDocumentUploadedEvent.references.documentReference.link");
        }

        final BillableKind billableKind = InvoiceEventBillableKindMapper.map(invoice.getBillableKind());

        final List<BillableReference> billableReferences = invoice.getInvoiceItems().stream()
                                                                  .map(item -> BillableReference.newBuilder()
                                                                                                .setType("INVOICE_ITEM")
                                                                                                .setBillableId(item.getBillableId().toString())
                                                                                                .setBillableKind(billableKind)
                                                                                                .build())
                                                                  .toList();

        final DocumentReference documentReference = DocumentReference.newBuilder()
                                                                     .setType("INVOICE_DOCUMENT")
                                                                     .setLink(documentLink)
                                                                     .build();

        final InvoiceDocumentUploadedReferences references = InvoiceDocumentUploadedReferences.newBuilder()
                                                                                                .setBillableReferences(billableReferences)
                                                                                                .setDocumentReference(documentReference)
                                                                                                .build();

        setReferences(references);

        return super.build();
    }

}
