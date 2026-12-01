package ch.admin.bazg.prezius.billing.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.Attachment;
import ch.admin.bazg.notification.infrastructure.kafka.event.Attachments;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
class NotificationAttachments {

    private final MessageSource messageSource;

    List<Attachments> buildAttachmentsList(final String deepLink) {
        return List.of(Attachments.newBuilder()
                .setAttachment(NotificationMessages.SUPPORTED_LANGUAGES.entrySet().stream()
                        .map(entry -> Attachment.newBuilder()
                                .setLanguageCode(entry.getKey())
                                .setTitle(messageSource.getMessage("notification.attachment.default-title", null, entry.getValue()))
                                .setLink(deepLink)
                                .build())
                        .toList())
                .build());
    }
}
