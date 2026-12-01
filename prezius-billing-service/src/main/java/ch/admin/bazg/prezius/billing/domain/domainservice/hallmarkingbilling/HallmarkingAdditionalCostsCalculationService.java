package ch.admin.bazg.prezius.billing.domain.domainservice.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.domainservice.BigDecimalScaleService;
import ch.admin.bazg.prezius.billing.domain.domainservice.HourlyRateCalculator;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AdditionalHallmarkingBillingCosts;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingPosition;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingLocation;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
class HallmarkingAdditionalCostsCalculationService {

    private static final BigDecimal TRANSFER_FEE = new BigDecimal("270.00");

    private static final BigDecimal ON_SITE_HALLMARKING_FEE_HOURLY_RATE = new BigDecimal("90.00");
    private static final BigDecimal ON_SITE_TRANSFER_FEE_HOURLY_RATE = new BigDecimal("90.00");
    private static final BigDecimal PACKING_FEE_HOURLY_RATE = new BigDecimal("90.00");
    private static final BigDecimal COMPLAINT_CONTROL_FEE_HOURLY_RATE = new BigDecimal("135.00");

    private static final int ACCEPTANCE_FEE_THRESHOLD = 10;
    private static final BigDecimal ACCEPTANCE_FEE = new BigDecimal("20.00");

    static AdditionalHallmarkingBillingCosts calculate(final HallmarkingOrder order, final HallmarkingFee fee) {
        final BigDecimal onSiteControlHallmarkingFee = HourlyRateCalculator
                .calculateFee(ON_SITE_HALLMARKING_FEE_HOURLY_RATE, fee.getOnSiteControlHallmarkingFeeHours());
        final BigDecimal onSiteTransferFee = HourlyRateCalculator
                .calculateFee(ON_SITE_TRANSFER_FEE_HOURLY_RATE, fee.getOnSiteTransferFeeHours());
        final BigDecimal packingFee = HourlyRateCalculator
                .calculateFee(PACKING_FEE_HOURLY_RATE, fee.getPackingFeeHours());
        final BigDecimal complaintControlFee = HourlyRateCalculator
                .calculateFee(COMPLAINT_CONTROL_FEE_HOURLY_RATE, fee.getComplaintFeeHours());
        final BigDecimal acceptanceFee = calculateAcceptanceCosts(order);
        final BigDecimal shippingFee = calculateShippingCosts(order);
        final BigDecimal transferFee = calculateTransferCosts(fee);
        final BigDecimal additionalContractFee = fee.getAdditionalContractFee();
        final BigDecimal totalWithVat = calculateTotalWithVat(  acceptanceFee, shippingFee, onSiteControlHallmarkingFee,
                                                                onSiteTransferFee, transferFee, packingFee,
                                                                complaintControlFee, additionalContractFee);

        return new AdditionalHallmarkingBillingCosts(
                acceptanceFee, shippingFee,
                onSiteControlHallmarkingFee, onSiteTransferFee,
                transferFee, packingFee,
                complaintControlFee, additionalContractFee,
                totalWithVat
        );
    }

    private static BigDecimal calculateAcceptanceCosts(final HallmarkingOrder order) {
        return calculateAcceptanceCosts(order.hallmarkingLocation(), order.getTotalPieceCount());
    }

    private static BigDecimal calculateAcceptanceCosts(final HallmarkingLocation hallmarkingLocation, final int totalPieceCount) {
        return hallmarkingLocation == HallmarkingLocation.OFFICE && totalPieceCount < ACCEPTANCE_FEE_THRESHOLD
                ? ACCEPTANCE_FEE
                : BigDecimalScaleService.scaleTwoDigits(BigDecimal.ZERO);
    }

    private static BigDecimal calculateShippingCosts(final HallmarkingOrder order) {
        return calculateShippingCosts(order.positions().stream().map(HallmarkingPosition::deliveryCost).toList());
    }

    private static BigDecimal calculateShippingCosts(final List<BigDecimal> deliveryCosts) {
        final BigDecimal notScaled = deliveryCosts.stream()
                                          .reduce(BigDecimal::add)
                                          .orElse(BigDecimal.ZERO);
        return BigDecimalScaleService.scaleTwoDigits(notScaled);
    }

    private static BigDecimal calculateTransferCosts(final HallmarkingFee fee) {
        return fee.isTransferFeePackageActivated()
                ? TRANSFER_FEE
                : BigDecimalScaleService.scaleTwoDigits(BigDecimal.ZERO);
    }

    private static BigDecimal calculateTotalWithVat(final BigDecimal acceptanceCosts, final BigDecimal shippingCosts,
                                                    final BigDecimal onSiteControlHallmarkingCosts, final BigDecimal onSiteTransferCosts,
                                                    final BigDecimal transferCosts, final BigDecimal packingCosts,
                                                    final BigDecimal complaintControlCosts, final BigDecimal additionalContractCosts) {

        return Stream.of(
                        acceptanceCosts,
                        shippingCosts,
                        onSiteControlHallmarkingCosts,
                        onSiteTransferCosts,
                        transferCosts,
                        packingCosts,
                        complaintControlCosts,
                        additionalContractCosts)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
