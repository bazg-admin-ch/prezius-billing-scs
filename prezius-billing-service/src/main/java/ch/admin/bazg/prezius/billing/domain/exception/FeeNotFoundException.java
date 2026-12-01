package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

public class FeeNotFoundException extends PreziusNotFoundException {
    public static final String TEMPLATE_MESSAGE = "Fee with %s %s could not be found.";

    public FeeNotFoundException(final String identifierType, final String identifier) {
        super(TEMPLATE_MESSAGE.formatted(identifierType, identifier));
    }
}
