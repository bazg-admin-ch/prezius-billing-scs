package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.prezius.BillingCreatedBusinessPartnerReference;
import ch.admin.bazg.prezius.BillingCreatedInvoiceReference;
import ch.admin.bazg.prezius.BillingCreatedOrderReference;
import ch.admin.bazg.prezius.PreziusBillingCreatedEvent;
import ch.admin.bazg.prezius.PreziusBillingCreatedEventReferences;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;

class PreziusBillingCreatedEventBuilder extends AvroDomainEventBuilder<PreziusBillingCreatedEventBuilder, PreziusBillingCreatedEvent> {

    private String billableBusinessId;
    private String billableId;
    private Billing.BillingType billingType;
    private String businessPartnerId;
    private String controlOffice;
    private String invoiceId;

    private PreziusBillingCreatedEventBuilder() {
        super(PreziusBillingCreatedEvent::new);
    }

    public static PreziusBillingCreatedEventBuilder create() {
        return new PreziusBillingCreatedEventBuilder();
    }

    public PreziusBillingCreatedEventBuilder billableBusinessId(final String billableBusinessId) {
        this.billableBusinessId = billableBusinessId;
        return this;
    }

    public PreziusBillingCreatedEventBuilder billableId(final String billableId) {
        this.billableId = billableId;
        return this;
    }

    public PreziusBillingCreatedEventBuilder billingType(final Billing.BillingType billingType) {
        this.billingType = billingType;
        return this;
    }

    public PreziusBillingCreatedEventBuilder businessPartnerId(final String businessPartnerId) {
        this.businessPartnerId = businessPartnerId;
        return this;
    }

    public PreziusBillingCreatedEventBuilder controlOffice(final String controlOffice) {
        this.controlOffice = controlOffice;
        return this;
    }

    public PreziusBillingCreatedEventBuilder invoiceId(final String invoiceId) {
        this.invoiceId = invoiceId;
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
    protected PreziusBillingCreatedEventBuilder self() {
        return this;
    }

    @Override
    public PreziusBillingCreatedEvent build() {
        if (this.billableBusinessId == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusBillingCreatedEvent.orderReference.orderBusinessId");
        }

        if (this.billableId == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusBillingCreatedEvent.orderReference.orderId");
        }

        if (this.billingType == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusBillingCreatedEvent.orderReference.orderType");
        }

        if (this.controlOffice == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusBillingCreatedEvent.businessPartnerReference.controlOffice");
        }

        final BillingCreatedOrderReference orderReference = BillingCreatedOrderReference.newBuilder()
                                                                                        .setType(billingType.name())
                                                                                        .setBillableBusinessId(billableBusinessId)
                                                                                        .setBillableId(billableId)
                                                                                        .setBillingType(ch.admin.bazg.prezius.BillingType.valueOf(billingType.name()))
                                                                                        .build();

        final BillingCreatedBusinessPartnerReference businessPartnerReference = BillingCreatedBusinessPartnerReference.newBuilder()
                .setBusinessPartnerId(businessPartnerId)
                .setControlOffice(controlOffice)
                .build();

        final BillingCreatedInvoiceReference invoiceReference = BillingCreatedInvoiceReference.newBuilder()
                                                                  .setInvoiceId(invoiceId)
                                                                  .build();

        final PreziusBillingCreatedEventReferences references = PreziusBillingCreatedEventReferences
                .newBuilder()
                .setOrderReference(orderReference)
                .setBusinessPartnerReference(businessPartnerReference)
                .setInvoiceReference(invoiceReference)
                .build();

        setReferences(references);

        return super.build();
    }
}
