package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ManualBillingTest {

    @Test
    void createNew_whenValidParams_thenCreateBilling() {
        final var position = ManualBillingPosition.createNew(1, FeeRubric.OTHER_SERVICES_NO_VAT, BigDecimal.TEN);
        final List<ManualBillingPosition> billingPositions = List.of(position);
        final var totalCostNoVat = BigDecimal.ONE;
        final var totalCostWithVat = BigDecimal.TEN;
        final Vat vat = new Vat();

        final ManualBilling newBilling = ManualBilling.createNew(billingPositions, totalCostNoVat, totalCostWithVat, vat);

        assertThat(newBilling.getBillingType()).isEqualTo(Billing.BillingType.MANUAL);
        assertThat(newBilling.getInvoiceItem()).isNull();
        assertThat(newBilling.getId()).isNull();
        assertThat(newBilling.getManualBillingPositions()).isEqualTo(billingPositions);
        assertThat(newBilling.getTotalCostNoVat()).isEqualByComparingTo(totalCostNoVat);
        assertThat(newBilling.getTotalCostWithVat()).isEqualTo(totalCostWithVat);
        assertThat(newBilling.getVat()).isEqualTo(vat);
    }

    @Test
    void getBillingPositions_whenCalled_thenReturnPositionsCastToBillingPosition() {
        final var position = ManualBillingPosition.createNew(1, FeeRubric.OTHER_SERVICES_NO_VAT, BigDecimal.TEN);
        final List<ManualBillingPosition> billingPositions = List.of(position);

        final ManualBilling billing = ManualBilling.createNew(billingPositions, BigDecimal.ONE, BigDecimal.TEN, new Vat());

        assertThat(billing.getBillingPositions()).containsExactlyElementsOf(billingPositions);
    }

    @Test
    void builder_whenUsed_thenCreateInstance() {
        final var position = ManualBillingPosition.createNew(1, FeeRubric.OTHER_SERVICES_NO_VAT, BigDecimal.TEN);
        final List<ManualBillingPosition> billingPositions = List.of(position);

        final ManualBilling billing = ManualBilling.builder()
                .manualBillingPositions(billingPositions)
                .build();

        assertThat(billing.getManualBillingPositions()).isEqualTo(billingPositions);
    }

    @Test
    void toCancellationPositions_whenPositionsPresent_thenReturnZeroedUpdatedPositions() {
        final var position1 = ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, new BigDecimal("100.00"));
        final var position2 = ManualBillingPosition.createNew(2, FeeRubric.OTHER_SERVICES_WITH_VAT, new BigDecimal("108.10"));
        final ManualBilling billing = ManualBilling.createNew(
                List.of(position1, position2), new BigDecimal("200.00"), new BigDecimal("208.10"), new Vat());

        final List<UpdatedPosition> result = billing.toCancellationPositions();

        assertThat(result).containsExactly(
                new UpdatedPosition(FeeRubric.HALLMARKING, new BigDecimal("100.00"), BigDecimal.ZERO),
                new UpdatedPosition(FeeRubric.OTHER_SERVICES_WITH_VAT, new BigDecimal("108.10"), BigDecimal.ZERO)
        );
    }

    @Test
    void toCancellationPositions_whenPositionsNull_thenReturnEmptyList() {
        final ManualBilling billing = ManualBilling.builder()
                .manualBillingPositions(null)
                .build();

        final List<UpdatedPosition> result = billing.toCancellationPositions();

        assertThat(result).isEmpty();
    }

    @Test
    void givenImmutablePositionsList_whenAddingPosition_thenAppendPositionAndSetBillingReference() {
        final var existingPosition = ManualBillingPosition.createNew(1, FeeRubric.HALLMARKING, new BigDecimal("100.00"));
        final var newPosition = ManualBillingPosition.createNew(2, FeeRubric.OTHER_SERVICES_NO_VAT, new BigDecimal("50.00"));
        final ManualBilling billing = ManualBilling.createNew(
                List.of(existingPosition), new BigDecimal("100.00"), new BigDecimal("100.00"), Vat.zeroVat());

        billing.addPosition(newPosition);

        assertThat(billing.getManualBillingPositions()).containsExactly(existingPosition, newPosition);
        assertThat(newPosition.getBilling()).isSameAs(billing);
    }

}
