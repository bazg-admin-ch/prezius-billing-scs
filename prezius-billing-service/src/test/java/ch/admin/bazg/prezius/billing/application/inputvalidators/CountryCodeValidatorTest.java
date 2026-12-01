package ch.admin.bazg.prezius.billing.application.inputvalidators;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class CountryCodeValidatorTest {

    private final CountryCodeValidator validatorUnderTest = new CountryCodeValidator();

    @Test
    void whenNull_thenValid() {
        assertThat(validatorUnderTest.isValid(null, null)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"CH", "DE", "ZW"})
    void whenKnownCountryCode_thenValid(final String countryCode) {
        assertThat(validatorUnderTest.isValid(countryCode, null)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"XX", "ch", "CHE", "C", ""})
    void whenUnknownOrMalformedCountryCode_thenInvalid(final String countryCode) {
        assertThat(validatorUnderTest.isValid(countryCode, null)).isFalse();
    }
}
