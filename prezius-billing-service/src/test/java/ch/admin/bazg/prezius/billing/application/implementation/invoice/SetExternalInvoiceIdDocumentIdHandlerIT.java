package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.adapter.out.jpa.InvoiceRepository;
import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.application.ports.out.message.SendNotificationPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrection;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.valueobjects.PositionCorrectionSnapshot;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class SetExternalInvoiceIdDocumentIdHandlerIT extends ITBase {

    private static final String EXTERNAL_INVOICE_ID = "externalInvoiceId";
    private static final String EXTERNAL_INVOICE_DOCUMENT_ID = "externalInvoiceDocumentId";

    private final SetExternalInvoiceDocumentIdHandler handlerUnderTest;
    private final InvoiceRepository invoiceRepository;

    @MockitoBean
    private SendNotificationPort sendNotificationPort;
    @MockitoBean
    private PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Test
    void whenInvoiceIsPresent_thenSetExternalInvoiceIdAndSentNotification() {
        final Invoice invoice = this.storageHelper.store(InvoiceGenerator.generate(i -> i.externalInvoiceId(EXTERNAL_INVOICE_ID)));
        final var charteraOutputUrl = "https://test-chartera-output.example.com/output/deeplink/documents?sourceId=%s".formatted(EXTERNAL_INVOICE_DOCUMENT_ID);

        handlerUnderTest.process(EXTERNAL_INVOICE_ID, EXTERNAL_INVOICE_DOCUMENT_ID);

        final Optional<Invoice> result = invoiceRepository.findById(invoice.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getExternalInvoiceDocumentId()).isEqualTo(EXTERNAL_INVOICE_DOCUMENT_ID);
        verify(sendNotificationPort).sendNewInvoiceAvailableNotification(any(), eq(charteraOutputUrl));
        final var invoiceArgumentCaptor = ArgumentCaptor.forClass(Invoice.class);
        verify(publishTransactionalEventsPort).publishInvoiceDocumentUploadedEvent(invoiceArgumentCaptor.capture(), eq(charteraOutputUrl));
    }

    @Test
    void whenInvoiceIsPresentButExternalInvoiceIsNull_thenSetExternalInvoiceIdAndSentNotificationWithDeeplinkNull() {
        final Invoice invoice = this.storageHelper.store(InvoiceGenerator.generate(i -> i.externalInvoiceId(EXTERNAL_INVOICE_ID)));

        handlerUnderTest.process(EXTERNAL_INVOICE_ID, null);

        final Optional<Invoice> result = invoiceRepository.findById(invoice.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getExternalInvoiceDocumentId()).isNull();
        verify(sendNotificationPort).sendNewInvoiceAvailableNotification(any(), eq(null));
        verify(publishTransactionalEventsPort).publishInvoiceDocumentUploadedEvent(any(), eq(null));
    }

    @Test
    void whenInvoiceIsPresentButExternalInvoiceIsEmpty_thenSetExternalInvoiceIdAndSentNotificationWithDeeplinkNull() {
        final Invoice invoice = this.storageHelper.store(InvoiceGenerator.generate(i -> i.externalInvoiceId(EXTERNAL_INVOICE_ID)));

        handlerUnderTest.process(EXTERNAL_INVOICE_ID, "");

        final Optional<Invoice> result = invoiceRepository.findById(invoice.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getExternalInvoiceDocumentId()).isEmpty();
        verify(sendNotificationPort).sendNewInvoiceAvailableNotification(any(), eq(null));
        verify(publishTransactionalEventsPort).publishInvoiceDocumentUploadedEvent(any(), eq(null));
    }

    @Test
    void whenPurchaseRegistrationInvoiceIsPresent_thenSendPurchaseRegistrationNotification() {
        final var applicationBusinessId = "PR_001";
        final var invoiceItem = InvoiceItemGenerator.generateForApplication(i -> i
                .billableBusinessId(applicationBusinessId)
                .billing(BillingGenerator.generateForApplication(b -> b
                        .registrationDetailType(LicenceType.PURCHASE_REGISTRATION)
                        .registrationFeeRubric(FeeRubric.PURCHASE_MELTING_GOODS))));
        final Invoice invoice = this.storageHelper.store(InvoiceGenerator.generate(i -> i
                .externalInvoiceId(EXTERNAL_INVOICE_ID)
                .invoiceItems(List.of(invoiceItem))));
        final var charteraOutputUrl = "https://test-chartera-output.example.com/output/deeplink/documents?sourceId=%s".formatted(EXTERNAL_INVOICE_DOCUMENT_ID);

        handlerUnderTest.process(EXTERNAL_INVOICE_ID, EXTERNAL_INVOICE_DOCUMENT_ID);

        final Optional<Invoice> result = invoiceRepository.findById(invoice.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getExternalInvoiceDocumentId()).isEqualTo(EXTERNAL_INVOICE_DOCUMENT_ID);
        verify(sendNotificationPort).sendPurchaseRegistrationInvoiceNotification(any(), eq(applicationBusinessId), eq(charteraOutputUrl));
        verify(sendNotificationPort, never()).sendNewInvoiceAvailableNotification(any(), any());
        verify(publishTransactionalEventsPort).publishInvoiceDocumentUploadedEvent(any(), eq(charteraOutputUrl));
    }

    @Test
    void givenCorrectionWithExternalInvoiceId_whenProcess_thenIgnoreWithoutNotificationOrPublishing() {
        final Invoice invoice = this.storageHelper.store(InvoiceGenerator.generate(i -> i.correction(correctionWithExternalInvoiceId())));

        handlerUnderTest.process(EXTERNAL_INVOICE_ID, EXTERNAL_INVOICE_DOCUMENT_ID);

        final Optional<Invoice> result = invoiceRepository.findById(invoice.getId());
        assertThat(result).isPresent();
        assertThat(result.get().getExternalInvoiceDocumentId()).isNull();
        verifyNoInteractions(sendNotificationPort, publishTransactionalEventsPort);
    }

    @Test
    void whenInvoiceIsNotPresent_thenThrowException() {
        assertThrows(InvoiceByExternalInvoiceIdNotFoundException.class, () -> handlerUnderTest.process(EXTERNAL_INVOICE_ID, EXTERNAL_INVOICE_DOCUMENT_ID));
    }

    private static InvoiceCorrection correctionWithExternalInvoiceId() {
        final InvoiceCorrection correction = InvoiceCorrection.createNew(ControlOffice.BASC, "0531811852",
                new PositionCorrectionSnapshot(List.of(new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.TEN, BigDecimal.ZERO))));
        correction.recordExternalInvoiceId(EXTERNAL_INVOICE_ID);
        return correction;
    }

}
