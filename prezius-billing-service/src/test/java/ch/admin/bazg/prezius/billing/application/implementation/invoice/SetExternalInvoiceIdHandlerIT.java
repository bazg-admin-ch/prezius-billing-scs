package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.adapter.out.jpa.InvoiceRepository;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SetExternalInvoiceIdUseCase;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrection;
import ch.admin.bazg.prezius.billing.domain.InvoiceCorrectionStatus;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bazg.prezius.billing.domain.valueobjects.PositionCorrectionSnapshot;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertThrows;

@RequiredArgsConstructor(onConstructor = @__(@Autowired))
class SetExternalInvoiceIdHandlerIT extends ITBase {

    private static final String SALES_DOCUMENT_ID = "salesDocumentId";
    private static final String EXTERNAL_INVOICE_ID = "externalInvoiceId";
    private static final String ORIGINAL_EXTERNAL_INVOICE_ID = "originalExternalInvoiceId";
    private static final String CORRECTION_BUSINESS_ID = "261111-PMIC-08-000001";
    private static final String CORRECTION_SAP_SALES_ORDER_ID = "correctionSapSalesOrderId";
    private static final PositionCorrectionSnapshot SNAPSHOT = new PositionCorrectionSnapshot(
            List.of(new UpdatedPosition(FeeRubric.HALLMARKING, new BigDecimal("100.00"), BigDecimal.ZERO)));

    private final SetExternalInvoiceIdHandler handlerUnderTest;
    private final InvoiceRepository invoiceRepository;

    @Test
    void whenInvoiceIsPresent_thenSetExternalInvoiceId() {
        final Invoice invoice = this.storageHelper.store(InvoiceGenerator.generate(i -> i.sapSalesOrderId(SALES_DOCUMENT_ID)));

        handlerUnderTest.process(Set.of(SALES_DOCUMENT_ID), EXTERNAL_INVOICE_ID);

        final Optional<Invoice> result = invoiceRepository.findById(invoice.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getExternalInvoiceId()).isEqualTo(EXTERNAL_INVOICE_ID);
    }

    @Test
    void whenCorrectionInvoiceIsPresent_thenSetExternalInvoiceIdByBusinessId() {
        final String businessId = "businessId";
        final Invoice invoice = this.storageHelper.store(InvoiceGenerator.generate(i -> i.businessId(businessId)));

        handlerUnderTest.process(
                List.of(new SetExternalInvoiceIdUseCase.InvoiceReference("correctionSalesDocumentId", businessId)),
                EXTERNAL_INVOICE_ID);

        final Optional<Invoice> result = invoiceRepository.findById(invoice.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getExternalInvoiceId()).isEqualTo(EXTERNAL_INVOICE_ID);
    }

    @Test
    void whenInvoiceIsNotPresent_thenThrowException() {
        final var salesDocumentIds = Set.of(SALES_DOCUMENT_ID);
        assertThrows(InvoiceBySalesDocumentIdNotFoundException.class, () -> handlerUnderTest.process(salesDocumentIds, EXTERNAL_INVOICE_ID));
    }

    @Test
    void givenUnknownCorrectionReference_whenProcess_thenThrowExceptionAndKeepExternalInvoiceId() {
        final Invoice invoice = this.storageHelper.store(InvoiceGenerator.generate(i -> i
                .externalInvoiceId(ORIGINAL_EXTERNAL_INVOICE_ID)));
        final List<SetExternalInvoiceIdUseCase.InvoiceReference> invoiceReferences = List.of(
                new SetExternalInvoiceIdUseCase.InvoiceReference(CORRECTION_SAP_SALES_ORDER_ID, CORRECTION_BUSINESS_ID));

        assertThrows(InvoiceBySalesDocumentIdNotFoundException.class, () -> handlerUnderTest.process(invoiceReferences, EXTERNAL_INVOICE_ID));

        final Optional<Invoice> result = invoiceRepository.findById(invoice.getId());
        assertThat(result).isPresent();
        assertThat(result.get().getExternalInvoiceId()).isEqualTo(ORIGINAL_EXTERNAL_INVOICE_ID);
    }

    @Test
    void givenCorrectionSalesOrderId_whenProcess_thenStoreExternalInvoiceIdOnCorrectionAndKeepInvoiceExternalInvoiceId() {
        final Invoice invoice = InvoiceGenerator.generate(i -> i
                .sapSalesOrderId(SALES_DOCUMENT_ID)
                .externalInvoiceId(ORIGINAL_EXTERNAL_INVOICE_ID)
                .correction(InvoiceCorrection.builder()
                        .salesOrderRequestId(UUID.randomUUID())
                        .businessId(CORRECTION_BUSINESS_ID)
                        .referencedSapSalesOrderId(SALES_DOCUMENT_ID)
                        .positionCorrectionSnapshot(SNAPSHOT)
                        .status(InvoiceCorrectionStatus.REQUESTED)
                        .build()));
        invoice.recordCorrectionSalesOrderCreated(CORRECTION_SAP_SALES_ORDER_ID);
        final Invoice storedInvoice = this.storageHelper.store(invoice);

        handlerUnderTest.process(
                List.of(new SetExternalInvoiceIdUseCase.InvoiceReference(CORRECTION_SAP_SALES_ORDER_ID, "otherBusinessId")),
                EXTERNAL_INVOICE_ID);

        final Optional<Invoice> result = invoiceRepository.findById(storedInvoice.getId());
        assertThat(result).isPresent();
        assertThat(result.get().getExternalInvoiceId()).isEqualTo(ORIGINAL_EXTERNAL_INVOICE_ID);
        assertThat(result.get().getCorrection().getExternalInvoiceId()).isEqualTo(EXTERNAL_INVOICE_ID);
    }

    @Test
    void givenCorrectionBusinessIdWithoutSapSalesOrder_whenProcess_thenStoreExternalInvoiceIdOnCorrection() {
        final Invoice invoice = this.storageHelper.store(InvoiceGenerator.generate(i -> i
                .sapSalesOrderId(SALES_DOCUMENT_ID)
                .externalInvoiceId(ORIGINAL_EXTERNAL_INVOICE_ID)
                .correction(InvoiceCorrection.builder()
                        .salesOrderRequestId(UUID.randomUUID())
                        .businessId(CORRECTION_BUSINESS_ID)
                        .referencedSapSalesOrderId(SALES_DOCUMENT_ID)
                        .positionCorrectionSnapshot(SNAPSHOT)
                        .status(InvoiceCorrectionStatus.REQUESTED)
                        .build())));

        handlerUnderTest.process(
                List.of(new SetExternalInvoiceIdUseCase.InvoiceReference(CORRECTION_SAP_SALES_ORDER_ID, CORRECTION_BUSINESS_ID)),
                EXTERNAL_INVOICE_ID);

        final Optional<Invoice> result = invoiceRepository.findById(invoice.getId());
        assertThat(result).isPresent();
        assertThat(result.get().getExternalInvoiceId()).isEqualTo(ORIGINAL_EXTERNAL_INVOICE_ID);
        assertThat(result.get().getCorrection().getExternalInvoiceId()).isEqualTo(EXTERNAL_INVOICE_ID);
    }

}