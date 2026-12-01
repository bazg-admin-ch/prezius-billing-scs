package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.analysispositionfee;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisPositionCostsQuery;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(classes = {GetAnalysisPositionCostsRestResponseMapperImpl.class})
@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetAnalysisPositionCostsRestResponseMapperTest {

    private final GetAnalysisPositionCostsRestResponseMapper mapperUnderTest;

    @Test
    void toResponseDto_whenOverridden_thenReturnMappedWithIsOverriddenTrue() {
        final var output = new GetAnalysisPositionCostsQuery.Output(BigDecimal.valueOf(102), true);

        final var mapped = mapperUnderTest.toResponseDto(output);

        assertThat(mapped.costs()).isEqualByComparingTo(BigDecimal.valueOf(102));
        assertThat(mapped.isOverriddenByEmployee()).isTrue();
    }

    @Test
    void toResponseDto_whenNotOverridden_thenReturnMappedWithIsOverriddenFalse() {
        final var output = new GetAnalysisPositionCostsQuery.Output(BigDecimal.valueOf(99.5), false);

        final var mapped = mapperUnderTest.toResponseDto(output);

        assertThat(mapped.costs()).isEqualByComparingTo(BigDecimal.valueOf(99.5));
        assertThat(mapped.isOverriddenByEmployee()).isFalse();
    }

}