package ch.admin.bazg.prezius.billing.domain.domainservice.analysisbilling;

import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.domainservice.VatCalculator;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisPositionInfo;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class AnalysisBillingCalculationService {

    public static AnalysisBilling calculate(final AnalysisOrder order, final AnalysisFee analysisFee, final BusinessPartner businessPartner,
                                            final List<AnalysisPositionInfo> analysisPositionInfos) {
        final var additionalCosts = AnalysisAdditionalCostsCalculationService.calculate(order, analysisFee);
        final var billingPositions = AnalysisPositionCalculationService.calculate(order, analysisPositionInfos);
        final String country = businessPartner.getAddressCountry();

        final var totalPositionCosts = calculateTotalPositionCosts(billingPositions);

        final var totalCostsWithoutVat = totalPositionCosts
                .add(additionalCosts.packingCosts())
                .add(additionalCosts.shippingCosts());
        final var vat = VatCalculator.calculate(totalCostsWithoutVat, country);
        final var totalCostsWithVat = totalCostsWithoutVat
                .add(vat.getVatAmount());

        return AnalysisBilling.createNew(
                order.analysisType(),
                order.analysisOption(),
                order.arbitraryAnalysisNeeded(),
                order.clientReference(),
                order.metalsList(),
                additionalCosts,
                totalCostsWithoutVat,
                totalCostsWithVat,
                vat,
                billingPositions
        );
    }

    private static BigDecimal calculateTotalPositionCosts(final List<AnalysisBillingPosition> billingPositions) {
        return billingPositions
                .stream()
                .map(AnalysisBillingPosition::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
