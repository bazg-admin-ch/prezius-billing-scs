package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.analysisbilling;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetFinalizedAnalysisBillingQuery;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBillingPosition;
import ch.admin.bazg.prezius.common.dto.AnalysisBillingPublicRestDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;

@Mapper(componentModel = "spring")
interface GetAnalysisBillingPublicRestResponseMapper {

    @Mapping(source = "billing.invoiceItem.billableBusinessId", target = "orderBusinessId")
    @Mapping(source = "billing.invoiceItem.office", target = "office")
    @Mapping(source = "billing.invoiceItem.businessPartnerId", target = "businessPartnerId")
    @Mapping(source = "billing.invoiceItem.intermediaryBusinessPartnerId", target = "intermediaryBusinessPartnerId")
    @Mapping(source = "billing.analysisPositions", target = "billingPositions")
    @Mapping(source = "billing.shippingCosts", target = "shippingFee")
    @Mapping(source = ".", target = "packingFee", qualifiedByName = "toPackingFee")
    @Mapping(source = "billing.metals", target = "metals")
    @Mapping(source = "billing.totalCostNoVat", target = "totalCostNoVat")
    @Mapping(source = "billing.totalCostWithVat", target = "totalCostWithVat")
    @Mapping(source = "billing.vat", target = "vat")
    @Mapping(source = "billing.analysisType", target = "analysisType")
    @Mapping(source = "billing.analysisOption", target = "analysisOption")
    @Mapping(source = "billing.clientReference", target = "clientReference")
    AnalysisBillingPublicRestDto toResponseDto(GetFinalizedAnalysisBillingQuery.Output output);

    List<AnalysisBillingPublicRestDto.AnalysisBillingPositionPublicRestDto> toPositionDtoList(
            List<AnalysisBillingPosition> billingPositions);

    AnalysisBillingPublicRestDto.AnalysisBillingPositionPublicRestDto toPositionDto(
            AnalysisBillingPosition billingPosition);

    @Mapping(source = "billing.packingCosts", target = "totalPrice")
    @Mapping(source = "fee.packingFeeHours", target = "hours")
    @Named("toPackingFee")
    AnalysisBillingPublicRestDto.HourlyPriceRatePublicRestDto toPackingFee(
            GetFinalizedAnalysisBillingQuery.Output output);

}
