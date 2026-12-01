package ch.admin.bazg.prezius.billing.application.implementation.getfeesummary;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisFeeSummaryQuery;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetAnalysisFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBusinessPartnersLocalPort;
import ch.admin.bazg.prezius.billing.application.service.GenerateAnalysisPositionInfoService;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.domainservice.analysisbilling.AnalysisBillingCalculationService;
import ch.admin.bazg.prezius.billing.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.InvalidAnalysisOrderForBillingException;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisPositionInfo;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@TransactionalReadReplica
class GetAnalysisFeeSummaryHandler implements GetAnalysisFeeSummaryQuery {

    private final GetAnalysisFeePort getAnalysisFeePort;
    private final GetBusinessPartnersLocalPort getBusinessPartnersLocalPort;
    private final GenerateAnalysisPositionInfoService generateAnalysisPositionInfoService;

    @Override
    public GetAnalysisFeeSummaryQuery.Output get(final Input input) {
        final AnalysisOrder order = input.orderInput();
        final AnalysisFee analysisFee = getAnalysisFeePort.getByOrderBusinessId(order.orderBusinessId())
                .orElse(AnalysisFee.createNew(order.orderBusinessId(), order.orderId(), null));
        final List<AnalysisPositionInfo> analysisPositionInfos = generateAnalysisPositionInfoService.generate(order, analysisFee, input.analysisFeeHoursByPositionMap());

        final Optional<AnalysisBilling> analysisBilling = getAnalysisBilling(order, analysisFee, analysisPositionInfos);
        final boolean hasFurtherFees = analysisBilling
                .map(billing -> billing.getShippingCosts()
                        .add(billing.getPackingCosts())
                        .compareTo(BigDecimal.ZERO) > 0)
                .orElse(false);

        return new GetAnalysisFeeSummaryQuery.Output(
                analysisBilling.map(AnalysisBilling::getTotalCostWithVat).orElse(BigDecimal.ZERO),
                hasFurtherFees,
                analysisBilling.stream()
                        .map(AnalysisBilling::getAnalysisPositions)
                        .flatMap(List::stream)
                        .map(analysisBillingPosition -> new Output.AnalysisPositionCost(
                                analysisBillingPosition.getPositionId(),
                                analysisBillingPosition.getPositionNumber(),
                                analysisBillingPosition.getPrice()
                        ))
                        .toList()
        );
    }

    private Optional<AnalysisBilling> getAnalysisBilling(
            final AnalysisOrder order,
            final AnalysisFee analysisFee,
            final List<AnalysisPositionInfo> analysisPositionInfos) {
        try {
            final BusinessPartner businessPartner = getBusinessPartnersLocalPort.getById(order.businessPartnerId())
                    .orElseThrow(() -> new BusinessPartnerNotFoundException(order.businessPartnerId()));

            return Optional.of(AnalysisBillingCalculationService.calculate(
                    order,
                    analysisFee,
                    businessPartner,
                    analysisPositionInfos));
        } catch (final InvalidAnalysisOrderForBillingException exception) {
            return Optional.empty();
        }
    }
}
