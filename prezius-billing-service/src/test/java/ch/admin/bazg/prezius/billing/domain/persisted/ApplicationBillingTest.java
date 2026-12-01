package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationBillingTest {

    @Test
    void createNew_whenValidParams_thenCreateBilling() {
        final var registrationCosts = BigDecimal.TEN;
        final Vat vat = new Vat();
        final var totalCostNoVat = BigDecimal.valueOf(100);
        final var totalCostWithVat = BigDecimal.valueOf(110);

        final ApplicationBilling newBilling = ApplicationBilling.createNew(
                LicenceType.INDIVIDUAL_MELTERS_LICENCE,
                registrationCosts,
                FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE,
                totalCostNoVat,
                totalCostWithVat,
                vat);

        assertThat(newBilling.getBillingType()).isEqualTo(Billing.BillingType.APPLICATION);
        assertThat(newBilling.getInvoiceItem()).isNull();
        assertThat(newBilling.getId()).isNull();
        assertThat(newBilling.getRegistrationDetailType()).isEqualTo(LicenceType.INDIVIDUAL_MELTERS_LICENCE);
        assertThat(newBilling.getRegistrationCosts()).isEqualByComparingTo(registrationCosts);
        assertThat(newBilling.getRegistrationFeeRubric()).isEqualTo(FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE);
        assertThat(newBilling.getShippingCosts()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(newBilling.getPackingCosts()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(newBilling.getTotalCostNoVat()).isEqualByComparingTo(totalCostNoVat);
        assertThat(newBilling.getTotalCostWithVat()).isEqualTo(totalCostWithVat);
        assertThat(newBilling.getVat()).isEqualTo(vat);
    }

    @Test
    void getBillingPositions_whenCalled_thenReturnEmptyList() {
        final var applicationBilling = new ApplicationBilling();

        final var billingPositions = applicationBilling.getBillingPositions();

        assertThat(billingPositions).isEmpty();
    }

    @Test
    void builder_whenUsed_thenCreateInstance() {
        final var applicationBilling = ApplicationBilling.builder()
                .registrationDetailType(LicenceType.INDIVIDUAL_MELTERS_LICENCE)
                .registrationCosts(BigDecimal.TEN)
                .registrationFeeRubric(FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE)
                .shippingCosts(BigDecimal.ONE)
                .packingCosts(BigDecimal.ONE)
                .totalCostNoVat(BigDecimal.valueOf(100))
                .totalCostWithVat(BigDecimal.valueOf(110))
                .build();

        assertThat(applicationBilling.getRegistrationDetailType()).isEqualTo(LicenceType.INDIVIDUAL_MELTERS_LICENCE);
        assertThat(applicationBilling.getRegistrationCosts()).isEqualByComparingTo(BigDecimal.TEN);
        assertThat(applicationBilling.getRegistrationFeeRubric()).isEqualTo(FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE);
        assertThat(applicationBilling.getShippingCosts()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(applicationBilling.getPackingCosts()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(applicationBilling.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.valueOf(100));
        assertThat(applicationBilling.getTotalCostWithVat()).isEqualByComparingTo(BigDecimal.valueOf(110));
    }

    @Test
    void toCancellationPositions_whenRubricAndTotalCostPresent_thenReturnZeroedUpdatedPosition() {
        final var applicationBilling = ApplicationBilling.builder()
                .registrationFeeRubric(FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE)
                .totalCostWithVat(new BigDecimal("110.00"))
                .build();

        final List<UpdatedPosition> result = applicationBilling.toCancellationPositions();

        assertThat(result).containsExactly(
                new UpdatedPosition(FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE, new BigDecimal("110.00"), BigDecimal.ZERO)
        );
    }

    @Test
    void toCancellationPositions_whenRubricIsNull_thenReturnEmptyList() {
        final var applicationBilling = ApplicationBilling.builder()
                .registrationFeeRubric(null)
                .totalCostWithVat(new BigDecimal("110.00"))
                .build();

        assertThat(applicationBilling.toCancellationPositions()).isEmpty();
    }

    @Test
    void toCancellationPositions_whenTotalCostWithVatIsNull_thenReturnEmptyList() {
        final var applicationBilling = ApplicationBilling.builder()
                .registrationFeeRubric(FeeRubric.REGISTRATION_RENEWAL_MELTERS_LICENCE)
                .totalCostWithVat(null)
                .build();

        assertThat(applicationBilling.toCancellationPositions()).isEmpty();
    }

}