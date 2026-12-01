package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.UUID;

public class HallmarkingOrderInStatusDoneNotMutableException extends PreziusBusinessLogicException {

    public static final String TEMPLATE_MESSAGE = "Hallmarking fee for order with id %s in status DONE cannot be updated!";

    public HallmarkingOrderInStatusDoneNotMutableException(final UUID orderId) {
        super(TEMPLATE_MESSAGE.formatted(orderId.toString()));
    }

}
