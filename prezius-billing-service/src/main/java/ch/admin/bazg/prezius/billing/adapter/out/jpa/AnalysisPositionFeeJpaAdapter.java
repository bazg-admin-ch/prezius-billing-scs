package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetAnalysisPositionFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreAnalysisPositionFeePort;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisPositionFee;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Transactional
class AnalysisPositionFeeJpaAdapter implements GetAnalysisPositionFeePort, StoreAnalysisPositionFeePort {

    private final AnalysisPositionFeeRepository analysisPositionFeeRepository;

    @Override
    @TransactionalReadReplica
    public Optional<AnalysisPositionFee> getByPositionId(final UUID positionId) {
        return analysisPositionFeeRepository.findByPositionId(positionId);
    }

    @Override
    public AnalysisPositionFee store(final AnalysisPositionFee analysisPositionFee) {
        return analysisPositionFeeRepository.save(analysisPositionFee);
    }
}
