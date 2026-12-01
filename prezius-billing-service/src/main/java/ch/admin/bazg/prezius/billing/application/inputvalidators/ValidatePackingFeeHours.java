package ch.admin.bazg.prezius.billing.application.inputvalidators;


import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;


@Constraint(validatedBy = PackingFeeHoursValidator.class)
@Target({ PARAMETER })
@Retention(RUNTIME)
@Documented
public @interface ValidatePackingFeeHours {
    String message() default
            "The value of packing fee hours must be divisible through 0.25 ";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
