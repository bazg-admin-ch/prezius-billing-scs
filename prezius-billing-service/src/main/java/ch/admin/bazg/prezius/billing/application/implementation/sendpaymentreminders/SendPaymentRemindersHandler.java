package ch.admin.bazg.prezius.billing.application.implementation.sendpaymentreminders;
import ch.admin.bazg.prezius.billing.application.ports.in.usecase.SendPaymentRemindersUseCase;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetDocumentDeeplinkPort;
import ch.admin.bazg.prezius.billing.application.ports.out.message.SendNotificationPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.FindOverdueInvoicesPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoicePort;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
@Slf4j
@Component
@RequiredArgsConstructor
class SendPaymentRemindersHandler implements SendPaymentRemindersUseCase {
    private final PaymentReminderConfiguration paymentReminderConfiguration;
    private final FindOverdueInvoicesPort findOverdueInvoicesPort;
    private final SendNotificationPort sendNotificationPort;
    private final GetDocumentDeeplinkPort getDocumentDeeplinkPort;
    private final StoreInvoicePort storeInvoicePort;

    @Override
    @Transactional
    public void process() {
        final LocalDate today = LocalDate.now();
        final LocalDate thresholdDate = today.plusDays(paymentReminderConfiguration.leadTimeDays());
        log.info("Starting payment reminder processing. Today: {}, Threshold date (due date): {}", today, thresholdDate);
        final List<Invoice> overdueInvoices = findOverdueInvoicesPort.findOverdueInvoicesWithoutReminderSent(thresholdDate);
        log.info("Found {} invoices requiring payment reminders", overdueInvoices.size());
        overdueInvoices.forEach(this::sendPaymentReminderForInvoice);
        log.info("Completed payment reminder processing. Sent {} reminders", overdueInvoices.size());
    }

    private void sendPaymentReminderForInvoice(final Invoice invoice) {
        log.info("Sending payment reminder for invoice {} (due date: {})", 
                invoice.getBusinessId(), invoice.getPaymentDueOn());
        final String documentLink = getDocumentDeeplinkPort.getInvoiceDocumentLink(invoice.getExternalInvoiceDocumentId());
        sendNotificationPort.sendPaymentReminderNotification(invoice, documentLink);
        invoice.recordPaymentReminderSent();
        storeInvoicePort.store(invoice);
        log.info("Payment reminder sent successfully for invoice {}", invoice.getBusinessId());
    }
}
