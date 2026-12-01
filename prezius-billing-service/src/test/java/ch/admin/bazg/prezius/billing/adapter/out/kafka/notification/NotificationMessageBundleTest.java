package ch.admin.bazg.prezius.billing.adapter.out.kafka.notification;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.context.MessageSourceAutoConfiguration;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.DelegatingMessageSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@SpringJUnitConfig(classes = NotificationMessageBundleTest.TestConfig.class)
class NotificationMessageBundleTest {

    @Configuration
    @ImportAutoConfiguration(MessageSourceAutoConfiguration.class)
    static class TestConfig {
    }

    @Autowired
    private MessageSource messageSource;

    @Test
    void messagesPropertiesBaseFile_shouldExistOnClasspath() {
        // Spring Boot's MessageSourceAutoConfiguration requires this file to activate the ResourceBundleMessageSource bean.
        // Without it, DelegatingMessageSource is used and all message lookups fail with NoSuchMessageException.
        assertThat(new ClassPathResource("messages.properties").exists()).isTrue();
    }

    @Test
    void messageSource_shouldBeResourceBundleMessageSource() {
        assertThat(messageSource).isNotInstanceOf(DelegatingMessageSource.class);
    }

    @Test
    void messageSource_shouldResolveGermanKeys() {
        assertThat(messageSource.getMessage("notification.new-invoice-ready.subject", null, Locale.GERMAN)).isNotBlank();
    }

    @Test
    void messageSource_shouldResolveFrenchKeys() {
        assertThat(messageSource.getMessage("notification.new-invoice-ready.subject", null, Locale.FRENCH)).isNotBlank();
    }

    @Test
    void messageSource_shouldResolveItalianKeys() {
        assertThat(messageSource.getMessage("notification.new-invoice-ready.subject", null, Locale.ITALIAN)).isNotBlank();
    }

    @Test
    void messageSource_shouldResolveEnglishKeys() {
        assertThat(messageSource.getMessage("notification.new-invoice-ready.subject", null, Locale.ENGLISH)).isNotBlank();
    }
}
