package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.UUID;

public class AnalysisOrderInStatusDoneNotMutableException extends PreziusBusinessLogicException {

    public static final String TEMPLATE_MESSAGE = "Analysis fee for order with id %s in status DONE cannot be updated!";

    public AnalysisOrderInStatusDoneNotMutableException(final UUID orderId) {
        super(TEMPLATE_MESSAGE.formatted(orderId.toString()));
    }

}
