package ch.admin.bazg.prezius.billing.domain.domainservice;

import ch.admin.bazg.prezius.billing.domain.exception.InvalidAddressCountryForVatCalculationException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VatCalculatorTest {

    @ParameterizedTest(name = "When amount {0} from country {2} then return vat amount {1}")
    @CsvSource({
            "10.00, 0.81, CH",
            "15.00, 1.22, LI",
            "15.10, 1.22, CH",
            "15.13, 1.23, LI",
    })
    void calculate_whenRecipientFromSwitzerlandOrLichtenstein_thenUseDefaultVat(final BigDecimal amount, final BigDecimal expectedVatAmount, final String addressCountry) {
        final var vat = VatCalculator.calculate(amount, addressCountry);

        assertThat(vat.getVatAmount()).isEqualTo(expectedVatAmount);
        assertThat(vat.getVatPercent()).isEqualByComparingTo(VatCalculator.VAT_PERCENT_CH_LI.multiply(BigDecimal.valueOf(100)));
        assertThat(vat.getVatSubjectAmount()).isEqualTo(amount);
    }

    @ParameterizedTest(name = "When amount {0} from country {2} then return vat amount {1}")
    @CsvSource({
            "10.00, 0.00, DE",
            "15.00, 0.00, FR",
            "15.10, 0.00, IT",
            "15.13, 0.00, AT",
    })
    void calculate_whenRecipientFromAbroad_thenUseNoVat(final BigDecimal amount, final BigDecimal expectedVatAmount, final String addressCountry) {
        final var vat = VatCalculator.calculate(amount, addressCountry);

        assertThat(vat.getVatAmount()).isEqualTo(expectedVatAmount);
        assertThat(vat.getVatPercent()).isEqualByComparingTo(VatCalculator.VAT_PERCENT_OTHER.multiply(BigDecimal.valueOf(100)));
        assertThat(vat.getVatSubjectAmount()).isEqualTo(amount);
    }

    @ParameterizedTest(name = "When passing an invalid country {0} then throw error")
    @CsvSource({
            "Switzerland",
            "Schweiz",
            "Suisse",
            "Svizzera",
            "Svizra",
            "F",
            "FRE",
            "Österreich",
    })
    void calculate_whenInvalidCountry_thenThrow(final String addressCountry) {
        assertThrows(InvalidAddressCountryForVatCalculationException.class, () -> VatCalculator.calculate(BigDecimal.TEN, addressCountry));
    }

    @ParameterizedTest(name = "When address country {0} is Switzerland or Liechtenstein then return true")
    @CsvSource({
            "CH",
            "ch",
            "LI",
            "li",
    })
    void isSwitzerlandOrLiechtenstein_whenRightCountry_thenReturnTrue(final String addressCountry) {
        assertThat(VatCalculator.isSwitzerlandOrLiechtenstein(addressCountry)).isTrue();
    }

    @ParameterizedTest(name = "When address country {0} is not Switzerland or Liechtenstein then return false")
    @CsvSource({
            "FR",
            "fr",
            "DE",
            "de",
    })
    void isSwitzerlandOrLiechtenstein_whenWrongCountry_thenReturnFalse(final String addressCountry) {
        assertThat(VatCalculator.isSwitzerlandOrLiechtenstein(addressCountry)).isFalse();
    }

    @ParameterizedTest(name = "When address country {0} is invalid then return throw exception")
    @CsvSource({
            "Switzerland",
            "Schweiz",
            "Suisse",
            "Svizzera",
            "Svizra",
            "F",
            "FRE",
            "Österreich",
    })
    @NullAndEmptySource
    void isSwitzerlandOrLiechtenstein_whenInvalidCountry_thenThrow(final String addressCountry) {
        assertThrows(InvalidAddressCountryForVatCalculationException.class, () -> VatCalculator.isSwitzerlandOrLiechtenstein(addressCountry));
    }

    @ParameterizedTest(name = "When address country {0} is Switzerland or Liechtenstein then return standard VAT percent")
    @CsvSource({"CH", "ch", "LI", "li"})
    void applicableVat_whenSwitzerlandOrLiechtenstein_thenReturnStandardVatPercent(final String addressCountry) {
        assertThat(VatCalculator.applicableVat(addressCountry))
                .isEqualByComparingTo(new BigDecimal("8.10"));
    }

    @ParameterizedTest(name = "When address country {0} is abroad then return zero VAT percent")
    @CsvSource({"DE", "FR", "IT", "AT", "CZ", "PL"})
    void applicableVat_whenAbroad_thenReturnZeroVatPercent(final String addressCountry) {
        assertThat(VatCalculator.applicableVat(addressCountry)).isEqualByComparingTo(BigDecimal.ZERO);
    }
}