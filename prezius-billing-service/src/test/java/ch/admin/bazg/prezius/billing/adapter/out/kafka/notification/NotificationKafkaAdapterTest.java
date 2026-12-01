package ch.admin.bazg.prezius.billing.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.Attachment;
import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommand;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationKafkaAdapterTest {

    @Mock
    private TransactionalOutbox transactionalOutbox;
    @Mock
    private NotificationProperties restProperties;

    private NotificationKafkaAdapter adapterUnderTest;

    private static final Integer APPLICATION_ID = 1;
    private static final String BUSINESS_PARTNER_ROLE = "businessPartnerRole";
    private static final String DEEP_LINK = "This is the deep link";

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @BeforeEach
    void setUp() {
        when(restProperties.applicationId()).thenReturn(APPLICATION_ID);
        when(restProperties.businessPartnerRole()).thenReturn(BUSINESS_PARTNER_ROLE);

        final var messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("messages");
        messageSource.setDefaultEncoding("UTF-8");
        final var notificationMessages = new NotificationMessages(messageSource);
        final var notificationAttachments = new NotificationAttachments(messageSource);
        adapterUnderTest = new NotificationKafkaAdapter(
                transactionalOutbox,
                restProperties,
                notificationMessages,
                notificationAttachments
        );
    }

    @Test
    void sendNewInvoiceAvailableNotification_whenCalled_thenCallTransactionalOutbox() {
        final var invoice = InvoiceGenerator.generate();

        adapterUnderTest.sendNewInvoiceAvailableNotification(invoice, DEEP_LINK);

        final var argumentCaptor = ArgumentCaptor.forClass(NotificationCreateNotificationCommand.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        final var payload = argumentCaptor.getValue().getPayload();
        assertThat(payload).isNotNull();
        assertThat(payload.getNotificationTypeUUID()).isNotBlank();
        assertThat(payload.getApplicationID()).isEqualTo(APPLICATION_ID);
        assertThat(payload.getMessages()).hasSize(4);
        assertThat(payload.getMessages()).extracting("languageCode")
                .containsExactlyInAnyOrder("DE", "FR", "IT", "EN");
        payload.getMessages().forEach(message -> {
            assertThat(message.getSubject()).isNotBlank();
            assertThat(message.getBody()).isNotBlank();
        });
        assertThat(payload.getTarget().getProfileGroupForeignIDs()).isEqualTo(List.of(BUSINESS_PARTNER_ROLE));
        assertThat(payload.getAttachments()).hasSize(1);
        assertThat(payload.getAttachments().getFirst().getAttachment()).hasSize(4);
        assertThat(payload.getAttachments().getFirst().getAttachment())
                .extracting(Attachment::getLanguageCode)
                .containsExactlyInAnyOrder("DE", "FR", "IT", "EN");
        payload.getAttachments().getFirst().getAttachment().forEach(attachment -> {
            assertThat(attachment.getTitle()).isNotBlank();
            assertThat(attachment.getLink()).isEqualTo(DEEP_LINK);
        });
    }

    @Test
    void sendPaymentReminderNotification_whenCalled_thenCallTransactionalOutbox() {
        final var invoice = InvoiceGenerator.generate();

        adapterUnderTest.sendPaymentReminderNotification(invoice, DEEP_LINK);

        final var argumentCaptor = ArgumentCaptor.forClass(NotificationCreateNotificationCommand.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        final var payload = argumentCaptor.getValue().getPayload();
        assertThat(payload).isNotNull();
        assertThat(payload.getNotificationTypeUUID()).isNotBlank();
        assertThat(payload.getApplicationID()).isEqualTo(APPLICATION_ID);
        assertThat(payload.getMessages()).hasSize(4);
        assertThat(payload.getMessages()).extracting("languageCode")
                .containsExactlyInAnyOrder("DE", "FR", "IT", "EN");
        payload.getMessages().forEach(message -> {
            assertThat(message.getSubject()).isNotBlank();
            assertThat(message.getBody()).isNotBlank();
        });
        assertThat(payload.getTarget().getProfileGroupForeignIDs()).isEqualTo(List.of(BUSINESS_PARTNER_ROLE));
        assertThat(payload.getAttachments()).hasSize(1);
        assertThat(payload.getAttachments().getFirst().getAttachment()).hasSize(4);
        payload.getAttachments().getFirst().getAttachment().forEach(attachment -> {
            assertThat(attachment.getTitle()).isNotBlank();
            assertThat(attachment.getLink()).isEqualTo(DEEP_LINK);
        });
    }

    @Test
    void sendPurchaseRegistrationInvoiceNotification_whenCalled_thenCallTransactionalOutbox() {
        final var invoice = InvoiceGenerator.generate();
        final var applicationBusinessId = "PR_001";

        adapterUnderTest.sendPurchaseRegistrationInvoiceNotification(invoice, applicationBusinessId, DEEP_LINK);

        final var argumentCaptor = ArgumentCaptor.forClass(NotificationCreateNotificationCommand.class);
        verify(transactionalOutbox).sendMessage(argumentCaptor.capture(), eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        final var payload = argumentCaptor.getValue().getPayload();
        assertThat(payload).isNotNull();
        assertThat(payload.getApplicationID()).isEqualTo(APPLICATION_ID);
        assertThat(payload.getMessages()).hasSize(4);
        assertThat(payload.getMessages()).extracting("languageCode")
                .containsExactlyInAnyOrder("DE", "FR", "IT", "EN");
        payload.getMessages().forEach(message -> assertThat(message.getBody()).contains(applicationBusinessId, DEEP_LINK));
        assertThat(payload.getTarget().getProfileGroupForeignIDs()).isEqualTo(List.of(BUSINESS_PARTNER_ROLE));
        assertThat(payload.getAttachments()).hasSize(1);
        assertThat(payload.getAttachments().getFirst().getAttachment()).hasSize(4);
    }
}
