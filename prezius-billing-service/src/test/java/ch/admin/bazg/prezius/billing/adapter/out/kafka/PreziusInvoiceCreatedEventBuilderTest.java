package ch.admin.bazg.prezius.billing.adapter.out.kafka;

import ch.admin.bazg.prezius.PreziusInvoiceCreatedEvent;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PreziusInvoiceCreatedEventBuilderTest {

    private static final UUID INVOICE_ID = UUID.randomUUID();

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void create_whenInvoiceWithInvoiceItemExist_thenReceivePreziusInvoiceCreatedEvent() {
        //arrange
        final String businessPartnerId = "1234567";
        final var expectedInvoice = InvoiceGenerator.generate(i -> i
                        .businessPartnerId(businessPartnerId)
                        .office(ControlOffice.BASC));
        ReflectionTestUtils.setField(expectedInvoice, "id", INVOICE_ID);

        //act
        final String idempotenceId = "idempotenceId";
        final PreziusInvoiceCreatedEvent event = PreziusInvoiceCreatedEventBuilder.create()
                                                                                  .setInvoiceId(expectedInvoice.getId())
                                                                                  .setBusinessPartnerId(expectedInvoice.getBusinessPartnerId())
                                                                                  .setIntermediaryBusinessPartnerId(expectedInvoice.getIntermediaryBusinessPartnerId())
                                                                                  .setControlOffice(expectedInvoice.getOffice())
                                                                                  .idempotenceId(idempotenceId)
                                                                                  .build();

        //assert
        assertThat(event.getReferences().getInvoiceReference().getInvoiceId()).isEqualTo(INVOICE_ID.toString());
        assertThat(event.getReferences().getBusinessPartnerAndIntermediaryReference().getBusinessPartnerId()).isEqualTo(expectedInvoice.getBusinessPartnerId());
        assertThat(event.getReferences().getBusinessPartnerAndIntermediaryReference().getIntermediaryBusinessPartnerId()).isEqualTo(expectedInvoice.getIntermediaryBusinessPartnerId());
        assertThat(event.getReferences().getControlOfficeReference().getControlOffice()).isEqualTo(expectedInvoice.getOffice().name());
    }

    @Test
    void givenBusinessPartnerIdIsNull_whenBuild_thenBuildEventWithoutBusinessPartner() {
        final PreziusInvoiceCreatedEvent event = PreziusInvoiceCreatedEventBuilder.create()
                                                                                  .setInvoiceId(INVOICE_ID)
                                                                                  .setBusinessPartnerId(null)
                                                                                  .setIntermediaryBusinessPartnerId(null)
                                                                                  .setControlOffice(ControlOffice.BASC)
                                                                                  .idempotenceId("idempotenceId")
                                                                                  .build();

        assertThat(event.getReferences().getBusinessPartnerAndIntermediaryReference().getBusinessPartnerId()).isNull();
        assertThat(event.getReferences().getBusinessPartnerAndIntermediaryReference().getIntermediaryBusinessPartnerId()).isNull();
    }

    @Test
    void givenIntermediaryBusinessPartnerIdIsNull_whenBuild_thenBuildEventWithoutIntermediary() {
        final PreziusInvoiceCreatedEvent event = PreziusInvoiceCreatedEventBuilder.create()
                                                                                  .setInvoiceId(INVOICE_ID)
                                                                                  .setBusinessPartnerId("1234567")
                                                                                  .setIntermediaryBusinessPartnerId(null)
                                                                                  .setControlOffice(ControlOffice.BASC)
                                                                                  .idempotenceId("idempotenceId")
                                                                                  .build();

        assertThat(event.getReferences().getBusinessPartnerAndIntermediaryReference().getBusinessPartnerId()).isEqualTo("1234567");
        assertThat(event.getReferences().getBusinessPartnerAndIntermediaryReference().getIntermediaryBusinessPartnerId()).isNull();
    }
}
