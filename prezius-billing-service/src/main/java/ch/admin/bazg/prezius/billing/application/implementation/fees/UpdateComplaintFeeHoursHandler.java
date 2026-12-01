package ch.admin.bazg.prezius.billing.application.implementation.fees;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.UpdateComplaintFeeHoursUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetComplaintsPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetHallmarkingFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoiceItemPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreHallmarkingFeePort;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.exception.HallmarkingFeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.HallmarkingOrderInStatusDoneNotMutableException;
import ch.admin.bazg.prezius.billing.domain.valueobjects.Complaint;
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
class UpdateComplaintFeeHoursHandler implements UpdateComplaintFeeHoursUseCase {

    private final GetComplaintsPort getComplaintsPort;
    private final GetHallmarkingFeePort getHallmarkingFeePort;
    private final GetInvoiceItemPort getInvoiceItemPort;
    private final StoreHallmarkingFeePort storeHallmarkingFeePort;

    @Override
    public void process(final UUID orderId) {

        final HallmarkingFee storedHallmarkingFee = getHallmarkingFeePort.getByOrderId(orderId)
                                                                         .orElseThrow(() -> new HallmarkingFeeNotFoundException("orderId", orderId.toString()));
        this.validateInvoiceItemWasNotYetCreated(storedHallmarkingFee);

        final BigDecimal complaintFeeHours = getComplaintsPort.getAllByOrderId(orderId)
                                                              .values()
                                                              .stream()
                                                              .map(Complaint::complaintControlFeeHours)
                                                              .reduce(BigDecimal.ZERO, BigDecimal::add);
        storedHallmarkingFee.updateComplaintFeeHours(complaintFeeHours);
        storeHallmarkingFeePort.store(storedHallmarkingFee);

        log.info("Updated complaint fees of order {}", orderId);
    }

    private void validateInvoiceItemWasNotYetCreated(final HallmarkingFee hallmarkingFee) {
        getInvoiceItemPort.getByBillableIdAndKind(hallmarkingFee.getOrderId(), BillableKind.ORDER)
                          .ifPresent(invoiceItem -> {
                              throw new HallmarkingOrderInStatusDoneNotMutableException(hallmarkingFee.getOrderId());
                          });
    }
}
