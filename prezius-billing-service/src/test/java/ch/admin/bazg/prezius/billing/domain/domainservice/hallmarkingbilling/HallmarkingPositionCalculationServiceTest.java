package ch.admin.bazg.prezius.billing.domain.domainservice.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.common.generators.HallmarkingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.HallmarkingOrderGenerator;
import ch.admin.bazg.prezius.billing.common.generators.HallmarkingPositionGenerator;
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
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class HallmarkingPositionCalculationServiceTest {

    private final HallmarkingGenerator hallmarkingGenerator = new HallmarkingGenerator();
    private final HallmarkingPositionGenerator positionGenerator = new HallmarkingPositionGenerator();
    private final HallmarkingOrderGenerator orderGenerator = new HallmarkingOrderGenerator();

    @Test
    void calculate_whenTwoPositions_thenReturnBilling() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "orderBusinessId1";
        final var positionId1 = UUID.randomUUID();
        final var positionId2 = UUID.randomUUID();
        final var pieceCountPosition1 = 5;
        final var notContestedPieceCountPosition1 = 4;
        final var pieceCountPosition2 = 3;
        final var notContestedPieceCountPosition2 = 1;

        final var hallmarkingPositionInfos = createHallmarkingPositions(
                positionId1, positionId2,
                pieceCountPosition1, notContestedPieceCountPosition1,
                pieceCountPosition2, notContestedPieceCountPosition2);
        final var positions = hallmarkingPositionInfos.stream()
                                                      .map(HallmarkingPositionInfo::position)
                                                      .toList();
        final var order = createOrder(orderId, orderBusinessId,
                                      true, HallmarkingLocation.OFFICE, positions);

        final var result = HallmarkingPositionCalculationService.calculate(order, hallmarkingPositionInfos);

        assertThat(result).hasSize(2);
        assertPositionsAreEqual(result.getFirst(), positions.getFirst(),
                                AggregatedHallmarkingMethod.BOTH, HallmarkingType.DOUBLE,
                                hallmarkingPositionInfos.getFirst().notContestedBatchCount(), notContestedPieceCountPosition1,
                                BigDecimal.valueOf(7.70), BigDecimal.valueOf(30.80));
        assertPositionsAreEqual(result.get(1), positions.get(1),
                                AggregatedHallmarkingMethod.BOTH, HallmarkingType.DOUBLE,
                                hallmarkingPositionInfos.get(1).notContestedBatchCount(), notContestedPieceCountPosition2,
                                BigDecimal.valueOf(4.00), BigDecimal.valueOf(4.00));
    }

    @Test
    void calculate_whenCertifiedMaterialIsFalse_thenPositionPricesChange() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "orderBusinessId1";
        final var positionId1 = UUID.randomUUID();
        final var positionId2 = UUID.randomUUID();
        final var pieceCountPosition1 = 5;
        final var notContestedPieceCountPosition1 = 4;
        final var pieceCountPosition2 = 3;
        final var notContestedPieceCountPosition2 = 1;

        final var hallmarkingPositionInfos = createHallmarkingPositions(
                positionId1, positionId2,
                pieceCountPosition1, notContestedPieceCountPosition1,
                pieceCountPosition2, notContestedPieceCountPosition2);
        final var positions = hallmarkingPositionInfos.stream()
                                                      .map(HallmarkingPositionInfo::position)
                                                      .toList();
        final var order = createOrder(orderId, orderBusinessId,
                                      false, HallmarkingLocation.OFFICE, positions);
        
        final var result = HallmarkingPositionCalculationService.calculate(order, hallmarkingPositionInfos);

        assertPositionsAreEqual(result.getFirst(), positions.getFirst(),
                                AggregatedHallmarkingMethod.BOTH, HallmarkingType.DOUBLE,
                                hallmarkingPositionInfos.getFirst().notContestedBatchCount(), notContestedPieceCountPosition1,
                                BigDecimal.valueOf(8.90), BigDecimal.valueOf(35.60));
        assertPositionsAreEqual(result.get(1), positions.get(1),
                                AggregatedHallmarkingMethod.BOTH, HallmarkingType.DOUBLE,
                                hallmarkingPositionInfos.get(1).notContestedBatchCount(), notContestedPieceCountPosition2,
                                BigDecimal.valueOf(4.00), BigDecimal.valueOf(4.00));
    }

    @Test
    void calculate_whenHallmarkingLocationIsNotOffice_thenPositionPricesChange() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "orderBusinessId1";
        final var positionId1 = UUID.randomUUID();
        final var positionId2 = UUID.randomUUID();
        final var pieceCountPosition1 = 5;
        final var notContestedPieceCountPosition1 = 4;
        final var pieceCountPosition2 = 3;
        final var notContestedPieceCountPosition2 = 1;

        final var hallmarkingPositionInfos = createHallmarkingPositions(
                positionId1, positionId2,
                pieceCountPosition1, notContestedPieceCountPosition1,
                pieceCountPosition2, notContestedPieceCountPosition2);
        final var positions = hallmarkingPositionInfos.stream()
                                                      .map(HallmarkingPositionInfo::position)
                                                      .toList();
        final var order = createOrder(orderId, orderBusinessId,
                                      true, HallmarkingLocation.CLIENT_AT_OFFICE, positions);

        final var result = HallmarkingPositionCalculationService.calculate(order, hallmarkingPositionInfos);

        assertPositionsAreEqual(result.getFirst(), positions.getFirst(),
                                AggregatedHallmarkingMethod.BOTH, HallmarkingType.DOUBLE,
                                hallmarkingPositionInfos.getFirst().notContestedBatchCount(), notContestedPieceCountPosition1,
                                BigDecimal.valueOf(4.8), BigDecimal.valueOf(19.2));
        assertPositionsAreEqual(result.get(1), positions.get(1),
                                AggregatedHallmarkingMethod.BOTH, HallmarkingType.DOUBLE,
                                hallmarkingPositionInfos.get(1).notContestedBatchCount(), notContestedPieceCountPosition2,
                                BigDecimal.valueOf(1.60), BigDecimal.valueOf(1.60));
    }

    @Test
    void calculateWithPositionIds_whenTwoPositions_thenReturnBilling() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "orderBusinessId1";
        final var positionId1 = UUID.randomUUID();
        final var positionId2 = UUID.randomUUID();
        final var pieceCountPosition1 = 5;
        final var notContestedPieceCountPosition1 = 4;
        final var pieceCountPosition2 = 3;
        final var notContestedPieceCountPosition2 = 1;

        final var hallmarkingPositionInfos = createHallmarkingPositions(
                positionId1, positionId2,
                pieceCountPosition1, notContestedPieceCountPosition1,
                pieceCountPosition2, notContestedPieceCountPosition2);
        final var positions = hallmarkingPositionInfos.stream()
                                                      .map(HallmarkingPositionInfo::position)
                                                      .toList();
        final var order = createOrder(orderId, orderBusinessId,
                                      true, HallmarkingLocation.OFFICE, positions);

        final var result = HallmarkingPositionCalculationService.calculateWithPositionIds(order, hallmarkingPositionInfos);

        assertThat(result).hasSize(2);
        assertPositionsAreEqual(result.get(positionId1), positions.getFirst(),
                                AggregatedHallmarkingMethod.BOTH, HallmarkingType.DOUBLE,
                                hallmarkingPositionInfos.getFirst().notContestedBatchCount(), notContestedPieceCountPosition1,
                                BigDecimal.valueOf(7.70), BigDecimal.valueOf(30.80));
        assertPositionsAreEqual(result.get(positionId2), positions.get(1),
                                AggregatedHallmarkingMethod.BOTH, HallmarkingType.DOUBLE,
                                hallmarkingPositionInfos.get(1).notContestedBatchCount(), notContestedPieceCountPosition2,
                                BigDecimal.valueOf(4.00), BigDecimal.valueOf(4.00));
    }

    @Test
    void calculateWithPositionIds_whenCertifiedMaterialIsFalse_thenPositionPricesChange() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "orderBusinessId1";
        final var positionId1 = UUID.randomUUID();
        final var positionId2 = UUID.randomUUID();
        final var pieceCountPosition1 = 5;
        final var notContestedPieceCountPosition1 = 4;
        final var pieceCountPosition2 = 3;
        final var notContestedPieceCountPosition2 = 1;

        final var hallmarkingPositionInfos = createHallmarkingPositions(
                positionId1, positionId2,
                pieceCountPosition1, notContestedPieceCountPosition1,
                pieceCountPosition2, notContestedPieceCountPosition2);
        final var positions = hallmarkingPositionInfos.stream()
                                                      .map(HallmarkingPositionInfo::position)
                                                      .toList();
        final var order = createOrder(orderId, orderBusinessId,
                                      false, HallmarkingLocation.OFFICE, positions);

        final var result = HallmarkingPositionCalculationService.calculateWithPositionIds(order, hallmarkingPositionInfos);

        assertPositionsAreEqual(result.get(positionId1), positions.getFirst(),
                                AggregatedHallmarkingMethod.BOTH, HallmarkingType.DOUBLE,
                                hallmarkingPositionInfos.getFirst().notContestedBatchCount(), notContestedPieceCountPosition1,
                                BigDecimal.valueOf(8.90), BigDecimal.valueOf(35.60));
        assertPositionsAreEqual(result.get(positionId2), positions.get(1),
                                AggregatedHallmarkingMethod.BOTH, HallmarkingType.DOUBLE,
                                hallmarkingPositionInfos.get(1).notContestedBatchCount(), notContestedPieceCountPosition2,
                                BigDecimal.valueOf(4.00), BigDecimal.valueOf(4.00));
    }

    @Test
    void calculateWithPositionIds_whenHallmarkingLocationIsNotOffice_thenPositionPricesChange() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "orderBusinessId1";
        final var positionId1 = UUID.randomUUID();
        final var positionId2 = UUID.randomUUID();
        final var pieceCountPosition1 = 5;
        final var notContestedPieceCountPosition1 = 4;
        final var pieceCountPosition2 = 3;
        final var notContestedPieceCountPosition2 = 1;

        final var hallmarkingPositionInfos = createHallmarkingPositions(
                positionId1, positionId2,
                pieceCountPosition1, notContestedPieceCountPosition1,
                pieceCountPosition2, notContestedPieceCountPosition2);
        final var positions = hallmarkingPositionInfos.stream()
                                                      .map(HallmarkingPositionInfo::position)
                                                      .toList();
        final var order = createOrder(orderId, orderBusinessId,
                                      true, HallmarkingLocation.CLIENT_AT_OFFICE, positions);

        final var result = HallmarkingPositionCalculationService.calculateWithPositionIds(order, hallmarkingPositionInfos);

        assertPositionsAreEqual(result.get(positionId1), positions.getFirst(),
                                AggregatedHallmarkingMethod.BOTH, HallmarkingType.DOUBLE,
                                hallmarkingPositionInfos.getFirst().notContestedBatchCount(), notContestedPieceCountPosition1,
                                BigDecimal.valueOf(4.8), BigDecimal.valueOf(19.2));
        assertPositionsAreEqual(result.get(positionId2), positions.get(1),
                                AggregatedHallmarkingMethod.BOTH, HallmarkingType.DOUBLE,
                                hallmarkingPositionInfos.get(1).notContestedBatchCount(), notContestedPieceCountPosition2,
                                BigDecimal.valueOf(1.60), BigDecimal.valueOf(1.60));
    }


    private HallmarkingOrder createOrder(final UUID orderId, final String orderBusinessId,
                                         boolean certifiedMaterial, HallmarkingLocation hallmarkingLocation,
                                         List<HallmarkingPosition> positions) {
        return orderGenerator.generate(o -> o
                .orderId(orderId)
                .orderBusinessId(orderBusinessId)
                .certifiedMaterial(certifiedMaterial)
                .hallmarkingLocation(hallmarkingLocation)
                .positions(positions));
    }

    private List<HallmarkingPositionInfo> createHallmarkingPositions(
            final UUID positionId1, final UUID positionId2,
            final int pieceCountPosition1,
            final int notContestedPieceCountPosition1,
            final int pieceCountPosition2,
            final int notContestedPieceCountPosition2) {
        final Hallmarking hallmarkingPosition1MechanicalDouble= hallmarkingGenerator.generate(h -> h
                .hallmarkingType(HallmarkingType.DOUBLE)
                .hallmarkingMethod(HallmarkingMethod.MECHANICAL));
        final Hallmarking hallmarkingPosition1LaserDouble = hallmarkingGenerator.generate(h -> h
                .hallmarkingType(HallmarkingType.DOUBLE)
                .hallmarkingMethod(HallmarkingMethod.LASER));
        final var position1 = positionGenerator.generate(p -> p
                                                                 .id(positionId1)
                                                                 .goodsType(GoodsType.JEWELRY)
                                                                 .ag(true)
                                                                 .au(true)
                                                                 .batchCount(4)
                                                                 .pieceCount(pieceCountPosition1)
                                                                 .deliveryCost(BigDecimal.valueOf(8.4))
                                                        );
        final Hallmarking hallmarkingPosition2MechanicalSingle= hallmarkingGenerator.generate(h -> h
                .hallmarkingType(HallmarkingType.SINGLE_SWISS)
                .hallmarkingMethod(HallmarkingMethod.MECHANICAL));
        final Hallmarking hallmarkingPosition2LaserSingle = hallmarkingGenerator.generate(h -> h
                .hallmarkingType(HallmarkingType.SINGLE_INTERNATIONAL)
                .hallmarkingMethod(HallmarkingMethod.LASER));
        final var position2 = positionGenerator.generate(p -> p
                        .id(positionId2)
                        .goodsType(GoodsType.NO_CONTROL)
                        .au(true)
                        .pd(true)
                        .pt(true)
                        .batchCount(6)
                        .pieceCount(pieceCountPosition2)
                        .deliveryCost(BigDecimal.valueOf(11.1)));
        return List.of(
                new HallmarkingPositionInfo(
                        position1, notContestedPieceCountPosition1,
                        position1.batchCount() - 1,
                        List.of(hallmarkingPosition1MechanicalDouble, hallmarkingPosition1LaserDouble)),
                new HallmarkingPositionInfo(
                        position2, notContestedPieceCountPosition2,
                        position1.batchCount() - 1,
                        List.of(hallmarkingPosition2MechanicalSingle, hallmarkingPosition2LaserSingle))
                      );
    }

    private void assertPositionsAreEqual(final HallmarkingBillingPosition billingPosition, final HallmarkingPosition position,
                                         final AggregatedHallmarkingMethod expectedHallmarkingMethod,
                                         final HallmarkingType expectedHallmarkingType,
                                         final int expectedBatchCount,
                                         final int expectedPieceCount,
                                         final BigDecimal expectedPricePerPiece,
                                         final BigDecimal expectedPrice
                                        ) {
        assertThat(billingPosition.getNotContestedBatchCount()).isEqualTo(expectedBatchCount);
        assertThat(billingPosition.getNotContestedPieceCount()).isEqualTo(expectedPieceCount);
        assertThat(billingPosition.getPricePerPiece()).isEqualByComparingTo(expectedPricePerPiece);
        assertThat(billingPosition.getPrice()).isEqualByComparingTo(expectedPrice);
        assertThat(billingPosition.getId()).isNull();
        assertThat(billingPosition.getPositionNumber()).isEqualTo(position.number());
        assertThat(billingPosition.getGoodsType()).isEqualTo(position.goodsType());
        assertThat(billingPosition.getCategory()).isEqualTo(position.category());
        assertThat(billingPosition.isSilver()).isEqualTo(position.ag());
        assertThat(billingPosition.isGold()).isEqualTo(position.au());
        assertThat(billingPosition.isPlatinum()).isEqualTo(position.pt());
        assertThat(billingPosition.isPalladium()).isEqualTo(position.pd());
        assertThat(billingPosition.getFineness()).isEqualTo(position.fineness());
        assertThat(billingPosition.getClientReference()).isEqualTo(position.clientReference());
        assertThat(billingPosition.getHallmarkingMethod()).isEqualTo(expectedHallmarkingMethod);
        assertThat(billingPosition.getHallmarkingType()).isEqualTo(expectedHallmarkingType);
    }

}