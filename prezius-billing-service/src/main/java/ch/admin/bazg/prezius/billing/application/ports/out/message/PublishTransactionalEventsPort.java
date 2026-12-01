package ch.admin.bazg.prezius.billing.application.ports.out.message;

import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.valueobjects.order.Order;

public interface PublishTransactionalEventsPort {

    void publishInvoicingFinishedEvent(String orderBusinessId);
    void publishCreateSalesOrderCommand(Invoice invoice, InvoiceRecipient businessPartner, BusinessPartner intermediaryBusinessPartner, boolean isRetry);
    void publishCreateSalesOrderCommand(Invoice invoice, InvoiceRecipient businessPartner, BusinessPartner intermediaryBusinessPartner, boolean isRetry, boolean correction);
    void publishInvoiceCreatedEvent(Invoice invoice);
    void publishInvoiceExpiredEvent(Invoice invoice);
    void publishInvoicingNotRequiredEvent(Order order);
    void publishBillingCreatedEvent(Billing billing);
    void publishInvoicePaidEvent(Invoice invoice);
    void publishInvoiceDocumentUploadedEvent(Invoice invoice, String invoiceDocumentLink);
}
