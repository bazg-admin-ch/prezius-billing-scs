package ch.admin.bazg.prezius.billing.application.implementation.fees;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.UpdateAnalysisFeePackingHoursUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetAnalysisFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoiceItemPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreAnalysisFeePort;
import ch.admin.bazg.prezius.billing.application.service.AccessibilityService;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.exception.AnalysisFeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.AnalysisOrderInStatusDoneNotMutableException;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Transactional
@Slf4j
class UpdateAnalysisFeePackingHoursByIdHandler implements UpdateAnalysisFeePackingHoursUseCase {

    private final GetAnalysisFeePort getAnalysisFeePort;
    private final StoreAnalysisFeePort storeAnalysisFeePort;
    private final AccessibilityService accessibilityService;
    private final GetInvoiceItemPort getInvoiceItemPort;

    public AnalysisFee update(final UUID orderId, final BigDecimal packingFeeHours, final AuthorizationInfo authorizationInfo) {

        final AnalysisFee storedAnalysisFee = getAnalysisFeePort.getByOrderIdWithFetchedPositionFees(orderId)
                .orElseThrow(() -> new AnalysisFeeNotFoundException("id", orderId.toString()));

        this.accessibilityService.validateAccessibility(storedAnalysisFee, authorizationInfo);
        this.validateInvoiceItemWasNotYetCreated(storedAnalysisFee);

        storedAnalysisFee.updatePackingFeeHours(packingFeeHours);
        storeAnalysisFeePort.store(storedAnalysisFee);
        log.info("Updates analysis fees of order {}", orderId);
        return storedAnalysisFee;
    }

    private void validateInvoiceItemWasNotYetCreated(final AnalysisFee analysisFee) {
        getInvoiceItemPort.getByBillableIdAndKind(analysisFee.getOrderId(), BillableKind.ORDER)
                          .ifPresent(invoiceItem -> {
                              throw new AnalysisOrderInStatusDoneNotMutableException(analysisFee.getOrderId());
                          });
    }
}
