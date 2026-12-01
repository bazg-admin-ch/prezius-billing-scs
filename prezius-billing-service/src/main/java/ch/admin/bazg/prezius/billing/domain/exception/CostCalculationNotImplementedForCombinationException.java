package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.billing.domain.ApplicationType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

public class CostCalculationNotImplementedForCombinationException extends PreziusBusinessLogicException {

    public static final String TEMPLATE_MESSAGE = "Cost calculation not yet implemented for combination registrationDetailType=%s / applicationType=%s";

    public CostCalculationNotImplementedForCombinationException(final RegistrationDetailType registrationDetailType, final ApplicationType applicationType) {
        super(TEMPLATE_MESSAGE.formatted(registrationDetailType.getName(), applicationType));
    }
}
