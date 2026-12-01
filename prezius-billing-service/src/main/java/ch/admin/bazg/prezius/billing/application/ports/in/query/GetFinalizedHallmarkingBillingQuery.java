package ch.admin.bazg.prezius.billing.application.ports.in.query;

import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBilling;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

/*
 Only returns the already calculated and persisted billing
 */

@Validated
public interface GetFinalizedHallmarkingBillingQuery {

    Output getByOrder(@NotNull UUID orderId);

    record Output(HallmarkingBilling billing, HallmarkingFee fee) {}

}
