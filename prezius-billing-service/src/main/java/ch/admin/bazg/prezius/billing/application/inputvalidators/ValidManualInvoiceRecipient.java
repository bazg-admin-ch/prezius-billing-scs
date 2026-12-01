package ch.admin.bazg.prezius.billing.application.inputvalidators;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

@Constraint(validatedBy = ManualInvoiceRecipientValidator.class)
@Target({TYPE})
@Retention(RUNTIME)
@Documented
public @interface ValidManualInvoiceRecipient {
    String message() default "exactly one of businessPartnerId or externalRecipient must be provided";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
