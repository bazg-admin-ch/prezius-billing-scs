package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.positions;

import ch.admin.bazg.prezius.billing.api.ui.model.ManualInvoicePositionsResponseDto;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetManualInvoicePositionsQuery;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = {GetManualInvoicePositionsResponseMapperImpl.class})
class GetManualInvoicePositionsResponseMapperTest {

    @Autowired
    private GetManualInvoicePositionsResponseMapper mapper;

    @Test
    void givenQueryOutput_whenToResponseDto_thenMapVersionAndPositions() {
        final UUID positionId = UUID.randomUUID();
        final GetManualInvoicePositionsQuery.Output output = new GetManualInvoicePositionsQuery.Output(
                5L,
                List.of(new GetManualInvoicePositionsQuery.Output.Position(
                        positionId,
                        FeeRubric.OTHER_SERVICES_WITH_VAT,
                        new BigDecimal("100.00"),
                        new BigDecimal("108.10")))
        );

        final ManualInvoicePositionsResponseDto result = mapper.toResponseDto(output);

        assertThat(result.getInvoiceVersion()).isEqualTo(5L);
        assertThat(result.getPositions()).hasSize(1);
        assertThat(result.getPositions().getFirst().getPositionId()).isEqualTo(positionId);
        assertThat(result.getPositions().getFirst().getFeeRubric())
                .isEqualTo(ch.admin.bazg.prezius.billing.api.ui.model.FeeRubric.OTHER_SERVICES_WITH_VAT);
        assertThat(result.getPositions().getFirst().getCostNoVat()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(result.getPositions().getFirst().getCostWithVat()).isEqualByComparingTo(new BigDecimal("108.10"));
    }

    @ParameterizedTest
    @EnumSource(FeeRubric.class)
    void givenDomainFeeRubric_whenToApiFeeRubric_thenReturnMatchingApiEnum(final FeeRubric domainFeeRubric) {
        final ch.admin.bazg.prezius.billing.api.ui.model.FeeRubric result = mapper.toApiFeeRubric(domainFeeRubric);

        assertThat(result).isEqualTo(ch.admin.bazg.prezius.billing.api.ui.model.FeeRubric.valueOf(domainFeeRubric.name()));
    }
}
