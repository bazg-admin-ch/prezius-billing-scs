package ch.admin.bazg.prezius.billing.application.implementation.fees;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.UpdateAnalysisPositionOverridePriceUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetAnalysisFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetAnalysisPositionFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreAnalysisPositionFeePort;
import ch.admin.bazg.prezius.billing.application.service.AccessibilityService;
import ch.admin.bazg.prezius.billing.domain.exception.AnalysisFeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisPositionFee;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Transactional
@RequiredArgsConstructor
@Component
@Slf4j
class UpdateAnalysisPositionOverridePriceHandler implements UpdateAnalysisPositionOverridePriceUseCase {

    private final GetAnalysisPositionFeePort getAnalysisPositionFeePort;
    private final GetAnalysisFeePort getAnalysisFeePort;
    private final StoreAnalysisPositionFeePort storeAnalysisPositionFeePort;
    private final AccessibilityService accessibilityService;

    @Override
    public void update(final UUID orderId, final UUID positionId, final BigDecimal overridePrice, final AuthorizationInfo authorizationInfo) {
        final AnalysisPositionFee analysisPositionFee = getAnalysisPositionFeePort
                .getByPositionId(positionId)
                .map(positionFee -> updateExistingAnalysisPositionFee(positionFee, overridePrice, authorizationInfo))
                .orElseGet(() -> createNewAnalysisPositionFee(orderId, positionId, overridePrice, authorizationInfo));

        storeAnalysisPositionFeePort.store(analysisPositionFee);

        log.info("Set override price to {} for position {} and order {}", overridePrice, positionId, analysisPositionFee.getAnalysisFee().getOrderBusinessId());
    }

    private AnalysisPositionFee updateExistingAnalysisPositionFee(final AnalysisPositionFee foundAnalysisPositionFee, final BigDecimal newOverridePrice, final AuthorizationInfo authorizationInfo) {
        accessibilityService.validateAccessibility(foundAnalysisPositionFee.getAnalysisFee(), authorizationInfo);
        foundAnalysisPositionFee.updateOverridePrice(newOverridePrice);
        return foundAnalysisPositionFee;
    }

    private AnalysisPositionFee createNewAnalysisPositionFee(final UUID orderId, final UUID positionId, final BigDecimal overridePrice, final AuthorizationInfo authorizationInfo) {
        final var foundAnalysisFee = getAnalysisFeePort.getByOrderIdWithFetchedPositionFees(orderId).orElseThrow(() -> new AnalysisFeeNotFoundException("orderId", orderId.toString()));
        accessibilityService.validateAccessibility(foundAnalysisFee, authorizationInfo);

        return AnalysisPositionFee.createNew(overridePrice, positionId, foundAnalysisFee);
    }
}
