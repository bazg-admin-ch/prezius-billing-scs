package ch.admin.bazg.prezius.billing.application.ports.out.message;

import ch.admin.bazg.prezius.billing.domain.Invoice;

public interface SendNotificationPort {
    void sendNewInvoiceAvailableNotification(Invoice invoice, String charteraOutputDeeplink);

    void sendPurchaseRegistrationInvoiceNotification(Invoice invoice, String applicationBusinessId, String charteraOutputDeeplink);

    void sendPaymentReminderNotification(Invoice invoice, String charteraOutputDeeplink);
}
