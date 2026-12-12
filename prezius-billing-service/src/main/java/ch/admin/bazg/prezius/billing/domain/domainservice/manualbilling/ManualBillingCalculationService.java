package ch.admin.bazg.prezius.billing.domain.domainservice.manualbilling;

import ch.admin.bazg.prezius.billing.domain.FeeRubric;
import ch.admin.bazg.prezius.billing.domain.InvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.domainservice.VatCalculator;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.ManualBillingPosition;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ManualBillingCalculationService {

    public static ManualBilling calculate(final List<ManualBillingPosition> manualBillingPositions) {
        return ManualBilling.createNew(
                manualBillingPositions,
                calculateTotalCostNoVat(manualBillingPositions),
                calculateTotalCostWithVat(manualBillingPositions),
                calculateTotalVat(manualBillingPositions)
                                      );
    }

    public static ManualBillingPosition calculate(final FeeRubric feeRubric, final BigDecimal costNoVat, final InvoiceRecipient recipient) {
        return calculate(0, feeRubric, costNoVat, recipient);
    }

    public static ManualBillingPosition calculate(final int positionNumber, final FeeRubric feeRubric, final BigDecimal costNoVat, final InvoiceRecipient recipient) {
        final var vat = calculateVat(feeRubric, costNoVat, recipient);

        return ManualBillingPosition.createNew(
                positionNumber,
                feeRubric,
                costNoVat,
                calculateCostWithVat(costNoVat, vat),
                vat
        );
    }

    private static Vat calculateVat(final FeeRubric feeRubric, final BigDecimal costNoVat, final InvoiceRecipient recipient) {
        final var country = recipient.getAddressCountry();
        return feeRubric.isWithVat()
                ? VatCalculator.calculate(costNoVat, country)
                : Vat.zeroVatWithPercent(VatCalculator.applicableVat(country));
    }

    private static BigDecimal calculateCostWithVat(final BigDecimal costNoVat, final Vat vat) {
        return costNoVat.add(vat.getVatAmount());
    }

    private static BigDecimal calculateTotalCostWithVat(final List<ManualBillingPosition> manualBillingPositions) {
        return manualBillingPositions.stream()
                .map(ManualBillingPosition::getCostWithVat)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal calculateTotalCostNoVat(final List<ManualBillingPosition> manualBillingPositions) {
        return manualBillingPositions.stream()
                .map(ManualBillingPosition::getCostNoVat)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static Vat calculateTotalVat(final List<ManualBillingPosition> manualBillingPositions) {
        return manualBillingPositions.stream()
                .map(ManualBillingPosition::getVat)
                .reduce(Vat.zeroVat(), ManualBillingCalculationService::addVat);
    }

    private static Vat addVat(final Vat vat, final Vat other) {
        return Vat.builder()
                .vatSubjectAmount(vat.getVatSubjectAmount().add(other.getVatSubjectAmount()))
                .vatAmount(vat.getVatAmount().add(other.getVatAmount()))
                .vatPercent(other.getVatPercent())
                .build();
    }
}
