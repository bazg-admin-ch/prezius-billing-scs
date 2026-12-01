package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisPositionFee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AnalysisPositionFeeRepository extends JpaRepository<AnalysisPositionFee, UUID> {

    Optional<AnalysisPositionFee> findByPositionId(UUID positionId);

}
