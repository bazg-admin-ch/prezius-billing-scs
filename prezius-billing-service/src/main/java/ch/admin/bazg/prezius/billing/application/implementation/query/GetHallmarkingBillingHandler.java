package ch.admin.bazg.prezius.billing.application.implementation.query;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetHallmarkingBillingQuery;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetDocumentDeeplinkPort;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetHallmarkingOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBillingPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetHallmarkingFeePort;
import ch.admin.bazg.prezius.billing.application.service.AccessibilityService;
import ch.admin.bazg.prezius.billing.application.service.GenerateHallmarkingBillingService;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.exception.FeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBilling;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@TransactionalReadReplica
@Component
@RequiredArgsConstructor
class GetHallmarkingBillingHandler implements GetHallmarkingBillingQuery {

    private final GetBillingPort getBillingPort;
    private final GetHallmarkingFeePort getFeePort;
    private final GetHallmarkingOrderPort getHallmarkingOrderPort;
    private final GenerateHallmarkingBillingService generateHallmarkingBillingService;
    private final AccessibilityService accessibilityService;
    private final GetDocumentDeeplinkPort getDocumentDeeplinkPort;

    @Override
    public Output getOrCalculateByOrder(final UUID orderId, final AuthorizationInfo authorizationInfo) {
        final var foundFee = getFeePort.getByOrderId(orderId).orElseThrow(() -> new FeeNotFoundException("orderId", orderId.toString()));
        final Optional<HallmarkingBilling> foundBillingOptional = getBillingPort.getHallmarkingBillingByBillableId(orderId);
        if (foundBillingOptional.isPresent()) {
            return createOutputWithExistingBilling(foundFee, foundBillingOptional.get(), authorizationInfo);
        } else {
            return createOutputWithGeneratedBillingSnapshot(orderId, foundFee, authorizationInfo);
        }
    }

    private Output createOutputWithExistingBilling(final HallmarkingFee foundFee, final HallmarkingBilling foundBilling, final AuthorizationInfo authorizationInfo) {
        accessibilityService.validateAccessibility(foundBilling.getInvoiceItem(), authorizationInfo);
        final var costsSummaryDocumentLink = getDocumentDeeplinkPort.getCostsSummaryDocument(foundBilling.getInvoiceItem());
        return new Output(
                foundBilling, foundFee,
                foundBilling.getInvoiceItem().getBillableId(), foundBilling.getInvoiceItem().getBillableBusinessId(),
                costsSummaryDocumentLink, false);
    }

    private Output createOutputWithGeneratedBillingSnapshot(final UUID orderId, final HallmarkingFee foundFee, final AuthorizationInfo authInfo) {
        final var hallmarkingOrder = getHallmarkingOrderPort.getById(orderId);
        accessibilityService.validateAccessibility(hallmarkingOrder, authInfo);
        final var generatedBilling = generateHallmarkingBillingService.generate(hallmarkingOrder, foundFee);
        return new Output(
                generatedBilling, foundFee,
                hallmarkingOrder.orderId(), hallmarkingOrder.orderBusinessId(),
                null, true);
    }
}
