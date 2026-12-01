package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.util.UUID;

@Validated
public interface UpdateAnalysisPositionOverridePriceUseCase {

    void update(@NotNull UUID orderId, @NotNull UUID positionId, @PositiveOrZero BigDecimal overridePrice, @NotNull AuthorizationInfo authorizationInfo);
}
