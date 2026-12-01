package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import ch.admin.bazg.prezius.common.domain.order.OrderType;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Validated
public interface CreateFeeUseCase {

    void process(@NotNull OrderType orderType, @NotNull UUID orderId);
}
