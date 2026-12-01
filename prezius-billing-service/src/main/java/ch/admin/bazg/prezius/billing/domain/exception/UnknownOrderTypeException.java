package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

public class UnknownOrderTypeException extends PreziusNotFoundException {

    public static final String TEMPLATE_MESSAGE = "OrderType not known for order with %s %s.";

    public UnknownOrderTypeException(final String identifierType, final String identifier) {
        super(TEMPLATE_MESSAGE.formatted(identifierType, identifier));
    }
}
