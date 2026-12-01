package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.domain.persisted.HallmarkingBilling;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface HallmarkingBillingRepository extends JpaRepository<HallmarkingBilling, UUID> {

    @Query(value = """
            select billing from HallmarkingBilling billing
            left join fetch billing.hallmarkingPositions bp
            where billing.invoiceItem.billableId = :billableId
            """)
    Optional<HallmarkingBilling> findByBillableIdWithFetchedPositions(UUID billableId);
}
