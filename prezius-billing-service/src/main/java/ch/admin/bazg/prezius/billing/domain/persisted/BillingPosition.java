package ch.admin.bazg.prezius.billing.domain.persisted;

import ch.admin.bazg.prezius.billing.domain.Billing;

import java.math.BigDecimal;
import java.util.UUID;

public interface BillingPosition {

    UUID getId();
    UUID getPositionId();
    int getPositionNumber();
    BigDecimal getPrice();
    Billing getBilling();
    void updateBilling(Billing billing);
}
