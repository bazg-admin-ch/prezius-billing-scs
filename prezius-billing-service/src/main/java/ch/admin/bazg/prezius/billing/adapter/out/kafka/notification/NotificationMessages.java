package ch.admin.bazg.prezius.billing.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.Message;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
@RequiredArgsConstructor
class NotificationMessages {

    static final Map<String, Locale> SUPPORTED_LANGUAGES;

    static {
        SUPPORTED_LANGUAGES = new LinkedHashMap<>();
        SUPPORTED_LANGUAGES.put("DE", Locale.GERMAN);
        SUPPORTED_LANGUAGES.put("FR", Locale.FRENCH);
        SUPPORTED_LANGUAGES.put("IT", Locale.ITALIAN);
        SUPPORTED_LANGUAGES.put("EN", Locale.ENGLISH);
    }

    private final MessageSource messageSource;

    List<Message> getNewInvoiceReadyMessages() {
        return buildMessages("notification.new-invoice-ready", null);
    }

    List<Message> getPurchaseRegistrationInvoiceMessages(final String applicationBusinessId, final String invoiceLink, final LocalDate paymentDueOn) {
        return buildMessages("notification.purchase-registration-invoice", new Object[]{applicationBusinessId, invoiceLink, paymentDueOn});
    }

    List<Message> getPaymentReminderMessages(final LocalDate date, String invoiceLink) {
        return buildMessages("notification.payment-reminder", new Object[]{date, invoiceLink});
    }

    private List<Message> buildMessages(final String keyPrefix, final Object[] args) {
        return SUPPORTED_LANGUAGES.entrySet().stream()
                .map(entry -> Message.newBuilder()
                        .setLanguageCode(entry.getKey())
                        .setSubject(messageSource.getMessage(keyPrefix + ".subject", null, entry.getValue()))
                        .setBody(messageSource.getMessage(keyPrefix + ".body", args, entry.getValue()))
                        .build())
                .toList();
    }
}
