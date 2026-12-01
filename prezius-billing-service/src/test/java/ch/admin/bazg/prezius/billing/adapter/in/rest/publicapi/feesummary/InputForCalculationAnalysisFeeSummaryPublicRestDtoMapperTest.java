package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.feesummary;

import ch.admin.bazg.prezius.billing.publicapi.model.AnalysisFeeSummaryRequestDto;
import ch.admin.bazg.prezius.billing.publicapi.model.AnalysisPositionInput;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertWith;

class InputForCalculationAnalysisFeeSummaryPublicRestDtoMapperTest {

    InputForCalculationAnalysisFeeSummaryPublicRestDtoMapper mapper = new InputForCalculationAnalysisFeeSummaryPublicRestDtoMapperImpl();

    @Test
    void correctMapping() {
        final AnalysisFeeSummaryRequestDto inputDto = AnalysisFeeSummaryRequestDto.builder()
                .orderId(UUID.randomUUID())
                .businessPartnerId("abc")
                .intermediaryBusinessPartnerId("def")
                .analysisType(AnalysisFeeSummaryRequestDto.AnalysisTypeEnum.CONFORMITY_EVALUATION)
                .analysisOption(AnalysisFeeSummaryRequestDto.AnalysisOptionEnum.CLEAN_SOLUTION)
                .arbitraryAnalysisNeeded(true)
                .au(true)
                .ag(true)
                .pt(true)
                .pd(true)
                .clientReference("ghi")
                .positionsInput(List.of(AnalysisPositionInput.builder()
                        .id(UUID.randomUUID())
                        .number(123)
                        .description("my description")
                        .deliveryCost(BigDecimal.valueOf(16.3))
                        .analysisFeeHours(BigDecimal.valueOf(22.3))
                        .build()))
                .build();

        assertWith(mapper.toInput(inputDto), mapperOutput -> {
            assertWith(mapperOutput.orderInput(), analysisOrder -> {
                assertThat(analysisOrder.id()).isEqualTo(inputDto.getOrderId());
                assertThat(analysisOrder.businessPartnerId()).isEqualTo(inputDto.getBusinessPartnerId());
                assertThat(analysisOrder.intermediaryBusinessPartnerId()).isEqualTo(inputDto.getIntermediaryBusinessPartnerId());
                assertThat(analysisOrder.analysisType().name()).isEqualTo(Objects.requireNonNull(inputDto.getAnalysisType()).name());
                assertThat(analysisOrder.analysisOption().name()).isEqualTo(Objects.requireNonNull(inputDto.getAnalysisOption()).name());
                assertThat(analysisOrder.arbitraryAnalysisNeeded()).isEqualTo(inputDto.getArbitraryAnalysisNeeded());
                assertThat(analysisOrder.au()).isEqualTo(inputDto.getAu());
                assertThat(analysisOrder.ag()).isEqualTo(inputDto.getAg());
                assertThat(analysisOrder.pt()).isEqualTo(inputDto.getPt());
                assertThat(analysisOrder.pd()).isEqualTo(inputDto.getPd());
                assertThat(analysisOrder.clientReference()).isEqualTo(inputDto.getClientReference());
                assertThat(analysisOrder.positions()).hasSameSizeAs(inputDto.getPositionsInput());
                assertWith(analysisOrder.positions().getFirst(), position -> {
                    assertThat(position.id()).isEqualTo(inputDto.getPositionsInput().getFirst().getId());
                    assertThat(position.number()).isEqualTo(inputDto.getPositionsInput().getFirst().getNumber());
                    assertThat(position.description()).isEqualTo(inputDto.getPositionsInput().getFirst().getDescription());
                    assertThat(position.deliveryCost()).isEqualTo(inputDto.getPositionsInput().getFirst().getDeliveryCost());
                });
            });
            assertThat(mapperOutput.analysisFeeHoursByPositionMap()).containsKey(inputDto.getPositionsInput().getFirst().getId());
            assertThat(mapperOutput.analysisFeeHoursByPositionMap().get(inputDto.getPositionsInput().getFirst().getId()))
                    .isEqualTo(inputDto.getPositionsInput().getFirst().getAnalysisFeeHours());
        });
    }

}