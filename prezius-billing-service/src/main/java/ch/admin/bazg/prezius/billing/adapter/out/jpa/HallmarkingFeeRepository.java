package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface HallmarkingFeeRepository extends JpaRepository<HallmarkingFee, UUID> {
    Optional<HallmarkingFee> findByOrderBusinessId(String orderBusinessId);
    Optional<HallmarkingFee> findByOrderId(UUID orderId);
}
