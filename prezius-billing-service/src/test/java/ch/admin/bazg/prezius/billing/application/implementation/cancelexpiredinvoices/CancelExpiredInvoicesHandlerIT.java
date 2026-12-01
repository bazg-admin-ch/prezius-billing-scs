package ch.admin.bazg.prezius.billing.application.implementation.cancelexpiredinvoices;

import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.BillableKind;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrection;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrectionStatus;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class CancelExpiredInvoicesHandlerIT extends ITBase {

    private final CancelExpiredInvoicesHandler handlerUnderTest;

    @MockitoBean
    private PublishTransactionalEventsPort publishTransactionalEventsPort;

    @BeforeEach
    void storeBusinessPartner() {
        storageHelper.store(businessPartnerGenerator.generate(bp -> bp.id("1000345")));
    }

    @Test
    void givenExpiredInvoice_whenProcess_thenCancelItAndPublishExpiredEventAndCorrectionCommandWithoutCreatedEvent() {
        final var invoiceItem = InvoiceItemGenerator.generateForApplication();
        final Invoice invoice = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .billableKind(BillableKind.APPLICATION)
                        .paymentDueOn(LocalDate.now().minusDays(1))
                        .paidAt(null)
                        .invoiceItems(List.of(invoiceItem))
                                         )
        );

        handlerUnderTest.process();

        final Invoice updatedInvoice = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(updatedInvoice.getStatus()).isEqualTo(InvoiceStatus.CANCELED);
        assertThat(updatedInvoice.getCanceledAt()).isNotNull();
        assertThat(updatedInvoice.getCorrectionSalesOrderId()).isNotNull();
        assertThat(updatedInvoice.getCancelReason()).isEqualTo("Payment due date has passed");

        final ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishTransactionalEventsPort, times(1)).publishInvoiceExpiredEvent(invoiceCaptor.capture());
        assertThat(invoiceCaptor.getValue().getId()).isEqualTo(invoice.getId());

        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
        verify(publishTransactionalEventsPort).publishCreateSalesOrderCommand(any(), any(), isNull(), eq(false), eq(true));
    }

    @Test
    void givenMultipleExpiredInvoices_whenProcess_thenCancelAllAndPublishExpiredEventsWithoutCreatedEvents() {
        final var invoiceItem1 = InvoiceItemGenerator.generateForApplication();
        final Invoice invoice1 = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .billableKind(BillableKind.APPLICATION)
                        .paymentDueOn(LocalDate.now().minusDays(1))
                        .paidAt(null)
                        .invoiceItems(List.of(invoiceItem1))
                )
        );

        final var invoiceItem2 = InvoiceItemGenerator.generateForApplication();
        final Invoice invoice2 = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .billableKind(BillableKind.APPLICATION)
                        .paymentDueOn(LocalDate.now().minusDays(10))
                        .paidAt(null)
                        .invoiceItems(List.of(invoiceItem2))
                )
        );

        handlerUnderTest.process();

        final Invoice updatedInvoice1 = invoiceRepository.findById(invoice1.getId()).orElseThrow();
        final Invoice updatedInvoice2 = invoiceRepository.findById(invoice2.getId()).orElseThrow();

        assertThat(updatedInvoice1.getStatus()).isEqualTo(InvoiceStatus.CANCELED);
        assertThat(updatedInvoice2.getStatus()).isEqualTo(InvoiceStatus.CANCELED);

        verify(publishTransactionalEventsPort, times(2)).publishInvoiceExpiredEvent(any(Invoice.class));
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }

    @Test
    void process_whenInvoiceIsPaid_thenDoNotCancelIt() {
        final var invoiceItem = InvoiceItemGenerator.generateForApplication();
        final Invoice invoice = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .billableKind(BillableKind.APPLICATION)
                        .paymentDueOn(LocalDate.now().minusDays(1))
                        .paidAt(LocalDateTime.now())
                        .invoiceItems(List.of(invoiceItem))
                )
        );

        handlerUnderTest.process();

        final Invoice updatedInvoice = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(updatedInvoice.getStatus()).isEqualTo(InvoiceStatus.SALES_ORDER_CREATED);
        assertThat(updatedInvoice.getCanceledAt()).isNull();

        verify(publishTransactionalEventsPort, never()).publishInvoiceExpiredEvent(any());
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }

    @Test
    void process_whenInvoiceNotYetExpired_thenDoNotCancelIt() {
        final var invoiceItem = InvoiceItemGenerator.generateForApplication();
        final Invoice invoice = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .billableKind(BillableKind.APPLICATION)
                        .paymentDueOn(LocalDate.now().plusDays(1))
                        .paidAt(null)
                        .invoiceItems(List.of(invoiceItem))
                )
        );

        handlerUnderTest.process();

        final Invoice updatedInvoice = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(updatedInvoice.getStatus()).isEqualTo(InvoiceStatus.SALES_ORDER_CREATED);
        assertThat(updatedInvoice.getCanceledAt()).isNull();

        verify(publishTransactionalEventsPort, never()).publishInvoiceExpiredEvent(any());
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }

    @Test
    void process_whenInvoiceAlreadyCanceled_thenDoNotProcessIt() {
        final var invoiceItem = InvoiceItemGenerator.generateForApplication();
        final Invoice invoice = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.CANCELED)
                        .billableKind(BillableKind.APPLICATION)
                        .paymentDueOn(LocalDate.now().minusDays(1))
                        .paidAt(null)
                        .canceledAt(LocalDateTime.now().minusDays(1))
                        .cancelReason("Already canceled")
                        .invoiceItems(List.of(invoiceItem))
                )
        );

        handlerUnderTest.process();

        final Invoice updatedInvoice = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(updatedInvoice.getStatus()).isEqualTo(InvoiceStatus.CANCELED);
        assertThat(updatedInvoice.getCancelReason()).isEqualTo("Already canceled");

        verify(publishTransactionalEventsPort, never()).publishInvoiceExpiredEvent(any());
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }

    @Test
    void process_whenExpiredInvoiceInRequestedStatus_thenDoNotSelectItAndDoNotPublishEvents() {
        final var invoiceItem = InvoiceItemGenerator.generateForApplication();
        final Invoice invoice = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.REQUESTED)
                        .billableKind(BillableKind.APPLICATION)
                        .paymentDueOn(LocalDate.now().minusDays(1))
                        .paidAt(null)
                        .invoiceItems(List.of(invoiceItem))
                )
        );

        handlerUnderTest.process();

        final Invoice updatedInvoice = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(updatedInvoice.getStatus()).isEqualTo(InvoiceStatus.REQUESTED);
        assertThat(updatedInvoice.getCanceledAt()).isNull();

        verify(publishTransactionalEventsPort, never()).publishInvoiceExpiredEvent(any());
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }

    @Test
    void process_whenExpiredInvoiceInRejectedStatus_thenCancelItWithoutCorrectionAndPublishExpiredEvent() {
        final Invoice invoice = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.REJECTED)
                        .sapSalesOrderId(null)
                        .billableKind(BillableKind.APPLICATION)
                        .paymentDueOn(LocalDate.now().minusDays(1))
                        .paidAt(null)
                        .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication()))
                )
        );

        handlerUnderTest.process();

        final Invoice updatedInvoice = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(updatedInvoice.getStatus()).isEqualTo(InvoiceStatus.CANCELED);
        assertThat(updatedInvoice.getCanceledAt()).isNotNull();
        assertThat(updatedInvoice.getCancelReason()).isEqualTo("Payment due date has passed");
        assertThat(updatedInvoice.getCorrection()).isNull();
        assertThat(updatedInvoice.getCorrectionSalesOrderId()).isNull();

        verify(publishTransactionalEventsPort).publishInvoiceExpiredEvent(any(Invoice.class));
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
        verify(publishTransactionalEventsPort, never()).publishCreateSalesOrderCommand(any(), any(), any(), anyBoolean(), anyBoolean());
    }

    @Test
    void process_whenRejectedInvoiceIsNotYetExpired_thenKeepItRejected() {
        final Invoice invoice = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.REJECTED)
                        .sapSalesOrderId(null)
                        .billableKind(BillableKind.APPLICATION)
                        .paymentDueOn(LocalDate.now().plusDays(1))
                        .paidAt(null)
                        .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication()))
                )
        );

        handlerUnderTest.process();

        assertThat(invoiceRepository.findById(invoice.getId()).orElseThrow().getStatus()).isEqualTo(InvoiceStatus.REJECTED);
        verify(publishTransactionalEventsPort, never()).publishInvoiceExpiredEvent(any());
    }

    @Test
    void process_whenBlockedAndValidExpiredInvoices_thenSkipBlockedAndCancelValid() {
        final var invoiceItem1 = InvoiceItemGenerator.generateForApplication();
        final Invoice blockedInvoice = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.REQUESTED)
                        .billableKind(BillableKind.APPLICATION)
                        .paymentDueOn(LocalDate.now().minusDays(1))
                        .paidAt(null)
                        .invoiceItems(List.of(invoiceItem1))
                )
        );

        final var invoiceItem2 = InvoiceItemGenerator.generateForApplication();
        final Invoice validInvoice = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .billableKind(BillableKind.APPLICATION)
                        .paymentDueOn(LocalDate.now().minusDays(1))
                        .paidAt(null)
                        .invoiceItems(List.of(invoiceItem2))
                )
        );

        handlerUnderTest.process();

        final Invoice updatedBlocked = invoiceRepository.findById(blockedInvoice.getId()).orElseThrow();
        final Invoice updatedValid = invoiceRepository.findById(validInvoice.getId()).orElseThrow();

        assertThat(updatedBlocked.getStatus()).isEqualTo(InvoiceStatus.REQUESTED);
        assertThat(updatedValid.getStatus()).isEqualTo(InvoiceStatus.CANCELED);

        verify(publishTransactionalEventsPort, times(1)).publishInvoiceExpiredEvent(any(Invoice.class));
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }

    @Test
    void givenExpiredInvoiceAwaitingSalesOrder_whenAcknowledgedBetweenRuns_thenCancelOnNextRun() {
        final Invoice invoice = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.REQUESTED)
                .billableKind(BillableKind.APPLICATION)
                .paymentDueOn(LocalDate.now().minusDays(1))
                .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication()))));

        handlerUnderTest.process();

        final Invoice pending = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(pending.getStatus()).isEqualTo(InvoiceStatus.REQUESTED);
        assertThat(pending.getCorrection()).isNull();
        verify(publishTransactionalEventsPort, never()).publishInvoiceExpiredEvent(any());
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());

        pending.recordSalesOrderCreated("SAP-ACKNOWLEDGED");
        invoiceRepository.saveAndFlush(pending);

        handlerUnderTest.process();

        final Invoice canceled = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(canceled.getStatus()).isEqualTo(InvoiceStatus.CANCELED);
        assertThat(canceled.getCorrection().getStatus()).isEqualTo(InvoiceCorrectionStatus.REQUESTED);
        assertThat(canceled.getCorrection().getReferencedSapSalesOrderId()).isEqualTo("SAP-ACKNOWLEDGED");
        verify(publishTransactionalEventsPort).publishInvoiceExpiredEvent(any(Invoice.class));
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }

    @ParameterizedTest
    @EnumSource(value = InvoiceCorrectionStatus.class, names = {"REQUESTED", "REJECTED"})
    void givenBlockedCorrectionAndValidExpiredInvoice_whenProcessing_thenSkipBlockedAndCancelValid(
            final InvoiceCorrectionStatus correctionStatus) {
        final Invoice blocked = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.APPLICATION)
                .paymentDueOn(LocalDate.now().minusDays(1))
                .correction(InvoiceCorrection.builder()
                        .salesOrderRequestId(UUID.randomUUID())
                        .businessId("260330-PMIC-00-222222")
                        .status(correctionStatus)
                        .build())
                .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication()))));
        final Invoice valid = storageHelper.store(InvoiceGenerator.generate(i -> i
                .status(InvoiceStatus.SALES_ORDER_CREATED)
                .billableKind(BillableKind.APPLICATION)
                .paymentDueOn(LocalDate.now().minusDays(1))
                .invoiceItems(List.of(InvoiceItemGenerator.generateForApplication()))));

        handlerUnderTest.process();

        final Invoice unchanged = invoiceRepository.findById(blocked.getId()).orElseThrow();
        assertThat(unchanged.getStatus()).isEqualTo(InvoiceStatus.SALES_ORDER_CREATED);
        assertThat(unchanged.getCorrection().getStatus()).isEqualTo(correctionStatus);
        assertThat(invoiceRepository.findById(valid.getId()).orElseThrow().getStatus()).isEqualTo(InvoiceStatus.CANCELED);
        verify(publishTransactionalEventsPort).publishInvoiceExpiredEvent(any(Invoice.class));
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }

    @Test
    void process_whenNoExpiredInvoices_thenNoEventsPublished() {
        handlerUnderTest.process();

        verify(publishTransactionalEventsPort, never()).publishInvoiceExpiredEvent(any());
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }

    @Test
    void process_whenPaymentDueDateIsExactlyToday_thenDoNotCancelIt() {
        final var invoiceItem = InvoiceItemGenerator.generateForApplication();
        final Invoice invoice = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .billableKind(BillableKind.APPLICATION)
                        .paymentDueOn(LocalDate.now())
                        .paidAt(null)
                        .invoiceItems(List.of(invoiceItem))
                )
        );

        handlerUnderTest.process();

        final Invoice updatedInvoice = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(updatedInvoice.getStatus()).isEqualTo(InvoiceStatus.SALES_ORDER_CREATED);
        assertThat(updatedInvoice.getCanceledAt()).isNull();

        verify(publishTransactionalEventsPort, never()).publishInvoiceExpiredEvent(any());
        verify(publishTransactionalEventsPort, never()).publishInvoiceCreatedEvent(any());
    }
}

