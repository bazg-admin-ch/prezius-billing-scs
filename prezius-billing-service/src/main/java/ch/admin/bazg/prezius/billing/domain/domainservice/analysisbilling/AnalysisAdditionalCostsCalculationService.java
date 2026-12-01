package ch.admin.bazg.prezius.billing.domain.domainservice.analysisbilling;

import ch.admin.bazg.prezius.billing.domain.domainservice.BigDecimalScaleService;
import ch.admin.bazg.prezius.billing.domain.domainservice.HourlyRateCalculator;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AdditionalAnalysisBillingCosts;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisPosition;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class AnalysisAdditionalCostsCalculationService {
    private static final BigDecimal PACKING_FEE_HOURLY_RATE = new BigDecimal("90.00");

    public static AdditionalAnalysisBillingCosts calculate(final AnalysisOrder order, final AnalysisFee analysisFee) {
        final BigDecimal shippingFee = calculateShippingCosts(order);
        final BigDecimal packingFee = HourlyRateCalculator
                .calculateFee(PACKING_FEE_HOURLY_RATE, analysisFee.getPackingFeeHours());

        return new AdditionalAnalysisBillingCosts(
                shippingFee,
                packingFee
        );
    }

    private static BigDecimal calculateShippingCosts(final AnalysisOrder order) {
        final BigDecimal notScaled = order.positions().stream()
                .map(AnalysisPosition::deliveryCost)
                .reduce(BigDecimal::add)
                .orElse(BigDecimal.ZERO);
        return BigDecimalScaleService.scaleTwoDigits(notScaled);
    }
}
