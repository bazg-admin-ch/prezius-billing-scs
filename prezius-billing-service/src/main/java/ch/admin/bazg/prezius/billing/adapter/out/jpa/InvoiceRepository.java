package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.lang.NonNull;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    @EntityGraph(attributePaths = "invoiceItems.billing")
    List<Invoice> findAll(Specification<Invoice> spec);

    @EntityGraph(attributePaths = "invoiceItems.billing")
    @NonNull
    List<Invoice> findAll();

    Optional<Invoice> findByBusinessId(String businessId);

    Optional<Invoice> findBySapSalesOrderId(String sapSalesOrderId);

    default Optional<Invoice> findBySalesDocumentId(String salesDocumentId) {
        return findBySapSalesOrderId(salesDocumentId);
    }

    Optional<Invoice> findByExternalInvoiceId(String externalInvoiceId);

    @Query("SELECT i FROM Invoice i WHERE i.correction.salesOrderRequestId = :correctionSalesOrderId OR i.correctionSalesOrderId = :correctionSalesOrderId")
    Optional<Invoice> findByCorrectionSalesOrderId(@Param("correctionSalesOrderId") UUID correctionSalesOrderId);

    @Query("SELECT i FROM Invoice i WHERE i.correction.sapSalesOrderId = :correctionSapSalesOrderId")
    Optional<Invoice> findByCorrectionSapSalesOrderId(@Param("correctionSapSalesOrderId") String correctionSapSalesOrderId);

    @Query("SELECT i FROM Invoice i WHERE i.correction.businessId = :correctionBusinessId")
    Optional<Invoice> findByCorrectionBusinessId(@Param("correctionBusinessId") String correctionBusinessId);

    @Query("SELECT i FROM Invoice i WHERE i.correction.externalInvoiceId = :correctionExternalInvoiceId")
    Optional<Invoice> findByCorrectionExternalInvoiceId(@Param("correctionExternalInvoiceId") String correctionExternalInvoiceId);

    @EntityGraph(attributePaths = "invoiceItems.billing")
    @Query("SELECT i FROM Invoice i WHERE i.paymentDueOn <= :thresholdDate " +
            "AND i.paidAt IS NULL " +
            "AND i.paymentReminderSentAt IS NULL " +
            "AND i.sendPaymentReminder = true " +
            "AND i.status = :status")
    List<Invoice> findOverdueInvoicesForReminder(
            @Param("thresholdDate") LocalDate thresholdDate,
            @Param("status") InvoiceStatus status);

    @EntityGraph(attributePaths = "invoiceItems.billing")
    @Query("SELECT i FROM Invoice i WHERE i.paymentDueOn < :today " +
            "AND i.paidAt IS NULL " +
            "AND i.status IN :statusList")
    List<Invoice> findExpiredInvoices(LocalDate today, List<InvoiceStatus> statusList);
}
