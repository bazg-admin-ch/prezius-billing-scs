package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

import java.util.UUID;

public class ManualBillingPositionNotFoundException extends PreziusNotFoundException {

    private static final String MESSAGE = "Manual billing position not found by id %s";

    public ManualBillingPositionNotFoundException(final UUID positionId) {
        super(MESSAGE.formatted(positionId));
    }
}
