package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.api.ui.model.BillingPositionDto;
import ch.admin.bazg.prezius.billing.api.ui.model.GetHallmarkingBillingResponseDto;
import ch.admin.bazg.prezius.billing.api.ui.model.HourlyRatePriceDto;
import ch.admin.bazg.prezius.billing.api.ui.model.VatDto;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetHallmarkingBillingQuery;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AggregatedHallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.Category;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.GoodsType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.List;

@Mapper(componentModel = "spring")
interface GetHallmarkingBillingResponseMapper {

    @Mapping(source = "orderId", target = "orderId")
    @Mapping(source = "orderBusinessId", target = "orderBusinessId")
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
    GetHallmarkingBillingResponseDto toResponseDto(GetHallmarkingBillingQuery.Output output);

    List<BillingPositionDto> toPositionDtoList(
            List<HallmarkingBillingPosition> billingPositions);

    @Mapping(source = "notContestedBatchCount", target = "batchCount")
    @Mapping(source = "notContestedPieceCount", target = "pieceCount")
    BillingPositionDto toPositionDto(
            HallmarkingBillingPosition billingPosition);

    @Mapping(source = "billing.onSiteControlHallmarkingCosts", target = "totalPrice")
    @Mapping(source = "fee.onSiteControlHallmarkingFeeHours", target = "hours")
    @Named("toOnSiteControlHallmarkingFee")
    HourlyRatePriceDto toOnSiteControlHallmarkingFee(
            GetHallmarkingBillingQuery.Output output);

    @Mapping(source = "billing.onSiteTransferCosts", target = "totalPrice")
    @Mapping(source = "fee.onSiteTransferFeeHours", target = "hours")
    @Named("toOnSiteTransferFee")
    HourlyRatePriceDto toOnSiteTransferFee(
            GetHallmarkingBillingQuery.Output output);

    @Mapping(source = "billing.packingCosts", target = "totalPrice")
    @Mapping(source = "fee.packingFeeHours", target = "hours")
    @Named("toPackingFee")
    HourlyRatePriceDto toPackingFee(
            GetHallmarkingBillingQuery.Output output);

    @Mapping(source = "billing.complaintControlCosts", target = "totalPrice")
    @Mapping(source = "fee.complaintFeeHours", target = "hours")
    @Named("toComplaintControlFee")
    HourlyRatePriceDto toComplaintControlFee(
            GetHallmarkingBillingQuery.Output output);
    
    // MapStruct will generate these enum mapping methods automatically
    BillingPositionDto.GoodsTypeEnum toGoodsTypeEnum(GoodsType goodsType);
    
    BillingPositionDto.CategoryEnum toCategoryEnum(Category category);
    
    BillingPositionDto.HallmarkingMethodEnum toHallmarkingMethodEnum(AggregatedHallmarkingMethod method);

}
