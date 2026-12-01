package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.feesummary;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetHallmarkingFeeSummaryQuery;
import ch.admin.bazg.prezius.billing.publicapi.model.HallmarkingFeeSummaryResponseDto;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {HallmarkingFeeSummaryPublicRestDtoMapperImpl.class})
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class HallmarkingFeeSummaryPublicRestDtoMapperTest {

    private final HallmarkingFeeSummaryPublicRestDtoMapper mapperUnderTest;

    @Test
    void toDto_whenReceiveOutput_thenMapToFeeSummaryDto() {
        final var outputGetFeeSummaryQuery = generateOutput();

        final HallmarkingFeeSummaryResponseDto feeSummaryPublicRestDto = this.mapperUnderTest.toFeeSummaryDto(outputGetFeeSummaryQuery);

        assertThat(feeSummaryPublicRestDto)
                .usingRecursiveComparison()
                .isEqualTo(outputGetFeeSummaryQuery);
    }

    private GetHallmarkingFeeSummaryQuery.Output generateOutput() {
        final var outputPositionCost = GetHallmarkingFeeSummaryQuery.Output.PositionCostOutput.builder()
                .number(1)
                .positionId(UUID.randomUUID())
                .pieceCount(10)
                .pricePerPiece(BigDecimal.valueOf(10))
                .totalPrice(BigDecimal.valueOf(180))
                .build();
        return GetHallmarkingFeeSummaryQuery.Output.builder()
                .totalCostWithVat(BigDecimal.valueOf(200))
                .furtherFees(true)
                .positionCosts(List.of(outputPositionCost))
                .build();
    }

}
