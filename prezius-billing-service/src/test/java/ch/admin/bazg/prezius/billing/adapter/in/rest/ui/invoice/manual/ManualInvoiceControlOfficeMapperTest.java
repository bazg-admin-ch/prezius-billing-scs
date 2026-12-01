package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.manual;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = {ManualInvoiceControlOfficeMapperImpl.class})
class ManualInvoiceControlOfficeMapperTest {

    @Autowired
    private ManualInvoiceControlOfficeMapper mapper;

    @ParameterizedTest
    @EnumSource(ch.admin.bazg.prezius.billing.api.ui.model.ControlOffice.class)
    void givenApiControlOffice_whenToDomain_thenReturnMatchingDomainControlOffice(
            final ch.admin.bazg.prezius.billing.api.ui.model.ControlOffice apiControlOffice) {
        final var expected = ch.admin.bazg.prezius.common.domain.order.ControlOffice.valueOf(apiControlOffice.name());

        final var result = mapper.toDomain(apiControlOffice);

        assertThat(result).isEqualTo(expected);
    }
}
