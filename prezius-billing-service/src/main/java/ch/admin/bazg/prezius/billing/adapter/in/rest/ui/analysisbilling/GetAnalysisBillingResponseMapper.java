package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.analysisbilling;

import ch.admin.bazg.prezius.billing.api.ui.model.AnalysisBillingPositionDto;
import ch.admin.bazg.prezius.billing.api.ui.model.GetAnalysisBillingResponseDto;
import ch.admin.bazg.prezius.billing.api.ui.model.HourlyRatePriceDto;
import ch.admin.bazg.prezius.billing.api.ui.model.VatDto;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisBillingsQuery;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import ch.admin.bazg.prezius.common.domain.order.Metal;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Mapper(componentModel = "spring")
interface GetAnalysisBillingResponseMapper {

    @Mapping(source = "orderId", target = "orderId")
    @Mapping(source = "orderBusinessId", target = "orderBusinessId")
    @Mapping(source = "output", target = "billingPositions", qualifiedByName = "toPositionDtoList")
    @Mapping(source = "analysisBilling.shippingCosts", target = "shippingFee")
    @Mapping(source = ".", target = "packingFee", qualifiedByName = "toPackingFee")
    @Mapping(source = "analysisBilling.metals", target = "metals")
    @Mapping(source = "analysisBilling.totalCostNoVat", target = "totalCostNoVat")
    @Mapping(source = "analysisBilling.totalCostWithVat", target = "totalCostWithVat")
    @Mapping(source = "analysisBilling.vat", target = "vat")
    @Mapping(source = "analysisBilling.analysisType", target = "analysisType")
    @Mapping(source = "analysisBilling.analysisOption", target = "analysisOption")
    @Mapping(source = "analysisBilling.clientReference", target = "clientReference")
    GetAnalysisBillingResponseDto toResponseDto(GetAnalysisBillingsQuery.Output output);

    @Mapping(source = "analysisBilling.packingCosts", target = "totalPrice")
    @Mapping(source = "analysisFee.packingFeeHours", target = "hours")
    @Named("toPackingFee")
    HourlyRatePriceDto toPackingFee(
            GetAnalysisBillingsQuery.Output output);

    VatDto toComplaintControlFee(Vat vat);

    @Named("toPositionDtoList")
    default List<AnalysisBillingPositionDto> toPositionDtoList(final GetAnalysisBillingsQuery.Output output) {
        if (output.analysisBilling().getAnalysisPositions() == null) {
            return List.of();
        }
        return output.analysisBilling().getAnalysisPositions().stream()
                .map(pos -> toPositionDto(pos, output))
                .toList();
    }

    @Named("toPositionDto")
    @Mapping(source = "positionId", target = "overridePrice", qualifiedByName = "toOverridePrice")
    AnalysisBillingPositionDto toPositionDto(final AnalysisBillingPosition billingPosition, @Context GetAnalysisBillingsQuery.Output output);

    @Named("toOverridePrice")
    default BigDecimal toOverridePrice(final UUID positionId, @Context final GetAnalysisBillingsQuery.Output output) {
        return output.overridePricePerPositionMap().get(positionId);
    }
    
    // MapStruct will generate these enum mapping methods automatically
    GetAnalysisBillingResponseDto.MetalsEnum toMetalsEnum(Metal metal);
    
    GetAnalysisBillingResponseDto.AnalysisTypeEnum toAnalysisTypeEnum(AnalysisType analysisType);
    
    GetAnalysisBillingResponseDto.AnalysisOptionEnum toAnalysisOptionEnum(AnalysisOption analysisOption);

}
