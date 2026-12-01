package ch.admin.bazg.prezius.billing.application.inputvalidators;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.CreateManualInvoiceItemUseCase;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ManualInvoiceRecipientValidator implements ConstraintValidator<ValidManualInvoiceRecipient, CreateManualInvoiceItemUseCase.Input> {

    @Override
    public boolean isValid(final CreateManualInvoiceItemUseCase.Input input, final ConstraintValidatorContext context) {
        if (input == null) {
            return true;
        }
        final boolean hasBusinessPartnerId = input.businessPartnerId() != null && !input.businessPartnerId().isBlank();
        final boolean hasExternalRecipient = input.externalRecipient() != null;
        return hasBusinessPartnerId ^ hasExternalRecipient;
    }
}
