package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.service.PublishSalesOrderCommandService;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrection;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrectionStatus;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectCanceledInvoiceException;
import ch.admin.bazg.prezius.billing.domain.exception.CannotCorrectPendingSalesOrderException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceByIdNotFoundException;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceItemByBillableIdNotFoundException;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class CancelSingleInvoiceHandlerIT extends ITBase {

    private final CancelSingleInvoiceHandler handlerUnderTest;

    @MockitoBean
    private PublishSalesOrderCommandService publishSalesOrderCommandService;

    @ParameterizedTest
    @ValueSource(strings = {"SALES_ORDER_CREATED", "PAID"})
    void whenInvoiceExistsByBillableId_thenSetStatusToCanceledAndPublishCorrectionCommand(final InvoiceStatus invoiceStatus) {
        final var invoiceItem = InvoiceItemGenerator.generateForApplication();
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(invoiceStatus)
                .billableKind(BillableKind.APPLICATION)
                .invoiceItems(List.of(invoiceItem))));

        handlerUnderTest.processByBillableId(invoiceItem.getBillableId(), storedInvoice.getBillableKind(), "myReason");

        final var foundInvoice = invoiceRepository.findById(storedInvoice.getId()).orElseThrow();
        assertThat(foundInvoice.getStatus()).isEqualTo(InvoiceStatus.CANCELED);
        assertThat(foundInvoice.getCorrectionSalesOrderId()).isNotNull();
        assertThat(foundInvoice.getCanceledAt()).isNotNull();
        assertThat(foundInvoice.getCancelReason()).isEqualTo("myReason");
        final var argumentCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishSalesOrderCommandService).publishCorrection(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().getId()).isEqualTo(foundInvoice.getId());
    }

    @Test
    void whenInvoiceDoesNotExistsByBillableId_thenThrowNotFoundException() {
        final var invoiceItem = InvoiceItemGenerator.generateForApplication();
        storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.REQUESTED)
                .invoiceItems(List.of(invoiceItem))));
        final var billableId = invoiceItem.getBillableId();

        assertThrows(InvoiceItemByBillableIdNotFoundException.class, () -> handlerUnderTest.processByBillableId(billableId, BillableKind.ORDER, "reason"));

        verify(publishSalesOrderCommandService, never()).publishCorrection(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"SALES_ORDER_CREATED", "PAID"})
    void whenInvoiceExistsByInvoiceId_thenSetStatusToCanceledAndPublishCorrectionCommand(final InvoiceStatus invoiceStatus) {
        final var invoiceItem = InvoiceItemGenerator.generateForApplication();
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(invoiceStatus)
                .billableKind(BillableKind.APPLICATION)
                .invoiceItems(List.of(invoiceItem))));

        handlerUnderTest.processByInvoiceId(storedInvoice.getId(), "myReason");

        final var foundInvoice = invoiceRepository.findById(storedInvoice.getId()).orElseThrow();
        assertThat(foundInvoice.getStatus()).isEqualTo(InvoiceStatus.CANCELED);
        assertThat(foundInvoice.getCorrectionSalesOrderId()).isNotNull();
        assertThat(foundInvoice.getCorrection().getStatus()).isEqualTo(InvoiceCorrectionStatus.REQUESTED);
        assertThat(foundInvoice.getCorrection().getReferencedSapSalesOrderId()).isEqualTo(storedInvoice.getSapSalesOrderId());
        assertThat(foundInvoice.getCorrection().getBusinessId()).matches("\\d{6}-PMIC-\\d{2}-\\d{6}");
        assertThat(foundInvoice.getCorrection().getPositionCorrectionSnapshot()).isNotNull();
        assertThat(foundInvoice.getCanceledAt()).isNotNull();
        assertThat(foundInvoice.getCancelReason()).isEqualTo("myReason");
        final var argumentCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishSalesOrderCommandService).publishCorrection(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().getId()).isEqualTo(foundInvoice.getId());
    }

    @Test
    void whenRejectedInvoiceExistsByInvoiceId_thenSetStatusToCanceledWithoutPublishingCorrectionCommand() {
        final var invoiceItem = InvoiceItemGenerator.generateForApplication();
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.REJECTED)
                .sapSalesOrderId(null)
                .billableKind(BillableKind.APPLICATION)
                .invoiceItems(List.of(invoiceItem))));

        handlerUnderTest.processByInvoiceId(storedInvoice.getId(), "myReason");

        final var foundInvoice = invoiceRepository.findById(storedInvoice.getId()).orElseThrow();
        assertThat(foundInvoice.getStatus()).isEqualTo(InvoiceStatus.CANCELED);
        assertThat(foundInvoice.getCanceledAt()).isNotNull();
        assertThat(foundInvoice.getCancelReason()).isEqualTo("myReason");
        assertThat(foundInvoice.getCorrection()).isNull();
        assertThat(foundInvoice.getCorrectionSalesOrderId()).isNull();
        verify(publishSalesOrderCommandService, never()).publishCorrection(any());
    }

    @Test
    void whenInvoiceNotFoundByInvoiceId_thenThrowNotFoundException() {
        final var nonExistingInvoiceId = UUID.randomUUID();

        assertThrows(InvoiceByIdNotFoundException.class, () -> handlerUnderTest.processByInvoiceId(nonExistingInvoiceId, "reason"));

        verify(publishSalesOrderCommandService, never()).publishCorrection(any());
    }

    @ParameterizedTest
    @CsvSource(value = {
            "NULL, APPLICATION, reason",
            "a1b2c3d4-e5f6-7890-abcd-ef1234567890, NULL, reason",
    }, nullValues = {"NULL"})
    void whenProcessByBillableIdInputIsInvalid_thenThrowConstraintViolationException(
            final UUID billableId, final BillableKind billableKind, final String cancelReason) {
        assertThrows(ConstraintViolationException.class,
                () -> handlerUnderTest.processByBillableId(billableId, billableKind, cancelReason));
    }

    @Test
    void whenProcessByInvoiceIdWithNullInvoiceId_thenThrowConstraintViolationException() {
        assertThrows(ConstraintViolationException.class,
                () -> handlerUnderTest.processByInvoiceId(null, "reason"));
    }

   @Test
   void whenInvoiceWithStatusCanceledAndLookupByInvoiceId_thenThrowStatusTransitionException() {
        final var invoiceItem = InvoiceItemGenerator.generateForApplication();
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.CANCELED)
                .billableKind(BillableKind.APPLICATION)
                .invoiceItems(List.of(invoiceItem))));
        final var storedInvoiceId = storedInvoice.getId();

        assertThrows(CannotCorrectCanceledInvoiceException.class, () -> handlerUnderTest.processByInvoiceId(storedInvoiceId, "reason"));

        verify(publishSalesOrderCommandService, never()).publishCorrection(any());
    }

    @Test
    void whenInvoiceWithStatusRequestedAndLookupByInvoiceId_thenThrowCannotCorrectPendingSalesOrderException() {
        final var invoiceItem = InvoiceItemGenerator.generateForApplication();
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.REQUESTED)
                .billableKind(BillableKind.APPLICATION)
                .invoiceItems(List.of(invoiceItem))));
        final var storedInvoiceId = storedInvoice.getId();

        assertThrows(CannotCorrectPendingSalesOrderException.class, () -> handlerUnderTest.processByInvoiceId(storedInvoiceId, "reason"));

        verify(publishSalesOrderCommandService, never()).publishCorrection(any());
    }

    @ParameterizedTest
    @EnumSource(value = InvoiceCorrectionStatus.class, names = {"REQUESTED", "REJECTED"})
    void whenInvoiceWithPendingCorrectionAndLookupByInvoiceId_thenThrowCannotCorrectPendingSalesOrderException(final InvoiceCorrectionStatus correctionStatus) {
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.APPLICATION)
                .correction(InvoiceCorrection.builder()
                        .status(correctionStatus)
                        .businessId("260330-PMIC-00-111111")
                        .salesOrderRequestId(UUID.randomUUID())
                        .build())
                .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication()))));
        final var storedInvoiceId = storedInvoice.getId();

        assertThrows(CannotCorrectPendingSalesOrderException.class, () -> handlerUnderTest.processByInvoiceId(storedInvoiceId, "reason"));

        verify(publishSalesOrderCommandService, never()).publishCorrection(any());
    }
}
