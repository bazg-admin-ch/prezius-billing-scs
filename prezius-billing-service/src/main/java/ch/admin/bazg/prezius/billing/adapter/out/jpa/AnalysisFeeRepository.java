package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisFee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface AnalysisFeeRepository extends JpaRepository<AnalysisFee, UUID> {

    @Query(value = """
            select analysisFee from AnalysisFee analysisFee
            left join fetch analysisFee.analysisPositionFees pf
            where analysisFee.orderId = :orderId
            """)
    Optional<AnalysisFee> findByOrderIdWithFetchedPositions(UUID orderId);

    Optional<AnalysisFee> findByOrderBusinessId(String orderBusinessId);
}
