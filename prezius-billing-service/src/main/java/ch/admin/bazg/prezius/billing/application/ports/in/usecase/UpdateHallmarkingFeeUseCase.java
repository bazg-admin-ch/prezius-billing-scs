package ch.admin.bazg.prezius.billing.application.ports.in.usecase;

import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;

import java.util.UUID;

public interface UpdateHallmarkingFeeUseCase {
    void process(UUID orderId, HallmarkingFee updatedHallmarkingFee, AuthorizationInfo authorizationInfo);
}
