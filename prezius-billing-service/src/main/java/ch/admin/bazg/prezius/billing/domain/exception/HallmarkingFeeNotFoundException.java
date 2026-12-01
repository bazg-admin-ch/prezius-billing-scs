package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

public class HallmarkingFeeNotFoundException extends PreziusNotFoundException {

    public static final String TEMPLATE_MESSAGE = "Hallmarking fee with %s %s could not be found.";

    public HallmarkingFeeNotFoundException(final String identifierType, final String identifier) {
        super(TEMPLATE_MESSAGE.formatted(identifierType, identifier));
    }
}
