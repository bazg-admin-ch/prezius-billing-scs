package ch.admin.bazg.prezius.billing.application.ports.out.persistence;

import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;

import java.util.Optional;
import java.util.UUID;

public interface GetHallmarkingFeePort {

    Optional<HallmarkingFee> getByOrderBusinessId(String orderBusinessId);
    Optional<HallmarkingFee> getByOrderId(UUID orderId);

}
