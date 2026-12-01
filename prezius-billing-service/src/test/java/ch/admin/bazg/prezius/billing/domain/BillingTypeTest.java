package ch.admin.bazg.prezius.billing.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BillingTypeTest {

    @Test
    void getTypeSpecificCosts() {
        assertThat(Billing.BillingType.findAllByBillableKind(BillableKind.ORDER))
                .hasSize(2)
                .contains(Billing.BillingType.ANALYSIS_ORDER, Billing.BillingType.HALLMARKING_ORDER);
    }
}