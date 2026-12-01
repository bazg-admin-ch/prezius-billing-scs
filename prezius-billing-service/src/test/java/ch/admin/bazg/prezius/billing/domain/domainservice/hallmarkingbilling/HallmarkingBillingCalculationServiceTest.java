package ch.admin.bazg.prezius.billing.domain.domainservice.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.billing.common.generators.HallmarkingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.HallmarkingOrderGenerator;
import ch.admin.bazg.prezius.billing.common.generators.HallmarkingPositionGenerator;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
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

import static ch.admin.bazg.prezius.billing.domain.persisted.Vat.STANDARD_VAT;
import static org.assertj.core.api.Assertions.assertThat;

class HallmarkingBillingCalculationServiceTest {

    private final FeeGenerator feeGenerator = new FeeGenerator();
    private final HallmarkingGenerator hallmarkingGenerator = new HallmarkingGenerator();
    private final HallmarkingPositionGenerator positionGenerator = new HallmarkingPositionGenerator();
    private final HallmarkingOrderGenerator orderGenerator = new HallmarkingOrderGenerator();
    private final BusinessPartnerGenerator businessPartnerGenerator = new BusinessPartnerGenerator();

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

        final var order = prepareOrderAndPositions(orderId, orderBusinessId,
                                                   true, HallmarkingLocation.OFFICE, positions);
        final var fee = createFee(orderId, orderBusinessId);

        final var result = HallmarkingBillingCalculationService.calculate(order, fee, hallmarkingPositionInfos, getBusinessPartner("CH"));

        assertThat(result.getAcceptanceCosts()).isEqualByComparingTo(BigDecimal.valueOf(20.00));
        assertThat(result.getShippingCosts()).isEqualByComparingTo(BigDecimal.valueOf(19.50));
        assertThat(result.getOnSiteControlHallmarkingCosts()).isEqualByComparingTo(BigDecimal.valueOf(225.00));
        assertThat(result.getOnSiteTransferCosts()).isEqualByComparingTo(BigDecimal.valueOf(315.00));
        assertThat(result.getTransferCosts()).isEqualByComparingTo(BigDecimal.valueOf(270.00));
        assertThat(result.getPackingCosts()).isEqualByComparingTo(BigDecimal.valueOf(405.00));
        assertThat(result.getComplaintControlCosts()).isEqualByComparingTo(BigDecimal.valueOf(877.50));
        assertThat(result.getAdditionalContractCosts()).isEqualByComparingTo(BigDecimal.valueOf(5.5));
        assertThat(result.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(2172.30));
        assertThat(result.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.valueOf(2172.30));
        assertThat(result.getVat().getVatPercent()).isEqualByComparingTo(STANDARD_VAT);
        assertThat(result.getVat().getVatAmount()).isEqualByComparingTo(BigDecimal.valueOf(0.00));
        assertThat(result.getVat().getVatSubjectAmount()).isEqualByComparingTo(BigDecimal.valueOf(0.00));

