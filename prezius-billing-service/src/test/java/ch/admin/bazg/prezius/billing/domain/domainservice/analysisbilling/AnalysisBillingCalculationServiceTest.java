package ch.admin.bazg.prezius.billing.domain.domainservice.analysisbilling;

import ch.admin.bazg.prezius.billing.common.generators.AnalysisOrderGenerator;
import ch.admin.bazg.prezius.billing.common.generators.AnalysisPositionGenerator;
import ch.admin.bazg.prezius.billing.common.generators.FeeGenerator;
import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AnalysisPositionInfo;
import ch.admin.bazg.prezius.common.domain.order.Metal;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisOption;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static ch.admin.bazg.prezius.billing.domain.persisted.Vat.STANDARD_VAT;
import static org.assertj.core.api.Assertions.assertThat;

class AnalysisBillingCalculationServiceTest {

    private final AnalysisPositionGenerator positionGenerator = new AnalysisPositionGenerator();
    private final AnalysisOrderGenerator orderGenerator = new AnalysisOrderGenerator();
    private final FeeGenerator feeGenerator = new FeeGenerator();
    private final BusinessPartnerGenerator businessPartnerGenerator = new BusinessPartnerGenerator();

    @Test
    void whenDeterminationOnMeltingPointWithThreeDifferentPositions_thenReturnBilling() {
        final var positionNoFeeHours = positionGenerator.generate(p -> p.number(1).deliveryCost(new BigDecimal("13.40")));
        final var positionWithFeeHours = positionGenerator.generate(p -> p.number(2).deliveryCost(new BigDecimal("4.50")));
        final var positionWithOverridePrice = positionGenerator.generate(p -> p.number(2).deliveryCost(new BigDecimal("5.00")));
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.DETERMINATION_ON_MELTING_POINT)
                .analysisOption(AnalysisOption.FUSED_LEAD_PATH)
                .arbitraryAnalysisNeeded(true)
                .positions(List.of(positionNoFeeHours, positionWithFeeHours, positionWithOverridePrice))
                .au(true)
                .pt(true));
        final var fee = feeGenerator.generateForAnalysis(f -> f.packingFeeHours(new BigDecimal("0.25")));
        final var positionInfoWithFeeHours = AnalysisPositionInfo.createWithoutOverridePrice(positionWithFeeHours, BigDecimal.ONE);
        final var positionInfoWithOverridePrice = new AnalysisPositionInfo(positionWithOverridePrice, BigDecimal.ONE, BigDecimal.valueOf(100.00));

        final var billing = AnalysisBillingCalculationService.calculate(order, fee, getBusinessPartner("CH"), List.of(positionInfoWithFeeHours, positionInfoWithOverridePrice));

        final var billingPosition1 = billing.getBillingPositions().get(0);
        final var billingPosition2 = billing.getBillingPositions().get(1);
        final var billingPosition3 = billing.getBillingPositions().get(2);
        assertThat(billing.getBillingType()).isEqualTo(Billing.BillingType.ANALYSIS_ORDER);
        assertThat(billing.getAnalysisType()).isEqualTo(AnalysisType.DETERMINATION_ON_MELTING_POINT);
        assertThat(billing.getAnalysisOption()).isEqualTo(AnalysisOption.FUSED_LEAD_PATH);
        assertThat(billing.isArbitraryAnalysisNeeded()).isTrue();
        assertThat(billing.getMetals()).isEqualTo(List.of(Metal.GOLD, Metal.PLATINUM));
        assertThat(billing.getTotalCostNoVat()).isEqualByComparingTo(new BigDecimal("2240.40"));
        assertThat(billing.getTotalCostWithVat()).isEqualByComparingTo(new BigDecimal("2421.87"));
        assertThat(billing.getVat().getVatSubjectAmount()).isEqualByComparingTo(new BigDecimal("2240.40"));
        assertThat(billing.getVat().getVatPercent()).isEqualByComparingTo(STANDARD_VAT);
        assertThat(billing.getVat().getVatAmount()).isEqualByComparingTo(new BigDecimal("181.47"));
        assertThat(billingPosition1.getPositionNumber()).isEqualTo(1);
        assertThat(billingPosition1.getPrice()).isEqualByComparingTo(new BigDecimal("980.00"));
        assertThat(billingPosition2.getPositionNumber()).isEqualTo(2);
        assertThat(billingPosition2.getPrice()).isEqualByComparingTo(new BigDecimal("1115.00"));
        assertThat(billingPosition3.getPrice()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(billing.getShippingCosts()).isEqualByComparingTo(new BigDecimal("22.90"));
        assertThat(billing.getPackingCosts()).isEqualByComparingTo(new BigDecimal("22.50"));
    }

    @Test
    void whenExpertiseOnFinishedGoods_thenReturnBilling() {
        final var position1 = positionGenerator.generate(p ->p
                .number(1)
                .deliveryCost(new BigDecimal("78.00")));
        final var position2 = positionGenerator.generate(p -> p
                .number(2)
                .deliveryCost(new BigDecimal("22.00")));
        final var analysisPositionInfos = List.of(
                AnalysisPositionInfo.createWithoutOverridePrice(position1, new BigDecimal("2.50")),
                AnalysisPositionInfo.createWithoutOverridePrice(position2, new BigDecimal("4.50"))
        );
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.EXPERTISE_ON_FINISHED_GOODS)
                .positions(List.of(position1, position2))
                .au(true)
                .ag(true));
        final var fee = feeGenerator.generateForAnalysis(); // No packingFee

        final var billing = AnalysisBillingCalculationService.calculate(
                order, fee, getBusinessPartner("CH"), analysisPositionInfos);

        final var billingPosition1 = billing.getBillingPositions().get(0);
        final var billingPosition2 = billing.getBillingPositions().get(1);
        assertThat(billing.getAnalysisType()).isEqualTo(AnalysisType.EXPERTISE_ON_FINISHED_GOODS);
        assertThat(billing.getAnalysisOption()).isNull();
        assertThat(billing.isArbitraryAnalysisNeeded()).isFalse();
        assertThat(billing.getMetals()).isEqualTo(List.of(Metal.GOLD, Metal.SILVER));
        assertThat(billing.getTotalCostNoVat()).isEqualTo(new BigDecimal("1045.00"));
        assertThat(billing.getTotalCostWithVat()).isEqualTo(new BigDecimal("1129.65"));
        assertThat(billing.getVat().getVatSubjectAmount()).isEqualTo(new BigDecimal("1045.00"));
        assertThat(billing.getVat().getVatPercent()).isEqualTo(new BigDecimal("8.10"));
        assertThat(billing.getVat().getVatAmount()).isEqualTo(new BigDecimal("84.65"));
        assertThat(billingPosition1.getPositionNumber()).isEqualTo(1);
        assertThat(billingPosition1.getPrice()).isEqualTo(new BigDecimal("337.50"));
        assertThat(billingPosition2.getPositionNumber()).isEqualTo(2);
        assertThat(billingPosition2.getPrice()).isEqualTo(new BigDecimal("607.50"));
        assertThat(billing.getShippingCosts()).isEqualTo(new BigDecimal("100.00"));
        assertThat(billing.getPackingCosts()).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void whenDeterminationOnMeltingPointAndBusinessPartnerNotFromChOrLi_thenReturnBillingWithZeroVat() {
        final var position1 = positionGenerator.generate(p -> p.number(1).deliveryCost(new BigDecimal("13.40")));
        final var position2 = positionGenerator.generate(p -> p.number(2).deliveryCost(new BigDecimal("4.50")));
        final var order = orderGenerator.generate(o -> o
                .analysisType(AnalysisType.DETERMINATION_ON_MELTING_POINT)
                .analysisOption(AnalysisOption.FUSED_LEAD_PATH)
                .arbitraryAnalysisNeeded(true)
                .positions(List.of(position1, position2))
                .au(true)
                .pt(true));
        final var fee = feeGenerator.generateForAnalysis(f -> f.packingFeeHours(new BigDecimal("0.25")));

        final var billing = AnalysisBillingCalculationService.calculate(order, fee, getBusinessPartner("DE"),null);

        final var billingPosition1 = billing.getBillingPositions().get(0);
        final var billingPosition2 = billing.getBillingPositions().get(1);
        assertThat(billing.getAnalysisType()).isEqualTo(AnalysisType.DETERMINATION_ON_MELTING_POINT);
        assertThat(billing.getAnalysisOption()).isEqualTo(AnalysisOption.FUSED_LEAD_PATH);
        assertThat(billing.isArbitraryAnalysisNeeded()).isTrue();
        assertThat(billing.getMetals()).isEqualTo(List.of(Metal.GOLD, Metal.PLATINUM));
        assertThat(billing.getTotalCostNoVat()).isEqualTo(new BigDecimal("2000.40"));
        assertThat(billing.getTotalCostWithVat()).isEqualTo(new BigDecimal("2000.40"));
        assertThat(billing.getVat().getVatSubjectAmount()).isEqualTo(new BigDecimal("2000.40"));
        assertThat(billing.getVat().getVatPercent()).isEqualTo(new BigDecimal("0.00"));
        assertThat(billing.getVat().getVatAmount()).isEqualTo(new BigDecimal("0.00"));
        assertThat(billingPosition1.getPositionNumber()).isEqualTo(1);
        assertThat(billingPosition1.getPrice()).isEqualTo(new BigDecimal("980.00"));
        assertThat(billingPosition2.getPositionNumber()).isEqualTo(2);
        assertThat(billingPosition2.getPrice()).isEqualTo(new BigDecimal("980.00"));
        assertThat(billing.getShippingCosts()).isEqualTo(new BigDecimal("17.90"));
        assertThat(billing.getPackingCosts()).isEqualTo(new BigDecimal("22.50"));
    }

    private BusinessPartner getBusinessPartner(final String addressCountry) {
        return businessPartnerGenerator.generate(bp -> bp.addressCountry(addressCountry));
    }
}
