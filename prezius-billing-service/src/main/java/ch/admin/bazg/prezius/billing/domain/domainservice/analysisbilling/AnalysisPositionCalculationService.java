package ch.admin.bazg.prezius.billing.domain.domainservice.analysisbilling;

import ch.admin.bazg.prezius.billing.domain.domainservice.HourlyRateCalculator;
import ch.admin.bazg.prezius.billing.domain.exception.InvalidAnalysisOrderForBillingException;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBillingPosition;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisFeesPerMetal;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrderCostInfo;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisPosition;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisPositionInfo;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class AnalysisPositionCalculationService {
    private static final AnalysisFeesPerMetal CONFORMITY_EVALUATION_METALS_FEES = new AnalysisFeesPerMetal(
            new BigDecimal("80.00"),
            new BigDecimal("55.00"),
            new BigDecimal("170.00"),
            new BigDecimal("170.00")
    );
    private static final AnalysisFeesPerMetal DETERMINATION_ON_SAMPLES_METALS_FEES = new AnalysisFeesPerMetal(
            new BigDecimal("105.00"),
            new BigDecimal("80.00"),
            new BigDecimal("210.00"),
            new BigDecimal("210.00")
    );
    private static final AnalysisFeesPerMetal DETERMINATION_ON_MELTING_POINT_METALS_FEES = new AnalysisFeesPerMetal(
            new BigDecimal("105.00"),
            new BigDecimal("80.00"),
            new BigDecimal("210.00"),
            new BigDecimal("210.00")
    );
    private static final Map<AnalysisType, AnalysisFeesPerMetal> analysisFeesPerMetal = Map.of(
            AnalysisType.CONFORMITY_EVALUATION, CONFORMITY_EVALUATION_METALS_FEES,
            AnalysisType.DETERMINATION_ON_SAMPLES, DETERMINATION_ON_SAMPLES_METALS_FEES,
            AnalysisType.DETERMINATION_ON_MELTING_POINT, DETERMINATION_ON_MELTING_POINT_METALS_FEES
    );

    private static final Map<AnalysisOption, BigDecimal> analysisOptionFees = Map.of(
            AnalysisOption.FUSED_LEAD_PATH, new BigDecimal("300.00"),
            AnalysisOption.CLEAN_SOLUTION, new BigDecimal("100.00"),
            AnalysisOption.CONTAMINATED_SOLUTION, new BigDecimal("300.00"),
            AnalysisOption.OTHER_METHOD, new BigDecimal("120.00")
    );

    private static final BigDecimal DETERMINATION_ON_MELTING_POINT_POSITION_FLAT_FEE = new BigDecimal("50.00");
    private static final BigDecimal ARBITRARY_ANALYSIS_MULTIPLIER = new BigDecimal("2");
    private static final Set<AnalysisType> HAS_ARBITRARY_ANALYSIS_MULTIPLIER = Set.of(
            AnalysisType.DETERMINATION_ON_SAMPLES, AnalysisType.DETERMINATION_ON_MELTING_POINT
    );

    private static final BigDecimal HOURLY_RATE = new BigDecimal("135.00");

    public static List<AnalysisBillingPosition> calculate(final AnalysisOrderCostInfo orderCostInfo, final List<AnalysisPositionInfo> analysisPositionInfos) {
        if (Set.of(AnalysisType.SAMPLES_FROM_HALLMARKING, AnalysisType.SAMPLES_FROM_OTHER_PROCESSES).contains(orderCostInfo.analysisType())) {
            throw new InvalidAnalysisOrderForBillingException(orderCostInfo.analysisType());
        }

        final BigDecimal metalBasedCostsForSinglePosition = calculateMetalBasedCostsForSinglePosition(orderCostInfo);
        return orderCostInfo.positions().stream()
                    .map(position -> extractAnalysisPositionInfo(analysisPositionInfos, position))
                    .map(positionInfo -> generateAnalysisBillingPosition(positionInfo, metalBasedCostsForSinglePosition))
                    .toList();
    }

    private static BigDecimal calculateMetalBasedCostsForSinglePosition(final AnalysisOrderCostInfo orderCostInfo) {
        final AnalysisFeesPerMetal metalsFees = analysisFeesPerMetal.getOrDefault(orderCostInfo.analysisType(), AnalysisFeesPerMetal.createEmpty());

        final BigDecimal multiplier = HAS_ARBITRARY_ANALYSIS_MULTIPLIER.contains(orderCostInfo.analysisType()) && orderCostInfo.arbitraryAnalysisNeeded()
                ? ARBITRARY_ANALYSIS_MULTIPLIER: BigDecimal.ONE;
        final BigDecimal flatCosts = orderCostInfo.analysisType().equals(AnalysisType.DETERMINATION_ON_MELTING_POINT) ? DETERMINATION_ON_MELTING_POINT_POSITION_FLAT_FEE : BigDecimal.ZERO;
        final BigDecimal analysisOptionCosts = orderCostInfo.analysisOption() != null ? analysisOptionFees.get(orderCostInfo.analysisOption()) : BigDecimal.ZERO;

        final BigDecimal goldCosts = orderCostInfo.au() ? metalsFees.auFee() : BigDecimal.ZERO;
        final BigDecimal silverCosts = orderCostInfo.ag() ? metalsFees.agFee() : BigDecimal.ZERO;
        final BigDecimal palladiumCosts = orderCostInfo.pd() ? metalsFees.pdFee() : BigDecimal.ZERO;
        final BigDecimal platinumCosts = orderCostInfo.pt() ? metalsFees.ptFee() : BigDecimal.ZERO;
        final BigDecimal metalCosts = goldCosts
                .add(silverCosts)
                .add(palladiumCosts)
                .add(platinumCosts);

        final BigDecimal metalCostsMultiplied = metalCosts.multiply(multiplier);
        return metalCostsMultiplied
                .add(flatCosts).add(analysisOptionCosts);
    }

    private static AnalysisBillingPosition generateAnalysisBillingPosition(
            final AnalysisPositionInfo analysisPositionInfo,
            final BigDecimal metalBasedCostsForSinglePosition) {
        final BigDecimal totalCosts = calculateTotalCostsForSinglePosition(analysisPositionInfo, metalBasedCostsForSinglePosition);
        return AnalysisBillingPosition.createNew(
                analysisPositionInfo.position().id(),
                analysisPositionInfo.position().number(),
                analysisPositionInfo.position().description(),
                totalCosts);
    }

    private static BigDecimal calculateTotalCostsForSinglePosition(
            final AnalysisPositionInfo analysisPositionInfo,
            final BigDecimal metalBasedCostsForSinglePosition) {
        if (analysisPositionInfo.overridePrice() != null) {
            return analysisPositionInfo.overridePrice();
        }
        final BigDecimal hourlyBasedCosts = calculateHourlyBasedPositionCosts(analysisPositionInfo);

        return metalBasedCostsForSinglePosition.add(hourlyBasedCosts);
    }

    private static BigDecimal calculateHourlyBasedPositionCosts(final AnalysisPositionInfo analysisPositionInfo) {
        final BigDecimal hours = analysisPositionInfo.timeTaken();
        return HourlyRateCalculator.calculateFee(HOURLY_RATE, hours);
    }

    private static AnalysisPositionInfo extractAnalysisPositionInfo(final List<AnalysisPositionInfo> analysisPositionInfoList, final AnalysisPosition position) {
        return Optional.ofNullable(analysisPositionInfoList).orElse(List.of())
                .stream()
                .filter(analysisPositionInfo -> analysisPositionInfo.position().id().equals(position.id()))
                .findFirst()
                .orElse(AnalysisPositionInfo.createWithoutOverridePrice(position, BigDecimal.ZERO));
    }

}
