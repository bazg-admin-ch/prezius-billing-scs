package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.analysisbilling;

import ch.admin.bazg.prezius.billing.api.ui.model.GetAnalysisBillingResponseDto;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisBillingsQuery;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.common.domain.order.Metal;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {GetAnalysisBillingResponseMapperImpl.class})
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetAnalysisBillingResponseMapperTest {

    private final FeeGenerator feeGenerator = new FeeGenerator();

    private final GetAnalysisBillingResponseMapper mapperUnderTest;

    @Test
    void toResponseDto_whenCalled_thenReturnMapped() {
        final var orderId = UUID.randomUUID();
        final var orderBusinessId = "OB_4576";
        final var billing = BillingGenerator.generateForAnalysis(b -> b.invoiceItem(null));
        final var fee = feeGenerator.generateForAnalysis();
        final var costsSummaryDocumentDeeplink = "https://chartera.ch/analysis";
        final var snapshot = true;
        final var mappingInput = new GetAnalysisBillingsQuery.Output(
                orderId, orderBusinessId, billing, fee,
                costsSummaryDocumentDeeplink, snapshot, Map.of());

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
        assertThat(mapped.getCostsSummaryDocumentDeeplink()).isEqualTo(costsSummaryDocumentDeeplink);
    }

    @ParameterizedTest
    @EnumSource(Metal.class)
    void toMetalsEnum_mapsAllValues(Metal metal) {
        var result = mapperUnderTest.toMetalsEnum(metal);
        assertThat(result).isNotNull();
        assertThat(result.name()).isEqualTo(metal.name());
    }

    @ParameterizedTest
    @EnumSource(AnalysisType.class)
    void toAnalysisTypeEnum_mapsAllValues(AnalysisType analysisType) {
        var result = mapperUnderTest.toAnalysisTypeEnum(analysisType);
        assertThat(result).isNotNull();
        assertThat(result.name()).isEqualTo(analysisType.name());
    }

    @ParameterizedTest
    @EnumSource(AnalysisOption.class)
    void toAnalysisOptionEnum_mapsAllValues(AnalysisOption analysisOption) {
        var result = mapperUnderTest.toAnalysisOptionEnum(analysisOption);
        assertThat(result).isNotNull();
        assertThat(result.name()).isEqualTo(analysisOption.name());
    }

}
