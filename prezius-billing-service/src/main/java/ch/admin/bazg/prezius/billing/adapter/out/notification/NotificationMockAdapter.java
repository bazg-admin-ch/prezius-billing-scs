package ch.admin.bazg.prezius.billing.adapter.out.notification;

import ch.admin.bazg.prezius.billing.application.ports.out.message.SendNotificationPort;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Profile("notification-mock")
@Service
@NoArgsConstructor
@Slf4j
class NotificationMockAdapter implements SendNotificationPort {

    @Override
    public void sendNewInvoiceAvailableNotification(Invoice invoice, String charteraOutputDeeplink) {
        log.info("Sending new invoice available notification for invoice {} with deep link {}", invoice.getBusinessId(), charteraOutputDeeplink);
    }

    @Override
    public void sendPurchaseRegistrationInvoiceNotification(final Invoice invoice, final String applicationBusinessId, final String charteraOutputDeeplink) {
        log.info("Sending purchase registration invoice notification for invoice {} and application {} with deep link {}",
                invoice.getBusinessId(), applicationBusinessId, charteraOutputDeeplink);
    }

    @Override
    public void sendPaymentReminderNotification(Invoice invoice, String charteraOutputDeeplink) {
        log.info("Sending payment reminder notification for invoice {} with deep link {}", invoice.getBusinessId(), charteraOutputDeeplink);
    }
}
