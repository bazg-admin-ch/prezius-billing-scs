package ch.admin.bazg.prezius.billing.domain.domainservice.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.domainservice.VatCalculator;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AdditionalHallmarkingBillingCosts;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingPositionInfo;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class HallmarkingBillingCalculationService {

    public static HallmarkingBilling calculate(final HallmarkingOrder order, final HallmarkingFee hallmarkingFee,
                                               final List<HallmarkingPositionInfo> hallmarkingPositionInfos, final BusinessPartner businessPartner) {

        final var additionalCosts = HallmarkingAdditionalCostsCalculationService.calculate(order, hallmarkingFee);
        final var billingPositions = HallmarkingPositionCalculationService.calculate(order, hallmarkingPositionInfos);
        final var zeroVat = VatCalculator.calculate(BigDecimal.ZERO, businessPartner.getAddressCountry());

        final var totalCostsWithoutVat = calculateTotalCostsWithoutVat(additionalCosts, billingPositions);
        final var totalCostsWithVat = calculateTotalCostsWithVat(totalCostsWithoutVat, zeroVat);

        return HallmarkingBilling.createNew(
                additionalCosts,
                totalCostsWithoutVat,
                totalCostsWithVat,
                zeroVat,
                billingPositions);
    }

    public static Map<UUID, HallmarkingBillingPosition> calculatePositionsCosts(final HallmarkingOrder order, final List<HallmarkingPositionInfo> hallmarkingPositionInfos) {
        return HallmarkingPositionCalculationService.calculateWithPositionIds(order, hallmarkingPositionInfos);
    }

    public static AdditionalHallmarkingBillingCosts calculateAdditionalCost(final HallmarkingOrder order, final HallmarkingFee fee) {
        return HallmarkingAdditionalCostsCalculationService.calculate(order, fee);
    }

    private static BigDecimal calculateTotalCostsWithoutVat(
            final AdditionalHallmarkingBillingCosts additionalCosts,
            final List<HallmarkingBillingPosition> billingPositions
            ) {
        final BigDecimal totalPositionCosts = billingPositions
                .stream()
                .map(HallmarkingBillingPosition::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return totalPositionCosts
                .add(additionalCosts.acceptanceCosts())
                .add(additionalCosts.shippingCosts())
                .add(additionalCosts.onSiteControlHallmarkingCosts())
                .add(additionalCosts.onSiteTransferCosts())
                .add(additionalCosts.transferCosts())
                .add(additionalCosts.packingCosts())
                .add(additionalCosts.complaintControlCosts())
                .add(additionalCosts.additionalContractCosts());
    }

    private static BigDecimal calculateTotalCostsWithVat(
            final BigDecimal totalCostsWithoutVat,
            final Vat vat) {
        return totalCostsWithoutVat.add(vat.getVatAmount());
    }
}

