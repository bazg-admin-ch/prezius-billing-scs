package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.domain.persisted.AnalysisBilling;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface AnalysisBillingRepository extends JpaRepository<AnalysisBilling, UUID> {

    @Query(value = """
            select billing from AnalysisBilling billing
            left join fetch billing.analysisPositions bp
            where billing.invoiceItem.billableId = :billableId
            """)
    Optional<AnalysisBilling> findByBillableIdWithFetchedPositions(UUID billableId);

}
