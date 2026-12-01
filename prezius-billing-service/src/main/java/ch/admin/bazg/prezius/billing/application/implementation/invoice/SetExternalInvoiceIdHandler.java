package ch.admin.bazg.prezius.billing.application.implementation.invoice;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SetExternalInvoiceIdUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoicePort;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
@Transactional
class SetExternalInvoiceIdHandler implements SetExternalInvoiceIdUseCase {

    private final GetInvoicePort getInvoicePort;

    @Override
    public void process(final Set<String> salesDocumentIds, final String externalInvoiceId) {
        final List<InvoiceReference> invoiceReferences = salesDocumentIds.stream()
                .map(salesDocumentId -> new InvoiceReference(salesDocumentId, null))
                .toList();
        process(invoiceReferences, externalInvoiceId);
    }

    @Override
    public void process(final List<InvoiceReference> invoiceReferences, final String externalInvoiceId) {
        invoiceReferences.forEach(invoiceReference -> findInvoice(invoiceReference)
                .ifPresentOrElse(invoice -> invoice.updateExternalInvoiceId(externalInvoiceId),
                        () -> findCorrectionInvoice(invoiceReference).ifPresentOrElse(
                                correctionInvoice -> recordOnCorrection(correctionInvoice, externalInvoiceId),
                                () -> {
                                    throw new InvoiceBySalesDocumentIdNotFoundException(invoiceReference.salesDocumentId());
                                })));
    }

    private void recordOnCorrection(final Invoice correctionInvoice, final String externalInvoiceId) {
        correctionInvoice.recordCorrectionExternalInvoiceId(externalInvoiceId);
        log.info("Stored external invoice id {} on the correction of invoice {}", externalInvoiceId, correctionInvoice.getBusinessId());
    }

    private Optional<Invoice> findCorrectionInvoice(final InvoiceReference invoiceReference) {
        final Optional<Invoice> bySapSalesOrder = StringUtils.hasText(invoiceReference.salesDocumentId())
                ? getInvoicePort.findByCorrectionSapSalesOrderId(invoiceReference.salesDocumentId())
                : Optional.empty();
        return bySapSalesOrder.or(() -> StringUtils.hasText(invoiceReference.businessId())
                ? getInvoicePort.findByCorrectionBusinessId(invoiceReference.businessId())
                : Optional.empty());
    }

    private Optional<Invoice> findInvoice(final InvoiceReference invoiceReference) {
        final Optional<Invoice> invoiceBySalesDocument = StringUtils.hasText(invoiceReference.salesDocumentId())
                ? getInvoicePort.findBySalesDocument(invoiceReference.salesDocumentId())
                : Optional.empty();
        return invoiceBySalesDocument
                .or(() -> StringUtils.hasText(invoiceReference.businessId())
                        ? getInvoicePort.findByBusinessId(invoiceReference.businessId())
                        : Optional.empty());
    }
}
