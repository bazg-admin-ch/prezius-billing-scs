package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.prezius.ControlOfficeReference;
import ch.admin.bazg.prezius.InvoiceCreatedBusinessPartnerReference;
import ch.admin.bazg.prezius.InvoiceReference;
import ch.admin.bazg.prezius.PreziusInvoiceCreatedEvent;
import ch.admin.bazg.prezius.PreziusInvoiceCreatedEventReferences;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import lombok.Getter;

import java.util.UUID;

@Getter
class PreziusInvoiceCreatedEventBuilder extends AvroDomainEventBuilder<PreziusInvoiceCreatedEventBuilder, PreziusInvoiceCreatedEvent> {

    private UUID invoiceId;
    private String businessPartnerId;
    private String intermediaryBusinessPartnerId;
    private String controlOffice;

    private PreziusInvoiceCreatedEventBuilder() {
        super(PreziusInvoiceCreatedEvent::new);
    }

    public static PreziusInvoiceCreatedEventBuilder create() {
        return new PreziusInvoiceCreatedEventBuilder();
    }

    public PreziusInvoiceCreatedEventBuilder setInvoiceId(final UUID invoiceId) {
        this.invoiceId = invoiceId;
        return this;
    }

    public PreziusInvoiceCreatedEventBuilder setBusinessPartnerId(final String businessPartnerId) {
        this.businessPartnerId = businessPartnerId;
        return this;
    }

    public PreziusInvoiceCreatedEventBuilder setIntermediaryBusinessPartnerId(final String intermediaryBusinessPartnerId) {
        this.intermediaryBusinessPartnerId = intermediaryBusinessPartnerId;
        return this;
    }

    public PreziusInvoiceCreatedEventBuilder setControlOffice(final ControlOffice controlOffice) {
        this.controlOffice = controlOffice.name();
        return this;
    }

    @Override
    protected PreziusInvoiceCreatedEventBuilder self() {
        return this;
    }

    @Override
    public PreziusInvoiceCreatedEvent build() {
        final InvoiceReference invoiceReference = InvoiceReference.newBuilder()
                                                                  .setInvoiceId(invoiceId.toString())
                                                                  .build();

        final InvoiceCreatedBusinessPartnerReference businessPartnerAndIntermediaryReference = InvoiceCreatedBusinessPartnerReference.newBuilder()
                                                                                                                                     .setBusinessPartnerId(businessPartnerId)
                                                                                                                                     .setIntermediaryBusinessPartnerId(intermediaryBusinessPartnerId)
                                                                                                                                     .build();

        final ControlOfficeReference controlOfficeReference = ControlOfficeReference.newBuilder()
                                                                                    .setControlOffice(controlOffice)
                                                                                    .build();

        final PreziusInvoiceCreatedEventReferences references = PreziusInvoiceCreatedEventReferences.newBuilder()
                                                                                                    .setInvoiceReference(invoiceReference)
                                                                                                    .setBusinessPartnerAndIntermediaryReference(
                                                                                                            businessPartnerAndIntermediaryReference)
                                                                                                    .setControlOfficeReference(controlOfficeReference)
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
