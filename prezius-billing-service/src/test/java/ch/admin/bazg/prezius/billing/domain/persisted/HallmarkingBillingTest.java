package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.common.generators.AdditionalBillingCostsGenerator;
import ch.admin.bazg.prezius.billing.common.generators.BillingGenerator;
import ch.admin.bazg.prezius.billing.common.generators.BillingPositionGenerator;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AdditionalHallmarkingBillingCosts;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HallmarkingBillingTest {

    private final AdditionalBillingCostsGenerator additionalCostsGenerator = new AdditionalBillingCostsGenerator();
    private final BillingPositionGenerator billingPositionGenerator = new BillingPositionGenerator();

    @Test
    void createNew_whenValidParams_thenCreateBilling() {
        final AdditionalHallmarkingBillingCosts additionalCosts = additionalCostsGenerator.generateForHallmarking();
        final Vat vat = new Vat();
        final List<HallmarkingBillingPosition> billingPositions = List.of();

        final HallmarkingBilling newBilling = HallmarkingBilling.createNew(
                additionalCosts, BigDecimal.ONE,
                BigDecimal.TEN, vat,
                billingPositions);

        assertThat(newBilling.getBillingType()).isEqualTo(Billing.BillingType.HALLMARKING_ORDER);
        assertThat(newBilling.getInvoiceItem()).isNull();
        assertThat(newBilling.getId()).isNull();
        assertThat(newBilling.getHallmarkingPositions()).isEqualTo(billingPositions);
        assertThat(newBilling.getAcceptanceCosts()).isEqualByComparingTo(additionalCosts.acceptanceCosts());
        assertThat(newBilling.getShippingCosts()).isEqualByComparingTo(additionalCosts.shippingCosts());
        assertThat(newBilling.getOnSiteControlHallmarkingCosts()).isEqualByComparingTo(additionalCosts.onSiteControlHallmarkingCosts());
        assertThat(newBilling.getOnSiteTransferCosts()).isEqualByComparingTo(additionalCosts.onSiteTransferCosts());
        assertThat(newBilling.getTransferCosts()).isEqualByComparingTo(additionalCosts.transferCosts());
        assertThat(newBilling.getPackingCosts()).isEqualByComparingTo(additionalCosts.packingCosts());
        assertThat(newBilling.getComplaintControlCosts()).isEqualByComparingTo(additionalCosts.complaintControlCosts());
        assertThat(newBilling.getAdditionalContractCosts()).isEqualByComparingTo(additionalCosts.additionalContractCosts());
        assertThat(newBilling.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(newBilling.getTotalCostWithVat()).isEqualTo(BigDecimal.TEN);
        assertThat(newBilling.getVat()).isEqualTo(vat);
    }

    @Test
    void givenAllHallmarkingCosts_whenToCancellationPositions_thenKeepEachAmountAndZeroItsReplacement() {
        final HallmarkingBilling billing = BillingGenerator.generateForHallmarking(b -> b
                .hallmarkingPositions(List.of(
                        billingPositionGenerator.generateForHallmarking(p -> p.price(BigDecimal.TEN)),
                        billingPositionGenerator.generateForHallmarking(p -> p.price(BigDecimal.valueOf(20)))))
                .acceptanceCosts(BigDecimal.ONE)
                .onSiteControlHallmarkingCosts(BigDecimal.TWO)
                .onSiteTransferCosts(BigDecimal.valueOf(3))
                .transferCosts(BigDecimal.valueOf(4))
                .complaintControlCosts(BigDecimal.valueOf(5))
                .additionalContractCosts(BigDecimal.valueOf(6))
                .packingCosts(BigDecimal.valueOf(7))
                .shippingCosts(BigDecimal.valueOf(8)));

        assertThat(billing.toCancellationPositions()).containsExactly(
                new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.TEN, BigDecimal.ZERO),
                new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.valueOf(20), BigDecimal.ZERO),
                new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.ONE, BigDecimal.ZERO),
                new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.TWO, BigDecimal.ZERO),
                new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.valueOf(3), BigDecimal.ZERO),
                new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.valueOf(4), BigDecimal.ZERO),
                new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.valueOf(5), BigDecimal.ZERO),
                new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.valueOf(6), BigDecimal.ZERO),
                new UpdatedPosition(FeeRubric.OTHER_SERVICES_NO_VAT, BigDecimal.valueOf(7), BigDecimal.ZERO),
                new UpdatedPosition(FeeRubric.SHIPPING_FEES_NO_VAT, BigDecimal.valueOf(8), BigDecimal.ZERO));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "0.00"})
    void givenAbsentSupplementaryCosts_whenToCancellationPositions_thenRetainZeroPrimaryPositions(final BigDecimal optionalAmount) {
        final HallmarkingBilling billing = BillingGenerator.generateForHallmarking().toBuilder()
                .hallmarkingPositions(List.of(
                        billingPositionGenerator.generateForHallmarking(p -> p.price(BigDecimal.ZERO))))
                .acceptanceCosts(optionalAmount)
                .onSiteControlHallmarkingCosts(optionalAmount)
                .onSiteTransferCosts(optionalAmount)
                .transferCosts(optionalAmount)
                .complaintControlCosts(optionalAmount)
                .additionalContractCosts(optionalAmount)
                .packingCosts(optionalAmount)
                .shippingCosts(optionalAmount)
                .build();

        assertThat(billing.toCancellationPositions()).containsExactly(
                new UpdatedPosition(FeeRubric.HALLMARKING, BigDecimal.ZERO, BigDecimal.ZERO));
        assertThat(billing.toBuilder().hallmarkingPositions(null).build().toCancellationPositions()).isEmpty();
    }

}