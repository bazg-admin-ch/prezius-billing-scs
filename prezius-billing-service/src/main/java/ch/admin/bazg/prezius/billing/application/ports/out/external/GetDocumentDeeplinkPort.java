package ch.admin.bazg.prezius.billing.application.ports.out.external;

import ch.admin.bazg.prezius.billing.domain.InvoiceItem;

public interface GetDocumentDeeplinkPort {

    String getCostsSummaryDocument(InvoiceItem invoiceItem);

    String getInvoiceDocumentLink(String sourceId);
}
