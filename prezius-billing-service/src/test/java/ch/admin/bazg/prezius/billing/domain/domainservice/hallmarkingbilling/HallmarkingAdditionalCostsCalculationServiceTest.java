package ch.admin.bazg.prezius.billing.domain.domainservice.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.billing.common.generators.HallmarkingOrderGenerator;
import ch.admin.bazg.prezius.billing.common.generators.HallmarkingPositionGenerator;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingPosition;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.GoodsType;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingLocation;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class HallmarkingAdditionalCostsCalculationServiceTest {

    private final FeeGenerator feeGenerator = new FeeGenerator();
    private final HallmarkingPositionGenerator positionGenerator = new HallmarkingPositionGenerator();
    private final HallmarkingOrderGenerator orderGenerator = new HallmarkingOrderGenerator();

    @Test
    void calculate_whenTwoPositions_thenReturnBilling() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "orderBusinessId1";
        final var positionId1 = UUID.randomUUID();
        final var positionId2 = UUID.randomUUID();
        final var pieceCountPosition1 = 5;
        final var pieceCountPosition2 = 3;

        final var positions = createPositions(positionId1, positionId2, pieceCountPosition1, pieceCountPosition2);
        final var order = createOrder(orderId, orderBusinessId, HallmarkingLocation.OFFICE, positions);
        final var fee = createFee(orderId, orderBusinessId);

        final var result = HallmarkingAdditionalCostsCalculationService.calculate(order, fee);
        
        assertThat(result.acceptanceCosts()).isEqualByComparingTo(BigDecimal.valueOf(20.00));
        assertThat(result.shippingCosts()).isEqualByComparingTo(BigDecimal.valueOf(19.50));
        assertThat(result.onSiteControlHallmarkingCosts()).isEqualByComparingTo(BigDecimal.valueOf(225.00));
        assertThat(result.onSiteTransferCosts()).isEqualByComparingTo(BigDecimal.valueOf(315.00));
        assertThat(result.transferCosts()).isEqualByComparingTo(BigDecimal.valueOf(270.00));
        assertThat(result.packingCosts()).isEqualByComparingTo(BigDecimal.valueOf(405.00));
        assertThat(result.complaintControlCosts()).isEqualByComparingTo(BigDecimal.valueOf(877.50));
        assertThat(result.additionalContractCosts()).isEqualByComparingTo(BigDecimal.valueOf(5.5));
    }

    @Test
    void calculate_whenHallmarkingLocationIsNotOffice_thenReturnBillingWithoutAcceptanceFee() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "orderBusinessId3";
        final var positionId1 = UUID.randomUUID();
        final var positionId2 = UUID.randomUUID();
        final var pieceCountPosition1 = 5;
        final var pieceCountPosition2 = 3;

        final var positions = createPositions(positionId1, positionId2, pieceCountPosition1, pieceCountPosition2);
        final var order = createOrder(orderId, orderBusinessId, HallmarkingLocation.CLIENT_AT_OFFICE, positions);
        final var fee = createFee(orderId, orderBusinessId);

        final var result = HallmarkingAdditionalCostsCalculationService.calculate(order, fee);

        assertThat(result.acceptanceCosts()).isEqualByComparingTo(BigDecimal.valueOf(0.00));
    }

    @Test
    void calculate_whenTwoPositionsWithTotalPieceCount14_thenReturnBillingWithoutAcceptanceFee() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "orderBusinessId2";
        final var positionId1 = UUID.randomUUID();
        final var positionId2 = UUID.randomUUID();
        final var pieceCountPosition1 = 10;
        final var pieceCountPosition2 = 5;

        final var positions = createPositions(positionId1, positionId2, pieceCountPosition1, pieceCountPosition2);
        final var order = createOrder(orderId, orderBusinessId, HallmarkingLocation.OFFICE, positions);
        final var fee = createFee(orderId, orderBusinessId);

        final var result = HallmarkingAdditionalCostsCalculationService.calculate(order, fee);

        assertThat(result.acceptanceCosts()).isEqualByComparingTo(BigDecimal.valueOf(0.00));
    }

    private HallmarkingOrder createOrder(final UUID orderId, final String orderBusinessId,
                                         final HallmarkingLocation hallmarkingLocation,
                                         final List<HallmarkingPosition> positions) {
        return orderGenerator.generate(o -> o
                .orderId(orderId)
                .orderBusinessId(orderBusinessId)
                .hallmarkingLocation(hallmarkingLocation)
                .positions(positions));
    }

    private List<HallmarkingPosition> createPositions(
            final UUID positionId1, final UUID positionId2,
            final int pieceCountPosition1,
            final int pieceCountPosition2) {
        final var position1 = positionGenerator.generate(p -> p
                                                                 .id(positionId1)
                                                                 .goodsType(GoodsType.JEWELRY)
                                                                 .ag(true)
                                                                 .batchCount(4)
                                                                 .pieceCount(pieceCountPosition1)
                                                                 .deliveryCost(BigDecimal.valueOf(8.4))
                                                        );
        final var position2 = positionGenerator.generate(
                p -> p
                        .id(positionId2)
                        .goodsType(GoodsType.NO_CONTROL)
                        .au(true)
                        .pd(true)
                        .pt(true)
                        .batchCount(6)
                        .pieceCount(pieceCountPosition2)
                        .deliveryCost(BigDecimal.valueOf(11.1)));
        return List.of(position1, position2);
    }

    private HallmarkingFee createFee(final UUID orderId, final String orderBusinessId) {
        return feeGenerator.generateForHallmarking(f -> f
                .orderId(orderId)
                .orderBusinessId(orderBusinessId)
                .onSiteControlHallmarkingFeeHours(BigDecimal.valueOf(2.5))
                .onSiteTransferFeeHours(BigDecimal.valueOf(3.5))
                .transferFeePackageActivated(true)
                .packingFeeHours(BigDecimal.valueOf(4.5))
                .additionalContractFee(BigDecimal.valueOf(5.5))
                .complaintFeeHours(BigDecimal.valueOf(6.5)));
    }

}