package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

public class CostCalculationNotImplementedForTypeException extends PreziusBusinessLogicException {

    public static final String TEMPLATE_MESSAGE = "Cost calculation not yet implemented for registrationDetailType %s";

    public CostCalculationNotImplementedForTypeException(final RegistrationDetailType registrationDetailType) {
        super(TEMPLATE_MESSAGE.formatted(registrationDetailType.getName()));
    }

}
