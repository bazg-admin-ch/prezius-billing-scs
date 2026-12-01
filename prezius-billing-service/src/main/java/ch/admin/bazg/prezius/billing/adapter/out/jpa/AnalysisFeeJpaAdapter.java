package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetAnalysisFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreAnalysisFeePort;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Transactional
class AnalysisFeeJpaAdapter implements GetAnalysisFeePort, StoreAnalysisFeePort {

    private final AnalysisFeeRepository analysisFeeRepository ;

    @Override
    @TransactionalReadReplica
    public Optional<AnalysisFee> getByOrderIdWithFetchedPositionFees(final UUID orderId) {
        return analysisFeeRepository.findByOrderIdWithFetchedPositions(orderId);
    }

    @Override
    @TransactionalReadReplica
    public Optional<AnalysisFee> getByOrderBusinessId(final String orderBusinessId) {
        return analysisFeeRepository.findByOrderBusinessId(orderBusinessId);
    }

    public AnalysisFee store(final AnalysisFee analysisFee) {
        return analysisFeeRepository.save(analysisFee);
    }
}
