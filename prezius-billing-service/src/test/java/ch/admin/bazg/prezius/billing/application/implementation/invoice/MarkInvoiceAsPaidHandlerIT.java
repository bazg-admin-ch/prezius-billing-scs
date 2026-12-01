package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrection;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import ch.admin.bazg.prezius.billing.domain.exception.InvoiceStatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.billing.domain.valueobjects.PositionCorrectionSnapshot;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class MarkInvoiceAsPaidHandlerIT extends ITBase {

    private final MarkInvoiceAsPaidHandler handlerUnderTest;

    @MockitoBean
    private PublishTransactionalEventsPort publishTransactionalEventsPort;

    @ParameterizedTest
    @ValueSource(strings = {"SALES_ORDER_CREATED"})
    void whenInvoiceExists_andStatusAllowsTransitionToPaid_thenSetStatusToPaidAndPublishEvent(final InvoiceStatus invoiceStatus) {
        final var inputPaidAt = LocalDateTime.of(2026, 2, 19, 14, 30);
        final String inputExternalInvoiceId = "PAJ-2024-001";
        final var invoiceItem = InvoiceItemGenerator.generateForApplication();
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(invoiceStatus)
                .externalInvoiceId(inputExternalInvoiceId)
                .paymentTracking(Invoice.PaymentTracking.UNKNOWN)
                .invoiceItems(List.of(invoiceItem))));

        // Act
        handlerUnderTest.process(inputExternalInvoiceId, inputPaidAt);

        // Assert
        final var foundInvoice = invoiceRepository.findById(storedInvoice.getId()).orElseThrow();
        assertThat(foundInvoice.getStatus()).isEqualTo(InvoiceStatus.PAID);
        assertThat(foundInvoice.getPaidAt()).isEqualTo(inputPaidAt);
        assertThat(foundInvoice.getPaymentTracking()).isEqualTo(Invoice.PaymentTracking.KNOWN);

        final var argumentCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishTransactionalEventsPort).publishInvoicePaidEvent(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().getId()).isEqualTo(foundInvoice.getId());
    }

    @Test
    void whenInvoiceDoesNotExist_thenThrowNotFoundException() {
        final String externalInvoiceId = "NONEXISTENT-2024-001";
        final var paidAt = LocalDateTime.of(2026, 2, 19, 14, 30);

        assertThrows(InvoiceByExternalInvoiceIdNotFoundException.class,
                () -> handlerUnderTest.process(externalInvoiceId, paidAt));
    }

    @Test
    void givenCorrectionWithExternalInvoiceId_whenProcess_thenIgnorePaymentAndKeepStatus() {
        final String externalInvoiceId = "PAJ-2024-CORRECTION";
        final var paidAt = LocalDateTime.of(2026, 2, 19, 14, 30);
        final var storedInvoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .correction(correctionWithExternalInvoiceId(externalInvoiceId))
                .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication()))));

        handlerUnderTest.process(externalInvoiceId, paidAt);

        final var foundInvoice = invoiceRepository.findById(storedInvoice.getId()).orElseThrow();
        assertThat(foundInvoice.getStatus()).isEqualTo(InvoiceStatus.SALES_ORDER_CREATED);
        assertThat(foundInvoice.getPaidAt()).isNull();
        verify(publishTransactionalEventsPort, never()).publishInvoicePaidEvent(any());
    }

    private static InvoiceCorrection correctionWithExternalInvoiceId(final String externalInvoiceId) {
        final InvoiceCorrection correction = InvoiceCorrection.createNew(ControlOffice.BASC, "0531811852",
                new PositionCorrectionSnapshot(List.of(new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.TEN, BigDecimal.ZERO))));
        correction.recordExternalInvoiceId(externalInvoiceId);
        return correction;
    }

    @Test
    void whenInvoiceStatusIsPaid_thenThrowInvoiceStatusTransitionNotAllowedException() {
        // Arrange
        final var invoiceItem = InvoiceItemGenerator.generateForApplication();
        final String externalInvoiceId = "PAJ-2024-002";
        final var paidAt = LocalDateTime.of(2026, 2, 19, 14, 30);
        storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.PAID)
                .externalInvoiceId(externalInvoiceId)
                .invoiceItems(List.of(invoiceItem))));

        // Act & Assert
        assertThrows(InvoiceStatusTransitionNotAllowedException.class,
                () -> handlerUnderTest.process(externalInvoiceId, paidAt));
    }

    @Test
    void whenMultipleInvoicesExist_thenProcessOnlyTheOneWithMatchingExternalInvoiceId() {
        // Arrange
        final var invoiceItem1 = InvoiceItemGenerator.generateForApplication();
        final var invoiceItem2 = InvoiceItemGenerator.generateForApplication();
        final String externalInvoiceId1 = "PAJ-2024-003";
        final String externalInvoiceId2 = "PAJ-2024-004";
        final var paidAt = LocalDateTime.of(2026, 2, 19, 14, 30);

        final var storedInvoice1 = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .externalInvoiceId(externalInvoiceId1)
                .invoiceItems(List.of(invoiceItem1))));

        final var storedInvoice2 = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .externalInvoiceId(externalInvoiceId2)
                .invoiceItems(List.of(invoiceItem2))));

        // Act
        handlerUnderTest.process(externalInvoiceId1, paidAt);

        // Assert
        final var foundInvoice1 = invoiceRepository.findById(storedInvoice1.getId()).orElseThrow();
        final var foundInvoice2 = invoiceRepository.findById(storedInvoice2.getId()).orElseThrow();

        assertThat(foundInvoice1.getStatus()).isEqualTo(InvoiceStatus.PAID);
        assertThat(foundInvoice1.getPaidAt()).isNotNull();
        assertThat(foundInvoice2.getStatus()).isEqualTo(InvoiceStatus.SALES_ORDER_CREATED);
        assertThat(foundInvoice2.getPaidAt()).isNull();
    }

    @ParameterizedTest
    @CsvSource(value = {
            "NULL, 2026-02-19T14:30",
            "'', 2026-02-19T14:30",
            "PAJ-2024-001, NULL",
    }, nullValues = {"NULL"})
    void whenInputIsNotValid_thenThrowValidationException(final String externalInvoiceId, final LocalDateTime paidAt) {

         assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.process(externalInvoiceId, paidAt));
    }
}

