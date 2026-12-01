package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

public interface SetExternalInvoiceDocumentIdUseCase {
    void process(String externalInvoiceId, String invoiceDocumentId);
}
