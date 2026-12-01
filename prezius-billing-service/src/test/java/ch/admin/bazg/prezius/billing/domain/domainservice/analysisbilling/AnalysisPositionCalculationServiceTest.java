package ch.admin.bazg.prezius.billing.domain.domainservice.analysisbilling;

import ch.admin.bazg.prezius.billing.common.generators.AnalysisOrderGenerator;
import ch.admin.bazg.prezius.billing.common.generators.AnalysisPositionGenerator;
import ch.admin.bazg.prezius.billing.domain.exception.InvalidAnalysisOrderForBillingException;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBillingPosition;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisPositionInfo;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AnalysisPositionCalculationServiceTest {
    private final AnalysisPositionGenerator positionGenerator = new AnalysisPositionGenerator();
    private final AnalysisOrderGenerator orderGenerator = new AnalysisOrderGenerator();

    @Test
    void whenConformityEvaluation_thenCalculateWithBasePrice() {
        final var position = positionGenerator.generate();
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.CONFORMITY_EVALUATION)
                .positions(List.of(position))
                .ag(true)
                .pd(true));

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, null).getFirst();
        assertBillingPosition(billingPosition, position.id(), new BigDecimal("225.00"));
    }

    @Test
    void whenConformityEvaluationWithTimeTaken_thenCalculateWithBasePriceAndHourlyRate() {
        final var position = positionGenerator.generate();
        final var positionInfo = AnalysisPositionInfo.createWithoutOverridePrice(position, new BigDecimal("2.00"));
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.CONFORMITY_EVALUATION)
                .positions(List.of(position))
                .ag(true)
                .pd(true));

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, List.of(positionInfo)).getFirst();
        assertBillingPosition(billingPosition, position.id(), new BigDecimal("495.00"));
    }

    @Test
    void whenDeterminationOnSamples_thenCalculateWithBasePrice() {
        final var position = positionGenerator.generate();
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.DETERMINATION_ON_SAMPLES)
                .positions(List.of(position))
                .au(true)
                .ag(true)
                .pd(true));

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, null).getFirst();
        assertBillingPosition(billingPosition, position.id(), new BigDecimal("395.00"));
    }

    @Test
    void whenDeterminationOnSamplesWithTimeTaken_thenCalculateWithBasePriceAndHourlyRate() {
        final var position = positionGenerator.generate();
        final var positionInfo = AnalysisPositionInfo.createWithoutOverridePrice(position, new BigDecimal("1.00"));
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.DETERMINATION_ON_SAMPLES)
                .positions(List.of(position))
                .au(true)
                .ag(true)
                .pd(true));

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, List.of(positionInfo)).getFirst();
        assertBillingPosition(billingPosition, position.id(), new BigDecimal("530.00"));
    }

    @Test
    void whenDeterminationOnSamplesWithArbitraryAnalysis_thenReturnBilling() {
        final var position = positionGenerator.generate();
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.DETERMINATION_ON_SAMPLES)
                .arbitraryAnalysisNeeded(true)
                .positions(List.of(position))
                .au(true)
                .ag(true)
                .pd(true));

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, null).getFirst();
        assertBillingPosition(billingPosition, position.id(), new BigDecimal("790.00"));
    }

    @Test
    void whenDeterminationOnSamplesWithFusedLeadPathOption_thenReturnBilling() {
        final var position = positionGenerator.generate();
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.DETERMINATION_ON_SAMPLES)
                .analysisOption(AnalysisOption.FUSED_LEAD_PATH)
                .positions(List.of(position))
                .au(true)
                .ag(true)
                .pd(true));

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, null).getFirst();

        final var fusedLeadPathFee = new BigDecimal("300.00");
        assertBillingPosition(billingPosition, position.id(), new BigDecimal("395.00").add(fusedLeadPathFee));
    }

    @Test
    void whenDeterminationOnSamplesWithArbitraryAnalysisAndCleanSolutionOption_thenReturnBilling() {
        final var position = positionGenerator.generate();
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.DETERMINATION_ON_SAMPLES)
                .analysisOption(AnalysisOption.CLEAN_SOLUTION)
                .arbitraryAnalysisNeeded(true)
                .positions(List.of(position))
                .au(true)
                .ag(true)
                .pd(true));

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, null).getFirst();

        final var cleanSolutionFee = new BigDecimal("100.00");
        assertBillingPosition(billingPosition, position.id(), new BigDecimal("790.00").add(cleanSolutionFee));
    }

    @Test
    void whenDeterminationOnMeltingPoint_thenCalculateWithBasePrice() {
        final var position = positionGenerator.generate();
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.DETERMINATION_ON_MELTING_POINT)
                .positions(List.of(position))
                .au(true)
                .pd(true)
                .pt(true));

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, null).getFirst();
        assertBillingPosition(billingPosition, position.id(), new BigDecimal("575.00"));
    }

    @Test
    void whenDeterminationOnMeltingPoint_thenCalculateWithBasePriceAndHourlyRate() {
        final var position = positionGenerator.generate();
        final var positionInfo = AnalysisPositionInfo.createWithoutOverridePrice(position, new BigDecimal("4.00"));
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.DETERMINATION_ON_MELTING_POINT)
                .positions(List.of(position))
                .au(true)
                .pd(true)
                .pt(true));

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, List.of(positionInfo)).getFirst();
        assertBillingPosition(billingPosition, position.id(), new BigDecimal("1115.00"));
    }

    @Test
    void whenDeterminationOnMeltingPointWithArbitraryAnalysis_thenReturnBilling() {
        final var position = positionGenerator.generate();
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.DETERMINATION_ON_MELTING_POINT)
                .arbitraryAnalysisNeeded(true)
                .positions(List.of(position))
                .au(true)
                .pd(true)
                .pt(true));

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, null).getFirst();
        assertBillingPosition(billingPosition, position.id(), new BigDecimal("1100.00"));
    }

    @Test
    void whenDeterminationOnMeltingPointWithContaminatedSolutionOption_thenReturnBilling() {
        final var position = positionGenerator.generate();
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.DETERMINATION_ON_MELTING_POINT)
                .analysisOption(AnalysisOption.CONTAMINATED_SOLUTION)
                .positions(List.of(position))
                .au(true)
                .pd(true)
                .pt(true));

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, null).getFirst();

        final var contaminatedSolutionFee = new BigDecimal("300.00");
        assertBillingPosition(billingPosition, position.id(), new BigDecimal("575.00").add(contaminatedSolutionFee));
    }

    @Test
    void whenDeterminationOnMeltingPointWithArbitraryAnalysisAndOtherMethodOption_thenReturnBilling() {
        final var position = positionGenerator.generate();
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.DETERMINATION_ON_MELTING_POINT)
                .analysisOption(AnalysisOption.OTHER_METHOD)
                .arbitraryAnalysisNeeded(true)
                .positions(List.of(position))
                .au(true)
                .pd(true)
                .pt(true));

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, null).getFirst();

        final var otherMethodFee = new BigDecimal("120.00");
        assertBillingPosition(billingPosition, position.id(), new BigDecimal("1100.00").add(otherMethodFee));
    }

    @Test
    void whenConformityEvaluationCoating_thenReturnBilling() {
        final var position = positionGenerator.generate();
        final var positionInfo = AnalysisPositionInfo.createWithoutOverridePrice(position, new BigDecimal("2.50"));
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.CONFORMITY_EVALUATION_COATING)
                .positions(List.of(position))
                .au(true)
                .pd(true)
                .pt(true));

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, List.of(positionInfo)).getFirst();
        assertBillingPosition(billingPosition, position.id(), new BigDecimal("337.50"));
    }

    @Test
    void whenExpertiseOnFinishedGoods_thenReturnBilling() {
        final var position = positionGenerator.generate();
        final var positionInfo = AnalysisPositionInfo.createWithoutOverridePrice(position, new BigDecimal("3.25"));
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.EXPERTISE_ON_FINISHED_GOODS)
                .positions(List.of(position))
                .au(true)
                .pt(true));

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, List.of(positionInfo)).getFirst();
        assertBillingPosition(billingPosition, position.id(), new BigDecimal("438.75"));
    }

    @Test
    void whenDeterminationCompositionWithLayers_thenReturnBilling() {
        final var position = positionGenerator.generate();
        final var positionInfo = AnalysisPositionInfo.createWithoutOverridePrice(position, new BigDecimal("3.25"));
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.DETERMINATION_COMPOSITION_WITH_LAYERS)
                .positions(List.of(position))
                .au(true)
                .pt(true));

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, List.of(positionInfo)).getFirst();
        assertBillingPosition(billingPosition, position.id(), new BigDecimal("438.75"));
    }

    @Test
    void whenMultiplePositionsMetalBased_thenReturnBilling() {
        final var positions = List.of(
                positionGenerator.generate(p -> p.number(1)),
                positionGenerator.generate(p -> p.number(2)));
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.DETERMINATION_ON_MELTING_POINT)
                .analysisOption(AnalysisOption.CLEAN_SOLUTION)
                .arbitraryAnalysisNeeded(true)
                .positions(positions)
                .au(true)
                .ag(true));

        final var billingPositions = AnalysisPositionCalculationService.calculate(order, null);

        final var cleanSolution = new BigDecimal("100.00");
        assertThat(billingPositions).hasSize(2);
        assertBillingPosition(billingPositions.get(0), positions.getFirst().id(), 1, new BigDecimal("420.00").add(cleanSolution));
        assertBillingPosition(billingPositions.get(1), positions.get(1).id(), 2, new BigDecimal("420.00").add(cleanSolution));
    }

    @Test
    void whenMultiplePositionTimeBased_thenReturnBilling() {
        final var positions = List.of(
                positionGenerator.generate(p -> p.number(1)),
                positionGenerator.generate(p -> p.number(2)));
        final var positionInfos = List.of(
                AnalysisPositionInfo.createWithoutOverridePrice(positions.get(0), new BigDecimal("4.25")),
                AnalysisPositionInfo.createWithoutOverridePrice(positions.get(1), new BigDecimal("1.75"))
        );
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.EXPERTISE_ON_FINISHED_GOODS)
                .positions(positions)
                .au(true)
                .ag(true));

        final var billingPositions = AnalysisPositionCalculationService.calculate(order, positionInfos);
        assertBillingPosition(billingPositions.get(0), positions.getFirst().id(), 1, new BigDecimal("573.75"));
        assertBillingPosition(billingPositions.get(1), positions.get(1).id(), 2, new BigDecimal("236.25"));
    }

    @Test
    void whenSamplesFromHallmarkingOrSamplesFromOtherProcesses_thenThrow() {
        final var orderSamplesFromHallmarking = orderGenerator.generate(o -> o.analysisType(AnalysisType.SAMPLES_FROM_HALLMARKING));
        final var orderSamplesFromOtherProcesses = orderGenerator.generate(o -> o.analysisType(AnalysisType.SAMPLES_FROM_OTHER_PROCESSES));

        assertThrows(InvalidAnalysisOrderForBillingException.class, () -> AnalysisPositionCalculationService.calculate(orderSamplesFromHallmarking, null));
        assertThrows(InvalidAnalysisOrderForBillingException.class, () -> AnalysisPositionCalculationService.calculate(orderSamplesFromOtherProcesses, null));
    }

    @Test
    void whenConformityEvaluationHasArbitraryAnalysisNeeded_thenIgnoreMultiplier() {
        final var position = positionGenerator.generate();
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.CONFORMITY_EVALUATION)
                .arbitraryAnalysisNeeded(true)
                .positions(List.of(position))
                .ag(true)
                .pd(true));

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, null).getFirst();
        assertBillingPosition(billingPosition, position.id(), new BigDecimal("225.00"));
    }

    @Test
    void whenCustomPriceIsSetForOnePosition_thenSetCustomPrice() {
        final var position = positionGenerator.generate();
        final var customPrice = BigDecimal.valueOf(145.78);
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.CONFORMITY_EVALUATION)
                .positions(List.of(position))
                .ag(true)
                .pd(true));
        final var analysisPositionInfo = new AnalysisPositionInfo(position, BigDecimal.ONE, customPrice);

        final var billingPosition = AnalysisPositionCalculationService.calculate(order, List.of(analysisPositionInfo)).getFirst();

        assertBillingPosition(billingPosition, position.id(), customPrice);
    }

    private void assertBillingPosition(final AnalysisBillingPosition billingPosition, final UUID expectedPositionId, final BigDecimal expectedPrice) {
        assertBillingPosition(billingPosition, expectedPositionId, 1, expectedPrice);
    }

    private void assertBillingPosition(final AnalysisBillingPosition billingPosition, final UUID expectedPositionId, final int expectedPositionNumber, final BigDecimal expectedPrice) {
        assertThat(billingPosition.getPositionId()).isEqualTo(expectedPositionId);
        assertThat(billingPosition.getPositionNumber()).isEqualTo(expectedPositionNumber);
        assertThat(billingPosition.getDescription()).isEqualTo("desc");
        assertThat(billingPosition.getPrice()).isEqualTo(expectedPrice);
    }
}
