package ch.admin.bazg.prezius.billing.application.ports.out.persistence;

import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;

import java.util.Optional;
import java.util.UUID;

public interface GetAnalysisFeePort {

    Optional<AnalysisFee> getByOrderIdWithFetchedPositionFees(UUID orderId);
    Optional<AnalysisFee> getByOrderBusinessId(String orderBusinessId);

}
