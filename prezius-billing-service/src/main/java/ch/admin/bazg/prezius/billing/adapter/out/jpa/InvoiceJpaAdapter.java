package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.billing.application.exception.CorrectionBusinessIdCollisionException;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.DeleteInvoicePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.FindExpiredInvoicesPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.FindOverdueInvoicesPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.GetInvoicePort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.SearchInvoicesPort;
import ch.admin.bazg.prezius.billing.application.ports.out.persistence.StoreInvoicePort;
import ch.admin.bazg.prezius.billing.domain.Invoice;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import ch.admin.bazg.prezius.billing.domain.InvoiceStatus;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Transactional
class InvoiceJpaAdapter implements DeleteInvoicePort, GetInvoicePort, StoreInvoicePort, SearchInvoicesPort, FindOverdueInvoicesPort, FindExpiredInvoicesPort {

    private final InvoiceRepository invoiceRepository;

    @Override
    public void deleteIfNoItems(final Invoice invoice) {
        if (invoice.getInvoiceItems().isEmpty()) {
            invoiceRepository.delete(invoice);
        }
    }

    @Override
    @TransactionalReadReplica
    public Optional<Invoice> findById(final UUID id) {
        return invoiceRepository.findById(id);
    }

    @Override
    @TransactionalReadReplica
    public Optional<Invoice> findBySalesDocument(final String salesDocumentId) {
        return invoiceRepository.findBySalesDocumentId(salesDocumentId);
    }

    @Override
    @TransactionalReadReplica
    public Optional<Invoice> findByBusinessId(final String businessId) {
        return invoiceRepository.findByBusinessId(businessId);
    }

    @Override
    @TransactionalReadReplica
    public Optional<Invoice> findByExternalInvoiceId(final String externalInvoiceId) {
        return invoiceRepository.findByExternalInvoiceId(externalInvoiceId);
    }

    @Override
    public Optional<Invoice> findByCorrectionSalesOrderId(final UUID correctionSalesOrderId) {
        return invoiceRepository.findByCorrectionSalesOrderId(correctionSalesOrderId);
    }

    @Override
    @TransactionalReadReplica
    public Optional<Invoice> findByCorrectionSapSalesOrderId(final String correctionSapSalesOrderId) {
        return invoiceRepository.findByCorrectionSapSalesOrderId(correctionSapSalesOrderId);
    }

    @Override
    public Optional<Invoice> findByCorrectionBusinessId(final String correctionBusinessId) {
        return invoiceRepository.findByCorrectionBusinessId(correctionBusinessId);
    }

    @Override
    public Optional<Invoice> findByCorrectionExternalInvoiceId(final String correctionExternalInvoiceId) {
        return invoiceRepository.findByCorrectionExternalInvoiceId(correctionExternalInvoiceId);
    }

    @Override
    public Invoice store(final Invoice invoice) {
        this.setInvoiceOnItems(invoice);
        return invoiceRepository.save(invoice);
    }

    @Override
    public Invoice storeCorrection(final Invoice invoice) {
        this.setInvoiceOnItems(invoice);
        try {
            return invoiceRepository.saveAndFlush(invoice);
        } catch (final DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && violation.getConstraintName() != null
                    && violation.getConstraintName().matches("(?i)(?:\\w+\\.)?uk_invoice_correction_business_id(?: INDEX .*)?")) {
                throw new CorrectionBusinessIdCollisionException(exception);
            }
            throw exception;
        }
    }

    @Override
    public List<Invoice> storeAll(final List<Invoice> invoices) {
        invoices.forEach(this::setInvoiceOnItems);
        return invoiceRepository.saveAll(invoices);
    }

    private void setInvoiceOnItems(final Invoice invoice) {
        if (invoice.getInvoiceItems() != null) {
            invoice.getInvoiceItems().forEach(invoiceItem -> invoiceItem.updateInvoice(invoice));
        }
    }

    @Override
    @TransactionalReadReplica
    public List<Invoice> findAll(final Specification<Invoice> spec) {
        return invoiceRepository.findAll(spec);
    }

    @Override
    @TransactionalReadReplica
    public List<Invoice> findOverdueInvoicesWithoutReminderSent(final LocalDate thresholdDate) {
        return invoiceRepository.findOverdueInvoicesForReminder(thresholdDate, InvoiceStatus.SALES_ORDER_CREATED);
    }

    @Override
    @TransactionalReadReplica
    public List<Invoice> findExpiredInvoices(final LocalDate today) {
        return invoiceRepository.findExpiredInvoices(today, List.of(InvoiceStatus.SALES_ORDER_CREATED, InvoiceStatus.REJECTED));
    }
}
