package ch.admin.bazg.prezius.billing.application.ports.in.query;

import ch.admin.bazg.prezius.common.domain.order.OrderType;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Validated
public interface GetOrderIdQuery {

    UUID getByOrderBusinessId(@NotNull OrderType orderType, @NotNull String orderBusinessId);
}