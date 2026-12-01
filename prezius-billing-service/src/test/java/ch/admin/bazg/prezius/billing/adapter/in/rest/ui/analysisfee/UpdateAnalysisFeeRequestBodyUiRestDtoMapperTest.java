package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.analysisfee;

import ch.admin.bazg.prezius.billing.api.ui.model.UpdateAnalysisFeeResponseBodyUiRestDto;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {AnalysisFeeUiRestDtoMapperImpl.class})
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class UpdateAnalysisFeeRequestBodyUiRestDtoMapperTest {

    private final AnalysisFeeUiRestDtoMapper mapperUnderTest;

    private static final UUID ANALYSIS_FEE_ID = UUID.randomUUID();
    private static final BigDecimal PACKING_FEE_HOURS = BigDecimal.ONE;

    @Test
    void toDto_whenMapped_thenCorrect() {
        final AnalysisFee analysisFee = AnalysisFee.builder().id(ANALYSIS_FEE_ID).packingFeeHours(PACKING_FEE_HOURS).build();

        final UpdateAnalysisFeeResponseBodyUiRestDto dto = mapperUnderTest.toResponseBodyDto(analysisFee);

        assertThat(dto.getId()).isEqualTo(ANALYSIS_FEE_ID);
        assertThat(dto.getPackingFeeHours()).isEqualTo(PACKING_FEE_HOURS);
    }
}