        assertThat(result.getHallmarkingPositions()).hasSize(2);
        assertThat(result.getHallmarkingPositions().getFirst().getPrice()).isEqualByComparingTo(BigDecimal.valueOf(30.80));
        assertThat(result.getHallmarkingPositions().get(1).getPrice()).isEqualByComparingTo(BigDecimal.valueOf(4.00));
    }

    @Test
    void calculate_whenCertifiedMaterialIsFalse_thenTotalPriceChanges() {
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

        final var order = prepareOrderAndPositions(orderId, orderBusinessId,
                                                   false, HallmarkingLocation.OFFICE, positions);
        final var fee = createFee(orderId, orderBusinessId);

        final var result = HallmarkingBillingCalculationService.calculate(order, fee, hallmarkingPositionInfos, getBusinessPartner("CH"));

        assertThat(result.getAcceptanceCosts()).isEqualByComparingTo(BigDecimal.valueOf(20.00));
        assertThat(result.getShippingCosts()).isEqualByComparingTo(BigDecimal.valueOf(19.50));
        assertThat(result.getOnSiteControlHallmarkingCosts()).isEqualByComparingTo(BigDecimal.valueOf(225.00));
        assertThat(result.getOnSiteTransferCosts()).isEqualByComparingTo(BigDecimal.valueOf(315.00));
        assertThat(result.getTransferCosts()).isEqualByComparingTo(BigDecimal.valueOf(270.00));
        assertThat(result.getPackingCosts()).isEqualByComparingTo(BigDecimal.valueOf(405.00));
        assertThat(result.getComplaintControlCosts()).isEqualByComparingTo(BigDecimal.valueOf(877.50));
        assertThat(result.getAdditionalContractCosts()).isEqualByComparingTo(BigDecimal.valueOf(5.5));
        assertThat(result.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(2177.1));
        assertThat(result.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.valueOf(2177.10));
        assertThat(result.getVat().getVatPercent()).isEqualByComparingTo(STANDARD_VAT);
        assertThat(result.getVat().getVatAmount()).isEqualByComparingTo(BigDecimal.valueOf(0.00));
        assertThat(result.getVat().getVatSubjectAmount()).isEqualByComparingTo(BigDecimal.valueOf(0.00));

        assertThat(result.getHallmarkingPositions()).hasSize(2);
        assertThat(result.getHallmarkingPositions().getFirst().getPrice()).isEqualByComparingTo(BigDecimal.valueOf(35.60));
        assertThat(result.getHallmarkingPositions().get(1).getPrice()).isEqualByComparingTo(BigDecimal.valueOf(4.00));
    }

    @Test
    void calculate_whenHallmarkingLocationIsNotOffice_thenReturnBillingWithoutAcceptanceFee() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "orderBusinessId3";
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

        final var order = prepareOrderAndPositions(orderId, orderBusinessId,
                                                   true, HallmarkingLocation.CLIENT_AT_OFFICE, positions);
        final var fee = createFee(orderId, orderBusinessId);

        final var result = HallmarkingBillingCalculationService.calculate(order, fee, hallmarkingPositionInfos, getBusinessPartner("CH"));

        assertThat(result.getAcceptanceCosts()).isEqualByComparingTo(BigDecimal.valueOf(0.00));
        assertThat(result.getShippingCosts()).isEqualByComparingTo(BigDecimal.valueOf(19.50));
        assertThat(result.getOnSiteControlHallmarkingCosts()).isEqualByComparingTo(BigDecimal.valueOf(225.00));
        assertThat(result.getOnSiteTransferCosts()).isEqualByComparingTo(BigDecimal.valueOf(315.00));
        assertThat(result.getTransferCosts()).isEqualByComparingTo(BigDecimal.valueOf(270.00));
        assertThat(result.getPackingCosts()).isEqualByComparingTo(BigDecimal.valueOf(405.00));
        assertThat(result.getComplaintControlCosts()).isEqualByComparingTo(BigDecimal.valueOf(877.50));
        assertThat(result.getAdditionalContractCosts()).isEqualByComparingTo(BigDecimal.valueOf(5.5));
        assertThat(result.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(2138.30));
        assertThat(result.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.valueOf(2138.30));
        assertThat(result.getVat().getVatPercent()).isEqualByComparingTo(STANDARD_VAT);
        assertThat(result.getVat().getVatAmount()).isEqualByComparingTo(BigDecimal.valueOf(0.00));
        assertThat(result.getVat().getVatSubjectAmount()).isEqualByComparingTo(BigDecimal.valueOf(0.00));

        assertThat(result.getHallmarkingPositions()).hasSize(2);
        assertThat(result.getHallmarkingPositions().getFirst().getPrice()).isEqualByComparingTo(BigDecimal.valueOf(19.2));
        assertThat(result.getHallmarkingPositions().get(1).getPrice()).isEqualByComparingTo(BigDecimal.valueOf(1.60));
    }

    @Test
    void calculate_whenTwoPositionsWithTotalPieceCount14_thenReturnBillingWithoutAcceptanceFee() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "orderBusinessId2";
        final var positionId1 = UUID.randomUUID();
        final var positionId2 = UUID.randomUUID();
        final var pieceCountPosition1 = 10;
        final var notContestedPieceCountPosition1 = 3;
        final var pieceCountPosition2 = 5;
        final var notContestedPieceCountPosition2 = 2;

        final var hallmarkingPositionInfos = createHallmarkingPositions(
                positionId1, positionId2,

                pieceCountPosition1, notContestedPieceCountPosition1,
                pieceCountPosition2, notContestedPieceCountPosition2);
        final var positions = hallmarkingPositionInfos.stream()
                                                      .map(HallmarkingPositionInfo::position)
                                                      .toList();

        final var order = prepareOrderAndPositions(orderId, orderBusinessId,
                                                   true, HallmarkingLocation.OFFICE, positions);
        final var fee = createFee(orderId, orderBusinessId);

        final var result = HallmarkingBillingCalculationService.calculate(order, fee, hallmarkingPositionInfos, getBusinessPartner("CH"));

        assertThat(result.getAcceptanceCosts()).isEqualByComparingTo(BigDecimal.valueOf(0.00));
        assertThat(result.getShippingCosts()).isEqualByComparingTo(BigDecimal.valueOf(19.50));
        assertThat(result.getOnSiteControlHallmarkingCosts()).isEqualByComparingTo(BigDecimal.valueOf(225.00));
        assertThat(result.getOnSiteTransferCosts()).isEqualByComparingTo(BigDecimal.valueOf(315.00));
        assertThat(result.getTransferCosts()).isEqualByComparingTo(BigDecimal.valueOf(270.00));
        assertThat(result.getPackingCosts()).isEqualByComparingTo(BigDecimal.valueOf(405.00));
        assertThat(result.getComplaintControlCosts()).isEqualByComparingTo(BigDecimal.valueOf(877.50));
        assertThat(result.getAdditionalContractCosts()).isEqualByComparingTo(BigDecimal.valueOf(5.5));
        assertThat(result.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(2148.6));
        assertThat(result.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.valueOf(2148.60));
        assertThat(result.getVat().getVatPercent()).isEqualByComparingTo(STANDARD_VAT);
        assertThat(result.getVat().getVatAmount()).isEqualByComparingTo(BigDecimal.valueOf(0.00));
        assertThat(result.getVat().getVatSubjectAmount()).isEqualByComparingTo(BigDecimal.valueOf(0.00));

        assertThat(result.getHallmarkingPositions()).hasSize(2);
        assertThat(result.getHallmarkingPositions().getFirst().getPrice()).isEqualByComparingTo(BigDecimal.valueOf(23.10));
        assertThat(result.getHallmarkingPositions().get(1).getPrice()).isEqualByComparingTo(BigDecimal.valueOf(8.00));
    }

    @Test
    void calculate_whenTwoPositionsAndBusinessPartnerNotFromChOrLi_thenReturnBillingWithZeroVat() {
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

        final var order = prepareOrderAndPositions(orderId, orderBusinessId,
                true, HallmarkingLocation.OFFICE, positions);
        final var fee = createFee(orderId, orderBusinessId);

        final var result = HallmarkingBillingCalculationService.calculate(order, fee, hallmarkingPositionInfos, getBusinessPartner("IT"));

        assertThat(result.getAcceptanceCosts()).isEqualByComparingTo(BigDecimal.valueOf(20.00));
        assertThat(result.getShippingCosts()).isEqualByComparingTo(BigDecimal.valueOf(19.50));
        assertThat(result.getOnSiteControlHallmarkingCosts()).isEqualByComparingTo(BigDecimal.valueOf(225.00));
        assertThat(result.getOnSiteTransferCosts()).isEqualByComparingTo(BigDecimal.valueOf(315.00));
        assertThat(result.getTransferCosts()).isEqualByComparingTo(BigDecimal.valueOf(270.00));
        assertThat(result.getPackingCosts()).isEqualByComparingTo(BigDecimal.valueOf(405.00));
        assertThat(result.getComplaintControlCosts()).isEqualByComparingTo(BigDecimal.valueOf(877.50));
        assertThat(result.getAdditionalContractCosts()).isEqualByComparingTo(BigDecimal.valueOf(5.5));
        assertThat(result.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(2172.30));
        assertThat(result.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.valueOf(2172.3));
        assertThat(result.getVat().getVatPercent()).isEqualByComparingTo(BigDecimal.valueOf(0.00));
        assertThat(result.getVat().getVatAmount()).isEqualByComparingTo(BigDecimal.valueOf(0.00));
        assertThat(result.getVat().getVatSubjectAmount()).isEqualByComparingTo(BigDecimal.valueOf(0.00));

        assertThat(result.getHallmarkingPositions()).hasSize(2);
        assertThat(result.getHallmarkingPositions().getFirst().getPrice()).isEqualByComparingTo(BigDecimal.valueOf(30.80));
        assertThat(result.getHallmarkingPositions().get(1).getPrice()).isEqualByComparingTo(BigDecimal.valueOf(4.00));
    }

    private HallmarkingOrder prepareOrderAndPositions(final UUID orderId, final String orderBusinessId,
                                                      final boolean certifiedMaterial, final HallmarkingLocation hallmarkingLocation,
                                                      final List<HallmarkingPosition> positions) {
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

    private BusinessPartner getBusinessPartner(String addressCountry) {
        return businessPartnerGenerator.generate(bp -> bp.addressCountry(addressCountry));
    }

}