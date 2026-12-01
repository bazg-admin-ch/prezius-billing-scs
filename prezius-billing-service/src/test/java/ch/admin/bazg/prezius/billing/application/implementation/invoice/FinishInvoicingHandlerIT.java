package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrection;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrectionStatus;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;

import static ch.admin.bazg.prezius.billing.domain.InvoiceStatus.CANCELED;
import static ch.admin.bazg.prezius.billing.domain.InvoiceStatus.SALES_ORDER_CREATED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class FinishInvoicingHandlerIT extends ITBase {

    @MockitoBean
    private PublishTransactionalEventsPort publishTransactionalEventsPort;

    private final FinishInvoicingHandler handlerUnderTest;

    @Test
    void processInvoiceUploaded_whenInvoiceContainsOneItemAndFileIdIsSet_thenSetExternalInvoiceDocumentIdAndSendOneEvent() {
        final var sourceId = "fileId";
        final var item1 = InvoiceItemGenerator.generateForHallmarking();
        final var invoiceWithThreeItems = storageHelper.store(InvoiceGenerator.generate(inv ->
                                                                                                inv
                                                                                                        .invoiceItems(List.of(item1))
                                                                                                        .office(ControlOffice.CDFC)
                                                                                       ));

        handlerUnderTest.processInvoiceUploaded(invoiceWithThreeItems.getId(), sourceId);

        final var foundInvoice = invoiceRepository.findById(invoiceWithThreeItems.getId()).orElseThrow();
        assertThat(foundInvoice.getExternalInvoiceDocumentId()).isEqualTo(sourceId);
        assertThat(foundInvoice.getSalesDocumentId()).isNull();
        assertThat(foundInvoice.getStatus()).isEqualTo(SALES_ORDER_CREATED);
        verify(publishTransactionalEventsPort).publishInvoicingFinishedEvent(any());
    }

    @Test
    void processInvoiceUploaded_whenNoInvoiceFound_thenThrowException() {
        final UUID fakeId = UUID.randomUUID();
        assertThatThrownBy(() -> handlerUnderTest.processInvoiceUploaded(fakeId, "id"))
                .isInstanceOf(InvoiceByInvoiceIdNotFoundException.class)
                .hasMessageContaining(fakeId.toString());

        verify(publishTransactionalEventsPort, never()).publishInvoicingFinishedEvent(any());
    }

    @Test
    void processInvoiceUploaded_whenInvoiceIdInputIsNull_thenThrowException() {
        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.processInvoiceUploaded(null, "id"));
    }

    @Test
    void processInvoiceUploaded_whenFileIdInputIsNull_thenThrowException() {
        final var invoice = storageHelper.store(InvoiceGenerator.generate());
        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.processInvoiceUploaded(invoice.getId(), null));
    }


    @Test
    void processSalesOrderCreated_whenSalesDocumentIdIsNotEmpty_thenSaveInInvoice() {
        final var item = InvoiceItemGenerator.generateForHallmarking();
        final var invoice = storageHelper.store(InvoiceGenerator.generate(inv -> inv
                .sapSalesOrderId(null)
                .invoiceItems(List.of(item))));
        final var salesDocumentId = "salesDocId";

        handlerUnderTest.processSalesOrderCreated(invoice.getId(), salesDocumentId);

        final var foundInvoice = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(foundInvoice.getSalesDocumentId()).isEqualTo(salesDocumentId);
        assertThat(foundInvoice.getStatus()).isEqualTo(SALES_ORDER_CREATED);
        verify(publishTransactionalEventsPort).publishInvoicingFinishedEvent(item.getBillableBusinessId());
    }

    @Test
    void processSalesOrderCreated_whenInvoiceContainsThreeItemsAndTenantNE_thenSendThreeEvents() {
        final var salesDocumentId = "salesId";
        final var item1 = InvoiceItemGenerator.generateForHallmarking();
        final var item2 = InvoiceItemGenerator.generateForHallmarking();
        final var item3 = InvoiceItemGenerator.generateForHallmarking();
        final var invoiceWithThreeItems = storageHelper.store(InvoiceGenerator.generate(inv ->
                                                                                                inv
                                                                                                        .invoiceItems(List.of(item1, item2, item3))
                                                                                                        .office(ControlOffice.CDFC)
                                                                                       ));

        handlerUnderTest.processSalesOrderCreated(invoiceWithThreeItems.getId(), salesDocumentId);

        final var foundInvoice = invoiceRepository.findById(invoiceWithThreeItems.getId()).orElseThrow();
        assertThat(foundInvoice.getExternalInvoiceDocumentId()).isNull();
        assertThat(foundInvoice.getSalesDocumentId()).isEqualTo(salesDocumentId);
        assertThat(foundInvoice.getStatus()).isEqualTo(SALES_ORDER_CREATED);
        verify(publishTransactionalEventsPort, times(3)).publishInvoicingFinishedEvent(any());
        verify(publishTransactionalEventsPort).publishInvoicingFinishedEvent(item1.getBillableBusinessId());
        verify(publishTransactionalEventsPort).publishInvoicingFinishedEvent(item2.getBillableBusinessId());
        verify(publishTransactionalEventsPort).publishInvoicingFinishedEvent(item3.getBillableBusinessId());
    }

    @Test
    void processSalesOrderCreated_whenSalesOrderIdEqualsCorrectionSalesOrderId_thenUpdateCorrectionAndNoFinishedEvent() {
        final var salesOrderId = UUID.randomUUID();
        final var correctionInvoice = storageHelper.store(InvoiceGenerator.generate(inv ->
                inv
                        .correction(ch.admin.bazg.prezius.billing.domain.InvoiceCorrection.builder()
                                .salesOrderRequestId(salesOrderId)
                                .businessId("260330-PMIC-00-123456")
                                .status(ch.admin.bazg.prezius.billing.domain.InvoiceCorrectionStatus.REQUESTED)
                                .referencedSapSalesOrderId("originalSalesDocId")
                                .build())
                        .correctionSalesOrderId(salesOrderId)
                        .sapSalesOrderId("originalSalesDocId")
                        .status(CANCELED)
        ));

        handlerUnderTest.processSalesOrderCreated(salesOrderId, "newSalesDocId");

        final var foundInvoice = invoiceRepository.findById(correctionInvoice.getId()).orElseThrow();
        assertThat(foundInvoice.getSalesDocumentId()).isEqualTo("originalSalesDocId");
        assertThat(foundInvoice.getStatus()).isEqualTo(CANCELED);
        assertThat(foundInvoice.getExternalInvoiceId()).isNull();
        assertThat(foundInvoice.getCorrection()).isNotNull();
        assertThat(foundInvoice.getCorrection().getStatus()).isEqualTo(ch.admin.bazg.prezius.billing.domain.InvoiceCorrectionStatus.SALES_ORDER_CREATED);
        assertThat(foundInvoice.getCorrection().getSapSalesOrderId()).isEqualTo("newSalesDocId");
        assertThat(foundInvoice.getCorrection().getSalesOrderCreatedAt()).isNotNull();
        verify(publishTransactionalEventsPort, never()).publishInvoicingFinishedEvent(any());

        // Test duplicate event idempotency
        handlerUnderTest.processSalesOrderCreated(salesOrderId, "newSalesDocId");
        verify(publishTransactionalEventsPort, never()).publishInvoicingFinishedEvent(any());
    }

    @Test
    void processSalesOrderCreated_whenCorrectionWasRejectedBefore_thenRecoverCorrectionStatus() {
        final var salesOrderId = UUID.randomUUID();
        final var correctionInvoice = storageHelper.store(InvoiceGenerator.generate(inv ->
                inv
                        .correction(InvoiceCorrection.builder()
                                .salesOrderRequestId(salesOrderId)
                                .businessId("260330-PMIC-00-654321")
                                .status(InvoiceCorrectionStatus.REJECTED)
                                .referencedSapSalesOrderId("originalSalesDocId")
                                .build())
                        .correctionSalesOrderId(salesOrderId)
                        .sapSalesOrderId("originalSalesDocId")
                        .status(CANCELED)
        ));

        handlerUnderTest.processSalesOrderCreated(salesOrderId, "lateSalesDocId");

        final var foundInvoice = invoiceRepository.findById(correctionInvoice.getId()).orElseThrow();
        assertThat(foundInvoice.getCorrection().getStatus()).isEqualTo(InvoiceCorrectionStatus.SALES_ORDER_CREATED);
        assertThat(foundInvoice.getCorrection().getSapSalesOrderId()).isEqualTo("lateSalesDocId");
        assertThat(foundInvoice.getSalesDocumentId()).isEqualTo("originalSalesDocId");
        verify(publishTransactionalEventsPort, never()).publishInvoicingFinishedEvent(any());
    }

    @Test
    void processSalesOrderCreated_whenSalesOrderIdNotFound_thenThrowException() {
        final var salesOrderId = UUID.randomUUID();

        assertThatThrownBy(() -> handlerUnderTest.processSalesOrderCreated(salesOrderId, "salesDocId"))
                .isInstanceOf(InvoiceBySalesOrderIdNotFoundException.class)
                .hasMessageContaining(salesOrderId.toString());

        verify(publishTransactionalEventsPort, never()).publishInvoicingFinishedEvent(any());
    }

    @Test
    void processSalesOrderCreated_whenSalesOrderIdInputIsNull_thenThrowException() {
        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.processSalesOrderCreated(null, "salesDocId"));
    }

    @Test
    void processSalesOrderCreated_whenSalesDocumentIdInputIsNull_thenThrowException() {
        assertThrows(ConstraintViolationException.class, () -> handlerUnderTest.processSalesOrderCreated(UUID.randomUUID(), null));
    }
}
