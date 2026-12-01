package ch.admin.bazg.prezius.billing.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.Attachment;
import ch.admin.bazg.notification.infrastructure.kafka.event.Attachments;
import ch.admin.bazg.notification.infrastructure.kafka.event.Message;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceGenerator;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NotificationCreateNotificationCommandBuilderTest {

    private static NotificationMessages notificationMessages;
    private static NotificationAttachments notificationAttachments;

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
        notificationAttachments = new NotificationAttachments(messageSource);
    }

    @Test
    void build_whenValidInvoice_thenSetParameters() {
        final Invoice invoice = InvoiceGenerator.generate();
        final Integer applicationId = 1;
        final String businessPartnerRole = "businessPartnerRole";
        final String notificationLink = "notificationLink";
        final List<Message> messages = notificationMessages.getNewInvoiceReadyMessages();
        final List<Attachments> attachments = notificationAttachments.buildAttachmentsList(notificationLink);

        final var command = NotificationCreateNotificationCommandBuilder.create()
                .invoice(invoice)
                .applicationId(applicationId)
                .businessPartnerRole(businessPartnerRole)
                .notificationLink(notificationLink)
                .messages(messages)
                .attachments(attachments)
                .build();

        assertThat(command.getIdentity().getIdempotenceId()).isNotBlank();

        assertThat(command.getPayload()).isNotNull();
        final var payload = command.getPayload();
        assertThat(payload.getApplicationID()).isEqualTo(applicationId);
        assertThat(payload.getNotificationTypeUUID()).isNotBlank();
        assertThat(payload.getValidTo()).isEqualTo(LocalDate.now().plusYears(1).format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        assertThat(payload.getValidFrom()).isEqualTo(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));

        assertThat(payload.getAttachments()).hasSize(1);
        assertThat(payload.getAttachments().getFirst().getAttachment()).hasSize(4)
                .extracting(Attachment::getLanguageCode).containsExactlyInAnyOrder("DE", "FR", "IT", "EN");
        payload.getAttachments().getFirst().getAttachment().forEach(attachment -> {
            assertThat(attachment.getTitle()).isNotBlank();
            assertThat(attachment.getLink()).isEqualTo(notificationLink);
        });

        assertThat(payload.getMessages()).isEqualTo(messages);

        assertThat(payload.getTarget()).isNotNull();
        assertThat(payload.getTarget().getBusinessPartnerForeignIDs()).hasSize(1).isEqualTo(List.of(invoice.getBusinessPartnerId()));
        assertThat(payload.getTarget().getProfileGroupForeignIDs()).hasSize(1).isEqualTo(List.of(businessPartnerRole));
    }

    @Test
    void build_whenInvoiceIntermediaryBusinessPartner_thenUseIntermediaryBusinessPartner() {
        final String intermediaryBusinessPartnerId = "intermediaryBusinessPartnerId";
        final Invoice invoice = InvoiceGenerator.generate(o -> o.intermediaryBusinessPartnerId(intermediaryBusinessPartnerId));
        final Integer applicationId = 1;
        final String businessPartnerRole = "businessPartnerRole";
        final String notificationLink = "notificationLink";
        final List<Message> messages = notificationMessages.getNewInvoiceReadyMessages();
        final List<Attachments> attachments = notificationAttachments.buildAttachmentsList(notificationLink);

        final var command = NotificationCreateNotificationCommandBuilder.create()
                .invoice(invoice)
                .applicationId(applicationId)
                .businessPartnerRole(businessPartnerRole)
                .notificationLink(notificationLink)
                .messages(messages)
                .attachments(attachments)
                .build();

        assertThat(command.getPayload()).isNotNull();
        assertThat(command.getPayload().getTarget().getBusinessPartnerForeignIDs()).isEqualTo(List.of(intermediaryBusinessPartnerId));
    }

    @ParameterizedTest
    @MethodSource("provideInvalidInput")
    void build_whenInvalidInput_thenThrowException(final Invoice invoice, final Integer applicationId, final String businessPartnerRole,
                                                   final String notificationLink, final List<Message> messages, final List<Attachments> attachments) {
        final var builder = NotificationCreateNotificationCommandBuilder.create()
                .invoice(invoice)
                .applicationId(applicationId)
                .businessPartnerRole(businessPartnerRole)
                .notificationLink(notificationLink)
                .messages(messages)
                .attachments(attachments);
        assertThrows(AvroMessageBuilderException.class, builder::build);
    }

    private static Stream<Arguments> provideInvalidInput() {
        final var messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("messages");
        messageSource.setDefaultEncoding("UTF-8");
        final var msgs = new NotificationMessages(messageSource);
        final var atts = new NotificationAttachments(messageSource);
        final var validMessages = msgs.getNewInvoiceReadyMessages();
        final var validAttachments = atts.buildAttachmentsList("notificationLink");
        return Stream.of(
                Arguments.of(null, 1, "businessPartnerRole", "notificationLink", validMessages, validAttachments),
                Arguments.of(InvoiceGenerator.generate(), null, "businessPartnerRole", "notificationLink", validMessages, validAttachments),
                Arguments.of(InvoiceGenerator.generate(), 1, null, "notificationLink", validMessages, validAttachments),
                Arguments.of(InvoiceGenerator.generate(), 1, " ", "notificationLink", validMessages, validAttachments),
                Arguments.of(InvoiceGenerator.generate(), 1, "businessPartnerRole", null, validMessages, validAttachments),
                Arguments.of(InvoiceGenerator.generate(), 1, "businessPartnerRole", " ", validMessages, validAttachments),
                Arguments.of(InvoiceGenerator.generate(), 1, "businessPartnerRole", "notificationLink", validMessages.subList(0, 3), validAttachments),
                Arguments.of(InvoiceGenerator.generate(), 1, "businessPartnerRole", "notificationLink", null, validAttachments),
                Arguments.of(InvoiceGenerator.generate(), 1, "businessPartnerRole", "notificationLink", validMessages, null),
                Arguments.of(InvoiceGenerator.generate(), 1, "businessPartnerRole", "notificationLink", validMessages, List.of())
        );
    }
}
