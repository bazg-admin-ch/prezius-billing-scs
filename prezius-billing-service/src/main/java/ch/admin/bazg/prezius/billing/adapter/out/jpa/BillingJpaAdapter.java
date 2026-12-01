package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetBillingPort;
import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBilling;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Transactional
class BillingJpaAdapter implements GetBillingPort {

    private final HallmarkingBillingRepository hallmarkingBillingRepository;
    private final AnalysisBillingRepository analysisBillingRepository;

    @Override
    @TransactionalReadReplica
    public Optional<HallmarkingBilling> getHallmarkingBillingByBillableId(final UUID billableId) {
        return hallmarkingBillingRepository.findByBillableIdWithFetchedPositions(billableId);
    }

    @Override
    @TransactionalReadReplica
    public Optional<AnalysisBilling> getAnalysisBillingByBillableId(final UUID billableId) {
        return analysisBillingRepository.findByBillableIdWithFetchedPositions(billableId);
    }
}
