package ch.admin.bazg.prezius.billing.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.Message;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationMessagesPaymentReminderTest {

    private NotificationMessages notificationMessages;

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @BeforeEach
    void setUp() {
        final var messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("messages");
        messageSource.setDefaultEncoding("UTF-8");
        notificationMessages = new NotificationMessages(messageSource);
    }

    @Test
    void getPaymentReminderMessages_shouldReturnAllLanguages() {
        final List<Message> messages = notificationMessages.getPaymentReminderMessages(LocalDate.now(), "http://example.com/invoice");

        assertThat(messages).hasSize(4);
        assertThat(messages).extracting(Message::getLanguageCode)
                .containsExactlyInAnyOrder("DE", "FR", "IT", "EN");
    }

    @Test
    void getPaymentReminderMessages_shouldResolveDatePlaceholder() {
        final LocalDate date = LocalDate.of(2025, 6, 15);
        final List<Message> messages = notificationMessages.getPaymentReminderMessages(date, "http://example.com/invoice");

        messages.forEach(message -> {
            assertThat(message.getBody()).doesNotContain("{0}");
            assertThat(message.getBody()).contains("2025");
            assertThat(message.getBody()).doesNotContain("{1}");
            assertThat(message.getBody()).contains("http://example.com/invoice");
        });
    }

    @Test
    void getPaymentReminderMessages_shouldHaveCorrectSubjects() {
        final List<Message> messages = notificationMessages.getPaymentReminderMessages(LocalDate.now(), null);

        assertThat(findByLanguage(messages, "DE").getSubject()).isEqualTo("Zahlungserinnerung");
        assertThat(findByLanguage(messages, "FR").getSubject()).isEqualTo("Rappel de paiement");
        assertThat(findByLanguage(messages, "IT").getSubject()).isEqualTo("Promemoria di pagamento");
        assertThat(findByLanguage(messages, "EN").getSubject()).isEqualTo("Payment reminder");
    }

    @Test
    void allPaymentReminderMessages_shouldHaveNonEmptyContent() {
        final List<Message> messages = notificationMessages.getPaymentReminderMessages(LocalDate.now(), "http://example.com/invoice");

        messages.forEach(message -> {
            assertThat(message.getSubject()).isNotBlank();
            assertThat(message.getBody()).isNotBlank();
        });
    }

    private static Message findByLanguage(final List<Message> messages, final String languageCode) {
        return messages.stream()
                .filter(message -> languageCode.equals(message.getLanguageCode()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No message found for language: " + languageCode));
    }
}
