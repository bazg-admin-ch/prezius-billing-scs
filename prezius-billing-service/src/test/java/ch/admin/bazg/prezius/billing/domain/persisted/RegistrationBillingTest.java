package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RegistrationBillingTest {

    @Test
    void createNew_whenValidParams_thenCreateBilling() {
        final var surveillanceCosts = BigDecimal.valueOf(2000);
        final var vat = Vat.zeroVat();

        final RegistrationBilling newBilling = RegistrationBilling.createNew(
                LicenceType.PURCHASE_REGISTRATION,
                surveillanceCosts,
                FeeRubric.PURCHASE_MELTING_GOODS,
                surveillanceCosts,
                surveillanceCosts,
                vat);

        assertThat(newBilling.getBillingType()).isEqualTo(Billing.BillingType.REGISTRATION);
        assertThat(newBilling.getInvoiceItem()).isNull();
        assertThat(newBilling.getId()).isNull();
        assertThat(newBilling.getRegistrationDetailType()).isEqualTo(LicenceType.PURCHASE_REGISTRATION);
        assertThat(newBilling.getSurveillanceCosts()).isEqualByComparingTo(surveillanceCosts);
        assertThat(newBilling.getSurveillanceFeeRubric()).isEqualTo(FeeRubric.PURCHASE_MELTING_GOODS);
        assertThat(newBilling.getShippingCosts()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(newBilling.getPackingCosts()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(newBilling.getTotalCostNoVat()).isEqualByComparingTo(surveillanceCosts);
        assertThat(newBilling.getTotalCostWithVat()).isEqualByComparingTo(surveillanceCosts);
        assertThat(newBilling.getVat()).isEqualTo(vat);
    }

    @Test
    void getBillingPositions_whenCalled_thenReturnEmptyList() {
        final var registrationBilling = new RegistrationBilling();

        final var billingPositions = registrationBilling.getBillingPositions();

        assertThat(billingPositions).isEmpty();
    }

    @Test
    void builder_whenUsed_thenCreateInstance() {
        final var registrationBilling = RegistrationBilling.builder()
                .registrationDetailType(LicenceType.PURCHASE_REGISTRATION)
                .surveillanceCosts(BigDecimal.TEN)
                .surveillanceFeeRubric(FeeRubric.PURCHASE_MELTING_GOODS)
                .shippingCosts(BigDecimal.ONE)
                .packingCosts(BigDecimal.ONE)
                .totalCostNoVat(BigDecimal.valueOf(100))
                .totalCostWithVat(BigDecimal.valueOf(110))
                .build();

        assertThat(registrationBilling.getRegistrationDetailType()).isEqualTo(LicenceType.PURCHASE_REGISTRATION);
        assertThat(registrationBilling.getSurveillanceCosts()).isEqualByComparingTo(BigDecimal.TEN);
        assertThat(registrationBilling.getSurveillanceFeeRubric()).isEqualTo(FeeRubric.PURCHASE_MELTING_GOODS);
        assertThat(registrationBilling.getShippingCosts()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(registrationBilling.getPackingCosts()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(registrationBilling.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(100));
        assertThat(registrationBilling.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.valueOf(110));
    }

    @Test
    void toCancellationPositions_whenRubricAndTotalCostPresent_thenReturnZeroedUpdatedPosition() {
        final var registrationBilling = RegistrationBilling.builder()
                .surveillanceFeeRubric(FeeRubric.PURCHASE_MELTING_GOODS)
                .totalCostWithVat(new BigDecimal("2000.00"))
                .build();

        final List<UpdatedPosition> result = registrationBilling.toCancellationPositions();

        assertThat(result).containsExactly(
                new UpdatedPosition(FeeRubric.PURCHASE_MELTING_GOODS, new BigDecimal("2000.00"), BigDecimal.ZERO)
        );
    }

    @Test
    void toCancellationPositions_whenRubricIsNull_thenReturnEmptyList() {
        final var registrationBilling = RegistrationBilling.builder()
                .surveillanceFeeRubric(null)
                .totalCostWithVat(new BigDecimal("2000.00"))
                .build();

        assertThat(registrationBilling.toCancellationPositions()).isEmpty();
    }

    @Test
    void toCancellationPositions_whenTotalCostWithVatIsNull_thenReturnEmptyList() {
        final var registrationBilling = RegistrationBilling.builder()
                .surveillanceFeeRubric(FeeRubric.PURCHASE_MELTING_GOODS)
                .totalCostWithVat(null)
                .build();

        assertThat(registrationBilling.toCancellationPositions()).isEmpty();
    }
}
