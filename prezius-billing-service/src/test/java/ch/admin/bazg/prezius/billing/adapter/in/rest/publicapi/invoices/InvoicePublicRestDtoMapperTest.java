package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.invoices;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetInvoiceByIdQuery;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {InvoicePublicRestDtoMapperImpl.class})
class InvoicePublicRestDtoMapperTest {

    @Autowired
    private InvoicePublicRestDtoMapper mapperUnderTest;


    @Test
    void toDto_whenCalled_thenReturnMapped() {

        final var output = new GetInvoiceByIdQuery.Output(
                UUID.randomUUID(),
                null,
                "businessPartner",
                "intermBp",
                "bpId", "intermBpId", ControlOffice.BASC, null, null);

        final var mapped = mapperUnderTest.toDto(output);

        assertThat(mapped.id()).isEqualTo(output.id());
        assertThat(mapped.businessId()).isEqualTo(output.businessId());
        assertThat(mapped.businessPartnerId()).isEqualTo(output.businessPartnerId());
        assertThat(mapped.intermediaryBusinessPartnerId()).isEqualTo(output.intermediaryBusinessPartnerId());
        assertThat(mapped.office()).isEqualTo(output.office());
    }

}