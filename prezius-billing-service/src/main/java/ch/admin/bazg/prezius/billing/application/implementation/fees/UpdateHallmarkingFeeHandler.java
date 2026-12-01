package ch.admin.bazg.prezius.billing.application.implementation.fees;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.UpdateHallmarkingFeeUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetHallmarkingOrderPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetHallmarkingFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoiceItemPort;
import ch.admin.bazg.prezius.billing.application.service.AccessibilityService;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.exception.HallmarkingFeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.HallmarkingOrderInStatusDoneNotMutableException;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class UpdateHallmarkingFeeHandler implements UpdateHallmarkingFeeUseCase {

    private final GetHallmarkingOrderPort getHallmarkingOrderPort;
    private final GetHallmarkingFeePort getHallmarkingFeePort;
    private final GetInvoiceItemPort getInvoiceItemPort;
    private final AccessibilityService accessibilityService;

    @Override
    @Transactional
    public void process(final UUID orderId, final HallmarkingFee updatedHallmarkingFee, final AuthorizationInfo authorizationInfo) {
        final HallmarkingOrder hallmarkingOrder = getHallmarkingOrderPort.getById(orderId);
        accessibilityService.validateAccessibility(hallmarkingOrder, authorizationInfo);

        final HallmarkingFee hallmarkingFee = getHallmarkingFeePort.getByOrderId(orderId).orElseThrow(() -> new HallmarkingFeeNotFoundException("orderId", orderId.toString()));
        if (getInvoiceItemPort.getByBillableIdAndKind(orderId, BillableKind.ORDER).isPresent()) {
            throw new HallmarkingOrderInStatusDoneNotMutableException(orderId);
        }
        hallmarkingFee.update(updatedHallmarkingFee);
    }
}
