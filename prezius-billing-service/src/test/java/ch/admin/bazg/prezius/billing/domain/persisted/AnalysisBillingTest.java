package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.common.generators.AdditionalBillingCostsGenerator;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.valueobjects.UpdatedPosition;
import ch.admin.bazg.prezius.common.domain.order.Metal;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AnalysisBillingTest {

    private final AdditionalBillingCostsGenerator additionalCostsGenerator = new AdditionalBillingCostsGenerator();

    @Test
    void createNew_whenValidParams_thenCreateBilling() {
        final var additionalCosts = additionalCostsGenerator.generateForAnalysis();
        final Vat vat = new Vat();
        final List<AnalysisBillingPosition> billingPositions = List.of();
        final var analysisType = AnalysisType.CONFORMITY_EVALUATION;
        final var analysisOption = AnalysisOption.CLEAN_SOLUTION;
        final var arbitraryAnalysisNeeded = true;
        final var clientReference = "ref";
        final var metals = List.of(Metal.SILVER, Metal.PALLADIUM);

        final AnalysisBilling newBilling = AnalysisBilling.createNew(
                analysisType, analysisOption, arbitraryAnalysisNeeded,
                clientReference, metals,
                additionalCosts, BigDecimal.ONE,
                BigDecimal.TEN, vat,
                billingPositions);

        assertThat(newBilling.getBillingType()).isEqualTo(Billing.BillingType.ANALYSIS_ORDER);
        assertThat(newBilling.getInvoiceItem()).isNull();
        assertThat(newBilling.getId()).isNull();
        assertThat(newBilling.getAnalysisPositions()).isEqualTo(billingPositions);
        assertThat(newBilling.getAnalysisType()).isEqualTo(analysisType);
        assertThat(newBilling.getAnalysisOption()).isEqualTo(analysisOption);
        assertThat(newBilling.isArbitraryAnalysisNeeded()).isEqualTo(arbitraryAnalysisNeeded);
        assertThat(newBilling.getClientReference()).isEqualTo(clientReference);
        assertThat(newBilling.getMetals()).isEqualTo(metals);
        assertThat(newBilling.getShippingCosts()).isEqualByComparingTo(additionalCosts.shippingCosts());
        assertThat(newBilling.getPackingCosts()).isEqualByComparingTo(additionalCosts.packingCosts());
        assertThat(newBilling.getTotalCostNoVat()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(newBilling.getTotalCostWithVat()).isEqualTo(BigDecimal.TEN);
        assertThat(newBilling.getVat()).isEqualTo(vat);
    }

    @Test
    void givenVat_whenToCancellationPositions_thenConvertAmountsWithVatAndSetWithVatRubrics() {
        final AnalysisBillingPosition position = AnalysisBillingPosition.builder()
                .price(new BigDecimal("100.00"))
                .build();
        final Vat vat = new Vat(new BigDecimal("130.00"), new BigDecimal("8.10"), new BigDecimal("10.53"));
        final AnalysisBilling billing = AnalysisBilling.builder()
                .analysisPositions(List.of(position))
                .packingCosts(new BigDecimal("20.00"))
                .shippingCosts(new BigDecimal("10.00"))
                .vat(vat)
                .build();

        final List<UpdatedPosition> positions = billing.toCancellationPositions();

        assertThat(positions).hasSize(3);
        assertThat(positions.get(0).feeRubric()).isEqualTo(FeeRubric.ANALYSIS_AND_EXPERTISE_WITH_VAT);
        assertThat(positions.get(0).previousAmountWithVat()).isEqualByComparingTo(new BigDecimal("108.10"));
        assertThat(positions.get(0).newAmountWithVat()).isEqualByComparingTo(BigDecimal.ZERO);

        assertThat(positions.get(1).feeRubric()).isEqualTo(FeeRubric.OTHER_SERVICES_WITH_VAT);
        assertThat(positions.get(1).previousAmountWithVat()).isEqualByComparingTo(new BigDecimal("21.62"));
        assertThat(positions.get(1).newAmountWithVat()).isEqualByComparingTo(BigDecimal.ZERO);

        assertThat(positions.get(2).feeRubric()).isEqualTo(FeeRubric.SHIPPING_FEES_WITH_VAT);
        assertThat(positions.get(2).previousAmountWithVat()).isEqualByComparingTo(new BigDecimal("10.81"));
        assertThat(positions.get(2).newAmountWithVat()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void givenNoVat_whenToCancellationPositions_thenKeepNetAmountsAndSetNoVatRubrics() {
        final AnalysisBillingPosition position = AnalysisBillingPosition.builder()
                .price(new BigDecimal("100.00"))
                .build();
        final Vat vat = Vat.zeroVat();
        final AnalysisBilling billing = AnalysisBilling.builder()
                .analysisPositions(List.of(position))
                .packingCosts(new BigDecimal("20.00"))
                .shippingCosts(new BigDecimal("10.00"))
                .vat(vat)
                .build();

        final List<UpdatedPosition> positions = billing.toCancellationPositions();

        assertThat(positions).hasSize(3);
        assertThat(positions.get(0).feeRubric()).isEqualTo(FeeRubric.ANALYSIS_AND_EXPERTISE_NO_VAT);
        assertThat(positions.get(0).previousAmountWithVat()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(positions.get(0).newAmountWithVat()).isEqualByComparingTo(BigDecimal.ZERO);

        assertThat(positions.get(1).feeRubric()).isEqualTo(FeeRubric.OTHER_SERVICES_NO_VAT);
        assertThat(positions.get(1).previousAmountWithVat()).isEqualByComparingTo(new BigDecimal("20.00"));
        assertThat(positions.get(1).newAmountWithVat()).isEqualByComparingTo(BigDecimal.ZERO);

        assertThat(positions.get(2).feeRubric()).isEqualTo(FeeRubric.SHIPPING_FEES_NO_VAT);
        assertThat(positions.get(2).previousAmountWithVat()).isEqualByComparingTo(new BigDecimal("10.00"));
        assertThat(positions.get(2).newAmountWithVat()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void givenNullVatAndNullListsAndZeroAdditionalCosts_whenToCancellationPositions_thenReturnEmptyList() {
        final AnalysisBilling billing = AnalysisBilling.builder()
                .analysisPositions(null)
                .packingCosts(BigDecimal.ZERO)
                .shippingCosts(BigDecimal.ZERO)
                .vat(null)
                .build();

        assertThat(billing.toCancellationPositions()).isEmpty();
    }

    @Test
    void givenVatWithNullPercentAndNullAdditionalCosts_whenToCancellationPositions_thenUseNoVatRubrics() {
        final AnalysisBillingPosition positionWithNullPrice = AnalysisBillingPosition.builder()
                .price(null)
                .build();
        final Vat vatWithNullPercent = new Vat(new BigDecimal("100.00"), null, BigDecimal.ZERO);
        final AnalysisBilling billing = AnalysisBilling.builder()
                .analysisPositions(List.of(positionWithNullPrice))
                .packingCosts(null)
                .shippingCosts(null)
                .vat(vatWithNullPercent)
                .build();

        final List<UpdatedPosition> positions = billing.toCancellationPositions();

        assertThat(positions).hasSize(1);
        assertThat(positions.getFirst().feeRubric()).isEqualTo(FeeRubric.ANALYSIS_AND_EXPERTISE_NO_VAT);
        assertThat(positions.getFirst().previousAmountWithVat()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(positions.getFirst().newAmountWithVat()).isEqualByComparingTo(BigDecimal.ZERO);
    }

}