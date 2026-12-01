package ch.admin.bazg.prezius.billing.application.implementation.fees;

import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceItem;
import ch.admin.bazg.prezius.billing.domain.exception.AnalysisFeeNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.AnalysisOrderInStatusDoneNotMutableException;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.order.Tenant;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class UpdateAnalysisFeePackingHoursByIdHandlerIT extends ITBase {

    private final UpdateAnalysisFeePackingHoursByIdHandler handlerUnderTest;

    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final BigDecimal VALID_PACKING_FEE_HOURS = BigDecimal.TEN;
    private static final BigDecimal NON_DIVISIBLE_PACKING_FEE_HOURS = BigDecimal.valueOf(0.26);
    private static final BigDecimal TOO_SMALL_PACKING_FEE_HOURS = BigDecimal.valueOf(0.025);
    private static final AnalysisFee STORED_ANALYSIS_FEE = AnalysisFee
            .builder()
            .id(UUID.randomUUID())
            .packingFeeHours(BigDecimal.ONE)
            .orderId(ORDER_ID)
            .orderBusinessId("order-business-id")
            .controlOffice(ControlOffice.BASC)
            .build();

    private static final AuthorizationInfo CAN_ACCESS_ALL = AuthorizationInfo.createCanAccessAll();
    private static final AuthorizationInfo CAN_ONLY_ACCESS_NE = new AuthorizationInfo(false, List.of(), List.of(Tenant.NE));

    @BeforeEach
    void setUp() {
        this.analysisFeeRepository.save(STORED_ANALYSIS_FEE);
    }

    @Test
    void whenAnalysisFeePresentAndNewPackingFeeHoursValid_thenUpdateAnalysisFee() {

        assertDoesNotThrow(() -> this.handlerUnderTest.update(ORDER_ID, VALID_PACKING_FEE_HOURS, CAN_ACCESS_ALL));

        final Optional<AnalysisFee> updatedAnalysisFeeOptional = this.analysisFeeRepository.findByOrderIdWithFetchedPositions(ORDER_ID);

        assertThat(updatedAnalysisFeeOptional).isPresent();
        assertThat(updatedAnalysisFeeOptional.get().getPackingFeeHours()).isEqualByComparingTo(VALID_PACKING_FEE_HOURS);
    }

    @Test
    void whenAnalysisFeeNotPresent_thenThrowAnalysisFeeNotFoundException() {
        final var orderId = UUID.randomUUID();

        assertThrows(AnalysisFeeNotFoundException.class, () -> this.handlerUnderTest.update(orderId, VALID_PACKING_FEE_HOURS, CAN_ACCESS_ALL));
    }

    @Test
    void whenNewPackingFeeHoursNotDivisibleThroughUnit_thenThrowConstraintViolationException() {

        assertThrows(ConstraintViolationException.class, () -> this.handlerUnderTest.update(ORDER_ID, NON_DIVISIBLE_PACKING_FEE_HOURS, CAN_ACCESS_ALL));
    }

    @Test
    void whenNewPackingFeeHoursBetweenZeroAndTheUnit_thenThrowConstraintViolationException() {

        assertThrows(ConstraintViolationException.class, () -> this.handlerUnderTest.update(ORDER_ID, TOO_SMALL_PACKING_FEE_HOURS, CAN_ACCESS_ALL));
    }

    @Test
    void whenNewPackingFeeHoursEqualsZero_thenUpdateAnalysisFee() {

        assertDoesNotThrow(() -> this.handlerUnderTest.update(ORDER_ID, BigDecimal.ZERO, CAN_ACCESS_ALL));

        final Optional<AnalysisFee> updatedAnalysisFeeOptional = this.analysisFeeRepository.findByOrderIdWithFetchedPositions(ORDER_ID);

        assertThat(updatedAnalysisFeeOptional).isPresent();
        assertThat(updatedAnalysisFeeOptional.get().getPackingFeeHours()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void whenTenantNEButOfficeIsNot_thenThrowAccessDeniedException() {

        assertThrows(AccessDeniedException.class, () -> this.handlerUnderTest.update(ORDER_ID, BigDecimal.ZERO, CAN_ONLY_ACCESS_NE));
    }

    @Test
    void whenTenantNEAndOfficeIsToo_thenUpdateAnalysisFee() {
        final AnalysisFee analysisFeeNE = AnalysisFee.builder()
                .id(UUID.randomUUID())
                .packingFeeHours(BigDecimal.TEN)
                .controlOffice(ControlOffice.CDFC)
                .orderId(UUID.randomUUID())
                .orderBusinessId("order-business-id")
                .build();

        this.storageHelper.store(analysisFeeNE);

        assertDoesNotThrow(() -> this.handlerUnderTest.update(analysisFeeNE.getOrderId(), BigDecimal.ZERO, CAN_ONLY_ACCESS_NE));

        final Optional<AnalysisFee> updatedAnalysisFeeOptional = this.analysisFeeRepository.findById(analysisFeeNE.getId());

        assertThat(updatedAnalysisFeeOptional).isPresent();
        assertThat(updatedAnalysisFeeOptional.get().getPackingFeeHours()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void whenAnalysisOrderHasInvoiceItemAndHenceIsInStatusDONE_thenThrowAnalysisOrderInStatusDoneNotMutableException() {
        final InvoiceItem invoiceItem = InvoiceItemGenerator.generateForAnalysis(invoiceItemBuilder -> invoiceItemBuilder.billableId(ORDER_ID));

        this.storageHelper.store(invoiceItem);

        assertThrows(AnalysisOrderInStatusDoneNotMutableException.class, () -> this.handlerUnderTest.update(ORDER_ID, BigDecimal.ZERO, CAN_ACCESS_ALL));
    }
}
