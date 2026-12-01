package ch.admin.bazg.prezius.billing.domain.domainservice.manualbilling;

import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static ch.admin.bazg.prezius.billing.domain.persisted.Vat.STANDARD_VAT;
import static org.assertj.core.api.Assertions.assertThat;

class ManualBillingCalculationServiceTest {

    private final BusinessPartnerGenerator businessPartnerGenerator = new BusinessPartnerGenerator();

    @Test
    void calculate_whenSwissBusinessPartnerWithMixedPositions_thenApplyVatOnlyToVatSubjectPositions() {
        final var businessPartner = businessPartnerGenerator.generate();
        final var vatSubjectPosition = ManualBillingCalculationService.calculate(FeeRubric.OTHER_SERVICES_WITH_VAT, new BigDecimal("100.00"), businessPartner);
        final var noVatPosition = ManualBillingCalculationService.calculate(FeeRubric.HALLMARKING, new BigDecimal("50.00"), businessPartner);

        final var result = ManualBillingCalculationService.calculate(List.of(vatSubjectPosition, noVatPosition));

        assertThat(result.getBillingType()).isEqualTo(Billing.BillingType.MANUAL);
        assertThat(result.getId()).isNull();
        assertThat(result.getInvoiceItem()).isNull();
        assertThat(result.getManualBillingPositions()).containsExactly(vatSubjectPosition, noVatPosition);
        assertThat(result.getTotalCostNoVat()).isEqualByComparingTo(new BigDecimal("150.00"));
        assertThat(result.getVat().getVatSubjectAmount()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(result.getVat().getVatPercent()).isEqualByComparingTo(STANDARD_VAT);
        assertThat(result.getVat().getVatAmount()).isEqualByComparingTo(new BigDecimal("8.10"));
        assertThat(result.getTotalCostWithVat()).isEqualByComparingTo(new BigDecimal("158.10"));
    }

    @Test
    void calculate_whenForeignBusinessPartner_thenNoVatApplied() {
        final var businessPartner = businessPartnerGenerator.generate(bp -> bp.addressCountry("DE"));
        final var vatSubjectPosition = ManualBillingCalculationService.calculate(FeeRubric.OTHER_SERVICES_WITH_VAT, new BigDecimal("100.00"), businessPartner);

        final var result = ManualBillingCalculationService.calculate(List.of(vatSubjectPosition));

        assertThat(result.getTotalCostNoVat()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(result.getVat().getVatSubjectAmount()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(result.getVat().getVatPercent()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.getVat().getVatAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.getTotalCostWithVat()).isEqualByComparingTo(new BigDecimal("100.00"));
    }

    @Test
    void calculate_whenAllPositionsHaveNoVat_thenNoVatAmountApplied() {
        final var businessPartner = businessPartnerGenerator.generate();
        final var noVatPosition = ManualBillingCalculationService.calculate(FeeRubric.HALLMARKING, new BigDecimal("50.00"), businessPartner);

        final var result = ManualBillingCalculationService.calculate(List.of(noVatPosition));

        assertThat(result.getTotalCostNoVat()).isEqualByComparingTo(new BigDecimal("50.00"));
        assertThat(result.getVat().getVatSubjectAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.getVat().getVatPercent()).isEqualByComparingTo(STANDARD_VAT);
        assertThat(result.getVat().getVatAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.getTotalCostWithVat()).isEqualByComparingTo(new BigDecimal("50.00"));
    }

    @Test
    void calculate_whenMultiplePositionWithVat_thenVatAmountsAreAggregated() {
        final var businessPartner = businessPartnerGenerator.generate();
        final var firstPosition = ManualBillingCalculationService.calculate(FeeRubric.OTHER_SERVICES_WITH_VAT, new BigDecimal("100.00"), businessPartner);
        final var secondPosition = ManualBillingCalculationService.calculate(FeeRubric.SHIPPING_FEES_WITH_VAT, new BigDecimal("200.00"), businessPartner);

        final var result = ManualBillingCalculationService.calculate(List.of(firstPosition, secondPosition));

        assertThat(result.getTotalCostNoVat()).isEqualByComparingTo(new BigDecimal("300.00"));
        assertThat(result.getVat().getVatSubjectAmount()).isEqualByComparingTo(new BigDecimal("300.00"));
        assertThat(result.getVat().getVatPercent()).isEqualByComparingTo(STANDARD_VAT);
        assertThat(result.getVat().getVatAmount()).isEqualByComparingTo(new BigDecimal("24.30"));
        assertThat(result.getTotalCostWithVat()).isEqualByComparingTo(new BigDecimal("324.30"));
    }

    @Test
    void calculate_whenLiechtensteinPartner_thenStandardVatApplied() {
        final var businessPartner = businessPartnerGenerator.generate(bp -> bp.addressCountry("LI"));
        final var vatSubjectPosition = ManualBillingCalculationService.calculate(FeeRubric.OTHER_SERVICES_WITH_VAT, new BigDecimal("100.00"), businessPartner);

        final var result = ManualBillingCalculationService.calculate(List.of(vatSubjectPosition));

        assertThat(result.getVat().getVatSubjectAmount()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(result.getVat().getVatPercent()).isEqualByComparingTo(STANDARD_VAT);
        assertThat(result.getVat().getVatAmount()).isEqualByComparingTo(new BigDecimal("8.10"));
        assertThat(result.getTotalCostWithVat()).isEqualByComparingTo(new BigDecimal("108.10"));
    }

    @Test
    void calculatePosition_whenSwissPartnerWithVatFeeRubric_thenVatApplied() {
        final var businessPartner = businessPartnerGenerator.generate();

        final var result = ManualBillingCalculationService.calculate(FeeRubric.OTHER_SERVICES_WITH_VAT, new BigDecimal("100.00"), businessPartner);

        assertThat(result.getFeeRubric()).isEqualTo(FeeRubric.OTHER_SERVICES_WITH_VAT);
        assertThat(result.getCostNoVat()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(result.getCostWithVat()).isEqualByComparingTo(new BigDecimal("108.10"));
        assertThat(result.getVat().getVatSubjectAmount()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(result.getVat().getVatPercent()).isEqualByComparingTo(STANDARD_VAT);
        assertThat(result.getVat().getVatAmount()).isEqualByComparingTo(new BigDecimal("8.10"));
    }

    @Test
    void calculatePosition_whenSwissPartnerWithNoVatFeeRubric_thenZeroVat() {
        final var businessPartner = businessPartnerGenerator.generate();

        final var result = ManualBillingCalculationService.calculate(FeeRubric.HALLMARKING, new BigDecimal("50.00"), businessPartner);

        assertThat(result.getFeeRubric()).isEqualTo(FeeRubric.HALLMARKING);
        assertThat(result.getCostNoVat()).isEqualByComparingTo(new BigDecimal("50.00"));
        assertThat(result.getCostWithVat()).isEqualByComparingTo(new BigDecimal("50.00"));
        assertThat(result.getVat().getVatSubjectAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.getVat().getVatPercent()).isEqualByComparingTo(STANDARD_VAT);
        assertThat(result.getVat().getVatAmount()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void calculatePosition_whenForeignPartnerWithVatFeeRubric_thenZeroVatAmount() {
        final var businessPartner = businessPartnerGenerator.generate(bp -> bp.addressCountry("DE"));

        final var result = ManualBillingCalculationService.calculate(FeeRubric.OTHER_SERVICES_WITH_VAT, new BigDecimal("100.00"), businessPartner);

        assertThat(result.getCostNoVat()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(result.getCostWithVat()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(result.getVat().getVatSubjectAmount()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(result.getVat().getVatPercent()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.getVat().getVatAmount()).isEqualByComparingTo(BigDecimal.ZERO);
    }

}
