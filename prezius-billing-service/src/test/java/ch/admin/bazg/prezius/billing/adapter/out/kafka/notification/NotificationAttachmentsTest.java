package ch.admin.bazg.prezius.billing.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.Attachment;
import ch.admin.bazg.notification.infrastructure.kafka.event.Attachments;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationAttachmentsTest {

    private static final String DEEP_LINK = "https://example.com/deep-link";
    private static final ResourceBundleMessageSource MESSAGE_SOURCE = createMessageSource();
    private static final NotificationAttachments NOTIFICATION_ATTACHMENTS = new NotificationAttachments(MESSAGE_SOURCE);
    private static final List<Map.Entry<String, Locale>> SUPPORTED_LANGUAGES = List.copyOf(NotificationMessages.SUPPORTED_LANGUAGES.entrySet());

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void buildAttachmentsList_shouldContainOneGroupWithAllLanguages() {
        final List<Attachments> result = NOTIFICATION_ATTACHMENTS.buildAttachmentsList(DEEP_LINK);

        assertThat(result).hasSize(1);
        final List<Attachment> attachments = result.getFirst().getAttachment();
        assertThat(attachments).hasSize(SUPPORTED_LANGUAGES.size());
        for (int i = 0; i < SUPPORTED_LANGUAGES.size(); i++) {
            final var language = SUPPORTED_LANGUAGES.get(i);
            final var attachment = attachments.get(i);
            assertThat(attachment.getLanguageCode()).isEqualTo(language.getKey());
            assertThat(attachment.getTitle()).isEqualTo(
                    MESSAGE_SOURCE.getMessage("notification.attachment.default-title", null, language.getValue()));
            assertThat(attachment.getLink()).isEqualTo(DEEP_LINK);
        }
    }

    private static ResourceBundleMessageSource createMessageSource() {
        final var messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("messages");
        messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
        return messageSource;
    }
}
