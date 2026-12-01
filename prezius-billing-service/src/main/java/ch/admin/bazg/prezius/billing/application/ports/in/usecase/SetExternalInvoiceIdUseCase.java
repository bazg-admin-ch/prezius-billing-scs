package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import java.util.List;
import java.util.Set;

public interface SetExternalInvoiceIdUseCase {

    void process(Set<String> salesDocumentIds, String externalInvoiceId);

    void process(List<InvoiceReference> invoiceReferences, String externalInvoiceId);

    record InvoiceReference(String salesDocumentId, String businessId) {
    }
}
