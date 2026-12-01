package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAnalysisBillingsQuery;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetAnalysisOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetDocumentDeeplinkPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetAnalysisFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBillingPort;
import ch.admin.bazg.prezius.billing.application.service.AccessibilityService;
import ch.admin.bazg.prezius.billing.application.service.GenerateAnalysisBillingService;
import ch.admin.bazg.prezius.billing.domain.exception.FeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisPositionFee;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisOrder;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@TransactionalReadReplica
@Component
@RequiredArgsConstructor
class GetAnalysisBillingsHandler implements GetAnalysisBillingsQuery {

    private final GetAnalysisOrderPort getAnalysisOrderPort;
    private final GetBillingPort getBillingPort;
    private final GetAnalysisFeePort getFeePort;
    private final AccessibilityService accessibilityService;
    private final GetDocumentDeeplinkPort getDocumentDeeplinkPort;
    private final GenerateAnalysisBillingService generateAnalysisBillingService;

    @Override
    public Output getByOrderId(final UUID orderId, final AuthorizationInfo authorizationInfo) {
        final var fee = getFeePort.getByOrderIdWithFetchedPositionFees(orderId).orElseThrow(() -> new FeeNotFoundException("orderId", orderId.toString()));
        final Optional<AnalysisBilling> foundBillingOptional = getBillingPort.getAnalysisBillingByBillableId(orderId);
        return foundBillingOptional.map(analysisBilling -> createOutputWithExistingBilling(orderId, analysisBilling, fee, authorizationInfo))
                                   .orElseGet(() -> createOutputWithGeneratedBillingSnapshot(orderId, fee, authorizationInfo));
    }

    private GetAnalysisBillingsQuery.Output createOutputWithExistingBilling(final UUID orderId, final AnalysisBilling foundBilling,
                                                                            final AnalysisFee fee, final AuthorizationInfo authorizationInfo) {
        accessibilityService.validateAccessibility(foundBilling.getInvoiceItem(), authorizationInfo);
        final var costsSummaryDocumentLink = getDocumentDeeplinkPort.getCostsSummaryDocument(foundBilling.getInvoiceItem());
        return new GetAnalysisBillingsQuery.Output(orderId, foundBilling.getInvoiceItem().getBillableBusinessId(), foundBilling, fee, costsSummaryDocumentLink, false, this.generateOverridePricePerPositionMap(fee));
    }

    private GetAnalysisBillingsQuery.Output createOutputWithGeneratedBillingSnapshot(final UUID orderId, final AnalysisFee fee, final AuthorizationInfo authInfo) {
        final AnalysisOrder analysisOrder = this.getAnalysisOrderPort.getById(orderId);
        accessibilityService.validateAccessibility(analysisOrder, authInfo);
        final var generatedBilling = generateAnalysisBillingService.generate(analysisOrder, fee);
        return new GetAnalysisBillingsQuery.Output(orderId, analysisOrder.orderBusinessId(), generatedBilling, fee, null, true, this.generateOverridePricePerPositionMap(fee));
    }

    private Map<UUID, BigDecimal> generateOverridePricePerPositionMap(final AnalysisFee analysisFee) {
        return analysisFee.getAnalysisPositionFees().stream()
                .collect(Collectors.toMap(
                        AnalysisPositionFee::getPositionId,
                        AnalysisPositionFee::getOverridePrice));
    }
}
