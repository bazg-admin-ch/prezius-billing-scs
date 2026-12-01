package ch.admin.bazg.prezius.billing.domain;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public enum InvoiceStatus {

    REQUESTED,
    SALES_ORDER_CREATED,
    REJECTED,
    CANCELED,
    PAID;

    private static final Map<InvoiceStatus, List<InvoiceStatus>> ALLOWED_TRANSITIONS = Map.of(
            REQUESTED, List.of(SALES_ORDER_CREATED, REJECTED),
            REJECTED, List.of(REQUESTED, CANCELED),
            SALES_ORDER_CREATED, List.of(SALES_ORDER_CREATED, PAID, CANCELED),
            PAID, List.of(CANCELED)
                                                                         );

    public boolean canTransitionToStatus(final InvoiceStatus targetStatus) {
        return Optional.ofNullable(ALLOWED_TRANSITIONS.get(this))
                       .map(allowedTargetStatusList -> allowedTargetStatusList.contains(targetStatus))
                       .orElse(false);
    }
}
