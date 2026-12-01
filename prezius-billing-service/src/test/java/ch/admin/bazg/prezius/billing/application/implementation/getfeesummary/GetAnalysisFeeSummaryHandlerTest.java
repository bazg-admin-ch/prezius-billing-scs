package ch.admin.bazg.prezius.billing.application.implementation.getfeesummary;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisFeeSummaryQuery;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetAnalysisFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreAnalysisFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreBusinessPartnersPort;
import ch.admin.bazg.prezius.billing.application.service.GenerateAnalysisPositionInfoService;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.AnalysisOrderGenerator;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import lombok.RequiredArgsConstructor;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetAnalysisFeeSummaryHandlerTest extends ITBase {

    final GetAnalysisFeeSummaryHandler getAnalysisFeeSummaryHandler;
    final AnalysisOrderGenerator analysisOrderGenerator;
    final BusinessPartnerGenerator businessPartnerGenerator;

    @MockitoBean
    GetBusinessPartnersLocalPort getBusinessPartnersLocalPort;
    @MockitoBean
    GetAnalysisFeePort getAnalysisFeePort;
    @MockitoBean
    GenerateAnalysisPositionInfoService generateAnalysisPositionInfoService;
    @MockitoBean
    private StoreBusinessPartnersPort storeBusinessPartnersPort;
    @MockitoBean
    private StoreAnalysisFeePort storeAnalysisFeePort;

    @Test
    void whenFeesCalculatedForAnalysisOrder_thenAggregatedFeesReturned() {
        Mockito.when(getBusinessPartnersLocalPort.getById(Mockito.any())).thenReturn(Optional.of(businessPartnerGenerator.generate()));
        final AnalysisOrder analysisOrder = analysisOrderGenerator.generate(analysisOrderBuilder ->
                analysisOrderBuilder.ag(true));

        final GetAnalysisFeeSummaryQuery.Output output = getAnalysisFeeSummaryHandler.get(new GetAnalysisFeeSummaryQuery.Input(
                analysisOrder,
                Map.of(analysisOrder.positions().getFirst().id(), BigDecimal.valueOf(12.3))
        ));
        Assertions.assertThat(output.totalCostWithVat()).isEqualTo(BigDecimal.valueOf(59.46));
    }

    @ParameterizedTest
    @MethodSource("provideInternalAnalysisTypes")
    void whenFeesCalculatedForInternalAnalysisOrder_thenZeroFeesReturned(final AnalysisType internalAnalysisType) {
        Mockito.when(getBusinessPartnersLocalPort.getById(Mockito.any())).thenReturn(Optional.of(businessPartnerGenerator.generate()));
        final AnalysisOrder analysisOrder = analysisOrderGenerator.generate(analysisOrderBuilder ->
                analysisOrderBuilder.ag(true).analysisType(internalAnalysisType));

        final GetAnalysisFeeSummaryQuery.Output output = getAnalysisFeeSummaryHandler.get(new GetAnalysisFeeSummaryQuery.Input(
                analysisOrder,
                Map.of(analysisOrder.positions().getFirst().id(), BigDecimal.valueOf(12.3))
        ));
        Assertions.assertThat(output.totalCostWithVat()).isEqualTo(BigDecimal.valueOf(0));
    }


    public static Stream<Arguments> provideInternalAnalysisTypes() {
        return Arrays.stream(AnalysisType.values())
                .filter(AnalysisType::isInternal)
                .map(Arguments::of);
    }
}