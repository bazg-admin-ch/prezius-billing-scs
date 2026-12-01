package ch.admin.bazg.prezius.billing.domain.domainservice;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class BigDecimalScaleServiceTest {

    @ParameterizedTest(name = "When rate is {0} and {1} hours then return {2}")
    @CsvSource({
            "1.234, 1.23",
            "1.235, 1.24",
            "1.236, 1.24",

    })
    void scaleTwoDigits(final BigDecimal bigDecimal, final BigDecimal expectedScaledResult) {
        assertThat(BigDecimalScaleService.scaleTwoDigits(bigDecimal)).isEqualByComparingTo(expectedScaledResult);
    }

}