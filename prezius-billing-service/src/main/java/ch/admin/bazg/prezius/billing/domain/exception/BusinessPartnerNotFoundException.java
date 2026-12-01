package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

public class BusinessPartnerNotFoundException extends PreziusNotFoundException {
    public static final String TEMPLATE_MESSAGE = "BusinessPartner with id %s could not be found.";

    public BusinessPartnerNotFoundException(final String identifier) {
        super(TEMPLATE_MESSAGE.formatted(identifier));
    }
}
