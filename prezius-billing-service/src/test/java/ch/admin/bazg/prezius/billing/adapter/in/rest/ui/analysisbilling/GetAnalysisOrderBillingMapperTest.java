package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.analysisbilling;

import ch.admin.bazg.prezius.billing.api.ui.model.GetAnalysisBillingResponseDto;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisBillingsQuery;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.BillingPositionGenerator;
import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisPositionFeeGenerator;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {GetAnalysisBillingResponseMapperImpl.class})
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetAnalysisOrderBillingMapperTest {

    private final FeeGenerator feeGenerator = new FeeGenerator();
    private final BillingPositionGenerator billingPositionGenerator = new BillingPositionGenerator();
    private final AnalysisPositionFeeGenerator analysisPositionFeeGenerator = new AnalysisPositionFeeGenerator();

    private final GetAnalysisBillingResponseMapper mapperUnderTest;

    @Test
    void toResponseDto_whenCalled_thenReturnMapped() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "OB_4576";
        final var positionId1 = UUID.randomUUID();
        final var positionId2 = UUID.randomUUID();
        final var overridePriceOfPosition1 = BigDecimal.ONE;
        final var billing = BillingGenerator.generateForAnalysis(
                b -> b
                        .invoiceItem(null)
                        .analysisPositions(List.of(
                                billingPositionGenerator.generateForAnalysis(bp -> bp.positionId(positionId1)),
                                billingPositionGenerator.generateForAnalysis(bp -> bp.positionId(positionId2))))
                                                                );
        billing.getBillingPositions().forEach(b -> b.updateBilling(billing));
        final var fee = feeGenerator.generateForAnalysis(f -> f
                .analysisPositionFees(List.of(analysisPositionFeeGenerator.generate(apf -> apf.positionId(positionId1).overridePrice(overridePriceOfPosition1)))));
        final var costsSummaryDocumentDeeplink = "costSummaryDocumentDeeplink";
        final var snapshot = false;
        final var mappingInput = new GetAnalysisBillingsQuery.Output(
                orderId, orderBusinessId, billing, fee, costsSummaryDocumentDeeplink, snapshot,
                Map.of(positionId1, overridePriceOfPosition1));

        final var mapped = mapperUnderTest.toResponseDto(mappingInput);

        assertThat(mapped.getOrderId()).isEqualTo(orderId);
        assertThat(mapped.getOrderBusinessId()).isEqualTo(orderBusinessId);
        assertThat(mapped.getShippingFee()).isEqualTo(billing.getShippingCosts());
        assertThat(mapped.getPackingFee().getTotalPrice()).isEqualTo(billing.getPackingCosts());
        assertThat(mapped.getPackingFee().getHours()).isEqualTo(fee.getPackingFeeHours());
        assertThat(mapped.getTotalCostNoVat()).isEqualTo(billing.getTotalCostNoVat());
        assertThat(mapped.getTotalCostWithVat()).isEqualTo(billing.getTotalCostWithVat());
        assertThat(mapped.getVat().getVatAmount()).isEqualTo(billing.getVat().getVatAmount());
        assertThat(mapped.getVat().getVatSubjectAmount()).isEqualTo(billing.getVat().getVatSubjectAmount());
        assertThat(mapped.getVat().getVatPercent()).isEqualTo(billing.getVat().getVatPercent());
        assertThat(mapped.getAnalysisType().name()).isEqualTo(billing.getAnalysisType().name());
        if (billing.getAnalysisOption() != null) {
            assertThat(mapped.getAnalysisOption().name()).isEqualTo(billing.getAnalysisOption().name());
        } else {
            assertThat(mapped.getAnalysisOption()).isNull();
        }
        assertThat(mapped.getSnapshot()).isEqualTo(snapshot);
        assertThat(mapped.getCostsSummaryDocumentDeeplink()).isEqualTo(costsSummaryDocumentDeeplink);

        assertThat(mapped.getBillingPositions()).hasSize(2);
        assertThat(mapped.getBillingPositions().getFirst().getId()).isEqualTo(billing.getBillingPositions().getFirst().getId());
        assertThat(mapped.getBillingPositions().getFirst().getPositionId()).isEqualTo(billing.getBillingPositions().getFirst().getPositionId());
        assertThat(mapped.getBillingPositions().getFirst().getPositionNumber()).isEqualTo(billing.getBillingPositions().getFirst().getPositionNumber());
        assertThat(mapped.getMetals().stream().map(Enum::name).toList()).containsExactlyElementsOf(billing.getMetals().stream().map(Enum::name).toList());
        assertThat(mapped.getBillingPositions().getFirst().getPrice()).isEqualTo(billing.getBillingPositions().getFirst().getPrice());
        assertThat(mapped.getBillingPositions().getFirst().getDescription()).isEqualTo(billing.getAnalysisPositions().getFirst().getDescription());
        assertThat(mapped.getBillingPositions().getFirst().getOverridePrice()).isEqualTo(overridePriceOfPosition1);

        assertThat(mapped.getBillingPositions().get(1).getId()).isEqualTo(billing.getBillingPositions().get(1).getId());
        assertThat(mapped.getBillingPositions().get(1).getPositionId()).isEqualTo(billing.getBillingPositions().get(1).getPositionId());
        assertThat(mapped.getBillingPositions().get(1).getPositionNumber()).isEqualTo(billing.getBillingPositions().get(1).getPositionNumber());
        assertThat(mapped.getMetals().stream().map(Enum::name).toList()).containsExactlyElementsOf(billing.getMetals().stream().map(Enum::name).toList());
        assertThat(mapped.getBillingPositions().get(1).getPrice()).isEqualTo(billing.getBillingPositions().get(1).getPrice());
        assertThat(mapped.getBillingPositions().get(1).getDescription()).isEqualTo(billing.getAnalysisPositions().get(1).getDescription());
        assertThat(mapped.getBillingPositions().get(1).getOverridePrice()).isNull();
    }
}