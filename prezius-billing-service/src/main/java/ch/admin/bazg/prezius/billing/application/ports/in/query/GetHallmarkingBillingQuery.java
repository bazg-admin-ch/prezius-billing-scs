package ch.admin.bazg.prezius.billing.application.ports.in.query;

import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBilling;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

/*
 Returns the already calculated and persisted billing if it exists,
 otherwise we will calculate the billing on the fly (without persisting it) and return this snapshot
 */
@Validated
public interface GetHallmarkingBillingQuery {

    Output getOrCalculateByOrder(@NotNull UUID orderId, @NotNull AuthorizationInfo authorizationInfo);

    record Output(
            HallmarkingBilling billing,
            HallmarkingFee fee,
            UUID orderId,
            String orderBusinessId,
            String costsSummaryDocumentDeeplink,
            boolean snapshot) {}

}
