package ch.admin.bazg.prezius.billing.application.implementation.publishcreatesalesorder;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.UUID;

class ApplicationBillingNotYetImplementedException extends PreziusBusinessLogicException {

    public static final String TEMPLATE_MESSAGE = "Application billing feature not yet implemented for billableId %s";

    public ApplicationBillingNotYetImplementedException(final UUID orderId) {
        super(TEMPLATE_MESSAGE.formatted(orderId.toString()));
    }


}
