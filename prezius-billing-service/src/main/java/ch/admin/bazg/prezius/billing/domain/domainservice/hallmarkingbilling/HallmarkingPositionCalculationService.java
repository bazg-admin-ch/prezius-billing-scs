package ch.admin.bazg.prezius.billing.domain.domainservice.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBillingPosition;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AggregatedHallmarkingMethod;
import ch.admin.bazg.prezius.billing.domain.valueobjects.Hallmarking;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingPosition;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingPositionInfo;
import ch.admin.bazg.prezius.common.domain.hallmark.HallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.GoodsType;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingLocation;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
class HallmarkingPositionCalculationService {

    private static final BigDecimal CONFORMITY_TESTING_CERTIFIED_MATERIAL = new BigDecimal("1.30");
    private static final BigDecimal CONFORMITY_TESTING_UNCERTIFIED_MATERIAL = new BigDecimal("1.90");
    private static final BigDecimal CONFORMITY_TESTING_NO_CONTROL = new BigDecimal("0.00");

    private static final BigDecimal HALLMARKING_OFFICE_SINGLE_MECHANICAL = new BigDecimal("1.00");
    private static final BigDecimal HALLMARKING_OFFICE_SINGLE_LASER = new BigDecimal("3.00");
    private static final BigDecimal HALLMARKING_OFFICE_DOUBLE_MECHANICAL = new BigDecimal("1.30");
    private static final BigDecimal HALLMARKING_OFFICE_DOUBLE_LASER = new BigDecimal("3.80");
    private static final BigDecimal HALLMARKING_MANUFACTURER_DOUBLE_MECHANICAL = new BigDecimal("1.10");
    private static final BigDecimal HALLMARKING_MANUFACTURER_DOUBLE_LASER = new BigDecimal("1.10");
    private static final BigDecimal HALLMARKING_MANUFACTURER_SINGLE_MECHANICAL = new BigDecimal("0.80");
    private static final BigDecimal HALLMARKING_MANUFACTURER_SINGLE_LASER = new BigDecimal("0.80");

    static List<HallmarkingBillingPosition> calculate(
            final HallmarkingOrder order,
            final List<HallmarkingPositionInfo> hallmarkingPositionInfos) {

        final boolean byManufacturer = order.hallmarkingLocation() != HallmarkingLocation.OFFICE;
        final BigDecimal materialTestingFee = conformityTestingMaterialFee(order.certifiedMaterial());

        return hallmarkingPositionInfos.stream()
                .map(hallmarkingPositionInfo -> calculateSinglePosition(byManufacturer, materialTestingFee, hallmarkingPositionInfo))
                .toList();
    }

    static Map<UUID, HallmarkingBillingPosition> calculateWithPositionIds(final HallmarkingOrder order, final List<HallmarkingPositionInfo> hallmarkingPositionInfos) {

        final boolean byManufacturer = order.hallmarkingLocation() != HallmarkingLocation.OFFICE;
        final BigDecimal materialTestingFee = conformityTestingMaterialFee(order.certifiedMaterial());

        return hallmarkingPositionInfos.stream().collect(
                Collectors.toMap(
                        positionInfo -> positionInfo.position().id(),
                        positionInfo -> calculateSinglePosition(byManufacturer, materialTestingFee, positionInfo)
                                ));
    }


    private static HallmarkingBillingPosition calculateSinglePosition(
            final boolean hallmarkedByManufacturer,
            final BigDecimal materialTestingFee,
            final HallmarkingPositionInfo hallmarkingPositionInfo) {
        final HallmarkingPosition position = hallmarkingPositionInfo.position();

        final BigDecimal positionUnitCosts = calculatePositionUnitCosts(
                hallmarkingPositionInfo.hallmarkings(),
                position.goodsType(),
                hallmarkedByManufacturer,
                position.getMetalCount(),
                materialTestingFee);
        final BigDecimal notContestedPieceCount = BigDecimal.valueOf(hallmarkingPositionInfo.notContestedPieceCount());
        final BigDecimal totalPositionCosts = BigDecimal.ZERO
                .add(positionUnitCosts.multiply(notContestedPieceCount));

        final AggregatedHallmarkingMethod aggregatedMethod = HallmarkingAggregator.aggregateHallmarkingMethod(hallmarkingPositionInfo.hallmarkings());
        final HallmarkingType aggregatedType = HallmarkingAggregator.aggregateHallmarkingType(hallmarkingPositionInfo.hallmarkings());

        return HallmarkingBillingPosition.createNew(
                position.number(),
                position.goodsType(), position.category(),
                position.ag(), position.au(),
                position.pt(), position.pd(),
                position.fineness(), hallmarkingPositionInfo.notContestedBatchCount(),
                hallmarkingPositionInfo.notContestedPieceCount(), position.clientReference(),
                aggregatedMethod, aggregatedType, positionUnitCosts,
                totalPositionCosts);
    }

    private static BigDecimal calculatePositionUnitCosts(
            final List<Hallmarking> hallmarkings,
            final GoodsType goodsType, final boolean hallmarkedByManufacturer,
            final long metalCount, final BigDecimal materialTestingFee) {
        final BigDecimal totalHallmarkingCosts = hallmarkings.stream()
                                                             .map(hallmarking -> calculateHallmarkingUnitFee(hallmarking.hallmarkingMethod(), hallmarking.hallmarkingType(),
                                                                                                             hallmarkedByManufacturer))
                                                             .reduce(BigDecimal.ZERO, BigDecimal::add);
        final BigDecimal conformityTestingFee = calculatePositionConformityTestingFee(goodsType, metalCount, materialTestingFee);

        return totalHallmarkingCosts.add(conformityTestingFee);
    }

    private static BigDecimal calculateHallmarkingUnitFee(final HallmarkingMethod hallmarkingMethod, HallmarkingType hallmarkingType, final boolean hallmarkedByManufacturer) {
        final boolean isMechanical = hallmarkingMethod == HallmarkingMethod.MECHANICAL;
        final boolean isDoubleHallmarking = hallmarkingType == HallmarkingType.DOUBLE;

        if (hallmarkedByManufacturer && !isDoubleHallmarking) {
            return isMechanical ? HALLMARKING_MANUFACTURER_SINGLE_MECHANICAL : HALLMARKING_MANUFACTURER_SINGLE_LASER;
        } else if (hallmarkedByManufacturer) {
            return isMechanical ? HALLMARKING_MANUFACTURER_DOUBLE_MECHANICAL : HALLMARKING_MANUFACTURER_DOUBLE_LASER;
        } else if (isDoubleHallmarking) {
            return isMechanical ? HALLMARKING_OFFICE_DOUBLE_MECHANICAL : HALLMARKING_OFFICE_DOUBLE_LASER;
        } else {
            return isMechanical ? HALLMARKING_OFFICE_SINGLE_MECHANICAL : HALLMARKING_OFFICE_SINGLE_LASER;
        }
    }

    private static BigDecimal conformityTestingMaterialFee(final boolean isCertifiedMaterial) {
        return isCertifiedMaterial ? CONFORMITY_TESTING_CERTIFIED_MATERIAL : CONFORMITY_TESTING_UNCERTIFIED_MATERIAL;
    }

    private static BigDecimal calculatePositionConformityTestingFee(
            final GoodsType goodsType, final long metalCount, final BigDecimal materialTestingFee) {
        if (goodsType == GoodsType.NO_CONTROL) {
            return CONFORMITY_TESTING_NO_CONTROL;
        }
        return new BigDecimal(metalCount).multiply(materialTestingFee);
    }
}

