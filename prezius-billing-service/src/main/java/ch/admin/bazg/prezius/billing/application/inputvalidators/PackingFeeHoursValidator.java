package ch.admin.bazg.prezius.billing.application.inputvalidators;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.math.BigDecimal;

public class PackingFeeHoursValidator implements ConstraintValidator<ValidatePackingFeeHours, BigDecimal> {

    private static final Double PACKING_FEE_HOURS_UNIT = 0.25;

    @Override
    public boolean isValid(BigDecimal value, ConstraintValidatorContext context) {
        final BigDecimal[] quotientAndRemainder = value.divideAndRemainder(BigDecimal.valueOf(PACKING_FEE_HOURS_UNIT));
        return quotientAndRemainder[0].compareTo(BigDecimal.ZERO) >= 0 &&  quotientAndRemainder[1].compareTo(BigDecimal.ZERO) == 0;
    }
}
