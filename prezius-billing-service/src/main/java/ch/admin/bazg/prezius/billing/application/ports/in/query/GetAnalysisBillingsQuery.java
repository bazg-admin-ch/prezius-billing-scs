package ch.admin.bazg.prezius.billing.application.ports.in.query;

import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

/*
 Returns the already calculated and persisted billing if it exists,
 otherwise we will calculate the billing on the fly (without persisting it) and return this snapshot
 */
@Validated
public interface GetAnalysisBillingsQuery {

    Output getByOrderId(@NotNull UUID orderId, @NotNull AuthorizationInfo authorizationInfo);

    record Output(UUID orderId, String orderBusinessId, AnalysisBilling analysisBilling, AnalysisFee analysisFee, String costsSummaryDocumentDeeplink, boolean snapshot, Map<UUID, BigDecimal> overridePricePerPositionMap) {}

}
