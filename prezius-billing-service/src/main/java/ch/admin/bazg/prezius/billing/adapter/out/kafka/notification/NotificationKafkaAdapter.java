package ch.admin.bazg.prezius.billing.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommand;
import ch.admin.bazg.prezius.billing.application.ports.out.message.SendNotificationPort;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!notification-mock")
@RequiredArgsConstructor
@Slf4j
class NotificationKafkaAdapter implements SendNotificationPort {

    private static final String LOG_MESSAGE = "Sent %s: {}.".formatted(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC);

    private final TransactionalOutbox outbox;
    private final NotificationProperties notificationProperties;
    private final NotificationMessages notificationMessages;
    private final NotificationAttachments notificationAttachments;

    @Override
    public void sendNewInvoiceAvailableNotification(final Invoice invoice, final String charteraOutputDeeplink) {
        final var command = NotificationCreateNotificationCommandBuilder.create()
                .invoice(invoice)
                .businessPartnerRole(notificationProperties.businessPartnerRole())
                .applicationId(notificationProperties.applicationId())
                .notificationLink(charteraOutputDeeplink)
                .messages(notificationMessages.getNewInvoiceReadyMessages())
                .attachments(notificationAttachments.buildAttachmentsList(charteraOutputDeeplink))
                .build();
        outbox.sendMessage(command, NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC);

        log.info(LOG_MESSAGE, invoice.getBusinessId());
    }

    @Override
    public void sendPurchaseRegistrationInvoiceNotification(final Invoice invoice, final String applicationBusinessId, final String charteraOutputDeeplink) {
        final var command = NotificationCreateNotificationCommandBuilder.create()
                .invoice(invoice)
                .businessPartnerRole(notificationProperties.businessPartnerRole())
                .applicationId(notificationProperties.applicationId())
                .notificationLink(charteraOutputDeeplink)
                .messages(notificationMessages.getPurchaseRegistrationInvoiceMessages(applicationBusinessId, charteraOutputDeeplink, invoice.getPaymentDueOn()))
                .attachments(notificationAttachments.buildAttachmentsList(charteraOutputDeeplink))
                .build();
        outbox.sendMessage(command, NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC);

        log.info(LOG_MESSAGE, invoice.getBusinessId());
    }

    @Override
    public void sendPaymentReminderNotification(Invoice invoice, String charteraOutputDeeplink) {
        final var command = NotificationCreateNotificationCommandBuilder.create()
                .invoice(invoice)
                .businessPartnerRole(notificationProperties.businessPartnerRole())
                .applicationId(notificationProperties.applicationId())
                .notificationLink(charteraOutputDeeplink)
                .messages(notificationMessages.getPaymentReminderMessages(invoice.getPaymentDueOn(), charteraOutputDeeplink))
                .attachments(notificationAttachments.buildAttachmentsList(charteraOutputDeeplink))
                .build();
        outbox.sendMessage(command, NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC);

        log.info(LOG_MESSAGE, invoice.getBusinessId());
    }
}
