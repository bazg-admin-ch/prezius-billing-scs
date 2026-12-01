package ch.admin.bazg.prezius.billing.application.ports.out.persistence;

import ch.admin.bazg.prezius.billing.domain.Invoice;

import java.util.Optional;
import java.util.UUID;

public interface GetInvoicePort {

    Optional<Invoice> findById(UUID id);

    Optional<Invoice> findBySalesDocument(String salesDocumentId);

    Optional<Invoice> findByBusinessId(String businessId);

    Optional<Invoice> findByExternalInvoiceId(String externalInvoiceId);

    Optional<Invoice> findByCorrectionSalesOrderId(UUID correctionSalesOrderId);

    Optional<Invoice> findByCorrectionSapSalesOrderId(String correctionSapSalesOrderId);

    Optional<Invoice> findByCorrectionBusinessId(String correctionBusinessId);

    Optional<Invoice> findByCorrectionExternalInvoiceId(String correctionExternalInvoiceId);

}
