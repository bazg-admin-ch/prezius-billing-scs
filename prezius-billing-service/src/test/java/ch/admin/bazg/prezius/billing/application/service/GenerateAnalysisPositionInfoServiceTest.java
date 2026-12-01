package ch.admin.bazg.prezius.billing.application.service;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetAnalysisFeeHoursPort;
import ch.admin.bazg.prezius.billing.common.generators.AnalysisOrderGenerator;
import ch.admin.bazg.prezius.billing.common.generators.AnalysisPositionGenerator;
import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisPositionFeeGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GenerateAnalysisPositionInfoServiceTest {

    @Mock
    private GetAnalysisFeeHoursPort getAnalysisFeeHoursPort;

    @InjectMocks
    private GenerateAnalysisPositionInfoService serviceUnderTest;

    private final AnalysisPositionGenerator positionGenerator  = new AnalysisPositionGenerator();
    private final AnalysisOrderGenerator orderGenerator = new AnalysisOrderGenerator();
    private final AnalysisPositionFeeGenerator analysisPositionFeeGenerator = new AnalysisPositionFeeGenerator();
    private final FeeGenerator feeGenerator = new FeeGenerator();

    @Test
    void whenFeeHoursAndPositionExist_thenReturnAnalysisPositionInfoList() {
        final var positionId1 = UUID.randomUUID();
        final var position1 = positionGenerator.generate(p -> p.id(positionId1));
        final var analysisFeeHoursPosition1 = BigDecimal.TEN;

        final var positionId2 = UUID.randomUUID();
        final var position2 = positionGenerator.generate(p -> p.id(positionId2));
        final var analysisFeeHoursPosition2 = BigDecimal.valueOf(1.5);
        final var overridePrice = BigDecimal.valueOf(30.40);

        final var order = orderGenerator.generate(o -> o.positions(List.of(position1, position2)));

        when(getAnalysisFeeHoursPort.getAnalysisFeeHoursPerPosition(order.orderId()))
                .thenReturn(Map.of(
                        positionId1, analysisFeeHoursPosition1,
                        positionId2, analysisFeeHoursPosition2
                        ));
        final var analysisPositionFee = analysisPositionFeeGenerator.generate(pf -> pf.positionId(positionId2).overridePrice(overridePrice));
        final var analysisFee = feeGenerator.generateForAnalysis(f -> f.analysisPositionFees(List.of(analysisPositionFee)));

        final var result = serviceUnderTest.generate(order, analysisFee);

        assertThat(result).hasSize(2);
        assertThat(result.getFirst().position()).isEqualTo(position1);
        assertThat(result.getFirst().timeTaken()).isEqualByComparingTo(analysisFeeHoursPosition1);
        assertThat(result.getFirst().overridePrice()).isNull();
        assertThat(result.get(1).position()).isEqualTo(position2);
        assertThat(result.get(1).timeTaken()).isEqualByComparingTo(analysisFeeHoursPosition2);
        assertThat(result.get(1).overridePrice()).isEqualTo(overridePrice);
    }

    @Test
    void whenOrderHasNoPositions_thenReturnEmptyList() {
        final var order = orderGenerator.generate(o -> o.positions(List.of()));

        final var result = serviceUnderTest.generate(order, feeGenerator.generateForAnalysis());

        assertThat(result).isEmpty();
    }

    @Test
    void whenNoAnalysisFeeAreFound_thenReturnWithZeroHours() {
        final var positionId1 = UUID.randomUUID();
        final var position1 = positionGenerator.generate(p -> p.id(positionId1));

        final var order = orderGenerator.generate(o -> o.positions(List.of(position1)));

        when(getAnalysisFeeHoursPort.getAnalysisFeeHoursPerPosition(order.orderId())).thenReturn(Map.of());

        final var result = serviceUnderTest.generate(order, feeGenerator.generateForAnalysis());

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().position()).isEqualTo(position1);
        assertThat(result.getFirst().timeTaken()).isEqualTo(BigDecimal.ZERO);
    }

}