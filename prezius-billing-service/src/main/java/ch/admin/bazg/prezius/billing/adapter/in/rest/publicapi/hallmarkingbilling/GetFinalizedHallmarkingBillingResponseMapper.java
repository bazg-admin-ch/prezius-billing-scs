package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetFinalizedHallmarkingBillingQuery;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;

@Mapper(componentModel = "spring")
interface GetFinalizedHallmarkingBillingResponseMapper {

    @Mapping(source = "billing.invoiceItem.billableId", target = "orderId")
    @Mapping(source = "billing.invoiceItem.billableBusinessId", target = "orderBusinessId")
    @Mapping(source = "billing.invoiceItem.office", target = "office")
    @Mapping(source = "billing.invoiceItem.businessPartnerId", target = "businessPartnerId")
    @Mapping(source = "billing.invoiceItem.intermediaryBusinessPartnerId", target = "intermediaryBusinessPartnerId")
    @Mapping(source = "billing.acceptanceCosts", target = "acceptanceFee")
    @Mapping(source = "billing.shippingCosts", target = "shippingFee")
    @Mapping(source = "billing.transferCosts", target = "transferFee")
    @Mapping(source = "billing.additionalContractCosts", target = "additionalContractFee")
    @Mapping(source = "billing.totalCostNoVat", target = "totalCostNoVat")
    @Mapping(source = "billing.totalCostWithVat", target = "totalCostWithVat")
    @Mapping(source = ".", target = "onSiteControlHallmarkingFee", qualifiedByName = "toOnSiteControlHallmarkingFee")
    @Mapping(source = ".", target = "onSiteTransferFee", qualifiedByName = "toOnSiteTransferFee")
    @Mapping(source = ".", target = "packingFee", qualifiedByName = "toPackingFee")
    @Mapping(source = ".", target = "complaintControlFee", qualifiedByName = "toComplaintControlFee")
    @Mapping(source = "billing.vat", target = "vat")
    @Mapping(source = "billing.hallmarkingPositions", target = "billingPositions")
    GetFinalizedHallmarkingBillingResponseDto toResponseDto(GetFinalizedHallmarkingBillingQuery.Output output);

    List<GetFinalizedHallmarkingBillingResponseDto.BillingPositionDto> toPositionDtoList(
            List<HallmarkingBillingPosition> billingPositions);

    GetFinalizedHallmarkingBillingResponseDto.BillingPositionDto toPositionDto(
            HallmarkingBillingPosition billingPosition);

    @Mapping(source = "billing.onSiteControlHallmarkingCosts", target = "totalPrice")
    @Mapping(source = "fee.onSiteControlHallmarkingFeeHours", target = "hours")
    @Named("toOnSiteControlHallmarkingFee")
    GetFinalizedHallmarkingBillingResponseDto.HourlyRatePriceDto toOnSiteControlHallmarkingFee(
            GetFinalizedHallmarkingBillingQuery.Output output);

    @Mapping(source = "billing.onSiteTransferCosts", target = "totalPrice")
    @Mapping(source = "fee.onSiteTransferFeeHours", target = "hours")
    @Named("toOnSiteTransferFee")
    GetFinalizedHallmarkingBillingResponseDto.HourlyRatePriceDto toOnSiteTransferFee(
            GetFinalizedHallmarkingBillingQuery.Output output);

    @Mapping(source = "billing.packingCosts", target = "totalPrice")
    @Mapping(source = "fee.packingFeeHours", target = "hours")
    @Named("toPackingFee")
    GetFinalizedHallmarkingBillingResponseDto.HourlyRatePriceDto toPackingFee(
            GetFinalizedHallmarkingBillingQuery.Output output);

    @Mapping(source = "billing.complaintControlCosts", target = "totalPrice")
    @Mapping(source = "fee.complaintFeeHours", target = "hours")
    @Named("toComplaintControlFee")
    GetFinalizedHallmarkingBillingResponseDto.HourlyRatePriceDto toComplaintControlFee(
            GetFinalizedHallmarkingBillingQuery.Output output);

    GetFinalizedHallmarkingBillingResponseDto.VatDto toComplaintControlFee(Vat vat);

}
