package ch.admin.bazg.prezius.billing.domain.domainservice;

import ch.admin.bazg.prezius.billing.domain.exception.InvalidAddressCountryForVatCalculationException;
import ch.admin.bazg.prezius.billing.domain.persisted.Vat;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Set;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class VatCalculator {

    static final BigDecimal VAT_PERCENT_CH_LI = new BigDecimal("0.081");
    static final BigDecimal VAT_PERCENT_OTHER = new BigDecimal("0.00");

    public static Vat calculate(final BigDecimal amount, final String addressCountry) {
        final BigDecimal vatPercent;
        if (isSwitzerlandOrLiechtenstein(addressCountry)) {
            vatPercent = VAT_PERCENT_CH_LI;
        } else {
            vatPercent = VAT_PERCENT_OTHER;
        }

        final BigDecimal vatAmount = calculateVatAmount(amount, vatPercent);

        return new Vat(
                BigDecimalScaleService.scaleTwoDigits(amount),
                BigDecimalScaleService.scaleTwoDigits(vatPercent.multiply(BigDecimal.valueOf(100))),
                vatAmount
        );
    }

    public static BigDecimal applicableVat(final String addressCountry) {
        return isSwitzerlandOrLiechtenstein(addressCountry)
                ? BigDecimalScaleService.scaleTwoDigits(VAT_PERCENT_CH_LI.multiply(BigDecimal.valueOf(100)))
                : VAT_PERCENT_OTHER;
    }

    public static boolean isSwitzerlandOrLiechtenstein(final String addressCountry) {
        if (addressCountry == null || addressCountry.length() != 2) {
            throw new InvalidAddressCountryForVatCalculationException(addressCountry);
        }

        return Set.of("CH", "LI").contains(addressCountry.toUpperCase());
    }

    private static BigDecimal calculateVatAmount(final BigDecimal amount, final BigDecimal vatPercent) {
        return BigDecimalScaleService.scaleTwoDigits(amount.multiply(vatPercent));
    }
}
