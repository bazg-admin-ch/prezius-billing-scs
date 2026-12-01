package ch.admin.bazg.prezius.billing.domain.persisted;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AnalysisBillingPositionTest {

    @Test
    void createNew_whenValidParams_thenCreateBilling() {
        final var positionNumber = 35;
        final var description = "desc123";
        final var totalPrice = BigDecimal.TEN;
        final var positionId = UUID.randomUUID();
        final AnalysisBillingPosition newBillingPosition = AnalysisBillingPosition.createNew(
                positionId, positionNumber, description, totalPrice);

        assertThat(newBillingPosition.getBilling()).isNull();
        assertThat(newBillingPosition.getId()).isNull();
        assertThat(newBillingPosition.getPositionId()).isEqualTo(positionId);
        assertThat(newBillingPosition.getPositionNumber()).isEqualTo(positionNumber);
        assertThat(newBillingPosition.getDescription()).isEqualTo(description);
        assertThat(newBillingPosition.getPrice()).isEqualTo(totalPrice);
    }

}
