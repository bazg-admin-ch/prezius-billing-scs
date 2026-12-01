package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.analysisbilling;

import ch.admin.bazg.prezius.common.domain.order.Metal;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

record GetAnalysisBillingResponseDto(
        UUID orderId,
        String orderBusinessId,
        boolean snapshot,
        List<AnalysisBillingPositionDto> billingPositions,
        List<Metal> metals,
        BigDecimal shippingFee,
        HourlyRatePriceDto packingFee,
        BigDecimal totalCostNoVat,
        BigDecimal totalCostWithVat,
        VatDto vat,
        AnalysisType analysisType,
        AnalysisOption analysisOption,
        String clientReference,
        String costsSummaryDocumentDeeplink) {

    record AnalysisBillingPositionDto(
            UUID id,
            UUID positionId,
            int positionNumber,
            BigDecimal price,
            String description,
            BigDecimal overridePrice) {
    }

    record HourlyRatePriceDto(
            BigDecimal totalPrice,
            BigDecimal hours) {}

    record VatDto(
            BigDecimal vatSubjectAmount,
            BigDecimal vatPercent,
            BigDecimal vatAmount) {}
}

