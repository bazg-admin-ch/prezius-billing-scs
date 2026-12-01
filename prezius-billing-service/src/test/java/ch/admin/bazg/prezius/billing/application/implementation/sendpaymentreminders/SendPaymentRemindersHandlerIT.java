package ch.admin.bazg.prezius.billing.application.implementation.sendpaymentreminders;

import ch.admin.bazg.prezius.billing.application.ports.out.external.GetDocumentDeeplinkPort;
import ch.admin.bazg.prezius.billing.application.ports.out.message.SendNotificationPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class SendPaymentRemindersHandlerIT extends ITBase {

    private final SendPaymentRemindersHandler useCaseUnderTest;

    @MockitoBean
    private SendNotificationPort sendNotificationPort;

    @MockitoBean
    private GetDocumentDeeplinkPort getDocumentDeeplinkPort;

    private static final String DOCUMENT_LINK = "https://chartera.example.com/document/12345";
    private static final String EXTERNAL_DOC_ID = "EXT-DOC-123";

    @Test
    void processAll_whenOverdueInvoiceExists_thenSendReminderAndUpdateInvoice() {
        // Arrange
        when(getDocumentDeeplinkPort.getInvoiceDocumentLink(any())).thenReturn(DOCUMENT_LINK);

        final Invoice invoice = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(LocalDate.now().minusDays(5))
                        .externalInvoiceDocumentId(EXTERNAL_DOC_ID)
                        .paidAt(null)
                        .paymentReminderSentAt(null)
                        .sendPaymentReminder(true)
                                         )
        );

        // Act
        useCaseUnderTest.process();

        // Assert - Notification was sent
        final ArgumentCaptor<Invoice> invoiceCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(sendNotificationPort, times(1))
                .sendPaymentReminderNotification(invoiceCaptor.capture(), eq(DOCUMENT_LINK));

        final Invoice capturedInvoice = invoiceCaptor.getValue();
        assertThat(capturedInvoice.getId()).isEqualTo(invoice.getId());

        // Assert - Invoice was updated in database
        final Invoice updatedInvoice = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(updatedInvoice.getPaymentReminderSentAt()).isNotNull();
    }

    @Test
    void processAll_whenMultipleOverdueInvoices_thenSendRemindersForAll() {
        // Arrange
        when(getDocumentDeeplinkPort.getInvoiceDocumentLink(any())).thenReturn(DOCUMENT_LINK);

        final Invoice invoice1 = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(LocalDate.now().minusDays(5))
                        .externalInvoiceDocumentId(EXTERNAL_DOC_ID)
                        .paidAt(null)
                        .paymentReminderSentAt(null)
                        .sendPaymentReminder(true)
                )
        );

        final Invoice invoice2 = storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(LocalDate.now().minusDays(10))
                        .externalInvoiceDocumentId(EXTERNAL_DOC_ID)
                        .paidAt(null)
                        .paymentReminderSentAt(null)
                        .sendPaymentReminder(true)
                )
        );

        // Act
        useCaseUnderTest.process();

        // Assert
        verify(sendNotificationPort, times(2)).sendPaymentReminderNotification(any(Invoice.class), eq(DOCUMENT_LINK));

        final Invoice updatedInvoice1 = invoiceRepository.findById(invoice1.getId()).orElseThrow();
        final Invoice updatedInvoice2 = invoiceRepository.findById(invoice2.getId()).orElseThrow();

        assertThat(updatedInvoice1.getPaymentReminderSentAt()).isNotNull();
        assertThat(updatedInvoice2.getPaymentReminderSentAt()).isNotNull();
    }

    @Test
    void processAll_whenInvoiceAlreadyHasReminderSent_thenDoNotSendAgain() {
        // Arrange
        when(getDocumentDeeplinkPort.getInvoiceDocumentLink(any())).thenReturn(DOCUMENT_LINK);

        storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(LocalDate.now().minusDays(5))
                        .externalInvoiceDocumentId(EXTERNAL_DOC_ID)
                        .paidAt(null)
                        .paymentReminderSentAt(LocalDateTime.now().minusDays(2))
                )
        );

        // Act
        useCaseUnderTest.process();

        // Assert
        verify(sendNotificationPort, never()).sendPaymentReminderNotification(any(), any());
    }

    @Test
    void processAll_whenInvoiceHasDisabledReminder_thenDoNotSendReminder() {
        storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(LocalDate.now().minusDays(5))
                        .externalInvoiceDocumentId(EXTERNAL_DOC_ID)
                        .paidAt(null)
                        .paymentReminderSentAt(null)
                        .sendPaymentReminder(false)
                )
        );

        useCaseUnderTest.process();

        verify(sendNotificationPort, never()).sendPaymentReminderNotification(any(), any());
    }

    @Test
    void processAll_whenInvoiceIsPaid_thenDoNotSendReminder() {
        // Arrange
        storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(LocalDate.now().minusDays(5))
                        .externalInvoiceDocumentId(EXTERNAL_DOC_ID)
                        .paidAt(LocalDateTime.now())
                        .paymentReminderSentAt(null)
                )
        );

        // Act
        useCaseUnderTest.process();

        // Assert
        verify(sendNotificationPort, never()).sendPaymentReminderNotification(any(), any());
    }

    @Test
    void processAll_whenInvoiceNotYetDueWithLeadTime_thenDoNotSendReminder() {
        // Arrange - Invoice due in 40 days, but lead time is 30 days, so reminder should not be sent yet
        storageHelper.store(
                InvoiceGenerator.generate(i -> i
                        .status(InvoiceStatus.SALES_ORDER_CREATED)
                        .paymentDueOn(LocalDate.now().plusDays(40))
                        .externalInvoiceDocumentId(EXTERNAL_DOC_ID)
                        .paidAt(null)
                        .paymentReminderSentAt(null)
                )
        );

        // Act
        useCaseUnderTest.process();

        // Assert
        verify(sendNotificationPort, never()).sendPaymentReminderNotification(any(), any());
    }

    @Test
    void processAll_whenNoOverdueInvoices_thenNoNotificationsSent() {
        useCaseUnderTest.process();

        verify(sendNotificationPort, never()).sendPaymentReminderNotification(any(), any());
    }
}
