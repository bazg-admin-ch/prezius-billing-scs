package ch.admin.bazg.prezius.billing.domain.domainservice;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class HourlyRateCalculatorTest {

    @ParameterizedTest(name = "When rate is {0} and {1} hours then return {2}")
    @CsvSource({
            "90, 1, 90",
            "90, 1.26, 135",
            "90, 1.5, 135",
            "90, 1.51, 157.5",
            "90, 1.75, 157.5"
    })
    void calculateFee(final BigDecimal rate, final BigDecimal hours, final BigDecimal expectedFee) {
        assertThat(HourlyRateCalculator.calculateFee(rate, hours)).isEqualByComparingTo(expectedFee);
    }

}