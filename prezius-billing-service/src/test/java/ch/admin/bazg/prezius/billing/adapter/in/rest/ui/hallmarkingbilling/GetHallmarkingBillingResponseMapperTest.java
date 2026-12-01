package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.hallmarkingbilling;

import ch.admin.bazg.prezius.billing.api.ui.model.BillingPositionDto;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetHallmarkingBillingQuery;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AggregatedHallmarkingMethod;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.Category;
import ch.admin.bazg.prezius.common.domain.order.hallmarking.GoodsType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {GetHallmarkingBillingResponseMapperImpl.class})
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetHallmarkingBillingResponseMapperTest {

    private final FeeGenerator feeGenerator = new FeeGenerator();

    private final GetHallmarkingBillingResponseMapper mapperUnderTest;

    @Test
    void toResponseDto_whenCalled_thenReturnMapped() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "OB_4576";
        final var billing = BillingGenerator.generateForHallmarking(b -> b.invoiceItem(null));
        final var fee = feeGenerator.generateForHallmarking();
        final var costsSummaryDocumentDeeplink = "costSummaryLink";
        final var snapshot = true;
        final var mappingInput = new GetHallmarkingBillingQuery.Output(
                billing, fee, orderId, orderBusinessId,
                costsSummaryDocumentDeeplink, snapshot);

        final var mapped = mapperUnderTest.toResponseDto(mappingInput);

        assertThat(mapped.getOrderId()).isEqualTo(orderId);
        assertThat(mapped.getOrderBusinessId()).isEqualTo(orderBusinessId);
        assertThat(mapped.getSnapshot()).isEqualTo(snapshot);
        assertThat(mapped.getAcceptanceFee()).isEqualTo(billing.getAcceptanceCosts());
        assertThat(mapped.getShippingFee()).isEqualTo(billing.getShippingCosts());
        assertThat(mapped.getOnSiteControlHallmarkingFee().getTotalPrice()).isEqualTo(billing.getOnSiteControlHallmarkingCosts());
        assertThat(mapped.getOnSiteControlHallmarkingFee().getHours()).isEqualTo(fee.getOnSiteControlHallmarkingFeeHours());
        assertThat(mapped.getOnSiteTransferFee().getTotalPrice()).isEqualTo(billing.getOnSiteTransferCosts());
        assertThat(mapped.getOnSiteTransferFee().getHours()).isEqualTo(fee.getOnSiteTransferFeeHours());
        assertThat(mapped.getTransferFee()).isEqualTo(billing.getTransferCosts());
        assertThat(mapped.getPackingFee().getTotalPrice()).isEqualTo(billing.getPackingCosts());
        assertThat(mapped.getPackingFee().getHours()).isEqualTo(fee.getPackingFeeHours());
        assertThat(mapped.getComplaintControlFee().getTotalPrice()).isEqualTo(billing.getComplaintControlCosts());
        assertThat(mapped.getComplaintControlFee().getHours()).isEqualTo(fee.getComplaintFeeHours());
        assertThat(mapped.getAdditionalContractFee()).isEqualTo(billing.getAdditionalContractCosts());
        assertThat(mapped.getTotalCostNoVat()).isEqualTo(billing.getTotalCostNoVat());
        assertThat(mapped.getTotalCostWithVat()).isEqualTo(billing.getTotalCostWithVat());
        assertThat(mapped.getVat().getVatAmount()).isEqualTo(billing.getVat().getVatAmount());
        assertThat(mapped.getVat().getVatSubjectAmount()).isEqualTo(billing.getVat().getVatSubjectAmount());
        assertThat(mapped.getVat().getVatPercent()).isEqualTo(billing.getVat().getVatPercent());
        assertThat(mapped.getCostsSummaryDocumentDeeplink()).isEqualTo(costsSummaryDocumentDeeplink);

        assertThat(mapped.getBillingPositions()).hasSize(billing.getHallmarkingPositions().size());
        assertThat(mapped.getBillingPositions().getFirst().getId()).isEqualTo(billing.getHallmarkingPositions().getFirst().getId());
        assertThat(mapped.getBillingPositions().getFirst().getCategory().name()).isEqualTo(billing.getHallmarkingPositions().getFirst().getCategory().name());
    }

    @Test
    void toPositionDto_whenCalled_thenReturnMapped() {
        final var billing = BillingGenerator.generateForHallmarking(b -> b.invoiceItem(InvoiceItemGenerator.generateForHallmarking()));
        final var billingPosition = billing.getHallmarkingPositions().getFirst();

        final var mapped = mapperUnderTest.toPositionDto(billingPosition);

        assertThat(mapped.getId()).isEqualTo(billingPosition.getId());
        assertThat(mapped.getPositionNumber()).isEqualTo(billingPosition.getPositionNumber());
        assertThat(mapped.getGoodsType().name()).isEqualTo(billingPosition.getGoodsType().name());
        assertThat(mapped.getSilver()).isEqualTo(billingPosition.isSilver());
        assertThat(mapped.getGold()).isEqualTo(billingPosition.isGold());
        assertThat(mapped.getPlatinum()).isEqualTo(billingPosition.isPlatinum());
        assertThat(mapped.getPalladium()).isEqualTo(billingPosition.isPalladium());
        assertThat(mapped.getBatchCount()).isEqualTo(billingPosition.getNotContestedBatchCount());
        assertThat(mapped.getPieceCount()).isEqualTo(billingPosition.getNotContestedPieceCount());
        assertThat(mapped.getClientReference()).isEqualTo(billingPosition.getClientReference());
        assertThat(mapped.getHallmarkingMethod().name()).isEqualTo(billingPosition.getHallmarkingMethod().name());
        assertThat(mapped.getPrice()).isEqualTo(billingPosition.getPrice());
        assertThat(mapped.getPricePerPiece()).isEqualTo(billingPosition.getPricePerPiece());
    }

    @ParameterizedTest
    @EnumSource(GoodsType.class)
    void toGoodsTypeEnum_mapsAllValues(GoodsType goodsType) {
        var result = mapperUnderTest.toGoodsTypeEnum(goodsType);
        assertThat(result).isNotNull();
        assertThat(result.name()).isEqualTo(goodsType.name());
    }

    @ParameterizedTest
    @EnumSource(Category.class)
    void toCategoryEnum_mapsAllValues(Category category) {
        var result = mapperUnderTest.toCategoryEnum(category);
        assertThat(result).isNotNull();
        assertThat(result.name()).isEqualTo(category.name());
    }

    @ParameterizedTest
    @EnumSource(AggregatedHallmarkingMethod.class)
    void toHallmarkingMethodEnum_mapsAllValues(AggregatedHallmarkingMethod method) {
        var result = mapperUnderTest.toHallmarkingMethodEnum(method);
        assertThat(result).isNotNull();
        assertThat(result.name()).isEqualTo(method.name());
    }

}