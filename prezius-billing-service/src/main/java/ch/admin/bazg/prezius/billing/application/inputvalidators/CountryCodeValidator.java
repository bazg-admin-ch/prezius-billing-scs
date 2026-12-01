package ch.admin.bazg.prezius.billing.application.inputvalidators;

import ch.admin.bazg.prezius.billing.domain.CountryCode;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Arrays;

public class CountryCodeValidator implements ConstraintValidator<ValidCountryCode, String> {

    @Override
    public boolean isValid(final String value, final ConstraintValidatorContext context) {
        return value == null || Arrays.stream(CountryCode.values())
                .anyMatch(countryCode -> countryCode.getAlpha2Code().equals(value));
    }
}
