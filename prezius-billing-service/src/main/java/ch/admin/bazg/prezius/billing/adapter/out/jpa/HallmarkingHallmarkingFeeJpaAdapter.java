package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetHallmarkingFeePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreHallmarkingFeePort;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Transactional
class HallmarkingHallmarkingFeeJpaAdapter implements GetHallmarkingFeePort, StoreHallmarkingFeePort {

    private final HallmarkingFeeRepository hallmarkingFeeRepository;

    @Override
    @TransactionalReadReplica
    public Optional<HallmarkingFee> getByOrderBusinessId(final String orderBusinessId) {
        return hallmarkingFeeRepository.findByOrderBusinessId(orderBusinessId);
    }

    @Override
    @TransactionalReadReplica
    public Optional<HallmarkingFee> getByOrderId(final UUID orderId) {
        return hallmarkingFeeRepository.findByOrderId(orderId);
    }

    @Override
    public HallmarkingFee store(final HallmarkingFee hallmarkingFee) {
        return hallmarkingFeeRepository.save(hallmarkingFee);
    }
}
