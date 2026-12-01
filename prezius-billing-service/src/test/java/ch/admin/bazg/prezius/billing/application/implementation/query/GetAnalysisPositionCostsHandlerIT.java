package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisPositionCostsQuery;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class GetAnalysisPositionCostsHandlerIT extends ITBase {

    private final GetAnalysisPositionCostsHandler handlerUnderTest;

    @Test
    void whenPriceIsNotOverridden_thenReturnCalculatedCosts() {
        final var positionId = UUID.randomUUID();
        final var analysisPositionFee = analysisPositionFeeGenerator.generate(pf -> pf.positionId(positionId).overridePrice(null));
        storageHelper.store(storageHelper.store(feeGenerator.generateForAnalysis(f -> f.analysisPositionFees(List.of(analysisPositionFee)))));
        final var expectedCosts = BigDecimal.valueOf(910);
        final var input = new GetAnalysisPositionCostsQuery.Input(
                positionId, BigDecimal.ONE,
                AnalysisType.CONFORMITY_EVALUATION, true, AnalysisOption.FUSED_LEAD_PATH,
                true, true,
                true, true
        );

        final var output = handlerUnderTest.getByPositionId(input);

        assertThat(output.costs()).isEqualByComparingTo(expectedCosts);
        assertThat(output.isOverriddenByEmployee()).isFalse();
    }

    @Test
    void whenAnalysisPositionFeeDoesNotExist_thenReturnCalculatedCosts() {
        final var expectedCosts = BigDecimal.valueOf(1350);
        final var input = new GetAnalysisPositionCostsQuery.Input(
                UUID.randomUUID(), BigDecimal.TEN,
                AnalysisType.EXPERTISE_ON_FINISHED_GOODS, true, null,
                true, true,
                true, true
        );

        final var output = handlerUnderTest.getByPositionId(input);

        assertThat(output.costs()).isEqualByComparingTo(expectedCosts);
        assertThat(output.isOverriddenByEmployee()).isFalse();
    }

    @Test
    void whenPriceIsOverridden_thenReturnOverriddenPrice() {
        final var positionId = UUID.randomUUID();
        final var overriddenPrice = BigDecimal.valueOf(20.7);
        final var analysisPositionFee = analysisPositionFeeGenerator.generate(pf -> pf.positionId(positionId).overridePrice(overriddenPrice));
        storageHelper.store(storageHelper.store(feeGenerator.generateForAnalysis(f -> f.analysisPositionFees(List.of(analysisPositionFee)))));
        final var input = new GetAnalysisPositionCostsQuery.Input(
                positionId, BigDecimal.TEN,
                AnalysisType.EXPERTISE_ON_FINISHED_GOODS, true, AnalysisOption.FUSED_LEAD_PATH,
                true, true,
                true, true
        );

        final var output = handlerUnderTest.getByPositionId(input);

        assertThat(output.costs()).isEqualByComparingTo(overriddenPrice);
        assertThat(output.isOverriddenByEmployee()).isTrue();
    }

    @ParameterizedTest(name = "When {1}")
    @MethodSource("provideInvalidInputArguments")
    void whenInputIsInvalid_thenReturnConstrainViolationException(final GetAnalysisPositionCostsQuery.Input input, final String ignore) {

        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.getByPositionId(input));
    }

    private static Stream<Arguments> provideInvalidInputArguments() {
        return Stream.of(
                Arguments.of(new GetAnalysisPositionCostsQuery.Input(
                        null, BigDecimal.TEN,
                        AnalysisType.EXPERTISE_ON_FINISHED_GOODS, true, AnalysisOption.FUSED_LEAD_PATH,
                        true, true,
                        true, true), "positionId is null"),
                Arguments.of(new GetAnalysisPositionCostsQuery.Input(
                        UUID.randomUUID(), null,
                        AnalysisType.EXPERTISE_ON_FINISHED_GOODS, true, AnalysisOption.FUSED_LEAD_PATH,
                        true, true,
                        true, true), "feeHours are null"),
                Arguments.of(new GetAnalysisPositionCostsQuery.Input(
                        UUID.randomUUID(), BigDecimal.valueOf(-3),
                        AnalysisType.EXPERTISE_ON_FINISHED_GOODS, true, AnalysisOption.FUSED_LEAD_PATH,
                        true, true,
                        true, true), "feeHours are negative"),
                Arguments.of(new GetAnalysisPositionCostsQuery.Input(
                        UUID.randomUUID(), BigDecimal.TEN,
                        null, true, AnalysisOption.FUSED_LEAD_PATH,
                        true, true,
                        true, true), "analysisType is null"),
                Arguments.of(null, "input is null")
                        );
    }

}