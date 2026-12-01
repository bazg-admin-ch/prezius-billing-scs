package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

public class AnalysisFeeNotFoundException extends PreziusNotFoundException {

    public static final String TEMPLATE_MESSAGE = "Analysis fee with %s %s could not be found.";

    public AnalysisFeeNotFoundException(final String identifierType, final String identifier) {
        super(TEMPLATE_MESSAGE.formatted(identifierType, identifier));
    }
}
