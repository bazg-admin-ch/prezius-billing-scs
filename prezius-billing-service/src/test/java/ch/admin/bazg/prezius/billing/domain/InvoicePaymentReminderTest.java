package ch.admin.bazg.prezius.billing.domain;

import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.common.domain.order.ControlOffice;
import lombok.Cleanup;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InvoicePaymentReminderTest {

    @Test
    void recordPaymentReminderSent_shouldSetTimestamp() {
        // Arrange
        final LocalDateTime fixedTime = LocalDateTime.now();
        @Cleanup
        final MockedStatic<LocalDateTime> mockedStatic = Mockito.mockStatic(LocalDateTime.class, Mockito.CALLS_REAL_METHODS);
        mockedStatic.when(LocalDateTime::now).thenReturn(fixedTime);
        final Invoice invoice = Invoice.createNewForOrder(
                true, "BP-12345", null,
                ControlOffice.BAZG, List.of(InvoiceItemGenerator.generateForHallmarking())
        );
        assertThat(invoice.getPaymentReminderSentAt()).isNull();

        // Act
        invoice.recordPaymentReminderSent();

        // Assert
        assertThat(invoice.getPaymentReminderSentAt())
                .isNotNull()
                .isEqualTo(fixedTime);
    }

    @Test
    void recordPaymentReminderSent_canBeCalledMultipleTimes() {
        final Invoice invoice = Invoice.createNewForOrder(
                true, "BP-12345", null,
                ControlOffice.BAZG, List.of(InvoiceItemGenerator.generateForHallmarking())
        );
        @Cleanup
        final MockedStatic<LocalDateTime> mockedStatic = Mockito.mockStatic(LocalDateTime.class, Mockito.CALLS_REAL_METHODS);
        final LocalDateTime firstTime = LocalDateTime.now();
        final LocalDateTime secondTime = LocalDateTime.now().plusMinutes(10);

        // First call
        mockedStatic.when(LocalDateTime::now).thenReturn(firstTime);
        invoice.recordPaymentReminderSent();
        final LocalDateTime firstTimestamp = invoice.getPaymentReminderSentAt();
        assertThat(firstTimestamp).isEqualTo(firstTime);
        mockedStatic.clearInvocations();
        // Second call
        mockedStatic.when(LocalDateTime::now).thenReturn(secondTime);
        invoice.recordPaymentReminderSent();
        final LocalDateTime secondTimestamp = invoice.getPaymentReminderSentAt();

        assertThat(secondTimestamp)
                .isNotNull()
                .isEqualTo(secondTime)
                .isAfter(firstTimestamp);
    }
}

