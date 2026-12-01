package ch.admin.bazg.prezius.billing.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceStatusTest {

    @ParameterizedTest
    @CsvSource({
        "REQUESTED, SALES_ORDER_CREATED, true",
        "REQUESTED, CANCELED, false",
        "REQUESTED, REJECTED, true",
        "REJECTED, REJECTED, false",
        "REJECTED, SALES_ORDER_CREATED, false",
        "REJECTED, CANCELED, true",
        "REJECTED, PAID, false",
        "REJECTED, REQUESTED, true",
        "SALES_ORDER_CREATED, REJECTED, false",
        "PAID, REJECTED, false",
        "CANCELED, REJECTED, false",
        "REQUESTED, PAID, false",
        "SALES_ORDER_CREATED, REQUESTED, false",
        "SALES_ORDER_CREATED, CANCELED, true",
        "SALES_ORDER_CREATED, PAID, true",
        "CANCELED, REQUESTED, false",
        "CANCELED, SALES_ORDER_CREATED, false",
        "CANCELED, PAID, false",
        "PAID, REQUESTED, false",
        "PAID, SALES_ORDER_CREATED, false",
        "PAID, CANCELED, true"
    })
    void testCanTransitionToStatus_whenCalled_thenReturnTrueIfAllowed(final InvoiceStatus originalStatus, final InvoiceStatus target, final boolean exepectedIsAllowed) {
        // When
        final boolean canTransition = originalStatus.canTransitionToStatus(target);

        // Then
        assertThat(canTransition).isEqualTo(exepectedIsAllowed);

    }

}