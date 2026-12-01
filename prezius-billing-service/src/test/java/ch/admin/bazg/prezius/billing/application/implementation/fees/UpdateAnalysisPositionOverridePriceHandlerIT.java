package ch.admin.bazg.prezius.billing.application.implementation.fees;

import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.exception.AnalysisFeeNotFoundException;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class UpdateAnalysisPositionOverridePriceHandlerIT extends ITBase {

    private final UpdateAnalysisPositionOverridePriceHandler handlerUnderTest;

    @Test
    void whenPositionFeeExists_thenUpdateOverridePrice() {
        final var positionId = UUID.randomUUID();
        final var analysisPositionFee = analysisPositionFeeGenerator.generate(pf -> pf
                .positionId(positionId)
                .overridePrice(null));
        storageHelper.store(storageHelper.store(feeGenerator.generateForAnalysis(f -> f.analysisPositionFees(List.of(analysisPositionFee)))));
        final var newOverridePrice = BigDecimal.valueOf(1001);

        handlerUnderTest.update(UUID.randomUUID(), positionId, newOverridePrice, AuthorizationInfo.createCanAccessAll());

        final var foundAnalysisPositionFee = analysisPositionFeeRepository.findByPositionId(positionId).orElseThrow();
        assertThat(foundAnalysisPositionFee.getOverridePrice()).isEqualByComparingTo(newOverridePrice);
    }

    @Test
    void whenPositionFeeExistsAndOverridePriceIsNull_thenSetOverridePriceToNull() {
        final var positionId = UUID.randomUUID();
        final var analysisPositionFee = analysisPositionFeeGenerator.generate(pf -> pf
                .positionId(positionId)
                .overridePrice(BigDecimal.ONE));
        storageHelper.store(storageHelper.store(feeGenerator.generateForAnalysis(f -> f.analysisPositionFees(List.of(analysisPositionFee)))));

        handlerUnderTest.update(UUID.randomUUID(), positionId, null, AuthorizationInfo.createCanAccessAll());

        final var foundAnalysisPositionFee = analysisPositionFeeRepository.findByPositionId(positionId).orElseThrow();
        assertThat(foundAnalysisPositionFee.getOverridePrice()).isNull();
    }

    @Test
    void whenPositionFeeDoesNotExist_thenCreateAnalysisPositionFeeWithOverridePrice() {
        final var positionId = UUID.randomUUID();
        final var orderId = UUID.randomUUID();
        storageHelper.store(storageHelper.store(feeGenerator.generateForAnalysis(f -> f
                .orderId(orderId)
                .analysisPositionFees(List.of()))));
        final var newOverridePrice = BigDecimal.valueOf(1001);

        handlerUnderTest.update(orderId, positionId, newOverridePrice, AuthorizationInfo.createCanAccessAll());

        final var foundAnalysisPositionFee = analysisPositionFeeRepository.findByPositionId(positionId).orElseThrow();
        assertThat(foundAnalysisPositionFee.getOverridePrice()).isEqualByComparingTo(newOverridePrice);
        final var foundAnalysisFee = analysisFeeRepository.findByOrderIdWithFetchedPositions(orderId).orElseThrow();
        assertThat(foundAnalysisFee.getAnalysisPositionFees()).hasSize(1);
    }

    @Test
    void whenAnalysisFeeDoesNotExist_throwNotFoundException() {
        final var orderId = UUID.randomUUID();
        final var positionId = UUID.randomUUID();
        final var newOverridePrice = BigDecimal.valueOf(1001);
        final var authInfo = AuthorizationInfo.createCanAccessAll();

        assertThrows(AnalysisFeeNotFoundException.class, () -> handlerUnderTest.update(orderId, positionId, newOverridePrice, authInfo));
    }

    @Test
    void whenPositionFeeDoesExistAndTriesToAccessFeeFromAnotherTenant_thenThrowException() {
        final var positionId = UUID.randomUUID();
        final var orderId = UUID.randomUUID();
        final var analysisPositionFee = analysisPositionFeeGenerator.generate(pf -> pf.positionId(positionId));
        storageHelper.store(storageHelper.store(feeGenerator.generateForAnalysis(f -> f
                .analysisPositionFees(List.of(analysisPositionFee))
                .orderId(orderId)
                .controlOffice(ControlOffice.CDFC))));
        final var newOverridePrice = BigDecimal.valueOf(1001);
        final var authInfoBazg = AuthorizationInfo.asTenant(Tenant.BAZG);

        assertThrows(AccessDeniedException.class, () -> handlerUnderTest.update(orderId, positionId, newOverridePrice, authInfoBazg));
    }

    @Test
    void whenPositionFeeDoesNotExistAndTriesToAccessFeeFromAnotherTenant_thenThrowException() {
        final var positionId = UUID.randomUUID();
        final var orderId = UUID.randomUUID();
        storageHelper.store(storageHelper.store(feeGenerator.generateForAnalysis(f -> f
                .analysisPositionFees(List.of())
                .orderId(orderId)
                .controlOffice(ControlOffice.BASC))));
        final var newOverridePrice = BigDecimal.valueOf(1001);
        final var authInfoNe = AuthorizationInfo.asTenant(Tenant.NE);

        assertThrows(AccessDeniedException.class, () -> handlerUnderTest.update(orderId, positionId, newOverridePrice, authInfoNe));
    }

    @ParameterizedTest(name = "When {2}")
    @MethodSource("provideInvalidInput")
    void whenInputIsNotValid_thenThrowContraintViolationException(final UUID orderId, final UUID positionId, final BigDecimal overridePrice, final AuthorizationInfo authorizationInfo, final String ignore) {
        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.update(orderId, positionId, overridePrice, authorizationInfo));
    }

    private static Stream<Arguments> provideInvalidInput() {
        return Stream.of(
                Arguments.of(UUID.randomUUID(), null, BigDecimal.ONE, AuthorizationInfo.createCanAccessAll(), "positionId is null"),
                Arguments.of(null, UUID.randomUUID(), BigDecimal.ONE, AuthorizationInfo.createCanAccessAll(), "orderId is null"),
                Arguments.of(UUID.randomUUID(), UUID.randomUUID(), BigDecimal.ONE, null, "authorizationInfo is null"),
                Arguments.of(UUID.randomUUID(), UUID.randomUUID(), BigDecimal.valueOf(-3), AuthorizationInfo.createCanAccessAll(), "overridePrice is negative")
                        );
    }



}