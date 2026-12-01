package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.domain.valueobjects.AggregatedHallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.Category;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.GoodsType;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

record GetHallmarkingBillingResponseDto(
    UUID orderId,
    String orderBusinessId,
    boolean snapshot,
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
    VatDto vat,
    String costsSummaryDocumentDeeplink) {

    record BillingPositionDto(
        UUID id,
        int positionNumber,
        GoodsType goodsType,
        Category category,
        boolean silver,
        boolean gold,
        boolean platinum,
        boolean palladium,
        String fineness,
        int batchCount,
        int pieceCount,
        String clientReference,
        AggregatedHallmarkingMethod hallmarkingMethod,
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
