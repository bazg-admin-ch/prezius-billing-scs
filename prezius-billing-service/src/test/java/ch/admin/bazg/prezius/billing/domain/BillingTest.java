package ch.admin.bazg.prezius.billing.domain;

import ch.admin.bazg.prezius.billing.domain.persisted.BillingPosition;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BillingTest {

    @Test
    void getTypeSpecificCosts() {
        final var exampleCosts = BigDecimal.valueOf(45.4);
        final var packingCosts = BigDecimal.valueOf(1.1);
        final var shippingCosts = BigDecimal.valueOf(2.2);
        final var totalCostsNoVat = exampleCosts.add(packingCosts).add(shippingCosts);
        final var billing = new ExampleBilling(exampleCosts, packingCosts, shippingCosts, totalCostsNoVat);

        assertThat(billing.getTypeSpecificCosts()).isEqualTo(exampleCosts);
    }

    static class ExampleBilling extends Billing {

        private final BigDecimal exampleCosts;

        public ExampleBilling(
                final BigDecimal exampleCosts,
                final BigDecimal packingCosts,
                final BigDecimal shippingCosts,
                final BigDecimal totalCostsNoVat
                             ) {
            super();
            this.exampleCosts = exampleCosts;
            super.packingCosts = packingCosts;
            super.shippingCosts = shippingCosts;
            super.totalCostNoVat = totalCostsNoVat;
        }

        @Override
        public List<BillingPosition> getBillingPositions() {
            return List.of();
        }

        @Override
        public List<ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition> toCancellationPositions() {
            return List.of();
        }
    }
}