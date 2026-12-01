package ch.admin.bazg.prezius.billing.application.ports.out.persistence;

import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisPositionFee;

import java.util.Optional;
import java.util.UUID;

public interface GetAnalysisPositionFeePort {

    Optional<AnalysisPositionFee> getByPositionId(UUID positionId);

}
