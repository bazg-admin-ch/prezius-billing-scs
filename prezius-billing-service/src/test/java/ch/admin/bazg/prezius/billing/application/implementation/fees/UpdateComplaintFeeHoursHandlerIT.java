package ch.admin.bazg.prezius.billing.application.implementation.fees;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetComplaintsPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.exception.HallmarkingFeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.HallmarkingOrderInStatusDoneNotMutableException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class UpdateComplaintFeeHoursHandlerIT extends ITBase {

    private final UpdateComplaintFeeHoursHandler handlerUnderTest;

    @MockitoBean
    private final GetComplaintsPort getComplaintsPort;

    @Test
    void whenHallmarkingFeePresentAndComplaintsAreReturned_thenUpdateComplaintHourFee() {
        final var orderId = UUID.randomUUID();
        final var complaint1 = complaintGenerator.generate(c -> c.complaintControlFeeHours(BigDecimal.valueOf(15.60)));
        final var complaint2 = complaintGenerator.generate(c -> c.complaintControlFeeHours(BigDecimal.valueOf(30.09)));
        when(getComplaintsPort.getAllByOrderId(orderId)).thenReturn(Map.of(UUID.randomUUID(), complaint1, UUID.randomUUID(), complaint2));
        storageHelper.store(feeGenerator.generateForHallmarking(f -> f.orderId(orderId).complaintFeeHours(BigDecimal.ZERO)));

        this.handlerUnderTest.process(orderId);

        final var foundHallmarkingFee = hallmarkingFeeRepository.findByOrderId(orderId).orElseThrow();
        assertThat(foundHallmarkingFee.getComplaintFeeHours()).isEqualByComparingTo(BigDecimal.valueOf(45.69));
    }

    @Test
    void whenHallmarkingFeePresentWithNonNegativeComplaintFeeHoursAndZeroComplaintsAreReturned_thenUpdateComplaintHourFeeToZero() {
        final var orderId = UUID.randomUUID();
        when(getComplaintsPort.getAllByOrderId(orderId)).thenReturn(Map.of());
        storageHelper.store(feeGenerator.generateForHallmarking(f -> f.orderId(orderId).complaintFeeHours(BigDecimal.valueOf(50))));

        this.handlerUnderTest.process(orderId);

        final var foundHallmarkingFee = hallmarkingFeeRepository.findByOrderId(orderId).orElseThrow();
        assertThat(foundHallmarkingFee.getComplaintFeeHours()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void whenHallmarkingFeeNotPresent_thenThrowAnalysisFeeNotFoundException() {
        final var orderId = UUID.randomUUID();

        assertThrows(HallmarkingFeeNotFoundException.class, () -> this.handlerUnderTest.process(orderId));
    }

    @Test
    void whenAnalysisOrderHasInvoiceItemAndHenceIsInStatusDONE_thenThrowAnalysisOrderInStatusDoneNotMutableException() {
        final var orderId = UUID.randomUUID();
        storageHelper.store(feeGenerator.generateForHallmarking(f -> f.orderId(orderId)));
        this.storageHelper.store(InvoiceItemGenerator.generateForHallmarking(invoiceItemBuilder -> invoiceItemBuilder.billableId(orderId)));

        assertThrows(HallmarkingOrderInStatusDoneNotMutableException.class, () -> this.handlerUnderTest.process(orderId));
    }

}