package ch.admin.bazg.prezius.billing.application.ports.out.persistence;

import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBilling;

import java.util.Optional;
import java.util.UUID;

public interface GetBillingPort {

    Optional<HallmarkingBilling> getHallmarkingBillingByBillableId(final UUID orderId);
    Optional<AnalysisBilling> getAnalysisBillingByBillableId(final UUID orderId);
}
