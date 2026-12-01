package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.domain.valueobjects.AggregatedHallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.GoodsType;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.HallmarkingType;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

record GetFinalizedHallmarkingBillingResponseDto(
    UUID orderId,
    String orderBusinessId,
    ControlOffice office,
    String businessPartnerId,
    String intermediaryBusinessPartnerId,
    List<BillingPositionDto> billingPositions,
    BigDecimal acceptanceFee,
    BigDecimal shippingFee,
    HourlyRatePriceDto onSiteControlHallmarkingFee,
    HourlyRatePriceDto onSiteTransferFee,
    BigDecimal transferFee,
    HourlyRatePriceDto packingFee,
    HourlyRatePriceDto complaintControlFee,
    BigDecimal additionalContractFee,
    BigDecimal totalCostNoVat,
    BigDecimal totalCostWithVat,
    VatDto vat) {

    record BillingPositionDto(
        UUID id,
        int positionNumber,
        GoodsType goodsType,
        boolean silver,
        boolean gold,
        boolean platinum,
        boolean palladium,
        int notContestedBatchCount,
        int notContestedPieceCount,
        String clientReference,
        AggregatedHallmarkingMethod hallmarkingMethod,
        HallmarkingType hallmarkingType,
        BigDecimal pricePerPiece,
        BigDecimal price) {}

    record VatDto(
        BigDecimal vatSubjectAmount,
        BigDecimal vatPercent,
        BigDecimal vatAmount) {}

    record HourlyRatePriceDto(
            BigDecimal totalPrice,
            BigDecimal hours) {}

}
