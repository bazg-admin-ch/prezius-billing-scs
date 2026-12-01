package ch.admin.bazg.prezius.billing.common.generators;

import ch.admin.bazg.prezius.billing.domain.Billing;
import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.domainservice.VatCalculator;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.ApplicationBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.BillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.RegistrationBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBilling;
import ch.admin.bazg.prezius.billing.domain.valueobjects.AdditionalHallmarkingBillingCosts;
import ch.admin.bazg.prezius.common.domain.order.Metal;
import ch.admin.bazg.prezius.common.domain.order.analysis.AnalysisType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static ch.admin.bazg.prezius.billing.domain.persisted.Vat.STANDARD_VAT;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class BillingGenerator {

    public static HallmarkingBilling generateForHallmarking() {
        return generateForHallmarking(null);
    }

    public static ManualBilling generateForManual() {
        return generateForManual(null);
    }

    public static ManualBilling generateForManual(final Function<ManualBilling.ManualBillingBuilder, ManualBilling.ManualBillingBuilder> decorator) {
        final var billingPosition = new BillingPositionGenerator().generateForManual();
        final List<ManualBillingPosition> billingPositions = new ArrayList<>();
        billingPositions.add(billingPosition);

        final var billing = ManualBilling.createNew(billingPositions, BigDecimal.valueOf(94), BigDecimal.valueOf(102.1), VatCalculator.calculate(new BigDecimal(94), "CH"));
        return decorator != null ? decorator.apply(billing.toBuilder()).build() : billing;
    }

    public static HallmarkingBilling generateForHallmarking(final Function<HallmarkingBilling.HallmarkingBillingBuilder, HallmarkingBilling.HallmarkingBillingBuilder> decorator) {
        final var billingPosition = new BillingPositionGenerator().generateForHallmarking();
        final List<HallmarkingBillingPosition> billingPositions = new ArrayList<>();
        billingPositions.add(billingPosition);

        final var additionalCosts = new AdditionalHallmarkingBillingCosts(
                BigDecimal.valueOf(3.5), BigDecimal.valueOf(6.0),
                BigDecimal.valueOf(8.5), BigDecimal.valueOf(11.0),
                BigDecimal.valueOf(13.5), BigDecimal.valueOf(16.0),
                BigDecimal.valueOf(18.5), BigDecimal.valueOf(21.5),
                BigDecimal.valueOf(99.8)
        );
        final var billing = HallmarkingBilling.createNew(
                additionalCosts,
                BigDecimal.valueOf(94), BigDecimal.valueOf(102.1),
                new Vat(BigDecimal.valueOf(100.0), STANDARD_VAT, STANDARD_VAT),
                billingPositions
                                                        );
        final var billingBefore = decorator != null ? decorator.apply(billing.toBuilder()).build() : billing;
        final var totalCostsNoVat = calculateTotalHallmarkingCostsWithVat(billingBefore);
        final var totalCostsWithVat = calculateTotalCostsWithVat(billingBefore, totalCostsNoVat);
        return billingBefore.toBuilder()
                      .totalCostNoVat(totalCostsNoVat)
                      .totalCostWithVat(totalCostsWithVat)
                      .build();
    }

    public static HallmarkingBilling generateForHallmarkingWithCustomTotalCosts(final Function<HallmarkingBilling.HallmarkingBillingBuilder, HallmarkingBilling.HallmarkingBillingBuilder> decorator) {
        final var billingWithCorrectlyCalculatedTotalCosts = generateForHallmarking(decorator);
        if (decorator != null) {
            return decorator.apply(billingWithCorrectlyCalculatedTotalCosts.toBuilder()).build();
        }
        return billingWithCorrectlyCalculatedTotalCosts;
    }

    public static AnalysisBilling generateForAnalysis() {
        return generateForAnalysis(null);
    }

    public static AnalysisBilling generateForAnalysis(final Function<AnalysisBilling.AnalysisBillingBuilder, AnalysisBilling.AnalysisBillingBuilder> decorator) {
        final var billingPosition = new BillingPositionGenerator().generateForAnalysis();
        final List<AnalysisBillingPosition> billingPositions = new ArrayList<>();
        billingPositions.add(billingPosition);
        final var additionalCosts = new AdditionalBillingCostsGenerator().generateForAnalysis();

        final var billing = AnalysisBilling.createNew(
                AnalysisType.CONFORMITY_EVALUATION, null, false,
                "clientRef", List.of(Metal.GOLD),
                additionalCosts,
                BigDecimal.valueOf(94), BigDecimal.valueOf(102.1),
                new Vat(BigDecimal.valueOf(100.0), STANDARD_VAT, STANDARD_VAT),
                billingPositions
                                                        );
        final var billingBefore = decorator != null ? decorator.apply(billing.toBuilder()).build() : billing;
        final var totalCostsNoVat = calculateTotalAnalysisCostsWithVat(billingBefore);
        final var totalCostsWithVat = calculateTotalCostsWithVat(billingBefore, totalCostsNoVat);
        return billingBefore.toBuilder()
                            .totalCostNoVat(totalCostsNoVat)
                            .totalCostWithVat(totalCostsWithVat)
                            .build();
    }

    public static ApplicationBilling generateForApplication() {
        return generateForApplication(null);
    }

    public static ApplicationBilling generateForApplication(final Function<ApplicationBilling.ApplicationBillingBuilder, ApplicationBilling.ApplicationBillingBuilder> decorator) {
        final var registrationCosts = BigDecimal.valueOf(750);
        final var billing = ApplicationBilling.createNew(
                MarkType.RESPONSIBILITY_MARK,
                registrationCosts,
                FeeRubric.REGISTRATION_RENEWAL_MARK,
                registrationCosts,
                registrationCosts,
                Vat.zeroVat());
        final var billingAfter = decorator != null ? decorator.apply(billing.toBuilder()).build() : billing;
        return billingAfter.toBuilder()
                            .totalCostNoVat(billingAfter.getRegistrationCosts())
                            .totalCostWithVat(billingAfter.getRegistrationCosts())
                            .build();
    }

    public static RegistrationBilling generateForRegistration() {
        return generateForRegistration(null);
    }

    public static RegistrationBilling generateForRegistration(final Function<RegistrationBilling.RegistrationBillingBuilder, RegistrationBilling.RegistrationBillingBuilder> decorator) {
        final var surveillanceCosts = BigDecimal.valueOf(2000);
        final var billing = RegistrationBilling.createNew(
                LicenceType.PURCHASE_REGISTRATION,
                surveillanceCosts,
                FeeRubric.PURCHASE_MELTING_GOODS,
                surveillanceCosts,
                surveillanceCosts,
                Vat.zeroVat());
        final var billingAfter = decorator != null ? decorator.apply(billing.toBuilder()).build() : billing;
        return billingAfter.toBuilder()
                .totalCostNoVat(billingAfter.getSurveillanceCosts())
                .totalCostWithVat(billingAfter.getSurveillanceCosts())
                .build();
    }

    public static AnalysisBilling generateForAnalysisWithCustomTotalCosts(final Function<AnalysisBilling.AnalysisBillingBuilder, AnalysisBilling.AnalysisBillingBuilder> decorator) {
        final var billingWithCorrectlyCalculatedTotalCosts = generateForAnalysis(decorator);
        if (decorator != null) {
            return decorator.apply(billingWithCorrectlyCalculatedTotalCosts.toBuilder()).build();
        }
        return billingWithCorrectlyCalculatedTotalCosts;
    }

    private static BigDecimal calculateTotalAnalysisCostsWithVat(final AnalysisBilling analysisBilling) {
        return totalPositionCosts(analysisBilling.getBillingPositions())
                .add(analysisBilling.getPackingCosts())
                .add(analysisBilling.getShippingCosts());
    }

    private static BigDecimal calculateTotalHallmarkingCostsWithVat(final HallmarkingBilling hallmarkingBilling) {
        return totalPositionCosts(hallmarkingBilling.getBillingPositions())
                .add(hallmarkingBilling.getAcceptanceCosts())
                .add(hallmarkingBilling.getShippingCosts())
                .add(hallmarkingBilling.getOnSiteControlHallmarkingCosts())
                .add(hallmarkingBilling.getOnSiteTransferCosts())
                .add(hallmarkingBilling.getTransferCosts())
                .add(hallmarkingBilling.getPackingCosts())
                .add(hallmarkingBilling.getComplaintControlCosts())
                .add(hallmarkingBilling.getAdditionalContractCosts());
    }

    private static BigDecimal calculateTotalCostsWithVat(final Billing billing, final BigDecimal totalCostsNoVat) {
        return totalCostsNoVat
                .add(billing.getVat().getVatAmount());
    }

    private static BigDecimal totalPositionCosts(final List<BillingPosition> positions) {
        return positions.stream()
                .map(BillingPosition::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
