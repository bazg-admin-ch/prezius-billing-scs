package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisPositionCostsQuery;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetAnalysisPositionFeePort;
import ch.admin.bazg.prezius.billing.domain.domainservice.analysisbilling.AnalysisPositionCalculationService;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisPositionFee;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrderCostInfo;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisPosition;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisPositionInfo;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
@TransactionalReadReplica
@RequiredArgsConstructor
class GetAnalysisPositionCostsHandler implements GetAnalysisPositionCostsQuery {

    private final GetAnalysisPositionFeePort getAnalysisPositionFeePort;

    @Override
    public Output getByPositionId(final Input input) {
        return getAnalysisPositionFeePort.getByPositionId(input.positionId())
                                                            .map(AnalysisPositionFee::getOverridePrice)
                                                            .map(this::generateOutputForOverriddenPrice)
                                                            .orElseGet(() -> this.generateOutputForCalculatedPrice(input));
    }

    private Output generateOutputForCalculatedPrice(final Input input) {
        final var analysisPosition = AnalysisPosition.builder().id(input.positionId()).build();
        final var analysisOrderCostInfo = new AnalysisOrderCostInfoForPositionCost(
                analysisPosition,
                input.analysisType(),
                input.arbitraryAnalysisNeeded(),
                input.analysisOption(),
                input.ag(),
                input.au(),
                input.pt(),
                input.pd()
        );
        final var analysisPositionInfo = new AnalysisPositionInfo(analysisPosition, input.feeHours(), null);

        final var positionCosts = AnalysisPositionCalculationService.calculate(analysisOrderCostInfo, List.of(analysisPositionInfo)).getFirst();

        return new Output(
                positionCosts.getPrice(),
                false
        );
    }

    private Output generateOutputForOverriddenPrice(final BigDecimal overridePrice) {
        return new Output(
                overridePrice,
                true
        );
    }

    record AnalysisOrderCostInfoForPositionCost(
            AnalysisPosition analysisPosition,
             AnalysisType analysisType,
            boolean arbitraryAnalysisNeeded,
            AnalysisOption analysisOption,
            boolean ag,
            boolean au,
            boolean pt,
            boolean pd
    ) implements AnalysisOrderCostInfo {

        @Override
        public List<AnalysisPosition> positions() {
            return List.of(analysisPosition);
        }
    }
}
