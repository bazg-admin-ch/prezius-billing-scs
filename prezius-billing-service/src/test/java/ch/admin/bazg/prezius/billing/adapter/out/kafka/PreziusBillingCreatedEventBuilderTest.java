package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.prezius.BillingType;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PreziusBillingCreatedEventBuilderTest {

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void whenBillingTypeHallmarkingOrder_thenBuildEvent() {
        final var event = PreziusBillingCreatedEventBuilder.create()
                                                           .billableBusinessId("orderBusinessId3455")
                                                           .billableId("bid6545")
                                                           .billingType(Billing.BillingType.HALLMARKING_ORDER)
                                                           .businessPartnerId("businessPartnerId6545")
                                                           .controlOffice("NE")
                                                           .invoiceId("invoiceId6545")
                                                           .idempotenceId("idempotenceId")
                                                           .build();

        assertThat(event.getReferences().getOrderReference().getType()).isEqualTo(BillingType.HALLMARKING_ORDER.name());
        assertThat(event.getReferences().getOrderReference().getBillingType()).isEqualTo(BillingType.HALLMARKING_ORDER);
        assertThat(event.getReferences().getOrderReference().getBillableId()).isEqualTo("bid6545");
        assertThat(event.getReferences().getOrderReference().getBillableBusinessId()).isEqualTo("orderBusinessId3455");
        assertThat(event.getReferences().getBusinessPartnerReference().getBusinessPartnerId()).isEqualTo("businessPartnerId6545");
        assertThat(event.getReferences().getBusinessPartnerReference().getControlOffice()).isEqualTo("NE");
        assertThat(event.getReferences().getInvoiceReference().getInvoiceId()).isEqualTo("invoiceId6545");
        assertThat(event.getIdentity().getIdempotenceId()).isEqualTo("idempotenceId");
    }

    @Test
    void whenBillingTypeApplication_thenBuildEvent() {
        final var event = PreziusBillingCreatedEventBuilder.create()
                                                           .billableBusinessId("registrationBusinessId3455")
                                                           .billableId("bid689")
                                                           .billingType(Billing.BillingType.APPLICATION)
                                                           .businessPartnerId("businessPartnerId6545")
                                                           .controlOffice("NE")
                                                           .invoiceId("invoiceId6545")
                                                           .idempotenceId("idempotenceId")
                                                           .build();

        assertThat(event.getReferences().getOrderReference().getType()).isEqualTo(BillingType.APPLICATION.name());
        assertThat(event.getReferences().getOrderReference().getBillingType()).isEqualTo(BillingType.APPLICATION);
        assertThat(event.getReferences().getOrderReference().getBillableId()).isEqualTo("bid689");
        assertThat(event.getReferences().getOrderReference().getBillableBusinessId()).isEqualTo("registrationBusinessId3455");
        assertThat(event.getReferences().getBusinessPartnerReference().getBusinessPartnerId()).isEqualTo("businessPartnerId6545");
        assertThat(event.getReferences().getBusinessPartnerReference().getControlOffice()).isEqualTo("NE");
        assertThat(event.getReferences().getInvoiceReference().getInvoiceId()).isEqualTo("invoiceId6545");
        assertThat(event.getIdentity().getIdempotenceId()).isEqualTo("idempotenceId");
    }

    @Test
    void whenOrderBusinessIdIsNull_thenThrowException() {
        final var builder = PreziusBillingCreatedEventBuilder.create()
                                                             .billableBusinessId(null)
                                                             .billableId("o87")
                                                             .billingType(Billing.BillingType.HALLMARKING_ORDER)
                                                             .businessPartnerId("businessPartnerId6545")
                                                             .controlOffice("NE")
                                                             .invoiceId("invoiceId6545")
                                                             .idempotenceId("idempotenceId");


        assertThrows(AvroMessageBuilderException.class, builder::build);
    }

    @Test
    void whenOrderIdIsNull_thenThrowException() {
        final var builder = PreziusBillingCreatedEventBuilder.create()
                                                             .billableBusinessId("ob87")
                                                             .billableId(null)
                                                             .billingType(Billing.BillingType.HALLMARKING_ORDER)
                                                             .businessPartnerId("businessPartnerId6545")
                                                             .controlOffice("NE")
                                                             .invoiceId("invoiceId6545")
                                                             .idempotenceId("idempotenceId");


        assertThrows(AvroMessageBuilderException.class, builder::build);
    }

    @Test
    void whenBillingTypeIsNull_thenThrowException() {
        final var builder = PreziusBillingCreatedEventBuilder.create()
                                                             .billableBusinessId("ob87")
                                                             .billableId("o87")
                                                             .businessPartnerId("businessPartnerId6545")
                                                             .controlOffice("NE")
                                                             .invoiceId("invoiceId6545")
                                                             .idempotenceId("idempotenceId");


        assertThrows(AvroMessageBuilderException.class, builder::build);
    }

    @Test
    void whenBusinessPartnerIdIsNull_thenBuildEventWithoutBusinessPartnerId() {
        final var event = PreziusBillingCreatedEventBuilder.create()
                .billableBusinessId("orderBusinessId3455")
                .billableId("bid6545")
                .billingType(Billing.BillingType.HALLMARKING_ORDER)
                .businessPartnerId(null)
                .controlOffice("NE")
                .invoiceId("invoiceId6545")
                .idempotenceId("idempotenceId")
                .build();

        assertThat(event.getReferences().getBusinessPartnerReference().getBusinessPartnerId()).isNull();
        assertThat(event.getReferences().getBusinessPartnerReference().getControlOffice()).isEqualTo("NE");
    }

    @Test
    void whenControlOfficeIsNull_thenThrowException() {
        final var builder = PreziusBillingCreatedEventBuilder.create()
                .billableBusinessId("orderBusinessId3455")
                .billableId("bid6545")
                .billingType(Billing.BillingType.HALLMARKING_ORDER)
                .businessPartnerId("businessPartnerId6545")
                .controlOffice(null)
                .invoiceId("invoiceId6545")
                .idempotenceId("idempotenceId");

        assertThrows(AvroMessageBuilderException.class, builder::build);
    }
}
