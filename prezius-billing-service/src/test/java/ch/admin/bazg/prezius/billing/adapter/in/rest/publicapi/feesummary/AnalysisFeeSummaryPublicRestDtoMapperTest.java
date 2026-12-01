package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.feesummary;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisFeeSummaryQuery;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertWith;

class AnalysisFeeSummaryPublicRestDtoMapperTest {

    AnalysisFeeSummaryPublicRestDtoMapper mapper = new AnalysisFeeSummaryPublicRestDtoMapperImpl();

    @Test
    void testMapping() {
        final GetAnalysisFeeSummaryQuery.Output output = new GetAnalysisFeeSummaryQuery.Output(
                BigDecimal.valueOf(16.3),
                true,
                List.of(new GetAnalysisFeeSummaryQuery.Output.AnalysisPositionCost(
                        UUID.randomUUID(),
                        213,
                        BigDecimal.valueOf(657.43)
                ))
        );

        assertWith(mapper.toFeeSummaryDto(output), dto -> {
            assertThat(dto.getTotalCostWithVat()).isEqualTo(output.totalCostWithVat());
            assertThat(dto.getFurtherFees()).isEqualTo(output.furtherFees());
            assertThat(dto.getPositionCosts()).hasSameSizeAs(output.positionCosts());
            assertWith(dto.getPositionCosts().getFirst(), positionCost -> {
                assertThat(positionCost.getPositionId()).isEqualTo(output.positionCosts().getFirst().positionId());
                assertThat(positionCost.getNumber()).isEqualTo(output.positionCosts().getFirst().number());
                assertThat(positionCost.getTotalCosts()).isEqualTo(output.positionCosts().getFirst().totalCosts());
            });
        });
    }

}