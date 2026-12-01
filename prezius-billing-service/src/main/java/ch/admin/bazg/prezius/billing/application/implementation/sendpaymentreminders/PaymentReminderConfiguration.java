package ch.admin.bazg.prezius.billing.application.implementation.sendpaymentreminders;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("payment-reminder")
record PaymentReminderConfiguration(int leadTimeDays) {
}
