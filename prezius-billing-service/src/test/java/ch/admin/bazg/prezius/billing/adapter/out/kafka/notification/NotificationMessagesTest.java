package ch.admin.bazg.prezius.billing.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.Message;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.util.List;
import java.util.Map;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationMessagesTest {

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
    void getNewInvoiceReadyMessages_shouldReturnAllLanguages() {
        final List<Message> messages = notificationMessages.getNewInvoiceReadyMessages();

        assertMessageMetadata(messages);
        assertSubjects(messages, Map.of(
                "DE", "Neue Rechnung",
                "FR", "Nouvelle facture",
                "IT", "Nuova fattura",
                "EN", "New invoice"
        ));
    }

    @Test
    void getPurchaseRegistrationInvoiceMessages_shouldReturnTextWithApplicationInvoiceLinkAndDueDate() {
        final var applicationBusinessId = "PR_001";
        final var invoiceLink = "https://chartera.example.com/invoice";
        final var paymentDueOn = LocalDate.of(2026, 7, 30);

        final List<Message> messages = notificationMessages.getPurchaseRegistrationInvoiceMessages(applicationBusinessId, invoiceLink, paymentDueOn);

        assertMessageMetadata(messages);
        assertSubjects(messages, Map.of(
                "DE", "Neue Rechnung",
                "FR", "Nouvelle facture",
                "IT", "Nuova fattura",
                "EN", "New invoice"
        ));
        messages.forEach(message -> {
            assertThat(message.getBody()).contains(applicationBusinessId, invoiceLink, paymentDueOn.toString());
            assertThat(message.getBody()).doesNotContain("[Gesuchnummer]", "[Link Rechnung]", "[Fälligkeitsdatum]");
        });
        assertThat(findByLanguage(messages, "EN").getBody()).contains("An invoice has been issued for your application");
    }

    private static void assertMessageMetadata(final List<Message> messages) {
        assertThat(messages).hasSize(4);
        assertThat(messages).extracting(Message::getLanguageCode)
                .containsExactlyInAnyOrder("DE", "FR", "IT", "EN");
        messages.forEach(message -> {
            assertThat(message.getSubject()).isNotBlank();
            assertThat(message.getBody()).isNotBlank();
        });
    }

    private static void assertSubjects(final List<Message> messages, final Map<String, String> expectedSubjects) {
        expectedSubjects.forEach((languageCode, subject) ->
                assertThat(findByLanguage(messages, languageCode).getSubject()).isEqualTo(subject));
    }

    private static Message findByLanguage(final List<Message> messages, final String languageCode) {
        return messages.stream()
                .filter(message -> languageCode.equals(message.getLanguageCode()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No message found for language: " + languageCode));
    }
}
